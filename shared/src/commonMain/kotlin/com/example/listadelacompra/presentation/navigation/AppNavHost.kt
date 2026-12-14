package com.example.listadelacompra.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation.NavDestination.Companion.hasRoute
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
import com.example.listadelacompra.presentation.received.ReceivedShareResult
import com.example.listadelacompra.presentation.received.ReceivedShareScreen
import com.example.listadelacompra.presentation.recipeassistant.RecipeAssistantScreen
import com.example.listadelacompra.presentation.recipeassistant.decodeRecipeDraft
import com.example.listadelacompra.presentation.recipeassistant.encodeRecipeDraft
import com.example.listadelacompra.presentation.recipedetail.RecipeDetailScreen
import com.example.listadelacompra.presentation.recipeeditor.RecipeEditorScreen
import com.example.listadelacompra.presentation.labelscan.LabelScanScreen
import com.example.listadelacompra.presentation.restock.RestockScreen
import com.example.listadelacompra.presentation.settings.SettingsScreen
import kotlinx.datetime.LocalDate

/**
 * The navigation graph: connects every [Screen] route with its screen and the navigation
 * callbacks between them. While [hasReceivedShare], what was received from outside is shown over
 * whatever screen is open.
 */
@Composable
fun AppNavHost(navController: NavHostController = rememberNavController(), hasReceivedShare: Boolean = false) {
    LaunchedEffect(hasReceivedShare) {
        if (hasReceivedShare && navController.currentDestination?.hasRoute<Screen.ReceivedShare>() != true) {
            navController.navigate(Screen.ReceivedShare)
        }
    }

    NavHost(navController = navController, startDestination = Screen.Catalog()) {
        composable<Screen.Catalog> { backStackEntry ->
            val route = backStackEntry.toRoute<Screen.Catalog>()
            CatalogScreen(
                initialTab = CatalogTab.entries.firstOrNull { it.name == route.tab } ?: CatalogTab.LISTS,
                onListClick = { listId, listName ->
                    navController.navigate(Screen.ShoppingListDetail(listId, listName))
                },
                onSettingsClick = { navController.navigate(Screen.Settings) },
                onRestockClick = { navController.navigate(Screen.Restock) },
                onPurchaseRecordsClick = { navController.navigate(Screen.PurchaseRecords) },
                onLabelScanClick = { navController.navigate(Screen.LabelScan) },
                onRecipeClick = { recipeId -> navController.navigate(Screen.RecipeDetail(recipeId)) },
                onCreateRecipe = { navController.navigate(Screen.RecipeEditor()) },
                onCreateRecipeWithAssistant = { navController.navigate(Screen.RecipeAssistant) },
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
            SettingsScreen(onBackClick = { navController.popBackStack() })
        }

        composable<Screen.PurchaseRecords> {
            PurchaseRecordsScreen(
                onBackClick = { navController.popBackStack() },
                onItemClick = { itemId -> navController.navigate(Screen.ItemPurchases(itemId)) }
            )
        }

        composable<Screen.LabelScan> {
            LabelScanScreen(onBackClick = { navController.popBackStack() })
        }

        composable<Screen.Restock> {
            RestockScreen(
                onBackClick = { navController.popBackStack() },
                onItemClick = { itemId -> navController.navigate(Screen.ItemDetail(listId = null, itemId = itemId)) }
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
            val draft = remember(route.draft) { decodeRecipeDraft(route.draft) }
            RecipeEditorScreen(
                recipeId = route.recipeId,
                draft = draft,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable<Screen.RecipeAssistant> {
            RecipeAssistantScreen(
                onBackClick = { navController.popBackStack() },
                // The assistant gives way to the editor, so closing the editor goes back to the recipes.
                onDraftReady = { draft ->
                    navController.navigate(Screen.RecipeEditor(draft = encodeRecipeDraft(draft))) {
                        popUpTo<Screen.RecipeAssistant> { inclusive = true }
                    }
                }
            )
        }

        composable<Screen.ReceivedShare> {
            ReceivedShareScreen(
                onBackClick = { navController.popBackStack() },
                onDone = { result ->
                    // Opens what was added in place of this screen.
                    val destination = when (result) {
                        is ReceivedShareResult.ListAdded -> Screen.ShoppingListDetail(result.listId, result.listName)
                        is ReceivedShareResult.RecipeSaved -> Screen.RecipeDetail(result.recipeId)
                    }
                    navController.navigate(destination) {
                        popUpTo<Screen.ReceivedShare> { inclusive = true }
                    }
                }
            )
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
