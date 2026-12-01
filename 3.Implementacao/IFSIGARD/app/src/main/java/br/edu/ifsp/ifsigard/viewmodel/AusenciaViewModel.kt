package br.edu.ifsp.ifsigard.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import br.edu.ifsp.ifsigard.model.AusenciaCompleta
import br.edu.ifsp.ifsigard.model.Disciplina
import br.edu.ifsp.ifsigard.model.FiltroAusencia
import br.edu.ifsp.ifsigard.model.FiltroPainel
import br.edu.ifsp.ifsigard.model.PainelCoordenacao
import br.edu.ifsp.ifsigard.model.RelatorioConteudo
import br.edu.ifsp.ifsigard.model.RelatorioInfo
import br.edu.ifsp.ifsigard.model.StatusReposicao
import br.edu.ifsp.ifsigard.model.Turma
import br.edu.ifsp.ifsigard.model.Usuario
import br.edu.ifsp.ifsigard.model.turma
import br.edu.ifsp.ifsigard.service.AusenciaService
import br.edu.ifsp.ifsigard.service.CampoFormulario
import br.edu.ifsp.ifsigard.service.DadosAusencia
import br.edu.ifsp.ifsigard.service.DadosPlano
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Componente central do Modelo de Arquitetura (pkg 3.Arquitetura):
 * conecta as telas Compose (QuadroAusenciaScreen, RegistroAusenciaScreen,
 * PlanoReposicaoScreen, ValidacaoReposicaoScreen) ao [AusenciaService].
 */
class AusenciaViewModel(
    private val ausenciaService: AusenciaService
) : ViewModel() {

    private val _filtroAtual = MutableStateFlow(FiltroAusencia())
    val filtroAtual: StateFlow<FiltroAusencia> = _filtroAtual.asStateFlow()

    private val _filtroPainel = MutableStateFlow(FiltroPainel())
    val filtroPainel: StateFlow<FiltroPainel> = _filtroPainel.asStateFlow()

    private val _estadoFormulario = MutableStateFlow<EstadoFormulario>(EstadoFormulario.Inicial)
    val estadoFormulario: StateFlow<EstadoFormulario> = _estadoFormulario.asStateFlow()

    private val _relatoriosSalvos = MutableStateFlow<List<RelatorioInfo>>(emptyList())
    val relatoriosSalvos: StateFlow<List<RelatorioInfo>> = _relatoriosSalvos.asStateFlow()

    private val _relatorioAberto = MutableStateFlow<RelatorioConteudo?>(null)
    val relatorioAberto: StateFlow<RelatorioConteudo?> = _relatorioAberto.asStateFlow()

    private val _ultimosLogsAuditoria = MutableStateFlow<List<String>>(emptyList())
    val ultimosLogsAuditoria: StateFlow<List<String>> = _ultimosLogsAuditoria.asStateFlow()

    /** Lista completa reativa vinda diretamente do Room. */
    val todasAusencias: StateFlow<List<AusenciaCompleta>> = ausenciaService.observarAusenciasCompletas()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    /**
     * Lista filtrada reativa para a QuadroAusenciaScreen (Aula A13, Slides 13 e 14).
     * Inicia em [EstadoListaAusencias.Carregando] para eliminar o piscar de lista vazia.
     */
    val estadoLista: StateFlow<EstadoListaAusencias> = combine(
        ausenciaService.observarAusenciasCompletas(),
        _filtroAtual
    ) { lista, filtro ->
        EstadoListaAusencias.Pronta(ausenciaService.aplicarFiltros(lista, filtro))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EstadoListaAusencias.Carregando
    )

    val turmas: StateFlow<List<Turma>> = ausenciaService.observarTurmas()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val disciplinas: StateFlow<List<Disciplina>> = ausenciaService.observarDisciplinas()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    /** Indicadores semestrais da Coordenação recalculados reativamente conforme a turma selecionada. */
    val painelCoordenacao: StateFlow<PainelCoordenacao> = combine(
        ausenciaService.observarAusenciasCompletas(),
        _filtroPainel
    ) { lista, escopo ->
        val recorte = if (escopo.turmaCodigo == null) {
            lista
        } else {
            lista.filter { it.turma?.codigo == escopo.turmaCodigo }
        }
        ausenciaService.calcularPainel(recorte)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PainelCoordenacao()
    )

    /** Ausências visíveis no painel da Coordenação (filtradas pela turma do painel, se houver). */
    val ausenciasPainelCoordenacao: StateFlow<List<AusenciaCompleta>> = combine(
        ausenciaService.observarAusenciasCompletas(),
        _filtroPainel
    ) { lista, escopo ->
        if (escopo.turmaCodigo == null) {
            lista
        } else {
            lista.filter { it.turma?.codigo == escopo.turmaCodigo }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    // ============================================================ Filtros (UC02)
    fun configurarFiltroInicialUsuario(usuario: Usuario?) {
        _filtroAtual.value = ausenciaService.filtroInicialPara(usuario)
    }

    fun atualizarTermoBusca(termo: String) {
        _filtroAtual.update { it.copy(termoBusca = termo) }
    }

    fun selecionarTurmaFiltro(turmaCodigo: Long?) {
        _filtroAtual.update { atual ->
            // Se trocar de turma, reseta o filtro de disciplina caso não pertença à nova turma
            atual.copy(turmaCodigo = turmaCodigo, disciplinaCodigo = null)
        }
    }

    fun selecionarDisciplinaFiltro(disciplinaCodigo: Long?) {
        _filtroAtual.update { it.copy(disciplinaCodigo = disciplinaCodigo) }
    }

    fun selecionarDataFiltro(data: LocalDate?) {
        _filtroAtual.update { it.copy(data = data) }
    }

    fun selecionarStatusFiltro(status: StatusReposicao?) {
        _filtroAtual.update { it.copy(status = status) }
    }

    fun alternarSomenteMinhasAusencias(docenteProntuario: Long) {
        _filtroAtual.update { atual ->
            val novoValor = if (atual.somenteDoDocente == docenteProntuario) null else docenteProntuario
            atual.copy(somenteDoDocente = novoValor)
        }
    }

    fun limparFiltros() {
        _filtroAtual.value = FiltroAusencia()
    }

    fun selecionarTurmaPainel(turmaCodigo: Long?) {
        _filtroPainel.value = FiltroPainel(turmaCodigo = turmaCodigo)
    }

    // ============================================================ UC03 — Manter registros de ausência
    fun registrarAusencia(
        usuario: Usuario,
        dados: DadosAusencia,
        aoSucesso: () -> Unit = {}
    ) {
        executarOperacao(
            tipoSucesso = TipoFeedbackSucesso.AUSENCIA_REGISTRADA,
            aoSucesso = aoSucesso
        ) {
            val codigo = ausenciaService.registrarAusencia(usuario, dados)
            codigo.toString()
        }
    }

    fun editarAusencia(
        usuario: Usuario,
        codigo: Long,
        dados: DadosAusencia,
        aoSucesso: () -> Unit = {}
    ) {
        executarOperacao(
            tipoSucesso = TipoFeedbackSucesso.AUSENCIA_ATUALIZADA,
            aoSucesso = aoSucesso
        ) {
            ausenciaService.editarAusencia(usuario, codigo, dados)
            codigo.toString()
        }
    }

    fun cancelarAusencia(
        usuario: Usuario,
        codigo: Long,
        aoSucesso: () -> Unit = {}
    ) {
        executarOperacao(
            tipoSucesso = TipoFeedbackSucesso.AUSENCIA_CANCELADA,
            aoSucesso = aoSucesso
        ) {
            ausenciaService.cancelarAusencia(usuario, codigo)
            codigo.toString()
        }
    }

    fun excluirAusencia(
        usuario: Usuario,
        codigo: Long,
        aoSucesso: () -> Unit = {}
    ) {
        executarOperacao(
            tipoSucesso = TipoFeedbackSucesso.AUSENCIA_EXCLUIDA,
            aoSucesso = aoSucesso
        ) {
            ausenciaService.excluirAusencia(usuario, codigo)
            codigo.toString()
        }
    }

    // ============================================================ UC04 — Manter plano de reposição
    fun salvarPlano(
        usuario: Usuario,
        ausenciaCodigo: Long,
        dados: DadosPlano,
        aoSucesso: () -> Unit = {}
    ) {
        executarOperacao(
            tipoSucesso = TipoFeedbackSucesso.PLANO_SALVO,
            aoSucesso = aoSucesso
        ) {
            ausenciaService.salvarPlano(usuario, ausenciaCodigo, dados)
            ausenciaCodigo.toString()
        }
    }

    fun concluirPlano(
        usuario: Usuario,
        ausenciaCodigo: Long,
        dados: DadosPlano,
        aoSucesso: () -> Unit = {}
    ) {
        executarOperacao(
            tipoSucesso = TipoFeedbackSucesso.PLANO_CONCLUIDO,
            aoSucesso = aoSucesso
        ) {
            ausenciaService.concluirPlano(usuario, ausenciaCodigo, dados)
            ausenciaCodigo.toString()
        }
    }

    // ============================================================ UC05 — Validar plano de reposição
    fun validarPlanoCoordenacao(
        usuario: Usuario,
        ausenciaCodigo: Long,
        dados: DadosPlano,
        aoSucesso: () -> Unit = {}
    ) {
        executarOperacao(
            tipoSucesso = TipoFeedbackSucesso.PLANO_VALIDADO,
            aoSucesso = {
                carregarArquivosCoordenacao(usuario)
                aoSucesso()
            }
        ) {
            ausenciaService.validarPlano(usuario, ausenciaCodigo, dados)
            ausenciaCodigo.toString()
        }
    }

    fun salvarParecerCoordenacao(
        usuario: Usuario,
        ausenciaCodigo: Long,
        dados: DadosPlano,
        aoSucesso: () -> Unit = {}
    ) {
        executarOperacao(
            tipoSucesso = TipoFeedbackSucesso.PARECER_SALVO,
            aoSucesso = {
                carregarArquivosCoordenacao(usuario)
                aoSucesso()
            }
        ) {
            ausenciaService.salvarParecer(usuario, ausenciaCodigo, dados)
            ausenciaCodigo.toString()
        }
    }

    // ============================================================ Relatórios e Logs (Aula A11)
    fun exportarRelatorioSemestral(usuario: Usuario) {
        val listaRecorte = ausenciasPainelCoordenacao.value
        val siglaTurma = _filtroPainel.value.turmaCodigo?.let { cod ->
            turmas.value.firstOrNull { it.codigo == cod }?.sigla
        }
        executarOperacao(
            tipoSucesso = TipoFeedbackSucesso.RELATORIO_EXPORTADO,
            aoSucesso = { carregarArquivosCoordenacao(usuario) }
        ) {
            ausenciaService.exportarRelatorio(usuario, listaRecorte, siglaTurma)
        }
    }

    fun carregarArquivosCoordenacao(usuario: Usuario) {
        viewModelScope.launch {
            runCatching {
                val relatorios = ausenciaService.listarRelatorios(usuario)
                val logs = ausenciaService.ultimosAcessos(usuario)
                relatorios to logs
            }.onSuccess { (relatorios, logs) ->
                _relatoriosSalvos.value = relatorios
                _ultimosLogsAuditoria.value = logs
            }.onFailure { erro ->
                if (erro.ehErroInesperado()) {
                    Log.e(TAG, "Falha inesperada ao listar relatórios/logs", erro)
                }
            }
        }
    }

    fun abrirRelatorio(usuario: Usuario, nomeArquivo: String) {
        viewModelScope.launch {
            runCatching {
                ausenciaService.lerRelatorio(usuario, nomeArquivo)
            }.onSuccess { conteudo ->
                _relatorioAberto.value = conteudo
            }.onFailure { erro ->
                if (erro.ehErroInesperado()) {
                    Log.e(TAG, "Falha inesperada ao abrir relatório $nomeArquivo", erro)
                }
                val (campo, motivo) = erro.extrairCampoEMotivo()
                _estadoFormulario.value = EstadoFormulario.Erro(campo, motivo)
            }
        }
    }

    fun fecharRelatorioAberto() {
        _relatorioAberto.value = null
    }

    fun apagarRelatorio(usuario: Usuario, nomeArquivo: String) {
        executarOperacao(
            tipoSucesso = TipoFeedbackSucesso.RELATORIO_EXCLUIDO,
            aoSucesso = {
                if (_relatorioAberto.value?.nome == nomeArquivo) {
                    _relatorioAberto.value = null
                }
                carregarArquivosCoordenacao(usuario)
            }
        ) {
            ausenciaService.apagarRelatorio(usuario, nomeArquivo)
            nomeArquivo
        }
    }

    // ============================================================ Controle de erros de formulário
    /** Limpa o destaque vermelho de um campo assim que o usuário volta a digitar nele (Aula A12). */
    fun limparErroCampo(campoEditado: CampoFormulario? = null) {
        val atual = _estadoFormulario.value
        if (atual is EstadoFormulario.Erro && (campoEditado == null || atual.campo == campoEditado)) {
            _estadoFormulario.value = EstadoFormulario.Inicial
        }
    }

    fun resetarEstadoFormulario() {
        _estadoFormulario.value = EstadoFormulario.Inicial
    }

    private fun executarOperacao(
        tipoSucesso: TipoFeedbackSucesso,
        aoSucesso: () -> Unit = {},
        bloco: suspend () -> String
    ) {
        _estadoFormulario.value = EstadoFormulario.Salvando
        viewModelScope.launch {
            runCatching {
                bloco()
            }.onSuccess { detalhe ->
                _estadoFormulario.value = EstadoFormulario.Sucesso(tipoSucesso, detalhe)
                aoSucesso()
            }.onFailure { erro ->
                if (erro.ehErroInesperado()) {
                    Log.e(TAG, "Falha inesperada na operação $tipoSucesso", erro)
                }
                val (campo, motivo) = erro.extrairCampoEMotivo()
                _estadoFormulario.value = EstadoFormulario.Erro(campo, motivo)
            }
        }
    }

    companion object {
        private const val TAG = "AusenciaViewModel"

        fun factory(ausenciaService: AusenciaService): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AusenciaViewModel(ausenciaService)
            }
        }
    }
}

