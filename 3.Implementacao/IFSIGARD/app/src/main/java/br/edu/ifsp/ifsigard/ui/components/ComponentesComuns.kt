package br.edu.ifsp.ifsigard.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.edu.ifsp.ifsigard.R
import br.edu.ifsp.ifsigard.model.AusenciaCompleta
import br.edu.ifsp.ifsigard.model.Perfil
import br.edu.ifsp.ifsigard.model.StatusReposicao
import br.edu.ifsp.ifsigard.model.Turno
import br.edu.ifsp.ifsigard.model.Usuario
import br.edu.ifsp.ifsigard.model.disciplina
import br.edu.ifsp.ifsigard.model.planejada
import br.edu.ifsp.ifsigard.model.status
import br.edu.ifsp.ifsigard.model.turma
import br.edu.ifsp.ifsigard.service.TextoUtils
import br.edu.ifsp.ifsigard.ui.theme.CorStatusAgendadaFundo
import br.edu.ifsp.ifsigard.ui.theme.CorStatusAgendadaTexto
import br.edu.ifsp.ifsigard.ui.theme.CorStatusCanceladaFundo
import br.edu.ifsp.ifsigard.ui.theme.CorStatusCanceladaTexto
import br.edu.ifsp.ifsigard.ui.theme.CorStatusConcluidaFundo
import br.edu.ifsp.ifsigard.ui.theme.CorStatusConcluidaTexto
import br.edu.ifsp.ifsigard.ui.theme.CorStatusPendenteFundo
import br.edu.ifsp.ifsigard.ui.theme.CorStatusPendenteTexto
import br.edu.ifsp.ifsigard.ui.theme.IfVerdeClaroContainer
import br.edu.ifsp.ifsigard.ui.theme.IfVerdePrimario
import br.edu.ifsp.ifsigard.ui.theme.IfVermelhoClaroContainer
import br.edu.ifsp.ifsigard.ui.theme.IfVermelhoDestaque
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Avatar circular com as iniciais do nome extraídas via TextoUtils.iniciais() (Aula A10). */
@Composable
fun AvatarIniciais(
    nomeCompleto: String,
    modifier: Modifier = Modifier
) {
    val iniciais = TextoUtils.iniciais(nomeCompleto)
    Box(
        modifier = modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = iniciais,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

/** Etiqueta colorida para o [StatusReposicao] da ausência. */
@Composable
fun BadgeStatusReposicao(
    status: StatusReposicao,
    modifier: Modifier = Modifier
) {
    val (corFundo, corTexto) = when (status) {
        StatusReposicao.PENDENTE -> CorStatusPendenteFundo to CorStatusPendenteTexto
        StatusReposicao.AGENDADA -> CorStatusAgendadaFundo to CorStatusAgendadaTexto
        StatusReposicao.CONCLUIDA -> CorStatusConcluidaFundo to CorStatusConcluidaTexto
        StatusReposicao.CANCELADA -> CorStatusCanceladaFundo to CorStatusCanceladaTexto
    }
    Surface(
        modifier = modifier,
        color = corFundo,
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(
            text = rotuloStatusReposicao(status),
            color = corTexto,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/** Etiqueta Planejada vs. Emergencial ([PREMISSA P05]). */
@Composable
fun BadgeTipoAusencia(
    planejada: Boolean,
    modifier: Modifier = Modifier
) {
    val corFundo = if (planejada) IfVerdeClaroContainer else IfVermelhoClaroContainer
    val corTexto = if (planejada) IfVerdePrimario else IfVermelhoDestaque
    val rotulo = if (planejada) {
        stringResource(R.string.tipo_ausencia_planejada)
    } else {
        stringResource(R.string.tipo_ausencia_emergencial)
    }
    Surface(
        modifier = modifier,
        color = corFundo,
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = rotulo,
            color = corTexto,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/** Selo indicando se o plano foi validado pela Coordenação de Curso ([PREMISSA P03]). */
@Composable
fun SeloValidacaoCoordenacao(
    validado: Boolean,
    modifier: Modifier = Modifier
) {
    val icone = if (validado) Icons.Default.CheckCircle else Icons.Default.Info
    val cor = if (validado) IfVerdePrimario else CorStatusPendenteTexto
    val texto = if (validado) {
        stringResource(R.string.card_selo_validado_coordenacao)
    } else {
        stringResource(R.string.card_selo_aguardando_validacao)
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icone,
            contentDescription = null,
            tint = cor,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = texto,
            style = MaterialTheme.typography.labelMedium,
            color = cor,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Cartão Stateless de uma [AusenciaCompleta] exibido no mural (UC02) e no painel da Coordenação (UC05).
 * Exibe botões contextuais conforme o [usuarioLogado] e a matriz de permissões (Seção 7.2).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CartaoAusenciaItem(
    item: AusenciaCompleta,
    usuarioLogado: Usuario?,
    aoEditarAusencia: (AusenciaCompleta) -> Unit,
    aoGerenciarPlano: (AusenciaCompleta) -> Unit,
    aoSolicitarCancelamento: (AusenciaCompleta) -> Unit,
    aoValidarCoordenacao: (AusenciaCompleta) -> Unit,
    modifier: Modifier = Modifier
) {
    var motivoExpandido by rememberSaveable(item.ausencia.codigo) { mutableStateOf(false) }

    val codigoFormatado = TextoUtils.formatarCodigo(item.ausencia.codigo)
    val dataAusenciaTexto = TextoUtils.formatarData(item.ausencia.dataAusencia)
    val dataRegistroTexto = TextoUtils.formatarData(item.ausencia.dataRegistro)
    val (horarioExtraido, motivoBase) = TextoUtils.separarMotivo(item.ausencia.motivo)
    val turnoDisciplina = item.disciplina?.turno ?: Turno.NOTURNO
    val horarioExibido = horarioExtraido.ifBlank { horarioPadraoTurno(turnoDisciplina) }

    val ehAutorDocente = usuarioLogado?.perfil == Perfil.DOCENTE &&
        usuarioLogado.prontuario == item.ausencia.docenteProntuario
    val ehCoordenacao = usuarioLogado?.perfil == Perfil.COORDENACAO

    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Linha 1: Protocolo + Badges (Tipo + Status)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.card_protocolo_formato, codigoFormatado, dataRegistroTexto),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BadgeTipoAusencia(planejada = item.ausencia.planejada)
                    BadgeStatusReposicao(status = item.status)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Linha 2: Disciplina, Turma e Turno
            Text(
                text = stringResource(
                    R.string.card_disciplina_turma_formato,
                    item.disciplina?.sigla.orEmpty(),
                    item.disciplina?.nome.orEmpty(),
                    item.turma?.sigla.orEmpty(),
                    rotuloTurno(turnoDisciplina)
                ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Linha 3: Docente com Avatar de iniciais + Data da Ausência e Horário
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarIniciais(nomeCompleto = item.docente?.nome.orEmpty())
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(
                            R.string.card_docente_formato,
                            item.docente?.nome.orEmpty(),
                            TextoUtils.formatarProntuario(item.ausencia.docenteProntuario)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = stringResource(R.string.card_data_ausencia_formato, dataAusenciaTexto) +
                            " • " + stringResource(R.string.card_horario_afetado_formato, horarioExibido),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Linha 4: Motivo (truncado com take() no resumo e expansível — Aula A10)
            val motivoMostrado = if (motivoExpandido) motivoBase else TextoUtils.truncar(motivoBase, 70)
            Text(
                text = stringResource(R.string.card_motivo_prefixo, motivoMostrado),
                style = MaterialTheme.typography.bodyLarge
            )
            if (motivoBase.length > 70) {
                TextButton(
                    onClick = { motivoExpandido = !motivoExpandido }
                ) {
                    Text(
                        text = if (motivoExpandido) {
                            stringResource(R.string.card_ver_menos)
                        } else {
                            stringResource(R.string.card_ver_mais)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))

            // Seção do Plano de Reposição Vinculado (<<include>> UC04)
            Text(
                text = stringResource(R.string.card_secao_reposicao_titulo),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))

            val plano = item.plano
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

            if (!plano?.observacoes.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.card_reposicao_observacoes, plano.observacoes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            SeloValidacaoCoordenacao(validado = plano?.validadoCoordenacao == true)

            // Botões contextuais conforme Perfil logado (Seção 7.2)
            if (ehAutorDocente || ehCoordenacao) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (ehAutorDocente) {
                        val ehConcluida = item.status == StatusReposicao.CONCLUIDA
                        if (!ehConcluida) {
                            OutlinedButton(onClick = { aoEditarAusencia(item) }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.card_acao_editar_ausencia))
                            }
                        }
                        FilledTonalButton(onClick = { aoGerenciarPlano(item) }) {
                            Text(
                                stringResource(
                                    if (ehConcluida) {
                                        R.string.card_acao_ver_plano
                                    } else {
                                        R.string.card_acao_gerenciar_plano
                                    }
                                )
                            )
                        }
                        if (!ehConcluida) {
                            OutlinedButton(
                                onClick = { aoSolicitarCancelamento(item) },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.card_acao_cancelar_ausencia))
                            }
                        }
                    }

                    if (ehCoordenacao) {
                        FilledTonalButton(onClick = { aoValidarCoordenacao(item) }) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.card_acao_validar_coordenacao))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Diálogo de confirmação para Cancelar (mantendo histórico com StatusReposicao.CANCELADA)
 * ou Excluir definitivamente (@Delete no Room) uma ausência ([PREMISSA P06]).
 */
@Composable
fun DialogoConfirmarCancelamentoAusencia(
    ausencia: AusenciaCompleta,
    aoConfirmarCancelamentoRastreavel: () -> Unit,
    aoConfirmarExclusaoDefinitiva: () -> Unit,
    aoDispensar: () -> Unit
) {
    val codigoFormatado = TextoUtils.formatarCodigo(ausencia.ausencia.codigo)
    AlertDialog(
        onDismissRequest = aoDispensar,
        title = {
            Text(text = stringResource(R.string.dialogo_cancelar_titulo, codigoFormatado))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = stringResource(R.string.dialogo_cancelar_mensagem))
                FilledTonalButton(
                    onClick = aoConfirmarCancelamentoRastreavel,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.dialogo_botao_marcar_cancelada))
                }
                OutlinedButton(
                    onClick = aoConfirmarExclusaoDefinitiva,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.dialogo_botao_excluir_definitivo))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = aoDispensar) {
                Text(stringResource(R.string.acao_fechar))
            }
        }
    )
}

/**
 * Seletor visual de data em Material 3 (`DatePickerDialog`) com conversão em UTC para
 * evitar deslocamento de fuso horário (-03:00) ao escolher dias no calendário.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogoSeletorData(
    dataInicial: LocalDate?,
    aoSelecionarData: (LocalDate) -> Unit,
    aoDispensar: () -> Unit
) {
    val millisIniciais = dataInicial?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
    val estadoCalendario = rememberDatePickerState(initialSelectedDateMillis = millisIniciais)
    DatePickerDialog(
        onDismissRequest = aoDispensar,
        confirmButton = {
            TextButton(
                onClick = {
                    val selecionada = estadoCalendario.selectedDateMillis?.let { ms ->
                        Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    if (selecionada != null) {
                        aoSelecionarData(selecionada)
                    }
                    aoDispensar()
                },
                enabled = estadoCalendario.selectedDateMillis != null
            ) {
                Text(stringResource(R.string.acao_confirmar))
            }
        },
        dismissButton = {
            TextButton(onClick = aoDispensar) {
                Text(stringResource(R.string.acao_cancelar))
            }
        }
    ) {
        DatePicker(state = estadoCalendario)
    }
}

