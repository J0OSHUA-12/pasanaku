package com.codealchemist.pasanaku

import android.app.Application
import android.content.Context
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import com.funkatronics.encoders.Base58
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
            .onSuccess { g -> _ui.update { it.copy(grupo = g) } }
            .onFailure { e -> if (_ui.value.grupo == null) _ui.update { it.copy(error = e.message) } }
    }

    // ---------- Wallet ----------

    fun conectar(host: ComponentActivity) = ejecutar(host) { seekerConnect.connect(host); null }

    fun desconectar() = viewModelScope.launch { runCatching { seekerConnect.disconnect() } }

    fun faucet(host: ComponentActivity) = ejecutar(host) { Api.faucet(wallet()) }

    private fun wallet(): String = _ui.value.wallet ?: throw ErrorApi("sin_wallet", "Primero conecta tu wallet.")

    /** Firma con la wallet (Phantom) y envía. El backend solo armó la transacción. */
    private suspend fun firmarYEnviar(host: ComponentActivity, tx: TxArmada): String {
        val bytes = Base64.decode(tx.transaccion, Base64.DEFAULT)
        val firmas = seekerConnect.signAndSendTransactions(host, listOf(bytes))
        return Base58.encodeToString(firmas.first())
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
        val tx = Api.tx("crear", cuerpo)
        firmarYEnviar(host, tx)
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
        val tx = Api.tx(accion, extra(JSONObject().put("wallet", wallet()).put("grupo", grupo)))
        firmarYEnviar(host, tx)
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
            _ui.update { it.copy(error = "La wallet no firmó (${e.code}). Revisa que Phantom esté en Devnet.") }
        } catch (e: Exception) {
            _ui.update { it.copy(error = e.message ?: "Algo salió mal. Intenta de nuevo.") }
        } finally {
            _ui.update { it.copy(cargando = false) }
        }
    }
}
