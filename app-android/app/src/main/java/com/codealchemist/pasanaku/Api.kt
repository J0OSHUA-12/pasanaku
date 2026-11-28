package com.codealchemist.pasanaku

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Error que responde el backend: `{ "error": "codigo_corto", "mensaje": "texto en español" }`. */
class ErrorApi(val codigo: String, mensaje: String) : Exception(mensaje)

data class Miembro(
    val wallet: String,
    val nombre: String,
    /** Contado desde 0; null mientras no se sorteó. */
    val turno: Int?,
    val garantia: Double,
    val pagado: Boolean,
    val cobrado: Boolean,
    val vecesMoroso: Int,
    val garantiaRetirada: Boolean,
    /** Lo que todavía debe al grupo: sus aportes de las rondas que faltan. */
    val debe: Double,
)

data class Grupo(
    val direccion: String,
    val aporte: Double,
    val pozo: Double,
    val maxMiembros: Int,
    /** "turnoElegido" o "sorteo". */
    val modo: String,
    /** "abierto", "sorteando", "activo" o "terminado". */
    val estado: String,
    val rondaActual: Int,
    val segundosRestantes: Long,
    val beneficiario: Miembro?,
    val miembros: List<Miembro>,
    val faltanPagar: List<String>,
    val turnosLibres: List<Int>,
    val garantiaPorTurno: List<Double>,
    val saldoBoveda: Double,
    val sorteoSlot: Long?,
    /** Hash del bloque que decidió el sorteo (hex), para mostrarlo y que cualquiera lo verifique. */
    val sorteoHash: String?,
    /** Duración de cada ronda, en segundos. */
    val duracionRonda: Long,
    /** Tope de la garantía en cuotas: 0 = blindada (completa); k = de confianza. */
    val garantiaRondas: Int,
    /** Lo que las garantías no alcanzaron a cubrir (solo puede pasar con garantía de confianza). */
    val faltante: Double,
) {
    fun miembro(wallet: String?) = miembros.firstOrNull { it.wallet == wallet }
}

/** Transacción sin firmar que arma el backend. La firma y la envía la wallet del usuario. */
data class TxArmada(val transaccion: String, val mensaje: String, val grupo: String?)

/** Cliente del backend. El backend nunca firma ni toca plata: solo arma transacciones y lee la cadena. */
object Api {
    private val base = BuildConfig.BACKEND_URL.trimEnd('/')

    fun enlaceInvitacion(grupo: String) = "$base/unirse/$grupo"

    suspend fun tx(accion: String, cuerpo: JSONObject): TxArmada {
        val j = pedir("POST", "/api/tx/$accion", cuerpo)
        return TxArmada(j.getString("transaccion"), j.optString("mensaje"), j.optString("grupo").ifEmpty { null })
    }

    /** Manda a Solana una transacción ya firmada por la wallet y espera la confirmación. Devuelve la firma. */
    suspend fun enviar(transaccionFirmada: String): String =
        pedir("POST", "/api/enviar", JSONObject().put("transaccion", transaccionFirmada)).getString("firma")

    suspend fun grupo(direccion: String): Grupo = leerGrupo(pedir("GET", "/api/grupo/$direccion", null))

    /** Pide pUSDC y SOL de prueba (solo Devnet). Devuelve el mensaje para mostrar. */
    suspend fun faucet(wallet: String): String {
        val j = pedir("POST", "/api/faucet", JSONObject().put("wallet", wallet))
        return "Te llegaron ${j.optDouble("pusdc", 10.0).limpio()} pUSDC y ${j.optDouble("sol", 0.05)} SOL de prueba."
    }

    private suspend fun pedir(metodo: String, ruta: String, cuerpo: JSONObject?): JSONObject =
        withContext(Dispatchers.IO) {
            val c = URL(base + ruta).openConnection() as HttpURLConnection
            try {
                c.requestMethod = metodo
                c.connectTimeout = 15_000
                c.readTimeout = 30_000
                if (cuerpo != null) {
                    c.doOutput = true
                    c.setRequestProperty("Content-Type", "application/json")
                    c.outputStream.use { it.write(cuerpo.toString().toByteArray()) }
                }
                val codigo = c.responseCode
                val texto = (if (codigo < 400) c.inputStream else c.errorStream)
                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                val json = runCatching { JSONObject(texto) }.getOrNull()
                if (codigo >= 400 || json == null) {
                    throw ErrorApi(
                        json?.optString("error")?.ifEmpty { null } ?: "red",
                        json?.optString("mensaje")?.ifEmpty { null } ?: "No se pudo hablar con el servidor ($codigo).",
                    )
                }
                json
            } catch (e: java.io.IOException) {
                throw ErrorApi("red", "Sin conexión con el servidor. Revisa tu internet.")
            } finally {
                c.disconnect()
            }
        }

    private fun leerMiembro(j: JSONObject) = Miembro(
        wallet = j.getString("wallet"),
        nombre = j.getString("nombre"),
        turno = if (j.isNull("turno")) null else j.getInt("turno"),
        garantia = j.optDouble("garantia", 0.0),
        pagado = j.optBoolean("pagado"),
        cobrado = j.optBoolean("cobrado"),
        vecesMoroso = j.optInt("vecesMoroso"),
        garantiaRetirada = j.optBoolean("garantiaRetirada"),
        debe = j.optDouble("debe", 0.0),
    )

    private fun leerGrupo(j: JSONObject) = Grupo(
        direccion = j.getString("direccion"),
        aporte = j.getDouble("aporte"),
        pozo = j.getDouble("pozo"),
        maxMiembros = j.getInt("maxMiembros"),
        modo = j.getString("modo"),
        estado = j.getString("estado"),
        rondaActual = j.getInt("rondaActual"),
        segundosRestantes = j.optLong("segundosRestantes"),
        beneficiario = j.optJSONObject("beneficiario")?.let(::leerMiembro),
        miembros = j.getJSONArray("miembros").objetos().map(::leerMiembro),
        faltanPagar = j.optJSONArray("faltanPagar").textos(),
        turnosLibres = j.optJSONArray("turnosLibres").enteros(),
        garantiaPorTurno = j.optJSONArray("garantiaPorTurno").decimales(),
        saldoBoveda = j.optDouble("saldoBoveda", 0.0),
        sorteoSlot = j.optJSONObject("sorteo")?.let { if (it.isNull("slot")) null else it.getLong("slot") },
        sorteoHash = j.optJSONObject("sorteo")?.let { if (it.isNull("hash")) null else it.getString("hash") },
        duracionRonda = j.optLong("duracionRonda", 60),
        garantiaRondas = j.optInt("garantiaRondas", 0),
        faltante = j.optDouble("faltante", 0.0),
    )

    private fun JSONArray.objetos() = (0 until length()).map { getJSONObject(it) }
    private fun JSONArray?.textos() = this?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()
    private fun JSONArray?.enteros() = this?.let { a -> (0 until a.length()).map { a.getInt(it) } } ?: emptyList()
    private fun JSONArray?.decimales() = this?.let { a -> (0 until a.length()).map { a.getDouble(it) } } ?: emptyList()
}

/** 2.0 → "2", 2.5 → "2.5". */
fun Double.limpio(): String = if (this % 1.0 == 0.0) toLong().toString() else toString()
