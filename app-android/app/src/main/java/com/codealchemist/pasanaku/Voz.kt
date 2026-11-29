package com.codealchemist.pasanaku

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume

/**
 * Avisos hablados del grupo con ElevenLabs, generados por el backend en `/api/voz` con plantillas fijas.
 * Se reproducen en orden, uno a la vez. Si la voz falla (sin red, sin créditos), se ignora:
 * la app funciona igual sin sonido.
 */
class Voz(private val context: Context, scope: CoroutineScope) {
    private val cola = Channel<JSONObject>(capacity = 8, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    init {
        scope.launch(Dispatchers.IO) {
            for (pedido in cola) runCatching { reproducir(descargar(pedido)) }
        }
    }

    fun decir(tipo: String, vararg campos: Pair<String, Any>) {
        val pedido = JSONObject().put("tipo", tipo)
        campos.forEach { (campo, valor) -> pedido.put(campo, valor) }
        if (com.codealchemist.pasanaku.ui.Idioma.ingles) pedido.put("idioma", "en")
        cola.trySend(pedido)
    }

    /** Baja el audio una sola vez por frase y lo guarda en la caché de la app. */
    private fun descargar(pedido: JSONObject): File {
        val cuerpo = pedido.toString()
        val archivo = File(context.cacheDir, "voz-${cuerpo.hashCode()}.mp3")
        if (archivo.length() > 0) return archivo
        val c = URL(BuildConfig.BACKEND_URL.trimEnd('/') + "/api/voz").openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"
            c.connectTimeout = 10_000
            c.readTimeout = 20_000
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            c.outputStream.use { it.write(cuerpo.toByteArray(Charsets.UTF_8)) }
            check(c.responseCode == 200) { "voz ${c.responseCode}" }
            val temporal = File(context.cacheDir, archivo.name + ".tmp")
            c.inputStream.use { entrada -> temporal.outputStream().use { entrada.copyTo(it) } }
            temporal.renameTo(archivo)
        } finally {
            c.disconnect()
        }
        return archivo
    }

    private suspend fun reproducir(archivo: File) = suspendCancellableCoroutine { cont ->
        val reproductor = MediaPlayer()
        fun terminar() {
            runCatching { reproductor.release() }
            if (cont.isActive) cont.resume(Unit)
        }
        reproductor.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build(),
        )
        reproductor.setOnCompletionListener { terminar() }
        reproductor.setOnErrorListener { _, _, _ -> terminar(); true }
        cont.invokeOnCancellation { runCatching { reproductor.release() } }
        try {
            reproductor.setDataSource(archivo.absolutePath)
            reproductor.prepare()
            reproductor.start()
        } catch (e: Exception) {
            terminar()
        }
    }
}
