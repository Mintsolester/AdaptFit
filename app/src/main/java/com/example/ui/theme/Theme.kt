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
    primary = AthleticOrange,
    secondary = AthleticLime,
    tertiary = WarmCoral,
    background = DeepMidnightBlue,
    surface = SurfaceCardBlue,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    onSecondary = androidx.compose.ui.graphics.Color.Black,
    onBackground = TextLightGray,
    onSurface = TextLightGray
  )

private val LightColorScheme =
  darkColorScheme( // We enforce a modern dark athletic mood even on light mode for high-contrast safety!
    primary = AthleticOrange,
    secondary = AthleticLime,
    tertiary = WarmCoral,
    background = DeepMidnightBlue,
    surface = SurfaceCardBlue,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    onSecondary = androidx.compose.ui.graphics.Color.Black,
    onBackground = TextLightGray,
    onSurface = TextLightGray
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force dark fitness vibe
  dynamicColor: Boolean = false, // Preserve brand character
  content: @Composable () -> Unit,
) {
  val colorScheme = DarkColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
