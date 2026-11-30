package br.com.brunocarvalhs.howmuch.core.domain.usecase

import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.core.domain.model.TrashedProduct
import kotlinx.coroutines.flow.Flow

/**
 * AD-011: contract for product CRUD consumed by `feature/cart` and `feature/shopping`.
 * Implemented by `ProductsUseCaseImpl` in `feature/products`, bound via Hilt.
 */
interface ProductsUseCase {
    suspend operator fun invoke(shoppingId: String): Flow<List<Product>>

    /** Plain removal by id (AI agent, AppFunctions, moves): never recorded in the trash. */
    suspend fun delete(productId: String, shoppingId: String): Result<Unit>

    /** A removal made by the user in the cart: deletes [product] and records it in the list's trash (sdd-062). */
    suspend fun remove(product: Product, shoppingId: String): Result<Unit>

    /** Undoes [remove]: recreates [product] with the same id and drops its trash record. Idempotent. */
    suspend fun restore(product: Product, shoppingId: String): Result<Unit>

    /** The list's trash, most recent first. */
    fun observeTrash(shoppingId: String): Flow<List<TrashedProduct>>

    suspend fun update(product: Product, shoppingId: String): Result<Unit>
    suspend fun save(product: Product, shoppingId: String): Result<Unit>
    suspend fun move(product: Product, currentShoppingId: String, targetShoppingId: String): Result<Unit>
}
