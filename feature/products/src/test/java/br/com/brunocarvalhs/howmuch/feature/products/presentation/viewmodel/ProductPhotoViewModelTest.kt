package br.com.brunocarvalhs.howmuch.feature.products.presentation.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.brunocarvalhs.howmuch.core.analytics.contract.AnalyticsTracker
import br.com.brunocarvalhs.howmuch.core.analytics.model.AnalyticsElements
import br.com.brunocarvalhs.howmuch.core.analytics.model.AnalyticsEvents
import br.com.brunocarvalhs.howmuch.core.analytics.model.AnalyticsParams
import br.com.brunocarvalhs.howmuch.core.domain.model.FeedbackMoment
import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.core.domain.model.Shopping
import br.com.brunocarvalhs.howmuch.core.domain.services.FeedbackPromptRequester
import br.com.brunocarvalhs.howmuch.core.navigation.navJson
import br.com.brunocarvalhs.howmuch.core.remoteconfig.contract.FeatureFlagService
import br.com.brunocarvalhs.howmuch.core.remoteconfig.model.FeatureFlagKeys
import br.com.brunocarvalhs.howmuch.feature.products.R
import br.com.brunocarvalhs.howmuch.feature.products.domain.exception.ImageUnreadableException
import br.com.brunocarvalhs.howmuch.feature.products.domain.model.ProductLookupResult
import br.com.brunocarvalhs.howmuch.feature.products.domain.usecase.ProductAnalyzeImageUseCase
import br.com.brunocarvalhs.howmuch.feature.products.domain.usecase.ProductBarcodeLookupUseCase
import br.com.brunocarvalhs.howmuch.feature.products.domain.usecase.ProductSaveUseCase
import br.com.brunocarvalhs.howmuch.feature.products.presentation.helper.ProductAddSession
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@OptIn(ExperimentalCoroutinesApi::class)
class ProductPhotoViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val analyzeImageUseCase = mockk<ProductAnalyzeImageUseCase>()
    private val saveUseCase = mockk<ProductSaveUseCase>(relaxed = true)
    private val analyticsTracker = mockk<AnalyticsTracker>(relaxed = true)

    private val shopping = Shopping(
        id = "list1",
        title = "Weekly Groceries",
        description = "",
        price = 0.0,
        status = Shopping.Status.NEW,
        users = emptyList(),
        roles = emptyMap()
    )

    private val feedbackPromptRequester = mockk<FeedbackPromptRequester>(relaxed = true)
    private val barcodeLookupUseCase = mockk<ProductBarcodeLookupUseCase>()
    private val featureFlags = mockk<FeatureFlagService> {
        every { isEnabled(any(), any()) } returns true
    }

    private fun viewModel(): ProductPhotoViewModel {
        val savedStateHandle = SavedStateHandle(mapOf("shopping" to navJson.encodeToString(shopping)))
        return ProductPhotoViewModel(
            context,
            savedStateHandle,
            analyzeImageUseCase,
            saveUseCase,
            analyticsTracker,
            mockk(relaxed = true),
            ProductAddSession(),
            feedbackPromptRequester,
            barcodeLookupUseCase,
            featureFlags
        )
    }

    @Test
    fun `a barcode found in the catalog goes straight to the confirmation list`() = runTest {
        val found = Product(id = "p1", name = "Coca-Cola", quantity = 1.0, barcode = GTIN)
        coEvery { barcodeLookupUseCase(GTIN) } returns Result.success(ProductLookupResult.Found(found))
        val vm = viewModel()

        vm.intent.onBarcodeDetected(GTIN)

        assertEquals(listOf(found), vm.uiState.value.analysisResult)
        assertFalse(vm.uiState.value.isLookingUpBarcode)
        assertEquals(0, vm.uiState.value.captureRequest)
        verify {
            analyticsTracker.trackEvent(
                AnalyticsEvents.PRODUCT_BARCODE_SCANNED,
                mapOf(AnalyticsParams.SHOPPING_ID to "list1", AnalyticsParams.FOUND to true)
            )
        }
        verify {
            analyticsTracker.trackEvent(
                AnalyticsEvents.PRODUCT_PHOTO_SCAN_PERFORMED,
                mapOf(
                    AnalyticsParams.SHOPPING_ID to "list1",
                    AnalyticsParams.RESULT_COUNT to 1,
                    AnalyticsParams.SOURCE to "barcode"
                )
            )
        }
    }

    @Test
    fun `a barcode missing from the catalog asks the camera for a photo for the AI`() = runTest {
        coEvery { barcodeLookupUseCase(GTIN) } returns Result.success(ProductLookupResult.NotFound)
        val vm = viewModel()

        vm.intent.onBarcodeDetected(GTIN)

        assertEquals(1, vm.uiState.value.captureRequest)
        assertTrue(vm.uiState.value.analysisResult.isEmpty())
    }

    @Test
    fun `a failed lookup also falls back to the photo`() = runTest {
        coEvery { barcodeLookupUseCase(GTIN) } returns Result.failure(IllegalStateException("offline"))
        val vm = viewModel()

        vm.intent.onBarcodeDetected(GTIN)

        assertEquals(1, vm.uiState.value.captureRequest)
        verify {
            analyticsTracker.trackEvent(
                AnalyticsEvents.PRODUCT_BARCODE_LOOKUP_FAILED,
                mapOf(AnalyticsParams.REASON to "IllegalStateException")
            )
        }
    }

    @Test
    fun `the same barcode in frame is looked up only once until a retake`() = runTest {
        coEvery { barcodeLookupUseCase(GTIN) } returns Result.success(ProductLookupResult.NotFound)
        val vm = viewModel()

        vm.intent.onBarcodeDetected(GTIN)
        vm.intent.onBarcodeDetected(GTIN)
        vm.intent.onRetake()
        vm.intent.onBarcodeDetected(GTIN)

        coVerify(exactly = 2) { barcodeLookupUseCase(GTIN) }
    }

    @Test
    fun `barcodes are ignored when the toggle is off`() = runTest {
        every { featureFlags.isEnabled(FeatureFlagKeys.BARCODE_SCAN_ENABLED, any()) } returns false
        val vm = viewModel()

        vm.intent.onBarcodeDetected(GTIN)

        assertFalse(vm.uiState.value.barcodeEnabled)
        coVerify(exactly = 0) { barcodeLookupUseCase(any()) }
    }

    @Test
    fun `barcodes are ignored while a photo is being analyzed`() = runTest {
        val vm = viewModel()
        vm.intent.onImageCaptured(Uri.parse("content://photo"))

        vm.intent.onBarcodeDetected(GTIN)

        coVerify(exactly = 0) { barcodeLookupUseCase(any()) }
    }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `onRetake clears the captured image and analysis state`() {
        val vm = viewModel()

        vm.intent.onRetake()

        assertNull(vm.uiState.value.capturedImageUri)
        assertEquals(emptyList<Product>(), vm.uiState.value.analysisResult)
        verify {
            analyticsTracker.trackEvent(
                AnalyticsEvents.UI_ACTION,
                mapOf(AnalyticsParams.ELEMENT_ID to AnalyticsElements.PRODUCT_PHOTO_RETAKE)
            )
        }
    }

    @Test
    fun `onProductConfirmed saves the product into the current shopping list`() = runTest {
        val product = Product(id = "p1", name = "Milk", quantity = 1.0, price = 5.0)
        coEvery { saveUseCase(product, "list1") } returns Result.success(Unit)
        val vm = viewModel()

        vm.intent.onProductConfirmed(product)

        coVerify { saveUseCase(product, "list1") }
        verify {
            analyticsTracker.trackEvent(AnalyticsEvents.PRODUCT_ADDED, any())
        }
        verify { feedbackPromptRequester.onMoment(FeedbackMoment.PHOTO_SCAN_CONFIRMED) }
    }

    @Test
    fun `onProductConfirmed does not ask for feedback when saving fails`() = runTest {
        val product = Product(id = "p1", name = "Milk", quantity = 1.0, price = 5.0)
        coEvery { saveUseCase(product, "list1") } returns Result.failure(IllegalStateException("offline"))
        val vm = viewModel()

        vm.intent.onProductConfirmed(product)

        verify(exactly = 0) { feedbackPromptRequester.onMoment(any()) }
    }

    @Test
    fun `onAnalyzeImage is a no-op when there is no captured image`() = runTest {
        val vm = viewModel()

        vm.intent.onAnalyzeImage()

        coVerify(exactly = 0) { analyzeImageUseCase(any()) }
    }

    @Test
    fun `onAnalyzeImage shows the load error when the image can't be read`() = runTest {
        coEvery { analyzeImageUseCase("content://photo") } returns Result.failure(ImageUnreadableException())
        val vm = viewModel()
        vm.intent.onImageCaptured(Uri.parse("content://photo"))

        vm.intent.onAnalyzeImage()

        assertEquals(context.getString(R.string.product_error_load_image), vm.uiState.value.errorMessage)
        assertEquals(false, vm.uiState.value.isAnalyzing)
        verify(exactly = 0) { analyticsTracker.trackEvent(AnalyticsEvents.PRODUCT_PHOTO_SCAN_FAILED, any()) }
    }

    @Test
    fun `onAnalyzeImage shows the analysis error and tracks it when analysis fails`() = runTest {
        coEvery { analyzeImageUseCase("content://photo") } returns Result.failure(IllegalStateException("boom"))
        val vm = viewModel()
        vm.intent.onImageCaptured(Uri.parse("content://photo"))

        vm.intent.onAnalyzeImage()

        assertEquals(context.getString(R.string.product_photo_error_analysis_failed), vm.uiState.value.errorMessage)
        verify { analyticsTracker.trackEvent(AnalyticsEvents.PRODUCT_PHOTO_SCAN_FAILED, any()) }
    }
}

private const val GTIN = "7894900011517"
