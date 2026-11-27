use anchor_lang::prelude::*;

use crate::error::PasanakuError;

/// Cómo se reparten los turnos de cobro.
#[derive(AnchorSerialize, AnchorDeserialize, Clone, Copy, PartialEq, Eq, InitSpace, Debug)]
pub enum Modo {
    /// Cada uno elige un turno libre al unirse.
    TurnoElegido,
    /// Los turnos se sortean al llenarse el grupo (instrucción `sortear`).
    Sorteo,
}

#[derive(AnchorSerialize, AnchorDeserialize, Clone, Copy, PartialEq, Eq, InitSpace, Debug)]
pub enum Estado {
    /// Esperando miembros.
    Abierto,
    /// Lleno y esperando el sorteo (solo en modo Sorteo).
    Sorteando,
    /// Corriendo rondas.
    Activo,
    /// Ya cobraron todos.
    Terminado,
}

/// Turno de quien todavía no tiene uno (modo Sorteo antes de sortear).
pub const SIN_TURNO: u8 = u8::MAX;

#[derive(AnchorSerialize, AnchorDeserialize, Clone, PartialEq, Eq, InitSpace, Debug)]
pub struct Miembro {
    pub wallet: Pubkey,
    #[max_len(20)]
    pub nombre: String,
    /// Ronda en la que cobra, contando desde 0.
    pub turno: u8,
    /// Garantía que sigue en la bóveda a su nombre.
    pub garantia: u64,
    /// Garantía que usó ANTES de cobrar. Se descuenta de su pozo para reponerla.
    pub deuda: u64,
    /// Pagó la ronda actual.
    pub pagado: bool,
    /// Ya cobró su pozo.
    pub cobrado: bool,
    pub veces_moroso: u8,
    /// Ya retiró su garantía al terminar el grupo.
    pub garantia_retirada: bool,
}

/// Todo el pasanaku vive en esta cuenta. Con 5 miembros como máximo, cabe en una sola.
#[account]
#[derive(InitSpace)]
pub struct Grupo {
    pub creador: Pubkey,
    pub id: u64,
    /// Token en el que se aporta (pUSDC en Devnet).
    pub mint: Pubkey,
    /// Aporte por ronda, en unidades mínimas del token (1 pUSDC = 1_000_000).
    pub aporte: u64,
    pub max_miembros: u8,
    pub modo: Modo,
    pub estado: Estado,
    /// Segundos que dura cada ronda.
    pub duracion_ronda: i64,
    /// Ronda actual, contando desde 0. Cobra el miembro con ese turno.
    pub ronda_actual: u8,
    /// Momento (unix, segundos) en que vence la ronda actual.
    pub fin_ronda: i64,
    /// Modo Sorteo: el sorteo usa el hash del primer slot que exista desde aquí en adelante.
    pub slot_objetivo: u64,
    /// Slot cuyo hash se usó en el sorteo (0 si no hubo sorteo). Cualquiera puede verificarlo.
    pub sorteo_slot: u64,
    /// Hash de ese slot.
    pub sorteo_hash: [u8; 32],
    /// Suma de lo que las garantías no alcanzaron a cubrir (caso extremo; normalmente 0).
    pub faltante: u64,
    pub bump: u8,
    pub bump_boveda: u8,
    #[max_len(5)]
    pub miembros: Vec<Miembro>,
}

impl Grupo {
    /// Garantía que deposita quien entra con este turno.
    /// - Turno elegido: máx(i, n−1−i) × aporte. Cubre lo que puede fallar antes de cobrar (i rondas)
    ///   y lo que todavía debe después de cobrar (n−1−i rondas).
    /// - Sorteo: (n−1) × aporte, porque nadie sabe su turno al entrar.
    pub fn garantia_requerida(&self, turno: u8) -> Result<u64> {
        let n = self.max_miembros as u64;
        let veces = match self.modo {
            Modo::Sorteo => n - 1,
            Modo::TurnoElegido => {
                let i = turno as u64;
                core::cmp::max(i, n - 1 - i)
            }
        };
        self.aporte
            .checked_mul(veces)
            .ok_or(error!(PasanakuError::Desbordamiento))
    }

    pub fn indice_de(&self, wallet: &Pubkey) -> Option<usize> {
        self.miembros.iter().position(|m| m.wallet == *wallet)
    }

    /// Quién cobra en la ronda actual.
    pub fn indice_beneficiario(&self) -> Option<usize> {
        self.miembros
            .iter()
            .position(|m| m.turno == self.ronda_actual)
    }

    pub fn esta_lleno(&self) -> bool {
        self.miembros.len() >= self.max_miembros as usize
    }

    pub fn faltan_pagar(&self) -> u8 {
        self.miembros.iter().filter(|m| !m.pagado).count() as u8
    }
}

/// Mezcla los turnos 0..n con Fisher-Yates usando la semilla del sorteo.
/// Cada paso usa su propio trozo de 8 bytes de la semilla (con 5 miembros hacen falta 4 pasos;
/// la semilla tiene 32 bytes = 4 trozos). Devuelve el turno de cada miembro, en el orden en que se unieron.
pub fn sortear_turnos(semilla: &[u8; 32], n: usize) -> Vec<u8> {
    let mut turnos: Vec<u8> = (0..n as u8).collect();
    for (paso, i) in (1..n).rev().enumerate() {
        let k = (paso % 4) * 8;
        let azar = u64::from_le_bytes(semilla[k..k + 8].try_into().unwrap());
        let j = (azar % (i as u64 + 1)) as usize;
        turnos.swap(i, j);
    }
    turnos
}

/// Suma que falla con un error en vez de dar la vuelta.
pub fn sumar(a: u64, b: u64) -> Result<u64> {
    a.checked_add(b)
        .ok_or(error!(PasanakuError::Desbordamiento))
}
