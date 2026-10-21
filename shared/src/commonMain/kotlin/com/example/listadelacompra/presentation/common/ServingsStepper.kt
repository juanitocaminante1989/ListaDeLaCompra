package com.example.listadelacompra.presentation.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.domain.model.MAX_SERVINGS
import com.example.listadelacompra.domain.recipe.validServings
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * How many people a recipe is for: a field to type it in between a − and a + that change it by
 * one. [onChange] only gets numbers from 1 to [MAX_SERVINGS]; a field left empty goes back to
 * [servings] when it loses focus.
 */
@Composable
fun ServingsStepper(servings: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    var text by remember(servings) { mutableStateOf(servings.toString()) }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Outlined.Group, contentDescription = null, tint = colors.onSurfaceVariant)
        Text(
            text = stringResource(Res.string.servings_label),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surfaceContainerLowest,
            border = BorderStroke(1.dp, colors.outlineVariant)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(3.dp)) {
                FilledTonalIconButton(onClick = { onChange(servings - 1) }, enabled = servings > 1) {
                    Icon(Icons.Filled.Remove, contentDescription = stringResource(Res.string.decrease_servings))
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() } && input.length <= 2) {
                            text = input
                            input.toIntOrNull()?.takeIf { it > 0 }?.let { onChange(validServings(it)) }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.surfaceContainerLowest,
                        unfocusedBorderColor = colors.surfaceContainerLowest
                    ),
                    modifier = Modifier
                        .width(72.dp)
                        .onFocusChanged { if (!it.isFocused) text = servings.toString() }
                )
                FilledIconButton(onClick = { onChange(servings + 1) }, enabled = servings < MAX_SERVINGS) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(Res.string.increase_servings))
                }
            }
        }
    }
}
