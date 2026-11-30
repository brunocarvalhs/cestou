package br.com.brunocarvalhs.howmuch.feature.cart.presentation.state

import androidx.compose.runtime.Stable
import br.com.brunocarvalhs.howmuch.core.domain.model.TrashedProduct
import br.com.brunocarvalhs.howmuch.core.ui.utils.StableList

@Stable
internal data class TrashUiState(
    /** Most recent removal first. */
    val items: StableList<TrashedProduct> = StableList(),
    val isLoading: Boolean = true
)
