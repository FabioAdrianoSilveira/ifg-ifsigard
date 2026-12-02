package br.edu.ifsp.ifsigard.service

import br.edu.ifsp.ifsigard.dao.AusenciaDAO
import br.edu.ifsp.ifsigard.dao.DisciplinaDAO
import br.edu.ifsp.ifsigard.dao.PlanoReposicaoDAO
import br.edu.ifsp.ifsigard.dao.TurmaDAO
import br.edu.ifsp.ifsigard.model.Ausencia
import br.edu.ifsp.ifsigard.model.AusenciaCompleta
import br.edu.ifsp.ifsigard.model.Disciplina
import br.edu.ifsp.ifsigard.model.FiltroAusencia
import br.edu.ifsp.ifsigard.model.IndicadorDisciplina
import br.edu.ifsp.ifsigard.model.PainelCoordenacao
import br.edu.ifsp.ifsigard.model.Perfil
import br.edu.ifsp.ifsigard.model.PlanoReposicao
import br.edu.ifsp.ifsigard.model.RelatorioConteudo
import br.edu.ifsp.ifsigard.model.RelatorioInfo
import br.edu.ifsp.ifsigard.model.StatusReposicao
import br.edu.ifsp.ifsigard.model.Turma
import br.edu.ifsp.ifsigard.model.Usuario
import br.edu.ifsp.ifsigard.model.disciplina
import br.edu.ifsp.ifsigard.model.planejada
import br.edu.ifsp.ifsigard.model.status
import br.edu.ifsp.ifsigard.model.turma
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalDateTime

/** Dados brutos do formulário de ausência (UC03 + seção <<include>> do plano UC04). */
data class DadosAusencia(
    val disciplinaCodigo: Long?,
    val dataTexto: String,
    val horario: String,
    val motivo: String,
    val dataPrevistaTexto: String = "",
    val sala: String = "",
    val observacoes: String = ""
)

/** Dados brutos do formulário de plano de reposição (UC04 / UC05). */
data class DadosPlano(
    val dataPrevistaTexto: String,
    val sala: String,
    val observacoes: String
)

/**
 * Componente central do Modelo de Arquitetura: regras de negócio de UC02, UC03, UC04 e UC05.
 * Não conhece Compose nem R.string — erros são expostos como [MotivoErro] (Aula A12).
 */
class AusenciaService(
    private val ausenciaDao: AusenciaDAO,
    private val planoDao: PlanoReposicaoDAO,
    private val disciplinaDao: DisciplinaDAO,
    private val turmaDao: TurmaDAO,
    private val arquivoService: ArquivoService?,
    private val hoje: () -> LocalDate = { LocalDate.now() }
) {

    // ============================================================ UC02 — Consultar ausências
    fun observarAusenciasCompletas(): Flow<List<AusenciaCompleta>> = ausenciaDao.listarAusenciasCompletas()

    fun observarTurmas(): Flow<List<Turma>> = turmaDao.listarTurmas()

    fun observarDisciplinas(): Flow<List<Disciplina>> = disciplinaDao.listarDisciplinas()

    fun observarDisciplinasDoDocente(prontuario: Long): Flow<List<Disciplina>> =
        disciplinaDao.listarPorDocente(prontuario)

    /** ALUNO com turma vinculada começa com o filtro da sua turma (pode limpar depois). */
    fun filtroInicialPara(usuario: Usuario?): FiltroAusencia =
        if (usuario?.perfil == Perfil.ALUNO && usuario.turmaCodigo != null) {
            FiltroAusencia(turmaCodigo = usuario.turmaCodigo)
        } else {
            FiltroAusencia()
        }

    /** Função pura de filtragem combinável (coleções Kotlin + funções de String). */
    fun aplicarFiltros(lista: List<AusenciaCompleta>, filtro: FiltroAusencia): List<AusenciaCompleta> {
        val termo = filtro.termoBusca.trim()
        return lista.filter { item ->
            (filtro.turmaCodigo == null || item.turma?.codigo == filtro.turmaCodigo) &&
                (filtro.disciplinaCodigo == null || item.ausencia.disciplinaCodigo == filtro.disciplinaCodigo) &&
                (filtro.data == null || item.ausencia.dataAusencia == filtro.data) &&
                (filtro.status == null || item.status == filtro.status) &&
                (filtro.somenteDoDocente == null || item.ausencia.docenteProntuario == filtro.somenteDoDocente) &&
                (termo.isEmpty() || correspondeAoTermo(item, termo))
        }
    }

    private fun correspondeAoTermo(item: AusenciaCompleta, termo: String): Boolean =
        listOf(
            item.docente?.nome,
            item.disciplina?.sigla,
            item.disciplina?.nome,
            item.turma?.sigla,
            item.plano?.sala,
            item.plano?.observacoes,
            item.ausencia.motivo
        ).any { TextoUtils.contemTermo(it, termo) }

    // ============================================================ UC03 — Manter registros de ausência
    /** Cadastra a ausência e, na mesma transação, o plano de reposição vinculado (<<include>>). */
    suspend fun registrarAusencia(usuario: Usuario, dados: DadosAusencia): Long {
        exigirDocente(usuario)
        val disciplina = validarDisciplina(usuario, dados.disciplinaCodigo)
        val dataAusencia = validarData(dados.dataTexto, CampoFormulario.DATA_AUSENCIA)
        val motivo = validarMotivo(dados.horario, dados.motivo)
        val plano = montarPlanoInicial(dados, dataAusencia)

        val ausencia = Ausencia(
            dataAusencia = dataAusencia,
            motivo = motivo,
            dataRegistro = hoje(),
            disciplinaCodigo = disciplina.codigo,
            docenteProntuario = usuario.prontuario
        )
        return ausenciaDao.inserirComPlano(ausencia, plano)
    }

    suspend fun editarAusencia(usuario: Usuario, codigo: Long, dados: DadosAusencia) {
        val existente = buscarAusenciaDoAutor(usuario, codigo)
        val plano = planoDao.buscarPorAusencia(codigo)
        permitir(plano?.status != StatusReposicao.CONCLUIDA, MotivoErro.PLANO_JA_CONCLUIDO)
        val disciplina = validarDisciplina(usuario, dados.disciplinaCodigo)
        val dataAusencia = validarData(dados.dataTexto, CampoFormulario.DATA_AUSENCIA)
        val motivo = validarMotivo(dados.horario, dados.motivo)

        val dataPrevista = plano?.dataPrevista
        validar(dataPrevista == null || !dataPrevista.isBefore(dataAusencia),
            CampoFormulario.DATA_AUSENCIA, MotivoErro.DATA_AUSENCIA_APOS_REPOSICAO)

        ausenciaDao.atualizar(
            existente.copy(dataAusencia = dataAusencia, motivo = motivo, disciplinaCodigo = disciplina.codigo)
        )
        if (plano == null) {
            planoDao.inserir(PlanoReposicao(ausenciaCodigo = codigo)) // garante rastreabilidade
        }
    }

    /** [PREMISSA P06]: cancelamento rastreável — o plano passa a CANCELADA e o histórico é mantido. */
    suspend fun cancelarAusencia(usuario: Usuario, codigo: Long) {
        buscarAusenciaDoAutor(usuario, codigo)
        val plano = planoDao.buscarPorAusencia(codigo)
        if (plano == null) {
            planoDao.inserir(PlanoReposicao(status = StatusReposicao.CANCELADA, ausenciaCodigo = codigo))
            return
        }
        permitir(plano.status != StatusReposicao.CONCLUIDA, MotivoErro.PLANO_JA_CONCLUIDO)
        planoDao.atualizar(plano.copy(status = StatusReposicao.CANCELADA, validadoCoordenacao = false))
    }

    /** Exclusão definitiva (@Delete); o plano é removido em CASCADE. */
    suspend fun excluirAusencia(usuario: Usuario, codigo: Long) {
        val ausencia = buscarAusenciaDoAutor(usuario, codigo)
        ausenciaDao.excluir(ausencia)
    }

    // ============================================================ UC04 — Manter plano de reposição
    /**
     * Salva/agenda o plano: sem data e sala -> PENDENTE; com ambos -> AGENDADA.
     * Também reativa um plano CANCELADA. Revalidação: alterar data/sala zera validadoCoordenacao.
     */
    suspend fun salvarPlano(usuario: Usuario, ausenciaCodigo: Long, dados: DadosPlano) {
        val ausencia = buscarAusenciaDoAutor(usuario, ausenciaCodigo)
        val plano = planoDao.buscarPorAusencia(ausenciaCodigo) ?: PlanoReposicao(ausenciaCodigo = ausenciaCodigo)
        permitir(plano.status != StatusReposicao.CONCLUIDA, MotivoErro.PLANO_JA_CONCLUIDO)

        val observacoes = validarObservacoes(dados.observacoes)
        val semAgendamento = dados.dataPrevistaTexto.isBlank() && dados.sala.isBlank()
        val atualizado = if (semAgendamento) {
            plano.copy(
                dataPrevista = null,
                sala = "",
                observacoes = observacoes,
                status = StatusReposicao.PENDENTE,
                validadoCoordenacao = false
            )
        } else {
            val (dataPrevista, sala) = validarAgendamento(dados, ausencia.dataAusencia)
            val mudouProposta = dataPrevista != plano.dataPrevista || sala != plano.sala
            plano.copy(
                dataPrevista = dataPrevista,
                sala = sala,
                observacoes = observacoes,
                status = StatusReposicao.AGENDADA,
                validadoCoordenacao = plano.validadoCoordenacao && !mudouProposta &&
                    plano.status != StatusReposicao.CANCELADA
            )
        }
        persistirPlano(atualizado)
    }

    /** Registra a conclusão da aula reposta (AGENDADA/PENDENTE -> CONCLUIDA). */
    suspend fun concluirPlano(usuario: Usuario, ausenciaCodigo: Long, dados: DadosPlano) {
        val ausencia = buscarAusenciaDoAutor(usuario, ausenciaCodigo)
        val plano = planoDao.buscarPorAusencia(ausenciaCodigo) ?: PlanoReposicao(ausenciaCodigo = ausenciaCodigo)
        permitir(plano.status != StatusReposicao.CANCELADA, MotivoErro.PLANO_CANCELADO)
        permitir(plano.status != StatusReposicao.CONCLUIDA, MotivoErro.PLANO_JA_CONCLUIDO)

        val (dataPrevista, sala) = validarAgendamento(dados, ausencia.dataAusencia)
        val observacoes = validarObservacoes(dados.observacoes)
        val mudouProposta = dataPrevista != plano.dataPrevista || sala != plano.sala
        persistirPlano(
            plano.copy(
                dataPrevista = dataPrevista,
                sala = sala,
                observacoes = observacoes,
                status = StatusReposicao.CONCLUIDA,
                validadoCoordenacao = plano.validadoCoordenacao && !mudouProposta
            )
        )
    }

    // ============================================================ UC05 — Validar plano de reposição
    /** Coordenação aprova a proposta (validadoCoordenacao = true), podendo ajustá-la antes. */
    suspend fun validarPlano(usuario: Usuario, ausenciaCodigo: Long, dados: DadosPlano) {
        exigirCoordenacao(usuario)
        val ausencia = ausenciaDao.buscarPorCodigo(ausenciaCodigo)
            ?: throw OperacaoNaoPermitidaException(MotivoErro.AUSENCIA_NAO_ENCONTRADA)
        val plano = planoDao.buscarPorAusencia(ausenciaCodigo) ?: PlanoReposicao(ausenciaCodigo = ausenciaCodigo)
        permitir(plano.status != StatusReposicao.CANCELADA, MotivoErro.PLANO_CANCELADO)

        val (dataPrevista, sala) = validarAgendamento(dados, ausencia.dataAusencia)
        val observacoes = validarObservacoes(dados.observacoes)
        val novoStatus = if (plano.status == StatusReposicao.PENDENTE) StatusReposicao.AGENDADA else plano.status
        persistirPlano(
            plano.copy(
                dataPrevista = dataPrevista,
                sala = sala,
                observacoes = observacoes,
                status = novoStatus,
                validadoCoordenacao = true
            )
        )
        registrarLogSeguro(usuario, "VALIDACAO_PLANO #${TextoUtils.formatarCodigo(ausenciaCodigo)}")
    }

    /** Coordenação registra parecer/ajustes sem aprovar (mantém pendente de validação). */
    suspend fun salvarParecer(usuario: Usuario, ausenciaCodigo: Long, dados: DadosPlano) {
        exigirCoordenacao(usuario)
        val ausencia = ausenciaDao.buscarPorCodigo(ausenciaCodigo)
            ?: throw OperacaoNaoPermitidaException(MotivoErro.AUSENCIA_NAO_ENCONTRADA)
        val plano = planoDao.buscarPorAusencia(ausenciaCodigo) ?: PlanoReposicao(ausenciaCodigo = ausenciaCodigo)
        permitir(plano.status != StatusReposicao.CANCELADA, MotivoErro.PLANO_CANCELADO)
        permitir(plano.status != StatusReposicao.CONCLUIDA, MotivoErro.PLANO_JA_CONCLUIDO)
        val observacoes = validarObservacoes(dados.observacoes)

        val dataPrevista = if (dados.dataPrevistaTexto.isBlank()) {
            null
        } else {
            validarData(dados.dataPrevistaTexto, CampoFormulario.DATA_PREVISTA).also {
                validar(!it.isBefore(ausencia.dataAusencia), CampoFormulario.DATA_PREVISTA,
                    MotivoErro.DATA_PREVISTA_ANTERIOR)
            }
        }
        val sala = TextoUtils.normalizarSala(dados.sala)
        val mudouProposta = dataPrevista != plano.dataPrevista || sala != plano.sala
        val novoStatus = when {
            plano.status == StatusReposicao.PENDENTE && dataPrevista != null && sala.isNotBlank() ->
                StatusReposicao.AGENDADA
            plano.status == StatusReposicao.AGENDADA && (dataPrevista == null || sala.isBlank()) ->
                StatusReposicao.PENDENTE
            else -> plano.status
        }
        persistirPlano(
            plano.copy(
                dataPrevista = dataPrevista,
                sala = sala,
                observacoes = observacoes,
                status = novoStatus,
                validadoCoordenacao = plano.validadoCoordenacao && !mudouProposta
            )
        )
        registrarLogSeguro(usuario, "PARECER_PLANO #${TextoUtils.formatarCodigo(ausenciaCodigo)}")
    }

    /** Indicadores do painel semestral (groupBy / count / sumOf). */
    fun calcularPainel(lista: List<AusenciaCompleta>): PainelCoordenacao {
        val porStatus = lista.groupBy { it.status }
        val agendadas = porStatus[StatusReposicao.AGENDADA].orEmpty()
        val criticas = lista
            .filter { it.disciplina != null }
            .groupBy { it.ausencia.disciplinaCodigo }
            .map { (_, itens) ->
                val primeira = itens.first()
                IndicadorDisciplina(
                    sigla = primeira.disciplina?.sigla.orEmpty(),
                    nome = primeira.disciplina?.nome.orEmpty(),
                    turmaSigla = primeira.turma?.sigla.orEmpty(),
                    cargaHoraria = primeira.disciplina?.cargaHoraria ?: 0,
                    reposicoesEmAberto = itens.count {
                        it.status == StatusReposicao.PENDENTE || it.status == StatusReposicao.AGENDADA
                    },
                    totalAusencias = itens.size
                )
            }
            .filter { it.reposicoesEmAberto > 0 }
            .sortedWith(compareByDescending<IndicadorDisciplina> { it.reposicoesEmAberto }.thenBy { it.sigla })
            .take(5)

        return PainelCoordenacao(
            totalAusencias = lista.size,
            pendentes = porStatus[StatusReposicao.PENDENTE].orEmpty().size,
            agendadasAguardandoValidacao = agendadas.count { it.plano?.validadoCoordenacao != true },
            agendadasValidadas = agendadas.count { it.plano?.validadoCoordenacao == true },
            concluidas = porStatus[StatusReposicao.CONCLUIDA].orEmpty().size,
            canceladas = porStatus[StatusReposicao.CANCELADA].orEmpty().size,
            disciplinasCriticas = criticas
        )
    }

    /** Planos que exigem ação da Coordenação: não cancelados e ainda não validados. */
    fun planosAguardandoValidacao(lista: List<AusenciaCompleta>): List<AusenciaCompleta> =
        lista.filter { it.status != StatusReposicao.CANCELADA && it.plano?.validadoCoordenacao != true }

    // ------------------------------------------------------------ Relatórios (Aula A11)
    suspend fun exportarRelatorio(usuario: Usuario, lista: List<AusenciaCompleta>, escopo: String?): String {
        exigirCoordenacao(usuario)
        permitir(lista.isNotEmpty(), MotivoErro.RELATORIO_VAZIO)
        val arquivos = arquivoService ?: throw OperacaoNaoPermitidaException(MotivoErro.FALHA_ARQUIVO)

        val agora = LocalDateTime.now()
        val semestre = if (agora.monthValue <= 6) 1 else 2
        val carimbo = "${agora.year}${agora.monthValue.toString().padStart(2, '0')}" +
            "${agora.dayOfMonth.toString().padStart(2, '0')} " +
            "${agora.hour.toString().padStart(2, '0')}${agora.minute.toString().padStart(2, '0')}" +
            agora.second.toString().padStart(2, '0')
        val titulo = "Relatório Semestre ${agora.year}-$semestre ${escopo ?: "Geral"} $carimbo"

        val cabecalho = listOf(
            "codigo", "data_ausencia", "tipo", "disciplina", "turma", "docente",
            "status", "validado", "data_prevista", "sala", "motivo"
        )
        val linhas = lista.map { item ->
            listOf(
                TextoUtils.formatarCodigo(item.ausencia.codigo),
                TextoUtils.formatarData(item.ausencia.dataAusencia),
                if (item.ausencia.planejada) "PLANEJADA" else "EMERGENCIAL",
                item.disciplina?.sigla.orEmpty(),
                item.turma?.sigla.orEmpty(),
                item.docente?.nome.orEmpty(),
                item.status.name,
                if (item.plano?.validadoCoordenacao == true) "SIM" else "NAO",
                TextoUtils.formatarData(item.plano?.dataPrevista),
                item.plano?.sala.orEmpty(),
                item.ausencia.motivo
            )
        }
        val nome = arquivos.salvarRelatorio(titulo, cabecalho, linhas)
        registrarLogSeguro(usuario, "EXPORTACAO_RELATORIO $nome")
        return nome
    }

    suspend fun listarRelatorios(usuario: Usuario): List<RelatorioInfo> {
        exigirCoordenacao(usuario)
        return arquivoService?.listarRelatorios().orEmpty()
    }

    suspend fun lerRelatorio(usuario: Usuario, nome: String): RelatorioConteudo {
        exigirCoordenacao(usuario)
        val arquivos = arquivoService ?: throw OperacaoNaoPermitidaException(MotivoErro.FALHA_ARQUIVO)
        return arquivos.lerRelatorio(nome)
    }

    suspend fun apagarRelatorio(usuario: Usuario, nome: String) {
        exigirCoordenacao(usuario)
        val apagou = arquivoService?.apagarRelatorio(nome) ?: false
        permitir(apagou, MotivoErro.RELATORIO_NAO_ENCONTRADO)
    }

    suspend fun ultimosAcessos(usuario: Usuario): List<String> {
        exigirCoordenacao(usuario)
        return arquivoService?.ultimosLogs(5).orEmpty()
    }

    // ============================================================ Regras auxiliares
    private fun exigirDocente(usuario: Usuario) =
        permitir(usuario.perfil == Perfil.DOCENTE && usuario.ativo, MotivoErro.PERMISSAO_DOCENTE)

    private fun exigirCoordenacao(usuario: Usuario) =
        permitir(usuario.perfil == Perfil.COORDENACAO && usuario.ativo, MotivoErro.PERMISSAO_COORDENACAO)

    /** Titularidade: somente o docente autor pode editar/cancelar/excluir e manter o plano. */
    private suspend fun buscarAusenciaDoAutor(usuario: Usuario, codigo: Long): Ausencia {
        exigirDocente(usuario)
        val ausencia = ausenciaDao.buscarPorCodigo(codigo)
            ?: throw OperacaoNaoPermitidaException(MotivoErro.AUSENCIA_NAO_ENCONTRADA)
        permitir(ausencia.docenteProntuario == usuario.prontuario, MotivoErro.NAO_E_AUTOR)
        return ausencia
    }

    private suspend fun validarDisciplina(usuario: Usuario, disciplinaCodigo: Long?): Disciplina {
        validar(disciplinaCodigo != null, CampoFormulario.DISCIPLINA, MotivoErro.DISCIPLINA_OBRIGATORIA)
        val disciplina = disciplinaDao.buscarPorCodigo(disciplinaCodigo!!)
        validar(disciplina != null, CampoFormulario.DISCIPLINA, MotivoErro.DISCIPLINA_OBRIGATORIA)
        validar(disciplina!!.docenteProntuario == usuario.prontuario, CampoFormulario.DISCIPLINA,
            MotivoErro.DISCIPLINA_NAO_PERTENCE)
        return disciplina
    }

    /** Converte dd/MM/yyyy com segurança e limita a uma janela de ±1 ano a partir de hoje. */
    private fun validarData(texto: String, campo: CampoFormulario): LocalDate {
        validar(texto.isNotBlank(), campo, MotivoErro.DATA_VAZIA)
        val data = TextoUtils.parseData(texto)
        validar(data != null, campo, MotivoErro.DATA_INVALIDA)
        val referencia = hoje()
        validar(!data!!.isBefore(referencia.minusYears(1)) && !data.isAfter(referencia.plusYears(1)),
            campo, MotivoErro.DATA_FORA_DO_PERIODO)
        return data
    }

    private fun validarMotivo(horario: String, motivo: String): String {
        val limpo = motivo.trim()
        validar(limpo.isNotBlank() && limpo.length >= TAMANHO_MINIMO_MOTIVO, CampoFormulario.MOTIVO,
            MotivoErro.MOTIVO_CURTO)
        validar(limpo.length <= TAMANHO_MAXIMO_MOTIVO, CampoFormulario.MOTIVO, MotivoErro.MOTIVO_LONGO)
        return TextoUtils.comporMotivo(horario, limpo)
    }

    private fun validarObservacoes(observacoes: String): String {
        val limpo = observacoes.trim()
        validar(limpo.length <= TAMANHO_MAXIMO_OBSERVACOES, CampoFormulario.OBSERVACOES,
            MotivoErro.OBSERVACOES_LONGAS)
        return limpo
    }

    /** TAP item 6: data prevista obrigatória e não anterior à ausência; sala/modalidade obrigatória. */
    private fun validarAgendamento(dados: DadosPlano, dataAusencia: LocalDate): Pair<LocalDate, String> {
        validar(dados.dataPrevistaTexto.isNotBlank(), CampoFormulario.DATA_PREVISTA,
            MotivoErro.DATA_PREVISTA_OBRIGATORIA)
        val dataPrevista = validarData(dados.dataPrevistaTexto, CampoFormulario.DATA_PREVISTA)
        validar(!dataPrevista.isBefore(dataAusencia), CampoFormulario.DATA_PREVISTA,
            MotivoErro.DATA_PREVISTA_ANTERIOR)
        val sala = TextoUtils.normalizarSala(dados.sala)
        validar(sala.isNotBlank(), CampoFormulario.SALA, MotivoErro.SALA_OBRIGATORIA)
        return dataPrevista to sala
    }

    /** [PREMISSA P04]: sem data/sala -> plano PENDENTE automático; com ambos -> AGENDADA. */
    private fun montarPlanoInicial(dados: DadosAusencia, dataAusencia: LocalDate): PlanoReposicao {
        val observacoes = validarObservacoes(dados.observacoes)
        if (dados.dataPrevistaTexto.isBlank() && dados.sala.isBlank()) {
            return PlanoReposicao(observacoes = observacoes, status = StatusReposicao.PENDENTE, ausenciaCodigo = 0)
        }
        val (dataPrevista, sala) = validarAgendamento(
            DadosPlano(dados.dataPrevistaTexto, dados.sala, dados.observacoes), dataAusencia
        )
        return PlanoReposicao(
            dataPrevista = dataPrevista,
            sala = sala,
            observacoes = observacoes,
            status = StatusReposicao.AGENDADA,
            ausenciaCodigo = 0
        )
    }

    private suspend fun persistirPlano(plano: PlanoReposicao) {
        if (plano.codigo == 0L) planoDao.inserir(plano) else planoDao.atualizar(plano)
    }

    private suspend fun registrarLogSeguro(usuario: Usuario, acao: String) {
        runCatching { arquivoService?.registrarLog(usuario.prontuario, usuario.perfil.name, acao) }
    }

    companion object {
        const val TAMANHO_MINIMO_MOTIVO = 5
        const val TAMANHO_MAXIMO_MOTIVO = 300
        const val TAMANHO_MAXIMO_OBSERVACOES = 500
    }
}
