package com.example.ifgcode.viewmodel

import com.example.ifgcode.dao.entity.CursoEntity
import com.example.ifgcode.dao.entity.DisciplinaEntity
import com.example.ifgcode.dao.entity.TurmaEntity
import com.example.ifgcode.model.PlanoReposicao
import com.example.ifgcode.model.Usuario

data class DadosQuadro(
    val planos: List<PlanoReposicao> = emptyList(),
    val cursos: List<CursoEntity> = emptyList(),
    val turmas: List<TurmaEntity> = emptyList(),
    val disciplinas: List<DisciplinaEntity> = emptyList(),
    val usuarios: List<Usuario> = emptyList()
)