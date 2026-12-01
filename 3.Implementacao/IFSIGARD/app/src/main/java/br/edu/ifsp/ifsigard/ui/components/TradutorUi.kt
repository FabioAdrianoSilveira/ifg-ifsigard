package br.edu.ifsp.ifsigard.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import br.edu.ifsp.ifsigard.R
import br.edu.ifsp.ifsigard.model.Perfil
import br.edu.ifsp.ifsigard.model.StatusReposicao
import br.edu.ifsp.ifsigard.model.Turno
import br.edu.ifsp.ifsigard.service.MotivoErro
import br.edu.ifsp.ifsigard.service.TextoUtils
import br.edu.ifsp.ifsigard.viewmodel.TipoFeedbackSucesso

/**
 * Traduz enumerações de domínio, códigos de erro ([MotivoErro]) e confirmações
 * ([TipoFeedbackSucesso]) para recursos de `strings.xml` (Aulas A10 e A12).
 */
@Composable
fun rotuloPerfil(perfil: Perfil): String = when (perfil) {
    Perfil.ALUNO -> stringResource(R.string.perfil_aluno)
    Perfil.DOCENTE -> stringResource(R.string.perfil_docente)
    Perfil.CAE -> stringResource(R.string.perfil_cae)
    Perfil.COORDENACAO -> stringResource(R.string.perfil_coordenacao)
}

@Composable
fun rotuloTurno(turno: Turno): String = when (turno) {
    Turno.MATUTINO -> stringResource(R.string.turno_matutino)
    Turno.VESPERTINO -> stringResource(R.string.turno_vespertino)
    Turno.NOTURNO -> stringResource(R.string.turno_noturno)
    Turno.INTEGRAL -> stringResource(R.string.turno_integral)
    Turno.ONLINE -> stringResource(R.string.turno_online)
}

@Composable
fun horarioPadraoTurno(turno: Turno): String = when (turno) {
    Turno.MATUTINO -> stringResource(R.string.horario_padrao_matutino)
    Turno.VESPERTINO -> stringResource(R.string.horario_padrao_vespertino)
    Turno.NOTURNO -> stringResource(R.string.horario_padrao_noturno)
    Turno.INTEGRAL -> stringResource(R.string.horario_padrao_integral)
    Turno.ONLINE -> stringResource(R.string.horario_padrao_online)
}

@Composable
fun rotuloStatusReposicao(status: StatusReposicao): String = when (status) {
    StatusReposicao.PENDENTE -> stringResource(R.string.status_pendente)
    StatusReposicao.AGENDADA -> stringResource(R.string.status_agendada)
    StatusReposicao.CONCLUIDA -> stringResource(R.string.status_concluida)
    StatusReposicao.CANCELADA -> stringResource(R.string.status_cancelada)
}

@Composable
fun traduzirErro(motivo: MotivoErro?): String = when (motivo) {
    MotivoErro.IDENTIFICADOR_VAZIO -> stringResource(R.string.erro_identificador_vazio)
    MotivoErro.IDENTIFICADOR_INVALIDO -> stringResource(R.string.erro_identificador_invalido)
    MotivoErro.USUARIO_NAO_ENCONTRADO -> stringResource(R.string.erro_usuario_nao_encontrado)
    MotivoErro.USUARIO_INATIVO -> stringResource(R.string.erro_usuario_inativo)
    MotivoErro.PRONTUARIO_INVALIDO -> stringResource(R.string.erro_prontuario_invalido)
    MotivoErro.PRONTUARIO_DUPLICADO -> stringResource(R.string.erro_prontuario_duplicado)
    MotivoErro.NOME_VAZIO -> stringResource(R.string.erro_nome_vazio)
    MotivoErro.EMAIL_INVALIDO -> stringResource(R.string.erro_email_invalido)
    MotivoErro.EMAIL_DUPLICADO -> stringResource(R.string.erro_email_duplicado)
    MotivoErro.TURMA_OBRIGATORIA_ALUNO -> stringResource(R.string.erro_turma_obrigatoria_aluno)
    MotivoErro.TURMA_INEXISTENTE -> stringResource(R.string.erro_turma_inexistente)
    MotivoErro.DISCIPLINA_OBRIGATORIA -> stringResource(R.string.erro_disciplina_obrigatoria)
    MotivoErro.DISCIPLINA_NAO_PERTENCE -> stringResource(R.string.erro_disciplina_nao_pertence)
    MotivoErro.DATA_VAZIA -> stringResource(R.string.erro_data_vazia)
    MotivoErro.DATA_INVALIDA -> stringResource(R.string.erro_data_invalida)
    MotivoErro.DATA_FORA_DO_PERIODO -> stringResource(R.string.erro_data_fora_do_periodo)
    MotivoErro.DATA_AUSENCIA_APOS_REPOSICAO -> stringResource(R.string.erro_data_ausencia_apos_reposicao)
    MotivoErro.MOTIVO_CURTO -> stringResource(R.string.erro_motivo_curto)
    MotivoErro.MOTIVO_LONGO -> stringResource(R.string.erro_motivo_longo)
    MotivoErro.DATA_PREVISTA_OBRIGATORIA -> stringResource(R.string.erro_data_prevista_obrigatoria)
    MotivoErro.DATA_PREVISTA_ANTERIOR -> stringResource(R.string.erro_data_prevista_anterior)
    MotivoErro.SALA_OBRIGATORIA -> stringResource(R.string.erro_sala_obrigatoria)
    MotivoErro.OBSERVACOES_LONGAS -> stringResource(R.string.erro_observacoes_longas)
    MotivoErro.PLANO_CANCELADO -> stringResource(R.string.erro_plano_cancelado)
    MotivoErro.PLANO_JA_CONCLUIDO -> stringResource(R.string.erro_plano_ja_concluido)
    MotivoErro.PERMISSAO_DOCENTE -> stringResource(R.string.erro_permissao_docente)
    MotivoErro.PERMISSAO_COORDENACAO -> stringResource(R.string.erro_permissao_coordenacao)
    MotivoErro.AUSENCIA_NAO_ENCONTRADA -> stringResource(R.string.erro_ausencia_nao_encontrada)
    MotivoErro.NAO_E_AUTOR -> stringResource(R.string.erro_nao_e_autor)
    MotivoErro.RELATORIO_VAZIO -> stringResource(R.string.erro_relatorio_vazio)
    MotivoErro.RELATORIO_NAO_ENCONTRADO -> stringResource(R.string.erro_relatorio_nao_encontrado)
    MotivoErro.FALHA_ARQUIVO -> stringResource(R.string.erro_falha_arquivo)
    null -> stringResource(R.string.erro_inesperado_generico)
}

@Composable
fun traduzirSucesso(tipo: TipoFeedbackSucesso, detalhe: String): String {
    val codigoFormatado = detalhe.toLongOrNull()?.let { TextoUtils.formatarCodigo(it) } ?: detalhe
    return when (tipo) {
        TipoFeedbackSucesso.USUARIO_CADASTRADO ->
            stringResource(R.string.sucesso_usuario_cadastrado, detalhe)
        TipoFeedbackSucesso.AUSENCIA_REGISTRADA ->
            stringResource(R.string.sucesso_ausencia_registrada, codigoFormatado)
        TipoFeedbackSucesso.AUSENCIA_ATUALIZADA ->
            stringResource(R.string.sucesso_ausencia_atualizada, codigoFormatado)
        TipoFeedbackSucesso.AUSENCIA_CANCELADA ->
            stringResource(R.string.sucesso_ausencia_cancelada, codigoFormatado)
        TipoFeedbackSucesso.AUSENCIA_EXCLUIDA ->
            stringResource(R.string.sucesso_ausencia_excluida, codigoFormatado)
        TipoFeedbackSucesso.PLANO_SALVO ->
            stringResource(R.string.sucesso_plano_salvo, codigoFormatado)
        TipoFeedbackSucesso.PLANO_CONCLUIDO ->
            stringResource(R.string.sucesso_plano_concluido, codigoFormatado)
        TipoFeedbackSucesso.PLANO_VALIDADO ->
            stringResource(R.string.sucesso_plano_validado, codigoFormatado)
        TipoFeedbackSucesso.PARECER_SALVO ->
            stringResource(R.string.sucesso_parecer_salvo, codigoFormatado)
        TipoFeedbackSucesso.RELATORIO_EXPORTADO ->
            stringResource(R.string.sucesso_relatorio_exportado, detalhe)
        TipoFeedbackSucesso.RELATORIO_EXCLUIDO ->
            stringResource(R.string.sucesso_relatorio_excluido, detalhe)
    }
}

