package com.example.listadelacompra.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.resources.Res
import com.example.listadelacompra.resources.roboto_bold
import com.example.listadelacompra.resources.roboto_italic
import com.example.listadelacompra.resources.roboto_medium
import com.example.listadelacompra.resources.roboto_regular
import org.jetbrains.compose.resources.Font

/**
 * Roboto, bundled so every platform shows the same face (iOS has no Roboto of its own).
 * There is no SemiBold file: SemiBold text falls back to Bold.
 */
@Composable
private fun robotoFontFamily(): FontFamily = FontFamily(
    Font(Res.font.roboto_regular, FontWeight.Normal),
    Font(Res.font.roboto_italic, FontWeight.Normal, FontStyle.Italic),
    Font(Res.font.roboto_medium, FontWeight.Medium),
    Font(Res.font.roboto_bold, FontWeight.Bold)
)

/** Material's type scale, all in Roboto. */
@Composable
fun appTypography(): Typography {
    val roboto = robotoFontFamily()
    return remember(roboto) {
        val base = Typography()
        Typography(
            displayLarge = base.displayLarge.copy(fontFamily = roboto),
            displayMedium = base.displayMedium.copy(fontFamily = roboto),
            displaySmall = base.displaySmall.copy(fontFamily = roboto),
            headlineLarge = base.headlineLarge.copy(fontFamily = roboto),
            headlineMedium = base.headlineMedium.copy(fontFamily = roboto),
            headlineSmall = base.headlineSmall.copy(fontFamily = roboto),
            titleLarge = base.titleLarge.copy(fontFamily = roboto),
            titleMedium = base.titleMedium.copy(fontFamily = roboto),
            titleSmall = base.titleSmall.copy(fontFamily = roboto),
            bodyLarge = TextStyle(
                fontFamily = roboto,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.5.sp
            ),
            bodyMedium = base.bodyMedium.copy(fontFamily = roboto),
            bodySmall = base.bodySmall.copy(fontFamily = roboto),
            labelLarge = base.labelLarge.copy(fontFamily = roboto),
            labelMedium = base.labelMedium.copy(fontFamily = roboto),
            labelSmall = base.labelSmall.copy(fontFamily = roboto)
        )
    }
}
