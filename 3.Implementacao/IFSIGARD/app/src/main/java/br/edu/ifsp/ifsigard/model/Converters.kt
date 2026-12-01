package br.edu.ifsp.ifsigard.model

import androidx.room3.ColumnTypeConverter
import java.time.LocalDate

/**
 * Conversores de tipo do Room (Room 3: @ColumnTypeConverter).
 *
 * - LocalDate <-> String ISO-8601 (yyyy-MM-dd): legível no Database Inspector e ordenável.
 * - Enums <-> String (enum.name): desserialização segura com entries.firstOrNull (Aula A12).
 */
class Converters {

    @ColumnTypeConverter
    fun dataParaTexto(data: LocalDate?): String? = data?.toString()

    @ColumnTypeConverter
    fun textoParaData(texto: String?): LocalDate? =
        texto?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it.trim()) }.getOrNull() }

    @ColumnTypeConverter
    fun perfilParaTexto(perfil: Perfil): String = perfil.name

    @ColumnTypeConverter
    fun textoParaPerfil(valor: String): Perfil =
        Perfil.entries.firstOrNull { it.name == valor } ?: Perfil.ALUNO

    @ColumnTypeConverter
    fun turnoParaTexto(turno: Turno): String = turno.name

    @ColumnTypeConverter
    fun textoParaTurno(valor: String): Turno =
        Turno.entries.firstOrNull { it.name == valor } ?: Turno.NOTURNO

    @ColumnTypeConverter
    fun statusParaTexto(status: StatusReposicao): String = status.name

    @ColumnTypeConverter
    fun textoParaStatus(valor: String): StatusReposicao =
        StatusReposicao.entries.firstOrNull { it.name == valor } ?: StatusReposicao.PENDENTE
}
