package com.example.ifgcode.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ifgcode.R
import com.example.ifgcode.model.PlanoReposicao
import com.example.ifgcode.model.StatusReposicao

@Composable
fun AusenciaCard(
    plano: PlanoReposicao,
    podeEditarPlano: Boolean,
    onEditarPlano: () -> Unit,
    onCancelarAusencia: () -> Unit
) {
    val ausencia = plano.ausencia
    val disciplina = ausencia.disciplina
    val turma = disciplina.turma
    val docente = ausencia.docente

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${disciplina.sigla} • ${turma.sigla} (${disciplina.turno.rotulo})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = plano.status.rotulo,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = "Curso: ${turma.curso.nome}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "Disciplina: ${disciplina.nome}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Docente: ${docente.nome}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Data da ausência: ${ausencia.dataAusencia} • Motivo: ${ausencia.motivo}",
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                text = "Reposição prevista: ${plano.dataPrevista?.toString() ?: "A definir"} | Sala: ${plano.sala.ifBlank { "A definir" }}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
            if (plano.observacoes.isNotBlank()) {
                Text(
                    text = "Plano: ${plano.observacoes}",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (podeEditarPlano && plano.status != StatusReposicao.CANCELADA) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onCancelarAusencia) {
                        Text(stringResource(R.string.botao_cancelar_ausencia))
                    }
                    TextButton(onClick = onEditarPlano) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                        Text(stringResource(R.string.botao_editar_plano))
                    }
                }
            }
        }
    }
}