package com.example.listadelacompra.presentation.common

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.example.listadelacompra.resources.Res
import com.example.listadelacompra.resources.share_as_app
import com.example.listadelacompra.resources.share_as_app_description
import com.example.listadelacompra.resources.share_as_text
import com.example.listadelacompra.resources.share_as_text_description
import org.jetbrains.compose.resources.stringResource

/** How something is shared: as plain text anyone can read, or as a file in the app's own format. */
enum class ShareFormat { TEXT, APP_FILE }

/**
 * Asks how to share: as plain text, or as a file that opens the app on the other side so it can be
 * added there. Choosing closes the sheet; share once it's gone (e.g. from a `LaunchedEffect`), as
 * on iOS the share sheet doesn't show over a closing one.
 */
@Composable
fun ShareFormatSheet(
    title: String,
    onSelect: (ShareFormat) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    AppSheet(title = title, onDismiss = onDismiss) {
        // Both options read as one card, without the sheet's spacing between them.
        Column {
            ListRow(
                title = stringResource(Res.string.share_as_text),
                meta = stringResource(Res.string.share_as_text_description),
                shape = cardShape(0, 2),
                showDivider = false,
                onClick = {
                    onDismiss()
                    onSelect(ShareFormat.TEXT)
                },
                leading = { RowIcon(Icons.AutoMirrored.Outlined.FormatListBulleted, colors.secondaryContainer, colors.onSecondaryContainer) }
            )
            ListRow(
                title = stringResource(Res.string.share_as_app),
                meta = stringResource(Res.string.share_as_app_description),
                shape = cardShape(1, 2),
                showDivider = true,
                onClick = {
                    onDismiss()
                    onSelect(ShareFormat.APP_FILE)
                },
                leading = { RowIcon(Icons.Outlined.ShoppingBasket, colors.primaryContainer, colors.onPrimaryContainer) }
            )
        }
    }
}
