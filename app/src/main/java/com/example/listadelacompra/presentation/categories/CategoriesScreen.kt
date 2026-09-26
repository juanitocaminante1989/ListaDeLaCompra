package com.example.listadelacompra.presentation.categories

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.listadelacompra.R
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.presentation.categories.components.CategoryRow
import com.example.listadelacompra.presentation.common.ConfirmDialog
import com.example.listadelacompra.presentation.common.TextFieldDialog
import org.koin.androidx.compose.koinViewModel

private sealed interface CategoryDialogState {
    data object None : CategoryDialogState
    data object Create : CategoryDialogState
    data class Edit(val category: Category) : CategoryDialogState
    data class ConfirmDelete(val category: Category) : CategoryDialogState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    onBackClick: () -> Unit,
    viewModel: CategoriesViewModel = koinViewModel()
) {
    val categories by viewModel.categories.collectAsState()
    var dialogState by remember { mutableStateOf<CategoryDialogState>(CategoryDialogState.None) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.categories_title)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { dialogState = CategoryDialogState.Create }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.create))
            }
        }
    ) { innerPadding ->
        LazyColumn(modifier = Modifier.padding(innerPadding)) {
            items(categories, key = { it.id }) { category ->
                CategoryRow(
                    category = category,
                    onEditClick = { dialogState = CategoryDialogState.Edit(category) },
                    onDeleteClick = { dialogState = CategoryDialogState.ConfirmDelete(category) }
                )
            }
        }
    }

    when (val state = dialogState) {
        is CategoryDialogState.None -> Unit

        is CategoryDialogState.Create -> TextFieldDialog(
            title = stringResource(R.string.create_category_title),
            label = stringResource(R.string.category_name_hint),
            onConfirm = { name ->
                viewModel.create(name)
                dialogState = CategoryDialogState.None
            },
            onDismiss = { dialogState = CategoryDialogState.None }
        )

        is CategoryDialogState.Edit -> TextFieldDialog(
            title = stringResource(R.string.edit_category_title),
            label = stringResource(R.string.category_name_hint),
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
