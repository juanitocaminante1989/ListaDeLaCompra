package com.example.listadelacompra.presentation.catalog

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
 * rest are opened from the side menu.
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

/**
 * The main screen: shopping lists, the weekly diet, recipes and items in the tab bar, and
 * categories and supermarkets from the side menu. The create button creates whatever the current
 * tab shows; each tab opens its own creation sheet or screen. The menu button of every tab opens
 * the side menu.
 */
@Composable
fun CatalogScreen(
    initialTab: CatalogTab,
    onListClick: (Long, String) -> Unit,
    onSettingsClick: () -> Unit,
    onRecipeClick: (Long) -> Unit,
    onCreateRecipe: () -> Unit,
    onMissingClick: (LocalDate) -> Unit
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
                currentTab = tab,
                onTabClick = { selected ->
                    coroutineScope.launch { drawerState.close() }
                    tabIndex = selected.ordinal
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
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { creatingTab = tab },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(tab.createLabel)) },
                    containerColor = colors.inverseSurface,
                    contentColor = colors.inverseOnSurface
                )
            },
            bottomBar = {
                NavigationBar(containerColor = colors.surfaceContainerLow) {
                    CatalogTab.entries.filter { it.inBottomBar }.forEach { entry ->
                        NavigationBarItem(
                            selected = entry == tab,
                            onClick = { tabIndex = entry.ordinal },
                            icon = { Icon(entry.icon, contentDescription = null) },
                            label = { Text(stringResource(entry.label)) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = colors.primaryContainer,
                                selectedIconColor = colors.onPrimaryContainer
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            val modifier = Modifier.padding(innerPadding)
            val creating = creatingTab == tab
            val onCreatingHandled = { creatingTab = null }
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
                    modifier = modifier
                )
                CatalogTab.CATEGORIES -> CategoriesTab(onMenuClick, creating, onCreatingHandled, modifier)
                CatalogTab.SUPERMARKETS -> SupermarketsTab(onMenuClick, creating, onCreatingHandled, modifier)
                CatalogTab.ITEMS -> AllItemsTab(onMenuClick, creating, onCreatingHandled, modifier)
            }
    }
    }
}
