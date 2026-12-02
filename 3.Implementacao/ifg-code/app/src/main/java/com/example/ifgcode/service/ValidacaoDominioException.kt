package com.example.ifgcode.service

import com.example.ifgcode.model.CampoFormulario

class ValidacaoDominioException(
    val campo: CampoFormulario,
    override val message: String
) : Exception(message)