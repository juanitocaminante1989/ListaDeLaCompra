package com.example.listadelacompra.presentation.itemdetail

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

class PurchaseDateFormatTest {

    @Test
    fun `formats day, month, year and time with zero padding`() {
        // 2026-03-05T08:07:00Z
        assertEquals("05/03/2026 · 08:07", formatPurchaseDate(1_772_698_020_000L, TimeZone.UTC))
    }

    @Test
    fun `uses the given time zone`() {
        assertEquals("05/03/2026 · 09:07", formatPurchaseDate(1_772_698_020_000L, TimeZone.of("Europe/Madrid")))
    }
}
