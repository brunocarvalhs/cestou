package br.com.brunocarvalhs.howmuch.feature.cart.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.core.domain.model.TrashedProduct
import br.com.brunocarvalhs.howmuch.core.domain.usecase.ProductsUseCase
import io.mockk.every
import io.mockk.mockk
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

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = TrashViewModel(SavedStateHandle(mapOf("shoppingId" to "list1")), productsUseCase)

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
}
