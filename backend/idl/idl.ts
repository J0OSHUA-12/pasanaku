// Generado desde programa/idl/pasanaku.json. No editar a mano.
// El JSON usa snake_case; Anchor lo convierte a camelCase al cargarlo, por eso el cast.
import type { Pasanaku } from "./pasanaku.js";

export const IDL = {
  "address": "2h2b7htabcFbx2UkK1YQjbFWXBh4nydmZPhRYfFh8brL",
  "metadata": {
    "name": "pasanaku",
    "version": "0.1.0",
    "spec": "0.1.0",
    "description": "Pasanaku antifraude: ahorro rotativo con garantia en Solana"
  },
  "instructions": [
    {
      "name": "aportar",
      "docs": [
        "Paga el aporte de la ronda. Si es el último que faltaba, paga el pozo en la misma transacción."
      ],
      "discriminator": [
        161,
        73,
        16,
        189,
        18,
        40,
        217,
        126
      ],
      "accounts": [
        {
          "name": "miembro",
          "signer": true
        },
        {
          "name": "grupo",
          "writable": true,
          "pda": {
            "seeds": [
              {
                "kind": "const",
                "value": [
                  103,
                  114,
                  117,
                  112,
                  111
                ]
              },
              {
                "kind": "account",
                "path": "grupo.creador",
                "account": "Grupo"
              },
              {
                "kind": "account",
                "path": "grupo.id",
                "account": "Grupo"
              }
            ]
          }
        },
        {
          "name": "mint",
          "relations": [
            "grupo"
          ]
        },
        {
          "name": "boveda",
          "writable": true,
          "pda": {
            "seeds": [
              {
                "kind": "const",
                "value": [
                  98,
                  111,
                  118,
                  101,
                  100,
                  97
                ]
              },
              {
                "kind": "account",
                "path": "grupo"
              }
            ]
          }
        },
        {
          "name": "cuenta_miembro",
          "writable": true
        },
        {
          "name": "cuenta_beneficiario",
          "docs": [
            "Cuenta de tokens del que cobra esta ronda. Se pasa siempre, por si este aporte es el último.",
            "El programa revisa que sea del beneficiario guardado en el grupo.",
            "Puede ser la misma que `cuenta_miembro` cuando paga el que cobra: por eso lleva `dup`."
          ],
          "writable": true
        },
        {
          "name": "token_program",
          "address": "TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA"
        }
      ],
      "args": [
        {
          "name": "ronda",
          "type": "u8"
        }
      ]
    },
    {
      "name": "crear_grupo",
      "docs": [
        "Crea el grupo y su bóveda. El creador no recibe ningún poder especial.",
        "`garantia_rondas`: 0 = garantía completa; k = cada uno deja como máximo k cuotas."
      ],
      "discriminator": [
        174,
        60,
        212,
        217,
        165,
        125,
        44,
        35
      ],
      "accounts": [
        {
          "name": "creador",
          "docs": [
            "Quien crea el grupo paga el espacio de las cuentas. No recibe ningún poder especial."
          ],
          "writable": true,
          "signer": true
        },
        {
          "name": "grupo",
          "docs": [
            "La cuenta del grupo: una PDA con semillas [\"grupo\", creador, id]."
          ],
          "writable": true,
          "pda": {
            "seeds": [
              {
                "kind": "const",
                "value": [
                  103,
                  114,
                  117,
                  112,
                  111
                ]
              },
              {
                "kind": "account",
                "path": "creador"
              },
              {
                "kind": "arg",
                "path": "id"
              }
            ]
          }
        },
        {
          "name": "mint",
          "docs": [
            "Token en el que se aporta (pUSDC en Devnet). Solo el programa Token clásico."
          ]
        },
        {
          "name": "boveda",
          "docs": [
            "La bóveda: cuenta de tokens cuya dueña es la PDA del grupo. Nadie tiene su llave."
          ],
          "writable": true,
          "pda": {
            "seeds": [
              {
                "kind": "const",
                "value": [
                  98,
                  111,
                  118,
                  101,
                  100,
                  97
                ]
              },
              {
                "kind": "account",
                "path": "grupo"
              }
            ]
          }
        },
        {
          "name": "token_program",
          "address": "TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA"
        },
        {
          "name": "system_program",
          "address": "11111111111111111111111111111111"
        }
      ],
      "args": [
        {
          "name": "id",
          "type": "u64"
        },
        {
          "name": "aporte",
          "type": "u64"
        },
        {
          "name": "max_miembros",
          "type": "u8"
        },
        {
          "name": "duracion_ronda",
          "type": "i64"
        },
        {
          "name": "modo",
          "type": {
            "defined": {
              "name": "Modo"
            }
          }
        },
        {
          "name": "garantia_rondas",
          "type": "u8"
        }
      ]
    },
    {
      "name": "cubrir_moroso",
      "docs": [
        "Cuando vence la ronda, cualquiera puede llamarla: la garantía de cada moroso cubre su aporte",
        "y se paga el pozo."
      ],
      "discriminator": [
        230,
        60,
        229,
        248,
        5,
        7,
        131,
        183
      ],
      "accounts": [
        {
          "name": "llamador",
          "docs": [
            "Cualquiera puede llamarla (por ejemplo, el que cobra). Solo paga la comisión de red."
          ],
          "signer": true
        },
        {
          "name": "grupo",
          "writable": true,
          "pda": {
            "seeds": [
              {
                "kind": "const",
                "value": [
                  103,
                  114,
                  117,
                  112,
                  111
                ]
              },
              {
                "kind": "account",
                "path": "grupo.creador",
                "account": "Grupo"
              },
              {
                "kind": "account",
                "path": "grupo.id",
                "account": "Grupo"
              }
            ]
          }
        },
        {
          "name": "mint",
          "relations": [
            "grupo"
          ]
        },
        {
          "name": "boveda",
          "writable": true,
          "pda": {
            "seeds": [
              {
                "kind": "const",
                "value": [
                  98,
                  111,
                  118,
                  101,
                  100,
                  97
                ]
              },
              {
                "kind": "account",
                "path": "grupo"
              }
            ]
          }
        },
        {
          "name": "cuenta_beneficiario",
          "docs": [
            "Cuenta de tokens del que cobra esta ronda; el programa revisa que sea suya."
          ],
          "writable": true
        },
        {
          "name": "token_program",
          "address": "TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA"
        }
      ],
      "args": [
        {
          "name": "ronda",
          "type": "u8"
        }
      ]
    },
    {
      "name": "retirar_garantia",
      "docs": [
        "Cuando el grupo terminó, cada uno se lleva lo que quedó de su garantía."
      ],
      "discriminator": [
        102,
        152,
        228,
        211,
        150,
        174,
        131,
        63
      ],
      "accounts": [
        {
          "name": "miembro",
          "signer": true
        },
        {
          "name": "grupo",
          "writable": true,
          "pda": {
            "seeds": [
              {
                "kind": "const",
                "value": [
                  103,
                  114,
                  117,
                  112,
                  111
                ]
              },
              {
                "kind": "account",
                "path": "grupo.creador",
                "account": "Grupo"
              },
              {
                "kind": "account",
                "path": "grupo.id",
                "account": "Grupo"
              }
            ]
          }
        },
        {
          "name": "mint",
          "relations": [
            "grupo"
          ]
        },
        {
          "name": "boveda",
          "writable": true,
          "pda": {
            "seeds": [
              {
                "kind": "const",
                "value": [
                  98,
                  111,
                  118,
                  101,
                  100,
                  97
                ]
              },
              {
                "kind": "account",
                "path": "grupo"
              }
            ]
          }
        },
        {
          "name": "cuenta_miembro",
          "docs": [
            "La garantía vuelve a una cuenta del mismo miembro, nunca a otra."
          ],
          "writable": true
        },
        {
          "name": "token_program",
          "address": "TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA"
        }
      ],
      "args": []
    },
    {
      "name": "salir",
      "docs": [
        "Mientras el grupo está abierto, un miembro puede salir y llevarse su garantía."
      ],
      "discriminator": [
        130,
        25,
        109,
        127,
        60,
        71,
        186,
        50
      ],
      "accounts": [
        {
          "name": "miembro",
          "signer": true
        },
        {
          "name": "grupo",
          "writable": true,
          "pda": {
            "seeds": [
              {
                "kind": "const",
                "value": [
                  103,
                  114,
                  117,
                  112,
                  111
                ]
              },
              {
                "kind": "account",
                "path": "grupo.creador",
                "account": "Grupo"
              },
              {
                "kind": "account",
                "path": "grupo.id",
                "account": "Grupo"
              }
            ]
          }
        },
        {
          "name": "mint",
          "relations": [
            "grupo"
          ]
        },
        {
          "name": "boveda",
          "writable": true,
          "pda": {
            "seeds": [
              {
                "kind": "const",
                "value": [
                  98,
                  111,
                  118,
                  101,
                  100,
                  97
                ]
              },
              {
                "kind": "account",
                "path": "grupo"
              }
            ]
          }
        },
        {
          "name": "cuenta_miembro",
          "writable": true
        },
        {
          "name": "token_program",
          "address": "TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA"
        }
      ],
      "args": []
    },
    {
      "name": "sortear",
      "docs": [
        "Modo Sorteo: cuando el grupo se llenó y pasó el slot del sorteo, reparte los turnos al azar.",
        "Cualquiera puede llamarla; el resultado no depende de quién ni de cuándo."
      ],
      "discriminator": [
        213,
        42,
        6,
        45,
        117,
        122,
        144,
        96
      ],
      "accounts": [
        {
          "name": "llamador",
          "docs": [
            "Cualquiera puede llamarla: el resultado no depende de quién ni de cuándo."
          ],
          "signer": true
        },
        {
          "name": "grupo",
          "writable": true,
          "pda": {
            "seeds": [
              {
                "kind": "const",
                "value": [
                  103,
                  114,
                  117,
                  112,
                  111
                ]
              },
              {
                "kind": "account",
                "path": "grupo.creador",
                "account": "Grupo"
              },
              {
                "kind": "account",
                "path": "grupo.id",
                "account": "Grupo"
              }
            ]
          }
        },
        {
          "name": "slot_hashes",
          "docs": [
            "grande para deserializarla entera."
          ],
          "address": "SysvarS1otHashes111111111111111111111111111"
        }
      ],
      "args": []
    },
    {
      "name": "unirse",
      "docs": [
        "Entra al grupo en un turno libre y deposita la garantía que calcula el programa."
      ],
      "discriminator": [
        125,
        117,
        118,
        108,
        214,
        218,
        104,
        113
      ],
      "accounts": [
        {
          "name": "miembro",
          "signer": true
        },
        {
          "name": "grupo",
          "writable": true,
          "pda": {
            "seeds": [
              {
                "kind": "const",
                "value": [
                  103,
                  114,
                  117,
                  112,
                  111
                ]
              },
              {
                "kind": "account",
                "path": "grupo.creador",
                "account": "Grupo"
              },
              {
                "kind": "account",
                "path": "grupo.id",
                "account": "Grupo"
              }
            ]
          }
        },
        {
          "name": "mint",
          "relations": [
            "grupo"
          ]
        },
        {
          "name": "boveda",
          "writable": true,
          "pda": {
            "seeds": [
              {
                "kind": "const",
                "value": [
                  98,
                  111,
                  118,
                  101,
                  100,
                  97
                ]
              },
              {
                "kind": "account",
                "path": "grupo"
              }
            ]
          }
        },
        {
          "name": "cuenta_miembro",
          "docs": [
            "De dónde sale la garantía: tiene que ser una cuenta del mismo token y del propio miembro."
          ],
          "writable": true
        },
        {
          "name": "token_program",
          "address": "TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA"
        }
      ],
      "args": [
        {
          "name": "nombre",
          "type": "string"
        },
        {
          "name": "turno",
          "type": {
            "option": "u8"
          }
        }
      ]
    }
  ],
  "accounts": [
    {
      "name": "Grupo",
      "discriminator": [
        89,
        97,
        51,
        117,
        59,
        61,
        103,
        117
      ]
    }
  ],
  "events": [
    {
      "name": "AporteRecibido",
      "discriminator": [
        216,
        247,
        236,
        148,
        151,
        240,
        239,
        161
      ]
    },
    {
      "name": "GarantiaRetirada",
      "discriminator": [
        153,
        36,
        69,
        108,
        181,
        154,
        69,
        227
      ]
    },
    {
      "name": "GrupoActivo",
      "discriminator": [
        65,
        140,
        126,
        107,
        46,
        77,
        182,
        187
      ]
    },
    {
      "name": "GrupoCreado",
      "discriminator": [
        77,
        159,
        40,
        225,
        178,
        0,
        69,
        81
      ]
    },
    {
      "name": "GrupoTerminado",
      "discriminator": [
        13,
        197,
        17,
        191,
        235,
        205,
        143,
        35
      ]
    },
    {
      "name": "MiembroSalio",
      "discriminator": [
        241,
        3,
        7,
        119,
        20,
        143,
        98,
        43
      ]
    },
    {
      "name": "MiembroUnido",
      "discriminator": [
        87,
        177,
        61,
        56,
        144,
        71,
        138,
        102
      ]
    },
    {
      "name": "MorosoCubierto",
      "discriminator": [
        205,
        148,
        40,
        9,
        168,
        121,
        228,
        64
      ]
    },
    {
      "name": "PozoPagado",
      "discriminator": [
        7,
        200,
        117,
        221,
        140,
        80,
        37,
        202
      ]
    },
    {
      "name": "SorteoReprogramado",
      "discriminator": [
        177,
        18,
        216,
        93,
        127,
        23,
        210,
        108
      ]
    },
    {
      "name": "TurnosSorteados",
      "discriminator": [
        23,
        115,
        54,
        130,
        39,
        241,
        35,
        141
      ]
    }
  ],
  "errors": [
    {
      "code": 6000,
      "name": "ParametrosInvalidos",
      "msg": "Parámetros inválidos: de 2 a 5 miembros, aporte mayor que cero y duración de ronda válida"
    },
    {
      "code": 6001,
      "name": "ModoNoDisponible",
      "msg": "Ese modo de turnos todavía no está disponible"
    },
    {
      "code": 6002,
      "name": "GrupoNoAbierto",
      "msg": "El grupo ya no acepta miembros"
    },
    {
      "code": 6003,
      "name": "GrupoLleno",
      "msg": "El grupo está lleno"
    },
    {
      "code": 6004,
      "name": "YaEsMiembro",
      "msg": "Ya eres miembro de este grupo"
    },
    {
      "code": 6005,
      "name": "NombreInvalido",
      "msg": "El nombre debe tener entre 1 y 20 caracteres"
    },
    {
      "code": 6006,
      "name": "TurnoInvalido",
      "msg": "Turno inválido para este grupo"
    },
    {
      "code": 6007,
      "name": "TurnoOcupado",
      "msg": "Ese turno ya está ocupado"
    },
    {
      "code": 6008,
      "name": "NoEsMiembro",
      "msg": "No eres miembro de este grupo"
    },
    {
      "code": 6009,
      "name": "GrupoNoActivo",
      "msg": "El grupo no está activo"
    },
    {
      "code": 6010,
      "name": "RondaIncorrecta",
      "msg": "Esa no es la ronda actual"
    },
    {
      "code": 6011,
      "name": "YaPagaste",
      "msg": "Ya pagaste esta ronda"
    },
    {
      "code": 6012,
      "name": "RondaNoVencida",
      "msg": "La ronda todavía no venció"
    },
    {
      "code": 6013,
      "name": "BeneficiarioIncorrecto",
      "msg": "La cuenta que recibe el pozo no es la del beneficiario de esta ronda"
    },
    {
      "code": 6014,
      "name": "Desbordamiento",
      "msg": "Error de cálculo: el número es demasiado grande"
    },
    {
      "code": 6015,
      "name": "SorteoTemprano",
      "msg": "Todavía no se puede sortear: espera unos segundos a que pase el slot del sorteo"
    },
    {
      "code": 6016,
      "name": "NoHaySorteo",
      "msg": "Este grupo no está esperando un sorteo"
    },
    {
      "code": 6017,
      "name": "GrupoNoTerminado",
      "msg": "El grupo todavía no terminó"
    },
    {
      "code": 6018,
      "name": "GarantiaYaRetirada",
      "msg": "Ya retiraste tu garantía"
    },
    {
      "code": 6019,
      "name": "NoSePuedeSalir",
      "msg": "Solo puedes salir mientras el grupo está abierto"
    }
  ],
  "types": [
    {
      "name": "AporteRecibido",
      "type": {
        "kind": "struct",
        "fields": [
          {
            "name": "grupo",
            "type": "pubkey"
          },
          {
            "name": "miembro",
            "type": "pubkey"
          },
          {
            "name": "ronda",
            "type": "u8"
          },
          {
            "name": "faltan",
            "type": "u8"
          }
        ]
      }
    },
    {
      "name": "Estado",
      "type": {
        "kind": "enum",
        "variants": [
          {
            "name": "Abierto"
          },
          {
            "name": "Sorteando"
          },
          {
            "name": "Activo"
          },
          {
            "name": "Terminado"
          }
        ]
      }
    },
    {
      "name": "GarantiaRetirada",
      "type": {
        "kind": "struct",
        "fields": [
          {
            "name": "grupo",
            "type": "pubkey"
          },
          {
            "name": "miembro",
            "type": "pubkey"
          },
          {
            "name": "monto",
            "type": "u64"
          }
        ]
      }
    },
    {
      "name": "Grupo",
      "docs": [
        "Todo el pasanaku vive en esta cuenta. Con 10 miembros como máximo, cabe en una sola (unos 1.000 bytes)."
      ],
      "type": {
        "kind": "struct",
        "fields": [
          {
            "name": "creador",
            "type": "pubkey"
          },
          {
            "name": "id",
            "type": "u64"
          },
          {
            "name": "mint",
            "docs": [
              "Token en el que se aporta (pUSDC en Devnet)."
            ],
            "type": "pubkey"
          },
          {
            "name": "aporte",
            "docs": [
              "Aporte por ronda, en unidades mínimas del token (1 pUSDC = 1_000_000)."
            ],
            "type": "u64"
          },
          {
            "name": "max_miembros",
            "type": "u8"
          },
          {
            "name": "modo",
            "type": {
              "defined": {
                "name": "Modo"
              }
            }
          },
          {
            "name": "estado",
            "type": {
              "defined": {
                "name": "Estado"
              }
            }
          },
          {
            "name": "duracion_ronda",
            "docs": [
              "Segundos que dura cada ronda."
            ],
            "type": "i64"
          },
          {
            "name": "ronda_actual",
            "docs": [
              "Ronda actual, contando desde 0. Cobra el miembro con ese turno."
            ],
            "type": "u8"
          },
          {
            "name": "fin_ronda",
            "docs": [
              "Momento (unix, segundos) en que vence la ronda actual."
            ],
            "type": "i64"
          },
          {
            "name": "slot_objetivo",
            "docs": [
              "Modo Sorteo: el sorteo usa el hash del primer slot que exista desde aquí en adelante."
            ],
            "type": "u64"
          },
          {
            "name": "sorteo_slot",
            "docs": [
              "Slot cuyo hash se usó en el sorteo (0 si no hubo sorteo). Cualquiera puede verificarlo."
            ],
            "type": "u64"
          },
          {
            "name": "sorteo_hash",
            "docs": [
              "Hash de ese slot."
            ],
            "type": {
              "array": [
                "u8",
                32
              ]
            }
          },
          {
            "name": "faltante",
            "docs": [
              "Suma de lo que las garantías no alcanzaron a cubrir (caso extremo; normalmente 0)."
            ],
            "type": "u64"
          },
          {
            "name": "bump",
            "type": "u8"
          },
          {
            "name": "bump_boveda",
            "type": "u8"
          },
          {
            "name": "miembros",
            "type": {
              "vec": {
                "defined": {
                  "name": "Miembro"
                }
              }
            }
          },
          {
            "name": "garantia_rondas",
            "docs": [
              "Tope de la garantía, en cuotas. 0 = garantía completa (\"blindada\": nadie puede irse con la plata).",
              "k > 0 = \"confianza\": cada uno deja como máximo k cuotas. Si alguien debe más que eso, el que cobra",
              "recibe menos y la diferencia queda en `faltante`. Va al final de la cuenta para que los grupos",
              "creados antes de este campo se sigan leyendo (allí vale 0, es decir, garantía completa)."
            ],
            "type": "u8"
          }
        ]
      }
    },
    {
      "name": "GrupoActivo",
      "type": {
        "kind": "struct",
        "fields": [
          {
            "name": "grupo",
            "type": "pubkey"
          },
          {
            "name": "fin_ronda",
            "type": "i64"
          }
        ]
      }
    },
    {
      "name": "GrupoCreado",
      "type": {
        "kind": "struct",
        "fields": [
          {
            "name": "grupo",
            "type": "pubkey"
          },
          {
            "name": "creador",
            "type": "pubkey"
          },
          {
            "name": "aporte",
            "type": "u64"
          },
          {
            "name": "max_miembros",
            "type": "u8"
          },
          {
            "name": "modo",
            "type": {
              "defined": {
                "name": "Modo"
              }
            }
          },
          {
            "name": "garantia_rondas",
            "docs": [
              "Tope de la garantía en cuotas (0 = completa)."
            ],
            "type": "u8"
          }
        ]
      }
    },
    {
      "name": "GrupoTerminado",
      "type": {
        "kind": "struct",
        "fields": [
          {
            "name": "grupo",
            "type": "pubkey"
          }
        ]
      }
    },
    {
      "name": "Miembro",
      "type": {
        "kind": "struct",
        "fields": [
          {
            "name": "wallet",
            "type": "pubkey"
          },
          {
            "name": "nombre",
            "type": "string"
          },
          {
            "name": "turno",
            "docs": [
              "Ronda en la que cobra, contando desde 0."
            ],
            "type": "u8"
          },
          {
            "name": "garantia",
            "docs": [
              "Garantía que sigue en la bóveda a su nombre."
            ],
            "type": "u64"
          },
          {
            "name": "deuda",
            "docs": [
              "Garantía que usó ANTES de cobrar. Se descuenta de su pozo para reponerla."
            ],
            "type": "u64"
          },
          {
            "name": "pagado",
            "docs": [
              "Pagó la ronda actual."
            ],
            "type": "bool"
          },
          {
            "name": "cobrado",
            "docs": [
              "Ya cobró su pozo."
            ],
            "type": "bool"
          },
          {
            "name": "veces_moroso",
            "type": "u8"
          },
          {
            "name": "garantia_retirada",
            "docs": [
              "Ya retiró su garantía al terminar el grupo."
            ],
            "type": "bool"
          }
        ]
      }
    },
    {
      "name": "MiembroSalio",
      "type": {
        "kind": "struct",
        "fields": [
          {
            "name": "grupo",
            "type": "pubkey"
          },
          {
            "name": "miembro",
            "type": "pubkey"
          },
          {
            "name": "garantia",
            "type": "u64"
          }
        ]
      }
    },
    {
      "name": "MiembroUnido",
      "type": {
        "kind": "struct",
        "fields": [
          {
            "name": "grupo",
            "type": "pubkey"
          },
          {
            "name": "miembro",
            "type": "pubkey"
          },
          {
            "name": "turno",
            "type": "u8"
          },
          {
            "name": "garantia",
            "type": "u64"
          }
        ]
      }
    },
    {
      "name": "Modo",
      "docs": [
        "Cómo se reparten los turnos de cobro."
      ],
      "type": {
        "kind": "enum",
        "variants": [
          {
            "name": "TurnoElegido"
          },
          {
            "name": "Sorteo"
          }
        ]
      }
    },
    {
      "name": "MorosoCubierto",
      "type": {
        "kind": "struct",
        "fields": [
          {
            "name": "grupo",
            "type": "pubkey"
          },
          {
            "name": "miembro",
            "type": "pubkey"
          },
          {
            "name": "ronda",
            "type": "u8"
          },
          {
            "name": "cubierto",
            "docs": [
              "Lo que puso la garantía."
            ],
            "type": "u64"
          },
          {
            "name": "faltante",
            "docs": [
              "Lo que no alcanzó a cubrir la garantía (caso extremo; normalmente 0)."
            ],
            "type": "u64"
          }
        ]
      }
    },
    {
      "name": "PozoPagado",
      "type": {
        "kind": "struct",
        "fields": [
          {
            "name": "grupo",
            "type": "pubkey"
          },
          {
            "name": "beneficiario",
            "type": "pubkey"
          },
          {
            "name": "ronda",
            "type": "u8"
          },
          {
            "name": "monto",
            "docs": [
              "Lo que recibió el beneficiario."
            ],
            "type": "u64"
          },
          {
            "name": "descuento",
            "docs": [
              "Lo que se le descontó para reponer la garantía que usó antes de cobrar."
            ],
            "type": "u64"
          }
        ]
      }
    },
    {
      "name": "SorteoReprogramado",
      "docs": [
        "El slot del sorteo ya salió de la ventana de SlotHashes: se eligió uno nuevo."
      ],
      "type": {
        "kind": "struct",
        "fields": [
          {
            "name": "grupo",
            "type": "pubkey"
          },
          {
            "name": "slot_objetivo",
            "type": "u64"
          }
        ]
      }
    },
    {
      "name": "TurnosSorteados",
      "docs": [
        "Se sortearon los turnos con el hash de `slot`. Cualquiera puede repetir el cálculo y verificarlo."
      ],
      "type": {
        "kind": "struct",
        "fields": [
          {
            "name": "grupo",
            "type": "pubkey"
          },
          {
            "name": "slot",
            "type": "u64"
          },
          {
            "name": "hash",
            "type": {
              "array": [
                "u8",
                32
              ]
            }
          },
          {
            "name": "turnos",
            "docs": [
              "Turno de cada miembro, en el orden en que se unieron."
            ],
            "type": "bytes"
          },
          {
            "name": "fin_ronda",
            "type": "i64"
          }
        ]
      }
    }
  ],
  "constants": [
    {
      "name": "DISTANCIA_SORTEO",
      "docs": [
        "El sorteo usa el hash de un slot que todavía no existe cuando se llena el grupo:",
        "slot de llenado + esta distancia (unos 4 segundos). Así nadie conoce el resultado de antemano."
      ],
      "type": "u64",
      "value": "10"
    },
    {
      "name": "DURACION_MAX",
      "docs": [
        "Duración máxima de una ronda: 31 días."
      ],
      "type": "i64",
      "value": "2678400"
    },
    {
      "name": "DURACION_MIN",
      "docs": [
        "Duración mínima de una ronda, en segundos (corta para poder probar en Devnet)."
      ],
      "type": "i64",
      "value": "10"
    },
    {
      "name": "MAX_MIEMBROS",
      "type": "u8",
      "value": "10"
    },
    {
      "name": "MIN_MIEMBROS",
      "type": "u8",
      "value": "2"
    },
    {
      "name": "SEMILLA_BOVEDA",
      "docs": [
        "Semilla de la bóveda de tokens: [\"boveda\", grupo]."
      ],
      "type": "bytes",
      "value": "[98, 111, 118, 101, 100, 97]"
    },
    {
      "name": "SEMILLA_GRUPO",
      "docs": [
        "Semilla de la cuenta Grupo: [\"grupo\", creador, id]."
      ],
      "type": "bytes",
      "value": "[103, 114, 117, 112, 111]"
    }
  ]
} as unknown as Pasanaku;
