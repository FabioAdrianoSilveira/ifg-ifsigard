package com.example.ifgcode.dao.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "turmas",
    foreignKeys = [
        ForeignKey(
            entity = CursoEntity::class,
            parentColumns = ["id"],
            childColumns = ["cursoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cursoId")]
)
data class TurmaEntity(
    @PrimaryKey(autoGenerate = true) val codigo: Long = 0L,
    val sigla: String,
    val semestre: Int,
    val cursoId: Long
)