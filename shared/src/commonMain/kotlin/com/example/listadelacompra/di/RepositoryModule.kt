package com.example.listadelacompra.di

import com.example.listadelacompra.data.local.RoomTransactionRunner
import com.example.listadelacompra.data.repository.BackupRepositoryImpl
import com.example.listadelacompra.data.repository.CategoryRepositoryImpl
import com.example.listadelacompra.data.repository.ItemRepositoryImpl
import com.example.listadelacompra.data.repository.MealPlanRepositoryImpl
import com.example.listadelacompra.data.repository.RecipeRepositoryImpl
import com.example.listadelacompra.data.repository.ShoppingItemRepositoryImpl
import com.example.listadelacompra.data.repository.ShoppingListRepositoryImpl
import com.example.listadelacompra.data.repository.SettingsRepositoryImpl
import com.example.listadelacompra.data.repository.SupermarketRepositoryImpl
import com.example.listadelacompra.domain.repository.BackupRepository
import com.example.listadelacompra.domain.repository.CategoryRepository
import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.repository.MealPlanRepository
import com.example.listadelacompra.domain.repository.RecipeRepository
import com.example.listadelacompra.domain.repository.ShoppingItemRepository
import com.example.listadelacompra.domain.repository.ShoppingListRepository
import com.example.listadelacompra.domain.repository.SettingsRepository
import com.example.listadelacompra.domain.repository.SupermarketRepository
import com.example.listadelacompra.domain.repository.TransactionRunner
import org.koin.dsl.module

val repositoryModule = module {
    single<ShoppingListRepository> { ShoppingListRepositoryImpl(get()) }
    single<ShoppingItemRepository> { ShoppingItemRepositoryImpl(get()) }
    single<ItemRepository> { ItemRepositoryImpl(get()) }
    single<CategoryRepository> { CategoryRepositoryImpl(get()) }
    single<SupermarketRepository> { SupermarketRepositoryImpl(get()) }
    single<SettingsRepository> { SettingsRepositoryImpl(get(), get()) }
    single<BackupRepository> { BackupRepositoryImpl(get(), get()) }
    single<RecipeRepository> { RecipeRepositoryImpl(get()) }
    single<MealPlanRepository> { MealPlanRepositoryImpl(get()) }
    single<TransactionRunner> { RoomTransactionRunner(get()) }
}
