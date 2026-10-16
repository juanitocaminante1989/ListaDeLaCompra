package com.example.listadelacompra.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.resources.Res
import com.example.listadelacompra.resources.manrope_bold
import com.example.listadelacompra.resources.manrope_extrabold
import com.example.listadelacompra.resources.manrope_medium
import com.example.listadelacompra.resources.manrope_regular
import com.example.listadelacompra.resources.manrope_semibold
import org.jetbrains.compose.resources.Font

/**
 * Manrope, bundled so every platform shows the same face. There is no italic: italic text is
 * slanted by the platform.
 */
@Composable
private fun manropeFontFamily(): FontFamily = FontFamily(
    Font(Res.font.manrope_regular, FontWeight.Normal),
    Font(Res.font.manrope_medium, FontWeight.Medium),
    Font(Res.font.manrope_semibold, FontWeight.SemiBold),
    Font(Res.font.manrope_bold, FontWeight.Bold),
    Font(Res.font.manrope_extrabold, FontWeight.ExtraBold)
)

/** Material's type scale in Manrope, with heavier, tighter headings. */
@Composable
fun appTypography(): Typography {
    val manrope = manropeFontFamily()
    return remember(manrope) {
        val base = Typography()
        val heading = FontWeight.ExtraBold
        Typography(
            displayLarge = base.displayLarge.copy(fontFamily = manrope, fontWeight = heading, letterSpacing = (-1).sp),
            displayMedium = base.displayMedium.copy(fontFamily = manrope, fontWeight = heading, letterSpacing = (-1).sp),
            displaySmall = base.displaySmall.copy(fontFamily = manrope, fontWeight = heading, letterSpacing = (-0.5).sp),
            headlineLarge = base.headlineLarge.copy(fontFamily = manrope, fontWeight = heading, letterSpacing = (-0.5).sp),
            headlineMedium = base.headlineMedium.copy(fontFamily = manrope, fontWeight = heading),
            headlineSmall = base.headlineSmall.copy(fontFamily = manrope, fontWeight = heading),
            titleLarge = base.titleLarge.copy(fontFamily = manrope, fontWeight = FontWeight.ExtraBold),
            titleMedium = base.titleMedium.copy(fontFamily = manrope, fontWeight = FontWeight.Bold),
            titleSmall = base.titleSmall.copy(fontFamily = manrope, fontWeight = FontWeight.Bold),
            bodyLarge = TextStyle(
                fontFamily = manrope,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.sp
            ),
            bodyMedium = base.bodyMedium.copy(fontFamily = manrope, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
            bodySmall = base.bodySmall.copy(fontFamily = manrope, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
            labelLarge = base.labelLarge.copy(fontFamily = manrope, fontWeight = FontWeight.Bold),
            labelMedium = base.labelMedium.copy(fontFamily = manrope, fontWeight = FontWeight.Bold),
            labelSmall = base.labelSmall.copy(fontFamily = manrope, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
        )
    }
}
