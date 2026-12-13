package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
  primary = ClinicalTeal,
  onPrimary = OnClinicalTeal,
  primaryContainer = ClinicalTealContainer,
  onPrimaryContainer = OnClinicalTealContainer,
  secondary = MedicalSlate,
  onSecondary = OnMedicalSlate,
  secondaryContainer = MedicalSlateContainer,
  onSecondaryContainer = OnMedicalSlateContainer,
  tertiary = DiagnosticCoral,
  onTertiary = OnDiagnosticCoral,
  tertiaryContainer = DiagnosticCoralContainer,
  onTertiaryContainer = OnDiagnosticCoralContainer,
  background = ClinicalBackgroundLight,
  onBackground = OnClinicalBackgroundLight,
  surface = ClinicalSurfaceLight,
  onSurface = OnClinicalBackgroundLight,
  surfaceVariant = ClinicalSurfaceVariantLight,
  onSurfaceVariant = OnClinicalSurfaceVariantLight,
  outline = ClinicalOutlineLight,
)

private val DarkColorScheme = darkColorScheme(
  primary = ClinicalTealDark,
  onPrimary = OnClinicalTealDark,
  primaryContainer = ClinicalTealContainerDark,
  onPrimaryContainer = OnClinicalTealContainerDark,
  secondary = MedicalSlateDark,
  onSecondary = OnMedicalSlateDark,
  secondaryContainer = MedicalSlateContainerDark,
  onSecondaryContainer = OnMedicalSlateContainerDark,
  tertiary = DiagnosticCoralDark,
  onTertiary = OnDiagnosticCoralDark,
  tertiaryContainer = DiagnosticCoralContainerDark,
  onTertiaryContainer = OnDiagnosticCoralContainerDark,
  background = ClinicalBackgroundDark,
  onBackground = OnClinicalBackgroundDark,
  surface = ClinicalSurfaceDark,
  onSurface = OnClinicalBackgroundDark,
  surfaceVariant = ClinicalSurfaceVariantDark,
  onSurfaceVariant = OnClinicalSurfaceVariantDark,
  outline = ClinicalOutlineDark,
)

val AppShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AsmlTestTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
