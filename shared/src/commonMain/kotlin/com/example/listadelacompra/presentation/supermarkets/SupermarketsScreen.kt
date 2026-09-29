package com.example.listadelacompra.presentation.supermarkets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.resources.*
import com.example.listadelacompra.domain.model.Supermarket
import com.example.listadelacompra.presentation.common.BackButton
import com.example.listadelacompra.presentation.common.ConfirmSheet
import com.example.listadelacompra.presentation.common.ScreenTitle
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.supermarkets.components.SupermarketRow
import com.example.listadelacompra.presentation.supermarkets.components.SupermarketSheet
import org.koin.compose.viewmodel.koinViewModel

private sealed interface SupermarketDialogState {
    data object None : SupermarketDialogState
    data object Create : SupermarketDialogState
    data class Edit(val supermarket: Supermarket) : SupermarketDialogState
    data class ConfirmDelete(val supermarket: Supermarket) : SupermarketDialogState
}

@Composable
fun SupermarketsScreen(
    onBackClick: () -> Unit,
    viewModel: SupermarketsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val supermarkets = uiState.supermarkets
    var dialogState by remember { mutableStateOf<SupermarketDialogState>(SupermarketDialogState.None) }
    val colors = MaterialTheme.colorScheme

    Scaffold(
        containerColor = colors.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { dialogState = SupermarketDialogState.Create },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(Res.string.create_supermarket_title)) },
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
                    title = stringResource(Res.string.supermarkets_title),
                    subtitle = pluralStringResource(Res.plurals.supermarket_count, supermarkets.size, supermarkets.size)
                )
            }
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (supermarkets.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            text = stringResource(Res.string.no_supermarkets_yet),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp, horizontal = 8.dp)
                        )
                    }
                }
                itemsIndexed(supermarkets, key = { _, supermarket -> supermarket.id }) { index, supermarket ->
                    SupermarketRow(
                        supermarket = supermarket,
                        onEditClick = { dialogState = SupermarketDialogState.Edit(supermarket) },
                        onDeleteClick = { dialogState = SupermarketDialogState.ConfirmDelete(supermarket) },
                        shape = cardShape(index, supermarkets.size),
                        showDivider = index > 0
                    )
                }
            }
        }
    }

    when (val state = dialogState) {
        is SupermarketDialogState.None -> Unit

        is SupermarketDialogState.Create -> SupermarketSheet(
            title = stringResource(Res.string.create_supermarket_title),
            confirmLabel = stringResource(Res.string.create),
            items = uiState.items,
            onConfirm = { name, itemIds ->
                viewModel.create(name, itemIds)
                dialogState = SupermarketDialogState.None
            },
            onDismiss = { dialogState = SupermarketDialogState.None }
        )

        is SupermarketDialogState.Edit -> SupermarketSheet(
            title = stringResource(Res.string.edit_supermarket_title),
            confirmLabel = stringResource(Res.string.accept),
            items = uiState.items,
            initialName = state.supermarket.name,
            initialItemIds = state.supermarket.itemIds,
            onConfirm = { name, itemIds ->
                viewModel.update(state.supermarket.id, name, itemIds)
                dialogState = SupermarketDialogState.None
            },
            onDismiss = { dialogState = SupermarketDialogState.None }
        )

        is SupermarketDialogState.ConfirmDelete -> ConfirmSheet(
            title = stringResource(Res.string.delete_supermarket_title),
            message = stringResource(Res.string.delete_supermarket_message, state.supermarket.name),
            onConfirm = {
                viewModel.delete(state.supermarket.id)
                dialogState = SupermarketDialogState.None
            },
            onDismiss = { dialogState = SupermarketDialogState.None }
        )
    }
}
