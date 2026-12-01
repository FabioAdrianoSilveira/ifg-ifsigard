package br.edu.ifsp.ifsigard.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Update
import br.edu.ifsp.ifsigard.model.PlanoReposicao
import kotlinx.coroutines.flow.Flow

/** Componente do Modelo de Arquitetura: Flow/suspend de planos de reposição (UC04/UC05). */
@Dao
interface PlanoReposicaoDAO {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun inserir(plano: PlanoReposicao): Long

    @Update
    suspend fun atualizar(plano: PlanoReposicao)

    @Query("SELECT * FROM planos_reposicao WHERE ausenciaCodigo = :ausenciaCodigo LIMIT 1")
    suspend fun buscarPorAusencia(ausenciaCodigo: Long): PlanoReposicao?

    @Query("SELECT * FROM planos_reposicao ORDER BY codigo DESC")
    fun listarPlanos(): Flow<List<PlanoReposicao>>
}
