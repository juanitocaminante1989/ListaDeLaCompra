package com.example.listadelacompra.presentation.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * The row every collection screen uses (list items, items, categories, supermarkets and the items
 * of a supermarket): a [leading] slot (a check or a [RowIcon]), the [title], an optional [meta]
 * line, optional [tags], an optional [below] slot under them (like an item's prices) and an optional
 * [trailing] slot, usually a [RowOptionsMenu].
 * Consecutive rows read as one card through [shape] and [showDivider], see [cardShape].
 * [done] greys out and strikes the title, for bought items.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ListRow(
    title: String,
    shape: Shape,
    showDivider: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickRole: Role? = null,
    meta: String? = null,
    done: Boolean = false,
    leading: @Composable () -> Unit,
    tags: (@Composable FlowRowScope.() -> Unit)? = null,
    below: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = shape, color = colors.surfaceContainerLowest, modifier = modifier.fillMaxWidth()) {
        Column {
            if (showDivider) {
                HorizontalDivider(color = colors.surfaceContainer, modifier = Modifier.padding(horizontal = 16.dp))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .then(if (onClick != null) Modifier.clickable(role = onClickRole, onClick = onClick) else Modifier)
                    .padding(start = 10.dp, end = if (trailing != null) 4.dp else 16.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                leading()
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (done) colors.onSurfaceVariant else colors.onSurface,
                        textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (meta != null) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (tags != null) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 4.dp),
                            content = tags
                        )
                    }
                    below?.invoke()
                }
                trailing?.invoke()
            }
        }
    }
}

/** Rounded tile with an icon, the leading slot of rows that stand for a thing (category, supermarket…). */
@Composable
fun RowIcon(icon: ImageVector, container: Color, content: Color) {
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = container,
        contentColor = content,
        modifier = Modifier
            .padding(2.dp)
            .size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

/**
 * The ⋮ button of a row, with the actions to edit and delete what the row stands for. With a
 * non-null [notified] it also offers to turn its notifications on or off through [onNotifiedChange].
 */
@Composable
fun RowOptionsMenu(
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    notified: Boolean? = null,
    onNotifiedChange: (Boolean) -> Unit = {}
) {
    var expanded by remember { mutableStateOf(false) }
    // The menu anchors to this box, so it opens next to the button.
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                Icons.Filled.MoreVert,
                contentDescription = stringResource(Res.string.more_options),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (notified != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.notify)) },
                    leadingIcon = { Icon(Icons.Outlined.NotificationsActive, contentDescription = null) },
                    // The whole item toggles it, so the checkbox itself takes no clicks.
                    trailingIcon = { Checkbox(checked = notified, onCheckedChange = null) },
                    modifier = Modifier.semantics { role = Role.Checkbox },
                    onClick = {
                        expanded = false
                        onNotifiedChange(!notified)
                    }
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.modify)) },
                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                onClick = {
                    expanded = false
                    onEditClick()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.eliminate)) },
                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                onClick = {
                    expanded = false
                    onDeleteClick()
                }
            )
        }
    }
}

/**
 * Header of a group of rows (e.g. a category) with its [progress] text, [spacingAbove] it unless
 * it is the first. Tapping it collapses the group, hiding its rows, or expands it again.
 */
@Composable
fun GroupHeader(
    title: String,
    progress: String,
    isFirst: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    spacingAbove: Dp = 14.dp
) {
    val chevronRotation by animateFloatAsState(if (expanded) 0f else -90f)
    val stateLabel = stringResource(if (expanded) Res.string.category_expanded else Res.string.category_collapsed)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = if (isFirst) 0.dp else spacingAbove, bottom = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { stateDescription = stateLabel }
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = progress,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Icon(
            Icons.Filled.ExpandMore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(20.dp)
                .rotate(chevronRotation)
        )
    }
}
