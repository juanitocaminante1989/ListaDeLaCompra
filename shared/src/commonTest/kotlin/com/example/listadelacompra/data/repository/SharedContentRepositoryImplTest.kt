package com.example.listadelacompra.data.repository

import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.SharedItem
import com.example.listadelacompra.domain.model.SharedList
import com.example.listadelacompra.domain.model.SharedRecipe
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SharedContentRepositoryImplTest {

    private val repository = SharedContentRepositoryImpl()

    @Test
    fun `a shared list is read back as it was written`() {
        val list = SharedList("Cena", listOf(SharedItem("Leche", 2, ItemUnit.UNITS, "Lácteos"), SharedItem("Harina", 500, ItemUnit.GRAMS)))

        assertEquals(list, repository.decodeLink(repository.encodeLink(list)))
    }

    @Test
    fun `a shared recipe is read back as it was written`() {
        val recipe = SharedRecipe("Gazpacho", "Triturar todo.\nServir frío & con pan?", 15, listOf(SharedItem("Tomate", 1, ItemUnit.KILOGRAMS, "Verdura")), servings = 4)

        assertEquals(recipe, repository.decodeLink(repository.encodeLink(recipe)))
    }

    @Test
    fun `the link opens the app and only uses characters allowed in a URL`() {
        val link = repository.encodeLink(SharedList("Cena ñ/?&#", listOf(SharedItem("Leche", 2, ItemUnit.UNITS))))

        assertTrue(link.startsWith("listadelacompra://compartir?d="))
        assertTrue(link.substringAfter("?d=").all { it.isLetterOrDigit() && it.code < 128 || it in "-_" })
    }

    @Test
    fun `parameters added after the content are ignored`() {
        val list = SharedList("Cena", emptyList())

        assertEquals(list, repository.decodeLink(repository.encodeLink(list) + "&utm_source=chat"))
    }

    @Test
    fun `other links are not read as shared content`() {
        assertNull(repository.decodeLink("https://example.com/?d=e30"))
        assertNull(repository.decodeLink("listadelacompra://compartir?d="))
        assertNull(repository.decodeLink("listadelacompra://compartir?d=not*base64"))
        assertNull(repository.decodeLink(link("""{"version":1,"exportedAt":0,"lists":[]}""")))
        assertNull(repository.decodeLink(link("""{"app":"otra","list":{"name":"Cena"}}""")))
        assertNull(repository.decodeLink(link("""{"app":"listadelacompra"}""")))
    }

    @Test
    fun `an unknown unit is read as units`() {
        val text = """{"app":"listadelacompra","version":2,"list":{"name":"Cena","items":[{"name":"Agua","quantity":1,"unit":"LITERS"}]}}"""

        assertEquals(SharedList("Cena", listOf(SharedItem("Agua", 1, ItemUnit.UNITS))), repository.decodeLink(link(text)))
    }

    private fun link(json: String) = "listadelacompra://compartir?d=" + Base64.UrlSafe.encode(json.encodeToByteArray())
}
