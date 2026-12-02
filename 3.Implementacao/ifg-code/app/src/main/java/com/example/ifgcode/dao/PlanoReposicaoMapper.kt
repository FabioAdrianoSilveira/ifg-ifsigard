package com.example.ifgcode.dao

import com.example.ifgcode.model.Ausencia
import com.example.ifgcode.model.Curso
import com.example.ifgcode.model.Disciplina
import com.example.ifgcode.model.PlanoReposicao
import com.example.ifgcode.model.Turma
import com.example.ifgcode.model.Usuario

fun PlanoComRelacoesRow.toPlanoReposicao(): PlanoReposicao {
    val curso = Curso(id = cursoId, nome = cursoNome)
    val turma = Turma(codigo = turmaCodigo, sigla = turmaSigla, semestre = semestre, curso = curso)
    val docente = Usuario(
        prontuario = docenteProntuario,
        nome = docenteNome,
        email = docenteEmail,
        ativo = docenteAtivo,
        perfil = docentePerfil
    )
    val disciplina = Disciplina(
        codigo = disciplinaCodigo,
        sigla = disciplinaSigla,
        nome = disciplinaNome,
        cargaHoraria = cargaHoraria,
        turno = turno,
        turma = turma,
        docente = docente
    )
    val ausencia = Ausencia(
        codigo = ausenciaCodigo,
        dataAusencia = dataAusencia,
        motivo = motivo,
        dataRegistro = dataRegistro,
        disciplina = disciplina,
        docente = docente
    )
    return PlanoReposicao(
        codigo = planoCodigo,
        dataPrevista = dataPrevista,
        sala = sala,
        observacoes = observacoes,
        status = status,
        ausencia = ausencia
    )
}