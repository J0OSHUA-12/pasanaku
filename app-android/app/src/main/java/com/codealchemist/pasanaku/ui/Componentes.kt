package com.codealchemist.pasanaku.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codealchemist.pasanaku.ui.theme.ColoresAguayo
import com.codealchemist.pasanaku.ui.theme.FranjasAguayo
import com.codealchemist.pasanaku.ui.theme.Hoja
import com.codealchemist.pasanaku.ui.theme.LocalMovimientoReducido
import com.codealchemist.pasanaku.ui.theme.Magenta
import com.codealchemist.pasanaku.ui.theme.Maiz
import com.codealchemist.pasanaku.ui.theme.Naranja
import com.codealchemist.pasanaku.ui.theme.PlexMono
import com.codealchemist.pasanaku.ui.theme.Renglon
import com.codealchemist.pasanaku.ui.theme.Rojo
import com.codealchemist.pasanaku.ui.theme.Tinta
import com.codealchemist.pasanaku.ui.theme.TintaSuave
import com.codealchemist.pasanaku.ui.theme.Verde
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// ---------- Tiempos de movimiento compartidos ----------

object Movimiento {
    const val RAPIDO = 160
    const val NORMAL = 300
    const val LENTO = 480
}

/** Valor que se anima en bucle, o un valor fijo si la persona pidió quitar animaciones. */
@Composable
private fun bucle(desde: Float, hasta: Float, milis: Int, ida: Boolean = false, etiqueta: String): Float {
    if (LocalMovimientoReducido.current) return (desde + hasta) / 2
    val t = rememberInfiniteTransition(label = etiqueta)
    return t.animateFloat(
        desde, hasta,
        infiniteRepeatable(tween(milis, easing = if (ida) FastOutSlowInEasing else LinearEasing), if (ida) RepeatMode.Reverse else RepeatMode.Restart),
        label = etiqueta,
    ).value
}

// ---------- Bloques: borde de tinta y sombra sólida, como un sticker ----------

/** Fondo plano con borde de tinta y una sombra sólida corrida abajo a la derecha. */
fun Modifier.bloque(fondo: Color, esquina: Dp = 16.dp, sombra: Dp = 3.dp, borde: Dp = 1.5.dp): Modifier =
    this
        .drawBehind {
            if (sombra > 0.dp) {
                drawRoundRect(Tinta, topLeft = Offset(sombra.toPx(), sombra.toPx()), size = size, cornerRadius = CornerRadius(esquina.toPx()))
            }
        }
        .clip(RoundedCornerShape(esquina))
        .background(fondo)
        .border(borde, Tinta, RoundedCornerShape(esquina))

@Composable
fun Tarjeta(modifier: Modifier = Modifier, fondo: Color = Hoja, contenido: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(end = 3.dp, bottom = 3.dp)
            .bloque(fondo)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = contenido,
    )
}

/** Tarjeta de cuaderno: renglones y margen rojo, para las reglas y la lista de miembros. */
@Composable
fun TarjetaCuaderno(modifier: Modifier = Modifier, contenido: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(end = 3.dp, bottom = 3.dp)
            .bloque(Hoja)
            .drawBehind {
                val paso = 30.dp.toPx()
                var y = paso + 10.dp.toPx()
                while (y < size.height) {
                    drawLine(Renglon, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    y += paso
                }
                val x = 30.dp.toPx()
                drawLine(Rojo.copy(alpha = 0.45f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5.dp.toPx())
            }
            .padding(start = 42.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = contenido,
    )
}

// ---------- Botones ----------

/**
 * Botón con sombra sólida que se "hunde" al tocarlo. El principal es amarillo maíz.
 * Mientras espera a la wallet muestra un círculo de carga.
 */
@Composable
fun Boton(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    fondo: Color = Maiz,
    habilitado: Boolean = true,
    cargando: Boolean = false,
) {
    val interaccion = remember { MutableInteractionSource() }
    val presionado by interaccion.collectIsPressedAsState()
    val activo = habilitado && !cargando
    val hundido by animateDpAsState(if (presionado && activo) 3.dp else 0.dp, spring(stiffness = Spring.StiffnessHigh), label = "hundido")
    val tinta = if (activo || cargando) (if (fondo.luminance() < 0.35f) Hoja else Tinta) else TintaSuave
    Box(modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
        Box(
            Modifier
                .matchParentSize()
                .offset(4.dp, 4.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (activo || cargando) Tinta else Renglon),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .offset(hundido, hundido)
                .clip(RoundedCornerShape(16.dp))
                .background(if (activo || cargando) fondo else Hoja)
                .border(1.5.dp, if (activo || cargando) Tinta else TintaSuave.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .clickable(interactionSource = interaccion, indication = ripple(color = Tinta), enabled = activo, role = Role.Button, onClick = onClick)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(cargando, transitionSpec = { fadeIn(tween(Movimiento.RAPIDO)) togetherWith fadeOut(tween(Movimiento.RAPIDO)) }, label = "boton") { espera ->
                if (espera) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = tinta, strokeWidth = 2.5.dp)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        icono?.let { Icon(it, contentDescription = null, tint = tinta, modifier = Modifier.size(20.dp)) }
                        Text(texto, style = MaterialTheme.typography.labelLarge, color = tinta, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

/** Botón secundario: hoja blanca con borde de tinta. */
@Composable
fun BotonHoja(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, icono: ImageVector? = null, habilitado: Boolean = true) =
    Boton(texto, onClick, modifier, icono, fondo = Hoja, habilitado = habilitado)

/** Enlace de texto subrayado, para acciones de poco peso como "Saltar". */
@Composable
fun BotonTexto(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = Tinta) {
    Text(
        texto,
        style = MaterialTheme.typography.labelLarge.copy(textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline),
        color = color,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
    )
}

/** Botón redondo solo con ícono (con nombre para lectores de pantalla). */
@Composable
fun BotonIcono(icono: ImageVector, descripcion: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(48.dp)
            .bloque(Hoja, esquina = 24.dp, sombra = 2.dp)
            .clickable(role = Role.Button, onClickLabel = descripcion, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icono, contentDescription = descripcion, tint = Tinta, modifier = Modifier.size(22.dp)) }
}

// ---------- Campos y selectores ----------

@Composable
fun Campo(valor: String, alCambiar: (String) -> Unit, etiqueta: String, modifier: Modifier = Modifier, icono: ImageVector? = null) {
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(etiqueta) },
        singleLine = true,
        leadingIcon = icono?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(20.dp)) } },
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Tinta,
            unfocusedBorderColor = Tinta.copy(alpha = 0.55f),
            focusedLabelColor = Tinta,
            unfocusedLabelColor = TintaSuave,
            cursorColor = Tinta,
            focusedLeadingIconColor = Tinta,
            unfocusedLeadingIconColor = TintaSuave,
            focusedContainerColor = Hoja,
            unfocusedContainerColor = Hoja,
            focusedTextColor = Tinta,
            unfocusedTextColor = Tinta,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Opciones en fila. La elegida se pinta de maíz y se levanta con su sombra. */
@Composable
fun <T> Opciones(valores: List<T>, elegido: T, texto: (T) -> String, modifier: Modifier = Modifier, alElegir: (T) -> Unit) {
    androidx.compose.foundation.layout.FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        valores.forEach { v ->
            val sel = v == elegido
            val fondo by animateColorAsState(if (sel) Maiz else Hoja, tween(Movimiento.NORMAL), label = "fondo")
            val sombra by animateDpAsState(if (sel) 3.dp else 0.dp, spring(dampingRatio = 0.5f), label = "sombra")
            Box(
                Modifier
                    .padding(end = 3.dp, bottom = 3.dp)
                    .heightIn(min = 48.dp)
                    .bloque(fondo, esquina = 12.dp, sombra = sombra, borde = if (sel) 1.5.dp else 1.dp)
                    .clickable(role = Role.RadioButton) { alElegir(v) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(texto(v), style = MaterialTheme.typography.labelLarge, color = Tinta)
            }
        }
    }
}

/** Selector de dos opciones con un bloque de maíz que se desliza. */
@Composable
fun Segmentado(opciones: List<Pair<String, ImageVector>>, elegido: Int, alElegir: (Int) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(54.dp)
            .bloque(Hoja, esquina = 14.dp, sombra = 0.dp)
            .padding(4.dp),
    ) {
        val ancho = maxWidth / opciones.size
        val x by animateDpAsState(ancho * elegido, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow), label = "indicador")
        Box(
            Modifier
                .offset(x = x)
                .width(ancho)
                .fillMaxHeight()
                .clip(RoundedCornerShape(10.dp))
                .background(Maiz)
                .border(1.5.dp, Tinta, RoundedCornerShape(10.dp)),
        )
        Row(Modifier.fillMaxSize()) {
            opciones.forEachIndexed { i, (texto, icono) ->
                Row(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.Tab) { alElegir(i) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icono, contentDescription = null, tint = Tinta, modifier = Modifier.size(18.dp))
                    Text("  $texto", style = MaterialTheme.typography.labelLarge, color = Tinta)
                }
            }
        }
    }
}

/** Contador con botones − y +, para la cantidad de personas o de cuotas de garantía. */
@Composable
fun Contador(valor: Int, min: Int, max: Int, alCambiar: (Int) -> Unit, texto: (Int) -> String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        BotonIcono(Iconos.Minus, "Menos", { if (valor > min) alCambiar(valor - 1) })
        AnimatedContent(valor, transitionSpec = {
            val sube = targetState > initialState
            (androidx.compose.animation.slideInVertically { if (sube) it else -it } + fadeIn()) togetherWith
                (androidx.compose.animation.slideOutVertically { if (sube) -it else it } + fadeOut())
        }, label = "contador") { v ->
            Text(texto(v), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.widthIn(min = 120.dp), textAlign = TextAlign.Center)
        }
        BotonIcono(Iconos.Plus, "Más", { if (valor < max) alCambiar(valor + 1) })
    }
}

// ---------- Identidad: franja de aguayo y logo ----------

/** Franja tejida: rayas del aguayo con una hilera de rombos al centro, como la tela de verdad. */
@Composable
fun FranjaAguayo(modifier: Modifier = Modifier, alto: Dp = 16.dp) {
    Canvas(modifier.fillMaxWidth().height(alto)) {
        val h = size.height
        val rayas = listOf(Rojo to 0.13f, Maiz to 0.08f, Verde to 0.12f, Magenta to 0.34f, Verde to 0.12f, Maiz to 0.08f, Rojo to 0.13f)
        var y = 0f
        rayas.forEach { (color, f) ->
            drawRect(color, topLeft = Offset(0f, y), size = Size(size.width, h * f))
            y += h * f
        }
        // Rombos sobre la franja magenta del centro.
        val cy = h * 0.5f
        val alto = h * 0.30f
        val ancho = alto * 1.3f
        var x = ancho / 2
        var i = 0
        while (x < size.width) {
            val rombo = Path().apply {
                moveTo(x - ancho / 2, cy); lineTo(x, cy - alto / 2); lineTo(x + ancho / 2, cy); lineTo(x, cy + alto / 2); close()
            }
            drawPath(rombo, if (i % 2 == 0) Hoja else Maiz)
            x += ancho * 1.25f
            i++
        }
    }
}

/** Logo plano: moneda de maíz con cerradura y cinco personas en ronda, todo con borde de tinta. */
@Composable
fun LogoPasanaku(modifier: Modifier = Modifier, tamano: Dp = 96.dp, girar: Boolean = true) {
    val angulo = if (girar) bucle(0f, 360f, 18000, etiqueta = "logo") else 0f
    Canvas(modifier.size(tamano)) {
        val r = size.minDimension / 2
        val c = center
        val tinta = r * 0.045f
        val orbita = r * 0.76f
        drawCircle(Tinta, radius = orbita, center = c, style = Stroke(width = tinta))
        drawCircle(Maiz, radius = r * 0.44f, center = c)
        drawCircle(Tinta, radius = r * 0.44f, center = c, style = Stroke(width = tinta))
        drawCircle(Tinta, radius = r * 0.10f, center = c - Offset(0f, r * 0.07f))
        drawPath(
            Path().apply {
                moveTo(c.x - r * 0.05f, c.y - r * 0.03f); lineTo(c.x + r * 0.05f, c.y - r * 0.03f)
                lineTo(c.x + r * 0.085f, c.y + r * 0.19f); lineTo(c.x - r * 0.085f, c.y + r * 0.19f); close()
            },
            Tinta,
        )
        ColoresAguayo.take(5).forEachIndexed { i, color ->
            val a = Math.toRadians(angulo + i * 72.0 - 90.0)
            val p = Offset(c.x + orbita * cos(a).toFloat(), c.y + orbita * sin(a).toFloat())
            drawCircle(color, radius = r * 0.14f, center = p)
            drawCircle(Tinta, radius = r * 0.14f, center = p, style = Stroke(width = tinta))
        }
    }
}

// ---------- Avatares, etiquetas e íconos ----------

@Composable
fun Avatar(nombre: String, color: Color, modifier: Modifier = Modifier, tamano: Dp = 44.dp, corona: Boolean = false) {
    Box(modifier.size(tamano), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(tamano)
                .clip(CircleShape)
                .background(color)
                .border(1.5.dp, Tinta, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                nombre.trim().take(1).uppercase(),
                color = if (color.luminance() > 0.45f) Tinta else Hoja,
                fontWeight = FontWeight.Bold,
                fontSize = (tamano.value * 0.42f).sp,
            )
        }
        if (corona) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
                    .size(tamano * 0.46f)
                    .clip(CircleShape)
                    .background(Maiz)
                    .border(1.dp, Tinta, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(Iconos.Crown, contentDescription = "Cobra en esta ronda", tint = Tinta, modifier = Modifier.size(tamano * 0.28f)) }
        }
    }
}

/** Etiqueta de estado con ícono: el color nunca es la única señal, siempre va con texto. */
@Composable
fun Pildora(texto: String, color: Color, icono: ImageVector? = null, modifier: Modifier = Modifier) {
    val claro = color.luminance() > 0.45f
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (claro) color else color.copy(alpha = 0.13f))
            .border(1.dp, if (claro) Tinta else color.copy(alpha = 0.6f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        val tinta = if (claro) Tinta else color
        icono?.let { Icon(it, contentDescription = null, tint = tinta, modifier = Modifier.size(14.dp)) }
        Text(texto, style = MaterialTheme.typography.labelMedium, color = tinta)
    }
}

/** Ícono sobre un círculo plano de color, para encabezados de tarjeta. */
@Composable
fun IconoCirculo(icono: ImageVector, color: Color = Maiz, tamano: Dp = 46.dp) {
    Box(
        Modifier
            .size(tamano)
            .clip(CircleShape)
            .background(color)
            .border(1.5.dp, Tinta, CircleShape),
        contentAlignment = Alignment.Center,
    ) { Icon(icono, contentDescription = null, tint = if (color.luminance() > 0.45f) Tinta else Hoja, modifier = Modifier.size(tamano * 0.5f)) }
}

fun colorMiembro(indice: Int): Color = ColoresAguayo[((indice % ColoresAguayo.size) + ColoresAguayo.size) % ColoresAguayo.size]

@Composable
fun TextoMono(texto: String, color: Color = TintaSuave, modifier: Modifier = Modifier) {
    Text(texto, fontFamily = PlexMono, fontSize = 13.sp, color = color, modifier = modifier)
}

// ---------- Números, tiempo y progreso ----------

/** Monto que sube o baja animado hasta su valor nuevo. */
@Composable
fun Monto(valor: Double, estilo: TextStyle, color: Color = Tinta, sufijo: String = " pUSDC", modifier: Modifier = Modifier) {
    val animado by animateFloatAsState(valor.toFloat(), tween(900, easing = FastOutSlowInEasing), label = "monto")
    val entero = valor % 1.0 == 0.0
    val texto = if (entero) animado.roundToInt().toString() else "%.2f".format(animado)
    Text(texto + sufijo, style = estilo, color = color, modifier = modifier)
}

/** "2:05", "5 h 12 min" o "3 días 4 h", según cuánto falte. */
fun tiempoRestante(s: Long): String = when {
    s <= 0 -> "0:00"
    s < 3600 -> "${s / 60}:${"%02d".format(s % 60)}"
    s < 86400 -> "${s / 3600} h ${(s % 3600) / 60} min"
    else -> "${s / 86400} ${if (s / 86400 == 1L) "día" else "días"} ${(s % 86400) / 3600} h"
}

/** Cuenta regresiva de la ronda en un anillo. Se descuenta cada segundo y se corrige con cada lectura de la cadena. */
@Composable
fun AnilloTiempo(segundos: Long, total: Long, modifier: Modifier = Modifier, tamano: Dp = 118.dp) {
    var restantes by remember { mutableLongStateOf(segundos) }
    LaunchedEffect(segundos) {
        restantes = segundos
        while (restantes > 0) { delay(1000); restantes-- }
    }
    val fraccion by animateFloatAsState((restantes.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f), tween(950, easing = LinearEasing), label = "anillo")
    val urgente = restantes in 1..10
    val color by animateColorAsState(when { restantes == 0L -> Rojo; urgente -> Naranja; else -> Verde }, tween(Movimiento.LENTO), label = "color")
    val pulso = if (restantes == 0L || urgente) bucle(0.97f, 1.03f, 700, ida = true, etiqueta = "pulso") else 1f
    Box(modifier.size(tamano).graphicsLayer { scaleX = pulso; scaleY = pulso }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val grosor = 11.dp.toPx()
            val lado = size.minDimension - grosor
            val esquina = Offset((size.width - lado) / 2, (size.height - lado) / 2)
            drawArc(Renglon, -90f, 360f, false, topLeft = esquina, size = Size(lado, lado), style = Stroke(grosor))
            drawArc(color, -90f, 360f * fraccion, false, topLeft = esquina, size = Size(lado, lado), style = Stroke(grosor, cap = StrokeCap.Round))
            drawCircle(Tinta, radius = lado / 2 + grosor / 2, style = Stroke(1.5.dp.toPx()))
            drawCircle(Tinta, radius = lado / 2 - grosor / 2, style = Stroke(1.5.dp.toPx()))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(tiempoRestante(restantes), fontFamily = PlexMono, fontSize = if (restantes < 3600) 22.sp else 14.sp, color = Tinta, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
            Text(if (restantes > 0) "quedan" else "venció", style = MaterialTheme.typography.labelSmall, color = TintaSuave)
        }
    }
}

/** Barra de progreso plana con borde de tinta. */
@Composable
fun Progreso(fraccion: Float, modifier: Modifier = Modifier, color: Color = Verde) {
    val f by animateFloatAsState(fraccion.coerceIn(0f, 1f), tween(700, easing = FastOutSlowInEasing), label = "progreso")
    Box(
        modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(RoundedCornerShape(50))
            .background(Renglon)
            .border(1.5.dp, Tinta, RoundedCornerShape(50)),
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(f)
                .clip(RoundedCornerShape(50))
                .background(color)
                .border(1.5.dp, Tinta, RoundedCornerShape(50)),
        )
    }
}

/** Bloques que laten mientras se lee el grupo de la cadena. */
@Composable
fun Esqueleto(alto: Dp, modifier: Modifier = Modifier) {
    val a = bucle(0.45f, 0.9f, 900, ida = true, etiqueta = "esqueleto")
    Box(
        modifier
            .fillMaxWidth()
            .height(alto)
            .graphicsLayer { alpha = a }
            .clip(RoundedCornerShape(16.dp))
            .background(Renglon),
    )
}

// ---------- Entradas y celebraciones ----------

/** Aparece desde abajo con un pequeño retraso según su posición (entrada escalonada). */
@Composable
fun Modifier.aparecer(indice: Int = 0): Modifier {
    val reducido = LocalMovimientoReducido.current
    val anim = remember { Animatable(if (reducido) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reducido) {
            delay(indice * 60L)
            anim.animateTo(1f, tween(Movimiento.LENTO, easing = FastOutSlowInEasing))
        }
    }
    return this.graphicsLayer {
        alpha = anim.value
        translationY = (1f - anim.value) * 22.dp.toPx()
    }
}

private class Papelito(val x: Float, val vx: Float, val vy: Float, val ancho: Float, val alto: Float, val giro: Float, val color: Color)

/** Confeti con los colores del aguayo. Cada vez que cambia [disparo], cae una tanda nueva. */
@Composable
fun Confeti(disparo: Int, modifier: Modifier = Modifier) {
    if (disparo == 0 || LocalMovimientoReducido.current) return
    val papelitos = remember(disparo) {
        val colores = ColoresAguayo
        List(110) {
            Papelito(
                x = Random.nextFloat(), vx = (Random.nextFloat() - 0.5f) * 0.35f, vy = 0.15f + Random.nextFloat() * 0.5f,
                ancho = 6f + Random.nextFloat() * 8f, alto = 10f + Random.nextFloat() * 12f,
                giro = 1f + Random.nextFloat() * 4f, color = colores[Random.nextInt(colores.size)],
            )
        }
    }
    val t = remember(disparo) { Animatable(0f) }
    LaunchedEffect(disparo) { t.animateTo(1f, tween(4500, easing = LinearEasing)) }
    Canvas(modifier.fillMaxSize()) {
        val v = t.value
        if (v >= 1f) return@Canvas
        val d = density
        papelitos.forEach { p ->
            val x = size.width * (p.x + p.vx * v)
            val y = -40f + size.height * (p.vy * v + 1.25f * v * v)
            rotate(p.giro * 360f * v, pivot = Offset(x, y)) {
                val alfa = 1f - v.pow(4)
                drawRect(p.color, topLeft = Offset(x - p.ancho * d / 2, y - p.alto * d / 2), size = Size(p.ancho * d, p.alto * d), alpha = alfa)
                drawRect(Tinta, topLeft = Offset(x - p.ancho * d / 2, y - p.alto * d / 2), size = Size(p.ancho * d, p.alto * d), alpha = alfa, style = Stroke(1f * d))
            }
        }
    }
}

/** Una moneda que cae y rebota, para cuando alguien aporta. */
@Composable
fun MonedaQueCae(disparo: Int, modifier: Modifier = Modifier) {
    if (disparo == 0 || LocalMovimientoReducido.current) return
    val caida = remember(disparo) { Animatable(0f) }
    LaunchedEffect(disparo) {
        caida.snapTo(0f)
        caida.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessLow))
        delay(350)
        caida.animateTo(1.6f, tween(Movimiento.NORMAL))
    }
    val v = caida.value
    Canvas(modifier.size(26.dp).graphicsLayer {
        translationY = (v.coerceAtMost(1f) - 1f) * 70.dp.toPx()
        alpha = if (v > 1f) (1.6f - v) / 0.6f else 1f
    }) {
        val r = size.minDimension / 2
        drawCircle(Maiz, radius = r)
        drawCircle(Tinta, radius = r, style = Stroke(width = 1.5.dp.toPx()))
        drawCircle(Tinta, radius = r * 0.62f, style = Stroke(width = 1.dp.toPx()))
    }
}
