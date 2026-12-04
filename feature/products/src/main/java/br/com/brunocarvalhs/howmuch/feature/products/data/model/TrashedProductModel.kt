package br.com.brunocarvalhs.howmuch.feature.products.data.model

import br.com.brunocarvalhs.howmuch.core.domain.model.TrashedProduct
import br.com.brunocarvalhs.howmuch.feature.products.data.mapper.toDomain
import br.com.brunocarvalhs.howmuch.feature.products.data.mapper.toModel
import kotlinx.serialization.Serializable

/**
 * Documento de `shopping/{shoppingId}/trash/{id}`. O `id` repete o do produto para a regra do
 * Firestore exigir `id == productId`, como já acontece em `products`.
 */
@Serializable
internal data class TrashedProductModel(
    val id: String,
    val product: ProductModel,
    val deletedAt: Long = 0L,
    val deletedBy: String? = null
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "product" to product.toMap(),
        "deletedAt" to deletedAt,
        "deletedBy" to deletedBy
    )
}

internal fun TrashedProductModel.toDomain(): TrashedProduct = TrashedProduct(
    product = product.toDomain(),
    deletedAt = deletedAt,
    deletedBy = deletedBy
)

internal fun TrashedProduct.toModel(): TrashedProductModel = TrashedProductModel(
    id = product.id,
    product = product.toModel(),
    deletedAt = deletedAt,
    deletedBy = deletedBy
)
