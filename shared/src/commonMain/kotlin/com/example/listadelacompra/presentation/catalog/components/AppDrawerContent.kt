package com.example.listadelacompra.presentation.catalog.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.presentation.catalog.CatalogTab
import com.example.listadelacompra.resources.*
import com.example.listadelacompra.ui.theme.DisplayFontFamily

/** Side menu: the tabs that aren't in the tab bar (categories, supermarkets) and the settings. */
@Composable
fun AppDrawerContent(
    currentTab: CatalogTab,
    onTabClick: (CatalogTab) -> Unit,
    onSettingsClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    ModalDrawerSheet(
        drawerContainerColor = colors.surfaceContainerLow,
        drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier.padding(start = 28.dp, end = 28.dp, top = 28.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.primary,
                contentColor = colors.onPrimary,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.ShoppingBasket, contentDescription = null)
                }
            }
            Text(
                text = stringResource(Res.string.app_name),
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp
            )
        }
        CatalogTab.entries.filterNot { it.inBottomBar }.forEach { tab ->
            NavigationDrawerItem(
                label = { Text(stringResource(tab.label), style = MaterialTheme.typography.labelLarge) },
                icon = { Icon(tab.icon, contentDescription = null) },
                selected = tab == currentTab,
                onClick = { onTabClick(tab) },
                colors = NavigationDrawerItemDefaults.colors(selectedContainerColor = colors.primaryContainer),
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
        HorizontalDivider(color = colors.outlineVariant, modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp))
        NavigationDrawerItem(
            label = { Text(stringResource(Res.string.settings), style = MaterialTheme.typography.labelLarge) },
            icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
            selected = false,
            onClick = onSettingsClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
    }
}
