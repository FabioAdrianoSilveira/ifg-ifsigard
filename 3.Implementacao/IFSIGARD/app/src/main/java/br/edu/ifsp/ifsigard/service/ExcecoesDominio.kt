package br.edu.ifsp.ifsigard.service

import java.io.IOException

/**
 * Campos de formulário que podem receber destaque de erro (isError + supportingText).
 * Aula A12: a exceção de domínio carrega o campo problemático.
 */
enum class CampoFormulario {
    IDENTIFICACAO_LOGIN,
    PRONTUARIO,
    NOME,
    EMAIL,
    TURMA,
    DISCIPLINA,
    DATA_AUSENCIA,
    MOTIVO,
    DATA_PREVISTA,
    SALA,
    OBSERVACOES
}

/**
 * Códigos de erro de domínio. O service NÃO conhece R.string (testável sem emulador);
 * a camada ui traduz cada código para um texto de strings.xml (traduzirErro()).
 */
enum class MotivoErro {
    IDENTIFICADOR_VAZIO,
    IDENTIFICADOR_INVALIDO,
    USUARIO_NAO_ENCONTRADO,
    USUARIO_INATIVO,
    PRONTUARIO_INVALIDO,
    PRONTUARIO_DUPLICADO,
    NOME_VAZIO,
    EMAIL_INVALIDO,
    EMAIL_DUPLICADO,
    TURMA_OBRIGATORIA_ALUNO,
    TURMA_INEXISTENTE,
    DISCIPLINA_OBRIGATORIA,
    DISCIPLINA_NAO_PERTENCE,
    DATA_VAZIA,
    DATA_INVALIDA,
    DATA_FORA_DO_PERIODO,
    DATA_AUSENCIA_APOS_REPOSICAO,
    MOTIVO_CURTO,
    MOTIVO_LONGO,
    DATA_PREVISTA_OBRIGATORIA,
    DATA_PREVISTA_ANTERIOR,
    SALA_OBRIGATORIA,
    OBSERVACOES_LONGAS,
    PLANO_CANCELADO,
    PLANO_JA_CONCLUIDO,
    PERMISSAO_DOCENTE,
    PERMISSAO_COORDENACAO,
    AUSENCIA_NAO_ENCONTRADA,
    NAO_E_AUTOR,
    RELATORIO_VAZIO,
    RELATORIO_NAO_ENCONTRADO,
    FALHA_ARQUIVO
}

/** Erro de validação de entrada do usuário — destaca o [campo] em vermelho. */
class ValidacaoDominioException(
    val campo: CampoFormulario,
    val motivo: MotivoErro
) : Exception("Validação falhou em $campo: $motivo")

/** Operação proibida para o perfil/usuário logado (matriz de permissões 7.2). */
class OperacaoNaoPermitidaException(
    val motivo: MotivoErro
) : Exception("Operação não permitida: $motivo")

/** Falha de E/S no armazenamento interno (filesDir) já capturada e convertida (Aula A11). */
class FalhaArquivoException(
    causa: IOException
) : Exception("Falha de arquivo: ${causa.message}", causa) {
    val motivo: MotivoErro = MotivoErro.FALHA_ARQUIVO
}

/** Lança [ValidacaoDominioException] quando a [condicao] for falsa (estilo require do Kotlin). */
internal fun validar(condicao: Boolean, campo: CampoFormulario, motivo: MotivoErro) {
    if (!condicao) throw ValidacaoDominioException(campo, motivo)
}

/** Lança [OperacaoNaoPermitidaException] quando a [condicao] for falsa. */
internal fun permitir(condicao: Boolean, motivo: MotivoErro) {
    if (!condicao) throw OperacaoNaoPermitidaException(motivo)
}
