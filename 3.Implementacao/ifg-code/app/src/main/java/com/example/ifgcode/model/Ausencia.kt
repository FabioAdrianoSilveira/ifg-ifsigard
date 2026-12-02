package com.example.ifgcode.model

import java.time.LocalDate

data class Ausencia(
    val codigo: Long,
    val dataAusencia: LocalDate,
    val motivo: String,
    val dataRegistro: LocalDate,
    val disciplina: Disciplina,
    val docente: Usuario
)