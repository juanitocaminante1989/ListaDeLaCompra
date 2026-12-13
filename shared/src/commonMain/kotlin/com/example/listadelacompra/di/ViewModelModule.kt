package com.example.listadelacompra.di

import com.example.listadelacompra.AppViewModel
import com.example.listadelacompra.presentation.categories.CategoriesViewModel
import com.example.listadelacompra.presentation.detail.ShoppingListDetailViewModel
import com.example.listadelacompra.presentation.itemdetail.ItemDetailViewModel
import com.example.listadelacompra.presentation.itemdetail.NO_LIST
import com.example.listadelacompra.presentation.items.AllItemsViewModel
import com.example.listadelacompra.presentation.lists.ShoppingListsViewModel
import com.example.listadelacompra.presentation.mealplan.MealPlanViewModel
import com.example.listadelacompra.presentation.missing.MissingIngredientsViewModel
import com.example.listadelacompra.presentation.purchases.ItemPurchasesViewModel
import com.example.listadelacompra.presentation.purchases.PurchaseRecordsViewModel
import com.example.listadelacompra.presentation.restock.RestockViewModel
import com.example.listadelacompra.presentation.received.ReceivedShareViewModel
import com.example.listadelacompra.domain.model.RecipeDraft
import com.example.listadelacompra.presentation.recipeassistant.RecipeAssistantViewModel
import com.example.listadelacompra.presentation.recipedetail.RecipeDetailViewModel
import com.example.listadelacompra.presentation.recipeeditor.RecipeEditorViewModel
import com.example.listadelacompra.presentation.recipes.RecipesViewModel
import com.example.listadelacompra.presentation.settings.SettingsViewModel
import com.example.listadelacompra.presentation.supermarkets.SupermarketsViewModel
import kotlinx.datetime.LocalDate
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * ViewModels without arguments are built from their constructor, so adding or reordering a
 * dependency needs no change here. Those with navigation arguments name every argument, as Koin
 * would pick parameters of the same type (two ids) by position.
 */
val viewModelModule = module {
    viewModelOf(::AppViewModel)
    viewModelOf(::ShoppingListsViewModel)
    viewModelOf(::CategoriesViewModel)
    viewModelOf(::AllItemsViewModel)
    viewModelOf(::SupermarketsViewModel)
    viewModelOf(::MealPlanViewModel)
    viewModelOf(::RecipesViewModel)
    viewModelOf(::RecipeAssistantViewModel)
    viewModelOf(::SettingsViewModel)
    viewModelOf(::PurchaseRecordsViewModel)
    viewModelOf(::RestockViewModel)
    viewModelOf(::ReceivedShareViewModel)

    viewModel { (listId: Long) ->
        ShoppingListDetailViewModel(
            listId = listId,
            getShoppingItems = get(),
            getItems = get(),
            getCategories = get(),
            getSupermarkets = get(),
            getItemsViewMode = get(),
            setItemsViewMode = get(),
            addShoppingItem = get(),
            updateShoppingItem = get(),
            toggleShoppingItemChecked = get(),
            setAllShoppingItemsChecked = get(),
            removeShoppingItem = get(),
            createCategory = get(),
            createSupermarket = get(),
            shareList = get(),
            getNotificationSettings = get(),
            observeMutedReminderItems = get(),
            setItemNotified = get()
        )
    }
    viewModel { (listId: Long, itemId: Long) ->
        ItemDetailViewModel(
            listId = listId.takeIf { it != NO_LIST },
            itemId = itemId,
            getShoppingItems = get(),
            getItems = get(),
            getShoppingLists = get(),
            getCategories = get(),
            getSupermarkets = get(),
            getItemPurchases = get(),
            getItemReminder = get(),
            deletePurchase = get(),
            setItemLists = get(),
            updateShoppingItem = get(),
            removeShoppingItem = get(),
            updateItem = get(),
            deleteItem = get(),
            searchNutritionProducts = get(),
            linkItemNutrition = get(),
            unlinkItemNutrition = get(),
            searchSupermarketPrices = get(),
            searchPriceProducts = get(),
            setItemPrice = get(),
            searchStoreProducts = get(),
            linkStoreProduct = get(),
            unlinkStoreProduct = get(),
            refreshStoreProducts = get(),
            clock = get()
        )
    }
    viewModel { (itemId: Long) ->
        ItemPurchasesViewModel(
            itemId = itemId,
            getItems = get(),
            getCategories = get(),
            getShoppingLists = get(),
            getItemPurchases = get(),
            deletePurchase = get(),
            deleteItemPurchases = get()
        )
    }
    viewModel { (recipeId: Long) ->
        RecipeDetailViewModel(
            recipeId = recipeId,
            getRecipes = get(),
            getShoppingLists = get(),
            getAllShoppingItems = get(),
            getReferenceListId = get(),
            getItems = get(),
            getMealPlan = get(),
            setRecipeList = get(),
            addItemsToList = get(),
            createRecipeList = get(),
            toggleShoppingItemChecked = get(),
            addToMealPlan = get(),
            removeFromMealPlan = get(),
            stopRecurringMeal = get(),
            deleteRecipe = get(),
            shareRecipe = get(),
            refreshStoreProducts = get(),
            clock = get()
        )
    }
    // The draft is only passed for a new recipe the assistant read; otherwise it is absent.
    viewModel { params ->
        RecipeEditorViewModel(
            recipeId = params.get<Long>(),
            draft = params.getOrNull<RecipeDraft>(),
            getRecipes = get(),
            getItems = get(),
            getCategories = get(),
            getSupermarkets = get(),
            saveRecipe = get(),
            getUpcomingPlan = get(),
            removeRecipeFromMealPlan = get(),
            clock = get()
        )
    }
    viewModel { (weekStart: LocalDate) ->
        MissingIngredientsViewModel(
            weekStart = weekStart,
            getMealPlan = get(),
            getRecipes = get(),
            getShoppingLists = get(),
            getAllShoppingItems = get(),
            getReferenceListId = get(),
            getCategories = get(),
            setReferenceListId = get(),
            addItemsToList = get()
        )
    }
}
