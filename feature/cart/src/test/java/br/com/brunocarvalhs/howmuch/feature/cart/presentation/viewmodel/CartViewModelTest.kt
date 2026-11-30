package br.com.brunocarvalhs.howmuch.feature.cart.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.brunocarvalhs.howmuch.core.analytics.contract.AnalyticsTracker
import br.com.brunocarvalhs.howmuch.core.analytics.model.AnalyticsEvents
import br.com.brunocarvalhs.howmuch.core.domain.budget.MonthlySpendingCalculator
import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.core.domain.model.ProductActivity
import br.com.brunocarvalhs.howmuch.core.domain.model.Shopping
import br.com.brunocarvalhs.howmuch.core.domain.model.UserProfile
import br.com.brunocarvalhs.howmuch.core.domain.model.withActivity
import br.com.brunocarvalhs.howmuch.core.domain.repository.MonthlyGoalRepository
import br.com.brunocarvalhs.howmuch.core.domain.repository.SettingsRepository
import br.com.brunocarvalhs.howmuch.core.domain.repository.ShoppingRepository
import br.com.brunocarvalhs.howmuch.core.domain.repository.UserRepository
import br.com.brunocarvalhs.howmuch.core.domain.usecase.ProductsUseCase
import br.com.brunocarvalhs.howmuch.core.domain.usecase.ShoppingClearPurchasedUseCase
import br.com.brunocarvalhs.howmuch.core.domain.usecase.SortProductsUseCase
import br.com.brunocarvalhs.howmuch.core.navigation.Navigator
import br.com.brunocarvalhs.howmuch.core.navigation.navJson
import br.com.brunocarvalhs.howmuch.core.remoteconfig.contract.FeatureFlagService
import br.com.brunocarvalhs.howmuch.core.remoteconfig.model.FeatureFlagKeys
import br.com.brunocarvalhs.howmuch.feature.cart.navigation.ConfirmItemRoute
import br.com.brunocarvalhs.howmuch.feature.cart.navigation.FinishPurchaseRoute
import br.com.brunocarvalhs.howmuch.feature.cart.navigation.TrashRoute
import br.com.brunocarvalhs.howmuch.feature.cart.presentation.state.CartEvent
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@OptIn(ExperimentalCoroutinesApi::class)
class CartViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val repository = mockk<ShoppingRepository>()
    private val productsUseCase = mockk<ProductsUseCase>()
    private val clearPurchasedUseCase = mockk<ShoppingClearPurchasedUseCase>(relaxed = true)
    private val settingsRepository = mockk<SettingsRepository>()
    private val sortProductsUseCase = mockk<SortProductsUseCase>()
    private val userRepository = mockk<UserRepository>()
    private val analyticsTracker = mockk<AnalyticsTracker>(relaxed = true)
    private val monthlyGoalRepository = mockk<MonthlyGoalRepository> {
        every { observeGoal() } returns flowOf(null)
    }
    private val featureFlags = mockk<FeatureFlagService> {
        every { isEnabled(any(), any()) } returns true
    }
    private val navigator = mockk<Navigator>(relaxed = true)

    private val shopping = Shopping(
        id = "list1",
        title = "Weekly Groceries",
        description = "",
        price = 0.0,
        status = Shopping.Status.NEW,
        users = emptyList(),
        roles = emptyMap()
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { repository.observeById(shopping.id) } returns MutableStateFlow(shopping)
        every { repository.observeAll() } returns flowOf(emptyList())
        every { settingsRepository.getSettings() } returns flowOf(mockk(relaxed = true))
        coEvery { productsUseCase(shopping.id) } returns flowOf(emptyList())
        every { sortProductsUseCase(any(), any()) } returns emptyList()
        every { userRepository.getUserProfile(any()) } returns flowOf(null)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(): CartViewModel {
        val savedStateHandle = SavedStateHandle(mapOf("shopping" to navJson.encodeToString(shopping)))
        val vm = CartViewModel(
            savedStateHandle,
            repository,
            productsUseCase,
            clearPurchasedUseCase,
            settingsRepository,
            sortProductsUseCase,
            userRepository,
            analyticsTracker,
            monthlyGoalRepository,
            MonthlySpendingCalculator(),
            featureFlags
        )
        vm.setNavigator(navigator)
        return vm
    }

    @Test
    fun `init reads the shopping list from the route`() {
        val vm = viewModel()

        assertEquals(shopping, vm.uiState.value.shopping)
        verify(exactly = 0) { analyticsTracker.trackScreenView(any(), any()) }
    }

    @Test
    fun `onDeleteProduct deletes the product and tracks the event`() = runTest {
        val product = Product(id = "p1", name = "Milk", quantity = 1.0, price = 5.0)
        coEvery { productsUseCase.remove(product, "list1") } returns Result.success(Unit)
        val vm = viewModel()

        vm.intent.onDeleteProduct(product)

        coVerify { productsUseCase.remove(product, "list1") }
        coVerify {
            analyticsTracker.trackEvent(
                AnalyticsEvents.CART_PRODUCT_DELETED,
                mapOf("shopping_id" to "list1", "product_id" to "p1")
            )
        }
    }

    @Test
    fun `onDeleteProduct emits the undo event carrying the removed product`() = runTest {
        val product = Product(id = "p1", name = "Milk", quantity = 2.0, price = 5.0)
        coEvery { productsUseCase.remove(product, "list1") } returns Result.success(Unit)
        val vm = viewModel()

        vm.intent.onDeleteProduct(product)

        assertEquals(CartEvent.ProductDeleted(product), vm.events.first())
    }

    @Test
    fun `onDeleteProduct emits no undo event when the toggle is off`() = runTest {
        every { featureFlags.isEnabled(FeatureFlagKeys.UNDO_DELETE_ENABLED, any()) } returns false
        val product = Product(id = "p1", name = "Milk", quantity = 1.0)
        coEvery { productsUseCase.remove(product, "list1") } returns Result.success(Unit)
        val vm = viewModel()

        vm.intent.onDeleteProduct(product)

        assertNull(withTimeoutOrNull(EVENT_WAIT_MILLIS) { vm.events.first() })
    }

    @Test
    fun `onDeleteProduct emits no undo event when the removal fails`() = runTest {
        val product = Product(id = "p1", name = "Milk", quantity = 1.0)
        coEvery { productsUseCase.remove(product, "list1") } returns Result.failure(IllegalStateException("locked"))
        val vm = viewModel()

        vm.intent.onDeleteProduct(product)

        assertNull(withTimeoutOrNull(EVENT_WAIT_MILLIS) { vm.events.first() })
        verify(exactly = 0) { analyticsTracker.trackEvent(AnalyticsEvents.CART_PRODUCT_DELETED, any()) }
    }

    @Test
    fun `onUndoDelete restores the same product and tracks the undo`() = runTest {
        val product = Product(id = "p1", name = "Milk", quantity = 2.0, price = 5.0)
        coEvery { productsUseCase.restore(product, "list1") } returns Result.success(Unit)
        val vm = viewModel()

        vm.intent.onUndoDelete(product)

        coVerify { productsUseCase.restore(product, "list1") }
        verify {
            analyticsTracker.trackEvent(
                AnalyticsEvents.CART_PRODUCT_DELETE_UNDONE,
                mapOf("shopping_id" to "list1", "product_id" to "p1")
            )
        }
    }

    @Test
    fun `onOpenTrash navigates to the trash of this list`() {
        val vm = viewModel()

        vm.intent.onOpenTrash()

        verify { navigator.navigate(TrashRoute("list1")) }
        verify { analyticsTracker.trackEvent(AnalyticsEvents.CART_TRASH_OPENED, mapOf("shopping_id" to "list1")) }
    }

    @Test
    fun `trash menu follows the remote toggle`() {
        every { featureFlags.isEnabled(FeatureFlagKeys.CART_TRASH_ENABLED, any()) } returns false

        assertFalse(viewModel().uiState.value.isTrashEnabled)
    }

    @Test
    fun `onUpdateQuantity deletes the product when the new quantity is zero or less`() = runTest {
        val product = Product(id = "p1", name = "Milk", quantity = 1.0, price = 5.0)
        coEvery { productsUseCase.remove(product, "list1") } returns Result.success(Unit)
        val vm = viewModel()

        vm.intent.onUpdateQuantity(product, 0.0)

        coVerify { productsUseCase.remove(product, "list1") }
        coVerify(exactly = 0) { productsUseCase.update(any(), any()) }
    }

    @Test
    fun `onTogglePurchased navigates to confirm item without a price, marks directly with one`() = runTest {
        val withoutPrice = Product(id = "p1", name = "Milk", quantity = 1.0, price = 0.0)
        val withPrice = Product(id = "p2", name = "Bread", quantity = 1.0, price = 5.0)
        coEvery { productsUseCase.update(any(), "list1") } returns Result.success(Unit)
        val vm = viewModel()

        vm.intent.onTogglePurchased(withoutPrice, true)
        vm.intent.onTogglePurchased(withPrice, true)

        verify { navigator.navigate(ConfirmItemRoute(withoutPrice, "list1")) }
        coVerify { productsUseCase.update(withPrice.copy(isPurchased = true), "list1") }
    }

    @Test
    fun `onClearPurchased delegates to the clear purchased use case`() = runTest {
        val vm = viewModel()

        vm.intent.onClearPurchased()

        coVerify { clearPurchasedUseCase("list1") }
    }

    @Test
    fun `onToggleFinishPurchaseSheet tracks the event and navigates to FinishPurchaseRoute`() {
        val vm = viewModel()

        vm.intent.onToggleFinishPurchaseSheet()

        verify {
            analyticsTracker.trackEvent(
                AnalyticsEvents.CART_FINISH_PURCHASE_STARTED,
                mapOf("shopping_id" to "list1")
            )
        }
        verify { navigator.navigate(FinishPurchaseRoute) }
    }

    @Test
    fun `resolves distinct member ids from shopping users and product history, and only those`() =
        runTest {
            val memberShopping = shopping.copy(users = listOf("u1", "u2"))
            val products = listOf(
                Product(id = "p1", name = "Milk", quantity = 1.0, price = 5.0)
                    .withActivity(ProductActivity.Action.ADDED, "u3")
                    .withActivity(ProductActivity.Action.EDITED, "u1"),
                Product(id = "p2", name = "Bread", quantity = 1.0, price = 3.0)
                    .withActivity(ProductActivity.Action.ADDED, "u2")
            )
            every { repository.observeById(shopping.id) } returns MutableStateFlow(memberShopping)
            coEvery { productsUseCase(shopping.id) } returns flowOf(products)
            every { sortProductsUseCase(products, any()) } returns products
            val u1 = UserProfile(id = "u1", name = "Ana")
            val u2 = UserProfile(id = "u2", name = "Bruno")
            val u3 = UserProfile(id = "u3", name = "Carlos")
            every { userRepository.getUserProfile("u1") } returns flowOf(u1)
            every { userRepository.getUserProfile("u2") } returns flowOf(u2)
            every { userRepository.getUserProfile("u3") } returns flowOf(u3)

            val vm = viewModel()

            assertEquals(mapOf("u1" to u1, "u2" to u2, "u3" to u3), vm.uiState.value.memberProfiles)
            coVerify(exactly = 1) { userRepository.getUserProfile("u1") }
            coVerify(exactly = 1) { userRepository.getUserProfile("u2") }
            coVerify(exactly = 1) { userRepository.getUserProfile("u3") }
        }

    @Test
    fun `a member with no name in their profile still resolves without crashing`() = runTest {
        val memberShopping = shopping.copy(users = listOf("u1"))
        every { repository.observeById(shopping.id) } returns MutableStateFlow(memberShopping)
        val noNameProfile = UserProfile(id = "u1", name = null)
        every { userRepository.getUserProfile("u1") } returns flowOf(noNameProfile)

        val vm = viewModel()

        assertEquals(mapOf("u1" to noNameProfile), vm.uiState.value.memberProfiles)
    }
}

private const val EVENT_WAIT_MILLIS = 100L
