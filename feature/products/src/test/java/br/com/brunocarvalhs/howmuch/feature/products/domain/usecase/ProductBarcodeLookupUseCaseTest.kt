package br.com.brunocarvalhs.howmuch.feature.products.domain.usecase

import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.feature.products.domain.model.ProductLookupResult
import br.com.brunocarvalhs.howmuch.feature.products.domain.repository.ProductCatalogRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ProductBarcodeLookupUseCaseTest {

    private val repository = mockk<ProductCatalogRepository>()
    private val useCase = ProductBarcodeLookupUseCase(repository)

    @Test
    fun `a valid GTIN is looked up in the repository`() = runTest {
        val found = ProductLookupResult.Found(Product(id = "1", name = "A", quantity = 1.0))
        coEvery { repository.lookupByBarcode("7894900011517") } returns Result.success(found)

        assertEquals(found, useCase(" 7894900011517 ").getOrThrow())
    }

    @Test
    fun `a malformed code is NotFound without touching the network`() = runTest {
        assertEquals(ProductLookupResult.NotFound, useCase("7894900011518").getOrThrow())
        coVerify(exactly = 0) { repository.lookupByBarcode(any()) }
    }
}
