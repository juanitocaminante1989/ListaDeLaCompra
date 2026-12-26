package com.example.listadelacompra.presentation.recipeassistant

import com.example.listadelacompra.domain.model.DraftIngredient
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.RecipeDraft
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RecipeDraftArgTest {

    @Test
    fun `a draft survives the trip to the editor's route`() {
        val draft = RecipeDraft(
            name = "Tortilla \"de la abuela\" & más",
            servings = 4,
            prepMinutes = null,
            ingredients = listOf(DraftIngredient("Huevo", 6, ItemUnit.UNITS, itemId = 3), DraftIngredient("Sal", null, null, suggestedItemIds = listOf(8, 9))),
            steps = listOf("Batir", "Cuajar")
        )

        assertEquals(draft, decodeRecipeDraft(encodeRecipeDraft(draft)))
    }

    @Test
    fun `no draft or an unreadable one is none`() {
        assertNull(decodeRecipeDraft(null))
        assertNull(decodeRecipeDraft(""))
        assertNull(decodeRecipeDraft("not json"))
    }
}
