package com.example.listadelacompra.presentation.items.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.presentation.detail.components.labelRes
import com.example.listadelacompra.presentation.items.ItemEntry
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.stringResource

private val ButtonShape = RoundedCornerShape(12.dp)

/**
 * An item of the items screen as a tile: its name, unit and lists. The corner button adds it to a
 * list, or shows it already is in one. Tapping the tile edits it; ⋮ also offers to delete it.
 */
@Composable
fun ItemTile(
    entry: ItemEntry,
    lists: List<ShoppingList>,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onAddToList: (listId: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val item = entry.item
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainerLowest,
        modifier = modifier.heightIn(min = 116.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(start = 14.dp, top = 6.dp, end = 4.dp, bottom = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = item.name,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 8.dp)
                )
                TileMenu(onEditClick = onClick, onDeleteClick = onDeleteClick)
            }
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 10.dp, end = 6.dp)) {
                Text(
                    text = listOf(stringResource(item.unit.labelRes()))
                        .plus(entry.listNames)
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (entry.listNames.isNotEmpty()) {
                    val description = stringResource(Res.string.item_in_lists, item.name)
                    Surface(
                        shape = ButtonShape,
                        color = colors.primary,
                        contentColor = colors.onPrimary,
                        modifier = Modifier
                            .size(36.dp)
                            .semantics { contentDescription = description }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                } else if (lists.isNotEmpty()) {
                    AddToListButton(item.name, lists, onAddToList)
                }
            }
        }
    }
}

/** "+" that adds the item to the only list there is, or asks which one when there are several. */
@Composable
private fun AddToListButton(itemName: String, lists: List<ShoppingList>, onAddToList: (Long) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Box {
        IconButton(
            onClick = { if (lists.size == 1) onAddToList(lists.single().id) else expanded = true },
            shape = ButtonShape,
            colors = IconButtonDefaults.iconButtonColors(containerColor = colors.surfaceContainerHighest, contentColor = colors.onSurface),
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                Icons.Filled.Add,
                contentDescription = stringResource(Res.string.add_item_to_a_list, itemName),
                modifier = Modifier.size(20.dp)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            lists.forEach { list ->
                DropdownMenuItem(
                    text = { Text(list.name) },
                    onClick = {
                        expanded = false
                        onAddToList(list.id)
                    }
                )
            }
        }
    }
}

@Composable
private fun TileMenu(onEditClick: () -> Unit, onDeleteClick: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                Icons.Filled.MoreVert,
                contentDescription = stringResource(Res.string.more_options),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.modify)) },
                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                onClick = {
                    expanded = false
                    onEditClick()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.eliminate)) },
                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                onClick = {
                    expanded = false
                    onDeleteClick()
                }
            )
        }
    }
}
