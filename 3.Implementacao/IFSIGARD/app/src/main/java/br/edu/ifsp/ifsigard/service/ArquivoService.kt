package br.edu.ifsp.ifsigard.service

import br.edu.ifsp.ifsigard.model.RelatorioConteudo
import br.edu.ifsp.ifsigard.model.RelatorioInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.LocalDateTime

/**
 * Persistência em arquivos no armazenamento interno privado (context.filesDir) — Aula A11.
 * - filesDir/aberturas.txt        : contador de aberturas do app
 * - filesDir/logs/acessos.txt     : log de auditoria (dataHora;prontuario;perfil;acao)
 * - filesDir/relatorios/<slug>.txt: relatórios exportados pela Coordenação
 *
 * Toda E/S roda em Dispatchers.IO e IOException é convertida em [FalhaArquivoException].
 */
class ArquivoService(private val diretorioBase: File) {

    private val arquivoAberturas: File get() = File(diretorioBase, ARQUIVO_ABERTURAS)
    private val pastaLogs: File get() = File(diretorioBase, PASTA_LOGS).apply { mkdirs() }
    private val arquivoLog: File get() = File(pastaLogs, ARQUIVO_LOG)
    private val pastaRelatorios: File get() = File(diretorioBase, PASTA_RELATORIOS).apply { mkdirs() }

    // ---------------------------------------------------------------- Aberturas
    suspend fun lerAberturas(): Int = withContext(Dispatchers.IO) {
        try {
            val arquivo = arquivoAberturas
            if (!arquivo.exists()) 0 else arquivo.readText().trim().toIntOrNull() ?: 0
        } catch (e: IOException) {
            0
        }
    }

    /** Incrementa e devolve o total de aberturas (chamado apenas quando savedInstanceState == null). */
    suspend fun registrarAbertura(): Int = withContext(Dispatchers.IO) {
        try {
            val atual = if (arquivoAberturas.exists()) {
                arquivoAberturas.readText().trim().toIntOrNull() ?: 0
            } else {
                0
            }
            val novo = atual + 1
            arquivoAberturas.writeText(novo.toString())
            novo
        } catch (e: IOException) {
            throw FalhaArquivoException(e)
        }
    }

    // ---------------------------------------------------------------- Log de auditoria
    suspend fun registrarLog(prontuario: Long, perfil: String, acao: String) = withContext(Dispatchers.IO) {
        try {
            val agora = LocalDateTime.now().withNano(0).toString()
            val linha = listOf(agora, prontuario.toString(), perfil, TextoUtils.campoCsv(acao)).joinToString(";")
            val arquivo = arquivoLog
            if (arquivo.exists() && arquivo.length() > 0) {
                arquivo.appendText("\n$linha")
            } else {
                arquivo.writeText(linha)
            }
        } catch (e: IOException) {
            throw FalhaArquivoException(e)
        }
    }

    /** Últimas [quantidade] linhas do log (mais recente primeiro). */
    suspend fun ultimosLogs(quantidade: Int = 5): List<String> = withContext(Dispatchers.IO) {
        try {
            val arquivo = arquivoLog
            if (!arquivo.exists()) emptyList()
            else arquivo.readLines().filter { it.isNotBlank() }.takeLast(quantidade).reversed()
        } catch (e: IOException) {
            emptyList()
        }
    }

    // ---------------------------------------------------------------- Relatórios
    /** Grava um relatório sanitizado em filesDir/relatorios e devolve o nome do arquivo. */
    suspend fun salvarRelatorio(titulo: String, cabecalho: List<String>, linhas: List<List<String>>): String =
        withContext(Dispatchers.IO) {
            try {
                val nome = TextoUtils.sanitizarNomeArquivo(titulo)
                val conteudo = buildString {
                    append(cabecalho.joinToString(";") { TextoUtils.campoCsv(it) })
                    linhas.forEach { linha ->
                        append("\n")
                        append(linha.joinToString(";") { TextoUtils.campoCsv(it) })
                    }
                }
                File(pastaRelatorios, nome).writeText(conteudo)
                nome
            } catch (e: IOException) {
                throw FalhaArquivoException(e)
            }
        }

    suspend fun listarRelatorios(): List<RelatorioInfo> = withContext(Dispatchers.IO) {
        pastaRelatorios
            .listFiles { arquivo -> arquivo.isFile && arquivo.name.endsWith(".txt") }
            ?.sortedByDescending { it.lastModified() }
            ?.map { RelatorioInfo(it.name, it.length(), it.lastModified()) }
            ?: emptyList()
    }

    suspend fun lerRelatorio(nome: String): RelatorioConteudo = withContext(Dispatchers.IO) {
        val arquivo = arquivoRelatorioSeguro(nome)
        try {
            if (!arquivo.exists()) {
                throw OperacaoNaoPermitidaException(MotivoErro.RELATORIO_NAO_ENCONTRADO)
            }
            val linhas = arquivo.readLines().filter { it.isNotBlank() }.map { it.split(";") }
            RelatorioConteudo(
                nome = arquivo.name,
                cabecalho = linhas.firstOrNull() ?: emptyList(),
                linhas = linhas.drop(1)
            )
        } catch (e: IOException) {
            throw FalhaArquivoException(e)
        }
    }

    suspend fun apagarRelatorio(nome: String): Boolean = withContext(Dispatchers.IO) {
        val arquivo = arquivoRelatorioSeguro(nome)
        arquivo.exists() && arquivo.delete()
    }

    /** Impede path traversal ("../") garantindo que o arquivo fique dentro de relatorios/. */
    private fun arquivoRelatorioSeguro(nome: String): File {
        val nomeLimpo = File(nome.trim()).name
        if (nomeLimpo.isBlank() || !nomeLimpo.endsWith(".txt")) {
            throw OperacaoNaoPermitidaException(MotivoErro.RELATORIO_NAO_ENCONTRADO)
        }
        return File(pastaRelatorios, nomeLimpo)
    }

    companion object {
        const val ARQUIVO_ABERTURAS = "aberturas.txt"
        const val PASTA_LOGS = "logs"
        const val ARQUIVO_LOG = "acessos.txt"
        const val PASTA_RELATORIOS = "relatorios"
    }
}
