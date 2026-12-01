package br.edu.ifsp.ifsigard.service

import br.edu.ifsp.ifsigard.dao.TurmaDAO
import br.edu.ifsp.ifsigard.dao.UsuarioDAO
import br.edu.ifsp.ifsigard.model.Perfil
import br.edu.ifsp.ifsigard.model.Turma
import br.edu.ifsp.ifsigard.model.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * UC01 — Fazer login: autenticação por prontuário ou e-mail institucional,
 * cadastro local de usuário e auditoria em filesDir ([PREMISSA P02]).
 */
class AuthService(
    private val usuarioDao: UsuarioDAO,
    private val turmaDao: TurmaDAO,
    private val arquivoService: ArquivoService
) {
    private val _aberturas = MutableStateFlow(0)
    val aberturas: StateFlow<Int> = _aberturas.asStateFlow()

    fun observarUsuariosAtivos(): Flow<List<Usuario>> = usuarioDao.listarUsuariosAtivos()

    fun observarTurmas(): Flow<List<Turma>> = turmaDao.listarTurmas()

    /**
     * Autentica pelo identificador digitado:
     * - contém "@" ou letras -> e-mail (trim + lowercase);
     * - caso contrário -> prontuário (somente dígitos, toLongOrNull).
     */
    suspend fun autenticar(identificador: String): Usuario {
        val limpo = identificador.trim()
        validar(limpo.isNotBlank(), CampoFormulario.IDENTIFICACAO_LOGIN, MotivoErro.IDENTIFICADOR_VAZIO)

        val pareceEmail = limpo.contains("@") || limpo.any { it.isLetter() }
        val usuario = if (pareceEmail) {
            val email = TextoUtils.normalizarEmail(limpo)
            validar(email.contains("@"), CampoFormulario.IDENTIFICACAO_LOGIN, MotivoErro.IDENTIFICADOR_INVALIDO)
            usuarioDao.buscarPorEmail(email)
        } else {
            val prontuario = TextoUtils.extrairProntuario(limpo)
            validar(prontuario != null && prontuario > 0, CampoFormulario.IDENTIFICACAO_LOGIN,
                MotivoErro.IDENTIFICADOR_INVALIDO)
            usuarioDao.buscarPorProntuario(prontuario!!)
        }

        validar(usuario != null, CampoFormulario.IDENTIFICACAO_LOGIN, MotivoErro.USUARIO_NAO_ENCONTRADO)
        validar(usuario!!.ativo, CampoFormulario.IDENTIFICACAO_LOGIN, MotivoErro.USUARIO_INATIVO)

        registrarLogSeguro(usuario, ACAO_LOGIN)
        return usuario
    }

    /** Cadastro local de usuário (TAP item 6: cadastro e seleção de perfil de acesso). */
    suspend fun cadastrarUsuario(
        prontuarioTexto: String,
        nome: String,
        email: String,
        perfil: Perfil,
        turmaCodigo: Long?
    ): Usuario {
        val prontuario = TextoUtils.extrairProntuario(prontuarioTexto)
        validar(prontuario != null && prontuario > 0 && prontuarioTexto.trim().none { it.isLetter() },
            CampoFormulario.PRONTUARIO, MotivoErro.PRONTUARIO_INVALIDO)

        val nomeLimpo = nome.trim().split(" ").filter { it.isNotBlank() }.joinToString(" ")
        validar(nomeLimpo.isNotBlank(), CampoFormulario.NOME, MotivoErro.NOME_VAZIO)

        val emailLimpo = TextoUtils.normalizarEmail(email)
        validar(TextoUtils.emailInstitucionalValido(emailLimpo), CampoFormulario.EMAIL, MotivoErro.EMAIL_INVALIDO)

        if (perfil == Perfil.ALUNO) {
            validar(turmaCodigo != null, CampoFormulario.TURMA, MotivoErro.TURMA_OBRIGATORIA_ALUNO)
            validar(turmaDao.buscarPorCodigo(turmaCodigo!!) != null, CampoFormulario.TURMA,
                MotivoErro.TURMA_INEXISTENTE)
        }

        validar(usuarioDao.buscarPorProntuario(prontuario!!) == null, CampoFormulario.PRONTUARIO,
            MotivoErro.PRONTUARIO_DUPLICADO)
        validar(usuarioDao.buscarPorEmail(emailLimpo) == null, CampoFormulario.EMAIL, MotivoErro.EMAIL_DUPLICADO)

        val novo = Usuario(
            prontuario = prontuario,
            nome = nomeLimpo,
            email = emailLimpo,
            ativo = true,
            perfil = perfil,
            turmaCodigo = if (perfil == Perfil.ALUNO) turmaCodigo else null
        )
        usuarioDao.inserir(novo)
        registrarLogSeguro(novo, ACAO_CADASTRO)
        return novo
    }

    suspend fun registrarLogout(usuario: Usuario) = registrarLogSeguro(usuario, ACAO_LOGOUT)

    suspend fun carregarAberturas(): Int = arquivoService.lerAberturas().also { _aberturas.value = it }

    /** Chamado pela MainActivity apenas quando savedInstanceState == null (Aula A11, Slide 18). */
    suspend fun registrarAbertura(): Int {
        val total = runCatching { arquivoService.registrarAbertura() }.getOrElse { arquivoService.lerAberturas() }
        _aberturas.value = total
        return total
    }

    suspend fun ultimosAcessos(): List<String> = arquivoService.ultimosLogs(5)

    /** O log é auxiliar: uma falha de disco não pode impedir o login. */
    private suspend fun registrarLogSeguro(usuario: Usuario, acao: String) {
        runCatching { arquivoService.registrarLog(usuario.prontuario, usuario.perfil.name, acao) }
    }

    companion object {
        const val ACAO_LOGIN = "LOGIN"
        const val ACAO_LOGOUT = "LOGOUT"
        const val ACAO_CADASTRO = "CADASTRO_LOCAL"
    }
}
