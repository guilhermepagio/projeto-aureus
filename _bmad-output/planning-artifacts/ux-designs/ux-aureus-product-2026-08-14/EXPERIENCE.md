---
name: Aureus
status: final
updated: "2026-12-01"
sources:
  - ../../product/prd.md
  - ../../product/brief.md
  - ../../epics.md
  - ../../roteiro-epicos-v1-finalizacao.md
---

# Aureus — Experience Spine

## Foundation

O Aureus é uma aplicação web responsiva de finanças pessoais construída em React com Tailwind CSS v4. O contrato visual, cores, tipografia, bordas e dimensões residem em [DESIGN.md](DESIGN.md); este documento define a arquitetura de informação, comportamento responsivo, estados, interações, acessibilidade e jornadas.

O sistema sincroniza o contexto mensal (`selectedMonth`): o mês base selecionado na Consolidação filtra automaticamente as telas de lançamentos variáveis, salvo quando o filtro global "Ver Todos" está ativo. O breakpoint `md` em `768px` separa a experiência mobile (`< 768px`, até `767px`) da experiência tablet/desktop (`>= 768px`). Não há drawer lateral nem formulários inline nas listagens: criar ou editar itens abre sempre um modal (`>= 768px`) ou bottom sheet (`< 768px`). Em caso de conflito com os protótipos históricos em `mockups/`, prevalecem [DESIGN.md](DESIGN.md) e este documento.

## Information Architecture

| Superfície | Acesso a partir de | Finalidade |
| :--- | :--- | :--- |
| **Login** | Sessão não autenticada (`/login`) | Autenticação via Google OAuth 2.0 |
| **Consolidação** | Aba inicial (`/`) | Visão analítica (24 meses em `>= 768px`, 1 mês por vez em `< 768px`) |
| **Despesas Variáveis** | Navegação principal (`/despesas-variaveis`) | Compras pontuais e parcelamentos |
| **Despesas Fixas** | Navegação principal (`/despesas-fixas`) | Gastos recorrentes mensais |
| **Receitas Fixas** | Navegação principal (`/receitas-fixas`) | Entradas recorrentes mensais |
| **Receitas Variáveis** | Navegação principal (`/receitas-variaveis`) | Entradas eventuais ou parceladas |
| **Contas** | Menu do avatar no Header (`/contas`) | Cadastro de contas e cartões |
| **Categorias** | Menu do avatar no Header (`/categorias`) | Cadastro de categorias de despesa |
| **Página não encontrada** | Rota inexistente (`*`) | Fallback protegido exibindo aviso "404 - Página não encontrada" |

## Voice and Tone

Linguagem direta, profissional e exclusivamente em Português BR (sem internacionalização na V1), usando termos financeiros cotidianos.

| Fazer | Não Fazer |
| :--- | :--- |
| "Sobra do Mês", "Sobra Retroativa Acumulada" | Jargão contábil complexo ou siglas opacas |
| "Nenhuma despesa para o mês selecionado." | "Ops! Nada por aqui ainda! 🎉" |
| "Ver mais" / "Ver menos" | Botões prolixos como "Expandir observações completas" |
| "Tem certeza de que deseja excluir ...? Esta ação não poderá ser desfeita." | Confirmar exclusão sem nomear o item |
| "Erro ao carregar dados. Tente novamente." | Códigos técnicos crus expostos ao usuário |

## Component Patterns

| Componente | Onde aparece | Regras de Comportamento |
| :--- | :--- | :--- |
| **Header** | Shell autenticado | Logotipo "Aureus" funciona como link/botão para `/`. Menu do avatar abre dropdown com Contas, Categorias e Sair, com fechamento por clique fora, `Escape` e `Tab`, navegação por setas e retorno do foco ao avatar; "Sair" limpa cache de consultas e estado de sessão. |
| **Pill Navigation** | Header (`>= 768px`) | Alterna entre as 5 abas principais mantendo `selectedMonth` sincronizado. |
| **Bottom Navigation** | Rodapé fixo (`< 768px`) | Alterna entre as 5 abas sem causar overflow horizontal em `360px`, com indicador visual não cromático na aba ativa e altura flexível para acomodar rótulos em duas linhas ou ampliação de texto. |
| **Login Card** | Tela `/login` | Dispara o fluxo OAuth 2.0 pelo botão "Entrar com Google" e redireciona para `/` assim que a sessão é validada. |
| **Page Action Button** | Cabeçalho dos 6 cadastros | Único gatilho primário de criação na página; abre o modal ou bottom sheet de cadastro. |
| **ConsolidacaoToolbar** | Consolidação | Permite avançar/voltar um mês (`<` e `>`), abrir o `Picker Dialog` pelo seletor `Mês Ano`, retornar ao mês corrente em "Mês Atual" e recolher/expandir todos os blocos via switch "Ocultar tudo". |
| **Consolidacao Grid (24 Meses)** | Consolidação (`>= 768px`) | Matriz somente leitura de 24 meses com primeira coluna sticky e barra de rolagem horizontal acoplada abaixo das colunas mensais (composição em [Consolidação Desktop](mockups/consolidacao-desktop.html)). Mantém linhas zeradas e permite recolher cada bloco individualmente ou via "Ocultar tudo". |
| **Data Block Card** | Consolidação (`< 768px`) | Exibe 1 mês por vez (`selectedMonth`) em 4 cards verticais recolhíveis listados abaixo (composição base em [Consolidação Mobile](mockups/consolidacao-mobile.html), sem swipe). Oculta contas ou categorias com R$ 0,00 no mês; se todo o bloco ficar vazio no período, exibe uma mensagem discreta. |
| **CRUD Table** | 6 cadastros (`>= 768px`) | Tabela desktop com `table-layout: fixed`, cabeçalho sticky e coluna de ações sticky à direita; observações longas truncam em 3 linhas com `title` nativo. |
| **CRUD Mobile Card** | 6 cadastros (`< 768px`) | Lista vertical de 1 coluna com os campos definidos por domínio logo abaixo (evolução de [Despesas Mobile](mockups/registro-despesas-mobile.html), substituindo formulário inline e botões no rodapé). Tocar no corpo do card não abre edição. |
| **Global Filter Toggle** | Despesas/Receitas Variáveis | Switch rotulado "Ver Todos" que alterna entre filtrar pelo mês selecionado (`selectedMonth` entre `dataInicio` e `dataFim`) e exibir o histórico completo. |
| **Form Input** | Modais de formulário | Aplica `inputMode` apropriado (numérico em valores), limpa o erro do campo ao editar, valida campos obrigatórios no envio/blur e bloqueia submissão com erros. |
| **Calculation Preview** | Formulários variáveis | Recalcula e anuncia "Valor Total" e "Última Parcela" instantaneamente ao alterar "Valor Parcela", "Qtd. Parcelas" ou "Primeira Parcela"; criações enviam `Idempotency-Key` e bloqueiam duplo envio durante mutação. |
| **Modal / Bottom Sheet** | Formulários | No desktop abre como modal centralizado; no mobile abre como bottom sheet ancorado na base. Bloqueia fechamento enquanto uma mutação estiver em andamento. |
| **DeleteConfirmModal** | Exclusão nos 6 cadastros | Confirma exclusão nomeando o item via `aria-describedby`. Em Contas e Categorias, exibe erro inline (incluindo contagem de vínculos quando retornada) caso haja movimentações associadas, mantendo a opção de cancelar. |
| **Picker Dialog** | Formulários e ConsolidacaoToolbar | Reúne `DatePicker` e `MonthPicker` (inclusive na toolbar da Consolidação). Desktop usa popover ancorado via portal; mobile abre diálogo/sheet compacto dentro da viewport. O botão "Limpar data" fica como elemento irmão do gatilho (nunca aninhado dentro de outro botão). |
| **ActionMenu** | Tabelas e Cards CRUD | Abre menu via portal com "Editar" e "Excluir". Posiciona-se por coordenadas fixas da viewport com trava lateral e inversão automática para cima quando próximo à `Bottom Navigation`; fecha com `Escape`, `Tab` ou clique fora. |
| **Empty State Block** | 6 cadastros | Exibido quando não há itens cadastrados ou correspondentes ao mês filtrado, com botão primário para abrir o cadastro. |
| **RequiresDependencies** | Guarda de rotas (`/`, Despesas e Receitas) | Verifica existência de ao menos uma Conta e uma Categoria antes de montar a tela; quando faltam dependências, exibe atalhos diretos de cadastro. |
| **Toast** | Feedback global | Notificações não bloqueantes; toasts de erro permanecem visíveis por tempo estendido ou oferecem fechamento explícito para leitura acessível. |
| **Loading Skeleton** | Sessão, Consolidação e Cadastros | Substitui textos soltos `"Carregando..."` por skeletons estruturais compatíveis com o layout real de cada viewport. |

Detalhamento dos 4 blocos de **Data Block Card** (Consolidação Mobile `< 768px`):
1. **Resumo Geral** (no topo): Total Gasto no Mês, Sobra do Mês e Sobra Retroativa Acumulada.
2. **Receitas por Conta**: exibe o total do mês no cabeçalho e lista as contas com receita no período.
3. **Despesas por Conta**: exibe o total do mês no cabeçalho e lista as contas com despesa no período.
4. **Despesas por Categoria** (bloco único no mobile): exibe valor em R$ e percentual alinhados na mesma linha por categoria.

Detalhamento das 3 variantes de **CRUD Mobile Card** (`< 768px`):
- **Contas e Categorias**: Descrição + `ActionMenu` no topo; Observações abaixo quando preenchidas.
- **Despesas Fixas e Receitas Fixas**: Descrição + Valor + `ActionMenu` no topo; `Conta • Categoria` e Observações abaixo.
- **Despesas Variáveis e Receitas Variáveis**: Descrição + `Valor Parcela` + badge (`Nx` ou `À vista`) + `ActionMenu` no topo; `Conta • Categoria`, vigência e `Valor Total` quando parcelado; `Data da Compra` e `Local da Compra` (em Despesas Variáveis, quando preenchidos); e Observações abaixo. Em todas as variantes, observações vazias são omitidas e observações com mais de 2 linhas oferecem toggle inline `"Ver mais"` / `"Ver menos"`.

## State Patterns

| Estado | Superfície | Tratamento |
| :--- | :--- | :--- |
| **Checagem de sessão (Login)** | Tela `/login` (`isLoading`) | `Login Card` mantém dimensões finais com barras skeleton no lugar de título, subtítulo e botão Google. |
| **Checagem de sessão (Rota protegida)** | `App` (`ProtectedRoute`) | Durante validação inicial de sessão sem confirmação prévia, exibe skeleton neutro de shell/conteúdo (sem expor dados privados antes do redirecionamento para `/login`). |
| **Checagem de dependências** | `RequiresDependencies` | Mantém o shell visível (`Header` + `Pill Navigation` ou `Bottom Navigation`) e renderiza no `<main>` o skeleton correspondente à rota atual. |
| **Carregamento da Consolidação** | Consolidação (`>= 768px` e `< 768px`) | `ConsolidacaoToolbar` real permanece visível (o mês selecionado já está em estado local). Desktop preserva cabeçalho real de 24 meses e preenche o corpo com blocos e linhas skeleton (se apenas as categorias estiverem carregando, só `Categorias (R$)` e `Categorias (%)` exibem skeleton). Mobile exibe 4 cards skeleton na ordem validada. |
| **Carregamento de cadastros** | 6 páginas CRUD | Cabeçalho real da página permanece visível. Área de listagem exibe 5–6 linhas skeleton proporcionais às colunas no desktop (`>= 768px`) e 4 cards verticais skeleton no mobile (`< 768px`) espelhando o formato de Contas/Categorias (simples), Fixas ou Variáveis. |
| **Dependências ausentes** | `RequiresDependencies` | Bloqueia Consolidação e telas de movimentação (Despesas e Receitas) e exibe chamada direta para "Cadastrar Conta", "Cadastrar Categoria" ou ambas, com retorno automático após o cadastro. |
| **Lista vazia / Mês sem itens** | 6 cadastros e Consolidação mobile | Listas exibem `Empty State Block` com botão primário (CTA) na cor do domínio; apenas na Consolidação mobile (`< 768px`), blocos sem valores no mês exibem aviso discreto dentro do card (desktop preserva linhas zeradas). |
| **Erro de carregamento / Offline** | `RequiresDependencies`, Consolidação e 6 cadastros | Mensagem de erro clara (`role="alert"`) com ação para tentar novamente quando aplicável; falhas de rede não apagam dados já visíveis quando houver cache válido. |
| **Erro de validação em campo** | Formulários | Borda vermelha no campo, `aria-invalid="true"` e alerta inline (`role="alert"`); envio bloqueado enquanto houver campo inválido. |
| **Erro de submissão (POST/PUT)** | `Modal / Bottom Sheet` | Mantém o modal ou bottom sheet aberto preservando os valores digitados para nova tentativa, exibe erro via `role="alert"` ou `Toast` e preserva o ciclo de `Idempotency-Key` em criações. |
| **Erro OAuth / Sessão expirada (401)** | `Login` e global (`App`) | Falha no retorno OAuth (`?error`) exibe `Toast` de erro em `/login` e limpa o parâmetro da URL. Erro `401` em uso cancela consultas em voo, limpa cache/sessão e redireciona para `/login`. |
| **Sucesso em mutação** | Global | Fecha modal ou bottom sheet, invalida caches relevantes e exibe `Toast` de confirmação. |
| **Ação destrutiva** | `DeleteConfirmModal` | Exige confirmação explícita nomeando o item; exibe erro inline com `role="alert"` no modal ou bottom sheet se a exclusão falhar. |

## Interaction Primitives

- **Navegação mensal exclusiva por botões (Consolidação Mobile)**: a troca de mês ocorre exclusivamente por clique/toque nos botões `<`, `>`, seletor `Mês Ano` (via `Picker Dialog`) e "Mês Atual".
- **Precedência de camadas e teclado**: ao abrir `Picker Dialog` ou `ActionMenu`, o foco move-se para dentro do portal e retorna ao gatilho ao fechar. `Escape` fecha apenas a camada superior ativa antes de alcançar o `Modal / Bottom Sheet` pai (interceptando na fase de captura). Setas `ArrowUp`/`ArrowDown`/`Home`/`End` navegam pelos itens do `ActionMenu` e do menu do `Header`.

## Accessibility Floor

- **Foco e Focus Trapping**: anéis visíveis de foco conforme [DESIGN.md](DESIGN.md); `Modal / Bottom Sheet`, `DeleteConfirmModal` e `Picker Dialog` prendem `Tab`/`Shift+Tab` enquanto abertos e devolvem o foco ao gatilho ao fechar.
- **Alvos táteis e tipografia móvel**: controles e inputs no celular seguem os mínimos de tamanho e fonte definidos em [DESIGN.md](DESIGN.md) para impedir zoom automático no iOS Safari e garantir conforto no toque.
- **Switches e controles expansíveis**: switches `"Ver Todos"` e `"Ocultar tudo"` usam `<button type="button" role="switch" aria-checked>` vinculados ao rótulo visível via `aria-labelledby` (conformidade WCAG Label in Name). Botões `"Ver mais"` / `"Ver menos"` em cards mobile usam `aria-expanded`, `aria-controls` e `aria-label` contextual com o título do registro.
- **Semântica da Consolidação**: a matriz desktop de 24 meses utiliza semântica nativa de `<table>` somente leitura (com `<caption class="sr-only">`, `<th scope="col">`, `<th scope="colgroup">`, `<th scope="row">` nos nomes de linhas e linhas separadoras decorativas marcadas com `aria-hidden="true"`), substituindo o uso anterior incompleto de `role="grid"`. Cabeçalhos de bloco recolhíveis usam `<button type="button" aria-expanded aria-controls>` dentro de `<th scope="row">` (desktop) ou dentro de headings (cards mobile), nunca `<tr role="button">`.
- **Skeletons e leitores de tela**: cada região lógica em carregamento expõe um único `role="status"` (`aria-live="polite"`) com `aria-busy="true"` e texto `sr-only` descritivo (evitando anúncios duplicados em listas de cards), com os blocos visuais do skeleton marcados com `aria-hidden="true"`.
- **Redução de movimento**: `prefers-reduced-motion: reduce` desativa pulso de skeletons, transições CSS, animações de `Toast` e substitui rolagem suave programática (`scrollTo`) por rolagem instantânea.
- **Contraste não exclusivo**: erros usam borda, texto e `role="alert"`; saldos negativos trazem sinal `-` explícito; a `Bottom Navigation` combina ícone/cor com marcador visual não cromático.

## Responsive & Platform

| Viewport | Comportamento Estrutural |
| :--- | :--- |
| **`>= 768px` (Tablet e Desktop)** | Header em grid de 3 colunas com `Pill Navigation` central. Consolidação exibe matriz de 24 meses com primeira coluna sticky e barra de rolagem horizontal acoplada. Os 6 cadastros exibem tabelas completas. Modais centralizados e pickers em popover ancorado. |
| **`< 768px` (Mobile até `767px`)** | Header flexível (`logo` + `avatar`). `Bottom Navigation` fixa na base. `<main>` permite rolagem vertical (`overflow-y-auto overflow-x-hidden`) com margem inferior dinâmica para a barra fixa e área segura do sistema operacional. Raiz sem rolagem horizontal (`scrollWidth <= innerWidth`), com `100dvh` e `viewport-fit=cover` conforme [DESIGN.md](DESIGN.md). |

Regras estruturais adicionais em `< 768px`:
- **Toolbars de CRUD**: Contas, Categorias e Fixas mantêm título + `Page Action Button` na mesma linha; Despesas Variáveis e Receitas Variáveis quebram para 2 linhas (título + botão na linha 1; toggle "Ver Todos" na linha 2).
- **Formulários no Bottom Sheet**: altura inicial do campo de observações reduzida (4 linhas em Contas/Categorias); pares com rótulos ou valores longos (`Conta`/`Categoria`, `Local da Compra`/`Data da Compra`, `Primeira Parcela`/`Última Parcela`) empilham em 1 coluna, mantendo lado a lado apenas `Valor Parcela` + `Qtd. Parcelas`.

## Inspiration & Anti-patterns

- **Inspirações**: simplicidade visual e objetividade estrutural estilo Duolingo (cartões limpos e escaneáveis) aliada à clareza tátil e minimalismo funcional alinhado à filosofia da Apple.
- **Padrões banidos na V1**:
  - Gestos de swipe horizontal para trocar de mês na Consolidação (evita conflito com o gesto nativo de voltar página do navegador móvel).
  - Rolagem horizontal em viewports `< 768px`.
  - Botão flutuante (FAB) sobreposto aos cards no mobile (substituído pelo `Page Action Button` no cabeçalho).
  - Formulários inline nas telas de listagem.
  - Gradientes shimmer em skeletons e contadores numéricos animados.

## Key Flows

Os fluxos abaixo ilustram as jornadas ponta a ponta nas duas superfícies (mobile `< 768px` e desktop `>= 768px`) usando personas ilustrativas (`Marina`, `Rafael`, `Camila`, `Lucas` e `Beatriz`).

### Flow 0: Autenticação, Primeiro Acesso sem Dependências e Logout (Marina)
1. Marina abre o Aureus no celular e vê o skeleton neutro enquanto o app valida a sessão.
2. Sem sessão ativa, o `Login Card` aparece no mesmo espaço e Marina toca em "Entrar com Google".
3. Após o OAuth, o shell fixa `Header` e `Bottom Navigation` e `RequiresDependencies` exibe o skeleton de carregamento até verificar Contas e Categorias.
4. Como é seu primeiro acesso, `RequiresDependencies` bloqueia a Consolidação e oferece "Cadastrar Conta" e "Cadastrar Categoria"; Marina cadastra ambos navegando pelos atalhos (ou pelo menu do avatar no `Header`) e retorna automaticamente à tela de origem.
5. **Clímax:** Com as dependências criadas, a Consolidação carrega normalmente; ao encerrar o dia, Marina abre o menu do avatar e toca em "Sair", limpando cache e retornando ao `/login`.
- *Falha:* se falharem a validação ou o OAuth (`?error`), um `Toast` centralizado exibe o erro no `/login` e o card permanece utilizável.

### Flow 1: Analisar Consolidação Mobile por Botões (Rafael)
1. Rafael abre a Consolidação no celular (`< 768px`).
2. Ele vê no topo o card **Resumo Geral**, seguido por **Receitas por Conta** (total no cabeçalho), **Despesas por Conta** (total no cabeçalho) e **Despesas por Categoria** (valor e percentual na mesma linha), filtrados para o mês atual e sem linhas zeradas.
3. Ele toca no botão `>` para avançar um mês sem interferência de swipe e depois toca em `Mês Ano` para saltar direto para dezembro pelo `Picker Dialog` em sheet compacto.
4. **Clímax:** Em segundos Rafael compara a sobra projetada de dezembro e retorna com um toque em "Mês Atual".
- *Falha:* em falha de rede na consulta principal ou de categorias, o bloco afetado exibe mensagem de erro clara (`role="alert"`) sem quebrar a barra de navegação.

### Flow 2: Registrar Despesa Variável Parcelada via Bottom Sheet (Camila)
1. Camila acessa "Despesas Variáveis" na `Bottom Navigation` e toca em "+ Nova Despesa" no cabeçalho.
2. O bottom sheet sobe ancorado à base com campos de 16px e pares largos empilhados em 1 coluna.
3. Camila preenche descrição, seleciona Conta e Categoria, informa `Valor Parcela` e `Qtd. Parcelas` (`12`), escolhe `Primeira Parcela` no `Picker Dialog` de mês e `Data da Compra` no `Picker Dialog` de data.
4. O `Calculation Preview` exibe instantaneamente o Valor Total e a Última Parcela.
5. **Clímax:** Camila toca em "Salvar" (posicionado acima da área segura inferior); o bottom sheet fecha, um `Toast` confirma e o novo card surge com badge `12x` e vigência resumida.
- *Falha:* se Camila esquecer Categoria, o bottom sheet permanece aberto e o campo exibe borda vermelha com alerta inline; se ela apertar `Escape` dentro do `Picker Dialog`, apenas o seletor fecha; se a API falhar no `POST`, os dados preenchidos são preservados para nova tentativa.

### Flow 3: Consultar Cards Mobile, Expandir Observações e Alternar Filtro (Lucas)
1. Lucas abre "Despesas Variáveis" no celular, vendo o switch "Ver Todos" na segunda linha da toolbar.
2. Ele ativa "Ver Todos" e rola verticalmente os cards de 1 coluna (sem scroll horizontal).
3. Em um card com observação longa, toca em `"Ver mais"` para ler o texto completo no próprio card e recolhe em `"Ver menos"`.
4. **Clímax:** Lucas localiza o lançamento antigo sem abrir formulário de edição só para leitura.
- *Falha:* se nenhum item existir no período filtrado, o `Empty State Block` orienta a criar uma despesa ou alterar o filtro.

### Flow 4: Editar Movimentação e Excluir Conta com Segurança (Lucas)
1. No último card da lista mobile de Despesas Variáveis (acima da `Bottom Navigation`), Lucas toca no botão do `ActionMenu`.
2. O menu via portal abre para cima automaticamente para não colidir com a barra inferior, alinhado dentro da borda direita; Lucas escolhe "Editar", altera `Qtd. Parcelas`, vê o `Calculation Preview` recalcular e salva.
3. Em seguida, na tela de Contas, Lucas abre o `ActionMenu` de uma conta sem uso e toca em "Excluir"; o `DeleteConfirmModal` abre como bottom sheet nomeando a conta.
4. **Clímax:** Ao confirmar, o sistema remove a conta da lista e exibe um `Toast` de confirmação sem toques acidentais nem cortes na barra inferior.
- *Falha:* se Lucas tentar excluir uma conta vinculada a despesas/receitas, a mensagem de erro aparece inline no `DeleteConfirmModal` informando o bloqueio (com contagem de vínculos, quando disponível) e mantendo o botão de cancelar acessível.

### Flow 5: Analisar Projeção 24 Meses e Manter Tabelas no Desktop (Beatriz)
1. Beatriz abre o Aureus no computador (`>= 768px`) direto na Consolidação.
2. Enquanto os dados carregam, o `Header`, a `Pill Navigation`, a `ConsolidacaoToolbar` e o cabeçalho dos 24 meses já aparecem reais; se a consulta de categorias demorar mais que a de contas, apenas os blocos `Categorias (R$)` e `Categorias (%)` permanecem com skeleton dentro da grade.
3. Beatriz recolhe "Receitas por Conta" clicando no cabeçalho do bloco, desliza pela barra horizontal acoplada até o segundo ano e alterna "Ocultar tudo".
4. **Clímax:** Com um clique na `Pill Navigation`, ela vai para "Despesas Fixas", consulta os registros na `CRUD Table` completa com ações na coluna sticky à direita e edita um valor em modal centralizado mantendo o mesmo `selectedMonth`.
- *Falha:* se a consulta falhar ou a sessão expirar (`401`), o erro aparece com `role="alert"` ou redireciona com limpeza de cache para `/login`.
