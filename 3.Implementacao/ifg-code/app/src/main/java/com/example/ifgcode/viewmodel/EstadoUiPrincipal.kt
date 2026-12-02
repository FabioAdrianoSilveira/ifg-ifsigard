package com.example.ifgcode.viewmodel

import com.example.ifgcode.model.CampoFormulario
import com.example.ifgcode.model.PlanoReposicao
import com.example.ifgcode.model.StatusReposicao
import com.example.ifgcode.model.Usuario
import com.example.ifgcode.service.FiltroAusencias

data class EstadoUiPrincipal(
    val usuarioLogado: Usuario? = null,
    val filtro: FiltroAusencias = FiltroAusencias(),
    val erroLogin: String? = null,
    val disciplinaSelecionadaCodigo: Long? = null,
    val dataAusenciaTexto: String = "",
    val motivoTexto: String = "",
    val dataPrevistaTexto: String = "",
    val salaTexto: String = "",
    val observacoesTexto: String = "",
    val errosFormulario: Map<CampoFormulario, String> = emptyMap(),
    val planoEmEdicao: PlanoReposicao? = null,
    val edicaoDataPrevistaTexto: String = "",
    val edicaoSalaTexto: String = "",
    val edicaoObservacoesTexto: String = "",
    val edicaoStatus: StatusReposicao = StatusReposicao.PENDENTE,
    val erroEdicaoPlano: String? = null
)