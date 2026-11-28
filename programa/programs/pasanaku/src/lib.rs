//! Pasanaku antifraude: el pasanaku de siempre, pero nadie puede irse con la plata
//! ni mentir que pagó.
//!
//! La plata (garantías y aportes) vive en una bóveda cuya dueña es la cuenta del grupo,
//! una PDA del programa. Ninguna persona tiene llave para sacarla: solo las reglas de abajo.

pub mod constants;
pub mod error;
pub mod events;
pub mod instructions;
pub mod state;

use anchor_lang::prelude::*;

pub use constants::*;
pub use instructions::*;
pub use state::*;

declare_id!("2h2b7htabcFbx2UkK1YQjbFWXBh4nydmZPhRYfFh8brL");

#[program]
pub mod pasanaku {
    use super::*;

    /// Crea el grupo y su bóveda. El creador no recibe ningún poder especial.
    /// `garantia_rondas`: 0 = garantía completa; k = cada uno deja como máximo k cuotas.
    pub fn crear_grupo(
        ctx: Context<CrearGrupo>,
        id: u64,
        aporte: u64,
        max_miembros: u8,
        duracion_ronda: i64,
        modo: Modo,
        garantia_rondas: u8,
    ) -> Result<()> {
        instructions::crear_grupo::handle_crear_grupo(
            ctx,
            id,
            aporte,
            max_miembros,
            duracion_ronda,
            modo,
            garantia_rondas,
        )
    }

    /// Entra al grupo en un turno libre y deposita la garantía que calcula el programa.
    pub fn unirse(ctx: Context<Unirse>, nombre: String, turno: Option<u8>) -> Result<()> {
        instructions::unirse::handle_unirse(ctx, nombre, turno)
    }

    /// Paga el aporte de la ronda. Si es el último que faltaba, paga el pozo en la misma transacción.
    pub fn aportar(ctx: Context<Aportar>, ronda: u8) -> Result<()> {
        instructions::aportar::handle_aportar(ctx, ronda)
    }

    /// Cuando vence la ronda, cualquiera puede llamarla: la garantía de cada moroso cubre su aporte
    /// y se paga el pozo.
    pub fn cubrir_moroso(ctx: Context<CubrirMoroso>, ronda: u8) -> Result<()> {
        instructions::cubrir_moroso::handle_cubrir_moroso(ctx, ronda)
    }

    /// Modo Sorteo: cuando el grupo se llenó y pasó el slot del sorteo, reparte los turnos al azar.
    /// Cualquiera puede llamarla; el resultado no depende de quién ni de cuándo.
    pub fn sortear(ctx: Context<Sortear>) -> Result<()> {
        instructions::sortear::handle_sortear(ctx)
    }

    /// Cuando el grupo terminó, cada uno se lleva lo que quedó de su garantía.
    pub fn retirar_garantia(ctx: Context<RetirarGarantia>) -> Result<()> {
        instructions::retirar_garantia::handle_retirar_garantia(ctx)
    }

    /// Mientras el grupo está abierto, un miembro puede salir y llevarse su garantía.
    pub fn salir(ctx: Context<Salir>) -> Result<()> {
        instructions::salir::handle_salir(ctx)
    }
}
