package dev.m3.calculator.ui.theme

import android.content.res.Configuration
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.m3.calculator.R
import dev.m3.calculator.data.AccentPreset
import dev.m3.calculator.data.ThemeMode

@Immutable
data class CalcPalette(
    val appBg: Color,
    val displayBg: Color,
    val digitBg: Color,
    val digitText: Color,
    val opBg: Color,
    val opText: Color,
    val acBg: Color,
    val acText: Color,
    val accent: Color,
    val accentText: Color,
    val accentInk: Color, // high-contrast accent for text/icons on elevated surfaces (>= 4.5:1)
    val mutedText: Color,
    val primaryText: Color,
    val surfaceElevated: Color,
    val surfaceChip: Color,
    val borderSubtle: Color,
    val keyRim: Color,
    val danger: Color,
    val success: Color,
    val isLight: Boolean
)

val AccentFills = mapOf(
    AccentPreset.PEACH to Color(0xFFF7A780),
    AccentPreset.OLIVE to Color(0xFFB9D15C),
    AccentPreset.SKY to Color(0xFF7CC9F5),
    AccentPreset.CORAL to Color(0xFFFF958E)
)

val AccentTexts = mapOf(
    AccentPreset.PEACH to Color(0xFF341608),
    AccentPreset.OLIVE to Color(0xFF222B05),
    AccentPreset.SKY to Color(0xFF072738),
    AccentPreset.CORAL to Color(0xFF3D0F0B)
)

val LightAccentInks = mapOf(
    AccentPreset.PEACH to Color(0xFF9E441A),
    AccentPreset.OLIVE to Color(0xFF4B5E0B),
    AccentPreset.SKY to Color(0xFF0D5E8F),
    AccentPreset.CORAL to Color(0xFFAB2A23)
)

fun resolveStaticPalette(mode: ThemeMode, accentPreset: AccentPreset): CalcPalette {
    val accent = AccentFills[accentPreset] ?: Color(0xFFF7A780)
    val accentText = AccentTexts[accentPreset] ?: Color(0xFF341608)
    return when (mode) {
        ThemeMode.AMOLED -> CalcPalette(
            appBg = Color(0xFF000000),
            displayBg = Color(0xFF121212),
            digitBg = Color(0xFF1C1C1C),
            digitText = Color(0xFFF4F4F4),
            opBg = Color(0xFF2C2C2C),
            opText = Color(0xFFFFFFFF),
            acBg = Color(0xFF3B4616),
            acText = Color(0xFFE9F6AE),
            accent = accent,
            accentText = accentText,
            accentInk = accent,
            mutedText = Color(0xFFA6A6A6),
            primaryText = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFF141414),
            surfaceChip = Color(0xFF252525),
            borderSubtle = Color(0x1EFFFFFF),
            keyRim = Color(0x14FFFFFF),
            danger = Color(0xFFFDA4AF),
            success = Color(0xFF6EE7B7),
            isLight = false
        )
        ThemeMode.SLATE -> CalcPalette(
            appBg = Color(0xFF0E1418),
            displayBg = Color(0xFF182228),
            digitBg = Color(0xFF1F2A31),
            digitText = Color(0xFFEBF2F6),
            opBg = Color(0xFF2B414D),
            opText = Color(0xFFF2F9FC),
            acBg = Color(0xFF2E5238),
            acText = Color(0xFFD1F7DC),
            accent = accent,
            accentText = accentText,
            accentInk = accent,
            mutedText = Color(0xFF9AB2BF),
            primaryText = Color(0xFFF4F9FC),
            surfaceElevated = Color(0xFF162026),
            surfaceChip = Color(0xFF24333C),
            borderSubtle = Color(0x1FD2EBFA),
            keyRim = Color(0x14E0F2FE),
            danger = Color(0xFFFDA4AF),
            success = Color(0xFF6EE7B7),
            isLight = false
        )
        ThemeMode.LIGHT -> CalcPalette(
            appBg = Color(0xFFFAF6F3),
            displayBg = Color(0xFFEFE5DF),
            digitBg = Color(0xFFFFFFFF),
            digitText = Color(0xFF2A1F1A),
            opBg = Color(0xFFEED4C5),
            opText = Color(0xFF3A2216),
            acBg = Color(0xFFDDE8AE),
            acText = Color(0xFF2E380B),
            accent = accent,
            accentText = accentText,
            accentInk = LightAccentInks[accentPreset] ?: Color(0xFF9E441A),
            mutedText = Color(0xFF5D4C44),
            primaryText = Color(0xFF231813),
            surfaceElevated = Color(0xFFF5ECE6),
            surfaceChip = Color(0xFFE7DAD2),
            borderSubtle = Color(0x222D1E14),
            keyRim = Color(0x10000000),
            danger = Color(0xFFB91C1C),
            success = Color(0xFF047857),
            isLight = true
        )
        else -> CalcPalette( // Warm Cocoa default matching exact mockup colors
            appBg = Color(0xFF16100D),
            displayBg = Color(0xFF231B16),
            digitBg = Color(0xFF281D17),
            digitText = Color(0xFFF5EBE6),
            opBg = Color(0xFF553A2C),
            opText = Color(0xFFF8EDE6),
            acBg = Color(0xFF3E4D1D),
            acText = Color(0xFFEDF3D2),
            accent = accent,
            accentText = accentText,
            accentInk = accent,
            mutedText = Color(0xFFC9B6AA),
            primaryText = Color(0xFFFAF2EE),
            surfaceElevated = Color(0xFF211814),
            surfaceChip = Color(0xFF382A23),
            borderSubtle = Color(0x1AFFF0E6),
            keyRim = Color(0x12FFF5EE),
            danger = Color(0xFFFDA4AF),
            success = Color(0xFF6EE7B7),
            isLight = false
        )
    }
}

val LocalCalcPalette = staticCompositionLocalOf { resolveStaticPalette(ThemeMode.COCOA, AccentPreset.PEACH) }

@OptIn(ExperimentalTextApi::class)
val OutfitDisplayFont: FontFamily = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    FontFamily(
        Font(R.font.outfit_variable, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(R.font.outfit_variable, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(R.font.outfit_variable, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(R.font.outfit_variable, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700)))
    )
} else {
    FontFamily(Font(R.font.outfit_variable, FontWeight.Medium))
}

@OptIn(ExperimentalTextApi::class)
val JakartaUiFont: FontFamily = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    FontFamily(
        Font(R.font.plus_jakarta_sans, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(R.font.plus_jakarta_sans, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(R.font.plus_jakarta_sans, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(R.font.plus_jakarta_sans, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700)))
    )
} else {
    FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
}

private val CalcTypography = Typography(
    displayLarge = TextStyle(fontFamily = OutfitDisplayFont, fontWeight = FontWeight.Medium, fontSize = 54.sp, fontFeatureSettings = "tnum"),
    headlineMedium = TextStyle(fontFamily = OutfitDisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, fontFeatureSettings = "tnum"),
    titleLarge = TextStyle(fontFamily = JakartaUiFont, fontWeight = FontWeight.SemiBold, fontSize = 19.sp),
    titleMedium = TextStyle(fontFamily = JakartaUiFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = JakartaUiFont, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    bodySmall = TextStyle(fontFamily = JakartaUiFont, fontWeight = FontWeight.Normal, fontSize = 12.sp),
    labelLarge = TextStyle(fontFamily = JakartaUiFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
    labelMedium = TextStyle(fontFamily = JakartaUiFont, fontWeight = FontWeight.Medium, fontSize = 11.5.sp)
)

@Composable
fun CalculatorTheme(
    themeMode: ThemeMode,
    accentPreset: AccentPreset,
    reduceMotion: Boolean,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val sysDark = (LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    val palette = androidx.compose.runtime.remember(themeMode, accentPreset, sysDark, context) {
        if (themeMode == ThemeMode.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val dyn = if (sysDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            CalcPalette(
                appBg = dyn.background,
                displayBg = dyn.surfaceContainerHigh,
                digitBg = if (sysDark) dyn.surfaceContainer else dyn.surfaceContainerLowest,
                digitText = dyn.onSurface,
                opBg = dyn.secondaryContainer,
                opText = dyn.onSecondaryContainer,
                acBg = dyn.tertiaryContainer,
                acText = dyn.onTertiaryContainer,
                accent = dyn.primary,
                accentText = dyn.onPrimary,
                accentInk = dyn.primary,
                mutedText = dyn.onSurfaceVariant,
                primaryText = dyn.onBackground,
                surfaceElevated = dyn.surfaceContainerLow,
                surfaceChip = dyn.surfaceContainerHighest,
                borderSubtle = dyn.outlineVariant.copy(alpha = 0.5f),
                keyRim = if (sysDark) Color(0x14FFFFFF) else Color(0x10000000),
                danger = dyn.error,
                success = if (sysDark) Color(0xFF6EE7B7) else Color(0xFF047857),
                isLight = !sysDark
            )
        } else {
            resolveStaticPalette(themeMode, accentPreset)
        }
    }

    val m3Scheme: ColorScheme = androidx.compose.runtime.remember(palette) {
        if (palette.isLight) {
            lightColorScheme(
                primary = palette.accent,
                onPrimary = palette.accentText,
                background = palette.appBg,
                onBackground = palette.primaryText,
                surface = palette.surfaceElevated,
                onSurface = palette.primaryText,
                surfaceVariant = palette.surfaceChip,
                onSurfaceVariant = palette.mutedText,
                outline = palette.borderSubtle,
                error = palette.danger
            )
        } else {
            darkColorScheme(
                primary = palette.accent,
                onPrimary = palette.accentText,
                background = palette.appBg,
                onBackground = palette.primaryText,
                surface = palette.surfaceElevated,
                onSurface = palette.primaryText,
                surfaceVariant = palette.surfaceChip,
                onSurfaceVariant = palette.mutedText,
                outline = palette.borderSubtle,
                error = palette.danger
            )
        }
    }

    CompositionLocalProvider(LocalCalcPalette provides palette) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = CalcTypography,
            content = content
        )
    }
}
