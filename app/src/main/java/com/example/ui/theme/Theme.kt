package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp

@Immutable
data class CustomPaletteConfig(
    val backgroundHex: String = DEFAULT_BG_HEX,
    val primaryHex: String = DEFAULT_PRIMARY_HEX,
    val secondaryHex: String = DEFAULT_SECONDARY_HEX,
) {
    val backgroundColor: Color get() = parsePaletteColor(backgroundHex, Color(0xFF0B0D11))
    val primaryColor: Color get() = parsePaletteColor(primaryHex, Color(0xFF7B9AFF))
    val secondaryColor: Color get() = parsePaletteColor(secondaryHex, Color(0xFFF5B942))

    fun toColorScheme(): ColorScheme {
        val bg = backgroundColor
        val isDarkBg = bg.luminance() < 0.45f
        val primary = primaryColor
        val secondary = secondaryColor
        val onBg = if (isDarkBg) Color(0xFFF4F6FA) else Color(0xFF14161A)
        val onBgMuted = if (isDarkBg) lerp(bg, Color.White, 0.62f) else lerp(bg, Color.Black, 0.56f)
        val surface = if (isDarkBg) lerp(bg, Color.White, 0.045f) else lerp(bg, Color.Black, 0.03f)
        val surfaceVariant = if (isDarkBg) lerp(bg, Color.White, 0.09f) else lerp(bg, Color.Black, 0.06f)
        val surfaceHigh = if (isDarkBg) lerp(bg, Color.White, 0.13f) else lerp(bg, Color.Black, 0.09f)
        val outline = if (isDarkBg) lerp(bg, Color.White, 0.18f) else lerp(bg, Color.Black, 0.18f)
        val outlineSubtle = if (isDarkBg) lerp(bg, Color.White, 0.11f) else lerp(bg, Color.Black, 0.11f)
        val onPrimary = if (primary.luminance() > 0.42f) Color(0xFF0E1117) else Color(0xFFFFFFFF)
        val onSecondary = if (secondary.luminance() > 0.42f) Color(0xFF17130A) else Color(0xFFFFFFFF)
        val primaryContainer = lerp(bg, primary, 0.22f)
        val secondaryContainer = lerp(bg, secondary, 0.22f)
        val tertiary = if (isDarkBg) Color(0xFF4ADE80) else Color(0xFF16A34A)
        val tertiaryContainer = lerp(bg, tertiary, 0.22f)
        val error = if (isDarkBg) Color(0xFFFB7185) else Color(0xFFE11D48)

        return darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = if (primaryContainer.luminance() > 0.45f) Color(0xFF10131A) else lerp(primary, Color.White, 0.7f),
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = if (secondaryContainer.luminance() > 0.45f) Color(0xFF15120B) else lerp(secondary, Color.White, 0.7f),
            tertiary = tertiary,
            onTertiary = if (tertiary.luminance() > 0.45f) Color(0xFF062111) else Color.White,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = if (tertiaryContainer.luminance() > 0.45f) Color(0xFF062111) else lerp(tertiary, Color.White, 0.7f),
            background = bg,
            onBackground = onBg,
            surface = surface,
            onSurface = onBg,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onBgMuted,
            surfaceContainerLowest = bg,
            surfaceContainerLow = surface,
            surfaceContainer = surfaceVariant,
            surfaceContainerHigh = surfaceHigh,
            surfaceContainerHighest = surfaceHigh,
            outline = outline,
            outlineVariant = outlineSubtle,
            error = error,
            onError = Color(0xFF12080B),
            errorContainer = lerp(bg, error, 0.22f),
            onErrorContainer = Color(0xFFFFD9DE),
        )
    }

    companion object {
        const val DEFAULT_BG_HEX = "#0B0D11"
        const val DEFAULT_PRIMARY_HEX = "#7B9AFF"
        const val DEFAULT_SECONDARY_HEX = "#F5B942"

        val DEFAULT = CustomPaletteConfig()

        val BACKGROUND_SWATCHES = listOf(
            "#0B0D11", // 夜空黑
            "#000000", // 純黑 OLED
            "#091210", // 深灰綠
            "#120E0C", // 暖炭灰
            "#120D18", // 暮光紫黑
            "#08111F", // 深海藍
            "#16181D", // 石墨灰
        )

        val ACCENT_SWATCHES = listOf(
            "#7B9AFF", // 鈷藍
            "#4BE0B0", // 薄荷綠
            "#FF9B54", // 日落橘
            "#F5B942", // 琥珀黃
            "#FB7185", // 珊瑚粉
            "#C084FC", // 薰衣草紫
            "#38BDF8", // 天空藍
            "#4ADE80", // 翠綠
            "#F4F4F6", // 極簡銀白
        )

        fun parsePaletteColor(hex: String, fallback: Color): Color {
            val clean = hex.trim().let { if (it.startsWith("#")) it else "#$it" }
            if (!clean.matches(Regex("^#[0-9a-fA-F]{6}$"))) return fallback
            return runCatching { Color(android.graphics.Color.parseColor(clean)) }.getOrDefault(fallback)
        }

        fun normalizeHex(raw: String): String? {
            val stripped = raw.trim().removePrefix("#").uppercase()
            if (!stripped.matches(Regex("^[0-9A-F]{6}$"))) return null
            return "#$stripped"
        }

        fun colorToHex(color: Color): String {
            val rgb = color.toArgb() and 0xFFFFFF
            return String.format("#%06X", rgb)
        }
    }
}

val HoldOnShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun HoldOnTheme(
    palette: CustomPaletteConfig = CustomPaletteConfig.DEFAULT,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = palette.toColorScheme(),
        typography = HoldOnTypography,
        shapes = HoldOnShapes,
        content = content,
    )
}
