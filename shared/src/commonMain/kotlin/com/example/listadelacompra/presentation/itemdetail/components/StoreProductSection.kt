package com.example.listadelacompra.presentation.itemdetail.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.domain.model.StoreProduct
import com.example.listadelacompra.presentation.common.CardShape
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.itemdetail.PriceSource
import com.example.listadelacompra.presentation.itemdetail.StoreSearchState
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * The EasyCompra product of the item in the supermarket of [source]. Linked, it tells which one
 * and whether the price still comes from it, with a button to unlink it. Not linked, it searches
 * the catalog of the supermarket's chain, starting with [initialQuery] (the item's name), and a
 * product found is linked when tapped; [state] is the search the screen started when opening it.
 */
@Composable
fun StoreProductSection(
    source: PriceSource,
    state: StoreSearchState,
    initialQuery: String,
    onSearch: (String) -> Unit,
    onLink: (StoreProduct) -> Unit,
    onUnlink: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val link = source.storeLink
    if (link != null) {
        Surface(shape = CardShape, color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)) {
                Text(
                    link.productName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onUnlink) { Text(stringResource(Res.string.store_unlink), fontWeight = FontWeight.Bold) }
            }
        }
        StoreStatusText(
            stringResource(if (link.priceFromStore) Res.string.store_linked_hint else Res.string.store_linked_price_typed)
        )
        return
    }
    if (state.noChain) {
        StoreStatusText(stringResource(Res.string.store_no_chain, source.supermarketName))
        return
    }
    var query by remember { mutableStateOf(initialQuery) }
    StoreStatusText(stringResource(Res.string.store_search_hint))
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
    val results = state.results
    when {
        state.isSearching -> Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        state.failed -> StoreStatusText(stringResource(Res.string.store_search_failed))
        results == null -> Unit
        results.isEmpty() -> StoreStatusText(stringResource(Res.string.store_search_empty, state.chain?.name.orEmpty()))
        else -> Column {
            results.forEachIndexed { index, product ->
                StoreProductRow(product, sameBarcode = product.barcode != null && product.barcode == source.productCode, index, results.size) {
                    onLink(product)
                }
            }
        }
    }
}

/** A product of the catalog: its name and brand, its size and price per kilo, and its price. */
@Composable
private fun StoreProductRow(product: StoreProduct, sameBarcode: Boolean, index: Int, count: Int, onClick: () -> Unit) {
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
                        product.brand?.let { "${product.name} · $it" } ?: product.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val details = listOfNotNull(
                        stringResource(Res.string.store_same_barcode).takeIf { sameBarcode },
                        product.price?.let { priceDetails(it) }
                    )
                    if (details.isNotEmpty()) {
                        Text(details.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
                product.price?.let {
                    Text(euros(it.amount), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun StoreStatusText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
