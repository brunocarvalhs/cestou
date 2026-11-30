package br.com.brunocarvalhs.howmuch.feature.products.domain.model

import br.com.brunocarvalhs.howmuch.core.domain.model.Product

/** Result of looking a barcode up in the product catalog (Open Food Facts). */
sealed interface ProductLookupResult {
    data class Found(val product: Product) : ProductLookupResult
    data object NotFound : ProductLookupResult
}
