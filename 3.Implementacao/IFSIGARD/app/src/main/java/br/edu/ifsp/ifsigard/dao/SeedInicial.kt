package br.edu.ifsp.ifsigard.dao

import br.edu.ifsp.ifsigard.model.Ausencia
import br.edu.ifsp.ifsigard.model.Curso
import br.edu.ifsp.ifsigard.model.Disciplina
import br.edu.ifsp.ifsigard.model.Perfil
import br.edu.ifsp.ifsigard.model.PlanoReposicao
import br.edu.ifsp.ifsigard.model.StatusReposicao
import br.edu.ifsp.ifsigard.model.Turma
import br.edu.ifsp.ifsigard.model.Turno
import br.edu.ifsp.ifsigard.model.Usuario
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

/**
 * Seed Inicial (Aula A13): pré-popula dados acadêmicos fictícios do IFSP Salto
 * somente quando o banco está vazio (contarUsuarios() == 0). Executado em Dispatchers.IO.
 * Protegido por [Mutex] para evitar inserção duplicada em recriações rápidas da Activity.
 * Datas relativas a "hoje" para que os 4 status de reposição façam sentido em qualquer dia.
 */
object SeedInicial {

    private val mutexSeed = Mutex()

    const val PRONTUARIO_DOCENTE_1 = 301001L
    const val PRONTUARIO_DOCENTE_2 = 301002L
    const val PRONTUARIO_COORDENACAO = 302001L
    const val PRONTUARIO_CAE = 303001L
    const val PRONTUARIO_ALUNO_1 = 2401001L
    const val PRONTUARIO_ALUNO_2 = 2401002L
    const val PRONTUARIO_INATIVO = 309999L

    suspend fun popularSeNecessario(db: AppDatabase, hoje: LocalDate = LocalDate.now()) = mutexSeed.withLock {
        if (db.usuarioDao().contarUsuarios() > 0) return@withLock

        val cursoDao = db.cursoDao()
        val turmaDao = db.turmaDao()
        val usuarioDao = db.usuarioDao()
        val disciplinaDao = db.disciplinaDao()
        val ausenciaDao = db.ausenciaDao()

        // Cursos
        val ads = cursoDao.inserir(Curso(nome = "Tecnologia em Análise e Desenvolvimento de Sistemas (ADS)"))
        val bcc = cursoDao.inserir(Curso(nome = "Bacharelado em Ciência da Computação (BCC)"))

        // Turmas
        val ads4n = turmaDao.inserir(Turma(sigla = "ADS-4N", semestre = 4, cursoId = ads))
        val ads2n = turmaDao.inserir(Turma(sigla = "ADS-2N", semestre = 2, cursoId = ads))
        val bcc4i = turmaDao.inserir(Turma(sigla = "BCC-4I", semestre = 4, cursoId = bcc))

        // Usuários dos 4 perfis (+1 inativo para demonstrar o bloqueio no login)
        listOf(
            Usuario(PRONTUARIO_DOCENTE_1, "Fábio de Paula Santos", "fabio.santos@ifsp.edu.br", true, Perfil.DOCENTE),
            Usuario(PRONTUARIO_DOCENTE_2, "Mariana Costa Lima", "mariana.lima@ifsp.edu.br", true, Perfil.DOCENTE),
            Usuario(PRONTUARIO_COORDENACAO, "Ana Beatriz Rocha", "ana.rocha@ifsp.edu.br", true, Perfil.COORDENACAO),
            Usuario(PRONTUARIO_CAE, "Carlos Eduardo Mendes", "carlos.mendes@ifsp.edu.br", true, Perfil.CAE),
            Usuario(PRONTUARIO_ALUNO_1, "Lucas Almeida Souza", "lucas.souza@aluno.ifsp.edu.br", true, Perfil.ALUNO, ads4n),
            Usuario(PRONTUARIO_ALUNO_2, "Beatriz Nunes Oliveira", "beatriz.oliveira@aluno.ifsp.edu.br", true, Perfil.ALUNO, bcc4i),
            Usuario(PRONTUARIO_INATIVO, "Roberto Inativo Silva", "roberto.silva@ifsp.edu.br", false, Perfil.DOCENTE)
        ).forEach { usuarioDao.inserir(it) }

        // Disciplinas
        val prisAds = disciplinaDao.inserir(
            Disciplina(sigla = "SLTPRIS", nome = "Programação de Dispositivos Móveis", cargaHoraria = 80,
                turno = Turno.NOTURNO, turmaCodigo = ads4n, docenteProntuario = PRONTUARIO_DOCENTE_1)
        )
        val banco = disciplinaDao.inserir(
            Disciplina(sigla = "SLTBanco", nome = "Banco de Dados", cargaHoraria = 80,
                turno = Turno.NOTURNO, turmaCodigo = ads2n, docenteProntuario = PRONTUARIO_DOCENTE_2)
        )
        val engSoft = disciplinaDao.inserir(
            Disciplina(sigla = "SLTEngSoft", nome = "Engenharia de Software", cargaHoraria = 60,
                turno = Turno.INTEGRAL, turmaCodigo = bcc4i, docenteProntuario = PRONTUARIO_DOCENTE_2)
        )
        val prisBcc = disciplinaDao.inserir(
            Disciplina(sigla = "SLTPRIS", nome = "Programação de Dispositivos Móveis", cargaHoraria = 80,
                turno = Turno.INTEGRAL, turmaCodigo = bcc4i, docenteProntuario = PRONTUARIO_DOCENTE_1)
        )

        // Ausências + planos nos 4 status (demonstração imediata dos filtros)
        ausenciaDao.inserirComPlano(
            Ausencia(dataAusencia = hoje.minusDays(10), motivo = "[19h00-22h30] Participação em congresso (CBSoft)",
                dataRegistro = hoje.minusDays(20), disciplinaCodigo = prisAds, docenteProntuario = PRONTUARIO_DOCENTE_1),
            PlanoReposicao(dataPrevista = hoje.minusDays(3), sala = "LAB 03",
                observacoes = "19h00 às 22h30 - aula prática de Room", status = StatusReposicao.CONCLUIDA,
                validadoCoordenacao = true, ausenciaCodigo = 0)
        )
        ausenciaDao.inserirComPlano(
            Ausencia(dataAusencia = hoje.minusDays(1), motivo = "Licença médica (atestado de 1 dia)",
                dataRegistro = hoje.minusDays(1), disciplinaCodigo = banco, docenteProntuario = PRONTUARIO_DOCENTE_2),
            PlanoReposicao(ausenciaCodigo = 0)
        )
        ausenciaDao.inserirComPlano(
            Ausencia(dataAusencia = hoje.plusDays(5), motivo = "[08h00-12h00] Banca acadêmica de mestrado",
                dataRegistro = hoje.minusDays(1), disciplinaCodigo = engSoft, docenteProntuario = PRONTUARIO_DOCENTE_2),
            PlanoReposicao(dataPrevista = hoje.plusDays(12), sala = "ONLINE / MOODLE",
                observacoes = "Atividade síncrona das 08h00 às 12h00", status = StatusReposicao.AGENDADA,
                validadoCoordenacao = false, ausenciaCodigo = 0)
        )
        ausenciaDao.inserirComPlano(
            Ausencia(dataAusencia = hoje.plusDays(8), motivo = "Reunião oficial do Conselho de Campus",
                dataRegistro = hoje.minusDays(2), disciplinaCodigo = prisBcc, docenteProntuario = PRONTUARIO_DOCENTE_1),
            PlanoReposicao(dataPrevista = hoje.plusDays(15), sala = "SALA B-104",
                observacoes = "Sábado letivo, 08h00 às 11h30", status = StatusReposicao.AGENDADA,
                validadoCoordenacao = true, ausenciaCodigo = 0)
        )
        ausenciaDao.inserirComPlano(
            Ausencia(dataAusencia = hoje.plusDays(3), motivo = "Visita técnica cancelada pela empresa",
                dataRegistro = hoje.minusDays(4), disciplinaCodigo = prisAds, docenteProntuario = PRONTUARIO_DOCENTE_1),
            PlanoReposicao(status = StatusReposicao.CANCELADA, observacoes = "Aula mantida normalmente",
                ausenciaCodigo = 0)
        )
    }
}
