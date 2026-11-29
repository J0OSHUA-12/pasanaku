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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.codealchemist.pasanaku.ui.theme.ColoresMiembros
import com.codealchemist.pasanaku.ui.theme.FranjasAguayo
import com.codealchemist.pasanaku.ui.theme.Hoja
import com.codealchemist.pasanaku.ui.theme.LocalMovimientoReducido
import com.codealchemist.pasanaku.ui.theme.Naranja
import com.codealchemist.pasanaku.ui.theme.Oro
import com.codealchemist.pasanaku.ui.theme.OroLogo
import com.codealchemist.pasanaku.ui.theme.Papel
import com.codealchemist.pasanaku.ui.theme.PlexMono
import com.codealchemist.pasanaku.ui.theme.Primario
import com.codealchemist.pasanaku.ui.theme.PrimarioClaro
import com.codealchemist.pasanaku.ui.theme.Renglon
import com.codealchemist.pasanaku.ui.theme.Rojo
import com.codealchemist.pasanaku.ui.theme.Tinta
import com.codealchemist.pasanaku.ui.theme.TintaSuave
import com.codealchemist.pasanaku.ui.theme.Verde
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// ---------- Tiempos de movimiento compartidos ----------

object Movimiento {
    const val RAPIDO = 150
    const val NORMAL = 250
    const val LENTO = 400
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

// ---------- Superficies: blancas, con borde fino y sin sombras ----------

fun Modifier.bloque(fondo: Color = Hoja, esquina: Dp = 12.dp, borde: Color = Renglon): Modifier =
    this
        .clip(RoundedCornerShape(esquina))
        .background(fondo)
        .border(1.dp, borde, RoundedCornerShape(esquina))

@Composable
fun Tarjeta(modifier: Modifier = Modifier, fondo: Color = Hoja, borde: Color = Renglon, contenido: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .bloque(fondo, 14.dp, borde)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = contenido,
    )
}

/** Línea fina para separar filas dentro de una tarjeta. */
@Composable
fun Separador(modifier: Modifier = Modifier) = Box(modifier.fillMaxWidth().height(1.dp).background(Renglon))

// ---------- Botones ----------

/**
 * Botón plano. El principal es azul marino con texto blanco; con fondo blanco es el secundario, con borde gris.
 * Mientras espera a la wallet muestra un círculo de carga.
 */
@Composable
fun Boton(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    fondo: Color = Primario,
    habilitado: Boolean = true,
    cargando: Boolean = false,
) {
    val interaccion = remember { MutableInteractionSource() }
    val presionado by interaccion.collectIsPressedAsState()
    val activo = habilitado && !cargando
    val claro = fondo.luminance() > 0.8f
    val escala by animateFloatAsState(if (presionado && activo) 0.985f else 1f, tween(Movimiento.RAPIDO), label = "escala")
    val base = when {
        activo || cargando -> fondo
        claro -> Hoja
        else -> Renglon
    }
    val tinta = when {
        !(activo || cargando) -> TintaSuave.copy(alpha = 0.75f)
        claro -> Tinta
        else -> Hoja
    }
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .graphicsLayer { scaleX = escala; scaleY = escala }
            .clip(RoundedCornerShape(10.dp))
            .background(base)
            .then(if (claro) Modifier.border(1.dp, Borde, RoundedCornerShape(10.dp)) else Modifier)
            .clickable(interactionSource = interaccion, indication = ripple(color = if (claro) Tinta else Hoja), enabled = activo, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(cargando, transitionSpec = { fadeIn(tween(Movimiento.RAPIDO)) togetherWith fadeOut(tween(Movimiento.RAPIDO)) }, label = "boton") { espera ->
            if (espera) {
                CircularProgressIndicator(Modifier.size(20.dp), color = tinta, strokeWidth = 2.dp)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    icono?.let { Icon(it, contentDescription = null, tint = tinta, modifier = Modifier.size(18.dp)) }
                    Text(texto, style = MaterialTheme.typography.labelLarge, color = tinta, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** Botón secundario: blanco con borde gris. */
@Composable
fun BotonHoja(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, icono: ImageVector? = null, habilitado: Boolean = true) =
    Boton(texto, onClick, modifier, icono, fondo = Hoja, habilitado = habilitado)

/** Enlace de texto, para acciones de poco peso como "Saltar". */
@Composable
fun BotonTexto(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = Primario) {
    Text(
        texto,
        style = MaterialTheme.typography.labelLarge,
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
            .size(44.dp)
            .bloque(Hoja, esquina = 22.dp, borde = Borde)
            .clickable(role = Role.Button, onClickLabel = descripcion, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icono, contentDescription = descripcion, tint = Tinta, modifier = Modifier.size(20.dp)) }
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
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Primario,
            unfocusedBorderColor = Borde,
            focusedLabelColor = Primario,
            unfocusedLabelColor = TintaSuave,
            cursorColor = Primario,
            focusedLeadingIconColor = Primario,
            unfocusedLeadingIconColor = TintaSuave,
            focusedContainerColor = Hoja,
            unfocusedContainerColor = Hoja,
            focusedTextColor = Tinta,
            unfocusedTextColor = Tinta,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Opciones en fila. La elegida se marca en azul. */
@Composable
fun <T> Opciones(valores: List<T>, elegido: T, texto: (T) -> String, modifier: Modifier = Modifier, alElegir: (T) -> Unit) {
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        valores.forEach { v ->
            val sel = v == elegido
            val fondo by animateColorAsState(if (sel) PrimarioClaro else Hoja, tween(Movimiento.NORMAL), label = "fondo")
            val borde by animateColorAsState(if (sel) Primario else Borde, tween(Movimiento.NORMAL), label = "borde")
            Box(
                Modifier
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(fondo)
                    .border(if (sel) 1.5.dp else 1.dp, borde, RoundedCornerShape(10.dp))
                    .clickable(role = Role.RadioButton) { alElegir(v) }
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(texto(v), style = MaterialTheme.typography.labelLarge, color = if (sel) Primario else Tinta)
            }
        }
    }
}

/** Selector de dos o más opciones sobre una pista gris; la elegida es una pieza blanca que se desliza. */
@Composable
fun Segmentado(opciones: List<Pair<String, ImageVector?>>, elegido: Int, alElegir: (Int) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Papel)
            .border(1.dp, Renglon, RoundedCornerShape(10.dp))
            .padding(4.dp),
    ) {
        val ancho = maxWidth / opciones.size
        val x by animateDpAsState(ancho * elegido, spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow), label = "indicador")
        Box(
            Modifier
                .offset(x = x)
                .width(ancho)
                .fillMaxHeight()
                .clip(RoundedCornerShape(8.dp))
                .background(Hoja)
                .border(1.dp, Borde, RoundedCornerShape(8.dp)),
        )
        Row(Modifier.fillMaxSize()) {
            opciones.forEachIndexed { i, (texto, icono) ->
                val sel = i == elegido
                Row(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Tab) { alElegir(i) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    icono?.let {
                        Icon(it, contentDescription = null, tint = if (sel) Primario else TintaSuave, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(texto, style = MaterialTheme.typography.labelLarge, color = if (sel) Tinta else TintaSuave)
                }
            }
        }
    }
}

/** Contador con botones − y +, para la cantidad de personas o de cuotas de garantía. */
@Composable
fun Contador(valor: Int, min: Int, max: Int, alCambiar: (Int) -> Unit, texto: (Int) -> String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        BotonIcono(Iconos.Minus, tr("Menos", "Decrease"), { if (valor > min) alCambiar(valor - 1) })
        AnimatedContent(valor, transitionSpec = {
            val sube = targetState > initialState
            (slideInVertically { if (sube) it / 2 else -it / 2 } + fadeIn()) togetherWith (slideOutVertically { if (sube) -it / 2 else it / 2 } + fadeOut())
        }, label = "contador") { v ->
            Text(texto(v), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.widthIn(min = 130.dp), textAlign = TextAlign.Center)
        }
        BotonIcono(Iconos.Plus, tr("Más", "Increase"), { if (valor < max) alCambiar(valor + 1) })
    }
}

// ---------- Identidad: franja de aguayo y logo ----------

/** Franja fina con los colores del aguayo: la firma de la marca, arriba de cada pantalla. */
@Composable
fun FranjaAguayo(modifier: Modifier = Modifier, alto: Dp = 4.dp) {
    Canvas(modifier.fillMaxWidth().height(alto)) {
        val h = size.height / FranjasAguayo.size
        FranjasAguayo.forEachIndexed { i, color -> drawRect(color, topLeft = Offset(0f, i * h), size = Size(size.width, h + 0.5f)) }
    }
}

/** Logo: moneda dorada con cerradura y cinco personas en ronda, en azul marino. */
@Composable
fun LogoPasanaku(modifier: Modifier = Modifier, tamano: Dp = 96.dp, girar: Boolean = false) {
    val angulo = if (girar) bucle(0f, 360f, 6000, etiqueta = "logo") else 0f
    Canvas(modifier.size(tamano)) {
        val r = size.minDimension / 2
        val c = center
        val orbita = r * 0.74f
        drawCircle(Primario, radius = orbita, center = c, style = Stroke(width = r * 0.06f))
        drawCircle(OroLogo, radius = r * 0.42f, center = c)
        drawCircle(Hoja, radius = r * 0.095f, center = c - Offset(0f, r * 0.07f))
        drawPath(
            Path().apply {
                moveTo(c.x - r * 0.05f, c.y - r * 0.03f); lineTo(c.x + r * 0.05f, c.y - r * 0.03f)
                lineTo(c.x + r * 0.085f, c.y + r * 0.19f); lineTo(c.x - r * 0.085f, c.y + r * 0.19f); close()
            },
            Hoja,
        )
        repeat(5) { i ->
            val a = Math.toRadians(angulo + i * 72.0 - 90.0)
            val p = Offset(c.x + orbita * cos(a).toFloat(), c.y + orbita * sin(a).toFloat())
            drawCircle(Hoja, radius = r * 0.17f, center = p)
            drawCircle(Primario, radius = r * 0.13f, center = p)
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
                .border(2.dp, Hoja, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                nombre.trim().take(1).uppercase(),
                color = Hoja,
                fontWeight = FontWeight.SemiBold,
                fontSize = (tamano.value * 0.40f).sp,
            )
        }
        if (corona) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
                    .size(tamano * 0.46f)
                    .clip(CircleShape)
                    .background(Oro)
                    .border(2.dp, Hoja, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(Iconos.Crown, contentDescription = tr("Cobra en esta ronda", "Collects this round"), tint = Hoja, modifier = Modifier.size(tamano * 0.26f)) }
        }
    }
}

/** Etiqueta de estado con ícono: el color nunca es la única señal, siempre va con texto. */
@Composable
fun Pildora(texto: String, color: Color, icono: ImageVector? = null, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.10f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        icono?.let { Icon(it, contentDescription = null, tint = color, modifier = Modifier.size(14.dp)) }
        Text(texto, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

/** Ícono sobre un cuadrado redondeado con un tinte suave de su color, para encabezados de tarjeta. */
@Composable
fun IconoCirculo(icono: ImageVector, color: Color = Primario, tamano: Dp = 44.dp) {
    Box(
        Modifier
            .size(tamano)
            .clip(RoundedCornerShape(tamano * 0.26f))
            .background(color.copy(alpha = 0.10f)),
        contentAlignment = Alignment.Center,
    ) { Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(tamano * 0.5f)) }
}

fun colorMiembro(indice: Int): Color = ColoresMiembros[((indice % ColoresMiembros.size) + ColoresMiembros.size) % ColoresMiembros.size]

@Composable
fun TextoMono(texto: String, color: Color = TintaSuave, modifier: Modifier = Modifier) {
    Text(texto, fontFamily = PlexMono, fontSize = 13.sp, color = color, modifier = modifier)
}

// ---------- Números, tiempo y progreso ----------

/** Monto que sube o baja animado hasta su valor nuevo. */
@Composable
fun Monto(valor: Double, estilo: TextStyle, color: Color = Tinta, sufijo: String = " pUSDC", modifier: Modifier = Modifier) {
    val animado by animateFloatAsState(valor.toFloat(), tween(700, easing = FastOutSlowInEasing), label = "monto")
    val entero = valor % 1.0 == 0.0
    val texto = if (entero) animado.roundToInt().toString() else "%.2f".format(animado)
    Text(texto + sufijo, style = estilo, color = color, modifier = modifier)
}

/** "2:05", "5 h 12 min" o "3 días 4 h", según cuánto falte. */
fun tiempoRestante(s: Long): String = when {
    s <= 0 -> "0:00"
    s < 3600 -> "${s / 60}:${"%02d".format(s % 60)}"
    s < 86400 -> "${s / 3600} h ${(s % 3600) / 60} min"
    else -> {
        val d = s / 86400
        "$d ${if (d == 1L) tr("día", "day") else tr("días", "days")} ${(s % 86400) / 3600} h"
    }
}

/** Cuenta regresiva de la ronda en un anillo. Se descuenta cada segundo y se corrige con cada lectura de la cadena. */
@Composable
fun AnilloTiempo(segundos: Long, total: Long, modifier: Modifier = Modifier, tamano: Dp = 112.dp) {
    var restantes by remember { mutableLongStateOf(segundos) }
    LaunchedEffect(segundos) {
        restantes = segundos
        while (restantes > 0) { delay(1000); restantes-- }
    }
    val fraccion by animateFloatAsState((restantes.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f), tween(950, easing = LinearEasing), label = "anillo")
    val color by animateColorAsState(when { restantes == 0L -> Rojo; restantes <= 10 -> Naranja; else -> Primario }, tween(Movimiento.LENTO), label = "color")
    Box(modifier.size(tamano), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val grosor = 7.dp.toPx()
            val lado = size.minDimension - grosor
            val esquina = Offset((size.width - lado) / 2, (size.height - lado) / 2)
            drawArc(Renglon, -90f, 360f, false, topLeft = esquina, size = Size(lado, lado), style = Stroke(grosor))
            drawArc(color, -90f, 360f * fraccion, false, topLeft = esquina, size = Size(lado, lado), style = Stroke(grosor, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(tiempoRestante(restantes), fontFamily = PlexMono, fontSize = if (restantes < 3600) 21.sp else 13.sp, color = Tinta, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
            Text(if (restantes > 0) tr("quedan", "left") else tr("venció", "expired"), style = MaterialTheme.typography.labelSmall, color = TintaSuave)
        }
    }
}

/** Barra de progreso fina. */
@Composable
fun Progreso(fraccion: Float, modifier: Modifier = Modifier, color: Color = Verde) {
    val f by animateFloatAsState(fraccion.coerceIn(0f, 1f), tween(600, easing = FastOutSlowInEasing), label = "progreso")
    Box(
        modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50))
            .background(Renglon),
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(f)
                .clip(RoundedCornerShape(50))
                .background(color),
        )
    }
}

/** Bloques que laten mientras se lee el grupo de la cadena. */
@Composable
fun Esqueleto(alto: Dp, modifier: Modifier = Modifier) {
    val a = bucle(0.5f, 0.9f, 900, ida = true, etiqueta = "esqueleto")
    Box(
        modifier
            .fillMaxWidth()
            .height(alto)
            .graphicsLayer { alpha = a }
            .clip(RoundedCornerShape(14.dp))
            .background(Renglon),
    )
}

// ---------- Entradas ----------

/** Aparece desde abajo con un pequeño retraso según su posición (entrada escalonada). */
@Composable
fun Modifier.aparecer(indice: Int = 0): Modifier {
    val reducido = LocalMovimientoReducido.current
    val anim = remember { Animatable(if (reducido) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reducido) {
            delay(indice * 45L)
            anim.animateTo(1f, tween(Movimiento.LENTO, easing = FastOutSlowInEasing))
        }
    }
    return this.graphicsLayer {
        alpha = anim.value
        translationY = (1f - anim.value) * 12.dp.toPx()
    }
}
