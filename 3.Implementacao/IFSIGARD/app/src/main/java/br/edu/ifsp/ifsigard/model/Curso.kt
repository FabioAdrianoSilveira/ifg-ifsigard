package br.edu.ifsp.ifsigard.model

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/** Classe de domínio Curso — tabela `cursos`. */
@Entity(tableName = "cursos")
data class Curso(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val nome: String
)
