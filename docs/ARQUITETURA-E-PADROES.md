# Arquitetura e Padrões de Engenharia de Software

Este documento define a arquitetura técnica, modelagem de dados, convenções de código, fluxo de Git e estratégia de testes do projeto **Finanças Pessoais**.

---

## 1. Estrutura do Monorepo

```text
financas/
├── apps/
│   ├── api/                  # Backend Java 17 + Spring Boot (Maven)
│   │   ├── src/main/java/com/financas/
│   │   │   ├── config/       # CORS, Jackson, fuso America/Sao_Paulo, OpenAPI
│   │   │   ├── security/     # JWT, filtro de autenticação, UserDetails, BCrypt
│   │   │   ├── exception/    # Exceções de domínio + GlobalExceptionHandler
│   │   │   ├── user/         # Auth, Profile, ChangePassword
│   │   │   ├── account/      # Contas/carteiras
│   │   │   ├── category/     # Categorias (criação, edição, arquivamento)
│   │   │   ├── transaction/  # Receitas e despesas em conta
│   │   │   ├── card/         # Cartões, compras parceladas, faturas, pagamentos
│   │   │   └── analytics/    # Resumo (Início) e gráficos (Balanço e Categorias)
│   │   ├── src/main/resources/
│   │   │   ├── application.yml
│   │   │   └── db/migration/ # Migrações Flyway (V1__init.sql, ...)
│   │   └── src/test/java/    # Testes unitários e de integração (JUnit 5)
│   └── mobile/               # App React Native + Expo (celular e web)
│       ├── app/              # Rotas Expo Router
│       │   ├── (auth)/       # login, register
│       │   ├── (tabs)/       # index (Início), analytics, transactions, cards, profile
│       │   └── modals/       # new-transaction, pay-invoice, edit-profile, change-password
│       ├── components/       # Componentes reutilizáveis (UI kit preto/cinza)
│       ├── hooks/            # Hooks de estado/requisição
│       └── __tests__/        # Testes Jest
├── packages/
│   └── shared/               # Tipos TypeScript, formatadores e cliente da API
│       ├── src/types/
│       ├── src/api/
│       └── src/utils/        # Formatação R$, helpers de data
└── docs/                     # Documentação oficial
```

---

## 2. Arquitetura do Backend (Spring Boot)

### 2.1 Camadas e Responsabilidades
Organização **por domínio (package-by-feature)** com separação estrita em camadas dentro de cada módulo:

- **`Controller`**: recebe HTTP, valida entrada (`@Valid`), extrai `userId` do usuário autenticado, chama o `Service` e retorna DTO + status HTTP adequado. **Nunca** contém regra de negócio.
- **`Service`**: concentra **todas** as regras de negócio (parcelamento, fechamento de fatura, rateio proporcional, arquivamento), controla transações (`@Transactional`) e garante isolamento por `userId`.
- **`Repository`**: interfaces Spring Data JPA focadas em acesso a dados. Toda consulta deve filtrar por `userId`.
- **`Entity` / `Domain`**: entidades JPA nunca expostas diretamente nos controllers.
- **`DTO` (Java `record`)**: objetos imutáveis para request e response.

### 2.2 Convenções da API REST
- Prefixo versionado: `/api/v1/...`
- Recursos no plural em inglês e `kebab-case`:
  - `/api/v1/auth/register`, `/api/v1/auth/login`, `/api/v1/auth/change-password`
  - `/api/v1/users/me`
  - `/api/v1/accounts`
  - `/api/v1/categories`
  - `/api/v1/transactions`
  - `/api/v1/credit-cards`
  - `/api/v1/credit-cards/{cardId}/purchases`
  - `/api/v1/credit-cards/{cardId}/invoices/{yearMonth}`
  - `/api/v1/invoices/{invoiceId}/payments`
  - `/api/v1/analytics/summary`, `/api/v1/analytics/balance`, `/api/v1/analytics/by-category`
- Valores monetários em JSON sempre inteiros com sufixo `Cents` (ex.: `amountCents: 10000`).
- Datas em JSON no formato ISO-8601 sem hora (`YYYY-MM-DD`) e competência de fatura como `YYYY-MM`.

### 2.3 Padrão de Erros (`@RestControllerAdvice`)
Todas as respostas de erro seguem formato consistente (estilo RFC 7807 simplificado), com mensagens voltadas ao usuário em **português do Brasil**:

```json
{
  "timestamp": "2027-03-10T14:30:00-03:00",
  "status": 422,
  "error": "BUSINESS_RULE_VIOLATION",
  "message": "Não é possível editar uma parcela de fatura que já possui pagamento.",
  "fieldErrors": []
}
```

### 2.4 Invalidação de Sessões na Troca de Senha
- A entidade `User` mantém um campo `tokenVersion` (inteiro, inicia em `1`).
- O JWT carrega a claim `tokenVersion`.
- Ao trocar a senha, `tokenVersion` é incrementado em `+1`. O filtro JWT rejeita qualquer token cuja claim não bata com o valor atual no banco — invalidando todas as sessões antigas sem precisar de Redis (mantendo custo R$ 0).

---

## 3. Modelagem Inicial do Banco de Dados (PostgreSQL)

- Migrações versionadas com **Flyway** (`ddl-auto: validate` em produção/testes).
- Nomes de tabelas e colunas em inglês e `snake_case`.
- Valores monetários em `BIGINT` (`*_cents`).

```mermaid
erDiagram
    users ||--o{ accounts : owns
    users ||--o{ categories : owns
    users ||--o{ transactions : owns
    users ||--o{ credit_cards : owns
    accounts ||--o{ transactions : records
    categories ||--o{ transactions : classifies
    credit_cards ||--o{ card_purchases : has
    categories ||--o{ card_purchases : classifies
    card_purchases ||--o{ installments : splits_into
    credit_cards ||--o{ invoices : generates
    invoices ||--o{ installments : contains
    invoices ||--o{ invoice_payments : receives
    accounts ||--o{ invoice_payments : debits
    invoice_payments ||--o{ invoice_payment_allocations : distributes
    categories ||--o{ invoice_payment_allocations : targets
```

### Tabelas principais
- **`users`**: `id`, `name`, `email` (unique), `password_hash`, `token_version`, `created_at`, `updated_at`
- **`accounts`**: `id`, `user_id`, `name`, `initial_balance_cents`, `archived_at`, `created_at`
- **`categories`**: `id`, `user_id`, `name`, `type` (`INCOME` | `EXPENSE`), `archived_at`, `created_at` — índice único em `(user_id, type, lower(name))`
- **`transactions`**: `id`, `user_id`, `account_id`, `category_id`, `type` (`INCOME` | `EXPENSE`), `description`, `amount_cents`, `date`, `created_at`
- **`credit_cards`**: `id`, `user_id`, `name`, `limit_cents`, `closing_day`, `due_day`, `archived_at`, `created_at`
- **`card_purchases`**: `id`, `user_id`, `credit_card_id`, `category_id`, `description`, `total_amount_cents`, `installment_count`, `purchase_date`, `created_at`
- **`invoices`**: `id`, `user_id`, `credit_card_id`, `year_month` (`YYYY-MM`), `closing_date`, `due_date` — único em `(credit_card_id, year_month)` *(status nunca é salvo; é sempre calculado)*
- **`installments`**: `id`, `card_purchase_id`, `invoice_id`, `installment_number`, `amount_cents`
- **`invoice_payments`**: `id`, `user_id`, `invoice_id`, `account_id`, `amount_cents`, `payment_date`, `created_at`
- **`invoice_payment_allocations`**: `id`, `invoice_payment_id`, `category_id`, `amount_cents` *(persiste o rateio proporcional calculado no momento do pagamento para consultas rápidas e consistentes nos gráficos)*

---

## 4. Arquitetura do App (Expo + Shared)

- **`packages/shared`**:
  - Interfaces TypeScript dos DTOs (espelho exato dos `record`s do Spring Boot).
  - Cliente HTTP centralizado (fetch/axios) com tratamento unificado de erros e injeção de auth.
  - Utilitários puros: `formatCurrency(cents)` → `"R$ 1.234,56"`, `parseCurrencyToCents(text)`.
- **`apps/mobile`**:
  - **TypeScript estrito** (`"strict": true`, evitar `any`).
  - **Expo Router** para navegação por arquivos (mesmo paradigma do Next.js), suportando iOS, Android (Expo Go com `--tunnel` no WSL 2) e Web.
  - **NativeWind** com tokens de tema (preto principal, cinza claro para folha, cinza médio para secundários, fonte Poppins).
  - **Armazenamento de sessão:** `expo-secure-store` no mobile; cookie `httpOnly` configurado pelo backend na web.

---

## 5. Padrões de Código, Git e Qualidade

### 5.1 Nomenclatura
- **Código (Java, TypeScript, SQL, rotas):** Inglês (`CreditCardService`, `InvoicePayment`, `amountCents`, `closing_day`).
- **Interface, documentação e mensagens de erro ao usuário:** Português do Brasil.

### 5.2 Fluxo de Git (GitHub Flow)
- Branch principal: `main` (sempre verde e pronta para deploy).
- Branches curtas por card do Kanban:
  - `feat/<numero-issue>-descricao-curta`
  - `fix/<numero-issue>-descricao-curta`
  - `docs/<numero-issue>-descricao-curta`
  - `chore/<numero-issue>-descricao-curta`
- **Conventional Commits** pequenos e com um assunto por commit:
  - `feat(card): implementar calculo de parcelamento com resto na primeira parcela`
  - `test(invoice): adicionar casos de teste de rateio proporcional`
  - `fix(auth): invalidar tokens antigos ao trocar senha`
- **Política de PR e Release:** toda correção, ajuste ou nova funcionalidade deve obrigatoriamente ser entregue via branch + Pull Request aguardando merge na `main`. Após cada merge na `main`, publicar/atualizar o Release correspondente no GitHub (SemVer: `patch` para correções, `minor` para novas funcionalidades).

### 5.3 Definition of Ready (DoR) — Antes de puxar um card
- Requisito e regras de negócio claros no card.
- Dependências técnicas concluídas.
- Critérios de aceite definidos.

### 5.4 Definition of Done (DoD) — Antes de marcar como Concluído
- Código implementado seguindo as camadas e convenções.
- Testes automatizados escritos e passando (`./mvnw test` e `npm test`).
- Sem segredos, senhas ou valores financeiros em logs.
- Revisado em Pull Request com CI verde no GitHub Actions.
- Documentação atualizada caso alguma regra tenha mudado.

---

## 6. Estratégia de Testes e CI

- **Backend (JUnit 5 + Mockito + Spring Boot Test):**
  - **Obrigatório** ter testes unitários para todas as regras de negócio da Seção 6 do [README.md](./README.md): parcelamento com resto, fechamento (incluindo meses curtos), status calculado, pagamento parcial, rateio proporcional acumulado com maior resto, bloqueio de edição em fatura paga/parcial, arquivamento e isolamento por usuário.
  - Testes de integração nos fluxos críticos (auth, lançamento, pagamento de fatura, relatórios).
- **Shared e Mobile (Jest):**
  - Testes unitários de formatação monetária (`centavos ↔ R$`), parse de valores e validações de formulário.
- **CI (GitHub Actions):**
  - Pipeline disparada em Pull Requests e pushes na `main`:
    1. Build e testes do backend (`./mvnw test`)
    2. Typecheck (`tsc --noEmit`) e testes do `packages/shared` e `apps/mobile` (`jest`)

---

## 7. Hospedagem Gratuita Prevista (R$ 0)

- **Banco PostgreSQL:** Neon ou Supabase (plano gratuito)
- **Backend Spring Boot:** Render ou Koyeb (plano gratuito com Dockerfile)
- **Frontend Web (Expo Web):** Vercel ou Cloudflare Pages (plano gratuito)
- **Mobile (desenvolvimento/uso pessoal):** Expo Go / EAS Build (plano gratuito)
