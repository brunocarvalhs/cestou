package br.com.brunocarvalhs.howmuch.feature.products.presentation.components.scanner

import android.content.Context
import android.net.Uri
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.UseCaseGroup
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.com.brunocarvalhs.howmuch.feature.products.R
import br.com.brunocarvalhs.howmuch.feature.products.domain.model.CameraMode
import br.com.brunocarvalhs.howmuch.feature.products.presentation.state.BarcodeHint
import br.com.brunocarvalhs.howmuch.feature.products.presentation.state.ModeChangeSource
import timber.log.Timber
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.Executor
import java.util.concurrent.Executors

/** Shutter row height (80dp button + 48dp bottom padding), reserved so the mode strip never moves. */
private val CONTROLS_HEIGHT = 128.dp

/** Room for the two-line instruction under its 96dp top padding. */
private val GUIDE_TOP_INSET = 168.dp

/** Shutter row plus the mode strip (48dp) and its 16dp gap. */
private val GUIDE_BOTTOM_INSET_WITH_MODES = 192.dp

/** Detected-code chip and its gap, above the mode strip in the barcode mode. */
private val DETECTED_CODE_HEIGHT = 56.dp

/**
 * Live camera for the product photo flow. With [modeSelectorEnabled] it shows the mode strip
 * (sdd-063). Nothing is read until the shutter is tapped: in [CameraMode.BARCODE] the tap takes an
 * in-memory photo and reads its barcode ([onBarcodeScan], or [onBarcodeMissing] when there is none);
 * in [CameraMode.PHOTO] it saves the photo for the AI ([onImageCaptured]) and the gallery shows up.
 * The camera is bound once per opening, so switching modes never blacks out the preview.
 */
@Composable
internal fun CameraCaptureView(
    onImageCaptured: (Uri) -> Unit,
    onGalleryClick: () -> Unit,
    modeSelectorEnabled: Boolean = false,
    mode: CameraMode = CameraMode.PHOTO,
    isLookingUp: Boolean = false,
    hint: BarcodeHint? = null,
    onModeChange: (CameraMode, ModeChangeSource) -> Unit = { _, _ -> },
    onBarcodeScan: (String) -> Unit = {},
    onBarcodeMissing: () -> Unit = {},
    onHintDismiss: () -> Unit = {},
) {
    if (LocalInspectionMode.current) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black))
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val imageCapture = remember { ImageCapture.Builder().build() }
    val currentOnBarcode = rememberUpdatedState(onBarcodeScan)
    val currentOnBarcodeMissing = rememberUpdatedState(onBarcodeMissing)
    val currentOnImageCaptured = rememberUpdatedState(onImageCaptured)
    val barcodeReader = remember(modeSelectorEnabled) { if (modeSelectorEnabled) ProductBarcodeReader() else null }
    var isReading by remember { mutableStateOf(false) }
    val readsBarcode = modeSelectorEnabled && mode == CameraMode.BARCODE

    /** Code currently seen in the viewfinder: shown to the user, looked up only on the shutter tap. */
    var detectedCode by remember { mutableStateOf<String?>(null) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val imageAnalysis = remember(modeSelectorEnabled) {
        if (modeSelectorEnabled) {
            ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
        } else {
            null
        }
    }

    DisposableEffect(barcodeReader) {
        onDispose { barcodeReader?.close() }
    }
    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }
    /** Viewfinder reading runs only in the barcode mode; without an analyzer CameraX delivers no frames. */
    LaunchedEffect(readsBarcode, imageAnalysis, barcodeReader) {
        if (imageAnalysis == null || barcodeReader == null) return@LaunchedEffect
        if (readsBarcode) {
            imageAnalysis.setAnalyzer(analysisExecutor, barcodeReader.liveAnalyzer { detectedCode = it })
        } else {
            imageAnalysis.clearAnalyzer()
            detectedCode = null
        }
    }

    val onShutter: () -> Unit = {
        val seen = detectedCode
        if (readsBarcode && barcodeReader != null) {
            when {
                isReading || isLookingUp -> Unit
                seen != null -> currentOnBarcode.value(seen)
                else -> {
                    isReading = true
                    readBarcode(context, imageCapture, barcodeReader) { code ->
                        isReading = false
                        if (code != null) currentOnBarcode.value(code) else currentOnBarcodeMissing.value()
                    }
                }
            }
        } else {
            takePhoto(context, imageCapture) { currentOnImageCaptured.value(it) }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PreviewView(ctx).also { previewView ->
                    bindCamera(ctx, lifecycleOwner, previewView, imageCapture, imageAnalysis)
                }
            }
        )

        val shownMode = if (modeSelectorEnabled) mode else CameraMode.PHOTO
        val guideAspect by animateFloatAsState(
            targetValue = if (shownMode == CameraMode.BARCODE) GUIDE_ASPECT_BARCODE else GUIDE_ASPECT_PHOTO,
            label = "cameraGuideAspect"
        )
        PriceTagScannerCanvas(
            aspect = { guideAspect },
            topInset = GUIDE_TOP_INSET,
            bottomInset = when {
                readsBarcode -> GUIDE_BOTTOM_INSET_WITH_MODES + DETECTED_CODE_HEIGHT
                modeSelectorEnabled -> GUIDE_BOTTOM_INSET_WITH_MODES
                else -> CONTROLS_HEIGHT
            },
            highlighted = readsBarcode && detectedCode != null
        )

        Crossfade(
            targetState = shownMode,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 96.dp, start = 24.dp, end = 24.dp),
            label = "cameraInstruction"
        ) { instructionMode ->
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (instructionMode == CameraMode.BARCODE) {
                            Modifier.testTag("photo_barcode_overlay")
                        } else {
                            Modifier
                        }
                    ),
                text = stringResource(
                    if (instructionMode == CameraMode.BARCODE) {
                        R.string.product_photo_instruction_barcode
                    } else {
                        R.string.product_photo_instruction
                    }
                ),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
        }

        if (isLookingUp || isReading) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
                    .testTag("photo_barcode_lookup_progress"),
                color = Color.White
            )
        }

        CameraBottomBar(
            modeSelectorEnabled = modeSelectorEnabled,
            mode = mode,
            hint = hint,
            detectedCode = detectedCode.takeIf { readsBarcode },
            onModeChange = onModeChange,
            onHintDismiss = onHintDismiss,
            onGalleryClick = onGalleryClick,
            onCaptureClick = onShutter,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

/** Hint, mode strip and shutter row, stacked so the strip stays put when the shutter hides. */
@Composable
private fun CameraBottomBar(
    modeSelectorEnabled: Boolean,
    mode: CameraMode,
    hint: BarcodeHint?,
    detectedCode: String?,
    onModeChange: (CameraMode, ModeChangeSource) -> Unit,
    onHintDismiss: () -> Unit,
    onGalleryClick: () -> Unit,
    onCaptureClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showGallery = !modeSelectorEnabled || mode == CameraMode.PHOTO
    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        AnimatedVisibility(
            visible = hint != null && mode == CameraMode.BARCODE,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            hint?.let {
                BarcodeHintBanner(
                    hint = it,
                    onUseAi = {
                        val source =
                            if (it == BarcodeHint.NOT_FOUND) ModeChangeSource.NOT_FOUND else ModeChangeSource.HINT
                        onModeChange(CameraMode.PHOTO, source)
                    },
                    onDismiss = onHintDismiss,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
        }
        AnimatedVisibility(visible = detectedCode != null, enter = fadeIn(), exit = fadeOut()) {
            /** Keeps the last number while fading out instead of collapsing mid-animation. */
            val shown = remember { mutableStateOf("") }
            detectedCode?.let { shown.value = it }
            DetectedBarcodeChip(code = shown.value, modifier = Modifier.padding(bottom = 12.dp))
        }
        if (modeSelectorEnabled) {
            CameraModeSelector(selected = mode, onSelect = onModeChange)
            Spacer(modifier = Modifier.height(16.dp))
        }
        Box(modifier = Modifier.fillMaxWidth().height(CONTROLS_HEIGHT), contentAlignment = Alignment.TopCenter) {
            CaptureControls(onGalleryClick = onGalleryClick, onCaptureClick = onCaptureClick, showGallery = showGallery)
        }
    }
}

private fun bindCamera(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    previewView: PreviewView,
    imageCapture: ImageCapture,
    imageAnalysis: ImageAnalysis?,
) {
    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
    cameraProviderFuture.addListener({
        val cameraProvider = cameraProviderFuture.get()
        val preview = androidx.camera.core.Preview.Builder().build().also {
            it.surfaceProvider = previewView.surfaceProvider
        }
        val useCases = UseCaseGroup.Builder()
            .addUseCase(preview)
            .addUseCase(imageCapture)
        imageAnalysis?.let { useCases.addUseCase(it) }
        try {
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, useCases.build())
        } catch (exc: IllegalStateException) {
            Timber.e(exc, "Camera bind failed")
        } catch (exc: IllegalArgumentException) {
            Timber.e(exc, "Camera bind failed")
        }
    }, ContextCompat.getMainExecutor(context))
}

private fun takePhoto(context: Context, imageCapture: ImageCapture, onSaved: (Uri) -> Unit) {
    val photoFile = File(
        context.cacheDir,
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(System.currentTimeMillis()) + ".jpg"
    )
    val mainExecutor: Executor = ContextCompat.getMainExecutor(context)
    imageCapture.takePicture(
        ImageCapture.OutputFileOptions.Builder(photoFile).build(),
        mainExecutor,
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                onSaved(Uri.fromFile(photoFile))
            }

            override fun onError(exc: ImageCaptureException) {
                Timber.e(exc, "Photo capture failed")
            }
        }
    )
}

/** In-memory capture (no file) handed to the barcode reader; the result comes back on the main thread. */
private fun readBarcode(
    context: Context,
    imageCapture: ImageCapture,
    reader: ProductBarcodeReader,
    onResult: (String?) -> Unit,
) {
    imageCapture.takePicture(
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                reader.read(image, onResult)
            }

            override fun onError(exception: ImageCaptureException) {
                Timber.e(exception, "Barcode capture failed")
                onResult(null)
            }
        }
    )
}
