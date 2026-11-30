package br.com.brunocarvalhs.howmuch.feature.products.presentation.viewmodel

import android.net.Uri
import br.com.brunocarvalhs.howmuch.core.analytics.contract.AnalyticsTracker
import br.com.brunocarvalhs.howmuch.core.analytics.model.AnalyticsEvents
import br.com.brunocarvalhs.howmuch.core.analytics.model.AnalyticsParams
import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.feature.products.domain.model.CameraMode
import br.com.brunocarvalhs.howmuch.feature.products.domain.model.ProductLookupResult
import br.com.brunocarvalhs.howmuch.feature.products.domain.repository.CameraModeRepository
import br.com.brunocarvalhs.howmuch.feature.products.domain.usecase.ProductBarcodeLookupUseCase
import br.com.brunocarvalhs.howmuch.feature.products.presentation.state.BarcodeHint
import br.com.brunocarvalhs.howmuch.feature.products.presentation.state.ModeChangeSource
import br.com.brunocarvalhs.howmuch.feature.products.presentation.state.ProductPhotoUiState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BarcodeScanControllerTest {

    private val lookup = mockk<ProductBarcodeLookupUseCase>()
    private val repository = mockk<CameraModeRepository>(relaxed = true) {
        coEvery { get() } returns null
    }
    private val analytics = mockk<AnalyticsTracker>(relaxed = true)
    private val state = MutableStateFlow(ProductPhotoUiState(barcodeEnabled = true))

    private fun TestScope.controller(): BarcodeScanController =
        BarcodeScanController(lookup, repository, analytics).also {
            it.attach(backgroundScope, state, SHOPPING_ID)
            it.start()
            runCurrent()
        }

    @Test
    fun `opens in barcode mode when nothing was saved`() = runTest {
        controller()

        assertEquals(CameraMode.BARCODE, state.value.cameraMode)
        assertTrue(state.value.isCameraModeReady)
    }

    @Test
    fun `opens in the saved mode`() = runTest {
        coEvery { repository.get() } returns CameraMode.PHOTO

        controller()

        assertEquals(CameraMode.PHOTO, state.value.cameraMode)
    }

    @Test
    fun `a failing read of the saved mode still opens the camera in barcode mode`() = runTest {
        coEvery { repository.get() } throws IllegalStateException("disk")

        controller()

        assertEquals(CameraMode.BARCODE, state.value.cameraMode)
        assertTrue(state.value.isCameraModeReady)
    }

    @Test
    fun `with the toggle off it is photo-only and never reads the saved mode`() = runTest {
        state.value = ProductPhotoUiState(barcodeEnabled = false)

        controller()

        assertEquals(CameraMode.PHOTO, state.value.cameraMode)
        assertTrue(state.value.isCameraModeReady)
        coVerify(exactly = 0) { repository.get() }
    }

    @Test
    fun `selecting a mode updates the state, saves it and tracks the source`() = runTest {
        val controller = controller()

        controller.selectMode(CameraMode.PHOTO, ModeChangeSource.SWIPE)
        runCurrent()

        assertEquals(CameraMode.PHOTO, state.value.cameraMode)
        coVerify { repository.save(CameraMode.PHOTO) }
        verify {
            analytics.trackEvent(
                AnalyticsEvents.PRODUCT_CAMERA_MODE_CHANGED,
                mapOf(AnalyticsParams.MODE to "photo", AnalyticsParams.SOURCE to "swipe")
            )
        }
    }

    @Test
    fun `a catalog hit fills the confirmation list`() = runTest {
        val found = Product(id = "p1", name = "Coca-Cola", quantity = 1.0, barcode = GTIN)
        coEvery { lookup(GTIN) } returns Result.success(ProductLookupResult.Found(found))
        val controller = controller()

        controller.onCode(GTIN)
        runCurrent()

        assertEquals(listOf(found), state.value.analysisResult)
        assertNull(state.value.barcodeHint)
        verify {
            analytics.trackEvent(
                AnalyticsEvents.PRODUCT_BARCODE_SCANNED,
                mapOf(AnalyticsParams.SHOPPING_ID to SHOPPING_ID, AnalyticsParams.FOUND to true)
            )
        }
    }

    @Test
    fun `a miss shows the not found hint and takes no photo`() = runTest {
        coEvery { lookup(GTIN) } returns Result.success(ProductLookupResult.NotFound)
        val controller = controller()

        controller.onCode(GTIN)
        runCurrent()

        assertEquals(BarcodeHint.NOT_FOUND, state.value.barcodeHint)
        assertNull(state.value.capturedImageUri)
        assertEquals(CameraMode.BARCODE, state.value.cameraMode)
        verify {
            analytics.trackEvent(
                AnalyticsEvents.PRODUCT_BARCODE_HINT_SHOWN,
                mapOf(AnalyticsParams.REASON to "not_found")
            )
        }
    }

    @Test
    fun `a failed lookup shows the same hint and is tracked`() = runTest {
        coEvery { lookup(GTIN) } returns Result.failure(IllegalStateException("offline"))
        val controller = controller()

        controller.onCode(GTIN)
        runCurrent()

        assertEquals(BarcodeHint.NOT_FOUND, state.value.barcodeHint)
        verify {
            analytics.trackEvent(
                AnalyticsEvents.PRODUCT_BARCODE_LOOKUP_FAILED,
                mapOf(AnalyticsParams.REASON to "IllegalStateException")
            )
        }
    }

    @Test
    fun `the same code is looked up once, until the mode changes`() = runTest {
        coEvery { lookup(GTIN) } returns Result.success(ProductLookupResult.NotFound)
        val controller = controller()

        controller.onCode(GTIN)
        runCurrent()
        controller.onCode(GTIN)
        runCurrent()
        controller.selectMode(CameraMode.PHOTO, ModeChangeSource.TAP)
        controller.selectMode(CameraMode.BARCODE, ModeChangeSource.TAP)
        controller.onCode(GTIN)
        runCurrent()

        coVerify(exactly = 2) { lookup(GTIN) }
    }

    @Test
    fun `codes are ignored in photo mode`() = runTest {
        coEvery { repository.get() } returns CameraMode.PHOTO
        val controller = controller()

        controller.onCode(GTIN)
        runCurrent()

        coVerify(exactly = 0) { lookup(any()) }
    }

    @Test
    fun `codes are ignored while a photo is on screen`() = runTest {
        val controller = controller()
        state.update { it.copy(capturedImageUri = mockk<Uri>()) }

        controller.onCode(GTIN)
        runCurrent()

        coVerify(exactly = 0) { lookup(any()) }
    }

    @Test
    fun `switching modes clears the hint`() = runTest {
        coEvery { lookup(GTIN) } returns Result.success(ProductLookupResult.NotFound)
        val controller = controller()
        controller.onCode(GTIN)
        runCurrent()

        controller.selectMode(CameraMode.PHOTO, ModeChangeSource.NOT_FOUND)

        assertNull(state.value.barcodeHint)
    }

    @Test
    fun `nothing read for 8 seconds shows the hint once`() = runTest {
        val controller = controller()

        advanceTimeBy(BARCODE_HINT_DELAY_MILLIS + 1)
        assertEquals(BarcodeHint.NOTHING_READ, state.value.barcodeHint)
        verify {
            analytics.trackEvent(
                AnalyticsEvents.PRODUCT_BARCODE_HINT_SHOWN,
                mapOf(AnalyticsParams.REASON to "nothing_read")
            )
        }

        controller.dismissHint()
        controller.selectMode(CameraMode.PHOTO, ModeChangeSource.TAP)
        controller.selectMode(CameraMode.BARCODE, ModeChangeSource.TAP)
        advanceTimeBy(BARCODE_HINT_DELAY_MILLIS + 1)

        assertNull(state.value.barcodeHint)
    }

    @Test
    fun `reading a code restarts the 8 second countdown`() = runTest {
        coEvery { lookup(GTIN) } coAnswers { Result.success(ProductLookupResult.NotFound) }
        val controller = controller()

        advanceTimeBy(BARCODE_HINT_DELAY_MILLIS - 1_000)
        controller.onCode(GTIN)
        runCurrent()
        controller.dismissHint()
        advanceTimeBy(2_000)

        assertNull(state.value.barcodeHint)
    }

    @Test
    fun `no hint timer in photo mode`() = runTest {
        coEvery { repository.get() } returns CameraMode.PHOTO
        controller()

        advanceTimeBy(BARCODE_HINT_DELAY_MILLIS * 2)

        assertNull(state.value.barcodeHint)
    }

    private companion object {
        const val GTIN = "7894900011517"
        const val SHOPPING_ID = "list1"
    }
}
