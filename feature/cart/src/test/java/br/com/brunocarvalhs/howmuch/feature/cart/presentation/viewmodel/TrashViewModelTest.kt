package br.com.brunocarvalhs.howmuch.feature.cart.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.brunocarvalhs.howmuch.core.analytics.contract.AnalyticsTracker
import br.com.brunocarvalhs.howmuch.core.analytics.model.AnalyticsEvents
import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.core.domain.model.TrashedProduct
import br.com.brunocarvalhs.howmuch.core.domain.usecase.ProductsUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@OptIn(ExperimentalCoroutinesApi::class)
class TrashViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val productsUseCase = mockk<ProductsUseCase>()
    private val analyticsTracker = mockk<AnalyticsTracker>(relaxed = true)
    private val arroz =
        TrashedProduct(Product(id = "a", name = "Arroz", quantity = 1.0), deletedAt = 1L, deletedBy = "u1")

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = TrashViewModel(
        SavedStateHandle(mapOf("shoppingId" to "list1")),
        productsUseCase,
        analyticsTracker
    )

    @Test
    fun `starts loading until the trash emits`() = runTest {
        every { productsUseCase.observeTrash("list1") } returns MutableSharedFlow()

        val vm = viewModel()
        backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        assertTrue(vm.uiState.value.isLoading)
    }

    @Test
    fun `lists the most recent removal first`() = runTest {
        val older = TrashedProduct(Product(id = "a", name = "Arroz", quantity = 1.0), deletedAt = 1L, deletedBy = "u1")
        val newer = TrashedProduct(Product(id = "b", name = "Feijão", quantity = 1.0), deletedAt = 2L, deletedBy = null)
        every { productsUseCase.observeTrash("list1") } returns flowOf(listOf(older, newer))

        val state = viewModel().uiState.first { !it.isLoading }

        assertEquals(listOf(newer, older), state.items.items)
    }

    @Test
    fun `an empty trash stops loading with no items`() = runTest {
        every { productsUseCase.observeTrash("list1") } returns flowOf(emptyList())

        val state = viewModel().uiState.first { !it.isLoading }

        assertFalse(state.isLoading)
        assertTrue(state.items.isEmpty())
    }

    @Test
    fun `restore puts the product back on the list and tracks it`() = runTest {
        every { productsUseCase.observeTrash("list1") } returns flowOf(listOf(arroz))
        coEvery { productsUseCase.restore(arroz.product, "list1") } returns Result.success(Unit)
        val vm = viewModel()
        backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        vm.restore(arroz)

        coVerify(exactly = 1) { productsUseCase.restore(arroz.product, "list1") }
        verify { analyticsTracker.trackEvent(AnalyticsEvents.CART_TRASH_PRODUCT_RESTORED, any()) }
        assertTrue(vm.uiState.value.restoringIds.isEmpty())
        assertFalse(vm.uiState.value.hasRestoreError)
    }

    @Test
    fun `a second tap while restoring does not restore twice`() = runTest {
        every { productsUseCase.observeTrash("list1") } returns flowOf(listOf(arroz))
        val pending = CompletableDeferred<Result<Unit>>()
        coEvery { productsUseCase.restore(arroz.product, "list1") } coAnswers { pending.await() }
        val vm = viewModel()
        backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        vm.restore(arroz)
        vm.restore(arroz)

        assertEquals(setOf("a"), vm.uiState.value.restoringIds)
        pending.complete(Result.success(Unit))
        coVerify(exactly = 1) { productsUseCase.restore(arroz.product, "list1") }
        assertTrue(vm.uiState.value.restoringIds.isEmpty())
    }

    @Test
    fun `a failed restore shows the error and does not track`() = runTest {
        every { productsUseCase.observeTrash("list1") } returns flowOf(listOf(arroz))
        coEvery { productsUseCase.restore(arroz.product, "list1") } returns
            Result.failure(IllegalStateException("locked"))
        val vm = viewModel()
        backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        vm.restore(arroz)

        assertTrue(vm.uiState.value.hasRestoreError)
        verify(exactly = 0) { analyticsTracker.trackEvent(AnalyticsEvents.CART_TRASH_PRODUCT_RESTORED, any()) }
    }
}
