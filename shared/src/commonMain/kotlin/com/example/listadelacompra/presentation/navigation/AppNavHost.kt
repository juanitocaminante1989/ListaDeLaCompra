package com.example.listadelacompra.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.listadelacompra.presentation.catalog.CatalogScreen
import com.example.listadelacompra.presentation.catalog.CatalogTab
import com.example.listadelacompra.presentation.detail.ShoppingListDetailScreen
import com.example.listadelacompra.presentation.itemdetail.ItemDetailScreen
import com.example.listadelacompra.presentation.missing.MissingIngredientsScreen
import com.example.listadelacompra.presentation.purchases.ItemPurchasesScreen
import com.example.listadelacompra.presentation.purchases.PurchaseRecordsScreen
import com.example.listadelacompra.presentation.recipedetail.RecipeDetailScreen
import com.example.listadelacompra.presentation.recipeeditor.RecipeEditorScreen
import com.example.listadelacompra.presentation.settings.SettingsScreen
import kotlinx.datetime.LocalDate

/**
 * The navigation graph: connects every [Screen] route with its screen and the navigation
 * callbacks between them.
 */
@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = Screen.Catalog()) {
        composable<Screen.Catalog> { backStackEntry ->
            val route = backStackEntry.toRoute<Screen.Catalog>()
            CatalogScreen(
                initialTab = CatalogTab.entries.firstOrNull { it.name == route.tab } ?: CatalogTab.LISTS,
                onListClick = { listId, listName ->
                    navController.navigate(Screen.ShoppingListDetail(listId, listName))
                },
                onSettingsClick = { navController.navigate(Screen.Settings) },
                onRecipeClick = { recipeId -> navController.navigate(Screen.RecipeDetail(recipeId)) },
                onCreateRecipe = { navController.navigate(Screen.RecipeEditor()) },
                onMissingClick = { weekStart -> navController.navigate(Screen.MissingIngredients(weekStart.toEpochDays())) },
                onItemClick = { itemId -> navController.navigate(Screen.ItemDetail(listId = null, itemId = itemId)) }
            )
        }

        composable<Screen.ShoppingListDetail> { backStackEntry ->
            val route = backStackEntry.toRoute<Screen.ShoppingListDetail>()
            ShoppingListDetailScreen(
                listId = route.listId,
                listName = route.listName,
                onBackClick = { navController.popBackStack() },
                onItemClick = { itemId ->
                    navController.navigate(Screen.ItemDetail(route.listId, itemId))
                }
            )
        }

        composable<Screen.ItemDetail> { backStackEntry ->
            val route = backStackEntry.toRoute<Screen.ItemDetail>()
            ItemDetailScreen(
                listId = route.listId,
                itemId = route.itemId,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable<Screen.Settings> {
            SettingsScreen(
                onBackClick = { navController.popBackStack() },
                onPurchaseRecordsClick = { navController.navigate(Screen.PurchaseRecords) }
            )
        }

        composable<Screen.PurchaseRecords> {
            PurchaseRecordsScreen(
                onBackClick = { navController.popBackStack() },
                onItemClick = { itemId -> navController.navigate(Screen.ItemPurchases(itemId)) }
            )
        }

        composable<Screen.ItemPurchases> { backStackEntry ->
            val route = backStackEntry.toRoute<Screen.ItemPurchases>()
            ItemPurchasesScreen(itemId = route.itemId, onBackClick = { navController.popBackStack() })
        }

        composable<Screen.RecipeDetail> { backStackEntry ->
            val route = backStackEntry.toRoute<Screen.RecipeDetail>()
            RecipeDetailScreen(
                recipeId = route.recipeId,
                onBackClick = { navController.popBackStack() },
                onEditClick = { recipeId -> navController.navigate(Screen.RecipeEditor(recipeId)) }
            )
        }

        composable<Screen.RecipeEditor> { backStackEntry ->
            val route = backStackEntry.toRoute<Screen.RecipeEditor>()
            RecipeEditorScreen(recipeId = route.recipeId, onBackClick = { navController.popBackStack() })
        }

        composable<Screen.MissingIngredients> { backStackEntry ->
            val route = backStackEntry.toRoute<Screen.MissingIngredients>()
            MissingIngredientsScreen(
                weekStart = LocalDate.fromEpochDays(route.weekStart),
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
