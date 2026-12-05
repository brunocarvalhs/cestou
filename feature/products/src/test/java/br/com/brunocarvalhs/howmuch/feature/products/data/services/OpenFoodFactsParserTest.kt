package br.com.brunocarvalhs.howmuch.feature.products.data.services

import br.com.brunocarvalhs.howmuch.feature.products.domain.model.ProductLookupResult
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OpenFoodFactsParserTest {

    private fun json(raw: String) = Json.parseToJsonElement(raw) as JsonObject

    private fun parse(raw: String?) = OpenFoodFactsParser.parse(GTIN, raw?.let(::json)) { "id-1" }

    @Test
    fun `prefers the Portuguese name and appends the brand`() {
        val raw = """{"status":1,"product":{"product_name":"Soda","product_name_pt":"Refrigerante",""" +
            """"brands":"Coca-Cola, X"}}"""
        val result = parse(raw) as ProductLookupResult.Found

        assertEquals("Refrigerante Coca-Cola", result.product.name)
        assertEquals(GTIN, result.product.barcode)
        assertEquals("id-1", result.product.id)
        assertNull(result.product.price)
        assertEquals(1.0, result.product.quantity, 0.0)
    }

    @Test
    fun `takes the small front photo as the product image`() {
        val result = parse(
            """{"status":1,"product":{"product_name":"Arroz","image_front_small_url":"$FRONT",""" +
                """"image_small_url":"$SMALL"}}"""
        ) as ProductLookupResult.Found

        assertEquals(FRONT, result.product.imageUrl)
    }

    @Test
    fun `falls back to the generic small photo`() {
        val result = parse(
            """{"status":1,"product":{"product_name":"Arroz","image_small_url":"$SMALL"}}"""
        ) as ProductLookupResult.Found

        assertEquals(SMALL, result.product.imageUrl)
    }

    @Test
    fun `ignores blank and non-https photos`() {
        val result = parse(
            """{"status":1,"product":{"product_name":"Arroz","image_front_small_url":"  ",""" +
                """"image_small_url":"http://images.openfoodfacts.org/x.jpg"}}"""
        ) as ProductLookupResult.Found

        assertNull(result.product.imageUrl)
    }

    @Test
    fun `a product without photos has no image`() {
        val result = parse("""{"status":1,"product":{"product_name":"Arroz"}}""") as ProductLookupResult.Found

        assertNull(result.product.imageUrl)
    }

    @Test
    fun `does not repeat a brand already in the name`() {
        val result = parse(
            """{"status":1,"product":{"product_name":"Leite Itambé","brands":"Itambé"}}"""
        ) as ProductLookupResult.Found

        assertEquals("Leite Itambé", result.product.name)
    }

    @Test
    fun `falls back to the generic name without a brand`() {
        val result = parse("""{"status":1,"product":{"product_name":"Arroz"}}""") as ProductLookupResult.Found

        assertEquals("Arroz", result.product.name)
    }

    @Test
    fun `status zero, a null response, or no name are NotFound`() {
        assertEquals(ProductLookupResult.NotFound, parse("""{"status":0,"status_verbose":"product not found"}"""))
        assertEquals(ProductLookupResult.NotFound, parse(null))
        assertEquals(ProductLookupResult.NotFound, parse("""{"status":1,"product":{"brands":"X"}}"""))
        assertEquals(ProductLookupResult.NotFound, parse("""{"status":1,"product":{"product_name":"  "}}"""))
    }

    @Test
    fun `category tags drop the language prefix before matching`() {
        val withTag = parse(
            """{"status":1,"product":{"product_name":"A","categories_tags":["en:beverages"]}}"""
        ) as ProductLookupResult.Found
        val withCategories = parse(
            """{"status":1,"product":{"product_name":"A","categories":"Bebidas, Refrigerantes"}}"""
        ) as ProductLookupResult.Found

        assertEquals("BEBIDAS", withTag.product.category)
        assertEquals("BEBIDAS", withCategories.product.category)
    }

    private companion object {
        const val GTIN = "7894900011517"
        const val FRONT = "https://images.openfoodfacts.org/images/products/789/front_pt.200.jpg"
        const val SMALL = "https://images.openfoodfacts.org/images/products/789/small.200.jpg"
    }
}
