# Finanças Pessoais

Aplicação gratuita (custo **R$ 0,00**) de controle financeiro pessoal para **celular (iOS/Android)** e **navegador (Web)** com a mesma conta sincronizada em tempo real.

> **Status:** Fase 1 (MVP) **concluída e publicada em produção** (PostgreSQL no Supabase + API Spring Boot no Render + Web na Vercel).
>
> **Acesse a aplicação Web:** [financas-pessoais-jet-three.vercel.app](https://financas-pessoais-jet-three.vercel.app/)

---

## Funcionalidades do MVP (Fase 1)

- **Autenticação e Segurança:** cadastro, login, logout e troca de senha com invalidação de sessões anteriores (`tokenVersion`), hash BCrypt, JWT em `expo-secure-store` (mobile) e cookie `HttpOnly` (web).
- **Contas e Categorias:** conta padrão e categorias padrão criadas no cadastro; gestão em **Perfil → Minhas contas**; seleção de categorias em chips sem ícones com criação rápida (**"+ Adicionar"**), edição e arquivamento (nunca exclusão com histórico).
- **Receitas e Despesas:** valores sempre em **centavos** (inteiros, sem `float`/`double`), listagem com filtros por período/tipo/conta/categoria, edição e exclusão com recálculo de saldo.
- **Cartões de Crédito, Parcelamento e Faturas:** cartões ilimitados, compras parceladas com resto de centavos na 1ª parcela, atribuição automática à fatura pelo dia de fechamento (incluindo meses curtos), aviso visual de limite sem bloqueio e status de fatura sempre calculado (`Aberta`, `Parcial`, `Paga`).
- **Pagamento Total e Parcial com Rateio Proporcional:** pagamento parcial mantido na mesma fatura e distribuição proporcional por categoria com alocação acumulada + método do maior resto (fechamento exato no centavo); compras no cartão só debitam do saldo e entram nos gráficos na **data do pagamento da fatura**.
- **Início e Análises (Mês / Ano):** cabeçalho preto com saldo consolidado, despesas e barra em pílula; card separado de faturas em aberto; gráficos de balanço (receitas x despesas) e comparação por categoria em preto e tons de cinza, calculados no backend.
- **Perfil:** edição de nome/e-mail, gerenciamento de contas e troca de senha.

---

## Stack

| Camada | Tecnologia |
|---|---|
| **Mobile & Web** | React Native + Expo, TypeScript estrito, Expo Router, NativeWind (Tailwind), fonte Poppins |
| **Shared** | Pacote `@financas/shared` com tipos TypeScript, validadores, formatadores `R$` e cliente da API |
| **Backend** | Java 17 + Spring Boot 3, Spring Security (JWT), JPA/Hibernate, Flyway |
| **Banco de Dados** | PostgreSQL (Supabase — plano gratuito) |
| **Testes** | JUnit 5 + MockMvc (67 testes no backend) · Jest (33 testes em `shared` e `mobile`) |
| **CI & Deploy** | GitHub Actions · Render (API Docker) · Vercel (Expo Web SPA) · Expo Go (iOS/Android) |

---

## Estrutura do Monorepo

```text
financas-pessoais/
├── apps/
│   ├── api/            # Backend Spring Boot + Dockerfile + migrações Flyway (V1..V7)
│   └── mobile/         # App Expo (iOS, Android e Web)
├── packages/
│   └── shared/         # Tipos TypeScript, validadores, formatadores e cliente HTTP
├── docs/               # Documentação de requisitos, arquitetura, Kanban e deploy
├── render.yaml         # Blueprint de deploy gratuito da API no Render
└── vercel.json         # Configuração de deploy gratuito da Web na Vercel
```

---

## Comandos Principais

### Frontend & Shared (raiz do monorepo)

```bash
npm install
npm run typecheck          # tsc --noEmit em packages/shared e apps/mobile
npm test                   # Jest em packages/shared e apps/mobile
npm run mobile:web         # Roda versão Web localmente (Expo)
npm run mobile:build:web   # Exporta bundle estático Web em apps/mobile/dist
```

### App no Celular (Expo Go — iOS / Android)

Configure `apps/mobile/.env` a partir de `apps/mobile/.env.example` apontando `EXPO_PUBLIC_API_URL` para a API (local ou produção no Render) e rode:

```bash
cd apps/mobile
npx expo start --tunnel
```

### Backend (Spring Boot)

Configure as variáveis de ambiente (ver `apps/api/.env.example`) e rode:

```bash
cd apps/api
./mvnw test                # Executa os 67 testes (JUnit 5 + H2 em modo PostgreSQL)
./mvnw spring-boot:run     # Sobe a API na porta 8080 (ou $PORT)
```

---

## Documentação

- [docs/README.md](./docs/README.md) — Requisitos funcionais, não funcionais e regras de negócio com exemplos numéricos (fonte de verdade)
- [docs/ARQUITETURA-E-PADROES.md](./docs/ARQUITETURA-E-PADROES.md) — Arquitetura, modelagem de dados, padrões de código e Git
- [docs/KANBAN-FASE1.md](./docs/KANBAN-FASE1.md) — Quadro Kanban da Fase 1 (MVP)
- [docs/DEPLOY-GRATUITO.md](./docs/DEPLOY-GRATUITO.md) — Guia passo a passo de deploy gratuito (Supabase + Render + Vercel + Expo Go)
- [docs/FASE2-METAS-ESTUDOS.md](./docs/FASE2-METAS-ESTUDOS.md) — Planejamento da Fase 2 (Metas e Estudos)

---

## Licença

Distribuído sob a licença **MIT**. Veja [LICENSE](./LICENSE) para mais informações.
