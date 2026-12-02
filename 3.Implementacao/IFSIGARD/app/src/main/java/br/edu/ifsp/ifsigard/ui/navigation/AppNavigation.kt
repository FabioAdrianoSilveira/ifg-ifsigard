package br.edu.ifsp.ifsigard.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.edu.ifsp.ifsigard.model.Perfil
import br.edu.ifsp.ifsigard.ui.LoginScreen
import br.edu.ifsp.ifsigard.ui.PlanoReposicaoScreen
import br.edu.ifsp.ifsigard.ui.QuadroAusenciaScreen
import br.edu.ifsp.ifsigard.ui.RegistroAusenciaScreen
import br.edu.ifsp.ifsigard.ui.ValidacaoReposicaoScreen
import br.edu.ifsp.ifsigard.viewmodel.AuthViewModel
import br.edu.ifsp.ifsigard.viewmodel.AusenciaViewModel
import br.edu.ifsp.ifsigard.viewmodel.EstadoSessao

/**
 * Rotas de navegação entre as 5 telas oficiais do Modelo de Arquitetura (pkg 3.Arquitetura).
 */
object RotasApp {
    const val LOGIN = "login"
    const val QUADRO_AUSENCIAS = "quadro_ausencias"
    const val NOVA_AUSENCIA = "registro_ausencia"
    const val EDITAR_AUSENCIA = "registro_ausencia/{ausenciaCodigo}"
    const val PLANO_REPOSICAO = "plano_reposicao/{ausenciaCodigo}"
    const val VALIDACAO_COORDENACAO = "validacao_coordenacao?ausenciaCodigo={ausenciaCodigo}"

    fun rotaEditarAusencia(codigo: Long): String = "registro_ausencia/$codigo"
    fun rotaPlanoReposicao(codigo: Long): String = "plano_reposicao/$codigo"
    fun rotaValidacaoCoordenacao(codigo: Long? = null): String =
        if (codigo == null) "validacao_coordenacao" else "validacao_coordenacao?ausenciaCodigo=$codigo"
}

@Composable
fun AppNavigation(
    authViewModel: AuthViewModel,
    ausenciaViewModel: AusenciaViewModel
) {
    val navController = rememberNavController()
    val estadoSessao by authViewModel.estadoSessao.collectAsStateWithLifecycle()
    val usuarioLogado = (estadoSessao as? EstadoSessao.Logado)?.usuario

    NavHost(
        navController = navController,
        startDestination = RotasApp.LOGIN
    ) {
        // UC01 — Fazer login
        composable(route = RotasApp.LOGIN) {
            LoginScreen(
                authViewModel = authViewModel,
                aoAutenticarComSucesso = { usuario ->
                    ausenciaViewModel.configurarFiltroInicialUsuario(usuario)
                    navController.navigate(RotasApp.QUADRO_AUSENCIAS) {
                        popUpTo(RotasApp.LOGIN) { inclusive = true }
                    }
                }
            )
        }

        // UC02 — Consultar ausências
        composable(route = RotasApp.QUADRO_AUSENCIAS) {
            val usuario = usuarioLogado
            if (usuario == null) {
                RedirecionarParaLogin(navController)
            } else {
                QuadroAusenciaScreen(
                    usuarioLogado = usuario,
                    ausenciaViewModel = ausenciaViewModel,
                    aoAbrirNovaAusencia = {
                        ausenciaViewModel.resetarEstadoFormulario()
                        navController.navigate(RotasApp.NOVA_AUSENCIA)
                    },
                    aoEditarAusencia = { codigo ->
                        ausenciaViewModel.resetarEstadoFormulario()
                        navController.navigate(RotasApp.rotaEditarAusencia(codigo))
                    },
                    aoGerenciarPlano = { codigo ->
                        ausenciaViewModel.resetarEstadoFormulario()
                        navController.navigate(RotasApp.rotaPlanoReposicao(codigo))
                    },
                    aoAbrirPainelCoordenacao = { codigo ->
                        ausenciaViewModel.resetarEstadoFormulario()
                        navController.navigate(RotasApp.rotaValidacaoCoordenacao(codigo))
                    },
                    aoDeslogar = {
                        authViewModel.deslogar {
                            ausenciaViewModel.limparFiltros()
                            navController.navigate(RotasApp.LOGIN) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }
                )
            }
        }

        // UC03 — Manter registros de ausência (Novo cadastro + <<include>> UC04)
        composable(route = RotasApp.NOVA_AUSENCIA) {
            val usuario = usuarioLogado
            when {
                usuario == null -> RedirecionarParaLogin(navController)
                usuario.perfil != Perfil.DOCENTE -> RedirecionarParaQuadro(navController)
                else -> RegistroAusenciaScreen(
                    usuarioLogado = usuario,
                    ausenciaCodigoEdicao = null,
                    ausenciaViewModel = ausenciaViewModel,
                    aoVoltar = { navController.popBackStack() }
                )
            }
        }

        // UC03 — Manter registros de ausência (Edição)
        composable(
            route = RotasApp.EDITAR_AUSENCIA,
            arguments = listOf(navArgument("ausenciaCodigo") { type = NavType.LongType })
        ) { backStackEntry ->
            val usuario = usuarioLogado
            val codigo = backStackEntry.arguments?.getLong("ausenciaCodigo")
            when {
                usuario == null -> RedirecionarParaLogin(navController)
                usuario.perfil != Perfil.DOCENTE || codigo == null -> RedirecionarParaQuadro(navController)
                else -> RegistroAusenciaScreen(
                    usuarioLogado = usuario,
                    ausenciaCodigoEdicao = codigo,
                    ausenciaViewModel = ausenciaViewModel,
                    aoVoltar = { navController.popBackStack() }
                )
            }
        }

        // UC04 — Manter plano de reposição
        composable(
            route = RotasApp.PLANO_REPOSICAO,
            arguments = listOf(navArgument("ausenciaCodigo") { type = NavType.LongType })
        ) { backStackEntry ->
            val usuario = usuarioLogado
            val codigo = backStackEntry.arguments?.getLong("ausenciaCodigo")
            when {
                usuario == null -> RedirecionarParaLogin(navController)
                usuario.perfil != Perfil.DOCENTE || codigo == null -> RedirecionarParaQuadro(navController)
                else -> PlanoReposicaoScreen(
                    usuarioLogado = usuario,
                    ausenciaCodigo = codigo,
                    ausenciaViewModel = ausenciaViewModel,
                    aoVoltar = { navController.popBackStack() }
                )
            }
        }

        // UC05 — Validar plano de reposição (Coordenação de Curso)
        composable(
            route = RotasApp.VALIDACAO_COORDENACAO,
            arguments = listOf(
                navArgument("ausenciaCodigo") {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            )
        ) { backStackEntry ->
            val usuario = usuarioLogado
            val codigoArg = backStackEntry.arguments?.getLong("ausenciaCodigo") ?: -1L
            val codigoInicial = codigoArg.takeIf { it > 0L }
            when {
                usuario == null -> RedirecionarParaLogin(navController)
                usuario.perfil != Perfil.COORDENACAO -> RedirecionarParaQuadro(navController)
                else -> ValidacaoReposicaoScreen(
                    usuarioLogado = usuario,
                    ausenciaCodigoInicial = codigoInicial,
                    ausenciaViewModel = ausenciaViewModel,
                    aoVoltar = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun RedirecionarParaLogin(navController: NavHostController) {
    LaunchedEffect(Unit) {
        navController.navigate(RotasApp.LOGIN) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }
}

@Composable
private fun RedirecionarParaQuadro(navController: NavHostController) {
    LaunchedEffect(Unit) {
        navController.navigate(RotasApp.QUADRO_AUSENCIAS) {
            popUpTo(RotasApp.QUADRO_AUSENCIAS) { inclusive = true }
            launchSingleTop = true
        }
    }
}

