package br.com.brunocarvalhs.howmuch.feature.products.presentation.state

import android.net.Uri
import androidx.compose.runtime.Stable
import br.com.brunocarvalhs.howmuch.core.domain.model.Product

@Stable
internal data class ProductPhotoUiState(
    val capturedImageUri: Uri? = null,
    val isAnalyzing: Boolean = false,
    val analysisResult: List<Product> = emptyList(),
    val errorMessage: String? = null,
    val confirmationMessage: String? = null,
    /** Live barcode reading is on (remote toggle `feat_barcode_scan_enabled`). */
    val barcodeEnabled: Boolean = false,
    /** A scanned barcode is being looked up in the catalog. */
    val isLookingUpBarcode: Boolean = false,
    /** Bumped to make the camera take a photo by itself (barcode not in the catalog → AI). */
    val captureRequest: Int = 0
)
