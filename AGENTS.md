# AGENTS.md

Instruções para agentes de IA (e para quem contribuir) no projeto **Finanças Pessoais**.

A fonte de verdade sobre requisitos e regras de negócio é o `README.md` (em `financas/docs/`). Documentos complementares na mesma pasta: `ARQUITETURA-E-PADROES.md`, `KANBAN-FASE1.md` e `FASE2-METAS-ESTUDOS.md`. Este arquivo resume o contexto, as decisões já tomadas e como trabalhar no código. **Em caso de conflito, o README vence.**

## 1. Visão geral

App gratuito de finanças pessoais, para celular e PC, com a mesma conta em todos os dispositivos. Controla receitas, despesas, cartões de crédito (parcelamento e faturas) e mostra gráficos por mês e ano.

Dono do projeto: estudante de Ciência da Computação. Ambiente de desenvolvimento: **Windows com WSL 2 (Ubuntu)**. Idioma do projeto: **português do Brasil** (interface, documentação e mensagens de erro).

## 2. Stack (usar o que o dono já domina)

O dono pediu para **aproveitar tecnologias que ele já conhece**. Não troque nem introduza ferramentas novas sem pedir antes.

| Camada | Escolha |
|---|---|
| App (celular e web) | React Native com Expo, TypeScript, Expo Router |
| Estilo | NativeWind (Tailwind) |
| Backend | Java 17 + Spring Boot, em camadas (Controller, Service, Repository) |
| Banco | PostgreSQL (plano gratuito) |
| Autenticação | JWT com Spring Security |
| Testes | JUnit (backend), Jest (app) |
| CI | GitHub Actions |

Tudo deve poder rodar **sem custo** (planos gratuitos). Não adicione serviços pagos.

### Estrutura do monorepo

```
financas/
├── apps/
│   ├── mobile/      # app Expo (celular e versão web)
│   └── api/         # backend Spring Boot
├── packages/
│   └── shared/      # tipos TypeScript e cliente da API
└── docs/            # README com requisitos e regras de negócio
```

## 3. Escopo

### Dentro do MVP

Cadastro e login · contas/carteiras · receitas e despesas · categorias personalizadas · cartões ilimitados · compras parceladas · faturas e pagamento (total e parcial) · abas por mês e ano · gráficos de balanço e por categoria · perfil e troca de senha.

### Fora do escopo (não implementar sem pedido explícito)

- Recorrentes, orçamento por categoria, metas, busca com comprovante, exportar CSV e alerta de vencimento (fase 2)
- **Transferência entre contas**
- **PIN e biometria** (o perfil usa apenas troca de senha)
- Tema escuro
- Uso offline e sincronização
- Cálculo automático de juros do rotativo
- Ícones nas categorias

## 4. Regras de negócio essenciais

Resumo para consulta rápida. Os detalhes e os exemplos numéricos estão no README.

1. **Dinheiro sempre em centavos**, como inteiro. Nunca usar `float` ou `double`.
2. **Compra no cartão não mexe no saldo.** O dinheiro só sai quando a fatura é paga.
3. **Gráficos só contam compras no cartão depois do pagamento da fatura**, no **mês da data do pagamento**.
4. **Fatura:** compra feita antes do dia de fechamento entra na fatura corrente; no dia do fechamento ou depois, vai para a seguinte.
5. **Parcelamento:** valor base = total ÷ N (arredondado para baixo); o resto de centavos vai para a **primeira parcela**.
6. **Status da fatura é calculado**, nunca gravado: aberta (sem pagamento), parcial, paga.
7. **Pagamento parcial é permitido.** O resto continua na mesma fatura, sem migrar para a seguinte.
8. **Distribuição do pagamento por categoria é proporcional**, com **alocação acumulada** e método do **maior resto**, para a soma fechar exatamente quando a fatura for paga por inteiro.
9. **Faturas em aberto** aparecem no Início, separadas do saldo e dos gráficos.
10. **Edição de parcelamento:** só é possível em parcelas de faturas sem nenhum pagamento.
11. **Categorias:** são de despesa ou de receita, nome único por tipo e usuário; categoria com histórico é **arquivada**, nunca excluída. Conta e cartão com movimentações também só são arquivados.
12. Ultrapassar o limite do cartão gera **aviso**, não bloqueio.
13. Juros e encargos do rotativo são lançados pelo usuário como despesa comum.
14. **Isolamento por usuário:** toda consulta deve ser filtrada pelo usuário autenticado.

## 5. Interface e design

Seguir o padrão visual de um kit de UI de finanças fornecido pelo dono, **mantendo o preto como cor principal**.

- Cabeçalho preto com saldo total e despesas, divisor vertical e barra de progresso em pílula
- Folha clara (cinza muito claro) com cantos bem arredondados sobre o cabeçalho
- Linhas de transação: ícone quadrado, título e data, categoria, valor
- Controle segmentado, cartões arredondados, botões em pílula
- Navegação inferior flutuante com **5 abas**: Início, Análises, Transações, Cartões e Perfil
- Fonte do kit: Poppins
- Sem cores nos valores: despesas identificadas pelo sinal de menos; gráficos em preto e cinza (mensagens de erro de validação em formulários podem usar vermelho discreto para acessibilidade)

### Categorias (comportamento definido)

- Aparecem em um **card de seleção** ao criar receita ou despesa, como chips **sem ícones**
- O card tem a opção **"+ Adicionar"**, que pede apenas o nome (o tipo herda da transação)
- **Segurar o chip** abre as opções de editar o nome ou arquivar
- Não há aba nem tela própria de categorias

### Telas definidas

Início, Nova transação, card de categorias, Nova categoria, Transações, Cartões e fatura, Pagar fatura, Análises, Perfil, Editar perfil, Segurança e Trocar senha.

## 6. Convenções de código

### Gerais

- Código e identificadores em **inglês** (classes, variáveis, rotas REST, tabelas/colunas SQL); textos da interface, documentação e mensagens de erro sempre em **português do Brasil**
- Valores monetários formatados só na camada de exibição (R$ 1.234,56)
- Datas como data sem hora, no fuso `America/Sao_Paulo`
- Commits pequenos e descritivos; um assunto por commit

### Backend (Spring Boot)

- Arquitetura em camadas: Controller → Service → Repository. Regra de negócio fica no **Service**, não no Controller
- DTOs para entrada e saída; não expor entidades diretamente
- Operações que alteram várias tabelas (criar compra parcelada, registrar pagamento) devem ser **transacionais**
- Relatórios e distribuição por categoria são calculados **no backend**, para o celular e o PC mostrarem os mesmos números
- Validar toda entrada no backend

### App (Expo)

- TypeScript estrito; sem `any` desnecessário
- Roteamento com Expo Router
- Estilos com NativeWind
- Tipos e cliente da API ficam em `packages/shared`, sem duplicar nos apps
- Lembrete: Expo Router e o Next.js usam a mesma ideia de rotas por arquivo

## 7. Segurança

- Senhas apenas com hash (BCrypt); nunca em texto puro
- Token JWT com expiração; no celular guardar em `expo-secure-store`; na web, cookie `httpOnly`
- HTTPS sempre
- Nunca commitar chaves, segredos ou credenciais; usar variáveis de ambiente
- Não registrar senhas, tokens nem valores financeiros em logs
- Trocar a senha exige a senha atual e invalida as sessões anteriores

## 8. Testes

- As regras de negócio da seção 4 **devem ter testes automatizados**, em especial: parcelamento com resto, atribuição à fatura pelo dia de fechamento, status da fatura, pagamento parcial e distribuição proporcional por categoria
- Use os exemplos numéricos do README (seção 6) como casos de teste
- Rode os testes antes de concluir qualquer alteração

## 9. Comandos

```bash
# Monorepo (raiz)
npm run typecheck          # tsc --noEmit em packages/shared e apps/mobile
npm test                   # Jest em packages/shared e apps/mobile
npm run mobile:build:web   # Exporta bundle estático web em apps/mobile/dist

# App (rodar no WSL 2; usar túnel para o celular enxergar o servidor)
cd apps/mobile && npx expo start --tunnel

# Backend
cd apps/api && ./mvnw spring-boot:run
cd apps/api && ./mvnw test
```

Observação sobre o WSL 2: o emulador Android roda mal dentro do WSL. Para testar no celular, use o Expo Go com `--tunnel`.

## 10. Como o agente deve trabalhar

- **Siga o README.** Se uma tarefa contrariar uma regra de negócio, avise antes de implementar.
- **Não amplie o escopo.** Itens da fase 2 e os listados como fora do escopo só entram se o dono pedir.
- **Pergunte antes de decidir** quando algo for ambíguo ou não estiver definido (por exemplo, uso offline ou tela de gerenciamento de categorias).
- **Mostre as decisões.** Ao tomar uma decisão de projeto, explique brevemente o motivo.
- **Mantenha a documentação em dia.** Se uma regra mudar, atualize o README e este arquivo no mesmo trabalho.
- **Trabalhe por etapas**, seguindo o roadmap abaixo, sem pular dependências.
- **Sempre trabalhe via branch + Pull Request.** Para qualquer correção, ajuste ou nova funcionalidade, nunca faça push direto na `main`: crie uma branch dedicada, abra um Pull Request e **aguarde o merge** pelo dono do projeto.
- **Atualize o Release após cada merge.** Sempre que um PR for mergeado na `main`, publique/atualize o Release no GitHub seguindo SemVer (`v1.0.x` para correções/ajustes, `v1.x.0` para novas funcionalidades).

## 11. Roadmap do MVP

1. Cadastro, login e troca de senha
2. Contas e categorias (card de seleção, criação e arquivamento)
3. Receitas e despesas
4. Cartões, compras parceladas e faturas
5. Pagamento de fatura (total e parcial) com distribuição proporcional
6. Abas de mês e ano
7. Gráficos de balanço e de comparação por categoria
8. Perfil e edição de dados
9. Versão web e mobile funcionando com a mesma conta

## 12. Pontos em aberto e decisões confirmadas

### Confirmados pelo dono
- **Estrutura:** monorepo na subpasta `financas/` com documentação em `financas/docs/`
- **Fechamento do cartão:** compra no dia do fechamento ou depois entra na **fatura seguinte**
- **Categorias padrão no cadastro:** Despesas (*Alimentação, Transporte, Moradia, Saúde, Lazer, Educação, Outros*) e Receitas (*Salário, Renda Extra, Outros*)
- **Gestão de contas:** conta inicial criada no cadastro + gerenciamento em **"Minhas contas"**, no Perfil
- **Identificadores de código:** em **inglês** (interface e erros em `pt-BR`)
- **Fase 2 (Metas e Estudos):** documentada em `financas/docs/FASE2-METAS-ESTUDOS.md` (modular no mesmo app, após o MVP)

### Ainda em aberto
- Uso **offline** no celular (hoje fora do MVP; exige o app online)

## 13. Visão de Longo Prazo (IA e Monetização — Pós-MVP)

> **Importante:** os itens abaixo são diretrizes futuras para orientar decisões arquiteturais desde já, mas **não devem ser implementados no MVP** sem solicitação explícita.

- **Integração futura com IA:**
  - Sempre acionar provedores de IA **pelo backend** (nunca expor API keys no app mobile).
  - Prever abstração de provedor (`AiProvider`) para permitir começar em planos gratuitos (ex.: Gemini API Free Tier, Groq, OpenRouter `:free`) e migrar depois para APIs pagas de baixo custo (ex.: DeepSeek) se necessário.
  - A IA interpreta linguagem natural e gera resumos com base em JSONs enxutos agregados pelo backend; **todo cálculo financeiro e validação de centavos permanece determinístico no backend**.
- **Monetização e Abertura para Terceiros (Pós-validação):**
  - Repositório **público** sob licença MIT (portfólio e open source; credenciais sempre isoladas em variáveis de ambiente).
  - Estratégia prevista: **SaaS / Freemium** (núcleo financeiro gratuito e recursos com custo operacional — como IA ou automações — em plano pago/assinatura).
  - Quando abrir para terceiros em produção, incluir obrigatoriamente: fluxo de recuperação de senha por e-mail, Política de Privacidade/Termos de Uso, **exclusão de conta e dados (LGPD / App Store)**, backups automáticos e rate limiting na API.
