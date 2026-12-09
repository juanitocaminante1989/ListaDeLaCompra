package com.example.listadelacompra.presentation.itemdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.RemoveShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import com.example.listadelacompra.presentation.common.BackButton
import com.example.listadelacompra.presentation.common.CardShape
import com.example.listadelacompra.presentation.common.ConfirmSheet
import com.example.listadelacompra.presentation.common.ProgressRing
import com.example.listadelacompra.presentation.common.SectionLabel
import com.example.listadelacompra.presentation.common.Tag
import com.example.listadelacompra.presentation.detail.components.ItemSheet
import com.example.listadelacompra.presentation.detail.components.quantityPluralsRes
import com.example.listadelacompra.presentation.itemdetail.components.NutritionCard
import com.example.listadelacompra.presentation.itemdetail.components.NutritionSearchSheet
import com.example.listadelacompra.presentation.itemdetail.components.PriceCard
import com.example.listadelacompra.presentation.itemdetail.components.PriceSheet
import com.example.listadelacompra.presentation.itemdetail.components.PurchasesSheet
import com.example.listadelacompra.presentation.itemdetail.components.productTitle
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private val ScreenPadding = 20.dp

/** The nutrition source the user picked: in general ([supermarketId] null) or in a supermarket. */
private data class NutritionSourceChoice(val supermarketId: Long?)

/** Which sheet the item detail has open, if any. */
private enum class ItemSheetState { NONE, PURCHASES, EDIT, CONFIRM_REMOVE, CONFIRM_DELETE, NUTRITION_SEARCH, CONFIRM_UNLINK_NUTRITION, PRICE }

/**
 * Detail of an item: when it is due again, which lists it is in, how often it was bought lately,
 * where it is sold, its price in each of those supermarkets and its nutrition values. The same screen opens from a list and from the items
 * tab ([listId] null).
 *
 * From a list it shows the quantity there, edits it with the item and can take the item out of
 * that list; it goes back by itself once the item leaves it. From the items tab it edits the item
 * with its supermarkets and can delete it; it goes back by itself once the item is deleted.
 */
@Composable
fun ItemDetailScreen(
    listId: Long?,
    itemId: Long,
    onBackClick: () -> Unit,
    viewModel: ItemDetailViewModel = koinViewModel(parameters = { parametersOf(listId ?: NO_LIST, itemId) })
) {
    val uiState by viewModel.uiState.collectAsState()
    val nutritionSearch by viewModel.nutritionSearch.collectAsState()
    val isLinkingNutrition by viewModel.isLinkingNutrition.collectAsState()
    val priceSearch by viewModel.priceSearch.collectAsState()
    val storeSearch by viewModel.storeSearch.collectAsState()
    // The source whose nutrition values are shown: until the user picks one, the first linked.
    var chosenSource by remember { mutableStateOf<NutritionSourceChoice?>(null) }
    val nutritionSource = uiState.nutritionSources.let { sources ->
        chosenSource?.let { choice -> sources.firstOrNull { it.supermarketId == choice.supermarketId } }
            ?: sources.firstOrNull { it.product != null }
            ?: sources.first()
    }
    var sheet by remember { mutableStateOf(ItemSheetState.NONE) }
    // While a record is being confirmed for deletion, it replaces the purchases sheet.
    var purchaseToDelete by remember { mutableStateOf<PurchaseRecord?>(null) }
    val colors = MaterialTheme.colorScheme

    val itemGone = uiState.isLoaded && uiState.item == null
    LaunchedEffect(itemGone) {
        if (itemGone) onBackClick()
    }

    Scaffold(
        containerColor = colors.background,
        bottomBar = {
            if (uiState.item != null) {
                ItemActions(
                    fromList = listId != null,
                    onRemoveClick = { sheet = ItemSheetState.CONFIRM_REMOVE },
                    onDeleteClick = { sheet = ItemSheetState.CONFIRM_DELETE },
                    onEditClick = { sheet = ItemSheetState.EDIT }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = ScreenPadding, end = ScreenPadding, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BackButton(onBackClick)
            val item = uiState.item ?: return@Column
            ForecastHeader(uiState)

            SectionLabel(stringResource(Res.string.in_your_lists), modifier = Modifier.padding(top = 8.dp))
            ListsCard(uiState.lists, viewModel::onListToggle)

            SectionLabel(
                stringResource(Res.string.purchases_last_weeks, PURCHASE_WEEKS),
                modifier = Modifier.padding(top = 8.dp)
            )
            PurchaseStrip(uiState.weeklyPurchases)
            if (uiState.purchases.isNotEmpty()) {
                TextButton(onClick = { sheet = ItemSheetState.PURCHASES }, modifier = Modifier.padding(start = 0.dp)) {
                    Text(
                        stringResource(Res.string.see_all_purchases) + " · " + uiState.purchases.size,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Text(
                    text = stringResource(Res.string.item_never_bought),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            SectionLabel(stringResource(Res.string.item_supermarkets_hint), modifier = Modifier.padding(top = 8.dp))
            SupermarketTags(uiState.supermarketNames)

            SectionLabel(stringResource(Res.string.price_section), modifier = Modifier.padding(top = 8.dp))
            PriceCard(uiState.prices) { source ->
                viewModel.onPriceSearch(source.supermarketId)
                sheet = ItemSheetState.PRICE
            }

            SectionLabel(stringResource(Res.string.nutrition_section), modifier = Modifier.padding(top = 8.dp))
            NutritionCard(
                sources = uiState.nutritionSources,
                selected = nutritionSource,
                isLinking = isLinkingNutrition,
                onSelect = { chosenSource = NutritionSourceChoice(it.supermarketId) },
                onSearchClick = { sheet = ItemSheetState.NUTRITION_SEARCH },
                onUnlinkClick = { sheet = ItemSheetState.CONFIRM_UNLINK_NUTRITION }
            )

            Text(
                text = stringResource(Res.string.item_detail_created) + " · " + formatPurchaseDate(item.createdAt),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
            )
        }
    }

    val item = uiState.item
    val pendingDelete = purchaseToDelete
    when {
        pendingDelete != null -> ConfirmSheet(
            title = stringResource(Res.string.delete_purchase_title),
            message = stringResource(Res.string.delete_purchase_message, formatPurchaseDate(pendingDelete.purchasedAt)),
            onConfirm = {
                viewModel.onDeletePurchase(pendingDelete.id)
                purchaseToDelete = null
                // Nothing left to show once the last record is gone.
                if (uiState.purchases.size <= 1) sheet = ItemSheetState.NONE
            },
            onDismiss = { purchaseToDelete = null }
        )

        item == null -> Unit

        sheet == ItemSheetState.PURCHASES && uiState.purchases.isNotEmpty() -> PurchasesSheet(
            purchases = uiState.purchases,
            onDeleteClick = { purchaseToDelete = it },
            onDismiss = { sheet = ItemSheetState.NONE }
        )

        // From the items tab there is no quantity to edit, but there are the supermarkets; its lists
        // are switched in the screen itself, so the sheet keeps them as they are.
        sheet == ItemSheetState.EDIT -> ItemSheet(
            title = stringResource(Res.string.edit_item_title),
            initialName = item.name,
            initialQuantity = (uiState.quantity ?: 1).toString(),
            initialUnit = item.unit,
            categories = uiState.categories,
            initialCategoryId = item.categoryId,
            showQuantity = uiState.quantity != null,
            initialListIds = item.listIds,
            supermarkets = if (uiState.quantity == null) uiState.supermarkets else emptyList(),
            initialSupermarketIds = item.supermarketIds,
            onConfirm = { input ->
                viewModel.onEdit(input)
                sheet = ItemSheetState.NONE
            },
            onDismiss = { sheet = ItemSheetState.NONE }
        )

        sheet == ItemSheetState.CONFIRM_DELETE -> ConfirmSheet(
            title = stringResource(Res.string.delete_item_title),
            message = stringResource(
                if (item.listIds.isEmpty()) Res.string.delete_item_message else Res.string.delete_item_in_lists_message,
                item.name
            ),
            onConfirm = {
                sheet = ItemSheetState.NONE
                viewModel.onDelete()
            },
            onDismiss = { sheet = ItemSheetState.NONE }
        )

        sheet == ItemSheetState.CONFIRM_REMOVE -> ConfirmSheet(
            title = stringResource(Res.string.remove_item_title),
            message = stringResource(Res.string.remove_item_message, item.name),
            confirmLabel = stringResource(Res.string.remove),
            onConfirm = {
                sheet = ItemSheetState.NONE
                viewModel.onRemoveFromList()
            },
            onDismiss = { sheet = ItemSheetState.NONE }
        )

        sheet == ItemSheetState.NUTRITION_SEARCH -> NutritionSearchSheet(
            initialQuery = item.name,
            state = nutritionSearch,
            sources = uiState.nutritionSources,
            initialSupermarketId = nutritionSource.supermarketId,
            onSearch = viewModel::onNutritionSearch,
            onPick = { product, supermarketId ->
                sheet = ItemSheetState.NONE
                chosenSource = NutritionSourceChoice(supermarketId)
                viewModel.onLinkNutrition(product, supermarketId)
            },
            onDismiss = {
                sheet = ItemSheetState.NONE
                viewModel.onNutritionSearchClosed()
            }
        )

        sheet == ItemSheetState.PRICE -> uiState.prices.firstOrNull { it.supermarketId == priceSearch.supermarketId }?.let { source ->
            PriceSheet(
                source = source,
                state = priceSearch,
                initialQuery = item.name,
                onSearchProducts = viewModel::onPriceProductSearch,
                onPickProduct = viewModel::onPriceProductPicked,
                onClearProduct = viewModel::onPriceProductCleared,
                onType = { amount, grams ->
                    sheet = ItemSheetState.NONE
                    viewModel.onTypePrice(source.supermarketId, amount, grams)
                },
                onPick = { price ->
                    sheet = ItemSheetState.NONE
                    viewModel.onPickPrice(source.supermarketId, price)
                },
                onRemove = {
                    sheet = ItemSheetState.NONE
                    viewModel.onRemovePrice(source.supermarketId)
                },
                storeState = storeSearch,
                onSearchStore = viewModel::onStoreSearch,
                onLinkStore = { product ->
                    sheet = ItemSheetState.NONE
                    viewModel.onLinkStoreProduct(source.supermarketId, product)
                },
                onUnlinkStore = {
                    sheet = ItemSheetState.NONE
                    viewModel.onUnlinkStoreProduct(source.supermarketId)
                },
                onDismiss = {
                    sheet = ItemSheetState.NONE
                    viewModel.onPriceSearchClosed()
                }
            )
        }

        sheet == ItemSheetState.CONFIRM_UNLINK_NUTRITION -> nutritionSource.product?.let { product ->
            ConfirmSheet(
                title = stringResource(Res.string.nutrition_unlink_title),
                message = stringResource(Res.string.nutrition_unlink_message, productTitle(product)),
                confirmLabel = stringResource(Res.string.nutrition_unlink),
                onConfirm = {
                    sheet = ItemSheetState.NONE
                    viewModel.onUnlinkNutrition(nutritionSource.supermarketId)
                },
                onDismiss = { sheet = ItemSheetState.NONE }
            )
        }
    }
}

/**
 * The ring counting down the days until the item is due again, next to its name, category and
 * quantity, and a line telling how often it is bought.
 */
@Composable
private fun ForecastHeader(uiState: ItemDetailUiState) {
    val item = uiState.item ?: return
    val forecast = uiState.forecast
    val colors = MaterialTheme.colorScheme
    val dueText = when {
        forecast == null -> null
        forecast.daysLeft > 0 -> pluralStringResource(Res.plurals.next_purchase_in, forecast.daysLeft, forecast.daysLeft)
        forecast.daysLeft == 0 -> stringResource(Res.string.next_purchase_today)
        else -> pluralStringResource(Res.plurals.next_purchase_overdue, -forecast.daysLeft, -forecast.daysLeft)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        ProgressRing(
            progress = forecast?.elapsed ?: 0f,
            // Overdue items turn the ring to the warning color.
            color = if (forecast != null && forecast.daysLeft < 0) colors.secondary else colors.primary,
            track = colors.surfaceContainerHigh,
            size = 76.dp,
            strokeWidth = 7.dp,
            modifier = Modifier.semantics { contentDescription = dueText.orEmpty() }
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = forecast?.daysLeft?.coerceAtLeast(0)?.toString() ?: "–",
                    fontSize = 22.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = stringResource(Res.string.days_ring_label),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = colors.onSurfaceVariant
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                fontSize = 28.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val categoryName = uiState.categoryName ?: stringResource(Res.string.category_none)
            val quantity = uiState.quantity
            Text(
                text = if (quantity == null) {
                    categoryName
                } else {
                    stringResource(
                        Res.string.item_quantity_category,
                        categoryName,
                        pluralStringResource(item.unit.quantityPluralsRes(), quantity, quantity)
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }
    }
    Surface(shape = CardShape, color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (forecast == null || dueText == null) {
                Text(stringResource(Res.string.forecast_unknown), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            } else {
                Text(dueText, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Text(
                    pluralStringResource(Res.plurals.bought_every, forecast.intervalDays, forecast.intervalDays),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

/** A switch per list to put the item in it or take it out. */
@Composable
private fun ListsCard(lists: List<ListMembership>, onToggle: (Long, Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = CardShape, color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Column {
            lists.forEachIndexed { index, list ->
                if (index > 0) HorizontalDivider(color = colors.surfaceContainer, modifier = Modifier.padding(horizontal = 16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(list.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        if (list.isCurrent) {
                            Text(stringResource(Res.string.this_list), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = list.inList,
                        onCheckedChange = { onToggle(list.listId, it) },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = colors.primary,
                            checkedThumbColor = colors.onPrimary,
                            uncheckedTrackColor = colors.surfaceContainerHigh,
                            uncheckedBorderColor = colors.surfaceContainerHigh
                        ),
                        modifier = Modifier.semantics { contentDescription = list.name }
                    )
                }
            }
        }
    }
}

/**
 * One cell per week, brighter the more times the item was bought that week, with the span it
 * covers underneath.
 */
@Composable
private fun PurchaseStrip(weeks: List<Int>) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(Res.string.weekly_purchases_description, weeks.joinToString(", "))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = description }
        ) {
            weeks.forEach { count ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(16.dp)
                        .background(
                            when (count) {
                                0 -> colors.surfaceContainerHigh
                                1 -> colors.primary.copy(alpha = 0.5f)
                                else -> colors.primary
                            },
                            RoundedCornerShape(5.dp)
                        )
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                stringResource(Res.string.weeks_ago, weeks.size),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(stringResource(Res.string.this_week), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SupermarketTags(names: List<String>) {
    val colors = MaterialTheme.colorScheme
    if (names.isEmpty()) {
        Text(
            stringResource(Res.string.supermarket_none),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        return
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        names.forEach { Tag(it, Icons.Outlined.Storefront, colors.surfaceContainer, colors.onSurface) }
    }
}

/** Take the item out of the list ([fromList]) or delete it (from the items tab), or edit it. */
@Composable
private fun ItemActions(fromList: Boolean, onRemoveClick: () -> Unit, onDeleteClick: () -> Unit, onEditClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .navigationBarsPadding()
            .padding(start = ScreenPadding, end = ScreenPadding, bottom = 16.dp, top = 8.dp)
            .fillMaxWidth()
    ) {
        IconButton(
            onClick = if (fromList) onRemoveClick else onDeleteClick,
            shape = RoundedCornerShape(16.dp),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = colors.secondaryContainer,
                contentColor = colors.onSecondaryContainer
            ),
            modifier = Modifier.size(52.dp)
        ) {
            if (fromList) {
                Icon(Icons.Outlined.RemoveShoppingCart, contentDescription = stringResource(Res.string.remove_item_title))
            } else {
                Icon(Icons.Outlined.Delete, contentDescription = stringResource(Res.string.delete_item_title))
            }
        }
        Button(
            onClick = onEditClick,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
        ) {
            Text(stringResource(Res.string.modify), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        }
    }
}
