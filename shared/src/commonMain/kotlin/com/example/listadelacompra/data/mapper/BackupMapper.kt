package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.backup.BackupCategory
import com.example.listadelacompra.data.backup.BackupItem
import com.example.listadelacompra.data.backup.BackupList
import com.example.listadelacompra.data.backup.BackupListItem
import com.example.listadelacompra.data.backup.BackupMealPlanEntry
import com.example.listadelacompra.data.backup.BackupNutrition
import com.example.listadelacompra.data.backup.BackupPrice
import com.example.listadelacompra.data.backup.BackupPurchase
import com.example.listadelacompra.data.backup.BackupRecipe
import com.example.listadelacompra.data.backup.BackupRecipeIngredient
import com.example.listadelacompra.data.backup.BackupRecipeList
import com.example.listadelacompra.data.backup.BackupRecurringMeal
import com.example.listadelacompra.data.backup.BackupRecurringMealSkip
import com.example.listadelacompra.data.backup.BackupSupermarket
import com.example.listadelacompra.data.backup.BackupStoreLink
import com.example.listadelacompra.data.backup.BackupSupermarketItem
import com.example.listadelacompra.data.local.entity.CategoryEntity
import com.example.listadelacompra.data.local.entity.ItemEntity
import com.example.listadelacompra.data.local.entity.ListItemEntity
import com.example.listadelacompra.data.local.entity.MealPlanEntryEntity
import com.example.listadelacompra.data.local.entity.NutritionColumns
import com.example.listadelacompra.data.local.entity.PriceColumns
import com.example.listadelacompra.data.local.entity.PurchaseEntity
import com.example.listadelacompra.data.local.entity.RecipeEntity
import com.example.listadelacompra.data.local.entity.RecipeIngredientEntity
import com.example.listadelacompra.data.local.entity.RecipeListEntity
import com.example.listadelacompra.data.local.entity.RecurringMealEntity
import com.example.listadelacompra.data.local.entity.RecurringMealSkipEntity
import com.example.listadelacompra.data.local.entity.ShoppingListEntity
import com.example.listadelacompra.data.local.entity.SupermarketEntity
import com.example.listadelacompra.data.local.entity.StoreLinkColumns
import com.example.listadelacompra.data.local.entity.SupermarketItemEntity
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.MealType

/** The [ShoppingListEntity] row as it is written in an export file. */
fun ShoppingListEntity.toBackup() = BackupList(id, name, createdAt)
/** The [ShoppingListEntity] row to insert for this entry of an export file. */
fun BackupList.toEntity() = ShoppingListEntity(id, name, createdAt)

/** The [CategoryEntity] row as it is written in an export file. */
fun CategoryEntity.toBackup() = BackupCategory(id, name)
/** The [CategoryEntity] row to insert for this entry of an export file. */
fun BackupCategory.toEntity() = CategoryEntity(id, name)

/** The [ItemEntity] row as it is written in an export file. */
fun ItemEntity.toBackup() = BackupItem(id, name, unit.name, categoryId, createdAt, nutrition?.toBackup())
/**
 * Items from files without creation date get [fallbackCreatedAt].
 * Throws [IllegalArgumentException] if [BackupItem.unit] isn't a known unit.
 */
fun BackupItem.toEntity(fallbackCreatedAt: Long) =
    ItemEntity(id, name, ItemUnit.valueOf(unit), categoryId, createdAt ?: fallbackCreatedAt, nutrition?.toColumns())

/** The item's Open Food Facts columns as written in an export file; null when it isn't linked. */
fun NutritionColumns.toBackup(): BackupNutrition? = offCode?.let {
    BackupNutrition(it, offName, offBrand, energyKcal, fat, saturatedFat, carbohydrates, sugars, fiber, proteins, salt)
}
/** The Open Food Facts columns to store for this entry of an export file. */
fun BackupNutrition.toColumns() =
    NutritionColumns(code, name, brand, energyKcal, fat, saturatedFat, carbohydrates, sugars, fiber, proteins, salt)

/** The [ListItemEntity] row as it is written in an export file. */
fun ListItemEntity.toBackup() = BackupListItem(listId, itemId, quantity, isChecked)
/** The [ListItemEntity] row to insert for this entry of an export file. */
fun BackupListItem.toEntity() = ListItemEntity(listId, itemId, quantity, isChecked)

/** The [SupermarketEntity] row as it is written in an export file. */
fun SupermarketEntity.toBackup() = BackupSupermarket(id, name)
/** The [SupermarketEntity] row to insert for this entry of an export file. */
fun BackupSupermarket.toEntity() = SupermarketEntity(id, name)

/** The [SupermarketItemEntity] row as it is written in an export file. */
fun SupermarketItemEntity.toBackup() = BackupSupermarketItem(
    supermarketId, itemId, nutrition?.toBackup(), price?.toBackup(), store?.toBackup(), priceFromStore, nutritionFromStore
)
/** The [SupermarketItemEntity] row to insert for this entry of an export file. */
fun BackupSupermarketItem.toEntity() = SupermarketItemEntity(
    supermarketId, itemId, nutrition?.toColumns(), price?.toColumns(), store?.toColumns(),
    priceFromStore = priceFromStore && store != null,
    nutritionFromStore = nutritionFromStore && store != null
)

/** The EasyCompra link these columns keep, as written in an export file; null when not linked. */
fun StoreLinkColumns.toBackup(): BackupStoreLink? {
    val chain = storeChain ?: return null
    val productId = storeProductId ?: return null
    return BackupStoreLink(chain, productId, storeProductName)
}

/** The columns that keep this EasyCompra link. */
fun BackupStoreLink.toColumns() = StoreLinkColumns(chain, productId, productName)

/** The price columns as written in an export file; null when there is no price. */
fun PriceColumns.toBackup(): BackupPrice? {
    val amount = price ?: return null
    val date = priceDate ?: return null
    return BackupPrice(amount, priceGrams, date)
}
/** The price columns to store for this entry of an export file. */
fun BackupPrice.toColumns() = PriceColumns(amount, grams, date)

/** The [PurchaseEntity] row as it is written in an export file. */
fun PurchaseEntity.toBackup() = BackupPurchase(id, itemId, listId, purchasedAt)
/** The [PurchaseEntity] row to insert for this entry of an export file. */
fun BackupPurchase.toEntity() = PurchaseEntity(id, itemId, listId, purchasedAt)

/** The [RecipeEntity] row as it is written in an export file. */
fun RecipeEntity.toBackup() = BackupRecipe(id, name, instructions, prepMinutes, createdAt, servings)
/** The [RecipeEntity] row to insert for this entry of an export file. */
fun BackupRecipe.toEntity() = RecipeEntity(id, name, instructions, prepMinutes, servings, createdAt)

/** The [RecipeIngredientEntity] row as it is written in an export file. */
fun RecipeIngredientEntity.toBackup() = BackupRecipeIngredient(recipeId, itemId, quantity)
/** The [RecipeIngredientEntity] row to insert for this entry of an export file. */
fun BackupRecipeIngredient.toEntity() = RecipeIngredientEntity(recipeId, itemId, quantity)

/** The [RecipeListEntity] row as it is written in an export file. */
fun RecipeListEntity.toBackup() = BackupRecipeList(recipeId, listId)
/** The [RecipeListEntity] row to insert for this entry of an export file. */
fun BackupRecipeList.toEntity() = RecipeListEntity(recipeId, listId)

/** The [MealPlanEntryEntity] row as it is written in an export file. */
fun MealPlanEntryEntity.toBackup() = BackupMealPlanEntry(id, date, meal.name, recipeId)
/** Throws [IllegalArgumentException] if [BackupMealPlanEntry.meal] isn't a known meal. */
fun BackupMealPlanEntry.toEntity() = MealPlanEntryEntity(id, date, MealType.valueOf(meal), recipeId)

/** The [RecurringMealEntity] row as it is written in an export file. */
fun RecurringMealEntity.toBackup() = BackupRecurringMeal(id, dayOfWeek, meal.name, recipeId, startDate, endDate)
/** Throws [IllegalArgumentException] if the meal or the day of the week isn't valid. */
fun BackupRecurringMeal.toEntity(): RecurringMealEntity {
    require(dayOfWeek in 1..7) { "Invalid day of the week $dayOfWeek" }
    return RecurringMealEntity(id, dayOfWeek, MealType.valueOf(meal), recipeId, startDate, endDate)
}

/** The [RecurringMealSkipEntity] row as it is written in an export file. */
fun RecurringMealSkipEntity.toBackup() = BackupRecurringMealSkip(recurringId, date)
/** The [RecurringMealSkipEntity] row to insert for this entry of an export file. */
fun BackupRecurringMealSkip.toEntity() = RecurringMealSkipEntity(recurringId, date)
