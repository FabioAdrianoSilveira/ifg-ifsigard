package com.example.ifgcode.service

import com.example.ifgcode.dao.AusenciaDao
import com.example.ifgcode.dao.entity.AusenciaEntity
import com.example.ifgcode.dao.PlanoReposicaoDao
import com.example.ifgcode.dao.entity.PlanoReposicaoEntity
import com.example.ifgcode.model.CampoFormulario
import com.example.ifgcode.model.Perfil
import com.example.ifgcode.model.PlanoReposicao
import com.example.ifgcode.model.StatusReposicao
import com.example.ifgcode.model.Usuario
import java.time.LocalDate
import java.time.format.DateTimeParseException

class AusenciaService(
    private val ausenciaDao: AusenciaDao,
    private val planoReposicaoDao: PlanoReposicaoDao
) {

    suspend fun autenticarPorProntuario(prontuarioTexto: String): Usuario {
        val limpo = prontuarioTexto.trim()
        if (limpo.isBlank()) {
            throw ValidacaoDominioException(
                CampoFormulario.PRONTUARIO,
                "Informe o prontuário para acessar o sistema."
            )
        }
        val prontuario = limpo.toLongOrNull()
            ?: throw ValidacaoDominioException(
                CampoFormulario.PRONTUARIO,
                "O prontuário deve conter apenas números."
            )
        require(prontuario > 0L) { "O prontuário deve ser maior que zero." }

        return ausenciaDao.buscarUsuarioPorProntuario(prontuario)
            ?: throw ValidacaoDominioException(
                CampoFormulario.PRONTUARIO,
                "Nenhum usuário ativo encontrado com o prontuário $prontuario."
            )
    }

    suspend fun registrarAusenciaComPlanoObrigatorio(
        usuarioLogado: Usuario,
        disciplinaCodigo: Long?,
        dataAusenciaTexto: String,
        motivoTexto: String,
        dataPrevistaTexto: String,
        salaTexto: String,
        observacoesTexto: String
    ): Long {
        if (usuarioLogado.perfil != Perfil.DOCENTE && usuarioLogado.perfil != Perfil.COORDENACAO) {
            throw ValidacaoDominioException(
                CampoFormulario.PERMISSAO,
                "Apenas Docentes ou Coordenação podem registrar ausências."
            )
        }

        val codDisciplina = disciplinaCodigo
            ?: throw ValidacaoDominioException(
                CampoFormulario.DISCIPLINA,
                "Selecione uma disciplina."
            )

        val disciplinaEntity = ausenciaDao.buscarDisciplinaEntityPorCodigo(codDisciplina)
            ?: throw ValidacaoDominioException(
                CampoFormulario.DISCIPLINA,
                "Disciplina selecionada não foi encontrada."
            )

        val dataAusencia = parseDataObrigatoria(
            texto = dataAusenciaTexto,
            campo = CampoFormulario.DATA_AUSENCIA,
            rotulo = "data da ausência"
        )

        val motivoLimpo = motivoTexto.trim().replace(Regex("\\s+"), " ")
        if (motivoLimpo.length < 4) {
            throw ValidacaoDominioException(
                CampoFormulario.MOTIVO,
                "Informe um motivo válido (pelo menos 4 caracteres)."
            )
        }

        val dataPrevista = parseDataOpcional(
            texto = dataPrevistaTexto,
            campo = CampoFormulario.DATA_PREVISAO
        )
        if (dataPrevista != null && dataPrevista.isBefore(dataAusencia)) {
            throw ValidacaoDominioException(
                CampoFormulario.DATA_PREVISAO,
                "A data prevista da reposição não pode ser anterior à data da ausência."
            )
        }

        val docenteResponsavel = if (usuarioLogado.perfil == Perfil.DOCENTE) {
            usuarioLogado.prontuario
        } else {
            disciplinaEntity.docenteProntuario
        }

        val ausenciaId = ausenciaDao.inserirAusencia(
            AusenciaEntity(
                dataAusencia = dataAusencia,
                motivo = motivoLimpo,
                dataRegistro = LocalDate.now(),
                disciplinaCodigo = disciplinaEntity.codigo,
                docenteProntuario = docenteResponsavel
            )
        )

        val statusInicial = if (dataPrevista != null) {
            StatusReposicao.AGENDADA
        } else {
            StatusReposicao.PENDENTE
        }

        planoReposicaoDao.inserir(
            PlanoReposicaoEntity(
                dataPrevista = dataPrevista,
                sala = salaTexto.trim(),
                observacoes = observacoesTexto.trim().ifBlank {
                    "Plano de reposição criado automaticamente junto ao registro da ausência."
                },
                status = statusInicial,
                ausenciaCodigo = ausenciaId
            )
        )

        return ausenciaId
    }

    suspend fun atualizarPlanoReposicao(
        usuarioLogado: Usuario,
        plano: PlanoReposicao,
        dataPrevistaTexto: String,
        salaTexto: String,
        observacoesTexto: String,
        novoStatus: StatusReposicao
    ) {
        val ausencia = plano.ausencia
        val podeEditar = when (usuarioLogado.perfil) {
            Perfil.COORDENACAO -> true
            Perfil.DOCENTE -> usuarioLogado.prontuario == ausencia.docente.prontuario
            Perfil.CAE, Perfil.ALUNO -> false
        }

        if (!podeEditar) {
            throw ValidacaoDominioException(
                CampoFormulario.PERMISSAO,
                "Você não tem permissão para alterar este plano de reposição."
            )
        }

        val dataPrevista = parseDataOpcional(
            texto = dataPrevistaTexto,
            campo = CampoFormulario.DATA_PREVISAO
        )
        if (dataPrevista != null && dataPrevista.isBefore(ausencia.dataAusencia)) {
            throw ValidacaoDominioException(
                CampoFormulario.DATA_PREVISAO,
                "A data da reposição não pode ser anterior à data da ausência."
            )
        }

        if ((novoStatus == StatusReposicao.AGENDADA || novoStatus == StatusReposicao.CONCLUIDA) &&
            dataPrevista == null
        ) {
            throw ValidacaoDominioException(
                CampoFormulario.DATA_PREVISAO,
                "Informe a data prevista para marcar o plano como ${novoStatus.rotulo}."
            )
        }

        val entidadeAtual = planoReposicaoDao.buscarEntidadePorAusencia(ausencia.codigo)
            ?: throw ValidacaoDominioException(
                CampoFormulario.OBSERVACOES,
                "Plano de reposição não encontrado para a ausência #${ausencia.codigo}."
            )

        val obsLimpa = observacoesTexto.trim()
        val observacoesFinais = if (
            usuarioLogado.perfil == Perfil.COORDENACAO &&
            usuarioLogado.prontuario != ausencia.docente.prontuario &&
            obsLimpa.isNotBlank() &&
            !obsLimpa.startsWith("[Coordenação]", ignoreCase = true)
        ) {
            "[Coordenação] $obsLimpa"
        } else {
            obsLimpa
        }

        planoReposicaoDao.atualizar(
            entidadeAtual.copy(
                dataPrevista = dataPrevista,
                sala = salaTexto.trim(),
                observacoes = observacoesFinais,
                status = novoStatus
            )
        )
    }

    suspend fun cancelarAusencia(usuarioLogado: Usuario, plano: PlanoReposicao) {
        val ausencia = plano.ausencia
        val podeCancelar = usuarioLogado.perfil == Perfil.COORDENACAO ||
                (usuarioLogado.perfil == Perfil.DOCENTE && usuarioLogado.prontuario == ausencia.docente.prontuario)

        if (!podeCancelar) {
            throw ValidacaoDominioException(
                CampoFormulario.PERMISSAO,
                "Sem permissão para cancelar esta ausência."
            )
        }

        val entidadeAtual = planoReposicaoDao.buscarEntidadePorAusencia(ausencia.codigo) ?: return
        planoReposicaoDao.atualizar(
            entidadeAtual.copy(
                status = StatusReposicao.CANCELADA,
                observacoes = if (entidadeAtual.observacoes.isBlank()) {
                    "Ausência cancelada."
                } else {
                    "${entidadeAtual.observacoes} (Ausência cancelada)"
                }
            )
        )
    }

    fun filtrarPlanos(
        planos: List<PlanoReposicao>,
        filtro: FiltroAusencias
    ): List<PlanoReposicao> {
        val termoData = filtro.buscaData.trim()
        return planos.filter { plano ->
            val ausencia = plano.ausencia
            val disciplina = ausencia.disciplina
            val turma = disciplina.turma

            val bateStatus = filtro.status == null || plano.status == filtro.status
            val bateTurma = filtro.turmaSigla == null ||
                    turma.sigla.equals(filtro.turmaSigla, ignoreCase = true)
            val bateDisciplina = filtro.disciplinaSigla == null ||
                    disciplina.sigla.equals(filtro.disciplinaSigla, ignoreCase = true)
            val bateData = termoData.isEmpty() ||
                    ausencia.dataAusencia.toString().contains(termoData, ignoreCase = true) ||
                    (plano.dataPrevista?.toString()?.contains(termoData, ignoreCase = true) == true)

            bateStatus && bateTurma && bateDisciplina && bateData
        }
    }

    private fun parseDataObrigatoria(
        texto: String,
        campo: CampoFormulario,
        rotulo: String
    ): LocalDate {
        val limpo = texto.trim()
        if (limpo.isEmpty()) {
            throw ValidacaoDominioException(campo, "Informe a $rotulo no formato AAAA-MM-DD.")
        }
        return try {
            LocalDate.parse(limpo)
        } catch (e: DateTimeParseException) {
            throw ValidacaoDominioException(
                campo,
                "Data inválida em $rotulo. Use o formato AAAA-MM-DD (ex.: 2026-12-10)."
            )
        }
    }

    private fun parseDataOpcional(texto: String, campo: CampoFormulario): LocalDate? {
        val limpo = texto.trim()
        if (limpo.isEmpty()) return null
        return try {
            LocalDate.parse(limpo)
        } catch (e: DateTimeParseException) {
            throw ValidacaoDominioException(
                campo,
                "Data inválida. Use o formato AAAA-MM-DD ou deixe em branco."
            )
        }
    }
}