---
name: Aureus
status: final
updated: "2026-12-25"
sources:
  - ../../product/prd.md
  - ../../product/brief.md
  - ../../epics.md
  - ../../roteiro-epicos-v1-finalizacao.md
  - ../../architecture/architecture-projeto-aureus-docs-2026-08-14/ARCHITECTURE-SPINE.md
  - ../ux-aureus-landing-2026-12-08/EXPERIENCE.md
---

# Aureus — Experience Spine

## Foundation

O Aureus é uma aplicação web responsiva de finanças pessoais construída em React com Tailwind CSS v4 (`aureus-frontend-web/`). O contrato visual, cores, tipografia, bordas e dimensões residem em [DESIGN.md](DESIGN.md); este documento define a arquitetura de informação, o Modo Demonstração sem login (`/demonstracao/*`, `FR65`, `UX-DR20`), o comportamento responsivo, estados, interações, acessibilidade e jornadas.

O sistema sincroniza o contexto mensal (`selectedMonth` em `monthStore`, `AD-5`): o mês base selecionado na Consolidação filtra automaticamente as telas de lançamentos variáveis, salvo quando o switch global `"Ver Todos"` está ativo. O breakpoint `md` em `768px` separa a experiência mobile (`< 768px`, até `767px`) da experiência tablet/desktop (`>= 768px`). Não há drawer lateral nem formulários inline nas listagens: criar ou editar itens abre sempre um modal (`>= 768px`) ou bottom sheet (`< 768px`). Os rótulos de interface `"Observações"`, `"Local da Compra"` e `"Data da Compra"` substituem oficialmente as abreviações legadas do `prd.md` (`Notas`, `Local Compra`, `Data Compra`).

O **Modo Demonstração (`/demonstracao/*`)** reaproveita integralmente o shell, os componentes, o layout mobile e as regras de negócio do aplicativo sem duplicar UI, mantendo entrada coerente com o CTA `"Testar sem login"` da Landing Page ([EXPERIENCE.md da Landing](../ux-aureus-landing-2026-12-08/EXPERIENCE.md) → `https://aureus.guilhermepagio.dev/demonstracao`). As regras de isolamento, memória efêmera e carga inicial residem em `§Demo Mode & Initial Scenario`.

**Status de `mockups/`:** os três protótipos históricos em `mockups/` permanecem apenas como referência de composição base (nenhum novo HTML foi criado para o Modo Demonstração); referências por tela e regra de precedência residem em [DESIGN.md](DESIGN.md).

## Information Architecture

Todas as sete telas funcionais operam de forma espelhada nos prefixos autenticado (`/`) e de demonstração (`/demonstracao/*`), preservando a ordem fixa das cinco abas principais definida em `FR32` (`prd.md` e `Navigation.tsx`):

| Superfície | Rota Autenticada | Rota Demonstração | Acesso a partir de | Finalidade |
| :--- | :--- | :--- | :--- | :--- |
| **Login** | `/login` | `/login` | Visitante sem sessão ou `"Voltar ao login"` | Autenticação via Google OAuth 2.0 (`"Entrar com Google"`) ou entrada no Modo Demonstração (`"Testar sem login"`) |
| **Entrada da Demonstração** | — | `/demonstracao` | Botão `"Testar sem login"` (`/login` ou Landing Page) ou URL direta | Redireciona para `/demonstracao/consolidacao` se não autenticado, ou para `/` se houver `AUREUS_SESSION` válida |
| **Consolidação** | `/` | `/demonstracao/consolidacao` | Aba 1 da navegação principal e clique/toque no logotipo `"Aureus"` | Visão analítica (24 meses em `>= 768px`, 1 mês por vez via botões em `< 768px`) |
| **Despesas Variáveis** | `/despesas-variaveis` | `/demonstracao/despesas-variaveis` | Aba 2 da navegação principal | Compras pontuais e parcelamentos |
| **Despesas Fixas** | `/despesas-fixas` | `/demonstracao/despesas-fixas` | Aba 3 da navegação principal | Gastos recorrentes mensais |
| **Receitas Fixas** | `/receitas-fixas` | `/demonstracao/receitas-fixas` | Aba 4 da navegação principal | Entradas recorrentes mensais |
| **Receitas Variáveis** | `/receitas-variaveis` | `/demonstracao/receitas-variaveis` | Aba 5 da navegação principal | Entradas eventuais ou parceladas |
| **Contas** | `/contas` | `/demonstracao/contas` | Menu do avatar no `Header` ou `RequiresDependencies` | Cadastro de contas e cartões |
| **Categorias** | `/categorias` | `/demonstracao/categorias` | Menu do avatar no `Header` ou `RequiresDependencies` | Cadastro de categorias de despesa |
| **Página não encontrada** | `*` | `/demonstracao/*` inexistente | Rota desconhecida | Fallback dentro do shell ativo exibindo `"404 - Página não encontrada"` e preservando a navegação do prefixo corrente |

## Demo Mode & Initial Scenario

Fonte única das regras transversais e da carga inicial do Modo Demonstração (`FR65`, `UX-DR20`, Stories `10.1` e `10.2`):

- **Exclusividade para não autenticados**: qualquer acesso a `/demonstracao` ou `/demonstracao/*` aguarda a checagem inicial de sessão sem exibir dados simulados; confirmada `AUREUS_SESSION` válida, o aplicativo redireciona imediatamente para `/`. Se a checagem confirmar ausência de sessão ou falhar por indisponibilidade de rede, o shell de demonstração carrega integralmente em memória efêmera da aba.
- **Memória efêmera, `F5` e ciclo de saída**: todas as operações CRUD e cálculos ocorrem em memória efêmera da aba, sem chamadas `/api` de negócio e sem gravação em `localStorage`, `sessionStorage`, `IndexedDB` ou cookies (`AD-5`, `AD-7`). Recarregar a página (`F5`) reinicia o cenário limpo no mês corrente sem avisos bloqueantes do navegador. Ao sair voluntariamente do prefixo `/demonstracao/*` — seja por `"Voltar ao login"` (navegação SPA sem `F5`) ou por `"Entrar com Google"` (início do OAuth 2.0) — o estado efêmero da demonstração, `selectedMonth` (`monthStore`) e o switch `"Ver Todos"` são descartados e redefinidos imediatamente para o mês atual, garantindo que nenhuma alteração simulada contamine um login subsequente e que uma nova entrada em `"Testar sem login"` comece sempre limpa.
- **Paridade funcional**: todas as regras de formulário, o recálculo de `Calculation Preview`, o filtro mensal/`"Ver Todos"`, a integridade referencial em Contas/Categorias (bloqueio de exclusão quando houver movimentações vinculadas) e a guarda `RequiresDependencies` operam exatamente como no modo autenticado.

### Composição do Cenário Inicial (Relativo ao Mês Corrente `M0`)

Para garantir continuidade imediata a quem chega da Landing Page e evidenciar o valor do horizonte de 24 meses desde o primeiro segundo, a carga inicial é calculada sempre em relação ao mês corrente (`M0`):

| Dimensão | Composição inicial | Papel na experiência |
| :--- | :--- | :--- |
| **Contas (3)** | `"Conta Corrente"`, `"Cartão de Crédito"` e `"Reserva"` | `"Conta Corrente"` e `"Cartão de Crédito"` nascem vinculadas a lançamentos (demonstrando bloqueio referencial na exclusão); `"Reserva"` nasce sem movimentações vinculadas para permitir testar exclusão livre imediata ou receber novos lançamentos. |
| **Categorias sugeridas (4)** | `"Essencial"`, `"Investimentos"`, `"Lazer"` e `"Não Essencial"` | Espelham as quatro sugestões da Landing Page e permanecem 100% editáveis e excluíveis (quando sem vínculos), e o visitante pode criar novas categorias. |
| **Receitas Fixas e Variáveis** | Receita fixa recorrente (ex.: `"Salário"` desde `M-2` na `"Conta Corrente"`) e entrada variável pontual ou curta (ex.: `"Reembolso"`/`"Freelance"` em `M0`–`M+1`) | Sustentam fluxo positivo realista nos 24 meses e permitem explorar `Receitas Fixas` e `Receitas Variáveis` já populadas. |
| **Despesas Fixas** | Gastos recorrentes contínuos desde `M-2` cobrindo `"Essencial"`, `"Investimentos"` e `"Não Essencial"` (ex.: moradia, aporte mensal e assinaturas) | Preenchem continuamente os blocos de Conta e Categoria (`R$` e `%`) em todos os 24 meses e produzem saldo histórico pré-grade efetivo (não zerado) na `"Sobra Retroativa Acumulada"`. |
| **Despesas Variáveis (à vista e parceladas)** | Uma compra à vista (`1x` em `M0`, categoria `"Lazer"`, `"Cartão de Crédito"`), uma compra parcelada curta com quitação em `M+3` ou `M+4` (iniciada em `M-1`, `"Não Essencial"`) e uma parcelada mais longa (`10x`–`12x` a partir de `M0`, com observação longa `> 2 linhas`) | Evidenciam o badge `"À vista"` vs `"Nx"`, o salto positivo na `"Sobra do Mês"` e na `"Sobra Retroativa Acumulada"` logo após o mês de quitação da compra parcelada curta (nos 24 meses desktop e ao avançar meses por botões no mobile) e o toggle `"Ver mais"` / `"Ver menos"` nos cards mobile. |

Os valores numéricos exatos de cada lançamento da carga inicial e os casos de referência (golden cases) de paridade matemática contra o backend Java pertencem à Arquitetura e Spec do Épico 10; este contrato fixa os papéis estruturais acima.

## Voice and Tone

Linguagem direta, profissional e exclusivamente em Português BR (sem internacionalização na V1), usando termos financeiros cotidianos. Esta seção é a fonte canônica das strings literais de microcopy:

| Fazer | Não Fazer |
| :--- | :--- |
| `"Sobra do Mês"`, `"Sobra Retroativa Acumulada"` | Jargão contábil complexo ou siglas opacas |
| `"Nenhuma despesa para o mês selecionado."` | `"Ops! Nada por aqui ainda! 🎉"` |
| `"Ver mais"` / `"Ver menos"` | Botões prolixos como `"Expandir observações completas"` |
| `"Tem certeza de que deseja excluir ...? Esta ação não poderá ser desfeita."` | Confirmar exclusão sem nomear o item |
| `"Erro ao carregar dados. Tente novamente."` | Códigos técnicos crus expostos ao usuário |
| `"Testar sem login"`, `"Entrar com Google"`, `"Restaurar exemplo"`, `"Voltar ao login"` | `"Criar conta grátis"`, `"Testar agora!"` ou exibir `"Sair"` sem sessão ativa |
| Desktop `DemoBanner`: `"Modo demonstração — dados temporários em memória (recarregar reinicia o exemplo)."` · Mobile: `"Modo demonstração — dados temporários (F5 reinicia)."` | Afirmar que os dados ficam salvos no navegador ou sincronizados na nuvem |
| `DemoRestoreModal`: `"Restaurar cenário de exemplo? Todas as alterações feitas nesta demonstração serão descartadas e o mês voltará ao atual."` · Toast: `"Cenário de exemplo restaurado."` | Usar linguagem alarmista de exclusão irreversível de dados reais ao restaurar o exemplo |
| Rótulos compactos da `Bottom Navigation` (`< 768px`, até 2 linhas): `"Resumo"`, `"Desp. Variáveis"`, `"Desp. Fixas"`, `"Rec. Fixas"`, `"Rec. Variáveis"` | Rótulos indivisíveis que estourem `64px` por aba em `320px` ou sobrescrever o texto visível com `aria-label` incompatível |

## Component Patterns

Especificações visuais correspondentes residem em [DESIGN.md](DESIGN.md) (`## Components`, na mesma ordem das 24 entradas abaixo). Regras compartilhadas de teclado e foco residem em `§Interaction Primitives` e transições pós-ação em `§State Patterns`:

| Componente | Onde aparece | Regras de Comportamento |
| :--- | :--- | :--- |
| **Header** | Shell autenticado e `/demonstracao/*` | Logotipo `"Aureus"` (`<a>`, nunca `<h1>` nas telas internas) navega para `/` (modo autenticado) ou `/demonstracao/consolidacao` (Modo Demonstração). Avatar abre menu dropdown (contratos de teclado em `§Interaction Primitives`): no modo autenticado (`aria-label="Menu da conta"`, foto com `alt=""`), exibe `"Contas"`, `"Categorias"` e `"Sair"` (limpando cache e sessão); no Modo Demonstração (`aria-label="Menu de demonstração"`), exibe `"Contas"` (`/demonstracao/contas`), `"Categorias"` (`/demonstracao/categorias`), `"Entrar com Google"` e `"Voltar ao login"` (ciclo de saída em `§Demo Mode & Initial Scenario`). |
| **Pill Navigation** | `Header` (`>= 768px`) | Alterna entre as 5 abas principais em ordem fixa (`FR32`), preservando o prefixo ativo (`/` ou `/demonstracao/*`) e mantendo `selectedMonth` sincronizado. |
| **Bottom Navigation** | Base do shell (`< 768px`) | Alterna entre as 5 abas usando os rótulos compactos de `§Voice and Tone` (texto visível como próprio nome acessível, evitando violação de WCAG 2.5.3), preservando o prefixo ativo (`/` ou `/demonstracao/*`), indicador visual independente de cor na aba ativa e zero rolagem horizontal até `320px`. |
| **Login Card** | Tela `/login` | Exibe `"Entrar com Google"` como ação primária (fluxo OAuth 2.0) e `"Testar sem login"` abaixo como ação secundária navegando para `/demonstracao` (que redireciona para `/demonstracao/consolidacao`). Redireciona automaticamente para `/` assim que uma sessão autenticada é validada. |
| **DemoBanner** | Extremo topo do shell em `/demonstracao/*` (acima do `Header`) | Faixa permanente durante toda a demonstração (sem botão de dispensar) exibindo a microcopy de memória efêmera (`§Voice and Tone`), `"Restaurar exemplo"` (abre `DemoRestoreModal`) e `"Entrar com Google"` (inicia OAuth 2.0 descartando a simulação). |
| **DemoRestoreModal** | Acionado por `"Restaurar exemplo"` no `DemoBanner` | Confirma via `aria-describedby` o descarte das alterações simuladas (texto em `§Voice and Tone`), com foco inicial em `"Cancelar"`. No desktop abre como modal centralizado e no mobile como bottom sheet; efeitos pós-confirmação e política de rota seguem `§State Patterns`. |
| **Page Action Button** | Cabeçalho dos 6 cadastros | Único gatilho primário de criação na página; abre `Modal / Bottom Sheet` de cadastro. |
| **ConsolidacaoToolbar** | Consolidação | Permite avançar/voltar um mês (`<` com `aria-label="Mês anterior"` e `>` com `aria-label="Próximo mês"`), abrir o `Picker Dialog` pelo seletor `Mês Ano` (`aria-haspopup="dialog"`, `aria-expanded`), retornar ao mês corrente em `"Mês Atual"` e recolher/expandir todos os blocos via switch `"Ocultar tudo"`. |
| **Consolidacao Grid (24 Meses)** | Consolidação (`>= 768px`) | Matriz somente leitura de 24 meses com primeira coluna sticky e barra de rolagem horizontal acoplada abaixo das colunas mensais (composição base em [Consolidação Desktop](mockups/consolidacao-desktop.html)). Mantém linhas zeradas e permite recolher cada bloco individualmente ou via `"Ocultar tudo"`. |
| **Data Block Card** | Consolidação (`< 768px`) | Exibe 1 mês por vez (`selectedMonth`) em 4 cards verticais recolhíveis definidos em `### Data Block Card — Blocos Mobile` (composição base em [Consolidação Mobile](mockups/consolidacao-mobile.html), sem swipe). Oculta contas ou categorias com `R$ 0,00` no mês; se todo o bloco ficar vazio no período, exibe uma mensagem discreta. |
| **CRUD Table** | 6 cadastros (`>= 768px`) | Tabela desktop com largura de colunas controlada, cabeçalho sticky e coluna de ações sticky à direita; observações com mais de 3 linhas oferecem o toggle acessível inline `"Ver mais"` / `"Ver menos"` (em vez de depender apenas do atributo `title`, garantindo acesso por teclado e tablets touch). |
| **CRUD Mobile Card** | 6 cadastros (`< 768px`) | Lista vertical de 1 coluna com os campos definidos em `### CRUD Mobile Card — Variantes por Domínio` (evolução de [Despesas Mobile](mockups/registro-despesas-mobile.html), substituindo formulário inline e botões no rodapé). Tocar no corpo do card não abre edição. |
| **Global Filter Toggle** | Despesas/Receitas Variáveis | Switch rotulado `"Ver Todos"` que alterna entre filtrar pelo mês selecionado (`selectedMonth` entre `dataInicio` e `dataFim`) e exibir o histórico completo. |
| **Form Input** | Modais de formulário | Aplica `inputMode` apropriado (numérico em valores), associa `<label htmlFor>` e `aria-required`, limpa o erro do campo ao editar, valida campos obrigatórios no envio/blur e bloqueia submissão com erros (`§State Patterns`). |
| **Calculation Preview** | Formulários de lançamentos variáveis | Recalcula e anuncia via `aria-live="polite"` + `aria-atomic="true"` (com debounce curto de digitação) `"Valor Total"` e `"Última Parcela"` ao alterar `"Valor Parcela"`, `"Nº Parcelas"` ou `"Primeira Parcela"`. |
| **Modal / Bottom Sheet** | Formulários dos 6 cadastros | No desktop abre como modal centralizado; no mobile abre como bottom sheet ancorado na base. Bloqueia fechamento e duplo envio durante mutação em andamento usando `aria-disabled="true"` e `aria-busy="true"` no botão primário (enviando `Idempotency-Key` nas criações do modo autenticado; no Modo Demonstração, a mutação ocorre em memória efêmera, sem `Idempotency-Key`). |
| **DeleteConfirmModal** | Exclusão nos 6 cadastros | Confirma exclusão nomeando o item via `aria-describedby`, com foco inicial em `"Cancelar"` e proteção `aria-disabled="true"`/`aria-busy="true"` durante envio; regras de bloqueio referencial e retorno de foco seguem `§State Patterns` e `§Accessibility Floor`. |
| **Picker Dialog** | Formulários e `ConsolidacaoToolbar` | Reúne `DatePicker` e `MonthPicker` (inclusive na toolbar da Consolidação). Desktop usa popover ancorado via portal; mobile abre diálogo/sheet compacto dentro da viewport. O botão `"Limpar data"` fica como elemento irmão do gatilho (nunca aninhado dentro de outro botão). |
| **ActionMenu** | Tabelas e Cards CRUD | Botão acionador (`aria-label="Ações para [Descrição]"`) abre menu via portal com `"Editar"` e `"Excluir"`, posicionado dentro da viewport com trava lateral e inversão automática para cima próximo à `Bottom Navigation` (teclado em `§Interaction Primitives`). |
| **Empty State Block** | 6 cadastros | Exibido quando não há itens cadastrados ou correspondentes ao mês filtrado (em `/` e `/demonstracao/*`), com botão primário para abrir o cadastro. |
| **RequiresDependencies** | Guarda de rotas (Consolidação, Despesas e Receitas) | Verifica existência de ao menos uma Conta e uma Categoria antes de montar a tela em ambos os modos (`/` e `/demonstracao/*`); comportamento de bloqueio e atalhos com retorno automático em `§State Patterns`. |
| **ErrorBoundary** | Raiz da aplicação (`/` e `/demonstracao/*`) | Captura falhas inesperadas de renderização sem desmontar o aplicativo em tela branca, exibindo fallback limpo com `"Tentar novamente"` (`§State Patterns`). |
| **Toast** | Feedback global | Notificações não bloqueantes posicionadas fora da faixa superior (`DESIGN.md`) para nunca encobrir o `DemoBanner` nem o `Header`; confirma mutações e restauração do exemplo (`§Voice and Tone`). Toasts de erro permanecem visíveis até dispensa explícita (ou pausados em `hover`/`focus-within`) **e** exibem sempre botão fechar acessível (`aria-label="Fechar notificação"`). |
| **Loading Skeleton** | Sessão, Consolidação e Cadastros | Substitui textos soltos `"Carregando..."` por skeletons estruturais compatíveis com o layout real de cada viewport, cobrindo o `Login Card` com dois botões e a checagem inicial de sessão em rotas protegidas e `/demonstracao/*`. |

### Data Block Card — Blocos Mobile

1. **Resumo Geral** (no topo): Total Gasto no Mês, Sobra do Mês e Sobra Retroativa Acumulada.
2. **Receitas por Conta**: exibe o total do mês no cabeçalho e lista as contas com receita no período.
3. **Despesas por Conta**: exibe o total do mês no cabeçalho e lista as contas com despesa no período.
4. **Despesas por Categoria** (bloco único no mobile): exibe valor em R$ e percentual alinhados na mesma linha por categoria.

### CRUD Mobile Card — Variantes por Domínio

- **Contas e Categorias**: Descrição + `ActionMenu` no topo; Observações abaixo quando preenchidas.
- **Despesas Fixas e Receitas Fixas**: Descrição + Valor + `ActionMenu` no topo; `Conta • Categoria` e Observações abaixo.
- **Despesas Variáveis e Receitas Variáveis**: Descrição + `Valor Parcela` + badge (`Nx` ou `À vista`) + `ActionMenu` no topo; `Conta • Categoria`, vigência e `Valor Total` quando parcelado; `Data da Compra` e `Local da Compra` (em Despesas Variáveis, quando preenchidos); e Observações abaixo.

Em todas as variantes de `CRUD Mobile Card`, observações vazias são omitidas e observações com mais de 2 linhas oferecem o toggle inline `"Ver mais"` / `"Ver menos"`.

## State Patterns

| Estado | Superfície | Tratamento |
| :--- | :--- | :--- |
| **Checagem de sessão (`/login`)** | `Login Card` (`isLoading`) | `Login Card` mantém dimensões finais com barras skeleton no lugar de título, subtítulo e ambos os botões (`"Entrar com Google"` e `"Testar sem login"`). |
| **Checagem de sessão (Rota protegida e `/demonstracao/*`)** | `App` (guarda de rotas) | Exibe skeleton neutro sem expor dados privados antes do redirecionamento para `/login` nem dados simulados antes de confirmar ausência de sessão. Em `/demonstracao/*`, aplica a regra de exclusividade de `§Demo Mode & Initial Scenario` (`AUREUS_SESSION` válida → `/`; ausência de sessão ou falha por indisponibilidade de rede → libera demonstração). |
| **Checagem de dependências** | `RequiresDependencies` | Mantém o shell visível (`Header` + `Pill Navigation` ou `Bottom Navigation`, e `DemoBanner` em `/demonstracao/*`) e renderiza no `<main>` o skeleton correspondente à rota atual. |
| **Carregamento da Consolidação** | Consolidação (`>= 768px` e `< 768px`) | `ConsolidacaoToolbar` real permanece visível (o mês selecionado já está em estado local). Desktop preserva cabeçalho real de 24 meses e preenche o corpo com blocos e linhas skeleton (se apenas as categorias estiverem carregando, só `Categorias (R$)` e `Categorias (%)` exibem skeleton). Mobile exibe 4 cards skeleton na ordem definida em `### Data Block Card — Blocos Mobile`. |
| **Carregamento de cadastros** | 6 páginas CRUD | Cabeçalho real da página permanece visível. Área de listagem exibe 5–6 linhas skeleton proporcionais às colunas no desktop (`>= 768px`) e 4 cards verticais skeleton no mobile (`< 768px`) espelhando o formato de Contas/Categorias (simples), Fixas ou Variáveis. |
| **Dependências ausentes** | `RequiresDependencies` (`/` e `/demonstracao/*`) | Bloqueia Consolidação e telas de movimentação (Despesas e Receitas) quando não há Contas e/ou Categorias (inclusive no Modo Demonstração se o visitante excluir todas) e exibe atalhos diretos para `"Cadastrar Conta"` e/ou `"Cadastrar Categoria"` no prefixo ativo, com retorno automático após o cadastro (além da opção `"Restaurar exemplo"` no `DemoBanner` em `/demonstracao/*`). |
| **Lista vazia / Mês sem itens** | 6 cadastros e Consolidação mobile (`/` e `/demonstracao/*`) | Listas exibem `Empty State Block` com botão primário na cor do domínio; apenas na Consolidação mobile (`< 768px`), blocos sem valores no mês exibem aviso discreto dentro do card (desktop preserva linhas zeradas). |
| **Erro de carregamento / Offline** | `RequiresDependencies`, Consolidação e 6 cadastros | No modo autenticado, exibe mensagem de erro clara (`role="alert"`) com ação para tentar novamente, sem apagar dados já visíveis quando houver cache válido. No Modo Demonstração (`/demonstracao/*`), leituras e mutações ocorrem em memória efêmera e permanecem plenamente funcionais mesmo se a API estiver indisponível após o carregamento da SPA. |
| **Erro de validação em campo** | Formulários (`/` e `/demonstracao/*`) | Borda de erro conforme [DESIGN.md](DESIGN.md), `aria-invalid="true"` e `aria-describedby` apontando para a mensagem inline abaixo do campo; no envio com campos inválidos, bloqueia submissão e move o foco automaticamente para o primeiro campo inválido (reservando `role="alert"` a erro pontual no `blur` ou sumário único, sem múltiplos `role="alert"` simultâneos). |
| **Erro de submissão (POST/PUT)** | `Modal / Bottom Sheet` | Mantém o modal ou bottom sheet aberto preservando os valores digitados para nova tentativa, remove `aria-busy`/`aria-disabled`, exibe erro via `role="alert"` ou `Toast` e preserva o ciclo de `Idempotency-Key` em criações autenticadas. |
| **Erro OAuth / Sessão expirada (401)** | `Login` e global (`App`) | Falha no retorno OAuth (`?error`) exibe `Toast` de erro em `/login` e limpa o parâmetro da URL. Erro `401` durante uso autenticado cancela consultas em andamento, limpa cache/sessão e redireciona para `/login`. O Modo Demonstração não dispara requisições autenticadas de negócio nem aciona o fluxo de `401`. |
| **Sucesso em mutação** | Global (`/` e `/demonstracao/*`) | Fecha modal ou bottom sheet, invalida/atualiza caches relevantes (ou estado em memória efêmera da demonstração) refletindo imediatamente na Consolidação e exibe `Toast` de confirmação. |
| **Ação destrutiva e vínculo referencial** | `DeleteConfirmModal` (`/` e `/demonstracao/*`) | Exige confirmação explícita nomeando o item; em Contas e Categorias com lançamentos vinculados, bloqueia a exclusão exibindo erro inline (`role="alert"`) com a mensagem de integridade referencial do aplicativo (`"Não é possível realizar a operação devido a vínculos ativos ou restrições de integridade."`) e mantendo `"Cancelar"` acessível. |
| **Restauração do cenário de exemplo** | `DemoRestoreModal` (`/demonstracao/*`) | Exige confirmação para descartar as alterações simuladas; ao confirmar, restaura em memória efêmera o cenário inicial relativo ao mês corrente, redefine `selectedMonth` para o mês atual, desativa `"Ver Todos"`, fecha o diálogo devolvendo o foco ao botão `"Restaurar exemplo"` e exibe o `Toast` canônico (`§Voice and Tone`). Permanece na rota válida `/demonstracao/*` atual (re-renderizando os dados limpos); se acionado a partir de uma subrota `404`, redireciona para `/demonstracao/consolidacao`. |
| **Saída voluntária da demonstração** | Menu do avatar (`"Voltar ao login"`) e `"Entrar com Google"` | Descarta imediatamente o estado efêmero da demonstração e redefine `selectedMonth` (`monthStore`) e `"Ver Todos"` para o mês atual antes de navegar para `/login` ou iniciar o fluxo OAuth 2.0 (`§Demo Mode & Initial Scenario`). |
| **Recarregamento (`F5`) em demonstração** | `/demonstracao/*` | Executa nova checagem de sessão e reinicia o cenário inicial limpo em memória efêmera no mês corrente (mantendo a rota `/demonstracao/*` atual se continuar sem sessão, ou redirecionando para `/` se o usuário tiver se autenticado em outra aba). |
| **Rota inexistente (404)** | `*` e `/demonstracao/<inexistente>` | `*` sem sessão redireciona para `/login`; `*` autenticado exibe `"404 - Página não encontrada"` no shell autenticado; `/demonstracao/<inexistente>` com `AUREUS_SESSION` válida redireciona para `/` (exclusividade prevalece); `/demonstracao/<inexistente>` sem sessão exibe `"404 - Página não encontrada"` no shell de demonstração preservando `DemoBanner`, `Header` e navegação. |
| **Erro inesperado de renderização** | `ErrorBoundary` (`/` e `/demonstracao/*`) | Exibe fallback limpo com `role="alert"` e botão `"Tentar novamente"` (reseta o boundary e reinicia queries no modo autenticado ou recarrega a visualização atual na demonstração, mantendo acesso à recuperação sem tela branca). |

## Interaction Primitives

- **Navegação mensal exclusiva por botões (Consolidação Mobile)**: a troca de mês ocorre exclusivamente por clique/toque nos botões `<`, `>`, seletor `Mês Ano` (via `Picker Dialog`) e `"Mês Atual"`.
- **Navegação preservando prefixo de modo**: dentro de `/demonstracao/*`, todos os links e redirecionamentos internos (logotipo do `Header`, `Pill Navigation`, `Bottom Navigation`, menu do avatar `"Contas"`/`"Categorias"` e atalhos de `RequiresDependencies`) mantêm o prefixo `/demonstracao/*`; a saída ocorre apenas de forma explícita via `"Entrar com Google"` ou `"Voltar ao login"`.
- **Precedência de camadas e teclado em menus e pickers**: ao abrir `Picker Dialog`, `ActionMenu` ou o menu do avatar no `Header`, o foco move-se para dentro do menu/portal e retorna ao gatilho ao fechar (clique fora, `Tab` ou `Escape`). `Escape` fecha apenas a camada superior ativa antes de alcançar o `Modal / Bottom Sheet` pai (interceptando na fase de captura) e também fecha `DeleteConfirmModal` e `DemoRestoreModal`. As teclas `ArrowUp`, `ArrowDown`, `Home` e `End` navegam pelos itens do `ActionMenu` e do menu do `Header` (nos dois modos). No `Picker Dialog`, a grade de dias/meses adota *roving tabindex* com `ArrowLeft`, `ArrowRight`, `ArrowUp`, `ArrowDown`, `Home`, `End`, `PageUp` e `PageDown`.

## Accessibility Floor

Contraste visual, anéis de foco, alvos mínimos de toque (incluindo controles do Modo Demonstração, switches e inputs mobile em `rem`), área segura e `scroll-padding-top`/`scroll-padding-bottom` seguem [DESIGN.md](DESIGN.md):

- **Documento, títulos, headings e transições de rota**: `<html lang="pt-BR">` obrigatório; `<title>` dinâmico por rota diferenciando os modos (ex.: `"Consolidação — Aureus"`, `"Consolidação (Demonstração) — Aureus"`, `"Entrar — Aureus"`, `"Página não encontrada — Aureus"`); hierarquia estrita de um único `<h1>` por rota (`Login Card` em `/login`; título da página nas telas internas; `RequiresDependencies` e `ErrorBoundary` usam `<h1>` quando substituem o conteúdo completo da rota/aplicação) seguido de `<h2>` em `Data Block Card`, `Empty State Block`, títulos de diálogo e eventuais blocos internos em páginas que já possuem `<h1>`. Nas trocas de rota SPA e redirecionamentos (`/demonstracao` → `/demonstracao/consolidacao`, retorno automático de `RequiresDependencies`, `404`), o foco move-se para o `<h1>` (`tabindex="-1"`) ou a transição é anunciada em live region.
- **Landmarks e skip link**: skip link `"Pular para o conteúdo principal"` como primeiro elemento focável apontando para `<main id="main-content" tabindex="-1">`; em `/demonstracao/*`, `DemoBanner` usa `<div role="region" aria-label="Modo demonstração">` antes de `<header>` (sem duplicar `<header>` nem `<main>`). A navegação principal usa `<nav aria-label="Navegação principal">` com `aria-current="page"` na aba ativa (e nos links `"Contas"`/`"Categorias"` quando ativos).
- **Focus trapping, ARIA de diálogos e retorno de foco**: `Modal / Bottom Sheet`, `DeleteConfirmModal`, `DemoRestoreModal` e `Picker Dialog` prendem `Tab`/`Shift+Tab` enquanto abertos, expõem `role="dialog"`, `aria-modal="true"` e `aria-labelledby` (mais `aria-describedby` obrigatório em `DeleteConfirmModal` e `DemoRestoreModal`) e devolvem o foco ao gatilho ao fechar. Quando uma exclusão confirmada em `DeleteConfirmModal` remove o gatilho do DOM, o foco move-se de forma determinística para o `ActionMenu` do próximo item da lista; se era o último, para o item anterior; se a lista esvaziou, para o botão primário do `Empty State Block` ou o `Page Action Button`.
- **Menus, pickers e formulários**: o menu do `Header` e o `ActionMenu` expõem `aria-haspopup="menu"`, `aria-expanded`, `aria-controls`, `role="menu"` e `role="menuitem"`. No `Picker Dialog`, o dia/mês atual recebe `aria-current="date"` e o selecionado recebe `aria-pressed="true"` (ou `aria-selected="true"`). Formulários vinculam cada controle via `<label htmlFor>` (ou `aria-labelledby` em pickers), `aria-required="true"` nos obrigatórios e `aria-describedby` nas mensagens de erro inline.
- **Switches e controles expansíveis**: switches `"Ver Todos"` e `"Ocultar tudo"` usam `<button type="button" role="switch" aria-checked>` vinculados ao rótulo visível via `aria-labelledby` (WCAG 2.5.3 Label in Name). Toggles `"Ver mais"` / `"Ver menos"` (em `CRUD Mobile Card` e `CRUD Table`) usam `aria-expanded`, `aria-controls` e `aria-label="Ver mais — [Descrição]"` / `aria-label="Ver menos — [Descrição]"` mantendo o texto visível como prefixo exato.
- **Semântica e teclado em tabelas**: a matriz desktop de 24 meses utiliza semântica nativa de `<table>` somente leitura (`<caption class="sr-only">`, `<th scope="col">`, `<th scope="colgroup">`, `<th scope="row">` e linhas separadoras marcadas com `aria-hidden="true"`), com cabeçalhos recolhíveis usando `<button type="button" aria-expanded aria-controls>` dentro de `<th scope="row">` (desktop) ou de headings (cards mobile), nunca `<tr role="button">`. Todo contêiner de tabela com `overflow-x: auto` (`Consolidacao Grid (24 Meses)` e `CRUD Table`) recebe `tabindex="0"`, `role="region"` e `aria-label` descritivo (ex.: `"Matriz de projeção financeira de 24 meses"`), habilitando rolagem horizontal via `ArrowLeft`/`ArrowRight`.
- **Regiões vivas (skeletons, toasts e pré-visualização)**: cada região em carregamento expõe um único `role="status"` (`aria-live="polite"`, `aria-busy="true"`) com texto `sr-only` e blocos visuais em `aria-hidden="true"`. O contêiner de `Toast` mantém live region pré-montada (`role="status"` / `aria-live="polite"` para confirmações e sucessos; `role="alert"` / `aria-live="assertive"` para erros) sem roubar o foco. `Calculation Preview` anuncia atualizações via `aria-live="polite"` + `aria-atomic="true"`.
- **Redução de movimento**: `prefers-reduced-motion: reduce` desativa pulso de skeletons, transições CSS e animações de `Toast`, e substitui rolagem suave programática (`scrollTo`) por rolagem instantânea em ambos os modos.
- **Contraste não exclusivo (WCAG 1.4.1)**: erros combinam borda, texto e `aria-invalid`; saldos negativos trazem sinal `-` explícito; `Toast` pareia borda lateral a ícone semântico; `Bottom Navigation` combina cor com marcador visual independente de cor; o Modo Demonstração combina cor âmbar, texto explícito no `DemoBanner` e avatar visitante.

## Responsive & Platform

Geometria, `100dvh`, `max-height: 500px`, `viewport-fit=cover`, área segura, `scroll-padding`, `flex-wrap` e contenção de overflow até `320px` residem em [DESIGN.md](DESIGN.md) (`## Layout & Spacing` e `## Components`). Abaixo constam as adaptações estruturais e de interação por faixa:

| Viewport | Adaptação Estrutural e de Interação |
| :--- | :--- |
| **`>= 768px` (Tablet e Desktop)** | `Header` em 3 colunas com `Pill Navigation` central; em `/demonstracao/*`, `DemoBanner` fica em linha única acima do `Header`. Consolidação exibe matriz de 24 meses rolável também por teclado (`ArrowLeft`/`ArrowRight`); os 6 cadastros exibem `CRUD Table` completa. Diálogos (`Modal / Bottom Sheet`, `DeleteConfirmModal`, `DemoRestoreModal`) abrem centralizados e `Picker Dialog` em popover ancorado. |
| **`< 768px` (Mobile até `767px`)** | `Header` simplificado (`logo` + `avatar`), `Bottom Navigation` na base com rótulos compactos e, em `/demonstracao/*`, `DemoBanner` compacto acima do `Header`. Consolidação exibe 1 mês por vez em `Data Block Card`s; cadastros exibem `CRUD Mobile Card`s em 1 coluna; diálogos sobem como bottom sheet e `Picker Dialog` como sheet compacto. |

Regras estruturais exclusivas em `< 768px`:
- **Toolbars de CRUD**: Contas, Categorias e Fixas posicionam título + `Page Action Button` na mesma linha (com `flex-wrap` seguro em `320px`–`360px`); Despesas Variáveis e Receitas Variáveis usam 2 linhas (título + botão na linha 1; switch `"Ver Todos"` na linha 2).
- **Formulários no Bottom Sheet**: altura inicial do campo de observações reduzida (4 linhas em Contas/Categorias); pares com rótulos ou valores longos (`Conta`/`Categoria`, `Local da Compra`/`Data da Compra`, `Primeira Parcela`/`Última Parcela`) empilham em 1 coluna, mantendo lado a lado apenas `Valor Parcela` + `Nº Parcelas`.

## Inspiration & Anti-patterns

- **Inspirações**: simplicidade visual e objetividade estrutural estilo Duolingo (cartões limpos e escaneáveis) aliada à clareza tátil e minimalismo funcional alinhado à filosofia da Apple.
- **Padrões banidos na V1**:
  - Gestos de swipe horizontal para trocar de mês na Consolidação (evita conflito com o gesto nativo de voltar página do navegador móvel).
  - Rolagem horizontal em viewports `< 768px` até `320px` (inclusive em `/login` com dois botões e no `DemoBanner`).
  - Botão flutuante (FAB) sobreposto aos cards no mobile (substituído pelo `Page Action Button` no cabeçalho).
  - Formulários inline nas telas de listagem.
  - Gradientes shimmer em skeletons e contadores numéricos animados.
  - Duplicação de componentes de tela para o Modo Demonstração, persistência de dados simulados em web storage/cookies/servidor ou mistura entre sessão autenticada (`AUREUS_SESSION`) e `/demonstracao/*`.

## Key Flows

Os fluxos abaixo cobrem `UJ-1`–`UJ-6` (`prd.md`), `FR33`, `FR65`, `UX-DR20` e Stories `10.1`–`10.2` nas duas faixas de viewport (mobile `< 768px` e desktop `>= 768px`), usando personas ilustrativas (Marina, Rafael, Camila, Lucas, Beatriz, Tiago e Helena).

### Flow 0: Autenticação, Primeiro Acesso sem Dependências e Logout — `UJ-6` / `UJ-1` (Marina)
1. Marina abre o Aureus no celular e vê o skeleton neutro enquanto o aplicativo valida a sessão.
2. Sem sessão ativa, o `Login Card` aparece no mesmo espaço exibindo `"Entrar com Google"` (primário) e `"Testar sem login"` (secundário); Marina toca em `"Entrar com Google"`.
3. Após o OAuth, o shell fixa `Header` e `Bottom Navigation` e `RequiresDependencies` exibe o skeleton de carregamento até verificar Contas e Categorias.
4. Como é seu primeiro acesso, `RequiresDependencies` bloqueia a Consolidação e oferece `"Cadastrar Conta"` e `"Cadastrar Categoria"`; Marina cadastra ambos navegando pelos atalhos (ou pelo menu do avatar no `Header`) e retorna automaticamente à tela de origem.
5. **Clímax:** Com as dependências criadas, a Consolidação carrega normalmente; ao encerrar o dia, Marina abre o menu do avatar e toca em `"Sair"`, limpando cache e retornando ao `/login`.
- *Falha:* se falharem a checagem de sessão ou o OAuth (`?error`), um `Toast` de erro com botão fechar aparece no `/login` e o card permanece utilizável.

### Flow 1: Analisar Consolidação Mobile por Botões — `UJ-5` (Rafael)
1. Rafael abre a Consolidação no celular (`< 768px`).
2. Ele vê no topo o card **Resumo Geral**, seguido por **Receitas por Conta** (total no cabeçalho), **Despesas por Conta** (total no cabeçalho) e **Despesas por Categoria** (valor e percentual na mesma linha), filtrados para o mês atual e sem linhas zeradas.
3. Ele toca no botão `>` para avançar um mês sem interferência de swipe e depois toca em `Mês Ano` para saltar direto para dezembro pelo `Picker Dialog` em sheet compacto.
4. **Clímax:** Em segundos Rafael compara a sobra projetada de dezembro e retorna com um toque em `"Mês Atual"`.
- *Falha:* em falha de rede na consulta principal ou de categorias, o bloco afetado exibe mensagem de erro clara (`role="alert"`) sem quebrar a barra de navegação.

### Flow 2: Registrar Despesa Variável Parcelada via Bottom Sheet — `UJ-2` (Camila)
1. Camila acessa `"Despesas Variáveis"` na `Bottom Navigation` e toca em `"+ Nova Despesa"` no cabeçalho.
2. O bottom sheet sobe ancorado à base com campos dimensionados conforme [DESIGN.md](DESIGN.md) e pares largos empilhados em 1 coluna.
3. Camila preenche descrição, seleciona Conta e Categoria, informa `"Valor Parcela"` e `"Nº Parcelas"` (`12`), escolhe `"Primeira Parcela"` no `Picker Dialog` de mês e `"Data da Compra"` no `Picker Dialog` de data.
4. O `Calculation Preview` exibe e anuncia instantaneamente o `"Valor Total"` e a `"Última Parcela"`.
5. **Clímax:** Camila toca em `"Salvar"` (posicionado acima da área segura inferior); o bottom sheet fecha, um `Toast` confirma e o novo card surge com badge `"12x"` e vigência resumida.
- *Falha:* se Camila esquecer Categoria, o bottom sheet permanece aberto, move o foco para o campo inválido e exibe erro inline (`aria-describedby`); se apertar `Escape` dentro do `Picker Dialog`, apenas o seletor fecha; se a API falhar no `POST`, os dados preenchidos são preservados para nova tentativa.

### Flow 3: Consultar Cards Mobile, Expandir Observações e Alternar Filtro — `UJ-2` / `UX-DR11` / `UX-DR18` (Lucas)
1. Lucas abre `"Despesas Variáveis"` no celular, vendo o switch `"Ver Todos"` na segunda linha da toolbar.
2. Ele ativa `"Ver Todos"` e rola verticalmente os cards de 1 coluna (sem rolagem horizontal).
3. Em um card com observação longa, toca em `"Ver mais"` para ler o texto completo no próprio card e recolhe em `"Ver menos"`.
4. **Clímax:** Lucas localiza o lançamento antigo sem abrir formulário de edição só para leitura.
- *Falha:* se nenhum item existir no período filtrado, o `Empty State Block` orienta a criar uma despesa ou alterar o filtro.

### Flow 4: Editar e Excluir Movimentação e Excluir Conta com Segurança — `UJ-2` / `UJ-1` (Lucas)
1. No último card da lista mobile de Despesas Variáveis (acima da `Bottom Navigation`), Lucas toca no botão do `ActionMenu`.
2. O menu via portal abre para cima automaticamente para não colidir com a barra inferior; Lucas escolhe `"Editar"`, altera `"Nº Parcelas"`, vê o `Calculation Preview` recalcular e salva. Em seguida, exclui uma despesa obsoleta via `ActionMenu` → `DeleteConfirmModal` (com foco devolvido ao item vizinho e Consolidação recalculada).
3. Na tela de Contas, Lucas abre o `ActionMenu` de uma conta sem uso e toca em `"Excluir"`; o `DeleteConfirmModal` abre como bottom sheet nomeando a conta (foco inicial em `"Cancelar"`).
4. **Clímax:** Ao confirmar, o sistema remove a conta da lista e exibe um `Toast` de confirmação sem toques acidentais nem cortes na barra inferior.
- *Falha:* se Lucas tentar excluir uma conta vinculada a movimentações, o erro aparece inline no `DeleteConfirmModal` (`role="alert"`) informando o bloqueio por vínculos ativos (`"Não é possível realizar a operação devido a vínculos ativos ou restrições de integridade."`) e mantendo `"Cancelar"` acessível.

### Flow 5: Analisar Projeção 24 Meses, Receitas e Tabelas no Desktop — `UJ-3` / `UJ-4` / `UJ-5` / `FR33` (Beatriz)
1. Beatriz abre o Aureus no computador (`>= 768px`) direto na Consolidação; enquanto os dados carregam, `Header`, `Pill Navigation`, `ConsolidacaoToolbar` e cabeçalho dos 24 meses já aparecem reais (com skeleton independente nos blocos de categorias se atrasarem).
2. Ela recolhe `"Receitas por Conta"`, navega horizontalmente até o segundo ano (por rolagem ou teclado na região da tabela) e alterna `"Ocultar tudo"`.
3. Pela `Pill Navigation`, visita `"Despesas Fixas"` (editando um valor na `CRUD Table` em modal centralizado mantendo `selectedMonth`) e `"Receitas Fixas"` / `"Receitas Variáveis"`, onde registra uma entrada à vista (`Nº Parcelas = 1`, badge `"À vista"`, `Calculation Preview` em paleta teal sem campos de compra).
4. **Clímax:** Beatriz volta à Consolidação e confere em segundos o reflexo da receita à vista e do ajuste fixo ao longo dos 24 meses.
- *Falha:* se a consulta falhar, o erro aparece com `role="alert"`; se a sessão expirar (`401`), o aplicativo limpa o cache e redireciona para `/login`.

### Flow 6: Experimentar o Modo Demonstração no Celular, Simular Parcela e Restaurar Exemplo — `FR65` / `UX-DR20` (Tiago)
1. Tiago toca em `"Testar sem login"` na Landing Page (ou no `Login Card` em `/login`) pelo celular (`< 768px`), acessando `/demonstracao`.
2. Após o skeleton neutro confirmar ausência de sessão, o aplicativo redireciona para `/demonstracao/consolidacao` sem chamadas `/api` de negócio, exibindo `DemoBanner` no extremo topo do shell acima do `Header` (avatar visitante) e os 4 blocos `Data Block Card` populados para `M0` com zero rolagem horizontal.
3. Tiago avança meses pelos botões `<` e `>` até após a quitação da compra parcelada curta e nota o salto imediato na `"Sobra do Mês"` e na `"Sobra Retroativa Acumulada"`.
4. Ele vai a `"Despesas Variáveis"` pela `Bottom Navigation`, registra uma compra parcelada no bottom sheet com recálculo instantâneo, expande uma observação longa via `"Ver mais"` e confere a Consolidação atualizada em memória efêmera.
5. **Clímax:** Tiago toca em `"Restaurar exemplo"` no `DemoBanner`, confirma no `DemoRestoreModal` (foco inicial em `"Cancelar"`), recebe o `Toast` canônico posicionado acima da `Bottom Navigation` (sem encobrir o botão recém-focado) com o cenário limpo em `M0` e toca em `"Entrar com Google"` para criar sua conta real.
- *Falha / Caso de borda:* recarregar com `F5` reinicia o cenário limpo preservando a rota `/demonstracao/*`; abrir `/demonstracao/*` com `AUREUS_SESSION` válida redireciona imediatamente para `/`; se a checagem inicial de sessão falhar por indisponibilidade de rede, a demonstração ainda carrega em memória efêmera.

### Flow 7: Validar 24 Meses, Vínculo Referencial e Dependências Ausentes no Desktop em Demonstração — `FR65` / `UX-DR20` (Helena)
1. Helena clica em `"Testar sem login"` em `/login` no computador (`>= 768px`) e cai em `/demonstracao/consolidacao`, vendo o `DemoBanner` acima do `Header` e a `Consolidacao Grid (24 Meses)` preenchida com o cenário inicial `M0`.
2. Pelo menu do avatar visitante no `Header`, navega para `/demonstracao/contas` e tenta excluir `"Cartão de Crédito"`: o `DeleteConfirmModal` bloqueia a remoção com erro inline (`role="alert"`) exibindo a mesma mensagem de vínculos ativos do app autenticado; em seguida, exclui `"Reserva"` (sem vínculos) recebendo confirmação via `Toast`.
3. Helena remove os lançamentos e contas restantes e clica no logotipo `"Aureus"` (voltando a `/demonstracao/consolidacao`): `RequiresDependencies` bloqueia a tela com atalho para `/demonstracao/contas` e retorno automático.
4. **Clímax:** Com um clique em `"Restaurar exemplo"` e confirmação no `DemoRestoreModal`, Helena recupera instantaneamente o cenário completo de 24 meses (com confirmação via `Toast` no canto inferior direito), validando as regras de negócio do Aureus sem criar conta — e sai pelo menu do avatar em `"Voltar ao login"`, descartando o estado efêmero e `selectedMonth`.
- *Falha / Caso de borda:* acessar uma subrota inexistente como `/demonstracao/inexistente` exibe `"404 - Página não encontrada"` dentro do shell de demonstração (mantendo `DemoBanner` e navegação funcionais); confirmar `"Restaurar exemplo"` a partir dessa tela `404` redireciona para `/demonstracao/consolidacao`.
