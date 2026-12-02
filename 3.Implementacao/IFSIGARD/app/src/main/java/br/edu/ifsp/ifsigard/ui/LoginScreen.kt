package br.edu.ifsp.ifsigard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.edu.ifsp.ifsigard.R
import br.edu.ifsp.ifsigard.model.Perfil
import br.edu.ifsp.ifsigard.model.Turma
import br.edu.ifsp.ifsigard.model.Usuario
import br.edu.ifsp.ifsigard.service.CampoFormulario
import br.edu.ifsp.ifsigard.service.TextoUtils
import br.edu.ifsp.ifsigard.ui.components.rotuloPerfil
import br.edu.ifsp.ifsigard.ui.components.traduzirErro
import br.edu.ifsp.ifsigard.ui.components.traduzirSucesso
import br.edu.ifsp.ifsigard.ui.theme.IFSIGARDTheme
import br.edu.ifsp.ifsigard.viewmodel.AuthViewModel
import br.edu.ifsp.ifsigard.viewmodel.EstadoFormulario
import br.edu.ifsp.ifsigard.viewmodel.EstadoSessao

/**
 * UC01 — Fazer login (Componente Stateful conectado ao [AuthViewModel]).
 * Separa estado/efeitos do componente puramente visual [ConteudoLogin] (Aula A11, Slide 14).
 */
@Composable
fun LoginScreen(
    authViewModel: AuthViewModel,
    aoAutenticarComSucesso: (Usuario) -> Unit
) {
    val estadoSessao by authViewModel.estadoSessao.collectAsStateWithLifecycle()
    val estadoCadastro by authViewModel.estadoCadastro.collectAsStateWithLifecycle()
    val usuariosAtivos by authViewModel.usuariosAtivos.collectAsStateWithLifecycle()
    val turmas by authViewModel.turmas.collectAsStateWithLifecycle()
    val aberturas by authViewModel.aberturas.collectAsStateWithLifecycle()
    val ultimosAcessos by authViewModel.ultimosAcessos.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var identificador by rememberSaveable { mutableStateOf("") }
    var exibirModalCadastro by rememberSaveable { mutableStateOf(false) }

    val erroLogin = estadoSessao as? EstadoSessao.ErroLogin
    val mensagemErroLogin = erroLogin?.let { traduzirErro(it.motivo) }

    val erroCadastro = estadoCadastro as? EstadoFormulario.Erro
    val mensagemErroCadastro = erroCadastro?.let { traduzirErro(it.motivo) }

    val sucessoCadastro = estadoCadastro as? EstadoFormulario.Sucesso
    val mensagemSucessoCadastro = sucessoCadastro?.let { traduzirSucesso(it.tipo, it.detalhe) }

    LaunchedEffect(mensagemErroLogin) {
        if (mensagemErroLogin != null) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(mensagemErroLogin)
        }
    }

    LaunchedEffect(mensagemSucessoCadastro) {
        if (mensagemSucessoCadastro != null) {
            exibirModalCadastro = false
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(mensagemSucessoCadastro)
            authViewModel.resetarEstadoCadastro()
        }
    }

    ConteudoLogin(
        identificador = identificador,
        autenticando = estadoSessao is EstadoSessao.Autenticando,
        erroCampoIdentificador = if (erroLogin?.campo == CampoFormulario.IDENTIFICACAO_LOGIN) {
            mensagemErroLogin
        } else {
            null
        },
        aberturasApp = aberturas,
        usuariosAtivos = usuariosAtivos,
        ultimosAcessos = ultimosAcessos,
        snackbarHostState = snackbarHostState,
        aoAlterarIdentificador = { novoTexto ->
            identificador = novoTexto
            authViewModel.limparErroLogin()
        },
        aoClicarEntrar = {
            authViewModel.autenticar(identificador, aoAutenticarComSucesso)
        },
        aoSelecionarPerfilRapido = { usuario ->
            identificador = usuario.prontuario.toString()
            authViewModel.entrarComPerfilRapido(usuario, aoAutenticarComSucesso)
        },
        aoAbrirModalNovoUsuario = {
            authViewModel.resetarEstadoCadastro()
            exibirModalCadastro = true
        }
    )

    if (exibirModalCadastro) {
        DialogoNovoUsuarioLocal(
            turmas = turmas,
            salvando = estadoCadastro is EstadoFormulario.Salvando,
            campoComErro = erroCadastro?.campo,
            mensagemErro = mensagemErroCadastro,
            aoLimparErroCampo = { campo -> authViewModel.limparErroCadastro(campo) },
            aoConfirmarCadastro = { prontuario, nome, email, perfil, turmaCodigo ->
                authViewModel.cadastrarUsuarioLocal(
                    prontuarioTexto = prontuario,
                    nome = nome,
                    email = email,
                    perfil = perfil,
                    turmaCodigo = turmaCodigo,
                    aoConcluir = { usuario ->
                        exibirModalCadastro = false
                        aoAutenticarComSucesso(usuario)
                    }
                )
            },
            aoFechar = {
                exibirModalCadastro = false
                authViewModel.resetarEstadoCadastro()
            }
        )
    }
}

/**
 * UC01 — Componente Stateless da Tela de Login (habilita `@Preview` sem banco nem disco — Aula A11).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConteudoLogin(
    identificador: String,
    autenticando: Boolean,
    erroCampoIdentificador: String?,
    aberturasApp: Int,
    usuariosAtivos: List<Usuario>,
    ultimosAcessos: List<String>,
    snackbarHostState: SnackbarHostState,
    aoAlterarIdentificador: (String) -> Unit,
    aoClicarEntrar: () -> Unit,
    aoSelecionarPerfilRapido: (Usuario) -> Unit,
    aoAbrirModalNovoUsuario: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = stringResource(R.string.app_sigla_instituicao),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Banner Institucional + Contador de aberturas com <plurals> (Aulas A10 e A11)
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = stringResource(R.string.app_subtitulo),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val qtdAberturas = if (aberturasApp <= 0) 1 else aberturasApp
                    Text(
                        text = pluralStringResource(
                            R.plurals.aberturas_app,
                            qtdAberturas,
                            qtdAberturas
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // Card Principal de Login (Prontuário ou E-mail Institucional)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                        Text(
                            text = stringResource(R.string.login_titulo_card),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = stringResource(R.string.login_instrucao),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = identificador,
                        onValueChange = aoAlterarIdentificador,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (!autenticando) {
                                    aoClicarEntrar()
                                }
                            }
                        ),
                        label = { Text(stringResource(R.string.login_campo_identificador_label)) },
                        placeholder = { Text(stringResource(R.string.login_campo_identificador_placeholder)) },
                        isError = erroCampoIdentificador != null,
                        supportingText = {
                            if (erroCampoIdentificador != null) {
                                Text(text = erroCampoIdentificador)
                            }
                        }
                    )

                    Button(
                        onClick = aoClicarEntrar,
                        enabled = !autenticando,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (autenticando) {
                                stringResource(R.string.login_botao_autenticando)
                            } else {
                                stringResource(R.string.login_botao_entrar)
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = aoAbrirModalNovoUsuario,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                        Text(stringResource(R.string.login_botao_novo_usuario))
                    }
                }
            }

            // Seção de Seleção Rápida de Perfil para Demonstração (LazyRow de AssistChips)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.login_secao_perfis_rapidos),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.login_dica_perfis_rapidos),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    LazyRow(
                        contentPadding = PaddingValues(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = usuariosAtivos,
                            key = { it.prontuario }
                        ) { usuario ->
                            AssistChip(
                                onClick = { aoSelecionarPerfilRapido(usuario) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(
                                            R.string.login_chip_formato,
                                            rotuloPerfil(usuario.perfil),
                                            TextoUtils.primeiroNome(usuario.nome),
                                            usuario.prontuario.toString()
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Seção de Auditoria Recente em filesDir/logs/acessos.txt (Aula A11)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.login_secao_auditoria_recente),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    HorizontalDivider()
                    if (ultimosAcessos.isEmpty()) {
                        Text(
                            text = stringResource(R.string.login_auditoria_vazia),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        ultimosAcessos.forEach { linha ->
                            val partes = linha.split(";")
                            val textoFormatado = if (partes.size >= 4) {
                                "${partes[0]} • Pront. ${partes[1]} (${partes[2]}) • ${partes[3]}"
                            } else {
                                linha
                            }
                            Text(
                                text = textoFormatado,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Modal de Cadastro Local de Usuário (UC01 / TAP item 6 / [PREMISSA P02]).
 * Destaca individualmente o campo problemático em vermelho (Aula A12).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DialogoNovoUsuarioLocal(
    turmas: List<Turma>,
    salvando: Boolean,
    campoComErro: CampoFormulario?,
    mensagemErro: String?,
    aoLimparErroCampo: (CampoFormulario) -> Unit,
    aoConfirmarCadastro: (
        prontuario: String,
        nome: String,
        email: String,
        perfil: Perfil,
        turmaCodigo: Long?
    ) -> Unit,
    aoFechar: () -> Unit
) {
    var prontuario by rememberSaveable { mutableStateOf("") }
    var nome by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var perfilSelecionado by rememberSaveable { mutableStateOf(Perfil.DOCENTE) }
    var turmaSelecionada by rememberSaveable { mutableStateOf<Long?>(turmas.firstOrNull()?.codigo) }

    AlertDialog(
        onDismissRequest = aoFechar,
        title = {
            Text(text = stringResource(R.string.cadastro_usuario_titulo))
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.cadastro_usuario_subtitulo),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val erroProntuario = campoComErro == CampoFormulario.PRONTUARIO
                OutlinedTextField(
                    value = prontuario,
                    onValueChange = {
                        prontuario = it
                        aoLimparErroCampo(CampoFormulario.PRONTUARIO)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text(stringResource(R.string.cadastro_campo_prontuario_label)) },
                    placeholder = { Text(stringResource(R.string.cadastro_campo_prontuario_placeholder)) },
                    isError = erroProntuario,
                    supportingText = {
                        if (erroProntuario && mensagemErro != null) {
                            Text(mensagemErro)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                val erroNome = campoComErro == CampoFormulario.NOME
                OutlinedTextField(
                    value = nome,
                    onValueChange = {
                        nome = it
                        aoLimparErroCampo(CampoFormulario.NOME)
                    },
                    singleLine = true,
                    label = { Text(stringResource(R.string.cadastro_campo_nome_label)) },
                    placeholder = { Text(stringResource(R.string.cadastro_campo_nome_placeholder)) },
                    isError = erroNome,
                    supportingText = {
                        if (erroNome && mensagemErro != null) {
                            Text(mensagemErro)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                val erroEmail = campoComErro == CampoFormulario.EMAIL
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        aoLimparErroCampo(CampoFormulario.EMAIL)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    label = { Text(stringResource(R.string.cadastro_campo_email_label)) },
                    placeholder = { Text(stringResource(R.string.cadastro_campo_email_placeholder)) },
                    isError = erroEmail,
                    supportingText = {
                        if (erroEmail && mensagemErro != null) {
                            Text(mensagemErro)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = stringResource(R.string.cadastro_secao_perfil_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Perfil.entries.forEach { perfil ->
                        FilterChip(
                            selected = perfilSelecionado == perfil,
                            onClick = {
                                perfilSelecionado = perfil
                                if (perfil == Perfil.ALUNO && turmaSelecionada == null) {
                                    turmaSelecionada = turmas.firstOrNull()?.codigo
                                }
                            },
                            label = { Text(rotuloPerfil(perfil)) }
                        )
                    }
                }

                if (perfilSelecionado == Perfil.ALUNO) {
                    Text(
                        text = stringResource(R.string.cadastro_secao_turma_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        turmas.forEach { turma ->
                            FilterChip(
                                selected = turmaSelecionada == turma.codigo,
                                onClick = {
                                    turmaSelecionada = turma.codigo
                                    aoLimparErroCampo(CampoFormulario.TURMA)
                                },
                                label = { Text(turma.sigla) }
                            )
                        }
                    }
                    if (campoComErro == CampoFormulario.TURMA && mensagemErro != null) {
                        Text(
                            text = mensagemErro,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                if (campoComErro == null && mensagemErro != null) {
                    Text(
                        text = mensagemErro,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !salvando,
                onClick = {
                    aoConfirmarCadastro(
                        prontuario,
                        nome,
                        email,
                        perfilSelecionado,
                        if (perfilSelecionado == Perfil.ALUNO) turmaSelecionada else null
                    )
                }
            ) {
                Text(stringResource(R.string.cadastro_botao_salvar))
            }
        },
        dismissButton = {
            TextButton(onClick = aoFechar) {
                Text(stringResource(R.string.acao_cancelar))
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun PreviewConteudoLogin() {
    IFSIGARDTheme {
        ConteudoLogin(
            identificador = "301001",
            autenticando = false,
            erroCampoIdentificador = null,
            aberturasApp = 3,
            usuariosAtivos = listOf(
                Usuario(301001L, "Prof. Fábio de Paula Santos", "fabio.santos@ifsp.edu.br", true, Perfil.DOCENTE),
                Usuario(302001L, "Profa. Helena Martins", "helena.martins@ifsp.edu.br", true, Perfil.COORDENACAO),
                Usuario(303001L, "Carlos Eduardo Lima", "carlos.cae@ifsp.edu.br", true, Perfil.CAE),
                Usuario(2401001L, "João Pedro Freitas Farias", "joao.farias@aluno.ifsp.edu.br", true, Perfil.ALUNO, 1L)
            ),
            ultimosAcessos = listOf("2026-11-30T21:10:00;301001;DOCENTE;LOGIN"),
            snackbarHostState = remember { SnackbarHostState() },
            aoAlterarIdentificador = {},
            aoClicarEntrar = {},
            aoSelecionarPerfilRapido = {},
            aoAbrirModalNovoUsuario = {}
        )
    }
}

