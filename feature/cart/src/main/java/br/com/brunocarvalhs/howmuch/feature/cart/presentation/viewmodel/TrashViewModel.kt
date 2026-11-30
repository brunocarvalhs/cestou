package br.com.brunocarvalhs.howmuch.feature.cart.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import br.com.brunocarvalhs.howmuch.core.domain.usecase.ProductsUseCase
import br.com.brunocarvalhs.howmuch.core.ui.utils.StableList
import br.com.brunocarvalhs.howmuch.feature.cart.navigation.TrashRoute
import br.com.brunocarvalhs.howmuch.feature.cart.presentation.state.TrashUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

private const val STOP_TIMEOUT_MILLIS = 5_000L

/** Read-only trash of one list: observes `shopping/{id}/trash` while the sheet is visible. */
@HiltViewModel
internal class TrashViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    productsUseCase: ProductsUseCase
) : ViewModel() {

    private val shoppingId = savedStateHandle.toRoute<TrashRoute>().shoppingId

    val uiState: StateFlow<TrashUiState> = productsUseCase.observeTrash(shoppingId)
        .map { items -> TrashUiState(items = StableList(items.sortedByDescending { it.deletedAt }), isLoading = false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), TrashUiState())
}
