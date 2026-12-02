package br.edu.ifsp.ifsigard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import br.edu.ifsp.ifsigard.model.Perfil
import br.edu.ifsp.ifsigard.model.PlanoReposicao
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
import br.edu.ifsp.ifsigard.ui.components.rotuloTurno
import br.edu.ifsp.ifsigard.ui.components.traduzirErro
import br.edu.ifsp.ifsigard.ui.theme.IFSIGARDTheme
import br.edu.ifsp.ifsigard.viewmodel.AusenciaViewModel
import br.edu.ifsp.ifsigard.viewmodel.EstadoFormulario
import java.time.LocalDate

/**
 * UC04 — Manter plano de reposição (`<<include>>` / `HU04`).
 * Permite ao Docente agendar um plano `PENDENTE`, alterar `dataPrevista`, `sala` (local ou modalidade)
 * e `observacoes` (horário/orientações), ou registrar a conclusão (`CONCLUIDA`) da aula reposta.
 */
@Composable
fun PlanoReposicaoScreen(
    usuarioLogado: Usuario,
    ausenciaCodigo: Long,
    ausenciaViewModel: AusenciaViewModel,
    aoVoltar: () -> Unit
) {
    val todasAusencias by ausenciaViewModel.todasAusencias.collectAsStateWithLifecycle()
    val estadoFormulario by ausenciaViewModel.estadoFormulario.collectAsStateWithLifecycle()

    val item = remember(todasAusencias, ausenciaCodigo) {
        todasAusencias.firstOrNull { it.ausencia.codigo == ausenciaCodigo }
    }

    var dataPrevistaTexto by rememberSaveable(ausenciaCodigo) {
        mutableStateOf(TextoUtils.formatarData(item?.plano?.dataPrevista))
    }
    var salaTexto by rememberSaveable(ausenciaCodigo) {
        mutableStateOf(item?.plano?.sala.orEmpty())
    }
    var observacoesTexto by rememberSaveable(ausenciaCodigo) {
        mutableStateOf(item?.plano?.observacoes.orEmpty())
    }

    var codigoHidratado by rememberSaveable(ausenciaCodigo) {
        mutableStateOf(item?.ausencia?.codigo)
    }

    // Hidrata uma única vez por ausência para preservar edições do docente em rotações
    LaunchedEffect(item?.ausencia?.codigo) {
        if (item != null && codigoHidratado != item.ausencia.codigo) {
            dataPrevistaTexto = TextoUtils.formatarData(item.plano?.dataPrevista)
            salaTexto = item.plano?.sala.orEmpty()
            observacoesTexto = item.plano?.observacoes.orEmpty()
            codigoHidratado = item.ausencia.codigo
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val erroAtual = estadoFormulario as? EstadoFormulario.Erro
    val mensagemErro = erroAtual?.let { traduzirErro(it.motivo) }

    LaunchedEffect(mensagemErro) {
        if (mensagemErro != null) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(mensagemErro)
        }
    }

    ConteudoPlanoReposicao(
        ausenciaCodigo = ausenciaCodigo,
        item = item,
        dataPrevistaTexto = dataPrevistaTexto,
        salaTexto = salaTexto,
        observacoesTexto = observacoesTexto,
        salvando = estadoFormulario is EstadoFormulario.Salvando,
        campoComErro = erroAtual?.campo,
        mensagemErro = mensagemErro,
        snackbarHostState = snackbarHostState,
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
        aoSalvarAgendamento = {
            ausenciaViewModel.salvarPlano(
                usuario = usuarioLogado,
                ausenciaCodigo = ausenciaCodigo,
                dados = DadosPlano(
                    dataPrevistaTexto = dataPrevistaTexto,
                    sala = salaTexto,
                    observacoes = observacoesTexto
                ),
                aoSucesso = aoVoltar
            )
        },
        aoConcluirReposicao = {
            ausenciaViewModel.concluirPlano(
                usuario = usuarioLogado,
                ausenciaCodigo = ausenciaCodigo,
                dados = DadosPlano(
                    dataPrevistaTexto = dataPrevistaTexto,
                    sala = salaTexto,
                    observacoes = observacoesTexto
                ),
                aoSucesso = aoVoltar
            )
        },
        aoLimparParaPendente = {
            dataPrevistaTexto = ""
            salaTexto = ""
            ausenciaViewModel.salvarPlano(
                usuario = usuarioLogado,
                ausenciaCodigo = ausenciaCodigo,
                dados = DadosPlano(
                    dataPrevistaTexto = "",
                    sala = "",
                    observacoes = observacoesTexto
                ),
                aoSucesso = aoVoltar
            )
        },
        aoVoltar = {
            ausenciaViewModel.resetarEstadoFormulario()
            aoVoltar()
        }
    )
}

/**
 * UC04 — Componente Stateless da Tela de Plano de Reposição (habilita `@Preview` — Aula A11).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConteudoPlanoReposicao(
    ausenciaCodigo: Long,
    item: AusenciaCompleta?,
    dataPrevistaTexto: String,
    salaTexto: String,
    observacoesTexto: String,
    salvando: Boolean,
    campoComErro: CampoFormulario?,
    mensagemErro: String?,
    snackbarHostState: SnackbarHostState,
    aoAlterarDataPrevista: (String) -> Unit,
    aoAlterarSala: (String) -> Unit,
    aoAlterarObservacoes: (String) -> Unit,
    aoSalvarAgendamento: () -> Unit,
    aoConcluirReposicao: () -> Unit,
    aoLimparParaPendente: () -> Unit,
    aoVoltar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val salasRapidas = stringArrayResource(R.array.opcoes_salas_rapidas)
    val codigoFormatado = TextoUtils.formatarCodigo(ausenciaCodigo)
    val dataAusencia = item?.ausencia?.dataAusencia ?: LocalDate.now()
    val dataAusenciaTexto = TextoUtils.formatarData(dataAusencia)
    val ehConcluida = item?.status == StatusReposicao.CONCLUIDA
    val editavel = !salvando && !ehConcluida
    var exibirSeletorData by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.plano_titulo, codigoFormatado),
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Resumo da Ausência Vinculada
            if (item != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                                    R.string.plano_resumo_ausencia,
                                    item.disciplina?.sigla.orEmpty(),
                                    item.turma?.sigla.orEmpty(),
                                    dataAusenciaTexto,
                                    rotuloTurno(item.disciplina?.turno ?: Turno.NOTURNO)
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            BadgeStatusReposicao(status = item.status)
                        }
                        val (horarioMotivo, textoMotivo) = TextoUtils.separarMotivo(item.ausencia.motivo)
                        val motivoExibido = if (horarioMotivo.isNotBlank()) {
                            "$textoMotivo ($horarioMotivo)"
                        } else {
                            textoMotivo
                        }
                        Text(
                            text = stringResource(R.string.card_motivo_prefixo, motivoExibido),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        SeloValidacaoCoordenacao(validado = item.plano?.validadoCoordenacao == true)
                    }
                }
            }

            // Aviso sobre status concluído ou sobre [PREMISSA P03] (revalidação automática)
            Surface(
                color = if (ehConcluida) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(
                        if (ehConcluida) {
                            R.string.plano_aviso_concluido
                        } else {
                            R.string.plano_aviso_revalidacao
                        }
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (ehConcluida) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    modifier = Modifier.padding(12.dp)
                )
            }

            // Card do Formulário do Plano de Reposição (UC04)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val erroDataPrevista = campoComErro == CampoFormulario.DATA_PREVISTA
                    OutlinedTextField(
                        value = dataPrevistaTexto,
                        onValueChange = aoAlterarDataPrevista,
                        enabled = editavel,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.plano_campo_data_prevista_label)) },
                        placeholder = {
                            Text(stringResource(R.string.plano_campo_data_prevista_placeholder, dataAusenciaTexto))
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { exibirSeletorData = true },
                                enabled = editavel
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
                                enabled = editavel,
                                onClick = {
                                    aoAlterarDataPrevista(TextoUtils.formatarData(dataAusencia.plusDays(3)))
                                },
                                label = { Text(stringResource(R.string.plano_atalho_data_mais_3_dias)) }
                            )
                        }
                        item {
                            AssistChip(
                                enabled = editavel,
                                onClick = {
                                    aoAlterarDataPrevista(TextoUtils.formatarData(dataAusencia.plusDays(7)))
                                },
                                label = { Text(stringResource(R.string.plano_atalho_data_mais_7_dias)) }
                            )
                        }
                        item {
                            AssistChip(
                                enabled = editavel,
                                onClick = {
                                    aoAlterarDataPrevista(TextoUtils.formatarData(dataAusencia.plusDays(14)))
                                },
                                label = { Text(stringResource(R.string.plano_atalho_data_mais_14_dias)) }
                            )
                        }
                    }

                    HorizontalDivider()

                    Text(
                        text = stringResource(R.string.plano_secao_salas_rapidas),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(salasRapidas) { salaSugerida ->
                            AssistChip(
                                enabled = editavel,
                                onClick = { aoAlterarSala(salaSugerida) },
                                label = { Text(salaSugerida) }
                            )
                        }
                    }

                    val erroSala = campoComErro == CampoFormulario.SALA
                    OutlinedTextField(
                        value = salaTexto,
                        onValueChange = aoAlterarSala,
                        enabled = editavel,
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
                        enabled = editavel,
                        minLines = 3,
                        maxLines = 5,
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
                }
            }

            // Botões de Transição de Status (PENDENTE -> AGENDADA -> CONCLUIDA)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!ehConcluida) {
                    Button(
                        onClick = aoSalvarAgendamento,
                        enabled = editavel,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.plano_botao_salvar_agendamento))
                    }

                    FilledTonalButton(
                        onClick = aoConcluirReposicao,
                        enabled = editavel,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                        Text(stringResource(R.string.plano_botao_concluir_reposicao))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (!ehConcluida) {
                        TextButton(
                            onClick = aoLimparParaPendente,
                            enabled = editavel
                        ) {
                            Text(stringResource(R.string.plano_botao_limpar_para_pendente))
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    OutlinedButton(onClick = aoVoltar) {
                        Text(stringResource(R.string.acao_voltar))
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (exibirSeletorData) {
        val dataAtual = TextoUtils.parseData(dataPrevistaTexto) ?: dataAusencia.plusDays(7)
        DialogoSeletorData(
            dataInicial = dataAtual,
            aoSelecionarData = { data -> aoAlterarDataPrevista(TextoUtils.formatarData(data)) },
            aoDispensar = { exibirSeletorData = false }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewConteudoPlanoReposicao() {
    val docente = Usuario(301001L, "Prof. Fábio de Paula Santos", "fabio.santos@ifsp.edu.br", true, Perfil.DOCENTE)
    val turma = Turma(1L, "ADS-4N", 4, 1L)
    val disc = Disciplina(1L, "SLTPRIS", "Programação de Dispositivos Móveis", 80, Turno.NOTURNO, 1L, 301001L)
    val exemplo = AusenciaCompleta(
        ausencia = Ausencia(
            codigo = 3L,
            dataAusencia = LocalDate.of(2026, 12, 2),
            motivo = "[19h00 - 22h30] Reunião de colegiado de curso.",
            dataRegistro = LocalDate.of(2026, 11, 28),
            disciplinaCodigo = 1L,
            docenteProntuario = 301001L
        ),
        disciplinaComTurma = DisciplinaComTurma(disc, turma),
        docente = docente,
        plano = PlanoReposicao(
            codigo = 3L,
            dataPrevista = LocalDate.of(2026, 12, 9),
            sala = "LAB 03",
            observacoes = "Sábado das 08h00 às 11h30.",
            status = StatusReposicao.AGENDADA,
            validadoCoordenacao = false,
            ausenciaCodigo = 3L
        )
    )

    IFSIGARDTheme {
        ConteudoPlanoReposicao(
            ausenciaCodigo = 3L,
            item = exemplo,
            dataPrevistaTexto = "09/12/2026",
            salaTexto = "LAB 03",
            observacoesTexto = "Sábado das 08h00 às 11h30.",
            salvando = false,
            campoComErro = null,
            mensagemErro = null,
            snackbarHostState = remember { SnackbarHostState() },
            aoAlterarDataPrevista = {},
            aoAlterarSala = {},
            aoAlterarObservacoes = {},
            aoSalvarAgendamento = {},
            aoConcluirReposicao = {},
            aoLimparParaPendente = {},
            aoVoltar = {}
        )
    }
}

