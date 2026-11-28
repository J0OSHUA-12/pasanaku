package com.codealchemist.pasanaku.ui.theme

import androidx.compose.ui.graphics.Color

// Paleta "cuaderno de mercado": papel crema, tinta azul noche y los colores planos del aguayo.
// Sin degradados ni brillos. Todos los textos sobre Papel/Hoja cumplen contraste 4.5:1.

val Papel = Color(0xFFF5F0E1)
val Hoja = Color(0xFFFFFBF2)
val Renglon = Color(0xFFE6DDC8)

val Tinta = Color(0xFF1E2235)
val TintaSuave = Color(0xFF575C70)

/** Botón principal: amarillo maíz con texto en tinta. */
val Maiz = Color(0xFFF4B728)
val MaizClaro = Color(0xFFFCE7A8)

// Colores del aguayo
val Rojo = Color(0xFFC8323F)
val Magenta = Color(0xFFB5245F)
val Naranja = Color(0xFFDD6519)
val Verde = Color(0xFF1E7D52)
val Azul = Color(0xFF1F5FAD)
val Turquesa = Color(0xFF13807F)
val Morado = Color(0xFF6A3FA0)
val Oliva = Color(0xFF6B7B3C)
val Rosa = Color(0xFFD2577F)
val Cafe = Color(0xFF8A5A2B)

/** Un color por miembro (hasta 10), en el orden en que se unieron. */
val ColoresAguayo = listOf(Magenta, Naranja, Verde, Azul, Maiz, Rojo, Turquesa, Morado, Rosa, Oliva)

/** Franjas del aguayo, de arriba abajo. */
val FranjasAguayo = listOf(Rojo, Naranja, Maiz, Verde, Azul, Magenta)
