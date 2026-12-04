package br.com.brunocarvalhs.howmuch.feature.products.domain.model

/**
 * Validates retail barcodes (EAN-8, UPC-A/GTIN-12, EAN-13) before any catalog lookup, so a
 * misread frame never costs a network call. UPC-E is not read by the scanner: its check digit
 * only validates after expansion, and it is rare on Brazilian shelves.
 */
internal object GtinValidator {

    private val ACCEPTED_LENGTHS = setOf(GTIN_8, GTIN_12, GTIN_13)

    /**
     * True when [code] is a well-formed GTIN worth looking up. Codes starting with `2` are
     * store-internal (variable weight, price embedded) and never exist in a public catalog.
     */
    fun isLookupCandidate(code: String): Boolean =
        code.length in ACCEPTED_LENGTHS &&
            code.all { it.isDigit() } &&
            !(code.length == GTIN_13 && code.first() == VARIABLE_WEIGHT_PREFIX) &&
            hasValidCheckDigit(code)

    /** GS1 mod-10: weights 3,1,3,1… from the rightmost data digit. */
    fun hasValidCheckDigit(code: String): Boolean {
        if (code.length < 2 || !code.all { it.isDigit() }) return false
        val digits = code.map { it - '0' }
        val data = digits.dropLast(1).reversed()
        val sum = data.foldIndexed(0) { index, acc, digit ->
            acc + digit * if (index % 2 == 0) WEIGHT_ODD else WEIGHT_EVEN
        }
        val check = (MODULUS - sum % MODULUS) % MODULUS
        return check == digits.last()
    }

    private const val GTIN_8 = 8
    private const val GTIN_12 = 12
    private const val GTIN_13 = 13
    private const val VARIABLE_WEIGHT_PREFIX = '2'
    private const val WEIGHT_ODD = 3
    private const val WEIGHT_EVEN = 1
    private const val MODULUS = 10
}
