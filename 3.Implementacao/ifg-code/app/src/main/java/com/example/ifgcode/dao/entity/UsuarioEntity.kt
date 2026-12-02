package com.example.ifgcode.dao.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.ifgcode.model.Perfil

@Entity(tableName = "usuarios")
data class UsuarioEntity(
    @PrimaryKey val prontuario: Long,
    val nome: String,
    val email: String,
    val ativo: Boolean,
    val perfil: Perfil
)