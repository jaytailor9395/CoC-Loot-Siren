package com.coc.lootsiren.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF0B0E14)
val ObsidianSurface = Color(0xFF151B26)
val ObsidianCard = Color(0xFF1E2636)
val ClashGold = Color(0xFFF5B041)
val ClashGoldDark = Color(0xFFD68910)
val ElixirPurple = Color(0xFFD252E1)
val DarkElixirBlue = Color(0xFF3498DB)
val EmeraldGreen = Color(0xFF2ECC71)
val AlertRed = Color(0xFFE74C3C)
val TextPrimary = Color(0xFFF8F9F9)
val TextSecondary = Color(0xFFA6ACAF)

private val DarkGamingScheme = darkColorScheme(
    primary = ClashGold,
    onPrimary = Color(0xFF1A1200),
    secondary = ElixirPurple,
    tertiary = EmeraldGreen,
    background = ObsidianBg,
    surface = ObsidianSurface,
    surfaceVariant = ObsidianCard,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    error = AlertRed
)

@Composable
fun CoCLootSirenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkGamingScheme,
        content = content
    )
}
