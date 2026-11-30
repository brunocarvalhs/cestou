package br.com.brunocarvalhs.howmuch.feature.products.domain.repository

import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.core.domain.model.TrashedProduct
import kotlinx.coroutines.flow.Flow

/** Per-list log of removed items: `shopping/{shoppingId}/trash/{productId}` (sdd-062). */
interface ProductTrashRepository {
    /** Writes the snapshot of a removed [product]. */
    suspend fun add(product: Product, shoppingId: String, deletedBy: String?): Result<Unit>

    /** Drops the record of [productId] (used when a removal is undone). */
    suspend fun remove(productId: String, shoppingId: String): Result<Unit>

    /** Most recent removal first; an empty list when the listener fails. */
    fun observe(shoppingId: String): Flow<List<TrashedProduct>>
}
