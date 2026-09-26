package com.example.listadelacompra.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** v1 -> v2: items get a unit; existing items become "units", which is what they implicitly were. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE shopping_items ADD COLUMN unit TEXT NOT NULL DEFAULT 'UNITS'")
    }
}

/**
 * v2 -> v3: adds the categories table and a nullable shopping_items.categoryId.
 * Existing items keep all their data and get categoryId = NULL ("no category").
 * The items table is rebuilt because Room validates the foreign key to categories,
 * which ALTER TABLE cannot add cleanly.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `categories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_categories_name` ON `categories` (`name`)")

        db.execSQL(
            "CREATE TABLE `shopping_items_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`listId` INTEGER NOT NULL, `name` TEXT NOT NULL, `quantity` INTEGER NOT NULL, " +
                "`unit` TEXT NOT NULL, `isChecked` INTEGER NOT NULL, `categoryId` INTEGER, " +
                "FOREIGN KEY(`listId`) REFERENCES `shopping_lists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )"
        )
        db.execSQL(
            "INSERT INTO `shopping_items_new` (`id`, `listId`, `name`, `quantity`, `unit`, `isChecked`, `categoryId`) " +
                "SELECT `id`, `listId`, `name`, `quantity`, `unit`, `isChecked`, NULL FROM `shopping_items`"
        )
        db.execSQL("DROP TABLE `shopping_items`")
        db.execSQL("ALTER TABLE `shopping_items_new` RENAME TO `shopping_items`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_shopping_items_listId` ON `shopping_items` (`listId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_shopping_items_categoryId` ON `shopping_items` (`categoryId`)")
    }
}
