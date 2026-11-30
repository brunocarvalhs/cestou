package br.com.brunocarvalhs.howmuch.feature.products.presentation.state

import android.net.Uri
import androidx.compose.runtime.Stable
import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.feature.products.domain.model.CameraMode

@Stable
internal data class ProductPhotoUiState(
    val capturedImageUri: Uri? = null,
    val isAnalyzing: Boolean = false,
    val analysisResult: List<Product> = emptyList(),
    val errorMessage: String? = null,
    val confirmationMessage: String? = null,
    /** Barcode reading is available (remote toggle `feat_barcode_scan_enabled`): shows the mode selector. */
    val barcodeEnabled: Boolean = false,
    /** What the camera does with the frame; only BARCODE reads codes. */
    val cameraMode: CameraMode = CameraMode.PHOTO,
    /** False while the saved mode loads, so the camera never opens in one mode and jumps to the other. */
    val isCameraModeReady: Boolean = false,
    /** A scanned barcode is being looked up in the catalog. */
    val isLookingUpBarcode: Boolean = false,
    /** Way out offered when the barcode isn't helping; null when nothing is shown. */
    val barcodeHint: BarcodeHint? = null
)

/** Why the barcode camera suggests switching to the AI photo. */
internal enum class BarcodeHint { NOT_FOUND, NOTHING_READ }

/** How the camera mode changed, for analytics. */
internal enum class ModeChangeSource { TAP, SWIPE, NOT_FOUND, HINT }
