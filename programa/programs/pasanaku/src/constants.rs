use anchor_lang::prelude::*;

/// Semilla de la cuenta Grupo: ["grupo", creador, id].
#[constant]
pub const SEMILLA_GRUPO: &[u8] = b"grupo";

/// Semilla de la bóveda de tokens: ["boveda", grupo].
#[constant]
pub const SEMILLA_BOVEDA: &[u8] = b"boveda";

#[constant]
pub const MIN_MIEMBROS: u8 = 2;

#[constant]
pub const MAX_MIEMBROS: u8 = 5;

/// Largo máximo del nombre, en bytes (una letra con tilde ocupa 2).
pub const MAX_NOMBRE: usize = 20;

/// Duración mínima de una ronda, en segundos (corta para poder probar en Devnet).
#[constant]
pub const DURACION_MIN: i64 = 10;

/// Duración máxima de una ronda: 31 días.
#[constant]
pub const DURACION_MAX: i64 = 31 * 24 * 60 * 60;
