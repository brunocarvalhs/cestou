package br.com.brunocarvalhs.howmuch.feature.products.presentation.components.scanner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview

private const val BACKGROUND_ALPHA = 0.55f
private const val GUIDE_WIDTH_FRACTION = 0.85f

/** Height / width of the guide: a wide strip for barcodes and price tags. */
internal const val GUIDE_ASPECT_BARCODE = 0.32f

/** Square guide for the AI photo, which frames the whole product (sdd-063). */
internal const val GUIDE_ASPECT_PHOTO = 1f

/** The guide never takes more than this share of the screen height (short screens, square guide). */
private const val GUIDE_MAX_HEIGHT_FRACTION = 0.5f
private const val CORNER_RADIUS = 24f
private const val STROKE_WIDTH = 4f

/**
 * Framing guide shown over the live camera preview. [aspect] is height / width: a wide strip
 * ([GUIDE_ASPECT_BARCODE]) for a barcode or price tag, a square ([GUIDE_ASPECT_PHOTO]) for the
 * AI photo of the whole product. Animate it to morph between the two.
 */
@Composable
internal fun PriceTagScannerCanvas(aspect: Float = GUIDE_ASPECT_BARCODE) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(Color.Black.copy(alpha = BACKGROUND_ALPHA))

        val maxHeight = size.height * GUIDE_MAX_HEIGHT_FRACTION
        val guideWidth = minOf(size.width * GUIDE_WIDTH_FRACTION, maxHeight / aspect)
        val guideHeight = guideWidth * aspect

        val left = (size.width - guideWidth) / 2
        val top = (size.height - guideHeight) / 2

        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(left, top),
            size = Size(guideWidth, guideHeight),
            cornerRadius = CornerRadius(CORNER_RADIUS),
            blendMode = BlendMode.Clear
        )

        drawRoundRect(
            color = Color.White,
            topLeft = Offset(left, top),
            size = Size(guideWidth, guideHeight),
            cornerRadius = CornerRadius(CORNER_RADIUS),
            style = Stroke(width = STROKE_WIDTH)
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
    PriceTagScannerCanvas(aspect = GUIDE_ASPECT_PHOTO)
}
