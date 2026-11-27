//! retirar_garantia: cuando el grupo terminó, cada uno se lleva lo que quedó de su garantía.
//! Al moroso le queda menos, porque su garantía pagó lo que debía.

use anchor_lang::prelude::*;
use anchor_spl::token::{Mint, Token, TokenAccount};

use crate::{
    constants::*, error::PasanakuError, events::GarantiaRetirada, instructions::liquidar, state::*,
};

#[derive(Accounts)]
pub struct RetirarGarantia<'info> {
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

    /// La garantía vuelve a una cuenta del mismo miembro, nunca a otra.
    #[account(
        mut,
        token::mint = mint,
        token::authority = miembro,
    )]
    pub cuenta_miembro: Account<'info, TokenAccount>,

    pub token_program: Program<'info, Token>,
}

pub fn handle_retirar_garantia(ctx: Context<RetirarGarantia>) -> Result<()> {
    let miembro_key = ctx.accounts.miembro.key();
    let grupo = &ctx.accounts.grupo;
    require!(grupo.estado == Estado::Terminado, PasanakuError::GrupoNoTerminado);
    let idx = grupo
        .indice_de(&miembro_key)
        .ok_or(error!(PasanakuError::NoEsMiembro))?;
    require!(
        !grupo.miembros[idx].garantia_retirada,
        PasanakuError::GarantiaYaRetirada
    );
    let monto = grupo.miembros[idx].garantia;

    liquidar::pagar_desde_boveda(
        &ctx.accounts.grupo,
        &ctx.accounts.boveda,
        &ctx.accounts.mint,
        &ctx.accounts.cuenta_miembro,
        monto,
    )?;

    let grupo = &mut ctx.accounts.grupo;
    grupo.miembros[idx].garantia = 0;
    grupo.miembros[idx].garantia_retirada = true;
    emit!(GarantiaRetirada {
        grupo: grupo.key(),
        miembro: miembro_key,
        monto,
    });
    Ok(())
}
