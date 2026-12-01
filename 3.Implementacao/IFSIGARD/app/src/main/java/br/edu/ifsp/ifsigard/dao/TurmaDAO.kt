package br.edu.ifsp.ifsigard.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import br.edu.ifsp.ifsigard.model.Turma
import kotlinx.coroutines.flow.Flow

/** Consultas e inserções de Turmas. */
@Dao
interface TurmaDAO {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun inserir(turma: Turma): Long

    @Query("SELECT * FROM turmas ORDER BY sigla")
    fun listarTurmas(): Flow<List<Turma>>

    @Query("SELECT * FROM turmas WHERE codigo = :codigo LIMIT 1")
    suspend fun buscarPorCodigo(codigo: Long): Turma?
}
