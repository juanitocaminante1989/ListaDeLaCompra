package com.example.listadelacompra.presentation.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Bottom sheet with a single text field, for creating or renaming something by name. */
@Composable
fun TextFieldSheet(
    title: String,
    label: String,
    confirmLabel: String,
    initialValue: String = "",
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(initialValue) }
    val colors = MaterialTheme.colorScheme

    AppSheet(title = title, onDismiss = onDismiss) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(label) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceContainerLowest,
                unfocusedContainerColor = colors.surfaceContainerLowest
            ),
            modifier = Modifier.fillMaxWidth()
        )
        SheetButtons(
            confirmLabel = confirmLabel,
            onConfirm = { onConfirm(text.trim()) },
            onDismiss = onDismiss,
            confirmEnabled = text.isNotBlank()
        )
    }
}
