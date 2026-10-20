package com.example.listadelacompra.domain.nutrition

import com.example.listadelacompra.domain.model.Supermarket

/**
 * The supermarket among [supermarkets] that Open Food Facts says sells the product, from its
 * [stores]; null when none matches or more than one does, so the user isn't pointed to the wrong
 * one. Names match ignoring case, accents and extra words ("Carrefour Express" is "Carrefour").
 */
fun suggestedSupermarket(stores: List<String>, supermarkets: List<Supermarket>): Supermarket? {
    val storeNames = stores.map { it.normalized() }.filter { it.isNotEmpty() }
    val matches = supermarkets.filter { supermarket ->
        val name = supermarket.name.normalized()
        name.isNotEmpty() && storeNames.any { store -> store.containsWord(name) || name.containsWord(store) }
    }
    return matches.singleOrNull()
}

/** True when [words] appear in this text as whole words, so "dia" doesn't match "media". */
private fun String.containsWord(words: String): Boolean =
    " $this ".contains(" $words ")

private fun String.normalized(): String =
    lowercase()
        .map { ACCENTS[it] ?: it }
        .joinToString("")
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()

private val ACCENTS = mapOf(
    'á' to 'a', 'à' to 'a', 'ä' to 'a', 'â' to 'a',
    'é' to 'e', 'è' to 'e', 'ë' to 'e', 'ê' to 'e',
    'í' to 'i', 'ì' to 'i', 'ï' to 'i', 'î' to 'i',
    'ó' to 'o', 'ò' to 'o', 'ö' to 'o', 'ô' to 'o',
    'ú' to 'u', 'ù' to 'u', 'ü' to 'u', 'û' to 'u',
    'ñ' to 'n', 'ç' to 'c'
)
