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
import com.example.listadelacompra.presentation.settings.SettingsScreen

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
                onSettingsClick = { navController.navigate(Screen.Settings) }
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
    }
}
