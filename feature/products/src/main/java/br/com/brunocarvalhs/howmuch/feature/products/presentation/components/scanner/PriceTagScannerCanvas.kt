package br.com.brunocarvalhs.howmuch.feature.products.presentation.components.scanner

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val BACKGROUND_ALPHA = 0.55f
private const val GUIDE_WIDTH_FRACTION = 0.85f

/** Height / width of the guide: a wide strip for barcodes and price tags. */
internal const val GUIDE_ASPECT_BARCODE = 0.32f

/** Square guide for the AI photo, which frames the whole product (sdd-063). */
internal const val GUIDE_ASPECT_PHOTO = 1f

/** Share of the free band (between [topInset] and [bottomInset]) the guide may fill vertically. */
private const val GUIDE_MAX_BAND_FRACTION = 0.9f
private const val CORNER_RADIUS = 24f
private const val STROKE_WIDTH = 4f
private const val HIGHLIGHT_STROKE_WIDTH = 8f

/**
 * Framing guide shown over the live camera preview. [aspect] is height / width: a wide strip
 * ([GUIDE_ASPECT_BARCODE]) for a barcode or price tag, a square ([GUIDE_ASPECT_PHOTO]) for the
 * AI photo of the whole product. Animate it to morph between the two. The guide is centred in the
 * band left free by the instruction on top ([topInset]) and the controls at the bottom
 * ([bottomInset]), so the square never runs under the mode strip.
 */
@Composable
internal fun PriceTagScannerCanvas(
    /** Lido só no desenho: a animação do formato da guia não recompõe a câmera a cada frame. */
    aspect: () -> Float = { GUIDE_ASPECT_BARCODE },
    topInset: Dp = 0.dp,
    bottomInset: Dp = 0.dp,
    /** A barcode is being read: the guide turns to the theme's green, like the detected-code chip. */
    highlighted: Boolean = false,
) {
    val strokeColor by animateColorAsState(
        targetValue = if (highlighted) MaterialTheme.colorScheme.primary else Color.White,
        label = "guideStroke"
    )
    val strokeWidth = if (highlighted) HIGHLIGHT_STROKE_WIDTH else STROKE_WIDTH
    /** Offscreen layer: without it, BlendMode.Clear wipes the dim layer too instead of cutting a hole. */
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    ) {
        drawRect(Color.Black.copy(alpha = BACKGROUND_ALPHA))

        val bandTop = topInset.toPx()
        val bandHeight = (size.height - bandTop - bottomInset.toPx()).coerceAtLeast(0f)
        val maxHeight = bandHeight * GUIDE_MAX_BAND_FRACTION
        val guideAspect = aspect()
        val guideWidth = minOf(size.width * GUIDE_WIDTH_FRACTION, maxHeight / guideAspect)
        val guideHeight = guideWidth * guideAspect

        val left = (size.width - guideWidth) / 2
        val top = bandTop + (bandHeight - guideHeight) / 2

        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(left, top),
            size = Size(guideWidth, guideHeight),
            cornerRadius = CornerRadius(CORNER_RADIUS),
            blendMode = BlendMode.Clear
        )

        drawRoundRect(
            color = strokeColor,
            topLeft = Offset(left, top),
            size = Size(guideWidth, guideHeight),
            cornerRadius = CornerRadius(CORNER_RADIUS),
            style = Stroke(width = strokeWidth)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PriceTagScannerCanvasPreview() {
    PriceTagScannerCanvas()
}

@Preview(showBackground = true)
@Composable
private fun PriceTagScannerCanvasPhotoPreview() {
    PriceTagScannerCanvas(aspect = { GUIDE_ASPECT_PHOTO })
}
