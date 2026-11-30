package br.com.brunocarvalhs.howmuch.feature.products.domain.repository

import br.com.brunocarvalhs.howmuch.feature.products.domain.model.ProductLookupResult

/** Public product catalog looked up by barcode (Open Food Facts, sdd-062). */
interface ProductCatalogRepository {
    suspend fun lookupByBarcode(gtin: String): Result<ProductLookupResult>
}
