package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PaczekColorScheme =
  lightColorScheme(
    primary = StrawberryPink,
    onPrimary = Color.White,
    primaryContainer = StrawberryLight,
    onPrimaryContainer = CocoaInk,
    secondary = SkyBlue,
    onSecondary = Color.White,
    secondaryContainer = SkyBlueLight,
    onSecondaryContainer = CocoaInk,
    tertiary = GoldenDough,
    onTertiary = CocoaInk,
    tertiaryContainer = CreamSurface,
    onTertiaryContainer = CocoaInk,
    background = CreamBackground,
    onBackground = CocoaInk,
    surface = CardWhite,
    onSurface = CocoaInk,
    surfaceVariant = CreamSurface,
    onSurfaceVariant = CocoaMuted,
    error = DangerRed,
    onError = Color.White,
  )

val PaczekShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
  )

@Composable
fun PaczekJumpTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = PaczekColorScheme,
    typography = AppTypography,
    shapes = PaczekShapes,
    content = content,
  )
}
