package br.com.fiocodex.app.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import br.com.fiocodex.app.data.ThemePreference

@Immutable
data class FioPalette(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val subtle: Color,
    val codexBg: Color,
    val codexBorder: Color,
    val border: Color,
    val borderStrong: Color,
    val text: Color,
    val textSec: Color,
    val textTri: Color,
    val white: Color,
    val primary: Color,
    val primaryBtn: Color,
    val primarySoft: Color,
    val linkedin: Color,
    val linkedinAv: Color,
    val syncra: Color,
    val syncraSoft: Color,
    val syncraBorder: Color,
    val dia: Color,
    val diaSoft: Color,
    val diaBorder: Color,
    val proj: Color,
    val projSoft: Color,
    val ok: Color,
    val okBtn: Color,
    val okBg: Color,
    val okBorder: Color,
    val warn: Color,
    val warnBg: Color,
    val warnBorder: Color,
    val err: Color,
    val errBtn: Color,
    val errBg: Color,
    val errBorder: Color,
    val diffRem: Color,
    val diffAdd: Color
)

val LightFioPalette = FioPalette(
    isDark = false,
    canvas = Color(0xFFF7F7F5),
    surface = Color(0xFFFFFFFF),
    subtle = Color(0xFFF0F1EE),
    codexBg = Color(0xFFEEF2FF),
    codexBorder = Color(0xFFD5DFFF),
    border = Color(0xFFE4E6E1),
    borderStrong = Color(0xFFC8CCC3),
    text = Color(0xFF14171A),
    textSec = Color(0xFF525A65),
    textTri = Color(0xFF5C6573),
    white = Color(0xFFFFFFFF),
    primary = Color(0xFF2F5BEA),
    primaryBtn = Color(0xFF2F5BEA),
    primarySoft = Color(0xFFE8EEFF),
    linkedin = Color(0xFF0A66C2),
    linkedinAv = Color(0xFF0A66C2),
    syncra = Color(0xFF6D28D9),
    syncraSoft = Color(0xFFF3E8FF),
    syncraBorder = Color(0xFFD8B4FE),
    dia = Color(0xFF0F766E),
    diaSoft = Color(0xFFCCFBF1),
    diaBorder = Color(0xFF99F6E4),
    proj = Color(0xFF3730A3),
    projSoft = Color(0xFFE0E7FF),
    ok = Color(0xFF15803D),
    okBtn = Color(0xFF15803D),
    okBg = Color(0xFFDCFCE7),
    okBorder = Color(0xFF86EFAC),
    warn = Color(0xFFB45309),
    warnBg = Color(0xFFFEF3C7),
    warnBorder = Color(0xFFF59E0B),
    err = Color(0xFFB91C1C),
    errBtn = Color(0xFFB91C1C),
    errBg = Color(0xFFFEE2E2),
    errBorder = Color(0xFFFCA5A5),
    diffRem = Color(0xFFFFE4E6),
    diffAdd = Color(0xFFDCFCE7)
)

val DarkFioPalette = FioPalette(
    isDark = true,
    canvas = Color(0xFF0F1115),
    surface = Color(0xFF171A21),
    subtle = Color(0xFF222834),
    codexBg = Color(0xFF1A2138),
    codexBorder = Color(0xFF2E3B63),
    border = Color(0xFF292F3B),
    borderStrong = Color(0xFF3E4759),
    text = Color(0xFFF2F4F8),
    textSec = Color(0xFFA4AEBC),
    textTri = Color(0xFF909BB0),
    white = Color(0xFFFFFFFF),
    primary = Color(0xFF6B8FFF),
    primaryBtn = Color(0xFF3B66F5),
    primarySoft = Color(0xFF1D294A),
    linkedin = Color(0xFF60A5FA),
    linkedinAv = Color(0xFF0A66C2),
    syncra = Color(0xFFB794F4),
    syncraSoft = Color(0xFF261B3D),
    syncraBorder = Color(0xFF4C3378),
    dia = Color(0xFF2DD4BF),
    diaSoft = Color(0xFF132E2B),
    diaBorder = Color(0xFF1E4E48),
    proj = Color(0xFF818CF8),
    projSoft = Color(0xFF1F2247),
    ok = Color(0xFF4ADE80),
    okBtn = Color(0xFF15803D),
    okBg = Color(0xFF132A1C),
    okBorder = Color(0xFF1F5134),
    warn = Color(0xFFFBBF24),
    warnBg = Color(0xFF2E220D),
    warnBorder = Color(0xFF854D0E),
    err = Color(0xFFF87171),
    errBtn = Color(0xFFDC2626),
    errBg = Color(0xFF33151A),
    errBorder = Color(0xFF7F1D1D),
    diffRem = Color(0xFF3A1820),
    diffAdd = Color(0xFF143020)
)

val LocalFioPalette = staticCompositionLocalOf { LightFioPalette }

private val FioTypography = Typography(
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold),
    bodyMedium = TextStyle(fontSize = 13.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontSize = 11.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 10.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun FioCodexTheme(
    themePreference: ThemePreference,
    content: @Composable () -> Unit
) {
    val useDark = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }
    val palette = if (useDark) DarkFioPalette else LightFioPalette
    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = Color(0xFF0B132B),
            background = palette.canvas,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.subtle,
            onSurfaceVariant = palette.textSec,
            outline = palette.border,
            error = palette.err,
            onError = Color(0xFF2B0A0D)
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.white,
            background = palette.canvas,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.subtle,
            onSurfaceVariant = palette.textSec,
            outline = palette.border,
            error = palette.err,
            onError = palette.white
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !useDark
            insetsController.isAppearanceLightNavigationBars = !useDark
        }
    }

    CompositionLocalProvider(LocalFioPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FioTypography,
            content = content
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object FioTheme {
    val palette: FioPalette
        @Composable get() = LocalFioPalette.current
}
