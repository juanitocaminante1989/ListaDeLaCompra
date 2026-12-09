package com.example.listadelacompra.presentation.itemdetail.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.model.PriceProduct
import com.example.listadelacompra.domain.model.StorePrice
import com.example.listadelacompra.domain.model.StoreProduct
import com.example.listadelacompra.presentation.common.AppSheet
import com.example.listadelacompra.presentation.common.CardShape
import com.example.listadelacompra.presentation.common.SectionLabel
import com.example.listadelacompra.presentation.common.Tag
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.itemdetail.PriceSearchState
import com.example.listadelacompra.presentation.itemdetail.PriceSource
import com.example.listadelacompra.presentation.itemdetail.StoreSearchState
import com.example.listadelacompra.presentation.itemdetail.formatEuros
import com.example.listadelacompra.presentation.itemdetail.formatGramsInput
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Sets what the item costs in the supermarket of [source]: typed by hand (the price and, to work
 * out the price per kilo, the size), or picked from what Open Prices has for its product, those of
 * that supermarket first. [state] is the look-up the screen started when opening it.
 *
 * With no product linked, a product is searched by name on Open Prices first, starting with
 * [initialQuery] (the item's name), and its prices are shown once picked; it isn't kept.
 *
 * First of all, the item can be linked to a product of the supermarket's catalog on EasyCompra
 * ([storeState] is that search), whose price (and nutrition values) are then kept up to date.
 */
@Composable
fun PriceSheet(
    source: PriceSource,
    state: PriceSearchState,
    initialQuery: String,
    onSearchProducts: (String) -> Unit,
    onPickProduct: (PriceProduct) -> Unit,
    onClearProduct: () -> Unit,
    onType: (amount: Double, grams: Double?) -> Unit,
    onPick: (ItemPrice) -> Unit,
    onRemove: () -> Unit,
    storeState: StoreSearchState,
    onSearchStore: (String) -> Unit,
    onLinkStore: (StoreProduct) -> Unit,
    onUnlinkStore: () -> Unit,
    onDismiss: () -> Unit
) {
    val separator = stringResource(Res.string.decimal_separator).first()
    var amount by remember { mutableStateOf(source.price?.let { formatEuros(it.amount, separator) }.orEmpty()) }
    var grams by remember { mutableStateOf(source.price?.grams?.let { formatGramsInput(it, separator) }.orEmpty()) }
    val typedAmount = amount.toDecimal()?.takeIf { it > 0 }
    // A size that can't be read is an error to fix, not one to drop silently.
    val typedGrams = grams.toDecimal()
    val gramsValid = grams.isBlank() || (typedGrams != null && typedGrams > 0)

    AppSheet(
        title = stringResource(Res.string.price_sheet_title, source.supermarketName),
        onDismiss = onDismiss,
        fullHeight = true,
        buttons = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) { Text(stringResource(Res.string.close)) }
                Button(
                    onClick = { typedAmount?.let { onType(it, typedGrams?.takeIf { grams.isNotBlank() }) } },
                    enabled = typedAmount != null && gramsValid,
                    modifier = Modifier
                        .weight(2f)
                        .height(52.dp)
                ) { Text(stringResource(Res.string.save)) }
            }
        }
    ) {
        SectionLabel(stringResource(Res.string.store_section))
        StoreProductSection(source, storeState, initialQuery, onSearchStore, onLinkStore, onUnlinkStore)
        Text(
            stringResource(Res.string.store_attribution),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        SectionLabel(stringResource(Res.string.price_typed_section), modifier = Modifier.padding(top = 8.dp))
        Text(stringResource(Res.string.price_typed_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField(amount, { amount = it }, stringResource(Res.string.price_amount_label), isError = false, modifier = Modifier.weight(1f))
            NumberField(grams, { grams = it }, stringResource(Res.string.price_grams_label), isError = !gramsValid, modifier = Modifier.weight(1.4f))
        }
        if (source.price != null) {
            TextButton(onClick = onRemove) { Text(stringResource(Res.string.price_remove)) }
        }

        SectionLabel(stringResource(Res.string.price_open_prices), modifier = Modifier.padding(top = 8.dp))
        if (source.productCode == null) {
            ProductSearch(initialQuery, state, onSearchProducts, onPickProduct, onClearProduct)
        }
        OpenPricesResults(source, state, onPick)
        Text(
            stringResource(Res.string.price_attribution),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun NumberField(value: String, onValueChange: (String) -> Unit, label: String, isError: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceContainerLowest,
            unfocusedContainerColor = colors.surfaceContainerLowest
        ),
        modifier = modifier
    )
}

/**
 * The search by name of a product with prices, for an item not linked to any: the field, and the
 * products found until one is picked; then that product, with a button to pick another one.
 */
@Composable
private fun ProductSearch(
    initialQuery: String,
    state: PriceSearchState,
    onSearch: (String) -> Unit,
    onPick: (PriceProduct) -> Unit,
    onClear: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val picked = state.pickedProduct
    if (picked != null) {
        Surface(shape = CardShape, color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)) {
                Text(
                    priceProductTitle(picked),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onClear) { Text(stringResource(Res.string.nutrition_change), fontWeight = FontWeight.Bold) }
            }
        }
        return
    }
    var query by remember { mutableStateOf(initialQuery) }
    // Searching only when the sheet opens or the user asks keeps within the service's rate limits.
    LaunchedEffect(Unit) { if (query.isNotBlank() && state.products == null) onSearch(query) }
    StatusText(stringResource(Res.string.price_product_search_hint))
    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        label = { Text(stringResource(Res.string.nutrition_search_label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { if (query.isNotBlank()) onSearch(query) }),
        trailingIcon = {
            IconButton(onClick = { onSearch(query) }, enabled = query.isNotBlank()) {
                Icon(Icons.Outlined.Search, contentDescription = stringResource(Res.string.nutrition_search))
            }
        },
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceContainerLowest,
            unfocusedContainerColor = colors.surfaceContainerLowest
        ),
        modifier = Modifier.fillMaxWidth()
    )
    val products = state.products
    when {
        state.isSearchingProducts -> Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        state.productsFailed -> StatusText(stringResource(Res.string.price_search_failed))
        products == null -> Unit
        products.isEmpty() -> StatusText(stringResource(Res.string.price_product_search_empty))
        else -> Column {
            products.forEachIndexed { index, product ->
                PriceProductRow(product, index, products.size, onClick = { onPick(product) })
            }
        }
    }
}

/** A product found by name: its name and brand, its size, and how many prices it has. */
@Composable
private fun PriceProductRow(product: PriceProduct, index: Int, count: Int, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = cardShape(index, count), color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.clickable(onClick = onClick)) {
            if (index > 0) {
                HorizontalDivider(color = colors.surfaceContainer, modifier = Modifier.padding(horizontal = 16.dp))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        priceProductTitle(product),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    product.grams?.let {
                        Text(sizeText(it), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
                Text(
                    pluralStringResource(Res.plurals.price_count, product.priceCount, product.priceCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

/** The product's name followed by its brand, when known. */
private fun priceProductTitle(product: PriceProduct): String =
    product.brand?.let { "${product.name} · $it" } ?: product.name

/** What Open Prices has for the product: those of the supermarket, then those of other shops. */
@Composable
private fun OpenPricesResults(source: PriceSource, state: PriceSearchState, onPick: (ItemPrice) -> Unit) {
    val results = state.results
    when {
        source.productCode == null && state.pickedProduct == null -> Unit
        state.isSearching -> Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        state.failed -> StatusText(stringResource(Res.string.price_search_failed))
        results == null -> Unit
        results.inSupermarket.isEmpty() && results.elsewhere.isEmpty() -> StatusText(stringResource(Res.string.price_search_empty))
        else -> {
            Text(
                stringResource(Res.string.price_in_supermarket, source.supermarketName),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (results.inSupermarket.isEmpty()) {
                StatusText(stringResource(Res.string.price_in_supermarket_empty, source.supermarketName))
            } else {
                StorePrices(results.inSupermarket, onPick)
            }
            if (results.elsewhere.isNotEmpty()) {
                Text(stringResource(Res.string.price_elsewhere), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                StorePrices(results.elsewhere, onPick)
            }
        }
    }
}

/** A row per price: the shop and its city, its size, price per kilo and day, and the price; tapping it picks it. */
@Composable
private fun StorePrices(prices: List<StorePrice>, onPick: (ItemPrice) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column {
        prices.forEachIndexed { index, storePrice ->
            Surface(shape = cardShape(index, prices.size), color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.clickable { onPick(storePrice.price) }) {
                    if (index > 0) {
                        HorizontalDivider(color = colors.surfaceContainer, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                listOfNotNull(storePrice.storeName, storePrice.city).joinToString(" · "),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(priceDetails(storePrice.price), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        }
                        if (storePrice.isDiscounted) {
                            Tag(stringResource(Res.string.price_offer), Icons.Outlined.LocalOffer, colors.secondaryContainer, colors.onSecondaryContainer)
                        }
                        Text(euros(storePrice.price.amount), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** The number typed, with a comma or a point as decimal mark; null when it isn't one. */
private fun String.toDecimal(): Double? =
    trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
