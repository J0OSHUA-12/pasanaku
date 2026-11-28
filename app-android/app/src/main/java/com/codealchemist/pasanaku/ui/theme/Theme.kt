package com.codealchemist.pasanaku.ui.theme

import android.provider.Settings
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

private val Esquema = lightColorScheme(
    primary = Maiz,
    onPrimary = Tinta,
    primaryContainer = MaizClaro,
    onPrimaryContainer = Tinta,
    secondary = Azul,
    onSecondary = Hoja,
    tertiary = Magenta,
    onTertiary = Hoja,
    background = Papel,
    onBackground = Tinta,
    surface = Hoja,
    onSurface = Tinta,
    surfaceVariant = Papel,
    onSurfaceVariant = TintaSuave,
    surfaceContainer = Hoja,
    surfaceContainerHigh = Hoja,
    surfaceContainerHighest = Hoja,
    outline = Tinta,
    outlineVariant = Renglon,
    error = Rojo,
    onError = Hoja,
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
        // Sin Surface/Scaffold, Compose pinta el texto en negro: aquí se fija la tinta de toda la app.
        CompositionLocalProvider(LocalMovimientoReducido provides reducido, LocalContentColor provides Tinta, content = content)
    }
}
