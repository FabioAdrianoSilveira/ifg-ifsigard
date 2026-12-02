package com.example.ifgcode.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.ifgcode.dao.entity.PlanoReposicaoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlanoReposicaoDao {
    @Query(
        """
        SELECT
            p.codigo AS planoCodigo,
            p.dataPrevista AS dataPrevista,
            p.sala AS sala,
            p.observacoes AS observacoes,
            p.status AS status,
            a.codigo AS ausenciaCodigo,
            a.dataAusencia AS dataAusencia,
            a.motivo AS motivo,
            a.dataRegistro AS dataRegistro,
            d.codigo AS disciplinaCodigo,
            d.sigla AS disciplinaSigla,
            d.nome AS disciplinaNome,
            d.cargaHoraria AS cargaHoraria,
            d.turno AS turno,
            t.codigo AS turmaCodigo,
            t.sigla AS turmaSigla,
            t.semestre AS semestre,
            c.id AS cursoId,
            c.nome AS cursoNome,
            u.prontuario AS docenteProntuario,
            u.nome AS docenteNome,
            u.email AS docenteEmail,
            u.ativo AS docenteAtivo,
            u.perfil AS docentePerfil
        FROM planos_reposicao p
        INNER JOIN ausencias a ON a.codigo = p.ausenciaCodigo
        INNER JOIN disciplinas d ON d.codigo = a.disciplinaCodigo
        INNER JOIN turmas t ON t.codigo = d.turmaCodigo
        INNER JOIN cursos c ON c.id = t.cursoId
        INNER JOIN usuarios u ON u.prontuario = a.docenteProntuario
        ORDER BY a.dataAusencia DESC, a.codigo DESC
        """
    )
    fun observarPlanosComRelacoes(): Flow<List<PlanoComRelacoesRow>>

    @Query("SELECT * FROM planos_reposicao WHERE ausenciaCodigo = :ausenciaCodigo LIMIT 1")
    suspend fun buscarEntidadePorAusencia(ausenciaCodigo: Long): PlanoReposicaoEntity?

    @Insert
    suspend fun inserir(plano: PlanoReposicaoEntity): Long

    @Update
    suspend fun atualizar(plano: PlanoReposicaoEntity)
}