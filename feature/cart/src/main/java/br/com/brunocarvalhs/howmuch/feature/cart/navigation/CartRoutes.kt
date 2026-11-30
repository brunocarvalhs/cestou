package br.com.brunocarvalhs.howmuch.feature.cart.navigation

import androidx.navigation3.runtime.NavKey
import br.com.brunocarvalhs.howmuch.core.domain.model.Product
import br.com.brunocarvalhs.howmuch.core.navigation.navTypeSerializer
import kotlinx.serialization.Serializable
import kotlin.reflect.typeOf

@Serializable
internal data object CartDestination : NavKey

@Serializable
internal data object FinishPurchaseRoute : NavKey

@Serializable
internal data class ConfirmItemRoute(val product: Product, val shoppingId: String) : NavKey {
    companion object {
        val typeMap = mapOf(typeOf<Product>() to navTypeSerializer<Product>())
    }
}

@Serializable
internal data class EditItemRoute(val product: Product, val shoppingId: String) : NavKey {
    companion object {
        val typeMap = mapOf(typeOf<Product>() to navTypeSerializer<Product>())
    }
}

@Serializable
internal data class ProductHistoryRoute(val product: Product) : NavKey {
    companion object {
        val typeMap = mapOf(typeOf<Product>() to navTypeSerializer<Product>())
    }
}

@Serializable
internal data object ShareOptionsRoute : NavKey

/** Read-only log of the items removed from [shoppingId] (sdd-062). */
@Serializable
internal data class TrashRoute(val shoppingId: String) : NavKey
