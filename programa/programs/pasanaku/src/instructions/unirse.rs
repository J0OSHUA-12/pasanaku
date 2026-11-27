use anchor_lang::prelude::*;
use anchor_spl::token::{self, Mint, Token, TokenAccount, TransferChecked};

use crate::{
    constants::*,
    error::PasanakuError,
    events::{GrupoActivo, MiembroUnido},
    state::*,
};

#[derive(Accounts)]
pub struct Unirse<'info> {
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

    /// De dónde sale la garantía: tiene que ser una cuenta del mismo token y del propio miembro.
    #[account(
        mut,
        token::mint = mint,
        token::authority = miembro,
    )]
    pub cuenta_miembro: Account<'info, TokenAccount>,

    pub token_program: Program<'info, Token>,
}

pub fn handle_unirse(ctx: Context<Unirse>, nombre: String, turno: Option<u8>) -> Result<()> {
    let miembro_key = ctx.accounts.miembro.key();
    let grupo_key = ctx.accounts.grupo.key();

    // 1. Validar, sin tocar nada todavía.
    let grupo = &ctx.accounts.grupo;
    require!(grupo.estado == Estado::Abierto, PasanakuError::GrupoNoAbierto);
    require!(!grupo.esta_lleno(), PasanakuError::GrupoLleno);
    require!(
        grupo.indice_de(&miembro_key).is_none(),
        PasanakuError::YaEsMiembro
    );

    let nombre = nombre.trim().to_string();
    require!(
        !nombre.is_empty() && nombre.len() <= MAX_NOMBRE,
        PasanakuError::NombreInvalido
    );

    let turno = match grupo.modo {
        Modo::TurnoElegido => {
            let t = turno.ok_or(error!(PasanakuError::TurnoInvalido))?;
            require!(t < grupo.max_miembros, PasanakuError::TurnoInvalido);
            require!(
                grupo.miembros.iter().all(|m| m.turno != t),
                PasanakuError::TurnoOcupado
            );
            t
        }
        Modo::Sorteo => SIN_TURNO,
    };

    // 2. El programa calcula la garantía; el miembro no la elige.
    let garantia = grupo.garantia_requerida(turno)?;

    // 3. Mover la garantía de la cuenta del miembro a la bóveda (firma el miembro).
    let cuentas = TransferChecked {
        from: ctx.accounts.cuenta_miembro.to_account_info(),
        mint: ctx.accounts.mint.to_account_info(),
        to: ctx.accounts.boveda.to_account_info(),
        authority: ctx.accounts.miembro.to_account_info(),
    };
    token::transfer_checked(
        CpiContext::new(Token::id(), cuentas),
        garantia,
        ctx.accounts.mint.decimals,
    )?;

    // 4. Anotarlo en la lista.
    let grupo = &mut ctx.accounts.grupo;
    grupo.miembros.push(Miembro {
        wallet: miembro_key,
        nombre,
        turno,
        garantia,
        deuda: 0,
        pagado: false,
        cobrado: false,
        veces_moroso: 0,
        garantia_retirada: false,
    });
    emit!(MiembroUnido {
        grupo: grupo_key,
        miembro: miembro_key,
        turno,
        garantia,
    });

    // 5. Si con él se llenó, arranca la ronda 0.
    if grupo.esta_lleno() {
        match grupo.modo {
            Modo::TurnoElegido => {
                let ahora = Clock::get()?.unix_timestamp;
                grupo.estado = Estado::Activo;
                grupo.ronda_actual = 0;
                grupo.fin_ronda = ahora
                    .checked_add(grupo.duracion_ronda)
                    .ok_or(error!(PasanakuError::Desbordamiento))?;
                emit!(GrupoActivo {
                    grupo: grupo_key,
                    fin_ronda: grupo.fin_ronda,
                });
            }
            Modo::Sorteo => {
                // Pieza siguiente: el sorteo usará el hash de un slot futuro.
                grupo.estado = Estado::Sorteando;
                grupo.slot_objetivo = Clock::get()?.slot + DISTANCIA_SORTEO;
            }
        }
    }
    Ok(())
}
