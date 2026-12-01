package br.edu.ifsp.ifsigard.dao

import android.content.Context
import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.AndroidSQLiteDriver
import br.edu.ifsp.ifsigard.model.Ausencia
import br.edu.ifsp.ifsigard.model.Converters
import br.edu.ifsp.ifsigard.model.Curso
import br.edu.ifsp.ifsigard.model.Disciplina
import br.edu.ifsp.ifsigard.model.PlanoReposicao
import br.edu.ifsp.ifsigard.model.Turma
import br.edu.ifsp.ifsigard.model.Usuario

/**
 * Banco local Room (Singleton com @Volatile + synchronized — Aula A13).
 * Nome físico "ifsigard-db" = <<artifact>> do Modelo de Implantação (Astah).
 */
@Database(
    entities = [
        Curso::class,
        Turma::class,
        Usuario::class,
        Disciplina::class,
        Ausencia::class,
        PlanoReposicao::class
    ],
    version = 1,
    exportSchema = false
)
@ColumnTypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cursoDao(): CursoDAO
    abstract fun turmaDao(): TurmaDAO
    abstract fun usuarioDao(): UsuarioDAO
    abstract fun disciplinaDao(): DisciplinaDAO
    abstract fun ausenciaDao(): AusenciaDAO
    abstract fun planoReposicaoDao(): PlanoReposicaoDAO

    companion object {
        const val NOME_BANCO = "ifsigard-db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    NOME_BANCO // Nome exato definido no Modelo de Implantação (Astah)
                )
                    // Obrigatório no Room 3; o driver do SQLite do sistema permite o Database Inspector
                    .setDriver(AndroidSQLiteDriver())
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
