package br.com.brunocarvalhs.howmuch.feature.cart.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest

private val THUMBNAIL_SIZE = 40.dp
private const val DIMMED_ALPHA = 0.5f

/**
 * Leading picture of a cart row (sdd-064): the catalog photo when the product has one, otherwise
 * the first letter of its name, so every row keeps the same alignment. Decorative: the row already
 * reads the product name, so neither the photo nor the letter is announced.
 */
@Composable
internal fun ProductThumbnail(
    name: String,
    imageUrl: String?,
    dimmed: Boolean,
    modifier: Modifier = Modifier,
) {
    /** Falls back to the letter when the photo fails, instead of a blank or broken image. */
    var failed by remember(imageUrl) { mutableStateOf(false) }
    val showPhoto = !imageUrl.isNullOrBlank() && !failed

    Box(
        modifier = modifier
            .size(THUMBNAIL_SIZE)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .alpha(if (dimmed) DIMMED_ALPHA else 1f),
        contentAlignment = Alignment.Center
    ) {
        if (showPhoto) {
            val context = LocalContext.current
            val sizePx = with(LocalDensity.current) { THUMBNAIL_SIZE.roundToPx() }
            val request = remember(imageUrl, sizePx) {
                ImageRequest.Builder(context).data(imageUrl).size(sizePx).crossfade(true).build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = { failed = true },
                modifier = Modifier
                    .size(THUMBNAIL_SIZE)
                    .testTag("cart_product_thumbnail")
            )
        } else {
            Text(
                text = name.trim().firstOrNull()?.uppercase().orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("cart_product_initial")
            )
        }
    }
}

@Preview
@Composable
private fun ProductThumbnailInitialPreview() {
    ProductThumbnail(name = "Maçã", imageUrl = null, dimmed = false)
}

@Preview
@Composable
private fun ProductThumbnailDimmedPreview() {
    ProductThumbnail(name = "Leite", imageUrl = null, dimmed = true)
}
