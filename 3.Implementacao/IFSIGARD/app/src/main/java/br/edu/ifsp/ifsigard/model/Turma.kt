package br.edu.ifsp.ifsigard.model

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

/** Classe de domínio Turma — tabela `turmas` (Turma 0..* -> 1 Curso). */
@Entity(
    tableName = "turmas",
    foreignKeys = [
        ForeignKey(
            entity = Curso::class,
            parentColumns = ["id"],
            childColumns = ["cursoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["cursoId"])]
)
data class Turma(
    @PrimaryKey(autoGenerate = true)
    val codigo: Long = 0,
    val sigla: String,
    val semestre: Int,
    val cursoId: Long
)
