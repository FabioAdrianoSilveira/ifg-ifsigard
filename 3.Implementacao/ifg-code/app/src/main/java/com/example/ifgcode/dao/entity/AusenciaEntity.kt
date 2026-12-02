package com.example.ifgcode.dao.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(
    tableName = "ausencias",
    foreignKeys = [
        ForeignKey(
            entity = DisciplinaEntity::class,
            parentColumns = ["codigo"],
            childColumns = ["disciplinaCodigo"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["prontuario"],
            childColumns = ["docenteProntuario"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("disciplinaCodigo"), Index("docenteProntuario")]
)
data class AusenciaEntity(
    @PrimaryKey(autoGenerate = true) val codigo: Long = 0L,
    val dataAusencia: LocalDate,
    val motivo: String,
    val dataRegistro: LocalDate,
    val disciplinaCodigo: Long,
    val docenteProntuario: Long
)