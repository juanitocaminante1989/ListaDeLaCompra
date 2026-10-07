package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.backup.BackupCategory
import com.example.listadelacompra.data.backup.BackupItem
import com.example.listadelacompra.data.backup.BackupList
import com.example.listadelacompra.data.backup.BackupListItem
import com.example.listadelacompra.data.backup.BackupPurchase
import com.example.listadelacompra.data.backup.BackupSupermarket
import com.example.listadelacompra.data.backup.BackupSupermarketItem
import com.example.listadelacompra.data.local.entity.CategoryEntity
import com.example.listadelacompra.data.local.entity.ItemEntity
import com.example.listadelacompra.data.local.entity.ListItemEntity
import com.example.listadelacompra.data.local.entity.PurchaseEntity
import com.example.listadelacompra.data.local.entity.ShoppingListEntity
import com.example.listadelacompra.data.local.entity.SupermarketEntity
import com.example.listadelacompra.data.local.entity.SupermarketItemEntity
import com.example.listadelacompra.domain.model.ItemUnit

fun ShoppingListEntity.toBackup() = BackupList(id, name, createdAt)
fun BackupList.toEntity() = ShoppingListEntity(id, name, createdAt)

fun CategoryEntity.toBackup() = BackupCategory(id, name)
fun BackupCategory.toEntity() = CategoryEntity(id, name)

fun ItemEntity.toBackup() = BackupItem(id, name, unit.name, categoryId, createdAt)
/**
 * Items from files without creation date get [fallbackCreatedAt].
 * Throws [IllegalArgumentException] if [BackupItem.unit] isn't a known unit.
 */
fun BackupItem.toEntity(fallbackCreatedAt: Long) =
    ItemEntity(id, name, ItemUnit.valueOf(unit), categoryId, createdAt ?: fallbackCreatedAt)

fun ListItemEntity.toBackup() = BackupListItem(listId, itemId, quantity, isChecked)
fun BackupListItem.toEntity() = ListItemEntity(listId, itemId, quantity, isChecked)

fun SupermarketEntity.toBackup() = BackupSupermarket(id, name)
fun BackupSupermarket.toEntity() = SupermarketEntity(id, name)

fun SupermarketItemEntity.toBackup() = BackupSupermarketItem(supermarketId, itemId)
fun BackupSupermarketItem.toEntity() = SupermarketItemEntity(supermarketId, itemId)

fun PurchaseEntity.toBackup() = BackupPurchase(id, itemId, listId, purchasedAt)
fun BackupPurchase.toEntity() = PurchaseEntity(id, itemId, listId, purchasedAt)
