package br.edu.ifsp.ifsigard.viewmodel

import br.edu.ifsp.ifsigard.model.AusenciaCompleta
import br.edu.ifsp.ifsigard.model.Usuario
import br.edu.ifsp.ifsigard.service.CampoFormulario
import br.edu.ifsp.ifsigard.service.FalhaArquivoException
import br.edu.ifsp.ifsigard.service.MotivoErro
import br.edu.ifsp.ifsigard.service.OperacaoNaoPermitidaException
import br.edu.ifsp.ifsigard.service.ValidacaoDominioException

/**
 * Estado da listagem reativa de ausências (Aula A13, Slides 13 e 14).
 * O estado inicial [Carregando] evita o bug de UX "Piscar de Lista Vazia"
 * antes da primeira emissão do Room.
 */
sealed interface EstadoListaAusencias {
    data object Carregando : EstadoListaAusencias
    data class Pronta(val ausencias: List<AusenciaCompleta>) : EstadoListaAusencias
}

/** Estado da sessão de autenticação do usuário (UC01). */
sealed interface EstadoSessao {
    data object Deslogado : EstadoSessao
    data object Autenticando : EstadoSessao
    data class Logado(val usuario: Usuario) : EstadoSessao
    data class ErroLogin(
        val campo: CampoFormulario?,
        val motivo: MotivoErro?
    ) : EstadoSessao
}

/** Tipos de confirmação de operação bem-sucedida traduzidos na camada UI via strings.xml. */
enum class TipoFeedbackSucesso {
    USUARIO_CADASTRADO,
    AUSENCIA_REGISTRADA,
    AUSENCIA_ATUALIZADA,
    AUSENCIA_CANCELADA,
    AUSENCIA_EXCLUIDA,
    PLANO_SALVO,
    PLANO_CONCLUIDO,
    PLANO_VALIDADO,
    PARECER_SALVO,
    RELATORIO_EXPORTADO,
    RELATORIO_EXCLUIDO
}

/**
 * Estado fechado de formulários e ações de domínio (Aula A12).
 * Carrega o [CampoFormulario] opcional para destacar apenas o campo com erro em vermelho.
 */
sealed interface EstadoFormulario {
    data object Inicial : EstadoFormulario
    data object Salvando : EstadoFormulario
    data class Sucesso(
        val tipo: TipoFeedbackSucesso,
        val detalhe: String = ""
    ) : EstadoFormulario
    data class Erro(
        val campo: CampoFormulario?,
        val motivo: MotivoErro?
    ) : EstadoFormulario
}

/** Converte qualquer Throwable capturado em runCatching para (CampoFormulario?, MotivoErro?). */
internal fun Throwable.extrairCampoEMotivo(): Pair<CampoFormulario?, MotivoErro?> = when (this) {
    is ValidacaoDominioException -> campo to motivo
    is OperacaoNaoPermitidaException -> null to motivo
    is FalhaArquivoException -> null to motivo
    else -> null to null
}

/** Verifica se a exceção é um erro inesperado que deve ser registrado no Logcat com Log.e (Aula A12). */
internal fun Throwable.ehErroInesperado(): Boolean =
    this !is ValidacaoDominioException &&
        this !is OperacaoNaoPermitidaException &&
        this !is FalhaArquivoException

