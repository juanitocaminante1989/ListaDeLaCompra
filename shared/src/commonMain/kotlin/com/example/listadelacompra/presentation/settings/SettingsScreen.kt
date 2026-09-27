package com.example.listadelacompra.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.resources.*
import com.example.listadelacompra.domain.model.AppLanguage
import com.example.listadelacompra.domain.model.ThemeMode
import com.example.listadelacompra.presentation.common.BackButton
import com.example.listadelacompra.presentation.common.ScreenTitle
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.ui.theme.DisplayFontFamily
import org.koin.compose.viewmodel.koinViewModel

private class Option(val label: String, val icon: ImageVector, val selected: Boolean, val onClick: () -> Unit)

@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val themeMode by viewModel.themeMode.collectAsState()
    val currentLanguage by viewModel.currentLanguage.collectAsState()

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BackButton(onBackClick)
            ScreenTitle(title = stringResource(Res.string.settings))
            OptionGroup(
                title = stringResource(Res.string.theme),
                options = listOf(
                    Option(stringResource(Res.string.light), Icons.Outlined.LightMode, themeMode == ThemeMode.LIGHT) {
                        viewModel.onThemeModeSelected(ThemeMode.LIGHT)
                    },
                    Option(stringResource(Res.string.dark), Icons.Outlined.DarkMode, themeMode == ThemeMode.DARK) {
                        viewModel.onThemeModeSelected(ThemeMode.DARK)
                    }
                )
            )
            OptionGroup(
                title = stringResource(Res.string.language),
                options = listOf(
                    Option(
                        stringResource(Res.string.language_spanish),
                        Icons.Outlined.Translate,
                        currentLanguage == AppLanguage.SPANISH
                    ) { viewModel.onLanguageSelected(AppLanguage.SPANISH) },
                    Option(
                        stringResource(Res.string.language_english),
                        Icons.Outlined.Translate,
                        currentLanguage == AppLanguage.ENGLISH
                    ) { viewModel.onLanguageSelected(AppLanguage.ENGLISH) }
                )
            )
        }
    }
}

/** A titled card of mutually exclusive options. */
@Composable
private fun OptionGroup(title: String, options: List<Option>) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 19.sp,
            modifier = Modifier.padding(start = 4.dp, top = 8.dp)
        )
        Column(modifier = Modifier.selectableGroup()) {
            options.forEachIndexed { index, option ->
                Surface(
                    shape = cardShape(index, options.size),
                    color = colors.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        if (index > 0) {
                            HorizontalDivider(color = colors.surfaceContainer, modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .selectable(selected = option.selected, role = Role.RadioButton, onClick = option.onClick)
                                .padding(start = 16.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(option.icon, contentDescription = null, tint = colors.onSurfaceVariant)
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (option.selected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            // The whole row is the selectable target, so the radio itself takes no clicks.
                            RadioButton(selected = option.selected, onClick = null)
                        }
                    }
                }
            }
        }
    }
}
