package br.edu.ifsp.ifsigard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.edu.ifsp.ifsigard.R
import br.edu.ifsp.ifsigard.model.Ausencia
import br.edu.ifsp.ifsigard.model.AusenciaCompleta
import br.edu.ifsp.ifsigard.model.Disciplina
import br.edu.ifsp.ifsigard.model.DisciplinaComTurma
import br.edu.ifsp.ifsigard.model.FiltroPainel
import br.edu.ifsp.ifsigard.model.IndicadorDisciplina
import br.edu.ifsp.ifsigard.model.PainelCoordenacao
import br.edu.ifsp.ifsigard.model.Perfil
import br.edu.ifsp.ifsigard.model.PlanoReposicao
import br.edu.ifsp.ifsigard.model.RelatorioConteudo
import br.edu.ifsp.ifsigard.model.RelatorioInfo
import br.edu.ifsp.ifsigard.model.StatusReposicao
import br.edu.ifsp.ifsigard.model.Turma
import br.edu.ifsp.ifsigard.model.Turno
import br.edu.ifsp.ifsigard.model.Usuario
import br.edu.ifsp.ifsigard.model.disciplina
import br.edu.ifsp.ifsigard.model.status
import br.edu.ifsp.ifsigard.model.turma
import br.edu.ifsp.ifsigard.service.CampoFormulario
import br.edu.ifsp.ifsigard.service.DadosPlano
import br.edu.ifsp.ifsigard.service.TextoUtils
import br.edu.ifsp.ifsigard.ui.components.BadgeStatusReposicao
import br.edu.ifsp.ifsigard.ui.components.DialogoSeletorData
import br.edu.ifsp.ifsigard.ui.components.SeloValidacaoCoordenacao
import br.edu.ifsp.ifsigard.ui.components.traduzirErro
import br.edu.ifsp.ifsigard.ui.components.traduzirSucesso
import br.edu.ifsp.ifsigard.ui.theme.IFSIGARDTheme
import br.edu.ifsp.ifsigard.viewmodel.AusenciaViewModel
import br.edu.ifsp.ifsigard.viewmodel.EstadoFormulario
import java.time.LocalDate

/**
 * UC05 — Validar plano de reposição (`<<Composable>> ValidacaoReposicaoScreen` do Modelo de Arquitetura).
 * Reúne o painel semestral de indicadores e carga horária, o editor de aprovação/parecer da Coordenação
 * e a exportação/leitura/exclusão de relatórios locais em `filesDir/relatorios/` (Aula A11).
 */
@Composable
fun ValidacaoReposicaoScreen(
    usuarioLogado: Usuario,
    ausenciaCodigoInicial: Long?,
    ausenciaViewModel: AusenciaViewModel,
    aoVoltar: () -> Unit
) {
    val painel by ausenciaViewModel.painelCoordenacao.collectAsStateWithLifecycle()
    val ausenciasEscopo by ausenciaViewModel.ausenciasPainelCoordenacao.collectAsStateWithLifecycle()
    val filtroPainel by ausenciaViewModel.filtroPainel.collectAsStateWithLifecycle()
    val turmas by ausenciaViewModel.turmas.collectAsStateWithLifecycle()
    val relatoriosSalvos by ausenciaViewModel.relatoriosSalvos.collectAsStateWithLifecycle()
    val relatorioAberto by ausenciaViewModel.relatorioAberto.collectAsStateWithLifecycle()
    val ultimosLogs by ausenciaViewModel.ultimosLogsAuditoria.collectAsStateWithLifecycle()
    val estadoFormulario by ausenciaViewModel.estadoFormulario.collectAsStateWithLifecycle()

    LaunchedEffect(usuarioLogado.prontuario) {
        ausenciaViewModel.carregarArquivosCoordenacao(usuarioLogado)
    }

    val propostasPendentesValidacao = remember(ausenciasEscopo) {
        ausenciasEscopo.filter {
            it.status != StatusReposicao.CANCELADA && it.plano?.validadoCoordenacao != true
        }
    }

    var codigoSelecionado by rememberSaveable(ausenciaCodigoInicial) {
        mutableStateOf(
            ausenciaCodigoInicial ?: propostasPendentesValidacao.firstOrNull()?.ausencia?.codigo
        )
    }

    val itemSelecionado = remember(ausenciasEscopo, codigoSelecionado) {
        codigoSelecionado?.let { cod -> ausenciasEscopo.firstOrNull { it.ausencia.codigo == cod } }
            ?: propostasPendentesValidacao.firstOrNull()
    }

    var dataPrevistaTexto by rememberSaveable(itemSelecionado?.ausencia?.codigo) {
        mutableStateOf(TextoUtils.formatarData(itemSelecionado?.plano?.dataPrevista))
    }
    var salaTexto by rememberSaveable(itemSelecionado?.ausencia?.codigo) {
        mutableStateOf(itemSelecionado?.plano?.sala.orEmpty())
    }
    var observacoesTexto by rememberSaveable(itemSelecionado?.ausencia?.codigo) {
        mutableStateOf(itemSelecionado?.plano?.observacoes.orEmpty())
    }

    var codigoHidratado by rememberSaveable(ausenciaCodigoInicial) {
        mutableStateOf(itemSelecionado?.ausencia?.codigo)
    }

    // Hidrata os campos uma única vez por item selecionado para não sobrescrever edições em rotações
    LaunchedEffect(itemSelecionado?.ausencia?.codigo, codigoHidratado) {
        if (itemSelecionado != null && codigoHidratado != itemSelecionado.ausencia.codigo) {
            codigoSelecionado = itemSelecionado.ausencia.codigo
            dataPrevistaTexto = TextoUtils.formatarData(itemSelecionado.plano?.dataPrevista)
            salaTexto = itemSelecionado.plano?.sala.orEmpty()
            observacoesTexto = itemSelecionado.plano?.observacoes.orEmpty()
            codigoHidratado = itemSelecionado.ausencia.codigo
        }
    }

    var relatorioParaExcluir by remember { mutableStateOf<RelatorioInfo?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val erroAtual = estadoFormulario as? EstadoFormulario.Erro
    val mensagemErro = erroAtual?.let { traduzirErro(it.motivo) }

    val sucessoAtual = estadoFormulario as? EstadoFormulario.Sucesso
    val mensagemSucesso = sucessoAtual?.let { traduzirSucesso(it.tipo, it.detalhe) }

    LaunchedEffect(mensagemErro) {
        if (mensagemErro != null) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(mensagemErro)
        }
    }

    LaunchedEffect(mensagemSucesso) {
        if (mensagemSucesso != null) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(mensagemSucesso)
            ausenciaViewModel.resetarEstadoFormulario()
        }
    }

    ConteudoValidacaoReposicao(
        painel = painel,
        filtroPainel = filtroPainel,
        turmas = turmas,
        propostasPendentes = propostasPendentesValidacao,
        todasAusenciasEscopo = ausenciasEscopo,
        itemSelecionado = itemSelecionado,
        dataPrevistaTexto = dataPrevistaTexto,
        salaTexto = salaTexto,
        observacoesTexto = observacoesTexto,
        relatoriosSalvos = relatoriosSalvos,
        ultimosLogs = ultimosLogs,
        salvando = estadoFormulario is EstadoFormulario.Salvando,
        campoComErro = erroAtual?.campo,
        mensagemErro = mensagemErro,
        snackbarHostState = snackbarHostState,
        aoSelecionarTurmaEscopo = ausenciaViewModel::selecionarTurmaPainel,
        aoSelecionarAusenciaParaRevisao = { item ->
            codigoSelecionado = item.ausencia.codigo
            ausenciaViewModel.resetarEstadoFormulario()
        },
        aoAlterarDataPrevista = {
            dataPrevistaTexto = it
            ausenciaViewModel.limparErroCampo(CampoFormulario.DATA_PREVISTA)
        },
        aoAlterarSala = {
            salaTexto = it
            ausenciaViewModel.limparErroCampo(CampoFormulario.SALA)
        },
        aoAlterarObservacoes = {
            observacoesTexto = it
            ausenciaViewModel.limparErroCampo(CampoFormulario.OBSERVACOES)
        },
        aoAprovarEValidar = {
            val alvo = itemSelecionado ?: return@ConteudoValidacaoReposicao
            ausenciaViewModel.validarPlanoCoordenacao(
                usuario = usuarioLogado,
                ausenciaCodigo = alvo.ausencia.codigo,
                dados = DadosPlano(
                    dataPrevistaTexto = dataPrevistaTexto,
                    sala = salaTexto,
                    observacoes = observacoesTexto
                ),
                aoSucesso = { codigoHidratado = null }
            )
        },
        aoSalvarParecerSemValidar = {
            val alvo = itemSelecionado ?: return@ConteudoValidacaoReposicao
            ausenciaViewModel.salvarParecerCoordenacao(
                usuario = usuarioLogado,
                ausenciaCodigo = alvo.ausencia.codigo,
                dados = DadosPlano(
                    dataPrevistaTexto = dataPrevistaTexto,
                    sala = salaTexto,
                    observacoes = observacoesTexto
                ),
                aoSucesso = { codigoHidratado = null }
            )
        },
        aoExportarRelatorio = {
            ausenciaViewModel.exportarRelatorioSemestral(usuarioLogado)
        },
        aoAbrirRelatorio = { info ->
            ausenciaViewModel.abrirRelatorio(usuarioLogado, info.nome)
        },
        aoSolicitarExclusaoRelatorio = { info ->
            relatorioParaExcluir = info
        },
        aoVoltar = {
            ausenciaViewModel.resetarEstadoFormulario()
            aoVoltar()
        }
    )

    // Modal de Leitura de Relatório Salvo em filesDir/relatorios (readLines() + split(";") — Aula A11)
    val conteudoAberto = relatorioAberto
    if (conteudoAberto != null) {
        DialogoLeituraRelatorio(
            relatorio = conteudoAberto,
            aoFechar = ausenciaViewModel::fecharRelatorioAberto
        )
    }

    // AlertDialog de confirmação antes de apagar arquivo em filesDir (Desafio do Slide 24 da Aula A11)
    val alvoExclusao = relatorioParaExcluir
    if (alvoExclusao != null) {
        AlertDialog(
            onDismissRequest = { relatorioParaExcluir = null },
            title = { Text(stringResource(R.string.relatorios_dialogo_excluir_titulo)) },
            text = {
                Text(stringResource(R.string.relatorios_dialogo_excluir_mensagem, alvoExclusao.nome))
            },
            confirmButton = {
                Button(
                    onClick = {
                        val nome = alvoExclusao.nome
                        relatorioParaExcluir = null
                        ausenciaViewModel.apagarRelatorio(usuarioLogado, nome)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.relatorios_botao_apagar))
                }
            },
            dismissButton = {
                TextButton(onClick = { relatorioParaExcluir = null }) {
                    Text(stringResource(R.string.acao_cancelar))
                }
            }
        )
    }
}

/**
 * UC05 — Componente Stateless do Painel e Validação da Coordenação (habilita `@Preview` — Aula A11).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ConteudoValidacaoReposicao(
    painel: PainelCoordenacao,
    filtroPainel: FiltroPainel,
    turmas: List<Turma>,
    propostasPendentes: List<AusenciaCompleta>,
    todasAusenciasEscopo: List<AusenciaCompleta>,
    itemSelecionado: AusenciaCompleta?,
    dataPrevistaTexto: String,
    salaTexto: String,
    observacoesTexto: String,
    relatoriosSalvos: List<RelatorioInfo>,
    ultimosLogs: List<String>,
    salvando: Boolean,
    campoComErro: CampoFormulario?,
    mensagemErro: String?,
    snackbarHostState: SnackbarHostState,
    aoSelecionarTurmaEscopo: (Long?) -> Unit,
    aoSelecionarAusenciaParaRevisao: (AusenciaCompleta) -> Unit,
    aoAlterarDataPrevista: (String) -> Unit,
    aoAlterarSala: (String) -> Unit,
    aoAlterarObservacoes: (String) -> Unit,
    aoAprovarEValidar: () -> Unit,
    aoSalvarParecerSemValidar: () -> Unit,
    aoExportarRelatorio: () -> Unit,
    aoAbrirRelatorio: (RelatorioInfo) -> Unit,
    aoSolicitarExclusaoRelatorio: (RelatorioInfo) -> Unit,
    aoVoltar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var abaSelecionada by rememberSaveable { mutableIntStateOf(0) }
    var exibirSeletorData by rememberSaveable { mutableStateOf(false) }
    val salasRapidas = stringArrayResource(R.array.opcoes_salas_rapidas)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.validacao_titulo),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = aoVoltar) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.acao_voltar),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cabeçalho e filtro de escopo por turma
            item(key = "cabecalho_escopo") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.validacao_subtitulo),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item(key = "escopo_todas") {
                            FilterChip(
                                selected = filtroPainel.turmaCodigo == null,
                                onClick = { aoSelecionarTurmaEscopo(null) },
                                label = { Text(stringResource(R.string.quadro_filtro_turma_todas)) }
                            )
                        }
                        items(
                            items = turmas,
                            key = { "escopo_${it.codigo}" }
                        ) { turma ->
                            FilterChip(
                                selected = filtroPainel.turmaCodigo == turma.codigo,
                                onClick = {
                                    val novo = if (filtroPainel.turmaCodigo == turma.codigo) null else turma.codigo
                                    aoSelecionarTurmaEscopo(novo)
                                },
                                label = { Text(turma.sigla) }
                            )
                        }
                    }
                }
            }

            // Card de Indicadores Semestrais + <plurals> de pendências
            item(key = "card_indicadores") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val totalAguardando = painel.pendentes + painel.agendadasAguardandoValidacao
                        Text(
                            text = pluralStringResource(
                                R.plurals.contagem_pendencias_coordenacao,
                                totalAguardando,
                                totalAguardando
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ChipIndicadorResumo(stringResource(R.string.validacao_indicador_total, painel.totalAusencias))
                            ChipIndicadorResumo(stringResource(R.string.validacao_indicador_pendentes, painel.pendentes))
                            ChipIndicadorResumo(
                                stringResource(R.string.validacao_indicador_aguardando, painel.agendadasAguardandoValidacao)
                            )
                            ChipIndicadorResumo(
                                stringResource(R.string.validacao_indicador_validadas, painel.agendadasValidadas)
                            )
                            ChipIndicadorResumo(
                                stringResource(R.string.validacao_indicador_concluidas, painel.concluidas)
                            )
                            ChipIndicadorResumo(
                                stringResource(R.string.validacao_indicador_canceladas, painel.canceladas)
                            )
                        }

                        HorizontalDivider()

                        Text(
                            text = stringResource(R.string.validacao_secao_criticas_titulo),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (painel.disciplinasCriticas.isEmpty()) {
                            Text(
                                text = stringResource(R.string.validacao_criticas_vazia),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            painel.disciplinasCriticas.forEach { ind ->
                                Text(
                                    text = "• " + stringResource(
                                        R.string.validacao_critica_item_formato,
                                        ind.sigla,
                                        ind.turmaSigla,
                                        ind.cargaHoraria,
                                        ind.reposicoesEmAberto,
                                        ind.totalAusencias
                                    ),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            // Editor de Revisão / Aprovação do Plano Selecionado (UC05)
            if (itemSelecionado != null) {
                item(key = "editor_validacao_${itemSelecionado.ausencia.codigo}") {
                    val codigoFormatado = TextoUtils.formatarCodigo(itemSelecionado.ausencia.codigo)
                    val dataAusenciaTexto = TextoUtils.formatarData(itemSelecionado.ausencia.dataAusencia)

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.validacao_editor_titulo, codigoFormatado),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                BadgeStatusReposicao(status = itemSelecionado.status)
                            }

                            val (horarioMotivo, textoMotivo) = TextoUtils.separarMotivo(itemSelecionado.ausencia.motivo)
                            val motivoExibido = if (horarioMotivo.isNotBlank()) {
                                "$textoMotivo ($horarioMotivo)"
                            } else {
                                textoMotivo
                            }
                            val ehCancelada = itemSelecionado.status == StatusReposicao.CANCELADA
                            val ehConcluida = itemSelecionado.status == StatusReposicao.CONCLUIDA
                            val camposEditaveis = !salvando && !ehCancelada

                            Text(
                                text = stringResource(
                                    R.string.validacao_editor_subtitulo_formato,
                                    itemSelecionado.disciplina?.sigla.orEmpty(),
                                    itemSelecionado.turma?.sigla.orEmpty(),
                                    itemSelecionado.docente?.nome.orEmpty(),
                                    dataAusenciaTexto
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.card_motivo_prefixo, motivoExibido),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            SeloValidacaoCoordenacao(validado = itemSelecionado.plano?.validadoCoordenacao == true)

                            val erroDataPrevista = campoComErro == CampoFormulario.DATA_PREVISTA
                            OutlinedTextField(
                                value = dataPrevistaTexto,
                                onValueChange = aoAlterarDataPrevista,
                                enabled = camposEditaveis,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.plano_campo_data_prevista_label)) },
                                placeholder = {
                                    Text(
                                        stringResource(
                                            R.string.plano_campo_data_prevista_placeholder,
                                            dataAusenciaTexto
                                        )
                                    )
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { exibirSeletorData = true },
                                        enabled = camposEditaveis
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DateRange,
                                            contentDescription = stringResource(R.string.acao_selecionar_data)
                                        )
                                    }
                                },
                                isError = erroDataPrevista,
                                supportingText = {
                                    if (erroDataPrevista && mensagemErro != null) {
                                        Text(mensagemErro)
                                    }
                                }
                            )

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    AssistChip(
                                        enabled = camposEditaveis,
                                        onClick = {
                                            aoAlterarDataPrevista(
                                                TextoUtils.formatarData(itemSelecionado.ausencia.dataAusencia.plusDays(3))
                                            )
                                        },
                                        label = { Text(stringResource(R.string.plano_atalho_data_mais_3_dias)) }
                                    )
                                }
                                item {
                                    AssistChip(
                                        enabled = camposEditaveis,
                                        onClick = {
                                            aoAlterarDataPrevista(
                                                TextoUtils.formatarData(itemSelecionado.ausencia.dataAusencia.plusDays(7))
                                            )
                                        },
                                        label = { Text(stringResource(R.string.plano_atalho_data_mais_7_dias)) }
                                    )
                                }
                                item {
                                    AssistChip(
                                        enabled = camposEditaveis,
                                        onClick = {
                                            aoAlterarDataPrevista(
                                                TextoUtils.formatarData(itemSelecionado.ausencia.dataAusencia.plusDays(14))
                                            )
                                        },
                                        label = { Text(stringResource(R.string.plano_atalho_data_mais_14_dias)) }
                                    )
                                }
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(salasRapidas) { salaSugerida ->
                                    AssistChip(
                                        enabled = camposEditaveis,
                                        onClick = { aoAlterarSala(salaSugerida) },
                                        label = { Text(salaSugerida) }
                                    )
                                }
                            }

                            val erroSala = campoComErro == CampoFormulario.SALA
                            OutlinedTextField(
                                value = salaTexto,
                                onValueChange = aoAlterarSala,
                                enabled = camposEditaveis,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.plano_campo_sala_label)) },
                                placeholder = { Text(stringResource(R.string.plano_campo_sala_placeholder)) },
                                isError = erroSala,
                                supportingText = {
                                    if (erroSala && mensagemErro != null) {
                                        Text(mensagemErro)
                                    }
                                }
                            )

                            val erroObs = campoComErro == CampoFormulario.OBSERVACOES
                            OutlinedTextField(
                                value = observacoesTexto,
                                onValueChange = aoAlterarObservacoes,
                                enabled = camposEditaveis,
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.plano_campo_observacoes_label)) },
                                placeholder = { Text(stringResource(R.string.plano_campo_observacoes_placeholder)) },
                                isError = erroObs,
                                supportingText = {
                                    if (erroObs && mensagemErro != null) {
                                        Text(mensagemErro)
                                    }
                                }
                            )

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = aoAprovarEValidar,
                                    enabled = camposEditaveis,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null)
                                    Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                                    Text(stringResource(R.string.validacao_botao_aprovar))
                                }
                                OutlinedButton(
                                    onClick = aoSalvarParecerSemValidar,
                                    enabled = camposEditaveis && !ehConcluida,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.validacao_botao_salvar_parecer))
                                }
                            }
                        }
                    }
                }
            }

            // Seletor de Abas: Propostas para Validar | Todos os Planos | Relatórios & Logs (filesDir)
            item(key = "abas_validacao") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = abaSelecionada == 0,
                            onClick = { abaSelecionada = 0 },
                            label = {
                                Text(
                                    stringResource(
                                        R.string.validacao_aba_propostas,
                                        propostasPendentes.size
                                    )
                                )
                            }
                        )
                    }
                    item {
                        FilterChip(
                            selected = abaSelecionada == 1,
                            onClick = { abaSelecionada = 1 },
                            label = {
                                Text(
                                    stringResource(
                                        R.string.validacao_aba_todos_planos,
                                        todasAusenciasEscopo.size
                                    )
                                )
                            }
                        )
                    }
                    item {
                        FilterChip(
                            selected = abaSelecionada == 2,
                            onClick = { abaSelecionada = 2 },
                            label = {
                                Text(
                                    stringResource(
                                        R.string.validacao_aba_relatorios,
                                        relatoriosSalvos.size
                                    )
                                )
                            }
                        )
                    }
                }
            }

            when (abaSelecionada) {
                0, 1 -> {
                    val listaExibida = if (abaSelecionada == 0) propostasPendentes else todasAusenciasEscopo
                    if (listaExibida.isEmpty()) {
                        item(key = "lista_vazia_aba_$abaSelecionada") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = stringResource(
                                            if (abaSelecionada == 0) {
                                                R.string.validacao_aba_propostas_vazia_titulo
                                            } else {
                                                R.string.quadro_lista_vazia_titulo
                                            }
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = stringResource(
                                            if (abaSelecionada == 0) {
                                                R.string.validacao_aba_propostas_vazia_subtitulo
                                            } else {
                                                R.string.validacao_aba_todos_vazia
                                            }
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            items = listaExibida,
                            key = { "coord_ausencia_${it.ausencia.codigo}" }
                        ) { item ->
                            CartaoResumoValidacaoItem(
                                item = item,
                                selecionado = itemSelecionado?.ausencia?.codigo == item.ausencia.codigo,
                                aoSelecionar = { aoSelecionarAusenciaParaRevisao(item) }
                            )
                        }
                    }
                }

                else -> {
                    item(key = "secao_relatorios_filesdir") {
                        SecaoRelatoriosELogsCoordenacao(
                            relatorios = relatoriosSalvos,
                            ultimosLogs = ultimosLogs,
                            salvando = salvando,
                            aoExportarRelatorio = aoExportarRelatorio,
                            aoAbrirRelatorio = aoAbrirRelatorio,
                            aoSolicitarExclusao = aoSolicitarExclusaoRelatorio
                        )
                    }
                }
            }
        }
    }

    if (exibirSeletorData && itemSelecionado != null) {
        val dataAtual = TextoUtils.parseData(dataPrevistaTexto)
            ?: itemSelecionado.ausencia.dataAusencia.plusDays(7)
        DialogoSeletorData(
            dataInicial = dataAtual,
            aoSelecionarData = { data -> aoAlterarDataPrevista(TextoUtils.formatarData(data)) },
            aoDispensar = { exibirSeletorData = false }
        )
    }
}

@Composable
private fun ChipIndicadorResumo(texto: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun CartaoResumoValidacaoItem(
    item: AusenciaCompleta,
    selecionado: Boolean,
    aoSelecionar: () -> Unit
) {
    val codigoFormatado = TextoUtils.formatarCodigo(item.ausencia.codigo)
    val dataAusenciaTexto = TextoUtils.formatarData(item.ausencia.dataAusencia)
    val plano = item.plano

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (selecionado) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        R.string.validacao_card_titulo_formato,
                        codigoFormatado,
                        item.disciplina?.sigla.orEmpty(),
                        item.turma?.sigla.orEmpty()
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                BadgeStatusReposicao(status = item.status)
            }

            Text(
                text = stringResource(
                    R.string.validacao_card_docente_data_formato,
                    item.docente?.nome.orEmpty(),
                    dataAusenciaTexto
                ),
                style = MaterialTheme.typography.bodyMedium
            )

            if (plano?.dataPrevista != null && plano.sala.isNotBlank()) {
                Text(
                    text = stringResource(
                        R.string.card_reposicao_data_sala,
                        TextoUtils.formatarData(plano.dataPrevista),
                        plano.sala
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Text(
                    text = stringResource(R.string.card_reposicao_sem_agendamento),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SeloValidacaoCoordenacao(validado = plano?.validadoCoordenacao == true)
                FilledTonalButton(onClick = aoSelecionar) {
                    Text(stringResource(R.string.validacao_botao_selecionar_item))
                }
            }
        }
    }
}

@Composable
private fun SecaoRelatoriosELogsCoordenacao(
    relatorios: List<RelatorioInfo>,
    ultimosLogs: List<String>,
    salvando: Boolean,
    aoExportarRelatorio: () -> Unit,
    aoAbrirRelatorio: (RelatorioInfo) -> Unit,
    aoSolicitarExclusao: (RelatorioInfo) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.relatorios_secao_titulo),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Button(
                    onClick = aoExportarRelatorio,
                    enabled = !salvando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.relatorios_botao_exportar))
                }

                HorizontalDivider()

                if (relatorios.isEmpty()) {
                    Text(
                        text = stringResource(R.string.relatorios_lista_vazia),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    relatorios.forEach { info ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = info.nome,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = stringResource(R.string.relatorios_item_metadados, info.tamanhoBytes),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { aoAbrirRelatorio(info) }) {
                                    Text(stringResource(R.string.relatorios_botao_abrir))
                                }
                                IconButton(onClick = { aoSolicitarExclusao(info) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.relatorios_botao_apagar),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        }

        // Card de Logs de Auditoria (filesDir/logs/acessos.txt)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.login_secao_auditoria_recente),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                HorizontalDivider()
                if (ultimosLogs.isEmpty()) {
                    Text(
                        text = stringResource(R.string.login_auditoria_vazia),
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    ultimosLogs.forEach { linha ->
                        val partes = linha.split(";")
                        val texto = if (partes.size >= 4) {
                            "${partes[0]} • Pront. ${partes[1]} (${partes[2]}) • ${partes[3]}"
                        } else {
                            linha
                        }
                        Text(text = texto, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogoLeituraRelatorio(
    relatorio: RelatorioConteudo,
    aoFechar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = aoFechar,
        title = {
            Text(
                text = stringResource(R.string.relatorios_dialogo_leitura_titulo, relatorio.nome),
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (relatorio.cabecalho.isNotEmpty()) {
                    Text(
                        text = relatorio.cabecalho.joinToString(" | "),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    HorizontalDivider()
                }
                relatorio.linhas.forEach { colunas ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = colunas.joinToString(" • "),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = aoFechar) {
                Text(stringResource(R.string.acao_fechar))
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun PreviewConteudoValidacaoReposicao() {
    val docente = Usuario(301001L, "Prof. Fábio de Paula Santos", "fabio.santos@ifsp.edu.br", true, Perfil.DOCENTE)
    val turma = Turma(1L, "ADS-4N", 4, 1L)
    val disc = Disciplina(1L, "SLTPRIS", "Programação de Dispositivos Móveis", 80, Turno.NOTURNO, 1L, 301001L)
    val exemplo = AusenciaCompleta(
        ausencia = Ausencia(
            codigo = 4L,
            dataAusencia = LocalDate.of(2026, 12, 3),
            motivo = "[19h00 - 22h30] Participação em comissão avaliadora.",
            dataRegistro = LocalDate.of(2026, 11, 29),
            disciplinaCodigo = 1L,
            docenteProntuario = 301001L
        ),
        disciplinaComTurma = DisciplinaComTurma(disc, turma),
        docente = docente,
        plano = PlanoReposicao(
            codigo = 4L,
            dataPrevista = LocalDate.of(2026, 12, 10),
            sala = "LAB 03",
            observacoes = "Sábado 08h00-11h30.",
            status = StatusReposicao.AGENDADA,
            validadoCoordenacao = false,
            ausenciaCodigo = 4L
        )
    )

    IFSIGARDTheme {
        ConteudoValidacaoReposicao(
            painel = PainelCoordenacao(
                totalAusencias = 4,
                pendentes = 1,
                agendadasAguardandoValidacao = 1,
                agendadasValidadas = 1,
                concluidas = 1,
                canceladas = 0,
                disciplinasCriticas = listOf(
                    IndicadorDisciplina("SLTPRIS", "Programação de Dispositivos Móveis", "ADS-4N", 80, 2, 3)
                )
            ),
            filtroPainel = FiltroPainel(),
            turmas = listOf(turma),
            propostasPendentes = listOf(exemplo),
            todasAusenciasEscopo = listOf(exemplo),
            itemSelecionado = exemplo,
            dataPrevistaTexto = "10/12/2026",
            salaTexto = "LAB 03",
            observacoesTexto = "Sábado 08h00-11h30.",
            relatoriosSalvos = listOf(RelatorioInfo("relatorio_semestre_2026_2_geral.txt", 512L, 0L)),
            ultimosLogs = listOf("2026-11-30T21:15:00;302001;COORDENACAO;VALIDACAO_PLANO #0004"),
            salvando = false,
            campoComErro = null,
            mensagemErro = null,
            snackbarHostState = remember { SnackbarHostState() },
            aoSelecionarTurmaEscopo = {},
            aoSelecionarAusenciaParaRevisao = {},
            aoAlterarDataPrevista = {},
            aoAlterarSala = {},
            aoAlterarObservacoes = {},
            aoAprovarEValidar = {},
            aoSalvarParecerSemValidar = {},
            aoExportarRelatorio = {},
            aoAbrirRelatorio = {},
            aoSolicitarExclusaoRelatorio = {},
            aoVoltar = {}
        )
    }
}

