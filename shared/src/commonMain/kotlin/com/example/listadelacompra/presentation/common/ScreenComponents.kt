package com.example.listadelacompra.presentation.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.resources.*

private val CardCorner = 20.dp

/** A card on its own, separated from the next one by a gap rather than a divider. */
val CardShape: Shape = RoundedCornerShape(CardCorner)

/** Small all-caps label over a section, e.g. "IN THE CART". */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Rounded square of the header buttons (back, menu, filters…). */
val HeaderButtonShape: Shape = RoundedCornerShape(14.dp)

/** Filled style for the header buttons (back, view toggle), like a small card. */
@Composable
fun headerButtonColors(): IconButtonColors = IconButtonDefaults.iconButtonColors(
    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    contentColor = MaterialTheme.colorScheme.onSurface
)

/** The header button that goes back to the previous screen. */
@Composable
fun BackButton(onClick: () -> Unit) {
    IconButton(onClick = onClick, colors = headerButtonColors(), shape = HeaderButtonShape) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back))
    }
}

/** Opens the side menu (settings) from the main screen, where there is nowhere to go back to. */
@Composable
fun MenuButton(onClick: () -> Unit) {
    IconButton(onClick = onClick, colors = headerButtonColors(), shape = HeaderButtonShape) {
        Icon(Icons.Filled.Menu, contentDescription = stringResource(Res.string.open_menu))
    }
}

/** Pill showing the current order ("A–Z" / "Z–A"); tapping flips it. */
@Composable
fun SortToggleButton(sortOrder: SortOrder, onClick: () -> Unit) {
    val ascending = sortOrder == SortOrder.ASCENDING
    Surface(
        onClick = onClick,
        shape = HeaderButtonShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                Icons.Filled.SortByAlpha,
                contentDescription = stringResource(if (ascending) Res.string.sort_descending else Res.string.sort_ascending)
            )
            Text(
                text = stringResource(if (ascending) Res.string.sort_short_ascending else Res.string.sort_short_descending),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

/** Large, heavy screen title with an optional muted line underneath. */
@Composable
fun ScreenTitle(title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 32.sp,
            lineHeight = 36.sp,
            letterSpacing = (-0.5).sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** The search box at the top of a list of things; [query] is what is typed. */
@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = stringResource(Res.string.search_items_hint)
) {
    val colors = MaterialTheme.colorScheme
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Clear, contentDescription = stringResource(Res.string.clear_search))
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceContainerLowest,
            unfocusedContainerColor = colors.surfaceContainerLowest,
            unfocusedBorderColor = Color.Transparent
        ),
        modifier = modifier.fillMaxWidth()
    )
}

/** Message shown when nothing matches the search [query]. */
@Composable
fun NoSearchResults(query: String) {
    Text(
        text = stringResource(Res.string.no_search_results, query.trim()),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 8.dp)
    )
}

/** Shown instead of the rows when the filters leave none, with the button that clears them. */
@Composable
fun NoFilteredResults(message: String, onClearFilters: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 8.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        FilledTonalButton(
            onClick = onClearFilters,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = colors.surfaceContainer,
                contentColor = colors.onSurface
            )
        ) {
            Text(stringResource(Res.string.clear_filters))
        }
    }
}

/** Rounds only the outer corners so consecutive rows read as one card. */
fun cardShape(index: Int, count: Int): Shape {
    val top = if (index == 0) CardCorner else 0.dp
    val bottom = if (index == count - 1) CardCorner else 0.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

/**
 * Shows or hides the filter chips. Filled while they are shown; while hidden, a badge counts the
 * filters still applied so they are never forgotten.
 */
@Composable
fun FiltersButton(visible: Boolean, activeCount: Int, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    IconButton(
        onClick = onClick,
        shape = HeaderButtonShape,
        colors = if (visible) {
            IconButtonDefaults.iconButtonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
        } else {
            headerButtonColors()
        }
    ) {
        BadgedBox(
            badge = {
                if (!visible && activeCount > 0) {
                    Badge(containerColor = colors.primary, contentColor = colors.onPrimary) { Text(activeCount.toString()) }
                }
            }
        ) {
            Icon(
                Icons.Filled.FilterList,
                contentDescription = stringResource(if (visible) Res.string.hide_filters else Res.string.show_filters)
            )
        }
    }
}
