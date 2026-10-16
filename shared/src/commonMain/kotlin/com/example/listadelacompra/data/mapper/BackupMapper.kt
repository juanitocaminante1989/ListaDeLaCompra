package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.backup.BackupCategory
import com.example.listadelacompra.data.backup.BackupItem
import com.example.listadelacompra.data.backup.BackupList
import com.example.listadelacompra.data.backup.BackupListItem
import com.example.listadelacompra.data.backup.BackupMealPlanEntry
import com.example.listadelacompra.data.backup.BackupPurchase
import com.example.listadelacompra.data.backup.BackupRecipe
import com.example.listadelacompra.data.backup.BackupRecipeIngredient
import com.example.listadelacompra.data.backup.BackupRecipeList
import com.example.listadelacompra.data.backup.BackupRecurringMeal
import com.example.listadelacompra.data.backup.BackupRecurringMealSkip
import com.example.listadelacompra.data.backup.BackupSupermarket
import com.example.listadelacompra.data.backup.BackupSupermarketItem
import com.example.listadelacompra.data.local.entity.CategoryEntity
import com.example.listadelacompra.data.local.entity.ItemEntity
import com.example.listadelacompra.data.local.entity.ListItemEntity
import com.example.listadelacompra.data.local.entity.MealPlanEntryEntity
import com.example.listadelacompra.data.local.entity.PurchaseEntity
import com.example.listadelacompra.data.local.entity.RecipeEntity
import com.example.listadelacompra.data.local.entity.RecipeIngredientEntity
import com.example.listadelacompra.data.local.entity.RecipeListEntity
import com.example.listadelacompra.data.local.entity.RecurringMealEntity
import com.example.listadelacompra.data.local.entity.RecurringMealSkipEntity
import com.example.listadelacompra.data.local.entity.ShoppingListEntity
import com.example.listadelacompra.data.local.entity.SupermarketEntity
import com.example.listadelacompra.data.local.entity.SupermarketItemEntity
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.MealType

fun ShoppingListEntity.toBackup() = BackupList(id, name, createdAt)
fun BackupList.toEntity() = ShoppingListEntity(id, name, createdAt)

fun CategoryEntity.toBackup() = BackupCategory(id, name)
fun BackupCategory.toEntity() = CategoryEntity(id, name)

fun ItemEntity.toBackup() = BackupItem(id, name, unit.name, categoryId, createdAt)
/**
 * Items from files without creation date get [fallbackCreatedAt].
 * Throws [IllegalArgumentException] if [BackupItem.unit] isn't a known unit.
 */
fun BackupItem.toEntity(fallbackCreatedAt: Long) =
    ItemEntity(id, name, ItemUnit.valueOf(unit), categoryId, createdAt ?: fallbackCreatedAt)

fun ListItemEntity.toBackup() = BackupListItem(listId, itemId, quantity, isChecked)
fun BackupListItem.toEntity() = ListItemEntity(listId, itemId, quantity, isChecked)

fun SupermarketEntity.toBackup() = BackupSupermarket(id, name)
fun BackupSupermarket.toEntity() = SupermarketEntity(id, name)

fun SupermarketItemEntity.toBackup() = BackupSupermarketItem(supermarketId, itemId)
fun BackupSupermarketItem.toEntity() = SupermarketItemEntity(supermarketId, itemId)

fun PurchaseEntity.toBackup() = BackupPurchase(id, itemId, listId, purchasedAt)
fun BackupPurchase.toEntity() = PurchaseEntity(id, itemId, listId, purchasedAt)

fun RecipeEntity.toBackup() = BackupRecipe(id, name, instructions, prepMinutes, createdAt)
fun BackupRecipe.toEntity() = RecipeEntity(id, name, instructions, prepMinutes, createdAt)

fun RecipeIngredientEntity.toBackup() = BackupRecipeIngredient(recipeId, itemId, quantity)
fun BackupRecipeIngredient.toEntity() = RecipeIngredientEntity(recipeId, itemId, quantity)

fun RecipeListEntity.toBackup() = BackupRecipeList(recipeId, listId)
fun BackupRecipeList.toEntity() = RecipeListEntity(recipeId, listId)

fun MealPlanEntryEntity.toBackup() = BackupMealPlanEntry(id, date, meal.name, recipeId)
/** Throws [IllegalArgumentException] if [BackupMealPlanEntry.meal] isn't a known meal. */
fun BackupMealPlanEntry.toEntity() = MealPlanEntryEntity(id, date, MealType.valueOf(meal), recipeId)

fun RecurringMealEntity.toBackup() = BackupRecurringMeal(id, dayOfWeek, meal.name, recipeId, startDate, endDate)
/** Throws [IllegalArgumentException] if the meal or the day of the week isn't valid. */
fun BackupRecurringMeal.toEntity(): RecurringMealEntity {
    require(dayOfWeek in 1..7) { "Invalid day of the week $dayOfWeek" }
    return RecurringMealEntity(id, dayOfWeek, MealType.valueOf(meal), recipeId, startDate, endDate)
}

fun RecurringMealSkipEntity.toBackup() = BackupRecurringMealSkip(recurringId, date)
fun BackupRecurringMealSkip.toEntity() = RecurringMealSkipEntity(recurringId, date)
