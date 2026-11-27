use anchor_lang::prelude::*;
use anchor_spl::token::{self, Mint, Token, TokenAccount, TransferChecked};

use crate::{
    constants::*, error::PasanakuError, events::AporteRecibido, instructions::liquidar, state::*,
};

#[derive(Accounts)]
pub struct Aportar<'info> {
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

    /// Cuenta de tokens del que cobra esta ronda. Se pasa siempre, por si este aporte es el último.
    /// El programa revisa que sea del beneficiario guardado en el grupo.
    /// Puede ser la misma que `cuenta_miembro` cuando paga el que cobra: por eso lleva `dup`.
    #[account(
        mut,
        dup,
        token::mint = mint,
    )]
    pub cuenta_beneficiario: Account<'info, TokenAccount>,

    pub token_program: Program<'info, Token>,
}

pub fn handle_aportar(ctx: Context<Aportar>, ronda: u8) -> Result<()> {
    let miembro_key = ctx.accounts.miembro.key();
    let grupo_key = ctx.accounts.grupo.key();

    // 1. Validar.
    let grupo = &ctx.accounts.grupo;
    require!(grupo.estado == Estado::Activo, PasanakuError::GrupoNoActivo);
    // Pedir la ronda evita que una transacción vieja pague la ronda siguiente sin querer.
    require!(grupo.ronda_actual == ronda, PasanakuError::RondaIncorrecta);
    let idx = grupo
        .indice_de(&miembro_key)
        .ok_or(error!(PasanakuError::NoEsMiembro))?;
    require!(!grupo.miembros[idx].pagado, PasanakuError::YaPagaste);
    let aporte = grupo.aporte;

    // 2. Mover el aporte a la bóveda.
    let cuentas = TransferChecked {
        from: ctx.accounts.cuenta_miembro.to_account_info(),
        mint: ctx.accounts.mint.to_account_info(),
        to: ctx.accounts.boveda.to_account_info(),
        authority: ctx.accounts.miembro.to_account_info(),
    };
    token::transfer_checked(
        CpiContext::new(Token::id(), cuentas),
        aporte,
        ctx.accounts.mint.decimals,
    )?;

    // 3. Marcarlo como pagado. Solo cuenta lo que Solana confirma: una captura no vale nada.
    let grupo = &mut ctx.accounts.grupo;
    grupo.miembros[idx].pagado = true;
    let faltan = grupo.faltan_pagar();
    emit!(AporteRecibido {
        grupo: grupo_key,
        miembro: miembro_key,
        ronda,
        faltan,
    });

    // 4. Si era el último, se paga el pozo en esta misma transacción.
    if faltan == 0 {
        let ahora = Clock::get()?.unix_timestamp;
        liquidar::liquidar_ronda(
            &mut ctx.accounts.grupo,
            &ctx.accounts.boveda,
            &ctx.accounts.mint,
            &ctx.accounts.cuenta_beneficiario,
            ahora,
        )?;
    }
    Ok(())
}
