package br.com.brunocarvalhs.howmuch.feature.cart.presentation.state

import androidx.compose.runtime.Stable
import br.com.brunocarvalhs.howmuch.core.domain.model.TrashedProduct
import br.com.brunocarvalhs.howmuch.core.ui.utils.StableList

@Stable
internal data class TrashUiState(
    /** Most recent removal first. */
    val items: StableList<TrashedProduct> = StableList(),
    val isLoading: Boolean = true,
    /** Product ids whose restore is in flight: their button shows progress and ignores taps. */
    val restoringIds: Set<String> = emptySet(),
    /** The last restore failed (e.g. the list was finished meanwhile). */
    val hasRestoreError: Boolean = false
)
