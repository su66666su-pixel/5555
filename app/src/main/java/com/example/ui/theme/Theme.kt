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

private val GoldenRoyalColorScheme = darkColorScheme(
  primary = GoldNeon,
  onPrimary = BlackPitch,
  secondary = GoldRoyal,
  onSecondary = BlackPitch,
  tertiary = GoldBrilliant,
  onTertiary = BlackCarbon,
  background = BlackPitch,
  onBackground = GoldBrilliant,
  surface = BlackCarbon,
  onSurface = GoldBrilliant,
  surfaceVariant = BlackCard,
  onSurfaceVariant = GoldNeon,
  outline = GoldMuted,
  error = RedAlert,
  onError = BlackPitch
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force Dark Theme for Golden Royal aesthetics
  dynamicColor: Boolean = false, // Always enforce our private Golden Royal branding
  content: @Composable () -> Unit,
) {
  val colorScheme = GoldenRoyalColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
