package com.codealchemist.pasanaku.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Idioma de la app: español o inglés. Es estado de Compose, así que al cambiarlo
 * toda la pantalla se vuelve a dibujar en el idioma nuevo. Se guarda en las preferencias del teléfono.
 */
object Idioma {
    var ingles by mutableStateOf(false)
}

/** Texto en el idioma elegido: tr("Crear", "Create"). */
fun tr(es: String, en: String): String = if (Idioma.ingles) en else es
