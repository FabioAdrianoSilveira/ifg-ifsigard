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
        assertEquals("FS", TextoUtils.iniciais("Prof. Fábio de Paula Santos"))
        assertEquals("HM", TextoUtils.iniciais("Profa. Helena Martins"))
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

    @Test
    fun `UC01 AuthService deve autenticar, cadastrar usuario local e bloquear invalidos ou inativos`() = runTest {
        val dirTemp = Files.createTempDirectory("ifsigard_auth_test").toFile()
        try {
            val ambiente = AmbienteMemoria(dataReferencia, ArquivoService(dirTemp))
            val authService = ambiente.authService

            // Login por prontuário e por e-mail (normalizado)
            val logadoPront = authService.autenticar("301001")
            assertEquals(Perfil.DOCENTE, logadoPront.perfil)
            val logadoEmail = authService.autenticar("  HELENA@IFSP.EDU.BR ")
            assertEquals(Perfil.COORDENACAO, logadoEmail.perfil)

            // Usuário inativo bloqueado
            try {
                authService.autenticar("309999")
                fail("Usuário inativo deveria ser rejeitado")
            } catch (e: ValidacaoDominioException) {
                assertEquals(MotivoErro.USUARIO_INATIVO, e.motivo)
            }

            // Usuário inexistente bloqueado
            try {
                authService.autenticar("999999")
                fail("Usuário inexistente deveria ser rejeitado")
            } catch (e: ValidacaoDominioException) {
                assertEquals(MotivoErro.USUARIO_NAO_ENCONTRADO, e.motivo)
            }

            // Cadastro local de ALUNO exige turma válida
            try {
                authService.cadastrarUsuario("2409999", "Novo Aluno", "novo@aluno.ifsp.edu.br", Perfil.ALUNO, null)
                fail("Aluno sem turma deveria ser rejeitado")
            } catch (e: ValidacaoDominioException) {
                assertEquals(CampoFormulario.TURMA, e.campo)
                assertEquals(MotivoErro.TURMA_OBRIGATORIA_ALUNO, e.motivo)
            }

            // Cadastro local válido
            val novoAluno = authService.cadastrarUsuario(
                "2409999",
                "  Mariana   Costa Silva ",
                "MARIANA.SILVA@ALUNO.IFSP.EDU.BR",
                Perfil.ALUNO,
                ambiente.turmaAds.codigo
            )
            assertEquals("Mariana Costa Silva", novoAluno.nome)
            assertEquals("mariana.silva@aluno.ifsp.edu.br", novoAluno.email)

            // Duplicidade de prontuário e e-mail
            try {
                authService.cadastrarUsuario("2409999", "Outro", "outro@ifsp.edu.br", Perfil.CAE, null)
                fail("Prontuário duplicado deveria ser rejeitado")
            } catch (e: ValidacaoDominioException) {
                assertEquals(MotivoErro.PRONTUARIO_DUPLICADO, e.motivo)
            }
            try {
                authService.cadastrarUsuario("2408888", "Outro", "mariana.silva@aluno.ifsp.edu.br", Perfil.CAE, null)
                fail("E-mail duplicado deveria ser rejeitado")
            } catch (e: ValidacaoDominioException) {
                assertEquals(MotivoErro.EMAIL_DUPLICADO, e.motivo)
            }

            authService.registrarLogout(novoAluno)
            val logs = authService.ultimosAcessos()
            assertTrue(logs.any { it.contains("LOGOUT") })
        } finally {
            dirTemp.deleteRecursively()
        }
    }

    @Test
    fun `UC02 filtros combinaveis devem filtrar por data, status, docente e busca sem acento`() = runTest {
        val ambiente = AmbienteMemoria(dataReferencia)
        val aluno = Usuario(2401001L, "João Pedro", "joao@aluno.ifsp.edu.br", true, Perfil.ALUNO, 1L)
        assertEquals(1L, ambiente.ausenciaService.filtroInicialPara(aluno).turmaCodigo)
        assertNull(ambiente.ausenciaService.filtroInicialPara(ambiente.docenteTitular).turmaCodigo)

        val cod1 = ambiente.ausenciaService.registrarAusencia(
            ambiente.docenteTitular,
            DadosAusencia(
                disciplinaCodigo = ambiente.disciplinaPris.codigo,
                dataTexto = "02/12/2026",
                horario = "19h00 - 22h30",
                motivo = "Participação em Simpósio de Computação.",
                dataPrevistaTexto = "09/12/2026",
                sala = "LAB 03"
            )
        )
        val cod2 = ambiente.ausenciaService.registrarAusencia(
            ambiente.docenteTitular,
            DadosAusencia(
                disciplinaCodigo = ambiente.disciplinaPris.codigo,
                dataTexto = "05/12/2026",
                horario = "19h00 - 22h30",
                motivo = "Licença médica emergencial."
            )
        )
        val lista = listOf(
            ambiente.ausenciaDao.buscarCompletaPorCodigo(cod1)!!,
            ambiente.ausenciaDao.buscarCompletaPorCodigo(cod2)!!
        )

        val porData = ambiente.ausenciaService.aplicarFiltros(lista, FiltroAusencia(data = LocalDate.of(2026, 12, 2)))
        assertEquals(listOf(cod1), porData.map { it.ausencia.codigo })

        val porStatus = ambiente.ausenciaService.aplicarFiltros(lista, FiltroAusencia(status = StatusReposicao.PENDENTE))
        assertEquals(listOf(cod2), porStatus.map { it.ausencia.codigo })

        val porBuscaSemAcento = ambiente.ausenciaService.aplicarFiltros(lista, FiltroAusencia(termoBusca = "simposio"))
        assertEquals(listOf(cod1), porBuscaSemAcento.map { it.ausencia.codigo })
    }

    @Test
    fun `UC03 UC04 UC05 devem proteger planos concluidos e cancelados, permissoes, painel e relatorios`() = runTest {
        val dirTemp = Files.createTempDirectory("ifsigard_rel_test").toFile()
        try {
            val ambiente = AmbienteMemoria(dataReferencia, ArquivoService(dirTemp))
            val outroDocente = Usuario(301099L, "Outro Docente", "outro@ifsp.edu.br", true, Perfil.DOCENTE)

            val cod = ambiente.ausenciaService.registrarAusencia(
                ambiente.docenteTitular,
                DadosAusencia(
                    disciplinaCodigo = ambiente.disciplinaPris.codigo,
                    dataTexto = "01/12/2026",
                    horario = "19h00 - 22h30",
                    motivo = "Congresso acadêmico anual.",
                    dataPrevistaTexto = "10/12/2026",
                    sala = "LAB 01"
                )
            )

            // Outro docente não pode editar
            try {
                ambiente.ausenciaService.editarAusencia(
                    outroDocente,
                    cod,
                    DadosAusencia(ambiente.disciplinaPris.codigo, "01/12/2026", "", "Tentativa não autorizada.")
                )
                fail("Outro docente não deveria editar ausência de terceiro")
            } catch (e: OperacaoNaoPermitidaException) {
                assertEquals(MotivoErro.NAO_E_AUTOR, e.motivo)
            }

            // Editar data da ausência para depois da data prevista já agendada deve falhar
            try {
                ambiente.ausenciaService.editarAusencia(
                    ambiente.docenteTitular,
                    cod,
                    DadosAusencia(ambiente.disciplinaPris.codigo, "15/12/2026", "", "Alteração inconsistente de data.")
                )
                fail("Data da ausência posterior à reposição deveria ser rejeitada")
            } catch (e: ValidacaoDominioException) {
                assertEquals(MotivoErro.DATA_AUSENCIA_APOS_REPOSICAO, e.motivo)
            }

            // Cancelamento rastreável e bloqueio de parecer/validação em plano cancelado
            ambiente.ausenciaService.cancelarAusencia(ambiente.docenteTitular, cod)
            assertEquals(StatusReposicao.CANCELADA, ambiente.planoDao.buscarPorAusencia(cod)?.status)
            try {
                ambiente.ausenciaService.salvarParecer(
                    ambiente.coordenadora,
                    cod,
                    DadosPlano("12/12/2026", "LAB 01", "Parecer em cancelada")
                )
                fail("salvarParecer em plano cancelado deveria falhar")
            } catch (e: OperacaoNaoPermitidaException) {
                assertEquals(MotivoErro.PLANO_CANCELADO, e.motivo)
            }

            // Reativação via salvarPlano -> conclusão -> bloqueio de edição/parecer em CONCLUIDA
            ambiente.ausenciaService.salvarPlano(
                ambiente.docenteTitular,
                cod,
                DadosPlano("12/12/2026", "LAB 03", "Reativado")
            )
            ambiente.ausenciaService.concluirPlano(
                ambiente.docenteTitular,
                cod,
                DadosPlano("12/12/2026", "LAB 03", "Aula concluída com lista.")
            )
            assertEquals(StatusReposicao.CONCLUIDA, ambiente.planoDao.buscarPorAusencia(cod)?.status)

            try {
                ambiente.ausenciaService.editarAusencia(
                    ambiente.docenteTitular,
                    cod,
                    DadosAusencia(ambiente.disciplinaPris.codigo, "01/12/2026", "", "Tentativa pós conclusão.")
                )
                fail("Não deveria permitir editar ausência já concluída")
            } catch (e: OperacaoNaoPermitidaException) {
                assertEquals(MotivoErro.PLANO_JA_CONCLUIDO, e.motivo)
            }

            try {
                ambiente.ausenciaService.salvarParecer(
                    ambiente.coordenadora,
                    cod,
                    DadosPlano("12/12/2026", "LAB 03", "Parecer pós conclusão")
                )
                fail("Não deveria permitir salvarParecer em plano já concluído")
            } catch (e: OperacaoNaoPermitidaException) {
                assertEquals(MotivoErro.PLANO_JA_CONCLUIDO, e.motivo)
            }

            // Mas a Coordenação ainda pode VALIDAR uma reposição já concluída
            ambiente.ausenciaService.validarPlano(
                ambiente.coordenadora,
                cod,
                DadosPlano("12/12/2026", "LAB 03", "Validada após conclusão.")
            )
            val planoFinal = ambiente.planoDao.buscarPorAusencia(cod)!!
            assertTrue(planoFinal.validadoCoordenacao)
            assertEquals(StatusReposicao.CONCLUIDA, planoFinal.status)

            // Painel e exportação de relatório local em filesDir
            val listaCompleta = listOf(ambiente.ausenciaDao.buscarCompletaPorCodigo(cod)!!)
            val painel = ambiente.ausenciaService.calcularPainel(listaCompleta)
            assertEquals(1, painel.totalAusencias)
            assertEquals(1, painel.concluidas)
            assertTrue(painel.disciplinasCriticas.isEmpty())

            val nomeRelatorio = ambiente.ausenciaService.exportarRelatorio(ambiente.coordenadora, listaCompleta, "ADS-4N")
            val lido = ambiente.ausenciaService.lerRelatorio(ambiente.coordenadora, nomeRelatorio)
            assertEquals(1, lido.linhas.size)
            assertEquals("CONCLUIDA", lido.linhas.first()[6])
            assertEquals("SIM", lido.linhas.first()[7])
            ambiente.ausenciaService.apagarRelatorio(ambiente.coordenadora, nomeRelatorio)
            assertTrue(ambiente.ausenciaService.listarRelatorios(ambiente.coordenadora).isEmpty())
        } finally {
            dirTemp.deleteRecursively()
        }
    }

    // ---------------------------------------------------------------- Dublês em memória para os DAOs
    private class AmbienteMemoria(
        hoje: LocalDate,
        arquivoService: ArquivoService? = null
    ) {
        val turmaAds = Turma(codigo = 1L, sigla = "ADS-4N", semestre = 4, cursoId = 1L)
        val docenteTitular = Usuario(301001L, "Prof. Fábio Santos", "fabio.santos@ifsp.edu.br", true, Perfil.DOCENTE)
        val coordenadora = Usuario(302001L, "Profa. Helena Martins", "helena@ifsp.edu.br", true, Perfil.COORDENACAO)
        val usuarioInativo = Usuario(309999L, "Inativo Teste", "inativo@ifsp.edu.br", false, Perfil.DOCENTE)
        val usuarios = mutableMapOf(
            docenteTitular.prontuario to docenteTitular,
            coordenadora.prontuario to coordenadora,
            usuarioInativo.prontuario to usuarioInativo
        )
        val usuarioDao = object : UsuarioDAO {
            override suspend fun inserir(usuario: Usuario) {
                usuarios[usuario.prontuario] = usuario
            }
            override suspend fun buscarPorProntuario(prontuario: Long): Usuario? = usuarios[prontuario]
            override suspend fun buscarPorEmail(email: String): Usuario? =
                usuarios.values.firstOrNull { it.email.equals(email, ignoreCase = true) }
            override fun listarUsuariosAtivos(): Flow<List<Usuario>> =
                MutableStateFlow(usuarios.values.filter { it.ativo })
            override suspend fun contarUsuarios(): Int = usuarios.size
        }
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

        val authService by lazy {
            AuthService(
                usuarioDao = usuarioDao,
                turmaDao = turmaDao,
                arquivoService = requireNotNull(arquivoService)
            )
        }

        val ausenciaService = AusenciaService(
            ausenciaDao = ausenciaDao,
            planoDao = planoDao,
            disciplinaDao = disciplinaDao,
            turmaDao = turmaDao,
            arquivoService = arquivoService,
            hoje = { hoje }
        )
    }
}

