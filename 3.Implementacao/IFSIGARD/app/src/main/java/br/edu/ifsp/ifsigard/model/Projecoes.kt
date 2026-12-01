package br.edu.ifsp.ifsigard.model

import java.time.LocalDate

/**
 * Filtros combináveis do quadro de ausências (UC02).
 * Todos os campos nulos/vazios significam "sem filtro".
 */
data class FiltroAusencia(
    val termoBusca: String = "",
    val turmaCodigo: Long? = null,
    val disciplinaCodigo: Long? = null,
    val data: LocalDate? = null,
    val status: StatusReposicao? = null,
    val somenteDoDocente: Long? = null
) {
    val ativo: Boolean
        get() = termoBusca.isNotBlank() || turmaCodigo != null || disciplinaCodigo != null ||
            data != null || status != null || somenteDoDocente != null
}

/** Escopo do painel/relatório da Coordenação: todas as turmas ou uma turma específica. */
data class FiltroPainel(val turmaCodigo: Long? = null)

/** Indicadores do painel semestral da Coordenação (UC05). */
data class PainelCoordenacao(
    val totalAusencias: Int = 0,
    val pendentes: Int = 0,
    val agendadasAguardandoValidacao: Int = 0,
    val agendadasValidadas: Int = 0,
    val concluidas: Int = 0,
    val canceladas: Int = 0,
    val disciplinasCriticas: List<IndicadorDisciplina> = emptyList()
) {
    val emAberto: Int get() = pendentes + agendadasAguardandoValidacao + agendadasValidadas
}

/** Disciplina com reposições em aberto frente à carga horária. */
data class IndicadorDisciplina(
    val sigla: String,
    val nome: String,
    val turmaSigla: String,
    val cargaHoraria: Int,
    val reposicoesEmAberto: Int,
    val totalAusencias: Int
)

/** Metadados de um relatório salvo em filesDir/relatorios. */
data class RelatorioInfo(
    val nome: String,
    val tamanhoBytes: Long,
    val modificadoEm: Long
)

/** Conteúdo de um relatório lido do armazenamento interno (linhas já separadas por ";"). */
data class RelatorioConteudo(
    val nome: String,
    val cabecalho: List<String>,
    val linhas: List<List<String>>
)
