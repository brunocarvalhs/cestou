package br.com.brunocarvalhs.howmuch.feature.products.presentation.components.product

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.core.ui.components.CestouButton
import br.com.brunocarvalhs.howmuch.core.ui.components.CestouCard
import br.com.brunocarvalhs.howmuch.core.ui.components.ProductThumbnail
import br.com.brunocarvalhs.howmuch.core.ui.entity.ProductCategory
import br.com.brunocarvalhs.howmuch.core.ui.extensions.formatQuantity
import br.com.brunocarvalhs.howmuch.feature.products.R
import java.text.Normalizer
import br.com.brunocarvalhs.howmuch.core.ui.R as CoreR

private const val QUANTITY_STEP = 1.0
private const val MIN_QUANTITY = 1.0
private const val NAME_MAX_LINES = 2
private val THUMBNAIL_SIZE = 88.dp

@Composable
internal fun ProductAnalysisConfirmation(
    modifier: Modifier = Modifier,
    products: List<Product>,
    onUpdateItem: (Product) -> Unit,
    onRemoveItem: (String) -> Unit,
    onConfirmAll: () -> Unit,
    onRetake: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp, 20.dp, 20.dp, 8.dp)) {
            Text(
                text = stringResource(R.string.product_photo_confirm_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = pluralStringResource(
                    R.plurals.product_photo_confirm_subtitle,
                    products.size,
                    products.size
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        var query by rememberSaveable { mutableStateOf("") }
        val visible = remember(products, query) { products.filter { it.matches(query) } }

        if (products.size > 1) {
            ConfirmationSearchField(
                query = query,
                onQueryChange = { query = it },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f).testTag("photo_confirm_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items = visible, key = { it.id }) { product ->
                AnalysisResultItem(
                    product = product,
                    onUpdate = onUpdateItem,
                    onRemove = { onRemoveItem(product.id) }
                )
            }
            if (visible.isEmpty() && query.isNotBlank()) {
                item(key = "empty_search") {
                    Text(
                        text = stringResource(R.string.product_photo_confirm_search_empty, query.trim()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                            .testTag("photo_confirm_search_empty")
                    )
                }
            }
        }

        Column(modifier = Modifier.padding(20.dp)) {
            CestouButton(
                text = stringResource(R.string.product_photo_confirm_add_all, products.size),
                onClick = onConfirmAll,
                modifier = Modifier.testTag("photo_confirm_all"),
                enabled = products.isNotEmpty(),
                trailingIcon = Icons.Default.ShoppingCart
            )
            Spacer(Modifier.height(8.dp))
            CestouButton(
                text = stringResource(R.string.product_action_retake),
                onClick = onRetake,
                modifier = Modifier.testTag("photo_retake"),
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Filter of the confirmation list: name contains the query, ignoring case and accents. */
private fun Product.matches(query: String): Boolean =
    query.isBlank() || name.normalizedForSearch().contains(query.trim().normalizedForSearch())

private fun String.normalizedForSearch(): String =
    Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(DIACRITICS, "")

private val DIACRITICS = Regex("\\p{Mn}+")

@Composable
private fun ConfirmationSearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth().testTag("photo_confirm_search"),
        placeholder = { Text(stringResource(R.string.product_photo_confirm_search_hint)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = stringResource(R.string.product_photo_confirm_search_clear)
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
    )
}

/**
 * One product found by the camera: photo (catalog image or the name's initial), name in up to two
 * lines (tap to edit), category with its translated name, and the quantity stepper.
 */
@Composable
private fun AnalysisResultItem(
    product: Product,
    onUpdate: (Product) -> Unit,
    onRemove: () -> Unit
) {
    CestouCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.Top) {
            ProductThumbnail(
                name = product.name,
                imageUrl = product.imageUrl,
                size = THUMBNAIL_SIZE,
                testTagPrefix = "photo_item",
                shape = RoundedCornerShape(16.dp)
            )
            Spacer(Modifier.width(12.dp))
            /** Remove sits top-right and the stepper bottom-right, as far apart as the card allows. */
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = THUMBNAIL_SIZE),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Box(modifier = Modifier.weight(1f)) {
                        EditableName(name = product.name, onNameChange = { onUpdate(product.copy(name = it)) })
                    }
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .offset(x = 8.dp, y = (-8).dp)
                            .testTag("photo_item_remove")
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.product_photo_item_remove),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CategoryChip(category = product.category, modifier = Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(12.dp))
                    QuantityStepper(
                        quantity = product.quantity,
                        onQuantityChange = { onUpdate(product.copy(quantity = it)) }
                    )
                }
            }
        }
    }
}

/** Two lines with an ellipsis while reading; a text field (same tag) only while editing. */
@Composable
private fun EditableName(name: String, onNameChange: (String) -> Unit) {
    var editing by rememberSaveable { mutableStateOf(false) }
    if (editing) {
        val focusRequester = remember { FocusRequester() }
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).testTag("photo_item_name_field"),
            maxLines = NAME_MAX_LINES,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { editing = false })
        )
        LaunchedEffect(Unit) { focusRequester.requestFocus() }
    } else {
        val editLabel = stringResource(R.string.product_photo_item_edit_name)
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = NAME_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = editLabel) { editing = true }
                .testTag("photo_item_name_field")
        )
    }
}

@Composable
private fun CategoryChip(category: String, modifier: Modifier = Modifier) {
    val label = stringResource(ProductCategory.fromString(category).displayNameRes)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Pill with roomy − / + targets, kept away from the remove button. */
@Composable
private fun QuantityStepper(quantity: Double, onQuantityChange: (Double) -> Unit) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                modifier = Modifier.size(40.dp).testTag("photo_item_decrease"),
                enabled = quantity > MIN_QUANTITY,
                onClick = { onQuantityChange((quantity - QUANTITY_STEP).coerceAtLeast(MIN_QUANTITY)) }
            ) {
                Icon(
                    Icons.Default.Remove,
                    contentDescription = stringResource(CoreR.string.content_description_remove_unit)
                )
            }
            Text(
                text = quantity.formatQuantity(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 24.dp)
            )
            IconButton(
                modifier = Modifier.size(40.dp).testTag("photo_item_increase"),
                onClick = { onQuantityChange(quantity + QUANTITY_STEP) }
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(CoreR.string.content_description_add_unit))
            }
        }
    }
}

private val previewProducts = listOf(
    Product(
        id = "1",
        name = "Tomate",
        quantity = 3.0,
        price = 0.0,
        category = "Hortifruti",
    ),
    Product(
        id = "2",
        name = "Leite Integral",
        quantity = 1.0,
        price = 0.0,
        category = "Laticínios",
    )
)

@Preview(showBackground = true)
@Composable
private fun ProductAnalysisConfirmationPreview() {
    ProductAnalysisConfirmation(
        products = previewProducts,
        onUpdateItem = {},
        onRemoveItem = {},
        onConfirmAll = {},
        onRetake = {}
    )
}
