package com.example.ifgcode.dao

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.ifgcode.model.Perfil
import com.example.ifgcode.model.StatusReposicao
import com.example.ifgcode.model.Turno
import com.example.ifgcode.dao.entity.UsuarioEntity
import com.example.ifgcode.dao.entity.CursoEntity
import com.example.ifgcode.dao.entity.TurmaEntity
import com.example.ifgcode.dao.entity.DisciplinaEntity
import com.example.ifgcode.dao.entity.AusenciaEntity
import com.example.ifgcode.dao.entity.PlanoReposicaoEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

@Database(
    entities = [
        UsuarioEntity::class,
        CursoEntity::class,
        TurmaEntity::class,
        DisciplinaEntity::class,
        AusenciaEntity::class,
        PlanoReposicaoEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(DateConverters::class)
abstract class PopulateDatabase : RoomDatabase() {

    abstract fun ausenciaDao(): AusenciaDao
    abstract fun planoReposicaoDao(): PlanoReposicaoDao

    companion object {
        private const val NOME_BANCO = "ifsigard.db"

        @Volatile
        private var INSTANCE: PopulateDatabase? = null

        fun getDatabase(context: Context): PopulateDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PopulateDatabase::class.java,
                    NOME_BANCO
                )
                    .addCallback(PrePopuladorCallback())
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }

    private class PrePopuladorCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { banco ->
                CoroutineScope(Dispatchers.IO).launch {
                    popularDadosIniciais(banco)
                }
            }
        }

        private suspend fun popularDadosIniciais(banco: PopulateDatabase) {
            val ausenciaDao = banco.ausenciaDao()
            val planoDao = banco.planoReposicaoDao()

            ausenciaDao.inserirUsuarios(
                listOf(
                    UsuarioEntity(
                        prontuario = 3001001L,
                        nome = "Prof. Carlos Eduardo Almeida",
                        email = "carlos.almeida@ifsp.edu.br",
                        ativo = true,
                        perfil = Perfil.DOCENTE
                    ),
                    UsuarioEntity(
                        prontuario = 3001002L,
                        nome = "Profa. Mariana Souza Lima",
                        email = "mariana.lima@ifsp.edu.br",
                        ativo = true,
                        perfil = Perfil.DOCENTE
                    ),
                    UsuarioEntity(
                        prontuario = 3002001L,
                        nome = "Prof. Ricardo Henrique Costa",
                        email = "ricardo.costa@ifsp.edu.br",
                        ativo = true,
                        perfil = Perfil.COORDENACAO
                    ),
                    UsuarioEntity(
                        prontuario = 3003001L,
                        nome = "Fernanda Rocha Martins",
                        email = "fernanda.martins@ifsp.edu.br",
                        ativo = true,
                        perfil = Perfil.CAE
                    ),
                    UsuarioEntity(
                        prontuario = 3004001L,
                        nome = "Lucas Gabriel Pereira",
                        email = "lucas.pereira@aluno.ifsp.edu.br",
                        ativo = true,
                        perfil = Perfil.ALUNO
                    )
                )
            )

            val cursoIds = ausenciaDao.inserirCursos(
                listOf(
                    CursoEntity(nome = "Tecnologia em Análise e Desenvolvimento de Sistemas"),
                    CursoEntity(nome = "Técnico em Informática Integrado ao Ensino Médio")
                )
            )
            val adsId = cursoIds.firstOrNull() ?: 1L
            val infoId = cursoIds.getOrNull(1) ?: adsId

            val turmaIds = ausenciaDao.inserirTurmas(
                listOf(
                    TurmaEntity(sigla = "ADS-6A", semestre = 6, cursoId = adsId),
                    TurmaEntity(sigla = "ADS-4A", semestre = 4, cursoId = adsId),
                    TurmaEntity(sigla = "INFO-2B", semestre = 2, cursoId = infoId)
                )
            )
            val ads6 = turmaIds.firstOrNull() ?: 1L
            val ads4 = turmaIds.getOrNull(1) ?: ads6
            val info2 = turmaIds.getOrNull(2) ?: ads6

            val discIds = ausenciaDao.inserirDisciplinas(
                listOf(
                    DisciplinaEntity(
                        sigla = "PDM",
                        nome = "Programação de Dispositivos Móveis",
                        cargaHoraria = 67,
                        turno = Turno.NOTURNO,
                        turmaCodigo = ads6,
                        docenteProntuario = 3001001L
                    ),
                    DisciplinaEntity(
                        sigla = "ENG2",
                        nome = "Engenharia de Software II",
                        cargaHoraria = 67,
                        turno = Turno.NOTURNO,
                        turmaCodigo = ads4,
                        docenteProntuario = 3001001L
                    ),
                    DisciplinaEntity(
                        sigla = "BD1",
                        nome = "Banco de Dados I",
                        cargaHoraria = 80,
                        turno = Turno.MATUTINO,
                        turmaCodigo = info2,
                        docenteProntuario = 3001002L
                    )
                )
            )
            val pdmId = discIds.firstOrNull() ?: 1L
            val eng2Id = discIds.getOrNull(1) ?: pdmId
            val bd1Id = discIds.getOrNull(2) ?: pdmId

            val hoje = LocalDate.now()

            val aus1 = ausenciaDao.inserirAusencia(
                AusenciaEntity(
                    dataAusencia = hoje.plusDays(2),
                    motivo = "Participação em banca de defesa acadêmica",
                    dataRegistro = hoje,
                    disciplinaCodigo = pdmId,
                    docenteProntuario = 3001001L
                )
            )
            planoDao.inserir(
                PlanoReposicaoEntity(
                    dataPrevista = null,
                    sala = "",
                    observacoes = "Aguardando definição de data e sala para reposição.",
                    status = StatusReposicao.PENDENTE,
                    ausenciaCodigo = aus1
                )
            )

            val aus2 = ausenciaDao.inserirAusencia(
                AusenciaEntity(
                    dataAusencia = hoje.plusDays(5),
                    motivo = "Apresentação de trabalho em congresso científico",
                    dataRegistro = hoje.minusDays(1),
                    disciplinaCodigo = eng2Id,
                    docenteProntuario = 3001001L
                )
            )
            planoDao.inserir(
                PlanoReposicaoEntity(
                    dataPrevista = hoje.plusDays(12),
                    sala = "Laboratório de Informática 03",
                    observacoes = "Aula prática de revisão de arquitetura e testes.",
                    status = StatusReposicao.AGENDADA,
                    ausenciaCodigo = aus2
                )
            )

            val aus3 = ausenciaDao.inserirAusencia(
                AusenciaEntity(
                    dataAusencia = hoje.minusDays(7),
                    motivo = "Consulta médica emergencial",
                    dataRegistro = hoje.minusDays(7),
                    disciplinaCodigo = bd1Id,
                    docenteProntuario = 3001002L
                )
            )
            planoDao.inserir(
                PlanoReposicaoEntity(
                    dataPrevista = hoje.minusDays(2),
                    sala = "Sala 104",
                    observacoes = "Reposição concluída com lista de exercícios SQL.",
                    status = StatusReposicao.CONCLUIDA,
                    ausenciaCodigo = aus3
                )
            )
        }
    }
}