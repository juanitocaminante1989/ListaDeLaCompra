package com.example.listadelacompra.presentation.items.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.resources.*
import com.example.listadelacompra.presentation.detail.components.labelRes
import com.example.listadelacompra.presentation.items.ItemEntry

/** One entry of the global items screen: name and unit, plus tags for its lists, category and supermarkets. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemEntryRow(
    entry: ItemEntry,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
    shape: Shape,
    showDivider: Boolean
) {
    val item = entry.item
    val colors = MaterialTheme.colorScheme
    Surface(shape = shape, color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Column {
            if (showDivider) {
                HorizontalDivider(color = colors.surfaceContainer, modifier = Modifier.padding(horizontal = 16.dp))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp)
                    .clickable(onClick = onClick)
                    .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(item.unit.labelRes()),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        entry.listNames.forEach { listName ->
                            Tag(
                                text = listName,
                                icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                                container = colors.primaryContainer,
                                content = colors.onPrimaryContainer
                            )
                        }
                        if (entry.listNames.isEmpty()) {
                            Tag(
                                text = stringResource(Res.string.list_none),
                                icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                                container = colors.surfaceContainer,
                                content = colors.onSurfaceVariant
                            )
                        }
                        if (entry.categoryName != null) {
                            Tag(entry.categoryName, Icons.Outlined.Sell, colors.secondaryContainer, colors.onSecondaryContainer)
                        } else {
                            Tag(
                                text = stringResource(Res.string.category_none),
                                icon = Icons.Outlined.Sell,
                                container = colors.surfaceContainer,
                                content = colors.onSurfaceVariant
                            )
                        }
                        // Unlike lists and category, no tag when it has no supermarket: that is the usual case.
                        entry.supermarketNames.forEach { supermarketName ->
                            Tag(supermarketName, Icons.Outlined.Storefront, colors.tertiaryContainer, colors.onTertiaryContainer)
                        }
                    }
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(Res.string.delete), tint = colors.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun Tag(text: String, icon: ImageVector, container: Color, content: Color) {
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
