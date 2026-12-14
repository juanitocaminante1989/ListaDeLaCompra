package com.example.listadelacompra.presentation.catalog

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.listadelacompra.presentation.catalog.components.AppDrawerContent
import com.example.listadelacompra.presentation.catalog.components.FloatingDock
import com.example.listadelacompra.presentation.catalog.components.ItemSectionTabs
import com.example.listadelacompra.presentation.categories.CategoriesTab
import com.example.listadelacompra.presentation.items.AllItemsTab
import com.example.listadelacompra.presentation.lists.ShoppingListsTab
import com.example.listadelacompra.presentation.mealplan.MealPlanTab
import com.example.listadelacompra.presentation.recipes.RecipesTab
import com.example.listadelacompra.presentation.supermarkets.SupermarketsTab
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * The tabs of the catalogue screen. Those [inBottomBar] are in the tab bar, in this order; the
 * rest are sections of the items tab (see [ItemSections]).
 */
enum class CatalogTab(
    val icon: ImageVector,
    val label: StringResource,
    val createLabel: StringResource,
    val inBottomBar: Boolean = true
) {
    LISTS(Icons.AutoMirrored.Outlined.FormatListBulleted, Res.string.tab_lists, Res.string.create_list_title),
    MEAL_PLAN(Icons.Outlined.CalendarMonth, Res.string.tab_meal_plan, Res.string.add_recipe_to_day),
    RECIPES(Icons.Outlined.RestaurantMenu, Res.string.tab_recipes, Res.string.create_recipe_title),
    ITEMS(Icons.Outlined.ShoppingBasket, Res.string.tab_items, Res.string.add_item_title),
    CATEGORIES(Icons.Outlined.Sell, Res.string.tab_categories, Res.string.create_category_title, inBottomBar = false),
    SUPERMARKETS(Icons.Outlined.Storefront, Res.string.tab_supermarkets, Res.string.create_supermarket_title, inBottomBar = false)
}

/** The sections of the items tab, switched from tabs under its title, in this order. */
val ItemSections = listOf(CatalogTab.ITEMS, CatalogTab.CATEGORIES, CatalogTab.SUPERMARKETS)

/** The tab of the tab bar this one belongs to: the sections of the items tab belong to it. */
val CatalogTab.barTab: CatalogTab get() = if (this in ItemSections) CatalogTab.ITEMS else this

/**
 * The main screen: shopping lists, the weekly diet, recipes and items in the tab bar; categories
 * and supermarkets are sections of the items tab. The create button in the middle of the tab bar
 * creates whatever the current tab shows; each tab opens its own creation sheet or screen. The
 * menu button of every tab opens the side menu, with the items to restock, the purchase records,
 * the label scanner and the settings.
 */
@Composable
fun CatalogScreen(
    initialTab: CatalogTab,
    onListClick: (Long, String) -> Unit,
    onSettingsClick: () -> Unit,
    onRestockClick: () -> Unit,
    onPurchaseRecordsClick: () -> Unit,
    onLabelScanClick: () -> Unit,
    onRecipeClick: (Long) -> Unit,
    onCreateRecipe: () -> Unit,
    onCreateRecipeWithAssistant: () -> Unit,
    onMissingClick: (LocalDate) -> Unit,
    onItemClick: (Long) -> Unit
) {
    var tabIndex by rememberSaveable { mutableIntStateOf(initialTab.ordinal) }
    val tab = CatalogTab.entries[tabIndex]
    // Which tab was asked to create something; it clears it once its sheet is open.
    var creatingTab by remember { mutableStateOf<CatalogTab?>(null) }
    val colors = MaterialTheme.colorScheme
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    val onMenuClick: () -> Unit = { coroutineScope.launch { drawerState.open() } }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawerContent(
                onRestockClick = {
                    coroutineScope.launch { drawerState.close() }
                    onRestockClick()
                },
                onPurchaseRecordsClick = {
                    coroutineScope.launch { drawerState.close() }
                    onPurchaseRecordsClick()
                },
                onLabelScanClick = {
                    coroutineScope.launch { drawerState.close() }
                    onLabelScanClick()
                },
                onSettingsClick = {
                    coroutineScope.launch { drawerState.close() }
                    onSettingsClick()
                }
            )
        }
    ) {
        Scaffold(
            containerColor = colors.background,
            bottomBar = {
                FloatingDock(
                    tabs = CatalogTab.entries.filter { it.inBottomBar },
                    currentTab = tab.barTab,
                    onTabClick = { tabIndex = it.ordinal },
                    createLabel = stringResource(tab.createLabel),
                    onCreateClick = { creatingTab = tab }
                )
            }
        ) { innerPadding ->
            val modifier = Modifier.padding(innerPadding)
            val creating = creatingTab == tab
            val onCreatingHandled = { creatingTab = null }
            val sectionTabs = @Composable { ItemSectionTabs(tab) { tabIndex = it.ordinal } }
            when (tab) {
                CatalogTab.LISTS -> ShoppingListsTab(onMenuClick, creating, onCreatingHandled, modifier, onListClick)
                CatalogTab.MEAL_PLAN -> MealPlanTab(
                    onMenuClick = onMenuClick,
                    creating = creating,
                    onCreatingHandled = onCreatingHandled,
                    onRecipeClick = onRecipeClick,
                    onCreateRecipe = onCreateRecipe,
                    onMissingClick = onMissingClick,
                    modifier = modifier
                )
                CatalogTab.RECIPES -> RecipesTab(
                    onMenuClick = onMenuClick,
                    creating = creating,
                    onCreatingHandled = onCreatingHandled,
                    onRecipeClick = onRecipeClick,
                    onCreateRecipe = onCreateRecipe,
                    onCreateRecipeWithAssistant = onCreateRecipeWithAssistant,
                    modifier = modifier
                )
                CatalogTab.CATEGORIES -> CategoriesTab(onMenuClick, creating, onCreatingHandled, modifier, sectionTabs)
                CatalogTab.SUPERMARKETS -> SupermarketsTab(onMenuClick, creating, onCreatingHandled, modifier, sectionTabs)
                CatalogTab.ITEMS -> AllItemsTab(onMenuClick, creating, onCreatingHandled, onItemClick, modifier, sectionTabs)
            }
    }
    }
}
