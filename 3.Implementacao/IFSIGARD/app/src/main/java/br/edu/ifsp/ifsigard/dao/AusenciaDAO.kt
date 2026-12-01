package br.edu.ifsp.ifsigard.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import br.edu.ifsp.ifsigard.model.Ausencia
import br.edu.ifsp.ifsigard.model.AusenciaCompleta
import br.edu.ifsp.ifsigard.model.PlanoReposicao
import kotlinx.coroutines.flow.Flow

/**
 * Componente do Modelo de Arquitetura: Flow reativo de ausências + CRUD suspend.
 * O Room emite uma nova lista automaticamente após qualquer @Insert/@Update/@Delete (Aula A13).
 */
@Dao
interface AusenciaDAO {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun inserir(ausencia: Ausencia): Long

    @Update
    suspend fun atualizar(ausencia: Ausencia)

    @Delete
    suspend fun excluir(ausencia: Ausencia)

    @Query("SELECT * FROM ausencias WHERE codigo = :codigo LIMIT 1")
    suspend fun buscarPorCodigo(codigo: Long): Ausencia?

    @Transaction
    @Query("SELECT * FROM ausencias ORDER BY dataAusencia DESC, codigo DESC")
    fun listarAusenciasCompletas(): Flow<List<AusenciaCompleta>>

    @Transaction
    @Query("SELECT * FROM ausencias WHERE codigo = :codigo LIMIT 1")
    suspend fun buscarCompletaPorCodigo(codigo: Long): AusenciaCompleta?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun inserirPlanoVinculado(plano: PlanoReposicao): Long

    /**
     * <<include>> UC03 -> UC04: grava a ausência e o plano de reposição vinculado
     * na MESMA transação, garantindo que nenhuma ausência nasça sem plano ([PREMISSA P04]).
     */
    @Transaction
    suspend fun inserirComPlano(ausencia: Ausencia, plano: PlanoReposicao): Long {
        val codigo = inserir(ausencia)
        inserirPlanoVinculado(plano.copy(ausenciaCodigo = codigo))
        return codigo
    }
}
