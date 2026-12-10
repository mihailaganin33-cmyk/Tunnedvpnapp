package app.tunned.vpn.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import app.tunned.vpn.data.Settings

class Palette(val bg: Color, val card: Color, val border: Color, val text: Color, val sub: Color, val chip: Color)

val DarkPalette = Palette(
    bg = Color(0xFF000000), card = Color(0xFF0B0B0D), border = Color(0xFF1E1E25),
    text = Color(0xFFFFFFFF), sub = Color(0xFF8B8B96), chip = Color(0xFF17171C),
)
val LightPalette = Palette(
    bg = Color(0xFFF3F4F8), card = Color(0xFFFFFFFF), border = Color(0xFFE2E4EB),
    text = Color(0xFF0E0F13), sub = Color(0xFF6A6E7A), chip = Color(0xFFECEEF3),
)
val LocalPalette = staticCompositionLocalOf { DarkPalette }

val Accents = listOf(
    Color(0xFF5B8DEF) to "Синий",
    Color(0xFF8B7CF6) to "Фиолетовый",
    Color(0xFF34D399) to "Мятный",
    Color(0xFFFFA24C) to "Оранжевый",
    Color(0xFFFF6B9D) to "Розовый",
    Color(0xFF22D3EE) to "Бирюзовый",
)

val Good = Color(0xFF4ADE80)
val Warn = Color(0xFFFBBF24)
val Bad = Color(0xFFF87171)

@Composable
fun isDark(s: Settings): Boolean = when (s.theme) {
    "light" -> false
    "system" -> isSystemInDarkTheme()
    else -> true
}

@Composable
fun TunnedTheme(s: Settings, dark: Boolean, content: @Composable () -> Unit) {
    val accent = Accents.getOrElse(s.accent) { Accents[0] }.first
    val p = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) {
        darkColorScheme(primary = accent, background = p.bg, surface = p.card, onSurface = p.text, onBackground = p.text)
    } else {
        lightColorScheme(primary = accent, background = p.bg, surface = p.card, onSurface = p.text, onBackground = p.text)
    }
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
