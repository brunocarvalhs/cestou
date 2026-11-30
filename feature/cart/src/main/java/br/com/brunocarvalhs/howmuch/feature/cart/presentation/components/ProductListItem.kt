package br.com.brunocarvalhs.howmuch.feature.cart.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import br.com.brunocarvalhs.howmuch.core.domain.extensions.orEmpty
import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.core.domain.model.ProductActivity
import br.com.brunocarvalhs.howmuch.core.domain.model.UserProfile
import br.com.brunocarvalhs.howmuch.core.domain.model.withActivity
import br.com.brunocarvalhs.howmuch.core.ui.components.ProductThumbnail
import br.com.brunocarvalhs.howmuch.core.ui.components.UserAvatar
import br.com.brunocarvalhs.howmuch.core.ui.extensions.formatQuantity
import br.com.brunocarvalhs.howmuch.core.ui.extensions.rememberCurrencyFormatter
import br.com.brunocarvalhs.howmuch.feature.cart.R
import kotlinx.coroutines.launch
import br.com.brunocarvalhs.howmuch.core.ui.R as CoreUiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProductListItem(
    modifier: Modifier = Modifier,
    product: Product,
    onDelete: () -> Unit = {},
    onEdit: () -> Unit = {},
    onTogglePurchased: (Boolean) -> Unit = { },
    enabled: Boolean = true,
    /** Hidden with a single member (spec IAA-01 AC6): the caller passes a profile only when there are more. */
    showAttribution: Boolean = false,
    attributionProfile: UserProfile? = null,
    onShowHistory: () -> Unit = {}
) {
    /**
     * Plain `remember`, not `rememberSwipeToDismissBoxState` (saveable): the LazyColumn keeps saved
     * state per item key, so an undone delete (same product id) would come back already dismissed
     * and `SwipeToDismissBox` would fire `onDismiss` again, deleting it a second time.
     */
    val positionalThreshold = SwipeToDismissBoxDefaults.positionalThreshold
    val dismissState = remember {
        SwipeToDismissBoxState(
            initialValue = SwipeToDismissBoxValue.Settled,
            positionalThreshold = positionalThreshold
        )
    }

    val scope = rememberCoroutineScope()

    /**
     * Each item is its own rounded card; the swipe reveal is clipped to it. Swiping left deletes
     * (with the undo snackbar); swiping right opens the edit sheet and puts the card back in place.
     */
    SwipeToDismissBox(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(CARD_SHAPE)
            .testTag("cart_product_item"),
        state = dismissState,
        enableDismissFromStartToEnd = enabled,
        enableDismissFromEndToStart = enabled,
        onDismiss = { swipe ->
            when {
                !enabled -> Unit
                swipe == SwipeToDismissBoxValue.EndToStart -> onDelete()
                swipe == SwipeToDismissBoxValue.StartToEnd -> {
                    onEdit()
                    scope.launch { dismissState.reset() }
                }
            }
        },
        backgroundContent = { SwipeActionBackground(direction = dismissState.dismissDirection) }
    ) {
        Surface(
            shape = CARD_SHAPE,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = CARD_ELEVATION,
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    enabled = enabled,
                    onClick = { onTogglePurchased(!product.isPurchased) },
                    onLongClick = { onEdit.invoke() }
                )
        ) {
            Row(
                modifier = Modifier.padding(start = 4.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    modifier = Modifier.testTag("cart_product_checkbox"),
                    enabled = enabled,
                    checked = product.isPurchased,
                    onCheckedChange = { onTogglePurchased(!product.isPurchased) }
                )
                ProductThumbnail(
                    name = product.name,
                    imageUrl = product.imageUrl,
                    dimmed = product.isPurchased,
                    size = THUMBNAIL_SIZE,
                    testTagPrefix = "cart_product",
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                ProductTexts(product = product, modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    if (product.price.orEmpty() > 0.0) {
                        Text(
                            text = currencyFormatter().format(product.total),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (product.isPurchased) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                    if (showAttribution) {
                        Spacer(modifier = Modifier.height(4.dp))
                        AttributionAvatar(
                            profile = attributionProfile,
                            enabled = enabled,
                            onShowHistory = onShowHistory
                        )
                    }
                }
            }
        }
    }
}

/** Name in one line (ellipsis past it, so every card keeps the same height), then quantity and unit price. */
@Composable
private fun ProductTexts(product: Product, modifier: Modifier = Modifier) {
    val formatter = currencyFormatter()
    val unitPrice = product.price.orEmpty()
    val detail = if (unitPrice > 0.0 && product.quantity != 1.0) {
        stringResource(
            R.string.cart_item_quantity_unit_price,
            product.quantity.formatQuantity(),
            formatter.format(unitPrice)
        )
    } else {
        product.quantity.formatQuantity()
    }
    Column(modifier = modifier) {
        Text(
            text = product.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textDecoration = if (product.isPurchased) TextDecoration.LineThrough else TextDecoration.None,
            color = if (product.isPurchased) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = detail,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Who touched the item last. Own clickable, nested inside the card's Modifier chain: it consumes
 * the tap before the card's combinedClickable, so it can't toggle or edit the item.
 */
@Composable
private fun AttributionAvatar(profile: UserProfile?, enabled: Boolean, onShowHistory: () -> Unit) {
    val historyDescription = stringResource(CoreUiR.string.content_description_product_history)
    UserAvatar(
        profile = profile,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onShowHistory)
            .semantics { contentDescription = historyDescription }
    )
}

private val CARD_SHAPE = RoundedCornerShape(20.dp)
private val CARD_ELEVATION = 2.dp
private val THUMBNAIL_SIZE = 56.dp

@Composable
private fun currencyFormatter() = rememberCurrencyFormatter()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeActionBackground(direction: SwipeToDismissBoxValue) {
    if (direction == SwipeToDismissBoxValue.Settled) return
    val isEdit = direction == SwipeToDismissBoxValue.StartToEnd
    val colors = MaterialTheme.colorScheme
    val container = if (isEdit) colors.primaryContainer else colors.errorContainer
    val content = if (isEdit) colors.onPrimaryContainer else colors.onErrorContainer
    val description = if (isEdit) R.string.cart_item_edit_description else R.string.cart_item_delete_description
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(container)
            .padding(horizontal = 24.dp),
        contentAlignment = if (isEdit) Alignment.CenterStart else Alignment.CenterEnd
    ) {
        Icon(
            imageVector = if (isEdit) Icons.Default.Edit else Icons.Default.Delete,
            contentDescription = stringResource(description),
            tint = content
        )
    }
}

@Preview
@Composable
private fun ProductListItemPreview() {
    ProductListItem(
        product = Product(
            id = "",
            name = "Arroz",
            quantity = 2.0,
            price = 2.50
        ),
    )
}

@Preview
@Composable
private fun ProductListItemEmptyPricePreview() {
    ProductListItem(
        product = Product(
            id = "",
            name = "Arroz",
            quantity = 2.0,
        ),
    )
}

@Preview
@Composable
private fun ProductListItemLockedPreview() {
    ProductListItem(
        product = Product(
            id = "",
            name = "Arroz",
            quantity = 2.0,
        ),
    )
}

@Preview(name = "Attribution avatar visible (2+ members)")
@Composable
private fun ProductListItemAttributionVisiblePreview() {
    ProductListItem(
        product = Product(
            id = "",
            name = "Arroz",
            quantity = 2.0,
            price = 2.50
        ).withActivity(ProductActivity.Action.ADDED, "user-1"),
        showAttribution = true,
        attributionProfile = UserProfile(id = "user-1", name = "Bruno Carvalhos")
    )
}

@Preview(name = "Attribution avatar hidden (single member)")
@Composable
private fun ProductListItemAttributionHiddenPreview() {
    ProductListItem(
        product = Product(
            id = "",
            name = "Arroz",
            quantity = 2.0,
            price = 2.50
        ).withActivity(ProductActivity.Action.ADDED, "user-1"),
        showAttribution = false
    )
}
