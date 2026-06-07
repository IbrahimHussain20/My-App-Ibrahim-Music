package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = CrimsonRed,
    secondary = DarkRed,
    tertiary = IceWhite,
    background = CharcoalBlack,
    surface = ObsidianGrey,
    surfaceVariant = SlateGrey,
    onPrimary = IceWhite,
    onSecondary = IceWhite,
    onBackground = IceWhite,
    onSurface = IceWhite,
    onSurfaceVariant = IceWhite
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force premium dark mode theme for YouTube Music vibe
  dynamicColor: Boolean = false, // Use our custom handcrafted colors for consistency
  content: @Composable () -> Unit,
) {
  val colorScheme = DarkColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
