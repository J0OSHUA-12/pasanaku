//! sortear: reparte los turnos al azar cuando el grupo (modo Sorteo) se llena.
//!
//! De dónde sale el azar: del hash de un slot que no existía cuando se llenó el grupo.
//! Al llenarse, `unirse` guarda `slot_objetivo` = slot actual + DISTANCIA_SORTEO.
//! Aquí se toma el hash del PRIMER slot que exista desde `slot_objetivo` en adelante
//! (puede haber slots saltados). La regla es fija: quien llama no puede elegir otro slot.
//! La sysvar SlotHashes guarda los últimos 512 slots (unos 3 minutos). Si el slot ya salió
//! de esa ventana, no se puede saber cuál era el primero: el sorteo se reprograma.

use anchor_lang::prelude::*;

use crate::{
    constants::*,
    error::PasanakuError,
    events::{SorteoReprogramado, TurnosSorteados},
    state::*,
};

/// Cada entrada de SlotHashes: slot (u64) + hash (32 bytes).
const ENTRADA: usize = 8 + 32;

#[derive(Accounts)]
pub struct Sortear<'info> {
    /// Cualquiera puede llamarla: el resultado no depende de quién ni de cuándo.
    pub llamador: Signer<'info>,

    #[account(
        mut,
        seeds = [SEMILLA_GRUPO, grupo.creador.as_ref(), &grupo.id.to_le_bytes()],
        bump = grupo.bump,
    )]
    pub grupo: Account<'info, Grupo>,

    /// CHECK: `address` garantiza que es la sysvar SlotHashes. Se lee a mano porque es demasiado
    /// grande para deserializarla entera.
    #[account(address = SYSVAR_SLOT_HASHES)]
    pub slot_hashes: UncheckedAccount<'info>,
}

pub fn handle_sortear(ctx: Context<Sortear>) -> Result<()> {
    let grupo_key = ctx.accounts.grupo.key();
    let grupo = &ctx.accounts.grupo;
    require!(
        grupo.modo == Modo::Sorteo && grupo.estado == Estado::Sorteando,
        PasanakuError::NoHaySorteo
    );
    let objetivo = grupo.slot_objetivo;

    // 1. Buscar en SlotHashes el primer slot >= objetivo. Las entradas van del más nuevo al más viejo.
    let (elegido, ventana_cubre) = {
        let datos = ctx.accounts.slot_hashes.try_borrow_data()?;
        let largo = if datos.len() >= 8 {
            u64::from_le_bytes(datos[0..8].try_into().unwrap()) as usize
        } else {
            0
        };
        let largo = largo.min(datos.len().saturating_sub(8) / ENTRADA);
        let mut elegido: Option<(u64, [u8; 32])> = None;
        // La ventana cubre el objetivo si vemos el objetivo o algún slot anterior a él.
        let mut ventana_cubre = false;
        for k in 0..largo {
            let o = 8 + k * ENTRADA;
            let slot = u64::from_le_bytes(datos[o..o + 8].try_into().unwrap());
            if slot < objetivo {
                ventana_cubre = true;
                break;
            }
            let mut hash = [0u8; 32];
            hash.copy_from_slice(&datos[o + 8..o + ENTRADA]);
            elegido = Some((slot, hash));
            if slot == objetivo {
                ventana_cubre = true;
                break;
            }
        }
        (elegido, ventana_cubre)
    };

    // 2. Si el slot objetivo todavía no existe, hay que esperar.
    let (slot, hash) = elegido.ok_or(error!(PasanakuError::SorteoTemprano))?;

    let reloj = Clock::get()?;
    let grupo = &mut ctx.accounts.grupo;

    // 3. Si el objetivo ya salió de la ventana, no sabemos cuál fue el primer slot: se reprograma.
    if !ventana_cubre {
        grupo.slot_objetivo = reloj
            .slot
            .checked_add(DISTANCIA_SORTEO)
            .ok_or(error!(PasanakuError::Desbordamiento))?;
        emit!(SorteoReprogramado {
            grupo: grupo_key,
            slot_objetivo: grupo.slot_objetivo,
        });
        return Ok(());
    }

    // 4. Semilla = hash del slot XOR dirección del grupo (dos grupos con el mismo slot no salen iguales).
    let mut semilla = hash;
    for (s, g) in semilla.iter_mut().zip(grupo_key.to_bytes().iter()) {
        *s ^= g;
    }
    let turnos = sortear_turnos(&semilla, grupo.miembros.len());
    for (m, t) in grupo.miembros.iter_mut().zip(turnos.iter()) {
        m.turno = *t;
    }

    // 5. Arranca la ronda 0.
    grupo.sorteo_slot = slot;
    grupo.sorteo_hash = hash;
    grupo.estado = Estado::Activo;
    grupo.ronda_actual = 0;
    grupo.fin_ronda = reloj
        .unix_timestamp
        .checked_add(grupo.duracion_ronda)
        .ok_or(error!(PasanakuError::Desbordamiento))?;
    emit!(TurnosSorteados {
        grupo: grupo_key,
        slot,
        hash,
        turnos,
        fin_ronda: grupo.fin_ronda,
    });
    Ok(())
}
