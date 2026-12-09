package com.example.listadelacompra.data.local

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/** v1 -> v2: items get a unit; existing items become "units", which is what they implicitly were. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE shopping_items ADD COLUMN unit TEXT NOT NULL DEFAULT 'UNITS'")
    }
}

/**
 * v2 -> v3: adds the categories table and a nullable shopping_items.categoryId.
 * Existing items keep all their data and get categoryId = NULL ("no category").
 * The items table is rebuilt because Room validates the foreign key to categories,
 * which ALTER TABLE cannot add cleanly.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `categories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)")
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_categories_name` ON `categories` (`name`)")

        connection.execSQL(
            "CREATE TABLE `shopping_items_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`listId` INTEGER NOT NULL, `name` TEXT NOT NULL, `quantity` INTEGER NOT NULL, " +
                "`unit` TEXT NOT NULL, `isChecked` INTEGER NOT NULL, `categoryId` INTEGER, " +
                "FOREIGN KEY(`listId`) REFERENCES `shopping_lists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )"
        )
        connection.execSQL(
            "INSERT INTO `shopping_items_new` (`id`, `listId`, `name`, `quantity`, `unit`, `isChecked`, `categoryId`) " +
                "SELECT `id`, `listId`, `name`, `quantity`, `unit`, `isChecked`, NULL FROM `shopping_items`"
        )
        connection.execSQL("DROP TABLE `shopping_items`")
        connection.execSQL("ALTER TABLE `shopping_items_new` RENAME TO `shopping_items`")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_shopping_items_listId` ON `shopping_items` (`listId`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_shopping_items_categoryId` ON `shopping_items` (`categoryId`)")
    }
}

/**
 * v3 -> v4: items stop belonging to a single list. shopping_items is split into `items`
 * (name, unit, category) and `list_items` (which lists an item is in, with quantity and bought
 * state per list). Every existing item keeps its id and stays in its list.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `unit` TEXT NOT NULL, `categoryId` INTEGER, " +
                "FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )"
        )
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_items_categoryId` ON `items` (`categoryId`)")
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `list_items` (`listId` INTEGER NOT NULL, `itemId` INTEGER NOT NULL, " +
                "`quantity` INTEGER NOT NULL, `isChecked` INTEGER NOT NULL, PRIMARY KEY(`listId`, `itemId`), " +
                "FOREIGN KEY(`listId`) REFERENCES `shopping_lists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`itemId`) REFERENCES `items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_list_items_itemId` ON `list_items` (`itemId`)")

        connection.execSQL(
            "INSERT INTO `items` (`id`, `name`, `unit`, `categoryId`) " +
                "SELECT `id`, `name`, `unit`, `categoryId` FROM `shopping_items`"
        )
        connection.execSQL(
            "INSERT INTO `list_items` (`listId`, `itemId`, `quantity`, `isChecked`) " +
                "SELECT `listId`, `id`, `quantity`, `isChecked` FROM `shopping_items`"
        )
        connection.execSQL("DROP TABLE `shopping_items`")
    }
}

/** v4 -> v5: adds supermarkets and which items each one has. Existing items start in no supermarket. */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `supermarkets` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)")
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `supermarket_items` (`supermarketId` INTEGER NOT NULL, `itemId` INTEGER NOT NULL, " +
                "PRIMARY KEY(`supermarketId`, `itemId`), " +
                "FOREIGN KEY(`supermarketId`) REFERENCES `supermarkets`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`itemId`) REFERENCES `items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_supermarket_items_itemId` ON `supermarket_items` (`itemId`)")
    }
}

/** v5 -> v6: adds the record of every time an item was bought. Existing items start with no records. */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `purchases` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`itemId` INTEGER NOT NULL, `listId` INTEGER, `purchasedAt` INTEGER NOT NULL, " +
                "FOREIGN KEY(`itemId`) REFERENCES `items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`listId`) REFERENCES `shopping_lists`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )"
        )
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_purchases_itemId` ON `purchases` (`itemId`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_purchases_listId` ON `purchases` (`listId`)")
    }
}

/**
 * v6 -> v7: items get their creation date. When existing items were created isn't known, so they
 * all get the migration time; their ids still keep the order in which they were created.
 */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `items` ADD COLUMN `createdAt` INTEGER NOT NULL DEFAULT 0")
        connection.execSQL("UPDATE `items` SET `createdAt` = CAST(strftime('%s', 'now') AS INTEGER) * 1000")
    }
}

/**
 * v7 -> v8: adds recipes, the items each recipe needs and the weekly diet (which recipes are
 * planned for each meal of each day). Existing data is left as it is.
 */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `recipes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `instructions` TEXT NOT NULL, `prepMinutes` INTEGER, `createdAt` INTEGER NOT NULL)"
        )
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `recipe_ingredients` (`recipeId` INTEGER NOT NULL, `itemId` INTEGER NOT NULL, " +
                "`quantity` INTEGER NOT NULL, PRIMARY KEY(`recipeId`, `itemId`), " +
                "FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`itemId`) REFERENCES `items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_recipe_ingredients_itemId` ON `recipe_ingredients` (`itemId`)")
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `meal_plan` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`date` INTEGER NOT NULL, `meal` TEXT NOT NULL, `recipeId` INTEGER NOT NULL, " +
                "FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_meal_plan_recipeId` ON `meal_plan` (`recipeId`)")
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_meal_plan_date_meal_recipeId` ON `meal_plan` (`date`, `meal`, `recipeId`)"
        )
    }
}

/** v8 -> v9: recipes can be repeated on a day of every week, and skipped on some days. */
val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `meal_plan_recurring` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`dayOfWeek` INTEGER NOT NULL, `meal` TEXT NOT NULL, `recipeId` INTEGER NOT NULL, " +
                "`startDate` INTEGER NOT NULL, `endDate` INTEGER, " +
                "FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_meal_plan_recurring_recipeId` ON `meal_plan_recurring` (`recipeId`)")
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `meal_plan_recurring_skips` (`recurringId` INTEGER NOT NULL, `date` INTEGER NOT NULL, " +
                "PRIMARY KEY(`recurringId`, `date`), " +
                "FOREIGN KEY(`recurringId`) REFERENCES `meal_plan_recurring`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
    }
}

/** v9 -> v10: a recipe can have the shopping list made for it. Existing recipes start without one. */
val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `recipe_lists` (`recipeId` INTEGER NOT NULL, `listId` INTEGER NOT NULL, " +
                "PRIMARY KEY(`recipeId`), " +
                "FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`listId`) REFERENCES `shopping_lists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_recipe_lists_listId` ON `recipe_lists` (`listId`)")
    }
}

/**
 * v10 -> v11: the `items` table is renamed to `products`. SQLite rewrites the foreign keys of the
 * tables that point to it; the index keeps its old name, so it is recreated under the new one.
 */
val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `items` RENAME TO `products`")
        connection.execSQL("DROP INDEX IF EXISTS `index_items_categoryId`")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_products_categoryId` ON `products` (`categoryId`)")
    }
}

/**
 * v11 -> v12: an item can be linked to an Open Food Facts product, whose barcode, name, brand and
 * nutrition values per 100 g are kept in new `products` columns. Existing items start unlinked.
 */
val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(connection: SQLiteConnection) {
        addNutritionColumns(connection, "products")
    }
}

/**
 * v12 -> v13: an item can also be linked to a different Open Food Facts product in each supermarket
 * where it is sold, with the same columns in `supermarket_items`. Existing links start unlinked.
 */
val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(connection: SQLiteConnection) {
        addNutritionColumns(connection, "supermarket_items")
    }
}

/**
 * v13 -> v14: a recipe says how many people its ingredients are for. Existing recipes are taken
 * to be for 2, as [com.example.listadelacompra.domain.model.DEFAULT_SERVINGS].
 */
val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `recipes` ADD COLUMN `servings` INTEGER NOT NULL DEFAULT 2")
    }
}

/**
 * v14 -> v15: an item can have a price in each supermarket where it is sold, typed by the user or
 * taken from Open Prices, kept in new `supermarket_items` columns. Existing links start without one.
 */
val MIGRATION_14_15 = object : Migration(14, 15) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `supermarket_items` ADD COLUMN `price` REAL")
        connection.execSQL("ALTER TABLE `supermarket_items` ADD COLUMN `priceGrams` REAL")
        connection.execSQL("ALTER TABLE `supermarket_items` ADD COLUMN `priceDate` INTEGER")
    }
}

/**
 * v15 -> v16: an item can be linked in each supermarket to an EasyCompra product, which keeps its
 * price and product there up to date; new `supermarket_items` columns keep the link and whether
 * the price and product came from it. Existing rows start unlinked, their prices taken as the user's.
 */
val MIGRATION_15_16 = object : Migration(15, 16) {
    override fun migrate(connection: SQLiteConnection) {
        listOf("storeChain", "storeProductId", "storeProductName").forEach {
            connection.execSQL("ALTER TABLE `supermarket_items` ADD COLUMN `$it` TEXT")
        }
        connection.execSQL("ALTER TABLE `supermarket_items` ADD COLUMN `priceFromStore` INTEGER NOT NULL DEFAULT 0")
        connection.execSQL("ALTER TABLE `supermarket_items` ADD COLUMN `nutritionFromStore` INTEGER NOT NULL DEFAULT 0")
    }
}

/** The columns of [com.example.listadelacompra.data.local.entity.NutritionColumns], all nullable. */
private fun addNutritionColumns(connection: SQLiteConnection, table: String) {
    listOf("offCode", "offName", "offBrand").forEach {
        connection.execSQL("ALTER TABLE `$table` ADD COLUMN `$it` TEXT")
    }
    listOf("energyKcal", "fat", "saturatedFat", "carbohydrates", "sugars", "fiber", "proteins", "salt").forEach {
        connection.execSQL("ALTER TABLE `$table` ADD COLUMN `$it` REAL")
    }
}
