package com.example.listadelacompra.di

import com.example.listadelacompra.presentation.categories.CategoriesViewModel
import com.example.listadelacompra.presentation.detail.ShoppingListDetailViewModel
import com.example.listadelacompra.presentation.home.HomeViewModel
import com.example.listadelacompra.presentation.itemdetail.ItemDetailViewModel
import com.example.listadelacompra.presentation.items.AllItemsViewModel
import com.example.listadelacompra.presentation.lists.ShoppingListsViewModel
import com.example.listadelacompra.presentation.settings.SettingsViewModel
import com.example.listadelacompra.presentation.supermarkets.SupermarketsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val viewModelModule = module {
    viewModel { HomeViewModel(get(), get(), get()) }
    viewModel { ShoppingListsViewModel(get(), get(), get(), get(), get()) }
    viewModel { (listId: Long) -> ShoppingListDetailViewModel(listId, get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { (listId: Long, itemId: Long) -> ItemDetailViewModel(listId, itemId, get(), get(), get(), get(), get(), get()) }
    viewModel { CategoriesViewModel(get(), get(), get(), get(), get()) }
    viewModel { AllItemsViewModel(get(), get(), get(), get(), get(), get(), get()) }
    viewModel { SupermarketsViewModel(get(), get(), get(), get(), get()) }
    viewModel { SettingsViewModel(get(), get(), get(), get(), get(), get()) }
}
