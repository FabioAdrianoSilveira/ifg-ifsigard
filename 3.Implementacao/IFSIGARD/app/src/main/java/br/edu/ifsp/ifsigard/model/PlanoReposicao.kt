package br.edu.ifsp.ifsigard.model

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import java.time.LocalDate

/**
 * Classe de domínio PlanoReposicao — tabela `planos_reposicao`.
 * Relação 1:1 com Ausencia garantida pelo índice único em ausenciaCodigo ([PREMISSA P04]).
 * `sala` guarda sala física ou modalidade ("LAB 03", "ONLINE / MOODLE") e
 * `observacoes` guarda horário/orientações ([PREMISSA P05]).
 */
@Entity(
    tableName = "planos_reposicao",
    foreignKeys = [
        ForeignKey(
            entity = Ausencia::class,
            parentColumns = ["codigo"],
            childColumns = ["ausenciaCodigo"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["ausenciaCodigo"], unique = true)]
)
data class PlanoReposicao(
    @PrimaryKey(autoGenerate = true)
    val codigo: Long = 0,
    val dataPrevista: LocalDate? = null,
    val sala: String = "",
    val observacoes: String = "",
    val status: StatusReposicao = StatusReposicao.PENDENTE,
    val validadoCoordenacao: Boolean = false,
    val ausenciaCodigo: Long
)
