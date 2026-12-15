package com.aslns.ambientnoise

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

fun ColorScheme.ambientNight(): ColorScheme = copy(
  primary = Color(0xFFF2C94C), onPrimary = Color(0xFF211900),
  primaryContainer = Color(0xFF493B0C), onPrimaryContainer = Color(0xFFFFE7A5),
  inversePrimary = Color(0xFF725D16),
  secondary = Color(0xFFE36060), onSecondary = Color(0xFF310909),
  secondaryContainer = Color(0xFF502020), onSecondaryContainer = Color(0xFFFFCDC8),
  tertiary = Color(0xFFDCA36B), onTertiary = Color(0xFF302012),
  tertiaryContainer = Color(0xFF513720), onTertiaryContainer = Color(0xFFFFDCBA),
  background = Color(0xFF0C0B0B), onBackground = Color(0xFFF3ECE7),
  surface = Color(0xFF0C0B0B), onSurface = Color(0xFFF3ECE7),
  surfaceVariant = Color(0xFF392A29), onSurfaceVariant = Color(0xFFD5BFBA),
  surfaceTint = Color(0xFFF2C94C), inverseSurface = Color(0xFFF3ECE7),
  inverseOnSurface = Color(0xFF201817), outline = Color(0xFF8B6C64),
  outlineVariant = Color(0xFF51403C), scrim = Color.Black,
  error = Color(0xFFF2A49F), onError = Color(0xFF3B0D0A),
  errorContainer = Color(0xFF60302C), onErrorContainer = Color(0xFFFFDAD6),
  surfaceBright = Color(0xFF3D2F2D), surfaceDim = Color(0xFF0C0B0B),
  surfaceContainerLowest = Color(0xFF080707), surfaceContainerLow = Color(0xFF151111),
  surfaceContainer = Color(0xFF1D1717), surfaceContainerHigh = Color(0xFF281E1D),
  surfaceContainerHighest = Color(0xFF342624),
)
