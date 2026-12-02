package com.example.ifgcode.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ifgcode.viewmodel.AusenciaViewModel

@Composable
fun IfsigardAppRoot(viewModel: AusenciaViewModel) {
    val estadoUi by viewModel.estadoUi.collectAsStateWithLifecycle()
    val dadosQuadro by viewModel.dadosQuadro.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var telaRegistroAberta by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.mensagens.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val usuario = estadoUi.usuarioLogado
    if (usuario == null) {
        LoginScreen(
            estadoUi = estadoUi,
            dadosQuadro = dadosQuadro,
            snackbarHostState = snackbarHostState,
            onEntrar = viewModel::entrarComProntuario
        )
    } else if (telaRegistroAberta) {
        RegistroAusenciaScreen(
            estadoUi = estadoUi,
            dadosQuadro = dadosQuadro,
            snackbarHostState = snackbarHostState,
            onVoltar = { telaRegistroAberta = false },
            onSelecionarDisciplina = viewModel::aoMudarDisciplina,
            onMudarDataAusencia = viewModel::aoMudarDataAusencia,
            onMudarMotivo = viewModel::aoMudarMotivo,
            onMudarDataPrevista = viewModel::aoMudarDataPrevista,
            onMudarSala = viewModel::aoMudarSala,
            onMudarObservacoes = viewModel::aoMudarObservacoes,
            onSalvar = {
                viewModel.salvarAusenciaEPlano {
                    telaRegistroAberta = false
                }
            }
        )
    } else {
        QuadroAusenciaScreen(
            estadoUi = estadoUi,
            dadosQuadro = dadosQuadro,
            snackbarHostState = snackbarHostState,
            onSair = viewModel::sair,
            onAbrirRegistro = { telaRegistroAberta = true },
            onFiltrarStatus = viewModel::atualizarFiltroStatus,
            onFiltrarTurma = viewModel::atualizarFiltroTurma,
            onFiltrarDisciplina = viewModel::atualizarFiltroDisciplina,
            onBuscarData = viewModel::atualizarBuscaData,
            onLimparFiltros = viewModel::limparFiltros,
            onAbrirEditorPlano = viewModel::abrirEditorPlano,
            onFecharEditorPlano = viewModel::fecharEditorPlano,
            onMudarEdicaoDataPrevista = viewModel::aoMudarEdicaoDataPrevista,
            onMudarEdicaoSala = viewModel::aoMudarEdicaoSala,
            onMudarEdicaoObservacoes = viewModel::aoMudarEdicaoObservacoes,
            onMudarEdicaoStatus = viewModel::aoMudarEdicaoStatus,
            onSalvarEdicaoPlano = viewModel::salvarEdicaoPlano,
            onCancelarAusencia = viewModel::cancelarAusencia
        )
    }
}