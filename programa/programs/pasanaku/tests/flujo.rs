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
        constants::{DISTANCIA_SORTEO, SYSVAR_SLOT_HASHES},
        error::PasanakuError,
        state::{sortear_turnos, Estado, Grupo, Modo, SIN_TURNO},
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
        self.crear_con(creador, id, aporte, max, duracion, modo, 0)
    }

    /// Igual que `crear`, con tope de garantía (`garantia_rondas`: 0 = completa).
    #[allow(clippy::too_many_arguments)]
    fn crear_con(
        &mut self,
        creador: &Persona,
        id: u64,
        aporte: u64,
        max: u8,
        duracion: i64,
        modo: Modo,
        garantia_rondas: u8,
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
                garantia_rondas,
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
    espera_error(m.crear(&ana, 1, UNO, 11, DURACION, Modo::TurnoElegido).map(|_| ()), PasanakuError::ParametrosInvalidos);
    // El tope de garantía va de 0 (completa) a n−1 cuotas.
    espera_error(m.crear_con(&ana, 1, UNO, 3, DURACION, Modo::TurnoElegido, 3).map(|_| ()), PasanakuError::ParametrosInvalidos);
    espera_error(m.crear(&ana, 1, UNO, 1, DURACION, Modo::TurnoElegido).map(|_| ()), PasanakuError::ParametrosInvalidos);
    espera_error(m.crear(&ana, 1, 0, 3, DURACION, Modo::TurnoElegido).map(|_| ()), PasanakuError::ParametrosInvalidos);
    espera_error(m.crear(&ana, 1, UNO, 3, 5, Modo::TurnoElegido).map(|_| ()), PasanakuError::ParametrosInvalidos);
    // El modo Sorteo ya está disponible.
    m.crear(&ana, 2, UNO, 3, DURACION, Modo::Sorteo).unwrap();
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

// ---------- Pieza 2: sorteo, salir y retirar la garantía ----------

/// Pone en la sysvar SlotHashes las entradas dadas (de la más nueva a la más vieja, como en la red).
fn poner_slot_hashes(svm: &mut LiteSVM, entradas: &[(u64, [u8; 32])]) {
    let mut data = Vec::with_capacity(8 + entradas.len() * 40);
    data.extend_from_slice(&(entradas.len() as u64).to_le_bytes());
    for (slot, hash) in entradas {
        data.extend_from_slice(&slot.to_le_bytes());
        data.extend_from_slice(hash);
    }
    svm.set_account(
        SYSVAR_SLOT_HASHES,
        solana_account::Account {
            lamports: 1_000_000_000,
            data,
            owner: Pubkey::from_str_const("Sysvar1111111111111111111111111111111111111"),
            executable: false,
            rent_epoch: 0,
        },
    )
    .unwrap();
}

fn poner_slot(svm: &mut LiteSVM, slot: u64) {
    let mut reloj: Clock = svm.get_sysvar();
    reloj.slot = slot;
    svm.set_sysvar(&reloj);
}

impl Mundo {
    fn sortear(&mut self, g: &Pubkey, llamador: &Persona) -> Result<(), String> {
        let ix = Instruction::new_with_bytes(
            pasanaku::ID,
            &pasanaku::instruction::Sortear {}.data(),
            pasanaku::accounts::Sortear {
                llamador: llamador.kp.pubkey(),
                grupo: *g,
                slot_hashes: SYSVAR_SLOT_HASHES,
            }
            .to_account_metas(None),
        );
        enviar(&mut self.svm, &[ix], &llamador.kp, &[])
    }

    fn retirar(&mut self, g: &Pubkey, p: &Persona) -> Result<(), String> {
        let ix = Instruction::new_with_bytes(
            pasanaku::ID,
            &pasanaku::instruction::RetirarGarantia {}.data(),
            pasanaku::accounts::RetirarGarantia {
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

    fn salir(&mut self, g: &Pubkey, p: &Persona) -> Result<(), String> {
        let ix = Instruction::new_with_bytes(
            pasanaku::ID,
            &pasanaku::instruction::Salir {}.data(),
            pasanaku::accounts::Salir {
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
}

/// El pasanaku de siempre: los turnos se sortean con el hash de un slot futuro.
#[test]
fn sorteo_con_slot_hashes() {
    let mut m = Mundo::nuevo();
    let ana = m.persona(10 * UNO);
    let carlos = m.persona(10 * UNO);
    let beto = m.persona(10 * UNO);
    let g = m.crear(&ana, 1, UNO, 3, DURACION, Modo::Sorteo).unwrap();

    // En modo Sorteo nadie sabe su turno: todos dejan (n−1) × aporte, y el turno pedido no cuenta.
    m.unirse(&g, &ana, "Ana", None).unwrap();
    espera_error(m.sortear(&g, &ana), PasanakuError::NoHaySorteo);
    m.unirse(&g, &carlos, "Carlos", Some(0)).unwrap();
    m.unirse(&g, &beto, "Beto", None).unwrap();
    let grupo = m.grupo(&g);
    assert_eq!(grupo.estado, Estado::Sorteando);
    assert!(grupo.miembros.iter().all(|x| x.turno == SIN_TURNO && x.garantia == 2 * UNO));
    assert_eq!(m.saldo(&pda_boveda(&g)), 6 * UNO);
    espera_error(m.aportar(&g, &ana, &ana.cuenta, 0), PasanakuError::GrupoNoActivo);
    let objetivo = grupo.slot_objetivo;

    // 1. El slot objetivo todavía no existe: hay que esperar.
    poner_slot_hashes(&mut m.svm, &[(objetivo - 1, [1; 32]), (objetivo - 2, [2; 32])]);
    espera_error(m.sortear(&g, &beto), PasanakuError::SorteoTemprano);

    // 2. Pasó demasiado tiempo: el objetivo salió de la ventana y el sorteo se reprograma.
    poner_slot(&mut m.svm, objetivo + 1000);
    poner_slot_hashes(&mut m.svm, &[(objetivo + 999, [3; 32]), (objetivo + 600, [4; 32])]);
    m.sortear(&g, &beto).unwrap();
    let grupo = m.grupo(&g);
    assert_eq!(grupo.estado, Estado::Sorteando);
    assert_eq!(grupo.slot_objetivo, objetivo + 1000 + DISTANCIA_SORTEO);
    let objetivo = grupo.slot_objetivo;

    // 3. El slot objetivo se saltó: se usa el primero que existe después (objetivo + 1), no otro.
    let hash_bueno = [7u8; 32];
    poner_slot_hashes(
        &mut m.svm,
        &[(objetivo + 3, [9; 32]), (objetivo + 1, hash_bueno), (objetivo - 1, [8; 32])],
    );
    m.sortear(&g, &carlos).unwrap();
    let grupo = m.grupo(&g);
    assert_eq!(grupo.estado, Estado::Activo);
    assert_eq!(grupo.sorteo_slot, objetivo + 1);
    assert_eq!(grupo.sorteo_hash, hash_bueno);

    // Cualquiera puede repetir el cálculo y verificar los turnos.
    let mut semilla = hash_bueno;
    for (s, b) in semilla.iter_mut().zip(g.to_bytes().iter()) {
        *s ^= b;
    }
    let turnos: Vec<u8> = grupo.miembros.iter().map(|x| x.turno).collect();
    assert_eq!(turnos, sortear_turnos(&semilla, 3));
    let mut ordenados = turnos.clone();
    ordenados.sort();
    assert_eq!(ordenados, vec![0, 1, 2], "cada turno sale una sola vez");
    espera_error(m.sortear(&g, &carlos), PasanakuError::NoHaySorteo);

    // 4. La ronda 0 funciona con los turnos sorteados.
    let personas = [&ana, &carlos, &beto]; // en el orden en que se unieron
    let primero = personas[turnos.iter().position(|&t| t == 0).unwrap()];
    let antes = m.saldo(&primero.cuenta);
    for p in personas {
        m.aportar(&g, p, &primero.cuenta, 0).unwrap();
    }
    assert_eq!(m.saldo(&primero.cuenta), antes - UNO + 3 * UNO);
    assert_eq!(m.grupo(&g).ronda_actual, 1);
}

/// Los turnos sorteados siempre son una permutación, para cualquier semilla y tamaño.
#[test]
fn sortear_turnos_es_permutacion() {
    for n in 2..=10usize {
        for k in 0..200u32 {
            let mut semilla = [0u8; 32];
            for (i, b) in semilla.iter_mut().enumerate() {
                *b = (k.wrapping_mul(2654435761).wrapping_add(i as u32 * 40503) >> 7) as u8;
            }
            let mut t = sortear_turnos(&semilla, n);
            t.sort();
            assert_eq!(t, (0..n as u8).collect::<Vec<u8>>());
        }
    }
}

/// Salir antes de que se llene, y retirar la garantía al terminar.
#[test]
fn salir_y_retirar_garantia() {
    let mut m = Mundo::nuevo();
    let ana = m.persona(10 * UNO);
    let beto = m.persona(10 * UNO);
    let intruso = m.persona(10 * UNO);
    let g = m.crear(&ana, 1, UNO, 2, DURACION, Modo::TurnoElegido).unwrap();

    // Con 2 miembros, la garantía es 1 en los dos turnos.
    m.unirse(&g, &ana, "Ana", Some(0)).unwrap();
    assert_eq!(m.saldo(&ana.cuenta), 9 * UNO);
    espera_error(m.salir(&g, &intruso), PasanakuError::NoEsMiembro);
    // Ana se arrepiente: recupera su garantía y su turno queda libre.
    m.salir(&g, &ana).unwrap();
    assert_eq!(m.saldo(&ana.cuenta), 10 * UNO);
    assert!(m.grupo(&g).miembros.is_empty());

    m.unirse(&g, &beto, "Beto", Some(0)).unwrap();
    m.unirse(&g, &ana, "Ana", Some(1)).unwrap();
    assert_eq!(m.grupo(&g).estado, Estado::Activo);
    espera_error(m.salir(&g, &ana), PasanakuError::NoSePuedeSalir);
    espera_error(m.retirar(&g, &ana), PasanakuError::GrupoNoTerminado);
    espera_error(m.sortear(&g, &ana), PasanakuError::NoHaySorteo);

    // Ronda 0: cobra Beto. Ronda 1: Beto no paga; su garantía cubre y Ana cobra igual.
    m.aportar(&g, &ana, &beto.cuenta, 0).unwrap();
    m.aportar(&g, &beto, &beto.cuenta, 0).unwrap();
    m.aportar(&g, &ana, &ana.cuenta, 1).unwrap();
    adelantar_reloj(&mut m.svm, DURACION + 1);
    m.cubrir(&g, &ana, &ana.cuenta, 1).unwrap();
    assert_eq!(m.grupo(&g).estado, Estado::Terminado);
    assert_eq!(m.saldo(&pda_boveda(&g)), UNO, "solo queda la garantía de Ana");

    // Al terminar: Ana recupera su garantía; a Beto no le queda nada (la usó para pagar lo que debía).
    let antes = m.saldo(&ana.cuenta);
    m.retirar(&g, &ana).unwrap();
    assert_eq!(m.saldo(&ana.cuenta), antes + UNO);
    espera_error(m.retirar(&g, &ana), PasanakuError::GarantiaYaRetirada);
    espera_error(m.retirar(&g, &intruso), PasanakuError::NoEsMiembro);
    let antes = m.saldo(&beto.cuenta);
    m.retirar(&g, &beto).unwrap();
    assert_eq!(m.saldo(&beto.cuenta), antes);
    assert_eq!(m.saldo(&pda_boveda(&g)), 0, "la bóveda queda vacía");
}

// ---------- Pieza 3: grupos de hasta 10 y garantía con tope ----------

/// Modo confianza: cada uno deja 1 cuota de garantía. Carlos cobra primero y desaparece:
/// su garantía cubre una ronda; la siguiente queda como faltante y Ana cobra menos.
#[test]
fn garantia_parcial_con_faltante() {
    let mut m = Mundo::nuevo();
    let ana = m.persona(10 * UNO);
    let carlos = m.persona(10 * UNO);
    let beto = m.persona(10 * UNO);
    let g = m.crear_con(&ana, 3, UNO, 3, DURACION, Modo::TurnoElegido, 1).unwrap();
    assert_eq!(m.grupo(&g).garantia_rondas, 1);

    // Sin tope serían 2, 1 y 2. Con tope de 1 cuota, todos dejan 1.
    m.unirse(&g, &carlos, "Carlos", Some(0)).unwrap();
    m.unirse(&g, &beto, "Beto", Some(1)).unwrap();
    m.unirse(&g, &ana, "Ana", Some(2)).unwrap();
    let garantias: Vec<u64> = m.grupo(&g).miembros.iter().map(|x| x.garantia).collect();
    assert_eq!(garantias, vec![UNO, UNO, UNO]);
    assert_eq!(m.saldo(&pda_boveda(&g)), 3 * UNO);

    // Ronda 0: pagan todos; Carlos cobra 3.
    m.aportar(&g, &beto, &carlos.cuenta, 0).unwrap();
    m.aportar(&g, &ana, &carlos.cuenta, 0).unwrap();
    m.aportar(&g, &carlos, &carlos.cuenta, 0).unwrap();

    // Ronda 1: Carlos no paga; su garantía (1) alcanza. Beto cobra completo.
    m.aportar(&g, &ana, &beto.cuenta, 1).unwrap();
    m.aportar(&g, &beto, &beto.cuenta, 1).unwrap();
    adelantar_reloj(&mut m.svm, DURACION + 1);
    let antes = m.saldo(&beto.cuenta);
    m.cubrir(&g, &ana, &beto.cuenta, 1).unwrap();
    assert_eq!(m.saldo(&beto.cuenta), antes + 3 * UNO);
    assert_eq!(m.grupo(&g).faltante, 0);

    // Ronda 2: Carlos sigue sin pagar y ya no tiene garantía. Ana cobra 2 y falta 1.
    m.aportar(&g, &ana, &ana.cuenta, 2).unwrap();
    m.aportar(&g, &beto, &ana.cuenta, 2).unwrap();
    adelantar_reloj(&mut m.svm, DURACION + 1);
    let antes = m.saldo(&ana.cuenta);
    m.cubrir(&g, &beto, &ana.cuenta, 2).unwrap();
    assert_eq!(m.saldo(&ana.cuenta), antes + 2 * UNO);
    let grupo = m.grupo(&g);
    assert_eq!(grupo.estado, Estado::Terminado);
    assert_eq!(grupo.faltante, UNO, "lo que la garantía no alcanzó queda registrado");
    assert_eq!(grupo.miembros[0].veces_moroso, 2);
    assert_eq!(grupo.miembros[0].garantia, 0);
    // En la bóveda quedan las garantías de Beto y Ana, intactas.
    assert_eq!(m.saldo(&pda_boveda(&g)), 2 * UNO);
}

/// Un grupo de 10 con sorteo: los turnos son una permutación de 0..10 y la garantía respeta el tope.
#[test]
fn grupo_de_diez_con_sorteo() {
    let mut m = Mundo::nuevo();
    let personas: Vec<Persona> = (0..10).map(|_| m.persona(10 * UNO)).collect();
    let g = m.crear_con(&personas[0], 10, UNO, 10, DURACION, Modo::Sorteo, 2).unwrap();
    for (i, p) in personas.iter().enumerate() {
        m.unirse(&g, p, &format!("P{i}"), None).unwrap();
    }
    let grupo = m.grupo(&g);
    assert_eq!(grupo.miembros.len(), 10);
    assert_eq!(grupo.estado, Estado::Sorteando);
    // Sin tope dejarían 9 cuotas cada uno; con tope de 2, dejan 2.
    assert!(grupo.miembros.iter().all(|x| x.garantia == 2 * UNO));
    assert_eq!(m.saldo(&pda_boveda(&g)), 20 * UNO);
    let objetivo = grupo.slot_objetivo;

    let hash = [42u8; 32];
    poner_slot(&mut m.svm, objetivo + 2);
    poner_slot_hashes(&mut m.svm, &[(objetivo + 1, hash), (objetivo - 1, [1; 32])]);
    m.sortear(&g, &personas[3]).unwrap();
    let grupo = m.grupo(&g);
    assert_eq!(grupo.estado, Estado::Activo);
    let mut semilla = hash;
    for (s, b) in semilla.iter_mut().zip(g.to_bytes().iter()) {
        *s ^= b;
    }
    let turnos: Vec<u8> = grupo.miembros.iter().map(|x| x.turno).collect();
    assert_eq!(turnos, sortear_turnos(&semilla, 10));
    let mut ordenados = turnos.clone();
    ordenados.sort();
    assert_eq!(ordenados, (0..10u8).collect::<Vec<u8>>());

    // La primera ronda se paga completa: el pozo es de 10.
    let primero = &personas[turnos.iter().position(|&t| t == 0).unwrap()];
    let antes = m.saldo(&primero.cuenta);
    for p in &personas {
        m.aportar(&g, p, &primero.cuenta, 0).unwrap();
    }
    assert_eq!(m.saldo(&primero.cuenta), antes - UNO + 10 * UNO);
}

/// Con 5 o menos, el sorteo da lo mismo que antes del cambio (las verificaciones viejas siguen valiendo).
#[test]
fn sorteo_hasta_cinco_no_cambia() {
    let mut semilla = [0u8; 32];
    for (i, b) in semilla.iter_mut().enumerate() {
        *b = (i as u8).wrapping_mul(37).wrapping_add(11);
    }
    for n in 2..=5usize {
        let mut viejo: Vec<u8> = (0..n as u8).collect();
        for (paso, i) in (1..n).rev().enumerate() {
            let k = (paso % 4) * 8;
            let azar = u64::from_le_bytes(semilla[k..k + 8].try_into().unwrap());
            viejo.swap(i, (azar % (i as u64 + 1)) as usize);
        }
        assert_eq!(sortear_turnos(&semilla, n), viejo);
    }
}
