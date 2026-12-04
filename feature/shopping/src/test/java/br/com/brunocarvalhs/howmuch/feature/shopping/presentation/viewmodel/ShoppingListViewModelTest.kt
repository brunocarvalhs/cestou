package br.com.brunocarvalhs.howmuch.feature.shopping.presentation.viewmodel

import androidx.lifecycle.ViewModel
import br.com.brunocarvalhs.howmuch.core.analytics.contract.AnalyticsTracker
import br.com.brunocarvalhs.howmuch.core.analytics.model.AnalyticsEvents
import br.com.brunocarvalhs.howmuch.core.analytics.model.AnalyticsParams
import br.com.brunocarvalhs.howmuch.core.domain.budget.MonthlySpendingCalculator
import br.com.brunocarvalhs.howmuch.core.domain.model.AppSettings
import br.com.brunocarvalhs.howmuch.core.domain.model.AuthenticatedUser
import br.com.brunocarvalhs.howmuch.core.domain.model.Shopping
import br.com.brunocarvalhs.howmuch.core.domain.model.User
import br.com.brunocarvalhs.howmuch.core.domain.repository.MonthlyGoalRepository
import br.com.brunocarvalhs.howmuch.core.domain.repository.SettingsRepository
import br.com.brunocarvalhs.howmuch.core.domain.repository.ShoppingRepository
import br.com.brunocarvalhs.howmuch.core.domain.services.AuthService
import br.com.brunocarvalhs.howmuch.core.domain.services.ShareShoppingUseCase
import br.com.brunocarvalhs.howmuch.core.navigation.Navigator
import br.com.brunocarvalhs.howmuch.core.navigation.mobile.AiChat
import br.com.brunocarvalhs.howmuch.core.navigation.mobile.Notifications
import br.com.brunocarvalhs.howmuch.core.remoteconfig.contract.FeatureFlagService
import br.com.brunocarvalhs.howmuch.core.remoteconfig.model.FeatureFlagKeys
import br.com.brunocarvalhs.howmuch.feature.shopping.domain.usecase.ObserveUnreadNotificationsCountUseCase
import br.com.brunocarvalhs.howmuch.feature.shopping.domain.usecase.ShoppingCreateUseCase
import br.com.brunocarvalhs.howmuch.feature.shopping.domain.usecase.ShoppingDeleteUseCase
import br.com.brunocarvalhs.howmuch.feature.shopping.domain.usecase.ShoppingDuplicateUseCase
import br.com.brunocarvalhs.howmuch.feature.shopping.domain.usecase.ShoppingGetAllUseCase
import br.com.brunocarvalhs.howmuch.feature.shopping.domain.usecase.ShoppingGetByIdUseCase
import br.com.brunocarvalhs.howmuch.feature.shopping.domain.usecase.ShoppingReopenUseCase
import br.com.brunocarvalhs.howmuch.feature.shopping.domain.usecase.ShoppingUpdateUseCase
import br.com.brunocarvalhs.howmuch.feature.shopping.presentation.state.PendingListDeletion
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShoppingListViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val repository = mockk<ShoppingRepository>(relaxed = true)
    private val shoppingGetAllUseCase = mockk<ShoppingGetAllUseCase>()
    private val shoppingGetByIdUseCase = mockk<ShoppingGetByIdUseCase>()
    private val shoppingCreateUseCase = mockk<ShoppingCreateUseCase>()
    private val shoppingUpdateUseCase = mockk<ShoppingUpdateUseCase>(relaxed = true)
    private val shoppingDuplicateUseCase = mockk<ShoppingDuplicateUseCase>(relaxed = true)
    private val shoppingDeleteUseCase = mockk<ShoppingDeleteUseCase>()
    private val shareShoppingUseCase = mockk<ShareShoppingUseCase>(relaxed = true)
    private val shoppingReopenUseCase = mockk<ShoppingReopenUseCase>(relaxed = true)
    private val settingsRepository = mockk<SettingsRepository>()
    private val observeUnreadNotificationsCount = mockk<ObserveUnreadNotificationsCountUseCase>()
    private val authService = mockk<AuthService>()
    private val analyticsTracker = mockk<AnalyticsTracker>(relaxed = true)
    private val monthlyGoalRepository = mockk<MonthlyGoalRepository> {
        every { observeGoal() } returns flowOf(null)
    }
    private val featureFlags = mockk<FeatureFlagService> {
        every { isEnabled(any(), any()) } returns true
    }

    private val ownedShopping = Shopping(
        id = "list1",
        title = "Weekly Groceries",
        description = "",
        price = 0.0,
        status = Shopping.Status.NEW,
        users = listOf("owner-1"),
        roles = mapOf("owner-1" to User.Role.OWNER.name)
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { repository.observeAll() } returns flowOf(listOf(ownedShopping))
        every { settingsRepository.getSettings() } returns flowOf(AppSettings())
        every { observeUnreadNotificationsCount() } returns flowOf(0)
        coEvery { shoppingGetAllUseCase() } returns Result.success(listOf(ownedShopping))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(currentUserId: String = "owner-1"): ShoppingListViewModel {
        every { authService.currentUser } returns AuthenticatedUser(id = currentUserId)
        return ShoppingListViewModel(
            repository,
            shoppingGetAllUseCase,
            shoppingGetByIdUseCase,
            shoppingCreateUseCase,
            shoppingUpdateUseCase,
            shoppingDuplicateUseCase,
            shoppingDeleteUseCase,
            shareShoppingUseCase,
            shoppingReopenUseCase,
            settingsRepository,
            observeUnreadNotificationsCount,
            authService,
            analyticsTracker,
            mockk(relaxed = true),
            monthlyGoalRepository,
            MonthlySpendingCalculator(),
            featureFlags
        )
    }

    @Test
    fun `init loads the shopping list`() {
        val vm = viewModel()

        assertEquals(listOf(ownedShopping), vm.uiState.value.filteredList.items)
        coVerify(exactly = 0) { analyticsTracker.trackScreenView(any(), any()) }
    }

    @Test
    fun `onQueryChange filters the list by title`() {
        val vm = viewModel()

        vm.intent.onQueryChange("nothing matches")

        assertEquals(emptyList<Shopping>(), vm.uiState.value.filteredList.items)
    }

    @Test
    fun `onCreateConfirmed passes the budget and tracks that a goal was set`() = runTest {
        val created = ownedShopping.copy(id = "new-list", budget = 300.0)
        coEvery {
            shoppingCreateUseCase.invoke("Title", "Desc", Shopping.DEFAULT_EMOJI, 300.0)
        } returns Result.success(created)
        val vm = viewModel()

        vm.intent.onCreateConfirmed("Title", "Desc", Shopping.DEFAULT_EMOJI, 300.0)

        coVerify {
            analyticsTracker.trackEvent(
                AnalyticsEvents.SHOPPING_BUDGET_SET,
                mapOf("shopping_id" to "new-list", "has_budget" to true)
            )
        }
    }

    @Test
    fun `onCreateConfirmed creates a list and tracks the created event`() = runTest {
        val created = ownedShopping.copy(id = "new-list")
        coEvery {
            shoppingCreateUseCase.invoke("Title", "Desc", Shopping.DEFAULT_EMOJI, null)
        } returns Result.success(created)
        val vm = viewModel()

        vm.intent.onCreateConfirmed("Title", "Desc", Shopping.DEFAULT_EMOJI, null)

        coVerify {
            analyticsTracker.trackEvent(AnalyticsEvents.SHOPPING_LIST_CREATED, mapOf("shopping_id" to "new-list"))
        }
    }

    @Test
    fun `onDelete by the owner hides the list and asks for the undo snackbar without deleting yet`() = runTest {
        coEvery { repository.getById("list1") } returns ownedShopping
        val vm = viewModel(currentUserId = "owner-1")

        vm.intent.onDelete("list1")

        assertEquals(emptyList<Shopping>(), vm.uiState.value.filteredList.items)
        assertEquals(listOf(PendingListDeletion("list1", "Weekly Groceries")), vm.uiState.value.pendingDeletions.items)
        coVerify(exactly = 0) { shoppingDeleteUseCase(any()) }
    }

    @Test
    fun `successive deletions queue up oldest first and survive in the state`() = runTest {
        val second = ownedShopping.copy(id = "list2", title = "Churrasco")
        every { repository.observeAll() } returns flowOf(listOf(ownedShopping, second))
        coEvery { repository.getById("list1") } returns ownedShopping
        coEvery { repository.getById("list2") } returns second
        val vm = viewModel(currentUserId = "owner-1")

        vm.intent.onDelete("list1")
        vm.intent.onDelete("list2")

        assertEquals(listOf("list1", "list2"), vm.uiState.value.pendingDeletions.map { it.id })
        assertEquals(emptyList<Shopping>(), vm.uiState.value.filteredList.items)
    }

    @Test
    fun `onUndoDelete brings the list back without any write`() = runTest {
        coEvery { repository.getById("list1") } returns ownedShopping
        val vm = viewModel(currentUserId = "owner-1")
        vm.intent.onDelete("list1")

        vm.intent.onUndoDelete("list1")

        assertEquals(listOf(ownedShopping), vm.uiState.value.filteredList.items)
        assertTrue(vm.uiState.value.pendingDeletions.isEmpty())
        coVerify(exactly = 0) { shoppingDeleteUseCase(any()) }
        verify {
            analyticsTracker.trackEvent(AnalyticsEvents.SHOPPING_LIST_DELETE_UNDONE, mapOf("shopping_id" to "list1"))
        }
    }

    @Test
    fun `onCommitDelete deletes and tracks the event once the snackbar expires`() = runTest {
        coEvery { repository.getById("list1") } returns ownedShopping
        coEvery { shoppingDeleteUseCase("list1") } returns Result.success(Unit)
        val vm = viewModel(currentUserId = "owner-1")
        vm.intent.onDelete("list1")

        vm.intent.onCommitDelete("list1")
        vm.intent.onCommitDelete("list1")

        coVerify(exactly = 1) { shoppingDeleteUseCase("list1") }
        coVerify {
            analyticsTracker.trackEvent(AnalyticsEvents.SHOPPING_LIST_DELETED, mapOf("shopping_id" to "list1"))
        }
    }

    @Test
    fun `onCommitDelete after an undo does nothing`() = runTest {
        coEvery { repository.getById("list1") } returns ownedShopping
        val vm = viewModel(currentUserId = "owner-1")
        vm.intent.onDelete("list1")
        vm.intent.onUndoDelete("list1")

        vm.intent.onCommitDelete("list1")

        coVerify(exactly = 0) { shoppingDeleteUseCase(any()) }
    }

    @Test
    fun `a failed commit shows the list again with an error`() = runTest {
        coEvery { repository.getById("list1") } returns ownedShopping
        coEvery { shoppingDeleteUseCase("list1") } returns Result.failure(IllegalStateException("offline"))
        val vm = viewModel(currentUserId = "owner-1")
        vm.intent.onDelete("list1")

        vm.intent.onCommitDelete("list1")

        assertEquals(listOf(ownedShopping), vm.uiState.value.filteredList.items)
        assertNotNull(vm.uiState.value.error)
    }

    @Test
    fun `with the undo toggle off onDelete deletes right away`() = runTest {
        every { featureFlags.isEnabled(FeatureFlagKeys.UNDO_DELETE_ENABLED, any()) } returns false
        coEvery { repository.getById("list1") } returns ownedShopping
        coEvery { shoppingDeleteUseCase("list1") } returns Result.success(Unit)
        val vm = viewModel(currentUserId = "owner-1")

        vm.intent.onDelete("list1")

        coVerify { shoppingDeleteUseCase("list1") }
        coVerify {
            analyticsTracker.trackEvent(AnalyticsEvents.SHOPPING_LIST_DELETED, mapOf("shopping_id" to "list1"))
        }
    }

    @Test
    fun `a pending delete is committed when the view model is cleared`() = runTest {
        coEvery { repository.getById("list1") } returns ownedShopping
        coEvery { shoppingDeleteUseCase("list1") } returns Result.success(Unit)
        val vm = viewModel(currentUserId = "owner-1")
        vm.intent.onDelete("list1")

        val onCleared = ViewModel::class.java.getDeclaredMethod("onCleared").apply { isAccessible = true }
        onCleared.invoke(vm)

        coVerify(timeout = CLEARED_COMMIT_TIMEOUT_MILLIS) { shoppingDeleteUseCase("list1") }
    }

    @Test
    fun `onDelete sets an error and does not delete when the current user is not the owner`() = runTest {
        coEvery { repository.getById("list1") } returns ownedShopping
        val vm = viewModel(currentUserId = "someone-else")

        vm.intent.onDelete("list1")

        coVerify(exactly = 0) { shoppingDeleteUseCase(any()) }
        assertNotNull(vm.uiState.value.error)
    }

    @Test
    fun `onShare shares the list and tracks the event`() = runTest {
        val vm = viewModel()

        vm.intent.onShare(ownedShopping)

        coVerify { shareShoppingUseCase(ownedShopping) }
        coVerify {
            analyticsTracker.trackEvent(AnalyticsEvents.SHOPPING_LIST_SHARED, mapOf("shopping_id" to "list1"))
        }
    }

    @Test
    fun `onShowCreateSheet toggles the create sheet visibility`() {
        val vm = viewModel()

        vm.intent.onShowCreateSheet(true)

        assertEquals(true, vm.uiState.value.isCreateSheetVisible)
    }

    @Test
    fun `onOpenAiChat navigates to AiChat with empty shoppingId`() {
        val navigator = mockk<Navigator>(relaxed = true)
        val vm = viewModel()
        vm.setNavigator(navigator)

        vm.intent.onOpenAiChat()

        coVerify { navigator.navigate(AiChat(shoppingId = "")) }
    }

    @Test
    fun `unreadNotifications reflects the observed unread count`() {
        every { observeUnreadNotificationsCount() } returns flowOf(3)

        val vm = viewModel()

        assertEquals(3, vm.uiState.value.unreadNotifications)
    }

    @Test
    fun `onNotificationsClick navigates to Notifications and tracks the unread count`() {
        every { observeUnreadNotificationsCount() } returns flowOf(4)
        val navigator = mockk<Navigator>(relaxed = true)
        val vm = viewModel()
        vm.setNavigator(navigator)

        vm.intent.onNotificationsClick()

        coVerify { navigator.navigate(Notifications) }
        verify {
            analyticsTracker.trackEvent(
                AnalyticsEvents.NOTIFICATIONS_OPENED,
                mapOf(AnalyticsParams.UNREAD_COUNT to 4)
            )
        }
    }
}

private const val CLEARED_COMMIT_TIMEOUT_MILLIS = 2_000L
