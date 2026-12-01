package br.edu.ifsp.ifsigard.model

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import java.time.LocalDate

/**
 * Classe de domínio Ausencia — tabela `ausencias`.
 * [PREMISSA P05]: Planejada quando dataAusencia > dataRegistro; Emergencial caso contrário.
 */
@Entity(
    tableName = "ausencias",
    foreignKeys = [
        ForeignKey(
            entity = Disciplina::class,
            parentColumns = ["codigo"],
            childColumns = ["disciplinaCodigo"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Usuario::class,
            parentColumns = ["prontuario"],
            childColumns = ["docenteProntuario"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index(value = ["disciplinaCodigo"]), Index(value = ["docenteProntuario"])]
)
data class Ausencia(
    @PrimaryKey(autoGenerate = true)
    val codigo: Long = 0,
    val dataAusencia: LocalDate,
    val motivo: String,
    val dataRegistro: LocalDate,
    val disciplinaCodigo: Long,
    val docenteProntuario: Long
)

/** Classificação derivada (TAP item 6): planejada x emergencial (fora da entidade p/ o Room ignorar). */
val Ausencia.planejada: Boolean
    get() = dataAusencia.isAfter(dataRegistro)
