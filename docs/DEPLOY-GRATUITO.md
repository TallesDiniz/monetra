# Guia de Deploy Gratuito (R$ 0,00) — Finanças Pessoais

Este guia detalha como publicar o MVP completo (**PostgreSQL + API Spring Boot + Versão Web + App Mobile**) usando exclusivamente planos gratuitos, sem commitar nenhum segredo no repositório.

---

## 1. Banco de Dados PostgreSQL (Neon ou Supabase — Plano Gratuito)

1. Crie uma conta gratuita no **Supabase** (`supabase.com`) ou **Neon** (`neon.tech`) e crie um novo projeto/banco.
2. No **Supabase**, use o método **Session pooler** (porta `5432`) para garantir compatibilidade **IPv4** com o plano gratuito do Render (não use a porta `6543` / Transaction Pooler por causa dos locks do Flyway).
3. Monte as variáveis JDBC separadamente (**sem** `usuario:senha@` dentro da `DB_URL`):
   - `DB_URL`: `jdbc:postgresql://<HOST-POOLER>:5432/postgres?sslmode=require`
   - `DB_USERNAME`: usuário do banco (ex.: `postgres.<project-ref>` no Session Pooler do Supabase)
   - `DB_PASSWORD`: senha do banco
4. Não é necessário criar tabelas manualmente — o **Flyway** aplica automaticamente todas as migrações (`V1` a `V6`) na subida da API com `ddl-auto: validate`.
5. **Segurança no Supabase (RLS):** como a aplicação não usa a Data API pública do Supabase, ative **Row Level Security (RLS)** em todas as tabelas do schema `public` (sem criar policies para `anon`/`authenticated`) e/ou desative a Data API em **Project Settings → Data API**. O backend Spring Boot conecta como role `postgres` (que ignora RLS) e continua funcionando normalmente.

---

## 2. Backend Spring Boot em HTTPS (Render — Plano Gratuito com Docker)

O repositório já possui `apps/api/Dockerfile` (multi-stage, Java 17, timezone `America/Sao_Paulo`, ajustado para containers de 512 MB) e `render.yaml` na raiz.

1. Acesse **Render** (`render.com`) → **New + → Blueprint** (ou **Web Service** apontando para o repositório com `Root Directory = apps/api` e `Runtime = Docker`).
2. Configure as variáveis de ambiente no painel (nunca no Git):
   - `DB_URL`: string JDBC do passo 1
   - `DB_USERNAME`: usuário do passo 1
   - `DB_PASSWORD`: senha do passo 1
   - `JWT_SECRET`: gere uma chave aleatória forte com pelo menos 32 caracteres (ex.: `openssl rand -base64 48`)
   - `JWT_EXPIRATION_SECONDS`: `604800` (7 dias)
   - `JWT_COOKIE_NAME`: `financas_token`
   - `JWT_COOKIE_SECURE`: `true`
   - `JWT_COOKIE_SAME_SITE`: `None` (obrigatório para cookie `HttpOnly` cross-site em HTTPS entre Vercel e Render)
   - `CORS_ALLOWED_ORIGINS`: URL da versão Web publicada no passo 3 (ex.: `https://financas-pessoais.vercel.app`)
3. Aguarde o deploy finalizar e teste o healthcheck:
   ```text
   GET https://<sua-api>.onrender.com/api/v1/health
   ```
   Deve responder `200 OK` com status `"UP"`.

> **Observação sobre plano gratuito:** no Render Free, o serviço entra em repouso após 15 minutos sem tráfego e leva ~30–50s para acordar na primeira requisição.

---

## 3. Frontend Web (Vercel ou Cloudflare Pages — Plano Gratuito)

O repositório já inclui `vercel.json` configurado para o monorepo (`npm run mobile:build:web` → `apps/mobile/dist` com fallback SPA para Expo Router).

### Na Vercel
1. Acesse **Vercel** (`vercel.com`) → **Add New → Project** e importe o repositório `financas-pessoais`.
2. Mantenha o Root Directory na raiz do monorepo (o `vercel.json` já define `installCommand`, `buildCommand`, `outputDirectory` e `rewrites`).
3. Adicione a variável de ambiente:
   - `EXPO_PUBLIC_API_URL`: `https://<sua-api>.onrender.com` (sem barra no final)
4. Clique em **Deploy**.
5. Copie a URL gerada (ex.: `https://financas-pessoais.vercel.app`) e atualize `CORS_ALLOWED_ORIGINS` no Render (passo 2).

### Alternativa: Cloudflare Pages
- **Build command:** `npm run mobile:build:web`
- **Build output directory:** `apps/mobile/dist`
- **Variável de ambiente:** `EXPO_PUBLIC_API_URL=https://<sua-api>.onrender.com`

---

## 4. App Mobile apontando para a API em Produção

1. Crie `apps/mobile/.env` a partir de `apps/mobile/.env.example` (esse arquivo está no `.gitignore`):
   ```env
   EXPO_PUBLIC_API_URL=https://<sua-api>.onrender.com
   ```
2. Para rodar no celular via Expo Go (no WSL 2):
   ```bash
   cd apps/mobile
   npx expo start --tunnel
   ```
3. Para gerar APK Android gratuito (opcional), utilize **EAS Build** no plano gratuito da Expo definindo `EXPO_PUBLIC_API_URL` nas variáveis do perfil de produção no `eas.json`.

---

## 5. Checklist de Validação Pós-Deploy

- [ ] `GET /api/v1/health` responde `200 OK` em HTTPS.
- [ ] Cadastro e login funcionam no navegador desktop com cookie `HttpOnly` (`Secure; SameSite=None`) e logout limpa o cookie.
- [ ] Login com a mesma conta no celular (Expo Go) e no navegador exibe **exatamente os mesmos números** de saldo, faturas e gráficos.
- [ ] Nenhum segredo, token ou valor financeiro aparece nos logs do servidor.
