package br.com.brunocarvalhs.howmuch.feature.products.presentation.components.scanner

import android.net.Uri
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.UseCaseGroup
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.com.brunocarvalhs.howmuch.feature.products.R
import timber.log.Timber
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Live camera for the product photo flow. With [barcodeEnabled] it also runs a barcode analyzer
 * on its own single-thread executor (shut down with the composable, see G11) and reports codes
 * through [onBarcodeScan]. Bumping [captureRequest] takes a photo without a tap — used when
 * a barcode isn't in the catalog and the AI must identify the product from the frame.
 */
@Composable
internal fun CameraCaptureView(
    onImageCaptured: (Uri) -> Unit,
    onGalleryClick: () -> Unit,
    barcodeEnabled: Boolean = false,
    isLookingUp: Boolean = false,
    captureRequest: Int = 0,
    onBarcodeScan: (String) -> Unit = {}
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
    val barcodeAnalyzer = remember(barcodeEnabled) {
        if (barcodeEnabled) ProductBarcodeAnalyzer { code -> currentOnBarcode.value(code) } else null
    }

    DisposableEffect(barcodeAnalyzer) {
        onDispose { barcodeAnalyzer?.close() }
    }
    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    val takePhoto: () -> Unit = {
        val photoFile = File(
            context.cacheDir,
            SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(System.currentTimeMillis()) + ".jpg"
        )
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    currentOnImageCaptured.value(Uri.fromFile(photoFile))
                }

                override fun onError(exc: ImageCaptureException) {
                    Timber.e(exc, "Photo capture failed")
                }
            }
        )
    }

    /** Requests made before this camera was shown (e.g. before a retake) must not fire again. */
    val handledRequest = remember { intArrayOf(captureRequest) }
    LaunchedEffect(captureRequest) {
        if (captureRequest != handledRequest[0]) {
            handledRequest[0] = captureRequest
            takePhoto()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = androidx.camera.core.Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val useCases = UseCaseGroup.Builder()
                        .addUseCase(preview)
                        .addUseCase(imageCapture)
                    barcodeAnalyzer?.let { analyzer ->
                        useCases.addUseCase(
                            ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also { it.setAnalyzer(analysisExecutor, analyzer) }
                        )
                    }
                    try {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            useCases.build()
                        )
                    } catch (exc: IllegalStateException) {
                        Timber.e(exc, "Camera bind failed")
                    } catch (exc: IllegalArgumentException) {
                        Timber.e(exc, "Camera bind failed")
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            }
        )

        PriceTagScannerCanvas()

        Text(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 96.dp, start = 24.dp, end = 24.dp)
                .then(if (barcodeEnabled) Modifier.testTag("photo_barcode_overlay") else Modifier),
            text = stringResource(
                if (barcodeEnabled) R.string.product_photo_instruction_barcode else R.string.product_photo_instruction
            ),
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )

        if (isLookingUp) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
                    .testTag("photo_barcode_lookup_progress"),
                color = Color.White
            )
        }

        CaptureControls(
            onGalleryClick = onGalleryClick,
            onCaptureClick = takePhoto,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
