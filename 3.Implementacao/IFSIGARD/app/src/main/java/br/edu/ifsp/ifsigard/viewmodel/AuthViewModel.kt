package br.edu.ifsp.ifsigard.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import br.edu.ifsp.ifsigard.model.Perfil
import br.edu.ifsp.ifsigard.model.Turma
import br.edu.ifsp.ifsigard.model.Usuario
import br.edu.ifsp.ifsigard.service.AuthService
import br.edu.ifsp.ifsigard.service.CampoFormulario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel de Autenticação e Sessão (UC01).
 * Gerencia login por prontuário/e-mail, seleção rápida de perfil, cadastro local de usuário
 * e contador de aberturas do aplicativo em filesDir/aberturas.txt (Aula A11).
 */
class AuthViewModel(
    private val authService: AuthService
) : ViewModel() {

    private val _estadoSessao = MutableStateFlow<EstadoSessao>(EstadoSessao.Deslogado)
    val estadoSessao: StateFlow<EstadoSessao> = _estadoSessao.asStateFlow()

    private val _estadoCadastro = MutableStateFlow<EstadoFormulario>(EstadoFormulario.Inicial)
    val estadoCadastro: StateFlow<EstadoFormulario> = _estadoCadastro.asStateFlow()

    private val _ultimosAcessos = MutableStateFlow<List<String>>(emptyList())
    val ultimosAcessos: StateFlow<List<String>> = _ultimosAcessos.asStateFlow()

    val aberturas: StateFlow<Int> = authService.aberturas

    val usuariosAtivos: StateFlow<List<Usuario>> = authService.observarUsuariosAtivos()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val turmas: StateFlow<List<Turma>> = authService.observarTurmas()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private var aberturasInicializadas = false

    init {
        viewModelScope.launch {
            atualizarUltimosAcessos()
        }
    }

    /**
     * Inicializa o contador de aberturas de forma única por ciclo do ViewModel,
     * evitando condição de corrida entre leitura inicial e incremento (Aula A11, Slide 18).
     */
    fun inicializarAbertura(ehNovaAbertura: Boolean) {
        if (aberturasInicializadas) return
        aberturasInicializadas = true
        viewModelScope.launch {
            runCatching {
                if (ehNovaAbertura) {
                    authService.registrarAbertura()
                } else {
                    authService.carregarAberturas()
                }
            }
        }
    }

    /** Autentica usuário por prontuário ou e-mail institucional com runCatching (Aula A12). */
    fun autenticar(identificador: String, aoLogar: (Usuario) -> Unit = {}) {
        _estadoSessao.value = EstadoSessao.Autenticando
        viewModelScope.launch {
            runCatching {
                authService.autenticar(identificador)
            }.onSuccess { usuario ->
                _estadoSessao.value = EstadoSessao.Logado(usuario)
                atualizarUltimosAcessos()
                aoLogar(usuario)
            }.onFailure { erro ->
                if (erro.ehErroInesperado()) {
                    Log.e(TAG, "Falha inesperada ao autenticar usuário", erro)
                }
                val (campo, motivo) = erro.extrairCampoEMotivo()
                _estadoSessao.value = EstadoSessao.ErroLogin(campo, motivo)
            }
        }
    }

    /** Seleção rápida de perfil ativo pré-populado para demonstração em sala. */
    fun entrarComPerfilRapido(usuario: Usuario, aoLogar: (Usuario) -> Unit = {}) {
        autenticar(usuario.prontuario.toString(), aoLogar)
    }

    /** Cadastra um novo usuário local no Room e já autentica na sessão ([PREMISSA P02]). */
    fun cadastrarUsuarioLocal(
        prontuarioTexto: String,
        nome: String,
        email: String,
        perfil: Perfil,
        turmaCodigo: Long?,
        aoConcluir: (Usuario) -> Unit = {}
    ) {
        _estadoCadastro.value = EstadoFormulario.Salvando
        viewModelScope.launch {
            runCatching {
                authService.cadastrarUsuario(
                    prontuarioTexto = prontuarioTexto,
                    nome = nome,
                    email = email,
                    perfil = perfil,
                    turmaCodigo = turmaCodigo
                )
            }.onSuccess { novoUsuario ->
                _estadoCadastro.value = EstadoFormulario.Sucesso(
                    tipo = TipoFeedbackSucesso.USUARIO_CADASTRADO,
                    detalhe = novoUsuario.nome
                )
                _estadoSessao.value = EstadoSessao.Logado(novoUsuario)
                atualizarUltimosAcessos()
                aoConcluir(novoUsuario)
            }.onFailure { erro ->
                if (erro.ehErroInesperado()) {
                    Log.e(TAG, "Falha inesperada no cadastro local de usuário", erro)
                }
                val (campo, motivo) = erro.extrairCampoEMotivo()
                _estadoCadastro.value = EstadoFormulario.Erro(campo, motivo)
            }
        }
    }

    /** Limpa o erro do campo de login imediatamente ao digitar (Aula A12, Slide 21). */
    fun limparErroLogin() {
        if (_estadoSessao.value is EstadoSessao.ErroLogin) {
            _estadoSessao.value = EstadoSessao.Deslogado
        }
    }

    /** Limpa o erro de um campo específico do modal de cadastro ao editar seu valor. */
    fun limparErroCadastro(campoEditado: CampoFormulario? = null) {
        val atual = _estadoCadastro.value
        if (atual is EstadoFormulario.Erro && (campoEditado == null || atual.campo == campoEditado)) {
            _estadoCadastro.value = EstadoFormulario.Inicial
        }
    }

    fun resetarEstadoCadastro() {
        _estadoCadastro.value = EstadoFormulario.Inicial
    }

    fun deslogar(aoDeslogar: () -> Unit = {}) {
        val atual = (_estadoSessao.value as? EstadoSessao.Logado)?.usuario
        _estadoSessao.value = EstadoSessao.Deslogado
        viewModelScope.launch {
            if (atual != null) {
                runCatching { authService.registrarLogout(atual) }
                atualizarUltimosAcessos()
            }
            aoDeslogar()
        }
    }

    fun atualizarUltimosAcessos() {
        viewModelScope.launch {
            _ultimosAcessos.value = runCatching { authService.ultimosAcessos() }.getOrDefault(emptyList())
        }
    }

    companion object {
        private const val TAG = "AuthViewModel"

        fun factory(authService: AuthService): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AuthViewModel(authService)
            }
        }
    }
}

