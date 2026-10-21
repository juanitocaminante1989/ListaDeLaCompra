package com.example.listadelacompra.data.repository

import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.SharedItem
import com.example.listadelacompra.domain.model.SharedList
import com.example.listadelacompra.domain.model.SharedRecipe
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SharedContentRepositoryImplTest {

    private val repository = SharedContentRepositoryImpl()

    @Test
    fun `a shared list is read back as it was written`() {
        val list = SharedList("Cena", listOf(SharedItem("Leche", 2, ItemUnit.UNITS, "Lácteos"), SharedItem("Harina", 500, ItemUnit.GRAMS)))

        assertEquals(list, repository.decode(repository.encode(list)))
    }

    @Test
    fun `a shared recipe is read back as it was written`() {
        val recipe = SharedRecipe("Gazpacho", "Triturar todo", 15, listOf(SharedItem("Tomate", 1, ItemUnit.KILOGRAMS, "Verdura")))

        assertEquals(recipe, repository.decode(repository.encode(recipe)))
    }

    @Test
    fun `other files are not read as shared content`() {
        assertNull(repository.decode("not json"))
        assertNull(repository.decode("""{"version":1,"exportedAt":0,"lists":[]}"""))
        assertNull(repository.decode("""{"app":"otra","list":{"name":"Cena"}}"""))
        assertNull(repository.decode("""{"app":"listadelacompra"}"""))
    }

    @Test
    fun `an unknown unit is read as units`() {
        val text = """{"app":"listadelacompra","version":2,"list":{"name":"Cena","items":[{"name":"Agua","quantity":1,"unit":"LITERS"}]}}"""

        assertEquals(SharedList("Cena", listOf(SharedItem("Agua", 1, ItemUnit.UNITS))), repository.decode(text))
    }
}
