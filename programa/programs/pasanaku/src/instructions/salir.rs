//! salir: mientras el grupo no se llena, cualquiera puede arrepentirse y llevarse su garantía.
//! Una vez lleno (o sorteado) ya no: los demás cuentan con él.

use anchor_lang::prelude::*;
use anchor_spl::token::{Mint, Token, TokenAccount};

use crate::{
    constants::*, error::PasanakuError, events::MiembroSalio, instructions::liquidar, state::*,
};

#[derive(Accounts)]
pub struct Salir<'info> {
    pub miembro: Signer<'info>,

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

    #[account(
        mut,
        token::mint = mint,
        token::authority = miembro,
    )]
    pub cuenta_miembro: Account<'info, TokenAccount>,

    pub token_program: Program<'info, Token>,
}

pub fn handle_salir(ctx: Context<Salir>) -> Result<()> {
    let miembro_key = ctx.accounts.miembro.key();
    let grupo = &ctx.accounts.grupo;
    require!(grupo.estado == Estado::Abierto, PasanakuError::NoSePuedeSalir);
    let idx = grupo
        .indice_de(&miembro_key)
        .ok_or(error!(PasanakuError::NoEsMiembro))?;
    let garantia = grupo.miembros[idx].garantia;

    liquidar::pagar_desde_boveda(
        &ctx.accounts.grupo,
        &ctx.accounts.boveda,
        &ctx.accounts.mint,
        &ctx.accounts.cuenta_miembro,
        garantia,
    )?;

    // Su turno (si lo eligió) queda libre para otro.
    let grupo = &mut ctx.accounts.grupo;
    grupo.miembros.remove(idx);
    emit!(MiembroSalio {
        grupo: grupo.key(),
        miembro: miembro_key,
        garantia,
    });
    Ok(())
}
