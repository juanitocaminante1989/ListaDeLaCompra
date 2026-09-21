package com.example.listadelacompra.presentation.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.R
import com.example.listadelacompra.domain.model.AppLanguage
import com.example.listadelacompra.domain.model.ThemeMode
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val themeMode by viewModel.themeMode.collectAsState()
    val currentLanguage = viewModel.currentLanguage

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).padding(16.dp)) {
            Text(text = stringResource(R.string.theme))
            Column(modifier = Modifier.selectableGroup()) {
                RadioOptionRow(
                    label = stringResource(R.string.light),
                    selected = themeMode == ThemeMode.LIGHT,
                    onClick = { viewModel.onThemeModeSelected(ThemeMode.LIGHT) }
                )
                RadioOptionRow(
                    label = stringResource(R.string.dark),
                    selected = themeMode == ThemeMode.DARK,
                    onClick = { viewModel.onThemeModeSelected(ThemeMode.DARK) }
                )
            }

            Text(text = stringResource(R.string.language), modifier = Modifier.padding(top = 16.dp))
            Column(modifier = Modifier.selectableGroup()) {
                RadioOptionRow(
                    label = stringResource(R.string.language_spanish),
                    selected = currentLanguage == AppLanguage.SPANISH,
                    onClick = { viewModel.onLanguageSelected(AppLanguage.SPANISH) }
                )
                RadioOptionRow(
                    label = stringResource(R.string.language_english),
                    selected = currentLanguage == AppLanguage.ENGLISH,
                    onClick = { viewModel.onLanguageSelected(AppLanguage.ENGLISH) }
                )
            }
        }
    }
}

@Composable
private fun RadioOptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(text = label, modifier = Modifier.padding(start = 8.dp))
    }
}
