package com.example.listadelacompra.domain.label

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LabelParserTest {
    @Test
    fun readsTheHealthMarkAndItsProvince() {
        val mark = LabelParser.parse("Chorizo\nES 10.01234/BU CE\nLote: A123").healthMark

        assertEquals(HealthMark("10", "01234", "BU", "Burgos"), mark)
        assertEquals("10.01234/BU", mark?.text)
        assertTrue(mark!!.isMeat)
    }

    @Test
    fun readsASingleLetterProvince() {
        assertEquals("Madrid", LabelParser.parse("ES 10.00567/M CE").healthMark?.province)
        assertEquals("León", LabelParser.parse("ES 10.00567/LE CE").healthMark?.province)
    }

    @Test
    fun theCeOfTheMarkGluedToTheProvinceIsIgnored() {
        assertEquals("BU", LabelParser.parse("10.01234/BUCE").healthMark?.provinceCode)
        assertEquals("M", LabelParser.parse("10.01234/MCE").healthMark?.provinceCode)
    }

    @Test
    fun anUnknownProvinceCodeIsNotAMark() {
        assertNull(LabelParser.parse("10.01234/XX").healthMark)
    }

    @Test
    fun otherSectorsAreNotMeat() {
        assertEquals(false, LabelParser.parse("ES 15.00001/VA CE").healthMark?.isMeat)
    }

    @Test
    fun readsLotAndExpiry() {
        val info = LabelParser.parse("Lote: L2403B\nCaducidad: 12/05/2026")

        assertEquals("L2403B", info.lot)
        assertEquals("12/05/2026", info.expiry)
    }

    @Test
    fun readsTheWordsOfAnExpiryStartingWithConsume() {
        assertEquals("01.06.26", LabelParser.parse("Consumir preferentemente antes del 01.06.26").expiry)
    }

    @Test
    fun aWordStartingWithLotIsNotALot() {
        assertNull(LabelParser.parse("Lotería nacional").lot)
    }

    @Test
    fun readsWhereTheAnimalWasBornRaisedAndSlaughtered() {
        val info = LabelParser.parse("Nacido en: España\nCriado en: Francia\nSacrificado en: Portugal")

        assertEquals("España", info.bornIn)
        assertEquals("Francia", info.raisedIn)
        assertEquals("Portugal", info.slaughteredIn)
    }

    @Test
    fun readsTheOriginOnOneLine() {
        val info = LabelParser.parse("Origen: España, lote 123456")

        assertEquals("España", info.origin)
        assertEquals("123456", info.lot)
    }

    @Test
    fun textWithoutDataIsEmpty() {
        assertTrue(LabelParser.parse("Jamón cocido extra 200 g").isEmpty)
        assertTrue(LabelParser.parse("").isEmpty)
    }
}
