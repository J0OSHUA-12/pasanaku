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
import com.codealchemist.pasanaku.ui.BotonBorde
import com.codealchemist.pasanaku.ui.BotonIcono
import com.codealchemist.pasanaku.ui.BotonOro
import com.codealchemist.pasanaku.ui.Campo
import com.codealchemist.pasanaku.ui.Confeti
import com.codealchemist.pasanaku.ui.Esqueleto
import com.codealchemist.pasanaku.ui.Fondo
import com.codealchemist.pasanaku.ui.FranjaAguayo
import com.codealchemist.pasanaku.ui.IconoBrillante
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
import com.codealchemist.pasanaku.ui.TextoMono
import com.codealchemist.pasanaku.ui.aparecer
import com.codealchemist.pasanaku.ui.colorMiembro
import com.codealchemist.pasanaku.ui.theme.Borde
import com.codealchemist.pasanaku.ui.theme.Naranja
import com.codealchemist.pasanaku.ui.theme.Noche
import com.codealchemist.pasanaku.ui.theme.Oro
import com.codealchemist.pasanaku.ui.theme.OroClaro
import com.codealchemist.pasanaku.ui.theme.PasanakuTheme
import com.codealchemist.pasanaku.ui.theme.Rojo
import com.codealchemist.pasanaku.ui.theme.Superficie
import com.codealchemist.pasanaku.ui.theme.SuperficieAlta
import com.codealchemist.pasanaku.ui.theme.Texto
import com.codealchemist.pasanaku.ui.theme.TextoSuave
import com.codealchemist.pasanaku.ui.theme.Turquesa
import com.codealchemist.pasanaku.ui.theme.Verde
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogs
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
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

                Fondo {
                    AnimatedContent(
                        targetState = ui.pantalla,
                        transitionSpec = {
                            val adelante = targetState.ordinal > initialState.ordinal
                            (slideInHorizontally(tween(Movimiento.LENTO, easing = FastOutSlowInEasing)) { if (adelante) it / 5 else -it / 5 } + fadeIn(tween(Movimiento.LENTO))) togetherWith
                                (slideOutHorizontally(tween(Movimiento.NORMAL)) { if (adelante) -it / 5 else it / 5 } + fadeOut(tween(Movimiento.NORMAL)))
                        },
                        label = "pantalla",
                    ) { pantalla ->
                        Column(
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .imePadding()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Column(Modifier.widthIn(max = 560.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                Encabezado(ui)
                                when (pantalla) {
                                    Pantalla.Inicio -> Inicio(ui)
                                    Pantalla.Crear -> Crear(ui)
                                    Pantalla.Grupo -> VistaGrupo(ui, moneda)
                                }
                                Spacer(Modifier.height(140.dp))
                            }
                        }
                    }
                    Confeti(confeti)
                    BannerEvento(banner, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(16.dp)) { banner = null }
                    Avisos(ui, Modifier.align(Alignment.BottomCenter))
                    if (ruleta) RuletaSorteo(ui.grupo) { ruleta = false }
                }
                BackHandler(enabled = ui.pantalla != Pantalla.Inicio) { vm.ir(Pantalla.Inicio) }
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

    private fun compartir(g: Grupo) {
        val texto = "Te invito a mi pasanaku de ${g.aporte.limpio()} pUSDC por ronda. " +
            "Nadie puede irse con la plata: la guarda un programa en Solana. Únete aquí: ${Api.enlaceInvitacion(g.direccion)}"
        val envio = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto)
        startActivity(Intent.createChooser(envio, "Invitar al pasanaku"))
    }

    // ---------- Encabezado y avisos ----------

    @Composable
    private fun Encabezado(ui: UiState) {
        var preguntar by remember { mutableStateOf(false) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            LogoPasanaku(tamano = 40.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Pasanaku", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Devnet · pruebas sin plata real", style = MaterialTheme.typography.labelSmall, color = TextoSuave)
            }
            AnimatedVisibility(ui.wallet != null, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(SuperficieAlta)
                        .border(1.dp, Borde, RoundedCornerShape(50))
                        .clickable(role = Role.Button, onClickLabel = "Desconectar la wallet") { preguntar = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Verde))
                    TextoMono(corta(ui.wallet.orEmpty()), color = Texto)
                }
            }
        }
        if (preguntar) {
            AlertDialog(
                onDismissRequest = { preguntar = false },
                containerColor = Superficie,
                icon = { Icon(Iconos.SignOut, contentDescription = null, tint = Oro) },
                title = { Text("¿Desconectar Phantom?") },
                text = { Text("Puedes volver a conectarte cuando quieras. Tus grupos y tu plata siguen en Solana.", color = TextoSuave) },
                confirmButton = { TextButton(onClick = { preguntar = false; vm.desconectar() }) { Text("Desconectar", color = Oro) } },
                dismissButton = { TextButton(onClick = { preguntar = false }) { Text("Cancelar", color = TextoSuave) } },
            )
        }
    }

    private data class Aviso(val icono: ImageVector, val color: Color, val titulo: String, val detalle: String)

    @Composable
    private fun BannerEvento(evento: Evento?, modifier: Modifier, alCerrar: () -> Unit) {
        var ultimo by remember { mutableStateOf<Evento?>(null) }
        if (evento != null) ultimo = evento
        AnimatedVisibility(
            visible = evento != null,
            enter = slideInVertically(spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) { -it } + fadeIn(),
            exit = slideOutVertically(tween(Movimiento.NORMAL)) { -it } + fadeOut(),
            modifier = modifier.widthIn(max = 560.dp),
        ) {
            val a = when (val e = ultimo) {
                is Evento.Bienvenida -> Aviso(Iconos.UserPlus, Turquesa, "${e.nombre} se unió", "Ya es parte del pasanaku.")
                is Evento.Aporte -> Aviso(Iconos.HandCoins, Oro, "${e.nombre} aportó", faltan(e.faltan))
                is Evento.Pozo -> Aviso(Iconos.Trophy, Oro, "¡${e.beneficiario} cobró ${e.monto.limpio()} pUSDC!", "Pagaron todos y el programa entregó el pozo.")
                is Evento.Moroso -> Aviso(Iconos.ShieldCheck, Verde, "La garantía de ${e.nombre} cubrió su aporte", "${e.beneficiario} cobró ${e.monto.limpio()} pUSDC igual. Nadie pierde.")
                is Evento.Sorteo -> Aviso(Iconos.Shuffle, Turquesa, "Se sortearon los turnos", "${e.primero} cobra primero.")
                null -> return@AnimatedVisibility
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(SuperficieAlta)
                    .border(1.5.dp, a.color.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                    .clickable(onClickLabel = "Cerrar aviso") { alCerrar() }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconoBrillante(a.icono, a.color, 46.dp, latir = true)
                Column(Modifier.weight(1f)) {
                    Text(a.titulo, style = MaterialTheme.typography.titleMedium)
                    Text(a.detalle, style = MaterialTheme.typography.bodySmall, color = TextoSuave)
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
                Toast(color = Oro, alTocar = null) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = Oro, strokeWidth = 2.dp)
                    Text("Esperando a Phantom y a Solana…", style = MaterialTheme.typography.bodyMedium)
                }
            }
            AnimatedVisibility(texto != null && !ui.cargando, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                val esError = ui.error != null
                val color = if (esError) Rojo else Oro
                Toast(color = color, alTocar = { vm.limpiarAvisos() }) {
                    Icon(if (esError) Iconos.WarningCircle else Iconos.Info, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
                    Text(ultimo, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Icon(Iconos.X, contentDescription = "Cerrar", tint = TextoSuave, modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    @Composable
    private fun Toast(color: Color, alTocar: (() -> Unit)?, contenido: @Composable () -> Unit) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(SuperficieAlta)
                .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                .then(if (alTocar != null) Modifier.clickable(onClickLabel = "Cerrar", onClick = alTocar) else Modifier)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) { contenido() }
    }

    @Composable
    private fun CabeceraPantalla(titulo: String, alVolver: () -> Unit) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BotonIcono(Iconos.ArrowLeft, "Volver", alVolver)
            Spacer(Modifier.width(14.dp))
            Text(titulo, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
        }
    }

    // ---------- Inicio ----------

    @Composable
    private fun Inicio(ui: UiState) {
        if (ui.wallet == null) {
            Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                LogoPasanaku(Modifier.aparecer(0), tamano = 150.dp)
                Spacer(Modifier.height(18.dp))
                Text("Ahorra con tu gente.", style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center, modifier = Modifier.aparecer(1))
                Text("Nadie puede irse con la plata.", style = MaterialTheme.typography.headlineLarge, color = Oro, textAlign = TextAlign.Center, modifier = Modifier.aparecer(2))
                Spacer(Modifier.height(10.dp))
                Text(
                    "La plata del pasanaku la guarda un programa en Solana, no una persona.",
                    style = MaterialTheme.typography.bodyLarge, color = TextoSuave, textAlign = TextAlign.Center, modifier = Modifier.aparecer(3),
                )
            }
            FranjaAguayo(Modifier.aparecer(4))
            Beneficio(Iconos.Vault, Oro, "Una bóveda sin dueño", "Garantías y aportes quedan en una bóveda que solo el programa puede mover.", 5)
            Beneficio(Iconos.ShieldCheck, Verde, "Si alguien no paga, su garantía paga", "El que cobra recibe igual. Siempre.", 6)
            Beneficio(Iconos.Shuffle, Turquesa, "Un sorteo que cualquiera comprueba", "Los turnos salen de un bloque de Solana que nadie conocía.", 7)
            BotonOro("Conectar con Phantom", onClick = { vm.conectar(this) }, icono = Iconos.Wallet, cargando = ui.cargando, modifier = Modifier.aparecer(8))
            Text(
                "Usa Phantom en modo Devnet: son pruebas, sin plata real.",
                style = MaterialTheme.typography.bodySmall, color = TextoSuave, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
            return
        }
        Tarjeta(Modifier.aparecer(0)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconoBrillante(Iconos.Wallet)
                Column(Modifier.weight(1f)) {
                    Text("Tu wallet está conectada", style = MaterialTheme.typography.titleMedium)
                    TextoMono(corta(ui.wallet))
                }
            }
            BotonBorde("Pedir pUSDC de prueba (gratis)", onClick = { vm.faucet(this@MainActivity) }, icono = Iconos.Coins, habilitado = !ui.cargando, color = OroClaro)
        }
        BotonOro("Crear un pasanaku", onClick = { vm.ir(Pantalla.Crear) }, icono = Iconos.Plus, modifier = Modifier.aparecer(1))
        ui.ultimoGrupo?.let { dir ->
            TarjetaAccion(Iconos.UsersThree, "Volver a mi grupo", corta(dir), Modifier.aparecer(2)) { vm.abrirGrupo(dir) }
        }
        Tarjeta(Modifier.aparecer(3)) {
            var codigo by remember { mutableStateOf("") }
            Text("¿Te invitaron?", style = MaterialTheme.typography.titleMedium)
            Text("Abre el enlace de WhatsApp o pega aquí la dirección del grupo.", style = MaterialTheme.typography.bodySmall, color = TextoSuave)
            Campo(codigo, { codigo = it }, "Enlace o dirección del grupo", icono = Iconos.Link)
            BotonBorde("Abrir grupo", onClick = { vm.abrirGrupo(codigo) }, icono = Iconos.ArrowRight, habilitado = codigo.trim().length >= 32)
        }
        FranjaAguayo(Modifier.aparecer(4), alto = 8.dp)
    }

    @Composable
    private fun Beneficio(icono: ImageVector, color: Color, titulo: String, detalle: String, indice: Int) {
        Row(Modifier.fillMaxWidth().aparecer(indice), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            IconoBrillante(icono, color)
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium)
                Text(detalle, style = MaterialTheme.typography.bodySmall, color = TextoSuave)
            }
        }
    }

    @Composable
    private fun TarjetaAccion(icono: ImageVector, titulo: String, detalle: String, modifier: Modifier, alTocar: () -> Unit) {
        Row(
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Superficie)
                .border(1.dp, Borde, RoundedCornerShape(22.dp))
                .clickable(role = Role.Button, onClick = alTocar)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            IconoBrillante(icono, Turquesa, 44.dp)
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium)
                TextoMono(detalle)
            }
            Icon(Iconos.ArrowRight, contentDescription = null, tint = TextoSuave, modifier = Modifier.size(20.dp))
        }
    }

    // ---------- Crear ----------

    @Composable
    private fun Crear(ui: UiState) {
        var aporte by remember { mutableStateOf(1.0) }
        var miembros by remember { mutableIntStateOf(3) }
        var duracion by remember { mutableIntStateOf(60) }
        var sorteo by remember { mutableStateOf(true) }
        var nombre by remember { mutableStateOf("") }
        var turno by remember { mutableIntStateOf(0) }

        CabeceraPantalla("Nuevo pasanaku") { vm.ir(Pantalla.Inicio) }
        Tarjeta(Modifier.aparecer(0)) {
            Text("¿Cómo se reparten los turnos?", style = MaterialTheme.typography.titleMedium)
            Segmentado(listOf("Sorteo" to Iconos.Shuffle, "Cada uno elige" to Iconos.HandCoins), if (sorteo) 0 else 1, { sorteo = it == 0 })
            AnimatedContent(sorteo, transitionSpec = { fadeIn(tween(Movimiento.NORMAL)) togetherWith fadeOut(tween(Movimiento.RAPIDO)) }, label = "modo") { s ->
                Text(
                    if (s) "Como el de siempre: los turnos se sortean con un bloque de Solana cuando se llena el grupo."
                    else "Para quien necesita la plata primero: cada uno elige su turno al entrar.",
                    style = MaterialTheme.typography.bodySmall, color = TextoSuave,
                )
            }
        }
        Tarjeta(Modifier.aparecer(1)) {
            Text("Aporte por ronda", style = MaterialTheme.typography.titleMedium)
            Opciones(listOf(1.0, 5.0, 10.0), aporte, { "${it.limpio()} pUSDC" }) { aporte = it }
            Text("Personas", style = MaterialTheme.typography.titleMedium)
            Opciones((2..5).toList(), miembros, { "$it" }) { miembros = it; if (turno >= it) turno = 0 }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                for (i in 0 until 5) {
                    AnimatedVisibility(i < miembros, enter = scaleIn(spring(dampingRatio = 0.5f)) + fadeIn(), exit = scaleOut() + fadeOut()) {
                        Box(Modifier.size(26.dp).clip(CircleShape).background(colorMiembro(i)))
                    }
                }
            }
            Text("Cada ronda dura", style = MaterialTheme.typography.titleMedium)
            Opciones(listOf(60, 120, 300), duracion, { "${it / 60} min" }) { duracion = it }
        }
        Tarjeta(Modifier.aparecer(2)) {
            Campo(nombre, { if (it.length <= 20) nombre = it }, "Tu nombre", icono = Iconos.UserPlus)
            AnimatedVisibility(!sorteo, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Tu turno", style = MaterialTheme.typography.titleMedium)
                    Opciones((0 until miembros).toList(), turno, { "${it + 1}°" }) { turno = it }
                }
            }
        }
        val veces = if (sorteo) miembros - 1 else maxOf(turno, miembros - 1 - turno)
        Tarjeta(Modifier.aparecer(3), resaltar = Oro) {
            Row {
                Column(Modifier.weight(1f)) {
                    Text("Pozo de cada ronda", style = MaterialTheme.typography.labelMedium, color = TextoSuave)
                    Monto(aporte * miembros, MaterialTheme.typography.headlineSmall, OroClaro)
                }
                Column(Modifier.weight(1f)) {
                    Text("Tu garantía", style = MaterialTheme.typography.labelMedium, color = TextoSuave)
                    Monto(aporte * veces, MaterialTheme.typography.headlineSmall)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Iconos.ShieldCheck, contentDescription = null, tint = Verde, modifier = Modifier.size(18.dp))
                Text("Te la devuelve el programa al terminar. Solo se usa si no pagas.", style = MaterialTheme.typography.bodySmall, color = TextoSuave)
            }
        }
        BotonOro(
            "Crear y firmar con Phantom",
            onClick = { vm.crear(this@MainActivity, NuevoGrupo(aporte, miembros, duracion, sorteo, nombre.trim(), if (sorteo) null else turno)) },
            icono = Iconos.SealCheck,
            habilitado = nombre.isNotBlank(),
            cargando = ui.cargando,
        )
    }

    // ---------- Grupo ----------

    @Composable
    private fun VistaGrupo(ui: UiState, monedas: Int) {
        val g = ui.grupo
        CabeceraPantalla(if (g != null) "Pasanaku de ${g.aporte.limpio()} pUSDC" else "Tu pasanaku") { vm.ir(Pantalla.Inicio) }
        if (g == null) {
            Esqueleto(200.dp)
            Esqueleto(96.dp)
            Esqueleto(76.dp)
            Esqueleto(76.dp)
            return
        }
        val yo = g.miembro(ui.wallet)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (g.modo == "sorteo") Pildora("Turnos por sorteo", Turquesa, Iconos.Shuffle) else Pildora("Turnos elegidos", Turquesa, Iconos.HandCoins)
            Pildora("${g.miembros.size} de ${g.maxMiembros} personas", TextoSuave, Iconos.UsersThree)
        }
        AnimatedContent(
            g.estado,
            transitionSpec = { (fadeIn(tween(Movimiento.LENTO)) + scaleIn(initialScale = 0.94f)) togetherWith fadeOut(tween(Movimiento.RAPIDO)) },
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
        Text("Miembros", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
        val colores = g.miembros.mapIndexed { i, m -> m.wallet to colorMiembro(i) }.toMap()
        g.miembros.sortedBy { it.turno ?: 99 }.forEachIndexed { i, m ->
            key(m.wallet) { FilaMiembro(g, m, colores[m.wallet] ?: Oro, esYo = m.wallet == ui.wallet, modifier = Modifier.aparecer(i)) }
        }
    }

    @Composable
    private fun EnEspera(ui: UiState, g: Grupo, yo: Miembro?) {
        Tarjeta(resaltar = Oro) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconoBrillante(Iconos.UserPlus, latir = true)
                Column(Modifier.weight(1f)) {
                    Text("Esperando gente", style = MaterialTheme.typography.titleLarge)
                    Text("${faltan(g.maxMiembros - g.miembros.size)}. Comparte el enlace.", style = MaterialTheme.typography.bodyMedium, color = TextoSuave)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (i in 0 until g.maxMiembros) {
                    val m = g.miembros.getOrNull(i)
                    AnimatedContent(m?.nombre, transitionSpec = { scaleIn(spring(dampingRatio = 0.45f)) + fadeIn() togetherWith fadeOut() }, label = "lugar") { nombre ->
                        if (nombre != null) Avatar(nombre, colorMiembro(i), tamano = 46.dp) else LugarVacio()
                    }
                }
            }
            Progreso(g.miembros.size.toFloat() / g.maxMiembros)
            if (yo == null) {
                Unirse(ui, g)
            } else {
                BotonOro("Invitar por WhatsApp", onClick = { compartir(g) }, icono = Iconos.WhatsappLogo)
                BotonBorde("Salir y recuperar mi garantía", onClick = { vm.salir(this@MainActivity) }, icono = Iconos.SignOut, habilitado = !ui.cargando)
            }
        }
    }

    @Composable
    private fun LugarVacio() {
        Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(TextoSuave.copy(alpha = 0.5f), style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))))
            }
            Icon(Iconos.Plus, contentDescription = "Lugar libre", tint = TextoSuave, modifier = Modifier.size(18.dp))
        }
    }

    @Composable
    private fun Unirse(ui: UiState, g: Grupo) {
        var nombre by remember { mutableStateOf("") }
        var turno by remember { mutableIntStateOf(g.turnosLibres.firstOrNull() ?: 0) }
        val elegir = g.modo != "sorteo"
        Campo(nombre, { if (it.length <= 20) nombre = it }, "Tu nombre", icono = Iconos.UserPlus)
        if (elegir) {
            Text("Elige tu turno", style = MaterialTheme.typography.titleMedium)
            Opciones(g.turnosLibres, turno, { "${it + 1}°" }) { turno = it }
        }
        val garantia = g.garantiaPorTurno.getOrElse(if (elegir) turno else 0) { 0.0 }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Iconos.ShieldCheck, contentDescription = null, tint = Verde, modifier = Modifier.size(18.dp))
            Text("Dejas ${garantia.limpio()} pUSDC de garantía en la bóveda del grupo.", style = MaterialTheme.typography.bodySmall, color = TextoSuave)
        }
        if (ui.wallet == null) {
            BotonOro("Conectar con Phantom", onClick = { vm.conectar(this@MainActivity) }, icono = Iconos.Wallet, cargando = ui.cargando)
        } else {
            BotonOro(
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
        Tarjeta(resaltar = Turquesa) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconoBrillante(Iconos.Shuffle, Turquesa, latir = true)
                Column(Modifier.weight(1f)) {
                    Text("¡Grupo lleno!", style = MaterialTheme.typography.titleLarge)
                    Text("Los turnos se sortean con un bloque de Solana que nadie conocía cuando se llenó el grupo.", style = MaterialTheme.typography.bodyMedium, color = TextoSuave)
                }
            }
            BotonOro("Sortear los turnos", onClick = { vm.sortear(this@MainActivity) }, icono = Iconos.Shuffle, cargando = ui.cargando)
        }
    }

    @Composable
    private fun RondaActiva(ui: UiState, g: Grupo, yo: Miembro?) {
        Tarjeta(resaltar = Oro) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                AnilloTiempo(g.segundosRestantes, g.duracionRonda)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Ronda ${g.rondaActual + 1} de ${g.maxMiembros}", style = MaterialTheme.typography.labelMedium, color = TextoSuave)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Iconos.Crown, contentDescription = null, tint = Oro, modifier = Modifier.size(20.dp))
                        Text("Cobra ${g.beneficiario?.nombre ?: "—"}", style = MaterialTheme.typography.titleLarge)
                    }
                    Monto(g.pozo, MaterialTheme.typography.headlineLarge, OroClaro)
                    Text("es el pozo de esta ronda", style = MaterialTheme.typography.bodySmall, color = TextoSuave)
                }
            }
            val pagaron = g.miembros.count { it.pagado }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Pagaron $pagaron de ${g.miembros.size}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                if (g.faltanPagar.isNotEmpty()) Text("Faltan: ${g.faltanPagar.joinToString()}", style = MaterialTheme.typography.labelMedium, color = TextoSuave)
            }
            Progreso(pagaron.toFloat() / g.miembros.size.coerceAtLeast(1))
            when {
                yo != null && !yo.pagado -> BotonOro("Aportar ${g.aporte.limpio()} pUSDC", onClick = { vm.aportar(this@MainActivity) }, icono = Iconos.HandCoins, cargando = ui.cargando)
                yo != null -> Pildora("Ya aportaste en esta ronda", Verde, Iconos.CheckCircle)
            }
            AnimatedVisibility(g.segundosRestantes == 0L && g.faltanPagar.isNotEmpty(), enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BotonBorde(
                        "Cubrir con la garantía de ${g.faltanPagar.joinToString()}",
                        onClick = { vm.cubrir(this@MainActivity) },
                        icono = Iconos.ShieldCheck,
                        habilitado = !ui.cargando,
                        color = Verde,
                    )
                    Text("La ronda venció: cualquiera puede pedir que la garantía de quien no pagó complete el pozo.", style = MaterialTheme.typography.bodySmall, color = TextoSuave)
                }
            }
        }
    }

    @Composable
    private fun Terminado(ui: UiState, yo: Miembro?) {
        Tarjeta(resaltar = Verde) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconoBrillante(Iconos.Trophy, Oro, latir = true)
                Column(Modifier.weight(1f)) {
                    Text("¡Pasanaku completo!", style = MaterialTheme.typography.titleLarge)
                    Text("Todos cobraron. Cada uno retira lo que quedó de su garantía.", style = MaterialTheme.typography.bodyMedium, color = TextoSuave)
                }
            }
            when {
                yo != null && !yo.garantiaRetirada -> BotonOro("Retirar mi garantía (${yo.garantia.limpio()} pUSDC)", onClick = { vm.retirar(this@MainActivity) }, icono = Iconos.Vault, cargando = ui.cargando)
                yo != null -> Pildora("Ya retiraste tu garantía", Verde, Iconos.CheckCircle)
            }
        }
    }

    @Composable
    private fun Boveda(g: Grupo, monedas: Int) {
        Tarjeta {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(contentAlignment = Alignment.TopCenter) {
                    IconoBrillante(Iconos.Vault, Oro, 56.dp)
                    MonedaQueCae(monedas)
                }
                Column(Modifier.weight(1f)) {
                    Text("En la bóveda", style = MaterialTheme.typography.labelMedium, color = TextoSuave)
                    Monto(g.saldoBoveda, MaterialTheme.typography.headlineSmall)
                }
                Pildora("Nadie tiene la llave", Verde, Iconos.LockKey)
            }
            if (g.sorteoSlot != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Iconos.Cube, contentDescription = null, tint = TextoSuave, modifier = Modifier.size(16.dp))
                    TextoMono("Sorteo: bloque ${g.sorteoSlot}" + (g.sorteoHash?.let { " · ${it.take(12)}…" } ?: ""))
                }
            }
        }
    }

    @Composable
    private fun FilaMiembro(g: Grupo, m: Miembro, color: Color, esYo: Boolean, modifier: Modifier) {
        val cobra = g.estado == "activo" && g.beneficiario?.wallet == m.wallet
        Row(
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Superficie)
                .border(1.dp, if (cobra) Oro.copy(alpha = 0.7f) else Borde, RoundedCornerShape(20.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Avatar(m.nombre, color, tamano = 42.dp, anillo = if (cobra) Oro else null)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(m.nombre, style = MaterialTheme.typography.titleMedium)
                    if (esYo) Text("  · tú", style = MaterialTheme.typography.labelMedium, color = Oro)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Iconos.ShieldCheck, contentDescription = null, tint = TextoSuave, modifier = Modifier.size(14.dp))
                    Text("Garantía ${m.garantia.limpio()} pUSDC", style = MaterialTheme.typography.bodySmall, color = TextoSuave)
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                m.turno?.let { Pildora("Turno ${it + 1}", TextoSuave) }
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
                        "retiro" -> Pildora("Retiró garantía", Verde, Iconos.Vault)
                        "cobro" -> Pildora("Cobró", Oro, Iconos.Crown)
                        else -> Spacer(Modifier.size(0.dp))
                    }
                }
                if (m.vecesMoroso > 0) Pildora("Garantía usada ${m.vecesMoroso}×", Rojo, Iconos.ShieldCheck)
            }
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
                .background(Noche.copy(alpha = 0.97f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Cerrar") { alTerminar() },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(22.dp), modifier = Modifier.padding(24.dp)) {
                AnimatedContent(listo, label = "tituloSorteo") { l ->
                    Text(if (l) "¡Turnos sorteados!" else "Sorteando con Solana…", style = MaterialTheme.typography.headlineSmall)
                }
                val miembros = g?.miembros.orEmpty()
                val n = miembros.size.coerceAtLeast(1)
                val primero = miembros.firstOrNull { it.turno == 0 }
                Box(Modifier.size(280.dp), contentAlignment = Alignment.Center) {
                    LogoPasanaku(tamano = 96.dp, girar = !listo)
                    miembros.forEachIndexed { i, m ->
                        val turno = m.turno ?: i
                        val a = Math.toRadians(turno * 360.0 / n + giro.value - 90.0)
                        val ganador = listo && turno == 0
                        val escala = if (ganador) 1.25f else 1f
                        Box(
                            Modifier
                                .offset(x = (105 * cos(a)).dp, y = (105 * sin(a)).dp)
                                .graphicsLayer { scaleX = escala; scaleY = escala },
                        ) {
                            Avatar(m.nombre, colorMiembro(i), tamano = 50.dp, anillo = if (ganador) Oro else null)
                        }
                    }
                }
                AnimatedVisibility(listo, enter = fadeIn() + expandVertically()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Iconos.Crown, contentDescription = null, tint = Oro, modifier = Modifier.size(22.dp))
                            Text("Cobra primero: ${primero?.nombre ?: "—"}", style = MaterialTheme.typography.titleLarge, color = OroClaro)
                        }
                        g?.sorteoSlot?.let { slot -> TextoMono("Bloque $slot" + (g.sorteoHash?.let { " · ${it.take(16)}…" } ?: "")) }
                        Text("Cualquiera puede comprobar este sorteo en Solana.", style = MaterialTheme.typography.bodySmall, color = TextoSuave, textAlign = TextAlign.Center)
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
