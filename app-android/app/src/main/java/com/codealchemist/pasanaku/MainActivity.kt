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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.codealchemist.pasanaku.ui.AnilloTiempo
import com.codealchemist.pasanaku.ui.Avatar
import com.codealchemist.pasanaku.ui.Boton
import com.codealchemist.pasanaku.ui.BotonHoja
import com.codealchemist.pasanaku.ui.BotonIcono
import com.codealchemist.pasanaku.ui.BotonTexto
import com.codealchemist.pasanaku.ui.Campo
import com.codealchemist.pasanaku.ui.Confeti
import com.codealchemist.pasanaku.ui.Contador
import com.codealchemist.pasanaku.ui.DibujoRonda
import com.codealchemist.pasanaku.ui.Esqueleto
import com.codealchemist.pasanaku.ui.FranjaAguayo
import com.codealchemist.pasanaku.ui.IconoCirculo
import com.codealchemist.pasanaku.ui.Iconos
import com.codealchemist.pasanaku.ui.LogoPasanaku
import com.codealchemist.pasanaku.ui.MonedaQueCae
import com.codealchemist.pasanaku.ui.Monto
import com.codealchemist.pasanaku.ui.Movimiento
import com.codealchemist.pasanaku.ui.Opciones
import com.codealchemist.pasanaku.ui.Pildora
import com.codealchemist.pasanaku.ui.Progreso
import com.codealchemist.pasanaku.ui.Segmentado
import com.codealchemist.pasanaku.ui.Tarjeta
import com.codealchemist.pasanaku.ui.TarjetaCuaderno
import com.codealchemist.pasanaku.ui.TextoMono
import com.codealchemist.pasanaku.ui.Tutorial
import com.codealchemist.pasanaku.ui.aparecer
import com.codealchemist.pasanaku.ui.bloque
import com.codealchemist.pasanaku.ui.colorMiembro
import com.codealchemist.pasanaku.ui.tiempoRestante
import com.codealchemist.pasanaku.ui.theme.Azul
import com.codealchemist.pasanaku.ui.theme.Hoja
import com.codealchemist.pasanaku.ui.theme.Magenta
import com.codealchemist.pasanaku.ui.theme.Maiz
import com.codealchemist.pasanaku.ui.theme.MaizClaro
import com.codealchemist.pasanaku.ui.theme.Naranja
import com.codealchemist.pasanaku.ui.theme.Papel
import com.codealchemist.pasanaku.ui.theme.PasanakuTheme
import com.codealchemist.pasanaku.ui.theme.Rojo
import com.codealchemist.pasanaku.ui.theme.Tinta
import com.codealchemist.pasanaku.ui.theme.TintaSuave
import com.codealchemist.pasanaku.ui.theme.Turquesa
import com.codealchemist.pasanaku.ui.theme.Verde
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogs
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/** Frecuencias reales del pasanaku (en segundos), más una de demo para probar en minutos. */
private val FRECUENCIAS = listOf(60L to "Demo · 1 min", 86_400L to "Cada día", 604_800L to "Cada semana", 1_296_000L to "Cada 15 días", 2_592_000L to "Cada mes")

/** "cada semana", "cada 15 días", "cada minuto (demo)"… */
fun frecuencia(segundos: Long): String = when (segundos) {
    60L -> "cada minuto (demo)"
    86_400L -> "cada día"
    604_800L -> "cada semana"
    1_296_000L -> "cada 15 días"
    2_592_000L -> "cada mes"
    else -> when {
        segundos < 3600 -> "cada ${segundos / 60} min"
        segundos < 86_400 -> "cada ${segundos / 3600} h"
        else -> "cada ${segundos / 86_400} días"
    }
}

/** Cuánto dura todo el pasanaku: "3 semanas", "10 meses", "5 minutos (demo)". */
fun duracionTotal(rondas: Int, segundos: Long): String = when (segundos) {
    60L -> "$rondas minutos (demo)"
    86_400L -> "$rondas días"
    604_800L -> "$rondas semanas"
    1_296_000L -> "${rondas * 15} días"
    2_592_000L -> "$rondas meses"
    else -> tiempoRestante(rondas * segundos)
}

fun garantiaTexto(rondas: Int): String = if (rondas == 0) "Blindada" else "De confianza · $rondas ${if (rondas == 1) "cuota" else "cuotas"}"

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
                // Lo que pasa en el grupo se anima aquí (la voz ya lo anuncia desde el ViewModel).
                var banner by remember { mutableStateOf<Evento?>(null) }
                var confeti by remember { mutableIntStateOf(0) }
                var moneda by remember { mutableIntStateOf(0) }
                var ruleta by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    vm.eventos.collect { e ->
                        when (e) {
                            is Evento.Pozo, is Evento.Moroso -> confeti++
                            is Evento.Aporte -> moneda++
                            is Evento.Sorteo -> ruleta = true
                            is Evento.Bienvenida -> Unit
                        }
                        if (e !is Evento.Sorteo) banner = e
                    }
                }
                LaunchedEffect(banner) { if (banner != null) { delay(4500); banner = null } }
                LaunchedEffect(ui.mensaje) { if (ui.mensaje != null && ui.error == null) { delay(7000); vm.limpiarAvisos() } }

                if (ui.pantalla == Pantalla.Tutorial) {
                    Tutorial { vm.terminarTutorial() }
                } else {
                    Box(Modifier.fillMaxSize().background(Papel)) {
                        Column(Modifier.fillMaxSize()) {
                            Spacer(Modifier.statusBarsPadding())
                            FranjaAguayo()
                            Box(Modifier.weight(1f)) {
                                AnimatedContent(
                                    targetState = ui.pantalla,
                                    transitionSpec = {
                                        val adelante = targetState.ordinal > initialState.ordinal
                                        (slideInHorizontally(tween(Movimiento.LENTO, easing = FastOutSlowInEasing)) { if (adelante) it / 6 else -it / 6 } + fadeIn(tween(Movimiento.LENTO))) togetherWith
                                            (slideOutHorizontally(tween(Movimiento.NORMAL)) { if (adelante) -it / 6 else it / 6 } + fadeOut(tween(Movimiento.NORMAL)))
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
                                                Pantalla.Grupo -> VistaGrupo(ui, moneda)
                                                Pantalla.Tutorial -> Unit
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
                        Confeti(confeti)
                        BannerEvento(banner, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(16.dp)) { banner = null }
                        Avisos(ui, Modifier.align(Alignment.BottomCenter).padding(bottom = if (ui.pantalla == Pantalla.Grupo) 0.dp else 84.dp))
                        if (ruleta) RuletaSorteo(ui.grupo) { ruleta = false }
                    }
                    BackHandler(enabled = ui.pantalla != Pantalla.Inicio) {
                        vm.ir(if (ui.pantalla == Pantalla.Grupo) Pantalla.Grupos else Pantalla.Inicio)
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
        startActivity(Intent.createChooser(envio, "Compartir"))
    }

    private fun reglas(g: Grupo): String =
        "Reglas de nuestro pasanaku (en Solana, con la app Pasanaku):\n" +
            "• Cuota: ${g.aporte.limpio()} pUSDC ${frecuencia(g.duracionRonda)}.\n" +
            "• Somos ${g.maxMiembros} personas. Pozo de cada ronda: ${g.pozo.limpio()} pUSDC.\n" +
            "• Turnos: ${if (g.modo == "sorteo") "por sorteo, con un bloque de Solana que nadie conocía" else "cada uno elige el suyo al entrar"}.\n" +
            "• Garantía: ${if (g.garantiaRondas == 0) "blindada (cubre todo lo que alguien pueda dejar de pagar)" else "de confianza (hasta ${g.garantiaRondas} cuota(s) por persona)"}.\n" +
            "• Si alguien no paga, su garantía paga por él.\n" +
            "• Nadie entra a mitad del juego y nadie se va después de empezar.\n" +
            "• La plata está en una bóveda que ninguna persona puede abrir.\n" +
            "Únete aquí: ${Api.enlaceInvitacion(g.direccion)}"

    // ---------- Encabezado, menú y avisos ----------

    @Composable
    private fun Encabezado(ui: UiState) {
        var preguntar by remember { mutableStateOf(false) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            LogoPasanaku(tamano = 42.dp, girar = false)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Pasanaku", style = MaterialTheme.typography.titleLarge)
                Text("Devnet · pruebas sin plata real", style = MaterialTheme.typography.labelSmall, color = TintaSuave)
            }
            AnimatedVisibility(ui.wallet != null, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                Row(
                    Modifier
                        .padding(end = 2.dp, bottom = 2.dp)
                        .bloque(Hoja, esquina = 50.dp, sombra = 2.dp, borde = 1.dp)
                        .clickable(role = Role.Button, onClickLabel = "Desconectar la wallet") { preguntar = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(Verde).border(1.dp, Tinta, CircleShape))
                    TextoMono(corta(ui.wallet.orEmpty()), color = Tinta)
                }
            }
        }
        if (preguntar) {
            AlertDialog(
                onDismissRequest = { preguntar = false },
                containerColor = Hoja,
                icon = { Icon(Iconos.SignOut, contentDescription = null, tint = Tinta) },
                title = { Text("¿Desconectar Phantom?") },
                text = { Text("Puedes volver a conectarte cuando quieras. Tus grupos y tu plata siguen en Solana.", color = TintaSuave) },
                confirmButton = { TextButton(onClick = { preguntar = false; vm.desconectar() }) { Text("Desconectar", color = Rojo) } },
                dismissButton = { TextButton(onClick = { preguntar = false }) { Text("Cancelar", color = Tinta) } },
            )
        }
    }

    /** Menú inferior: Inicio, Mis pasanakus, Crear y Ayuda. La pestaña elegida se marca con un bloque de maíz. */
    @Composable
    private fun BarraMenu(actual: Pantalla, alElegir: (Pantalla) -> Unit) {
        val items = listOf(
            Triple(Pantalla.Inicio, "Inicio", Iconos.House),
            Triple(Pantalla.Grupos, "Mis pasanakus", Iconos.Notebook),
            Triple(Pantalla.Crear, "Crear", Iconos.Plus),
            Triple(Pantalla.Ayuda, "Ayuda", Iconos.Question),
        )
        Column(Modifier.fillMaxWidth().background(Hoja)) {
            Box(Modifier.fillMaxWidth().height(1.5.dp).background(Tinta))
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 6.dp, vertical = 6.dp)) {
                items.forEach { (p, texto, icono) ->
                    val sel = p == actual
                    val ancho by animateDpAsState(if (sel) 58.dp else 40.dp, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium), label = "pestaña")
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.Tab, onClickLabel = texto) { alElegir(p) }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Box(
                            Modifier
                                .size(width = ancho, height = 32.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (sel) Maiz else Color.Transparent)
                                .border(if (sel) 1.5.dp else 0.dp, if (sel) Tinta else Color.Transparent, RoundedCornerShape(50)),
                            contentAlignment = Alignment.Center,
                        ) { Icon(icono, contentDescription = null, tint = Tinta, modifier = Modifier.size(20.dp)) }
                        Text(
                            texto,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium),
                            color = if (sel) Tinta else TintaSuave,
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
            enter = slideInVertically(spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)) { -it } + fadeIn(),
            exit = slideOutVertically(tween(Movimiento.NORMAL)) { -it } + fadeOut(),
            modifier = modifier.widthIn(max = 560.dp),
        ) {
            val a = when (val e = ultimo) {
                is Evento.Bienvenida -> Aviso(Iconos.UserPlus, Turquesa, "${e.nombre} se unió", "Ya es parte del pasanaku.")
                is Evento.Aporte -> Aviso(Iconos.HandCoins, Maiz, "${e.nombre} aportó", faltan(e.faltan))
                is Evento.Pozo -> Aviso(Iconos.Trophy, Maiz, "¡${e.beneficiario} cobró ${e.monto.limpio()} pUSDC!", "Pagaron todos y el programa entregó el pozo.")
                is Evento.Moroso -> Aviso(Iconos.ShieldCheck, Verde, "La garantía de ${e.nombre} cubrió su aporte", "${e.beneficiario} cobró ${e.monto.limpio()} pUSDC igual. Nadie pierde.")
                is Evento.Sorteo -> Aviso(Iconos.Shuffle, Turquesa, "Se sortearon los turnos", "${e.primero} cobra primero.")
                null -> return@AnimatedVisibility
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(end = 3.dp, bottom = 3.dp)
                    .bloque(Hoja)
                    .clickable(onClickLabel = "Cerrar aviso") { alCerrar() }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconoCirculo(a.icono, a.color, 46.dp)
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
                Toast(fondo = MaizClaro, alTocar = null) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = Tinta, strokeWidth = 2.dp)
                    Text("Esperando a Phantom y a Solana…", style = MaterialTheme.typography.bodyMedium)
                }
            }
            AnimatedVisibility(texto != null && !ui.cargando, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                val esError = ui.error != null
                Toast(fondo = if (esError) Color(0xFFF8DADB) else Hoja, alTocar = { vm.limpiarAvisos() }) {
                    Icon(if (esError) Iconos.WarningCircle else Iconos.Info, contentDescription = null, tint = if (esError) Rojo else Tinta, modifier = Modifier.size(22.dp))
                    Text(ultimo, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Icon(Iconos.X, contentDescription = "Cerrar", tint = TintaSuave, modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    @Composable
    private fun Toast(fondo: Color, alTocar: (() -> Unit)?, contenido: @Composable () -> Unit) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(end = 3.dp, bottom = 3.dp)
                .bloque(fondo, esquina = 14.dp)
                .then(if (alTocar != null) Modifier.clickable(onClickLabel = "Cerrar", onClick = alTocar) else Modifier)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) { contenido() }
    }

    @Composable
    private fun Titulo(texto: String, detalle: String? = null) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(texto, style = MaterialTheme.typography.headlineSmall)
            detalle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = TintaSuave) }
        }
    }

    @Composable
    private fun Seccion(texto: String) = Text(texto, style = MaterialTheme.typography.titleMedium)

    // ---------- Inicio ----------

    @Composable
    private fun Inicio(ui: UiState) {
        if (ui.wallet == null) {
            Column(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LogoPasanaku(Modifier.aparecer(0), tamano = 140.dp)
                Spacer(Modifier.height(8.dp))
                Text("Ahorra con tu gente.", style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center, modifier = Modifier.aparecer(1))
                Text("Nadie puede irse con la plata.", style = MaterialTheme.typography.headlineLarge, color = Magenta, textAlign = TextAlign.Center, modifier = Modifier.aparecer(2))
                Text(
                    "El pasanaku de siempre, pero la plata la guarda un programa en Solana, no una persona.",
                    style = MaterialTheme.typography.bodyLarge, color = TintaSuave, textAlign = TextAlign.Center, modifier = Modifier.aparecer(3),
                )
            }
            Beneficio(Iconos.Vault, Azul, "Una bóveda sin dueño", "Cuotas y garantías quedan en una bóveda que solo el programa puede mover.", 4)
            Beneficio(Iconos.ShieldCheck, Verde, "Si alguien no paga, su garantía paga", "El que cobra recibe igual.", 5)
            Beneficio(Iconos.Shuffle, Turquesa, "Un sorteo que nadie puede trucar", "Los turnos salen de un bloque de Solana.", 6)
            Beneficio(Iconos.CurrencyDollar, Naranja, "En dólares digitales", "La inflación no se come el pozo de los últimos turnos.", 7)
            Boton("Conectar con Phantom", onClick = { vm.conectar(this) }, icono = Iconos.Wallet, cargando = ui.cargando, modifier = Modifier.aparecer(8))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                BotonTexto("Ver cómo funciona", { vm.verTutorial() })
            }
            return
        }
        Tarjeta(Modifier.aparecer(0)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconoCirculo(Iconos.Wallet, Verde)
                Column(Modifier.weight(1f)) {
                    Text("Tu wallet está conectada", style = MaterialTheme.typography.titleMedium)
                    TextoMono(corta(ui.wallet))
                }
            }
            BotonHoja("Pedir pUSDC de prueba (gratis)", onClick = { vm.faucet(this@MainActivity) }, icono = Iconos.Coins, habilitado = !ui.cargando)
        }
        // Lo que me toca hacer en mis grupos: aportar, sortear o retirar la garantía.
        val pendientes = ui.grupos.mapNotNull { d -> ui.resumenes[d] }.mapNotNull { g ->
            val yo = g.miembro(ui.wallet) ?: return@mapNotNull null
            when {
                g.estado == "activo" && !yo.pagado -> g to "Te toca aportar ${g.aporte.limpio()} pUSDC · quedan ${tiempoRestante(g.segundosRestantes)}"
                g.estado == "sorteando" -> g to "El grupo está lleno: ya se puede sortear"
                g.estado == "terminado" && !yo.garantiaRetirada -> g to "Ya puedes retirar tu garantía (${yo.garantia.limpio()} pUSDC)"
                else -> null
            }
        }
        if (pendientes.isNotEmpty()) {
            Tarjeta(Modifier.aparecer(1), fondo = MaizClaro) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Iconos.HandCoins, contentDescription = null, tint = Tinta, modifier = Modifier.size(22.dp))
                    Text("Para hacer hoy", style = MaterialTheme.typography.titleLarge)
                }
                pendientes.forEach { (g, texto) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button) { vm.abrirGrupo(g.direccion) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Pasanaku de ${g.aporte.limpio()} pUSDC", style = MaterialTheme.typography.titleMedium)
                            Text(texto, style = MaterialTheme.typography.bodySmall, color = TintaSuave)
                        }
                        Icon(Iconos.CaretRight, contentDescription = null, tint = Tinta, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
        Boton("Crear un pasanaku", onClick = { vm.ir(Pantalla.Crear) }, icono = Iconos.Plus, modifier = Modifier.aparecer(2))
        BotonHoja("Mis pasanakus (${ui.grupos.size})", onClick = { vm.ir(Pantalla.Grupos) }, icono = Iconos.Notebook, modifier = Modifier.aparecer(3))
        TarjetaInvitacion(Modifier.aparecer(4))
    }

    @Composable
    private fun Beneficio(icono: ImageVector, color: Color, titulo: String, detalle: String, indice: Int) {
        Row(Modifier.fillMaxWidth().aparecer(indice), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            IconoCirculo(icono, color)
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
                    Text("¿Te invitaron?", style = MaterialTheme.typography.titleMedium)
                    Text("Abre el enlace de WhatsApp o pégalo aquí.", style = MaterialTheme.typography.bodySmall, color = TintaSuave)
                }
            }
            Campo(codigo, { codigo = it }, "Enlace o dirección del grupo", icono = Iconos.Link)
            BotonHoja("Abrir grupo", onClick = { vm.abrirGrupo(codigo) }, icono = Iconos.ArrowRight, habilitado = codigo.trim().length >= 32)
        }
    }

    // ---------- Mis pasanakus ----------

    @Composable
    private fun MisPasanakus(ui: UiState) {
        Titulo("Mis pasanakus", "Los grupos que creaste o abriste en este teléfono.")
        if (ui.grupos.isEmpty()) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DibujoRonda(180.dp)
                Text("Todavía no tienes pasanakus", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Text("Crea uno e invita a tu gente, o abre el enlace que te mandaron.", style = MaterialTheme.typography.bodyMedium, color = TintaSuave, textAlign = TextAlign.Center)
            }
            Boton("Crear un pasanaku", onClick = { vm.ir(Pantalla.Crear) }, icono = Iconos.Plus)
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
                .padding(end = 3.dp, bottom = 3.dp)
                .bloque(Hoja)
                .clickable(role = Role.Button, onClickLabel = "Abrir el grupo") { vm.abrirGrupo(dir) }
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Pasanaku de ${g.aporte.limpio()} pUSDC", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Icon(Iconos.CaretRight, contentDescription = null, tint = Tinta, modifier = Modifier.size(20.dp))
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PildoraEstado(g)
                Pildora("${g.miembros.size} de ${g.maxMiembros}", TintaSuave, Iconos.UsersThree)
                Pildora(frecuencia(g.duracionRonda), TintaSuave, Iconos.CalendarBlank)
            }
            Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                g.miembros.forEachIndexed { i, m -> Avatar(m.nombre, colorMiembro(i), tamano = 30.dp) }
            }
            val detalle = when {
                g.estado == "activo" -> "Cobra ${g.beneficiario?.nombre ?: "—"} · quedan ${tiempoRestante(g.segundosRestantes)}" +
                    if (yo != null && !yo.pagado) " · te toca aportar" else ""
                g.estado == "abierto" -> "${faltan(g.maxMiembros - g.miembros.size)} para empezar"
                g.estado == "sorteando" -> "Lleno: falta sortear los turnos"
                else -> "Terminado: todos cobraron"
            }
            Text(detalle, style = MaterialTheme.typography.bodySmall, color = TintaSuave)
        }
    }

    @Composable
    private fun PildoraEstado(g: Grupo) = when (g.estado) {
        "abierto" -> Pildora("Esperando gente", Azul, Iconos.UserPlus)
        "sorteando" -> Pildora("Por sortear", Turquesa, Iconos.Shuffle)
        "activo" -> Pildora("Ronda ${g.rondaActual + 1} de ${g.maxMiembros}", Verde, Iconos.Timer)
        else -> Pildora("Terminado", TintaSuave, Iconos.Trophy)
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

        Titulo("Nuevo pasanaku", "Elige las reglas. Quedan guardadas en Solana y nadie puede cambiarlas después.")
        if (ui.wallet == null) {
            Tarjeta(fondo = MaizClaro) {
                Text("Primero conecta Phantom", style = MaterialTheme.typography.titleMedium)
                Boton("Conectar con Phantom", onClick = { vm.conectar(this@MainActivity) }, icono = Iconos.Wallet, cargando = ui.cargando)
            }
        }
        Tarjeta(Modifier.aparecer(0)) {
            Seccion("¿Cuánto pone cada uno?")
            Opciones(listOf(1.0, 5.0, 10.0, 20.0), aporte, { "${it.limpio()} pUSDC" }) { aporte = it }
            Seccion("¿Cada cuánto se paga?")
            Opciones(FRECUENCIAS.map { it.first }, duracion, { s -> FRECUENCIAS.first { it.first == s }.second }) { duracion = it }
        }
        Tarjeta(Modifier.aparecer(1)) {
            Seccion("¿Cuántas personas?")
            Contador(miembros, 2, 10, { miembros = it; if (turno >= it) turno = 0; if (cuotasGarantia > it - 1) cuotasGarantia = it - 1 }, { "$it personas" })
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                for (i in 0 until 10) {
                    AnimatedVisibility(i < miembros, enter = scaleIn(spring(dampingRatio = 0.5f)) + fadeIn(), exit = scaleOut() + fadeOut()) {
                        Box(Modifier.size(22.dp).clip(CircleShape).background(colorMiembro(i)).border(1.5.dp, Tinta, CircleShape))
                    }
                }
            }
        }
        Tarjeta(Modifier.aparecer(2)) {
            Seccion("¿Cómo se reparten los turnos?")
            Segmentado(listOf("Sorteo" to Iconos.Shuffle, "Cada uno elige" to Iconos.HandCoins), if (sorteo) 0 else 1, { sorteo = it == 0 })
            AnimatedContent(sorteo, transitionSpec = { fadeIn(tween(Movimiento.NORMAL)) togetherWith fadeOut(tween(Movimiento.RAPIDO)) }, label = "modo") { s ->
                Text(
                    if (s) "Como el de siempre: cuando se llena el grupo, los turnos se sortean con un bloque de Solana que nadie conocía."
                    else "Para quien necesita la plata primero. Si tú organizas, puedes quedarte con el turno 1, como es costumbre.",
                    style = MaterialTheme.typography.bodySmall, color = TintaSuave,
                )
            }
        }
        Tarjeta(Modifier.aparecer(3)) {
            Seccion("Garantía")
            Segmentado(listOf("Blindada" to Iconos.ShieldCheck, "De confianza" to Iconos.HandHeart), if (confianza) 1 else 0, { confianza = it == 1 })
            AnimatedContent(confianza, transitionSpec = { fadeIn(tween(Movimiento.NORMAL)) togetherWith fadeOut(tween(Movimiento.RAPIDO)) }, label = "garantia") { c ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!c) {
                        Text(
                            "Cubre todo lo que alguien pueda dejar de pagar: nadie pierde nunca. A cambio, cada uno deja más garantía al entrar.",
                            style = MaterialTheme.typography.bodySmall, color = TintaSuave,
                        )
                    } else {
                        Text(
                            "Cada uno deja como máximo unas cuotas. Así los primeros turnos reciben su plata casi como un préstamo sin intereses, " +
                                "pero si alguien debe más que su garantía, el que cobra recibe menos. Úsala solo con gente de confianza.",
                            style = MaterialTheme.typography.bodySmall, color = TintaSuave,
                        )
                        Contador(cuotasGarantia, 1, (miembros - 1).coerceAtLeast(1), { cuotasGarantia = it }, { "$it ${if (it == 1) "cuota" else "cuotas"}" })
                    }
                }
            }
        }
        Tarjeta(Modifier.aparecer(4)) {
            Campo(nombre, { if (it.length <= 20) nombre = it }, "Tu nombre", icono = Iconos.UserPlus)
            AnimatedVisibility(!sorteo, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Seccion("Tu turno")
                    Opciones((0 until miembros).toList(), turno, { "${it + 1}°" }) { turno = it }
                }
            }
        }
        val completa = if (sorteo) miembros - 1 else maxOf(turno, miembros - 1 - turno)
        val tope = if (confianza) cuotasGarantia.coerceAtMost(miembros - 1) else 0
        val veces = if (tope > 0) minOf(completa, tope) else completa
        Tarjeta(Modifier.aparecer(5), fondo = MaizClaro) {
            Row {
                Column(Modifier.weight(1f)) {
                    Text("Pozo de cada ronda", style = MaterialTheme.typography.labelMedium, color = TintaSuave)
                    Monto(aporte * miembros, MaterialTheme.typography.headlineSmall)
                }
                Column(Modifier.weight(1f)) {
                    Text("Tu garantía", style = MaterialTheme.typography.labelMedium, color = TintaSuave)
                    Monto(aporte * veces, MaterialTheme.typography.headlineSmall)
                }
            }
            Text("Dura ${duracionTotal(miembros, duracion)} · ${garantiaTexto(tope)}", style = MaterialTheme.typography.bodySmall, color = TintaSuave)
        }
        Boton(
            "Crear y firmar con Phantom",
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
        Titulo("Ayuda", "Todo lo que necesitas saber, corto y claro.")
        Boton("Ver el tutorial otra vez", onClick = { vm.verTutorial() }, icono = Iconos.PlayCircle, fondo = Hoja)
        Pregunta(Iconos.Vault, Azul, "¿Quién guarda la plata?", "Nadie. Cuotas y garantías van a una bóveda que es una cuenta del programa en Solana, sin llave privada. Ni el organizador ni el equipo de Pasanaku pueden sacarla: solo se mueve con las reglas del grupo.", 0)
        Pregunta(Iconos.ShieldCheck, Verde, "¿Qué es la garantía?", "Lo que cada uno deja al entrar. Si alguien no paga en una ronda, el programa usa su garantía para completar el pozo. Al terminar, cada uno retira lo que le queda.", 1)
        Pregunta(Iconos.HandHeart, Magenta, "¿Blindada o de confianza?", "Blindada cubre todo lo que alguien podría dejar de pagar: nadie pierde, pero se deja más garantía. De confianza pide solo algunas cuotas: los primeros turnos reciben su plata casi como un préstamo sin intereses, pero si alguien falla más que su garantía, el que cobra recibe menos.", 2)
        Pregunta(Iconos.Shuffle, Turquesa, "¿Cómo sé que el sorteo es limpio?", "Cuando se llena el grupo, el programa fija un bloque futuro de Solana. Su código (hash), que nadie conocía antes, decide los turnos. Cualquiera puede repetir la cuenta y comprobarlo.", 3)
        Pregunta(Iconos.CurrencyDollar, Naranja, "¿Por qué en dólares digitales?", "En un pasanaku en bolivianos, la inflación castiga a los últimos turnos: cuando les toca, la plata compra menos. Con dólares digitales (USDC) el pozo mantiene su valor y no hace falta conseguir billetes.", 4)
        Pregunta(Iconos.Scroll, TintaSuave, "¿Es legal?", "Un pasanaku entre conocidos es un acuerdo privado y lícito. Pasanaku no capta plata del público ni cobra comisiones ni paga por referidos: solo se entra por invitación. Esta versión usa plata de prueba (Devnet).", 5)
        Pregunta(Iconos.Wallet, Azul, "¿Cómo configuro Phantom?", "Instala Phantom, crea una wallet de pruebas y ve a Ajustes → Developer Settings → Testnet Mode → Solana Devnet. Luego conecta la app y pide pUSDC de prueba.", 6)
        TarjetaCuaderno(Modifier.aparecer(7)) {
            Text("Pasanaku nunca:", style = MaterialTheme.typography.titleMedium)
            listOf(
                "te pide tu frase secreta ni tus contraseñas",
                "cobra comisiones ni paga por traer gente",
                "deja que alguien entre a mitad del juego",
                "puede mover la plata fuera de las reglas",
            ).forEach { Text("✗  $it", style = MaterialTheme.typography.bodyMedium) }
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
                .padding(end = 3.dp, bottom = 3.dp)
                .bloque(Hoja)
                .clickable(role = Role.Button, onClickLabel = if (abierta) "Cerrar" else "Abrir") { abierta = !abierta }
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconoCirculo(icono, color, 38.dp)
                Text(titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Icon(Iconos.CaretRight, contentDescription = null, tint = Tinta, modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = giro })
            }
            AnimatedVisibility(abierta, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Text(respuesta, style = MaterialTheme.typography.bodyMedium, color = TintaSuave, modifier = Modifier.padding(top = 12.dp))
            }
        }
    }

    // ---------- Grupo ----------

    @Composable
    private fun VistaGrupo(ui: UiState, monedas: Int) {
        val g = ui.grupo
        Row(verticalAlignment = Alignment.CenterVertically) {
            BotonIcono(Iconos.ArrowLeft, "Volver a mis pasanakus", { vm.ir(Pantalla.Grupos) })
            Spacer(Modifier.width(14.dp))
            Text(if (g != null) "Pasanaku de ${g.aporte.limpio()} pUSDC" else "Tu pasanaku", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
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
            Pildora(if (g.modo == "sorteo") "Por sorteo" else "Turnos elegidos", Turquesa, if (g.modo == "sorteo") Iconos.Shuffle else Iconos.HandCoins)
            Pildora(frecuencia(g.duracionRonda), TintaSuave, Iconos.CalendarBlank)
            Pildora(garantiaTexto(g.garantiaRondas), if (g.garantiaRondas == 0) Verde else Magenta, Iconos.ShieldCheck)
        }
        AnimatedContent(
            g.estado,
            transitionSpec = { (fadeIn(tween(Movimiento.LENTO)) + scaleIn(initialScale = 0.95f)) togetherWith fadeOut(tween(Movimiento.RAPIDO)) },
            label = "estado",
        ) { estado ->
            when (estado) {
                "abierto" -> EnEspera(ui, g, yo)
                "sorteando" -> GrupoLleno(ui)
                "activo" -> RondaActiva(ui, g, yo)
                else -> Terminado(ui, yo)
            }
        }
        Boveda(g, monedas)
        Miembros(g, ui.wallet)
        Reglas(g)
    }

    @Composable
    private fun EnEspera(ui: UiState, g: Grupo, yo: Miembro?) {
        Tarjeta {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconoCirculo(Iconos.UserPlus, Azul)
                Column(Modifier.weight(1f)) {
                    Text("Esperando gente", style = MaterialTheme.typography.titleLarge)
                    Text("${faltan(g.maxMiembros - g.miembros.size)}. Comparte el enlace.", style = MaterialTheme.typography.bodyMedium, color = TintaSuave)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 0 until g.maxMiembros) {
                    val m = g.miembros.getOrNull(i)
                    AnimatedContent(m?.nombre, transitionSpec = { scaleIn(spring(dampingRatio = 0.45f)) + fadeIn() togetherWith fadeOut() }, label = "lugar") { nombre ->
                        if (nombre != null) Avatar(nombre, colorMiembro(i), tamano = 44.dp) else LugarVacio()
                    }
                }
            }
            Progreso(g.miembros.size.toFloat() / g.maxMiembros, color = Azul)
            if (yo == null) {
                Unirse(ui, g)
            } else {
                Boton("Invitar por WhatsApp", onClick = { compartir(reglas(g)) }, icono = Iconos.WhatsappLogo)
                BotonHoja("Salir y recuperar mi garantía", onClick = { vm.salir(this@MainActivity) }, icono = Iconos.SignOut, habilitado = !ui.cargando)
            }
        }
    }

    @Composable
    private fun LugarVacio() {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(Tinta.copy(alpha = 0.55f), style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f))))
            }
            Icon(Iconos.Plus, contentDescription = "Lugar libre", tint = TintaSuave, modifier = Modifier.size(16.dp))
        }
    }

    @Composable
    private fun Unirse(ui: UiState, g: Grupo) {
        var nombre by remember { mutableStateOf("") }
        var turno by remember { mutableIntStateOf(g.turnosLibres.firstOrNull() ?: 0) }
        val elegir = g.modo != "sorteo"
        Text("Antes de unirte, lee las reglas de abajo: quedan fijas en Solana.", style = MaterialTheme.typography.bodySmall, color = TintaSuave)
        Campo(nombre, { if (it.length <= 20) nombre = it }, "Tu nombre", icono = Iconos.UserPlus)
        if (elegir) {
            Seccion("Elige tu turno")
            Opciones(g.turnosLibres, turno, { "${it + 1}°" }) { turno = it }
        }
        val garantia = g.garantiaPorTurno.getOrElse(if (elegir) turno else 0) { 0.0 }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Iconos.ShieldCheck, contentDescription = null, tint = Verde, modifier = Modifier.size(18.dp))
            Text("Dejas ${garantia.limpio()} pUSDC de garantía. Te la devuelve el programa al terminar.", style = MaterialTheme.typography.bodySmall, color = TintaSuave)
        }
        if (ui.wallet == null) {
            Boton("Conectar con Phantom", onClick = { vm.conectar(this@MainActivity) }, icono = Iconos.Wallet, cargando = ui.cargando)
        } else {
            Boton(
                "Unirme y firmar con Phantom",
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
                    Text("¡Grupo lleno!", style = MaterialTheme.typography.titleLarge)
                    Text("Los turnos se sortean con un bloque de Solana que nadie conocía cuando se llenó el grupo.", style = MaterialTheme.typography.bodyMedium, color = TintaSuave)
                }
            }
            Boton("Sortear los turnos", onClick = { vm.sortear(this@MainActivity) }, icono = Iconos.Shuffle, cargando = ui.cargando)
        }
    }

    @Composable
    private fun RondaActiva(ui: UiState, g: Grupo, yo: Miembro?) {
        Tarjeta {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                AnilloTiempo(g.segundosRestantes, g.duracionRonda)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Ronda ${g.rondaActual + 1} de ${g.maxMiembros}", style = MaterialTheme.typography.labelMedium, color = TintaSuave)
                    g.beneficiario?.let { b ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Avatar(b.nombre, colorMiembro(g.miembros.indexOfFirst { it.wallet == b.wallet }), tamano = 30.dp)
                            Text("Cobra ${b.nombre}", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                    Monto(g.pozo, MaterialTheme.typography.headlineLarge)
                    Text("es el pozo de esta ronda", style = MaterialTheme.typography.bodySmall, color = TintaSuave)
                }
            }
            val pagaron = g.miembros.count { it.pagado }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Pagaron $pagaron de ${g.miembros.size}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                if (g.faltanPagar.isNotEmpty()) Text("Faltan: ${g.faltanPagar.joinToString()}", style = MaterialTheme.typography.labelMedium, color = TintaSuave)
            }
            Progreso(pagaron.toFloat() / g.miembros.size.coerceAtLeast(1))
            when {
                yo != null && !yo.pagado -> Boton("Aportar ${g.aporte.limpio()} pUSDC", onClick = { vm.aportar(this@MainActivity) }, icono = Iconos.HandCoins, cargando = ui.cargando)
                yo != null -> Pildora("Ya aportaste en esta ronda", Verde, Iconos.CheckCircle)
            }
            AnimatedVisibility(g.segundosRestantes == 0L && g.faltanPagar.isNotEmpty(), enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Boton(
                        "Cubrir con la garantía de ${g.faltanPagar.joinToString()}",
                        onClick = { vm.cubrir(this@MainActivity) },
                        icono = Iconos.ShieldCheck,
                        fondo = Verde,
                        habilitado = !ui.cargando,
                    )
                    Text("La ronda venció: cualquiera puede pedir que la garantía de quien no pagó complete el pozo.", style = MaterialTheme.typography.bodySmall, color = TintaSuave)
                }
            }
        }
    }

    @Composable
    private fun Terminado(ui: UiState, yo: Miembro?) {
        Tarjeta(fondo = MaizClaro) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconoCirculo(Iconos.Trophy, Maiz)
                Column(Modifier.weight(1f)) {
                    Text("¡Pasanaku completo!", style = MaterialTheme.typography.titleLarge)
                    Text("Todos cobraron. Cada uno retira lo que quedó de su garantía.", style = MaterialTheme.typography.bodyMedium, color = TintaSuave)
                }
            }
            when {
                yo != null && !yo.garantiaRetirada -> Boton("Retirar mi garantía (${yo.garantia.limpio()} pUSDC)", onClick = { vm.retirar(this@MainActivity) }, icono = Iconos.Vault, cargando = ui.cargando)
                yo != null -> Pildora("Ya retiraste tu garantía", Verde, Iconos.CheckCircle)
            }
        }
    }

    @Composable
    private fun Boveda(g: Grupo, monedas: Int) {
        Tarjeta {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(contentAlignment = Alignment.TopCenter) {
                    IconoCirculo(Iconos.Vault, Azul, 54.dp)
                    MonedaQueCae(monedas)
                }
                Column(Modifier.weight(1f)) {
                    Text("En la bóveda", style = MaterialTheme.typography.labelMedium, color = TintaSuave)
                    Monto(g.saldoBoveda, MaterialTheme.typography.headlineSmall)
                }
                Pildora("Nadie tiene la llave", Verde, Iconos.LockKey)
            }
            if (g.faltante > 0) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Iconos.WarningCircle, contentDescription = null, tint = Rojo, modifier = Modifier.size(18.dp))
                    Text("Las garantías no alcanzaron a cubrir ${g.faltante.limpio()} pUSDC (garantía de confianza).", style = MaterialTheme.typography.bodySmall, color = Rojo)
                }
            }
            if (g.sorteoSlot != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Iconos.Cube, contentDescription = null, tint = TintaSuave, modifier = Modifier.size(16.dp))
                    TextoMono("Sorteo: bloque ${g.sorteoSlot}" + (g.sorteoHash?.let { " · ${it.take(12)}…" } ?: ""))
                }
            }
        }
    }

    @Composable
    private fun Miembros(g: Grupo, wallet: String?) {
        TarjetaCuaderno {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Miembros", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Text("${g.miembros.size} de ${g.maxMiembros}", style = MaterialTheme.typography.labelMedium, color = TintaSuave)
            }
            val colores = g.miembros.mapIndexed { i, m -> m.wallet to colorMiembro(i) }.toMap()
            g.miembros.sortedBy { it.turno ?: 99 }.forEachIndexed { i, m ->
                key(m.wallet) { FilaMiembro(g, m, colores[m.wallet] ?: Maiz, esYo = m.wallet == wallet, modifier = Modifier.aparecer(i)) }
            }
        }
    }

    @Composable
    private fun FilaMiembro(g: Grupo, m: Miembro, color: Color, esYo: Boolean, modifier: Modifier) {
        val cobra = g.estado == "activo" && g.beneficiario?.wallet == m.wallet
        Row(modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(m.nombre, color, tamano = 42.dp, corona = cobra)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(m.nombre, style = MaterialTheme.typography.titleMedium)
                    if (esYo) Text("  · tú", style = MaterialTheme.typography.labelMedium, color = Magenta)
                }
                Text(
                    (m.turno?.let { "Turno ${it + 1} · " } ?: "") + "Garantía ${m.garantia.limpio()} pUSDC",
                    style = MaterialTheme.typography.bodySmall, color = TintaSuave,
                )
                // Quien ya cobró y todavía debe: se ve cuánto y cuánto cubre su garantía.
                if (g.estado == "activo" && m.cobrado && m.debe > 0) {
                    val cubre = minOf(m.debe, m.garantia)
                    Text(
                        "Ya cobró · debe ${m.debe.limpio()} pUSDC · su garantía cubre ${cubre.limpio()}",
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
                AnimatedContent(estado, transitionSpec = { scaleIn(spring(dampingRatio = 0.5f)) + fadeIn() togetherWith fadeOut() }, label = "estadoMiembro") { e ->
                    when (e) {
                        "pago" -> Pildora("Pagó", Verde, Iconos.Check)
                        "pendiente" -> Pildora("Pendiente", Naranja, Iconos.HourglassMedium)
                        "retiro" -> Pildora("Retiró", Verde, Iconos.Vault)
                        "cobro" -> Pildora("Cobró", Maiz, Iconos.Crown)
                        else -> Spacer(Modifier.size(0.dp))
                    }
                }
                if (m.vecesMoroso > 0) Pildora("No pagó ${m.vecesMoroso}×", Rojo, Iconos.WarningCircle)
            }
        }
    }

    @Composable
    private fun Reglas(g: Grupo) {
        TarjetaCuaderno {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Iconos.Scroll, contentDescription = null, tint = Tinta, modifier = Modifier.size(22.dp))
                Text("Reglas del grupo", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            }
            Text("Están guardadas en Solana: nadie puede cambiarlas.", style = MaterialTheme.typography.bodySmall, color = TintaSuave)
            listOf(
                "Cuota de ${g.aporte.limpio()} pUSDC ${frecuencia(g.duracionRonda)}",
                "${g.maxMiembros} personas · pozo de ${g.pozo.limpio()} pUSDC",
                if (g.modo == "sorteo") "Turnos por sorteo con un bloque de Solana" else "Cada uno elige su turno al entrar",
                if (g.garantiaRondas == 0) "Garantía blindada: cubre todo" else "Garantía de confianza: hasta ${g.garantiaRondas} ${if (g.garantiaRondas == 1) "cuota" else "cuotas"} por persona",
                "Si alguien no paga, su garantía paga",
                "Nadie entra a mitad ni se va después de empezar",
                "Dura ${duracionTotal(g.maxMiembros, g.duracionRonda)}",
            ).forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium) }
            BotonHoja("Compartir reglas e invitación", onClick = { compartir(reglas(g)) }, icono = Iconos.ShareNetwork)
        }
    }

    // ---------- Sorteo animado ----------

    /** Las personas giran en ronda, frenan y queda arriba la que cobra primero, con el bloque que lo decidió. */
    @Composable
    private fun RuletaSorteo(g: Grupo?, alTerminar: () -> Unit) {
        val giro = remember { Animatable(0f) }
        var listo by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            giro.animateTo(360f * 4, tween(2800, easing = FastOutSlowInEasing))
            listo = true
            delay(4200)
            alTerminar()
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(Papel.copy(alpha = 0.97f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Cerrar") { alTerminar() },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(22.dp), modifier = Modifier.padding(24.dp)) {
                AnimatedContent(listo, label = "tituloSorteo") { l ->
                    Text(if (l) "¡Turnos sorteados!" else "Sorteando con Solana…", style = MaterialTheme.typography.headlineLarge)
                }
                val miembros = g?.miembros.orEmpty()
                val n = miembros.size.coerceAtLeast(1)
                val primero = miembros.firstOrNull { it.turno == 0 }
                Box(Modifier.size(290.dp), contentAlignment = Alignment.Center) {
                    LogoPasanaku(tamano = 92.dp, girar = !listo)
                    miembros.forEachIndexed { i, m ->
                        val turno = m.turno ?: i
                        val a = Math.toRadians(turno * 360.0 / n + giro.value - 90.0)
                        val ganador = listo && turno == 0
                        val escala = if (ganador) 1.3f else 1f
                        Box(Modifier.offset(x = (110 * cos(a)).dp, y = (110 * sin(a)).dp).graphicsLayer { scaleX = escala; scaleY = escala }) {
                            Avatar(m.nombre, colorMiembro(i), tamano = 46.dp, corona = ganador)
                        }
                    }
                }
                AnimatedVisibility(listo, enter = fadeIn() + expandVertically()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Cobra primero: ${primero?.nombre ?: "—"}", style = MaterialTheme.typography.headlineSmall, color = Magenta)
                        g?.sorteoSlot?.let { slot -> TextoMono("Bloque $slot" + (g.sorteoHash?.let { " · ${it.take(16)}…" } ?: "")) }
                        Text("Cualquiera puede comprobar este sorteo en Solana.", style = MaterialTheme.typography.bodySmall, color = TintaSuave, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }

    private fun faltan(n: Int) = when (n) {
        0 -> "Ya pagaron todos"
        1 -> "Falta 1"
        else -> "Faltan $n"
    }

    private fun corta(direccion: String) = "${direccion.take(4)}…${direccion.takeLast(4)}"
}
