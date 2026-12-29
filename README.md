<div align="center">
  <img src="./apps/mobile/assets/icon.png" alt="Monetra" width="76" height="76" />
  <h1>Monetra</h1>
  <p><strong>Controle financeiro pessoal minimalista, multiplataforma e 100% gratuito.</strong></p>

  <p>
    <a href="https://github.com/TallesDiniz/monetra/actions/workflows/ci.yml">
      <img src="https://github.com/TallesDiniz/monetra/actions/workflows/ci.yml/badge.svg" alt="CI" />
    </a>
    <img src="https://img.shields.io/badge/Java-17-0A0A0A?style=flat" alt="Java 17" />
    <img src="https://img.shields.io/badge/Spring%20Boot-3.4-0A0A0A?style=flat" alt="Spring Boot 3.4" />
    <img src="https://img.shields.io/badge/Expo-React%20Native%20%2B%20Web-0A0A0A?style=flat" alt="Expo" />
    <img src="https://img.shields.io/badge/TypeScript-Strict-0A0A0A?style=flat" alt="TypeScript" />
    <img src="https://img.shields.io/badge/PostgreSQL-Flyway-0A0A0A?style=flat" alt="PostgreSQL" />
    <a href="./LICENSE">
      <img src="https://img.shields.io/badge/License-MIT-0A0A0A?style=flat" alt="MIT License" />
    </a>
  </p>

  <p>
    <a href="https://financas-pessoais-jet-three.vercel.app/"><strong>Acessar aplicação Web / PWA</strong></a>
    &nbsp;·&nbsp;
    <a href="./docs/README.md">Regras de Negócio</a>
    &nbsp;·&nbsp;
    <a href="./docs/ARQUITETURA-E-PADROES.md">Arquitetura</a>
    &nbsp;·&nbsp;
    <a href="./docs/DEPLOY-GRATUITO.md">Guia de Deploy (R$ 0,00)</a>
  </p>
</div>

---

## Sobre o Projeto

O **Monetra** é um aplicativo open-source de finanças pessoais para **celular (iOS/Android/PWA)** e **navegador (Web)** com a mesma conta sincronizada em tempo real e estética minimalista monocromática (preto, branco e tons de cinza).

Todo o ecossistema foi projetado para rodar com **custo R$ 0,00** em infraestrutura de nuvem gratuita (**Supabase PostgreSQL + Render Docker + Vercel**), sem abrir mão de precisão contábil, segurança e cobertura de testes automatizados.

---

## Principais Funcionalidades

- **Autenticação e Segurança:** cadastro, login, logout e troca de senha com invalidação imediata de sessões anteriores (`tokenVersion`), hash BCrypt, JWT em `expo-secure-store` (mobile) e cookie `HttpOnly; Secure; SameSite=None` via proxy same-origin na Web.
- **Contas e Categorias:** conta e categorias padrão criadas no cadastro; seleção rápida em chips com criação inline (**"+ Adicionar"**), edição e arquivamento (preservando histórico de relatórios).
- **Receitas e Despesas:** CRUD completo com filtros por período e tipo, recálculo automático de saldo e campo de data nativo.
- **Cartões de Crédito, Parcelamento e Faturas:**
  - Cartões ilimitados com seleção de **instituição/banco**, limite utilizado e **limite disponível** em tempo real.
  - Compras à vista e parceladas com resto de centavos na 1ª parcela e atribuição automática à fatura pelo dia de fechamento (incluindo meses curtos).
  - Edição de compra no cartão, exclusão de **parcela individual** ou da compra completa (respeitando faturas já pagas).
  - Edição de fatura (datas de fechamento/vencimento e ajuste de valor com **estorno automático na categoria Outros**) e edição/exclusão de pagamentos registrados.
  - Pagamento total ou parcial com **rateio proporcional acumulado por categoria** (método do maior resto), garantindo fechamento exato no centavo nos gráficos.
- **Início e Análises (Mês / Ano):** saldo consolidado, despesas do período, barra de comprometimento animada, resumo separado de faturas em aberto e gráficos monocromáticos de balanço e por categoria calculados no backend.
- **PWA Instalável:** manifesto web (`manifest.json`) e ícones dedicados para adicionar o **Monetra** à tela inicial do celular como aplicativo nativo.

---

## Destaques de Engenharia

- **Zero `float` / `double` para dinheiro:** todo valor monetário é armazenado e trafegado em **centavos inteiros** (`BIGINT` no PostgreSQL, `long` no Java, `number` inteiro no TypeScript).
- **Cálculos 100% no Backend:** saldos, limites, status de fatura, rateio proporcional (`BigInteger`) e relatórios são calculados exclusivamente na API para garantir números idênticos no celular e na Web.
- **Isolamento Multi-usuário:** todas as consultas e mutações filtram explicitamente pelo `userId` autenticado no token JWT.
- **Monorepo Tipado:** o pacote `@financas/shared` centraliza tipos TypeScript, validadores, formatadores `R$` e cliente HTTP.

---

## Stack

| Camada | Tecnologia |
|---|---|
| **Mobile & Web / PWA** | React Native, Expo, Expo Router, TypeScript estrito, NativeWind (Tailwind), Poppins |
| **Shared** | `@financas/shared` (tipos, validadores, formatadores e cliente da API) |
| **Backend** | Java 17, Spring Boot 3.4, Spring Security (JWT), Spring Data JPA, Flyway |
| **Banco de Dados** | PostgreSQL (Supabase Free Tier) |
| **Testes** | JUnit 5 + MockMvc (67 testes no backend) · Jest (33 testes em `shared` e `mobile`) |
| **CI & Deploy** | GitHub Actions · Docker / Render (API) · Vercel (Web/PWA) |

---

## Estrutura do Monorepo

```text
monetra/
├── apps/
│   ├── api/            # Backend Spring Boot + Dockerfile + migrações Flyway (V1..V8)
│   └── mobile/         # App Expo (iOS, Android e Web/PWA)
├── packages/
│   └── shared/         # Tipos TypeScript, validadores, formatadores e cliente HTTP
├── docs/               # Requisitos, regras de negócio, arquitetura, Kanban e deploy
├── render.yaml         # Blueprint de deploy da API no Render
└── vercel.json         # Configuração de deploy Web/PWA e proxy /api na Vercel
```

---

## Como Rodar Localmente

### Pré-requisitos
- **Java 17+**
- **Node.js 20+** e **npm**
- **PostgreSQL** (opcional para testes — `./mvnw test` usa H2 em modo PostgreSQL)

### 1. Backend (Spring Boot)

```bash
cd apps/api
cp .env.example .env       # configure DB_URL, DB_USERNAME, DB_PASSWORD e JWT_SECRET
./mvnw test                # executa os testes unitários e de integração
./mvnw spring-boot:run     # inicia a API em http://localhost:8080
```

### 2. Frontend Web & Shared

```bash
npm install
npm run typecheck          # tsc --noEmit em packages/shared e apps/mobile
npm test                   # Jest em packages/shared e apps/mobile
npm run mobile:web         # roda a versão Web localmente
npm run mobile:build:web   # exporta bundle estático Web/PWA em apps/mobile/dist
```

### 3. App no Celular (Expo Go)

Configure `apps/mobile/.env` a partir de `apps/mobile/.env.example` apontando `EXPO_PUBLIC_API_URL` para a API e execute:

```bash
cd apps/mobile
npx expo start --tunnel
```

---

## Roadmap

- [x] **Fase 1 (MVP):** Autenticação, contas, categorias, receitas/despesas, cartões, parcelamento, faturas, pagamento parcial com rateio, gráficos e deploy gratuito
- [x] **v1.1 – v1.5:** Edição de compra/parcela individual, limite restante do cartão, otimização de cold start, edição de fatura com estorno, animações, identidade **Monetra**, PWA e ícones dos bancos
- [ ] **Análises Avançadas:** comparativo com mês anterior e gráfico de rosca (donut) por categoria
- [ ] **Versão Desktop Responsiva:** sidebar lateral e dashboards multi-coluna (`>= 1024px`)
- [ ] **Metas Financeiras e Compras:** metas de reserva e checklists de compras com custo estimado
- [ ] **Investimentos:** carteira por classe de ativo, aportes/resgates e taxa CDI/Selic (API BCB)
- [ ] **Auth Evoluída:** login com Google (OAuth 2.0) e verificação por e-mail (Brevo)
- [ ] **Assistente de IA:** lançamentos por texto, resumos mensais e dicas via `AiProvider` (Gemini / Groq)

---

## Documentação

- [docs/README.md](./docs/README.md) — Requisitos funcionais, não funcionais e regras de negócio com exemplos numéricos
- [docs/ARQUITETURA-E-PADROES.md](./docs/ARQUITETURA-E-PADROES.md) — Arquitetura, modelagem de dados e padrões
- [docs/DEPLOY-GRATUITO.md](./docs/DEPLOY-GRATUITO.md) — Guia de deploy em planos gratuitos (R$ 0,00)
- [docs/FASE2-METAS-ESTUDOS.md](./docs/FASE2-METAS-ESTUDOS.md) — Especificação do módulo de Metas e Estudos

---

## Licença

Distribuído sob a licença **MIT**. Consulte [LICENSE](./LICENSE) para mais detalhes.
