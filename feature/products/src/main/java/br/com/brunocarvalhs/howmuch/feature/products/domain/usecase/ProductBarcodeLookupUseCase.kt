package br.com.brunocarvalhs.howmuch.feature.products.domain.usecase

import br.com.brunocarvalhs.howmuch.feature.products.domain.model.GtinValidator
import br.com.brunocarvalhs.howmuch.feature.products.domain.model.ProductLookupResult
import br.com.brunocarvalhs.howmuch.feature.products.domain.repository.ProductCatalogRepository
import javax.inject.Inject

/** Looks a scanned barcode up; malformed or store-internal codes never reach the network. */
internal class ProductBarcodeLookupUseCase @Inject constructor(
    private val repository: ProductCatalogRepository
) {
    suspend operator fun invoke(code: String): Result<ProductLookupResult> {
        val gtin = code.trim()
        if (!GtinValidator.isLookupCandidate(gtin)) return Result.success(ProductLookupResult.NotFound)
        return repository.lookupByBarcode(gtin)
    }
}
