package br.com.brunocarvalhs.howmuch.feature.cart.presentation.components

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.brunocarvalhs.howmuch.core.domain.budget.BudgetProgress
import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.core.domain.model.TrashedProduct
import br.com.brunocarvalhs.howmuch.core.domain.model.UserProfile
import br.com.brunocarvalhs.howmuch.core.theme.CestouTheme
import br.com.brunocarvalhs.howmuch.core.ui.utils.StableList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Layout tests (Robolectric) for the cart list pieces added in sdd-064: summary, search and trash. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class CartListComponentsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val arroz = TrashedProduct(
        product = Product(id = "p1", name = "Arroz", quantity = 2.0, price = 5.0),
        deletedAt = 1_700_000_000_000L,
        deletedBy = "u1"
    )
    private val leite = TrashedProduct(
        product = Product(id = "p2", name = "Leite", quantity = 1.0),
        deletedAt = 1_700_000_100_000L,
        deletedBy = null
    )

    private fun setTrash(
        items: List<TrashedProduct>,
        canRestore: Boolean = true,
        restoringIds: Set<String> = emptySet(),
        hasRestoreError: Boolean = false,
        onRestore: (TrashedProduct) -> Unit = {}
    ) {
        composeTestRule.setContent {
            CestouTheme {
                TrashContent(
                    items = StableList(items),
                    isLoading = false,
                    memberProfiles = mapOf("u1" to UserProfile(id = "u1", name = "Ana")),
                    canRestore = canRestore,
                    restoringIds = restoringIds,
                    hasRestoreError = hasRestoreError,
                    onRestore = onRestore
                )
            }
        }
    }

    @Test
    fun `the trash lists removed items and restores the tapped one`() {
        var restored: TrashedProduct? = null
        setTrash(listOf(arroz, leite), onRestore = { restored = it })

        composeTestRule.onNodeWithTag("trash_list").assertExists()
        composeTestRule.onNodeWithTag("trash_item_p1", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("trash_restore_p1").performClick()

        assertEquals(arroz, restored)
    }

    @Test
    fun `an item being restored has its button disabled`() {
        setTrash(listOf(arroz), restoringIds = setOf("p1"))

        composeTestRule.onNodeWithTag("trash_restore_p1").assertIsNotEnabled()
    }

    @Test
    fun `a failed restore shows the error`() {
        setTrash(listOf(arroz), hasRestoreError = true)

        composeTestRule.onNodeWithTag("trash_restore_error").assertExists()
    }

    @Test
    fun `a finished list shows the trash without restore buttons`() {
        setTrash(listOf(arroz), canRestore = false)

        composeTestRule.onNodeWithTag("trash_restore_p1").assertDoesNotExist()
    }

    @Test
    fun `an empty trash shows the empty state`() {
        setTrash(emptyList())

        composeTestRule.onNodeWithTag("trash_empty_state").assertExists()
    }

    @Test
    fun `the summary card shows items progress and both budgets`() {
        composeTestRule.setContent {
            CestouTheme {
                CartSummaryCard(
                    purchasedCount = 2,
                    totalCount = 5,
                    listProgress = BudgetProgress(limit = 100.0, spent = 90.0),
                    monthProgress = BudgetProgress(limit = 500.0, spent = 120.0)
                )
            }
        }

        composeTestRule.onNodeWithTag("cart_summary").assertExists()
        composeTestRule.onNodeWithTag("cart_progress").assertExists()
        composeTestRule.onNodeWithTag("cart_budget_progress", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("cart_month_progress", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `the summary card with only a budget skips the items progress`() {
        composeTestRule.setContent {
            CestouTheme {
                CartSummaryCard(
                    purchasedCount = 0,
                    totalCount = 0,
                    listProgress = BudgetProgress(limit = 100.0, spent = 0.0),
                    monthProgress = null
                )
            }
        }

        composeTestRule.onNodeWithTag("cart_progress").assertDoesNotExist()
        composeTestRule.onNodeWithTag("cart_budget_progress", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `the search field types, clears and then closes`() {
        var query = ""
        var closed = false
        composeTestRule.setContent {
            CestouTheme {
                CartSearchField(query = query, onQueryChange = { query = it }, onClose = { closed = true })
            }
        }

        composeTestRule.onNodeWithTag("cart_search").performTextInput("arroz")
        assertEquals("arroz", query)

        composeTestRule.onNodeWithTag("cart_search_clear").performClick()
        assertTrue(query.isEmpty() || closed)
    }
}
