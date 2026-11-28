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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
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
import com.codealchemist.pasanaku.ui.theme.Borde
import com.codealchemist.pasanaku.ui.theme.ColoresAguayo
import com.codealchemist.pasanaku.ui.theme.LocalMovimientoReducido
import com.codealchemist.pasanaku.ui.theme.Magenta
import com.codealchemist.pasanaku.ui.theme.Naranja
import com.codealchemist.pasanaku.ui.theme.Noche
import com.codealchemist.pasanaku.ui.theme.Oro
import com.codealchemist.pasanaku.ui.theme.OroClaro
import com.codealchemist.pasanaku.ui.theme.OroOscuro
import com.codealchemist.pasanaku.ui.theme.PlexMono
import com.codealchemist.pasanaku.ui.theme.Rojo
import com.codealchemist.pasanaku.ui.theme.SobreOro
import com.codealchemist.pasanaku.ui.theme.Superficie
import com.codealchemist.pasanaku.ui.theme.SuperficieAlta
import com.codealchemist.pasanaku.ui.theme.Texto
import com.codealchemist.pasanaku.ui.theme.TextoSuave
import com.codealchemist.pasanaku.ui.theme.Turquesa
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// ---------- Tiempos de movimiento compartidos ----------

object Movimiento {
    const val RAPIDO = 180
    const val NORMAL = 320
    const val LENTO = 520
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

// ---------- Fondo, franja y logo ----------

/** Fondo de noche con un resplandor dorado que se mueve despacio. */
@Composable
fun Fondo(modifier: Modifier = Modifier, contenido: @Composable BoxScope.() -> Unit) {
    val t = bucle(0f, 1f, 9000, ida = true, etiqueta = "fondo")
    Box(
        modifier
            .fillMaxSize()
            .background(Noche)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(Oro.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * (0.1f + 0.3f * t), size.height * 0.06f),
                        radius = size.width * 0.95f,
                    ),
                )
                drawRect(
                    Brush.radialGradient(
                        listOf(Turquesa.copy(alpha = 0.07f), Color.Transparent),
                        center = Offset(size.width * (0.95f - 0.2f * t), size.height * 0.92f),
                        radius = size.width * 0.8f,
                    ),
                )
            },
        content = contenido,
    )
}

/** Franja de rombos con los colores del aguayo, que avanza despacio. */
@Composable
fun FranjaAguayo(modifier: Modifier = Modifier, alto: Dp = 12.dp) {
    val avance = bucle(0f, 1f, 14000, etiqueta = "franja")
    Canvas(
        modifier
            .fillMaxWidth()
            .height(alto)
            .clip(RoundedCornerShape(50))
            .background(SuperficieAlta),
    ) {
        val h = size.height
        val paso = h * 2.2f
        val colores = ColoresAguayo + Oro
        val ciclo = colores.size * paso
        var x = -avance * ciclo - ciclo
        var i = 0
        while (x < size.width + paso) {
            val rombo = Path().apply {
                moveTo(x, h / 2); lineTo(x + paso / 2, 0f); lineTo(x + paso, h / 2); lineTo(x + paso / 2, h); close()
            }
            drawPath(rombo, colores[i % colores.size])
            drawCircle(Noche, radius = h * 0.14f, center = Offset(x + paso / 2, h / 2))
            x += paso
            i++
        }
    }
}

/** Logo: una moneda con cerradura y cinco personas en ronda que giran a su alrededor. */
@Composable
fun LogoPasanaku(modifier: Modifier = Modifier, tamano: Dp = 96.dp, girar: Boolean = true) {
    val angulo = if (girar) bucle(0f, 360f, 16000, etiqueta = "logo") else 0f
    Canvas(modifier.size(tamano)) {
        val r = size.minDimension / 2
        val c = center
        val orbita = r * 0.78f
        drawCircle(Oro.copy(alpha = 0.30f), radius = orbita, center = c, style = Stroke(width = r * 0.035f))
        drawCircle(Oro.copy(alpha = 0.18f), radius = r * 0.52f, center = c)
        drawCircle(
            Brush.radialGradient(listOf(OroClaro, Oro, OroOscuro), center = c - Offset(r * 0.14f, r * 0.14f), radius = r * 0.6f),
            radius = r * 0.42f, center = c,
        )
        drawCircle(SobreOro.copy(alpha = 0.22f), radius = r * 0.33f, center = c, style = Stroke(width = r * 0.03f))
        drawCircle(SobreOro, radius = r * 0.085f, center = c - Offset(0f, r * 0.06f))
        drawPath(
            Path().apply {
                moveTo(c.x - r * 0.045f, c.y - r * 0.03f); lineTo(c.x + r * 0.045f, c.y - r * 0.03f)
                lineTo(c.x + r * 0.075f, c.y + r * 0.17f); lineTo(c.x - r * 0.075f, c.y + r * 0.17f); close()
            },
            SobreOro,
        )
        ColoresAguayo.forEachIndexed { i, color ->
            val a = Math.toRadians(angulo + i * 72.0 - 90.0)
            val p = Offset(c.x + orbita * cos(a).toFloat(), c.y + orbita * sin(a).toFloat())
            drawCircle(Noche, radius = r * 0.15f, center = p)
            drawCircle(color, radius = r * 0.11f, center = p)
        }
    }
}

// ---------- Botones y campos ----------

@Composable
private fun escalaAlPresionar(interaccion: MutableInteractionSource): Float {
    val presionado by interaccion.collectIsPressedAsState()
    return animateFloatAsState(if (presionado) 0.97f else 1f, spring(stiffness = Spring.StiffnessMediumLow), label = "presion").value
}

/** Botón principal dorado. Se encoge un poco al tocarlo y muestra un círculo de carga mientras espera. */
@Composable
fun BotonOro(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    habilitado: Boolean = true,
    cargando: Boolean = false,
) {
    val interaccion = remember { MutableInteractionSource() }
    val escala = escalaAlPresionar(interaccion)
    val activo = habilitado && !cargando
    val brillo = bucle(-1f, 2f, 2600, etiqueta = "brillo")
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .graphicsLayer { scaleX = escala; scaleY = escala }
            .clip(RoundedCornerShape(18.dp))
            .background(if (activo || cargando) Brush.horizontalGradient(listOf(OroClaro, Oro)) else SolidColor(SuperficieAlta))
            .drawBehind {
                if (activo) {
                    val x = size.width * brillo
                    drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.22f), Color.Transparent), start = Offset(x - 120f, 0f), end = Offset(x + 120f, size.height)))
                }
            }
            .clickable(interactionSource = interaccion, indication = ripple(color = SobreOro), enabled = activo, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(cargando, transitionSpec = { fadeIn(tween(Movimiento.RAPIDO)) togetherWith fadeOut(tween(Movimiento.RAPIDO)) }, label = "boton") { espera ->
            if (espera) {
                CircularProgressIndicator(Modifier.size(22.dp), color = SobreOro, strokeWidth = 2.5.dp)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val color = if (activo) SobreOro else TextoSuave
                    icono?.let { Icon(it, contentDescription = null, tint = color, modifier = Modifier.size(20.dp)) }
                    Text(texto, style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp), color = color, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** Botón secundario con borde. */
@Composable
fun BotonBorde(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    habilitado: Boolean = true,
    color: Color = Texto,
) {
    val interaccion = remember { MutableInteractionSource() }
    val escala = escalaAlPresionar(interaccion)
    val tinta = if (habilitado) color else TextoSuave.copy(alpha = 0.5f)
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .graphicsLayer { scaleX = escala; scaleY = escala }
            .clip(RoundedCornerShape(16.dp))
            .border(BorderStroke(1.5.dp, if (habilitado) tinta.copy(alpha = 0.45f) else Borde), RoundedCornerShape(16.dp))
            .clickable(interactionSource = interaccion, indication = ripple(color = tinta), enabled = habilitado, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icono?.let { Icon(it, contentDescription = null, tint = tinta, modifier = Modifier.size(19.dp)) }
        Text(texto, style = MaterialTheme.typography.labelLarge, color = tinta, textAlign = TextAlign.Center)
    }
}

/** Botón redondo solo con ícono (con nombre para lectores de pantalla). */
@Composable
fun BotonIcono(icono: ImageVector, descripcion: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(SuperficieAlta)
            .clickable(role = Role.Button, onClickLabel = descripcion, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icono, contentDescription = descripcion, tint = Texto, modifier = Modifier.size(22.dp)) }
}

@Composable
fun Campo(valor: String, alCambiar: (String) -> Unit, etiqueta: String, modifier: Modifier = Modifier, icono: ImageVector? = null) {
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(etiqueta) },
        singleLine = true,
        leadingIcon = icono?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(20.dp)) } },
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Oro,
            unfocusedBorderColor = Borde,
            focusedLabelColor = Oro,
            unfocusedLabelColor = TextoSuave,
            cursorColor = Oro,
            focusedLeadingIconColor = Oro,
            unfocusedLeadingIconColor = TextoSuave,
            focusedContainerColor = Superficie,
            unfocusedContainerColor = Superficie,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Opciones en fila (chips). La elegida se pinta de oro con una transición suave. */
@Composable
fun <T> Opciones(valores: List<T>, elegido: T, texto: (T) -> String, modifier: Modifier = Modifier, alElegir: (T) -> Unit) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        valores.forEach { v ->
            val sel = v == elegido
            val fondo by animateColorAsState(if (sel) Oro.copy(alpha = 0.16f) else Superficie, tween(Movimiento.NORMAL), label = "fondo")
            val borde by animateColorAsState(if (sel) Oro else Borde, tween(Movimiento.NORMAL), label = "borde")
            val escala by animateFloatAsState(if (sel) 1.06f else 1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium), label = "escala")
            Box(
                Modifier
                    .heightIn(min = 48.dp)
                    .graphicsLayer { scaleX = escala; scaleY = escala }
                    .clip(RoundedCornerShape(14.dp))
                    .background(fondo)
                    .border(1.5.dp, borde, RoundedCornerShape(14.dp))
                    .clickable(role = Role.RadioButton) { alElegir(v) }
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(texto(v), style = MaterialTheme.typography.labelLarge, color = if (sel) OroClaro else Texto)
            }
        }
    }
}

/** Selector de dos opciones con un indicador que se desliza. */
@Composable
fun Segmentado(opciones: List<Pair<String, ImageVector>>, elegido: Int, alElegir: (Int) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Superficie)
            .border(1.dp, Borde, RoundedCornerShape(16.dp))
            .padding(4.dp),
    ) {
        val ancho = maxWidth / opciones.size
        val x by animateDpAsState(ancho * elegido, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow), label = "indicador")
        Box(
            Modifier
                .offset(x = x)
                .width(ancho)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.horizontalGradient(listOf(OroClaro, Oro))),
        )
        Row(Modifier.fillMaxSize()) {
            opciones.forEachIndexed { i, (texto, icono) ->
                val color by animateColorAsState(if (i == elegido) SobreOro else TextoSuave, tween(Movimiento.NORMAL), label = "texto")
                Row(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Tab) { alElegir(i) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                    Text("  $texto", style = MaterialTheme.typography.labelLarge, color = color)
                }
            }
        }
    }
}

// ---------- Tarjetas, avatares y etiquetas ----------

@Composable
fun Tarjeta(modifier: Modifier = Modifier, resaltar: Color? = null, contenido: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(SuperficieAlta.copy(alpha = 0.9f), Superficie)))
            .border(1.dp, resaltar?.copy(alpha = 0.55f) ?: Borde, RoundedCornerShape(24.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = contenido,
    )
}

@Composable
fun Avatar(nombre: String, color: Color, modifier: Modifier = Modifier, tamano: Dp = 44.dp, anillo: Color? = null) {
    val base = if (anillo != null) modifier.border(2.5.dp, anillo, CircleShape).padding(4.dp) else modifier
    Box(
        base
            .size(tamano)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.72f)))),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            nombre.trim().take(1).uppercase(),
            color = if (color.luminance() > 0.45f) SobreOro else Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = (tamano.value * 0.42f).sp,
        )
    }
}

/** Etiqueta de estado con ícono: el color nunca es la única señal, siempre va con texto. */
@Composable
fun Pildora(texto: String, color: Color, icono: ImageVector? = null, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        icono?.let { Icon(it, contentDescription = null, tint = color, modifier = Modifier.size(14.dp)) }
        Text(texto, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

/** Ícono dentro de un círculo con brillo, para los encabezados de tarjeta. */
@Composable
fun IconoBrillante(icono: ImageVector, color: Color = Oro, tamano: Dp = 48.dp, latir: Boolean = false) {
    val escala = if (latir) bucle(0.94f, 1.06f, 900, ida = true, etiqueta = "latido") else 1f
    Box(
        Modifier
            .size(tamano)
            .graphicsLayer { scaleX = escala; scaleY = escala }
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(color.copy(alpha = 0.32f), color.copy(alpha = 0.08f)))),
        contentAlignment = Alignment.Center,
    ) { Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(tamano * 0.5f)) }
}

// ---------- Números, tiempo y progreso ----------

/** Monto que sube o baja animado hasta su valor nuevo. */
@Composable
fun Monto(valor: Double, estilo: TextStyle, color: Color = Texto, sufijo: String = " pUSDC", modifier: Modifier = Modifier) {
    val animado by animateFloatAsState(valor.toFloat(), tween(900, easing = FastOutSlowInEasing), label = "monto")
    val entero = valor % 1.0 == 0.0
    val texto = if (entero) animado.roundToInt().toString() else "%.2f".format(animado)
    Text(texto + sufijo, style = estilo, color = color, modifier = modifier)
}

/** Cuenta regresiva de la ronda en un anillo. Se descuenta cada segundo y se corrige con cada lectura de la cadena. */
@Composable
fun AnilloTiempo(segundos: Long, total: Long, modifier: Modifier = Modifier, tamano: Dp = 116.dp) {
    var restantes by remember { mutableLongStateOf(segundos) }
    LaunchedEffect(segundos) {
        restantes = segundos
        while (restantes > 0) { delay(1000); restantes-- }
    }
    val fraccion by animateFloatAsState((restantes.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f), tween(950, easing = LinearEasing), label = "anillo")
    val urgente = restantes in 1..10
    val color by animateColorAsState(when { restantes == 0L -> Rojo; urgente -> Naranja; else -> Oro }, tween(Movimiento.LENTO), label = "color")
    val pulso = if (restantes == 0L || urgente) bucle(0.96f, 1.04f, 700, ida = true, etiqueta = "pulso") else 1f
    Box(modifier.size(tamano).graphicsLayer { scaleX = pulso; scaleY = pulso }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val grosor = 9.dp.toPx()
            val lado = size.minDimension - grosor
            val esquina = Offset((size.width - lado) / 2, (size.height - lado) / 2)
            drawArc(Borde, -90f, 360f, false, topLeft = esquina, size = Size(lado, lado), style = Stroke(grosor))
            drawArc(
                Brush.sweepGradient(listOf(color.copy(alpha = 0.6f), color, color)), -90f, 360f * fraccion, false,
                topLeft = esquina, size = Size(lado, lado), style = Stroke(grosor, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                if (restantes > 0) "${restantes / 60}:${"%02d".format(restantes % 60)}" else "0:00",
                fontFamily = PlexMono, fontSize = 24.sp, color = color, fontWeight = FontWeight.Medium,
            )
            Text(if (restantes > 0) "quedan" else "venció", style = MaterialTheme.typography.labelSmall, color = TextoSuave)
        }
    }
}

/** Barra de progreso con relleno dorado animado. */
@Composable
fun Progreso(fraccion: Float, modifier: Modifier = Modifier, color: Color = Oro) {
    val f by animateFloatAsState(fraccion.coerceIn(0f, 1f), tween(700, easing = FastOutSlowInEasing), label = "progreso")
    Box(
        modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(50))
            .background(Borde),
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(f)
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.7f), color))),
        )
    }
}

/** Bloques grises que brillan mientras se lee el grupo de la cadena. */
@Composable
fun Esqueleto(alto: Dp, modifier: Modifier = Modifier) {
    val x = bucle(-1f, 2f, 1400, etiqueta = "esqueleto")
    Box(
        modifier
            .fillMaxWidth()
            .height(alto)
            .clip(RoundedCornerShape(20.dp))
            .background(Superficie)
            .drawBehind {
                val px = size.width * x
                drawRect(Brush.linearGradient(listOf(Color.Transparent, SuperficieAlta, Color.Transparent), start = Offset(px - 200f, 0f), end = Offset(px + 200f, size.height)))
            },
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
            delay(indice * 70L)
            anim.animateTo(1f, tween(Movimiento.LENTO, easing = FastOutSlowInEasing))
        }
    }
    return this.graphicsLayer {
        alpha = anim.value
        translationY = (1f - anim.value) * 28.dp.toPx()
    }
}

private class Papelito(val x: Float, val vx: Float, val vy: Float, val ancho: Float, val alto: Float, val giro: Float, val color: Color)

/** Confeti con los colores del aguayo. Cada vez que cambia [disparo], cae una tanda nueva. */
@Composable
fun Confeti(disparo: Int, modifier: Modifier = Modifier) {
    if (disparo == 0 || LocalMovimientoReducido.current) return
    val papelitos = remember(disparo) {
        val colores = ColoresAguayo + Oro + OroClaro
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
                drawRect(p.color, topLeft = Offset(x - p.ancho * d / 2, y - p.alto * d / 2), size = Size(p.ancho * d, p.alto * d), alpha = 1f - v.pow(4))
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
    Canvas(modifier.size(28.dp).graphicsLayer {
        translationY = (v.coerceAtMost(1f) - 1f) * 70.dp.toPx()
        alpha = if (v > 1f) (1.6f - v) / 0.6f else 1f
    }) {
        val r = size.minDimension / 2
        drawCircle(Brush.radialGradient(listOf(OroClaro, Oro, OroOscuro), center = center - Offset(r * 0.3f, r * 0.3f), radius = r * 1.3f), radius = r)
        drawCircle(SobreOro.copy(alpha = 0.3f), radius = r * 0.7f, style = Stroke(width = r * 0.12f))
    }
}

/** Texto en letra monoespaciada para direcciones y hashes de Solana. */
@Composable
fun TextoMono(texto: String, color: Color = TextoSuave, modifier: Modifier = Modifier) {
    Text(texto, fontFamily = PlexMono, fontSize = 13.sp, color = color, modifier = modifier)
}

fun colorMiembro(indice: Int): Color = ColoresAguayo[((indice % ColoresAguayo.size) + ColoresAguayo.size) % ColoresAguayo.size]

/** Brillo de acento para celebraciones (magenta del aguayo), separado para mantener la paleta en un solo lugar. */
val AcentoCelebracion: Color = Magenta
