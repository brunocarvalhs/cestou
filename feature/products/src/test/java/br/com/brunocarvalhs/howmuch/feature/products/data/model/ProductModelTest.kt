package br.com.brunocarvalhs.howmuch.feature.products.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ProductModelTest {

    companion object {
        private const val TIMESTAMP = 100L
        private const val IMAGE_URL = "https://images.openfoodfacts.org/x.jpg"
    }

    @Test
    fun `toMap includes every field plus the computed total`() {
        val model = ProductModel(
            id = "1",
            name = "Arroz",
            quantity = 2.0,
            price = UNIT_PRICE,
            isPurchased = true,
            category = "Mercearia",
            barcode = "789",
            imageUrl = IMAGE_URL,
            unit = "kg"
        )

        val map = model.toMap()

        assertEquals("1", map["id"])
        assertEquals("Arroz", map["name"])
        assertEquals(2.0, map["quantity"])
        assertEquals(UNIT_PRICE, map["price"])
        assertEquals(true, map["isPurchased"])
        assertEquals("Mercearia", map["category"])
        assertEquals("789", map["barcode"])
        assertEquals(IMAGE_URL, map["imageUrl"])
        assertEquals("kg", map["unit"])
        assertEquals(EXPECTED_TOTAL, map["total"])
        assertEquals(emptyList<Map<String, Any?>>(), map["history"])
    }

    @Test
    fun `fromMap reads the image and leaves it null for products saved before it existed`() {
        val base = mapOf<String, Any?>("id" to "1", "name" to "Arroz")

        assertEquals(IMAGE_URL, ProductModel.fromMap(base + ("imageUrl" to IMAGE_URL)).imageUrl)
        assertEquals(null, ProductModel.fromMap(base).imageUrl)
    }

    @Test
    fun `toMap serializes history entries as maps`() {
        val model = ProductModel(
            id = "1",
            name = "Arroz",
            quantity = 2.0,
            history = listOf(ProductActivityModel(userId = "user-a", action = "ADDED", timestamp = TIMESTAMP))
        )

        val history = model.toMap()["history"] as List<*>

        assertEquals(1, history.size)
        assertEquals(mapOf("userId" to "user-a", "action" to "ADDED", "timestamp" to TIMESTAMP), history.first())
    }

    @Test
    fun `toMap computes a zero total when price is null`() {
        val model = ProductModel(id = "1", name = "Arroz", quantity = 2.0, price = null)

        assertEquals(0.0, model.toMap()["total"])
    }

    @Test
    fun `fromMap parses a complete map`() {
        val map = mapOf(
            "id" to "1",
            "name" to "Arroz",
            "quantity" to 2,
            "price" to INT_PRICE,
            "isPurchased" to true,
            "category" to "Mercearia",
            "barcode" to "789",
            "unit" to "kg"
        )

        val model = ProductModel.fromMap(map)

        assertEquals("1", model.id)
        assertEquals("Arroz", model.name)
        assertEquals(2.0, model.quantity, 0.0)
        assertEquals(UNIT_PRICE, model.price)
        assertEquals(true, model.isPurchased)
        assertEquals("Mercearia", model.category)
        assertEquals("789", model.barcode)
        assertEquals("kg", model.unit)
    }

    @Test
    fun `fromMap falls back to defaults for missing optional fields`() {
        val map = mapOf("id" to "1", "name" to "Arroz")

        val model = ProductModel.fromMap(map)

        assertEquals(1.0, model.quantity, 0.0)
        assertEquals(0.0, model.price)
        assertEquals(false, model.isPurchased)
        assertEquals("Outros", model.category)
        assertEquals(null, model.barcode)
        assertEquals("un", model.unit)
        assertEquals(emptyList<ProductActivityModel>(), model.history)
    }

    @Test
    fun `fromMap parses history entries back into ProductActivityModel`() {
        val map = mapOf(
            "id" to "1",
            "name" to "Arroz",
            "history" to listOf(mapOf("userId" to "user-a", "action" to "ADDED", "timestamp" to TIMESTAMP))
        )

        val model = ProductModel.fromMap(map)

        assertEquals(1, model.history.size)
        assertEquals("user-a", model.history.first().userId)
        assertEquals("ADDED", model.history.first().action)
        assertEquals(TIMESTAMP, model.history.first().timestamp)
    }

    @Test
    fun `fromMap ignores a missing history key without crashing`() {
        val model = ProductModel.fromMap(mapOf("id" to "1", "name" to "Arroz"))

        assertEquals(emptyList<ProductActivityModel>(), model.history)
    }

    @Test
    fun `fromMap drops malformed history entries instead of crashing the whole parse`() {
        val map = mapOf(
            "id" to "1",
            "name" to "Arroz",
            "history" to listOf(
                mapOf("userId" to "user-a", "action" to "ADDED", "timestamp" to TIMESTAMP),
                mapOf("action" to "EDITED"), // missing userId — dropped, not fatal
                "not even a map" // wrong element type — dropped, not fatal
            )
        )

        val model = ProductModel.fromMap(map)

        assertEquals(1, model.history.size)
        assertEquals("user-a", model.history.first().userId)
    }
}

private const val EXPECTED_TOTAL = 10.0

private const val UNIT_PRICE = 5.0

private const val INT_PRICE = 5
