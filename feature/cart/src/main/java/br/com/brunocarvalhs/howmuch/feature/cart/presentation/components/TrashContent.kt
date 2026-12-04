package br.com.brunocarvalhs.howmuch.feature.cart.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.core.domain.model.TrashedProduct
import br.com.brunocarvalhs.howmuch.core.domain.model.UserProfile
import br.com.brunocarvalhs.howmuch.core.theme.CestouTheme
import br.com.brunocarvalhs.howmuch.core.ui.components.UserAvatar
import br.com.brunocarvalhs.howmuch.core.ui.utils.StableList
import br.com.brunocarvalhs.howmuch.feature.cart.R
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Trash bottom sheet: items removed from the list (sdd-062), most recent first, each with a
 * "Restore" button that puts it back on the list. Who removed it comes from [memberProfiles], the
 * map the cart already resolved, so this sheet never reads profiles on its own.
 *
 * @param canRestore false on a finished list: it is read-only, so restoring would be rejected.
 * @param restoringIds items whose restore is in flight; their button shows progress.
 */
@Composable
internal fun TrashContent(
    items: StableList<TrashedProduct>,
    isLoading: Boolean,
    memberProfiles: Map<String, UserProfile>,
    modifier: Modifier = Modifier,
    canRestore: Boolean = false,
    restoringIds: Set<String> = emptySet(),
    hasRestoreError: Boolean = false,
    onRestore: (TrashedProduct) -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Text(
            text = stringResource(R.string.cart_trash_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.cart_trash_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (hasRestoreError) {
            Text(
                text = stringResource(R.string.cart_trash_restore_error),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .testTag("trash_restore_error")
            )
        }

        when {
            isLoading -> Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            items.isEmpty() -> Text(
                text = stringResource(R.string.cart_trash_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("trash_empty_state")
            )

            else -> LazyColumn(modifier = Modifier.testTag("trash_list")) {
                itemsIndexed(
                    items = items,
                    key = { _, item -> "${item.product.id}_${item.deletedAt}" },
                    contentType = { _, _ -> "trash_item" },
                ) { index, item ->
                    TrashRow(
                        item = item,
                        profile = item.deletedBy?.let(memberProfiles::get),
                        canRestore = canRestore,
                        isRestoring = item.product.id in restoringIds,
                        onRestore = { onRestore(item) }
                    )
                    if (index < items.lastIndex) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun TrashRow(
    item: TrashedProduct,
    profile: UserProfile?,
    canRestore: Boolean,
    isRestoring: Boolean,
    onRestore: () -> Unit
) {
    val quantityFormat = remember { DecimalFormat("#.##") }
    val dateFormat = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("trash_item_${item.product.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        UserAvatar(profile = profile)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(
                    R.string.cart_trash_item,
                    quantityFormat.format(item.product.quantity),
                    item.product.name
                ),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val userName = profile?.name?.takeIf { it.isNotBlank() }
                ?: stringResource(R.string.shopping_list_history_unknown_user)
            Text(
                text = stringResource(R.string.cart_trash_removed_by, userName),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = dateFormat.format(Date(item.deletedAt)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (canRestore) {
            val restoreDescription = stringResource(R.string.cart_trash_restore_description, item.product.name)
            Box(contentAlignment = Alignment.Center) {
                TextButton(
                    onClick = onRestore,
                    enabled = !isRestoring,
                    modifier = Modifier
                        .semantics { contentDescription = restoreDescription }
                        .testTag("trash_restore_${item.product.id}")
                ) {
                    Text(stringResource(R.string.cart_trash_restore))
                }
                if (isRestoring) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                }
            }
        }
    }
}

private const val PREVIEW_TIMESTAMP = 1_700_000_000_000L

@Preview(showBackground = true, name = "Trash with items")
@Composable
private fun TrashContentPreview() {
    CestouTheme {
        TrashContent(
            items = StableList(
                listOf(
                    TrashedProduct(Product(id = "1", name = "Arroz", quantity = 2.0), PREVIEW_TIMESTAMP, "u1"),
                    TrashedProduct(Product(id = "2", name = "Feijão", quantity = 1.0), PREVIEW_TIMESTAMP, null)
                )
            ),
            isLoading = false,
            memberProfiles = mapOf("u1" to UserProfile(id = "u1", name = "Ana")),
            canRestore = true,
            restoringIds = setOf("2")
        )
    }
}

@Preview(showBackground = true, name = "Empty trash")
@Composable
private fun TrashContentEmptyPreview() {
    CestouTheme {
        TrashContent(items = StableList(), isLoading = false, memberProfiles = emptyMap())
    }
}
