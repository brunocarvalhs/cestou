package br.com.brunocarvalhs.howmuch.feature.cart.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import br.com.brunocarvalhs.howmuch.core.analytics.contract.AnalyticsTracker
import br.com.brunocarvalhs.howmuch.core.analytics.model.AnalyticsEvents
import br.com.brunocarvalhs.howmuch.core.analytics.model.AnalyticsParams
import br.com.brunocarvalhs.howmuch.core.domain.model.TrashedProduct
import br.com.brunocarvalhs.howmuch.core.domain.usecase.ProductsUseCase
import br.com.brunocarvalhs.howmuch.core.ui.utils.StableList
import br.com.brunocarvalhs.howmuch.feature.cart.navigation.TrashRoute
import br.com.brunocarvalhs.howmuch.feature.cart.presentation.state.TrashUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val STOP_TIMEOUT_MILLIS = 5_000L

/**
 * Trash of one list: observes `shopping/{id}/trash` while the sheet is visible and puts a removed
 * item back on the list. A restored item leaves the trash on its own, because the restore deletes
 * its trash record and the observer emits again.
 */
@HiltViewModel
internal class TrashViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val productsUseCase: ProductsUseCase,
    private val analyticsTracker: AnalyticsTracker
) : ViewModel() {

    private val shoppingId = savedStateHandle.toRoute<TrashRoute>().shoppingId

    /** Ids being restored and whether the last restore failed; merged with the trash below. */
    private val restore = MutableStateFlow(RestoreState())

    val uiState: StateFlow<TrashUiState> = combine(
        productsUseCase.observeTrash(shoppingId),
        restore
    ) { items, restore ->
        TrashUiState(
            items = StableList(items.sortedByDescending { it.deletedAt }),
            isLoading = false,
            restoringIds = restore.restoringIds,
            hasRestoreError = restore.hasError
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), TrashUiState())

    /** Same product id: the product doc is `set`, so a double tap never duplicates the item. */
    fun restore(item: TrashedProduct) {
        val productId = item.product.id
        if (productId in restore.value.restoringIds) return
        restore.update { RestoreState(restoringIds = it.restoringIds + productId) }
        viewModelScope.launch {
            val result = productsUseCase.restore(item.product, shoppingId)
            result.onSuccess {
                analyticsTracker.trackEvent(
                    AnalyticsEvents.CART_TRASH_PRODUCT_RESTORED,
                    mapOf(AnalyticsParams.SHOPPING_ID to shoppingId, AnalyticsParams.PRODUCT_ID to productId)
                )
            }
            restore.update { RestoreState(restoringIds = it.restoringIds - productId, hasError = result.isFailure) }
        }
    }

    private data class RestoreState(
        val restoringIds: Set<String> = emptySet(),
        val hasError: Boolean = false
    )
}
