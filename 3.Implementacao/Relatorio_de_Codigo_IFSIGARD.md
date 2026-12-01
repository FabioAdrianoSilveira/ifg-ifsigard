# Relatório de Código e Arquitetura — IFG - IFSIGARD

> **Disciplina:** Programação de Dispositivos Móveis (`SLTPRIS` — 2026-2) — IFSP Câmpus Salto  
> **Pacote Oficial:** `br.edu.ifsp.ifsigard`  
> **Artefato Executável:** `ifg-ifsigard.apk`  
> **Banco de Dados Room:** `ifsigard-db` (6 tabelas relacionais com KSP e `AndroidSQLiteDriver`)

---

## Etapa 1 — Fundação Arquitetural, Modelo de Objetos e Persistência Room (`model` e `dao`)

### 1.1. O que foi implementado
- **Entidades e Enumerações (`pkg 2.Design`):**
  - `Perfil` (`ALUNO`, `DOCENTE`, `CAE`, `COORDENACAO`), `Turno` (`MATUTINO`, `VESPERTINO`, `NOTURNO`, `INTEGRAL`, `ONLINE`) e `StatusReposicao` (`PENDENTE`, `AGENDADA`, `CONCLUIDA`, `CANCELADA`).
  - 6 entidades `@Entity`: `Curso` (`cursos`), `Turma` (`turmas`), `Usuario` (`usuarios`), `Disciplina` (`disciplinas`), `Ausencia` (`ausencias`) e `PlanoReposicao` (`planos_reposicao`, com índice único em `ausenciaCodigo` garantindo relação `1:1` e `onDelete = ForeignKey.CASCADE`).
  - Classe relacional `AusenciaCompleta` com `@Embedded` e `@Relation` unindo `Ausencia`, `DisciplinaComTurma`, `Usuario` (docente) e `PlanoReposicao`.
- **Conversores e Banco Singleton (`Converters.kt`, `AppDatabase.kt`, `SeedInicial.kt`):**
  - `LocalDate` persistido em formato ISO-8601 (`yyyy-MM-dd`), permitindo leitura direta e ordenação cronológica no **Database Inspector**.
  - `AppDatabase` configurado como Singleton (`@Volatile` + `synchronized`) com nome físico `"ifsigard-db"` e pré-população automática (`SeedInicial.popularSeNecessario`) em `Dispatchers.IO`.

### 1.2. Teste Sugerido e *"O que aconteceu?"*
- **Teste:** Abrir o app em um emulador API 26+ com armazenamento limpo e inspecionar a janela **App Inspection > Database Inspector**.
- **O que aconteceu?** O Room criou o banco `ifsigard-db` com as 6 tabelas relacionais e o `SeedInicial` populou automaticamente os 2 cursos (ADS e BCC), 3 turmas (`ADS-4N`, `ADS-2N`, `BCC-4I`), usuários dos 4 perfis, 4 disciplinas e 5 ocorrências de ausência cobrindo todos os status de reposição (`PENDENTE`, `AGENDADA`, `CONCLUIDA` e `CANCELADA`).

---

## Etapa 2 — Utilitários de String (`Aula A10`), Arquivos em `filesDir` (`Aula A11`) e Exceções (`Aula A12`)

### 2.1. O que foi implementado
- **`TextoUtils.kt` (Aula A10):**
  - Funções puras `normalizarEmail()`, `emailInstitucionalValido()` (`endsWith(".edu.br", ignoreCase = true)`), `normalizarSala()` (`trim().uppercase()`), `primeiroNome()`, `iniciais()` (`split(" ")`), `truncar()` (`take()`), `formatarCodigo()` (`padStart(4, '0')`), `formatarProntuario()` (`padStart(7, '0')`), `parseData()` (rejeitando datas inexistentes como `31/02/2026` sem crash) e `sanitizarNomeArquivo()` (`Normalizer.Form.NFD`).
- **`ArquivoService.kt` (Aula A11):**
  - Todas as operações de E/S protegidas em `withContext(Dispatchers.IO)` com captura de `IOException` convertida em `FalhaArquivoException`:
    1. `filesDir/aberturas.txt`: incrementado na `MainActivity` somente quando `savedInstanceState == null`.
    2. `filesDir/logs/acessos.txt`: log de auditoria em subpasta criada com `mkdirs()`.
    3. `filesDir/relatorios/<slug>.txt`: gravação, listagem ordenada por data, leitura estruturada com `split(";")` e exclusão segura.
- **`ExcecoesDominio.kt` (Aula A12):**
  - `ValidacaoDominioException(val campo: CampoFormulario, val motivo: MotivoErro)` e `OperacaoNaoPermitidaException(val motivo: MotivoErro)` desacopladas de `R.string` para permitir testes unitários JUnit puros.

### 2.2. Teste Sugerido e *"O que aconteceu?"*
- **Teste:** Rotacionar a tela do emulador na `LoginScreen` e depois fechar e reabrir o aplicativo pelo ícone do sistema.
- **O que aconteceu?** Ao girar a tela (`savedInstanceState != null`), o contador de aberturas permaneceu inalterado. Ao fechar o processo e reabrir pelo lançador (`savedInstanceState == null`), o arquivo `filesDir/aberturas.txt` foi incrementado em `+1` e o texto pluralizado (`<plurals name="aberturas_app">`) atualizou imediatamente.

---

## Etapa 3 — Casos de Uso `UC01` (Login) e `UC02` (Quadro Reativo de Ausências)

### 3.1. O que foi implementado
- **`UC01` (`AuthService`, `AuthViewModel`, `LoginScreen`):**
  - Autenticação por prontuário numérico ou e-mail institucional, chips de seleção rápida de perfil e modal `DialogoNovoUsuarioLocal` para cadastro local sem dependência do SUAP (`[PREMISSA P02]`).
- **`UC02` (`AusenciaService`, `AusenciaViewModel`, `QuadroAusenciaScreen`):**
  - `StateFlow<EstadoListaAusencias>` construído com `combine(ausenciaService.observarAusenciasCompletas(), _filtroAtual)` e `initialValue = EstadoListaAusencias.Carregando` (eliminando o bug de piscar lista vazia da Aula A13).
  - Filtros combináveis por texto, `<string-array name="filtros_status_reposicao">`, turma, disciplina e *"Minhas Ausências"*.

### 3.2. Teste Sugerido e *"O que aconteceu?"*
- **Teste:** Tentar logar com campo vazio, com prontuário inexistente (`999999`) e com o usuário inativo (`309999`), e em seguida entrar com o perfil `Aluno` e com o perfil `Docente`.
- **O que aconteceu?** As tentativas inválidas destacaram o campo `IDENTIFICACAO_LOGIN` em vermelho (`isError = true` + `supportingText`) e exibiram `Snackbar` sem qualquer `FATAL EXCEPTION` no Logcat. Ao entrar como `Aluno`, o mural iniciou pré-filtrado na sua turma (`ADS-4N`); ao entrar como `Docente`, o botão flutuante (*Registrar Ausência*) tornou-se visível.

---

## Etapa 4 — Casos de Uso `UC03` (Manter Ausências) e `UC04` (Manter Plano de Reposição)

### 4.1. O que foi implementado
- **`UC03` + `<<include>> UC04` (`AusenciaDAO.inserirComPlano`, `RegistroAusenciaScreen`):**
  - Valida titularidade da disciplina (`disciplina.docenteProntuario == usuario.prontuario`), data válida e motivo com mínimo de 5 caracteres.
  - Grava na mesma transação `@Transaction` a `Ausencia` e o `PlanoReposicao` (`PENDENTE` se sem data/sala ou `AGENDADA` se já preenchidos).
  - Diálogo de cancelamento oferecendo **Cancelamento Rastreável** (`StatusReposicao.CANCELADA`) ou **Exclusão Definitiva** (`@Delete`).
- **`UC04` (`PlanoReposicaoScreen`):**
  - Valida `dataPrevista >= dataAusencia` e `sala` não vazia.
  - Redefine `validadoCoordenacao = false` automaticamente caso o docente altere data ou sala de um plano previamente aprovado (`[PREMISSA P03]`).

### 4.2. Teste Sugerido e *"O que aconteceu?"*
- **Teste:** Como Docente, registrar uma ausência em `05/12/2026` e tentar informar data de reposição em `01/12/2026` (anterior à ausência). Depois corrigir para `12/12/2026` na sala `LAB 03` e salvar.
- **O que aconteceu?** A data anterior foi bloqueada com erro visual específico no campo `DATA_PREVISTA`. Ao corrigir para `12/12/2026` e salvar, o Room emitiu instantaneamente a nova lista para a `QuadroAusenciaScreen` com o cartão `AGENDADA` sem necessidade de botão de recarregar.

---

## Etapa 5 — Caso de Uso `UC05` (Validação pela Coordenação e Relatórios em `filesDir`)

### 5.1. O que foi implementado
- **`ValidacaoReposicaoScreen`:**
  - Painel semestral calculado com operadores de coleção (`groupBy`, `count`) exibindo totais por status e disciplinas com maior número de reposições em aberto frente à carga horária.
  - Editor de aprovação (`validarPlano`: define `validadoCoordenacao = true` e grava log em `filesDir/logs/acessos.txt`) e registro de parecer (`salvarParecer`).
  - Exportação de relatórios `.txt` sanitizados em `filesDir/relatorios/`, leitura formatada via `readLines()` + `split(";")` e exclusão com confirmação em `AlertDialog`.

### 5.2. Teste Sugerido e *"O que aconteceu?"*
- **Teste:** Entrar como `Coordenação de Curso` (`302001`), aprovar uma proposta de reposição pendente de validação, exportar o relatório semestral, abrir o relatório na tela e verificar o arquivo no **Device Explorer**.
- **O que aconteceu?** O selo *"Validado pela Coordenação"* atualizou imediatamente no cartão e na tabela `planos_reposicao`. O arquivo `.txt` apareceu em `data/data/br.edu.ifsp.ifsigard/files/relatorios/` e pôde ser aberto e lido diretamente na interface.

