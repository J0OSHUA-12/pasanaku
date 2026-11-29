package com.codealchemist.pasanaku

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.codealchemist.pasanaku.ui.AnilloTiempo
import com.codealchemist.pasanaku.ui.Avatar
import com.codealchemist.pasanaku.ui.Boton
import com.codealchemist.pasanaku.ui.BotonHoja
import com.codealchemist.pasanaku.ui.BotonIcono
import com.codealchemist.pasanaku.ui.BotonTexto
import com.codealchemist.pasanaku.ui.Campo
import com.codealchemist.pasanaku.ui.Contador
import com.codealchemist.pasanaku.ui.ElegirIdioma
import com.codealchemist.pasanaku.ui.Esqueleto
import com.codealchemist.pasanaku.ui.FranjaAguayo
import com.codealchemist.pasanaku.ui.IconoCirculo
import com.codealchemist.pasanaku.ui.Iconos
import com.codealchemist.pasanaku.ui.Idioma
import com.codealchemist.pasanaku.ui.LogoPasanaku
import com.codealchemist.pasanaku.ui.Monto
import com.codealchemist.pasanaku.ui.Movimiento
import com.codealchemist.pasanaku.ui.Opciones
import com.codealchemist.pasanaku.ui.Pildora
import com.codealchemist.pasanaku.ui.Progreso
import com.codealchemist.pasanaku.ui.Segmentado
import com.codealchemist.pasanaku.ui.Separador
import com.codealchemist.pasanaku.ui.Tarjeta
import com.codealchemist.pasanaku.ui.TextoMono
import com.codealchemist.pasanaku.ui.Tutorial
import com.codealchemist.pasanaku.ui.aparecer
import com.codealchemist.pasanaku.ui.bloque
import com.codealchemist.pasanaku.ui.colorMiembro
import com.codealchemist.pasanaku.ui.theme.Azul
import com.codealchemist.pasanaku.ui.theme.Borde
import com.codealchemist.pasanaku.ui.theme.Hoja
import com.codealchemist.pasanaku.ui.theme.Naranja
import com.codealchemist.pasanaku.ui.theme.Oro
import com.codealchemist.pasanaku.ui.theme.OroClaro
import com.codealchemist.pasanaku.ui.theme.Papel
import com.codealchemist.pasanaku.ui.theme.PasanakuTheme
import com.codealchemist.pasanaku.ui.theme.PlexMono
import com.codealchemist.pasanaku.ui.theme.Primario
import com.codealchemist.pasanaku.ui.theme.PrimarioClaro
import com.codealchemist.pasanaku.ui.theme.Renglon
import com.codealchemist.pasanaku.ui.theme.Rojo
import com.codealchemist.pasanaku.ui.theme.RojoClaro
import com.codealchemist.pasanaku.ui.theme.Tinta
import com.codealchemist.pasanaku.ui.theme.TintaSuave
import com.codealchemist.pasanaku.ui.theme.Turquesa
import com.codealchemist.pasanaku.ui.theme.Verde
import com.codealchemist.pasanaku.ui.tiempoRestante
import com.codealchemist.pasanaku.ui.tr
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogs
import kotlinx.coroutines.delay

/** Frecuencias reales del pasanaku (en segundos), más una de demo para probar en minutos. */
private val FRECUENCIAS = listOf(60L, 86_400L, 604_800L, 1_296_000L, 2_592_000L)

private fun nombreFrecuencia(segundos: Long): String = when (segundos) {
    60L -> tr("Demo · 1 min", "Demo · 1 min")
    86_400L -> tr("Cada día", "Daily")
    604_800L -> tr("Cada semana", "Weekly")
    1_296_000L -> tr("Cada 15 días", "Every 15 days")
    else -> tr("Cada mes", "Monthly")
}

/** "cada semana", "cada 15 días", "cada minuto (demo)"… */
fun frecuencia(segundos: Long): String = when (segundos) {
    60L -> tr("cada minuto (demo)", "every minute (demo)")
    86_400L -> tr("cada día", "daily")
    604_800L -> tr("cada semana", "weekly")
    1_296_000L -> tr("cada 15 días", "every 15 days")
    2_592_000L -> tr("cada mes", "monthly")
    else -> when {
        segundos < 3600 -> tr("cada ${segundos / 60} min", "every ${segundos / 60} min")
        segundos < 86_400 -> tr("cada ${segundos / 3600} h", "every ${segundos / 3600} h")
        else -> tr("cada ${segundos / 86_400} días", "every ${segundos / 86_400} days")
    }
}

/** Cuánto dura todo el pasanaku: "3 semanas", "10 meses", "5 minutos (demo)". */
fun duracionTotal(rondas: Int, segundos: Long): String = when (segundos) {
    60L -> tr("$rondas minutos (demo)", "$rondas minutes (demo)")
    86_400L -> tr("$rondas días", "$rondas days")
    604_800L -> tr("$rondas semanas", "$rondas weeks")
    1_296_000L -> tr("${rondas * 15} días", "${rondas * 15} days")
    2_592_000L -> tr("$rondas meses", "$rondas months")
    else -> tiempoRestante(rondas * segundos)
}

fun cuotas(n: Int): String = if (n == 1) tr("1 cuota", "1 contribution") else tr("$n cuotas", "$n contributions")

fun garantiaTexto(rondas: Int): String =
    if (rondas == 0) tr("Blindada", "Full cover") else tr("De confianza · ${cuotas(rondas)}", "Trust · ${cuotas(rondas)}")

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        abrirEnlace(intent)
        setContent {
            PasanakuTheme {
                val ui by vm.ui.collectAsStateWithLifecycle()
                // Lo que pasa en el grupo se muestra en un aviso arriba (la voz ya lo anuncia desde el ViewModel).
                var banner by remember { mutableStateOf<Evento?>(null) }
                var sorteo by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    vm.eventos.collect { e -> if (e is Evento.Sorteo) sorteo = true else banner = e }
                }
                LaunchedEffect(banner) { if (banner != null) { delay(4500); banner = null } }
                LaunchedEffect(ui.mensaje) { if (ui.mensaje != null && ui.error == null) { delay(7000); vm.limpiarAvisos() } }

                when (ui.pantalla) {
                    Pantalla.Idioma -> ElegirIdioma { vm.elegirIdioma(it) }
                    Pantalla.Tutorial -> Tutorial { vm.terminarTutorial() }
                    else -> {
                        Box(Modifier.fillMaxSize().background(Papel)) {
                            Column(Modifier.fillMaxSize()) {
                                Spacer(Modifier.statusBarsPadding())
                                FranjaAguayo()
                                Box(Modifier.weight(1f)) {
                                    AnimatedContent(
                                        targetState = ui.pantalla,
                                        transitionSpec = {
                                            val adelante = targetState.ordinal > initialState.ordinal
                                            (slideInHorizontally(tween(Movimiento.LENTO, easing = FastOutSlowInEasing)) { if (adelante) it / 10 else -it / 10 } + fadeIn(tween(Movimiento.LENTO))) togetherWith
                                                (slideOutHorizontally(tween(Movimiento.NORMAL)) { if (adelante) -it / 10 else it / 10 } + fadeOut(tween(Movimiento.NORMAL)))
                                        },
                                        label = "pantalla",
                                    ) { pantalla ->
                                        Column(
                                            Modifier
                                                .fillMaxSize()
                                                .verticalScroll(rememberScrollState())
                                                .imePadding()
                                                .padding(horizontal = 20.dp, vertical = 14.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Column(Modifier.widthIn(max = 560.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                                Encabezado(ui)
                                                when (pantalla) {
                                                    Pantalla.Inicio -> Inicio(ui)
                                                    Pantalla.Grupos -> MisPasanakus(ui)
                                                    Pantalla.Crear -> Crear(ui)
                                                    Pantalla.Ayuda -> Ayuda()
                                                    Pantalla.Grupo -> VistaGrupo(ui)
                                                    Pantalla.Idioma, Pantalla.Tutorial -> Unit
                                                }
                                                Spacer(Modifier.height(110.dp))
                                            }
                                        }
                                    }
                                }
                                AnimatedVisibility(ui.pantalla != Pantalla.Grupo, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                                    BarraMenu(ui.pantalla) { vm.ir(it) }
                                }
                            }
                            BannerEvento(banner, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(16.dp)) { banner = null }
                            Avisos(ui, Modifier.align(Alignment.BottomCenter).padding(bottom = if (ui.pantalla == Pantalla.Grupo) 0.dp else 80.dp))
                            if (sorteo) ResultadoSorteo(ui.grupo) { sorteo = false }
                        }
                        BackHandler(enabled = ui.pantalla != Pantalla.Inicio) {
                            vm.ir(if (ui.pantalla == Pantalla.Grupo) Pantalla.Grupos else Pantalla.Inicio)
                        }
                    }
                }
                SeekerConnectDialogs(vm.dialogs)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        abrirEnlace(intent)
    }

    /** pasanaku://grupo/<dir> o https://<backend>/unirse/<dir> abren el grupo directamente. */
    private fun abrirEnlace(intent: Intent?) {
        val datos = intent?.data ?: return
        val dir = datos.lastPathSegment ?: return
        if (dir.length in 32..44) vm.abrirGrupo(dir)
    }

    private fun compartir(texto: String) {
        val envio = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto)
        startActivity(Intent.createChooser(envio, tr("Compartir", "Share")))
    }

    private fun reglas(g: Grupo): String = if (!Idioma.ingles) {
        "Reglas de nuestro pasanaku (en Solana, con la app Pasanaku):\n" +
            "• Cuota: ${g.aporte.limpio()} pUSDC ${frecuencia(g.duracionRonda)}.\n" +
            "• Somos ${g.maxMiembros} personas. Pozo de cada ronda: ${g.pozo.limpio()} pUSDC.\n" +
            "• Turnos: ${if (g.modo == "sorteo") "por sorteo, con un bloque de Solana que nadie conocía" else "cada uno elige el suyo al entrar"}.\n" +
            "• Garantía: ${if (g.garantiaRondas == 0) "blindada (cubre todo lo que alguien pueda dejar de pagar)" else "de confianza (hasta ${cuotas(g.garantiaRondas)} por persona)"}.\n" +
            "• Si alguien no paga, su garantía paga por él.\n" +
            "• Nadie entra a mitad del juego y nadie se va después de empezar.\n" +
            "• La plata está en una bóveda que ninguna persona puede abrir.\n" +
            "Únete aquí: ${Api.enlaceInvitacion(g.direccion)}"
    } else {
        "Rules of our pasanaku (on Solana, with the Pasanaku app):\n" +
            "• Contribution: ${g.aporte.limpio()} pUSDC ${frecuencia(g.duracionRonda)}.\n" +
            "• We are ${g.maxMiembros} people. Pot per round: ${g.pozo.limpio()} pUSDC.\n" +
            "• Turns: ${if (g.modo == "sorteo") "drawn with a Solana block nobody knew in advance" else "each person picks theirs when joining"}.\n" +
            "• Guarantee: ${if (g.garantiaRondas == 0) "full cover (covers anything someone might fail to pay)" else "trust (up to ${cuotas(g.garantiaRondas)} per person)"}.\n" +
            "• If someone doesn't pay, their guarantee pays for them.\n" +
            "• Nobody joins halfway and nobody leaves after it starts.\n" +
            "• The money sits in a vault no person can open.\n" +
            "Join here: ${Api.enlaceInvitacion(g.direccion)}"
    }

    private fun faltanPersonas(n: Int) = when (n) {
        1 -> tr("Falta 1 persona", "1 more person needed")
        else -> tr("Faltan $n personas", "$n more people needed")
    }

    private fun faltanPagar(n: Int) = when (n) {
        0 -> tr("Ya pagaron todos.", "Everyone has paid.")
        1 -> tr("Falta 1 por pagar.", "1 payment to go.")
        else -> tr("Faltan $n por pagar.", "$n payments to go.")
    }

    private fun tituloGrupo(g: Grupo) = tr("Pasanaku de ${g.aporte.limpio()} pUSDC", "${g.aporte.limpio()} pUSDC pasanaku")

    private fun textoTurno(i: Int) = tr("${i + 1}°", "#${i + 1}")

    // ---------- Encabezado, menú y avisos ----------

    @Composable
    private fun Encabezado(ui: UiState) {
        var preguntar by remember { mutableStateOf(false) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            LogoPasanaku(tamano = 36.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Pasanaku", style = MaterialTheme.typography.titleLarge)
                Text(tr("Devnet · pruebas sin plata real", "Devnet · test money only"), style = MaterialTheme.typography.labelSmall, color = TintaSuave)
            }
            AnimatedVisibility(ui.wallet != null, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                Row(
                    Modifier
                        .bloque(Hoja, esquina = 50.dp, borde = Borde)
                        .clickable(role = Role.Button, onClickLabel = tr("Desconectar la wallet", "Disconnect the wallet")) { preguntar = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Verde))
                    TextoMono(corta(ui.wallet.orEmpty()), color = Tinta)
                }
            }
        }
        if (preguntar) {
            AlertDialog(
                onDismissRequest = { preguntar = false },
                containerColor = Hoja,
                icon = { Icon(Iconos.SignOut, contentDescription = null, tint = Tinta) },
                title = { Text(tr("¿Desconectar Phantom?", "Disconnect Phantom?")) },
                text = { Text(tr("Puedes volver a conectarte cuando quieras. Tus grupos y tu plata siguen en Solana.", "You can reconnect anytime. Your groups and your money stay on Solana."), color = TintaSuave) },
                confirmButton = { TextButton(onClick = { preguntar = false; vm.desconectar() }) { Text(tr("Desconectar", "Disconnect"), color = Rojo) } },
                dismissButton = { TextButton(onClick = { preguntar = false }) { Text(tr("Cancelar", "Cancel"), color = Tinta) } },
            )
        }
    }

    /** Menú inferior: Inicio, Mis pasanakus, Crear y Ayuda. La pestaña elegida se marca en azul. */
    @Composable
    private fun BarraMenu(actual: Pantalla, alElegir: (Pantalla) -> Unit) {
        val items = listOf(
            Triple(Pantalla.Inicio, tr("Inicio", "Home"), Iconos.House),
            Triple(Pantalla.Grupos, tr("Mis pasanakus", "My pasanakus"), Iconos.Notebook),
            Triple(Pantalla.Crear, tr("Crear", "Create"), Iconos.Plus),
            Triple(Pantalla.Ayuda, tr("Ayuda", "Help"), Iconos.Question),
        )
        Column(Modifier.fillMaxWidth().background(Hoja)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(Renglon))
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 6.dp, vertical = 6.dp)) {
                items.forEach { (p, texto, icono) ->
                    val sel = p == actual
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Tab, onClickLabel = texto) { alElegir(p) }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Box(
                            Modifier
                                .size(width = 56.dp, height = 30.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (sel) PrimarioClaro else Color.Transparent),
                            contentAlignment = Alignment.Center,
                        ) { Icon(icono, contentDescription = null, tint = if (sel) Primario else TintaSuave, modifier = Modifier.size(20.dp)) }
                        Text(
                            texto,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium),
                            color = if (sel) Primario else TintaSuave,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }

    private data class Aviso(val icono: ImageVector, val color: Color, val titulo: String, val detalle: String)

    @Composable
    private fun BannerEvento(evento: Evento?, modifier: Modifier, alCerrar: () -> Unit) {
        var ultimo by remember { mutableStateOf<Evento?>(null) }
        if (evento != null) ultimo = evento
        AnimatedVisibility(
            visible = evento != null,
            enter = slideInVertically(spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow)) { -it } + fadeIn(),
            exit = slideOutVertically(tween(Movimiento.NORMAL)) { -it } + fadeOut(),
            modifier = modifier.widthIn(max = 560.dp),
        ) {
            val a = when (val e = ultimo) {
                is Evento.Bienvenida -> Aviso(Iconos.UserPlus, Turquesa, tr("${e.nombre} se unió", "${e.nombre} joined"), tr("Ya es parte del pasanaku.", "They are now part of the pasanaku."))
                is Evento.Aporte -> Aviso(Iconos.HandCoins, Primario, tr("${e.nombre} aportó", "${e.nombre} paid"), faltanPagar(e.faltan))
                is Evento.Pozo -> Aviso(Iconos.Trophy, Oro, tr("${e.beneficiario} cobró ${e.monto.limpio()} pUSDC", "${e.beneficiario} received ${e.monto.limpio()} pUSDC"), tr("Pagaron todos y el programa entregó el pozo.", "Everyone paid and the program released the pot."))
                is Evento.Moroso -> Aviso(Iconos.ShieldCheck, Verde, tr("La garantía de ${e.nombre} cubrió su aporte", "${e.nombre}'s guarantee covered the payment"), tr("${e.beneficiario} cobró ${e.monto.limpio()} pUSDC igual. Nadie pierde.", "${e.beneficiario} still received ${e.monto.limpio()} pUSDC. Nobody loses."))
                is Evento.Sorteo -> Aviso(Iconos.Shuffle, Turquesa, tr("Se sortearon los turnos", "The turns were drawn"), tr("${e.primero} cobra primero.", "${e.primero} collects first."))
                null -> return@AnimatedVisibility
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .shadow(8.dp, RoundedCornerShape(12.dp), ambientColor = Tinta.copy(alpha = 0.2f), spotColor = Tinta.copy(alpha = 0.2f))
                    .bloque(Hoja)
                    .clickable(onClickLabel = tr("Cerrar aviso", "Close notice")) { alCerrar() }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconoCirculo(a.icono, a.color, 42.dp)
                Column(Modifier.weight(1f)) {
                    Text(a.titulo, style = MaterialTheme.typography.titleMedium)
                    Text(a.detalle, style = MaterialTheme.typography.bodySmall, color = TintaSuave)
                }
            }
        }
    }

    @Composable
    private fun Avisos(ui: UiState, modifier: Modifier) {
        val texto = ui.error ?: ui.mensaje
        var ultimo by remember { mutableStateOf("") }
        if (texto != null) ultimo = texto
        Column(
            modifier.navigationBarsPadding().padding(16.dp).widthIn(max = 560.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AnimatedVisibility(ui.cargando, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                Toast(fondo = Hoja, borde = Renglon, alTocar = null) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = Primario, strokeWidth = 2.dp)
                    Text(tr("Esperando a Phantom y a Solana…", "Waiting for Phantom and Solana…"), style = MaterialTheme.typography.bodyMedium)
                }
            }
            AnimatedVisibility(texto != null && !ui.cargando, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                val esError = ui.error != null
                Toast(fondo = if (esError) RojoClaro else Hoja, borde = if (esError) Rojo.copy(alpha = 0.3f) else Renglon, alTocar = { vm.limpiarAvisos() }) {
                    Icon(if (esError) Iconos.WarningCircle else Iconos.CheckCircle, contentDescription = null, tint = if (esError) Rojo else Verde, modifier = Modifier.size(20.dp))
                    Text(ultimo, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Icon(Iconos.X, contentDescription = tr("Cerrar", "Close"), tint = TintaSuave, modifier = Modifier.size(16.dp))
                }
            }
        }
    }

    @Composable
    private fun Toast(fondo: Color, borde: Color, alTocar: (() -> Unit)?, contenido: @Composable () -> Unit) {
        Row(
            Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(12.dp), ambientColor = Tinta.copy(alpha = 0.2f), spotColor = Tinta.copy(alpha = 0.2f))
                .bloque(fondo, 12.dp, borde)
                .then(if (alTocar != null) Modifier.clickable(onClickLabel = tr("Cerrar", "Close"), onClick = alTocar) else Modifier)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) { contenido() }
    }

    @Composable
    private fun Titulo(texto: String, detalle: String? = null) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(texto, style = MaterialTheme.typography.headlineSmall)
            detalle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = TintaSuave) }
        }
    }

    @Composable
    private fun Seccion(texto: String) = Text(texto, style = MaterialTheme.typography.titleMedium)

    /** Punto de lista sobrio. */
    @Composable
    private fun Vineta(texto: String, color: Color = TintaSuave) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.padding(top = 8.dp).size(5.dp).clip(CircleShape).background(color))
            Text(texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        }
    }

    // ---------- Inicio ----------

    @Composable
    private fun Inicio(ui: UiState) {
        if (ui.wallet == null) {
            Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LogoPasanaku(Modifier.aparecer(0), tamano = 84.dp)
                Spacer(Modifier.height(10.dp))
                Text(tr("Ahorra con tu gente.", "Save with your people."), style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center, modifier = Modifier.aparecer(1))
                Text(tr("Nadie puede irse con la plata.", "Nobody can run off with the money."), style = MaterialTheme.typography.headlineLarge, color = Primario, textAlign = TextAlign.Center, modifier = Modifier.aparecer(2))
                Spacer(Modifier.height(4.dp))
                Text(
                    tr(
                        "El pasanaku de siempre, pero la plata la guarda un programa en Solana, no una persona.",
                        "The traditional Bolivian savings circle, but the money is held by a program on Solana, not by a person.",
                    ),
                    style = MaterialTheme.typography.bodyLarge, color = TintaSuave, textAlign = TextAlign.Center, modifier = Modifier.aparecer(3),
                )
            }
            Tarjeta(Modifier.aparecer(4)) {
                Beneficio(Iconos.Vault, Primario, tr("Una bóveda sin dueño", "A vault nobody owns"), tr("Cuotas y garantías quedan en una bóveda que solo el programa puede mover.", "Contributions and guarantees sit in a vault only the program can move."))
                Separador()
                Beneficio(Iconos.ShieldCheck, Verde, tr("Si alguien no paga, su garantía paga", "If someone doesn't pay, their guarantee does"), tr("El que cobra recibe igual.", "Whoever collects still gets paid."))
                Separador()
                Beneficio(Iconos.Shuffle, Turquesa, tr("Un sorteo que nadie puede trucar", "A draw nobody can rig"), tr("Los turnos salen de un bloque de Solana.", "Turns come from a Solana block."))
                Separador()
                Beneficio(Iconos.CurrencyDollar, Oro, tr("En dólares digitales", "In digital dollars"), tr("La inflación no se come el pozo de los últimos turnos.", "Inflation doesn't eat the pot of the last turns."))
            }
            Boton(tr("Conectar con Phantom", "Connect with Phantom"), onClick = { vm.conectar(this) }, icono = Iconos.Wallet, cargando = ui.cargando, modifier = Modifier.aparecer(5))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                BotonTexto(tr("Ver cómo funciona", "See how it works"), { vm.verTutorial() })
            }
            return
        }
        Tarjeta(Modifier.aparecer(0)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconoCirculo(Iconos.Wallet, Verde)
                Column(Modifier.weight(1f)) {
                    Text(tr("Tu wallet está conectada", "Your wallet is connected"), style = MaterialTheme.typography.titleMedium)
                    TextoMono(corta(ui.wallet))
                }
            }
            BotonHoja(tr("Pedir pUSDC de prueba (gratis)", "Get free test pUSDC"), onClick = { vm.faucet(this@MainActivity) }, icono = Iconos.Coins, habilitado = !ui.cargando)
        }
        // Lo que me toca hacer en mis grupos: aportar, sortear o retirar la garantía.
        val pendientes = ui.grupos.mapNotNull { d -> ui.resumenes[d] }.mapNotNull { g ->
            val yo = g.miembro(ui.wallet) ?: return@mapNotNull null
            when {
                g.estado == "activo" && !yo.pagado -> g to tr(
                    "Te toca aportar ${g.aporte.limpio()} pUSDC · quedan ${tiempoRestante(g.segundosRestantes)}",
                    "Your ${g.aporte.limpio()} pUSDC payment is due · ${tiempoRestante(g.segundosRestantes)} left",
                )
                g.estado == "sorteando" -> g to tr("El grupo está lleno: ya se puede sortear", "The group is full: the turns can be drawn")
                g.estado == "terminado" && !yo.garantiaRetirada -> g to tr("Ya puedes retirar tu garantía (${yo.garantia.limpio()} pUSDC)", "You can withdraw your guarantee (${yo.garantia.limpio()} pUSDC)")
                else -> null
            }
        }
        if (pendientes.isNotEmpty()) {
            Tarjeta(Modifier.aparecer(1), fondo = PrimarioClaro, borde = Primario.copy(alpha = 0.15f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Iconos.HandCoins, contentDescription = null, tint = Primario, modifier = Modifier.size(20.dp))
                    Text(tr("Para hacer hoy", "To do today"), style = MaterialTheme.typography.titleLarge)
                }
                pendientes.forEach { (g, texto) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button) { vm.abrirGrupo(g.direccion) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(tituloGrupo(g), style = MaterialTheme.typography.titleMedium)
                            Text(texto, style = MaterialTheme.typography.bodySmall, color = TintaSuave)
                        }
                        Icon(Iconos.CaretRight, contentDescription = null, tint = Primario, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        Boton(tr("Crear un pasanaku", "Create a pasanaku"), onClick = { vm.ir(Pantalla.Crear) }, icono = Iconos.Plus, modifier = Modifier.aparecer(2))
        BotonHoja(tr("Mis pasanakus (${ui.grupos.size})", "My pasanakus (${ui.grupos.size})"), onClick = { vm.ir(Pantalla.Grupos) }, icono = Iconos.Notebook, modifier = Modifier.aparecer(3))
        TarjetaInvitacion(Modifier.aparecer(4))
    }

    @Composable
    private fun Beneficio(icono: ImageVector, color: Color, titulo: String, detalle: String) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            IconoCirculo(icono, color, 40.dp)
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium)
                Text(detalle, style = MaterialTheme.typography.bodySmall, color = TintaSuave)
            }
        }
    }

    @Composable
    private fun TarjetaInvitacion(modifier: Modifier = Modifier) {
        Tarjeta(modifier) {
            var codigo by remember { mutableStateOf("") }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconoCirculo(Iconos.Link, Turquesa, 40.dp)
                Column(Modifier.weight(1f)) {
                    Text(tr("¿Te invitaron?", "Were you invited?"), style = MaterialTheme.typography.titleMedium)
                    Text(tr("Abre el enlace de WhatsApp o pégalo aquí.", "Open the WhatsApp link or paste it here."), style = MaterialTheme.typography.bodySmall, color = TintaSuave)
                }
            }
            Campo(codigo, { codigo = it }, tr("Enlace o dirección del grupo", "Group link or address"), icono = Iconos.Link)
            BotonHoja(tr("Abrir grupo", "Open group"), onClick = { vm.abrirGrupo(codigo) }, icono = Iconos.ArrowRight, habilitado = codigo.trim().length >= 32)
        }
    }

    // ---------- Mis pasanakus ----------

    @Composable
    private fun MisPasanakus(ui: UiState) {
        Titulo(tr("Mis pasanakus", "My pasanakus"), tr("Los grupos que creaste o abriste en este teléfono.", "Groups you created or opened on this phone."))
        if (ui.grupos.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IconoCirculo(Iconos.UsersThree, Primario, 72.dp)
                Text(tr("Todavía no tienes pasanakus", "You don't have any pasanakus yet"), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Text(tr("Crea uno e invita a tu gente, o abre el enlace que te mandaron.", "Create one and invite your people, or open the link you were sent."), style = MaterialTheme.typography.bodyMedium, color = TintaSuave, textAlign = TextAlign.Center)
            }
            Boton(tr("Crear un pasanaku", "Create a pasanaku"), onClick = { vm.ir(Pantalla.Crear) }, icono = Iconos.Plus)
            TarjetaInvitacion()
            return
        }
        ui.grupos.forEachIndexed { i, dir ->
            key(dir) { ResumenGrupo(dir, ui.resumenes[dir], ui.wallet, Modifier.aparecer(i)) }
        }
        TarjetaInvitacion(Modifier.aparecer(ui.grupos.size))
    }

    @Composable
    private fun ResumenGrupo(dir: String, g: Grupo?, wallet: String?, modifier: Modifier) {
        if (g == null) {
            Esqueleto(110.dp, modifier)
            return
        }
        val yo = g.miembro(wallet)
        Column(
            modifier
                .fillMaxWidth()
                .bloque(Hoja, 14.dp)
                .clickable(role = Role.Button, onClickLabel = tr("Abrir el grupo", "Open the group")) { vm.abrirGrupo(dir) }
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tituloGrupo(g), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Icon(Iconos.CaretRight, contentDescription = null, tint = TintaSuave, modifier = Modifier.size(18.dp))
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PildoraEstado(g)
                Pildora(tr("${g.miembros.size} de ${g.maxMiembros}", "${g.miembros.size} of ${g.maxMiembros}"), TintaSuave, Iconos.UsersThree)
                Pildora(frecuencia(g.duracionRonda), TintaSuave, Iconos.CalendarBlank)
            }
            Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                g.miembros.forEachIndexed { i, m -> Avatar(m.nombre, colorMiembro(i), tamano = 30.dp) }
            }
            val detalle = when (g.estado) {
                "activo" -> tr("Cobra ${g.beneficiario?.nombre ?: "—"} · quedan ${tiempoRestante(g.segundosRestantes)}", "${g.beneficiario?.nombre ?: "—"} collects · ${tiempoRestante(g.segundosRestantes)} left") +
                    if (yo != null && !yo.pagado) tr(" · te toca aportar", " · your payment is due") else ""
                "abierto" -> tr("${faltanPersonas(g.maxMiembros - g.miembros.size)} para empezar", "${faltanPersonas(g.maxMiembros - g.miembros.size)} to start")
                "sorteando" -> tr("Lleno: falta sortear los turnos", "Full: the turns still need to be drawn")
                else -> tr("Terminado: todos cobraron", "Finished: everyone collected")
            }
            Text(detalle, style = MaterialTheme.typography.bodySmall, color = TintaSuave)
        }
    }

    @Composable
    private fun PildoraEstado(g: Grupo) = when (g.estado) {
        "abierto" -> Pildora(tr("Esperando gente", "Waiting for people"), Azul, Iconos.UserPlus)
        "sorteando" -> Pildora(tr("Por sortear", "Ready to draw"), Turquesa, Iconos.Shuffle)
        "activo" -> Pildora(tr("Ronda ${g.rondaActual + 1} de ${g.maxMiembros}", "Round ${g.rondaActual + 1} of ${g.maxMiembros}"), Verde, Iconos.Timer)
        else -> Pildora(tr("Terminado", "Finished"), TintaSuave, Iconos.CheckCircle)
    }

    // ---------- Crear ----------

    @Composable
    private fun Crear(ui: UiState) {
        var aporte by remember { mutableStateOf(1.0) }
        var miembros by remember { mutableIntStateOf(5) }
        var duracion by remember { mutableStateOf(60L) }
        var sorteo by remember { mutableStateOf(true) }
        var confianza by remember { mutableStateOf(false) }
        var cuotasGarantia by remember { mutableIntStateOf(1) }
        var nombre by remember { mutableStateOf("") }
        var turno by remember { mutableIntStateOf(0) }

        Titulo(tr("Nuevo pasanaku", "New pasanaku"), tr("Elige las reglas. Quedan guardadas en Solana y nadie puede cambiarlas después.", "Choose the rules. They are stored on Solana and nobody can change them later."))
        if (ui.wallet == null) {
            Tarjeta(fondo = PrimarioClaro, borde = Primario.copy(alpha = 0.15f)) {
                Text(tr("Primero conecta Phantom", "Connect Phantom first"), style = MaterialTheme.typography.titleMedium)
                Boton(tr("Conectar con Phantom", "Connect with Phantom"), onClick = { vm.conectar(this@MainActivity) }, icono = Iconos.Wallet, cargando = ui.cargando)
            }
        }
        Tarjeta(Modifier.aparecer(0)) {
            Seccion(tr("¿Cuánto pone cada uno?", "How much does each person put in?"))
            Opciones(listOf(1.0, 5.0, 10.0, 20.0), aporte, { "${it.limpio()} pUSDC" }) { aporte = it }
            Seccion(tr("¿Cada cuánto se paga?", "How often do you pay?"))
            Opciones(FRECUENCIAS, duracion, { nombreFrecuencia(it) }) { duracion = it }
        }
        Tarjeta(Modifier.aparecer(1)) {
            Seccion(tr("¿Cuántas personas?", "How many people?"))
            Contador(miembros, 2, 10, { miembros = it; if (turno >= it) turno = 0; if (cuotasGarantia > it - 1) cuotasGarantia = it - 1 }, { tr("$it personas", "$it people") })
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                for (i in 0 until 10) {
                    AnimatedVisibility(i < miembros, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                        Box(Modifier.size(18.dp).clip(CircleShape).background(colorMiembro(i)))
                    }
                }
            }
        }
        Tarjeta(Modifier.aparecer(2)) {
            Seccion(tr("¿Cómo se reparten los turnos?", "How are the turns assigned?"))
            Segmentado(listOf(tr("Sorteo", "Draw") to Iconos.Shuffle, tr("Cada uno elige", "Each one picks") to Iconos.HandCoins), if (sorteo) 0 else 1, { sorteo = it == 0 })
            AnimatedContent(sorteo, transitionSpec = { fadeIn(tween(Movimiento.NORMAL)) togetherWith fadeOut(tween(Movimiento.RAPIDO)) }, label = "modo") { s ->
                Text(
                    if (s) tr(
                        "Como el de siempre: cuando se llena el grupo, los turnos se sortean con un bloque de Solana que nadie conocía.",
                        "The traditional way: once the group is full, the turns are drawn with a Solana block nobody knew in advance.",
                    ) else tr(
                        "Para quien necesita la plata primero. Si tú organizas, puedes quedarte con el turno 1, como es costumbre.",
                        "For whoever needs the money first. As the organizer you can take turn 1, as is customary.",
                    ),
                    style = MaterialTheme.typography.bodySmall, color = TintaSuave,
                )
            }
        }
        Tarjeta(Modifier.aparecer(3)) {
            Seccion(tr("Garantía", "Guarantee"))
            Segmentado(listOf(tr("Blindada", "Full cover") to Iconos.ShieldCheck, tr("De confianza", "Trust") to Iconos.HandHeart), if (confianza) 1 else 0, { confianza = it == 1 })
            AnimatedContent(confianza, transitionSpec = { fadeIn(tween(Movimiento.NORMAL)) togetherWith fadeOut(tween(Movimiento.RAPIDO)) }, label = "garantia") { c ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!c) {
                        Text(
                            tr(
                                "Cubre todo lo que alguien pueda dejar de pagar: nadie pierde nunca. A cambio, cada uno deja más garantía al entrar.",
                                "Covers anything someone might fail to pay: nobody ever loses. In exchange, everyone leaves a larger guarantee when joining.",
                            ),
                            style = MaterialTheme.typography.bodySmall, color = TintaSuave,
                        )
                    } else {
                        Text(
                            tr(
                                "Cada uno deja como máximo unas cuotas. Así los primeros turnos reciben su plata casi como un préstamo sin intereses, " +
                                    "pero si alguien debe más que su garantía, el que cobra recibe menos. Úsala solo con gente de confianza.",
                                "Everyone leaves at most a few contributions. Early turns get their money almost like an interest-free loan, " +
                                    "but if someone owes more than their guarantee, whoever collects gets less. Use it only with people you trust.",
                            ),
                            style = MaterialTheme.typography.bodySmall, color = TintaSuave,
                        )
                        Contador(cuotasGarantia, 1, (miembros - 1).coerceAtLeast(1), { cuotasGarantia = it }, { cuotas(it) })
                    }
                }
            }
        }
        Tarjeta(Modifier.aparecer(4)) {
            Campo(nombre, { if (it.length <= 20) nombre = it }, tr("Tu nombre", "Your name"), icono = Iconos.UserPlus)
            AnimatedVisibility(!sorteo, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Seccion(tr("Tu turno", "Your turn"))
                    Opciones((0 until miembros).toList(), turno, { textoTurno(it) }) { turno = it }
                }
            }
        }
        val completa = if (sorteo) miembros - 1 else maxOf(turno, miembros - 1 - turno)
        val tope = if (confianza) cuotasGarantia.coerceAtMost(miembros - 1) else 0
        val veces = if (tope > 0) minOf(completa, tope) else completa
        Tarjeta(Modifier.aparecer(5), fondo = PrimarioClaro, borde = Primario.copy(alpha = 0.15f)) {
            Row {
                Column(Modifier.weight(1f)) {
                    Text(tr("Pozo de cada ronda", "Pot per round"), style = MaterialTheme.typography.labelMedium, color = TintaSuave)
                    Monto(aporte * miembros, MaterialTheme.typography.headlineSmall)
                }
                Column(Modifier.weight(1f)) {
                    Text(tr("Tu garantía", "Your guarantee"), style = MaterialTheme.typography.labelMedium, color = TintaSuave)
                    Monto(aporte * veces, MaterialTheme.typography.headlineSmall)
                }
            }
            Text(tr("Dura ${duracionTotal(miembros, duracion)}", "Lasts ${duracionTotal(miembros, duracion)}") + " · ${garantiaTexto(tope)}", style = MaterialTheme.typography.bodySmall, color = TintaSuave)
        }
        Boton(
            tr("Crear y firmar con Phantom", "Create and sign with Phantom"),
            onClick = {
                vm.crear(
                    this@MainActivity,
                    NuevoGrupo(aporte, miembros, duracion.toInt(), sorteo, nombre.trim(), if (sorteo) null else turno, tope),
                )
            },
            icono = Iconos.SealCheck,
            habilitado = nombre.isNotBlank() && ui.wallet != null,
            cargando = ui.cargando,
        )
    }

    // ---------- Ayuda ----------

    @Composable
    private fun Ayuda() {
        Titulo(tr("Ayuda", "Help"), tr("Todo lo que necesitas saber, corto y claro.", "Everything you need to know, short and clear."))
        Tarjeta {
            Seccion("Idioma · Language")
            Segmentado(listOf("Español" to null, "English" to null), if (Idioma.ingles) 1 else 0, { vm.elegirIdioma(it == 1) })
        }
        BotonHoja(tr("Ver el tutorial otra vez", "Watch the tutorial again"), onClick = { vm.verTutorial() }, icono = Iconos.PlayCircle)
        Pregunta(
            Iconos.Vault, Primario, tr("¿Quién guarda la plata?", "Who holds the money?"),
            tr(
                "Nadie. Cuotas y garantías van a una bóveda que es una cuenta del programa en Solana, sin llave privada. Ni el organizador ni el equipo de Pasanaku pueden sacarla: solo se mueve con las reglas del grupo.",
                "Nobody. Contributions and guarantees go to a vault that is a program account on Solana, with no private key. Neither the organizer nor the Pasanaku team can take it out: it only moves by the group's rules.",
            ), 0,
        )
        Pregunta(
            Iconos.ShieldCheck, Verde, tr("¿Qué es la garantía?", "What is the guarantee?"),
            tr(
                "Lo que cada uno deja al entrar. Si alguien no paga en una ronda, el programa usa su garantía para completar el pozo. Al terminar, cada uno retira lo que le queda.",
                "What each person leaves when joining. If someone doesn't pay in a round, the program uses their guarantee to complete the pot. At the end, everyone withdraws what is left.",
            ), 1,
        )
        Pregunta(
            Iconos.HandHeart, Oro, tr("¿Blindada o de confianza?", "Full cover or trust?"),
            tr(
                "Blindada cubre todo lo que alguien podría dejar de pagar: nadie pierde, pero se deja más garantía. De confianza pide solo algunas cuotas: los primeros turnos reciben su plata casi como un préstamo sin intereses, pero si alguien falla más que su garantía, el que cobra recibe menos.",
                "Full cover protects against anything someone could fail to pay: nobody loses, but everyone leaves a larger guarantee. Trust asks for only a few contributions: early turns get their money almost like an interest-free loan, but if someone misses more than their guarantee, whoever collects gets less.",
            ), 2,
        )
        Pregunta(
            Iconos.Shuffle, Turquesa, tr("¿Cómo sé que el sorteo es limpio?", "How do I know the draw is fair?"),
            tr(
                "Cuando se llena el grupo, el programa fija un bloque futuro de Solana. Su código (hash), que nadie conocía antes, decide los turnos. Cualquiera puede repetir la cuenta y comprobarlo.",
                "When the group fills up, the program fixes a future Solana block. Its hash, which nobody knew beforehand, decides the turns. Anyone can redo the math and check it.",
            ), 3,
        )
        Pregunta(
            Iconos.CurrencyDollar, Oro, tr("¿Por qué en dólares digitales?", "Why digital dollars?"),
            tr(
                "En un pasanaku en bolivianos, la inflación castiga a los últimos turnos: cuando les toca, la plata compra menos. Con dólares digitales (USDC) el pozo mantiene su valor y no hace falta conseguir billetes.",
                "In a pasanaku in bolivianos, inflation punishes the last turns: by the time they collect, the money buys less. With digital dollars (USDC) the pot keeps its value and nobody needs to find cash dollars.",
            ), 4,
        )
        Pregunta(
            Iconos.Scroll, TintaSuave, tr("¿Es legal?", "Is it legal?"),
            tr(
                "Un pasanaku entre conocidos es un acuerdo privado y lícito. Pasanaku no capta plata del público ni cobra comisiones ni paga por referidos: solo se entra por invitación. Esta versión usa plata de prueba (Devnet).",
                "A pasanaku among people who know each other is a private, lawful agreement. Pasanaku doesn't take money from the public, charge fees or pay for referrals: you can only join by invitation. This version uses test money (Devnet).",
            ), 5,
        )
        Pregunta(
            Iconos.Wallet, Azul, tr("¿Cómo configuro Phantom?", "How do I set up Phantom?"),
            tr(
                "Instala Phantom, crea una wallet de pruebas y ve a Ajustes → Developer Settings → Testnet Mode → Solana Devnet. Luego conecta la app y pide pUSDC de prueba.",
                "Install Phantom, create a test wallet and go to Settings → Developer Settings → Testnet Mode → Solana Devnet. Then connect the app and request test pUSDC.",
            ), 6,
        )
        Tarjeta(Modifier.aparecer(7)) {
            Text(tr("Pasanaku nunca:", "Pasanaku never:"), style = MaterialTheme.typography.titleMedium)
            listOf(
                tr("te pide tu frase secreta ni tus contraseñas", "asks for your secret phrase or your passwords"),
                tr("cobra comisiones ni paga por traer gente", "charges fees or pays you to bring people"),
                tr("deja que alguien entre a mitad del juego", "lets someone join halfway through"),
                tr("puede mover la plata fuera de las reglas", "can move the money outside the rules"),
            ).forEach {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Iconos.X, contentDescription = null, tint = Rojo, modifier = Modifier.size(16.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

    @Composable
    private fun Pregunta(icono: ImageVector, color: Color, titulo: String, respuesta: String, indice: Int) {
        var abierta by remember { mutableStateOf(false) }
        val giro by animateFloatAsState(if (abierta) 90f else 0f, tween(Movimiento.NORMAL), label = "flecha")
        Column(
            Modifier
                .fillMaxWidth()
                .aparecer(indice)
                .bloque(Hoja, 14.dp)
                .clickable(role = Role.Button, onClickLabel = if (abierta) tr("Cerrar", "Close") else tr("Abrir", "Open")) { abierta = !abierta }
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconoCirculo(icono, color, 36.dp)
                Text(titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Icon(Iconos.CaretRight, contentDescription = null, tint = TintaSuave, modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = giro })
            }
            AnimatedVisibility(abierta, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Text(respuesta, style = MaterialTheme.typography.bodyMedium, color = TintaSuave, modifier = Modifier.padding(top = 12.dp))
            }
        }
    }

    // ---------- Grupo ----------

    @Composable
    private fun VistaGrupo(ui: UiState) {
        val g = ui.grupo
        Row(verticalAlignment = Alignment.CenterVertically) {
            BotonIcono(Iconos.ArrowLeft, tr("Volver a mis pasanakus", "Back to my pasanakus"), { vm.ir(Pantalla.Grupos) })
            Spacer(Modifier.width(14.dp))
            Text(if (g != null) tituloGrupo(g) else tr("Tu pasanaku", "Your pasanaku"), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
        }
        if (g == null) {
            Esqueleto(200.dp)
            Esqueleto(96.dp)
            Esqueleto(150.dp)
            return
        }
        val yo = g.miembro(ui.wallet)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PildoraEstado(g)
            Pildora(if (g.modo == "sorteo") tr("Por sorteo", "By draw") else tr("Turnos elegidos", "Chosen turns"), Turquesa, if (g.modo == "sorteo") Iconos.Shuffle else Iconos.HandCoins)
            Pildora(frecuencia(g.duracionRonda), TintaSuave, Iconos.CalendarBlank)
            Pildora(garantiaTexto(g.garantiaRondas), if (g.garantiaRondas == 0) Verde else Oro, Iconos.ShieldCheck)
        }
        AnimatedContent(
            g.estado,
            transitionSpec = { fadeIn(tween(Movimiento.LENTO)) togetherWith fadeOut(tween(Movimiento.RAPIDO)) },
            label = "estado",
        ) { estado ->
            when (estado) {
                "abierto" -> EnEspera(ui, g, yo)
                "sorteando" -> GrupoLleno(ui)
                "activo" -> RondaActiva(ui, g, yo)
                else -> Terminado(ui, yo)
            }
        }
        Boveda(g)
        Miembros(g, ui.wallet)
        Reglas(g)
    }

    @Composable
    private fun EnEspera(ui: UiState, g: Grupo, yo: Miembro?) {
        Tarjeta {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconoCirculo(Iconos.UserPlus, Azul)
                Column(Modifier.weight(1f)) {
                    Text(tr("Esperando gente", "Waiting for people"), style = MaterialTheme.typography.titleLarge)
                    Text(tr("${faltanPersonas(g.maxMiembros - g.miembros.size)}. Comparte el enlace.", "${faltanPersonas(g.maxMiembros - g.miembros.size)}. Share the link."), style = MaterialTheme.typography.bodyMedium, color = TintaSuave)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 0 until g.maxMiembros) {
                    val m = g.miembros.getOrNull(i)
                    AnimatedContent(m?.nombre, transitionSpec = { scaleIn(initialScale = 0.8f) + fadeIn() togetherWith fadeOut() }, label = "lugar") { nombre ->
                        if (nombre != null) Avatar(nombre, colorMiembro(i), tamano = 42.dp) else LugarVacio()
                    }
                }
            }
            Progreso(g.miembros.size.toFloat() / g.maxMiembros, color = Primario)
            if (yo == null) {
                Unirse(ui, g)
            } else {
                Boton(tr("Invitar por WhatsApp", "Invite via WhatsApp"), onClick = { compartir(reglas(g)) }, icono = Iconos.WhatsappLogo)
                BotonHoja(tr("Salir y recuperar mi garantía", "Leave and get my guarantee back"), onClick = { vm.salir(this@MainActivity) }, icono = Iconos.SignOut, habilitado = !ui.cargando)
            }
        }
    }

    @Composable
    private fun LugarVacio() {
        Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(Borde, style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))))
            }
            Icon(Iconos.Plus, contentDescription = tr("Lugar libre", "Open spot"), tint = TintaSuave, modifier = Modifier.size(14.dp))
        }
    }

    @Composable
    private fun Unirse(ui: UiState, g: Grupo) {
        var nombre by remember { mutableStateOf("") }
        var turno by remember { mutableIntStateOf(g.turnosLibres.firstOrNull() ?: 0) }
        val elegir = g.modo != "sorteo"
        Text(tr("Antes de unirte, lee las reglas de abajo: quedan fijas en Solana.", "Before joining, read the rules below: they are fixed on Solana."), style = MaterialTheme.typography.bodySmall, color = TintaSuave)
        Campo(nombre, { if (it.length <= 20) nombre = it }, tr("Tu nombre", "Your name"), icono = Iconos.UserPlus)
        if (elegir) {
            Seccion(tr("Elige tu turno", "Pick your turn"))
            Opciones(g.turnosLibres, turno, { textoTurno(it) }) { turno = it }
        }
        val garantia = g.garantiaPorTurno.getOrElse(if (elegir) turno else 0) { 0.0 }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Iconos.ShieldCheck, contentDescription = null, tint = Verde, modifier = Modifier.size(18.dp))
            Text(
                tr("Dejas ${garantia.limpio()} pUSDC de garantía. Te la devuelve el programa al terminar.", "You leave ${garantia.limpio()} pUSDC as a guarantee. The program returns it at the end."),
                style = MaterialTheme.typography.bodySmall, color = TintaSuave,
            )
        }
        if (ui.wallet == null) {
            Boton(tr("Conectar con Phantom", "Connect with Phantom"), onClick = { vm.conectar(this@MainActivity) }, icono = Iconos.Wallet, cargando = ui.cargando)
        } else {
            Boton(
                tr("Unirme y firmar con Phantom", "Join and sign with Phantom"),
                onClick = { vm.unirse(this@MainActivity, nombre.trim(), if (elegir) turno else null) },
                icono = Iconos.SealCheck,
                habilitado = nombre.isNotBlank(),
                cargando = ui.cargando,
            )
        }
    }

    @Composable
    private fun GrupoLleno(ui: UiState) {
        Tarjeta {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconoCirculo(Iconos.Shuffle, Turquesa)
                Column(Modifier.weight(1f)) {
                    Text(tr("Grupo completo", "Group complete"), style = MaterialTheme.typography.titleLarge)
                    Text(tr("Los turnos se sortean con un bloque de Solana que nadie conocía cuando se llenó el grupo.", "The turns are drawn with a Solana block nobody knew when the group filled up."), style = MaterialTheme.typography.bodyMedium, color = TintaSuave)
                }
            }
            Boton(tr("Sortear los turnos", "Draw the turns"), onClick = { vm.sortear(this@MainActivity) }, icono = Iconos.Shuffle, cargando = ui.cargando)
        }
    }

    @Composable
    private fun RondaActiva(ui: UiState, g: Grupo, yo: Miembro?) {
        Tarjeta {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                AnilloTiempo(g.segundosRestantes, g.duracionRonda)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(tr("Ronda ${g.rondaActual + 1} de ${g.maxMiembros}", "Round ${g.rondaActual + 1} of ${g.maxMiembros}"), style = MaterialTheme.typography.labelMedium, color = TintaSuave)
                    g.beneficiario?.let { b ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Avatar(b.nombre, colorMiembro(g.miembros.indexOfFirst { it.wallet == b.wallet }), tamano = 28.dp)
                            Text(tr("Cobra ${b.nombre}", "${b.nombre} collects"), style = MaterialTheme.typography.titleLarge)
                        }
                    }
                    Monto(g.pozo, MaterialTheme.typography.headlineLarge)
                    Text(tr("es el pozo de esta ronda", "is this round's pot"), style = MaterialTheme.typography.bodySmall, color = TintaSuave)
                }
            }
            Separador()
            val pagaron = g.miembros.count { it.pagado }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Pagaron $pagaron de ${g.miembros.size}", "$pagaron of ${g.miembros.size} paid"), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                if (g.faltanPagar.isNotEmpty()) Text(tr("Faltan: ${g.faltanPagar.joinToString()}", "Pending: ${g.faltanPagar.joinToString()}"), style = MaterialTheme.typography.labelMedium, color = TintaSuave)
            }
            Progreso(pagaron.toFloat() / g.miembros.size.coerceAtLeast(1))
            when {
                yo != null && !yo.pagado -> Boton(tr("Aportar ${g.aporte.limpio()} pUSDC", "Pay ${g.aporte.limpio()} pUSDC"), onClick = { vm.aportar(this@MainActivity) }, icono = Iconos.HandCoins, cargando = ui.cargando)
                yo != null -> Pildora(tr("Ya aportaste en esta ronda", "You already paid this round"), Verde, Iconos.CheckCircle)
            }
            AnimatedVisibility(g.segundosRestantes == 0L && g.faltanPagar.isNotEmpty(), enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Boton(
                        tr("Cubrir con la garantía de ${g.faltanPagar.joinToString()}", "Cover with ${g.faltanPagar.joinToString()}'s guarantee"),
                        onClick = { vm.cubrir(this@MainActivity) },
                        icono = Iconos.ShieldCheck,
                        fondo = Verde,
                        habilitado = !ui.cargando,
                    )
                    Text(
                        tr("La ronda venció: cualquiera puede pedir que la garantía de quien no pagó complete el pozo.", "The round expired: anyone can ask for the guarantee of whoever didn't pay to complete the pot."),
                        style = MaterialTheme.typography.bodySmall, color = TintaSuave,
                    )
                }
            }
        }
    }

    @Composable
    private fun Terminado(ui: UiState, yo: Miembro?) {
        Tarjeta(fondo = OroClaro, borde = Oro.copy(alpha = 0.2f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconoCirculo(Iconos.Trophy, Oro)
                Column(Modifier.weight(1f)) {
                    Text(tr("Pasanaku completo", "Pasanaku complete"), style = MaterialTheme.typography.titleLarge)
                    Text(tr("Todos cobraron. Cada uno retira lo que quedó de su garantía.", "Everyone collected. Each person withdraws what is left of their guarantee."), style = MaterialTheme.typography.bodyMedium, color = TintaSuave)
                }
            }
            when {
                yo != null && !yo.garantiaRetirada -> Boton(tr("Retirar mi garantía (${yo.garantia.limpio()} pUSDC)", "Withdraw my guarantee (${yo.garantia.limpio()} pUSDC)"), onClick = { vm.retirar(this@MainActivity) }, icono = Iconos.Vault, cargando = ui.cargando)
                yo != null -> Pildora(tr("Ya retiraste tu garantía", "You already withdrew your guarantee"), Verde, Iconos.CheckCircle)
            }
        }
    }

    @Composable
    private fun Boveda(g: Grupo) {
        Tarjeta {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconoCirculo(Iconos.Vault, Primario, 48.dp)
                Column(Modifier.weight(1f)) {
                    Text(tr("En la bóveda", "In the vault"), style = MaterialTheme.typography.labelMedium, color = TintaSuave)
                    Monto(g.saldoBoveda, MaterialTheme.typography.headlineSmall)
                }
                Pildora(tr("Nadie tiene la llave", "Nobody holds the key"), Verde, Iconos.LockKey)
            }
            if (g.faltante > 0) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Iconos.WarningCircle, contentDescription = null, tint = Rojo, modifier = Modifier.size(18.dp))
                    Text(
                        tr("Las garantías no alcanzaron a cubrir ${g.faltante.limpio()} pUSDC (garantía de confianza).", "The guarantees fell short by ${g.faltante.limpio()} pUSDC (trust guarantee)."),
                        style = MaterialTheme.typography.bodySmall, color = Rojo,
                    )
                }
            }
            if (g.sorteoSlot != null) {
                Separador()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Iconos.Cube, contentDescription = null, tint = TintaSuave, modifier = Modifier.size(16.dp))
                    TextoMono(tr("Sorteo: bloque ${g.sorteoSlot}", "Draw: block ${g.sorteoSlot}") + (g.sorteoHash?.let { " · ${it.take(12)}…" } ?: ""))
                }
            }
        }
    }

    @Composable
    private fun Miembros(g: Grupo, wallet: String?) {
        Tarjeta {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Miembros", "Members"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Text(tr("${g.miembros.size} de ${g.maxMiembros}", "${g.miembros.size} of ${g.maxMiembros}"), style = MaterialTheme.typography.labelMedium, color = TintaSuave)
            }
            val colores = g.miembros.mapIndexed { i, m -> m.wallet to colorMiembro(i) }.toMap()
            g.miembros.sortedBy { it.turno ?: 99 }.forEachIndexed { i, m ->
                if (i > 0) Separador()
                key(m.wallet) { FilaMiembro(g, m, colores[m.wallet] ?: Primario, esYo = m.wallet == wallet, modifier = Modifier.aparecer(i)) }
            }
        }
    }

    @Composable
    private fun FilaMiembro(g: Grupo, m: Miembro, color: Color, esYo: Boolean, modifier: Modifier) {
        val cobra = g.estado == "activo" && g.beneficiario?.wallet == m.wallet
        Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(m.nombre, color, tamano = 40.dp, corona = cobra)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(m.nombre, style = MaterialTheme.typography.titleMedium)
                    if (esYo) Text(tr("  · tú", "  · you"), style = MaterialTheme.typography.labelMedium, color = Primario)
                }
                Text(
                    (m.turno?.let { tr("Turno ${it + 1} · ", "Turn ${it + 1} · ") } ?: "") + tr("Garantía ${m.garantia.limpio()} pUSDC", "Guarantee ${m.garantia.limpio()} pUSDC"),
                    style = MaterialTheme.typography.bodySmall, color = TintaSuave,
                )
                // Quien ya cobró y todavía debe: se ve cuánto y cuánto cubre su garantía.
                if (g.estado == "activo" && m.cobrado && m.debe > 0) {
                    val cubre = minOf(m.debe, m.garantia)
                    Text(
                        tr("Ya cobró · debe ${m.debe.limpio()} pUSDC · su garantía cubre ${cubre.limpio()}", "Collected · owes ${m.debe.limpio()} pUSDC · guarantee covers ${cubre.limpio()}"),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (cubre >= m.debe) Verde else Rojo,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val estado = when {
                    g.estado == "activo" && m.pagado -> "pago"
                    g.estado == "activo" -> "pendiente"
                    g.estado == "terminado" && m.garantiaRetirada -> "retiro"
                    m.cobrado -> "cobro"
                    else -> ""
                }
                AnimatedContent(estado, transitionSpec = { fadeIn(tween(Movimiento.NORMAL)) togetherWith fadeOut(tween(Movimiento.RAPIDO)) }, label = "estadoMiembro") { e ->
                    when (e) {
                        "pago" -> Pildora(tr("Pagó", "Paid"), Verde, Iconos.Check)
                        "pendiente" -> Pildora(tr("Pendiente", "Pending"), Naranja, Iconos.HourglassMedium)
                        "retiro" -> Pildora(tr("Retiró", "Withdrew"), Verde, Iconos.Vault)
                        "cobro" -> Pildora(tr("Cobró", "Collected"), Oro, Iconos.Crown)
                        else -> Spacer(Modifier.size(0.dp))
                    }
                }
                if (m.vecesMoroso > 0) Pildora(tr("No pagó ${m.vecesMoroso}×", "Missed ${m.vecesMoroso}×"), Rojo, Iconos.WarningCircle)
            }
        }
    }

    @Composable
    private fun Reglas(g: Grupo) {
        Tarjeta {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Iconos.Scroll, contentDescription = null, tint = Primario, modifier = Modifier.size(20.dp))
                Text(tr("Reglas del grupo", "Group rules"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            }
            Text(tr("Están guardadas en Solana: nadie puede cambiarlas.", "They are stored on Solana: nobody can change them."), style = MaterialTheme.typography.bodySmall, color = TintaSuave)
            listOf(
                tr("Cuota de ${g.aporte.limpio()} pUSDC ${frecuencia(g.duracionRonda)}", "Contribution of ${g.aporte.limpio()} pUSDC ${frecuencia(g.duracionRonda)}"),
                tr("${g.maxMiembros} personas · pozo de ${g.pozo.limpio()} pUSDC", "${g.maxMiembros} people · pot of ${g.pozo.limpio()} pUSDC"),
                if (g.modo == "sorteo") tr("Turnos por sorteo con un bloque de Solana", "Turns drawn with a Solana block") else tr("Cada uno elige su turno al entrar", "Each person picks their turn when joining"),
                if (g.garantiaRondas == 0) tr("Garantía blindada: cubre todo", "Full-cover guarantee: covers everything")
                else tr("Garantía de confianza: hasta ${cuotas(g.garantiaRondas)} por persona", "Trust guarantee: up to ${cuotas(g.garantiaRondas)} per person"),
                tr("Si alguien no paga, su garantía paga", "If someone doesn't pay, their guarantee does"),
                tr("Nadie entra a mitad ni se va después de empezar", "Nobody joins halfway or leaves after it starts"),
                tr("Dura ${duracionTotal(g.maxMiembros, g.duracionRonda)}", "Lasts ${duracionTotal(g.maxMiembros, g.duracionRonda)}"),
            ).forEach { Vineta(it) }
            BotonHoja(tr("Compartir reglas e invitación", "Share rules and invite"), onClick = { compartir(reglas(g)) }, icono = Iconos.ShareNetwork)
        }
    }

    // ---------- Resultado del sorteo ----------

    /** Al sortearse los turnos: el orden de cobro aparece fila por fila, con el bloque de Solana que lo decidió. */
    @Composable
    private fun ResultadoSorteo(g: Grupo?, alTerminar: () -> Unit) {
        LaunchedEffect(Unit) { delay(9000); alTerminar() }
        val miembros = g?.miembros.orEmpty()
        val orden = miembros.sortedBy { it.turno ?: 99 }
        Box(
            Modifier
                .fillMaxSize()
                .background(Tinta.copy(alpha = 0.45f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = tr("Cerrar", "Close")) { alTerminar() },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .padding(24.dp)
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .aparecer(0)
                    .bloque(Hoja, 16.dp)
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconoCirculo(Iconos.Shuffle, Turquesa, 42.dp)
                    Column(Modifier.weight(1f)) {
                        Text(tr("Turnos sorteados", "Turns drawn"), style = MaterialTheme.typography.headlineSmall)
                        Text(tr("Este es el orden de cobro.", "This is the payout order."), style = MaterialTheme.typography.bodySmall, color = TintaSuave)
                    }
                }
                Separador()
                orden.forEachIndexed { i, m ->
                    Row(Modifier.fillMaxWidth().aparecer(i + 2), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("${i + 1}", fontFamily = PlexMono, fontSize = 15.sp, color = TintaSuave, modifier = Modifier.width(22.dp))
                        Avatar(m.nombre, colorMiembro(miembros.indexOf(m)), tamano = 32.dp)
                        Text(m.nombre, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (i == 0) Pildora(tr("Cobra primero", "Collects first"), Oro, Iconos.Crown)
                    }
                }
                Separador()
                g?.sorteoSlot?.let { slot -> TextoMono(tr("Bloque $slot", "Block $slot") + (g.sorteoHash?.let { " · ${it.take(16)}…" } ?: "")) }
                Text(tr("Cualquiera puede comprobar este sorteo en Solana.", "Anyone can verify this draw on Solana."), style = MaterialTheme.typography.bodySmall, color = TintaSuave)
                BotonHoja(tr("Cerrar", "Close"), alTerminar)
            }
        }
    }

    private fun corta(direccion: String) = "${direccion.take(4)}…${direccion.takeLast(4)}"
}
