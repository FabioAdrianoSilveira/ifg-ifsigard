package br.edu.ifsp.ifsigard.model

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * Classe de domínio Usuario — tabela `usuarios`.
 * O prontuário é informado pelo domínio (ex.: 301001), não é autogerado.
 * [PREMISSA P02]: não há atributo senha no Modelo de Objetos.
 */
@Entity(
    tableName = "usuarios",
    foreignKeys = [
        ForeignKey(
            entity = Turma::class,
            parentColumns = ["codigo"],
            childColumns = ["turmaCodigo"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["email"], unique = true),
        Index(value = ["turmaCodigo"])
    ]
)
data class Usuario(
    @PrimaryKey
    val prontuario: Long,
    val nome: String,
    val email: String,
    val ativo: Boolean = true,
    val perfil: Perfil,
    val turmaCodigo: Long? = null
)
