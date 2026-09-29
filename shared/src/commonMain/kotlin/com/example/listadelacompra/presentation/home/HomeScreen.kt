package com.example.listadelacompra.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.resources.*
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.presentation.common.TextFieldSheet
import com.example.listadelacompra.presentation.home.components.AppDrawerContent
import com.example.listadelacompra.ui.theme.DisplayFontFamily
import com.example.listadelacompra.ui.theme.LocalHomeColors
import com.example.listadelacompra.ui.theme.TileColors
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onListsClick: () -> Unit,
    onListClick: (Long, String) -> Unit,
    onCategoriesClick: () -> Unit,
    onItemsClick: () -> Unit,
    onSupermarketsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    viewModel: HomeViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val colors = LocalHomeColors.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    var showCreateDialog by remember { mutableStateOf(false) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawerContent(
                onSettingsClick = {
                    coroutineScope.launch { drawerState.close() }
                    onSettingsClick()
                }
            )
        }
    ) {
        Scaffold(
            containerColor = colors.background,
            contentColor = colors.onBackground,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(Res.string.app_name),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.muted
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { coroutineScope.launch { drawerState.open() } },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = colors.menuButton,
                                contentColor = colors.onBackground
                            ),
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Icon(Icons.Filled.Menu, contentDescription = stringResource(Res.string.open_menu))
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = colors.background)
                )
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { showCreateDialog = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(Res.string.create_list_title)) },
                    containerColor = colors.fabContainer,
                    contentColor = colors.fabContent
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Text(
                    text = stringResource(Res.string.home_headline),
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 34.sp,
                    lineHeight = 38.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
                ListsTile(
                    uiState = uiState,
                    colors = colors.lists,
                    onClick = onListsClick,
                    onListClick = onListClick
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SmallTile(
                        title = stringResource(Res.string.home_categories),
                        subtitle = stringResource(Res.string.home_categories_subtitle),
                        icon = Icons.Outlined.Sell,
                        colors = colors.categories,
                        onClick = onCategoriesClick,
                        modifier = Modifier.weight(1f)
                    )
                    SmallTile(
                        title = stringResource(Res.string.home_items),
                        subtitle = stringResource(Res.string.home_items_subtitle),
                        icon = Icons.Outlined.ShoppingBasket,
                        colors = colors.items,
                        onClick = onItemsClick,
                        modifier = Modifier.weight(1f)
                    )
                }
                WideTile(
                    title = stringResource(Res.string.home_supermarkets),
                    subtitle = stringResource(Res.string.home_supermarkets_subtitle),
                    icon = Icons.Outlined.Storefront,
                    colors = colors.supermarkets,
                    onClick = onSupermarketsClick
                )
                // Keeps the last tile clear of the floating action button when scrolled to the end.
                Spacer(Modifier.height(88.dp))
            }
        }
    }

    if (showCreateDialog) {
        TextFieldSheet(
            title = stringResource(Res.string.create_list_title),
            label = stringResource(Res.string.list_name_hint),
            confirmLabel = stringResource(Res.string.create),
            onConfirm = { name ->
                viewModel.createList(name) { id -> onListClick(id, name) }
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListsTile(
    uiState: HomeUiState,
    colors: TileColors,
    onClick: () -> Unit,
    onListClick: (Long, String) -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        color = colors.container,
        contentColor = colors.content,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 200.dp)
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                TileIcon(Icons.AutoMirrored.Filled.FormatListBulleted, colors, size = 52)
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(Res.string.home_lists),
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 30.sp
                )
                Text(
                    text = listsSummary(uiState),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.supporting
                )
            }
            if (uiState.recentLists.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.recentLists.forEach { shoppingList ->
                        RecentListChip(shoppingList, colors) { onListClick(shoppingList.id, shoppingList.name) }
                    }
                }
            }
        }
    }
}

@Composable
private fun listsSummary(uiState: HomeUiState): String {
    if (uiState.listCount == 0) return stringResource(Res.string.home_no_lists)
    return stringResource(
        Res.string.home_lists_summary,
        pluralStringResource(Res.plurals.home_list_count, uiState.listCount, uiState.listCount),
        pluralStringResource(Res.plurals.home_pending_count, uiState.pendingItemCount, uiState.pendingItemCount)
    )
}

@Composable
private fun RecentListChip(shoppingList: ShoppingList, colors: TileColors, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colors.content.copy(alpha = 0.14f),
        contentColor = colors.content,
        modifier = Modifier.heightIn(min = 36.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Text(
                text = shoppingList.name,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SmallTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    colors: TileColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = colors.container,
        contentColor = colors.content,
        modifier = modifier.height(176.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            TileIcon(icon, colors, size = 44)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 21.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.supporting,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Full-width, shorter tile for a section that doesn't fit the two-column row. */
@Composable
private fun WideTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    colors: TileColors,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = colors.container,
        contentColor = colors.content,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TileIcon(icon, colors, size = 44)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 21.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.supporting,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
        }
    }
}

@Composable
private fun TileIcon(icon: ImageVector, colors: TileColors, size: Int) {
    Surface(
        shape = RoundedCornerShape((size * 0.3f).dp),
        color = colors.content.copy(alpha = 0.12f),
        contentColor = colors.content,
        modifier = Modifier.size(size.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.size((size / 2).dp))
        }
    }
}
