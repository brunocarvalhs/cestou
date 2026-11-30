package br.com.brunocarvalhs.howmuch.feature.products.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GtinValidatorTest {

    @Test
    fun `accepts valid EAN-13, EAN-8 and UPC-A codes`() {
        assertTrue(GtinValidator.isLookupCandidate("7894900011517"))
        assertTrue(GtinValidator.isLookupCandidate("96385074"))
        assertTrue(GtinValidator.isLookupCandidate("036000291452"))
    }

    @Test
    fun `rejects a wrong check digit`() {
        assertFalse(GtinValidator.isLookupCandidate("7894900011518"))
    }

    @Test
    fun `rejects store-internal variable weight codes`() {
        assertFalse(GtinValidator.isLookupCandidate("2000000000008"))
    }

    @Test
    fun `rejects other lengths and non digits`() {
        assertFalse(GtinValidator.isLookupCandidate("123456"))
        assertFalse(GtinValidator.isLookupCandidate("78949000115AB"))
        assertFalse(GtinValidator.isLookupCandidate(""))
    }

    @Test
    fun `check digit needs at least two digits`() {
        assertFalse(GtinValidator.hasValidCheckDigit("7"))
    }
}
