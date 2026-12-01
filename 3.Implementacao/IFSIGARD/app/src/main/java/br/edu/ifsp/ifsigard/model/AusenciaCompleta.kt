package br.edu.ifsp.ifsigard.model

import androidx.room3.Embedded
import androidx.room3.Relation

/** Disciplina acompanhada da sua Turma (relação aninhada usada por AusenciaCompleta). */
data class DisciplinaComTurma(
    @Embedded
    val disciplina: Disciplina,
    @Relation(
        entity = Turma::class,
        parentColumns = ["turmaCodigo"],
        entityColumns = ["codigo"]
    )
    val turma: Turma?
)

/**
 * Projeção relacional (@Embedded + @Relation) que une Ausencia, Disciplina, Turma,
 * Docente e PlanoReposicao para exibição no quadro de ausências.
 */
data class AusenciaCompleta(
    @Embedded
    val ausencia: Ausencia,
    @Relation(
        entity = Disciplina::class,
        parentColumns = ["disciplinaCodigo"],
        entityColumns = ["codigo"]
    )
    val disciplinaComTurma: DisciplinaComTurma?,
    @Relation(
        entity = Usuario::class,
        parentColumns = ["docenteProntuario"],
        entityColumns = ["prontuario"]
    )
    val docente: Usuario?,
    @Relation(
        entity = PlanoReposicao::class,
        parentColumns = ["codigo"],
        entityColumns = ["ausenciaCodigo"]
    )
    val plano: PlanoReposicao?
)

/* Propriedades derivadas declaradas como extensões para não interferirem no mapeamento do Room. */
val AusenciaCompleta.disciplina: Disciplina? get() = disciplinaComTurma?.disciplina
val AusenciaCompleta.turma: Turma? get() = disciplinaComTurma?.turma

/** Status efetivo: sem plano vinculado é tratado como PENDENTE. */
val AusenciaCompleta.status: StatusReposicao get() = plano?.status ?: StatusReposicao.PENDENTE
