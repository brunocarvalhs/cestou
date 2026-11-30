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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/** After this long in BARCODE mode without reading anything, suggest the AI photo. */
internal const val BARCODE_HINT_DELAY_MILLIS = 8_000L

/** `source` of [AnalyticsEvents.PRODUCT_PHOTO_SCAN_PERFORMED] when the catalog identified the product. */
private const val SCAN_SOURCE_BARCODE = "barcode"

/**
 * Barcode side of the product camera (sdd-063): camera mode (and remembering it), catalog lookup,
 * the "not found" / "nothing read" hints and their timer. Kept out of [ProductPhotoViewModel] so the
 * photo flow stays small and this logic is testable without Android. Unscoped: each ViewModel gets
 * its own instance and hands it its scope and state through [attach].
 */
internal class BarcodeScanController @Inject constructor(
    private val lookup: ProductBarcodeLookupUseCase,
    private val modeRepository: CameraModeRepository,
    private val analytics: AnalyticsTracker,
) {
    private lateinit var scope: CoroutineScope
    private lateinit var state: MutableStateFlow<ProductPhotoUiState>
    private var shoppingId: String = ""

    /** Last code sent to the catalog; the camera keeps reading it while it stays in frame. */
    private var lastCode: String? = null
    private var hintJob: Job? = null

    /** The "nothing read" hint shows at most once per camera opening. */
    private var nothingReadShown = false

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
            armHintTimer()
        }
    }

    fun selectMode(mode: CameraMode, source: ModeChangeSource) {
        if (!state.value.barcodeEnabled || mode == state.value.cameraMode) return
        lastCode = null
        state.update { it.copy(cameraMode = mode, barcodeHint = null) }
        analytics.trackEvent(
            AnalyticsEvents.PRODUCT_CAMERA_MODE_CHANGED,
            mapOf(AnalyticsParams.MODE to mode.analyticsValue, AnalyticsParams.SOURCE to source.analyticsValue)
        )
        scope.launch {
            runCatching { modeRepository.save(mode) }.onFailure { Timber.e(it, "Could not save the camera mode") }
        }
        armHintTimer()
    }

    /**
     * A catalog hit goes straight to the confirmation list; a miss or a lookup error shows the
     * "not found" hint (no automatic photo: the user chose the mode). Ignored outside BARCODE mode,
     * while anything else is in progress, and for the code already looked up.
     */
    fun onCode(code: String) {
        val current = state.value
        val busy = current.isAnalyzing || current.isLookingUpBarcode || current.capturedImageUri != null ||
            current.analysisResult.isNotEmpty()
        if (current.cameraMode != CameraMode.BARCODE || busy || code == lastCode) return
        lastCode = code
        hintJob?.cancel()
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

    /** Back to the camera after a photo: the same code may be looked up again. */
    fun onRetake() {
        lastCode = null
    }

    private fun armHintTimer() {
        hintJob?.cancel()
        if (state.value.cameraMode != CameraMode.BARCODE || nothingReadShown) return
        hintJob = scope.launch {
            delay(BARCODE_HINT_DELAY_MILLIS)
            val current = state.value
            val idle = current.cameraMode == CameraMode.BARCODE && current.barcodeHint == null &&
                !current.isLookingUpBarcode && current.analysisResult.isEmpty()
            if (idle) {
                nothingReadShown = true
                showHint(BarcodeHint.NOTHING_READ)
            }
        }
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
