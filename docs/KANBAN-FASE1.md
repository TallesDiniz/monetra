# Quadro Kanban — Fase 1 (MVP Finanças Pessoais)

Estrutura pronta para ser configurada no **GitHub Projects** (visualização Board) acompanhando exatamente o roadmap do [AGENTS.md](../../AGENTS.md) e os requisitos do [README.md](./README.md).

---

## 1. Configuração do Board no GitHub Projects

### Colunas
1. **Backlog** — Cards planejados ainda fora do foco imediato
2. **Pronto (Ready)** — Próximos cards refinados e prontos para puxar (atendem ao DoR)
3. **Em andamento (In Progress)** — Limite WIP recomendado: **máximo 2 cards** (ex.: 1 backend + 1 mobile)
4. **Em revisão / Testes (Review)** — PR aberto, testes rodando ou validação no celular (Expo Go)
5. **Concluído (Done)** — Mergeado na `main` atendendo ao DoD

### Campos Personalizados Sugeridos
- **Épico:** `E0 Setup` | `E1 Auth` | `E2 Contas e Categorias` | `E3 Transações` | `E4 Cartões e Faturas` | `E5 Pagamento e Rateio` | `E6 Início e Períodos` | `E7 Análises` | `E8 Perfil` | `E9 Web e Deploy`
- **Prioridade:** `P0 - Crítico` | `P1 - Alto` | `P2 - Médio`
- **Tamanho:** `P` (1–2h) | `M` (meio dia) | `G` (1–2 dias)

### Labels no Repositório
- **Tipo:** `feat`, `fix`, `test`, `docs`, `chore`
- **Camada:** `backend`, `mobile`, `shared`, `infra`

---

## 2. Cards do MVP por Épico

### E0 — Setup do Monorepo, Infra e Padrões

- **[E0-01] Inicializar repositório Git e estrutura do monorepo**
  - **Camada:** `infra` | **Prioridade:** `P0` | **Tamanho:** `P`
  - **Aceite:** Pastas `apps/api`, `apps/mobile`, `packages/shared` e `docs` criadas; `.gitignore` configurado (Java, Node, Expo, `.env`); primeiro commit na `main`.
- **[E0-02] Configurar projeto backend Spring Boot + PostgreSQL + Flyway**
  - **Camada:** `backend` | **Prioridade:** `P0` | **Tamanho:** `M`
  - **Aceite:** Projeto Java 17 + Spring Boot subindo localmente com `./mvnw spring-boot:run`; configuração de variáveis de ambiente (sem segredos no repo); fuso `America/Sao_Paulo`; `@RestControllerAdvice` padronizado; healthcheck funcionando.
- **[E0-03] Configurar projeto Expo (mobile + web), Expo Router, NativeWind e `packages/shared`**
  - **Camada:** `mobile`, `shared` | **Prioridade:** `P0` | **Tamanho:** `M`
  - **Aceite:** App abrindo no Expo Go (`npx expo start --tunnel`) e na web; fonte **Poppins** carregada; NativeWind funcionando; `packages/shared` importável no mobile com `formatCurrency` e testes Jest rodando.
- **[E0-04] Configurar CI no GitHub Actions**
  - **Camada:** `infra` | **Prioridade:** `P1` | **Tamanho:** `P`
  - **Aceite:** Workflow rodando `./mvnw test`, `tsc --noEmit` e `jest` automaticamente em todo Pull Request.

---

### E1 — Autenticação, Cadastro, Login e Troca de Senha

- **[E1-01] Backend: Cadastro, Login e JWT com Spring Security**
  - **Camada:** `backend` | **Prioridade:** `P0` | **Tamanho:** `G` | **Depende de:** `E0-02`
  - **Aceite:** Migração Flyway `users`; hash BCrypt; endpoints `POST /api/v1/auth/register` e `POST /api/v1/auth/login`; token JWT com expiração e `tokenVersion`; criação automática da conta padrão e categorias padrão no cadastro; testes JUnit passando.
- **[E1-02] Backend: Troca de senha com invalidação de sessões**
  - **Camada:** `backend` | **Prioridade:** `P0` | **Tamanho:** `P` | **Depende de:** `E1-01`
  - **Aceite:** Endpoint `POST /api/v1/auth/change-password` exige senha atual; incrementa `tokenVersion`; tokens emitidos antes da troca passam a retornar `401`; teste automatizado validando invalidação.
- **[E1-03] Mobile/Web: Telas de Login e Cadastro + persistência segura de sessão**
  - **Camada:** `mobile`, `shared` | **Prioridade:** `P0` | **Tamanho:** `M` | **Depende de:** `E0-03`, `E1-01`
  - **Aceite:** Telas de login e cadastro no padrão visual preto/cinza; token salvo em `expo-secure-store` no mobile e cookie `httpOnly` na web; redirecionamento automático para `(tabs)` quando autenticado.

---

### E2 — Contas e Categorias

- **[E2-01] Backend: CRUD e arquivamento de Contas**
  - **Camada:** `backend` | **Prioridade:** `P0` | **Tamanho:** `M` | **Depende de:** `E1-01`
  - **Aceite:** Migração `accounts`; criar, listar (ativas/arquivadas), renomear e arquivar conta; bloqueio de exclusão física se houver movimentações (RN10); isolamento por `userId`; saldo calculado por conta; testes JUnit.
- **[E2-02] Backend: CRUD e arquivamento de Categorias**
  - **Camada:** `backend` | **Prioridade:** `P0` | **Tamanho:** `M` | **Depende de:** `E1-01`
  - **Aceite:** Migração `categories`; unicidade de nome por `(userId, type)` case-insensitive; criar, renomear e arquivar (nunca excluir se tiver histórico); testes JUnit.
- **[E2-03] Mobile: Componente Card de Seleção de Categorias (chips sem ícones)**
  - **Camada:** `mobile`, `shared` | **Prioridade:** `P0` | **Tamanho:** `M` | **Depende de:** `E2-02`, `E1-03`
  - **Aceite:** Exibe chips sem ícones filtrados por tipo; botão **"+ Adicionar"** cria categoria pedindo apenas o nome; segurar o chip (long press) abre menu para **editar nome** ou **arquivar**.

---

### E3 — Receitas e Despesas (Transações em Conta)

- **[E3-01] Backend: CRUD de Receitas e Despesas**
  - **Camada:** `backend` | **Prioridade:** `P0` | **Tamanho:** `M` | **Depende de:** `E2-01`, `E2-02`
  - **Aceite:** Migração `transactions`; valores em centavos; validação de compatibilidade entre tipo da transação e tipo da categoria; filtros por mês/ano, tipo, conta e categoria; testes JUnit.
- **[E3-02] Mobile: Tela de Nova Transação (Receita/Despesa)**
  - **Camada:** `mobile`, `shared` | **Prioridade:** `P0` | **Tamanho:** `M` | **Depende de:** `E2-03`, `E3-01`
  - **Aceite:** Seletor de tipo (Receita/Despesa), input monetário em centavos, data, descrição, conta e integração com o card de categorias.
- **[E3-03] Mobile: Aba Transações (listagem, edição e exclusão)**
  - **Camada:** `mobile` | **Prioridade:** `P0` | **Tamanho:** `M` | **Depende de:** `E3-02`
  - **Aceite:** Lista no padrão do kit UI (ícone quadrado, título e data, categoria, valor sem cores — despesas com sinal `-`); edição e exclusão funcionando.

---

### E4 — Cartões de Crédito, Compras Parceladas e Faturas

- **[E4-01] Backend: CRUD e arquivamento de Cartões de Crédito**
  - **Camada:** `backend` | **Prioridade:** `P0` | **Tamanho:** `M` | **Depende de:** `E1-01`
  - **Aceite:** Migração `credit_cards`; cartões ilimitados com nome, limite em centavos, dia de fechamento e vencimento; arquivamento se houver compras/faturas; testes JUnit.
- **[E4-02] Backend: Compras no Cartão, Parcelamento com Resto e Atribuição de Fatura**
  - **Camada:** `backend` | **Prioridade:** `P0` | **Tamanho:** `G` | **Depende de:** `E4-01`, `E2-02`
  - **Aceite:** Migrações `card_purchases`, `invoices`, `installments`; operação `@Transactional`; implementa RN02, RN04 (incluindo meses curtos), RN05 (resto na 1ª parcela), RN09 (bloqueio de edição em fatura paga/parcial) e RN11 (aviso de limite sem bloqueio); testes JUnit cobrindo os exemplos numéricos do README.
- **[E4-03] Backend: Consulta de Fatura e Status Calculado**
  - **Camada:** `backend` | **Prioridade:** `P0` | **Tamanho:** `M` | **Depende de:** `E4-02`
  - **Aceite:** Endpoint `GET /api/v1/credit-cards/{cardId}/invoices/{yearMonth}` retorna itens, total, valor pago, restante e status calculado (`OPEN`, `PARTIAL`, `PAID`); endpoint de faturas em aberto para o Início.
- **[E4-04] Mobile: Aba Cartões, Cadastro de Cartão e Visualização de Fatura**
  - **Camada:** `mobile`, `shared` | **Prioridade:** `P0` | **Tamanho:** `G` | **Depende de:** `E4-03`, `E3-02`
  - **Aceite:** Listagem de cartões, criação/edição/arquivamento; opção de lançar despesa no cartão com número de parcelas na tela de Nova Transação (com aviso se ultrapassar limite); tela de detalhes da fatura por mês.

---

### E5 — Pagamento de Fatura e Rateio Proporcional

- **[E5-01] Backend: Pagamento Total/Parcial e Distribuição Proporcional por Categoria**
  - **Camada:** `backend` | **Prioridade:** `P0` | **Tamanho:** `G` | **Depende de:** `E4-03`, `E2-01`
  - **Aceite:** Migrações `invoice_payments`, `invoice_payment_allocations`; operação `@Transactional`; debita da conta escolhida na data do pagamento (RN02/RN03); permite pagamento parcial mantendo resto na mesma fatura (RN07); bloqueia pagamento acima do restante; implementa rateio acumulado + maior resto (RN08); testes JUnit provando o Exemplo Numérico 3 do README (fechamento exato no centavo).
- **[E5-02] Mobile: Tela de Pagar Fatura (Total e Parcial)**
  - **Camada:** `mobile`, `shared` | **Prioridade:** `P0` | **Tamanho:** `M` | **Depende de:** `E5-01`, `E4-04`
  - **Aceite:** Seleção da conta de pagamento, valor (pré-preenchido com restante, editável para parcial) e data; atualização imediata do status da fatura e saldo da conta.

---

### E6 — Navegação por Mês/Ano e Tela de Início

- **[E6-01] Backend: Endpoint de Resumo do Início (Mês e Ano)**
  - **Camada:** `backend` | **Prioridade:** `P0` | **Tamanho:** `M` | **Depende de:** `E3-01`, `E5-01`
  - **Aceite:** Retorna saldo total consolidado das contas, total de despesas do período (incluindo apenas faturas pagas no período conforme RN03), total de receitas, lista resumida de faturas em aberto (separadas do saldo) e últimas transações.
- **[E6-02] Mobile: Tela de Início + Controle Segmentado Mês/Ano**
  - **Camada:** `mobile`, `shared` | **Prioridade:** `P0` | **Tamanho:** `G` | **Depende de:** `E6-01`
  - **Aceite:** Cabeçalho preto com saldo total e despesas, divisor vertical, barra de progresso em pílula; folha cinza claro arredondada; card separado de faturas em aberto; controle segmentado para alternar Mês/Ano; navegação inferior flutuante com as 5 abas.

---

### E7 — Análises e Gráficos

- **[E7-01] Backend: Endpoints de Gráficos (Balanço e Categorias)**
  - **Camada:** `backend` | **Prioridade:** `P0` | **Tamanho:** `M` | **Depende de:** `E5-01`
  - **Aceite:** Endpoint de balanço (receitas x despesas por mês no ano ou por semana/período no mês) e endpoint de despesas/receitas por categoria somando transações em conta + `invoice_payment_allocations` pela data do pagamento (RN03/RN08); testes JUnit garantindo consistência.
- **[E7-02] Mobile: Aba Análises com Gráficos em Preto e Cinza**
  - **Camada:** `mobile`, `shared` | **Prioridade:** `P0` | **Tamanho:** `M` | **Depende de:** `E7-01`, `E6-02`
  - **Aceite:** Alternância Mês/Ano; gráfico de balanço e gráfico por categoria exclusivamente em preto e tons de cinza; valores formatados sem cores.

---

### E8 — Perfil, Edição de Dados e Minhas Contas

- **[E8-01] Backend: Endpoint de Perfil (`GET/PATCH /api/v1/users/me`)**
  - **Camada:** `backend` | **Prioridade:** `P1` | **Tamanho:** `P` | **Depende de:** `E1-01`
  - **Aceite:** Consulta e edição de nome e e-mail (validando unicidade de e-mail); testes JUnit.
- **[E8-02] Mobile: Telas de Perfil, Editar Perfil, Minhas Contas, Segurança e Trocar Senha**
  - **Camada:** `mobile`, `shared` | **Prioridade:** `P1` | **Tamanho:** `M` | **Depende de:** `E8-01`, `E1-02`, `E2-01`
  - **Aceite:** Aba Perfil com atalhos para Editar perfil, Minhas contas (criar/renomear/arquivar contas), Segurança/Trocar senha e Logout.

---

### E9 — Versão Web, Testes Finais e Deploy Gratuito

- **[E9-01] Ajustes de responsividade e autenticação na versão Web**
  - **Camada:** `mobile`, `backend` | **Prioridade:** `P1` | **Tamanho:** `M` | **Depende de:** `E8-02`, `E7-02`
  - **Aceite:** Todas as telas do MVP utilizáveis no navegador desktop; cookie `httpOnly` + CORS configurados; números idênticos entre celular e web na mesma conta.
- **[E9-02] Deploy em infraestrutura gratuita (PostgreSQL + API + Web)**
  - **Camada:** `infra` | **Prioridade:** `P1` | **Tamanho:** `M` | **Depende de:** `E9-01`
  - **Aceite:** Banco PostgreSQL gratuito online, API Spring Boot em HTTPS com Flyway aplicado, versão Web publicada e app mobile apontando para a API em produção.
