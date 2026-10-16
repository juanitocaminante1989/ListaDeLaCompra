package com.example.listadelacompra.presentation.categories.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.presentation.categories.CategoryEntry
import com.example.listadelacompra.presentation.common.CardShape
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.stringResource

/** How many item names an expanded category shows before summing up the rest. */
private const val MAX_ITEM_CHIPS = 8

/**
 * A category as a card that unfolds: collapsed it shows its name, a bar with its size next to the
 * fullest category ([maxItemCount]) and the count; expanded, also its items and the buttons to
 * rename or delete it. An empty category is drawn as an outline.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryCard(
    entry: CategoryEntry,
    maxItemCount: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val empty = entry.itemCount == 0
    val chevronRotation by animateFloatAsState(if (expanded) 180f else 0f)
    val stateLabel = stringResource(if (expanded) Res.string.category_expanded else Res.string.category_collapsed)
    Surface(
        shape = CardShape,
        color = if (empty) colors.background else colors.surfaceContainerLowest,
        border = when {
            empty -> BorderStroke(1.5.dp, colors.surfaceContainerHigh)
            expanded -> BorderStroke(1.5.dp, colors.surfaceContainerHighest)
            else -> null
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clip(CardShape)
                    .clickable(role = Role.Button, onClick = onToggle)
                    .semantics { stateDescription = stateLabel }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.category.name,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (empty) colors.onSurfaceVariant else colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!empty) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(colors.surfaceContainerHigh)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(entry.itemCount.toFloat() / maxItemCount.coerceAtLeast(1))
                                    .height(4.dp)
                                    .background(colors.tertiary)
                            )
                        }
                    }
                }
                Text(
                    text = if (empty) stringResource(Res.string.category_empty_short) else entry.itemCount.toString(),
                    fontSize = if (empty) 13.sp else 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (empty) colors.onSurfaceVariant else colors.onSurface
                )
                Icon(
                    Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(chevronRotation)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                ) {
                    if (entry.itemNames.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            entry.itemNames.take(MAX_ITEM_CHIPS).forEach { ItemChip(it) }
                            val rest = entry.itemNames.size - MAX_ITEM_CHIPS
                            if (rest > 0) ItemChip(stringResource(Res.string.more_count, rest), muted = true)
                        }
                    } else {
                        Text(
                            stringResource(Res.string.category_no_items),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onRenameClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceContainer, contentColor = colors.onSurface)
                        ) { Text(stringResource(Res.string.rename), fontWeight = FontWeight.Bold) }
                        Button(
                            onClick = onDeleteClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.secondaryContainer,
                                contentColor = colors.onSecondaryContainer
                            )
                        ) { Text(stringResource(Res.string.delete), fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemChip(text: String, muted: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = if (muted) colors.onSurfaceVariant else colors.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (muted) colors.surfaceContainerLowest else colors.surfaceContainer)
            .padding(horizontal = 11.dp, vertical = 7.dp)
    )
}
