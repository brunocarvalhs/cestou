package br.com.brunocarvalhs.howmuch.feature.cart.presentation.state

import br.com.brunocarvalhs.howmuch.core.domain.model.Product

/**
 * One-shot effects of the cart screen. Kept out of [CartUiState] so a snackbar never reappears
 * after a recomposition or a configuration change.
 */
internal sealed interface CartEvent {
    /** [product] was removed; the snackbar offers to undo it with the product carried here. */
    data class ProductDeleted(val product: Product) : CartEvent
}
