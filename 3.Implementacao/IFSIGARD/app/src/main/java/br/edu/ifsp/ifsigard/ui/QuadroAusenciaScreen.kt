package br.edu.ifsp.ifsigard.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.edu.ifsp.ifsigard.R
import br.edu.ifsp.ifsigard.model.Ausencia
import br.edu.ifsp.ifsigard.model.AusenciaCompleta
import br.edu.ifsp.ifsigard.model.Disciplina
import br.edu.ifsp.ifsigard.model.DisciplinaComTurma
import br.edu.ifsp.ifsigard.model.FiltroAusencia
import br.edu.ifsp.ifsigard.model.Perfil
import br.edu.ifsp.ifsigard.model.PlanoReposicao
import br.edu.ifsp.ifsigard.model.StatusReposicao
import br.edu.ifsp.ifsigard.model.Turma
import br.edu.ifsp.ifsigard.model.Turno
import br.edu.ifsp.ifsigard.model.Usuario
import br.edu.ifsp.ifsigard.service.TextoUtils
import br.edu.ifsp.ifsigard.ui.components.CartaoAusenciaItem
import br.edu.ifsp.ifsigard.ui.components.DialogoConfirmarCancelamentoAusencia
import br.edu.ifsp.ifsigard.ui.components.DialogoSeletorData
import br.edu.ifsp.ifsigard.ui.components.rotuloPerfil
import br.edu.ifsp.ifsigard.ui.components.traduzirErro
import br.edu.ifsp.ifsigard.ui.components.traduzirSucesso
import br.edu.ifsp.ifsigard.ui.theme.IFSIGARDTheme
import br.edu.ifsp.ifsigard.viewmodel.AusenciaViewModel
import br.edu.ifsp.ifsigard.viewmodel.EstadoFormulario
import br.edu.ifsp.ifsigard.viewmodel.EstadoListaAusencias
import java.time.LocalDate

/**
 * UC02 — Consultar ausências (`<<Composable>> QuadroAusenciaScreen` do Modelo de Arquitetura).
 * Componente Stateful que observa o [AusenciaViewModel] e delega a renderização a [ConteudoQuadroAusencia].
 */
@Composable
fun QuadroAusenciaScreen(
    usuarioLogado: Usuario,
    ausenciaViewModel: AusenciaViewModel,
    aoAbrirNovaAusencia: () -> Unit,
    aoEditarAusencia: (Long) -> Unit,
    aoGerenciarPlano: (Long) -> Unit,
    aoAbrirPainelCoordenacao: (Long?) -> Unit,
    aoDeslogar: () -> Unit
) {
    val estadoLista by ausenciaViewModel.estadoLista.collectAsStateWithLifecycle()
    val filtroAtual by ausenciaViewModel.filtroAtual.collectAsStateWithLifecycle()
    val turmas by ausenciaViewModel.turmas.collectAsStateWithLifecycle()
    val disciplinas by ausenciaViewModel.disciplinas.collectAsStateWithLifecycle()
    val estadoFormulario by ausenciaViewModel.estadoFormulario.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var ausenciaParaCancelar by remember { mutableStateOf<AusenciaCompleta?>(null) }

    val erroOperacao = estadoFormulario as? EstadoFormulario.Erro
    val mensagemErro = erroOperacao?.let { traduzirErro(it.motivo) }

    val sucessoOperacao = estadoFormulario as? EstadoFormulario.Sucesso
    val mensagemSucesso = sucessoOperacao?.let { traduzirSucesso(it.tipo, it.detalhe) }

    LaunchedEffect(mensagemErro) {
        if (mensagemErro != null) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(mensagemErro)
            ausenciaViewModel.resetarEstadoFormulario()
        }
    }

    LaunchedEffect(mensagemSucesso) {
        if (mensagemSucesso != null) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(mensagemSucesso)
            ausenciaViewModel.resetarEstadoFormulario()
        }
    }

    ConteudoQuadroAusencia(
        usuarioLogado = usuarioLogado,
        estadoLista = estadoLista,
        filtro = filtroAtual,
        turmas = turmas,
        disciplinas = disciplinas,
        snackbarHostState = snackbarHostState,
        aoAtualizarTermoBusca = ausenciaViewModel::atualizarTermoBusca,
        aoSelecionarTurma = ausenciaViewModel::selecionarTurmaFiltro,
        aoSelecionarDisciplina = ausenciaViewModel::selecionarDisciplinaFiltro,
        aoSelecionarData = ausenciaViewModel::selecionarDataFiltro,
        aoSelecionarStatus = ausenciaViewModel::selecionarStatusFiltro,
        aoAlternarMinhasAusencias = { ausenciaViewModel.alternarSomenteMinhasAusencias(usuarioLogado.prontuario) },
        aoLimparFiltros = ausenciaViewModel::limparFiltros,
        aoAbrirNovaAusencia = aoAbrirNovaAusencia,
        aoEditarAusencia = { item -> aoEditarAusencia(item.ausencia.codigo) },
        aoGerenciarPlano = { item -> aoGerenciarPlano(item.ausencia.codigo) },
        aoSolicitarCancelamento = { item -> ausenciaParaCancelar = item },
        aoValidarCoordenacao = { item -> aoAbrirPainelCoordenacao(item.ausencia.codigo) },
        aoAbrirPainelGeralCoordenacao = { aoAbrirPainelCoordenacao(null) },
        aoDeslogar = aoDeslogar
    )

    val alvoCancelamento = ausenciaParaCancelar
    if (alvoCancelamento != null) {
        DialogoConfirmarCancelamentoAusencia(
            ausencia = alvoCancelamento,
            aoConfirmarCancelamentoRastreavel = {
                val codigo = alvoCancelamento.ausencia.codigo
                ausenciaParaCancelar = null
                ausenciaViewModel.cancelarAusencia(usuarioLogado, codigo)
            },
            aoConfirmarExclusaoDefinitiva = {
                val codigo = alvoCancelamento.ausencia.codigo
                ausenciaParaCancelar = null
                ausenciaViewModel.excluirAusencia(usuarioLogado, codigo)
            },
            aoDispensar = { ausenciaParaCancelar = null }
        )
    }
}

/**
 * UC02 — Componente Stateless do Mural de Ausências (habilita `@Preview` — Aula A11, Slide 14).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConteudoQuadroAusencia(
    usuarioLogado: Usuario,
    estadoLista: EstadoListaAusencias,
    filtro: FiltroAusencia,
    turmas: List<Turma>,
    disciplinas: List<Disciplina>,
    snackbarHostState: SnackbarHostState,
    aoAtualizarTermoBusca: (String) -> Unit,
    aoSelecionarTurma: (Long?) -> Unit,
    aoSelecionarDisciplina: (Long?) -> Unit,
    aoSelecionarData: (LocalDate?) -> Unit,
    aoSelecionarStatus: (StatusReposicao?) -> Unit,
    aoAlternarMinhasAusencias: () -> Unit,
    aoLimparFiltros: () -> Unit,
    aoAbrirNovaAusencia: () -> Unit,
    aoEditarAusencia: (AusenciaCompleta) -> Unit,
    aoGerenciarPlano: (AusenciaCompleta) -> Unit,
    aoSolicitarCancelamento: (AusenciaCompleta) -> Unit,
    aoValidarCoordenacao: (AusenciaCompleta) -> Unit,
    aoAbrirPainelGeralCoordenacao: () -> Unit,
    aoDeslogar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primeiroNome = TextoUtils.primeiroNome(usuarioLogado.nome)
    val perfilTexto = rotuloPerfil(usuarioLogado.perfil)
    val rotulosFiltroStatus = stringArrayResource(R.array.filtros_status_reposicao)
    val hoje = remember { LocalDate.now() }
    var exibirSeletorData by rememberSaveable { mutableStateOf(false) }
    val opcoesStatus: List<StatusReposicao?> = listOf(
        null,
        StatusReposicao.PENDENTE,
        StatusReposicao.AGENDADA,
        StatusReposicao.CONCLUIDA,
        StatusReposicao.CANCELADA
    )

    val disciplinasVisiveis = if (filtro.turmaCodigo == null) {
        disciplinas
    } else {
        disciplinas.filter { it.turmaCodigo == filtro.turmaCodigo }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.quadro_titulo),
                            style = MaterialTheme.typography.titleLarge
                        )
                        // Saudação com múltiplos placeholders %1$s, %2$s (Aula A10)
                        Text(
                            text = stringResource(R.string.saudacao_usuario, primeiroNome, perfilTexto),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = aoDeslogar) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = stringResource(R.string.acao_sair),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        floatingActionButton = {
            // FAB visível exclusivamente para DOCENTE (Seção 7.2 / UC02)
            if (usuarioLogado.perfil == Perfil.DOCENTE) {
                FloatingActionButton(
                    onClick = aoAbrirNovaAusencia,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.quadro_fab_nova_ausencia)
                        )
                        Text(
                            text = stringResource(R.string.quadro_fab_nova_ausencia),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Atalho superior para o Painel de Validação e Relatórios quando logado como COORDENACAO
            if (usuarioLogado.perfil == Perfil.COORDENACAO) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                R.string.resumo_usuario_prontuario,
                                TextoUtils.formatarProntuario(usuarioLogado.prontuario),
                                perfilTexto
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        FilledTonalButton(onClick = aoAbrirPainelGeralCoordenacao) {
                            Text(stringResource(R.string.quadro_botao_painel_coordenacao))
                        }
                    }
                }
            }

            // Painel de Busca e Filtros Combináveis (UC02)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = filtro.termoBusca,
                    onValueChange = aoAtualizarTermoBusca,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (filtro.termoBusca.isNotEmpty()) {
                            IconButton(onClick = { aoAtualizarTermoBusca("") }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = stringResource(R.string.quadro_filtro_limpar)
                                )
                            }
                        }
                    },
                    label = { Text(stringResource(R.string.quadro_busca_label)) },
                    placeholder = { Text(stringResource(R.string.quadro_busca_placeholder)) }
                )

                // Linha 1 de Chips: Status da Reposição lidos de <string-array> (Aula A10, Slide 11)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(rotulosFiltroStatus) { indice, rotulo ->
                        val statusCorrespondente = opcoesStatus.getOrNull(indice)
                        FilterChip(
                            selected = filtro.status == statusCorrespondente,
                            onClick = { aoSelecionarStatus(statusCorrespondente) },
                            label = { Text(rotulo) }
                        )
                    }
                }

                // Linha 2 de Chips: Filtro Rápido do Docente ("Minhas Ausências") + Data + Turmas + Disciplinas
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (usuarioLogado.perfil == Perfil.DOCENTE) {
                        item(key = "minhas_ausencias") {
                            FilterChip(
                                selected = filtro.somenteDoDocente == usuarioLogado.prontuario,
                                onClick = aoAlternarMinhasAusencias,
                                label = { Text(stringResource(R.string.quadro_filtro_minhas_ausencias)) }
                            )
                        }
                    }

                    item(key = "data_hoje") {
                        FilterChip(
                            selected = filtro.data == hoje,
                            onClick = {
                                aoSelecionarData(if (filtro.data == hoje) null else hoje)
                            },
                            label = { Text(stringResource(R.string.quadro_filtro_data_hoje)) }
                        )
                    }

                    item(key = "data_personalizada") {
                        val dataFiltrada = filtro.data
                        FilterChip(
                            selected = dataFiltrada != null,
                            onClick = { exibirSeletorData = true },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = stringResource(R.string.acao_selecionar_data),
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = if (dataFiltrada != null) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = stringResource(R.string.acao_limpar_data),
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clickable { aoSelecionarData(null) }
                                    )
                                }
                            } else {
                                null
                            },
                            label = {
                                Text(
                                    if (dataFiltrada != null) {
                                        stringResource(
                                            R.string.quadro_filtro_data_prefixo,
                                            TextoUtils.formatarData(dataFiltrada)
                                        )
                                    } else {
                                        stringResource(R.string.quadro_filtro_data_escolher)
                                    }
                                )
                            }
                        )
                    }

                    item(key = "todas_turmas") {
                        FilterChip(
                            selected = filtro.turmaCodigo == null,
                            onClick = { aoSelecionarTurma(null) },
                            label = { Text(stringResource(R.string.quadro_filtro_turma_todas)) }
                        )
                    }

                    items(
                        items = turmas,
                        key = { "turma_${it.codigo}" }
                    ) { turma ->
                        FilterChip(
                            selected = filtro.turmaCodigo == turma.codigo,
                            onClick = {
                                val novo = if (filtro.turmaCodigo == turma.codigo) null else turma.codigo
                                aoSelecionarTurma(novo)
                            },
                            label = {
                                Text(stringResource(R.string.quadro_filtro_turma_prefixo, turma.sigla))
                            }
                        )
                    }

                    items(
                        items = disciplinasVisiveis,
                        key = { "disc_${it.codigo}" }
                    ) { disc ->
                        FilterChip(
                            selected = filtro.disciplinaCodigo == disc.codigo,
                            onClick = {
                                val novo = if (filtro.disciplinaCodigo == disc.codigo) null else disc.codigo
                                aoSelecionarDisciplina(novo)
                            },
                            label = {
                                Text(stringResource(R.string.quadro_filtro_disciplina_prefixo, disc.sigla))
                            }
                        )
                    }
                }
            }

            // Corpo Reativo: Carregando vs. Pronta (Aula A13, Slides 13 e 14)
            when (estadoLista) {
                is EstadoListaAusencias.Carregando -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.quadro_carregando),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                is EstadoListaAusencias.Pronta -> {
                    val ausencias = estadoLista.ausencias

                    // Barra de resumo com <plurals> + botão Limpar Filtros
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = pluralStringResource(
                                R.plurals.contagem_ausencias,
                                ausencias.size,
                                ausencias.size
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (filtro.ativo) {
                            TextButton(onClick = aoLimparFiltros) {
                                Text(stringResource(R.string.quadro_filtro_limpar))
                            }
                        }
                    }

                    if (ausencias.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.quadro_lista_vazia_titulo),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.quadro_lista_vazia_subtitulo),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        // LazyColumn otimizada com key = { it.ausencia.codigo } (Aula A13, Slide 21)
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 6.dp,
                                bottom = 88.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = ausencias,
                                key = { it.ausencia.codigo }
                            ) { item ->
                                CartaoAusenciaItem(
                                    item = item,
                                    usuarioLogado = usuarioLogado,
                                    aoEditarAusencia = aoEditarAusencia,
                                    aoGerenciarPlano = aoGerenciarPlano,
                                    aoSolicitarCancelamento = aoSolicitarCancelamento,
                                    aoValidarCoordenacao = aoValidarCoordenacao
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (exibirSeletorData) {
        DialogoSeletorData(
            dataInicial = filtro.data ?: hoje,
            aoSelecionarData = aoSelecionarData,
            aoDispensar = { exibirSeletorData = false }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewConteudoQuadroAusencia() {
    val docente = Usuario(301001L, "Prof. Fábio de Paula Santos", "fabio.santos@ifsp.edu.br", true, Perfil.DOCENTE)
    val turma = Turma(codigo = 1L, sigla = "ADS-4N", semestre = 4, cursoId = 1L)
    val disc = Disciplina(
        codigo = 1L,
        sigla = "SLTPRIS",
        nome = "Programação de Dispositivos Móveis",
        cargaHoraria = 80,
        turno = Turno.NOTURNO,
        turmaCodigo = 1L,
        docenteProntuario = 301001L
    )
    val exemplo = AusenciaCompleta(
        ausencia = Ausencia(
            codigo = 7L,
            dataAusencia = LocalDate.of(2026, 12, 4),
            motivo = "[19h00 - 22h30] Participação em Congresso de Tecnologia e Inovação do IFSP.",
            dataRegistro = LocalDate.of(2026, 11, 30),
            disciplinaCodigo = 1L,
            docenteProntuario = 301001L
        ),
        disciplinaComTurma = DisciplinaComTurma(disciplina = disc, turma = turma),
        docente = docente,
        plano = PlanoReposicao(
            codigo = 1L,
            dataPrevista = LocalDate.of(2026, 12, 12),
            sala = "LAB 03",
            observacoes = "Sábado das 08h00 às 11h30 — laboratório prático Room + Compose.",
            status = StatusReposicao.AGENDADA,
            validadoCoordenacao = true,
            ausenciaCodigo = 7L
        )
    )

    IFSIGARDTheme {
        ConteudoQuadroAusencia(
            usuarioLogado = docente,
            estadoLista = EstadoListaAusencias.Pronta(listOf(exemplo)),
            filtro = FiltroAusencia(),
            turmas = listOf(turma),
            disciplinas = listOf(disc),
            snackbarHostState = remember { SnackbarHostState() },
            aoAtualizarTermoBusca = {},
            aoSelecionarTurma = {},
            aoSelecionarDisciplina = {},
            aoSelecionarData = {},
            aoSelecionarStatus = {},
            aoAlternarMinhasAusencias = {},
            aoLimparFiltros = {},
            aoAbrirNovaAusencia = {},
            aoEditarAusencia = {},
            aoGerenciarPlano = {},
            aoSolicitarCancelamento = {},
            aoValidarCoordenacao = {},
            aoAbrirPainelGeralCoordenacao = {},
            aoDeslogar = {}
        )
    }
}

