# Changelog

## [2.8.1] - 2026-12-08

* Merge pull request #363 from brunocarvalhs/develop
* fix(ci): publica o wear na faixa dedicada do play e serializa os deploys (#362)


## [2.8.0] - 2026-12-05

* Merge pull request #353 from brunocarvalhs/develop
* chore(release): promove develop para master (#351)
* chore(graphify): versiona o grafo de conhecimento do projeto (#350)
* docs(sdd): adiciona as specs do port ios (061, 066 e 067) (#349)
* fix(auth): remove do manifest as activities do facebook que o firebaseui declara sem a classe (#347)
* fix(shopping): rola até a lista restaurada ao desfazer a exclusão (#348)
* fix(auth): remove Facebook CustomTabActivity from the merged manifest (#319)
* perf(compose): adia leituras de animação e tira a geração do qr da thread principal (#343)
* chore(cleanup): remove código e recursos sem uso no app inteiro (#344)
* refactor(cart): tira os parênteses do tipo do parâmetro actions do cabeçalho do carrinho (#340)
* feat(cart): lista em cards com foto, resumo e lixeira recuperável, e câmera com modo código de barras (#329)
* test(billing): espera o status assentar nos testes que esperam pro após o refresh (#338)
* refactor(ui): remove o arrastar-e-soltar que não é usado em nenhuma tela (#337)
* perf(compose): reduz recomposição e trabalho por frame nas listas e animações (#335)
* chore(deps): bump agp from 9.5.2 to 9.5.3 (#334)
* chore(deps): bump gradle-wrapper from 9.9.2 to 9.9.3 (#332)
* Merge pull request #328 from brunocarvalhs/feat/sdd-062-undo-lixeira-scan
* Merge branch 'develop' into feat/sdd-062-undo-lixeira-scan
* fix(build): compila contra o SDK 37.1 exigido pelo Compose BOM novo (#330)
* docs(rules): aponta a coleção trash para o ProductTrashRepositoryImpl
* fix(cart): impede que o item restaurado pelo desfazer seja apagado de novo
* feat(shopping): desfazer exclusão, lixeira por lista e leitura por código de barras
* chore(deps): bump androidx.camera:camera-core from 1.6.1 to 1.7.0 (#325)
* chore(deps): bump androidx.camera:camera-lifecycle from 1.6.1 to 1.7.0 (#326)
* chore(deps): bump androidx.compose:compose-bom (#327)
* chore(deps): bump androidx.camera:camera-view from 1.6.1 to 1.7.0 (#324)
* chore(deps): bump gradle-wrapper from 9.9.1 to 9.9.2 (#323)
* chore(deps): bump agp from 9.5.1 to 9.5.2 (#322)
* chore(deps): bump androidx.camera:camera-camera2 from 1.6.1 to 1.7.0 (#321)
* chore(deps): bump org.robolectric:robolectric from 4.18 to 4.18.1 (#320)
* chore(deps): bump com.google.gms.google-services from 4.5.0 to 4.6.0 (#318)
* chore(deps): bump org.jetbrains.kotlinx:kotlinx-serialization-json (#316)
* chore(deps): bump org.robolectric:robolectric from 4.17 to 4.18 (#315)
* chore(deps): bump com.google.devtools.ksp from 2.3.13 to 2.3.14 (#314)
* chore(deps): bump gradle-wrapper from 9.9.0 to 9.9.1 (#313)
* chore(deps): bump io.mockk:mockk from 1.14.11 to 1.14.12 (#312)
* feat(settings): liga o lembrete de compra por padrão e abre o app ao tocar (#311)


## [2.7.2] - 2026-11-15

* Merge pull request #309 from brunocarvalhs/develop
* ci(build): diagnostica o lint do Hilt/Analytics no build de push
* docs(skills): aplica a regra do Commit Lint nas skills de PR e revisão (#300)
* fix(ci): envia o AAB do wear para faixa própria no Play (#308)
* fix(ci): wear vai para produção com rollout gradual
* fix(ci): envia o AAB do wear para faixa própria no Play
* Merge pull request #304 from brunocarvalhs/fix/wear-version-code
* Merge branch 'develop' of https://github.com/brunocarvalhs/cestou into fix/wear-version-code
* Merge pull request #305 from brunocarvalhs/fix/version-sh-wear-code
* fix(ci): version.sh não incrementa o versionCode do wear
* fix(wear): versionCode do wear em faixa própria (100000 + celular)
* Merge pull request #302 from brunocarvalhs/fix/commitlint-footer
* ci(lint): desliga footer-max-line-length no Commit Lint
* docs(skills): aplica a regra do Commit Lint nas skills de PR e revisão


## [2.7.1] - 2026-11-14

* Merge pull request #306 from brunocarvalhs/hotfix/wear-version-code-master
* fix(wear): versionCode do wear em faixa própria na master


## [2.7.0] - 2026-11-13

### Novidades

* Planos múltiplos e atualização obrigatória via Play In-App Updates (#282)
* Relógio: pareamento, nova home, IA no relógio, notificações e gate PRO (#280)
* AppFunctions e retry para a integração com Gemini (#275)
* Sugestões proativas da IA e extração de fotos refinada (#272)

### Commits

* feat(wear): detalhe da lista em visões, entrada de valor e loading do PRO (#284)
* chore(release): prepare dev version 2.6.1 [skip ci]


## [2.6.1] - 2026-11-13

* ci(build): branch the APK size baseline update from develop (#288)
* fix(ci): corrige mensagem de falha do gate de cobertura (#283)
* ci(release): remove app_id do target wear no Firebase
* chore(release): prepare dev version 2.6.0 [skip ci]


## [2.6.0] - 2026-11-13

* feat(paywall): multiple plans and force update via Play In-App Updates (#282)
* feat(wear): pair the watch, redesign the home, add watch AI, notifications and PRO gate (#280)
* fix(billing): vincula o entitlement PRO à conta Cestou (#281)
* chore(deps): bump gradle-wrapper from 9.8.2 to 9.9.0 (#279)
* chore(deps): bump agp from 9.5.0 to 9.5.1 (#278)
* chore(release): prepare dev version 2.5.1 [skip ci]


## [2.5.1] - 2026-11-09

* Merge pull request #276 from brunocarvalhs/fix/ci-size-baseline-gh-token
* fix(ci): pass GH_TOKEN to APK size baseline step
* chore(release): prepare dev version 2.5.0 [skip ci]


## [2.5.0] - 2026-11-09

* feat(core): add AppFunctions and retry logic for Gemini integration (#275)
* feat(ui): slide transitions and edge-to-edge insets (#273)
* feat(chat): proactive AI suggestions and refined photo extraction (#272)
* Merge pull request #271 from brunocarvalhs/feature/sdd-concorrentes-appfunctions-fluidity
* refactor(sdd): update SDD plans with refined requirements for proactive chat, vision filtering, onboarding, visual catalog, cart control, and trash bin
* chore(sdd): add SDD plans for competitor features, fluidity, and AppFunctions
* ci(release): disable wear release build and Play upload
* chore(release): prepare dev version 2.4.2 [skip ci]


## [2.4.2] - 2026-11-05

* fix(ci): keep wear versionCode in step with app on release
* chore(release): prepare dev version 2.4.1 [skip ci]


## [2.4.1] - 2026-11-05

* Merge pull request #269 from brunocarvalhs/sync/resolve-master-to-develop
* chore(release): prepare dev version 2.4.0 [skip ci]


## [2.4.0] - 2026-11-05

* ci(workflows): fix develop branch protection violations by opening PRs for sync and size updates
* ci: align release.yml and build.yml structure and add automatic versioning to build workflow
* fix(build): ignore missing NoNullnessRewrite annotation in R8 (#265)
* feat: monthly spending goal, AI approval card and background AI notifications (sdd-036, sdd-037) (#264)
* fix(chat): standardise sheet handle background and keep the AI turn alive (sdd-035) (#263)
* feat(feedback): emoji CSAT, NPS and chat thumbs with closed-list reasons (sdd-034) (#261)
* docs(sdd): add plan sdd-035 for modal colors, chat back fix and detached AI turn (#262)
* feat(analytics): central screen tracking, behavior events and Analytics opt-out (sdd-033) (#260)
* chore(deps): bump actions/setup-java from 4 to 6 (#255)
* chore(deps): bump com.firebaseui:firebase-ui-auth (#259)
* chore(deps): bump com.google.devtools.ksp from 2.3.12 to 2.3.13 (#258)
* chore(deps): bump agp from 9.4.1 to 9.5.0 (#257)
* feat(shopping): add History tab and spending insights screen (#254)
* docs(sdd): add plans sdd-029, sdd-031 and sdd-032 (#253)
* chore(sdd): move sdd-024..026 plans from specs/ to .specs/ (#251)
* feat(shopping): add notification bell with unread badge and redesigned feed (#250)
* refactor(ai-agent): rename AiAgent family to Agent (#247)
* Merge pull request #246 from brunocarvalhs/chore/project-structure-cleanup
* Merge remote-tracking branch 'origin/develop' into chore/project-structure-cleanup
* Merge pull request #249 from brunocarvalhs/fix/agent-registry-di-gap
* chore(ci): update APK size baseline to 189308173 bytes
* fix: atualiza baselines do detekt e corrige findings nos agentes de IA
* refactor(ai-agent): replace AgentRegistry service locator with real Hilt DI
* Merge remote-tracking branch 'origin/develop' into chore/project-structure-cleanup
* Merge pull request #243 from brunocarvalhs/fix/sdd-024-cobertura-testes-ai-settings
* Merge remote-tracking branch 'origin/develop' into chore/project-structure-cleanup
* Merge remote-tracking branch 'origin/develop' into fix/sdd-024-cobertura-testes-ai-settings
* Merge pull request #248 from brunocarvalhs/ci/disable-instrumented-tests
* ci(instrumented-tests): disable, flaky emulator never produced a real failure
* ci(instrumented-tests): drop explanatory comment, keep enabled: false
* ci(instrumented-tests): drop explanatory comment, keep enabled: false
* ci(instrumented-tests): disable, flaky emulator never produced a real failure
* ci(instrumented-tests): disable, flaky emulator never produced a real failure
* fix(ci): pin emulator GPU mode to work around ColorBuffer crashes
* style: autofix formatting debt exposed by the detekt inheritance fix
* fix(detekt): subprojects never inherited the custom ruleset
* chore(specs): consolidate sdd-021/sdd-022 under .specs/
* chore(ci): update APK size baseline to 189291789 bytes
* Merge remote-tracking branch 'origin/develop' into chore/project-structure-cleanup
* chore(ci): update APK size baseline to 189291821 bytes
* test(settings): split AiSettingsScreenTest to satisfy TooManyFunctions
* chore(infra): remove Realtime Database legacy data reference
* Merge remote-tracking branch 'origin/develop' into fix/sdd-024-cobertura-testes-ai-settings
* Merge pull request #241 from brunocarvalhs/fix/crashlytics-top-crashes
* chore: remove old specs/ and config/ paths after reorg
* Merge pull request #244 from brunocarvalhs/refactor/sdd-026-ai-provider-consolidation
* Merge pull request #240 from brunocarvalhs/chore/kover-coverage-85
* chore: move detekt config into buildSrc and rename specs/ to .specs/
* docs: fix stale 95% coverage reference in copilot-instructions
* Merge remote-tracking branch 'origin/develop' into chore/kover-coverage-85
* refactor(ai-agent): consolidate Gemini/OpenRouter providers behind BaseAgent and AiProvider enum
* refactor(settings): extract AiSettingsScreen logic and restore layout coverage gate
* chore(ci): update APK size baseline to 189291817 bytes
* chore(ci): update APK size baseline to 189291821 bytes
* fix(ai-agent): block role/ownership tampering and harden chat trial flow (#242)
* test(coverage): close the layout coverage gap to meet the new 85% gate
* fix(crashlytics): guard CartGraph lifecycle and harden WorkManager init
* fix(ci): fix lint violation and harden pipeline against disk/timeout failures
* chore: set kover coverage minimum to 85% and add unit tests
* chore(ci): update APK size baseline to 189140784 bytes
* Merge pull request #237 from brunocarvalhs/feature/chat-bottom-sheet-voice
* feat(chat): add AI chat history, native voice input, and Lottie thinking animation
* chore: chat via bottom sheet
* Merge pull request #238 from brunocarvalhs/feature/chat-voice-history
* Merge branch 'develop' into feature/chat-voice-history
* Merge branch 'develop' into feature/chat-bottom-sheet-voice
* Merge pull request #239 from brunocarvalhs/feature/sdd-016-billing-hardening
* Merge branch 'develop' into feature/chat-voice-history
* Merge branch 'develop' into feature/chat-bottom-sheet-voice
* fix(billing): harden Play Billing resilience against transient failures (sdd-016)
* docs(specs): clean obsolete SDD plans and publish updated general audit
* docs(specs): update tasks.txt with merged and pending PRs
* feat(chat): add AI chat history, native voice input, and Lottie thinking animation
* chore: chat via bottom sheet
* Merge branch 'refs/heads/develop' into feature/chat-bottom-sheet-voice
* chore(ci): update APK size baseline to 189124400 bytes
* chore(ci): update APK size baseline to 189124396 bytes
* chore(ci): update APK size baseline to 189124400 bytes
* chore(ci): update APK size baseline to 189124396 bytes
* Merge pull request #236 from brunocarvalhs/feature/search-bar-ai-chat
* feat(chat): convert chat screen into modal bottom sheet with history and voice input
* feat(shopping): add search bar, AI chat entry point and category/status filter chips


## [Unreleased]

* fix(ui): bottom sheets now share one background, `colorScheme.background`, so the drag handle no longer shows a different colour from the content (sdd-035)
* feat(ui): add `CestouModalBottomSheet` in `core:ui` (additive) and `ShareOptionsBottomSheet` gains an optional `modifier` (additive) (sdd-035)
* fix(chat): the native back button and the scrim now close the AI chat sheet while a conversation is active; before, the sheet stayed stuck on screen (sdd-035)
* fix(chat): the AI answer is no longer cancelled when the chat is closed; the turn runs on an application scope and the answer (or the error) is saved to the history. Reopening the chat waits for the pending answer, a chat without list or session now gets one before the first send, and signing out cancels pending turns (sdd-035)
* feat(chat): `AiChatViewModel` gains `@ChatBackgroundScope` and `ChatTurnTracker` constructor parameters (additive, internal wiring through Hilt) (sdd-035)
* fix(chat): the greeting stays pinned at the top of an empty chat instead of sliding down with the messages; the AI rating thumbs now sit inside the answer bubble, smaller and with the app's own icons instead of emoji (sdd-035)
* fix(chat): the AI chat now opens on the latest message instead of stopping in the middle of the conversation; the list is reversed so the newest message is always at the bottom and new messages keep it in view (sdd-035)
* feat(settings): add the optional monthly spending goal in Settings > Shopping; it is saved in the account (`users/{uid}/preferences/budget`, a private sub-collection, never the public `users/{uid}`) so it follows the user across devices (sdd-036)
* feat(shopping): add a Home card with how much of the monthly goal was spent by the purchases finished in the month (sdd-036)
* feat(cart): show a budget line under the list header (percent and amount left, or by how much it was exceeded), a monthly-goal line that projects this list into the month, and one-time alerts at 80% and 100%; kill switch `feat_budget_alerts_enabled` (sdd-036)
* feat(core): add `MonthlyGoalRepository`, `BudgetProgress`, `BudgetLevel` and `MonthlySpendingCalculator` in `core:domain` and `CestouBudgetProgress` in `core:ui` (additive); analytics `monthly_goal_set` and `budget_alert_shown` carry buckets, never amounts (sdd-036)
* fix(data): deleting the account also deletes `users/{uid}/preferences` (sdd-036)
* chore(firestore): `firestore.rules` proposal gains the private `users/{uid}/preferences/{id}` rule; the rules are still not deployed (AD-009) (sdd-036)
* feat(chat): irreversible AI actions (delete a list, delete several lists, clear purchased items) now open an approval card with Decline and Approve inside the chat; the action waits for the tap and, once approved, runs right away through the same dispatch (Pro gate, telemetry, errors). No answer in 2 minutes, or leaving the chat with the card open, counts as a refusal (sdd-037)
* feat(ai): the AI keeps working with the app out of sight: a short foreground service keeps the process alive while a request runs, and when the user is not looking at the chat a local notification shows the AI's own message and opens the conversation on tap; a pending approval also notifies. Only sent if notifications are allowed in the app (switch, permission and channel) (sdd-037)
* feat(navigation): new deeplink `cestou://chat/<sessionId>` opens an AI conversation; the AI notification tap uses it, and an already open chat is replaced instead of stacked. `AiChatLaunch` (`core:navigation`) builds and parses it (sdd-037)
* feat(app): ask for the notifications permission once per install, after sign-in (Android 13+); it also enables the shopping reminders for users who never granted it (sdd-037)
* feat(ai): `AiSession` swaps the per-turn confirmation members (`beginTurn`, `requestConfirmation`, `consumeConfirmation`, never released) for `pendingApproval`, `awaitApproval` and `resolveApproval`, with the new `ApprovalRequest` and `ApprovalDecision` models; `AgentAction` gains `confirmationSummary` (additive); analytics `ai_tool_confirmation_resolved` carries the decision, never arguments (sdd-037)
* feat(ai): `AgentAction.requiresConfirmation` (additive, default `false`); irreversible actions (`delete_shopping_list`, `delete_multi_shopping_list`, `clear_purchased_products`) are only executed after the user answers in a later message, and the attempt is reported as `ai_tool_confirmation_requested` (sdd-032, phase 0)
* feat(ai): `AiSession` gains `activeAction`, `setActiveAction`, `restoreHistory`, `beginTurn`, `requestConfirmation` and `consumeConfirmation`, plus the `AiHistoryTurn` model in `core:ai`. These are new abstract members of an interface whose only implementation is `AgentSession` (additive for consumers, source-breaking for any other implementer) (sdd-032, phase 0)
* feat(chat): reopening a saved conversation restores the AI memory, and the loading bubble shows what the AI is doing ("Creating your list…", "Searching…") in pt-BR, en and es; new `CestouAiLoader` in `core:ui`, also used by the photo analysis in products (additive)
* chore(infra): delete Realtime Database instance (legacy v1.x data, irrecoverable)
* feat(shopping): add History tab with purchases grouped by month, a trend card carousel and the purchases of the selected month (sdd-029)
* feat(shopping): add spending analysis screen with total cost per month, top categories ranking and the month's purchases, opened from History (sdd-031)
* feat(core): add optional `Shopping.finishedAt` (additive), stamped when a list is finished (finish sheet, quick-finish and AI agent) and cleared on reopen. Lists finished before this release have no `finishedAt` and appear in the month they were created, which may differ from the month of the purchase
* feat(navigation): add `History` and `SpendingInsights` routes
* feat(analytics): report `screen_view` from a single `ScreenTracker` using the screen's name and Composable class (`screen_class` used to be the ViewModel name); disable the automatic Activity `screen_view` (sdd-033)
* feat(analytics): add click, create/update/delete/move/toggle, session, retention, search, auth, subscription, settings and error events, plus `ui_action` for relevant controls (sdd-033)
* feat(analytics): add AI chat events (`ai_response_received` with latency, `ai_response_failed`, `ai_tool_executed`, `ai_tool_blocked_pro`, `ai_provider_fallback`, voice and trial); message content is never sent (sdd-033)
* feat(analytics): set `user_id` to the Firebase Auth UID and user properties `plan`, `ever_pro`, `ai_trial_used`, `account_age_bucket`, `is_tester`, `lists_bucket`, language, currency, theme, AI provider (no email or name) (sdd-033)
* feat(analytics): add `paywall_dismissed` (source and time on screen), `product_add_abandoned`, `tab_selected` and `back_pressed` (from/to screen), reported centrally; drop never-emitted `sheet_*`, `product_sorted` and `search_no_results` from the catalog (sdd-033)
* feat(analytics): `ai_response_received` now carries `provider`, `tool_calls` and `fallback_used`; `ai_provider_fallback` carries `from`; new `app_function_invoked` for system-assistant calls; `AiSession` gains `providerUsed`, `toolCallsThisTurn` and `fallbackUsedThisTurn` (additive) (sdd-033)
* feat(analytics): `AnalyticsTracker` gains `setCollectionEnabled(enabled)` and `isCollectionEnabled` (additive; the only implementation is `FirebaseAnalyticsTracker`); remote kill-switch `feat_analytics_ui_actions` drops only `ui_action` (sdd-033)
* fix(analytics): the Analytics opt-out is applied from the settings flow alone, no longer waiting for auth, subscription, trial and lists to emit; failure reasons never carry exception or billing messages (sdd-033)
* feat(settings): add the Analytics opt-out switch in Settings > Data, kept across "delete all data" (sdd-033)
* feat(navigation): `FeatureNavGraph.screenNames` (additive, default empty); `AppSettings.analyticsEnabled`, `SettingsRepository.updateAnalyticsEnabled` and `AuthenticatedUser.createdAt` (additive)

## [2.3.1] - 2026-11-05

* Enhance chat features with modal input, history, and search functionality (#267)

## [2.2.1] - 2026-10-16

* Merge pull request #206 from brunocarvalhs/develop
* Merge pull request #205 from brunocarvalhs/fix/Status.asException
* fix: detekt apontamentos
* fix(data): handle exceptions and log errors in flow observations
* build(deps): Bump kotlin from 2.4.20 to 2.4.21 (#200)
* build(deps): Bump gradle-wrapper from 9.8.0 to 9.8.1 (#201)
* build(deps): Bump org.jetbrains.kotlin:kotlin-reflect (#199)
* build(deps): Bump com.google.android.libraries.identity.googleid:googleid (#203)
* build(deps): Bump com.lemonappdev:konsist from 0.17.3 to 0.18.1 (#202)
* build(deps): Bump androidxCredentials from 1.6.0-beta01 to 1.7.0-alpha03 (#197)
* Merge pull request #204 from brunocarvalhs/ci/commitlint-ignore-dependabot
* ci: skip commitlint for dependabot bump commits
* Merge pull request #196 from brunocarvalhs/docs/rename-cestou
* chore: switch to proprietary license (all rights reserved)
* chore: add LICENSE
* chore(ci): update APK size baseline to 188627531 bytes


## [2.2.0] - 2026-10-13

* Merge pull request #194 from brunocarvalhs/develop
* Merge pull request #195 from brunocarvalhs/ci/commitlint-legacy-header
* ci(commitlint): exempt legacy 123-char header already in develop history
* chore(ci): update APK size baseline to 188627527 bytes
* Merge pull request #191 from brunocarvalhs/feat/wear-last-list
* Merge branch 'develop' into feat/wear-last-list
* Merge pull request #192 from brunocarvalhs/docs/github-pages-site
* Merge branch 'develop' into docs/github-pages-site
* Merge branch 'develop' into feat/wear-last-list
* Merge pull request #193 from brunocarvalhs/docs/rename-cestou
* docs: move the pipeline README out of .github so the repo shows the app README
* docs: rename the repository references to Cestou
* docs(site): point the site at the renamed Cestou repo
* docs(site): add landing page and changelog for GitHub Pages
* ci(build): rebase the APK size baseline commit onto the latest develop
* ci(codeql): give the CodeQL job its own 25 min timeout
* chore(ci): update APK size baseline to 188546091 bytes
* feat(wear): open the last list, mark and add items, and a tile for it
* Merge pull request #190 from brunocarvalhs/feat/wear-google-login
* feat(wear): sign the watch in to Firebase with a Google ID token from the phone
* Merge pull request #189 from brunocarvalhs/feat/auth-providers-flags
* Merge branch 'develop' into feat/auth-providers-flags
* Merge pull request #188 from brunocarvalhs/feat/shortcode-index
* Merge branch 'develop' into feat/shortcode-index
* Merge pull request #186 from brunocarvalhs/feat/web-account-deletion
* feat(shopping): resolve share codes through a shortCodes index
* build(auth): leave the Facebook SDK out until Facebook login is turned on
* Merge branch 'develop' into feat/web-account-deletion
* Merge pull request #187 from brunocarvalhs/fix/account-deletion-cleanup
* feat(auth): offer phone, Apple, Microsoft, Facebook and GitHub sign-in behind remote flags
* feat(remote-config): add per-provider login feature flag keys
* fix(settings): say what account deletion really deletes and keeps
* fix(firestore): allow self-leave and sole-member delete in proposed rules
* fix(data): delete list items and common products with their parent
* fix(settings): actually leave shared lists when deleting the account
* docs(legal): align web deletion page with what is actually deleted
* Merge branch 'develop' into feat/web-account-deletion
* Merge pull request #185 from brunocarvalhs/docs/lgpd-privacy-terms
* Merge branch 'develop' into docs/lgpd-privacy-terms
* Merge pull request #176 from brunocarvalhs/refactor/rename-classes
* test(products): fix import order after ProductForm rename
* Merge branch 'develop' into refactor/rename-classes
* Merge pull request #175 from brunocarvalhs/refactor/standardize-packages
* Merge branch 'develop' into refactor/standardize-packages
* Merge pull request #173 from brunocarvalhs/refactor/update-language-contract
* Merge remote-tracking branch 'origin/develop' into refactor/update-language-contract
* Merge pull request #172 from brunocarvalhs/refactor/chat-message-to-domain
* Merge branch 'develop' into refactor/chat-message-to-domain
* chore(ci): update APK size baseline to 188479475 bytes
* Merge pull request #171 from brunocarvalhs/refactor/firebase-wear-to-core-data
* Merge branch 'develop' into refactor/firebase-wear-to-core-data
* chore(ci): update APK size baseline to 188479467 bytes
* chore(ci): update APK size baseline to 188479471 bytes
* chore(ci): update APK size baseline to 188479467 bytes
* chore(ci): update APK size baseline to 188479471 bytes
* Merge branch 'develop' into feat/web-account-deletion
* Merge branch 'develop' into docs/lgpd-privacy-terms
* chore(ci): update APK size baseline to 188479467 bytes
* feat(legal): self-service account deletion on the web page
* docs(legal): rewrite privacy policy and terms for LGPD and CDC, add Spanish
* Merge pull request #174 from brunocarvalhs/chore/domain-drop-camera
* Merge branch 'develop' into chore/domain-drop-camera
* Merge pull request #178 from brunocarvalhs/chore/audit-batch-integration
* chore(ci): update APK size baseline to 188472080 bytes
* Merge branch 'develop' into chore/audit-batch-integration
* Merge pull request #184 from brunocarvalhs/fix/a11y-icon-descriptions
* Merge pull request #183 from brunocarvalhs/fix/auth-copy-neutral-mfa
* Merge pull request #182 from brunocarvalhs/chore/dedupe-share-strings
* Merge pull request #181 from brunocarvalhs/fix/currency-formatting
* Merge pull request #179 from brunocarvalhs/fix/account-deletion-reauth
* fix(a11y): add real content descriptions to cart and products icons
* fix(auth): neutral copy for MFA and shopping pt-BR strings
* chore(shopping): drop share strings duplicated in core:ui
* fix(shopping): format list budget with the selected currency
* fix(settings): require a recent login before deleting the account
* fix(integration): align layout tests with moved components and localized strings
* Merge branch 'test/layout-coverage-80-v2' into chore/audit-batch-integration
* style(test): satisfy detekt in new layout tests
* fix(cart): move remaining hardcoded UI literals to cart string resources
* test(wear): layout tests for Wear pairing, profile and shopping screens
* Merge branch 'refactor/product-usecase-contracts' into chore/audit-batch-integration
* Merge branch 'refactor/cart-ui-decouple-products' into chore/audit-batch-integration
* Merge branch 'style/magic-number-core-misc' into chore/audit-batch-integration
* Merge branch 'style/magic-number-cart-products-shopping' into chore/audit-batch-integration
* Merge branch 'fix/hardcoded-ui-strings' into chore/audit-batch-integration
* Merge branch 'test/core-billing-coverage' into chore/audit-batch-integration
* refactor(arch): move product use-case contracts to core/domain (AD-011)
* test(ui): layout tests for shared components and drag-and-drop
* refactor(ui): move Suggestions and ShareOptionsBottomSheet to core:ui
* refactor(cart): own its strings instead of importing feature.products.R
* test(settings): layout tests for sub-screens
* style: replace MagicNumber with named constants in core/ui, core/data, core/common, core/ai, feature/settings, feature/auth
* style: replace MagicNumber with named constants in cart, products, shopping
* test(products): layout tests for form, photo and scanner components
* fix: move hardcoded UI literals to string resources
* test(shopping): layout tests for forms, items, QR sheet and notifications
* test(cart): layout tests for cart and AI assistant components
* build(kover): add layout variant and koverVerifyLayout gate
* test(billing): cover PlayBillingSubscriptionRepository with JVM unit tests
* refactor: rename Manager classes and FormProduct by role
* refactor: standardize feature packages (data/mapper, navigation)
* build(domain): drop unused androidx.camera.core dependency
* refactor(settings): move UpdateLanguageUseCase to core:domain, drop auth -> settings
* refactor(chat): move ChatMessage to core:domain, drop cart -> chat
* refactor(core): move Firebase, App Check, Crashlytics and Wear impls to core:data
* Merge pull request #170 from brunocarvalhs/refactor/ai-agent-java-sources
* Merge branch 'develop' into refactor/ai-agent-java-sources
* Merge pull request #169 from brunocarvalhs/style/detekt-formatting
* Merge branch 'develop' into style/detekt-formatting
* Merge pull request #168 from brunocarvalhs/refactor/slim-core-common
* refactor(ai-agent): move sources from src/*/kotlin to src/*/java
* style: fix detekt formatting debt and prune stale baseline entries
* refactor(core): move AppException to core:domain, drop domain -> common
* Merge pull request #165 from brunocarvalhs/refactor/feature-nav-graph
* Merge branch 'develop' into refactor/feature-nav-graph
* Merge pull request #166 from brunocarvalhs/build/convention-plugins
* Merge branch 'develop' into build/convention-plugins
* Merge pull request #164 from brunocarvalhs/refactor/domain-without-android
* Merge branch 'develop' into refactor/domain-without-android
* Merge pull request #167 from brunocarvalhs/ci/comment-without-docker
* Merge branch 'develop' into refactor/feature-nav-graph
* Merge branch 'develop' into build/convention-plugins
* Merge branch 'develop' into ci/comment-without-docker
* chore(ci): update APK size baseline to 188454488 bytes
* ci: drop Docker-based actions that hit Docker Hub rate limits
* Merge branch 'develop' into refactor/domain-without-android
* Merge pull request #162 from brunocarvalhs/docs/architecture-audit
* Merge branch 'develop' into docs/architecture-audit
* Merge pull request #161 from brunocarvalhs/chore/untrack-ide-files
* Merge branch 'develop' into refactor/domain-without-android
* Merge remote-tracking branch 'origin/develop' into refactor/feature-nav-graph
* Merge remote-tracking branch 'origin/develop' into build/convention-plugins
* Merge branch 'develop' into chore/untrack-ide-files
* Merge pull request #163 from brunocarvalhs/test/architecture-rules
* Merge branch 'develop' into test/architecture-rules
* Merge pull request #160 from brunocarvalhs/chore/kover-billing-subscription
* build: convention plugins for Android library, Hilt and feature modules
* Merge remote-tracking branch 'origin/test/architecture-rules' into build/convention-plugins
* Merge branch 'develop' into chore/kover-billing-subscription
* Merge pull request #159 from brunocarvalhs/chore/remove-dead-product-code
* Merge branch 'develop' into chore/remove-dead-product-code
* Merge pull request #158 from brunocarvalhs/chore/remove-unused-module-deps
* refactor(navigation): rename FeatureInitializer to FeatureNavGraph, one class per feature
* refactor(products): analyze images by URI so the domain has no Bitmap
* refactor(domain): remove Android and FirebaseUI from domain layers
* docs(specs): count GoogleProviderUseCase in audit item 4
* test(architecture): one Konsist test with layer and coupling rules
* docs(specs): note core:billing coverage in the audit
* chore: stop tracking IDE-generated .idea files
* build(kover): measure core:billing and feature:subscription
* chore(products): remove dead UI, use cases and resources
* build: remove 26 unused module dependencies
* docs(specs): architecture audit with phased refactor plan
* Merge pull request #157 from brunocarvalhs/test/settings-ui-instrumented
* Merge branch 'develop' into test/settings-ui-instrumented
* chore(ci): update APK size baseline to 189117810 bytes
* ci(tests): don't let bash -e abort the zero-test guard on success
* ci(tests): run settings and core/ui UI tests, fail on zero tests
* test(settings): add instrumented UI tests for account deletion and contact
* Merge pull request #156 from brunocarvalhs/fix/play-account-deletion-page
* style(settings): fix import ordering in SettingsViewModelTest
* test(settings): cover support email and privacy copy disclosure
* docs(legal): disclose email sign-in in the privacy policy
* fix(settings): use the real support email address
* docs(legal): add public account deletion page for Play Data safety


## [2.1.2] - 2026-10-09

* Merge pull request #155 from brunocarvalhs/develop
* Merge remote-tracking branch 'origin/master' into develop
* Merge pull request #154 from brunocarvalhs/ci/play-changes-not-sent-for-review
* ci(release): upload to Play Console without sending for review


## [2.1.1] - 2026-10-08

* Merge pull request #152 from brunocarvalhs/develop
* Merge pull request #153 from brunocarvalhs/chore/feature-template-label
* chore(github): label feature issues with the existing enhancement label
* Merge pull request #151 from brunocarvalhs/ci/bump-version-on-master-merge
* ci(release): document that every master merge bumps, rollbacks included
* ci(release): bump versionName and versionCode together on merge into master
* Merge pull request #149 from brunocarvalhs/develop


## [2.1.0] - 2026-10-06

* Merge pull request #148 from brunocarvalhs/feat/g18-email-auth
* Merge branch 'develop' into feat/g18-email-auth
* fix(auth): start e-mail screens from LaunchedEffect, not remember
* feat(app): required-name gate and users/{uid} sync (AD-012)
* feat(auth): e-mail sign-in, sign-up, password reset and required-name step
* feat(ui): avatar with photo and initials fallback, form-ready text fields
* feat(core): add PersonNameValidator, saveProfile and updateDisplayName
* docs(g18): add e-mail/phone auth spec and roadmap entry
* build(deps): bump org.jetbrains.kotlinx:kover-gradle-plugin (#147)
* Merge pull request #146 from brunocarvalhs/feat/g10-share-shopping-boundary
* docs(g10): mark T4 done, tasks.md was missing its checkmarks
* fix(g10): renumber ShareShoppingUseCase decision from AD-010 to AD-011
* test(products): close PR3 with a full-suite green gate (AD-010)
* chore(products): confirm no build.gradle.kts change needed (AD-010)
* refactor(products): wire ProductReader and ShareShoppingUseCase ports
* feat(core-domain): add ProductReader and ShareShoppingUseCase ports
* build(deps): bump kotlin from 2.4.10 to 2.4.20 (#124)
* Merge pull request #144 from brunocarvalhs/feat/g10-settings-repository
* fix(g10): resolve Detekt violations introduced by T1's settings move
* fix(app): reorder MainViewModelTest imports for Detekt ImportOrdering
* feat(core): promote SettingsRepository to core/domain and core/data
* chore(ci): update APK size baseline to 188779306 bytes
* Merge pull request #143 from brunocarvalhs/fix/remove-dead-email-phone-auth
* Merge pull request #145 from brunocarvalhs/feat/g10-scanner-core-ui
* refactor(core-ui): move scanner CameraPreview/QRCodeOverlay to core/ui
* fix(auth): remove dead Phone auth UI code, symmetric with Email
* fix(auth): remove dead Email/Phone auth UI code
* Merge pull request #142 from brunocarvalhs/docs/g10-sdd-baseline
* docs(g10): land canonical SDD baseline (AD-010/AD-011)
* build(deps): bump androidx.wear.compose:compose-navigation (#140)
* build(deps): bump gradle-wrapper from 9.7.1 to 9.8.0 (#137)
* build(deps): bump androidx.work:work-runtime-ktx from 2.10.1 to 2.12.0 (#141)
* build(deps): bump androidx.navigation:navigation-compose (#138)
* build(deps): bump androidx.core:core-ktx from 1.19.0 to 1.19.1 (#139)
* build(deps): bump wearCompose from 1.6.2 to 1.7.0 (#136)
* chore(ci): update APK size baseline to 188339914 bytes
* Merge pull request #134 from brunocarvalhs/feature/pro-subscription
* fix(wear): provide a stub SubscriptionRepository so :wear's Hilt graph compiles
* feat(subscription): show a Pro benefits list on the Paywall
* fix(ai): free-trial write could be lost if the chat screen closed quickly
* fix(ai): two real OpenRouter request bugs causing intermittent chat failures
* fix(chat): auto-scroll and banner color regressions
* fix(ai): default to OpenRouter instead of native Gemini SDK
* feat(subscription): gate list sharing, QR invites, and Wear pairing behind Pro
* feat(ai): gate the AI chat behind a 1-free-message Pro trial
* Merge remote-tracking branch 'origin/feat/subscription-paywall-ai-gate' into feature/pro-subscription
* feat(subscription): paywall UI + purchase flow (AD-010)
* feat(profile): collapse settings into a gear icon, add subscription card
* fix(billing): declare one-time-product pending-purchase support
* feat(ai): gate Pro-only agent actions at the dispatch chokepoint (AD-010)
* Merge pull request #132 from brunocarvalhs/feat/core-billing-entitlement-contract
* fix(billing): fix real compile errors CI caught in PR #132
* feat(billing): entitlement contract + Play Billing repo + Paywall route (AD-010)
* fix(deeplink): fill in the real app signing SHA-256 in assetlinks.json
* chore(ci): update APK size baseline to 187679998 bytes
* fix(deeplink): move invite App Links off the dead cestou.app host
* fix(legal): host Privacy Policy / Terms on Firebase Hosting
* build(deps): bump org.jetbrains.kotlinx:kover-gradle-plugin (#128)
* build(deps): bump com.squareup.okhttp3:okhttp from 5.4.0 to 5.5.0 (#127)
* build(deps): bump com.google.zxing:core from 3.5.3 to 3.5.4 (#126)
* build(deps): bump com.google.devtools.ksp from 2.3.5 to 2.3.12 (#125)
* build(deps): bump agp from 9.4.0 to 9.4.1 (#122)
* build(deps): bump androidx.navigation:navigation-compose (#123)
* Merge pull request #120 from brunocarvalhs/develop


## [2.0.1] - 2026-09-22

* Merge pull request #119 from brunocarvalhs/fix/route-type-r8-keep
* Merge branch 'develop' into fix/route-type-r8-keep
* fix(release): keep RouteType enum from R8 to fix nav crash in 2.0.0
* Merge pull request #112 from brunocarvalhs/docs/beta-feedback-triage-g17
* Merge branch 'develop' into docs/beta-feedback-triage-g17
* Merge pull request #117 from brunocarvalhs/ci/version-skip-doc-ci-only
* Merge branch 'develop' into docs/beta-feedback-triage-g17
* Merge branch 'develop' into ci/version-skip-doc-ci-only
* Merge pull request #118 from brunocarvalhs/develop
* Merge remote-tracking branch 'origin/develop' into ci/version-skip-doc-ci-only
* ci(release): widen no-bump types to match the Angular/semantic-release preset
* ci(release): skip version bump when only doc/ci commits landed
* docs(pm): triage first two Play Console beta feedback comments


## [2.0.0] - 2026-09-21

* Merge pull request #115 from brunocarvalhs/fix/release-user-fraction-escaping
* fix(release): remove broken quote-escaping in the user_fraction read
* Merge pull request #114 from brunocarvalhs/chore/sync-master-with-develop-2
* Merge pull request #113 from brunocarvalhs/fix/release-user-fraction
* fix(release): pass userFraction to the Google Play upload step
* Merge pull request #110 from brunocarvalhs/chore/sync-master-with-develop
* chore: bring PR #111 (docs/store assets) into the master-sync branch
* Merge pull request #111 from brunocarvalhs/docs/sync-specs-and-store-assets
* docs(sdd): sync .specs/, CHANGELOG and README with actual project state
* chore(store): add pt-BR/en-US/es-ES screenshots and release notes
* chore: sync master into develop history
* chore(ci): update APK size baseline to 187516134 bytes
* Merge pull request #109 from brunocarvalhs/feature/compose-previews-responsive-wear
* fix(test): update WelcomeScreen/ViewModel tests for the new constructor and legal notice
* fix(lint): satisfy detekt Filename and UnusedPrivateMember rules
* feat: ajuste de layout e mensagens
* feat(ui): add responsive mobile previews and Wear OS previews to all screens
* chore(ci): update APK size baseline to 187450022 bytes
* Merge pull request #108 from brunocarvalhs/claude/pipeline-review-merge-8qh8yr
* fix(security): install Play Integrity App Check provider in release builds
* chore(ci): update APK size baseline to 187433606 bytes
* Merge pull request #107 from brunocarvalhs/claude/pipeline-review-merge-8qh8yr
* fix(shopping): sort imports in ShoppingGraph to satisfy detekt
* feat(shopping): encode invite QR codes and shares as deep links
* fix(release): sign release builds and stop tracking the keystore
* chore(ci): update APK size baseline to 187433634 bytes
* Merge pull request #87 from brunocarvalhs/fix/welcome-screen-language-and-theme
* fix(settings): correct SettingsRepository import in unit tests
* chore(ci): update APK size baseline to 186776521 bytes
* Merge remote-tracking branch 'origin/develop' into fix/welcome-screen-language-and-theme
* fix(auth): stop asserting on the gated sign-in action in WelcomeScreenTest
* Merge pull request #86 from brunocarvalhs/design/welcome-login-hero-image
* Merge pull request #104 from brunocarvalhs/dependabot/gradle/com.firebaseui-firebase-ui-auth-10.0.0-beta05
* Merge pull request #88 from brunocarvalhs/chore/untrack-google-services-json
* fix(auth): wait for the actions sheet to compose before asserting
* fix(settings): fix import ordering in DeleteAccountUseCaseTest
* fix(auth): wrap long lines in CustomMethodPickerLayout for detekt
* Merge remote-tracking branch 'origin/develop' into design/welcome-login-hero-image
* fix(auth): adapt to firebase-ui-auth 10.0.0-beta05 breaking API changes
* Merge remote-tracking branch 'origin/develop' into dependabot/gradle/com.firebaseui-firebase-ui-auth-10.0.0-beta05
* Merge remote-tracking branch 'origin/develop' into chore/untrack-google-services-json
* Merge pull request #97 from brunocarvalhs/dependabot/github_actions/dependabot/fetch-metadata-3
* fix(auth): resolve detekt and test failures in welcome screen redesign
* Merge remote-tracking branch 'origin/develop' into fix/welcome-screen-language-and-theme
* Merge branch 'develop' into design/welcome-login-hero-image
* build(deps): bump com.firebaseui:firebase-ui-auth
* build(deps): bump org.jetbrains.kotlin:kotlin-reflect (#100)
* build(deps): bump androidx.room:room-ktx from 2.8.4 to 2.8.5 (#99)
* build(deps): bump androidx.room:room-runtime from 2.8.4 to 2.8.5 (#102)
* build(deps): bump androidx.compose:compose-bom (#105)
* build(deps): bump com.google.firebase:firebase-bom (#103)
* build(deps): bump gradle-wrapper from 9.6.1 to 9.7.1 (#95)
* build(deps): bump org.jetbrains.kotlinx:kotlinx-serialization-json (#101)
* build(deps): bump androidx.room:room-compiler from 2.8.4 to 2.8.5 (#98)
* build(deps): bump org.robolectric:robolectric from 4.16.1 to 4.17 (#96)
* build(deps): bump dependabot/fetch-metadata from 2 to 3
* Merge pull request #89 from brunocarvalhs/fix/remove-dead-firebase-buildconfig-fields
* chore(ci): update APK size baseline to 184924393 bytes
* Merge branch 'develop' into design/welcome-login-hero-image
* Merge branch 'develop' into fix/remove-dead-firebase-buildconfig-fields
* Merge pull request #94 from brunocarvalhs/fix/logout-stale-synced-id-race
* fix(ci): resolve real Detekt violations surfaced by the setup-android fix
* fix(ci): relax commitlint header-max-length to 120
* fix(ci): allow debug as a commitlint type
* fix(ci): replace flaky android-actions/setup-android with direct license acceptance
* Merge pull request #93 from brunocarvalhs/feature/ai-chat-fab
* Merge pull request #92 from brunocarvalhs/feature/product-category-picker
* Merge pull request #90 from brunocarvalhs/feature/ai-chat-fab
* feat(products): add smart category picker to Add/Edit Product, collapsible category headers
* Merge pull request #91 from brunocarvalhs/fix/cart-categorization-and-edit-list
* fix(cart): respect categorization toggle and fix broken Edit List action
* feat(chat): add AI chat entry point via FAB, WhatsApp-style UI, and fix broken OpenRouter tool calling
* feat: removendo chat de IA
* feat: shopping item adaptado
* refactor(nav): declare route protection via a RouteProtocol contract
* fix(nav): add a continuous guard against protected routes while signed out
* debug(nav): log Activity lifecycle to test the recreation hypothesis
* debug(auth): add trace logging around sign-out and back-stack changes
* fix(nav): stop NavHost from reacting to isAuthenticated after first frame
* fix(nav): clear the entire back stack on sign-out, not just push Welcome
* fix(auth): close race that lets sign-out enter the app with no user data
* fix(build): drop dead Firebase keys from .env.example
* chore: stop tracking google-services.json
* chore: stop tracking google-services.json
* fix(auth): localize sign-in terms text and provider icons
* feat(auth): redesign welcome screen with language picker and theme fixes
* feat(auth): redesenhar tela de welcome/login com logomarca própria
* build(deps): bump marocchino/sticky-pull-request-comment from 2 to 3 (#61)
* chore(ci): update APK size baseline to 183219553 bytes
* fix(shopping): persist list position on drag-reorder (#67)
* Merge pull request #85 from brunocarvalhs/docs/quality-agent-fix
* Merge branch 'develop' into docs/quality-agent-fix
* build(deps): bump org.robolectric:robolectric from 4.16 to 4.16.1 (#57)
* Merge branch 'develop' into docs/quality-agent-fix
* build(deps): bump com.squareup.okhttp3:logging-interceptor (#52)
* Merge branch 'develop' into docs/quality-agent-fix
* docs(firestore): propose real security rules for every collection (G5) — PROPOSAL, do not deploy from CI (#84)
* docs(sdd): fix android-engineer-quality Maestro handoff that never landed
* build(deps): bump androidx.appcompat:appcompat from 1.7.0 to 1.8.0 (#63)
* ci: auto-merge dependabot PRs for patch/minor updates (#66)
* build(deps): bump actions/setup-node from 4 to 7 (#62)
* build(deps): bump actions/checkout from 4 to 7 (#59)
* build(deps): bump agp from 9.1.1 to 9.4.0 (#56)
* build(deps): bump hiltWork from 1.2.0 to 1.4.0 (#54)
* build(deps): bump androidx.hilt:hilt-navigation-compose (#53)
* build(deps): bump softprops/action-gh-release from 1 to 3 (#51)
* build(deps): bump actions/download-artifact from 4 to 8 (#50)
* build(deps): bump actions/upload-artifact from 4 to 7 (#49)
* Merge pull request #83 from brunocarvalhs/fix/wire-legal-urls
* Merge branch 'develop' into fix/wire-legal-urls
* Merge pull request #81 from brunocarvalhs/docs/beta-readiness-recheck
* Merge branch 'develop' into fix/wire-legal-urls
* Merge branch 'develop' into docs/beta-readiness-recheck
* chore(ci): update APK size baseline to 181662624 bytes
* fix(legal): wire hosted Privacy Policy / Terms of Use URLs (G3)
* Merge branch 'develop' into docs/beta-readiness-recheck
* Merge pull request #82 from brunocarvalhs/fix/openrouter-key-remote-config
* fix(ai-agent): read OpenRouter API key from Remote Config with BuildConfig fallback
* Merge branch 'develop' into docs/beta-readiness-recheck
* docs(sdd): re-check beta readiness against develop
* Merge pull request #80 from brunocarvalhs/docs/wear-qa-agent
* Merge branch 'develop' into docs/wear-qa-agent
* Merge pull request #79 from brunocarvalhs/fix/profile-observe-emission
* Merge branch 'develop' into docs/wear-qa-agent
* Merge branch 'develop' into fix/profile-observe-emission
* Merge pull request #78 from brunocarvalhs/fix/cart-observe-collector-leak
* Merge branch 'develop' into docs/wear-qa-agent
* Merge branch 'develop' into fix/profile-observe-emission
* Merge branch 'develop' into fix/cart-observe-collector-leak
* Merge pull request #76 from brunocarvalhs/docs/wear-agent
* docs(sdd): add Wear OS Maestro QA specialist subagent front
* fix(profile): reconcile Firestore profile emission into ProfileViewModel state
* fix(cart): use flatMapLatest to stop CartViewModel leaking product collectors
* Merge branch 'develop' into docs/wear-agent
* Merge pull request #77 from brunocarvalhs/fix/product-search-debounce
* fix(products): debounce product search and cancel stale requests (G16)
* docs(sdd): add Wear OS specialist subagent front
* chore(ci): update APK size baseline to 181646240 bytes
* Merge pull request #65 from brunocarvalhs/ci/fix-develop-protection-token
* Merge branch 'develop' into ci/fix-develop-protection-token
* Merge pull request #72 from brunocarvalhs/test/jacoco-coverage-baseline
* Merge branch 'develop' into test/jacoco-coverage-baseline
* Merge pull request #71 from brunocarvalhs/feat/beta-analytics-instrumentation
* Merge remote-tracking branch 'origin/develop' into feat/beta-analytics-instrumentation
* Merge branch 'develop' into test/jacoco-coverage-baseline
* Merge pull request #73 from brunocarvalhs/fix/qr-join-scan-debounce
* Merge branch 'develop' into test/jacoco-coverage-baseline
* Merge branch 'develop' into fix/qr-join-scan-debounce
* Merge pull request #69 from brunocarvalhs/fix/gemini-key-remote-config
* Merge branch 'develop' into fix/qr-join-scan-debounce
* Merge branch 'develop' into test/jacoco-coverage-baseline
* Merge branch 'develop' into feat/beta-analytics-instrumentation
* Merge branch 'develop' into fix/gemini-key-remote-config
* ci: run feature/products' new androidTest suite in CI
* docs: document the G11 androidTest addition in the coverage baseline
* test(products): add real-device androidTest regression for G11 (camera executor leak)
* fix(shopping): extract magic number in debounce regression test
* fix(products): wrap long match assertion to satisfy Detekt MaximumLineLength
* fix(analytics): satisfy Detekt ImportOrdering in touched files
* Merge pull request #70 from brunocarvalhs/docs/beta-launch-planning
* fix(ai): extract test stub helpers to file scope to satisfy Detekt
* fix(shopping): debounce QR-code join scans (G13)
* test: measure real Kover baseline, cover zero-tested domain/data paths
* docs(sdd): add architecture and release-engineering subagent fronts
* fix(ai): read Gemini API key from Remote Config with BuildConfig fallback
* docs(analytics): correct BarcodeAnalyzer dead-code claim in ANALYTICS-PLAN
* docs(sdd): beta launch team, priority, analytics, KPIs and task queue
* feat(analytics): instrument beta funnel gaps and document watch plan
* Merge branch 'develop' into ci/fix-develop-protection-token
* Merge pull request #68 from brunocarvalhs/claude/app-launch-action-plan-y614t5
* fix(products): shut down scanner camera executor, log bug audit
* docs(sdd): refresh launch roadmap and fix chat settings a11y gap
* Merge branch 'develop' into ci/fix-develop-protection-token
* Merge pull request #48 from brunocarvalhs/dependabot/gradle/com.google.firebase.crashlytics-3.0.8
* fix(ci): use admin token for direct pushes to now-protected develop
* build(deps): bump com.google.firebase.crashlytics from 3.0.7 to 3.0.8
* Merge pull request #47 from brunocarvalhs/ci/restructure-pipeline-stages
* fix(ci): real-run failures from the pipeline rebuild
* ci: rebuild pipeline around Git Flow, security gates, and full config-driven step names
* ci: group build+deploy by target (app/wear), not by variant
* Merge pull request #46 from brunocarvalhs/ci/group-build-by-variant
* ci: group build+deploy by variant (debug/release), not by target
* Merge pull request #45 from brunocarvalhs/ci/consolidate-build-deploy-jobs
* ci: merge build and deploy-firebase into one job per target/variant
* Merge pull request #44 from brunocarvalhs/fix/app-firebase-app-id
* fix(ci): set app's Firebase app_id explicitly instead of relying on a secret
* Merge pull request #43 from brunocarvalhs/fix/wear-standalone-pairing
* fix(wear): give wear its own applicationId and standalone pairing protocol
* Merge pull request #42 from brunocarvalhs/fix/build-matrix-fail-fast
* fix(ci): don't cancel other build/deploy matrix jobs when one fails
* Merge pull request #41 from brunocarvalhs/fix/wear-firebase-app-id
* fix(ci): stop overriding wear's Firebase app_id with the wrong app
* Merge pull request #40 from brunocarvalhs/ci/multi-target-build-matrix
* Revert "ci: consume brunocarvalhs/mobile-ci-pipeline@v1 instead of local pipeline logic"
* ci: retrigger to test mobile-ci-pipeline access
* ci: consume brunocarvalhs/mobile-ci-pipeline@v1 instead of local pipeline logic
* ci: make pipeline-config.yaml the single source of truth for build targets and checks
* Merge pull request #39 from brunocarvalhs/fix/remove-anonymous-login
* fix: remove anonymous login and stop faking profile identity
* Merge pull request #37 from brunocarvalhs/feat/iaa-quick-add
* Merge pull request #36 from brunocarvalhs/feat/iaa-duplicate-warning
* Merge pull request #35 from brunocarvalhs/feat/iaa-attribution-ui
* Merge pull request #38 from brunocarvalhs/feat/iaa-write-points
* Merge pull request #33 from brunocarvalhs/feat/iaa-history-model
* fix(core-ui): extract Detekt MagicNumber literals in UserAvatars
* fix(products): satisfy Detekt in PR5 (ImportOrdering, line length, TooManyFunctions)
* Merge branch 'feat/iaa-duplicate-warning' into feat/iaa-quick-add
* fix(products): satisfy Detekt ImportOrdering in ProductDuplicateCheckUseCase
* Merge branch 'feat/iaa-write-points' into feat/iaa-duplicate-warning
* Merge branch 'feat/iaa-write-points' into feat/iaa-attribution-ui
* fix(cart): satisfy Detekt (ImportOrdering, MagicNumber, TooManyFunctions)
* fix(cart): satisfy Detekt ImportOrdering in EditItemViewModel/ConfirmItemViewModel
* Merge branch 'feat/iaa-write-points' into feat/iaa-attribution-ui
* Merge branch 'feat/iaa-history-model' into feat/iaa-write-points
* fix(products): extract Detekt MagicNumber timestamp literals in tests
* fix(products): 4 correctness issues from item-add-authorship review
* Merge branch 'feat/iaa-write-points' into feat/iaa-quick-add
* fix(cart): hide attribution avatar for products with no history
* Merge branch 'feat/iaa-write-points' into feat/iaa-attribution-ui
* Merge branch 'feat/iaa-history-model' into feat/iaa-write-points
* fix(products): parse malformed Product.history entries defensively
* Merge branch 'feat/iaa-duplicate-warning' into feat/iaa-quick-add
* feat(products): add Quick Add as the default item entry point (PR5)
* feat(cart,shopping): attribution avatars on item rows + history sheet (PR3)
* feat(products): warn on duplicate active items in the AI add path
* feat(products,cart): wire the three history write points (ADDED/EDITED/PURCHASED)
* feat(products): add Product.history for item add/edit/purchase attribution
* docs: add item-add-authorship spec/design/tasks and persona action plan
* Merge pull request #32 from brunocarvalhs/docs/customer-personas
* docs: add customer-personas skill with real-situation personas
* ci: simplify Firebase App Distribution by removing optional parameters and validations
* Merge pull request #30 from brunocarvalhs/feat/new-layout
* fix: deleteAccount still called the pre-StorageService dataStore API
* fix: restore core/analytics/build.gradle.kts corrupted by a git rename-detection glitch during the merge
* Merge remote-tracking branch 'origin/develop' into feat/new-layout
* Merge pull request #15 from brunocarvalhs/feat/shopping-reminder-notifications
* Merge pull request #14 from brunocarvalhs/feat/shared-storage-service
* Merge pull request #20 from brunocarvalhs/feat/shopping-list-notifications
* fix: exclude ShoppingReminderScheduler/Worker from the coverage gate
* Merge pull request #18 from brunocarvalhs/feat/account-deletion
* Merge remote-tracking branch 'origin/feat/new-layout' into feat/shared-storage-service
* fix: correct import ordering in ShoppingJoinUseCase (Detekt)
* test: add unit tests for DataStoreStorageService to fix the coverage gate
* Merge remote-tracking branch 'origin/feat/new-layout' into feat/account-deletion
* Merge pull request #16 from brunocarvalhs/test/maestro-regression-suite
* fix: update SettingsRepositoryImplTest for the new reminderScheduler dependency
* Merge pull request #21 from brunocarvalhs/docs/hosted-privacy-terms
* Merge pull request #19 from brunocarvalhs/chore/remove-dead-social-auth-stubs
* Merge pull request #22 from brunocarvalhs/docs/store-listing-assets
* Merge pull request #17 from brunocarvalhs/docs/mvp-roadmap
* Merge pull request #31 from brunocarvalhs/feat/shopping-list-reliable-refresh
* fix: correct import ordering in FinishPurchaseViewModel (Detekt)
* fix: extract magic numbers in ShoppingReminderScheduler and add wear POST_NOTIFICATIONS permission
* Merge remote-tracking branch 'origin/feat/new-layout' into feat/account-deletion
* Merge remote-tracking branch 'origin/feat/new-layout' into feat/shared-storage-service
* Merge branch 'feat/new-layout' into docs/store-listing-assets
* Merge branch 'feat/new-layout' into docs/hosted-privacy-terms
* Merge branch 'feat/new-layout' into feat/shopping-list-notifications
* Merge branch 'feat/new-layout' into chore/remove-dead-social-auth-stubs
* Merge branch 'feat/new-layout' into docs/mvp-roadmap
* Merge branch 'feat/new-layout' into test/maestro-regression-suite
* Merge branch 'feat/new-layout' into feat/shopping-reminder-notifications
* Merge pull request #28 from brunocarvalhs/feat/shopping-emoji-picker
* Merge pull request #29 from brunocarvalhs/fix/cart-detail-header-real-data
* Merge pull request #27 from brunocarvalhs/feat/shopping-list-reliable-refresh
* Merge pull request #26 from brunocarvalhs/fix/firestore-shoppingmodel-serializable
* Merge pull request #25 from brunocarvalhs/fix/surface-create-shopping-errors
* Merge remote-tracking branch 'origin/feat/new-layout' into HEAD
* Merge pull request #23 from brunocarvalhs/fix/bottom-nav-fixed-no-flicker
* Merge remote-tracking branch 'origin/feat/new-layout' into HEAD
* Merge pull request #24 from brunocarvalhs/fix/cart-bottombar-nav-inset
* fix: cart detail header shows the real shopping description and emoji
* feat: let users pick an emoji when creating a shopping list
* fix: import ordering in ShoppingScreen (Detekt)
* fix: import ordering in CestouBottomNavigation (Detekt)
* fix: pre-existing Lint errors blocking CI (translations, manifest, locale)
* fix: refresh shopping list reliably on resume and pull-to-refresh
* fix: shopping lists silently vanishing due to missing @Serializable
* fix: pre-existing Lint errors blocking CI (translations, manifest, locale)
* fix: pre-existing Lint errors blocking CI (translations, manifest, locale)
* fix: pre-existing Lint errors blocking CI (translations, manifest, locale)
* build: exclude more framework-entry-point wiring from the Kover gate
* test: add coverage for NetworkManager, FirebaseFirestoreManager, NetworkLogger
* test: add coverage for PairingViewModel and ShoppingDetailViewModel (wear)
* test: add coverage for feature/products data layer
* build: extend Kover exclude filter to non-unit-testable framework wrappers
* test: add coverage for ai-agent service and core/ui utils/entity/dragdrop
* test: add coverage for ShoppingRepositoryImpl and SettingsRepositoryImpl
* build: exclude more framework-entry-point wiring from the Kover gate
* build: exclude more framework-entry-point wiring from the Kover gate
* test: add coverage for NetworkManager, FirebaseFirestoreManager, NetworkLogger
* test: add coverage for NetworkManager, FirebaseFirestoreManager, NetworkLogger
* test: add coverage for PairingViewModel and ShoppingDetailViewModel (wear)
* test: add coverage for PairingViewModel and ShoppingDetailViewModel (wear)
* test: add coverage for feature/products data layer
* test: add coverage for feature/products data layer
* build: extend Kover exclude filter to non-unit-testable framework wrappers
* build: extend Kover exclude filter to non-unit-testable framework wrappers
* test: add coverage for ai-agent service and core/ui utils/entity/dragdrop
* test: add coverage for ai-agent service and core/ui utils/entity/dragdrop
* test: add coverage for ShoppingRepositoryImpl and SettingsRepositoryImpl
* test: add coverage for ShoppingRepositoryImpl and SettingsRepositoryImpl
* build: exclude more framework-entry-point wiring from the Kover gate
* test: add coverage for NetworkManager, FirebaseFirestoreManager, NetworkLogger
* test: add coverage for PairingViewModel and ShoppingDetailViewModel (wear)
* test: add coverage for feature/products data layer
* build: extend Kover exclude filter to non-unit-testable framework wrappers
* test: add coverage for ai-agent service and core/ui utils/entity/dragdrop
* test: add coverage for ShoppingRepositoryImpl and SettingsRepositoryImpl
* chore: trigger CI
* chore: trigger CI
* chore: trigger CI
* fix: use LocalLocale instead of Locale.getDefault() in CestouCategoryHeader
* fix: use LocalLocale instead of Locale.getDefault() in CestouCategoryHeader
* fix: use LocalLocale instead of Locale.getDefault() in CestouCategoryHeader
* fix: use LocalLocale instead of Locale.getDefault() in CestouCategoryHeader
* ci: provision wear/google-services.json in CI setup
* ci: provision wear/google-services.json in CI setup
* ci: provision wear/google-services.json in CI setup
* ci: provision wear/google-services.json in CI setup
* fix: surface shopping list creation failures instead of failing silently
* fix: reserve system navigation bar inset in cart bottom bar
* fix: keep bottom nav mounted and stop it flickering across navigation
* docs: mark Phase 0-2 roadmap items done with their PR numbers
* docs: draft Play Store listing descriptions (en/pt-BR/es)
* docs: draft hosted Privacy Policy and Terms of Use pages
* feat: notify other list members on join and finish
* chore: remove dead Google/Apple sign-in stubs
* feat: add in-app account and data deletion
* docs: add MVP roadmap with gap list and phased plan
* test: add a modular Maestro regression suite
* feat: implement the shopping reminder notification
* feat: add shared StorageService and migrate core:auth to it
* test: adiciona testes de arquitetura Konsist por módulo
* refactor: flatten feature package structures and centralize navigation routes
* feat: refactor navigation routes and implement Wear OS shopping detail
* feat: vinculo de relogio com a conta
* feat: rotas globais
* feat: rota de compartilhar com usuario
* feat: limpando funções não utilizadas
* feat: removendo unidade de medida
* feat: suporte a wear
* feat: suporte a wear
* feat: suporte a wear
* refactor: removendo parte de unit dos produtos
* feat: refatorando products
* feat: refatorando products
* feat: aumento de cobertura de testes
* feat: remote config e analytics
* feat: remote config
* feat: implementando AppFuctions
* ci: preview implementado
* ci: preview implementado
* feat: criando preview do app
* feat: modularizando as funcionalidades
* chore: fix .gitignore to cover module build dirs and stop tracking build artifacts
* feat: modularizando as funcionalidades
* feat: modularizando as funcionalidades
* feat: modularizando as funcionalidades
* feat: modularizando as funcionalidades
* feat: modularizando as funcionalidades
* feat: modularizando as funcionalidades
* feat: modularizando as funcionalidades
* feat: ajustando o layout para lista de cart
* feat: recriando tela nova
* feat: recriando tela nova
* feat: recriando tela nova
* feat: new layout abordagem
* ci: improve Firebase App Distribution reliability and fix notification logic
* ci: improve Firebase App Distribution reliability and fix notification logic
* ci: rename CONFIG.md to README.md and update artifact names in pipeline config
* ci: rename CONFIG.md to README.md and update artifact names in pipeline config
* ci: simplify yq quoting syntax in github workflows
* ci: simplify yq quoting syntax in github workflows
* ci: update actions versions to v4 and fix yq selectors for hyphenated keys
* ci: update actions versions to v4 and fix yq selectors for hyphenated keys
* ci: implement configurable Java distribution and enhanced Firebase App Distribution
* ci: implement configurable Java distribution and enhanced Firebase App Distribution
* ci: centralizando configuração do pipeline e modernizando templates do repositório
* ci: centralizando configuração do pipeline e modernizando templates do repositório
* ci: refactor pipeline configuration and update GitHub workflows
* ci: refactor pipeline configuration and update GitHub workflows
* ci: migrando autenticação do Firebase App Distribution para Service Account
* ci: migrando autenticação do Firebase App Distribution para Service Account
* ci: update Firebase deployment to use service account credentials
* ci: update Firebase deployment to use service account credentials
* chore: ignore .artifacts directory
* chore: ignore .artifacts directory
* Merge pull request #13 from brunocarvalhs/new-app
* Merge pull request #13 from brunocarvalhs/new-app
* ci: update pipeline configuration and add release keystore
* ci: update pipeline configuration and add release keystore
* Merge pull request #12 from brunocarvalhs/new-app
* Merge pull request #12 from brunocarvalhs/new-app
* test: atualiza ShoppingCreateUseCaseTest com dependência de Context
* test: atualiza ShoppingCreateUseCaseTest com dependência de Context
* feat: implementa internacionalização e refatora filtros de listas de compras
* feat: implementa internacionalização e refatora filtros de listas de compras
* feat: adiciona traduções para ações comuns e descrições de conteúdo em espanhol e português
* feat: adiciona traduções para ações comuns e descrições de conteúdo em espanhol e português
* refactor: improve shopping feature architecture and code consistency
* refactor: improve shopping feature architecture and code consistency
* refactor: migra para jakarta.inject e refatora telas de configurações
* refactor: migra para jakarta.inject e refatora telas de configurações
* refactor: modularize startup initializers and optimize feature architectures
* refactor: modularize startup initializers and optimize feature architectures
* test: refatorando ShoppingMapperTest para utilizar constantes
* test: refatorando ShoppingMapperTest para utilizar constantes
* ci: remove workspace artifacts and perform setup in individual jobs
* ci: remove workspace artifacts and perform setup in individual jobs
* ci: remove workspace artifacts and perform setup in individual jobs
* ci: remove workspace artifacts and perform setup in individual jobs
* refactor: centralize CI/CD configuration and standardize setup environment
* refactor: centralize CI/CD configuration and standardize setup environment
* Revert "ci: consolidate CI workflows and implement DangerJS report parsing"
* Revert "ci: consolidate CI workflows and implement DangerJS report parsing"
* Revert "feat: centralize CI/CD configuration and implement agnostic pipeline framework"
* Revert "feat: centralize CI/CD configuration and implement agnostic pipeline framework"
* feat: centralize CI/CD configuration and implement agnostic pipeline framework
* feat: centralize CI/CD configuration and implement agnostic pipeline framework
* ci: consolidate CI workflows and implement DangerJS report parsing
* ci: consolidate CI workflows and implement DangerJS report parsing
* chore: adiciona logs de sucesso na execução dos steps do Danger
* chore: adiciona logs de sucesso na execução dos steps do Danger
* feat: aprimora automação do Danger JS e refatora verificações
* feat: aprimora automação do Danger JS e refatora verificações
* test: implementando testes unitários e configurando suporte a .env no CI
* test: implementando testes unitários e configurando suporte a .env no CI
* Merge remote-tracking branch 'origin/new-app' into new-app
* Merge remote-tracking branch 'origin/new-app' into new-app
* BREAKING CHANGE: new app
* BREAKING CHANGE: new app
* new app
* new app
* doc: removendo impeditivo de envio para versão interna
* Merge pull request #10 from brunocarvalhs/fix/shared_cart
* feat: nova estrutura de dangerfile
* Revert "feat: incluindo novos steps de qualidade no dangerfile.js"
* feat: incluindo novos steps de qualidade no dangerfile.js
* fix: corrigindo modulação do dangerfile.js
* fix: corrigindo modulação do dangerfile.js
* fix: revertendo problema do github actions
* fix: corrigir problema de flow
* versão 1.3.0
* Merge pull request #3 from brunocarvalhs/develop
* fix: versão 1.0.1
* Merge pull request #2 from brunocarvalhs/fix/data_class_ofuscated
* fix: incluindo keep para evitar quebra de dados no models após ofuscação
* feat: ajuste de build
* feat: assinatura do aplicativo
* feat: assinatura do aplicativo
* feat: removendo wear
* feat: criando release.keystore na esteira
* feat: ajuste de build
* feat: configurando google-service
* Merge branch 'develop' of https://github.com/brunocarvalhs/How-Much into develop
* feat: configurando ofuscação a assinatura do APK
* Criar README.md


## [Unreleased] - 2026-09-21

`master` synced with `develop` (PR #110) — see that PR for the full commit-by-commit list. Summary
of everything since the `[1.4.0]` entry below actually landed on `develop`:

### Added
- **feat**: AI chat FAB with WhatsApp-style UI and OpenRouter tool-calling fixes.
- **feat**: Product attribution (`Product.history`) for add/edit/purchase, with an attribution
  avatar and history bottom sheet in the cart.
- **feat**: Quick Add as the default product entry point; smart category picker with collapsible
  category headers.
- **feat**: Shopping list preview before creation, checkout with a fixed price, purchase-history
  reuse, drag-to-reorder position persisted.
- **feat**: Shopping invites/shares now encode as deep links (QR + code join).
- **feat**: Responsive mobile previews and Wear OS previews added to every Compose screen.
- **feat(wear)**: standalone Wear OS pairing protocol with its own Firebase `applicationId`.

### Changed
- **auth**: removed anonymous login and fake profile identity; redesigned welcome/login screen
  with its own wordmark, language picker, and dark-mode fixes; closed a logout race condition.
- **ai**: Gemini/OpenRouter API keys now read from Firebase Remote Config with a `BuildConfig`
  fallback, so they can be rotated without shipping a release.
- **ci**: pipeline rebuilt around Git Flow and `pipeline-config.yaml`-driven build targets, checks,
  and step order; build + Firebase-deploy jobs merged and grouped by variant; Dependabot auto-merge
  for patch/minor bumps.
- **deps**: ~25 routine dependency bumps (Compose BOM, AGP, Firebase BOM, Room, Kotlin, GitHub
  Actions, etc.).

### Fixed
- **shopping**: debounced QR-code list-join scans; product search debounced with stale-request
  cancellation; cart no longer leaks duplicate product collectors; cart respects the categorization
  toggle and the "Edit List" action works again.
- **settings**: profile screen reconciles the Firestore emission correctly; hosted Privacy
  Policy / Terms of Use URLs wired in.

### Security
- **release**: release keystore stopped being tracked in git; release builds now sign from a
  CI-provided keystore; Play Integrity App Check provider installed in release builds; dead
  Firebase keys dropped from `.env.example`; `google-services.json` stopped being tracked.
- **firestore**: security rules drafted for every collection (join/escalation/notification-forgery
  cases covered) — **proposed only, not yet deployed** to the Firebase console (see AD-009 in
  `.specs/STATE.md`).

### Quality
- **test**: real Kover coverage baseline established; zero-coverage gaps closed in `CloudNetwork`,
  four `products` use cases, and `core/auth.authState`; first library-module `androidTest` added.
- **analytics**: beta funnel instrumented end-to-end.
- **sdd**: beta launch plan, KPIs, persona-based action plan, and Maestro QA coverage notes added
  to `.specs/`.

## [1.4.0] - 2026-08-21

### Changed
- **arch**: Full module refactoring following the Domain-Centric Multi-module Anatomy.
- **arch**: Introduced `FeatureInitializer` pattern for decoupled navigation registration.
- **arch**: Standardized feature module structure with `app/` and `commons/` taxonomy.
- **core**: Renamed `entity` to `model` and `service` to `services` in `:core:domain`.
- **core**: Renamed `mapper` to `extensions` in `:core:data`.
- **sdd**: Initialized Spec-Driven Development (SDD) infrastructure in `.specs/`.
- **sdd**: Reverse-engineered formal specifications for `products`, `shopping`, `settings`, and `ai`.

## [1.3.0] - 2025-10-21

* feat: detekt ajustes
* feat: organizando rotas para cada classe responsável
* feat: importa lista de compra
* fix: processo de captura dos dados e depois compartilhar
* feat: incluindo permissão de assinatura
* feat: novo fluxo de pipeline
* feat: novo fluxo de pipeline
* feat: testando nova pipeline mais performatico
* feat: testando nova pipeline mais performatico
* fix: voltando a versão estavel da esteira
* fix: corrigindo problema de envio para o app Prepare release notes
* fix: incluindo código para captura do changelog
* fix: fluxo de geração de versão automatico


## [1.2.2] - 2025-10-21

* doc: ajuste de validação de fluxo
* doc: ajuste de validação de fluxo
* doc: ajuste de validação de fluxo
* doc: removendo arquivos não usados
* doc: removendo arquivos não usados
* chore(release): Prepare release 1.2.1

## [1.2.1] - 2025-10-21

* fix: adaptação de version automatico

## [1.2.0] - 2025-10-21

* fix: ajuste de script para diretorio do version.sh
* Merge remote-tracking branch 'origin/develop' into develop
* fix: migrando fluxo de versão para debug ao invés de release para seguir fluxo de versão
* Merge pull request #9 from brunocarvalhs/feature/refactor
* feat: implementando tradução para cada idioma suportado
* fix: ajuste de detekt
* feat: fluxo de baseline profiler para melhorar abertura do app
* feat: centralizando calculo de produtos
* feat: criando detalhe do historico
* fix: ajuste do detekt
* fix: modo desenvolvedor para controle de assinatura
* fix: modelo de plano por assinatura
* fix: preview do layout corrigido
* feat: criação de plano para suporte a backend
* fix: corrigindo delay de retry
* fix: removendo crash do componente InputCode
* fix: removendo crash de quantidade de caixas
* Merge pull request #8 from brunocarvalhs/feature/refactor
* feat: processo de gerar release automaticamente
* feat: refazendo observabilidade teste case
* feat: refazendo observabilidade teste case
* fix: removendo regressivo na pipe por bug do emulador
* fix: removendo navController não utilizado
* fix: ajuste de detekt apontados no app
* fix: ajuste de detekt apontados no domain e data
* fix: refatorando o regressivo para emulador
* feat: refatorando o regressivo
* feat: refatorando o regressivo
* feat: ajuste do regressivo
* feat: ajuste do regressivo
* feat: ajuste de bug da atualização de layout
* feat: regressivo criado em esteira
* fix: editor de produtos da lista
* fix: refazendo processo de remover e alterar quantidade do item
* feat: regressivo implementado para lista de compra
* feat: regressivo implementado enter code
* feat: regressivo implementado enter code e shared
* feat: regressivo implementado
* feat: statusbar color
* feat: limit de caixa padrão
* feat: layout responsivo e melhor distribuido
* feat: mudando conceito de layout da lista
* feat: invertendo ordem da lista
* feat: tela de editar produtos
* feat: migrando captura de dados via SavedStateHandle
* feat: refazendo layout para finalizar compra
* feat: removendo imports não usados
* feat: refatorar o usecase e simplificar o viewModel
* feat: mudando de lugar o usecases
* Revert "feat: implementando room"
* Revert "feat: refatorando useCases"
* Revert "feat: cobertura de testes"
* Revert "feat: novo usecases"
* feat: novo usecases
* feat: cobertura de testes
* feat: refatorando useCases
* feat: implementando room
* feat: simplificando parte de history
* feat: formulario para lista de compras
* feat: refatorando mensagem de lista
* feat: refatorando fluxo de compartilhamento de token e lista de compra
* feat: refatorando input code layout
* feat: refatorando input code
* feat: refatorando layout de produtos
* feat: refatorando layout para dividir responsabilidades na parte de produto
* feat: refatorando layout para dividir responsabilidades na parte de finalizar carrinho
* feat: refatorando layout para dividir responsabilidades
* feat: configurando o componente para bottom sheet via navigation
* feat: implementando bottom sheet via navigation
* feat: CONFIG.md renomeando
* feat: README.md criado
* Merge pull request #5 from brunocarvalhs/feature/checkout
* feat: checkout com preço estimado definido
* feat: checkout com preço estimado definido
* feat: checkout com preço estimado definido
* Merge pull request #4 from brunocarvalhs/feature/list-product
* feat: suporte em multiplos idiomas
* feat: suporte em multiplos idiomas
* feat: atualizando texto
* feat: removendo testes de UI sem suporte a Hilt
* feat: ajuste de tela
* feat: isIncludeAndroidResources implementation
* feat: ajuste de teste unitário
* feat: ajuste de preview além do detekt
* fix: ajuste de statusbar
* feat: icones das tabs
* feat: ajuste de detekt
* feat: versão 1.1.0
* feat: salvando lista de compra
* feat: filtro de produtos por lista
* feat: shopping list logica de card
* feat: incluindo fluxo de criar lista de compra
* feat: implementando indicador de card para facilitar identificação de funcionalidade
* feat: implementando detekt e ajustando apontamentos
* feat: implementando detekt e ajustando apontamentos
* feat: ajuste da pipeline
* Merge branch 'master' into develop
* Update release.yml
* Update build.gradle.kts
* Update build.gradle.kts
* Update release.yml

## [1.1.0]
- **feat**: Salvando lista de compra
- **feat**: Filtro de produtos por lista
- **feat**: Lógica de card da lista de compras
- **feat**: Incluindo fluxo de criar lista de compra
- **feat**: Implementando indicador de card para facilitar identificação de funcionalidade
- **feat**: Implementando detekt e ajustando apontamentos
- **feat**: Ajuste da pipeline de release

## [1.0.1]
- **fix**: Incluindo keep para evitar quebra de dados no models após ofuscação
- **feat**: Assinatura do aplicativo e configuração do `release.keystore`
- **feat**: Configurando ofuscação e `google-service`
- **feat**: Track de eventos para performance e analytics
- **feat**: Definição de cores, ícone e inicialização dos SDKs de analytics
- **feat**: Ajustes de layout para eventos nulos e interação do cliente na lista
- **feat**: Criação de cobertura de testes e refatoração de código
- **feat**: Documentando e configurando mínimo SDK
- **feat**: MVP da aplicação
- **chore**: Criação do README.md e commit inicial

## [2.3.2] - 2026-11-05

* fix(ci): keep wear versionCode in step with app on release
