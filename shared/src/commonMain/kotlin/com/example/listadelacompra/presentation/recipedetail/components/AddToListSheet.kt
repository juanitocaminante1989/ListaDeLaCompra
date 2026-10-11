package com.example.listadelacompra.presentation.recipedetail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import com.example.listadelacompra.domain.model.RecipeIngredient
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.presentation.common.AppSheet
import com.example.listadelacompra.presentation.common.FilterChipRow
import com.example.listadelacompra.presentation.common.FilterOptionChip
import com.example.listadelacompra.presentation.common.ListRow
import com.example.listadelacompra.presentation.common.SheetButtons
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.detail.components.RoundCheck
import com.example.listadelacompra.presentation.detail.components.quantityPluralsRes
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Adds the ingredients of a recipe to one of [lists], starting with [initialListId]. Only the
 * ingredients the chosen list doesn't have ([missingIn]) are offered, all of them checked; the
 * rest are summarised. [onConfirm] gets the list and the checked item ids.
 */
@Composable
fun AddToListSheet(
    recipeName: String,
    ingredients: List<RecipeIngredient>,
    lists: List<ShoppingList>,
    initialListId: Long,
    missingIn: (Long) -> List<RecipeIngredient>,
    onConfirm: (Long, Set<Long>) -> Unit,
    onDismiss: () -> Unit
) {
    var listId by remember { mutableStateOf(initialListId) }
    // Unchecked rather than checked items are kept, so a newly chosen list starts with all checked.
    var unchecked by remember { mutableStateOf(emptySet<Long>()) }
    val colors = MaterialTheme.colorScheme
    val list = lists.firstOrNull { it.id == listId } ?: lists.first()
    val missing = missingIn(list.id)
    val selected = missing.map { it.itemId }.filterNot { it in unchecked }.toSet()
    val present = ingredients.filter { ingredient -> missing.none { it.itemId == ingredient.itemId } }

    AppSheet(
        title = stringResource(Res.string.add_to_list_title),
        onDismiss = onDismiss,
        buttons = {
            SheetButtons(
                confirmLabel = pluralStringResource(Res.plurals.add_items_action, selected.size, selected.size),
                onConfirm = { onConfirm(list.id, selected) },
                onDismiss = onDismiss,
                confirmEnabled = selected.isNotEmpty()
            )
        }
    ) {
        Text(
            text = stringResource(Res.string.add_to_list_subtitle, recipeName),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.shopping_list_label), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
            FilterChipRow(horizontalPadding = 0.dp) {
                lists.forEach { option ->
                    FilterOptionChip(option.name, option.id == list.id, count = missingIn(option.id).size) {
                        listId = option.id
                        unchecked = emptySet()
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(Res.string.missing_in_list, list.name),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceVariant
            )
            if (missing.isEmpty()) {
                Text(stringResource(Res.string.nothing_missing_in_list), style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
            } else {
                Column {
                    missing.forEachIndexed { index, ingredient ->
                        val checked = ingredient.itemId in selected
                        ListRow(
                            title = ingredient.name,
                            shape = cardShape(index, missing.size),
                            showDivider = index > 0,
                            onClick = { unchecked = if (checked) unchecked + ingredient.itemId else unchecked - ingredient.itemId },
                            onClickRole = Role.Checkbox,
                            meta = pluralStringResource(ingredient.unit.quantityPluralsRes(), ingredient.quantity, ingredient.quantity),
                            leading = { RoundCheck(checked = checked, onCheckedChange = null) }
                        )
                    }
                }
            }
        }

        if (present.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(Res.string.already_in_list_or_bought, present.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant
                )
                Surface(shape = RoundedCornerShape(16.dp), color = colors.surfaceContainer) {
                    Text(
                        text = present.joinToString(", ") { it.name },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}
