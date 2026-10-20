package com.example.listadelacompra.domain.nutrition

import com.example.listadelacompra.domain.model.Supermarket
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StoreMatchingTest {

    private val mercadona = Supermarket(1, "Mercadona")
    private val carrefour = Supermarket(2, "Carrefour")
    private val dia = Supermarket(3, "Día")

    @Test
    fun `a shop matches ignoring case, accents and extra words`() {
        assertEquals(carrefour, suggestedSupermarket(listOf("CARREFOUR Express"), listOf(mercadona, carrefour)))
        assertEquals(dia, suggestedSupermarket(listOf("dia"), listOf(mercadona, dia)))
    }

    @Test
    fun `part of a word doesn't match`() {
        assertNull(suggestedSupermarket(listOf("Media Markt"), listOf(dia)))
    }

    @Test
    fun `no suggestion when several supermarkets match or none does`() {
        assertNull(suggestedSupermarket(listOf("Mercadona", "Carrefour"), listOf(mercadona, carrefour)))
        assertNull(suggestedSupermarket(listOf("Alcampo"), listOf(mercadona, carrefour)))
        assertNull(suggestedSupermarket(emptyList(), listOf(mercadona)))
    }
}
