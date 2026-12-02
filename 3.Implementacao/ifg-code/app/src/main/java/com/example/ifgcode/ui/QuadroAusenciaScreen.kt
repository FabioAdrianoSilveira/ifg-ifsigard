package com.example.ifgcode.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ifgcode.R
import com.example.ifgcode.model.Perfil
import com.example.ifgcode.model.PlanoReposicao
import com.example.ifgcode.model.StatusReposicao
import com.example.ifgcode.viewmodel.DadosQuadro
import com.example.ifgcode.viewmodel.EstadoUiPrincipal

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuadroAusenciaScreen(
    estadoUi: EstadoUiPrincipal,
    dadosQuadro: DadosQuadro,
    snackbarHostState: SnackbarHostState,
    onSair: () -> Unit,
    onAbrirRegistro: () -> Unit,
    onFiltrarStatus: (StatusReposicao?) -> Unit,
    onFiltrarTurma: (String?) -> Unit,
    onFiltrarDisciplina: (String?) -> Unit,
    onBuscarData: (String) -> Unit,
    onLimparFiltros: () -> Unit,
    onAbrirEditorPlano: (PlanoReposicao) -> Unit,
    onFecharEditorPlano: () -> Unit,
    onMudarEdicaoDataPrevista: (String) -> Unit,
    onMudarEdicaoSala: (String) -> Unit,
    onMudarEdicaoObservacoes: (String) -> Unit,
    onMudarEdicaoStatus: (StatusReposicao) -> Unit,
    onSalvarEdicaoPlano: () -> Unit,
    onCancelarAusencia: (PlanoReposicao) -> Unit
) {
    val usuario = estadoUi.usuarioLogado ?: return
    val podeCriar = usuario.perfil == Perfil.DOCENTE || usuario.perfil == Perfil.COORDENACAO

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.titulo_quadro)) },
                actions = {
                    IconButton(onClick = onSair) {
                        Icon(
                            imageVector = Icons.Default.ExitToApp,
                            contentDescription = stringResource(R.string.sair)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (podeCriar) {
                FloatingActionButton(onClick = onAbrirRegistro) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.nova_ausencia)
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.perfil_logado,
                        usuario.perfil.rotulo,
                        usuario.nome
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = stringResource(R.string.filtro_status),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = estadoUi.filtro.status == null,
                        onClick = { onFiltrarStatus(null) },
                        label = { Text("Todos") }
                    )
                    StatusReposicao.entries.forEach { status ->
                        FilterChip(
                            selected = estadoUi.filtro.status == status,
                            onClick = {
                                onFiltrarStatus(
                                    if (estadoUi.filtro.status == status) null else status
                                )
                            },
                            label = { Text(status.rotulo) }
                        )
                    }
                }

                if (dadosQuadro.turmas.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.filtro_turma),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = estadoUi.filtro.turmaSigla == null,
                            onClick = { onFiltrarTurma(null) },
                            label = { Text("Todas") }
                        )
                        dadosQuadro.turmas.forEach { turma ->
                            FilterChip(
                                selected = estadoUi.filtro.turmaSigla == turma.sigla,
                                onClick = {
                                    onFiltrarTurma(
                                        if (estadoUi.filtro.turmaSigla == turma.sigla) null
                                        else turma.sigla
                                    )
                                },
                                label = { Text(turma.sigla) }
                            )
                        }
                    }
                }

                if (dadosQuadro.disciplinas.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.filtro_disciplina),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = estadoUi.filtro.disciplinaSigla == null,
                            onClick = { onFiltrarDisciplina(null) },
                            label = { Text("Todas") }
                        )
                        dadosQuadro.disciplinas.forEach { disc ->
                            FilterChip(
                                selected = estadoUi.filtro.disciplinaSigla == disc.sigla,
                                onClick = {
                                    onFiltrarDisciplina(
                                        if (estadoUi.filtro.disciplinaSigla == disc.sigla) null
                                        else disc.sigla
                                    )
                                },
                                label = { Text(disc.sigla) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = estadoUi.filtro.buscaData,
                    onValueChange = onBuscarData,
                    label = { Text(stringResource(R.string.filtro_data)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.contador_ausencias,
                            dadosQuadro.planos.size,
                            dadosQuadro.planos.size
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = onLimparFiltros) {
                        Text(stringResource(R.string.limpar_filtros))
                    }
                }
            }

            if (dadosQuadro.planos.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.sem_ausencias),
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(
                    items = dadosQuadro.planos,
                    key = { it.codigo }
                ) { plano ->
                    val podeEditarPlano = usuario.perfil == Perfil.COORDENACAO ||
                            (usuario.perfil == Perfil.DOCENTE &&
                                    usuario.prontuario == plano.ausencia.docente.prontuario)

                    AusenciaCard(
                        plano = plano,
                        podeEditarPlano = podeEditarPlano,
                        onEditarPlano = { onAbrirEditorPlano(plano) },
                        onCancelarAusencia = { onCancelarAusencia(plano) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }

        if (estadoUi.planoEmEdicao != null) {
            EditorPlanoDialog(
                estadoUi = estadoUi,
                onDismiss = onFecharEditorPlano,
                onMudarData = onMudarEdicaoDataPrevista,
                onMudarSala = onMudarEdicaoSala,
                onMudarObservacoes = onMudarEdicaoObservacoes,
                onMudarStatus = onMudarEdicaoStatus,
                onConfirmar = onSalvarEdicaoPlano
            )
        }
    }
}