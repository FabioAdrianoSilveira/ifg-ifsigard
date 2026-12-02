package com.example.ifgcode.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ifgcode.R
import com.example.ifgcode.model.StatusReposicao
import com.example.ifgcode.viewmodel.EstadoUiPrincipal

@Composable
fun EditorPlanoDialog(
    estadoUi: EstadoUiPrincipal,
    onDismiss: () -> Unit,
    onMudarData: (String) -> Unit,
    onMudarSala: (String) -> Unit,
    onMudarObservacoes: (String) -> Unit,
    onMudarStatus: (StatusReposicao) -> Unit,
    onConfirmar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.titulo_plano)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = estadoUi.edicaoDataPrevistaTexto,
                    onValueChange = onMudarData,
                    label = { Text(stringResource(R.string.rotulo_data_prevista)) },
                    singleLine = true,
                    isError = estadoUi.erroEdicaoPlano != null,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = estadoUi.edicaoSalaTexto,
                    onValueChange = onMudarSala,
                    label = { Text(stringResource(R.string.rotulo_sala)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = estadoUi.edicaoObservacoesTexto,
                    onValueChange = onMudarObservacoes,
                    label = { Text(stringResource(R.string.rotulo_observacoes)) },
                    modifier = Modifier.fillMaxWidth()
                )

                StatusReposicao.entries.forEach { status ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RadioButton(
                            selected = estadoUi.edicaoStatus == status,
                            onClick = { onMudarStatus(status) }
                        )
                        Text(text = status.rotulo, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                estadoUi.erroEdicaoPlano?.let { erro ->
                    Text(
                        text = erro,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirmar) {
                Text(stringResource(R.string.botao_salvar_plano))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.botao_cancelar))
            }
        }
    )
}