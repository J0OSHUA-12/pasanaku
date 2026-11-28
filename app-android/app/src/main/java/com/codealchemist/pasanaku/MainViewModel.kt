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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject

enum class Pantalla { Inicio, Crear, Grupo }

data class UiState(
    val wallet: String? = null,
    val pantalla: Pantalla = Pantalla.Inicio,
    val grupoDir: String? = null,
    val grupo: Grupo? = null,
    val cargando: Boolean = false,
    val mensaje: String? = null,
    val error: String? = null,
    val ultimoGrupo: String? = null,
)

/** Datos del formulario "Crear grupo". `turno` es null en modo sorteo. */
data class NuevoGrupo(
    val aporte: Double,
    val maxMiembros: Int,
    val duracionRonda: Int,
    val sorteo: Boolean,
    val nombre: String,
    val turno: Int?,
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
    private val _ui = MutableStateFlow(UiState(ultimoGrupo = prefs.getString("ultimo_grupo", null)))
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    private val voz = Voz(application, viewModelScope)
    private val candado = Mutex()
    /** Última lectura del grupo, para anunciar por voz lo que cambió. */
    private var anterior: Grupo? = null

    init {
        seekerConnect.authorization
            .onEach { a -> _ui.update { it.copy(wallet = a?.accounts?.firstOrNull()?.address) } }
            .launchIn(viewModelScope)
        viewModelScope.launch { runCatching { seekerConnect.restore() } }
        // Mientras se ve un grupo, se vuelve a leer de la cadena cada pocos segundos.
        viewModelScope.launch {
            while (true) {
                if (_ui.value.pantalla == Pantalla.Grupo) refrescar()
                delay(4_000)
            }
        }
    }

    // ---------- Navegación ----------

    fun ir(p: Pantalla) = _ui.update { it.copy(pantalla = p, mensaje = null, error = null) }

    fun abrirGrupo(direccion: String) {
        val dir = direccion.trim().substringAfterLast('/')
        prefs.edit().putString("ultimo_grupo", dir).apply()
        _ui.update { it.copy(pantalla = Pantalla.Grupo, grupoDir = dir, grupo = null, ultimoGrupo = dir, mensaje = null, error = null) }
        viewModelScope.launch { refrescar() }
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
                _ui.update { it.copy(grupo = g) }
            }
            .onFailure { e -> if (_ui.value.grupo == null) _ui.update { it.copy(error = e.message) } }
    }

    // ---------- Voz: cada teléfono anuncia lo que pasa en el grupo, también lo que hacen los demás ----------

    /** Compara la lectura anterior con la nueva y anuncia lo que cambió. Al abrir un grupo no anuncia nada. */
    private fun anunciar(a: Grupo?, g: Grupo) {
        if (a == null || a.direccion != g.direccion) return
        // Llegó gente nueva.
        g.miembros.filter { a.miembro(it.wallet) == null }.forEach { voz.decir("bienvenida", "nombre" to it.nombre) }
        // Se sortearon los turnos.
        if (a.estado != "activo" && g.estado == "activo" && g.modo == "sorteo") {
            g.beneficiario?.let { voz.decir("sorteo", "nombre" to it.nombre) }
            return
        }
        // Se pagó el pozo de la ronda: todos pagaron, o la garantía de un moroso cubrió su parte.
        if (a.estado == "activo" && (g.rondaActual > a.rondaActual || g.estado == "terminado")) {
            val cobro = a.beneficiario?.nombre ?: return
            val moroso = g.miembros.firstOrNull { (a.miembro(it.wallet)?.vecesMoroso ?: 0) < it.vecesMoroso }
            if (moroso != null) {
                voz.decir("moroso", "nombre" to moroso.nombre, "beneficiario" to cobro, "monto" to a.pozo)
            } else {
                voz.decir("pozo", "beneficiario" to cobro, "monto" to a.pozo)
            }
            return
        }
        // Alguien aportó en la ronda actual.
        if (g.estado == "activo") {
            g.miembros
                .filter { it.pagado && a.miembro(it.wallet)?.pagado == false }
                .forEach { voz.decir("aporte", "nombre" to it.nombre, "faltan" to g.faltanPagar.size) }
        }
    }

    // ---------- Wallet ----------

    fun conectar(host: ComponentActivity) = ejecutar(host) { seekerConnect.connect(host); null }

    fun desconectar() = viewModelScope.launch { runCatching { seekerConnect.disconnect() } }

    fun faucet(host: ComponentActivity) = ejecutar(host) { Api.faucet(wallet()) }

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
                _ui.update { it.copy(mensaje = "La firma tardó y la transacción venció. Confírmala otra vez en Phantom.") }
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
        val tx = firmarYEnviar(host) { Api.tx("crear", cuerpo) }
        tx.grupo?.let { abrirGrupo(it) }
        tx.mensaje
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
        tx.mensaje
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
            _ui.update { it.copy(error = e.message) }
        } catch (e: SeekerConnectException) {
            _ui.update { it.copy(error = "Phantom no firmó (${e.code}). Vuelve a intentarlo.") }
        } catch (e: Exception) {
            _ui.update { it.copy(error = e.message ?: "Algo salió mal. Intenta de nuevo.") }
        } finally {
            _ui.update { it.copy(cargando = false) }
        }
    }
}
