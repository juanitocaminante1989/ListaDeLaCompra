package com.example.listadelacompra.presentation.catalog.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.resources.*

/** Side menu: the app's name, the items to restock, the purchase records, the label scanner and the settings. */
@Composable
fun AppDrawerContent(
    onRestockClick: () -> Unit,
    onPurchaseRecordsClick: () -> Unit,
    onLabelScanClick: () -> Unit,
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
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp
            )
        }
        NavigationDrawerItem(
            label = { Text(stringResource(Res.string.restock_title), style = MaterialTheme.typography.labelLarge) },
            icon = { Icon(Icons.Outlined.Inventory2, contentDescription = null) },
            selected = false,
            onClick = onRestockClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            label = { Text(stringResource(Res.string.purchases_title), style = MaterialTheme.typography.labelLarge) },
            icon = { Icon(Icons.AutoMirrored.Outlined.ReceiptLong, contentDescription = null) },
            selected = false,
            onClick = onPurchaseRecordsClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            label = { Text(stringResource(Res.string.label_scan_title), style = MaterialTheme.typography.labelLarge) },
            icon = { Icon(Icons.Outlined.DocumentScanner, contentDescription = null) },
            selected = false,
            onClick = onLabelScanClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            label = { Text(stringResource(Res.string.settings), style = MaterialTheme.typography.labelLarge) },
            icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
            selected = false,
            onClick = onSettingsClick,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
    }
}
