package br.com.brunocarvalhs.howmuch.feature.products.presentation.viewmodel

import br.com.brunocarvalhs.howmuch.core.analytics.contract.AnalyticsTracker
import br.com.brunocarvalhs.howmuch.core.analytics.model.AnalyticsEvents
import br.com.brunocarvalhs.howmuch.core.analytics.model.AnalyticsParams
import br.com.brunocarvalhs.howmuch.feature.products.domain.model.CameraMode
import br.com.brunocarvalhs.howmuch.feature.products.domain.model.ProductLookupResult
import br.com.brunocarvalhs.howmuch.feature.products.domain.repository.CameraModeRepository
import br.com.brunocarvalhs.howmuch.feature.products.domain.usecase.ProductBarcodeLookupUseCase
import br.com.brunocarvalhs.howmuch.feature.products.presentation.state.BarcodeHint
import br.com.brunocarvalhs.howmuch.feature.products.presentation.state.ModeChangeSource
import br.com.brunocarvalhs.howmuch.feature.products.presentation.state.ProductPhotoUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/** `source` of [AnalyticsEvents.PRODUCT_PHOTO_SCAN_PERFORMED] when the catalog identified the product. */
private const val SCAN_SOURCE_BARCODE = "barcode"

/**
 * Barcode side of the product camera (sdd-063): camera mode (and remembering it), catalog lookup
 * of the code read when the user taps the shutter, and the "not found" / "no barcode" hints.
 * Kept out of [ProductPhotoViewModel] so the photo flow stays small and this logic is testable
 * without Android. Unscoped: each ViewModel gets its own instance and hands it its scope and state
 * through [attach].
 */
internal class BarcodeScanController @Inject constructor(
    private val lookup: ProductBarcodeLookupUseCase,
    private val modeRepository: CameraModeRepository,
    private val analytics: AnalyticsTracker,
) {
    private lateinit var scope: CoroutineScope
    private lateinit var state: MutableStateFlow<ProductPhotoUiState>
    private var shoppingId: String = ""

    /** Binds the controller to its ViewModel; call once, before [start]. */
    fun attach(scope: CoroutineScope, state: MutableStateFlow<ProductPhotoUiState>, shoppingId: String) {
        this.scope = scope
        this.state = state
        this.shoppingId = shoppingId
    }

    /** Loads the saved mode (BARCODE the first time). With the toggle off, the camera is photo-only. */
    fun start() {
        if (!state.value.barcodeEnabled) {
            state.update { it.copy(cameraMode = CameraMode.PHOTO, isCameraModeReady = true) }
            return
        }
        scope.launch {
            val saved = runCatching { modeRepository.get() }
                .onFailure { Timber.e(it, "Could not read the saved camera mode") }
                .getOrNull()
            state.update { it.copy(cameraMode = saved ?: CameraMode.BARCODE, isCameraModeReady = true) }
        }
    }

    fun selectMode(mode: CameraMode, source: ModeChangeSource) {
        if (!state.value.barcodeEnabled || mode == state.value.cameraMode) return
        state.update { it.copy(cameraMode = mode, barcodeHint = null) }
        analytics.trackEvent(
            AnalyticsEvents.PRODUCT_CAMERA_MODE_CHANGED,
            mapOf(AnalyticsParams.MODE to mode.analyticsValue, AnalyticsParams.SOURCE to source.analyticsValue)
        )
        scope.launch {
            runCatching { modeRepository.save(mode) }.onFailure { Timber.e(it, "Could not save the camera mode") }
        }
    }

    /**
     * A catalog hit goes straight to the confirmation list; a miss or a lookup error shows the
     * "not found" hint (no automatic photo: the user chose the mode). Each code comes from a shutter
     * tap, so a repeated code is looked up again. Ignored outside BARCODE mode and while anything
     * else is in progress.
     */
    fun onCode(code: String) {
        val current = state.value
        val busy = current.isAnalyzing || current.isLookingUpBarcode || current.capturedImageUri != null ||
            current.analysisResult.isNotEmpty()
        if (current.cameraMode != CameraMode.BARCODE || busy) return
        state.update { it.copy(isLookingUpBarcode = true, barcodeHint = null, errorMessage = null) }

        scope.launch {
            val result = lookup(code).onFailure { error ->
                analytics.trackEvent(
                    AnalyticsEvents.PRODUCT_BARCODE_LOOKUP_FAILED,
                    mapOf(AnalyticsParams.REASON to error::class.simpleName.orEmpty())
                )
            }
            val found = (result.getOrNull() as? ProductLookupResult.Found)?.product
            analytics.trackEvent(
                AnalyticsEvents.PRODUCT_BARCODE_SCANNED,
                mapOf(AnalyticsParams.SHOPPING_ID to shoppingId, AnalyticsParams.FOUND to (found != null))
            )
            if (found != null) {
                analytics.trackEvent(
                    AnalyticsEvents.PRODUCT_PHOTO_SCAN_PERFORMED,
                    mapOf(
                        AnalyticsParams.SHOPPING_ID to shoppingId,
                        AnalyticsParams.RESULT_COUNT to 1,
                        AnalyticsParams.SOURCE to SCAN_SOURCE_BARCODE
                    )
                )
                state.update { it.copy(isLookingUpBarcode = false, analysisResult = listOf(found)) }
            } else {
                state.update { it.copy(isLookingUpBarcode = false) }
                showHint(BarcodeHint.NOT_FOUND)
            }
        }
    }

    fun dismissHint() {
        state.update { it.copy(barcodeHint = null) }
    }

    /** The shutter photo had no readable barcode: offer the AI photo instead. */
    fun onBarcodeMissing() {
        if (state.value.cameraMode != CameraMode.BARCODE) return
        state.update { it.copy(barcodeHint = BarcodeHint.NO_BARCODE) }
        analytics.trackEvent(
            AnalyticsEvents.PRODUCT_BARCODE_HINT_SHOWN,
            mapOf(AnalyticsParams.REASON to BarcodeHint.NO_BARCODE.analyticsValue)
        )
    }

    private fun showHint(hint: BarcodeHint) {
        state.update { it.copy(barcodeHint = hint) }
        analytics.trackEvent(
            AnalyticsEvents.PRODUCT_BARCODE_HINT_SHOWN,
            mapOf(AnalyticsParams.REASON to hint.analyticsValue)
        )
    }
}

private val CameraMode.analyticsValue: String
    get() = when (this) {
        CameraMode.BARCODE -> "barcode"
        CameraMode.PHOTO -> "photo"
    }

private val ModeChangeSource.analyticsValue: String
    get() = name.lowercase()

private val BarcodeHint.analyticsValue: String
    get() = name.lowercase()
