package br.edu.ifsp.ifsigard.model

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

/** Classe de domínio Disciplina — tabela `disciplinas`. */
@Entity(
    tableName = "disciplinas",
    foreignKeys = [
        ForeignKey(
            entity = Turma::class,
            parentColumns = ["codigo"],
            childColumns = ["turmaCodigo"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Usuario::class,
            parentColumns = ["prontuario"],
            childColumns = ["docenteProntuario"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index(value = ["turmaCodigo"]), Index(value = ["docenteProntuario"])]
)
data class Disciplina(
    @PrimaryKey(autoGenerate = true)
    val codigo: Long = 0,
    val sigla: String,
    val nome: String,
    val cargaHoraria: Int,
    val turno: Turno,
    val turmaCodigo: Long,
    val docenteProntuario: Long
)
