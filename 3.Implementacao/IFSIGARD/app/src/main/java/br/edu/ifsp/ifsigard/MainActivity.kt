package br.edu.ifsp.ifsigard

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import br.edu.ifsp.ifsigard.dao.AppDatabase
import br.edu.ifsp.ifsigard.dao.SeedInicial
import br.edu.ifsp.ifsigard.service.ArquivoService
import br.edu.ifsp.ifsigard.service.AusenciaService
import br.edu.ifsp.ifsigard.service.AuthService
import br.edu.ifsp.ifsigard.ui.navigation.AppNavigation
import br.edu.ifsp.ifsigard.ui.theme.IFSIGARDTheme
import br.edu.ifsp.ifsigard.viewmodel.AusenciaViewModel
import br.edu.ifsp.ifsigard.viewmodel.AuthViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Ponto de entrada do aplicativo IFG - IFSIGARD.
 * - Inicializa o banco Singleton `ifsigard-db` e executa o [SeedInicial] em Dispatchers.IO.
 * - Incrementa o contador em `filesDir/aberturas.txt` SOMENTE quando `savedInstanceState == null`
 *   (girar a tela não soma nova abertura — Aula A11, Slide 18).
 * - Instancia os ViewModels com `viewModelFactory` (Aula A13, Slide 19).
 */
class MainActivity : ComponentActivity() {

    private val database: AppDatabase by lazy {
        AppDatabase.getDatabase(applicationContext)
    }

    private val arquivoService: ArquivoService by lazy {
        ArquivoService(applicationContext.filesDir)
    }

    private val authService: AuthService by lazy {
        AuthService(
            usuarioDao = database.usuarioDao(),
            turmaDao = database.turmaDao(),
            arquivoService = arquivoService
        )
    }

    private val ausenciaService: AusenciaService by lazy {
        AusenciaService(
            ausenciaDao = database.ausenciaDao(),
            planoDao = database.planoReposicaoDao(),
            disciplinaDao = database.disciplinaDao(),
            turmaDao = database.turmaDao(),
            arquivoService = arquivoService
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val ehNovaAbertura = savedInstanceState == null
        lifecycleScope.launch(Dispatchers.IO) {
            SeedInicial.popularSeNecessario(database)
        }

        setContent {
            IFSIGARDTheme {
                val authViewModel: AuthViewModel = viewModel(
                    factory = AuthViewModel.factory(authService)
                )
                val ausenciaViewModel: AusenciaViewModel = viewModel(
                    factory = AusenciaViewModel.factory(ausenciaService)
                )

                LaunchedEffect(Unit) {
                    authViewModel.inicializarAbertura(ehNovaAbertura = ehNovaAbertura)
                }

                AppNavigation(
                    authViewModel = authViewModel,
                    ausenciaViewModel = ausenciaViewModel
                )
            }
        }
    }
}

