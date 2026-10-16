package com.example.listadelacompra.presentation.common

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Small read-only label with an icon, e.g. the lists, category or supermarkets of an item. */
@Composable
fun Tag(text: String, icon: ImageVector, container: Color, content: Color) {
    Surface(shape = RoundedCornerShape(12.dp), color = container, contentColor = content) {
        Row(
            modifier = Modifier
                .height(24.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Filled filter chip, with the primary color when selected, with an optional [count] and, with
 * [showCheck], [selectedIcon] while selected.
 */
@Composable
fun FilterOptionChip(
    label: String,
    selected: Boolean,
    count: Int? = null,
    showCheck: Boolean = false,
    selectedIcon: ImageVector = Icons.Filled.Check,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // No weight here: the chip rows scroll sideways, so a weighted text would get no width.
                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (count != null) {
                    Text(count.toString(), maxLines = 1, modifier = Modifier.alpha(0.72f))
                }
            }
        },
        leadingIcon = if (showCheck && selected) {
            { Icon(selectedIcon, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
        } else {
            null
        },
        shape = RoundedCornerShape(14.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colors.surfaceContainerLowest,
            labelColor = colors.onSurfaceVariant,
            selectedContainerColor = colors.primary,
            selectedLabelColor = colors.onPrimary,
            selectedLeadingIconColor = colors.onPrimary
        ),
        // Filled tiles, as the cards: no outline.
        border = null,
        modifier = Modifier.height(40.dp)
    )
}

/** Row of filter chips that scrolls sideways when they don't fit, up to the screen edges. */
@Composable
fun FilterChipRow(horizontalPadding: Dp = 20.dp, content: @Composable () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = horizontalPadding)
    ) {
        content()
    }
}
