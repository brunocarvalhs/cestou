package br.com.brunocarvalhs.howmuch.feature.shopping.domain.usecase

import br.com.brunocarvalhs.howmuch.core.domain.model.AuthenticatedUser
import br.com.brunocarvalhs.howmuch.core.domain.model.Shopping
import br.com.brunocarvalhs.howmuch.core.domain.repository.ShoppingRepository
import br.com.brunocarvalhs.howmuch.core.domain.services.AuthService
import br.com.brunocarvalhs.howmuch.feature.shopping.domain.text.ShoppingTexts
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShoppingCreateUseCaseTest {

    private val texts = mockk<ShoppingTexts> {
        every { newListTitle() } returns "New List"
        every { newListDescription() } returns "Default shopping list"
    }
    private val repository = mockk<ShoppingRepository>(relaxed = true)
    private val authService = mockk<AuthService>()
    private val useCase = ShoppingCreateUseCase(texts, repository, authService)

    @Test
    fun `invoke should create shopping list with current user as owner`() = runTest {
        // Given
        val userId = "user-123"
        val user = AuthenticatedUser(id = userId, email = "test@test.com")
        coEvery { authService.getOrCreateUserId() } returns user

        // When
        val title = "Weekly Groceries"
        val description = "Buy milk and eggs"
        val result = useCase(title, description)

        // Then
        assertTrue(result.isSuccess)
        val shopping = result.getOrNull()
        assertEquals(title, shopping?.title)
        assertEquals(description, shopping?.description)
        assertEquals(listOf(userId), shopping?.users)
        assertEquals("OWNER", shopping?.roles?.get(userId))
        assertEquals(Shopping.DEFAULT_EMOJI, shopping?.emoji)

        coVerify { repository.create(any()) }
    }

    @Test
    fun `invoke should create shopping list with the given emoji`() = runTest {
        val userId = "user-123"
        coEvery { authService.getOrCreateUserId() } returns AuthenticatedUser(id = userId, email = "test@test.com")

        val result = useCase(title = "Weekly Groceries", emoji = "🍕")

        assertEquals("🍕", result.getOrNull()?.emoji)
    }

    @Test
    fun `invoke saves the budget goal given at creation`() = runTest {
        coEvery { authService.getOrCreateUserId() } returns AuthenticatedUser(id = "user-123", email = "test@test.com")

        val result = useCase(title = "Mercado", budget = 450.0)

        assertEquals(450.0, result.getOrNull()?.budget)
        coVerify { repository.create(match { it.budget == 450.0 }) }
    }

    @Test
    fun `invoke treats a zero budget as no goal`() = runTest {
        coEvery { authService.getOrCreateUserId() } returns AuthenticatedUser(id = "user-123", email = "test@test.com")

        val result = useCase(title = "Mercado", budget = 0.0)

        assertEquals(null, result.getOrNull()?.budget)
    }

    @Test
    fun `execute creates a shopping list from AI agent arguments`() = runTest {
        val userId = "user-123"
        coEvery { authService.getOrCreateUserId() } returns AuthenticatedUser(id = userId, email = "test@test.com")

        val result = useCase.execute(
            arguments = mapOf("title" to "Churrasco", "description" to "Amigos no sabado"),
            session = mockk(relaxed = true),
            metadata = emptyMap()
        )

        assertTrue(result.isSuccess)
        assertEquals("Churrasco", result.getOrNull()?.title)
        assertEquals("Amigos no sabado", result.getOrNull()?.description)
        coVerify { repository.create(any()) }
    }

    @Test
    fun `invoke uses the default title and description when none are given`() = runTest {
        coEvery { authService.getOrCreateUserId() } returns AuthenticatedUser(id = "user-123", email = "test@test.com")

        val shopping = useCase().getOrNull()

        assertEquals("New List", shopping?.title)
        assertEquals("Default shopping list", shopping?.description)
    }
}
