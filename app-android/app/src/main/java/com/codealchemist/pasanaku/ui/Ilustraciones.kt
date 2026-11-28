package com.codealchemist.pasanaku.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codealchemist.pasanaku.ui.theme.Azul
import com.codealchemist.pasanaku.ui.theme.Bricolage
import com.codealchemist.pasanaku.ui.theme.ColoresAguayo
import com.codealchemist.pasanaku.ui.theme.Hoja
import com.codealchemist.pasanaku.ui.theme.LocalMovimientoReducido
import com.codealchemist.pasanaku.ui.theme.Maiz
import com.codealchemist.pasanaku.ui.theme.Renglon
import com.codealchemist.pasanaku.ui.theme.Rojo
import com.codealchemist.pasanaku.ui.theme.Tinta
import com.codealchemist.pasanaku.ui.theme.Turquesa
import com.codealchemist.pasanaku.ui.theme.Verde
import kotlin.math.cos
import kotlin.math.sin

// Dibujos planos del tutorial, con borde de tinta y los colores del aguayo. Todos se mueven despacio
// (y se quedan quietos si Android tiene "Quitar animaciones").

@Composable
private fun tiempo(milis: Int, ida: Boolean = false, etiqueta: String): Float {
    if (LocalMovimientoReducido.current) return 0.5f
    return rememberInfiniteTransition(label = etiqueta).animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(milis, easing = if (ida) FastOutSlowInEasing else LinearEasing), if (ida) RepeatMode.Reverse else RepeatMode.Restart),
        label = etiqueta,
    ).value
}

private fun DrawScope.contorno(ancho: Float = 2.dp.toPx()) = Stroke(width = ancho)

/** Una persona: cabeza y hombros, con borde de tinta. */
private fun DrawScope.persona(centro: Offset, r: Float, color: Color) {
    val cuerpo = Path().apply {
        moveTo(centro.x - r * 1.05f, centro.y + r * 1.9f)
        cubicTo(centro.x - r * 1.05f, centro.y + r * 0.7f, centro.x + r * 1.05f, centro.y + r * 0.7f, centro.x + r * 1.05f, centro.y + r * 1.9f)
        close()
    }
    drawPath(cuerpo, color)
    drawPath(cuerpo, Tinta, style = contorno())
    drawCircle(color, radius = r * 0.62f, center = centro)
    drawCircle(Tinta, radius = r * 0.62f, center = centro, style = contorno())
}

private fun DrawScope.moneda(centro: Offset, r: Float, color: Color = Maiz) {
    drawCircle(color, radius = r, center = centro)
    drawCircle(Tinta, radius = r, center = centro, style = contorno())
    drawCircle(Tinta, radius = r * 0.62f, center = centro, style = contorno(1.2.dp.toPx()))
}

/** 1. Cinco personas en ronda y el pozo al centro; la ronda gira y el pozo pasa de mano en mano. */
@Composable
fun DibujoRonda(tamano: Dp = 240.dp) {
    val t = tiempo(12000, etiqueta = "ronda")
    Canvas(Modifier.size(tamano)) {
        val c = center
        val R = size.minDimension * 0.34f
        drawCircle(Tinta, radius = R, center = c, style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f))))
        // El pozo: tres monedas apiladas.
        val r = size.minDimension * 0.07f
        moneda(c + Offset(0f, r * 0.9f), r)
        moneda(c + Offset(0f, 0f), r)
        moneda(c - Offset(0f, r * 0.9f), r)
        ColoresAguayo.take(5).forEachIndexed { i, color ->
            val a = Math.toRadians(t * 360.0 + i * 72.0 - 90.0)
            val p = Offset(c.x + R * cos(a).toFloat(), c.y + R * sin(a).toFloat() - r * 0.8f)
            persona(p, size.minDimension * 0.06f, color)
        }
    }
}

/** 2. Una bóveda cerrada; las monedas entran por la ranura. */
@Composable
fun DibujoBoveda(tamano: Dp = 240.dp) {
    val t = tiempo(1800, etiqueta = "boveda")
    Canvas(Modifier.size(tamano)) {
        val w = size.width * 0.62f
        val h = size.height * 0.5f
        val izq = (size.width - w) / 2
        val arriba = size.height * 0.36f
        // Moneda cayendo hacia la ranura.
        val cy = size.height * 0.08f + (arriba - size.height * 0.08f) * t
        if (t < 0.92f) moneda(Offset(size.width / 2, cy), size.minDimension * 0.06f)
        drawRoundRect(Azul, topLeft = Offset(izq, arriba), size = Size(w, h), cornerRadius = CornerRadius(18.dp.toPx()))
        drawRoundRect(Tinta, topLeft = Offset(izq, arriba), size = Size(w, h), cornerRadius = CornerRadius(18.dp.toPx()), style = contorno(2.5.dp.toPx()))
        // Ranura
        drawRoundRect(Tinta, topLeft = Offset(size.width / 2 - w * 0.18f, arriba + h * 0.1f), size = Size(w * 0.36f, h * 0.06f), cornerRadius = CornerRadius(8f))
        // Perilla con marcas
        val p = Offset(size.width / 2, arriba + h * 0.58f)
        val rp = h * 0.22f
        drawCircle(Hoja, radius = rp, center = p)
        drawCircle(Tinta, radius = rp, center = p, style = contorno(2.5.dp.toPx()))
        for (k in 0 until 8) {
            val a = Math.toRadians(k * 45.0)
            drawLine(Tinta, p + Offset((rp * 0.62f * cos(a)).toFloat(), (rp * 0.62f * sin(a)).toFloat()), p + Offset((rp * 0.85f * cos(a)).toFloat(), (rp * 0.85f * sin(a)).toFloat()), strokeWidth = 2.dp.toPx())
        }
        drawCircle(Maiz, radius = rp * 0.3f, center = p)
        drawCircle(Tinta, radius = rp * 0.3f, center = p, style = contorno())
        // Patas
        drawRect(Tinta, topLeft = Offset(izq + w * 0.12f, arriba + h), size = Size(w * 0.12f, h * 0.08f))
        drawRect(Tinta, topLeft = Offset(izq + w * 0.76f, arriba + h), size = Size(w * 0.12f, h * 0.08f))
    }
}

/** 3. Un escudo cubre la cuota que faltaba: el hueco punteado se llena con una moneda. */
@Composable
fun DibujoGarantia(tamano: Dp = 240.dp) {
    val t = tiempo(2200, ida = true, etiqueta = "garantia")
    Canvas(Modifier.size(tamano)) {
        val s = size.minDimension
        // Fila de cuotas: la tercera falta y la cubre el escudo.
        val y = s * 0.78f
        val r = s * 0.065f
        for (i in 0 until 4) {
            val x = s * (0.2f + i * 0.2f)
            if (i == 2) {
                drawCircle(Tinta, radius = r, center = Offset(x, y), style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))))
                if (t > 0.5f) moneda(Offset(x, y), r * ((t - 0.5f) * 2f), Verde)
            } else {
                moneda(Offset(x, y), r)
            }
        }
        // Escudo
        val cx = s / 2
        val arriba = s * 0.1f
        val ancho = s * 0.42f
        val alto = s * 0.5f
        val escudo = Path().apply {
            moveTo(cx, arriba)
            lineTo(cx + ancho / 2, arriba + alto * 0.16f)
            cubicTo(cx + ancho / 2, arriba + alto * 0.62f, cx + ancho * 0.2f, arriba + alto * 0.9f, cx, arriba + alto)
            cubicTo(cx - ancho * 0.2f, arriba + alto * 0.9f, cx - ancho / 2, arriba + alto * 0.62f, cx - ancho / 2, arriba + alto * 0.16f)
            close()
        }
        drawPath(escudo, Verde)
        drawPath(escudo, Tinta, style = contorno(2.5.dp.toPx()))
        val visto = Path().apply {
            moveTo(cx - ancho * 0.2f, arriba + alto * 0.48f)
            lineTo(cx - ancho * 0.04f, arriba + alto * 0.64f)
            lineTo(cx + ancho * 0.22f, arriba + alto * 0.34f)
        }
        drawPath(visto, Hoja, style = Stroke(5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

/** 4. Bloques de Solana encadenados; uno se ilumina y de ahí salen los turnos. */
@Composable
fun DibujoSorteo(tamano: Dp = 240.dp) {
    val t = tiempo(2400, etiqueta = "sorteo")
    Canvas(Modifier.size(tamano)) {
        val s = size.minDimension
        val lado = s * 0.2f
        val y = s * 0.22f
        val elegido = (t * 3).toInt().coerceIn(0, 2)
        for (i in 0 until 3) {
            val x = s * (0.12f + i * 0.29f)
            if (i < 2) drawLine(Tinta, Offset(x + lado, y + lado / 2), Offset(x + s * 0.29f, y + lado / 2), strokeWidth = 3.dp.toPx())
            val color = if (i == elegido) Maiz else Turquesa
            drawRoundRect(color, topLeft = Offset(x, y), size = Size(lado, lado), cornerRadius = CornerRadius(10f))
            drawRoundRect(Tinta, topLeft = Offset(x, y), size = Size(lado, lado), cornerRadius = CornerRadius(10f), style = contorno(2.5.dp.toPx()))
            for (k in 1..3) drawLine(Tinta, Offset(x + lado * 0.2f, y + lado * k / 4.2f), Offset(x + lado * 0.8f, y + lado * k / 4.2f), strokeWidth = 1.5.dp.toPx())
        }
        // Flecha hacia los turnos
        drawLine(Tinta, Offset(s / 2, y + lado * 1.15f), Offset(s / 2, s * 0.58f), strokeWidth = 2.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
        // Turnos 1, 2, 3 como fichas de colores
        for (i in 0 until 3) {
            val p = Offset(s * (0.28f + i * 0.22f), s * 0.74f)
            drawCircle(ColoresAguayo[i], radius = s * 0.08f, center = p)
            drawCircle(Tinta, radius = s * 0.08f, center = p, style = contorno(2.dp.toPx()))
        }
    }
}

/** 5. Un dólar digital firme frente a una línea del boliviano que baja. */
@Composable
fun DibujoDolar(tamano: Dp = 240.dp) {
    val t = tiempo(2600, ida = true, etiqueta = "dolar")
    Box(Modifier.size(tamano), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(tamano)) {
            val s = size.minDimension
            // Línea que baja (la inflación)
            val linea = Path().apply {
                moveTo(s * 0.08f, s * 0.2f)
                lineTo(s * 0.3f, s * 0.3f)
                lineTo(s * 0.45f, s * 0.26f)
                lineTo(s * 0.62f, s * 0.5f)
                lineTo(s * 0.92f, s * 0.62f + s * 0.06f * t)
            }
            drawPath(linea, Rojo, style = Stroke(4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            // Moneda de dólar digital, firme
            val c = Offset(s * 0.5f, s * 0.58f)
            drawCircle(Verde, radius = s * 0.22f, center = c)
            drawCircle(Tinta, radius = s * 0.22f, center = c, style = contorno(2.5.dp.toPx()))
            drawCircle(Hoja.copy(alpha = 0.35f), radius = s * 0.16f, center = c, style = contorno(2.dp.toPx()))
            drawRoundRect(Renglon, topLeft = Offset(s * 0.06f, s * 0.86f), size = Size(s * 0.88f, s * 0.03f), cornerRadius = CornerRadius(6f))
        }
        Text("$", fontFamily = Bricolage, fontWeight = FontWeight.ExtraBold, fontSize = (tamano.value * 0.2f).sp, color = Hoja, modifier = Modifier.align(Alignment.Center))
        Text("Bs", fontFamily = Bricolage, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Rojo, modifier = Modifier.align(Alignment.TopEnd))
    }
}
