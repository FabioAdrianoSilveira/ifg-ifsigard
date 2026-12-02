package br.edu.ifsp.ifsigard.service

import java.text.Normalizer
import java.time.LocalDate

/**
 * Funções puras de manipulação de Strings (Aulas A10 e A11).
 * Sem dependência do Android: testáveis com JUnit puro.
 */
object TextoUtils {

    private const val TAMANHO_PREVIA = 60
    private val REGEX_EMAIL = Regex("^[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}$")
    private val REGEX_HORARIO = Regex("^\\[(.+?)]\\s*(.*)$")

    /** E-mail institucional: trim + lowercase. */
    fun normalizarEmail(email: String): String = email.trim().lowercase()

    /** Valida formato de e-mail e domínio institucional (.edu.br). */
    fun emailInstitucionalValido(email: String): Boolean {
        val normalizado = normalizarEmail(email)
        return normalizado.isNotEmpty() &&
            REGEX_EMAIL.matches(normalizado) &&
            normalizado.endsWith(".edu.br", ignoreCase = true)
    }

    /** Sala/modalidade padronizada: "lab 03 " -> "LAB 03" (espaços internos múltiplos colapsados). */
    fun normalizarSala(sala: String): String =
        sala.trim().uppercase().split(" ").filter { it.isNotBlank() }.joinToString(" ")

    /** Remove tudo que não for dígito: "301.001" -> 301001; retorna null se vazio/inválido. */
    fun extrairProntuario(texto: String): Long? =
        texto.trim().replace(Regex("[^0-9]"), "").takeIf { it.isNotEmpty() }?.toLongOrNull()

    /** Primeiro nome para saudação: "  João Pedro Freitas " -> "João". */
    fun primeiroNome(nome: String): String =
        nome.trim().split(" ").firstOrNull { it.isNotBlank() } ?: ""

    /** Iniciais para o avatar: "Prof. João Pedro Freitas" -> "JF" (ignora títulos acadêmicos). */
    fun iniciais(nome: String): String {
        val titulos = setOf("prof.", "profa.", "dr.", "dra.", "me.", "ms.")
        val todasPartes = nome.trim().split(" ").filter { it.isNotBlank() }
        val partes = todasPartes.filterNot { it.lowercase() in titulos }.ifEmpty { todasPartes }
        return when {
            partes.isEmpty() -> "?"
            partes.size == 1 -> partes.first().take(2).uppercase()
            else -> "${partes.first().first()}${partes.last().first()}".uppercase()
        }
    }

    /** Prévia de textos longos nos cards, verificando length antes de cortar. */
    fun truncar(texto: String, limite: Int = TAMANHO_PREVIA): String {
        val limpo = texto.trim()
        return if (limpo.length > limite) "${limpo.take(limite).trimEnd()}…" else limpo
    }

    /** Código de ausência com zeros à esquerda: 7 -> "0007". */
    fun formatarCodigo(codigo: Long): String = codigo.toString().padStart(4, '0')

    /** Prontuário com 7 dígitos: 301001 -> "0301001". */
    fun formatarProntuario(prontuario: Long): String = prontuario.toString().padStart(7, '0')

    /** LocalDate -> "dd/MM/yyyy" usando padStart (sem DateTimeFormatter, para fins didáticos). */
    fun formatarData(data: LocalDate?): String {
        if (data == null) return ""
        val dia = data.dayOfMonth.toString().padStart(2, '0')
        val mes = data.monthValue.toString().padStart(2, '0')
        return "$dia/$mes/${data.year}"
    }

    /**
     * Converte "dd/MM/yyyy" (ou só dígitos "ddMMyyyy") em LocalDate com segurança.
     * Retorna null para formatos inválidos ou datas inexistentes (ex.: 31/02/2026, 99/99/2026).
     */
    fun parseData(texto: String): LocalDate? {
        val limpo = texto.trim()
        if (limpo.isEmpty()) return null
        val partes = if (limpo.contains("/")) {
            limpo.split("/")
        } else {
            val digitos = limpo.replace(Regex("[^0-9]"), "")
            if (digitos.length != 8) return null
            listOf(digitos.substring(0, 2), digitos.substring(2, 4), digitos.substring(4, 8))
        }
        if (partes.size != 3) return null
        val dia = partes.getOrNull(0)?.trim()?.toIntOrNull() ?: return null
        val mes = partes.getOrNull(1)?.trim()?.toIntOrNull() ?: return null
        val ano = partes.getOrNull(2)?.trim()?.takeIf { it.length == 4 }?.toIntOrNull() ?: return null
        return runCatching { LocalDate.of(ano, mes, dia) }.getOrNull()
    }

    /** Busca textual sem diferenciar maiúsculas/minúsculas e acentos ("matematica" acha "Matemática"). */
    fun contemTermo(texto: String?, termo: String): Boolean {
        val termoLimpo = removerAcentos(termo.trim())
        if (termoLimpo.isEmpty()) return true
        return removerAcentos(texto.orEmpty()).contains(termoLimpo, ignoreCase = true)
    }

    fun removerAcentos(texto: String): String =
        Normalizer.normalize(texto, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

    /** Sanitização de nome de arquivo (Aula A11, Slide 15). */
    fun sanitizarNomeArquivo(titulo: String, extensao: String = ".txt"): String {
        val semAcento = removerAcentos(titulo.trim())
        val slug = semAcento.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        return slug.ifBlank { "relatorio_ifsigard" } + extensao
    }

    /** Evita quebrar o CSV ";" de relatórios: troca ";" e quebras de linha por vírgula/espaço. */
    fun campoCsv(valor: String): String =
        valor.replace(";", ",").replace("\n", " ").replace("\r", " ").trim()

    /** Compõe o motivo padronizado com horário/aulas afetadas: "[19h00-22h30] Congresso". */
    fun comporMotivo(horario: String, motivo: String): String {
        val h = horario.trim()
        val m = motivo.trim()
        return if (h.isBlank()) m else "[$h] $m"
    }

    /** Separa "[19h00-22h30] Congresso" em ("19h00-22h30", "Congresso"). */
    fun separarMotivo(motivoCompleto: String): Pair<String, String> {
        val resultado = REGEX_HORARIO.find(motivoCompleto.trim())
        return if (resultado != null) {
            resultado.groupValues[1].trim() to resultado.groupValues[2].trim()
        } else {
            "" to motivoCompleto.trim()
        }
    }
}
