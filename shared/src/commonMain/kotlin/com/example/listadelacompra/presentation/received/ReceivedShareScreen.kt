package com.example.listadelacompra.presentation.received

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.domain.model.ReceivedShare
import com.example.listadelacompra.domain.model.SharedContent
import com.example.listadelacompra.domain.model.SharedList
import com.example.listadelacompra.domain.model.SharedRecipe
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.presentation.common.BackButton
import com.example.listadelacompra.presentation.common.ListRow
import com.example.listadelacompra.presentation.common.ListSelector
import com.example.listadelacompra.presentation.common.RowIcon
import com.example.listadelacompra.presentation.common.SectionLabel
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.detail.components.quantityPluralsRes
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val ScreenPadding = 20.dp

/** Stands for "a new list" among the lists a received list can be added to. */
private const val NEW_LIST_ID = -1L

/**
 * A list or a recipe received from someone else, opened from outside the app: what it holds and
 * the button to add it. [onDone] opens where it was added; going back leaves it out.
 */
@Composable
fun ReceivedShareScreen(
    onBackClick: () -> Unit,
    onDone: (ReceivedShareResult) -> Unit,
    viewModel: ReceivedShareViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val result by viewModel.result.collectAsState()
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(result) {
        result?.let(onDone)
    }
    // Nothing left to show, e.g. it was handled from another screen.
    val nothingReceived = uiState.isLoaded && uiState.received == null && result == null
    LaunchedEffect(nothingReceived) {
        if (nothingReceived) onBackClick()
    }
    val goBack = {
        viewModel.dismiss()
        onBackClick()
    }

    val content = (uiState.received as? ReceivedShare.Content)?.content
    Scaffold(
        containerColor = colors.background,
        bottomBar = {
            if (content != null) {
                AddBar(content, uiState, viewModel::selectTargetList, viewModel::add)
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            item(key = "header") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BackButton(goBack)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                when (content) {
                                    is SharedList -> Res.string.received_share_list
                                    is SharedRecipe -> Res.string.received_share_recipe
                                    null -> Res.string.received_share_unreadable_title
                                }
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                        if (content != null) {
                            Text(content.name, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
            if (uiState.received is ReceivedShare.Unreadable) {
                item(key = "unreadable") {
                    Text(
                        stringResource(Res.string.received_share_unreadable_message),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            if (content != null) {
                item(key = "hint") {
                    Text(
                        stringResource(
                            if (content is SharedRecipe) Res.string.received_share_recipe_hint else Res.string.received_share_items_hint
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                receivedItems(content)
                if (content is SharedRecipe && content.instructions.isNotBlank()) {
                    item(key = "instructions") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionLabel(stringResource(Res.string.preparation_title))
                            Text(content.instructions, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }
    }
}

/** The items of what was received, as one card, with their quantity and category. */
private fun LazyListScope.receivedItems(content: SharedContent) {
    if (content.items.isEmpty()) return
    item(key = "items") {
        val colors = MaterialTheme.colorScheme
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel(
                text = stringResource(if (content is SharedRecipe) Res.string.ingredients_title else Res.string.items_title),
                trailing = content.items.size.toString()
            )
            // Without spacing, so the rows read as one card.
            Column {
                content.items.forEachIndexed { index, item ->
                    ListRow(
                        title = item.name,
                        meta = item.categoryName ?: stringResource(Res.string.category_none),
                        shape = cardShape(index, content.items.size),
                        showDivider = index > 0,
                        leading = { RowIcon(Icons.Outlined.ShoppingBasket, colors.secondaryContainer, colors.onSecondaryContainer) },
                        trailing = {
                            Text(
                                text = pluralStringResource(item.unit.quantityPluralsRes(), item.quantity, item.quantity),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                        }
                    )
                }
            }
        }
    }
}

/** Floating bar with the button to add what was received and, for a list, where to add it. */
@Composable
private fun AddBar(
    content: SharedContent,
    uiState: ReceivedShareUiState,
    onSelectList: (Long?) -> Unit,
    onAdd: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainer,
        shadowElevation = 12.dp,
        modifier = Modifier
            .navigationBarsPadding()
            .padding(start = ScreenPadding, end = ScreenPadding, bottom = 16.dp)
            .fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (content is SharedList) {
                val newList = ShoppingList(
                    id = NEW_LIST_ID,
                    name = stringResource(Res.string.received_share_new_list, content.name.trim()),
                    createdAt = 0
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(Res.string.received_share_add_to),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                    ListSelector(
                        lists = listOf(newList) + uiState.lists,
                        selected = uiState.targetList ?: newList,
                        onSelect = { id -> onSelectList(id.takeIf { it != NEW_LIST_ID }) },
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }
            Button(
                onClick = onAdd,
                enabled = !uiState.isSaving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    stringResource(if (content is SharedRecipe) Res.string.received_share_save_recipe else Res.string.received_share_add_list),
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
