use anchor_lang::prelude::*;
use anchor_spl::token::{Mint, Token, TokenAccount};

use crate::{constants::*, error::PasanakuError, events::GrupoCreado, state::*};

#[derive(Accounts)]
#[instruction(id: u64)]
pub struct CrearGrupo<'info> {
    /// Quien crea el grupo paga el espacio de las cuentas. No recibe ningún poder especial.
    #[account(mut)]
    pub creador: Signer<'info>,

    /// La cuenta del grupo: una PDA con semillas ["grupo", creador, id].
    #[account(
        init,
        payer = creador,
        space = 8 + Grupo::INIT_SPACE,
        seeds = [SEMILLA_GRUPO, creador.key().as_ref(), &id.to_le_bytes()],
        bump
    )]
    pub grupo: Account<'info, Grupo>,

    /// Token en el que se aporta (pUSDC en Devnet). Solo el programa Token clásico.
    pub mint: Account<'info, Mint>,

    /// La bóveda: cuenta de tokens cuya dueña es la PDA del grupo. Nadie tiene su llave.
    #[account(
        init,
        payer = creador,
        seeds = [SEMILLA_BOVEDA, grupo.key().as_ref()],
        bump,
        token::mint = mint,
        token::authority = grupo,
    )]
    pub boveda: Account<'info, TokenAccount>,

    pub token_program: Program<'info, Token>,
    pub system_program: Program<'info, System>,
}

pub fn handle_crear_grupo(
    ctx: Context<CrearGrupo>,
    id: u64,
    aporte: u64,
    max_miembros: u8,
    duracion_ronda: i64,
    modo: Modo,
    garantia_rondas: u8,
) -> Result<()> {
    require!(
        (MIN_MIEMBROS..=MAX_MIEMBROS).contains(&max_miembros),
        PasanakuError::ParametrosInvalidos
    );
    require!(aporte > 0, PasanakuError::ParametrosInvalidos);
    // 0 = garantía completa; con tope, de 1 a n−1 cuotas (n−1 ya es la garantía completa).
    require!(
        garantia_rondas < max_miembros,
        PasanakuError::ParametrosInvalidos
    );
    require!(
        (DURACION_MIN..=DURACION_MAX).contains(&duracion_ronda),
        PasanakuError::ParametrosInvalidos
    );
    // El pozo (aporte × miembros) es el número más grande que manejamos: tiene que caber.
    require!(
        aporte.checked_mul(max_miembros as u64).is_some(),
        PasanakuError::Desbordamiento
    );

    let grupo = &mut ctx.accounts.grupo;
    grupo.creador = ctx.accounts.creador.key();
    grupo.id = id;
    grupo.mint = ctx.accounts.mint.key();
    grupo.aporte = aporte;
    grupo.max_miembros = max_miembros;
    grupo.modo = modo;
    grupo.estado = Estado::Abierto;
    grupo.duracion_ronda = duracion_ronda;
    grupo.ronda_actual = 0;
    grupo.fin_ronda = 0;
    grupo.slot_objetivo = 0;
    grupo.sorteo_slot = 0;
    grupo.sorteo_hash = [0; 32];
    grupo.faltante = 0;
    grupo.bump = ctx.bumps.grupo;
    grupo.bump_boveda = ctx.bumps.boveda;
    grupo.miembros = Vec::new();
    grupo.garantia_rondas = garantia_rondas;

    emit!(GrupoCreado {
        grupo: grupo.key(),
        creador: grupo.creador,
        aporte,
        max_miembros,
        modo,
        garantia_rondas,
    });
    Ok(())
}
