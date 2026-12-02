package com.example.ifgcode.dao.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.ifgcode.model.Turno

@Entity(
    tableName = "disciplinas",
    foreignKeys = [
        ForeignKey(
            entity = TurmaEntity::class,
            parentColumns = ["codigo"],
            childColumns = ["turmaCodigo"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["prontuario"],
            childColumns = ["docenteProntuario"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("turmaCodigo"), Index("docenteProntuario")]
)
data class DisciplinaEntity(
    @PrimaryKey(autoGenerate = true) val codigo: Long = 0L,
    val sigla: String,
    val nome: String,
    val cargaHoraria: Int,
    val turno: Turno,
    val turmaCodigo: Long,
    val docenteProntuario: Long
)