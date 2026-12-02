package com.example.ifgcode.dao.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.ifgcode.model.StatusReposicao
import java.time.LocalDate

@Entity(
    tableName = "planos_reposicao",
    foreignKeys = [
        ForeignKey(
            entity = AusenciaEntity::class,
            parentColumns = ["codigo"],
            childColumns = ["ausenciaCodigo"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["ausenciaCodigo"], unique = true)]
)
data class PlanoReposicaoEntity(
    @PrimaryKey(autoGenerate = true) val codigo: Long = 0L,
    val dataPrevista: LocalDate?,
    val sala: String,
    val observacoes: String,
    val status: StatusReposicao,
    val ausenciaCodigo: Long
)