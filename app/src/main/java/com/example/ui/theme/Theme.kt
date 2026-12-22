package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val InviteCraftLightColorScheme =
  lightColorScheme(
    primary = RoyalPlum,
    onPrimary = Color.White,
    primaryContainer = RoyalPlumContainer,
    onPrimaryContainer = OnRoyalPlumContainer,
    secondary = AntiqueGold,
    onSecondary = Color.White,
    secondaryContainer = AntiqueGoldSoft,
    onSecondaryContainer = OnAntiqueGoldContainer,
    tertiary = RoyalPlumDark,
    onTertiary = Color.White,
    background = AlabasterBg,
    onBackground = CharcoalInk,
    surface = PureCardSurface,
    onSurface = CharcoalInk,
    surfaceVariant = WarmPaperSurfaceVariant,
    onSurfaceVariant = SlateMutedInk,
    outline = SlateMutedInk,
    outlineVariant = WarmHairlineOutline,
  )

private val InviteCraftDarkColorScheme =
  darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Color(0xFF281662),
    primaryContainer = Color(0xFF3F2B83),
    onPrimaryContainer = Color(0xFFEAE3FF),
    secondary = DarkSecondary,
    onSecondary = Color(0xFF3D2C05),
    secondaryContainer = Color(0xFF56400C),
    onSecondaryContainer = Color(0xFFFBE7BA),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedInk,
    outline = DarkMutedInk,
    outlineVariant = Color(0xFF3B3647),
  )

@Composable
fun InviteCraftTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) InviteCraftDarkColorScheme else InviteCraftLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = InviteCraftTypography,
    shapes = InviteCraftShapes,
    content = content,
  )
}
