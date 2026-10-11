package com.example.listadelacompra.presentation.recipedetail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.domain.recipe.IngredientStatus
import com.example.listadelacompra.presentation.common.AppSheet
import com.example.listadelacompra.presentation.common.SheetButtons
import com.example.listadelacompra.presentation.common.StatusChip
import com.example.listadelacompra.presentation.detail.components.quantityPluralsRes
import com.example.listadelacompra.presentation.recipedetail.IngredientLine
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * An ingredient and its status in the list [listName], to mark it as bought or not there. One
 * the list doesn't have yet is added to it already bought. [onConfirm] gets whether it is bought.
 */
@Composable
fun IngredientSheet(
    line: IngredientLine,
    listName: String,
    onConfirm: (bought: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val ingredient = line.ingredient
    val bought = line.status == IngredientStatus.BOUGHT
    val colors = MaterialTheme.colorScheme

    AppSheet(
        title = ingredient.name,
        onDismiss = onDismiss,
        buttons = {
            SheetButtons(
                confirmLabel = stringResource(if (bought) Res.string.mark_as_not_bought else Res.string.mark_as_bought),
                onConfirm = { onConfirm(!bought) },
                onDismiss = onDismiss
            )
        }
    ) {
        Text(
            text = pluralStringResource(ingredient.unit.quantityPluralsRes(), ingredient.quantity, ingredient.quantity),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(Res.string.status_in_list_label, listName),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            StatusChip(line.status)
        }
        if (line.status == IngredientStatus.MISSING) {
            Text(
                text = stringResource(Res.string.missing_will_be_added_bought, listName),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }
    }
}
