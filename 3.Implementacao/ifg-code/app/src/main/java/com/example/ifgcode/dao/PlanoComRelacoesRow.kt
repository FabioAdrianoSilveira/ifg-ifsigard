package com.example.ifgcode.dao

import com.example.ifgcode.model.Perfil
import com.example.ifgcode.model.StatusReposicao
import com.example.ifgcode.model.Turno
import java.time.LocalDate

data class PlanoComRelacoesRow(
    val planoCodigo: Long,
    val dataPrevista: LocalDate?,
    val sala: String,
    val observacoes: String,
    val status: StatusReposicao,
    val ausenciaCodigo: Long,
    val dataAusencia: LocalDate,
    val motivo: String,
    val dataRegistro: LocalDate,
    val disciplinaCodigo: Long,
    val disciplinaSigla: String,
    val disciplinaNome: String,
    val cargaHoraria: Int,
    val turno: Turno,
    val turmaCodigo: Long,
    val turmaSigla: String,
    val semestre: Int,
    val cursoId: Long,
    val cursoNome: String,
    val docenteProntuario: Long,
    val docenteNome: String,
    val docenteEmail: String,
    val docenteAtivo: Boolean,
    val docentePerfil: Perfil
)