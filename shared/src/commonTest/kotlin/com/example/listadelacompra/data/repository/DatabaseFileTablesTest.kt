package com.example.listadelacompra.data.repository

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Guards [DatabaseFileRepositoryImpl.TABLES], the tables copied when a SQLite file is imported:
 * every user table must be there, and each one after the tables its foreign keys point to
 * (they are deleted in reverse order and copied in this order).
 *
 * Pure check, no real database. When an entity or a foreign key changes, update [FOREIGN_KEYS].
 */
class DatabaseFileTablesTest {

    private val tables = DatabaseFileRepositoryImpl.TABLES

    @Test
    fun containsEveryTableOnce() {
        assertEquals(FOREIGN_KEYS.keys, tables.toSet(), "TABLES must hold exactly the user tables")
        assertEquals(tables.size, tables.toSet().size, "TABLES has duplicates")
    }

    @Test
    fun everyTableComesAfterTheTablesItPointsTo() {
        FOREIGN_KEYS.forEach { (table, parents) ->
            parents.forEach { parent ->
                assertTrue(
                    tables.indexOf(parent) in 0 until tables.indexOf(table),
                    "`$table` must come after `$parent` in TABLES"
                )
            }
        }
    }

    private companion object {
        /** Each Room table (`@Entity.tableName`) with the tables its `@ForeignKey`s point to. */
        val FOREIGN_KEYS = mapOf(
            "shopping_lists" to emptyList(),
            "categories" to emptyList(),
            "products" to listOf("categories"),
            "list_items" to listOf("shopping_lists", "products"),
            "supermarkets" to emptyList(),
            "supermarket_items" to listOf("supermarkets", "products"),
            "purchases" to listOf("products", "shopping_lists"),
            "recipes" to emptyList(),
            "recipe_ingredients" to listOf("recipes", "products"),
            "recipe_lists" to listOf("recipes", "shopping_lists"),
            "meal_plan" to listOf("recipes"),
            "meal_plan_recurring" to listOf("recipes"),
            "meal_plan_recurring_skips" to listOf("meal_plan_recurring")
        )
    }
}
