package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.backup.BackupData
import com.example.listadelacompra.data.backup.BackupItem
import com.example.listadelacompra.data.backup.BackupMealPlanEntry
import com.example.listadelacompra.data.backup.BackupRecurringMeal
import com.example.listadelacompra.data.local.entity.ItemEntity
import com.example.listadelacompra.data.local.entity.ListItemEntity
import com.example.listadelacompra.data.local.entity.MealPlanEntryEntity
import com.example.listadelacompra.data.local.entity.PurchaseEntity
import com.example.listadelacompra.data.local.entity.RecipeEntity
import com.example.listadelacompra.data.local.entity.RecipeIngredientEntity
import com.example.listadelacompra.data.local.entity.RecurringMealEntity
import com.example.listadelacompra.data.local.entity.RecurringMealSkipEntity
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.MealType
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BackupMapperTest {

    @Test
    fun `entities survive a round trip through the backup`() {
        val item = ItemEntity(id = 4, name = "Leche", unit = ItemUnit.KILOGRAMS, categoryId = 2, createdAt = 3_000L)
        val listItem = ListItemEntity(listId = 1, itemId = 4, quantity = 3, isChecked = true)
        val purchase = PurchaseEntity(id = 7, itemId = 4, listId = null, purchasedAt = 1_000L)

        assertEquals(item, item.toBackup().toEntity(fallbackCreatedAt = 9_000L))
        assertEquals(listItem, listItem.toBackup().toEntity())
        assertEquals(purchase, purchase.toBackup().toEntity())
    }

    @Test
    fun `recipes and the diet survive a round trip through the backup`() {
        val recipe = RecipeEntity(id = 2, name = "Lentejas", instructions = "Cocer", prepMinutes = 45, createdAt = 1_000L)
        val ingredient = RecipeIngredientEntity(recipeId = 2, itemId = 4, quantity = 400)
        val entry = MealPlanEntryEntity(id = 3, date = 20_000L, meal = MealType.DINNER, recipeId = 2)

        assertEquals(recipe, recipe.toBackup().toEntity())
        assertEquals(ingredient, ingredient.toBackup().toEntity())
        assertEquals(entry, entry.toBackup().toEntity())
    }

    @Test
    fun `recurring meals survive a round trip through the backup`() {
        val recurring = RecurringMealEntity(id = 5, dayOfWeek = 7, meal = MealType.LUNCH, recipeId = 2, startDate = 20_000L, endDate = 20_070L)
        val skip = RecurringMealSkipEntity(recurringId = 5, date = 20_007L)

        assertEquals(recurring, recurring.toBackup().toEntity())
        assertEquals(skip, skip.toBackup().toEntity())
    }

    @Test
    fun `an invalid day of the week is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            BackupRecurringMeal(id = 1, dayOfWeek = 8, meal = "LUNCH", recipeId = 1, startDate = 0).toEntity()
        }
    }

    @Test
    fun `an unknown meal is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            BackupMealPlanEntry(id = 1, date = 0, meal = "BRUNCH", recipeId = 1).toEntity()
        }
    }

    @Test
    fun `an unknown unit is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            BackupItem(id = 1, name = "Pan", unit = "BARRELS").toEntity(fallbackCreatedAt = 0L)
        }
    }

    @Test
    fun `an item without creation date gets the fallback one`() {
        val entity = BackupItem(id = 1, name = "Pan", unit = "UNITS").toEntity(fallbackCreatedAt = 5_000L)

        assertEquals(5_000L, entity.createdAt)
    }

    @Test
    fun `missing tables are read as empty`() {
        val data = Json.decodeFromString(BackupData.serializer(), """{"version":1,"exportedAt":5}""")

        assertEquals(BackupData(exportedAt = 5), data)
    }
}
