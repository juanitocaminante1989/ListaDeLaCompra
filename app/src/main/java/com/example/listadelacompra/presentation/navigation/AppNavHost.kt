package com.example.listadelacompra.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.listadelacompra.presentation.categories.CategoriesScreen
import com.example.listadelacompra.presentation.detail.ShoppingListDetailScreen
import com.example.listadelacompra.presentation.home.HomeScreen
import com.example.listadelacompra.presentation.items.AllItemsScreen
import com.example.listadelacompra.presentation.lists.ShoppingListsScreen
import com.example.listadelacompra.presentation.settings.SettingsScreen

@Composable
fun AppNavHost() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Screen.Home.route) {
        composable(Screen.Home.route) {
            HomeScreen(
                onListsClick = { navController.navigate(Screen.ShoppingLists.route) },
                onListClick = { listId, listName ->
                    navController.navigate(Screen.ShoppingListDetail.createRoute(listId, listName))
                },
                onCategoriesClick = { navController.navigate(Screen.Categories.route) },
                onItemsClick = { navController.navigate(Screen.AllItems.route) },
                onSettingsClick = { navController.navigate(Screen.Settings.route) }
            )
        }

        composable(Screen.ShoppingLists.route) {
            ShoppingListsScreen(
                onBackClick = { navController.popBackStack() },
                onListClick = { listId, listName ->
                    navController.navigate(Screen.ShoppingListDetail.createRoute(listId, listName))
                }
            )
        }

        composable(Screen.Categories.route) {
            CategoriesScreen(onBackClick = { navController.popBackStack() })
        }

        composable(Screen.AllItems.route) {
            AllItemsScreen(onBackClick = { navController.popBackStack() })
        }

        composable(
            route = Screen.ShoppingListDetail.route,
            arguments = listOf(
                navArgument("listId") { type = NavType.LongType },
                navArgument("listName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val listId = backStackEntry.arguments?.getLong("listId") ?: 0L
            val listName = backStackEntry.arguments?.getString("listName") ?: ""
            ShoppingListDetailScreen(
                listId = listId,
                listName = listName,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(onBackClick = { navController.popBackStack() })
        }
    }
}
