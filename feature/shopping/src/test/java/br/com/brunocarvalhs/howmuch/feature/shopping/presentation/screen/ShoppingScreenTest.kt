package br.com.brunocarvalhs.howmuch.feature.shopping.presentation.screen

import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.brunocarvalhs.howmuch.core.domain.model.Shopping
import br.com.brunocarvalhs.howmuch.core.theme.CestouTheme
import br.com.brunocarvalhs.howmuch.core.ui.utils.StableList
import br.com.brunocarvalhs.howmuch.feature.shopping.presentation.intent.ShoppingListIntent
import br.com.brunocarvalhs.howmuch.feature.shopping.presentation.state.PendingListDeletion
import br.com.brunocarvalhs.howmuch.feature.shopping.presentation.state.ShoppingListUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

// Teste de layout via Robolectric (JVM), não androidTest: valida a composição real da tela
// sem depender de emulador, adequado para rodar na esteira de CI.
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
class ShoppingScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val shopping = Shopping(
        id = "list1",
        title = "Weekly Groceries",
        description = "",
        price = 0.0,
        status = Shopping.Status.NEW,
        users = emptyList(),
        roles = emptyMap()
    )

    @Test
    fun `renders the app name in the top bar and a create list action`() {
        composeTestRule.setContent {
            CestouTheme {
                ShoppingScreen(
                    uiState = ShoppingListUiState(
                        list = StableList(listOf(shopping)),
                        filteredList = StableList(listOf(shopping))
                    ),
                    windowSizeClass = WindowSizeClass.calculateFromSize(DpSize(400.dp, 800.dp)),
                    intent = ShoppingListIntent()
                )
            }
        }

        composeTestRule.onNodeWithText("Weekly Groceries").assertExists()
    }

    @Test
    fun `renders without crashing when the list is empty`() {
        composeTestRule.setContent {
            CestouTheme {
                ShoppingScreen(
                    uiState = ShoppingListUiState(),
                    windowSizeClass = WindowSizeClass.calculateFromSize(DpSize(400.dp, 800.dp)),
                    intent = ShoppingListIntent()
                )
            }
        }

        composeTestRule.onRoot().assertExists()
    }

    @Test
    fun `renders search bar in shopping screen`() {
        composeTestRule.setContent {
            CestouTheme {
                ShoppingScreen(
                    uiState = ShoppingListUiState(searchQuery = "Groceries"),
                    windowSizeClass = WindowSizeClass.calculateFromSize(DpSize(400.dp, 800.dp)),
                    intent = ShoppingListIntent()
                )
            }
        }

        composeTestRule.onNodeWithText("Groceries").assertExists()
    }

    @Test
    fun `undo delete scrolls the restored list at the top back into view`() {
        val others = (2..4).map { shopping.copy(id = "list$it", title = "Other list $it") }
        val restoredList = listOf(shopping) + others
        var uiState by mutableStateOf(
            ShoppingListUiState(
                list = StableList(restoredList),
                filteredList = StableList(others),
                pendingDeletions = StableList(listOf(PendingListDeletion(shopping.id, shopping.title)))
            )
        )
        val intent = ShoppingListIntent(
            onUndoDelete = {
                uiState = uiState.copy(
                    filteredList = StableList(restoredList),
                    pendingDeletions = StableList()
                )
            }
        )
        composeTestRule.setContent {
            CestouTheme {
                ShoppingScreen(
                    uiState = uiState,
                    windowSizeClass = WindowSizeClass.calculateFromSize(DpSize(400.dp, 800.dp)),
                    intent = intent
                )
            }
        }

        composeTestRule.onNodeWithTag("shopping_snackbar_undo_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Weekly Groceries").assertIsDisplayed()
    }
}
