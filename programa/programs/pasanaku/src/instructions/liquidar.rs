//! liquidar_ronda: la única rutina que paga el pozo. La usan `aportar` (cuando entra el último aporte)
//! y `cubrir_moroso` (cuando vence la ronda).

use anchor_lang::prelude::*;
use anchor_spl::token::{self, Mint, Token, TokenAccount, TransferChecked};

use crate::{
    constants::*,
    error::PasanakuError,
    events::{GrupoTerminado, MorosoCubierto, PozoPagado},
    state::*,
};

pub fn liquidar_ronda<'info>(
    grupo: &mut Account<'info, Grupo>,
    boveda: &Account<'info, TokenAccount>,
    mint: &Account<'info, Mint>,
    cuenta_beneficiario: &Account<'info, TokenAccount>,
    ahora: i64,
) -> Result<()> {
    let grupo_key = grupo.key();
    let ronda = grupo.ronda_actual;
    let aporte = grupo.aporte;

    // 1. ¿Quién cobra? El que tiene el turno igual a la ronda. La cuenta destino tiene que ser suya:
    //    nadie puede cambiar a quién le llega el pozo.
    let b = grupo
        .indice_beneficiario()
        .ok_or(error!(PasanakuError::BeneficiarioIncorrecto))?;
    let wallet_beneficiario = grupo.miembros[b].wallet;
    require_keys_eq!(
        cuenta_beneficiario.owner,
        wallet_beneficiario,
        PasanakuError::BeneficiarioIncorrecto
    );
    require_keys_eq!(
        cuenta_beneficiario.mint,
        grupo.mint,
        PasanakuError::BeneficiarioIncorrecto
    );

    // 2. Armar el pozo. Quien pagó pone su aporte. Quien no pagó lo pone su garantía.
    //    (La plata ya está en la bóveda: aquí solo cambia la contabilidad.)
    let mut pozo: u64 = 0;
    let mut faltante_ronda: u64 = 0;
    for i in 0..grupo.miembros.len() {
        if grupo.miembros[i].pagado {
            pozo = sumar(pozo, aporte)?;
            continue;
        }
        if i == b {
            // El que cobra y no pagó solo deja de recibir su propia parte.
            continue;
        }
        let m = &mut grupo.miembros[i];
        let cubierto = m.garantia.min(aporte);
        m.garantia -= cubierto;
        if !m.cobrado {
            // Usó garantía antes de cobrar: se le descontará de su pozo para reponerla.
            m.deuda = sumar(m.deuda, cubierto)?;
        }
        m.veces_moroso = m.veces_moroso.saturating_add(1);
        let falta = aporte - cubierto;
        let wallet_moroso = m.wallet;
        pozo = sumar(pozo, cubierto)?;
        faltante_ronda = sumar(faltante_ronda, falta)?;
        emit!(MorosoCubierto {
            grupo: grupo_key,
            miembro: wallet_moroso,
            ronda,
            cubierto,
            faltante: falta,
        });
    }
    grupo.faltante = sumar(grupo.faltante, faltante_ronda)?;

    // 3. Regla del descuento: si el que cobra usó garantía antes de su turno, se le descuenta
    //    del pozo y vuelve a su garantía.
    let descuento = grupo.miembros[b].deuda.min(pozo);
    let pago = pozo - descuento;
    {
        let mb = &mut grupo.miembros[b];
        mb.deuda -= descuento;
        mb.garantia = sumar(mb.garantia, descuento)?;
        mb.cobrado = true;
    }

    // 4. Pagar desde la bóveda. Firma la PDA del grupo con sus semillas: solo este programa puede.
    if pago > 0 {
        let creador = grupo.creador;
        let id_bytes = grupo.id.to_le_bytes();
        let bump = [grupo.bump];
        let semillas: &[&[&[u8]]] = &[&[SEMILLA_GRUPO, creador.as_ref(), &id_bytes, &bump]];
        let cuentas = TransferChecked {
            from: boveda.to_account_info(),
            mint: mint.to_account_info(),
            to: cuenta_beneficiario.to_account_info(),
            authority: grupo.to_account_info(),
        };
        token::transfer_checked(
            CpiContext::new_with_signer(Token::id(), cuentas, semillas),
            pago,
            mint.decimals,
        )?;
    }
    emit!(PozoPagado {
        grupo: grupo_key,
        beneficiario: wallet_beneficiario,
        ronda,
        monto: pago,
        descuento,
    });

    // 5. Pasar a la ronda siguiente, o terminar.
    for m in grupo.miembros.iter_mut() {
        m.pagado = false;
    }
    let siguiente = ronda + 1;
    grupo.ronda_actual = siguiente;
    if siguiente as usize >= grupo.miembros.len() {
        grupo.estado = Estado::Terminado;
        grupo.fin_ronda = 0;
        emit!(GrupoTerminado { grupo: grupo_key });
    } else {
        grupo.fin_ronda = ahora
            .checked_add(grupo.duracion_ronda)
            .ok_or(error!(PasanakuError::Desbordamiento))?;
    }
    Ok(())
}

/// Paga `monto` desde la bóveda a `destino`. Firma la PDA del grupo: solo este programa puede.
/// La usan retirar_garantia y salir.
pub fn pagar_desde_boveda<'info>(
    grupo: &Account<'info, Grupo>,
    boveda: &Account<'info, TokenAccount>,
    mint: &Account<'info, Mint>,
    destino: &Account<'info, TokenAccount>,
    monto: u64,
) -> Result<()> {
    if monto == 0 {
        return Ok(());
    }
    let creador = grupo.creador;
    let id_bytes = grupo.id.to_le_bytes();
    let bump = [grupo.bump];
    let semillas: &[&[&[u8]]] = &[&[SEMILLA_GRUPO, creador.as_ref(), &id_bytes, &bump]];
    let cuentas = TransferChecked {
        from: boveda.to_account_info(),
        mint: mint.to_account_info(),
        to: destino.to_account_info(),
        authority: grupo.to_account_info(),
    };
    token::transfer_checked(
        CpiContext::new_with_signer(Token::id(), cuentas, semillas),
        monto,
        mint.decimals,
    )
}
