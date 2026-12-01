package br.edu.ifsp.ifsigard.service

import br.edu.ifsp.ifsigard.dao.AusenciaDAO
import br.edu.ifsp.ifsigard.dao.DisciplinaDAO
import br.edu.ifsp.ifsigard.dao.PlanoReposicaoDAO
import br.edu.ifsp.ifsigard.dao.TurmaDAO
import br.edu.ifsp.ifsigard.dao.UsuarioDAO
import br.edu.ifsp.ifsigard.model.Ausencia
import br.edu.ifsp.ifsigard.model.AusenciaCompleta
import br.edu.ifsp.ifsigard.model.Converters
import br.edu.ifsp.ifsigard.model.Disciplina
import br.edu.ifsp.ifsigard.model.DisciplinaComTurma
import br.edu.ifsp.ifsigard.model.FiltroAusencia
import br.edu.ifsp.ifsigard.model.Perfil
import br.edu.ifsp.ifsigard.model.PlanoReposicao
import br.edu.ifsp.ifsigard.model.StatusReposicao
import br.edu.ifsp.ifsigard.model.Turma
import br.edu.ifsp.ifsigard.model.Turno
import br.edu.ifsp.ifsigard.model.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.nio.file.Files
import java.time.LocalDate

/**
 * Testes automatizados de unidade sem emulador (Aula A12, Slide 14):
 * validam TextoUtils (A10), ArquivoService (A11), Exceções e Regras de Negócio (A12)
 * e Conversores Room (A13) para UC01..UC05.
 */
class DominioServiceTest {

    private val dataReferencia = LocalDate.of(2026, 11, 30)

    @Test
    fun `TextoUtils deve normalizar strings, formatar codigos e validar datas`() {
        assertEquals("fabio.santos@ifsp.edu.br", TextoUtils.normalizarEmail("  FABIO.SANTOS@IFSP.EDU.BR "))
        assertTrue(TextoUtils.emailInstitucionalValido("aluno@ifsp.edu.br"))
        assertFalse(TextoUtils.emailInstitucionalValido("aluno@gmail.com"))

        assertEquals("LAB 03", TextoUtils.normalizarSala("  lab   03 "))
        assertEquals("João", TextoUtils.primeiroNome("  João Pedro Freitas Farias "))
        assertEquals("JF", TextoUtils.iniciais("João Pedro Freitas Farias"))
        assertEquals("0007", TextoUtils.formatarCodigo(7L))
        assertEquals("0301001", TextoUtils.formatarProntuario(301001L))

        // Datas válidas e inválidas (Aula A12: prevenir antes de capturar)
        assertEquals(LocalDate.of(2026, 12, 5), TextoUtils.parseData("05/12/2026"))
        assertNull(TextoUtils.parseData("31/02/2026"))
        assertNull(TextoUtils.parseData("99/99/2026"))
        assertNull(TextoUtils.parseData("abc"))

        // Sanitização de nome de arquivo (Aula A11, Slide 15)
        assertEquals(
            "relatorio_semestre_2026_2_ads_4n.txt",
            TextoUtils.sanitizarNomeArquivo("Relatório Semestre 2026/2 - ADS 4N!")
        )

        val composto = TextoUtils.comporMotivo("19h00 - 22h30", "Congresso Científico")
        assertEquals("[19h00 - 22h30] Congresso Científico", composto)
        val (h, m) = TextoUtils.separarMotivo(composto)
        assertEquals("19h00 - 22h30", h)
        assertEquals("Congresso Científico", m)
    }

    @Test
    fun `Converters deve converter LocalDate e Enums com fallback seguro`() {
        val conv = Converters()
        val data = LocalDate.of(2026, 12, 2)
        assertEquals("2026-12-02", conv.dataParaTexto(data))
        assertEquals(data, conv.textoParaData("2026-12-02"))
        assertNull(conv.textoParaData("data-invalida"))

        assertEquals(Perfil.COORDENACAO, conv.textoParaPerfil("COORDENACAO"))
        assertEquals(Perfil.ALUNO, conv.textoParaPerfil("VALOR_DESCONHECIDO"))
        assertEquals(StatusReposicao.PENDENTE, conv.textoParaStatus("INVALIDO"))
    }

    @Test
    fun `ArquivoService deve persistir aberturas, logs e relatorios em diretorio temporario`() = runTest {
        val dirTemp = Files.createTempDirectory("ifsigard_test").toFile()
        try {
            val arquivoService = ArquivoService(dirTemp)
            assertEquals(0, arquivoService.lerAberturas())
            assertEquals(1, arquivoService.registrarAbertura())
            assertEquals(2, arquivoService.registrarAbertura())
            assertEquals(2, arquivoService.lerAberturas())

            arquivoService.registrarLog(301001L, "DOCENTE", "LOGIN")
            val logs = arquivoService.ultimosLogs(5)
            assertEquals(1, logs.size)
            assertTrue(logs.first().contains("301001;DOCENTE;LOGIN"))

            val nomeArq = arquivoService.salvarRelatorio(
                titulo = "Relatório Semestral ADS",
                cabecalho = listOf("codigo", "disciplina", "status"),
                linhas = listOf(listOf("0001", "SLTPRIS", "AGENDADA"))
            )
            assertEquals("relatorio_semestral_ads.txt", nomeArq)

            val listados = arquivoService.listarRelatorios()
            assertEquals(1, listados.size)

            val lido = arquivoService.lerRelatorio(nomeArq)
            assertEquals(listOf("codigo", "disciplina", "status"), lido.cabecalho)
            assertEquals(1, lido.linhas.size)
            assertEquals("SLTPRIS", lido.linhas.first()[1])

            assertTrue(arquivoService.apagarRelatorio(nomeArq))
            assertTrue(arquivoService.listarRelatorios().isEmpty())
        } finally {
            dirTemp.deleteRecursively()
        }
    }

    @Test
    fun `UC03 e UC04 devem criar plano PENDENTE automatico e validar consistencia de datas e revalidacao`() = runTest {
        val ambiente = AmbienteMemoria(dataReferencia)
        val docente = ambiente.docenteTitular
        val coordenadora = ambiente.coordenadora

        // 1. Ausência emergencial sem data prevista -> cria plano PENDENTE automaticamente ([PREMISSA P04])
        val codAusencia = ambiente.ausenciaService.registrarAusencia(
            usuario = docente,
            dados = DadosAusencia(
                disciplinaCodigo = ambiente.disciplinaPris.codigo,
                dataTexto = "30/11/2026",
                horario = "19h00 - 22h30",
                motivo = "Atendimento médico emergencial comprovado."
            )
        )
        val planoCriado = ambiente.planoDao.buscarPorAusencia(codAusencia)
        assertNotNull(planoCriado)
        assertEquals(StatusReposicao.PENDENTE, planoCriado?.status)

        // 2. Tentativa de agendar reposição ANTES da ausência -> deve lançar ValidacaoDominioException em DATA_PREVISTA
        try {
            ambiente.ausenciaService.salvarPlano(
                usuario = docente,
                ausenciaCodigo = codAusencia,
                dados = DadosPlano(
                    dataPrevistaTexto = "25/11/2026",
                    sala = "lab 03",
                    observacoes = "Tentativa inválida"
                )
            )
            fail("Deveria ter rejeitado dataPrevista anterior à dataAusencia")
        } catch (e: ValidacaoDominioException) {
            assertEquals(CampoFormulario.DATA_PREVISTA, e.campo)
            assertEquals(MotivoErro.DATA_PREVISTA_ANTERIOR, e.motivo)
        }

        // 3. Agendamento válido -> status passa a AGENDADA e sala é normalizada para "LAB 03"
        ambiente.ausenciaService.salvarPlano(
            usuario = docente,
            ausenciaCodigo = codAusencia,
            dados = DadosPlano(
                dataPrevistaTexto = "07/12/2026",
                sala = "  lab 03 ",
                observacoes = "Sábado 08h00-11h30"
            )
        )
        val planoAgendado = ambiente.planoDao.buscarPorAusencia(codAusencia)!!
        assertEquals(StatusReposicao.AGENDADA, planoAgendado.status)
        assertEquals("LAB 03", planoAgendado.sala)
        assertFalse(planoAgendado.validadoCoordenacao)

        // 4. Coordenação aprova e valida o plano (UC05)
        ambiente.ausenciaService.validarPlano(
            usuario = coordenadora,
            ausenciaCodigo = codAusencia,
            dados = DadosPlano(
                dataPrevistaTexto = "07/12/2026",
                sala = "LAB 03",
                observacoes = "Aprovado pela coordenação."
            )
        )
        assertTrue(ambiente.planoDao.buscarPorAusencia(codAusencia)!!.validadoCoordenacao)

        // 5. Docente altera a sala depois da validação -> validadoCoordenacao volta para false ([PREMISSA P03])
        ambiente.ausenciaService.salvarPlano(
            usuario = docente,
            ausenciaCodigo = codAusencia,
            dados = DadosPlano(
                dataPrevistaTexto = "07/12/2026",
                sala = "ONLINE / MOODLE",
                observacoes = "Mudança para modalidade síncrona."
            )
        )
        assertFalse(ambiente.planoDao.buscarPorAusencia(codAusencia)!!.validadoCoordenacao)
    }

    // ---------------------------------------------------------------- Dublês em memória para os DAOs
    private class AmbienteMemoria(hoje: LocalDate) {
        val turmaAds = Turma(codigo = 1L, sigla = "ADS-4N", semestre = 4, cursoId = 1L)
        val docenteTitular = Usuario(301001L, "Prof. Fábio Santos", "fabio.santos@ifsp.edu.br", true, Perfil.DOCENTE)
        val coordenadora = Usuario(302001L, "Profa. Helena Martins", "helena@ifsp.edu.br", true, Perfil.COORDENACAO)
        val disciplinaPris = Disciplina(
            codigo = 10L,
            sigla = "SLTPRIS",
            nome = "Programação de Dispositivos Móveis",
            cargaHoraria = 80,
            turno = Turno.NOTURNO,
            turmaCodigo = 1L,
            docenteProntuario = docenteTitular.prontuario
        )

        val turmaDao = object : TurmaDAO {
            override suspend fun inserir(turma: Turma): Long = turma.codigo
            override fun listarTurmas(): Flow<List<Turma>> = MutableStateFlow(listOf(turmaAds))
            override suspend fun buscarPorCodigo(codigo: Long): Turma? =
                if (codigo == turmaAds.codigo) turmaAds else null
        }

        val disciplinaDao = object : DisciplinaDAO {
            override suspend fun inserir(disciplina: Disciplina): Long = disciplina.codigo
            override fun listarDisciplinas(): Flow<List<Disciplina>> = MutableStateFlow(listOf(disciplinaPris))
            override fun listarPorDocente(prontuario: Long): Flow<List<Disciplina>> =
                MutableStateFlow(listOf(disciplinaPris).filter { it.docenteProntuario == prontuario })
            override fun listarPorTurma(turmaCodigo: Long): Flow<List<Disciplina>> =
                MutableStateFlow(listOf(disciplinaPris).filter { it.turmaCodigo == turmaCodigo })
            override suspend fun buscarPorCodigo(codigo: Long): Disciplina? =
                if (codigo == disciplinaPris.codigo) disciplinaPris else null
        }

        val planos = mutableMapOf<Long, PlanoReposicao>()
        val ausencias = mutableMapOf<Long, Ausencia>()
        private var seqAusencia = 1L
        private var seqPlano = 1L

        val planoDao = object : PlanoReposicaoDAO {
            override suspend fun inserir(plano: PlanoReposicao): Long {
                val id = if (plano.codigo == 0L) seqPlano++ else plano.codigo
                planos[plano.ausenciaCodigo] = plano.copy(codigo = id)
                return id
            }
            override suspend fun atualizar(plano: PlanoReposicao) {
                planos[plano.ausenciaCodigo] = plano
            }
            override suspend fun buscarPorAusencia(ausenciaCodigo: Long): PlanoReposicao? =
                planos[ausenciaCodigo]
            override fun listarPlanos(): Flow<List<PlanoReposicao>> =
                MutableStateFlow(planos.values.toList())
        }

        val ausenciaDao = object : AusenciaDAO {
            override suspend fun inserir(ausencia: Ausencia): Long {
                val id = seqAusencia++
                ausencias[id] = ausencia.copy(codigo = id)
                return id
            }
            override suspend fun atualizar(ausencia: Ausencia) {
                ausencias[ausencia.codigo] = ausencia
            }
            override suspend fun excluir(ausencia: Ausencia) {
                ausencias.remove(ausencia.codigo)
                planos.remove(ausencia.codigo)
            }
            override suspend fun buscarPorCodigo(codigo: Long): Ausencia? = ausencias[codigo]
            override fun listarAusenciasCompletas(): Flow<List<AusenciaCompleta>> =
                MutableStateFlow(
                    ausencias.values.map { a ->
                        AusenciaCompleta(
                            ausencia = a,
                            disciplinaComTurma = DisciplinaComTurma(disciplinaPris, turmaAds),
                            docente = docenteTitular,
                            plano = planos[a.codigo]
                        )
                    }
                )
            override suspend fun buscarCompletaPorCodigo(codigo: Long): AusenciaCompleta? =
                ausencias[codigo]?.let { a ->
                    AusenciaCompleta(
                        ausencia = a,
                        disciplinaComTurma = DisciplinaComTurma(disciplinaPris, turmaAds),
                        docente = docenteTitular,
                        plano = planos[a.codigo]
                    )
                }
            override suspend fun inserirPlanoVinculado(plano: PlanoReposicao): Long =
                planoDao.inserir(plano)
        }

        val ausenciaService = AusenciaService(
            ausenciaDao = ausenciaDao,
            planoDao = planoDao,
            disciplinaDao = disciplinaDao,
            turmaDao = turmaDao,
            arquivoService = null,
            hoje = { hoje }
        )
    }
}

