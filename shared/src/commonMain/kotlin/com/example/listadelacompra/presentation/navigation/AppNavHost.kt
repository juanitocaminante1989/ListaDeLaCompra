package com.example.listadelacompra.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.listadelacompra.presentation.categories.CategoriesScreen
import com.example.listadelacompra.presentation.detail.ShoppingListDetailScreen
import com.example.listadelacompra.presentation.home.HomeScreen
import com.example.listadelacompra.presentation.itemdetail.ItemDetailScreen
import com.example.listadelacompra.presentation.items.AllItemsScreen
import com.example.listadelacompra.presentation.lists.ShoppingListsScreen
import com.example.listadelacompra.presentation.settings.SettingsScreen
import com.example.listadelacompra.presentation.supermarkets.SupermarketsScreen

@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = Screen.Home) {
        composable<Screen.Home> {
            HomeScreen(
                onListsClick = { navController.navigate(Screen.ShoppingLists) },
                onListClick = { listId, listName ->
                    navController.navigate(Screen.ShoppingListDetail(listId, listName))
                },
                onCategoriesClick = { navController.navigate(Screen.Categories) },
                onItemsClick = { navController.navigate(Screen.AllItems) },
                onSupermarketsClick = { navController.navigate(Screen.Supermarkets) },
                onSettingsClick = { navController.navigate(Screen.Settings) }
            )
        }

        composable<Screen.ShoppingLists> {
            ShoppingListsScreen(
                onBackClick = { navController.popBackStack() },
                onListClick = { listId, listName ->
                    navController.navigate(Screen.ShoppingListDetail(listId, listName))
                }
            )
        }

        composable<Screen.Categories> {
            CategoriesScreen(onBackClick = { navController.popBackStack() })
        }

        composable<Screen.AllItems> {
            AllItemsScreen(onBackClick = { navController.popBackStack() })
        }

        composable<Screen.Supermarkets> {
            SupermarketsScreen(onBackClick = { navController.popBackStack() })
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
    }
}
