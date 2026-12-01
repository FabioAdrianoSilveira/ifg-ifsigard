package br.edu.ifsp.ifsigard.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import br.edu.ifsp.ifsigard.model.Disciplina
import kotlinx.coroutines.flow.Flow

/** Listagem de disciplinas por turma e por docente. */
@Dao
interface DisciplinaDAO {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun inserir(disciplina: Disciplina): Long

    @Query("SELECT * FROM disciplinas ORDER BY sigla")
    fun listarDisciplinas(): Flow<List<Disciplina>>

    @Query("SELECT * FROM disciplinas WHERE docenteProntuario = :prontuario ORDER BY sigla")
    fun listarPorDocente(prontuario: Long): Flow<List<Disciplina>>

    @Query("SELECT * FROM disciplinas WHERE turmaCodigo = :turmaCodigo ORDER BY sigla")
    fun listarPorTurma(turmaCodigo: Long): Flow<List<Disciplina>>

    @Query("SELECT * FROM disciplinas WHERE codigo = :codigo LIMIT 1")
    suspend fun buscarPorCodigo(codigo: Long): Disciplina?
}
