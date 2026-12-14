package com.example.pizzeriaapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val EsquemaClaro: ColorScheme = lightColorScheme(
    primary = Tomate,
    onPrimary = SobreTomate,
    primaryContainer = TomateSuave,
    onPrimaryContainer = SobreTomateSuave,
    secondary = Naranja,
    onSecondary = SobreNaranja,
    secondaryContainer = NaranjaSuave,
    onSecondaryContainer = SobreNaranjaSuave,
    tertiary = Mostaza,
    onTertiary = SobreMostaza,
    tertiaryContainer = Queso,
    onTertiaryContainer = SobreQueso,
    background = Crema,
    onBackground = SobreCrema,
    surface = Crema,
    onSurface = SobreCrema,
    surfaceVariant = CremaVariante,
    onSurfaceVariant = SobreCremaVariante,
)

private val EsquemaOscuro: ColorScheme = darkColorScheme(
    primary = TomateClaro,
    onPrimary = SobreTomateClaro,
    primaryContainer = TomateOscuro,
    onPrimaryContainer = SobreTomateOscuro,
    secondary = NaranjaClaro,
    onSecondary = SobreNaranjaClaro,
    secondaryContainer = NaranjaOscuro,
    onSecondaryContainer = SobreNaranjaOscuro,
    tertiary = QuesoClaro,
    onTertiary = SobreQuesoClaro,
    tertiaryContainer = QuesoOscuro,
    onTertiaryContainer = SobreQuesoOscuro,
    background = Horno,
    onBackground = SobreHorno,
    surface = Horno,
    onSurface = SobreHorno,
    surfaceVariant = HornoVariante,
    onSurfaceVariant = SobreHornoVariante,
)

/**
 * Tema Material 3 de la app con la paleta cálida de la pizzería (claro y oscuro). No usa el color dinámico
 * de Android 12+ para que la identidad de la marca (rojo, naranja y amarillo) se vea igual en todos los equipos.
 */
@Composable
fun PizzeriaAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) EsquemaOscuro else EsquemaClaro,
        typography = Typography,
        content = content,
    )
}
