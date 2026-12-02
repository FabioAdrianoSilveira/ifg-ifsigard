package com.example.ifgcode.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ifgcode.R
import com.example.ifgcode.model.CampoFormulario
import com.example.ifgcode.viewmodel.DadosQuadro
import com.example.ifgcode.viewmodel.EstadoUiPrincipal

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RegistroAusenciaScreen(
    estadoUi: EstadoUiPrincipal,
    dadosQuadro: DadosQuadro,
    snackbarHostState: SnackbarHostState,
    onVoltar: () -> Unit,
    onSelecionarDisciplina: (Long?) -> Unit,
    onMudarDataAusencia: (String) -> Unit,
    onMudarMotivo: (String) -> Unit,
    onMudarDataPrevista: (String) -> Unit,
    onMudarSala: (String) -> Unit,
    onMudarObservacoes: (String) -> Unit,
    onSalvar: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.titulo_registro)) })
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Text(
                        text = stringResource(R.string.aviso_plano_obrigatorio),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.rotulo_disciplina),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 6.dp)
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    dadosQuadro.disciplinas.forEach { disc ->
                        FilterChip(
                            selected = estadoUi.disciplinaSelecionadaCodigo == disc.codigo,
                            onClick = { onSelecionarDisciplina(disc.codigo) },
                            label = { Text("${disc.sigla} - ${disc.nome}") }
                        )
                    }
                }
                estadoUi.errosFormulario[CampoFormulario.DISCIPLINA]?.let { erro ->
                    Text(
                        text = erro,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                OutlinedTextField(
                    value = estadoUi.dataAusenciaTexto,
                    onValueChange = onMudarDataAusencia,
                    label = { Text(stringResource(R.string.rotulo_data_ausencia)) },
                    singleLine = true,
                    isError = estadoUi.errosFormulario.containsKey(CampoFormulario.DATA_AUSENCIA),
                    supportingText = {
                        estadoUi.errosFormulario[CampoFormulario.DATA_AUSENCIA]?.let { Text(it) }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = estadoUi.motivoTexto,
                    onValueChange = onMudarMotivo,
                    label = { Text(stringResource(R.string.rotulo_motivo)) },
                    isError = estadoUi.errosFormulario.containsKey(CampoFormulario.MOTIVO),
                    supportingText = {
                        estadoUi.errosFormulario[CampoFormulario.MOTIVO]?.let { Text(it) }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = estadoUi.dataPrevistaTexto,
                    onValueChange = onMudarDataPrevista,
                    label = { Text(stringResource(R.string.rotulo_data_prevista)) },
                    singleLine = true,
                    isError = estadoUi.errosFormulario.containsKey(CampoFormulario.DATA_PREVISAO),
                    supportingText = {
                        estadoUi.errosFormulario[CampoFormulario.DATA_PREVISAO]?.let { Text(it) }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = estadoUi.salaTexto,
                    onValueChange = onMudarSala,
                    label = { Text(stringResource(R.string.rotulo_sala)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = estadoUi.observacoesTexto,
                    onValueChange = onMudarObservacoes,
                    label = { Text(stringResource(R.string.rotulo_observacoes)) },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onVoltar,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.botao_cancelar))
                    }
                    Button(
                        onClick = onSalvar,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.botao_salvar_ausencia))
                    }
                }
            }
        }
    }
}