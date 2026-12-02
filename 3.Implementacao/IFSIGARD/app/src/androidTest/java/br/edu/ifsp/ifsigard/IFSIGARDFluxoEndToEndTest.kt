package br.edu.ifsp.ifsigard

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Testes instrumentados ponta a ponta (Compose UI + Room 3 + filesDir) executados no emulador Android.
 * Validam os fluxos oficiais UC01 (Login), UC02 (Consulta e Filtro de Data),
 * UC03 + <<include>> UC04 (Cadastro de Ausência com Plano) e UC05 (Validação e Relatório).
 */
@RunWith(AndroidJUnit4::class)
class IFSIGARDFluxoEndToEndTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun aguardarSeedInicialNaTelaLogin() {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("Aluno •", substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    @Test
    fun fluxoDocenteLoginFiltroERegistroComPlano() {
        val ctx = composeRule.activity

        // 1. Aguarda o seed inicial popular usuários e perfis rápidos na LoginScreen (UC01)
        aguardarSeedInicialNaTelaLogin()

        // Autentica como Docente (Prof. Fábio - 301001) via campo de prontuário
        composeRule.onNode(hasSetTextAction()).performTextInput("301001")
        composeRule.onNodeWithText(ctx.getString(R.string.login_botao_entrar)).performClick()

        // 2. Verifica chegada ao Mural de Ausências e carregamento da lista (UC02)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(ctx.getString(R.string.quadro_titulo))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(ctx.getString(R.string.quadro_titulo)).assertIsDisplayed()

        // Testa filtro de data ("Hoje") e limpeza de filtros
        composeRule.onNodeWithText(ctx.getString(R.string.quadro_filtro_data_hoje)).performClick()
        composeRule.onNodeWithText(ctx.getString(R.string.quadro_filtro_limpar)).performClick()

        // 3. Abre UC03 (Registrar Ausência) via FAB
        composeRule.onNodeWithText(ctx.getString(R.string.quadro_fab_nova_ausencia)).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(ctx.getString(R.string.registro_ausencia_titulo_novo))
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Preenche justificativa única e agenda plano integrado (<<include>> UC04)
        val motivoTeste = "Teste E2E banca TCC ${System.currentTimeMillis() % 100_000}"
        composeRule.onNode(
            hasSetTextAction().and(hasText(ctx.getString(R.string.registro_campo_motivo_label), substring = true))
        ).performScrollTo().performTextInput(motivoTeste)

        composeRule.onNodeWithText(ctx.getString(R.string.plano_atalho_data_mais_7_dias))
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText("LAB 03").performScrollTo().performClick()

        composeRule.onNodeWithText(ctx.getString(R.string.registro_botao_salvar_nova))
            .performScrollTo()
            .performClick()

        // 4. Retorna ao Mural, busca pelo motivo recém-criado e confirma persistência no Room
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(ctx.getString(R.string.quadro_titulo))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasSetTextAction()).performTextInput(motivoTeste)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(motivoTeste, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText(motivoTeste, substring = true).onFirst().assertIsDisplayed()
    }

    @Test
    fun fluxoCoordenacaoValidacaoEExportacaoRelatorio() {
        val ctx = composeRule.activity

        // 1. Aguarda seed e autentica como Coordenação de Curso (Profa. Helena - 302001)
        aguardarSeedInicialNaTelaLogin()
        composeRule.onNode(hasSetTextAction()).performTextInput("302001")
        composeRule.onNodeWithText(ctx.getString(R.string.login_botao_entrar)).performClick()

        // 2. Acessa o Painel da Coordenação (UC05)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(ctx.getString(R.string.quadro_botao_painel_coordenacao))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(ctx.getString(R.string.quadro_botao_painel_coordenacao)).performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(ctx.getString(R.string.validacao_titulo))
                .fetchSemanticsNodes().isNotEmpty()
        }

        // 3. Rola o LazyColumn vertical do painel até a barra de abas e abre Relatórios & Logs
        composeRule.onAllNodes(hasScrollToIndexAction()).onFirst()
            .performScrollToNode(hasText("Propostas para Validar", substring = true))

        // Seleciona a aba Relatórios & Logs (rolando a LazyRow das abas se necessário)
        composeRule.onNodeWithText("Relatórios", substring = true).performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(ctx.getString(R.string.relatorios_botao_exportar))
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Rola até a seção de relatórios e exporta arquivo .txt em filesDir/relatorios
        composeRule.onAllNodes(hasScrollToIndexAction()).onFirst()
            .performScrollToNode(hasText(ctx.getString(R.string.relatorios_botao_exportar)))
        composeRule.onNodeWithText(ctx.getString(R.string.relatorios_botao_exportar)).performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("relatorio_semestre_", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("relatorio_semestre_", substring = true).onFirst().assertIsDisplayed()

        // 4. Volta e faz logout com segurança
        composeRule.onNodeWithContentDescription(ctx.getString(R.string.acao_voltar)).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(ctx.getString(R.string.quadro_titulo))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription(ctx.getString(R.string.acao_sair)).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(ctx.getString(R.string.login_titulo_card))
                .fetchSemanticsNodes().isNotEmpty()
        }
    }
}
