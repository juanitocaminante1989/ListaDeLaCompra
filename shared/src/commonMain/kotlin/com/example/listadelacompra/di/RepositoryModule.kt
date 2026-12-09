package com.example.listadelacompra.di

import com.example.listadelacompra.data.local.RoomTransactionRunner
import com.example.listadelacompra.data.repository.BackupRepositoryImpl
import com.example.listadelacompra.data.repository.CategoryRepositoryImpl
import com.example.listadelacompra.data.repository.DatabaseFileRepositoryImpl
import com.example.listadelacompra.data.repository.ItemRepositoryImpl
import com.example.listadelacompra.data.repository.MealPlanRepositoryImpl
import com.example.listadelacompra.data.repository.NutritionRepositoryImpl
import com.example.listadelacompra.data.repository.PriceRepositoryImpl
import com.example.listadelacompra.data.repository.StoreCatalogRepositoryImpl
import com.example.listadelacompra.data.repository.RecipeRepositoryImpl
import com.example.listadelacompra.data.repository.SharedContentRepositoryImpl
import com.example.listadelacompra.data.repository.ShoppingItemRepositoryImpl
import com.example.listadelacompra.data.repository.ShoppingListRepositoryImpl
import com.example.listadelacompra.data.repository.SettingsRepositoryImpl
import com.example.listadelacompra.data.repository.SupermarketRepositoryImpl
import com.example.listadelacompra.domain.repository.AppearanceSettingsRepository
import com.example.listadelacompra.domain.repository.BackupRepository
import com.example.listadelacompra.domain.repository.CategoryRepository
import com.example.listadelacompra.domain.repository.DatabaseFileRepository
import com.example.listadelacompra.domain.repository.InitialDataRepository
import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.repository.MealPlanRepository
import com.example.listadelacompra.domain.repository.NutritionRepository
import com.example.listadelacompra.domain.repository.PriceRepository
import com.example.listadelacompra.domain.repository.StoreCatalogRepository
import com.example.listadelacompra.domain.repository.RecipeRepository
import com.example.listadelacompra.domain.repository.ListSettingsRepository
import com.example.listadelacompra.domain.repository.RecipeSettingsRepository
import com.example.listadelacompra.domain.repository.ReminderSettingsRepository
import com.example.listadelacompra.domain.repository.SharedContentRepository
import com.example.listadelacompra.domain.repository.ShoppingItemRepository
import com.example.listadelacompra.domain.repository.ShoppingListRepository
import com.example.listadelacompra.domain.repository.SupermarketRepository
import com.example.listadelacompra.domain.repository.TransactionRunner
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val repositoryModule = module {
    singleOf(::ShoppingListRepositoryImpl) { bind<ShoppingListRepository>() }
    singleOf(::ShoppingItemRepositoryImpl) { bind<ShoppingItemRepository>() }
    singleOf(::ItemRepositoryImpl) { bind<ItemRepository>() }
    singleOf(::CategoryRepositoryImpl) { bind<CategoryRepository>() }
    singleOf(::SupermarketRepositoryImpl) { bind<SupermarketRepository>() }
    // Every setting lives in the same DataStore; each part of the app asks only for its own.
    singleOf(::SettingsRepositoryImpl) {
        bind<AppearanceSettingsRepository>()
        bind<ReminderSettingsRepository>()
        bind<RecipeSettingsRepository>()
        bind<ListSettingsRepository>()
        bind<InitialDataRepository>()
    }
    singleOf(::BackupRepositoryImpl) { bind<BackupRepository>() }
    singleOf(::DatabaseFileRepositoryImpl) { bind<DatabaseFileRepository>() }
    singleOf(::RecipeRepositoryImpl) { bind<RecipeRepository>() }
    singleOf(::MealPlanRepositoryImpl) { bind<MealPlanRepository>() }
    singleOf(::NutritionRepositoryImpl) { bind<NutritionRepository>() }
    singleOf(::PriceRepositoryImpl) { bind<PriceRepository>() }
    // Keeps the catalogs it read in memory, so it must be a single instance.
    singleOf(::StoreCatalogRepositoryImpl) { bind<StoreCatalogRepository>() }
    // Keeps what was received from outside until it's handled, so it must be a single instance.
    singleOf(::SharedContentRepositoryImpl) { bind<SharedContentRepository>() }
    singleOf(::RoomTransactionRunner) { bind<TransactionRunner>() }
}
