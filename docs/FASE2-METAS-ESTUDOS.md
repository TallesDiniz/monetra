# Fase 2 — Planejamento Pessoal, Metas e Estudos

> **Status:** Documentado para a Fase 2. **Não implementar durante o MVP (Fase 1)** sem solicitação explícita.

## 1. Visão e Objetivo

Expandir o aplicativo **Finanças Pessoais** para um **ecossistema all-in-one modular** focado em uso no celular, mantendo o mesmo login, banco de dados e estética minimalista (preto e cinza).

A decisão de integrar no mesmo app se baseia no fato de que grande parte das metas pessoais anuais (reserva financeira, CNH, montagem de setup, compras planejadas, livros, cursos) tem **relação direta com dinheiro**, permitindo acompanhar o progresso financeiro e pessoal em um único lugar.

---

## 2. Fronteira de Escopo (O que entra vs. O que fica fora)

### O que entra no app (Fase 2)
- Planejamento anual de **Metas e Objetivos** agrupados por ano e área.
- Acompanhamento de **Estudos** orientado a progresso (cursos/disciplinas por checklist de módulos, contagem de livros/exercícios/horas, custos de estudo).
- Vínculo opcional entre metas financeiras e dados reais do módulo de Finanças.

### O que fica fora do app
- Caderno de anotações longas, resumos em texto rico, armazenamento de PDFs e flashcards (para isso, usar ferramentas dedicadas como **Obsidian** ou **Notion**).
- Agenda/calendário detalhado por horário ou timer Pomodoro.

---

## 3. Os 3 Formatos de Meta

Toda meta pessoal, financeira ou de estudo será representada por um único modelo flexível com **3 tipos**:

| Tipo | Código | Como mede progresso | Exemplos reais |
|---|---|---|---|
| **Financeira** | `FINANCIAL` | `valor_atual / valor_alvo` (em centavos) | Reserva de 3 meses de salário; Tirar CNH; Comprar violão/guitarra |
| **Checklist (Subitens)** | `CHECKLIST` | `itens_concluidos / total_itens` (cada item pode ter custo estimado opcional em centavos) | Terminar setup (mouse, teclado, fone, controle); Visual (cabelo, roupas, óculos); Curso de Spring Boot (módulos 1..8) |
| **Numérica (Contador)** | `NUMERIC` | `quantidade_atual / quantidade_alvo` + unidade livre | Ler 6 livros no ano (`livros`); Coleção de 20 livros (`livros`); Resolver 50 exercícios (`exercícios`) |

---

## 4. Organização e Classificação

Cada meta possui:
- **Ano de referência** (ex.: `2027`) — permite histórico anual sem poluir o ano atual.
- **Área / Grupo** (personalizável, com padrão inicial):
  - `Financeiras`
  - `Pessoais`
  - `Visual`
  - `Estudos`
  - `Opcional` *(ou atributo de prioridade separado — ver abaixo)*
- **Prioridade:** `ESSENTIAL` (Principal) ou `OPTIONAL` (Opcional / Desejo).
- **Status (calculado ou manual):** `NOT_STARTED`, `IN_PROGRESS`, `COMPLETED`, `ARCHIVED`.

---

## 5. Mapeamento do Planejamento 2027 (Caso de Uso Real)

Baseado no arquivo `Planejamento 2027 -.txt`:

| Área | Meta | Prioridade | Tipo sugerido | Detalhes / Subitens |
|---|---|---|---|---|
| **Visual** | Mudar estilo de cabelo | Principal | Checklist (ou simples) | 1 item concluível |
| **Visual** | Mudar estilo de roupas (clássico minimalista) | Principal | Checklist + Custo opcional | Lista de peças-chave |
| **Visual** | Comprar óculos | Principal | Financeira | Valor-alvo estimado |
| **Financeiras** | Reserva de no mínimo 3 meses de salário | Principal | Financeira | Valor-alvo = `3 × salário`, vínculo opcional com conta de reserva |
| **Financeiras** | Ter uma fonte de renda extra | Principal | Checklist | Etapas para estruturar renda extra |
| **Pessoais** | Tirar CNH | Principal | Financeira ou Checklist | Exame, autoescola, provas (com custo por etapa) |
| **Pessoais** | Terminar setup | Principal | Checklist + Custo opcional | Mouse, teclado, fone/headset, controle (PS5 ou Xbox Series) |
| **Pessoais** | Comprar violão ou guitarra | Principal | Financeira | Valor-alvo estimado |
| **Pessoais** | Coleção de no mínimo 20 livros | Principal | Numérica | Alvo: `20`, unidade: `livros` |
| **Pessoais** | Ler no mínimo 6 livros no ano | Principal | Numérica | Alvo: `6`, unidade: `livros` |
| **Estudos** | *(Exemplo)* Concluir trilha Spring Boot / React Native | Principal | Checklist | Módulos/projetos como subitens |
| **Estudos** | *(Exemplo)* Prática semanal de algoritmos | Principal | Numérica | Alvo: `50`, unidade: `exercícios` |
| **Pessoais** | Comprar um notebook | Opcional | Financeira | Valor-alvo estimado |
| **Pessoais** | Trocar de guarda-roupa | Opcional | Financeira | Valor-alvo estimado |
| **Pessoais** | Reformar quarto | Opcional | Checklist + Custo opcional | Pintura, móveis, iluminação |

---

## 6. Integração com o Módulo de Finanças (MVP)

Para manter o acoplamento baixo e limpo:
1. **Vínculo opcional por Conta (Reserva):** Uma meta `FINANCIAL` pode opcionalmente apontar para uma conta específica (ex.: *"Reserva de Emergência"*), usando o saldo real daquela conta como progresso automático.
2. **Aporte manual na meta:** Se não estiver vinculada a uma conta, o usuário registra manualmente o progresso (ou vincula uma despesa/compra já feita).
3. **Custo estimado em Checklists:** Permite responder *"Quanto ainda falta gastar para concluir minhas metas de 2027?"* somando o custo estimado dos subitens ainda pendentes.

---

## 7. Modelagem Preliminar de Dados (Fase 2)

Seguindo os mesmos padrões do MVP (identificadores em inglês, valores em centavos `BIGINT`, isolamento por `user_id`, arquivamento via `archived_at`):

- **`goals`**
  - `id` (UUID/BIGINT PK)
  - `user_id` (FK → `users.id`, obrigatório)
  - `title` (VARCHAR)
  - `description` (TEXT, opcional)
  - `year` (INT, ex.: `2027`)
  - `area` (VARCHAR — ex.: `FINANCIAL`, `PERSONAL`, `VISUAL`, `STUDY`)
  - `priority` (VARCHAR — `ESSENTIAL` | `OPTIONAL`)
  - `type` (VARCHAR — `FINANCIAL` | `CHECKLIST` | `NUMERIC`)
  - `target_amount_cents` (BIGINT, nullable — para `FINANCIAL`)
  - `current_amount_cents` (BIGINT, default `0` — para `FINANCIAL` manual)
  - `linked_account_id` (FK → `accounts.id`, nullable — progresso automático)
  - `target_count` (INT, nullable — para `NUMERIC`)
  - `current_count` (INT, default `0` — para `NUMERIC`)
  - `unit_label` (VARCHAR, nullable — ex.: `"livros"`, `"exercícios"`, `"horas"`)
  - `completed_at` (TIMESTAMP, nullable)
  - `archived_at` (TIMESTAMP, nullable)
  - `created_at` / `updated_at`

- **`goal_checklist_items`**
  - `id` (PK)
  - `goal_id` (FK → `goals.id`)
  - `title` (VARCHAR — ex.: `"Mouse"`, `"Teclado"`)
  - `estimated_cost_cents` (BIGINT, nullable)
  - `is_done` (BOOLEAN, default `false`)
  - `display_order` (INT)
  - `done_at` (TIMESTAMP, nullable)

---

## 8. Navegação no Mobile (Sem Quebrar as 5 Abas)

O MVP já utiliza 5 abas inferiores fixas (*Início, Análises, Transações, Cartões, Perfil*). Como metas anuais são revisadas semanalmente/mensalmente (e não a cada compra), o acesso na Fase 2 deve ser feito por:
- **Card de resumo "Metas 2027"** na tela **Início** (com progresso geral % e atalho direto para a tela de Metas & Estudos); e/ou
- Atalho em **Análises** (aba/segmento "Metas").

---

## 9. Demais Itens Previstos para a Fase 2 (Backlog Futuro)

Além de Metas & Estudos, permanecem reservados para a Fase 2:
- Transações recorrentes (fixas mensais)
- Orçamento mensal por categoria
- Busca com anexo de comprovante
- Exportação de dados em CSV
- Alertas de vencimento de fatura
