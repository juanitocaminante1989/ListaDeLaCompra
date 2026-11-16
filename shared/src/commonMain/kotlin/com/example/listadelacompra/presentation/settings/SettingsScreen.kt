package com.example.listadelacompra.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationAdd
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.resources.*
import com.example.listadelacompra.domain.model.AppLanguage
import com.example.listadelacompra.domain.model.NotificationSettings
import com.example.listadelacompra.domain.model.ThemeMode
import com.example.listadelacompra.domain.model.ThemePalette
import com.example.listadelacompra.presentation.common.BackButton
import com.example.listadelacompra.presentation.common.ConfirmSheet
import com.example.listadelacompra.presentation.common.areRemindersSupported
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.common.rememberDatabaseFileOpener
import com.example.listadelacompra.presentation.common.rememberDatabaseFileSaver
import com.example.listadelacompra.presentation.common.rememberJsonFileOpener
import com.example.listadelacompra.presentation.common.rememberJsonFileSaver
import com.example.listadelacompra.presentation.common.rememberNotificationPermissionRequester
import com.example.listadelacompra.ui.theme.colorSchemeFor
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import com.example.listadelacompra.presentation.common.SectionLabel
import com.example.listadelacompra.presentation.common.SegmentedTabs
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.height

/** A tappable entry of the settings: its [label], a [description], its [icon] and what [onClick] does. */
private class Action(val label: String, val description: String, val icon: ImageVector, val onClick: () -> Unit)

/**
 * Settings: theme, colors, language, purchase reminders, and exporting and importing the data.
 */
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val themeMode by viewModel.themeMode.collectAsState()
    val themePalette by viewModel.themePalette.collectAsState()
    val currentLanguage by remember { viewModel.currentLanguage() }.collectAsState()
    val backupState by viewModel.backupState.collectAsState()
    val notificationSettings by viewModel.notificationSettings.collectAsState()
    val hasMutedItems by viewModel.hasMutedItems.collectAsState()
    var confirmImport by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val saveFile = rememberJsonFileSaver(viewModel::onExportResult)
    val openFile = rememberJsonFileOpener(viewModel::onImportFileRead)
    val saveDatabaseFile = rememberDatabaseFileSaver(viewModel::onDatabaseExportResult)
    val openDatabaseFile = rememberDatabaseFileOpener(viewModel::onImportDatabaseFilePicked)
    var confirmImportDatabase by remember { mutableStateOf(false) }
    // The file picker opens once the confirmation sheet is gone: on iOS, opening it from the sheet's
    // button presents it over the sheet as it is removed, and it never shows.
    var pendingImport by remember { mutableStateOf(false) }
    var pendingDatabaseImport by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val permissionDeniedText = stringResource(Res.string.notifications_permission_denied)
    val requestNotificationPermission = rememberNotificationPermissionRequester { granted ->
        if (granted) {
            viewModel.onNotificationsEnabledChange(true)
        } else {
            scope.launch { snackbarHostState.showSnackbar(permissionDeniedText) }
        }
    }

    val pendingExport = backupState.pendingExport
    LaunchedEffect(pendingExport) {
        if (pendingExport != null) {
            viewModel.onExportLaunched()
            saveFile(pendingExport.fileName, pendingExport.content)
        }
    }

    LaunchedEffect(pendingImport) {
        if (pendingImport) {
            pendingImport = false
            openFile()
        }
    }

    LaunchedEffect(pendingDatabaseImport) {
        if (pendingDatabaseImport) {
            pendingDatabaseImport = false
            openDatabaseFile()
        }
    }

    val pendingDatabaseExport = backupState.pendingDatabaseExport
    LaunchedEffect(pendingDatabaseExport) {
        if (pendingDatabaseExport != null) {
            viewModel.onDatabaseExportLaunched()
            saveDatabaseFile(pendingDatabaseExport.fileName, pendingDatabaseExport.path)
        }
    }

    val message = backupState.message
    val messageText = message?.let { stringResource(it.textRes()) }
    LaunchedEffect(message) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            viewModel.onBackupMessageShown()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BackButton(onBackClick)
                Text(stringResource(Res.string.settings), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            }
            GroupTitle(stringResource(Res.string.theme))
            SegmentedTabs(
                labels = listOf(stringResource(Res.string.light), stringResource(Res.string.dark)),
                selectedIndex = if (themeMode == ThemeMode.DARK) 1 else 0,
                onSelect = { viewModel.onThemeModeSelected(if (it == 1) ThemeMode.DARK else ThemeMode.LIGHT) }
            )
            GroupTitle(stringResource(Res.string.theme_colors))
            PalettePicker(selected = themePalette, darkTheme = themeMode == ThemeMode.DARK, onSelect = viewModel::onThemePaletteSelected)
            GroupTitle(stringResource(Res.string.language))
            SegmentedTabs(
                labels = listOf(stringResource(Res.string.language_spanish), stringResource(Res.string.language_english)),
                selectedIndex = if (currentLanguage == AppLanguage.ENGLISH) 1 else 0,
                onSelect = { viewModel.onLanguageSelected(if (it == 1) AppLanguage.ENGLISH else AppLanguage.SPANISH) }
            )
            if (areRemindersSupported) {
                NotificationGroup(
                    settings = notificationSettings,
                    hasMutedItems = hasMutedItems,
                    onNotifyAllClick = viewModel::onNotifyAllItemsClick,
                    onEnabledChange = { enabled ->
                        if (enabled) requestNotificationPermission() else viewModel.onNotificationsEnabledChange(false)
                    },
                    onPurchaseCountChange = viewModel::onNotificationPurchaseCountChange
                )
            }
            ActionGroup(
                title = stringResource(Res.string.data),
                enabled = !backupState.isWorking,
                actions = listOf(
                    Action(
                        stringResource(Res.string.export_data),
                        stringResource(Res.string.export_data_description),
                        Icons.Outlined.FileUpload,
                        viewModel::onExportClick
                    ),
                    Action(
                        stringResource(Res.string.import_data),
                        stringResource(Res.string.import_data_description),
                        Icons.Outlined.FileDownload
                    ) { confirmImport = true },
                    Action(
                        stringResource(Res.string.export_database),
                        stringResource(Res.string.export_database_description),
                        Icons.Outlined.Storage,
                        viewModel::onExportDatabaseClick
                    ),
                    Action(
                        stringResource(Res.string.import_database),
                        stringResource(Res.string.import_database_description),
                        Icons.Outlined.SettingsBackupRestore
                    ) { confirmImportDatabase = true }
                )
            )
        }
    }

    if (confirmImport) {
        ConfirmSheet(
            title = stringResource(Res.string.import_data),
            message = stringResource(Res.string.import_data_message),
            confirmLabel = stringResource(Res.string.import_data_confirm),
            onConfirm = {
                confirmImport = false
                pendingImport = true
            },
            onDismiss = { confirmImport = false }
        )
    }

    if (confirmImportDatabase) {
        ConfirmSheet(
            title = stringResource(Res.string.import_database),
            message = stringResource(Res.string.import_database_message),
            confirmLabel = stringResource(Res.string.import_data_confirm),
            onConfirm = {
                confirmImportDatabase = false
                pendingDatabaseImport = true
            },
            onDismiss = { confirmImportDatabase = false }
        )
    }
}

private fun ThemePalette.labelRes() = when (this) {
    ThemePalette.MARKET -> Res.string.palette_market
    ThemePalette.CITRUS -> Res.string.palette_citrus
    ThemePalette.TIDE -> Res.string.palette_tide
    ThemePalette.PLUM -> Res.string.palette_plum
    ThemePalette.SLATE -> Res.string.palette_slate
    ThemePalette.NIGHT -> Res.string.palette_night
}

/**
 * Every palette as a small screen drawn in its own colors, in the current mode, to swipe through;
 * the chosen one is outlined. Tapping one picks it.
 */
@Composable
private fun PalettePicker(selected: ThemePalette, darkTheme: Boolean, onSelect: (ThemePalette) -> Unit) {
    val colors = MaterialTheme.colorScheme
    // Reaches the screen edges past the column's padding, as the chip rows do.
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 20.dp),
        modifier = Modifier
            .layout { measurable, constraints ->
                val extra = 40.dp.roundToPx()
                val placeable = measurable.measure(constraints.copy(maxWidth = constraints.maxWidth + extra))
                layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
            }
            .selectableGroup()
    ) {
        items(ThemePalette.entries) { palette ->
            val scheme = colorSchemeFor(palette, darkTheme)
            val isSelected = palette == selected
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(palette) })
                    .padding(4.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .size(width = 84.dp, height = 118.dp)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) colors.primary else colors.outlineVariant,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(scheme.background)
                        .padding(9.dp)
                ) {
                    PreviewBar(scheme.onBackground, widthFraction = 0.6f)
                    Box(modifier = Modifier.fillMaxWidth().height(28.dp).clip(RoundedCornerShape(8.dp)).background(scheme.primary))
                    PreviewBar(scheme.surfaceContainerHigh)
                    PreviewBar(scheme.surfaceContainerHigh, widthFraction = 0.7f)
                    PreviewBar(scheme.secondary, widthFraction = 0.4f)
                }
                Text(
                    stringResource(palette.labelRes()),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                    color = if (isSelected) colors.onSurface else colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PreviewBar(color: Color, widthFraction: Float = 1f) {
    Box(modifier = Modifier.fillMaxWidth(widthFraction).height(8.dp).clip(RoundedCornerShape(4.dp)).background(color))
}

private fun BackupMessage.textRes() = when (this) {
    BackupMessage.EXPORTED -> Res.string.export_data_done
    BackupMessage.EXPORT_FAILED -> Res.string.export_data_failed
    BackupMessage.IMPORTED -> Res.string.import_data_done
    BackupMessage.IMPORT_FAILED -> Res.string.import_data_failed
    BackupMessage.DATABASE_EXPORTED -> Res.string.export_database_done
    BackupMessage.DATABASE_EXPORT_FAILED -> Res.string.export_database_failed
    BackupMessage.DATABASE_IMPORTED -> Res.string.import_database_done
    BackupMessage.DATABASE_IMPORT_FAILED -> Res.string.import_database_failed
}

@Composable
private fun GroupTitle(title: String) {
    SectionLabel(title, modifier = Modifier.padding(top = 8.dp))
}

/**
 * Purchase reminders on or off and how many purchases they are computed from. While they are on and
 * [hasMutedItems], it also offers to notify every item again.
 */
@Composable
private fun NotificationGroup(
    settings: NotificationSettings,
    hasMutedItems: Boolean,
    onNotifyAllClick: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onPurchaseCountChange: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    // Only turning them on: not notifying any item is turning the reminders off.
    val showNotifyAll = settings.enabled && hasMutedItems
    val cardCount = if (showNotifyAll) 3 else 2
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GroupTitle(stringResource(Res.string.notifications))
        Column {
            Surface(
                shape = cardShape(0, cardCount),
                color = colors.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .toggleable(
                            value = settings.enabled,
                            role = Role.Switch,
                            onValueChange = onEnabledChange
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = colors.onSurfaceVariant)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = stringResource(Res.string.purchase_reminders), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = stringResource(Res.string.purchase_reminders_description),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    // The whole row is the toggleable target, so the switch itself takes no clicks.
                    Switch(checked = settings.enabled, onCheckedChange = null)
                }
            }
            Surface(
                shape = cardShape(1, cardCount),
                color = colors.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    HorizontalDivider(color = colors.surfaceContainer, modifier = Modifier.padding(horizontal = 16.dp))
                    PurchaseCountRow(
                        count = settings.purchaseCount,
                        enabled = settings.enabled,
                        onCountChange = onPurchaseCountChange
                    )
                }
            }
            if (showNotifyAll) {
                Surface(
                    shape = cardShape(2, cardCount),
                    color = colors.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        HorizontalDivider(color = colors.surfaceContainer, modifier = Modifier.padding(horizontal = 16.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .clickable(role = Role.Button, onClick = onNotifyAllClick)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(Icons.Outlined.NotificationAdd, contentDescription = null, tint = colors.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(Res.string.notify_all_items),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.primary
                                )
                                Text(
                                    text = stringResource(Res.string.notify_all_items_description),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Numeric field for the purchase count; a valid count reaches [onCountChange] only when confirmed. */
@Composable
private fun PurchaseCountRow(count: Int, enabled: Boolean, onCountChange: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    // Restarts from the saved count whenever it changes, e.g. once it's first loaded.
    var text by remember(count) { mutableStateOf(count.toString()) }
    val isValid = text.toIntOrNull() in NotificationSettings.MIN_PURCHASE_COUNT..NotificationSettings.MAX_PURCHASE_COUNT
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(Icons.Outlined.History, contentDescription = null, tint = colors.onSurfaceVariant)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stringResource(Res.string.reminder_purchase_count), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = if (isValid) {
                    stringResource(Res.string.reminder_purchase_count_description)
                } else {
                    stringResource(
                        Res.string.reminder_purchase_count_invalid,
                        NotificationSettings.MIN_PURCHASE_COUNT,
                        NotificationSettings.MAX_PURCHASE_COUNT
                    )
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (isValid) colors.onSurfaceVariant else colors.error
            )
        }
        OutlinedTextField(
            value = text,
            onValueChange = { value ->
                text = value.filter(Char::isDigit).take(2)
            },
            enabled = enabled,
            isError = !isValid,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceContainerLowest,
                unfocusedContainerColor = colors.surfaceContainerLowest
            ),
            modifier = Modifier.width(72.dp)
        )
        val newCount = text.toIntOrNull()
        IconButton(
            onClick = { newCount?.let(onCountChange) },
            enabled = enabled && isValid && newCount != count
        ) {
            Icon(
                Icons.Outlined.Check,
                contentDescription = stringResource(Res.string.reminder_purchase_count_confirm)
            )
        }
    }
}

/** A titled grid of actions as tiles: icon, label and a short description. */
@Composable
private fun ActionGroup(title: String, enabled: Boolean, actions: List<Action>) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GroupTitle(title)
        actions.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.height(IntrinsicSize.Max)) {
                row.forEachIndexed { index, action ->
                    Surface(
                        onClick = action.onClick,
                        enabled = enabled,
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surfaceContainerLowest,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(action.icon, contentDescription = null, tint = if (index == 0) colors.primary else colors.tertiary)
                            Text(text = action.label, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            Text(text = action.description, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        }
                    }
                }
                if (row.size == 1) Box(modifier = Modifier.weight(1f))
            }
        }
    }
}
