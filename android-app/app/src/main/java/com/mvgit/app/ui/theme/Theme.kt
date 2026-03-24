package com.mvgit.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
  primary = Color(0xFF0D5C63),
  secondary = Color(0xFFF4B942),
  tertiary = Color(0xFFEF8354),
  background = Color(0xFFF8F4EC),
  surface = Color(0xFFFFFBF5),
  onPrimary = Color.White,
  onSecondary = Color(0xFF2A2117),
  onBackground = Color(0xFF1B1B1B),
  onSurface = Color(0xFF1B1B1B)
)

@Composable
fun MvGitTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = LightColors,
    typography = MaterialTheme.typography,
    content = content
  )
}
