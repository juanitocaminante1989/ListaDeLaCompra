package com.example.listadelacompra.presentation.itemdetail

import kotlin.test.Test
import kotlin.test.assertEquals

class NutritionFormatTest {

    @Test
    fun `values of a gram or more keep one decimal at most`() {
        assertEquals("3,2", formatNutrient(3.15, ','))
        assertEquals("12", formatNutrient(12.04, ','))
        assertEquals("1.5", formatNutrient(1.5, '.'))
    }

    @Test
    fun `small values keep two decimals at most`() {
        assertEquals("0,1", formatNutrient(0.0975, ','))
        assertEquals("0,05", formatNutrient(0.05, ','))
        assertEquals("0", formatNutrient(0.0, ','))
    }

    @Test
    fun `energy is a whole number`() {
        assertEquals("46", formatNutrient(45.6, ',', wholeNumber = true))
    }
}
