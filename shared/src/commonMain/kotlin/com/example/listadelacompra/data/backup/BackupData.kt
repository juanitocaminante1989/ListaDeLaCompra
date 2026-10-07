package com.example.listadelacompra.data.backup

import kotlinx.serialization.Serializable

/**
 * Contents of an export file: every table with its ids, so the relations between rows survive.
 * Kept apart from the Room entities so the file format doesn't change with the database schema;
 * bump [CURRENT_VERSION] when it has to.
 */
@Serializable
data class BackupData(
    val version: Int = CURRENT_VERSION,
    val exportedAt: Long,
    val lists: List<BackupList> = emptyList(),
    val categories: List<BackupCategory> = emptyList(),
    val items: List<BackupItem> = emptyList(),
    val listItems: List<BackupListItem> = emptyList(),
    val supermarkets: List<BackupSupermarket> = emptyList(),
    val supermarketItems: List<BackupSupermarketItem> = emptyList(),
    val purchases: List<BackupPurchase> = emptyList()
) {
    companion object {
        const val CURRENT_VERSION = 1
    }
}

@Serializable
data class BackupList(val id: Long, val name: String, val createdAt: Long)

@Serializable
data class BackupCategory(val id: Long, val name: String)

/**
 * [unit] is the name of an [com.example.listadelacompra.domain.model.ItemUnit]. [createdAt] is
 * missing in files exported before items had a creation date.
 */
@Serializable
data class BackupItem(
    val id: Long,
    val name: String,
    val unit: String,
    val categoryId: Long? = null,
    val createdAt: Long? = null
)

@Serializable
data class BackupListItem(val listId: Long, val itemId: Long, val quantity: Int, val isChecked: Boolean)

@Serializable
data class BackupSupermarket(val id: Long, val name: String)

@Serializable
data class BackupSupermarketItem(val supermarketId: Long, val itemId: Long)

@Serializable
data class BackupPurchase(val id: Long, val itemId: Long, val listId: Long? = null, val purchasedAt: Long)
