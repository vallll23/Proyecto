package cl.duoc.psicoevalua.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val AzulPrimario = Color(0xFF1F4E8C)
val VerdeAzulado = Color(0xFF2A9D8F)

val GradientePrincipal = Brush.linearGradient(listOf(AzulPrimario, VerdeAzulado))

val LocalModoOscuro = staticCompositionLocalOf { false }
val LocalAlternarTema = staticCompositionLocalOf<() -> Unit> { {} }

private val EsquemaClaro = lightColorScheme(
    primary = AzulPrimario,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E6FA),
    onPrimaryContainer = Color(0xFF0B2A4A),
    secondary = VerdeAzulado,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCDEFEA),
    onSecondaryContainer = Color(0xFF06443D),
    tertiary = Color(0xFFF4A261),
    background = Color(0xFFF6F9FC),
    surface = Color.White,
    surfaceVariant = Color(0xFFE8EEF5),
    error = Color(0xFFC0392B)
)

private val EsquemaOscuro = darkColorScheme(
    primary = Color(0xFF8DBBFA),
    onPrimary = Color(0xFF08284A),
    primaryContainer = Color(0xFF244A73),
    onPrimaryContainer = Color(0xFFD6E6FA),
    secondary = Color(0xFF72D2C3),
    onSecondary = Color(0xFF003731),
    secondaryContainer = Color(0xFF14534B),
    onSecondaryContainer = Color(0xFFCDEFEA),
    tertiary = Color(0xFFFFB77D),
    background = Color(0xFF111820),
    onBackground = Color(0xFFE2E9F0),
    surface = Color(0xFF1A242E),
    onSurface = Color(0xFFE2E9F0),
    surfaceVariant = Color(0xFF2A3540),
    onSurfaceVariant = Color(0xFFC1CCD7),
    error = Color(0xFFFFB4AB)
)

@Composable
fun PsicoEvaluaTheme(
    modoOscuro: Boolean = false,
    alternarTema: () -> Unit = {},
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalModoOscuro provides modoOscuro,
        LocalAlternarTema provides alternarTema
    ) {
        MaterialTheme(
            colorScheme = if (modoOscuro) EsquemaOscuro else EsquemaClaro,
            shapes = Shapes(
                small = RoundedCornerShape(10.dp),
                medium = RoundedCornerShape(16.dp),
                large = RoundedCornerShape(24.dp)
            ),
            content = content
        )
    }
}
