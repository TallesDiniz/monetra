# Finanças Pessoais — Requisitos e Regras de Negócio

> **Fonte de verdade do projeto.** Em caso de conflito com qualquer outro documento, este arquivo prevalece.

## Índice de Documentação

- [README.md](./README.md) — Requisitos funcionais, não funcionais e regras de negócio do MVP (este arquivo)
- [ARQUITETURA-E-PADROES.md](./ARQUITETURA-E-PADROES.md) — Arquitetura, modelagem de dados, padrões de código, Git e testes
- [KANBAN-FASE1.md](./KANBAN-FASE1.md) — Quadro Kanban completo da Fase 1 (MVP) pronto para o GitHub Projects
- [DEPLOY-GRATUITO.md](./DEPLOY-GRATUITO.md) — Guia passo a passo de deploy em infraestrutura gratuita (Supabase + Render + Vercel + Expo Go)
- [FASE2-METAS-ESTUDOS.md](./FASE2-METAS-ESTUDOS.md) — Estrutura planejada para a Fase 2 (Planejamento Pessoal, Metas e Estudos)

---

## 1. Visão Geral

Aplicação gratuita de finanças pessoais, acessível no **celular** e no **computador (web)** com a mesma conta sincronizada. Permite controlar receitas, despesas, contas/carteiras, cartões de crédito (com compras parceladas, fechamento de fatura e pagamento total ou parcial) e acompanhar relatórios mensais e anuais.

- **Idioma da interface e documentação:** Português do Brasil (`pt-BR`)
- **Idioma de código (classes, rotas, banco):** Inglês
- **Custo de operação:** R$ 0,00 (apenas planos gratuitos)

---

## 2. Escopo

### 2.1 Dentro do MVP (Fase 1)

- Cadastro, login, logout e troca de senha
- Contas/carteiras (conta inicial no cadastro + gestão em **Minhas contas**, no Perfil)
- Categorias personalizadas de receita e despesa (com lista padrão inicial no cadastro)
- Lançamento, edição e exclusão/arquivamento de receitas e despesas
- Cartões de crédito ilimitados (limite, dia de fechamento, dia de vencimento)
- Compras à vista e parceladas no cartão de crédito
- Faturas mensais por cartão, com cálculo automático de status e pagamento total ou parcial
- Navegação e filtros por **Mês** e **Ano**
- Gráficos de balanço (receitas x despesas) e de comparação por categoria
- Perfil do usuário e edição de dados básicos

### 2.2 Planejado para a Fase 2 (não implementar no MVP)

- Módulo de **Planejamento Pessoal, Metas e Estudos** (ver [FASE2-METAS-ESTUDOS.md](./FASE2-METAS-ESTUDOS.md))
- Transações recorrentes
- Orçamento mensal por categoria
- Busca avançada e anexo de comprovantes
- Exportação em CSV
- Alertas/notificações de vencimento de fatura

### 2.3 Fora do Escopo

- Transferência entre contas
- PIN e biometria (segurança usa apenas senha)
- Tema escuro
- Uso offline e sincronização local
- Cálculo automático de juros do rotativo
- Ícones nas categorias

---

## 3. Requisitos Funcionais (MVP)

### 3.1 Autenticação e Perfil
- **RF01 — Cadastro:** O usuário pode criar conta informando nome, e-mail e senha. Ao cadastrar, o sistema cria automaticamente uma conta padrão inicial (ex.: *"Carteira"*) e as categorias padrão iniciais (Seção 5).
- **RF02 — Login e Sessão:** O usuário autentica com e-mail e senha e recebe um token JWT com expiração.
- **RF03 — Perfil e Edição:** O usuário pode visualizar e editar seu nome e e-mail.
- **RF04 — Troca de Senha:** O usuário pode alterar a senha informando a senha atual e a nova senha. A troca invalida todas as sessões/tokens anteriores.

### 3.2 Contas e Categorias
- **RF05 — Gestão de Contas:** O usuário pode listar, criar, renomear e arquivar contas em **Perfil → Minhas contas**.
- **RF06 — Seleção de Categorias:** Ao criar ou editar uma transação, o usuário escolhe a categoria em um **card de seleção** exibido como chips **sem ícones**, filtrado pelo tipo da transação (receita ou despesa).
- **RF07 — Criação Rápida de Categoria:** No card de seleção, a opção **"+ Adicionar"** permite criar uma nova categoria informando apenas o nome (o tipo é herdado da transação).
- **RF08 — Edição e Arquivamento de Categoria:** Segurar (long press) um chip de categoria abre as opções de **editar nome** ou **arquivar**. Não existe aba ou tela dedicada a categorias.

### 3.3 Receitas e Despesas
- **RF09 — Lançamento de Transação:** O usuário pode registrar receitas e despesas informando valor, data, descrição, categoria e conta (ou cartão de crédito, no caso de despesa).
- **RF10 — Listagem e Filtro:** Na aba **Transações**, o usuário visualiza lançamentos agrupados e filtrados por mês/ano, tipo e conta/categoria.
- **RF11 — Edição e Exclusão:** Transações comuns em conta podem ser editadas ou excluídas pelo usuário, recalculando o saldo da conta.

### 3.4 Cartões de Crédito, Parcelamento e Faturas
- **RF12 — Gestão de Cartões:** O usuário pode cadastrar cartões ilimitados com nome, limite (em centavos), dia de fechamento (1 a 31) e dia de vencimento (1 a 31), além de editar e arquivar cartões.
- **RF13 — Compras Parceladas:** Ao lançar uma despesa no cartão, o usuário pode informar o número de parcelas (`N >= 1`). O sistema gera automaticamente cada parcela na fatura correspondente.
- **RF14 — Visualização de Fatura:** Na aba **Cartões**, o usuário seleciona um cartão e um mês/ano de referência para ver os itens da fatura, total, valor já pago, saldo restante e status calculado.
- **RF15 — Pagamento de Fatura:** O usuário pode registrar um pagamento (total ou parcial) escolhendo a conta de origem, o valor pago e a data do pagamento.
- **RF16 — Faturas em Aberto no Início:** A tela **Início** exibe um resumo das faturas em aberto, separadamente do saldo total e dos gráficos.

### 3.5 Resumo e Análises
- **RF17 — Tela de Início:** Exibe cabeçalho preto com saldo total e total de despesas do período, divisor vertical, barra de progresso em pílula, resumo de faturas em aberto e transações recentes.
- **RF18 — Abas Mês e Ano:** Tanto no Início quanto em Análises, o usuário alterna entre visão mensal e anual.
- **RF19 — Gráficos de Análises:** Na aba **Análises**, o usuário visualiza gráfico de balanço (receitas x despesas no período) e gráfico de comparação por categoria, sempre calculados no backend.

---

## 4. Requisitos Não Funcionais

- **RNF01 — Precisão Monetária:** Todo valor monetário é armazenado e trafegado como inteiro em **centavos** (`long` no Java, `number` inteiro no TypeScript, `BIGINT` no PostgreSQL). Formatação (`R$ 1.234,56`) ocorre apenas na camada de exibição.
- **RNF02 — Fuso Horário e Datas:** Datas de transações e faturas são armazenadas como data sem hora (`LocalDate` / `DATE`), considerando o fuso `America/Sao_Paulo`.
- **RNF03 — Segurança:** Senhas com hash BCrypt; JWT com expiração; armazenamento do token em `expo-secure-store` no mobile e cookie `httpOnly` na web; tráfego apenas via HTTPS em produção; nenhum segredo commitado no repositório.
- **RNF04 — Privacidade em Logs:** Senhas, tokens JWT e valores financeiros nunca podem aparecer em logs.
- **RNF05 — Isolamento Multi-usuário:** Toda consulta e mutação no backend deve filtrar explicitamente pelo `userId` extraído do token JWT autenticado.
- **RNF06 — Consistência entre Plataformas:** Cálculos de saldo, faturas, status, gráficos e rateio por categoria são executados exclusivamente no backend para garantir números idênticos no celular e na web.
- **RNF07 — Atomicidade:** Operações que gravam em múltiplas tabelas (ex.: compra parcelada, pagamento de fatura com rateio) devem ser executadas em transação de banco (`@Transactional`).

---

## 5. Categorias Padrão Iniciais

Criadas automaticamente no cadastro do usuário (podem ser renomeadas ou arquivadas depois):

| Tipo | Categorias padrão |
|---|---|
| **Despesa (`EXPENSE`)** | Alimentação, Transporte, Moradia, Saúde, Lazer, Educação, Outros |
| **Receita (`INCOME`)** | Salário, Renda Extra, Outros |

---

## 6. Regras de Negócio e Exemplos Numéricos (Casos de Teste)

> Os exemplos numéricos abaixo servem como **especificação executável** e devem ser cobertos por testes automatizados no backend (JUnit).

### RN01 — Valores sempre em centavos
- `R$ 100,00` → `10000`
- `R$ 0,01` → `1`
- Nunca usar `float` ou `double`.

### RN02 — Compra no cartão não altera saldo da conta
- Lançar uma compra de `R$ 200,00` no cartão **não** reduz o saldo de nenhuma conta bancária/carteira.
- O dinheiro só sai da conta escolhida no momento em que um **pagamento de fatura** é registrado.

### RN03 — Gráficos só consideram cartão após pagamento da fatura
- Uma compra feita no cartão em janeiro cuja fatura é paga em fevereiro entra nos gráficos de despesas de **fevereiro** (mês da **data do pagamento**), nunca em janeiro.

### RN04 — Atribuição da compra à fatura pelo dia de fechamento
- Se `dia_da_compra < dia_de_fechamento`: entra na fatura do **mês corrente**.
- Se `dia_da_compra >= dia_de_fechamento`: entra na fatura do **mês seguinte**.
- *Caso de borda (meses curtos):* Se o cartão fecha dia `31` e o mês tem 28, 29 ou 30 dias, o fechamento efetivo naquele mês é o **último dia do mês** (ex.: dia `28` em fevereiro não bissexto).

**Exemplo numérico 1 (Fechamento):**
- Cartão com fechamento dia **10**:
  - Compra em `2027-03-09` → fatura `2027-03`.
  - Compra em `2027-03-10` → fatura `2027-04`.
  - Compra em `2027-03-15` → fatura `2027-04`.
- Cartão com fechamento dia **31**:
  - Compra em `2027-02-27` → fatura `2027-02`.
  - Compra em `2027-02-28` → fatura `2027-03`.

### RN05 — Parcelamento com resto na primeira parcela
- `valor_base = floor(total / N)`
- `resto = total % N`
- Parcela `1` = `valor_base + resto`
- Parcelas `2..N` = `valor_base`
- Cada parcela `k` (`1..N`) entra na fatura `(mes_fatura_inicial + k - 1)`.

**Exemplo numérico 2 (Parcelamento):**
- Compra de `R$ 100,00` (`10000` centavos) em `3x`, cuja 1ª parcela cai na fatura `2027-04`:
  - `valor_base = 10000 / 3 = 3333`
  - `resto = 10000 % 3 = 1`
  - Parcela 1 (`2027-04`): `3334` centavos (`R$ 33,34`)
  - Parcela 2 (`2027-05`): `3333` centavos (`R$ 33,33`)
  - Parcela 3 (`2027-06`): `3333` centavos (`R$ 33,33`)
  - Soma: `3334 + 3333 + 3333 = 10000` centavos (`R$ 100,00`).

### RN06 — Status da fatura é sempre calculado
Nunca persistir status como coluna fixa. Calcular a partir do total da fatura (`T`) e da soma dos pagamentos (`P`):
- `P == 0` → **Aberta (`OPEN`)**
- `0 < P < T` → **Parcial (`PARTIAL`)**
- `P >= T` (com `T > 0`) → **Paga (`PAID`)**

### RN07 — Pagamento parcial permanece na mesma fatura
- O usuário pode registrar vários pagamentos para a mesma fatura.
- O valor restante (`T - P`) **não** migra para a fatura do mês seguinte; permanece em aberto na mesma fatura até ser quitado.
- Não permitir pagamento que ultrapasse o saldo restante da fatura (`valor_pagamento <= T - P`).

### RN08 — Distribuição proporcional do pagamento por categoria (alocação acumulada + maior resto)
Para que os gráficos por categoria reflitam exatamente cada pagamento (inclusive parciais) e fechem **no centavo** quando a fatura for quitada:

Seja uma fatura de total `T` composta por categorias `c_1, ..., c_m` com subtotais `S_1, ..., S_m` (`Σ S_i = T`):
1. Ao registrar um novo pagamento `p_k`, calcule o **total acumulado pago** `P_k = P_{k-1} + p_k`.
2. Para cada categoria `i`, calcule o **valor acumulado ideal** até agora:
   - `exato_i = (P_k * S_i) / T`
   - `piso_i = floor((P_k * S_i) / T)`
   - `resto_frac_i = (P_k * S_i) % T`
3. Distribua os centavos faltantes (`faltante = P_k - Σ piso_i`) somando `+1` centavo às categorias com **maior `resto_frac_i`** (em caso de empate, desempate determinístico pelo menor `categoryId`). Isso gera o acumulado `A_{k,i}`.
4. A alocação **deste pagamento `p_k`** para a categoria `i` é o incremento: `alocacao_{k,i} = A_{k,i} - A_{k-1,i}`.

**Exemplo numérico 3 (Rateio com pagamento parcial):**
- Fatura de `R$ 100,00` (`10000` centavos) com 3 categorias:
  - Categoria A (`id=1`): `R$ 50,00` (`5000`)
  - Categoria B (`id=2`): `R$ 30,00` (`3000`)
  - Categoria C (`id=3`): `R$ 20,00` (`2000`)
- **Pagamento 1:** `R$ 33,33` (`3333` centavos) em `2027-05-05` (`P_1 = 3333`):
  - A: `3333 * 5000 / 10000 = 1666,5` → piso `1666`, resto `5000`
  - B: `3333 * 3000 / 10000 = 999,9` → piso `999`, resto `9000`
  - C: `3333 * 2000 / 10000 = 666,6` → piso `666`, resto `6000`
  - Soma dos pisos = `3331`; faltam `2` centavos → vão para B (resto `9000`) e C (resto `6000`).
  - Alocação do Pagamento 1: **A = `1666`, B = `1000`, C = `667`** (soma = `3333`).
- **Pagamento 2:** `R$ 66,67` (`6667` centavos) em `2027-05-12` (`P_2 = 10000`):
  - Acumulado ideal para `P_2 = 10000`: **A = `5000`, B = `3000`, C = `2000`**.
  - Incremento do Pagamento 2 (`A_2 - A_1`):
    - A: `5000 - 1666 = 3334`
    - B: `3000 - 1000 = 2000`
    - C: `2000 - 667 = 1333`
  - Soma do Pagamento 2: `3334 + 2000 + 1333 = 6667`.
  - Soma total nos gráficos após quitar: **A = `5000`, B = `3000`, C = `2000`** — fecha exatamente no centavo.

### RN09 — Edição de parcelamento
- Só é permitido editar ou excluir parcelas pertencentes a faturas **sem nenhum pagamento** (`P == 0`).
- Faturas com pagamento parcial ou total bloqueiam alterações nos itens já vinculados a elas.

### RN10 — Arquivamento (nunca exclusão com histórico)
- Categorias têm nome único por `(userId, type)` (case-insensitive).
- Categoria, conta ou cartão que possua histórico de movimentações **não pode ser excluído fisicamente** — apenas **arquivado** (`archivedAt != null`), deixando de aparecer nas seleções de novos lançamentos, mas preservando relatórios antigos.

### RN11 — Limite do cartão
- Ultrapassar o limite configurado do cartão gera apenas um **aviso visual**, nunca bloqueio de lançamento.

### RN12 — Juros e encargos do rotativo
- Não são calculados automaticamente. Quando ocorrerem, o usuário lança manualmente como uma despesa comum.

---

## 7. Diretrizes de Interface (UI/UX)

- **Identidade visual:** Preto como cor principal, folha cinza muito claro com cantos bem arredondados sobre o cabeçalho preto, cartões arredondados, botões em pílula e controles segmentados.
- **Tipografia:** Fonte **Poppins**.
- **Cores nos valores:** Sem verde/vermelho nos valores monetários; despesas identificadas pelo sinal de menos (`- R$ 50,00`); gráficos em preto e tons de cinza.
- **Navegação inferior flutuante (5 abas):**
  1. Início
  2. Análises
  3. Transações
  4. Cartões
  5. Perfil
- **Telas do MVP:** Início, Nova transação, Card de categorias, Nova categoria, Transações, Cartões e fatura, Pagar fatura, Análises, Perfil, Minhas contas, Editar perfil, Segurança e Trocar senha.
