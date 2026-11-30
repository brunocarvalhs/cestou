package br.com.brunocarvalhs.howmuch.core.domain.usecase

import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.core.domain.model.ProductActivity
import org.junit.Assert.assertEquals
import org.junit.Test

class SortProductsUseCaseTest {

    private val useCase = SortProductsUseCase()

    private fun product(id: String, name: String, addedAt: Long?, purchased: Boolean = false) = Product(
        id = id,
        name = name,
        quantity = 1.0,
        isPurchased = purchased,
        history = addedAt?.let {
            listOf(ProductActivity(userId = "u", action = ProductActivity.Action.ADDED, timestamp = it))
        }.orEmpty()
    )

    private val banana = product("1", "Banana", addedAt = 100, purchased = true)
    private val abacaxi = product("2", "Abacaxi", addedAt = 300)
    private val leite = product("3", "Leite", addedAt = 200)

    @Test
    fun `NAME sorts alphabetically`() {
        val result = useCase(listOf(banana, leite, abacaxi), "NAME")

        assertEquals(listOf("Abacaxi", "Banana", "Leite"), result.map { it.name })
    }

    @Test
    fun `the default mode puts the most recently added first`() {
        val result = useCase(listOf(banana, abacaxi, leite), "CATEGORY")

        assertEquals(listOf("Abacaxi", "Leite", "Banana"), result.map { it.name })
    }

    @Test
    fun `checking an item never changes its position`() {
        val before = useCase(listOf(banana, abacaxi, leite), "CATEGORY").map { it.id }
        val toggled = listOf(banana.copy(isPurchased = false), abacaxi.copy(isPurchased = true), leite)

        assertEquals(before, useCase(toggled, "CATEGORY").map { it.id })
        assertEquals(
            useCase(listOf(banana, abacaxi, leite), "NAME").map { it.id },
            useCase(toggled, "NAME").map { it.id }
        )
    }

    @Test
    fun `items without an added date keep their order at the end`() {
        val legacyA = product("a", "Arroz", addedAt = null)
        val legacyB = product("b", "Feijão", addedAt = null)

        val result = useCase(listOf(legacyA, leite, legacyB), "CATEGORY")

        assertEquals(listOf("3", "a", "b"), result.map { it.id })
    }
}
