package br.com.brunocarvalhs.howmuch.feature.products.presentation.components.scanner

import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.io.Closeable

/** Frames in a row that must agree on a code before the viewfinder shows it. */
private const val STABLE_READS = 2

/**
 * Reads retail barcodes for the barcode mode (sdd-063). [liveAnalyzer] reads the viewfinder and only
 * *shows* the code; the catalog lookup waits for the shutter tap. [read] reads one shutter photo,
 * used when the viewfinder had nothing yet. Only product formats are enabled, so a QR code on the
 * shelf is never picked up. Validation of the code (length, check digit) stays in the lookup use case.
 */
internal class ProductBarcodeReader : Closeable {

    private val scanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A)
            .build()
    )

    /** Reports the first code in [imageProxy], or null when there is none; always closes the image. */
    @OptIn(ExperimentalGetImage::class)
    fun read(imageProxy: ImageProxy, onResult: (String?) -> Unit) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            onResult(null)
            return
        }
        scanner.process(InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees))
            .addOnSuccessListener { barcodes ->
                onResult(barcodes.firstNotNullOfOrNull { it.rawValue?.takeIf(String::isNotBlank) })
            }
            .addOnFailureListener { onResult(null) }
            .addOnCompleteListener { imageProxy.close() }
    }

    /** Live viewfinder reading: reports a code once [STABLE_READS] frames agree, on the main thread. */
    @OptIn(ExperimentalGetImage::class)
    fun liveAnalyzer(onCode: (String) -> Unit): ImageAnalysis.Analyzer {
        val stability = StableReadTracker(STABLE_READS)
        return ImageAnalysis.Analyzer { imageProxy ->
            val mediaImage = imageProxy.image
            if (mediaImage == null) {
                imageProxy.close()
            } else {
                scanner.process(InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees))
                    .addOnSuccessListener { barcodes ->
                        stability.onRead(barcodes.firstNotNullOfOrNull { it.rawValue })?.let(onCode)
                    }
                    .addOnCompleteListener { imageProxy.close() }
            }
        }
    }

    override fun close() = scanner.close()
}

/**
 * Pure debounce for [ProductBarcodeReader.liveAnalyzer]: returns a code while it has been read
 * [requiredStableReads] times in a row, so a half-focused frame never shows a wrong number.
 */
internal class StableReadTracker(private val requiredStableReads: Int) {
    private var candidate: String? = null
    private var count = 0

    @Synchronized
    fun onRead(code: String?): String? {
        val read = code?.takeIf { it.isNotBlank() }
        count = when {
            read == null -> 0
            read == candidate -> count + 1
            else -> 1
        }
        candidate = read
        return read.takeIf { count >= requiredStableReads }
    }
}
