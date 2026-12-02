package com.example.ifgcode.model

data class Disciplina(
    val codigo: Long,
    val sigla: String,
    val nome: String,
    val cargaHoraria: Int,
    val turno: Turno,
    val turma: Turma,
    val docente: Usuario
)