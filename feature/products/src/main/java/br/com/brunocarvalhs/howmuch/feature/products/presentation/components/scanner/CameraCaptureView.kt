package br.com.brunocarvalhs.howmuch.feature.products.presentation.components.scanner

import android.content.Context
import android.net.Uri
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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

/**
 * Live camera for the product photo flow. With [modeSelectorEnabled] it shows the mode strip
 * (sdd-063): in [CameraMode.BARCODE] a barcode analyzer runs on its own single-thread executor (shut
 * down with the composable, see G11) and reports codes through [onBarcodeScan]; in [CameraMode.PHOTO]
 * the shutter and gallery appear and the analyzer is detached. The camera is bound once per opening:
 * switching modes only attaches or detaches the analyzer, so the preview never goes black.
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
    val currentOnImageCaptured = rememberUpdatedState(onImageCaptured)
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val barcodeAnalyzer = remember(modeSelectorEnabled) {
        if (modeSelectorEnabled) ProductBarcodeAnalyzer { code -> currentOnBarcode.value(code) } else null
    }
    val imageAnalysis = remember(modeSelectorEnabled) {
        if (modeSelectorEnabled) {
            ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
        } else {
            null
        }
    }

    DisposableEffect(barcodeAnalyzer) {
        onDispose { barcodeAnalyzer?.close() }
    }
    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }
    /** Without an analyzer CameraX delivers no frames, so the photo mode doesn't run ML Kit at all. */
    LaunchedEffect(mode, imageAnalysis, barcodeAnalyzer) {
        if (imageAnalysis == null || barcodeAnalyzer == null) return@LaunchedEffect
        if (mode == CameraMode.BARCODE) {
            imageAnalysis.setAnalyzer(analysisExecutor, barcodeAnalyzer)
        } else {
            imageAnalysis.clearAnalyzer()
        }
    }

    val takePhoto: () -> Unit = { takePhoto(context, imageCapture) { currentOnImageCaptured.value(it) } }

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
        PriceTagScannerCanvas(aspect = guideAspect)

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

        if (isLookingUp) {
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
            onModeChange = onModeChange,
            onHintDismiss = onHintDismiss,
            onGalleryClick = onGalleryClick,
            onCaptureClick = takePhoto,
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
    onModeChange: (CameraMode, ModeChangeSource) -> Unit,
    onHintDismiss: () -> Unit,
    onGalleryClick: () -> Unit,
    onCaptureClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showControls = !modeSelectorEnabled || mode == CameraMode.PHOTO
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
        if (modeSelectorEnabled) {
            CameraModeSelector(selected = mode, onSelect = onModeChange)
            Spacer(modifier = Modifier.height(16.dp))
        }
        ShutterRow(visible = showControls, onGalleryClick = onGalleryClick, onCaptureClick = onCaptureClick)
    }
}

/** Fixed-height slot for the shutter row; it fades in and out without moving the mode strip. */
@Composable
private fun ShutterRow(visible: Boolean, onGalleryClick: () -> Unit, onCaptureClick: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().height(CONTROLS_HEIGHT), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
            CaptureControls(onGalleryClick = onGalleryClick, onCaptureClick = onCaptureClick)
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
