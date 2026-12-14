package com.example.listadelacompra.presentation.navigation

import com.example.listadelacompra.presentation.catalog.CatalogTab
import kotlinx.serialization.Serializable

/** Type-safe navigation routes; arguments are encoded by the navigation library on every platform. */
sealed interface Screen {
    /** The main screen with its tabs (lists, diet, recipes, items…); [tab] is the name of the [CatalogTab] to open. */
    @Serializable
    data class Catalog(val tab: String = CatalogTab.LISTS.name) : Screen

    @Serializable
    data class ShoppingListDetail(val listId: Long, val listName: String) : Screen

    /** The detail of an item, opened from the list [listId] or, when null, from the items tab. */
    @Serializable
    data class ItemDetail(val listId: Long?, val itemId: Long) : Screen

    @Serializable
    data object Settings : Screen

    /** Every item that has been bought, from the side menu. */
    @Serializable
    data object PurchaseRecords : Screen

    /** The items about to run out, by their purchase history, from the side menu. */
    @Serializable
    data object Restock : Screen

    /** Reads a product's label with the camera to find its origin, lot and expiry, from the side menu. */
    @Serializable
    data object LabelScan : Screen

    /** The purchase records of one item, to delete them. */
    @Serializable
    data class ItemPurchases(val itemId: Long) : Screen

    @Serializable
    data class RecipeDetail(val recipeId: Long) : Screen

    /**
     * Creates a recipe when [recipeId] is 0, edits it otherwise. A new recipe can start filled in
     * with [draft], the recipe the assistant read, encoded with `encodeRecipeDraft`.
     */
    @Serializable
    data class RecipeEditor(val recipeId: Long = 0, val draft: String? = null) : Screen

    /** Writes a recipe as free text and lets the on-device model turn it into one, asking what is missing. */
    @Serializable
    data object RecipeAssistant : Screen

    /** What the diet of the week starting on [weekStart] (days since 1970-01-01) is missing. */
    @Serializable
    data class MissingIngredients(val weekStart: Long) : Screen

    /** A list or a recipe received from someone else, opened from outside the app, to add it. */
    @Serializable
    data object ReceivedShare : Screen
}
