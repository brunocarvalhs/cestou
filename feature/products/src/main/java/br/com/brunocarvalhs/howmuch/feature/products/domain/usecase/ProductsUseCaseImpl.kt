package br.com.brunocarvalhs.howmuch.feature.products.domain.usecase

import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.core.domain.model.TrashedProduct
import br.com.brunocarvalhs.howmuch.core.domain.services.AuthService
import br.com.brunocarvalhs.howmuch.core.domain.usecase.ProductsUseCase
import br.com.brunocarvalhs.howmuch.core.remoteconfig.contract.FeatureFlagService
import br.com.brunocarvalhs.howmuch.core.remoteconfig.model.FeatureFlagKeys
import br.com.brunocarvalhs.howmuch.core.remoteconfig.model.RemoteConfigDefaults
import br.com.brunocarvalhs.howmuch.feature.products.domain.repository.ProductRepository
import br.com.brunocarvalhs.howmuch.feature.products.domain.repository.ProductTrashRepository
import kotlinx.coroutines.flow.Flow
import timber.log.Timber
import javax.inject.Inject

class ProductsUseCaseImpl @Inject constructor(
    private val repository: ProductRepository,
    private val trashRepository: ProductTrashRepository,
    private val authService: AuthService,
    private val featureFlags: FeatureFlagService
) : ProductsUseCase {
    override suspend operator fun invoke(shoppingId: String): Flow<List<Product>> =
        repository.getAllProducts(shoppingId)

    override suspend fun delete(productId: String, shoppingId: String): Result<Unit> =
        repository.deleteProduct(productId, shoppingId)

    /**
     * The item is removed first: that is the action the user asked for. The trash record is a
     * best-effort log, so a failure there is reported but never rolls the removal back.
     */
    override suspend fun remove(product: Product, shoppingId: String): Result<Unit> {
        val result = repository.deleteProduct(product.id, shoppingId)
        if (result.isSuccess && isTrashEnabled()) {
            trashRepository.add(product, shoppingId, authService.currentUser?.id)
                .onFailure { Timber.e(it, "Failed to record %s in the trash of %s", product.id, shoppingId) }
        }
        return result
    }

    /** Same id on purpose: the product doc is `set`, so retrying never duplicates the item. */
    override suspend fun restore(product: Product, shoppingId: String): Result<Unit> {
        val result = repository.saveProduct(product, shoppingId)
        if (result.isSuccess) {
            trashRepository.remove(product.id, shoppingId)
                .onFailure { Timber.e(it, "Failed to drop %s from the trash of %s", product.id, shoppingId) }
        }
        return result
    }

    override fun observeTrash(shoppingId: String): Flow<List<TrashedProduct>> = trashRepository.observe(shoppingId)

    override suspend fun update(product: Product, shoppingId: String): Result<Unit> =
        repository.updateProduct(product, shoppingId)

    override suspend fun save(product: Product, shoppingId: String): Result<Unit> =
        repository.saveProduct(product, shoppingId)

    /** A move is not a removal: it uses the plain [delete], so it never lands in the trash. */
    override suspend fun move(product: Product, currentShoppingId: String, targetShoppingId: String): Result<Unit> {
        return runCatching {
            // Save at the destination first: if it fails (e.g. the target list is finished and
            // checkIsLocked rejects it), the product must still exist at the origin afterwards.
            save(product, targetShoppingId).getOrThrow()
            delete(product.id, currentShoppingId).getOrThrow()
        }
    }

    private fun isTrashEnabled(): Boolean =
        featureFlags.isEnabled(FeatureFlagKeys.CART_TRASH_ENABLED, RemoteConfigDefaults.CART_TRASH_ENABLED_DEFAULT)
}
