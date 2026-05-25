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
    primary = CornGold,
    onPrimary = androidx.compose.ui.graphics.Color.Black,
    secondary = ChlorophyllGreen,
    onSecondary = androidx.compose.ui.graphics.Color.White,
    tertiary = TechLimeAccent,
    onTertiary = androidx.compose.ui.graphics.Color.Black,
    background = FieldDarkBg,
    onBackground = androidx.compose.ui.graphics.Color.White,
    surface = CardForestGreen,
    onSurface = androidx.compose.ui.graphics.Color.White
  )

private val LightColorScheme =
  lightColorScheme(
    primary = ChlorophyllGreen,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    secondary = CornGold,
    onSecondary = androidx.compose.ui.graphics.Color.Black,
    tertiary = ChlorophyllGreenDark,
    background = androidx.compose.ui.graphics.Color(0xFFF4F9F6),
    onBackground = androidx.compose.ui.graphics.Color(0xFF0C1911),
    surface = androidx.compose.ui.graphics.Color.White,
    onSurface = androidx.compose.ui.graphics.Color(0xFF0C1911)
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Force beautiful agricultural branding instead of generic system hues
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
