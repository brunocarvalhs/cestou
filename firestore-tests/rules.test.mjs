// Executable review aid for ../firestore.rules — runs entirely against the local
// Firestore emulator and never touches the real project.
//
//   cd firestore-tests
//   npm install --no-save @firebase/rules-unit-testing firebase
//   firebase emulators:exec --only firestore --project demo-cestou "node rules.test.mjs"
//
// It is not part of Gradle (this repo has no JS toolchain there). CI runs it in its own
// workflow, .github/workflows/firestore-rules.yml, only when the rules or this folder change.
// Keep it in sync when the rules change.

import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} from '@firebase/rules-unit-testing';
import {
  doc, getDoc, setDoc, updateDoc, deleteDoc, collection, query, where, getDocs,
  arrayRemove, arrayUnion, deleteField,
} from 'firebase/firestore';

const RULES = readFileSync(
  fileURLToPath(new URL('../firestore.rules', import.meta.url)),
  'utf8'
);

const OWNER = 'owner-uid';
const EDITOR = 'editor-uid';
const OUTSIDER = 'outsider-uid';

const testEnv = await initializeTestEnvironment({
  projectId: 'demo-cestou',
  firestore: { rules: RULES, host: '127.0.0.1', port: 8080 },
});

let pass = 0;
let fail = 0;
async function t(name, fn) {
  try {
    await fn();
    pass++;
    console.log(`  ok   ${name}`);
  } catch (e) {
    fail++;
    console.log(`  FAIL ${name}\n       ${e.message}`);
  }
}

const LIST_ID = 'list-1';
const baseList = {
  id: LIST_ID,
  title: 'Mercado',
  description: 'semana',
  price: 0,
  status: 'NEW',
  users: [OWNER, EDITOR],
  roles: { [OWNER]: 'OWNER' },
  createdAt: 1,
  isFavorite: false,
  isCategorized: true,
  shortCode: 'ABC123',
  position: 0,
  emoji: '🛒',
};

async function seed() {
  await testEnv.clearFirestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'shopping', LIST_ID), baseList);
    await setDoc(doc(db, 'shopping', LIST_ID, 'products', 'p1'), {
      id: 'p1', name: 'Arroz', quantity: 1, price: 10, isPurchased: false,
      category: 'Mercearia', barcode: null, unit: 'kg', total: 10, history: [],
    });
    await setDoc(doc(db, 'users', OWNER), { id: OWNER, name: 'Bruno', email: 'b@x.com', photoUrl: null });
    await setDoc(doc(db, 'users', OWNER, 'common-products', 'c1'), { id: 'c1', name: 'Arroz', category: 'Mercearia', unit: 'kg' });
    await setDoc(doc(db, 'users', OWNER, 'preferences', 'budget'), { id: 'budget', monthlyGoal: 1200 });
    await setDoc(doc(db, 'notifications', 'n1'), {
      id: 'n1', userId: OWNER, title: 'Oi', message: 'Msg', type: 'list_joined',
      isRead: false, timestamp: 123,
    });
  });
}

const owner = () => testEnv.authenticatedContext(OWNER).firestore();
const editor = () => testEnv.authenticatedContext(EDITOR).firestore();
const outsider = () => testEnv.authenticatedContext(OUTSIDER).firestore();
const anon = () => testEnv.unauthenticatedContext().firestore();

console.log('\n== shopping ==');
await seed();
await t('member reads the list', () => assertSucceeds(getDoc(doc(editor(), 'shopping', LIST_ID))));
await t('outsider cannot read the list', () => assertFails(getDoc(doc(outsider(), 'shopping', LIST_ID))));
await t('unauthenticated cannot read the list', () => assertFails(getDoc(doc(anon(), 'shopping', LIST_ID))));
await t('member query by array-contains users works', () =>
  assertSucceeds(getDocs(query(collection(editor(), 'shopping'), where('users', 'array-contains', EDITOR)))));
await t('outsider cannot dump the collection', () =>
  assertFails(getDocs(collection(outsider(), 'shopping'))));
await t('outsider cannot query by shortCode (known regression, documented)', () =>
  assertFails(getDocs(query(collection(outsider(), 'shopping'), where('shortCode', '==', 'ABC123')))));
await t('outsider cannot query someone else array-contains', () =>
  assertFails(getDocs(query(collection(outsider(), 'shopping'), where('users', 'array-contains', OWNER)))));

await t('create own list as owner', () =>
  assertSucceeds(setDoc(doc(outsider(), 'shopping', 'new-1'),
    { ...baseList, id: 'new-1', users: [OUTSIDER], roles: { [OUTSIDER]: 'OWNER' } })));
await t('cannot create a list you are not part of', () =>
  assertFails(setDoc(doc(outsider(), 'shopping', 'new-2'),
    { ...baseList, id: 'new-2', users: [OWNER], roles: { [OWNER]: 'OWNER' } })));
await t('cannot create with mismatched id', () =>
  assertFails(setDoc(doc(outsider(), 'shopping', 'new-3'),
    { ...baseList, id: 'other', users: [OUTSIDER], roles: { [OUTSIDER]: 'OWNER' } })));
await t('cannot create with a role for a non-member', () =>
  assertFails(setDoc(doc(outsider(), 'shopping', 'new-4'),
    { ...baseList, id: 'new-4', users: [OUTSIDER], roles: { [OUTSIDER]: 'OWNER', [OWNER]: 'EDITOR' } })));

await seed();
await t('editor updates list content', () =>
  assertSucceeds(updateDoc(doc(editor(), 'shopping', LIST_ID), { title: 'Novo', price: 12.5 })));
await t('editor cannot grant itself OWNER', () =>
  assertFails(updateDoc(doc(editor(), 'shopping', LIST_ID), { roles: { [OWNER]: 'OWNER', [EDITOR]: 'OWNER' } })));
await t('editor cannot remove the owner', () =>
  assertFails(updateDoc(doc(editor(), 'shopping', LIST_ID), { users: [EDITOR] })));
await t('editor cannot change the shortCode', () =>
  assertFails(updateDoc(doc(editor(), 'shopping', LIST_ID), { shortCode: 'ZZZZZZ' })));
await t('owner can change roles', () =>
  assertSucceeds(updateDoc(doc(owner(), 'shopping', LIST_ID), { roles: { [OWNER]: 'OWNER', [EDITOR]: 'EDITOR' } })));
await t('owner cannot write itself out of the list while keeping its role', () =>
  assertFails(updateDoc(doc(owner(), 'shopping', LIST_ID), { users: [EDITOR] })));

await seed();
await t('outsider self-joins (users arrayUnion of own uid)', () =>
  assertSucceeds(updateDoc(doc(outsider(), 'shopping', LIST_ID), { users: [OWNER, EDITOR, OUTSIDER] })));
await seed();
await t('outsider cannot join and edit at the same time', () =>
  assertFails(updateDoc(doc(outsider(), 'shopping', LIST_ID), { users: [OWNER, EDITOR, OUTSIDER], title: 'hack' })));
await t('outsider cannot add a third party', () =>
  assertFails(updateDoc(doc(outsider(), 'shopping', LIST_ID), { users: [OWNER, EDITOR, 'someone-else'] })));
await t('outsider cannot join by replacing the members list', () =>
  assertFails(updateDoc(doc(outsider(), 'shopping', LIST_ID), { users: [OUTSIDER] })));
await t('editor cannot delete the list', () =>
  assertFails(deleteDoc(doc(editor(), 'shopping', LIST_ID))));
await t('owner deletes the list', () =>
  assertSucceeds(deleteDoc(doc(owner(), 'shopping', LIST_ID))));

console.log('\n== shopping: leave list / account deletion ==');
const leave = (uid) => ({ users: arrayRemove(uid), [`roles.${uid}`]: deleteField() });
const listRef = (db) => doc(db, 'shopping', LIST_ID);
await seed();
await t('owner leaves a shared list (arrayRemove + deleteField)', () =>
  assertSucceeds(updateDoc(listRef(owner()), leave(OWNER))));
await seed();
await t('editor leaves a shared list', () =>
  assertSucceeds(updateDoc(listRef(editor()), leave(EDITOR))));
await seed();
await t('editor cannot remove a third party (the owner)', () =>
  assertFails(updateDoc(listRef(editor()), leave(OWNER))));
await t('editor cannot leave and remove the owner in one write', () =>
  assertFails(updateDoc(listRef(editor()), { users: arrayRemove(EDITOR, OWNER), [`roles.${EDITOR}`]: deleteField() })));
await t('cannot leave while changing another field', () =>
  assertFails(updateDoc(listRef(editor()), { ...leave(EDITOR), title: 'hack' })));
await t('cannot leave while adding a role', () =>
  assertFails(updateDoc(listRef(editor()), { ...leave(EDITOR), [`roles.${OUTSIDER}`]: 'OWNER' })));
await t('cannot leave while dropping someone else role', () =>
  assertFails(updateDoc(listRef(editor()), { ...leave(EDITOR), [`roles.${OWNER}`]: deleteField() })));
await t('outsider cannot "leave" (not a member)', () =>
  assertFails(updateDoc(listRef(outsider()), leave(OUTSIDER))));
await seed();
await testEnv.withSecurityRulesDisabled((ctx) =>
  updateDoc(doc(ctx.firestore(), 'shopping', LIST_ID), { users: [EDITOR] }));
await t('sole member deletes products first (still a member)', () =>
  assertSucceeds(deleteDoc(doc(editor(), 'shopping', LIST_ID, 'products', 'p1'))));
await t('non-member cannot delete the list', () =>
  assertFails(deleteDoc(listRef(outsider()))));
await t('sole non-owner member deletes the list', () =>
  assertSucceeds(deleteDoc(listRef(editor()))));
await seed();
await t('non-sole non-owner member still cannot delete', () =>
  assertFails(deleteDoc(listRef(editor()))));
await t('account deletion: common-products, preferences, then profile', async () => {
  await assertSucceeds(deleteDoc(doc(owner(), 'users', OWNER, 'common-products', 'c1')));
  await assertSucceeds(deleteDoc(doc(owner(), 'users', OWNER, 'preferences', 'budget')));
  await assertSucceeds(deleteDoc(doc(owner(), 'users', OWNER)));
});

console.log('\n== shortCodes (join by code) ==');
const codeRef = (db, code = 'ABC123') => doc(db, 'shortCodes', code);
const index = (shoppingId = LIST_ID, code = 'ABC123') => ({ id: code, shoppingId });
await seed();
await t('member writes the index for the list code', () =>
  assertSucceeds(setDoc(codeRef(editor()), index())));
await t('outsider resolves a code it knows', () =>
  assertSucceeds(getDoc(codeRef(outsider()))));
await t('unauthenticated cannot resolve a code', () =>
  assertFails(getDoc(codeRef(anon()))));
await t('codes cannot be enumerated', () =>
  assertFails(getDocs(collection(outsider(), 'shortCodes'))));
await t('index cannot be overwritten (re-pointed)', () =>
  assertFails(setDoc(codeRef(owner()), index())));
await t('outsider self-joins blind, then reads the list as member', async () => {
  await assertSucceeds(updateDoc(listRef(outsider()), { users: arrayUnion(OUTSIDER) }));
  await assertSucceeds(getDoc(listRef(outsider())));
});
await seed();
await t('outsider cannot write an index for a list it is not in', () =>
  assertFails(setDoc(codeRef(outsider()), index())));
await t('member cannot index a code that is not the list code', () =>
  assertFails(setDoc(codeRef(editor(), 'ZZZZZZ'), index(LIST_ID, 'ZZZZZZ'))));
await t('index may not carry extra fields', () =>
  assertFails(setDoc(codeRef(editor()), { ...index(), title: 'Mercado' })));
await testEnv.withSecurityRulesDisabled((ctx) => setDoc(codeRef(ctx.firestore()), index()));
await t('editor (not sole member) cannot delete the index', () =>
  assertFails(deleteDoc(codeRef(editor()))));
await t('owner deletes the index, then the list', async () => {
  await assertSucceeds(deleteDoc(codeRef(owner())));
  await assertSucceeds(deleteDoc(listRef(owner())));
});
await testEnv.withSecurityRulesDisabled((ctx) => setDoc(codeRef(ctx.firestore()), index()));
await t('anyone may clean up an orphan index (list gone)', () =>
  assertSucceeds(deleteDoc(codeRef(outsider()))));

console.log('\n== shopping/{id}/products ==');
await seed();
await t('member lists products', () =>
  assertSucceeds(getDocs(collection(editor(), 'shopping', LIST_ID, 'products'))));
await t('outsider cannot list products', () =>
  assertFails(getDocs(collection(outsider(), 'shopping', LIST_ID, 'products'))));
await t('member creates a product', () =>
  assertSucceeds(setDoc(doc(editor(), 'shopping', LIST_ID, 'products', 'p2'),
    { id: 'p2', name: 'Feijão', quantity: 1, price: 8, isPurchased: false, category: 'Mercearia', barcode: null, unit: 'kg', total: 8, history: [] })));
await t('product id must match the document id', () =>
  assertFails(setDoc(doc(editor(), 'shopping', LIST_ID, 'products', 'p3'), { id: 'wrong', name: 'X', quantity: 1 })));
await t('member updates a product', () =>
  assertSucceeds(updateDoc(doc(editor(), 'shopping', LIST_ID, 'products', 'p1'), { isPurchased: true })));
await t('outsider cannot write a product', () =>
  assertFails(updateDoc(doc(outsider(), 'shopping', LIST_ID, 'products', 'p1'), { isPurchased: true })));
await t('member deletes a product', () =>
  assertSucceeds(deleteDoc(doc(editor(), 'shopping', LIST_ID, 'products', 'p1'))));

console.log('\n== users ==');
await seed();
await t('any signed-in user reads a profile by uid (shared-list member names)', () =>
  assertSucceeds(getDoc(doc(editor(), 'users', OWNER))));
await t('unauthenticated cannot read a profile', () =>
  assertFails(getDoc(doc(anon(), 'users', OWNER))));
await t('the users collection cannot be enumerated', () =>
  assertFails(getDocs(collection(editor(), 'users'))));
await t('user updates own profile', () =>
  assertSucceeds(updateDoc(doc(owner(), 'users', OWNER), { name: 'Bruno C' })));
await t('user cannot update another profile', () =>
  assertFails(updateDoc(doc(editor(), 'users', OWNER), { name: 'hacked' })));
await t('user creates own profile document', () =>
  assertSucceeds(setDoc(doc(editor(), 'users', EDITOR), { id: EDITOR, name: 'Ed', email: 'e@x.com', photoUrl: null })));
await t('user cannot add unexpected fields to the profile', () =>
  assertFails(setDoc(doc(editor(), 'users', EDITOR), { id: EDITOR, name: 'Ed', isAdmin: true })));
await t('user cannot delete another profile', () =>
  assertFails(deleteDoc(doc(editor(), 'users', OWNER))));
await t('user deletes own profile (account deletion)', () =>
  assertSucceeds(deleteDoc(doc(owner(), 'users', OWNER))));

console.log('\n== users/{uid}/common-products ==');
await seed();
await t('owner reads own common products', () =>
  assertSucceeds(getDocs(collection(owner(), 'users', OWNER, 'common-products'))));
await t('other user cannot read them', () =>
  assertFails(getDocs(collection(editor(), 'users', OWNER, 'common-products'))));
await t('owner seeds a common product', () =>
  assertSucceeds(setDoc(doc(owner(), 'users', OWNER, 'common-products', 'c2'),
    { id: 'c2', name: 'Café', category: 'Mercearia', unit: 'un' })));
await t('other user cannot write them', () =>
  assertFails(setDoc(doc(editor(), 'users', OWNER, 'common-products', 'c3'),
    { id: 'c3', name: 'Café', category: 'Mercearia', unit: 'un' })));
await t('owner removes a common product', () =>
  assertSucceeds(deleteDoc(doc(owner(), 'users', OWNER, 'common-products', 'c1'))));

console.log('\n== users/{uid}/preferences (monthly goal) ==');
await seed();
const goalRef = (db) => doc(db, 'users', OWNER, 'preferences', 'budget');
await t('owner reads own monthly goal', () => assertSucceeds(getDoc(goalRef(owner()))));
await t('other user cannot read the monthly goal', () => assertFails(getDoc(goalRef(editor()))));
await t('owner saves the monthly goal', () =>
  assertSucceeds(setDoc(goalRef(owner()), { id: 'budget', monthlyGoal: 1500 })));
await t('owner clears the goal with null', () =>
  assertSucceeds(setDoc(goalRef(owner()), { id: 'budget', monthlyGoal: null })));
await t('other user cannot write the monthly goal', () =>
  assertFails(setDoc(goalRef(editor()), { id: 'budget', monthlyGoal: 1 })));
await t('the document id must match the id field', () =>
  assertFails(setDoc(goalRef(owner()), { id: 'other', monthlyGoal: 1500 })));
await t('extra fields are rejected', () =>
  assertFails(setDoc(goalRef(owner()), { id: 'budget', monthlyGoal: 1500, email: 'b@x.com' })));
await t('the goal cannot be stored in the public user document', () =>
  assertFails(setDoc(doc(owner(), 'users', OWNER),
    { id: OWNER, name: 'Bruno', photoUrl: null, monthlyGoal: 1500 })));

console.log('\n== notifications ==');
await seed();
const notif = (id, userId, over = {}) => ({
  id, userId, title: 'Alguém entrou', message: 'Fulano entrou na lista Mercado',
  type: 'list_joined', isRead: false, timestamp: 1700000000000, ...over,
});
await t('recipient reads own notifications', () =>
  assertSucceeds(getDocs(query(collection(owner(), 'notifications'), where('userId', '==', OWNER)))));
await t('other user cannot read the recipient feed', () =>
  assertFails(getDocs(query(collection(editor(), 'notifications'), where('userId', '==', OWNER)))));
await t('nobody can dump notifications', () =>
  assertFails(getDocs(collection(editor(), 'notifications'))));
await t('a third party may notify another user (join/finish flows)', () =>
  assertSucceeds(setDoc(doc(editor(), 'notifications', 'n2'), notif('n2', OWNER))));
await t('unauthenticated cannot notify', () =>
  assertFails(setDoc(doc(anon(), 'notifications', 'n3'), notif('n3', OWNER))));
await t('notification cannot be created already read', () =>
  assertFails(setDoc(doc(editor(), 'notifications', 'n4'), notif('n4', OWNER, { isRead: true }))));
await t('unknown notification type is rejected', () =>
  assertFails(setDoc(doc(editor(), 'notifications', 'n5'), notif('n5', OWNER, { type: 'phishing' }))));
await t('extra fields are rejected', () =>
  assertFails(setDoc(doc(editor(), 'notifications', 'n6'), { ...notif('n6', OWNER), payloadUrl: 'http://evil' })));
await t('oversized message is rejected', () =>
  assertFails(setDoc(doc(editor(), 'notifications', 'n7'), notif('n7', OWNER, { message: 'x'.repeat(501) }))));
await t('notification with shoppingId and senderId between list members succeeds', () =>
  assertSucceeds(setDoc(doc(editor(), 'notifications', 'n9'),
    notif('n9', OWNER, { shoppingId: LIST_ID, senderId: EDITOR }))));
await t('senderId must be the writer', () =>
  assertFails(setDoc(doc(editor(), 'notifications', 'n10'),
    notif('n10', OWNER, { shoppingId: LIST_ID, senderId: OUTSIDER }))));
await t('writer who is not a list member cannot reference the list', () =>
  assertFails(setDoc(doc(outsider(), 'notifications', 'n11'),
    notif('n11', OWNER, { shoppingId: LIST_ID, senderId: OUTSIDER }))));
await t('recipient who is not a list member is rejected when shoppingId is sent', () =>
  assertFails(setDoc(doc(editor(), 'notifications', 'n12'),
    notif('n12', OUTSIDER, { shoppingId: LIST_ID, senderId: EDITOR }))));
await t('shoppingId pointing at a missing list is rejected', () =>
  assertFails(setDoc(doc(editor(), 'notifications', 'n13'),
    notif('n13', OWNER, { shoppingId: 'ghost', senderId: EDITOR }))));
await t('empty or oversized shoppingId is rejected', () => Promise.all([
  assertFails(setDoc(doc(editor(), 'notifications', 'n14'), notif('n14', OWNER, { shoppingId: '' }))),
  assertFails(setDoc(doc(editor(), 'notifications', 'n15'), notif('n15', OWNER, { shoppingId: 'x'.repeat(129) }))),
]));
await t('non-string shoppingId is rejected', () =>
  assertFails(setDoc(doc(editor(), 'notifications', 'n16'), notif('n16', OWNER, { shoppingId: 42 }))));
await t('senderId alone (no list) is accepted when it is the writer', () =>
  assertSucceeds(setDoc(doc(editor(), 'notifications', 'n17'), notif('n17', OWNER, { senderId: EDITOR }))));
await t('recipient may query only the unread notifications', () =>
  assertSucceeds(getDocs(query(collection(owner(), 'notifications'),
    where('userId', '==', OWNER), where('isRead', '==', false)))));
await t('other user cannot query the unread feed of the recipient', () =>
  assertFails(getDocs(query(collection(editor(), 'notifications'),
    where('userId', '==', OWNER), where('isRead', '==', false)))));
await t('id must match the document id', () =>
  assertFails(setDoc(doc(editor(), 'notifications', 'n8'), notif('nope', OWNER))));
await t('recipient marks as read', () =>
  assertSucceeds(updateDoc(doc(owner(), 'notifications', 'n1'), { isRead: true })));
await t('recipient cannot rewrite the message', () =>
  assertFails(updateDoc(doc(owner(), 'notifications', 'n1'), { message: 'outra' })));
await t('sender cannot mark someone else notification as read', () =>
  assertFails(updateDoc(doc(editor(), 'notifications', 'n1'), { isRead: true })));
await t('notifications cannot be deleted', () =>
  assertFails(deleteDoc(doc(owner(), 'notifications', 'n1'))));

console.log('\n== shopping/{id}/trash (sdd-062) ==');
const trashRecord = (id) => ({ id, product: { id, name: 'Arroz', quantity: 1 }, deletedAt: 1, deletedBy: EDITOR });
await seed();
await t('member records a removed item', () =>
  assertSucceeds(setDoc(doc(editor(), 'shopping', LIST_ID, 'trash', 'p1'), trashRecord('p1'))));
await t('member overwrites the record when the same item is removed again', () =>
  assertSucceeds(setDoc(doc(owner(), 'shopping', LIST_ID, 'trash', 'p1'), trashRecord('p1'))));
await t('trash record id must match the document id', () =>
  assertFails(setDoc(doc(editor(), 'shopping', LIST_ID, 'trash', 'p2'), trashRecord('wrong'))));
await t('member reads the trash', () =>
  assertSucceeds(getDocs(collection(editor(), 'shopping', LIST_ID, 'trash'))));
await t('outsider cannot read the trash', () =>
  assertFails(getDocs(collection(outsider(), 'shopping', LIST_ID, 'trash'))));
await t('outsider cannot write to the trash', () =>
  assertFails(setDoc(doc(outsider(), 'shopping', LIST_ID, 'trash', 'p9'), trashRecord('p9'))));
await t('member drops the record on undo', () =>
  assertSucceeds(deleteDoc(doc(editor(), 'shopping', LIST_ID, 'trash', 'p1'))));

console.log('\n== unmapped paths ==');
await t('unknown top-level collection is denied', () =>
  assertFails(setDoc(doc(owner(), 'whatever', 'x'), { a: 1 })));
await t('the prices sub-collection (KDoc-only, never used) is denied', () =>
  assertFails(setDoc(doc(owner(), 'shopping', LIST_ID, 'products', 'p1', 'prices', 'x'), { a: 1 })));

console.log(`\n${pass} passed, ${fail} failed`);
await testEnv.cleanup();
process.exit(fail === 0 ? 0 : 1);
