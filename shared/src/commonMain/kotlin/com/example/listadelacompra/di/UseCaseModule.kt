package com.example.listadelacompra.di

import com.example.listadelacompra.domain.usecase.backup.ExportDataUseCase
import com.example.listadelacompra.domain.usecase.backup.ExportDatabaseUseCase
import com.example.listadelacompra.domain.usecase.backup.ImportDataUseCase
import com.example.listadelacompra.domain.usecase.backup.ImportDatabaseUseCase
import com.example.listadelacompra.domain.usecase.backup.LoadInitialDataUseCase
import com.example.listadelacompra.domain.usecase.category.CreateCategoryUseCase
import com.example.listadelacompra.domain.usecase.category.DeleteCategoryUseCase
import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.category.RenameCategoryUseCase
import com.example.listadelacompra.domain.usecase.item.AddItemsToListUseCase
import com.example.listadelacompra.domain.usecase.item.AddShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.item.CreateItemUseCase
import com.example.listadelacompra.domain.usecase.item.DeleteItemUseCase
import com.example.listadelacompra.domain.usecase.item.DeletePurchaseUseCase
import com.example.listadelacompra.domain.usecase.item.GetAllShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemPurchasesUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemsUseCase
import com.example.listadelacompra.domain.usecase.item.GetShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.item.RemoveShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.item.SetAllShoppingItemsCheckedUseCase
import com.example.listadelacompra.domain.usecase.item.ToggleShoppingItemCheckedUseCase
import com.example.listadelacompra.domain.usecase.item.UpdateItemUseCase
import com.example.listadelacompra.domain.usecase.item.UpdateShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.list.CreateShoppingListUseCase
import com.example.listadelacompra.domain.usecase.mealplan.AddToMealPlanUseCase
import com.example.listadelacompra.domain.usecase.mealplan.GetMealPlanUseCase
import com.example.listadelacompra.domain.usecase.mealplan.RemoveFromMealPlanUseCase
import com.example.listadelacompra.domain.usecase.mealplan.StopRecurringMealUseCase
import com.example.listadelacompra.domain.usecase.recipe.DeleteRecipeUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetRecipesUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetReferenceListIdUseCase
import com.example.listadelacompra.domain.usecase.recipe.SaveRecipeUseCase
import com.example.listadelacompra.domain.usecase.recipe.SetReferenceListIdUseCase
import com.example.listadelacompra.domain.usecase.list.DeleteShoppingListUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.domain.usecase.list.RenameShoppingListUseCase
import com.example.listadelacompra.domain.usecase.reminder.GetNotificationSettingsUseCase
import com.example.listadelacompra.domain.usecase.reminder.SetNotificationPurchaseCountUseCase
import com.example.listadelacompra.domain.usecase.reminder.SetNotificationsEnabledUseCase
import com.example.listadelacompra.domain.usecase.reminder.SyncReminderScheduleUseCase
import com.example.listadelacompra.domain.usecase.reminder.TakeDueRemindersUseCase
import com.example.listadelacompra.domain.usecase.settings.GetLanguageUseCase
import com.example.listadelacompra.domain.usecase.settings.GetItemsViewModeUseCase
import com.example.listadelacompra.domain.usecase.settings.GetThemeModeUseCase
import com.example.listadelacompra.domain.usecase.settings.SetLanguageUseCase
import com.example.listadelacompra.domain.usecase.settings.SetItemsViewModeUseCase
import com.example.listadelacompra.domain.usecase.settings.SetThemeModeUseCase
import com.example.listadelacompra.domain.usecase.supermarket.CreateSupermarketUseCase
import com.example.listadelacompra.domain.usecase.supermarket.DeleteSupermarketUseCase
import com.example.listadelacompra.domain.usecase.supermarket.GetSupermarketsUseCase
import com.example.listadelacompra.domain.usecase.supermarket.UpdateSupermarketUseCase
import com.example.listadelacompra.resources.Res
import org.koin.dsl.module

val useCaseModule = module {
    factory { GetShoppingListsUseCase(get()) }
    factory { CreateShoppingListUseCase(get()) }
    factory { RenameShoppingListUseCase(get()) }
    factory { DeleteShoppingListUseCase(get()) }

    factory { GetShoppingItemsUseCase(get()) }
    factory { GetAllShoppingItemsUseCase(get()) }
    factory { AddShoppingItemUseCase(get(), get(), get()) }
    factory { UpdateShoppingItemUseCase(get()) }
    factory { ToggleShoppingItemCheckedUseCase(get(), get(), get(), get()) }
    factory { SetAllShoppingItemsCheckedUseCase(get(), get(), get(), get()) }
    factory { RemoveShoppingItemUseCase(get()) }
    factory { AddItemsToListUseCase(get()) }

    factory { GetItemsUseCase(get()) }
    factory { CreateItemUseCase(get()) }
    factory { UpdateItemUseCase(get()) }
    factory { DeleteItemUseCase(get()) }
    factory { GetItemPurchasesUseCase(get()) }
    factory { DeletePurchaseUseCase(get()) }

    factory { GetCategoriesUseCase(get()) }
    factory { CreateCategoryUseCase(get()) }
    factory { RenameCategoryUseCase(get()) }
    factory { DeleteCategoryUseCase(get()) }

    factory { GetSupermarketsUseCase(get()) }
    factory { CreateSupermarketUseCase(get()) }
    factory { UpdateSupermarketUseCase(get()) }
    factory { DeleteSupermarketUseCase(get()) }

    factory { GetRecipesUseCase(get()) }
    factory { SaveRecipeUseCase(get(), get(), get()) }
    factory { DeleteRecipeUseCase(get()) }
    factory { GetReferenceListIdUseCase(get()) }
    factory { SetReferenceListIdUseCase(get()) }

    factory { GetMealPlanUseCase(get()) }
    factory { AddToMealPlanUseCase(get()) }
    factory { RemoveFromMealPlanUseCase(get()) }
    factory { StopRecurringMealUseCase(get(), get()) }

    factory { GetThemeModeUseCase(get()) }
    factory { SetThemeModeUseCase(get()) }
    factory { GetItemsViewModeUseCase(get()) }
    factory { SetItemsViewModeUseCase(get()) }
    factory { GetLanguageUseCase(get()) }
    factory { SetLanguageUseCase(get()) }

    factory { GetNotificationSettingsUseCase(get()) }
    factory { SetNotificationsEnabledUseCase(get(), get()) }
    factory { SetNotificationPurchaseCountUseCase(get()) }
    factory { SyncReminderScheduleUseCase(get(), get()) }
    factory { TakeDueRemindersUseCase(get(), get(), get()) }

    factory { ExportDataUseCase(get()) }
    factory { ImportDataUseCase(get()) }
    factory { ExportDatabaseUseCase(get()) }
    factory { ImportDatabaseUseCase(get()) }
    factory {
        LoadInitialDataUseCase(get(), get()) { Res.readBytes(INITIAL_DATA_FILE).decodeToString() }
    }
}

/** Starter data for fresh installs, in the export format; see [LoadInitialDataUseCase]. */
private const val INITIAL_DATA_FILE = "files/initial_data.json"
