package com.example.listadelacompra.presentation.catalog.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.presentation.catalog.CatalogTab
import org.jetbrains.compose.resources.stringResource

private val ButtonShape = RoundedCornerShape(18.dp)

/**
 * The tab bar of the main screen: a floating rounded bar with the [tabs] split around the create
 * button in the middle. The tabs show only their icons; their names are read by screen readers.
 */
@Composable
fun FloatingDock(
    tabs: List<CatalogTab>,
    currentTab: CatalogTab,
    onTabClick: (CatalogTab) -> Unit,
    createLabel: String,
    onCreateClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val half = (tabs.size + 1) / 2
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = colors.surfaceContainer,
        shadowElevation = 12.dp,
        modifier = Modifier
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            .fillMaxWidth()
            .height(68.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            tabs.take(half).forEach { DockTab(it, it == currentTab, onTabClick) }
            Surface(
                onClick = onCreateClick,
                shape = ButtonShape,
                color = colors.primary,
                contentColor = colors.onPrimary,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Add, contentDescription = createLabel)
                }
            }
            tabs.drop(half).forEach { DockTab(it, it == currentTab, onTabClick) }
        }
    }
}

@Composable
private fun DockTab(tab: CatalogTab, selected: Boolean, onClick: (CatalogTab) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = ButtonShape,
        color = if (selected) colors.surfaceContainerHighest else colors.surfaceContainer,
        contentColor = if (selected) colors.primary else colors.onSurfaceVariant,
        modifier = Modifier
            .size(52.dp)
            .clip(ButtonShape)
            .selectable(selected = selected, role = Role.Tab, onClick = { onClick(tab) })
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(tab.icon, contentDescription = stringResource(tab.label))
        }
    }
}
