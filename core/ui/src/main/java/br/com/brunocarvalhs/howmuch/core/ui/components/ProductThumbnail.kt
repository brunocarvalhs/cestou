package br.com.brunocarvalhs.howmuch.core.ui.components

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest

private const val DIMMED_ALPHA = 0.5f

/**
 * Leading picture of a product (sdd-064): the catalog photo when the product has one, otherwise
 * the first letter of its name, so every row keeps the same alignment. Decorative: the row already
 * reads the product name, so neither the photo nor the letter is announced. Public because the cart
 * list and the camera confirmation (feature:products) both show it; tags are `<testTagPrefix>_thumbnail`
 * and `<testTagPrefix>_initial`.
 */
@Composable
fun ProductThumbnail(
    name: String,
    imageUrl: String?,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
    size: Dp = 40.dp,
    testTagPrefix: String = "product",
    shape: Shape = CircleShape,
) {
    /** Falls back to the letter when the photo fails, instead of a blank or broken image. */
    var failed by remember(imageUrl) { mutableStateOf(false) }
    val showPhoto = !imageUrl.isNullOrBlank() && !failed

    /** Dimming through the colours, not a graphics layer, so the tile always draws its background. */
    val contentAlpha = if (dimmed) DIMMED_ALPHA else 1f

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = contentAlpha)),
        contentAlignment = Alignment.Center
    ) {
        if (showPhoto) {
            val context = LocalContext.current
            val sizePx = with(LocalDensity.current) { size.roundToPx() }
            val request = remember(imageUrl, sizePx) {
                ImageRequest.Builder(context).data(imageUrl).size(sizePx).crossfade(true).build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = contentAlpha,
                onError = { failed = true },
                modifier = Modifier
                    .size(size)
                    .testTag("${testTagPrefix}_thumbnail")
            )
        } else {
            Text(
                text = name.trim().firstOrNull()?.uppercase().orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                modifier = Modifier.testTag("${testTagPrefix}_initial")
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
