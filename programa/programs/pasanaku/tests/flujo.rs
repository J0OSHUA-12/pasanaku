//! Pruebas del núcleo del programa con LiteSVM (una Solana en memoria, sin validador).
//! Correr con: anchor build && cargo test

use {
    anchor_lang::{
        prelude::{Clock, Pubkey},
        solana_program::{
            instruction::{AccountMeta, Instruction},
            system_program,
        },
        AccountDeserialize, InstructionData, ToAccountMetas,
    },
    litesvm::LiteSVM,
    pasanaku::{
        error::PasanakuError,
        state::{Estado, Grupo, Modo},
    },
    solana_keypair::Keypair,
    solana_message::{Message, VersionedMessage},
    solana_signer::Signer,
    solana_transaction::versioned::VersionedTransaction,
};

const TOKEN: Pubkey = anchor_spl::token::ID;
/// 1 pUSDC (6 decimales).
const UNO: u64 = 1_000_000;
const DURACION: i64 = 60;

// ---------- Ayudas generales ----------

fn enviar(
    svm: &mut LiteSVM,
    ixs: &[Instruction],
    pagador: &Keypair,
    firmantes: &[&Keypair],
) -> Result<(), String> {
    svm.expire_blockhash();
    let bh = svm.latest_blockhash();
    let msg = Message::new_with_blockhash(ixs, Some(&pagador.pubkey()), &bh);
    let mut todos: Vec<&Keypair> = vec![pagador];
    for f in firmantes {
        if f.pubkey() != pagador.pubkey() {
            todos.push(f);
        }
    }
    let tx = VersionedTransaction::try_new(VersionedMessage::Legacy(msg), &todos[..])
        .map_err(|e| e.to_string())?;
    svm.send_transaction(tx)
        .map(|_| ())
        .map_err(|e| format!("{:?}", e.err))
}

/// Texto que aparece en el error cuando el programa falla con `e`.
fn codigo(e: PasanakuError) -> String {
    format!("Custom({})", e as u32 + 6000)
}

fn espera_error(r: Result<(), String>, e: PasanakuError) {
    let esperado = codigo(e);
    match r {
        Ok(()) => panic!("se esperaba el error {esperado}, pero la transacción pasó"),
        Err(msg) => assert!(
            msg.contains(&esperado),
            "se esperaba {esperado}, llegó: {msg}"
        ),
    }
}

fn crear_cuenta_ix(svm: &LiteSVM, pagador: &Pubkey, nueva: &Pubkey, espacio: u64) -> Instruction {
    let lamports = svm.minimum_balance_for_rent_exemption(espacio as usize);
    let mut data = Vec::with_capacity(52);
    data.extend_from_slice(&0u32.to_le_bytes()); // SystemInstruction::CreateAccount
    data.extend_from_slice(&lamports.to_le_bytes());
    data.extend_from_slice(&espacio.to_le_bytes());
    data.extend_from_slice(TOKEN.as_ref());
    Instruction {
        program_id: system_program::ID,
        accounts: vec![AccountMeta::new(*pagador, true), AccountMeta::new(*nueva, true)],
        data,
    }
}

/// Crea un mint de 6 decimales cuya autoridad es `pagador`.
fn crear_mint(svm: &mut LiteSVM, pagador: &Keypair) -> Pubkey {
    let mint = Keypair::new();
    let crear = crear_cuenta_ix(svm, &pagador.pubkey(), &mint.pubkey(), 82);
    let mut data = vec![20u8, 6]; // InitializeMint2, 6 decimales
    data.extend_from_slice(pagador.pubkey().as_ref());
    data.push(0); // sin autoridad de congelamiento
    let init = Instruction {
        program_id: TOKEN,
        accounts: vec![AccountMeta::new(mint.pubkey(), false)],
        data,
    };
    enviar(svm, &[crear, init], pagador, &[&mint]).unwrap();
    mint.pubkey()
}

/// Crea una cuenta de tokens de `dueno` y le acuña `monto`.
fn crear_cuenta_tokens(
    svm: &mut LiteSVM,
    pagador: &Keypair,
    mint: &Pubkey,
    dueno: &Pubkey,
    monto: u64,
) -> Pubkey {
    let cuenta = Keypair::new();
    let crear = crear_cuenta_ix(svm, &pagador.pubkey(), &cuenta.pubkey(), 165);
    let mut data = vec![18u8]; // InitializeAccount3
    data.extend_from_slice(dueno.as_ref());
    let init = Instruction {
        program_id: TOKEN,
        accounts: vec![
            AccountMeta::new(cuenta.pubkey(), false),
            AccountMeta::new_readonly(*mint, false),
        ],
        data,
    };
    let mut d = vec![7u8]; // MintTo
    d.extend_from_slice(&monto.to_le_bytes());
    let acunar = Instruction {
        program_id: TOKEN,
        accounts: vec![
            AccountMeta::new(*mint, false),
            AccountMeta::new(cuenta.pubkey(), false),
            AccountMeta::new_readonly(pagador.pubkey(), true),
        ],
        data: d,
    };
    enviar(svm, &[crear, init, acunar], pagador, &[&cuenta]).unwrap();
    cuenta.pubkey()
}

fn saldo(svm: &LiteSVM, cuenta: &Pubkey) -> u64 {
    let a = svm.get_account(cuenta).unwrap();
    u64::from_le_bytes(a.data[64..72].try_into().unwrap())
}

fn adelantar_reloj(svm: &mut LiteSVM, segundos: i64) {
    let mut reloj: Clock = svm.get_sysvar();
    reloj.unix_timestamp += segundos;
    svm.set_sysvar(&reloj);
}

// ---------- Ayudas del pasanaku ----------

struct Persona {
    kp: Keypair,
    cuenta: Pubkey,
}

struct Mundo {
    svm: LiteSVM,
    pagador: Keypair,
    mint: Pubkey,
}

impl Mundo {
    fn nuevo() -> Self {
        let mut svm = LiteSVM::new();
        let bytes = include_bytes!(concat!(env!("CARGO_TARGET_TMPDIR"), "/../deploy/pasanaku.so"));
        svm.add_program(pasanaku::ID, bytes).unwrap();
        let pagador = Keypair::new();
        svm.airdrop(&pagador.pubkey(), 100_000_000_000).unwrap();
        let mint = crear_mint(&mut svm, &pagador);
        Mundo { svm, pagador, mint }
    }

    /// Una persona con SOL para comisiones y `pusdc` en su cuenta de tokens.
    fn persona(&mut self, pusdc: u64) -> Persona {
        let kp = Keypair::new();
        self.svm.airdrop(&kp.pubkey(), 1_000_000_000).unwrap();
        let cuenta = crear_cuenta_tokens(&mut self.svm, &self.pagador, &self.mint, &kp.pubkey(), pusdc);
        Persona { kp, cuenta }
    }

    fn grupo(&self, g: &Pubkey) -> Grupo {
        let a = self.svm.get_account(g).unwrap();
        let mut d: &[u8] = &a.data;
        Grupo::try_deserialize(&mut d).unwrap()
    }

    fn saldo(&self, cuenta: &Pubkey) -> u64 {
        saldo(&self.svm, cuenta)
    }

    fn crear(
        &mut self,
        creador: &Persona,
        id: u64,
        aporte: u64,
        max: u8,
        duracion: i64,
        modo: Modo,
    ) -> Result<Pubkey, String> {
        let grupo = pda_grupo(&creador.kp.pubkey(), id);
        let ix = Instruction::new_with_bytes(
            pasanaku::ID,
            &pasanaku::instruction::CrearGrupo {
                id,
                aporte,
                max_miembros: max,
                duracion_ronda: duracion,
                modo,
            }
            .data(),
            pasanaku::accounts::CrearGrupo {
                creador: creador.kp.pubkey(),
                grupo,
                mint: self.mint,
                boveda: pda_boveda(&grupo),
                token_program: TOKEN,
                system_program: system_program::ID,
            }
            .to_account_metas(None),
        );
        enviar(&mut self.svm, &[ix], &creador.kp, &[]).map(|_| grupo)
    }

    fn unirse(&mut self, g: &Pubkey, p: &Persona, nombre: &str, turno: Option<u8>) -> Result<(), String> {
        let ix = Instruction::new_with_bytes(
            pasanaku::ID,
            &pasanaku::instruction::Unirse {
                nombre: nombre.to_string(),
                turno,
            }
            .data(),
            pasanaku::accounts::Unirse {
                miembro: p.kp.pubkey(),
                grupo: *g,
                mint: self.mint,
                boveda: pda_boveda(g),
                cuenta_miembro: p.cuenta,
                token_program: TOKEN,
            }
            .to_account_metas(None),
        );
        enviar(&mut self.svm, &[ix], &p.kp, &[])
    }

    fn aportar(&mut self, g: &Pubkey, p: &Persona, cuenta_beneficiario: &Pubkey, ronda: u8) -> Result<(), String> {
        let ix = Instruction::new_with_bytes(
            pasanaku::ID,
            &pasanaku::instruction::Aportar { ronda }.data(),
            pasanaku::accounts::Aportar {
                miembro: p.kp.pubkey(),
                grupo: *g,
                mint: self.mint,
                boveda: pda_boveda(g),
                cuenta_miembro: p.cuenta,
                cuenta_beneficiario: *cuenta_beneficiario,
                token_program: TOKEN,
            }
            .to_account_metas(None),
        );
        enviar(&mut self.svm, &[ix], &p.kp, &[])
    }

    fn cubrir(&mut self, g: &Pubkey, llamador: &Persona, cuenta_beneficiario: &Pubkey, ronda: u8) -> Result<(), String> {
        let ix = Instruction::new_with_bytes(
            pasanaku::ID,
            &pasanaku::instruction::CubrirMoroso { ronda }.data(),
            pasanaku::accounts::CubrirMoroso {
                llamador: llamador.kp.pubkey(),
                grupo: *g,
                mint: self.mint,
                boveda: pda_boveda(g),
                cuenta_beneficiario: *cuenta_beneficiario,
                token_program: TOKEN,
            }
            .to_account_metas(None),
        );
        enviar(&mut self.svm, &[ix], &llamador.kp, &[])
    }
}

fn pda_grupo(creador: &Pubkey, id: u64) -> Pubkey {
    Pubkey::find_program_address(&[b"grupo", creador.as_ref(), &id.to_le_bytes()], &pasanaku::ID).0
}

fn pda_boveda(grupo: &Pubkey) -> Pubkey {
    Pubkey::find_program_address(&[b"boveda", grupo.as_ref()], &pasanaku::ID).0
}

// ---------- Pruebas ----------

/// La historia del video: Carlos cobra primero y después desaparece. Su garantía paga lo que debe.
#[test]
fn historia_con_moroso() {
    let mut m = Mundo::nuevo();
    let ana = m.persona(10 * UNO);
    let carlos = m.persona(10 * UNO);
    let beto = m.persona(10 * UNO);

    let g = m.crear(&ana, 1, UNO, 3, DURACION, Modo::TurnoElegido).unwrap();
    assert_eq!(m.grupo(&g).estado, Estado::Abierto);

    // Garantía = máx(i, n−1−i) × aporte → turnos 0, 1, 2 depositan 2, 1, 2.
    m.unirse(&g, &carlos, "Carlos", Some(0)).unwrap();
    m.unirse(&g, &beto, "Beto", Some(1)).unwrap();
    assert_eq!(m.grupo(&g).estado, Estado::Abierto);
    m.unirse(&g, &ana, "Ana", Some(2)).unwrap();

    let grupo = m.grupo(&g);
    assert_eq!(grupo.estado, Estado::Activo);
    assert_eq!(grupo.ronda_actual, 0);
    let garantias: Vec<u64> = grupo.miembros.iter().map(|x| x.garantia).collect();
    assert_eq!(garantias, vec![2 * UNO, UNO, 2 * UNO]);
    assert_eq!(m.saldo(&pda_boveda(&g)), 5 * UNO);

    // Ronda 0: pagan todos; Carlos paga último y cobra en la misma transacción.
    m.aportar(&g, &beto, &carlos.cuenta, 0).unwrap();
    m.aportar(&g, &ana, &carlos.cuenta, 0).unwrap();
    m.aportar(&g, &carlos, &carlos.cuenta, 0).unwrap();
    assert_eq!(m.saldo(&carlos.cuenta), 10 * UNO - 2 * UNO - UNO + 3 * UNO);
    assert_eq!(m.grupo(&g).ronda_actual, 1);

    // Ronda 1: Carlos desaparece. Antes de que venza, no se puede cubrir.
    m.aportar(&g, &ana, &beto.cuenta, 1).unwrap();
    m.aportar(&g, &beto, &beto.cuenta, 1).unwrap();
    espera_error(m.cubrir(&g, &beto, &beto.cuenta, 1), PasanakuError::RondaNoVencida);
    adelantar_reloj(&mut m.svm, DURACION + 1);
    let antes = m.saldo(&beto.cuenta);
    m.cubrir(&g, &beto, &beto.cuenta, 1).unwrap();
    assert_eq!(m.saldo(&beto.cuenta), antes + 3 * UNO);
    let grupo = m.grupo(&g);
    let c = &grupo.miembros[0];
    assert_eq!(c.garantia, UNO);
    assert_eq!(c.veces_moroso, 1);
    assert_eq!(c.deuda, 0, "ya había cobrado: la garantía usada no es deuda");

    // Ronda 2: Carlos sigue sin pagar. Ana cobra igual.
    m.aportar(&g, &ana, &ana.cuenta, 2).unwrap();
    m.aportar(&g, &beto, &ana.cuenta, 2).unwrap();
    adelantar_reloj(&mut m.svm, DURACION + 1);
    let antes = m.saldo(&ana.cuenta);
    m.cubrir(&g, &ana, &ana.cuenta, 2).unwrap();
    assert_eq!(m.saldo(&ana.cuenta), antes + 3 * UNO);

    let grupo = m.grupo(&g);
    assert_eq!(grupo.estado, Estado::Terminado);
    assert_eq!(grupo.faltante, 0);
    assert_eq!(grupo.miembros[0].garantia, 0);
    // En la bóveda queda justo lo que falta devolver: garantías de Beto (1) y Ana (2).
    assert_eq!(m.saldo(&pda_boveda(&g)), 3 * UNO);
}

/// Quien usa garantía antes de cobrar la repone con su propio pozo.
#[test]
fn descuento_al_cobrar() {
    let mut m = Mundo::nuevo();
    let a = m.persona(10 * UNO);
    let b = m.persona(10 * UNO);
    let c = m.persona(10 * UNO);
    let g = m.crear(&a, 7, UNO, 3, DURACION, Modo::TurnoElegido).unwrap();
    m.unirse(&g, &a, "A", Some(0)).unwrap();
    m.unirse(&g, &b, "B", Some(1)).unwrap();
    m.unirse(&g, &c, "C", Some(2)).unwrap();

    // Ronda 0: C no paga; su garantía lo cubre y le queda una deuda de 1.
    m.aportar(&g, &a, &a.cuenta, 0).unwrap();
    m.aportar(&g, &b, &a.cuenta, 0).unwrap();
    adelantar_reloj(&mut m.svm, DURACION + 1);
    m.cubrir(&g, &b, &a.cuenta, 0).unwrap();
    let grupo = m.grupo(&g);
    assert_eq!(grupo.miembros[2].garantia, UNO);
    assert_eq!(grupo.miembros[2].deuda, UNO);

    // Ronda 1: pagan todos.
    m.aportar(&g, &a, &b.cuenta, 1).unwrap();
    m.aportar(&g, &b, &b.cuenta, 1).unwrap();
    m.aportar(&g, &c, &b.cuenta, 1).unwrap();

    // Ronda 2: C cobra 3 − 1 = 2, y su garantía vuelve a 2.
    m.aportar(&g, &a, &c.cuenta, 2).unwrap();
    m.aportar(&g, &b, &c.cuenta, 2).unwrap();
    let antes = m.saldo(&c.cuenta);
    m.aportar(&g, &c, &c.cuenta, 2).unwrap();
    assert_eq!(m.saldo(&c.cuenta), antes - UNO + 2 * UNO);
    let grupo = m.grupo(&g);
    assert_eq!(grupo.miembros[2].garantia, 2 * UNO);
    assert_eq!(grupo.miembros[2].deuda, 0);
    assert_eq!(grupo.estado, Estado::Terminado);
}

#[test]
fn errores_al_crear() {
    let mut m = Mundo::nuevo();
    let ana = m.persona(10 * UNO);
    espera_error(m.crear(&ana, 1, UNO, 6, DURACION, Modo::TurnoElegido).map(|_| ()), PasanakuError::ParametrosInvalidos);
    espera_error(m.crear(&ana, 1, UNO, 1, DURACION, Modo::TurnoElegido).map(|_| ()), PasanakuError::ParametrosInvalidos);
    espera_error(m.crear(&ana, 1, 0, 3, DURACION, Modo::TurnoElegido).map(|_| ()), PasanakuError::ParametrosInvalidos);
    espera_error(m.crear(&ana, 1, UNO, 3, 5, Modo::TurnoElegido).map(|_| ()), PasanakuError::ParametrosInvalidos);
    espera_error(m.crear(&ana, 1, UNO, 3, DURACION, Modo::Sorteo).map(|_| ()), PasanakuError::ModoNoDisponible);
    espera_error(m.crear(&ana, 1, u64::MAX / 2, 3, DURACION, Modo::TurnoElegido).map(|_| ()), PasanakuError::Desbordamiento);
}

#[test]
fn errores_al_unirse_y_aportar() {
    let mut m = Mundo::nuevo();
    let ana = m.persona(10 * UNO);
    let carlos = m.persona(10 * UNO);
    let beto = m.persona(10 * UNO);
    let intruso = m.persona(10 * UNO);
    let g = m.crear(&ana, 1, UNO, 3, DURACION, Modo::TurnoElegido).unwrap();

    espera_error(m.unirse(&g, &carlos, "Carlos", Some(3)), PasanakuError::TurnoInvalido);
    espera_error(m.unirse(&g, &carlos, "Carlos", None), PasanakuError::TurnoInvalido);
    espera_error(m.unirse(&g, &carlos, "   ", Some(0)), PasanakuError::NombreInvalido);
    espera_error(m.unirse(&g, &carlos, "Un nombre demasiado largo", Some(0)), PasanakuError::NombreInvalido);
    m.unirse(&g, &carlos, "Carlos", Some(0)).unwrap();
    espera_error(m.unirse(&g, &carlos, "Carlos", Some(1)), PasanakuError::YaEsMiembro);
    espera_error(m.unirse(&g, &beto, "Beto", Some(0)), PasanakuError::TurnoOcupado);

    // Todavía no arranca: no se puede aportar.
    espera_error(m.aportar(&g, &carlos, &carlos.cuenta, 0), PasanakuError::GrupoNoActivo);

    m.unirse(&g, &beto, "Beto", Some(1)).unwrap();
    m.unirse(&g, &ana, "Ana", Some(2)).unwrap();
    espera_error(m.unirse(&g, &intruso, "Intruso", Some(1)), PasanakuError::GrupoNoAbierto);

    espera_error(m.aportar(&g, &intruso, &carlos.cuenta, 0), PasanakuError::NoEsMiembro);
    espera_error(m.aportar(&g, &beto, &carlos.cuenta, 1), PasanakuError::RondaIncorrecta);
    m.aportar(&g, &beto, &carlos.cuenta, 0).unwrap();
    espera_error(m.aportar(&g, &beto, &carlos.cuenta, 0), PasanakuError::YaPagaste);
    m.aportar(&g, &ana, &carlos.cuenta, 0).unwrap();

    // El último aporte intenta mandar el pozo a otra cuenta: se rechaza.
    espera_error(m.aportar(&g, &carlos, &beto.cuenta, 0), PasanakuError::BeneficiarioIncorrecto);
    // Y tampoco se puede desviar con cubrir_moroso.
    adelantar_reloj(&mut m.svm, DURACION + 1);
    espera_error(m.cubrir(&g, &intruso, &intruso.cuenta, 0), PasanakuError::BeneficiarioIncorrecto);
    // Con la cuenta correcta, sí.
    m.aportar(&g, &carlos, &carlos.cuenta, 0).unwrap();
    assert_eq!(m.grupo(&g).ronda_actual, 1);
}
