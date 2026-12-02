package com.example.ifgcode.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ifgcode.R
import com.example.ifgcode.viewmodel.DadosQuadro
import com.example.ifgcode.viewmodel.EstadoUiPrincipal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    estadoUi: EstadoUiPrincipal,
    dadosQuadro: DadosQuadro,
    snackbarHostState: SnackbarHostState,
    onEntrar: (String) -> Unit
) {
    var prontuarioTexto by rememberSaveable { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.app_name)) })
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.titulo_login),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.instrucao_login),
                style = MaterialTheme.typography.bodyMedium
            )

            OutlinedTextField(
                value = prontuarioTexto,
                onValueChange = { prontuarioTexto = it },
                label = { Text(stringResource(R.string.rotulo_prontuario)) },
                singleLine = true,
                isError = estadoUi.erroLogin != null,
                supportingText = {
                    estadoUi.erroLogin?.let { Text(it) }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onEntrar(prontuarioTexto) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.botao_entrar))
            }

            if (dadosQuadro.usuarios.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.acesso_rapido),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                dadosQuadro.usuarios.forEach { user ->
                    OutlinedButton(
                        onClick = {
                            prontuarioTexto = user.prontuario.toString()
                            onEntrar(user.prontuario.toString())
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${user.perfil.rotulo}: ${user.nome} (${user.prontuario})")
                    }
                }
            }
        }
    }
}