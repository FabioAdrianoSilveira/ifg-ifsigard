package com.example.ifgcode.service

import com.example.ifgcode.model.StatusReposicao

data class FiltroAusencias(
    val status: StatusReposicao? = null,
    val turmaSigla: String? = null,
    val disciplinaSigla: String? = null,
    val buscaData: String = ""
)