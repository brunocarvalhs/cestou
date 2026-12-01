package br.com.brunocarvalhs.howmuch.feature.products.presentation.intent

import android.net.Uri
import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.feature.products.domain.model.CameraMode
import br.com.brunocarvalhs.howmuch.feature.products.presentation.state.ModeChangeSource

internal data class ProductPhotoIntent(
    val onImageCaptured: (Uri) -> Unit = {},
    val onRetake: () -> Unit = {},
    val onAnalyzeImage: () -> Unit = {},
    val onProductConfirmed: (Product) -> Unit = {},
    val onAnalysisItemUpdated: (Product) -> Unit = {},
    val onAnalysisItemRemoved: (String) -> Unit = {},
    val onConfirmAllAnalysisItems: () -> Unit = {},
    val onConfirmationMessageShown: () -> Unit = {},
    val onErrorMessageShown: () -> Unit = {},
    val onBarcodeDetected: (String) -> Unit = {},
    val onBarcodeMissing: () -> Unit = {},
    val onCameraModeSelected: (CameraMode, ModeChangeSource) -> Unit = { _, _ -> },
    val onBarcodeHintDismissed: () -> Unit = {}
)
