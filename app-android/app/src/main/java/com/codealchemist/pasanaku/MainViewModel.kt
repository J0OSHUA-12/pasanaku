package com.codealchemist.pasanaku

import android.app.Application
import android.content.Context
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import com.solanamobile.seekerconnect.DappIdentity
import com.solanamobile.seekerconnect.SeekerConnect
import com.solanamobile.seekerconnect.SeekerConnectConfig
import com.solanamobile.seekerconnect.SeekerConnectException
import com.solanamobile.seekerconnect.android.MwaSeekerLink
import com.solanamobile.seekerconnect.android.SharedPreferencesAuthorizationCache
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogState
import com.codealchemist.pasanaku.ui.Idioma
import com.codealchemist.pasanaku.ui.tr
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject

/** Elegir idioma y tutorial al entrar, las cuatro pestañas del menú y el detalle de un grupo. */
enum class Pantalla { Idioma, Tutorial, Inicio, Grupos, Crear, Ayuda, Grupo }

/** Lo que pasó en el grupo entre dos lecturas de la cadena. */
sealed interface Evento {
    data class Bienvenida(val nombre: String) : Evento
    data class Sorteo(val primero: String) : Evento
    data class Aporte(val nombre: String, val faltan: Int) : Evento
    data class Pozo(val beneficiario: String, val monto: Double) : Evento
    data class Moroso(val nombre: String, val beneficiario: String, val monto: Double) : Evento
}

data class UiState(
    val wallet: String? = null,
    val pantalla: Pantalla = Pantalla.Inicio,
    val grupoDir: String? = null,
    val grupo: Grupo? = null,
    val cargando: Boolean = false,
    val mensaje: String? = null,
    val error: String? = null,
    /** "Mis pasanakus": direcciones guardadas en el teléfono, la más reciente primero. */
    val grupos: List<String> = emptyList(),
    /** Última lectura de cada grupo guardado, para las tarjetas de resumen. */
    val resumenes: Map<String, Grupo> = emptyMap(),
)

/** Datos del formulario "Crear grupo". `turno` es null en modo sorteo. */
data class NuevoGrupo(
    val aporte: Double,
    val maxMiembros: Int,
    val duracionRonda: Int,
    val sorteo: Boolean,
    val nombre: String,
    val turno: Int?,
    /** 0 = garantía blindada (completa); k = de confianza (como mucho k cuotas). */
    val garantiaRondas: Int,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    val dialogs = SeekerConnectDialogState()

    // La identidad apunta al dominio del backend, donde está /.well-known/assetlinks.json:
    // así Phantom puede verificar que la app es nuestra y deja firmar.
    private val seekerConnect = SeekerConnect(
        SeekerConnectConfig(
            identity = DappIdentity("Pasanaku", BuildConfig.BACKEND_URL, "favicon.ico"),
            chain = "solana:devnet",
        ),
        MwaSeekerLink(application),
        SharedPreferencesAuthorizationCache(application),
        dialogs,
    )

    private val prefs = application.getSharedPreferences("pasanaku", Context.MODE_PRIVATE)
    private val _ui = MutableStateFlow(
        UiState(
            pantalla = pantallaInicial(),
            grupos = leerGruposGuardados(),
        ),
    )
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    /** La primera vez se elige el idioma y después se ve el tutorial. */
    private fun pantallaInicial(): Pantalla {
        val idioma = prefs.getString("idioma", null)
        Idioma.ingles = idioma == "en"
        return when {
            idioma == null -> Pantalla.Idioma
            !prefs.getBoolean("tutorial_visto", false) -> Pantalla.Tutorial
            else -> Pantalla.Inicio
        }
    }

    private val voz = Voz(application, viewModelScope)
    private val candado = Mutex()
    /** Última lectura del grupo, para anunciar por voz lo que cambió. */
    private var anterior: Grupo? = null

    private val _eventos = MutableSharedFlow<Evento>(extraBufferCapacity = 16)
    /** Lo que cambió en el grupo; la pantalla lo anima (la animación vive en la UI, no aquí). */
    val eventos: SharedFlow<Evento> = _eventos.asSharedFlow()

    init {
        seekerConnect.authorization
            .onEach { a -> _ui.update { it.copy(wallet = a?.accounts?.firstOrNull()?.address) } }
            .launchIn(viewModelScope)
        viewModelScope.launch { runCatching { seekerConnect.restore() } }
        cargarResumenes()
        // Mientras se ve un grupo, se vuelve a leer de la cadena cada pocos segundos.
        viewModelScope.launch {
            while (true) {
                if (_ui.value.pantalla == Pantalla.Grupo) refrescar()
                delay(4_000)
            }
        }
    }

    // ---------- Navegación ----------

    fun ir(p: Pantalla) {
        _ui.update { it.copy(pantalla = p, mensaje = null, error = null) }
        if (p == Pantalla.Inicio || p == Pantalla.Grupos) cargarResumenes()
    }

    fun terminarTutorial() {
        prefs.edit().putBoolean("tutorial_visto", true).apply()
        ir(Pantalla.Inicio)
    }

    fun verTutorial() = _ui.update { it.copy(pantalla = Pantalla.Tutorial) }

    /** Guarda el idioma. Si se eligió al entrar, sigue al tutorial (o al inicio si ya lo vio). */
    fun elegirIdioma(ingles: Boolean) {
        Idioma.ingles = ingles
        prefs.edit().putString("idioma", if (ingles) "en" else "es").apply()
        if (_ui.value.pantalla == Pantalla.Idioma) {
            if (prefs.getBoolean("tutorial_visto", false)) ir(Pantalla.Inicio) else _ui.update { it.copy(pantalla = Pantalla.Tutorial) }
        }
    }

    private fun leerGruposGuardados(): List<String> {
        val lista = prefs.getString("grupos", null)?.split(',')?.filter { it.length in 32..44 } ?: emptyList()
        return (lista + listOfNotNull(prefs.getString("ultimo_grupo", null))).distinct()
    }

    /** Abre un grupo (por dirección o enlace de invitación) y lo guarda en "Mis pasanakus". */
    fun abrirGrupo(direccion: String) {
        val dir = direccion.trim().substringAfterLast('/').substringBefore('?')
        if (dir.length !in 32..44) {
            _ui.update { it.copy(error = tr("Ese enlace no parece de un pasanaku. Pide que te lo reenvíen.", "That link doesn't look like a pasanaku. Ask them to send it again.")) }
            return
        }
        val grupos = (listOf(dir) + _ui.value.grupos.filter { it != dir }).take(30)
        prefs.edit().putString("grupos", grupos.joinToString(",")).apply()
        _ui.update {
            it.copy(pantalla = Pantalla.Grupo, grupoDir = dir, grupo = it.resumenes[dir], grupos = grupos, mensaje = null, error = null)
        }
        viewModelScope.launch { refrescar() }
    }

    /** Lee de la cadena todos los grupos guardados, en paralelo, para las tarjetas de resumen. */
    fun cargarResumenes() {
        val dirs = _ui.value.grupos
        if (dirs.isEmpty()) return
        viewModelScope.launch {
            val leidos = dirs.map { d -> async { d to runCatching { Api.grupo(d) }.getOrNull() } }.awaitAll()
            _ui.update { estado -> estado.copy(resumenes = estado.resumenes + leidos.mapNotNull { (d, g) -> g?.let { d to it } }) }
        }
    }

    fun limpiarAvisos() = _ui.update { it.copy(mensaje = null, error = null) }

    private suspend fun refrescar() {
        val dir = _ui.value.grupoDir ?: return
        runCatching { Api.grupo(dir) }
            .onSuccess { g ->
                candado.withLock {
                    anunciar(anterior, g)
                    anterior = g
                }
                _ui.update { it.copy(grupo = g, resumenes = it.resumenes + (g.direccion to g)) }
            }
            .onFailure { e -> if (_ui.value.grupo == null) _ui.update { it.copy(error = textoError(e)) } }
    }

    // ---------- Eventos: cada teléfono anima y anuncia lo que pasa en el grupo, también lo que hacen los demás ----------

    private fun anunciar(a: Grupo?, g: Grupo) {
        for (e in detectar(a, g)) {
            _eventos.tryEmit(e)
            when (e) {
                is Evento.Bienvenida -> voz.decir("bienvenida", "nombre" to e.nombre)
                is Evento.Sorteo -> voz.decir("sorteo", "nombre" to e.primero)
                is Evento.Aporte -> voz.decir("aporte", "nombre" to e.nombre, "faltan" to e.faltan)
                is Evento.Pozo -> voz.decir("pozo", "beneficiario" to e.beneficiario, "monto" to e.monto)
                is Evento.Moroso -> voz.decir("moroso", "nombre" to e.nombre, "beneficiario" to e.beneficiario, "monto" to e.monto)
            }
        }
    }

    /** Compara la lectura anterior con la nueva. Al abrir un grupo no hay eventos. */
    private fun detectar(a: Grupo?, g: Grupo): List<Evento> = buildList {
        if (a == null || a.direccion != g.direccion) return@buildList
        // Llegó gente nueva.
        g.miembros.filter { a.miembro(it.wallet) == null }.forEach { add(Evento.Bienvenida(it.nombre)) }
        // Se sortearon los turnos.
        if (a.estado != "activo" && g.estado == "activo" && g.modo == "sorteo") {
            g.beneficiario?.let { add(Evento.Sorteo(it.nombre)) }
            return@buildList
        }
        // Se pagó el pozo de la ronda: todos pagaron, o la garantía de un moroso cubrió su parte.
        if (a.estado == "activo" && (g.rondaActual > a.rondaActual || g.estado == "terminado")) {
            val cobro = a.beneficiario?.nombre ?: return@buildList
            val moroso = g.miembros.firstOrNull { (a.miembro(it.wallet)?.vecesMoroso ?: 0) < it.vecesMoroso }
            add(if (moroso != null) Evento.Moroso(moroso.nombre, cobro, a.pozo) else Evento.Pozo(cobro, a.pozo))
            return@buildList
        }
        // Alguien aportó en la ronda actual.
        if (g.estado == "activo") {
            g.miembros
                .filter { it.pagado && a.miembro(it.wallet)?.pagado == false }
                .forEach { add(Evento.Aporte(it.nombre, g.faltanPagar.size)) }
        }
    }

    // ---------- Wallet ----------

    fun conectar(host: ComponentActivity) = ejecutar(host) { seekerConnect.connect(host); null }

    fun desconectar() = viewModelScope.launch { runCatching { seekerConnect.disconnect() } }

    fun faucet(host: ComponentActivity) = ejecutar(host) {
        val m = Api.faucet(wallet())
        tr(m, "Test pUSDC and SOL are on their way to your wallet.")
    }

    private fun wallet(): String = _ui.value.wallet ?: throw ErrorApi("sin_wallet", "Primero conecta tu wallet.")

    /**
     * Phantom solo firma (signTransactions) y el backend la manda a Solana y espera la confirmación.
     * Con signAndSendTransactions, Phantom se queda colgado sin mostrar la aprobación,
     * porque Seeker Connect 0.2.0 no le manda minContextSlot.
     */
    private suspend fun firmarYEnviar(host: ComponentActivity, armar: suspend () -> TxArmada): TxArmada {
        // En Devnet una transacción vence en ~40 s: si la firma tardó demasiado, se arma otra y se pide una vez más.
        for (intento in 1..2) {
            val tx = armar()
            val bytes = Base64.decode(tx.transaccion, Base64.DEFAULT)
            val firmada = seekerConnect.signTransactions(host, listOf(bytes)).first()
            try {
                Api.enviar(Base64.encodeToString(firmada, Base64.NO_WRAP))
                return tx
            } catch (e: ErrorApi) {
                if (e.codigo != "transaccion_vencida" || intento == 2) throw e
                _ui.update { it.copy(mensaje = tr("La firma tardó y la transacción venció. Confírmala otra vez en Phantom.", "Signing took too long and the transaction expired. Confirm it again in Phantom.")) }
            }
        }
        throw ErrorApi("transaccion_vencida", "La transacción venció. Vuelve a intentarlo.")
    }

    // ---------- Acciones del pasanaku ----------

    fun crear(host: ComponentActivity, n: NuevoGrupo) = ejecutar(host) {
        val cuerpo = JSONObject()
            .put("wallet", wallet())
            .put("aporte", n.aporte)
            .put("maxMiembros", n.maxMiembros)
            .put("duracionRonda", n.duracionRonda)
            .put("modo", if (n.sorteo) "sorteo" else "turnoElegido")
            .put("nombre", n.nombre)
        if (n.turno != null) cuerpo.put("turno", n.turno)
        cuerpo.put("garantiaRondas", n.garantiaRondas)
        val tx = firmarYEnviar(host) { Api.tx("crear", cuerpo) }
        tx.grupo?.let { abrirGrupo(it) }
        tr(tx.mensaje, MENSAJES_EN.getValue("crear"))
    }

    fun unirse(host: ComponentActivity, nombre: String, turno: Int?) = accionGrupo(host, "unirse") {
        it.put("nombre", nombre).apply { if (turno != null) put("turno", turno) }
    }

    fun aportar(host: ComponentActivity) = accionGrupo(host, "aportar")
    fun cubrir(host: ComponentActivity) = accionGrupo(host, "cubrir")
    fun sortear(host: ComponentActivity) = accionGrupo(host, "sortear")
    fun salir(host: ComponentActivity) = accionGrupo(host, "salir")
    fun retirar(host: ComponentActivity) = accionGrupo(host, "retirar")

    private fun accionGrupo(
        host: ComponentActivity,
        accion: String,
        extra: (JSONObject) -> JSONObject = { it },
    ) = ejecutar(host) {
        val grupo = _ui.value.grupoDir ?: throw ErrorApi("sin_grupo", "No hay un grupo abierto.")
        val tx = firmarYEnviar(host) { Api.tx(accion, extra(JSONObject().put("wallet", wallet()).put("grupo", grupo))) }
        tr(tx.mensaje, MENSAJES_EN[accion] ?: "Done.")
    }

    private fun ejecutar(host: ComponentActivity, bloque: suspend () -> String?) = host.lifecycleScope.launch {
        _ui.update { it.copy(cargando = true, mensaje = null, error = null) }
        try {
            val mensaje = bloque()
            _ui.update { it.copy(mensaje = mensaje) }
            // La transacción ya se envió; se espera un poco a que la cadena la confirme y se relee.
            delay(2_500)
            refrescar()
        } catch (e: ErrorApi) {
            _ui.update { it.copy(error = textoError(e)) }
        } catch (e: SeekerConnectException) {
            _ui.update { it.copy(error = tr("Phantom no firmó (${e.code}). Vuelve a intentarlo.", "Phantom didn't sign (${e.code}). Please try again.")) }
        } catch (e: Exception) {
            _ui.update { it.copy(error = textoError(e)) }
        } finally {
            _ui.update { it.copy(cargando = false) }
        }
    }
}

/** El backend responde en español; en inglés se usa el código del error para dar el texto. */
private fun textoError(e: Throwable): String {
    if (!Idioma.ingles) return e.message ?: "Algo salió mal. Intenta de nuevo."
    val codigo = (e as? ErrorApi)?.codigo
    return ERRORES_EN[codigo] ?: "Something went wrong. Please try again."
}

private val MENSAJES_EN = mapOf(
    "crear" to "Group created. Share the invite link with your people.",
    "unirse" to "You joined. Your guarantee is in the vault.",
    "aportar" to "Payment sent. It is now in the vault.",
    "cubrir" to "The guarantee of whoever didn't pay completed the pot.",
    "sortear" to "Turns were drawn with the hash of a Solana block nobody knew in advance.",
    "salir" to "You left the group and got your guarantee back.",
    "retirar" to "You withdrew what was left of your guarantee.",
)

private val ERRORES_EN = mapOf(
    "red" to "No connection to the server. Check your internet.",
    "sin_wallet" to "Connect your wallet first.",
    "sin_grupo" to "No group is open.",
    "transaccion_vencida" to "The transaction expired. Please try again.",
    "transaccion_fallida" to "Solana rejected the transaction. Please try again.",
    "programa_rechazo" to "The Pasanaku program rejected this action. Check the group rules.",
    "ya_pagaste" to "You already paid this round.",
    "ya_es_miembro" to "You are already a member of this group.",
    "turno_ocupado" to "That turn is taken. Pick another one.",
    "no_es_miembro" to "You are not a member of this group.",
    "grupo_no_existe" to "That group does not exist on Devnet.",
    "grupo_no_abierto" to "This group is no longer accepting members.",
    "grupo_no_activo" to "This group has no active round.",
    "grupo_no_terminado" to "The group has not finished yet.",
    "garantia_ya_retirada" to "You already withdrew your guarantee.",
    "ronda_no_vencida" to "The round has not expired yet.",
    "sorteo_temprano" to "Too early: the draw block doesn't exist yet. Wait a few seconds.",
    "no_hay_sorteo" to "This group doesn't use a draw.",
    "no_se_puede_salir" to "You can't leave once the group has started.",
    "ya_pediste" to "You already asked for test pUSDC. Try again later.",
    "nombre_invalido" to "Use a name with up to 20 letters.",
    "direccion_invalida" to "That address is not valid.",
    "parametros_invalidos" to "Some group settings are not valid.",
    "solo_devnet" to "Test money only works on Devnet.",
    "faucet_no_configurado" to "Test money is not available right now.",
    "sin_firma" to "The signed transaction is not valid. Please try again.",
    "transaccion_invalida" to "The signed transaction is not valid. Please try again.",
    "transaccion_ajena" to "The signed transaction is not valid. Please try again.",
    "sin_beneficiario" to "This round has no beneficiary.",
    "error_interno" to "Something went wrong. Please try again.",
)
