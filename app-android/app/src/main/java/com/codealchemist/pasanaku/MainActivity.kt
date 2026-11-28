package com.codealchemist.pasanaku

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.codealchemist.pasanaku.ui.theme.PasanakuTheme
import com.solanamobile.seekerconnect.compose.SeekerConnectButton
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogs

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        abrirEnlace(intent)
        setContent {
            PasanakuTheme {
                val ui by vm.ui.collectAsStateWithLifecycle()
                Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
                    Column(
                        modifier = Modifier
                            .padding(padding)
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Encabezado(ui, onDesconectar = vm::desconectar)
                        when (ui.pantalla) {
                            Pantalla.Inicio -> Inicio(ui)
                            Pantalla.Crear -> Crear(ui)
                            Pantalla.Grupo -> VistaGrupo(ui)
                        }
                        Avisos(ui)
                    }
                    BackHandler(enabled = ui.pantalla != Pantalla.Inicio) { vm.ir(Pantalla.Inicio) }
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
        startActivity(Intent.createChooser(envio, "Invitar al pasanaku"))
    }

    // ---------- Pantallas ----------

    @Composable
    private fun Inicio(ui: UiState) {
        Text(
            "Ahorra con tu gente. Nadie puede irse con la plata: la guarda un programa en Solana, no una persona.",
            style = MaterialTheme.typography.bodyLarge,
        )
        if (ui.wallet == null) {
            SeekerConnectButton(onClick = { vm.conectar(this) }, enabled = !ui.cargando)
            Text("Necesitas Phantom en modo Devnet.", style = MaterialTheme.typography.bodySmall)
            return
        }
        Button(onClick = { vm.ir(Pantalla.Crear) }, modifier = Modifier.fillMaxWidth()) { Text("Crear un pasanaku") }
        if (ui.ultimoGrupo != null) {
            OutlinedButton(onClick = { vm.abrirGrupo(ui.ultimoGrupo) }, modifier = Modifier.fillMaxWidth()) {
                Text("Volver a mi grupo (${corta(ui.ultimoGrupo)})")
            }
        }
        var codigo by remember { mutableStateOf("") }
        OutlinedTextField(
            value = codigo,
            onValueChange = { codigo = it },
            label = { Text("Unirme con el enlace o la dirección del grupo") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(
            onClick = { vm.abrirGrupo(codigo) },
            enabled = codigo.trim().length >= 32,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Abrir grupo") }
        TextButton(onClick = { vm.faucet(this@MainActivity) }, enabled = !ui.cargando) {
            Text("Pedir pUSDC de prueba (gratis)")
        }
    }

    @Composable
    private fun Crear(ui: UiState) {
        var aporte by remember { mutableStateOf(1.0) }
        var miembros by remember { mutableStateOf(3) }
        var duracion by remember { mutableStateOf(60) }
        var sorteo by remember { mutableStateOf(true) }
        var nombre by remember { mutableStateOf("") }
        var turno by remember { mutableStateOf(0) }

        Titulo("Nuevo pasanaku")
        Etiqueta("¿Cómo se reparten los turnos?")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = sorteo, onClick = { sorteo = true }, label = { Text("Sorteo") })
            FilterChip(selected = !sorteo, onClick = { sorteo = false }, label = { Text("Cada uno elige") })
        }
        Text(
            if (sorteo) "Como el de siempre: los turnos se sortean al llenarse el grupo."
            else "Para quien necesita la plata primero: cada uno elige su turno al entrar.",
            style = MaterialTheme.typography.bodySmall,
        )
        Etiqueta("Aporte por ronda (pUSDC)")
        Opciones(listOf(1.0, 5.0, 10.0), aporte, { it.limpio() }) { aporte = it }
        Etiqueta("Personas")
        Opciones((2..5).toList(), miembros, { "$it" }) { miembros = it; if (turno >= it) turno = 0 }
        Etiqueta("Cada ronda dura")
        Opciones(listOf(60, 120, 300), duracion, { "${it / 60} min" }) { duracion = it }
        OutlinedTextField(
            value = nombre,
            onValueChange = { if (it.length <= 20) nombre = it },
            label = { Text("Tu nombre") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (!sorteo) {
            Etiqueta("Tu turno")
            Opciones((0 until miembros).toList(), turno, { "${it + 1}" }) { turno = it }
        }
        val veces = if (sorteo) miembros - 1 else maxOf(turno, miembros - 1 - turno)
        Text(
            "Dejas ${(aporte * veces).limpio()} pUSDC de garantía. Te la devuelve el programa al terminar; " +
                "solo se usa si no pagas.",
            style = MaterialTheme.typography.bodySmall,
        )
        Button(
            onClick = { vm.crear(this@MainActivity, NuevoGrupo(aporte, miembros, duracion, sorteo, nombre.trim(), if (sorteo) null else turno)) },
            enabled = !ui.cargando && nombre.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Crear y firmar con Phantom") }
        TextButton(onClick = { vm.ir(Pantalla.Inicio) }) { Text("Volver") }
    }

    @Composable
    private fun VistaGrupo(ui: UiState) {
        val g = ui.grupo
        if (g == null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp))
                Text("Leyendo el grupo en Solana…")
            }
            TextButton(onClick = { vm.ir(Pantalla.Inicio) }) { Text("Volver") }
            return
        }
        val yo = g.miembro(ui.wallet)
        Titulo("Pasanaku de ${g.aporte.limpio()} pUSDC")
        Text(
            "${g.miembros.size} de ${g.maxMiembros} personas · pozo de ${g.pozo.limpio()} pUSDC · " +
                if (g.modo == "sorteo") "turnos por sorteo" else "turnos elegidos",
            style = MaterialTheme.typography.bodyMedium,
        )
        EstadoGrupo(g)

        g.miembros.sortedBy { it.turno ?: 99 }.forEach { m -> FilaMiembro(g, m, esYo = m.wallet == ui.wallet) }

        // Acciones según el estado del grupo y quién mira.
        when {
            g.estado == "abierto" && yo == null -> Unirse(ui, g)
            g.estado == "abierto" -> {
                Button(onClick = { compartir("Únete a mi pasanaku: ${Api.enlaceInvitacion(g.direccion)}") }, modifier = Modifier.fillMaxWidth()) {
                    Text("Invitar por WhatsApp")
                }
                OutlinedButton(onClick = { vm.salir(this@MainActivity) }, enabled = !ui.cargando, modifier = Modifier.fillMaxWidth()) {
                    Text("Salir y recuperar mi garantía")
                }
            }
            g.estado == "sorteando" -> Button(onClick = { vm.sortear(this@MainActivity) }, enabled = !ui.cargando, modifier = Modifier.fillMaxWidth()) {
                Text("Sortear los turnos")
            }
            g.estado == "activo" && yo != null && !yo.pagado -> Button(onClick = { vm.aportar(this@MainActivity) }, enabled = !ui.cargando, modifier = Modifier.fillMaxWidth()) {
                Text("Aportar ${g.aporte.limpio()} pUSDC")
            }
            g.estado == "terminado" && yo != null && !yo.garantiaRetirada -> Button(onClick = { vm.retirar(this@MainActivity) }, enabled = !ui.cargando, modifier = Modifier.fillMaxWidth()) {
                Text("Retirar mi garantía (${yo.garantia.limpio()} pUSDC)")
            }
        }
        if (g.estado == "activo" && g.segundosRestantes == 0L && g.faltanPagar.isNotEmpty()) {
            OutlinedButton(onClick = { vm.cubrir(this@MainActivity) }, enabled = !ui.cargando, modifier = Modifier.fillMaxWidth()) {
                Text("Venció la ronda: cobrar con la garantía de ${g.faltanPagar.joinToString()}")
            }
        }
        TextButton(onClick = { vm.ir(Pantalla.Inicio) }) { Text("Volver al inicio") }
    }

    @Composable
    private fun Unirse(ui: UiState, g: Grupo) {
        var nombre by remember { mutableStateOf("") }
        var turno by remember { mutableStateOf(g.turnosLibres.firstOrNull() ?: 0) }
        OutlinedTextField(
            value = nombre,
            onValueChange = { if (it.length <= 20) nombre = it },
            label = { Text("Tu nombre") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        val elegir = g.modo != "sorteo"
        if (elegir) {
            Etiqueta("Elige tu turno")
            Opciones(g.turnosLibres, turno, { "${it + 1}" }) { turno = it }
        }
        val garantia = g.garantiaPorTurno.getOrElse(if (elegir) turno else 0) { 0.0 }
        Text("Dejas ${garantia.limpio()} pUSDC de garantía en la bóveda del grupo.", style = MaterialTheme.typography.bodySmall)
        Button(
            onClick = { vm.unirse(this@MainActivity, nombre.trim(), if (elegir) turno else null) },
            enabled = !ui.cargando && nombre.isNotBlank() && ui.wallet != null,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Unirme y firmar con Phantom") }
        if (ui.wallet == null) SeekerConnectButton(onClick = { vm.conectar(this) }, enabled = !ui.cargando)
    }

    // ---------- Piezas ----------

    @Composable
    private fun EstadoGrupo(g: Grupo) {
        val (titulo, detalle) = when (g.estado) {
            "abierto" -> (g.maxMiembros - g.miembros.size).let { f -> "Esperando gente" to "${if (f == 1) "Falta" else "Faltan"} $f. Comparte el enlace." }
            "sorteando" -> "¡Grupo lleno!" to "Los turnos se sortean con un bloque de Solana que nadie conocía."
            "activo" -> {
                val quien = g.beneficiario?.nombre ?: "—"
                val tiempo = if (g.segundosRestantes > 0) "Quedan ${g.segundosRestantes / 60}:${"%02d".format(g.segundosRestantes % 60)}" else "La ronda venció"
                "Ronda ${g.rondaActual + 1} de ${g.maxMiembros}: cobra $quien" to
                    "$tiempo · faltan: ${g.faltanPagar.joinToString().ifEmpty { "nadie" }}"
            }
            else -> "Terminado" to "Todos cobraron. Cada uno puede retirar lo que quedó de su garantía."
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(detalle, style = MaterialTheme.typography.bodyMedium)
                Text("En la bóveda: ${g.saldoBoveda.limpio()} pUSDC (nadie tiene la llave)", style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    @Composable
    private fun FilaMiembro(g: Grupo, m: Miembro, esYo: Boolean) {
        val estado = when {
            g.estado == "activo" && m.pagado -> "✔ pagó"
            g.estado == "activo" -> "pendiente"
            g.estado == "terminado" && m.garantiaRetirada -> "retiró su garantía"
            else -> ""
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        (m.turno?.let { "${it + 1}. " } ?: "") + m.nombre + if (esYo) " (tú)" else "",
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "Garantía ${m.garantia.limpio()} pUSDC" + if (m.cobrado) " · ya cobró" else "",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (m.vecesMoroso > 0) AssistChip(onClick = {}, label = { Text("no pagó ${m.vecesMoroso}×") })
                Spacer(Modifier.size(8.dp))
                Text(estado, style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    @Composable
    private fun Encabezado(ui: UiState, onDesconectar: () -> Unit) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Pasanaku", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (ui.wallet != null) TextButton(onClick = onDesconectar) { Text(corta(ui.wallet)) }
        }
    }

    @Composable
    private fun Avisos(ui: UiState) {
        if (ui.cargando) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp))
                Text("Esperando a Phantom y a Solana…")
            }
        }
        ui.mensaje?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) }
        ui.error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
        Spacer(Modifier.height(24.dp))
    }

    @Composable
    private fun Titulo(texto: String) = Text(texto, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

    @Composable
    private fun Etiqueta(texto: String) = Text(texto, style = MaterialTheme.typography.labelLarge)

    @Composable
    private fun <T> Opciones(valores: List<T>, elegido: T, texto: (T) -> String, alElegir: (T) -> Unit) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            valores.forEach { v -> FilterChip(selected = v == elegido, onClick = { alElegir(v) }, label = { Text(texto(v)) }) }
        }
    }

    private fun corta(direccion: String) = "${direccion.take(4)}…${direccion.takeLast(4)}"
}
