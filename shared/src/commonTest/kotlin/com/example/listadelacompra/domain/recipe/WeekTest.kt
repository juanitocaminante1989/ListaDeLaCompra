package com.example.listadelacompra.domain.recipe

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class WeekTest {

    @Test
    fun `weeks start on Monday`() {
        val monday = LocalDate(2026, 10, 5)

        assertEquals(monday, LocalDate(2026, 10, 11).startOfWeek())
        assertEquals(monday, LocalDate(2026, 10, 8).startOfWeek())
        assertEquals(monday, monday.startOfWeek())
    }

    @Test
    fun `a week has seven days and may span two months`() {
        val days = LocalDate(2026, 9, 28).weekDays()

        assertEquals(7, days.size)
        assertEquals(LocalDate(2026, 10, 4), days.last())
        assertEquals(LocalDate(2026, 10, 4), LocalDate(2026, 9, 28).endOfWeek())
    }
}
