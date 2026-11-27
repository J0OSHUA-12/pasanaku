use anchor_lang::prelude::*;

// El orden importa: cada error tiene el código 6000 + su posición.
// Para agregar errores nuevos, ponerlos al final.
#[error_code]
pub enum PasanakuError {
    #[msg("Parámetros inválidos: de 2 a 5 miembros, aporte mayor que cero y duración de ronda válida")]
    ParametrosInvalidos,
    #[msg("Ese modo de turnos todavía no está disponible")]
    ModoNoDisponible,
    #[msg("El grupo ya no acepta miembros")]
    GrupoNoAbierto,
    #[msg("El grupo está lleno")]
    GrupoLleno,
    #[msg("Ya eres miembro de este grupo")]
    YaEsMiembro,
    #[msg("El nombre debe tener entre 1 y 20 caracteres")]
    NombreInvalido,
    #[msg("Turno inválido para este grupo")]
    TurnoInvalido,
    #[msg("Ese turno ya está ocupado")]
    TurnoOcupado,
    #[msg("No eres miembro de este grupo")]
    NoEsMiembro,
    #[msg("El grupo no está activo")]
    GrupoNoActivo,
    #[msg("Esa no es la ronda actual")]
    RondaIncorrecta,
    #[msg("Ya pagaste esta ronda")]
    YaPagaste,
    #[msg("La ronda todavía no venció")]
    RondaNoVencida,
    #[msg("La cuenta que recibe el pozo no es la del beneficiario de esta ronda")]
    BeneficiarioIncorrecto,
    #[msg("Error de cálculo: el número es demasiado grande")]
    Desbordamiento,
    #[msg("Todavía no se puede sortear: espera unos segundos a que pase el slot del sorteo")]
    SorteoTemprano,
    #[msg("Este grupo no está esperando un sorteo")]
    NoHaySorteo,
    #[msg("El grupo todavía no terminó")]
    GrupoNoTerminado,
    #[msg("Ya retiraste tu garantía")]
    GarantiaYaRetirada,
    #[msg("Solo puedes salir mientras el grupo está abierto")]
    NoSePuedeSalir,
}
