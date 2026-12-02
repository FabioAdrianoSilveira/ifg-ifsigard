package com.example.ifgcode.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.ifgcode.dao.entity.AusenciaEntity
import com.example.ifgcode.dao.entity.CursoEntity
import com.example.ifgcode.dao.entity.DisciplinaEntity
import com.example.ifgcode.dao.entity.TurmaEntity
import com.example.ifgcode.dao.entity.UsuarioEntity
import com.example.ifgcode.model.Usuario
import kotlinx.coroutines.flow.Flow

@Dao
interface AusenciaDao {
    @Query("SELECT * FROM usuarios WHERE ativo = 1 ORDER BY nome ASC")
    fun observarUsuariosAtivos(): Flow<List<Usuario>>

    @Query("SELECT * FROM usuarios WHERE prontuario = :prontuario AND ativo = 1 LIMIT 1")
    suspend fun buscarUsuarioPorProntuario(prontuario: Long): Usuario?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserirUsuarios(usuarios: List<UsuarioEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserirCursos(cursos: List<CursoEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserirTurmas(turmas: List<TurmaEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserirDisciplinas(disciplinas: List<DisciplinaEntity>): List<Long>

    @Query("SELECT * FROM disciplinas WHERE codigo = :codigo LIMIT 1")
    suspend fun buscarDisciplinaEntityPorCodigo(codigo: Long): DisciplinaEntity?

    @Query("SELECT * FROM disciplinas ORDER BY sigla ASC")
    fun observarDisciplinasEntity(): Flow<List<DisciplinaEntity>>

    @Query("SELECT * FROM turmas ORDER BY sigla ASC")
    fun observarTurmasEntity(): Flow<List<TurmaEntity>>

    @Query("SELECT * FROM cursos ORDER BY nome ASC")
    fun observarCursosEntity(): Flow<List<CursoEntity>>

    @Insert
    suspend fun inserirAusencia(ausencia: AusenciaEntity): Long
}