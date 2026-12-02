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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.Text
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
import br.edu.ifsp.ifsigard.model.Disciplina
import br.edu.ifsp.ifsigard.model.Turma
import br.edu.ifsp.ifsigard.model.Turno
import br.edu.ifsp.ifsigard.model.Usuario
import br.edu.ifsp.ifsigard.service.CampoFormulario
import br.edu.ifsp.ifsigard.service.DadosAusencia
import br.edu.ifsp.ifsigard.service.TextoUtils
import br.edu.ifsp.ifsigard.ui.components.BadgeTipoAusencia
import br.edu.ifsp.ifsigard.ui.components.DialogoSeletorData
import br.edu.ifsp.ifsigard.ui.components.horarioPadraoTurno
import br.edu.ifsp.ifsigard.ui.components.rotuloTurno
import br.edu.ifsp.ifsigard.ui.components.traduzirErro
import br.edu.ifsp.ifsigard.ui.theme.IFSIGARDTheme
import br.edu.ifsp.ifsigard.viewmodel.AusenciaViewModel
import br.edu.ifsp.ifsigard.viewmodel.EstadoFormulario
import java.time.LocalDate

/**
 * UC03 — Manter registros de ausência (`<<Composable>> RegistroAusenciaScreen` do Modelo de Arquitetura).
 * Implementa também a relação obrigatória `<<include>>` com `UC04 (Manter plano de reposição)` no cadastro.
 */
@Composable
fun RegistroAusenciaScreen(
    usuarioLogado: Usuario,
    ausenciaCodigoEdicao: Long?,
    ausenciaViewModel: AusenciaViewModel,
    aoVoltar: () -> Unit
) {
    val todasAusencias by ausenciaViewModel.todasAusencias.collectAsStateWithLifecycle()
    val todasDisciplinas by ausenciaViewModel.disciplinas.collectAsStateWithLifecycle()
    val turmas by ausenciaViewModel.turmas.collectAsStateWithLifecycle()
    val estadoFormulario by ausenciaViewModel.estadoFormulario.collectAsStateWithLifecycle()

    val disciplinasDocente = remember(todasDisciplinas, usuarioLogado.prontuario) {
        todasDisciplinas.filter { it.docenteProntuario == usuarioLogado.prontuario }
    }
    val ausenciaExistente = remember(todasAusencias, ausenciaCodigoEdicao) {
        ausenciaCodigoEdicao?.let { cod -> todasAusencias.firstOrNull { it.ausencia.codigo == cod } }
    }

    var disciplinaSelecionada by rememberSaveable(ausenciaCodigoEdicao) {
        mutableStateOf(
            ausenciaExistente?.ausencia?.disciplinaCodigo
                ?: disciplinasDocente.firstOrNull()?.codigo
        )
    }
    var dataAusenciaTexto by rememberSaveable(ausenciaCodigoEdicao) {
        mutableStateOf(
            TextoUtils.formatarData(ausenciaExistente?.ausencia?.dataAusencia ?: LocalDate.now().plusDays(2))
        )
    }
    val (horarioInicial, motivoInicial) = remember(ausenciaExistente) {
        if (ausenciaExistente != null) {
            TextoUtils.separarMotivo(ausenciaExistente.ausencia.motivo)
        } else {
            "" to ""
        }
    }
    var horarioTexto by rememberSaveable(ausenciaCodigoEdicao) {
        mutableStateOf(horarioInicial)
    }
    var motivoTexto by rememberSaveable(ausenciaCodigoEdicao) {
        mutableStateOf(motivoInicial)
    }
    var dataPrevistaTexto by rememberSaveable(ausenciaCodigoEdicao) {
        mutableStateOf(TextoUtils.formatarData(ausenciaExistente?.plano?.dataPrevista))
    }
    var salaTexto by rememberSaveable(ausenciaCodigoEdicao) {
        mutableStateOf(ausenciaExistente?.plano?.sala.orEmpty())
    }
    var observacoesTexto by rememberSaveable(ausenciaCodigoEdicao) {
        mutableStateOf(ausenciaExistente?.plano?.observacoes.orEmpty())
    }

    var codigoHidratado by rememberSaveable(ausenciaCodigoEdicao) {
        mutableStateOf(ausenciaExistente?.ausencia?.codigo)
    }

    // Garante disciplina padrão assim que o Flow do Room emitir as disciplinas do docente
    LaunchedEffect(disciplinasDocente) {
        if (disciplinaSelecionada == null && disciplinasDocente.isNotEmpty()) {
            disciplinaSelecionada = disciplinasDocente.first().codigo
        }
    }

    // Hidrata os campos uma única vez por ausência para não sobrescrever edições em rotações
    LaunchedEffect(ausenciaExistente?.ausencia?.codigo) {
        if (ausenciaExistente != null && codigoHidratado != ausenciaExistente.ausencia.codigo) {
            disciplinaSelecionada = ausenciaExistente.ausencia.disciplinaCodigo
            dataAusenciaTexto = TextoUtils.formatarData(ausenciaExistente.ausencia.dataAusencia)
            val (h, m) = TextoUtils.separarMotivo(ausenciaExistente.ausencia.motivo)
            horarioTexto = h
            motivoTexto = m
            dataPrevistaTexto = TextoUtils.formatarData(ausenciaExistente.plano?.dataPrevista)
            salaTexto = ausenciaExistente.plano?.sala.orEmpty()
            observacoesTexto = ausenciaExistente.plano?.observacoes.orEmpty()
            codigoHidratado = ausenciaExistente.ausencia.codigo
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

    ConteudoRegistroAusencia(
        ausenciaCodigoEdicao = ausenciaCodigoEdicao,
        disciplinasDocente = disciplinasDocente,
        turmas = turmas,
        disciplinaSelecionada = disciplinaSelecionada,
        dataAusenciaTexto = dataAusenciaTexto,
        horarioTexto = horarioTexto,
        motivoTexto = motivoTexto,
        dataPrevistaTexto = dataPrevistaTexto,
        salaTexto = salaTexto,
        observacoesTexto = observacoesTexto,
        salvando = estadoFormulario is EstadoFormulario.Salvando,
        campoComErro = erroAtual?.campo,
        mensagemErro = mensagemErro,
        snackbarHostState = snackbarHostState,
        aoSelecionarDisciplina = { cod ->
            disciplinaSelecionada = cod
            ausenciaViewModel.limparErroCampo(CampoFormulario.DISCIPLINA)
        },
        aoAlterarDataAusencia = {
            dataAusenciaTexto = it
            ausenciaViewModel.limparErroCampo(CampoFormulario.DATA_AUSENCIA)
        },
        aoAlterarHorario = { horarioTexto = it },
        aoAlterarMotivo = {
            motivoTexto = it
            ausenciaViewModel.limparErroCampo(CampoFormulario.MOTIVO)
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
        aoSalvar = {
            val dados = DadosAusencia(
                disciplinaCodigo = disciplinaSelecionada,
                dataTexto = dataAusenciaTexto,
                horario = horarioTexto,
                motivo = motivoTexto,
                dataPrevistaTexto = dataPrevistaTexto,
                sala = salaTexto,
                observacoes = observacoesTexto
            )
            if (ausenciaCodigoEdicao == null) {
                ausenciaViewModel.registrarAusencia(usuarioLogado, dados, aoSucesso = aoVoltar)
            } else {
                ausenciaViewModel.editarAusencia(usuarioLogado, ausenciaCodigoEdicao, dados, aoSucesso = aoVoltar)
            }
        },
        aoVoltar = {
            ausenciaViewModel.resetarEstadoFormulario()
            aoVoltar()
        }
    )
}

/**
 * UC03 — Componente Stateless de Registro/Edição de Ausência (habilita `@Preview` — Aula A11).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ConteudoRegistroAusencia(
    ausenciaCodigoEdicao: Long?,
    disciplinasDocente: List<Disciplina>,
    turmas: List<Turma>,
    disciplinaSelecionada: Long?,
    dataAusenciaTexto: String,
    horarioTexto: String,
    motivoTexto: String,
    dataPrevistaTexto: String,
    salaTexto: String,
    observacoesTexto: String,
    salvando: Boolean,
    campoComErro: CampoFormulario?,
    mensagemErro: String?,
    snackbarHostState: SnackbarHostState,
    aoSelecionarDisciplina: (Long) -> Unit,
    aoAlterarDataAusencia: (String) -> Unit,
    aoAlterarHorario: (String) -> Unit,
    aoAlterarMotivo: (String) -> Unit,
    aoAlterarDataPrevista: (String) -> Unit,
    aoAlterarSala: (String) -> Unit,
    aoAlterarObservacoes: (String) -> Unit,
    aoSalvar: () -> Unit,
    aoVoltar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val motivosRapidos = stringArrayResource(R.array.opcoes_motivos_rapidos)
    val salasRapidas = stringArrayResource(R.array.opcoes_salas_rapidas)
    val hoje = remember { LocalDate.now() }
    val dataConvertida = TextoUtils.parseData(dataAusenciaTexto)
    val ehPlanejada = dataConvertida?.isAfter(hoje) == true
    var exibirSeletorDataAusencia by rememberSaveable { mutableStateOf(false) }
    var exibirSeletorDataPrevista by rememberSaveable { mutableStateOf(false) }

    val tituloBarra = if (ausenciaCodigoEdicao == null) {
        stringResource(R.string.registro_ausencia_titulo_novo)
    } else {
        stringResource(
            R.string.registro_ausencia_titulo_editar,
            TextoUtils.formatarCodigo(ausenciaCodigoEdicao)
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = tituloBarra, style = MaterialTheme.typography.titleLarge) },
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
            Text(
                text = stringResource(R.string.registro_ausencia_subtitulo),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Card 1: Dados da Ausência (UC03)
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
                    // 1. Seleção de Disciplina do Docente
                    Text(
                        text = stringResource(R.string.registro_secao_disciplina_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (disciplinasDocente.isEmpty()) {
                        Text(
                            text = stringResource(R.string.registro_sem_disciplinas_docente),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            disciplinasDocente.forEach { disc ->
                                val siglaTurma = turmas.firstOrNull { it.codigo == disc.turmaCodigo }?.sigla.orEmpty()
                                val horarioTurno = horarioPadraoTurno(disc.turno)
                                FilterChip(
                                    selected = disciplinaSelecionada == disc.codigo,
                                    onClick = {
                                        aoSelecionarDisciplina(disc.codigo)
                                        if (horarioTexto.isBlank()) {
                                            aoAlterarHorario(horarioTurno)
                                        }
                                    },
                                    label = {
                                        Text(
                                            stringResource(
                                                R.string.registro_disciplina_item_formato,
                                                disc.sigla,
                                                siglaTurma,
                                                rotuloTurno(disc.turno),
                                                disc.cargaHoraria
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }
                    if (campoComErro == CampoFormulario.DISCIPLINA && mensagemErro != null) {
                        Text(
                            text = mensagemErro,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    HorizontalDivider()

                    // 2. Data da Ausência + Atalhos + Classificação Automática
                    val erroData = campoComErro == CampoFormulario.DATA_AUSENCIA
                    OutlinedTextField(
                        value = dataAusenciaTexto,
                        onValueChange = aoAlterarDataAusencia,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.registro_campo_data_label)) },
                        placeholder = { Text(stringResource(R.string.registro_campo_data_placeholder)) },
                        trailingIcon = {
                            IconButton(onClick = { exibirSeletorDataAusencia = true }) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = stringResource(R.string.acao_selecionar_data)
                                )
                            }
                        },
                        isError = erroData,
                        supportingText = {
                            if (erroData && mensagemErro != null) {
                                Text(mensagemErro)
                            }
                        }
                    )

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            AssistChip(
                                onClick = { aoAlterarDataAusencia(TextoUtils.formatarData(hoje)) },
                                label = { Text(stringResource(R.string.registro_atalho_data_hoje)) }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = { aoAlterarDataAusencia(TextoUtils.formatarData(hoje.plusDays(1))) },
                                label = { Text(stringResource(R.string.registro_atalho_data_amanha)) }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = { aoAlterarDataAusencia(TextoUtils.formatarData(hoje.plusDays(7))) },
                                label = { Text(stringResource(R.string.registro_atalho_data_proxima_semana)) }
                            )
                        }
                    }

                    if (dataConvertida != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val rotuloTipo = if (ehPlanejada) {
                                stringResource(R.string.tipo_ausencia_planejada)
                            } else {
                                stringResource(R.string.tipo_ausencia_emergencial)
                            }
                            Text(
                                text = stringResource(R.string.registro_classificacao_automatica, rotuloTipo),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            BadgeTipoAusencia(planejada = ehPlanejada)
                        }
                    }

                    // 3. Horário / Bloco de Aulas Afetadas (TAP item 6)
                    OutlinedTextField(
                        value = horarioTexto,
                        onValueChange = aoAlterarHorario,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.registro_campo_horario_label)) },
                        placeholder = { Text(stringResource(R.string.registro_campo_horario_placeholder)) }
                    )

                    // 4. Chips Rápidos de Motivo (<string-array> + LazyRow — Aula A10, Slide 11)
                    Text(
                        text = stringResource(R.string.registro_secao_motivos_rapidos),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(
                        contentPadding = PaddingValues(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(motivosRapidos) { sugestao ->
                            AssistChip(
                                onClick = {
                                    val novoMotivo = if (motivoTexto.isBlank()) {
                                        sugestao
                                    } else {
                                        "$sugestao — ${motivoTexto.trim()}"
                                    }
                                    aoAlterarMotivo(novoMotivo)
                                },
                                label = { Text(sugestao) }
                            )
                        }
                    }

                    val erroMotivo = campoComErro == CampoFormulario.MOTIVO
                    OutlinedTextField(
                        value = motivoTexto,
                        onValueChange = aoAlterarMotivo,
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.registro_campo_motivo_label)) },
                        placeholder = { Text(stringResource(R.string.registro_campo_motivo_placeholder)) },
                        isError = erroMotivo,
                        supportingText = {
                            if (erroMotivo && mensagemErro != null) {
                                Text(mensagemErro)
                            }
                        }
                    )
                }
            }

            // Card 2: Seção Integrada <<include>> UC04 — Plano de Reposição (no cadastro inicial)
            if (ausenciaCodigoEdicao == null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.registro_secao_include_plano_titulo),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.registro_secao_include_plano_dica),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        val erroDataPrevista = campoComErro == CampoFormulario.DATA_PREVISTA
                        OutlinedTextField(
                            value = dataPrevistaTexto,
                            onValueChange = aoAlterarDataPrevista,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.plano_campo_data_prevista_label)) },
                            placeholder = {
                                Text(
                                    stringResource(
                                        R.string.plano_campo_data_prevista_placeholder,
                                        dataAusenciaTexto.ifBlank { TextoUtils.formatarData(hoje) }
                                    )
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { exibirSeletorDataPrevista = true }) {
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

                        val baseDataReposicao = dataConvertida ?: hoje
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                AssistChip(
                                    onClick = {
                                        aoAlterarDataPrevista(TextoUtils.formatarData(baseDataReposicao.plusDays(3)))
                                    },
                                    label = { Text(stringResource(R.string.plano_atalho_data_mais_3_dias)) }
                                )
                            }
                            item {
                                AssistChip(
                                    onClick = {
                                        aoAlterarDataPrevista(TextoUtils.formatarData(baseDataReposicao.plusDays(7)))
                                    },
                                    label = { Text(stringResource(R.string.plano_atalho_data_mais_7_dias)) }
                                )
                            }
                            item {
                                AssistChip(
                                    onClick = {
                                        aoAlterarDataPrevista(TextoUtils.formatarData(baseDataReposicao.plusDays(14)))
                                    },
                                    label = { Text(stringResource(R.string.plano_atalho_data_mais_14_dias)) }
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.plano_secao_salas_rapidas),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(salasRapidas) { salaSugerida ->
                                AssistChip(
                                    onClick = { aoAlterarSala(salaSugerida) },
                                    label = { Text(salaSugerida) }
                                )
                            }
                        }

                        val erroSala = campoComErro == CampoFormulario.SALA
                        OutlinedTextField(
                            value = salaTexto,
                            onValueChange = aoAlterarSala,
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
                    }
                }
            }

            // Botões de Ação
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = aoVoltar,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.acao_cancelar))
                }
                Button(
                    onClick = aoSalvar,
                    enabled = !salvando,
                    modifier = Modifier.weight(1.5f)
                ) {
                    Text(
                        text = if (ausenciaCodigoEdicao == null) {
                            stringResource(R.string.registro_botao_salvar_nova)
                        } else {
                            stringResource(R.string.registro_botao_salvar_edicao)
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (exibirSeletorDataAusencia) {
        DialogoSeletorData(
            dataInicial = dataConvertida ?: hoje,
            aoSelecionarData = { data -> aoAlterarDataAusencia(TextoUtils.formatarData(data)) },
            aoDispensar = { exibirSeletorDataAusencia = false }
        )
    }

    if (exibirSeletorDataPrevista) {
        val dataPrevistaAtual = TextoUtils.parseData(dataPrevistaTexto) ?: (dataConvertida ?: hoje).plusDays(7)
        DialogoSeletorData(
            dataInicial = dataPrevistaAtual,
            aoSelecionarData = { data -> aoAlterarDataPrevista(TextoUtils.formatarData(data)) },
            aoDispensar = { exibirSeletorDataPrevista = false }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewConteudoRegistroAusencia() {
    val turma = Turma(1L, "ADS-4N", 4, 1L)
    val disc = Disciplina(1L, "SLTPRIS", "Programação de Dispositivos Móveis", 80, Turno.NOTURNO, 1L, 301001L)
    IFSIGARDTheme {
        ConteudoRegistroAusencia(
            ausenciaCodigoEdicao = null,
            disciplinasDocente = listOf(disc),
            turmas = listOf(turma),
            disciplinaSelecionada = 1L,
            dataAusenciaTexto = "05/12/2026",
            horarioTexto = "19h00 - 22h30",
            motivoTexto = "Participação em banca acadêmica oficial.",
            dataPrevistaTexto = "12/12/2026",
            salaTexto = "LAB 03",
            observacoesTexto = "Reposição presencial aos sábados.",
            salvando = false,
            campoComErro = null,
            mensagemErro = null,
            snackbarHostState = remember { SnackbarHostState() },
            aoSelecionarDisciplina = {},
            aoAlterarDataAusencia = {},
            aoAlterarHorario = {},
            aoAlterarMotivo = {},
            aoAlterarDataPrevista = {},
            aoAlterarSala = {},
            aoAlterarObservacoes = {},
            aoSalvar = {},
            aoVoltar = {}
        )
    }
}

