package br.com.brunocarvalhs.howmuch.feature.products.data.services

import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.core.ui.entity.ProductCategory
import br.com.brunocarvalhs.howmuch.feature.products.domain.model.ProductLookupResult
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import java.util.UUID

/**
 * Maps the Open Food Facts v2 product response
 * (`GET /api/v2/product/{gtin}.json`) into a [ProductLookupResult]. `status == 1` means the
 * product exists; anything else, or a missing name, is [ProductLookupResult.NotFound].
 */
internal object OpenFoodFactsParser {

    const val ENDPOINT = "https://world.openfoodfacts.org/api/v2/product"

    /** Only the fields we map, to keep the payload small. */
    const val FIELDS =
        "code,product_name,product_name_pt,brands,categories_tags,categories,image_front_small_url,image_small_url"

    fun parse(gtin: String, response: JsonObject?, idFactory: () -> String = { UUID.randomUUID().toString() }):
        ProductLookupResult {
        val found = (response?.get("status") as? JsonPrimitive)?.intOrNull == STATUS_FOUND
        val product = (response?.get("product") as? JsonObject)?.takeIf { found }
        val name = product?.let { it.string("product_name_pt") ?: it.string("product_name") }
        if (product == null || name == null) return ProductLookupResult.NotFound

        val brand = product.string("brands")?.split(",")?.firstOrNull()?.trim()?.takeIf { it.isNotBlank() }
        val fullName = if (brand != null && !name.contains(brand, ignoreCase = true)) "$name $brand" else name

        return ProductLookupResult.Found(
            Product(
                id = idFactory(),
                name = fullName,
                quantity = 1.0,
                price = null,
                category = ProductCategory.fromString(categoryHint(product)).name,
                barcode = gtin,
                imageUrl = imageUrl(product)
            )
        )
    }

    /** `categories_tags` looks like `en:beverages`; drop the language prefix before matching. */
    private fun categoryHint(product: JsonObject): String? {
        val tag = (product["categories_tags"] as? JsonArray)
            ?.firstNotNullOfOrNull { (it as? JsonPrimitive)?.contentOrNull }
            ?.substringAfter(':')
        return tag ?: product.string("categories")?.split(",")?.firstOrNull()?.trim()
    }

    /** Small front photo first; only https, so the list never loads a cleartext image. */
    private fun imageUrl(product: JsonObject): String? =
        sequenceOf("image_front_small_url", "image_small_url")
            .mapNotNull { product.string(it) }
            .firstOrNull { it.startsWith("https://") }

    private fun JsonObject.string(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }

    private const val STATUS_FOUND = 1
}
