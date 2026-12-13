package com.example.listadelacompra.presentation.labelscan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.domain.label.LabelInfo
import com.example.listadelacompra.domain.label.LabelParser
import com.example.listadelacompra.presentation.common.BackButton
import com.example.listadelacompra.presentation.common.ScreenTitle
import com.example.listadelacompra.presentation.common.rememberLabelScanner
import com.example.listadelacompra.presentation.common.rememberTextSharer
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Reads a product's label with the camera: the text read goes in a field the user can correct,
 * and what the parser finds in it (health mark and its province, lot, expiry date, origin) is
 * shown under it, parsed again at every change. Nothing is saved; the result can be shared.
 */
@Composable
fun LabelScanScreen(onBackClick: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var scanned by rememberSaveable { mutableStateOf(false) }
    val scan = rememberLabelScanner { read ->
        text = read
        scanned = true
    }
    val share = rememberTextSharer()
    val info = remember(text) { LabelParser.parse(text) }
    val colors = MaterialTheme.colorScheme
    val noValue = stringResource(Res.string.label_scan_not_found)
    val rows = labelRows(info).map { (label, value) -> stringResource(label) to (value ?: noValue) }
    val summary = rows.joinToString("\n") { (label, value) -> "$label: $value" }

    Scaffold(containerColor = colors.background) { innerPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp)
        ) {
            BackButton(onClick = onBackClick)
            ScreenTitle(
                title = stringResource(Res.string.label_scan_title),
                subtitle = stringResource(Res.string.label_scan_subtitle)
            )
            Button(onClick = scan, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = null)
                Text(
                    stringResource(Res.string.label_scan_button),
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            if (scanned && text.isBlank()) {
                Text(
                    stringResource(Res.string.label_scan_no_text),
                    color = colors.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(stringResource(Res.string.label_scan_text)) },
                minLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            if (text.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { (label, value) ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.weight(0.4f)
                            )
                            Text(
                                value,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(0.6f)
                            )
                        }
                    }
                    if (info.healthMark != null) {
                        Text(
                            stringResource(Res.string.label_scan_mark_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(onClick = { share(summary) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Share, contentDescription = null)
                    Text(
                        stringResource(Res.string.label_scan_share),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }
    }
}

/** The rows to show: the label of each field and its value, null when the text hadn't it. */
private fun labelRows(info: LabelInfo): List<Pair<StringResource, String?>> {
    val mark = info.healthMark
    val markText = mark?.let { "ES ${it.text} CE" }
    val province = mark?.let { it.province ?: it.provinceCode }
    return listOf(
        Res.string.label_scan_health_mark to markText,
        Res.string.label_scan_province to province,
        Res.string.label_scan_born to info.bornIn,
        Res.string.label_scan_raised to info.raisedIn,
        Res.string.label_scan_slaughtered to info.slaughteredIn,
        Res.string.label_scan_origin to info.origin,
        Res.string.label_scan_lot to info.lot,
        Res.string.label_scan_expiry to info.expiry
    )
}
