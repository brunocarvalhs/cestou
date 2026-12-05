package br.com.brunocarvalhs.howmuch.feature.cart.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import br.com.brunocarvalhs.howmuch.core.domain.budget.BudgetProgress
import br.com.brunocarvalhs.howmuch.feature.cart.R

/**
 * Summary card on top of the cart list: "3 of 10 items" and the items bar (the amount is on the
 * Finish button already), then the list budget and the monthly goal (when set) under a divider, all in one card with
 * the same look as the item cards, instead of loose bars under the header.
 */
@Composable
internal fun CartSummaryCard(
    purchasedCount: Int,
    totalCount: Int,
    listProgress: BudgetProgress?,
    monthProgress: BudgetProgress?,
    modifier: Modifier = Modifier,
) {
    val hasBudget = listProgress?.ratio != null || monthProgress?.ratio != null
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("cart_summary"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (totalCount > 0) {
                CartItemsProgress(purchasedCount = purchasedCount, totalCount = totalCount)
            }
            if (hasBudget) {
                if (totalCount > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
                CartBudgetLines(listProgress = listProgress, monthProgress = monthProgress)
            }
        }
    }
}

@Composable
private fun CartItemsProgress(purchasedCount: Int, totalCount: Int) {
    val fraction = if (totalCount == 0) 0f else purchasedCount.toFloat() / totalCount
    val progress by animateFloatAsState(targetValue = fraction, label = "cartProgress")
    val itemsLabel = pluralStringResource(R.plurals.cart_progress_items, totalCount, purchasedCount, totalCount)
    Column(modifier = Modifier.testTag("cart_progress")) {
        Text(
            text = itemsLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .semantics { stateDescription = itemsLabel },
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            gapSize = 0.dp,
            drawStopIndicator = {}
        )
    }
}

/**
 * Search opened from the magnifier in the cart header: filters the items by name, ignoring case
 * and accents. Opens focused with the keyboard up; the X clears the text, and with the text already
 * empty it closes the search.
 */
@Composable
internal fun CartSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .focusRequester(focusRequester)
            .testTag("cart_search"),
        placeholder = { Text(stringResource(R.string.cart_search_hint)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            IconButton(
                onClick = { if (query.isNotEmpty()) onQueryChange("") else onClose() },
                modifier = Modifier.testTag("cart_search_clear")
            ) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cart_search_clear))
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
    )
}

@Preview(showBackground = true)
@Composable
private fun CartSummaryCardPreview() {
    CartSummaryCard(
        purchasedCount = 3,
        totalCount = 10,
        listProgress = BudgetProgress(limit = 200.0, spent = 45.9),
        monthProgress = null
    )
}
