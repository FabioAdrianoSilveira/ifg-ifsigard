package br.edu.ifsp.ifsigard.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import br.edu.ifsp.ifsigard.model.Usuario
import kotlinx.coroutines.flow.Flow

/** Busca por prontuário/e-mail e listagem de usuários (UC01). */
@Dao
interface UsuarioDAO {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun inserir(usuario: Usuario)

    @Query("SELECT * FROM usuarios WHERE prontuario = :prontuario LIMIT 1")
    suspend fun buscarPorProntuario(prontuario: Long): Usuario?

    @Query("SELECT * FROM usuarios WHERE email = :email LIMIT 1")
    suspend fun buscarPorEmail(email: String): Usuario?

    @Query("SELECT * FROM usuarios WHERE ativo = 1 ORDER BY perfil, nome")
    fun listarUsuariosAtivos(): Flow<List<Usuario>>

    @Query("SELECT COUNT(*) FROM usuarios")
    suspend fun contarUsuarios(): Int
}
