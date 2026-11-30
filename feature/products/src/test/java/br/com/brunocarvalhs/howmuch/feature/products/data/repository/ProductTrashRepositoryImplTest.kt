package br.com.brunocarvalhs.howmuch.feature.products.data.repository

import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.core.domain.model.TrashedProduct
import br.com.brunocarvalhs.howmuch.core.domain.services.NetworkService
import br.com.brunocarvalhs.howmuch.feature.products.data.model.ProductModel
import br.com.brunocarvalhs.howmuch.feature.products.data.model.TrashedProductModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductTrashRepositoryImplTest {

    private val networkService = mockk<NetworkService>()
    private val repository = ProductTrashRepositoryImpl(networkService)

    @Test
    fun `add writes the product snapshot to the list trash`() = runTest {
        val request = slot<NetworkService.NetworkRequest>()
        coEvery { networkService.make(capture(request), String::class, any()) } returns "ok"

        val result = repository.add(Product(id = "p1", name = "Arroz", quantity = 2.0), "s1", "user-1")

        assertTrue(result.isSuccess)
        assertEquals("shopping/s1/trash", request.captured.endpoint)
        assertEquals(NetworkService.Method.POST, request.captured.method)
        assertEquals("p1", request.captured.payload?.get("id"))
        assertEquals("user-1", request.captured.payload?.get("deletedBy"))
        assertEquals("Arroz", (request.captured.payload?.get("product") as Map<*, *>)["name"])
    }

    @Test
    fun `add fails when the write throws`() = runTest {
        coEvery { networkService.make(any(), String::class, any()) } throws
            NetworkService.NetworkException(message = "denied")

        assertTrue(repository.add(Product(id = "p1", name = "Arroz", quantity = 1.0), "s1", null).isFailure)
    }

    @Test
    fun `remove deletes the record of the product`() = runTest {
        val request = slot<NetworkService.NetworkRequest>()
        coEvery { networkService.make(capture(request), String::class, any()) } returns "ok"

        assertTrue(repository.remove("p1", "s1").isSuccess)
        assertEquals("shopping/s1/trash/p1", request.captured.endpoint)
        assertEquals(NetworkService.Method.DELETE, request.captured.method)
    }

    @Test
    fun `observe maps the records most recent first`() = runTest {
        val older = TrashedProductModel("a", ProductModel(id = "a", name = "Arroz", quantity = 1.0), 1L, "u1")
        val newer = TrashedProductModel("b", ProductModel(id = "b", name = "Feijão", quantity = 1.0), 2L, null)
        every { networkService.observe<List<TrashedProductModel>>(any(), any(), any()) } returns
            flowOf(listOf(older, newer))

        val items: List<TrashedProduct> = repository.observe("s1").first()

        assertEquals(listOf("b", "a"), items.map { it.product.id })
        assertEquals("u1", items[1].deletedBy)
    }

    @Test
    fun `observe emits an empty list when the listener fails`() = runTest {
        every { networkService.observe<List<TrashedProductModel>>(any(), any(), any()) } returns
            flow { throw NetworkService.NetworkException(message = "denied") }

        assertEquals(emptyList<TrashedProduct>(), repository.observe("s1").first())
    }
}
