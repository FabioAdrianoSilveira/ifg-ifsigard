package com.example.ifgcode.dao.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cursos")
data class CursoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val nome: String
)