package com.example.ifgcode.model

import java.time.LocalDate

data class PlanoReposicao(
    val codigo: Long,
    val dataPrevista: LocalDate?,
    val sala: String,
    val observacoes: String,
    val status: StatusReposicao,
    val ausencia: Ausencia
)