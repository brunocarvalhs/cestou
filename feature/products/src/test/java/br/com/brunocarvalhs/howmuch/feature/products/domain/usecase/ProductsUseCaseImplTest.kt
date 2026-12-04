package br.com.brunocarvalhs.howmuch.feature.products.domain.usecase

import br.com.brunocarvalhs.howmuch.core.domain.model.AuthenticatedUser
import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.core.domain.model.TrashedProduct
import br.com.brunocarvalhs.howmuch.core.domain.services.AuthService
import br.com.brunocarvalhs.howmuch.core.remoteconfig.contract.FeatureFlagService
import br.com.brunocarvalhs.howmuch.core.remoteconfig.model.FeatureFlagKeys
import br.com.brunocarvalhs.howmuch.feature.products.domain.repository.ProductRepository
import br.com.brunocarvalhs.howmuch.feature.products.domain.repository.ProductTrashRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductsUseCaseImplTest {

    private val repository = mockk<ProductRepository>()
    private val trashRepository = mockk<ProductTrashRepository>()
    private val authService = mockk<AuthService> {
        every { currentUser } returns AuthenticatedUser(id = "user-1")
    }
    private val featureFlags = mockk<FeatureFlagService> {
        every { isEnabled(any(), any()) } returns true
    }
    private val useCase = ProductsUseCaseImpl(repository, trashRepository, authService, featureFlags)

    private val product = Product(id = "p1", name = "Milk", quantity = 1.0, price = 5.0)

    @Test
    fun `invoke returns every product for a shopping list`() = runTest {
        coEvery { repository.getAllProducts("list1") } returns flowOf(listOf(product))

        assertEquals(listOf(product), useCase("list1").first())
    }

    @Test
    fun `remove deletes the item and records it in the trash with who removed it`() = runTest {
        coEvery { repository.deleteProduct("p1", "list1") } returns Result.success(Unit)
        coEvery { trashRepository.add(product, "list1", "user-1") } returns Result.success(Unit)

        val result = useCase.remove(product, "list1")

        assertTrue(result.isSuccess)
        coVerifyOrder {
            repository.deleteProduct("p1", "list1")
            trashRepository.add(product, "list1", "user-1")
        }
    }

    @Test
    fun `remove still succeeds when the trash record fails`() = runTest {
        coEvery { repository.deleteProduct("p1", "list1") } returns Result.success(Unit)
        coEvery { trashRepository.add(any(), any(), any()) } returns Result.failure(IllegalStateException("denied"))

        assertTrue(useCase.remove(product, "list1").isSuccess)
    }

    @Test
    fun `a failed remove writes nothing to the trash`() = runTest {
        coEvery { repository.deleteProduct("p1", "list1") } returns Result.failure(IllegalStateException("locked"))

        val result = useCase.remove(product, "list1")

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { trashRepository.add(any(), any(), any()) }
    }

    @Test
    fun `remove skips the trash when the toggle is off`() = runTest {
        every { featureFlags.isEnabled(FeatureFlagKeys.CART_TRASH_ENABLED, any()) } returns false
        coEvery { repository.deleteProduct("p1", "list1") } returns Result.success(Unit)

        useCase.remove(product, "list1")

        coVerify(exactly = 0) { trashRepository.add(any(), any(), any()) }
    }

    @Test
    fun `delete by id is a plain removal that never touches the trash`() = runTest {
        coEvery { repository.deleteProduct("p1", "list1") } returns Result.success(Unit)

        assertTrue(useCase.delete("p1", "list1").isSuccess)
        coVerify(exactly = 0) { repository.getAllProducts(any()) }
        coVerify(exactly = 0) { trashRepository.add(any(), any(), any()) }
    }

    @Test
    fun `restore saves the same product and drops its trash record`() = runTest {
        coEvery { repository.saveProduct(product, "list1") } returns Result.success(Unit)
        coEvery { trashRepository.remove("p1", "list1") } returns Result.success(Unit)

        val result = useCase.restore(product, "list1")

        assertTrue(result.isSuccess)
        coVerifyOrder {
            repository.saveProduct(product, "list1")
            trashRepository.remove("p1", "list1")
        }
    }

    @Test
    fun `restore on a finished list fails and keeps the trash record`() = runTest {
        coEvery { repository.saveProduct(product, "list1") } returns Result.failure(IllegalStateException("locked"))

        assertTrue(useCase.restore(product, "list1").isFailure)
        coVerify(exactly = 0) { trashRepository.remove(any(), any()) }
    }

    @Test
    fun `observeTrash forwards the repository flow`() = runTest {
        val record = TrashedProduct(product, deletedAt = 1L, deletedBy = "user-1")
        every { trashRepository.observe("list1") } returns flowOf(listOf(record))

        assertEquals(listOf(record), useCase.observeTrash("list1").first())
    }

    @Test
    fun `update forwards to the repository`() = runTest {
        coEvery { repository.updateProduct(product, "list1") } returns Result.success(Unit)

        val result = useCase.update(product, "list1")

        assertTrue(result.isSuccess)
    }

    @Test
    fun `save forwards to the repository`() = runTest {
        coEvery { repository.saveProduct(product, "list1") } returns Result.success(Unit)

        val result = useCase.save(product, "list1")

        assertTrue(result.isSuccess)
    }

    @Test
    fun `move saves into the target list before deleting from the current list, never via the trash`() = runTest {
        coEvery { repository.saveProduct(product, "list2") } returns Result.success(Unit)
        coEvery { repository.deleteProduct("p1", "list1") } returns Result.success(Unit)

        val result = useCase.move(product, "list1", "list2")

        assertTrue(result.isSuccess)
        coVerifyOrder {
            repository.saveProduct(product, "list2")
            repository.deleteProduct("p1", "list1")
        }
        coVerify(exactly = 0) { trashRepository.add(any(), any(), any()) }
    }

    @Test
    fun `move fails and keeps the product at the origin when the destination save fails`() = runTest {
        coEvery { repository.saveProduct(product, "list2") } returns Result.failure(IllegalStateException("locked"))

        val result = useCase.move(product, "list1", "list2")

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { repository.deleteProduct(any(), any()) }
    }
}
