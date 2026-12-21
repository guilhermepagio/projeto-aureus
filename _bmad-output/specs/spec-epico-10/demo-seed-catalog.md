# Catálogo da Carga Inicial (`createDemoSeed(M0)`) e Mensagens de Erro do Motor Demo

Companion normativo de [SPEC.md](SPEC.md) (`CAP-3`, `CAP-4`). Fecha os itens delegados em `ARCHITECTURE-SPINE.md` (`Deferred` do Épico 10 — `AD-19`, `AD-20`).

---

## 1. Convenções Temporais de `createDemoSeed(M0)`

- **Entrada:** `referenceMonth` (`M0`) no formato `'YYYY-MM'` (gerado dinamicamente por `getCurrentMonth()` na montagem do `DemoScope` ou confirmação do `DemoRestoreModal`, usando o mesmo `baseMonth` passado a `monthStore.reset(baseMonth)`).
- **Helpers puros de calendário (`AD-20`):** toda soma/subtração de meses (`addMonths(ym, delta)`) opera exclusivamente sobre inteiros `(year, month)` sem `new Date(isoString)` nem `Date.setMonth()`.
- **Datas de competência:** `M+k` denota `addMonths(M0, k)` no formato `'YYYY-MM'`; datas ISO de vigência usam sempre o dia `01` (`'YYYY-MM-01'`).
- **Datas de compra (`dataCompra`):** usam sempre dias `<= 28` (`05`, `12`, `18`), garantindo validade em todos os meses do calendário (inclusive fevereiro em anos bissextos e não-bissextos).
- **Sequência de IDs:** cada coleção inicia seus IDs sequenciais em `1..N` conforme as tabelas abaixo; novos registros criados pelo visitante recebem `maxId + 1` na respectiva coleção.

---

## 2. Composição Numérica Literal Completa

### 2.1 Contas (3 registros — limite DTO `descricao <= 20`, `observacoes <= 300`)

| ID | Descrição | Chars | Observações | Vínculos iniciais (4 coleções) | Papel no cenário |
| :-: | :--- | :-: | :--- | :-: | :--- |
| `1` | `Conta Corrente` | 14/20 | `Conta principal para salário e contas fixas mensais.` | **5** (`1 RF + 1 RV + 3 DF`) | Conta principal vinculada (`ON DELETE RESTRICT` plural) |
| `2` | `Cartão de Crédito` | 17/20 | `Cartão principal para compras à vista e parceladas.` | **4** (`1 DF + 3 DV`) | Cartão vinculado (`ON DELETE RESTRICT` plural; citado em Flow 7) |
| `3` | `Reserva` | 7/20 | `Conta sem vínculos iniciais — teste criar lançamentos ou excluir livremente.` | **0** | Exclusão livre imediata e ocultação na grade 24m (`GC-5`) |

### 2.2 Categorias (4 registros — limite DTO `descricao <= 20`, `observacoes <= 300`)

Espelham as 4 sugestões da Landing Page em ordem alfabética ascendente (`ConsolidacaoService`):

| ID | Descrição | Chars | Observações | Vínculos iniciais (4 coleções) | Papel no cenário |
| :-: | :--- | :-: | :--- | :-: | :--- |
| `1` | `Essencial` | 9/20 | `Moradia, alimentação, transporte e contas indispensáveis do mês.` | **4** (`1 RF + 1 RV + 2 DF`) | Base essencial contínua (`ON DELETE RESTRICT` plural) |
| `2` | `Investimentos` | 13/20 | `Aportes mensais para reserva de emergência e objetivos de longo prazo.` | **1** (`1 DF`) | Aporte mensal e caso natural de **`ON DELETE RESTRICT` singular (`1`)** |
| `3` | `Lazer` | 5/20 | `Restaurantes, passeios, entretenimento e viagens.` | **2** (`2 DV`) | Ativa em `M0..M+11` e zerada em `M+12..M+23` (testa ocultação mobile vs `0,0%` desktop) |
| `4` | `Não Essencial` | 13/20 | `Compras planejadas, eletrônicos, assinaturas e itens opcionais.` | **2** (`1 DF + 1 DV`) | Concentra assinatura fixa + parcelada curta com salto pós-quitação em `M+4` |

### 2.3 Receitas Fixas (1 registro — limite DTO `descricao <= 100`, `observacoes <= 300`)

| ID | Descrição | Valor (R$) | Conta (`contaId`) | Categoria (`categoriaId`) | `dataInicio` | Observações |
| :-: | :--- | --: | :--- | :--- | :-: | :--- |
| `1` | `Salário Mensal` | `6500.00` | `Conta Corrente` (`1`) | `Essencial` (`1`) | `M-2-01` | `Remuneração mensal líquida depositada em conta corrente.` |

### 2.4 Receitas Variáveis (1 registro — sem `localCompra`/`dataCompra`)

| ID | Descrição | `valorParcela` (R$) | Parcelas | `dataInicio` | `dataFim` | `valorTotal` (calculado) | Conta (`contaId`) | Categoria (`categoriaId`) | Observações |
| :-: | :--- | --: | :-: | :-: | :-: | --: | :--- | :--- | :--- |
| `1` | `Freelance Consultoria` | `850.00` | `2` | `M0-01` | `M+1-01` | `1700.00` | `Conta Corrente` (`1`) | `Essencial` (`1`) | `Projeto pontual dividido em duas parcelas mensais.` |

### 2.5 Despesas Fixas (4 registros — somam `R$ 3.949,90/mês` desde `M-2`)

| ID | Descrição | Valor (R$) | Conta (`contaId`) | Categoria (`categoriaId`) | `dataInicio` | Observações |
| :-: | :--- | --: | :--- | :--- | :-: | :--- |
| `1` | `Aluguel e Condomínio` | `2100.00` | `Conta Corrente` (`1`) | `Essencial` (`1`) | `M-2-01` | `Moradia mensal com vencimento no dia 10.` |
| `2` | `Supermercado e Feira` | `950.00` | `Conta Corrente` (`1`) | `Essencial` (`1`) | `M-2-01` | `Estimativa recorrente de alimentação e itens de casa.` |
| `3` | `Aporte Tesouro Selic` | `750.00` | `Conta Corrente` (`1`) | `Investimentos` (`2`) | `M-2-01` | `Transferência automática mensal para reserva e metas.` |
| `4` | `Streaming e Assinaturas` | `149.90` | `Cartão de Crédito` (`2`) | `Não Essencial` (`4`) | `M-2-01` | `Serviços de vídeo, música e armazenamento em nuvem.` |

### 2.6 Despesas Variáveis (3 registros — `dataCompra` com dia `<= 28`)

| ID | Descrição | `localCompra` | `dataCompra` | `valorParcela` (R$) | Parcelas | `dataInicio` | `dataFim` | `valorTotal` (calculado) | Conta (`contaId`) | Categoria (`categoriaId`) | Observações |
| :-: | :--- | :--- | :-: | --: | :-: | :-: | :-: | --: | :--- | :--- | :--- |
| `1` | `Jantar de Aniversário` | `Restaurante Cantina Bella` | `M0-12` | `240.00` | `1` (`À vista`) | `M0-01` | `M0-01` | `240.00` | `Cartão de Crédito` (`2`) | `Lazer` (`3`) | `Comemoração em família paga à vista no cartão.` |
| `2` | `Notebook Trabalho` | `Loja Tech Brasil` | `M-1-18` | `480.00` | `5` (`5x`) | `M-1-01` | `M+3-01` | `2400.00` | `Cartão de Crédito` (`2`) | `Não Essencial` (`4`) | `Equipamento parcelado em 5x sem juros; quitação libera folga no orçamento.` |
| `3` | `Viagem Férias` | `Agência Horizonte` | `M0-05` | `290.00` | `12` (`12x`) | `M0-01` | `M+11-01` | `3480.00` | `Cartão de Crédito` (`2`) | `Lazer` (`3`) | Texto longo literal abaixo (`257` chars, `> 2` linhas mobile e `> 3` linhas desktop) |

**Texto literal de `observacoes` da Despesa Variável ID `3` (`Viagem Férias`, `257/300` chars):**

> `Reserva de passagens aéreas e hospedagem parcelada em 12x sem juros no cartão. Inclui bagagem despachada, seguro viagem e cancelamento flexível até 30 dias antes do embarque. Conferir fatura mensalmente para acompanhar o alívio no orçamento após a quitação.`

---

## 3. Conferência Matemática do Cenário Inicial (`M0` .. `M+23`)

Todos os valores abaixo são invariantes para qualquer âncora `M0` (verificados em aritmética decimal exata `HALF_UP` e em centavos inteiros):

- **`saldoHistoricoPreGrade` em `M0`:**
  - Receitas pré-grade (`M-2`, `M-1`): `Salário Mensal (6500.00 × 2) = 13.000,00`
  - Despesas pré-grade (`M-2`, `M-1`): Fixas (`3949.90 × 2 = 7.899,80`) + 1ª parcela `Notebook Trabalho` em `M-1` (`480.00 × 1 = 480,00`) = `8.379,80`
  - **Resultado exato:** `saldoHistoricoPreGrade(M0) = +4.620,20` (`> 0`).

| Mês | Receitas (R$) | Total Gasto (R$) | Sobra do Mês (R$) | Sobra Retroativa Acumulada (R$) | Marco verificável |
| :-: | --: | --: | --: | --: | :--- |
| `M0` (`i=0`) | `7.350,00` | `4.959,90` | `+2.390,10` | `7.010,30` | Entrada inicial: `4.620,20 + 2.390,10`; todas as 4 categorias ativas |
| `M+1` (`i=1`) | `7.350,00` | `4.719,90` | `+2.630,10` | `9.640,40` | Encerra compra à vista (`-240,00`) e última parcela de `Freelance Consultoria` |
| `M+2` (`i=2`) | `6.500,00` | `4.719,90` | `+1.780,10` | `11.420,50` | Receita estabiliza em `Salário Mensal` |
| `M+3` (`i=3`) | `6.500,00` | `4.719,90` | `+1.780,10` | `13.200,60` | 5ª e última parcela de `Notebook Trabalho` (`480,00`) |
| `M+4` (`i=4`) | `6.500,00` | `4.239,90` | **`+2.260,10`** | **`15.460,70`** | **Salto positivo pós-quitação (`+480,00` na Sobra do Mês)** sobre receita estável |
| `M+5..M+11` | `6.500,00` | `4.239,90` | `+2.260,10` | até `31.281,40` (`M+11`) | Parcela final de `Viagem Férias` em `M+11` |
| `M+12` (`i=12`) | `6.500,00` | `3.949,90` | `+2.550,10` | `33.831,50` | Quitação de `Viagem Férias` (`+290,00`); `Lazer` passa a `R$ 0,00` (`0,0%`) |
| `M+13..M+23` | `6.500,00` | `3.949,90` | `+2.550,10` | **`61.882,60`** (`M+23`) | Fluxo sustentável positivo nos 24 meses |

**Distribuição por Categoria em pontos-chave (escala 2 `BigInt HALF_UP` / exibição UI 1 casa):**
- **`M0` (Total `4.959,90`):** `Essencial = 3.050,00` (`61.49` / `61,5%`), `Investimentos = 750,00` (`15.12` / `15,1%`), `Lazer = 530,00` (`10.69` / `10,7%`), `Não Essencial = 629,90` (`12.70` / `12,7%`).
- **`M+4` (Total `4.239,90`):** `Essencial = 3.050,00` (`71.94` / `71,9%`), `Investimentos = 750,00` (`17.69` / `17,7%`), `Lazer = 290,00` (`6.84` / `6,8%`), `Não Essencial = 149,90` (`3.54` / `3,5%`).
- **`M+12` (Total `3.949,90`):** `Essencial = 3.050,00` (`77.22` / `77,2%`), `Investimentos = 750,00` (`18.99` / `19,0%`), `Lazer = 0,00` (`0.00` / `0,0%` no desktop; oculta no card mobile), `Não Essencial = 149,90` (`3.80` / `3,8%`).

---

## 4. Contrato de Erros do Motor Demo (`ON DELETE RESTRICT`, `404` e Validações DTO)

Mantém `aureus-backend-api/` intocado no Épico 10; o motor em memória lança instâncias de `ApiError(message, status, payload)` compatíveis com o tratamento existente de `DeleteConfirmModal` (`role="alert"`) e `toast.error`.

### 4.1 `ON DELETE RESTRICT` com Contagem Exata nas 4 Coleções (`ApiError` status `400`)

Antes de excluir uma `Conta` ou `Categoria` existente, o motor soma os registros vinculados nas 4 coleções em memória (`despesasFixas + despesasVariaveis + receitasFixas + receitasVariaveis`). Se `count > 0`, rejeita com `ApiError(message, 400, { status: 400, error: 'Bad Request', message })` usando as strings literais exatas em Português BR:

| Entidade | Condição | Mensagem literal exata (`message`) |
| :--- | :--- | :--- |
| **Conta** | `count === 1` | `Não é possível excluir esta conta porque existe 1 movimentação vinculada. Exclua ou realoque essa movimentação antes de tentar novamente.` |
| **Conta** | `count > 1` | `Não é possível excluir esta conta porque existem {count} movimentações vinculadas. Exclua ou realoque essas movimentações antes de tentar novamente.` |
| **Categoria** | `count === 1` | `Não é possível excluir esta categoria porque existe 1 movimentação vinculada. Exclua ou realoque essa movimentação antes de tentar novamente.` |
| **Categoria** | `count > 1` | `Não é possível excluir esta categoria porque existem {count} movimentações vinculadas. Exclua ou realoque essas movimentações antes de tentar novamente.` |

*Exemplos verificáveis já no seed inicial:* tentar excluir `"Investimentos"` retorna a forma singular (`1 movimentação vinculada`); tentar excluir `"Cartão de Crédito"` retorna `4 movimentações vinculadas`; tentar excluir `"Conta Corrente"` retorna `5 movimentações vinculadas`.

### 4.2 Recursos e Relacionamentos Inexistentes (`ApiError` status `404`)

Espelha `ResourceNotFoundException` dos services do backend:
- `PUT`/`DELETE` com ID inexistente: `"Conta não encontrada: {id}"`, `"Categoria não encontrada: {id}"`, `"Despesa fixa não encontrada: {id}"`, `"Receita fixa não encontrada: {id}"`, `"Despesa variável não encontrada: {id}"`, `"Receita variável não encontrada: {id}"`.
- `POST`/`PUT` de movimentação apontando `conta.id` ou `categoria.id` inexistente: `"Conta não encontrada: {contaId}"` ou `"Categoria não encontrada: {categoriaId}"`.

### 4.3 Validações de Entrada de DTO (`ApiError` status `400`)

Replica as restrições de Bean Validation dos `*RequestDTO.java`:
- `descricao`: obrigatória (não vazia após `trim`); máximo `20` caracteres em Contas e Categorias, `100` nas 4 movimentações.
- `observacoes`: opcional; máximo `300` caracteres.
- `localCompra` (`DespesaVariavel`): opcional; máximo `100` caracteres (`ReceitaVariavel` ignora/omite `localCompra` e `dataCompra`).
- `dataCompra` (`DespesaVariavel`): opcional; quando informada, data ISO calendário válida `YYYY-MM-DD`.
- `valor` (fixas) / `valorParcela` (variáveis): obrigatório, número finito `> 0`, `<= 9999999.99` e no máximo `2` casas decimais (`@Digits(integer = 7, fraction = 2)`).
- `quantidadeParcelas` (variáveis): obrigatório, inteiro no intervalo `1..1200`.
- `dataInicio`: obrigatória em movimentações variáveis (formato válido `YYYY-MM-DD` ou `YYYY-MM`, normalizado para dia `01`); opcional em fixas (preservando o `dataInicio` armazenado quando omitido/`undefined` em `PUT`, e gravando `null` em `POST` quando omitido).
- `conta.id` e `categoria.id`: obrigatórios nas 4 movimentações (`ApiError(400)` se ausentes/nulos; `ApiError(404)` se o ID informado não existir na coleção em memória).
