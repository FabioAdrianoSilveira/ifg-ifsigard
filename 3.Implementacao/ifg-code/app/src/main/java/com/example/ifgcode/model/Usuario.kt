package com.example.ifgcode.model

data class Usuario(
    val prontuario: Long,
    val nome: String,
    val email: String,
    val ativo: Boolean,
    val perfil: Perfil
)