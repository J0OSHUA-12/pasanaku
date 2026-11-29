package com.codealchemist.pasanaku.ui.theme

import androidx.compose.ui.graphics.Color

// Paleta sobria, como la de un banco: fondo gris claro, tarjetas blancas con borde fino,
// azul marino para las acciones y un dorado discreto como acento.
// El aguayo queda solo en una franja fina arriba: es la firma de la marca.
// Todos los textos sobre Papel/Hoja cumplen contraste 4.5:1.

val Papel = Color(0xFFF3F4F6)
val Hoja = Color(0xFFFFFFFF)
val Renglon = Color(0xFFE4E7EC)
val Borde = Color(0xFFD0D5DD)

val Tinta = Color(0xFF101828)
val TintaSuave = Color(0xFF475467)

/** Acciones principales y selección. */
val Primario = Color(0xFF1B3A6B)
val PrimarioClaro = Color(0xFFEAF0F8)

/** Acento: quién cobra y el pozo. */
val Oro = Color(0xFF8F6410)
val OroClaro = Color(0xFFF8F1E2)
/** Dorado vivo, solo para la moneda del logo (no para texto). */
val OroLogo = Color(0xFFD9A21B)

// Colores de estado
val Verde = Color(0xFF067647)
val Rojo = Color(0xFFB42318)
val RojoClaro = Color(0xFFFEF3F2)
val Naranja = Color(0xFFB54708)
val Azul = Color(0xFF175CD3)
val Turquesa = Color(0xFF0E7090)

/** Un color por miembro (hasta 10), en el orden en que se unieron. Tonos apagados. */
val ColoresMiembros = listOf(
    Color(0xFF1B3A6B), Color(0xFF0E7090), Color(0xFF8F6410), Color(0xFF6941C6), Color(0xFF067647),
    Color(0xFF9E3A5B), Color(0xFF4E5BA6), Color(0xFF7A5232), Color(0xFF3F6212), Color(0xFF475467),
)

/** Franja del aguayo, de arriba abajo: rojo, maíz, verde, magenta y azul. */
val FranjasAguayo = listOf(Color(0xFFB3261E), Color(0xFFD9A21B), Color(0xFF1E7D52), Color(0xFF9C1F55), Color(0xFF1F5FAD))
