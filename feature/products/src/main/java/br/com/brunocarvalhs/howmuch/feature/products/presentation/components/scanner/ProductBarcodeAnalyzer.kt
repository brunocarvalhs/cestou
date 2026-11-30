package br.com.brunocarvalhs.howmuch.feature.products.presentation.components.scanner

import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

/**
 * Reads retail barcodes from the live camera. Only product formats are enabled (a QR code on the
 * shelf must not trigger a lookup), and a code is reported only after [requiredStableReads]
 * consecutive frames agree on it, so a half-focused frame never becomes a network call. The same
 * code is reported once until another one shows up.
 *
 * Runs on the camera analysis executor; `onBarcode` is invoked from ML Kit's callback thread.
 */
internal class ProductBarcodeAnalyzer(
    private val requiredStableReads: Int = DEFAULT_STABLE_READS,
    private val onBarcode: (String) -> Unit
) : ImageAnalysis.Analyzer {

    private val scanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A)
            .build()
    )

    private val stability = StableReadTracker(requiredStableReads)

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }
        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                stability.onRead(barcodes.firstOrNull()?.rawValue)?.let(onBarcode)
            }
            .addOnCompleteListener { imageProxy.close() }
    }

    fun close() = scanner.close()

    private companion object {
        const val DEFAULT_STABLE_READS = 2
    }
}

/**
 * Pure debounce for [ProductBarcodeAnalyzer]: returns a code when it has been read
 * [requiredStableReads] times in a row and wasn't the last one reported.
 */
internal class StableReadTracker(private val requiredStableReads: Int) {
    private var candidate: String? = null
    private var count = 0
    private var lastReported: String? = null

    @Synchronized
    fun onRead(code: String?): String? {
        val read = code?.takeIf { it.isNotBlank() }
        count = when {
            read == null -> 0
            read == candidate -> count + 1
            else -> 1
        }
        candidate = read
        val stable = read != null && count >= requiredStableReads && read != lastReported
        if (stable) lastReported = read
        return read.takeIf { stable }
    }
}
