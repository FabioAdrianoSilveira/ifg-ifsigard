package br.edu.ifsp.ifsigard.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val EsquemaCoresInstitucional = lightColorScheme(
    primary = IfVerdePrimario,
    onPrimary = Color.White,
    primaryContainer = IfVerdeClaroContainer,
    onPrimaryContainer = IfVerdeTextoContainer,
    secondary = IfVerdeSecundario,
    onSecondary = Color.White,
    secondaryContainer = IfSuperficieVariante,
    onSecondaryContainer = IfVerdeTextoContainer,
    tertiary = IfVermelhoDestaque,
    onTertiary = Color.White,
    tertiaryContainer = IfVermelhoClaroContainer,
    onTertiaryContainer = IfVermelhoDestaque,
    error = IfVermelhoDestaque,
    onError = Color.White,
    errorContainer = IfVermelhoClaroContainer,
    onErrorContainer = IfVermelhoDestaque,
    background = IfFundoClaro,
    onBackground = Color(0xFF1A1C19),
    surface = IfSuperficieClara,
    onSurface = Color(0xFF1A1C19),
    surfaceVariant = IfSuperficieVariante,
    onSurfaceVariant = Color(0xFF414941)
)

@Composable
fun IFSIGARDTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = EsquemaCoresInstitucional,
        typography = Typography,
        content = content
    )
}

