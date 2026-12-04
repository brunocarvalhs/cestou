package br.com.brunocarvalhs.howmuch.feature.shopping.data.repository

import app.cash.turbine.test
import br.com.brunocarvalhs.howmuch.core.domain.model.AuthenticatedUser
import br.com.brunocarvalhs.howmuch.core.domain.model.Shopping
import br.com.brunocarvalhs.howmuch.core.domain.services.AuthService
import br.com.brunocarvalhs.howmuch.core.domain.services.DocumentId
import br.com.brunocarvalhs.howmuch.core.domain.services.NetworkService
import br.com.brunocarvalhs.howmuch.feature.shopping.data.model.ShoppingModel
import br.com.brunocarvalhs.howmuch.feature.shopping.data.model.ShortCodeModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

class ShoppingRepositoryImplTest {

    private val networkService = mockk<NetworkService>()
    private val authService = mockk<AuthService>()
    private val repository = ShoppingRepositoryImpl(networkService, authService)

    private val model = ShoppingModel(
        id = "s1",
        title = "Weekly Groceries",
        description = "desc",
        price = 10.0,
        status = Shopping.Status.NEW,
        users = listOf("user-1"),
        roles = mapOf("user-1" to "OWNER")
    )

    @Test
    fun `observeAll emits mapped list when user resolves`() = runTest {
        coEvery { authService.getOrCreateUserId() } returns AuthenticatedUser(id = "user-1")
        every { networkService.observe<List<ShoppingModel>>(any(), any(), any()) } returns flowOf(listOf(model))

        repository.observeAll().test {
            val result = awaitItem()
            assertEquals(1, result.size)
            assertEquals("s1", result[0].id)
            awaitComplete()
        }
    }

    @Test
    fun `observeAll emits empty list when network returns null`() = runTest {
        coEvery { authService.getOrCreateUserId() } returns AuthenticatedUser(id = "user-1")
        every { networkService.observe<List<ShoppingModel>>(any(), any(), any()) } returns flowOf(null)

        repository.observeAll().test {
            assertEquals(emptyList<Shopping>(), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `observeAll emits empty list without querying network when user id cannot be resolved`() = runTest {
        coEvery { authService.getOrCreateUserId() } throws IllegalStateException("no session")

        repository.observeAll().test {
            assertEquals(emptyList<Shopping>(), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `observeById emits mapped shopping`() = runTest {
        every { networkService.observe<ShoppingModel>(any(), any(), any()) } returns flowOf(model)

        repository.observeById("s1").test {
            assertEquals("s1", awaitItem()?.id)
            awaitComplete()
        }
    }

    @Test
    fun `observeById emits null when network returns null`() = runTest {
        every { networkService.observe<ShoppingModel>(any(), any(), any()) } returns flowOf(null)

        repository.observeById("s1").test {
            assertNull(awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `getAll returns mapped list when user resolves`() = runTest {
        coEvery { authService.getOrCreateUserId() } returns AuthenticatedUser(id = "user-1")
        coEvery { networkService.make<List<ShoppingModel>>(any(), any(), any()) } returns listOf(model)

        val result = repository.getAll()

        assertEquals(1, result.size)
        assertEquals("s1", result[0].id)
    }

    @Test
    fun `getAll returns empty list when user id cannot be resolved`() = runTest {
        coEvery { authService.getOrCreateUserId() } throws IllegalStateException("no session")

        val result = repository.getAll()

        assertEquals(emptyList<Shopping>(), result)
    }

    @Test
    fun `getAll returns empty list when network returns null`() = runTest {
        coEvery { authService.getOrCreateUserId() } returns AuthenticatedUser(id = "user-1")
        coEvery { networkService.make<List<ShoppingModel>>(any(), any(), any()) } returns null

        val result = repository.getAll()

        assertEquals(emptyList<Shopping>(), result)
    }

    @Test
    fun `getAll propagates the exception when the network call fails`() = runTest {
        coEvery { authService.getOrCreateUserId() } returns AuthenticatedUser(id = "user-1")
        coEvery {
            networkService.make<List<ShoppingModel>>(any(), any(), any())
        } throws NetworkService.NetworkException(message = "offline")

        val result = runCatching { repository.getAll() }

        assertTrue(result.isFailure)
    }

    @Test
    fun `getById returns mapped shopping`() = runTest {
        coEvery { networkService.make<ShoppingModel>(any(), any(), any()) } returns model

        val result = repository.getById("s1")

        assertEquals("s1", result?.id)
    }

    @Test
    fun `getById returns null when network returns null`() = runTest {
        coEvery { networkService.make<ShoppingModel>(any(), any(), any()) } returns null

        val result = repository.getById("s1")

        assertNull(result)
    }

    @Test
    fun `create sends the mapped payload`() = runTest {
        coEvery { networkService.make<String>(any(), any(), any()) } returns "s1"

        repository.create(model.toDomainForTest())
    }

    @Test
    fun `update sends the mapped payload`() = runTest {
        coEvery { networkService.make<Boolean>(any(), any(), any()) } returns true

        repository.update(model.toDomainForTest())
    }

    private fun stubDelete(requests: MutableList<NetworkService.NetworkRequest>, deleteResult: Any?) {
        coEvery { networkService.make<Any>(any(), any(), any()) } answers {
            val request = firstArg<NetworkService.NetworkRequest>()
            requests += request
            when {
                request.method != NetworkService.Method.GET -> deleteResult
                request.endpoint.endsWith("/trash") -> listOf(DocumentId("t1"))
                else -> listOf(DocumentId("p1"))
            }
        }
    }

    @Test
    fun `delete removes products and the trash before the list document`() = runTest {
        val requests = mutableListOf<NetworkService.NetworkRequest>()
        stubDelete(requests, true)

        repository.delete(model.toDomainForTest())

        assertEquals(
            listOf(
                "shopping/s1/products" to NetworkService.Method.GET,
                "shopping/s1/products/p1" to NetworkService.Method.DELETE,
                "shopping/s1/trash" to NetworkService.Method.GET,
                "shopping/s1/trash/t1" to NetworkService.Method.DELETE,
                "shopping/s1" to NetworkService.Method.DELETE
            ),
            requests.map { it.endpoint to it.method }
        )
    }

    @Test
    fun `delete throws and keeps the list when a product cannot be deleted`() = runTest {
        val requests = mutableListOf<NetworkService.NetworkRequest>()
        stubDelete(requests, null)

        val result = runCatching { repository.delete(model.toDomainForTest()) }

        assertTrue(result.isFailure)
        assertEquals(2, requests.size)
    }

    @Test
    fun `join adds the user to the shopping list`() = runTest {
        coEvery { networkService.make<Boolean>(any(), any(), any()) } returns true

        repository.join("s1", "user-2")
    }

    @Test
    fun `leave sends arrayRemove for users and delete for the role`() = runTest {
        val slot = slot<NetworkService.NetworkRequest>()
        coEvery { networkService.make<Boolean>(capture(slot), any(), any()) } returns true

        repository.leave("s1", "u1")

        assertEquals("shopping/s1", slot.captured.endpoint)
        assertEquals(NetworkService.Method.PUT, slot.captured.method)
        assertEquals(
            mapOf(
                "users" to NetworkService.FieldOp.ArrayRemove(listOf("u1")),
                "roles.u1" to NetworkService.FieldOp.Delete
            ),
            slot.captured.payload
        )
    }

    @Test
    fun `leave throws when the write fails`() = runTest {
        coEvery { networkService.make<Boolean>(any(), any(), any()) } returns null

        assertThrows(IllegalStateException::class.java) { runBlocking { repository.leave("s1", "u1") } }
    }

    private fun stubShortCodes(
        requests: MutableList<NetworkService.NetworkRequest>,
        index: ShortCodeModel?,
        legacy: List<ShoppingModel>? = null
    ) {
        coEvery { networkService.make<Any>(any(), any(), any()) } answers {
            val request = firstArg<NetworkService.NetworkRequest>()
            requests += request
            when {
                request.method != NetworkService.Method.GET -> true
                request.endpoint.startsWith("shortCodes/") -> index
                request.endpoint.endsWith("/products") || request.endpoint.endsWith("/trash") -> emptyList<DocumentId>()
                else -> legacy
            }
        }
    }

    @Test
    fun `create writes the share code index after the list`() = runTest {
        val requests = mutableListOf<NetworkService.NetworkRequest>()
        stubShortCodes(requests, index = null)

        repository.create(model.toDomainForTest().copy(shortCode = "ABC123"))

        assertEquals(listOf("shopping", "shortCodes"), requests.map { it.endpoint })
        assertEquals(mapOf("id" to "ABC123", "shoppingId" to "s1"), requests[1].payload)
    }

    @Test
    fun `resolveShortCode reads the index`() = runTest {
        stubShortCodes(mutableListOf(), index = ShortCodeModel("ABC123", "s1"))

        assertEquals("s1", repository.resolveShortCode("ABC123"))
    }

    @Test
    fun `resolveShortCode falls back to the legacy query for lists without an index`() = runTest {
        stubShortCodes(mutableListOf(), index = null, legacy = listOf(model))

        assertEquals("s1", repository.resolveShortCode("ABC123"))
    }

    @Test
    fun `resolveShortCode returns null when nothing matches`() = runTest {
        stubShortCodes(mutableListOf(), index = null, legacy = emptyList())

        assertNull(repository.resolveShortCode("ABC123"))
    }

    @Test
    fun `ensureShortCodeIndex writes the index only when it is missing`() = runTest {
        val missing = mutableListOf<NetworkService.NetworkRequest>()
        stubShortCodes(missing, index = null)
        repository.ensureShortCodeIndex(model.toDomainForTest().copy(shortCode = "ABC123"))
        assertEquals(NetworkService.Method.POST, missing.last().method)

        val present = mutableListOf<NetworkService.NetworkRequest>()
        stubShortCodes(present, index = ShortCodeModel("ABC123", "s1"))
        repository.ensureShortCodeIndex(model.toDomainForTest().copy(shortCode = "ABC123"))
        assertEquals(listOf(NetworkService.Method.GET), present.map { it.method })
    }

    @Test
    fun `delete removes the share code index before the list when it points to it`() = runTest {
        val requests = mutableListOf<NetworkService.NetworkRequest>()
        stubShortCodes(requests, index = ShortCodeModel("ABC123", "s1"))

        repository.delete(model.toDomainForTest().copy(shortCode = "ABC123"))

        assertEquals(
            listOf(
                "shortCodes/ABC123" to NetworkService.Method.GET,
                "shortCodes/ABC123" to NetworkService.Method.DELETE,
                "shopping/s1/products" to NetworkService.Method.GET,
                "shopping/s1/trash" to NetworkService.Method.GET,
                "shopping/s1" to NetworkService.Method.DELETE
            ),
            requests.map { it.endpoint to it.method }
        )
    }

    @Test
    fun `delete keeps a share code index that belongs to another list`() = runTest {
        val requests = mutableListOf<NetworkService.NetworkRequest>()
        stubShortCodes(requests, index = ShortCodeModel("ABC123", "original"))

        repository.delete(model.toDomainForTest().copy(shortCode = "ABC123"))

        assertTrue(requests.none { it.endpoint == "shortCodes/ABC123" && it.method == NetworkService.Method.DELETE })
    }

    @Test
    fun `updatePositions succeeds`() = runTest {
        coEvery { networkService.make<Boolean>(any(), any(), any()) } returns true

        val result = repository.updatePositions(listOf(model.toDomainForTest()))

        assertTrue(result.isSuccess)
    }

    @Test
    fun `updatePositions writes each shopping's position`() = runTest {
        /** Writes run in parallel on Dispatchers.IO, so a plain ArrayList could lose an add. */
        val requests = CopyOnWriteArrayList<NetworkService.NetworkRequest>()
        coEvery { networkService.make<Boolean>(capture(requests), any(), any()) } returns true

        val shoppings = listOf(
            model.copy(id = "s1", position = 0).toDomainForTest(),
            model.copy(id = "s2", position = 1).toDomainForTest()
        )

        repository.updatePositions(shoppings)

        assertEquals(2, requests.size)
        assertTrue(requests.any { it.endpoint == "shopping/s1" && it.payload == mapOf("position" to 0) })
        assertTrue(requests.any { it.endpoint == "shopping/s2" && it.payload == mapOf("position" to 1) })
    }

    @Test
    fun `updatePositions fails when network throws`() = runTest {
        coEvery {
            networkService.make<Boolean>(any(), any(), any())
        } throws NetworkService.NetworkException(message = "offline")

        val result = repository.updatePositions(listOf(model.toDomainForTest()))

        assertTrue(result.isFailure)
    }

    @Test
    fun `updateFields sends only the given fields`() = runTest {
        val slot = slot<NetworkService.NetworkRequest>()
        coEvery { networkService.make<Boolean>(capture(slot), any(), any()) } returns true

        val result = repository.updateFields("s1", mapOf("title" to "New title"))

        assertTrue(result.isSuccess)
        assertEquals("shopping/s1", slot.captured.endpoint)
        assertEquals(NetworkService.Method.PUT, slot.captured.method)
        assertEquals(mapOf("title" to "New title"), slot.captured.payload)
    }

    @Test
    fun `updateFields fails when network throws`() = runTest {
        coEvery {
            networkService.make<Boolean>(any(), any(), any())
        } throws NetworkService.NetworkException(message = "offline")

        val result = repository.updateFields("s1", mapOf("title" to "New title"))

        assertTrue(result.isFailure)
    }

    private fun ShoppingModel.toDomainForTest(): Shopping = Shopping(
        id = id,
        title = title,
        description = description,
        price = price,
        status = status,
        users = users,
        roles = roles,
        position = position
    )
}
