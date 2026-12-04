package br.com.brunocarvalhs.howmuch.feature.products.data.repository

import br.com.brunocarvalhs.howmuch.core.domain.services.NetworkService
import br.com.brunocarvalhs.howmuch.feature.products.domain.model.ProductLookupResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Test

class OpenFoodFactsCatalogRepositoryTest {

    private val cloudNetwork = mockk<NetworkService>()
    private val repository = OpenFoodFactsCatalogRepository(cloudNetwork)

    private val found = Json.parseToJsonElement(
        """{"status":1,"product":{"product_name":"Refrigerante","brands":"Coca-Cola"}}"""
    ) as JsonObject

    @Test
    fun `maps a product found in Open Food Facts and identifies the app`() = runTest {
        val request = slot<NetworkService.NetworkRequest>()
        coEvery { cloudNetwork.make(capture(request), JsonObject::class, any()) } returns found

        val product = (repository.lookupByBarcode(GTIN).getOrThrow() as ProductLookupResult.Found).product

        assertEquals("Refrigerante Coca-Cola", product.name)
        assertEquals(GTIN, product.barcode)
        assertEquals("https://world.openfoodfacts.org/api/v2/product/$GTIN.json", request.captured.endpoint)
        assertEquals(NetworkService.Method.GET, request.captured.method)
        assertEquals("Cestou-Android", request.captured.headers?.get("User-Agent"))
    }

    @Test
    fun `a missing response is NotFound`() = runTest {
        coEvery { cloudNetwork.make(any(), JsonObject::class, any()) } returns null

        assertEquals(ProductLookupResult.NotFound, repository.lookupByBarcode(GTIN).getOrThrow())
    }

    @Test
    fun `answers are cached so a re-scan does not hit the network`() = runTest {
        coEvery { cloudNetwork.make(any(), JsonObject::class, any()) } returns found

        repository.lookupByBarcode(GTIN)
        repository.lookupByBarcode(GTIN)

        coVerify(exactly = 1) { cloudNetwork.make(any(), JsonObject::class, any()) }
    }

    @Test
    fun `a missing response is not cached`() = runTest {
        coEvery { cloudNetwork.make(any(), JsonObject::class, any()) } returns null

        repository.lookupByBarcode(GTIN)
        repository.lookupByBarcode(GTIN)

        coVerify(exactly = 2) { cloudNetwork.make(any(), JsonObject::class, any()) }
    }

    private companion object {
        const val GTIN = "7894900011517"
    }
}
