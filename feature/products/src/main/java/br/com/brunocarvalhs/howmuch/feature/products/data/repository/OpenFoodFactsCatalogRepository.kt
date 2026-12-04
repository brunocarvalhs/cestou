package br.com.brunocarvalhs.howmuch.feature.products.data.repository

import br.com.brunocarvalhs.howmuch.core.domain.services.NetworkService
import br.com.brunocarvalhs.howmuch.feature.products.data.services.OpenFoodFactsParser
import br.com.brunocarvalhs.howmuch.feature.products.domain.model.ProductLookupResult
import br.com.brunocarvalhs.howmuch.feature.products.domain.repository.ProductCatalogRepository
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds

private const val CACHE_SIZE = 50
private const val LOAD_FACTOR = 0.75f
private val LOOKUP_TIMEOUT = 5.seconds

/** Open Food Facts asks clients to identify themselves; no user data goes here. */
private const val USER_AGENT = "Cestou-Android"

/**
 * Open Food Facts v2 by GTIN. [cloudNetwork] returns null both for 404 (unknown product) and for
 * transport errors, so both surface as [ProductLookupResult.NotFound] — the caller falls back to
 * the AI either way. Only real answers are cached, never a timeout or a transport error.
 */
@Singleton
class OpenFoodFactsCatalogRepository @Inject constructor(
    @Named("CloudNetwork")
    private val cloudNetwork: NetworkService
) : ProductCatalogRepository {

    /**
     * GTIN → result, in memory only: catalog data changes and the volume is tiny, so a re-scan of
     * the same pack (very common while aiming) never repeats the network call.
     */
    private val cache = object : LinkedHashMap<String, ProductLookupResult>(CACHE_SIZE, LOAD_FACTOR, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ProductLookupResult>?): Boolean =
            size > CACHE_SIZE
    }

    override suspend fun lookupByBarcode(gtin: String): Result<ProductLookupResult> = runCatching {
        synchronized(cache) { cache[gtin] } ?: fetch(gtin)
    }

    private suspend fun fetch(gtin: String): ProductLookupResult {
        val response = withTimeoutOrNull(LOOKUP_TIMEOUT) {
            cloudNetwork.make(
                request = NetworkService.NetworkRequest(
                    endpoint = "${OpenFoodFactsParser.ENDPOINT}/$gtin.json",
                    query = mapOf("fields" to OpenFoodFactsParser.FIELDS),
                    headers = mapOf("User-Agent" to USER_AGENT),
                    method = NetworkService.Method.GET
                ),
                response = JsonObject::class
            )
        }
        val result = OpenFoodFactsParser.parse(gtin, response)
        if (response != null) synchronized(cache) { cache[gtin] = result }
        return result
    }
}
