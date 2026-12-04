package br.com.brunocarvalhs.howmuch.core.domain.usecase

import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.core.domain.model.ProductActivity
import javax.inject.Inject

/**
 * Orders the cart list. Never by `isPurchased`: checking an item must not move it, or a long list
 * jumps under the user's finger. "NAME" is A→Z; any other mode (the stored default "CATEGORY",
 * kept for existing preferences) is most recently added first. Both sorts are stable, so items
 * that tie keep their current order.
 */
class SortProductsUseCase @Inject constructor() {
    operator fun invoke(products: List<Product>, sortingMode: String): List<Product> =
        if (sortingMode == SORT_BY_NAME) {
            products.sortedBy { it.name.lowercase() }
        } else {
            products.sortedByDescending { it.addedAt }
        }

    private val Product.addedAt: Long
        get() = history.firstOrNull { it.action == ProductActivity.Action.ADDED }?.timestamp ?: 0L

    private companion object {
        const val SORT_BY_NAME = "NAME"
    }
}
