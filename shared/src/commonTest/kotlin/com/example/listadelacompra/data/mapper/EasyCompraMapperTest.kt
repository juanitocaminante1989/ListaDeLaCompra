package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.remote.EcProduct
import com.example.listadelacompra.domain.model.ItemPrice
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EasyCompraMapperTest {

    private val day = LocalDate(2026, 12, 8)

    @Test
    fun `the size comes from the price per kilo, litre or 100 g`() {
        fun grams(price: Double, per: Double?, format: String?) =
            EcProduct("x_1", name = "P", unitPrice = price, referencePrice = per, referenceFormat = format)
                .toStoreProduct("x", day)?.price?.grams

        assertEquals(750.0, grams(1.05, 1.4, "kg"))
        assertEquals(750.0, grams(1.0, 1.3333, "KILO"))
        assertEquals(1000.0, grams(0.89, 0.89, "L"))
        assertEquals(1500.0, grams(1.5, 1.0, "LITRO"))
        assertEquals(400.0, grams(2.0, 0.5, "100 g"))
        assertEquals(200.0, grams(1.0, 0.5, "100 ML."))
        assertNull(grams(3.09, 3.09, "ud"))
        assertNull(grams(2.5, 2.5, "DOCENA"))
        assertNull(grams(2.09, null, "kg"))
    }

    @Test
    fun `a product keeps its price as of the copy, barcode and nutrition values`() {
        val product = EcProduct(
            id = "mercadona_20221", name = "Yogur natural&nbsp;edulcorado  Hacendado", brand = "Hacendado",
            ean = "8480000202215", unitPrice = 1.05, referencePrice = 1.4, referenceFormat = "kg",
            energyKcal = 39.0, fat = 0.0, proteins = 4.8, salt = 0.15
        ).toStoreProduct("mercadona", day)!!

        assertEquals("Yogur natural edulcorado Hacendado", product.name)
        assertEquals("8480000202215", product.barcode)
        assertEquals(ItemPrice(1.05, 750.0, day), product.price)
        assertEquals(39.0, product.nutrition.energyKcal)
        assertEquals(0.0, product.nutrition.fat)
        assertNull(product.nutrition.fiber)
    }

    @Test
    fun `without a name there is no product, and without a positive price it has none`() {
        assertNull(EcProduct("dia_1", name = " ").toStoreProduct("dia", day))
        assertNull(EcProduct("dia_1", name = "Pan", unitPrice = 0.0).toStoreProduct("dia", day)!!.price)
        assertNull(EcProduct("dia_1", name = "Pan", ean = "").toStoreProduct("dia", day)!!.barcode)
    }
}
