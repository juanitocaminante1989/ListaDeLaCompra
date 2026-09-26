package com.example.listadelacompra.presentation.detail.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.R
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.ui.theme.DisplayFontFamily

/** Bottom sheet to create or edit an item: name, quantity stepper, unit and category chips. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ItemSheet(
    title: String,
    initialName: String = "",
    initialQuantity: String = "1",
    initialUnit: ItemUnit = ItemUnit.UNITS,
    categories: List<Category> = emptyList(),
    initialCategoryId: Long? = null,
    onConfirm: (name: String, quantity: Int, unit: ItemUnit, categoryId: Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var quantityText by remember { mutableStateOf(initialQuantity) }
    var unit by remember { mutableStateOf(initialUnit) }
    var categoryId by remember { mutableStateOf(initialCategoryId) }

    val quantity = quantityText.toIntOrNull()
    val isValid = name.isNotBlank() && quantity != null && quantity > 0
    val colors = MaterialTheme.colorScheme

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = title,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 26.sp
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.item_name_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surfaceContainerLowest,
                    unfocusedContainerColor = colors.surfaceContainerLowest
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Section(stringResource(R.string.item_quantity_hint)) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = colors.surfaceContainerLowest,
                    border = BorderStroke(1.dp, colors.outlineVariant)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(3.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = { quantityText = ((quantity ?: 1) - 1).coerceAtLeast(1).toString() },
                            enabled = (quantity ?: 0) > 1
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.decrease_quantity))
                        }
                        OutlinedTextField(
                            value = quantityText,
                            onValueChange = { input -> if (input.all { it.isDigit() }) quantityText = input },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.surfaceContainerLowest,
                                unfocusedBorderColor = colors.surfaceContainerLowest
                            ),
                            modifier = Modifier.width(80.dp)
                        )
                        FilledIconButton(onClick = { quantityText = ((quantity ?: 0) + 1).toString() }) {
                            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.increase_quantity))
                        }
                    }
                }
            }

            Section(stringResource(R.string.item_unit_hint)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ItemUnit.entries.forEach { option ->
                        FilterChip(
                            selected = unit == option,
                            onClick = { unit = option },
                            label = { Text(stringResource(option.labelRes())) },
                            shape = RoundedCornerShape(20.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.primary,
                                selectedLabelColor = colors.onPrimary
                            ),
                            modifier = Modifier.height(40.dp)
                        )
                    }
                }
            }

            Section(stringResource(R.string.item_category_hint)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CategoryChip(stringResource(R.string.category_none), categoryId == null) { categoryId = null }
                    categories.forEach { category ->
                        CategoryChip(category.name, categoryId == category.id) { categoryId = category.id }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) { Text(stringResource(R.string.cancel)) }
                Button(
                    onClick = { onConfirm(name.trim(), quantity ?: 0, unit, categoryId) },
                    enabled = isValid,
                    modifier = Modifier
                        .weight(2f)
                        .height(52.dp)
                ) { Text(stringResource(R.string.accept)) }
            }
        }
    }
}

@Composable
private fun Section(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        content()
    }
}

@Composable
private fun CategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.height(40.dp)
    )
}
