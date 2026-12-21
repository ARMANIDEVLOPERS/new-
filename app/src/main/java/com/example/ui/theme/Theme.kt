package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ApexDarkColorScheme = darkColorScheme(
  primary = ApexCrimson,
  onPrimary = CrispWhite,
  primaryContainer = ApexCrimsonSoft,
  onPrimaryContainer = CrispWhite,
  secondary = NitroCyan,
  onSecondary = CarbonVoid,
  secondaryContainer = NitroCyanSoft,
  onSecondaryContainer = NitroCyan,
  tertiary = SolarGold,
  onTertiary = CarbonVoid,
  background = CarbonVoid,
  onBackground = CrispWhite,
  surface = CarbonSurface,
  onSurface = CrispWhite,
  surfaceVariant = CarbonSurfaceHigh,
  onSurfaceVariant = MistSlate,
  outline = CarbonBorder,
  error = ApexCrimson,
  onError = CrispWhite
)

private val ApexShapes = Shapes(
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyApplicationTheme(
  content: @Composable () -> Unit
) {
  MaterialTheme(
    colorScheme = ApexDarkColorScheme,
    typography = Typography,
    shapes = ApexShapes,
    content = content
  )
}
