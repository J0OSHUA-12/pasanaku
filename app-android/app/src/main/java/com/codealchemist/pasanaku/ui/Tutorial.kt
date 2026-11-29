package com.codealchemist.pasanaku.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.codealchemist.pasanaku.ui.theme.Oro
import com.codealchemist.pasanaku.ui.theme.Papel
import com.codealchemist.pasanaku.ui.theme.Primario
import com.codealchemist.pasanaku.ui.theme.Renglon
import com.codealchemist.pasanaku.ui.theme.TintaSuave
import com.codealchemist.pasanaku.ui.theme.Turquesa
import com.codealchemist.pasanaku.ui.theme.Verde
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

/** Primera pantalla: elegir entre español e inglés. Se puede cambiar después en Ayuda. */
@Composable
fun ElegirIdioma(alElegir: (ingles: Boolean) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Papel)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        FranjaAguayo()
        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Column(Modifier.widthIn(max = 460.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                LogoPasanaku(Modifier.aparecer(0), tamano = 76.dp)
                Text("Pasanaku", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.aparecer(1))
                Text(
                    "Elige tu idioma\nChoose your language",
                    style = MaterialTheme.typography.bodyLarge, color = TintaSuave, textAlign = TextAlign.Center, modifier = Modifier.aparecer(2),
                )
                Spacer(Modifier.height(8.dp))
                OpcionIdioma("Español", "Continuar en español", Modifier.aparecer(3)) { alElegir(false) }
                OpcionIdioma("English", "Continue in English", Modifier.aparecer(4)) { alElegir(true) }
            }
        }
    }
}

@Composable
private fun OpcionIdioma(idioma: String, detalle: String, modifier: Modifier, alTocar: () -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .bloque()
            .clickable(role = Role.Button, onClick = alTocar)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(idioma, style = MaterialTheme.typography.titleLarge)
            Text(detalle, style = MaterialTheme.typography.bodySmall, color = TintaSuave)
        }
        Icon(Iconos.ArrowRight, contentDescription = null, tint = Primario, modifier = Modifier.size(20.dp))
    }
}

private class Paso(val icono: ImageVector, val color: androidx.compose.ui.graphics.Color, val titulo: String, val texto: String)

private fun pasos() = listOf(
    Paso(
        Iconos.UsersThree, Primario,
        tr("Así funciona un pasanaku", "How a pasanaku works"),
        tr(
            "Un grupo de conocidos pone la misma cuota cada semana o cada mes. En cada ronda uno se lleva el pozo, hasta que todos cobran.",
            "A group of people who know each other put in the same amount every week or month. Each round one person takes the pot, until everyone has collected.",
        ),
    ),
    Paso(
        Iconos.Vault, Primario,
        tr("La plata no la guarda nadie", "Nobody holds the money"),
        tr(
            "Las cuotas y las garantías van a una bóveda en Solana que ninguna persona puede abrir: ni el organizador ni nosotros. Solo se mueve con las reglas del grupo.",
            "Contributions and guarantees go to a vault on Solana that no person can open: not the organizer, not us. It only moves by the group's rules.",
        ),
    ),
    Paso(
        Iconos.ShieldCheck, Verde,
        tr("Si alguien no paga, su garantía paga", "If someone doesn't pay, their guarantee does"),
        tr(
            "Al entrar, cada uno deja una garantía. Si alguien no paga su cuota, el programa usa su garantía y el que cobra recibe igual. El grupo elige: blindada (cubre todo) o de confianza (algunas cuotas).",
            "When joining, everyone leaves a guarantee. If someone misses a payment, the program uses their guarantee and whoever collects still gets paid. The group chooses: full cover (covers everything) or trust (a few contributions).",
        ),
    ),
    Paso(
        Iconos.Shuffle, Turquesa,
        tr("Un sorteo que nadie puede trucar", "A draw nobody can rig"),
        tr(
            "Los turnos salen de un bloque de Solana que nadie conocía cuando se llenó el grupo, y cualquiera puede comprobarlo. Si prefieren, cada uno elige su turno.",
            "Turns come from a Solana block nobody knew when the group filled up, and anyone can verify it. If you prefer, each person picks their own turn.",
        ),
    ),
    Paso(
        Iconos.CurrencyDollar, Oro,
        tr("En dólares digitales", "In digital dollars"),
        tr(
            "Ahorras en dólares digitales (USDC): la inflación del boliviano no se come el pozo de los últimos turnos. Para probar, usa Phantom en modo Devnet: es plata de prueba.",
            "You save in digital dollars (USDC): inflation doesn't eat the pot of the last turns. To try it, use Phantom in Devnet mode: it's test money.",
        ),
    ),
)

/** Tutorial de bienvenida: cinco pasos con "Siguiente", "Saltar" y "Empezar". */
@Composable
fun Tutorial(alTerminar: () -> Unit) {
    val pasos = pasos()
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
            Text(tr("${estado.currentPage + 1} de ${pasos.size}", "${estado.currentPage + 1} of ${pasos.size}"), style = MaterialTheme.typography.labelMedium, color = TintaSuave, modifier = Modifier.weight(1f).padding(start = 8.dp))
            if (!ultimo) BotonTexto(tr("Saltar", "Skip"), alTerminar)
        }
        HorizontalPager(estado, modifier = Modifier.weight(1f)) { pagina ->
            val desfase = ((estado.currentPage - pagina) + estado.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
            val paso = pasos[pagina]
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(Modifier.graphicsLayer { alpha = 1f - desfase * 0.8f; translationX = desfase * 40f }) {
                    IconoCirculo(paso.icono, paso.color, 112.dp)
                }
                Spacer(Modifier.height(32.dp))
                Column(Modifier.widthIn(max = 460.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(paso.titulo, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
                    Text(paso.texto, style = MaterialTheme.typography.bodyLarge, color = TintaSuave, textAlign = TextAlign.Center)
                }
            }
        }
        // Puntos: el de la página actual se estira.
        Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalArrangement = Arrangement.Center) {
            pasos.indices.forEach { i ->
                val ancho by animateDpAsState(if (i == estado.currentPage) 24.dp else 8.dp, spring(dampingRatio = 0.9f), label = "punto")
                Box(
                    Modifier
                        .padding(horizontal = 4.dp)
                        .size(width = ancho, height = 8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (i == estado.currentPage) Primario else Renglon),
                )
            }
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 16.dp), contentAlignment = Alignment.Center) {
            AnimatedContent(ultimo, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "tutorialBoton", modifier = Modifier.widthIn(max = 520.dp)) { fin ->
                if (fin) {
                    Boton(tr("Empezar", "Get started"), alTerminar, icono = Iconos.ArrowRight)
                } else {
                    Boton(tr("Siguiente", "Next"), { alcance.launch { estado.animateScrollToPage(estado.currentPage + 1) } }, icono = Iconos.ArrowRight)
                }
            }
        }
        Spacer(Modifier.height(0.dp))
    }
}

