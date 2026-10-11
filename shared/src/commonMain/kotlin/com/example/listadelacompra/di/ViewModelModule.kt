package com.example.listadelacompra.di

import com.example.listadelacompra.presentation.categories.CategoriesViewModel
import com.example.listadelacompra.presentation.detail.ShoppingListDetailViewModel
import com.example.listadelacompra.presentation.itemdetail.ItemDetailViewModel
import com.example.listadelacompra.presentation.items.AllItemsViewModel
import com.example.listadelacompra.presentation.lists.ShoppingListsViewModel
import com.example.listadelacompra.presentation.mealplan.MealPlanViewModel
import com.example.listadelacompra.presentation.missing.MissingIngredientsViewModel
import com.example.listadelacompra.presentation.recipedetail.RecipeDetailViewModel
import com.example.listadelacompra.presentation.recipeeditor.RecipeEditorViewModel
import com.example.listadelacompra.presentation.recipes.RecipesViewModel
import com.example.listadelacompra.presentation.settings.SettingsViewModel
import com.example.listadelacompra.presentation.supermarkets.SupermarketsViewModel
import kotlinx.datetime.LocalDate
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val viewModelModule = module {
    viewModel { ShoppingListsViewModel(get(), get(), get(), get(), get()) }
    viewModel { (listId: Long) -> ShoppingListDetailViewModel(listId, get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { (listId: Long, itemId: Long) -> ItemDetailViewModel(listId, itemId, get(), get(), get(), get(), get(), get()) }
    viewModel { CategoriesViewModel(get(), get(), get(), get(), get()) }
    viewModel { AllItemsViewModel(get(), get(), get(), get(), get(), get(), get()) }
    viewModel { SupermarketsViewModel(get(), get(), get(), get(), get(), get()) }
    viewModel { MealPlanViewModel(get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { RecipesViewModel(get(), get(), get(), get(), get(), get()) }
    viewModel { (recipeId: Long) -> RecipeDetailViewModel(recipeId, get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { (recipeId: Long) -> RecipeEditorViewModel(recipeId, get(), get(), get(), get(), get()) }
    viewModel { (weekStart: LocalDate) -> MissingIngredientsViewModel(weekStart, get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { SettingsViewModel(get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
}
