package br.com.brunocarvalhs.howmuch.feature.products.presentation.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import br.com.brunocarvalhs.howmuch.core.analytics.contract.AnalyticsTracker
import br.com.brunocarvalhs.howmuch.core.analytics.extensions.trackAction
import br.com.brunocarvalhs.howmuch.core.analytics.model.AnalyticsElements
import br.com.brunocarvalhs.howmuch.core.analytics.model.AnalyticsEvents
import br.com.brunocarvalhs.howmuch.core.analytics.model.AnalyticsParams
import br.com.brunocarvalhs.howmuch.core.analytics.service.FirstTimeEventTracker
import br.com.brunocarvalhs.howmuch.core.domain.model.FeedbackMoment
import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.core.domain.services.FeedbackPromptRequester
import br.com.brunocarvalhs.howmuch.core.remoteconfig.contract.FeatureFlagService
import br.com.brunocarvalhs.howmuch.core.remoteconfig.model.FeatureFlagKeys
import br.com.brunocarvalhs.howmuch.core.remoteconfig.model.RemoteConfigDefaults
import br.com.brunocarvalhs.howmuch.feature.products.R
import br.com.brunocarvalhs.howmuch.feature.products.domain.exception.ImageUnreadableException
import br.com.brunocarvalhs.howmuch.feature.products.domain.model.ProductLookupResult
import br.com.brunocarvalhs.howmuch.feature.products.domain.usecase.ProductAnalyzeImageUseCase
import br.com.brunocarvalhs.howmuch.feature.products.domain.usecase.ProductBarcodeLookupUseCase
import br.com.brunocarvalhs.howmuch.feature.products.domain.usecase.ProductSaveUseCase
import br.com.brunocarvalhs.howmuch.feature.products.navigation.ProductPickerRoute
import br.com.brunocarvalhs.howmuch.feature.products.presentation.helper.ProductAddSession
import br.com.brunocarvalhs.howmuch.feature.products.presentation.intent.ProductPhotoIntent
import br.com.brunocarvalhs.howmuch.feature.products.presentation.state.ProductPhotoUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val SOURCE_PHOTO_SCAN = "photo_scan"

private const val FEATURE_PHOTO_SCAN = "photo_scan"

/** `source` of [AnalyticsEvents.PRODUCT_PHOTO_SCAN_PERFORMED]: how the products were identified. */
private const val SCAN_SOURCE_BARCODE = "barcode"
private const val SCAN_SOURCE_PHOTO = "photo"

@HiltViewModel
internal class ProductPhotoViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
    private val analyzeImageUseCase: ProductAnalyzeImageUseCase,
    private val saveUseCase: ProductSaveUseCase,
    private val analyticsTracker: AnalyticsTracker,
    private val firstTimeEventTracker: FirstTimeEventTracker,
    private val addSession: ProductAddSession,
    private val feedbackPromptRequester: FeedbackPromptRequester,
    private val barcodeLookupUseCase: ProductBarcodeLookupUseCase,
    featureFlags: FeatureFlagService
) : ViewModel() {
    private val shopping = savedStateHandle.toRoute<ProductPickerRoute>(ProductPickerRoute.typeMap).shopping

    private val _uiState = MutableStateFlow(
        ProductPhotoUiState(
            barcodeEnabled = featureFlags.isEnabled(
                FeatureFlagKeys.BARCODE_SCAN_ENABLED,
                RemoteConfigDefaults.BARCODE_SCAN_ENABLED_DEFAULT
            )
        )
    )
    val uiState = _uiState.asStateFlow()

    /** Last code sent to the catalog; the camera keeps reading it while it stays in frame. */
    private var lastLookedUpBarcode: String? = null

    init {
        addSession.onOpened()
        analyticsTracker.trackAction(AnalyticsElements.PRODUCT_PICKER_PHOTO_SCAN_OPENED)
        firstTimeEventTracker.trackFeatureFirstUsed(FEATURE_PHOTO_SCAN)
    }

    val intent = ProductPhotoIntent(
        onImageCaptured = { uri -> onImageCaptured(uri) },
        onRetake = { retake() },
        onAnalyzeImage = { analyzeImage() },
        onProductConfirmed = { product -> onProductConfirmed(product) },
        onAnalysisItemUpdated = { product -> updateAnalysisItem(product) },
        onAnalysisItemRemoved = { id -> removeAnalysisItem(id) },
        onConfirmAllAnalysisItems = { confirmAllAnalysisItems() },
        onConfirmationMessageShown = { onConfirmationMessageShown() },
        onErrorMessageShown = { onErrorMessageShown() },
        onBarcodeDetected = { code -> onBarcodeDetected(code) }
    )

    private fun onImageCaptured(uri: Uri) {
        _uiState.update { it.copy(capturedImageUri = uri) }
    }

    private fun retake() {
        analyticsTracker.trackAction(AnalyticsElements.PRODUCT_PHOTO_RETAKE)
        lastLookedUpBarcode = null
        _uiState.update { it.copy(capturedImageUri = null, analysisResult = emptyList(), errorMessage = null) }
    }

    /**
     * Barcode first: a catalog hit goes straight to the confirmation list. A miss (or a lookup
     * error) asks the camera for a photo, which then runs the OCR → AI path of [analyzeImage].
     * Ignored while anything else is in progress or already on screen.
     */
    private fun onBarcodeDetected(code: String) {
        val state = _uiState.value
        val busy = state.isAnalyzing || state.isLookingUpBarcode || state.capturedImageUri != null ||
            state.analysisResult.isNotEmpty()
        if (!state.barcodeEnabled || busy || code == lastLookedUpBarcode) return
        lastLookedUpBarcode = code

        viewModelScope.launch {
            _uiState.update { it.copy(isLookingUpBarcode = true, errorMessage = null) }
            val lookup = barcodeLookupUseCase(code).onFailure { error ->
                analyticsTracker.trackEvent(
                    AnalyticsEvents.PRODUCT_BARCODE_LOOKUP_FAILED,
                    mapOf(AnalyticsParams.REASON to error::class.simpleName.orEmpty())
                )
            }
            val found = (lookup.getOrNull() as? ProductLookupResult.Found)?.product
            analyticsTracker.trackEvent(
                AnalyticsEvents.PRODUCT_BARCODE_SCANNED,
                mapOf(AnalyticsParams.SHOPPING_ID to shopping.id, AnalyticsParams.FOUND to (found != null))
            )
            if (found != null) {
                analyticsTracker.trackEvent(
                    AnalyticsEvents.PRODUCT_PHOTO_SCAN_PERFORMED,
                    mapOf(
                        AnalyticsParams.SHOPPING_ID to shopping.id,
                        AnalyticsParams.RESULT_COUNT to 1,
                        AnalyticsParams.SOURCE to SCAN_SOURCE_BARCODE
                    )
                )
            }
            _uiState.update {
                if (found != null) {
                    it.copy(isLookingUpBarcode = false, analysisResult = listOf(found))
                } else {
                    it.copy(isLookingUpBarcode = false, captureRequest = it.captureRequest + 1)
                }
            }
        }
    }

    private fun analyzeImage() {
        val uri = _uiState.value.capturedImageUri ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzing = true, errorMessage = null) }

            analyzeImageUseCase(uri.toString())
                .onSuccess { products ->
                    analyticsTracker.trackEvent(
                        AnalyticsEvents.PRODUCT_PHOTO_SCAN_PERFORMED,
                        mapOf(
                            AnalyticsParams.SHOPPING_ID to shopping.id,
                            AnalyticsParams.RESULT_COUNT to products.size,
                            AnalyticsParams.SOURCE to SCAN_SOURCE_PHOTO
                        )
                    )
                    _uiState.update {
                        it.copy(
                            isAnalyzing = false,
                            analysisResult = products,
                            errorMessage = if (products.isEmpty()) {
                                context.getString(R.string.product_photo_error_no_products_found)
                            } else {
                                null
                            }
                        )
                    }
                }
                .onFailure { error ->
                    if (error is ImageUnreadableException) {
                        _uiState.update {
                            it.copy(
                                isAnalyzing = false,
                                errorMessage = context.getString(R.string.product_error_load_image)
                            )
                        }
                        return@onFailure
                    }
                    analyticsTracker.trackEvent(
                        AnalyticsEvents.PRODUCT_PHOTO_SCAN_FAILED,
                        mapOf(
                            AnalyticsParams.REASON to error::class.simpleName.orEmpty()
                        )
                    )
                    _uiState.update {
                        it.copy(
                            isAnalyzing = false,
                            errorMessage = context.getString(R.string.product_photo_error_analysis_failed)
                        )
                    }
                }
        }
    }

    private fun onProductConfirmed(product: Product) {
        viewModelScope.launch {
            saveUseCase(product = product, shoppingId = shopping.id)
                .onSuccess {
                    addSession.onProductAdded()
                    analyticsTracker.trackEvent(
                        AnalyticsEvents.PRODUCT_ADDED,
                        mapOf(
                            AnalyticsParams.SHOPPING_ID to shopping.id,
                            AnalyticsParams.PRODUCT_ID to product.id,
                            AnalyticsParams.SOURCE to SOURCE_PHOTO_SCAN
                        )
                    )
                    feedbackPromptRequester.onMoment(FeedbackMoment.PHOTO_SCAN_CONFIRMED)
                }
            _uiState.update { state ->
                state.copy(
                    analysisResult = state.analysisResult.filterNot { it.id == product.id },
                    confirmationMessage = context.getString(R.string.product_photo_item_added, product.name)
                )
            }
        }
    }

    private fun updateAnalysisItem(product: Product) {
        _uiState.update { state ->
            state.copy(analysisResult = state.analysisResult.map { if (it.id == product.id) product else it })
        }
    }

    private fun removeAnalysisItem(id: String) {
        _uiState.update { state ->
            val remaining = state.analysisResult.filterNot { it.id == id }
            state.copy(
                analysisResult = remaining,
                capturedImageUri = if (remaining.isEmpty()) null else state.capturedImageUri
            )
        }
    }

    private fun confirmAllAnalysisItems() {
        val items = _uiState.value.analysisResult
        if (items.isEmpty()) return

        viewModelScope.launch {
            items.forEach { product -> saveUseCase(product = product, shoppingId = shopping.id) }
            addSession.onProductAdded()
            analyticsTracker.trackEvent(
                AnalyticsEvents.PRODUCT_ADDED,
                mapOf(
                    AnalyticsParams.SHOPPING_ID to shopping.id,
                    AnalyticsParams.SOURCE to SOURCE_PHOTO_SCAN,
                    AnalyticsParams.ITEMS_COUNT to items.size
                )
            )
            feedbackPromptRequester.onMoment(FeedbackMoment.PHOTO_SCAN_CONFIRMED)
            _uiState.update {
                it.copy(
                    analysisResult = emptyList(),
                    capturedImageUri = null,
                    confirmationMessage = context.resources.getQuantityString(
                        R.plurals.product_photo_items_added,
                        items.size,
                        items.size
                    )
                )
            }
        }
    }

    private fun onConfirmationMessageShown() {
        _uiState.update { it.copy(confirmationMessage = null) }
    }

    private fun onErrorMessageShown() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
