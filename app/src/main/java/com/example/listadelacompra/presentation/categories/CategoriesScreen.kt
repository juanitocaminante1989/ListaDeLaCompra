package com.example.listadelacompra.presentation.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.R
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.presentation.categories.components.CategoryRow
import com.example.listadelacompra.presentation.common.BackButton
import com.example.listadelacompra.presentation.common.ConfirmDialog
import com.example.listadelacompra.presentation.common.ScreenTitle
import com.example.listadelacompra.presentation.common.TextFieldSheet
import com.example.listadelacompra.presentation.common.cardShape
import org.koin.androidx.compose.koinViewModel

private sealed interface CategoryDialogState {
    data object None : CategoryDialogState
    data object Create : CategoryDialogState
    data class Edit(val category: Category) : CategoryDialogState
    data class ConfirmDelete(val category: Category) : CategoryDialogState
}

@Composable
fun CategoriesScreen(
    onBackClick: () -> Unit,
    viewModel: CategoriesViewModel = koinViewModel()
) {
    val categories by viewModel.categories.collectAsState()
    var dialogState by remember { mutableStateOf<CategoryDialogState>(CategoryDialogState.None) }
    val colors = MaterialTheme.colorScheme

    Scaffold(
        containerColor = colors.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { dialogState = CategoryDialogState.Create },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.create_category_title)) },
                containerColor = colors.inverseSurface,
                contentColor = colors.inverseOnSurface
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                BackButton(onBackClick)
                ScreenTitle(
                    title = stringResource(R.string.categories_title),
                    subtitle = pluralStringResource(R.plurals.category_count, categories.size, categories.size)
                )
            }
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(categories, key = { _, entry -> entry.category.id }) { index, entry ->
                    CategoryRow(
                        entry = entry,
                        onEditClick = { dialogState = CategoryDialogState.Edit(entry.category) },
                        onDeleteClick = { dialogState = CategoryDialogState.ConfirmDelete(entry.category) },
                        shape = cardShape(index, categories.size),
                        showDivider = index > 0
                    )
                }
                if (categories.isNotEmpty()) {
                    item(key = "delete-hint") {
                        Text(
                            text = stringResource(R.string.delete_category_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 16.dp)
                        )
                    }
                }
            }
        }
    }

    when (val state = dialogState) {
        is CategoryDialogState.None -> Unit

        is CategoryDialogState.Create -> TextFieldSheet(
            title = stringResource(R.string.create_category_title),
            label = stringResource(R.string.category_name_hint),
            confirmLabel = stringResource(R.string.create),
            onConfirm = { name ->
                viewModel.create(name)
                dialogState = CategoryDialogState.None
            },
            onDismiss = { dialogState = CategoryDialogState.None }
        )

        is CategoryDialogState.Edit -> TextFieldSheet(
            title = stringResource(R.string.edit_category_title),
            label = stringResource(R.string.category_name_hint),
            confirmLabel = stringResource(R.string.accept),
            initialValue = state.category.name,
            onConfirm = { name ->
                viewModel.rename(state.category.id, name)
                dialogState = CategoryDialogState.None
            },
            onDismiss = { dialogState = CategoryDialogState.None }
        )

        is CategoryDialogState.ConfirmDelete -> ConfirmDialog(
            title = stringResource(R.string.delete_category_title),
            message = stringResource(R.string.delete_category_message, state.category.name),
            onConfirm = {
                viewModel.delete(state.category.id)
                dialogState = CategoryDialogState.None
            },
            onDismiss = { dialogState = CategoryDialogState.None }
        )
    }
}
