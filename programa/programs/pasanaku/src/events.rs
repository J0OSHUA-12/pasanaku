//! Eventos: avisos que el programa deja en el registro de cada transacción.
//! La app y el backend los leen para anunciar con voz lo que pasó.

use anchor_lang::prelude::*;

use crate::state::Modo;

#[event]
pub struct GrupoCreado {
    pub grupo: Pubkey,
    pub creador: Pubkey,
    pub aporte: u64,
    pub max_miembros: u8,
    pub modo: Modo,
    /// Tope de la garantía en cuotas (0 = completa).
    pub garantia_rondas: u8,
}

#[event]
pub struct MiembroUnido {
    pub grupo: Pubkey,
    pub miembro: Pubkey,
    pub turno: u8,
    pub garantia: u64,
}

#[event]
pub struct GrupoActivo {
    pub grupo: Pubkey,
    pub fin_ronda: i64,
}

#[event]
pub struct AporteRecibido {
    pub grupo: Pubkey,
    pub miembro: Pubkey,
    pub ronda: u8,
    pub faltan: u8,
}

#[event]
pub struct MorosoCubierto {
    pub grupo: Pubkey,
    pub miembro: Pubkey,
    pub ronda: u8,
    /// Lo que puso la garantía.
    pub cubierto: u64,
    /// Lo que no alcanzó a cubrir la garantía (caso extremo; normalmente 0).
    pub faltante: u64,
}

#[event]
pub struct PozoPagado {
    pub grupo: Pubkey,
    pub beneficiario: Pubkey,
    pub ronda: u8,
    /// Lo que recibió el beneficiario.
    pub monto: u64,
    /// Lo que se le descontó para reponer la garantía que usó antes de cobrar.
    pub descuento: u64,
}

#[event]
pub struct GrupoTerminado {
    pub grupo: Pubkey,
}

/// Se sortearon los turnos con el hash de `slot`. Cualquiera puede repetir el cálculo y verificarlo.
#[event]
pub struct TurnosSorteados {
    pub grupo: Pubkey,
    pub slot: u64,
    pub hash: [u8; 32],
    /// Turno de cada miembro, en el orden en que se unieron.
    pub turnos: Vec<u8>,
    pub fin_ronda: i64,
}

/// El slot del sorteo ya salió de la ventana de SlotHashes: se eligió uno nuevo.
#[event]
pub struct SorteoReprogramado {
    pub grupo: Pubkey,
    pub slot_objetivo: u64,
}

#[event]
pub struct GarantiaRetirada {
    pub grupo: Pubkey,
    pub miembro: Pubkey,
    pub monto: u64,
}

#[event]
pub struct MiembroSalio {
    pub grupo: Pubkey,
    pub miembro: Pubkey,
    pub garantia: u64,
}
