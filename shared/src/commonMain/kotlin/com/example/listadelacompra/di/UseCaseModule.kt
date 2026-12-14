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
import com.example.listadelacompra.domain.usecase.item.DeleteItemPurchasesUseCase
import com.example.listadelacompra.domain.usecase.item.GetAllPurchasesUseCase
import com.example.listadelacompra.domain.usecase.item.GetAllShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemPurchasesUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemsUseCase
import com.example.listadelacompra.domain.usecase.item.GetShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.item.RemoveShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.item.SetAllShoppingItemsCheckedUseCase
import com.example.listadelacompra.domain.usecase.item.ToggleShoppingItemCheckedUseCase
import com.example.listadelacompra.domain.usecase.item.SetItemListsUseCase
import com.example.listadelacompra.domain.usecase.item.UpdateItemUseCase
import com.example.listadelacompra.domain.usecase.item.UpdateShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.list.CreateShoppingListUseCase
import com.example.listadelacompra.domain.usecase.mealplan.AddToMealPlanUseCase
import com.example.listadelacompra.domain.usecase.mealplan.GetMealPlanBetweenUseCase
import com.example.listadelacompra.domain.usecase.mealplan.GetMealPlanViewUseCase
import com.example.listadelacompra.domain.usecase.mealplan.SetMealPlanViewUseCase
import com.example.listadelacompra.domain.usecase.mealplan.GetMealPlanUseCase
import com.example.listadelacompra.domain.usecase.mealplan.GetUpcomingPlanUseCase
import com.example.listadelacompra.domain.usecase.mealplan.RemoveFromMealPlanUseCase
import com.example.listadelacompra.domain.usecase.mealplan.RemoveRecipeFromMealPlanUseCase
import com.example.listadelacompra.domain.usecase.mealplan.StopRecurringMealUseCase
import com.example.listadelacompra.domain.usecase.nutrition.LinkItemNutritionUseCase
import com.example.listadelacompra.domain.usecase.nutrition.SearchNutritionProductsUseCase
import com.example.listadelacompra.domain.usecase.nutrition.UnlinkItemNutritionUseCase
import com.example.listadelacompra.domain.usecase.price.SearchPriceProductsUseCase
import com.example.listadelacompra.domain.usecase.price.SearchSupermarketPricesUseCase
import com.example.listadelacompra.domain.usecase.price.SetItemPriceUseCase
import com.example.listadelacompra.domain.usecase.store.LinkStoreProductUseCase
import com.example.listadelacompra.domain.usecase.store.RefreshStoreProductsUseCase
import com.example.listadelacompra.domain.usecase.store.SearchStoreProductsUseCase
import com.example.listadelacompra.domain.usecase.store.UnlinkStoreProductUseCase
import com.example.listadelacompra.domain.usecase.recipe.InterpretRecipeTextUseCase
import com.example.listadelacompra.domain.usecase.recipe.SelectRecipeModelUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetRecipeModelsUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetRecipeModelStateUseCase
import com.example.listadelacompra.domain.usecase.recipe.DownloadRecipeModelUseCase
import com.example.listadelacompra.domain.usecase.recipe.CancelRecipeModelDownloadUseCase
import com.example.listadelacompra.domain.usecase.recipe.DeleteRecipeModelUseCase
import com.example.listadelacompra.domain.usecase.recipe.CreateRecipeListUseCase
import com.example.listadelacompra.domain.usecase.recipe.DeleteRecipeUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetRecipesUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetReferenceListIdUseCase
import com.example.listadelacompra.domain.usecase.recipe.SaveRecipeUseCase
import com.example.listadelacompra.domain.usecase.recipe.SetReferenceListIdUseCase
import com.example.listadelacompra.domain.usecase.recipe.SetRecipeListUseCase
import com.example.listadelacompra.domain.usecase.list.DeleteShoppingListUseCase
import com.example.listadelacompra.domain.usecase.list.GetPinnedListIdUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.domain.usecase.list.RenameShoppingListUseCase
import com.example.listadelacompra.domain.usecase.list.SetPinnedListIdUseCase
import com.example.listadelacompra.domain.usecase.reminder.ClaimRemindersToNotifyUseCase
import com.example.listadelacompra.domain.usecase.reminder.GetItemReminderUseCase
import com.example.listadelacompra.domain.usecase.reminder.GetRestockItemsUseCase
import com.example.listadelacompra.domain.usecase.reminder.GetNotificationSettingsUseCase
import com.example.listadelacompra.domain.usecase.reminder.NotifyAllItemsUseCase
import com.example.listadelacompra.domain.usecase.reminder.ObserveMutedReminderItemsUseCase
import com.example.listadelacompra.domain.usecase.reminder.ObserveUpcomingRemindersUseCase
import com.example.listadelacompra.domain.usecase.reminder.ReleasePendingRemindersUseCase
import com.example.listadelacompra.domain.usecase.reminder.SetNotificationPurchaseCountUseCase
import com.example.listadelacompra.domain.usecase.reminder.SetItemNotifiedUseCase
import com.example.listadelacompra.domain.usecase.reminder.SetNotificationsEnabledUseCase
import com.example.listadelacompra.domain.usecase.reminder.SyncReminderScheduleUseCase
import com.example.listadelacompra.domain.usecase.reminder.TakeDueRemindersUseCase
import com.example.listadelacompra.domain.usecase.share.AddSharedListUseCase
import com.example.listadelacompra.domain.usecase.share.DismissReceivedShareUseCase
import com.example.listadelacompra.domain.usecase.share.GetReceivedShareUseCase
import com.example.listadelacompra.domain.usecase.share.ReceiveSharedLinkUseCase
import com.example.listadelacompra.domain.usecase.share.SaveSharedRecipeUseCase
import com.example.listadelacompra.domain.usecase.share.ShareListUseCase
import com.example.listadelacompra.domain.usecase.share.ShareRecipeUseCase
import com.example.listadelacompra.domain.usecase.settings.GetLanguageUseCase
import com.example.listadelacompra.domain.usecase.settings.GetItemsViewModeUseCase
import com.example.listadelacompra.domain.usecase.settings.GetThemeModeUseCase
import com.example.listadelacompra.domain.usecase.settings.GetThemePaletteUseCase
import com.example.listadelacompra.domain.usecase.settings.SetLanguageUseCase
import com.example.listadelacompra.domain.usecase.settings.SetItemsViewModeUseCase
import com.example.listadelacompra.domain.usecase.settings.SetThemeModeUseCase
import com.example.listadelacompra.domain.usecase.settings.SetThemePaletteUseCase
import com.example.listadelacompra.domain.usecase.supermarket.CreateSupermarketUseCase
import com.example.listadelacompra.domain.usecase.supermarket.DeleteSupermarketUseCase
import com.example.listadelacompra.domain.usecase.supermarket.GetSupermarketsUseCase
import com.example.listadelacompra.domain.usecase.supermarket.UpdateSupermarketUseCase
import com.example.listadelacompra.resources.Res
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val useCaseModule = module {
    factoryOf(::GetShoppingListsUseCase)
    factoryOf(::CreateShoppingListUseCase)
    factoryOf(::RenameShoppingListUseCase)
    factoryOf(::DeleteShoppingListUseCase)
    factoryOf(::GetPinnedListIdUseCase)
    factoryOf(::SetPinnedListIdUseCase)

    factoryOf(::GetShoppingItemsUseCase)
    factoryOf(::GetAllShoppingItemsUseCase)
    factoryOf(::AddShoppingItemUseCase)
    factoryOf(::UpdateShoppingItemUseCase)
    factoryOf(::ToggleShoppingItemCheckedUseCase)
    factoryOf(::SetAllShoppingItemsCheckedUseCase)
    factoryOf(::RemoveShoppingItemUseCase)
    factoryOf(::AddItemsToListUseCase)

    factoryOf(::GetItemsUseCase)
    factoryOf(::CreateItemUseCase)
    factoryOf(::UpdateItemUseCase)
    factoryOf(::SetItemListsUseCase)
    factoryOf(::DeleteItemUseCase)
    factoryOf(::GetItemPurchasesUseCase)
    factoryOf(::DeletePurchaseUseCase)
    factoryOf(::GetAllPurchasesUseCase)
    factoryOf(::DeleteItemPurchasesUseCase)

    factoryOf(::GetCategoriesUseCase)
    factoryOf(::CreateCategoryUseCase)
    factoryOf(::RenameCategoryUseCase)
    factoryOf(::DeleteCategoryUseCase)

    factoryOf(::GetSupermarketsUseCase)
    factoryOf(::CreateSupermarketUseCase)
    factoryOf(::UpdateSupermarketUseCase)
    factoryOf(::DeleteSupermarketUseCase)

    factoryOf(::GetRecipesUseCase)
    factoryOf(::SaveRecipeUseCase)
    factoryOf(::InterpretRecipeTextUseCase)
    factoryOf(::SelectRecipeModelUseCase)
    factoryOf(::GetRecipeModelsUseCase)
    factoryOf(::GetRecipeModelStateUseCase)
    factoryOf(::DownloadRecipeModelUseCase)
    factoryOf(::CancelRecipeModelDownloadUseCase)
    factoryOf(::DeleteRecipeModelUseCase)
    factoryOf(::CreateRecipeListUseCase)
    factoryOf(::DeleteRecipeUseCase)
    factoryOf(::GetReferenceListIdUseCase)
    factoryOf(::SetReferenceListIdUseCase)
    factoryOf(::SetRecipeListUseCase)

    factoryOf(::GetMealPlanUseCase)
    factoryOf(::GetMealPlanBetweenUseCase)
    factoryOf(::GetMealPlanViewUseCase)
    factoryOf(::SetMealPlanViewUseCase)
    factoryOf(::AddToMealPlanUseCase)
    factoryOf(::RemoveFromMealPlanUseCase)
    factoryOf(::StopRecurringMealUseCase)
    factoryOf(::GetUpcomingPlanUseCase)
    factoryOf(::RemoveRecipeFromMealPlanUseCase)

    factoryOf(::GetThemeModeUseCase)
    factoryOf(::SetThemeModeUseCase)
    factoryOf(::GetThemePaletteUseCase)
    factoryOf(::SetThemePaletteUseCase)
    factoryOf(::GetItemsViewModeUseCase)
    factoryOf(::SetItemsViewModeUseCase)
    factoryOf(::GetLanguageUseCase)
    factoryOf(::SetLanguageUseCase)

    factoryOf(::GetNotificationSettingsUseCase)
    factoryOf(::GetItemReminderUseCase)
    factoryOf(::SetNotificationsEnabledUseCase)
    factoryOf(::SetNotificationPurchaseCountUseCase)
    factoryOf(::SyncReminderScheduleUseCase)
    factoryOf(::TakeDueRemindersUseCase)
    factoryOf(::ObserveUpcomingRemindersUseCase)
    factoryOf(::GetRestockItemsUseCase)
    factoryOf(::ClaimRemindersToNotifyUseCase)
    factoryOf(::ReleasePendingRemindersUseCase)
    factoryOf(::ObserveMutedReminderItemsUseCase)
    factoryOf(::SetItemNotifiedUseCase)
    factoryOf(::NotifyAllItemsUseCase)

    factoryOf(::ShareListUseCase)
    factoryOf(::ShareRecipeUseCase)
    factoryOf(::ReceiveSharedLinkUseCase)
    factoryOf(::GetReceivedShareUseCase)
    factoryOf(::DismissReceivedShareUseCase)
    factoryOf(::AddSharedListUseCase)
    factoryOf(::SaveSharedRecipeUseCase)

    factoryOf(::SearchNutritionProductsUseCase)
    factoryOf(::LinkItemNutritionUseCase)
    factoryOf(::UnlinkItemNutritionUseCase)

    factoryOf(::SearchSupermarketPricesUseCase)
    factoryOf(::SearchPriceProductsUseCase)
    factoryOf(::SetItemPriceUseCase)
    factoryOf(::SearchStoreProductsUseCase)
    factoryOf(::LinkStoreProductUseCase)
    factoryOf(::UnlinkStoreProductUseCase)
    factoryOf(::RefreshStoreProductsUseCase)

    factoryOf(::ExportDataUseCase)
    factoryOf(::ImportDataUseCase)
    factoryOf(::ExportDatabaseUseCase)
    factoryOf(::ImportDatabaseUseCase)
    factory {
        LoadInitialDataUseCase(get(), get()) { Res.readBytes(INITIAL_DATA_FILE).decodeToString() }
    }
}

/** Starter data for fresh installs, in the export format; see [LoadInitialDataUseCase]. */
private const val INITIAL_DATA_FILE = "files/initial_data.json"
