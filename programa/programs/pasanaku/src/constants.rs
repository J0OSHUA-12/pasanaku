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
pub const MAX_MIEMBROS: u8 = 10;

/// Largo máximo del nombre, en bytes (una letra con tilde ocupa 2).
pub const MAX_NOMBRE: usize = 20;

/// Duración mínima de una ronda, en segundos (corta para poder probar en Devnet).
#[constant]
pub const DURACION_MIN: i64 = 10;

/// El sorteo usa el hash de un slot que todavía no existe cuando se llena el grupo:
/// slot de llenado + esta distancia (unos 4 segundos). Así nadie conoce el resultado de antemano.
#[constant]
pub const DISTANCIA_SORTEO: u64 = 10;

/// Duración máxima de una ronda: 31 días.
#[constant]
pub const DURACION_MAX: i64 = 31 * 24 * 60 * 60;

/// Dirección de la sysvar SlotHashes (es la misma en todas las redes).
/// En Anchor 1.2.2, anchor_lang no la re-exporta.
pub const SYSVAR_SLOT_HASHES: Pubkey =
    Pubkey::from_str_const("SysvarS1otHashes111111111111111111111111111");
