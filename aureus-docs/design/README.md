# Design e Mockups no Paper

Este diretório reúne os **mockups de alta fidelidade** e o registro do sistema visual do **Aureus**, mantidos no **Paper** (`paper.design`) para garantir previsibilidade visual antes de transformar novas telas em código.

> **Nota sobre portfólio e fidelidade:** as imagens abaixo são **mockups de design exportados do Paper** (usando dados fictícios coerentes e os tokens reais da aplicação), e não capturas do app rodando em produção. Screenshots reais da aplicação entram separadamente na vitrine principal do repositório.

## Organização no Paper

O workspace do projeto segue a mesma nomenclatura do repositório GitHub, crescendo sob demanda sem pastas vazias especulativas:

- Pasta raiz: `projeto-aureus`
  - Subpasta `web/`
    - Subpasta `desktop/`
      - Arquivo [`Tema Claro`](https://app.paper.design/file/01MAWK1730NAHA4G1PQT88TGWN)
        - `Tokens` — paleta, acentos de módulo, blocos semânticos da Consolidação, tipografia (`Plus Jakarta Sans`) e raios (62 tokens sincronizados com `aureus-frontend-web/src/index.css` e `DESIGN.md`).
        - `Telas` — baseline visual da V1 com 1 tela representativa por molde estrutural (4 telas principais).
        - `Estados e Modais` — modais, estados vazios, pré-requisitos, erro/404 e menus contextuais já existentes; receberá também os skeletons estruturais (`UX-DR15`) no Épico 8 e a variação do Modo Demonstração no Épico 10.
      - Arquivo `Tema Escuro` *(reservado para a V2)*.
    - Subpasta `mobile/` *(a criar no Épico 8, clonando os 62 tokens de `desktop/Tema Claro`)*
      - Arquivo `Tema Claro` (`Tokens`, `Telas`, `Estados e Modais`) — mockups mobile e skeletons do Épico 8 e variações mobile do Épico 10.
    - Subpasta `landing-page/` ou arquivo `Landing Page` *(a criar no Épico 11)* — vitrine comercial `.com.br`.
  - Subpasta `flutter/` *(somente quando o cliente multiplataforma for iniciado na V2)*.

## Regra de Governança (Fluxo Híbrido)

1. **Baseline por molde (sem repetição):** o desktop já implementado foi registrado por família estrutural — 4 moldes de tela principal e 4 pranchas de modais/estados — em vez de duplicar telas idênticas (como Contas/Categorias ou Receitas/Despesas Fixas).
2. **Mockup antes do código nos épicos de interface:** antes de abrir a branch de código dos **Épicos 8 (Mobile e Skeletons)**, **10 (Modo Demonstração)** e **11 (Landing Page)**, as novas telas passam por mockup de alta fidelidade e aprovação visual no Paper. Essa etapa só pode ser dispensada mediante **autorização explícita do usuário humano** — agentes não têm autonomia para decidir pular o Paper por conta própria.
3. **Fonte de verdade pós-merge:** antes da implementação, o Paper é o contrato visual; após o código entrar na `main`, o código em produção passa a ser a fonte de verdade. O Paper só volta a ser atualizado quando houver mudança estrutural de layout ou criação de nova tela.

## Tokens (Tema Claro)

Paleta da marca (`#004D40` / `#FFB300`), acentos por módulo (azul para Consolidação e Cadastros, vermelho/rosa para Despesas, verde-petróleo para Receitas), blocos semânticos da matriz 24 meses, escala `Plus Jakarta Sans` com números tabulares e raios.

![Aureus Design Tokens (Tema Claro)](./mockups/tokens-light.webp)

## Desktop Claro — 4 Moldes Principais

### 01 — Login (`/login`)

Molde isolado de entrada sem navegação, autenticado via Google OAuth 2.0 (receberá o botão `"Testar sem login"` no Épico 10).

![Mockup Desktop — Login](./mockups/desktop-01-login.webp)

### 02 — Consolidação (`/`)

Painel principal de projeção de 24 meses com barra temporal, alternância de colapso global, cinco blocos semânticos (`Receitas por Conta`, `Despesas por Conta`, `Categorias R$`, `Categorias %`, `Resumo Geral`) e barra de rolagem horizontal dedicada abaixo das colunas de meses.

![Mockup Desktop — Consolidação](./mockups/desktop-02-consolidacao.webp)

### 03 — Lançamentos Variáveis (`/despesas-variaveis`)

Molde mais completo de tabela de lançamentos (cobre estruturalmente também Receitas Variáveis e, em versão simplificada sem parcelamento nem filtro `Ver Todos`, Despesas Fixas e Receitas Fixas).

![Mockup Desktop — Despesas Variáveis](./mockups/desktop-03-despesas-variaveis.webp)

### 04 — Cadastros Simples (`/contas`)

Molde de tabela de duas colunas com acento azul e menu contextual de ações (cobre também `/categorias`).

![Mockup Desktop — Contas](./mockups/desktop-04-contas.webp)

## Estados e Modais — Baseline Desktop

### 01 — Modal de Lançamento Variável

Molde de formulário em duas colunas com cálculo prévio de valor total, seletores de mês (`MonthPicker`) e data (`DatePicker`) e contador de caracteres nas observações.

![Mockup Desktop — Modal Nova Despesa Variável](./mockups/estados-01-modal-despesa-variavel.webp)

### 02 — Modal de Confirmação de Exclusão (`DeleteConfirmModal`)

Variantes padrão de confirmação e bloqueio por integridade referencial (`ON DELETE RESTRICT`, erro `400`).

![Mockup Desktop — Modal Confirmar Exclusão](./mockups/estados-02-modal-exclusao.webp)

### 03 — Estados Vazios e Dependências (`EmptyState` e `RequiresDependencies`)

Lista vazia em movimentações e cadastros, tela de pré-requisitos sem conta/categoria cadastrada e fallback de falha ao carregar a API.

![Mockup Desktop — Estados Vazios e Dependências](./mockups/estados-03-vazios-dependencias.webp)

### 04 — Estados de Erro, 404 e Menus Contextuais

Fallback de falha de renderização (`ErrorBoundary`), rota `404`, menu do usuário no cabeçalho, `ActionMenu` de tabela e popover do seletor de mês da Consolidação.

![Mockup Desktop — Estados de Erro e Menus](./mockups/estados-04-erros-menus.webp)
