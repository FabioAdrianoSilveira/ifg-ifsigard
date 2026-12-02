package com.example.ifgcode.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ifgcode.dao.AusenciaDao
import com.example.ifgcode.dao.PlanoReposicaoDao
import com.example.ifgcode.dao.toPlanoReposicao
import com.example.ifgcode.model.CampoFormulario
import com.example.ifgcode.model.PlanoReposicao
import com.example.ifgcode.model.StatusReposicao
import com.example.ifgcode.service.AusenciaService
import com.example.ifgcode.service.FiltroAusencias
import com.example.ifgcode.service.ValidacaoDominioException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AusenciaViewModel(
    private val service: AusenciaService,
    ausenciaDao: AusenciaDao,
    planoReposicaoDao: PlanoReposicaoDao
) : ViewModel() {

    private val _estadoUi = MutableStateFlow(EstadoUiPrincipal())
    val estadoUi: StateFlow<EstadoUiPrincipal> = _estadoUi.asStateFlow()

    private val _mensagens = MutableSharedFlow<String>()
    val mensagens: SharedFlow<String> = _mensagens.asSharedFlow()

    private val planosDomainFlow = planoReposicaoDao
        .observarPlanosComRelacoes()
        .map { linhas -> linhas.map { it.toPlanoReposicao() } }

    val dadosQuadro: StateFlow<DadosQuadro> = combine(
        planosDomainFlow,
        ausenciaDao.observarCursosEntity(),
        ausenciaDao.observarTurmasEntity(),
        ausenciaDao.observarDisciplinasEntity(),
        ausenciaDao.observarUsuariosAtivos(),
        _estadoUi
    ) { valores ->
        @Suppress("UNCHECKED_CAST")
        val planos = valores[0] as List<PlanoReposicao>
        @Suppress("UNCHECKED_CAST")
        val cursos = valores[1] as List<com.example.ifgcode.dao.entity.CursoEntity>
        @Suppress("UNCHECKED_CAST")
        val turmas = valores[2] as List<com.example.ifgcode.dao.entity.TurmaEntity>
        @Suppress("UNCHECKED_CAST")
        val disciplinas = valores[3] as List<com.example.ifgcode.dao.entity.DisciplinaEntity>
        @Suppress("UNCHECKED_CAST")
        val usuarios = valores[4] as List<com.example.ifgcode.model.Usuario>
        val ui = valores[5] as EstadoUiPrincipal

        DadosQuadro(
            planos = service.filtrarPlanos(planos, ui.filtro),
            cursos = cursos,
            turmas = turmas,
            disciplinas = disciplinas,
            usuarios = usuarios
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DadosQuadro()
    )

    fun entrarComProntuario(prontuarioTexto: String) {
        viewModelScope.launch {
            try {
                val usuario = service.autenticarPorProntuario(prontuarioTexto)
                _estadoUi.update { it.copy(usuarioLogado = usuario, erroLogin = null) }
                _mensagens.emit("Bem-vindo(a), ${usuario.nome}.")
            } catch (e: ValidacaoDominioException) {
                _estadoUi.update { it.copy(erroLogin = e.message) }
            } catch (e: IllegalArgumentException) {
                _estadoUi.update { it.copy(erroLogin = e.message ?: "Prontuário inválido.") }
            }
        }
    }

    fun sair() {
        _estadoUi.update {
            it.copy(
                usuarioLogado = null,
                erroLogin = null,
                planoEmEdicao = null,
                errosFormulario = emptyMap()
            )
        }
    }

    fun atualizarFiltroStatus(status: StatusReposicao?) {
        _estadoUi.update { it.copy(filtro = it.filtro.copy(status = status)) }
    }

    fun atualizarFiltroTurma(turmaSigla: String?) {
        _estadoUi.update { it.copy(filtro = it.filtro.copy(turmaSigla = turmaSigla)) }
    }

    fun atualizarFiltroDisciplina(disciplinaSigla: String?) {
        _estadoUi.update { it.copy(filtro = it.filtro.copy(disciplinaSigla = disciplinaSigla)) }
    }

    fun atualizarBuscaData(texto: String) {
        _estadoUi.update { it.copy(filtro = it.filtro.copy(buscaData = texto)) }
    }

    fun limparFiltros() {
        _estadoUi.update { it.copy(filtro = FiltroAusencias()) }
    }

    fun aoMudarDisciplina(codigo: Long?) {
        _estadoUi.update {
            it.copy(
                disciplinaSelecionadaCodigo = codigo,
                errosFormulario = it.errosFormulario - CampoFormulario.DISCIPLINA
            )
        }
    }

    fun aoMudarDataAusencia(valor: String) {
        _estadoUi.update {
            it.copy(
                dataAusenciaTexto = valor,
                errosFormulario = it.errosFormulario - CampoFormulario.DATA_AUSENCIA
            )
        }
    }

    fun aoMudarMotivo(valor: String) {
        _estadoUi.update {
            it.copy(
                motivoTexto = valor,
                errosFormulario = it.errosFormulario - CampoFormulario.MOTIVO
            )
        }
    }

    fun aoMudarDataPrevista(valor: String) {
        _estadoUi.update {
            it.copy(
                dataPrevistaTexto = valor,
                errosFormulario = it.errosFormulario - CampoFormulario.DATA_PREVISAO
            )
        }
    }

    fun aoMudarSala(valor: String) {
        _estadoUi.update {
            it.copy(
                salaTexto = valor,
                errosFormulario = it.errosFormulario - CampoFormulario.SALA
            )
        }
    }

    fun aoMudarObservacoes(valor: String) {
        _estadoUi.update {
            it.copy(
                observacoesTexto = valor,
                errosFormulario = it.errosFormulario - CampoFormulario.OBSERVACOES
            )
        }
    }

    fun salvarAusenciaEPlano(aoSucesso: () -> Unit) {
        val usuario = _estadoUi.value.usuarioLogado ?: return
        val atual = _estadoUi.value
        viewModelScope.launch {
            try {
                service.registrarAusenciaComPlanoObrigatorio(
                    usuarioLogado = usuario,
                    disciplinaCodigo = atual.disciplinaSelecionadaCodigo,
                    dataAusenciaTexto = atual.dataAusenciaTexto,
                    motivoTexto = atual.motivoTexto,
                    dataPrevistaTexto = atual.dataPrevistaTexto,
                    salaTexto = atual.salaTexto,
                    observacoesTexto = atual.observacoesTexto
                )
                _estadoUi.update {
                    it.copy(
                        disciplinaSelecionadaCodigo = null,
                        dataAusenciaTexto = "",
                        motivoTexto = "",
                        dataPrevistaTexto = "",
                        salaTexto = "",
                        observacoesTexto = "",
                        errosFormulario = emptyMap()
                    )
                }
                _mensagens.emit("Ausência registrada e plano de reposição criado!")
                aoSucesso()
            } catch (e: ValidacaoDominioException) {
                _estadoUi.update { it.copy(errosFormulario = mapOf(e.campo to e.message)) }
                _mensagens.emit(e.message)
            }
        }
    }

    fun abrirEditorPlano(plano: PlanoReposicao) {
        _estadoUi.update {
            it.copy(
                planoEmEdicao = plano,
                edicaoDataPrevistaTexto = plano.dataPrevista?.toString().orEmpty(),
                edicaoSalaTexto = plano.sala,
                edicaoObservacoesTexto = plano.observacoes,
                edicaoStatus = plano.status,
                erroEdicaoPlano = null
            )
        }
    }

    fun fecharEditorPlano() {
        _estadoUi.update { it.copy(planoEmEdicao = null, erroEdicaoPlano = null) }
    }

    fun aoMudarEdicaoDataPrevista(valor: String) {
        _estadoUi.update { it.copy(edicaoDataPrevistaTexto = valor, erroEdicaoPlano = null) }
    }

    fun aoMudarEdicaoSala(valor: String) {
        _estadoUi.update { it.copy(edicaoSalaTexto = valor, erroEdicaoPlano = null) }
    }

    fun aoMudarEdicaoObservacoes(valor: String) {
        _estadoUi.update { it.copy(edicaoObservacoesTexto = valor, erroEdicaoPlano = null) }
    }

    fun aoMudarEdicaoStatus(status: StatusReposicao) {
        _estadoUi.update { it.copy(edicaoStatus = status, erroEdicaoPlano = null) }
    }

    fun salvarEdicaoPlano() {
        val usuario = _estadoUi.value.usuarioLogado ?: return
        val plano = _estadoUi.value.planoEmEdicao ?: return
        val atual = _estadoUi.value

        viewModelScope.launch {
            try {
                service.atualizarPlanoReposicao(
                    usuarioLogado = usuario,
                    plano = plano,
                    dataPrevistaTexto = atual.edicaoDataPrevistaTexto,
                    salaTexto = atual.edicaoSalaTexto,
                    observacoesTexto = atual.edicaoObservacoesTexto,
                    novoStatus = atual.edicaoStatus
                )
                _estadoUi.update { it.copy(planoEmEdicao = null, erroEdicaoPlano = null) }
                _mensagens.emit("Plano de reposição atualizado com sucesso.")
            } catch (e: ValidacaoDominioException) {
                _estadoUi.update { it.copy(erroEdicaoPlano = e.message) }
                _mensagens.emit(e.message)
            }
        }
    }

    fun cancelarAusencia(plano: PlanoReposicao) {
        val usuario = _estadoUi.value.usuarioLogado ?: return
        viewModelScope.launch {
            try {
                service.cancelarAusencia(usuario, plano)
                _mensagens.emit("Ausência #${plano.ausencia.codigo} marcada como cancelada.")
            } catch (e: ValidacaoDominioException) {
                _mensagens.emit(e.message)
            }
        }
    }
}