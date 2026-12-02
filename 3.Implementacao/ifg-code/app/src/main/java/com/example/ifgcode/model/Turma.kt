package com.example.ifgcode.model

data class Turma(
    val codigo: Long,
    val sigla: String,
    val semestre: Int,
    val curso: Curso
)