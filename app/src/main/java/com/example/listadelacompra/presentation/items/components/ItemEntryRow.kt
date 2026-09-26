package com.example.listadelacompra.presentation.items.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import com.example.listadelacompra.R
import com.example.listadelacompra.presentation.detail.components.quantityPluralsRes
import com.example.listadelacompra.presentation.items.ItemEntry

@Composable
fun ItemEntryRow(
    entry: ItemEntry,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val item = entry.item
    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        headlineContent = {
            Text(
                text = item.name,
                textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None
            )
        },
        supportingContent = {
            Column {
                Text(pluralStringResource(item.unit.quantityPluralsRes(), item.quantity, item.quantity))
                Text(stringResource(R.string.item_list_label, entry.listName))
                Text(
                    stringResource(
                        R.string.item_category_label,
                        entry.categoryName ?: stringResource(R.string.category_none)
                    )
                )
            }
        },
        trailingContent = {
            IconButton(onClick = onDeleteClick) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete))
            }
        }
    )
    HorizontalDivider()
}
