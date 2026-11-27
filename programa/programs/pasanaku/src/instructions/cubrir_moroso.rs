use anchor_lang::prelude::*;
use anchor_spl::token::{Mint, Token, TokenAccount};

use crate::{constants::*, error::PasanakuError, instructions::liquidar, state::*};

#[derive(Accounts)]
pub struct CubrirMoroso<'info> {
    /// Cualquiera puede llamarla (por ejemplo, el que cobra). Solo paga la comisión de red.
    pub llamador: Signer<'info>,

    #[account(
        mut,
        seeds = [SEMILLA_GRUPO, grupo.creador.as_ref(), &grupo.id.to_le_bytes()],
        bump = grupo.bump,
        has_one = mint,
    )]
    pub grupo: Account<'info, Grupo>,

    pub mint: Account<'info, Mint>,

    #[account(
        mut,
        seeds = [SEMILLA_BOVEDA, grupo.key().as_ref()],
        bump = grupo.bump_boveda,
    )]
    pub boveda: Account<'info, TokenAccount>,

    /// Cuenta de tokens del que cobra esta ronda; el programa revisa que sea suya.
    #[account(
        mut,
        token::mint = mint,
    )]
    pub cuenta_beneficiario: Account<'info, TokenAccount>,

    pub token_program: Program<'info, Token>,
}

pub fn handle_cubrir_moroso(ctx: Context<CubrirMoroso>, ronda: u8) -> Result<()> {
    let grupo = &ctx.accounts.grupo;
    require!(grupo.estado == Estado::Activo, PasanakuError::GrupoNoActivo);
    require!(grupo.ronda_actual == ronda, PasanakuError::RondaIncorrecta);
    let ahora = Clock::get()?.unix_timestamp;
    require!(ahora >= grupo.fin_ronda, PasanakuError::RondaNoVencida);

    // La liquidación usa la garantía de cada uno que no pagó y paga el pozo.
    liquidar::liquidar_ronda(
        &mut ctx.accounts.grupo,
        &ctx.accounts.boveda,
        &ctx.accounts.mint,
        &ctx.accounts.cuenta_beneficiario,
        ahora,
    )
}
