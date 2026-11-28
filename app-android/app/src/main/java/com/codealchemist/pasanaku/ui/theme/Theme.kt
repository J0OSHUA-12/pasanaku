package com.codealchemist.pasanaku.ui.theme

import android.provider.Settings
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

private val Esquema = darkColorScheme(
    primary = Oro,
    onPrimary = SobreOro,
    primaryContainer = OroOscuro,
    onPrimaryContainer = Texto,
    secondary = OroClaro,
    onSecondary = SobreOro,
    tertiary = Magenta,
    onTertiary = Texto,
    background = Noche,
    onBackground = Texto,
    surface = Superficie,
    onSurface = Texto,
    surfaceVariant = SuperficieAlta,
    onSurfaceVariant = TextoSuave,
    surfaceContainer = Superficie,
    surfaceContainerHigh = SuperficieAlta,
    surfaceContainerHighest = SuperficieAlta,
    outline = Borde,
    outlineVariant = Borde,
    error = Rojo,
    onError = Texto,
)

/** true si la persona pidió "Quitar animaciones" en Android: se omiten las animaciones decorativas. */
val LocalMovimientoReducido = staticCompositionLocalOf { false }

@Composable
fun PasanakuTheme(content: @Composable () -> Unit) {
    val contexto = LocalContext.current
    val reducido = remember {
        Settings.Global.getFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    MaterialTheme(colorScheme = Esquema, typography = Typography) {
        // Sin Surface/Scaffold, Compose pinta el texto en negro: aquí se fija el color de texto de toda la app.
        CompositionLocalProvider(LocalMovimientoReducido provides reducido, LocalContentColor provides Texto, content = content)
    }
}
