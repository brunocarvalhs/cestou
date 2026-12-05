package br.com.brunocarvalhs.howmuch.feature.products.data.repository

import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.core.domain.model.TrashedProduct
import br.com.brunocarvalhs.howmuch.core.domain.services.NetworkService
import br.com.brunocarvalhs.howmuch.core.domain.services.observe
import br.com.brunocarvalhs.howmuch.feature.products.data.model.TrashedProductModel
import br.com.brunocarvalhs.howmuch.feature.products.data.model.toDomain
import br.com.brunocarvalhs.howmuch.feature.products.data.model.toModel
import br.com.brunocarvalhs.howmuch.feature.products.domain.repository.ProductTrashRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductTrashRepositoryImpl @Inject constructor(
    private val networkService: NetworkService
) : ProductTrashRepository {

    /** `POST` with the product id is a `set` on `trash/{id}`: removing the same item again overwrites it. */
    override suspend fun add(product: Product, shoppingId: String, deletedBy: String?): Result<Unit> =
        runCatching<Unit> {
            val record = TrashedProduct(product, deletedAt = System.currentTimeMillis(), deletedBy = deletedBy)
            networkService.make(
                request = NetworkService.NetworkRequest(
                    endpoint = endpoint(shoppingId),
                    method = NetworkService.Method.POST,
                    payload = record.toModel().toMap()
                ),
                response = String::class
            )
        }

    override suspend fun remove(productId: String, shoppingId: String): Result<Unit> = runCatching<Unit> {
        networkService.make(
            request = NetworkService.NetworkRequest(
                endpoint = "${endpoint(shoppingId)}/$productId",
                method = NetworkService.Method.DELETE,
            ),
            response = String::class
        )
    }

    override fun observe(shoppingId: String): Flow<List<TrashedProduct>> =
        networkService.observe<List<TrashedProductModel>>(
            request = NetworkService.NetworkRequest(endpoint = endpoint(shoppingId), method = NetworkService.Method.GET)
        ).map { models ->
            models.orEmpty().map { it.toDomain() }.sortedByDescending { it.deletedAt }
        }.catch { e ->
            Timber.e(e, "Error observing trash for shoppingId: %s", shoppingId)
            emit(emptyList())
        }

    private fun endpoint(shoppingId: String) = "shopping/$shoppingId/trash"
}
