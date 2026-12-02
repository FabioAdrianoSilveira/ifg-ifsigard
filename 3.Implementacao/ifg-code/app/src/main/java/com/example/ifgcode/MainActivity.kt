package com.example.ifgcode

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ifgcode.dao.PopulateDatabase
import com.example.ifgcode.service.AusenciaService
import com.example.ifgcode.ui.IfsigardAppRoot
import com.example.ifgcode.viewmodel.AusenciaViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val contexto = LocalContext.current
            val ausenciaViewModel: AusenciaViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        val banco = PopulateDatabase.getDatabase(contexto)
                        val servico = AusenciaService(
                            ausenciaDao = banco.ausenciaDao(),
                            planoReposicaoDao = banco.planoReposicaoDao()
                        )
                        AusenciaViewModel(
                            service = servico,
                            ausenciaDao = banco.ausenciaDao(),
                            planoReposicaoDao = banco.planoReposicaoDao()
                        )
                    }
                }
            )

            IfsigardAppRoot(viewModel = ausenciaViewModel)
        }
    }
}
