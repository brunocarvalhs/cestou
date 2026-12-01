package br.com.brunocarvalhs.howmuch.core.ui.extensions

import java.text.Normalizer

private val DIACRITICS = Regex("\\p{Mn}+")

/**
 * Text filter for in-screen searches (cart list, camera confirmation): true when [query] is blank
 * or this text contains it, ignoring case and accents ("FEIJAO" finds "Feijão").
 */
fun String.matchesSearch(query: String): Boolean =
    query.isBlank() || normalizedForSearch().contains(query.trim().normalizedForSearch())

private fun String.normalizedForSearch(): String =
    Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(DIACRITICS, "")
