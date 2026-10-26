package com.example.listadelacompra.presentation.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** How a screen orders its things: by name or by when they were created. */
enum class NameDateSort { NAME_ASCENDING, NAME_DESCENDING, NEWEST_FIRST, OLDEST_FIRST }

/**
 * Orders things by [name] or by [createdAt], as this sort says. Things created at the same time
 * keep the order of their [id]s, which grow as they are created.
 */
fun <T> NameDateSort.comparator(name: (T) -> String, createdAt: (T) -> Long, id: (T) -> Long): Comparator<T> {
    val byName = compareBy(String.CASE_INSENSITIVE_ORDER, name)
    val byDate = compareBy(createdAt, id)
    return when (this) {
        NameDateSort.NAME_ASCENDING -> byName
        NameDateSort.NAME_DESCENDING -> byName.reversed()
        NameDateSort.OLDEST_FIRST -> byDate
        NameDateSort.NEWEST_FIRST -> byDate.reversed()
    }
}

/** [SortMenuButton] for the name and date orders. */
@Composable
fun SortMenuButton(sort: NameDateSort, onSortChange: (NameDateSort) -> Unit) =
    SortMenuButton(sort, NameDateSort.entries, { it.labelRes() }, { it.shortLabelRes() }, onSortChange)

/**
 * Pill showing the current order, by its [shortLabel]; tapping it opens the menu to pick another of
 * the [options], each by its [label].
 */
@Composable
fun <T> SortMenuButton(
    sort: T,
    options: List<T>,
    label: (T) -> StringResource,
    shortLabel: (T) -> StringResource,
    onSortChange: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Box {
        Surface(
            onClick = { expanded = true },
            shape = HeaderButtonShape,
            color = colors.surfaceContainerLowest,
            contentColor = colors.onSurface,
            modifier = Modifier.height(48.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = stringResource(Res.string.sort_by))
                Text(stringResource(shortLabel(sort)), style = MaterialTheme.typography.labelLarge)
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(label(option))) },
                    onClick = {
                        onSortChange(option)
                        expanded = false
                    },
                    trailingIcon = if (option == sort) {
                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp)) }
                    } else {
                        null
                    }
                )
            }
        }
    }
}

private fun NameDateSort.labelRes() = when (this) {
    NameDateSort.NAME_ASCENDING -> Res.string.sort_name_ascending
    NameDateSort.NAME_DESCENDING -> Res.string.sort_name_descending
    NameDateSort.NEWEST_FIRST -> Res.string.sort_newest_first
    NameDateSort.OLDEST_FIRST -> Res.string.sort_oldest_first
}

private fun NameDateSort.shortLabelRes() = when (this) {
    NameDateSort.NAME_ASCENDING -> Res.string.sort_short_ascending
    NameDateSort.NAME_DESCENDING -> Res.string.sort_short_descending
    NameDateSort.NEWEST_FIRST -> Res.string.sort_short_newest
    NameDateSort.OLDEST_FIRST -> Res.string.sort_short_oldest
}
