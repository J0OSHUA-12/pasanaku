package com.codealchemist.pasanaku.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.codealchemist.pasanaku.ui.theme.Maiz
import com.codealchemist.pasanaku.ui.theme.Papel
import com.codealchemist.pasanaku.ui.theme.Renglon
import com.codealchemist.pasanaku.ui.theme.Tinta
import com.codealchemist.pasanaku.ui.theme.TintaSuave
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private class Paso(val titulo: String, val texto: String, val dibujo: @Composable () -> Unit)

private val pasos = listOf(
    Paso(
        "Así funciona un pasanaku",
        "Un grupo de conocidos pone la misma cuota cada semana o cada mes. En cada ronda uno se lleva el pozo, hasta que todos cobran.",
    ) { DibujoRonda() },
    Paso(
        "La plata no la guarda nadie",
        "Las cuotas y las garantías van a una bóveda en Solana que ninguna persona puede abrir: ni el organizador ni nosotros. Solo se mueve con las reglas del grupo.",
    ) { DibujoBoveda() },
    Paso(
        "Si alguien no paga, su garantía paga",
        "Al entrar, cada uno deja una garantía. Si alguien no paga su cuota, el programa usa su garantía y el que cobra recibe igual. El grupo elige: blindada (cubre todo) o de confianza (algunas cuotas).",
    ) { DibujoGarantia() },
    Paso(
        "Un sorteo que nadie puede trucar",
        "Los turnos salen de un bloque de Solana que nadie conocía cuando se llenó el grupo, y cualquiera puede comprobarlo. Si prefieren, cada uno elige su turno.",
    ) { DibujoSorteo() },
    Paso(
        "En dólares digitales",
        "Ahorras en dólares digitales (USDC): la inflación del boliviano no se come el pozo de los últimos turnos. Para probar, usa Phantom en modo Devnet: es plata de prueba.",
    ) { DibujoDolar() },
)

/** Tutorial de bienvenida: cinco pasos con "Siguiente", "Saltar" y "Empezar". */
@Composable
fun Tutorial(alTerminar: () -> Unit) {
    val estado = rememberPagerState { pasos.size }
    val alcance = rememberCoroutineScope()
    val ultimo = estado.currentPage == pasos.lastIndex
    Column(
        Modifier
            .fillMaxSize()
            .background(Papel)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        FranjaAguayo()
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${estado.currentPage + 1} de ${pasos.size}", style = MaterialTheme.typography.labelMedium, color = TintaSuave, modifier = Modifier.weight(1f).padding(start = 8.dp))
            if (!ultimo) BotonTexto("Saltar", alTerminar)
        }
        HorizontalPager(estado, modifier = Modifier.weight(1f)) { pagina ->
            val desfase = ((estado.currentPage - pagina) + estado.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    Modifier
                        .graphicsLayer {
                            alpha = 1f - desfase * 0.7f
                            scaleX = 1f - desfase * 0.15f
                            scaleY = 1f - desfase * 0.15f
                            translationX = desfase * 60f
                        }
                        .semantics { contentDescription = pasos[pagina].titulo },
                ) { pasos[pagina].dibujo() }
                Spacer(Modifier.height(28.dp))
                Column(Modifier.widthIn(max = 460.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(pasos[pagina].titulo, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
                    Text(pasos[pagina].texto, style = MaterialTheme.typography.bodyLarge, color = TintaSuave, textAlign = TextAlign.Center)
                }
            }
        }
        // Puntos: el de la página actual se estira.
        Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalArrangement = Arrangement.Center) {
            pasos.indices.forEach { i ->
                val ancho by animateDpAsState(if (i == estado.currentPage) 28.dp else 10.dp, spring(dampingRatio = 0.7f), label = "punto")
                Box(
                    Modifier
                        .padding(horizontal = 4.dp)
                        .size(width = ancho, height = 10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (i == estado.currentPage) Maiz else Renglon)
                        .border(1.5.dp, Tinta, RoundedCornerShape(50)),
                )
            }
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 16.dp), contentAlignment = Alignment.Center) {
            AnimatedContent(ultimo, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "tutorialBoton", modifier = Modifier.widthIn(max = 520.dp)) { fin ->
                if (fin) {
                    Boton("Empezar", alTerminar, icono = Iconos.ArrowRight)
                } else {
                    Boton("Siguiente", { alcance.launch { estado.animateScrollToPage(estado.currentPage + 1) } }, icono = Iconos.ArrowRight)
                }
            }
        }
        Spacer(Modifier.width(0.dp))
    }
}
