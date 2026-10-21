package com.example.listadelacompra.presentation.common

import kotlin.test.Test
import kotlin.test.assertEquals

class QuantityFormatTest {

    @Test
    fun `whole quantities have no decimals`() {
        assertEquals("3", formatQuantity(3.0, ','))
        assertEquals("150", formatQuantity(150.0, ','))
    }

    @Test
    fun `other quantities keep one decimal with the given mark`() {
        assertEquals("2,3", formatQuantity(2.25, ','))
        assertEquals("1.5", formatQuantity(1.5, '.'))
        assertEquals("0,3", formatQuantity(0.25, ','))
    }

    @Test
    fun `a very small quantity doesn't show as nothing`() {
        assertEquals("0,1", formatQuantity(0.01, ','))
    }
}
