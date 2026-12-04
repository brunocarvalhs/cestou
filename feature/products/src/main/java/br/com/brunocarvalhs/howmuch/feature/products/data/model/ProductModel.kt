package br.com.brunocarvalhs.howmuch.feature.products.data.model

import br.com.brunocarvalhs.howmuch.core.domain.extensions.orEmpty
import kotlinx.serialization.Serializable

@Serializable
internal data class ProductModel(
    val id: String,
    val name: String,
    val quantity: Double,
    val price: Double? = null,
    val isPurchased: Boolean = false,
    val category: String = "Outros",
    val barcode: String? = null,
    val imageUrl: String? = null,
    val unit: String = "un",
    val history: List<ProductActivityModel> = emptyList()
) {
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "id" to id,
            "name" to name,
            "quantity" to quantity,
            "price" to price,
            "isPurchased" to isPurchased,
            "category" to category,
            "barcode" to barcode,
            "imageUrl" to imageUrl,
            "unit" to unit,
            "total" to price.orEmpty() * quantity,
            "history" to history.map { it.toMap() }
        )
    }

    companion object {
        fun fromMap(map: Map<String, Any?>): ProductModel {
            return ProductModel(
                id = map["id"] as String,
                name = map["name"] as String,
                quantity = (map["quantity"] as? Number)?.toDouble() ?: 1.0,
                price = (map["price"] as? Number)?.toDouble() ?: 0.0,
                isPurchased = map["isPurchased"] as? Boolean ?: false,
                category = map["category"] as? String ?: "Outros",
                barcode = map["barcode"] as? String,
                imageUrl = map["imageUrl"] as? String,
                unit = map["unit"] as? String ?: "un",
                history = (map["history"] as? List<*>)
                    ?.filterIsInstance<Map<String, Any?>>()
                    ?.mapNotNull { ProductActivityModel.fromMap(it) }
                    ?: emptyList()
            )
        }
    }
}
