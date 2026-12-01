package br.edu.ifsp.ifsigard.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import br.edu.ifsp.ifsigard.model.Curso
import kotlinx.coroutines.flow.Flow

/** Consultas e inserções de Cursos. */
@Dao
interface CursoDAO {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun inserir(curso: Curso): Long

    @Query("SELECT * FROM cursos ORDER BY nome")
    fun listarCursos(): Flow<List<Curso>>

    @Query("SELECT COUNT(*) FROM cursos")
    suspend fun contarCursos(): Int
}
