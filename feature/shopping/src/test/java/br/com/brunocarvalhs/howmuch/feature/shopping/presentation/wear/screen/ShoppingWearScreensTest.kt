package br.com.brunocarvalhs.howmuch.feature.shopping.presentation.wear.screen

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.brunocarvalhs.howmuch.core.domain.model.Shopping
import br.com.brunocarvalhs.howmuch.core.ui.utils.StableList
import br.com.brunocarvalhs.howmuch.feature.shopping.R
import br.com.brunocarvalhs.howmuch.feature.shopping.presentation.wear.intent.WearHomeIntent
import br.com.brunocarvalhs.howmuch.feature.shopping.presentation.wear.state.WearHomeUiState
import br.com.brunocarvalhs.howmuch.feature.shopping.presentation.wear.viewmodel.WearHomeViewModel
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

// Testes de layout via Robolectric (JVM) das telas Wear de shopping.
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ShoppingWearScreensTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun homeViewModel(state: WearHomeUiState) = mockk<WearHomeViewModel>(relaxed = true) {
        every { uiState } returns MutableStateFlow(state)
    }

    private val shopping = Shopping(
        id = "s1",
        title = "Café da manhã",
        description = "",
        price = 0.0,
        status = Shopping.Status.NEW,
        users = emptyList(),
        roles = emptyMap()
    )

    @Test
    fun `home shows the lists and opens the detail`() {
        var opened: String? = null
        composeTestRule.setContent {
            ShoppingWearScreen(
                viewModel = homeViewModel(WearHomeUiState(lists = StableList(listOf(shopping)), isLoading = false)),
                onNavigateToDetail = { opened = it },
                onNavigateToSearch = {},
                onNavigateToMenu = {},
                onNavigateToSettings = {}
            )
        }
        composeTestRule.onNodeWithText("Café da manhã", substring = true).performClick()
        assertEquals("s1", opened)
    }

    @Test
    fun `home shows the empty message when there are no lists`() {
        composeTestRule.setContent {
            ShoppingWearScreen(
                viewModel = homeViewModel(WearHomeUiState(isLoading = false)),
                onNavigateToDetail = {},
                onNavigateToSearch = {},
                onNavigateToMenu = {},
                onNavigateToSettings = {}
            )
        }
        composeTestRule.onNodeWithText(
            ApplicationProvider.getApplicationContext<android.content.Context>()
                .getString(R.string.shopping_wear_no_lists)
        ).assertIsDisplayed()
    }

    @Test
    fun `create on phone button sends the user to the phone`() {
        val viewModel = homeViewModel(WearHomeUiState(isLoading = false))
        composeTestRule.setContent {
            ShoppingWearScreen(
                viewModel = viewModel,
                onNavigateToDetail = {},
                onNavigateToSearch = {},
                onNavigateToMenu = {},
                onNavigateToSettings = {}
            )
        }
        composeTestRule.onNodeWithTag("wear_home_create_on_phone").performClick()
        verify { viewModel.onIntent(WearHomeIntent.CreateListOnPhone) }
    }

    @Test
    fun `more button shows when there are more lists than the home shows`() {
        val viewModel = homeViewModel(WearHomeUiState(isLoading = false, hasMore = true))
        composeTestRule.setContent {
            ShoppingWearScreen(
                viewModel = viewModel,
                onNavigateToDetail = {},
                onNavigateToSearch = {},
                onNavigateToMenu = {},
                onNavigateToSettings = {}
            )
        }
        composeTestRule.onNodeWithTag("wear_home_more_button").performClick()
        verify { viewModel.onIntent(WearHomeIntent.ToggleShowAll) }
    }
}
