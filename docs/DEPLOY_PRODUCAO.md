# Guia de Deploy em Producao — Projeto Advogado

Este guia explica passo a passo como publicar o **Projeto Advogado** em producao integrando **Joomla + Bootstrap** na **HostGator** com o **App Flutter Web/Mobile** e a **API Spring Boot (Java 27) + MySQL 8.4 + MinIO/S3**.

---

## 1. Arquitetura de Dominios e Servicos

```mermaid
flowchart LR
    Usuario["Navegador / Celular"]
    Joomla["seudominio.com.br<br/>Joomla + Bootstrap<br/>(HostGator cPanel)"]
    AppWeb["app.seudominio.com.br<br/>Flutter Web (arquivos estaticos)<br/>(HostGator cPanel)"]
    Mobile["App Android (.aab) / iOS (.ipa)"]
    Caddy["api.seudominio.com.br<br/>Proxy Reverso + HTTPS Automatico<br/>(Caddy / Railway / Render)"]
    Api["API Spring Boot (Java 27)<br/>Docker Container (porta 8080)"]
    MySQL[("MySQL 8.4<br/>35 tabelas + Flyway")]
    MinIO[("MinIO / AWS S3 / R2<br/>PDFs e Comprovantes")]

    Usuario --> Joomla
    Joomla -- "Botao Acessar Sistema" --> AppWeb
    Usuario --> AppWeb
    Usuario --> Mobile
    AppWeb -- "HTTPS + JWT + CORS" --> Caddy
    Mobile -- "HTTPS + JWT" --> Caddy
    Caddy --> Api
    Api --> MySQL
    Api --> MinIO
```

### Por que separar em 3 enderecos?
* **`seudominio.com.br` (HostGator — Joomla + Bootstrap):** seu site institucional (SEO, paginas do escritorio, blog, formulario de contato). Continua na hospedagem compartilhada da HostGator onde o Joomla/PHP funciona perfeitamente.
* **`app.seudominio.com.br` (HostGator — Flutter Web):** o Flutter gera HTML/JS/WASM puros (`mobile/build/web/`). Como sao arquivos estaticos, voce pode hospedar **sem custo extra** criando um subdominio no proprio cPanel da HostGator!
* **`api.seudominio.com.br` (VPS com Docker ou Railway/Render):** hospedagem compartilhada PHP nao roda Java 27 + Docker + agendador `@Scheduled` 24h. Por isso, a API Spring Boot + MySQL + MinIO sobe em um container Docker dedicado com HTTPS obrigatorio.

---

## 2. Configuracao de DNS na HostGator (Zona de DNS / cPanel)

No **cPanel da HostGator -> Zone Editor**, configure:

| Tipo | Nome | Valor / Destino | Para que serve |
| :--- | :--- | :--- | :--- |
| `A` | `seudominio.com.br` | IP da HostGator (ja configurado) | Site institucional Joomla + Bootstrap |
| `A` / Subdominio | `app.seudominio.com.br` | Pasta `/public_html/app` na HostGator | Painel Web Flutter (`flutter build web`) |
| `A` (ou `CNAME`) | `api.seudominio.com.br` | IP publico da VPS (ou CNAME do Railway/Render) | API Spring Boot + MySQL + MinIO |

> **Importante:** Ative o **SSL gratuito (AutoSSL / Let's Encrypt)** na HostGator para `seudominio.com.br` e `app.seudominio.com.br`.

---

## 3. Publicar a API Spring Boot (`api.seudominio.com.br`)

### Opcao A — VPS com Docker (ex.: HostGator VPS, Contabo, Hetzner, DigitalOcean)

1. Conecte via SSH na VPS (Ubuntu 22.04/24.04) com Docker e Docker Compose instalados e clone o repositorio:
   ```bash
   git clone https://github.com/IasminMara/Projeto-advogado.git
   cd Projeto-advogado
   ```
2. Crie o arquivo de segredos `.env.prod` a partir do modelo (ele esta no `.gitignore` e **nunca** vai para o Git):
   ```bash
   cp .env.prod.example .env.prod
   nano .env.prod
   ```
   Gere um `JWT_SECRET` forte no proprio terminal da VPS:
   ```bash
   openssl rand -base64 48
   ```
   Ajuste `CORS_ALLOWED_ORIGINS` com seus dominios reais:
   ```env
   CORS_ALLOWED_ORIGINS=https://app.seudominio.com.br,https://seudominio.com.br,https://www.seudominio.com.br
   ```
3. Configure o dominio da API no Caddy (gera HTTPS Let's Encrypt automaticamente):
   ```bash
   cp deploy/Caddyfile.example deploy/Caddyfile
   nano deploy/Caddyfile
   ```
4. Suba toda a stack de producao (build multi-stage Java 27 + MySQL 8.4 + MinIO + Caddy):
   ```bash
   docker compose -f docker-compose.prod.yml --env-file .env.prod up -d --build
   ```
5. Valide se a API responde com HTTPS:
   ```bash
   curl https://api.seudominio.com.br/actuator/health
   # Esperado: {"status":"UP"}
   ```

### Opcao B — PaaS gerenciado (Railway ou Render)
1. Conecte seu repositorio GitHub e aponte o **Root Directory** para `backend` (ele detecta automaticamente `backend/Dockerfile`).
2. Provisione um banco **MySQL 8** gerenciado e um bucket **Cloudflare R2 / AWS S3** (compativel com `APP_STORAGE_TIPO=s3`).
3. Preencha nas *Environment Variables* todas as chaves de `.env.prod.example` + `SPRING_PROFILES_ACTIVE=prod`.
4. Vincule o custom domain `api.seudominio.com.br` usando o `CNAME` informado pela plataforma.

---

## 4. Publicar o Flutter Web na HostGator (`app.seudominio.com.br`)

### Jeito mais rapido (1 unico comando no Windows — gera o `.zip` pronto!)
Execute no PowerShell o script [deploy/scripts/preparar-release-hostgator.ps1](../deploy/scripts/preparar-release-hostgator.ps1):
```powershell
cd "C:\Users\Gamer\Documents\GitHub\Projeto advogado"
powershell -ExecutionPolicy Bypass -File .\deploy\scripts\preparar-release-hostgator.ps1 -ApiUrl "https://api.seudominio.com.br"
```
Ele compila o Flutter Web (`--release`), inclui automaticamente o `.htaccess` (HTTPS + SPA fallback + Gzip) e cria **`deploy/out/hostgator-app-web.zip`**.

Depois, no **cPanel da HostGator -> Dominios -> Subdominio** `app.seudominio.com.br` (pasta `public_html/app`):
1. Abra o **Gerenciador de Arquivos** -> entre em `public_html/app`.
2. Clique em **Carregar (Upload)** e envie **`hostgator-app-web.zip`**.
3. Clique com o botao direito no `.zip` -> **Extrair (Extract)** e depois apague o `.zip`.
4. Acesse `https://app.seudominio.com.br` e faca login!

*(Se preferir fazer manualmente sem script, rode `flutter build web --release --dart-define=API_BASE_URL=https://api.seudominio.com.br` dentro de `mobile/` e copie o conteudo de `mobile/build/web/` + [deploy/hostgator/.htaccess](../deploy/hostgator/.htaccess) para `public_html/app`.)*

---

## 5. Integrar com o Site Joomla + Bootstrap (`seudominio.com.br`)

1. No painel administrativo do **Joomla**, acesse **Conteudo -> Modulos do Site -> Novo -> Personalizado (HTML)** (ou abra o artigo da pagina inicial).
2. Alterne o editor para **Modo Codigo / HTML** e cole o bloco pronto de [deploy/joomla-bootstrap/secao-acesso-sistema.html](../deploy/joomla-bootstrap/secao-acesso-sistema.html), trocando `https://app.seudominio.com.br` pelo seu endereco real.
3. Voce tambem pode adicionar um item no menu principal do Joomla do tipo **URL Externa** chamado **"Area do Cliente / Sistema"** apontando para `https://app.seudominio.com.br`.

---

## 6. Gerar Builds Mobile (Android `.aab` e iOS `.ipa`)

### Android (Google Play Store)
```powershell
cd "C:\Users\Gamer\Documents\GitHub\Projeto advogado\mobile"
C:\src\flutter\bin\flutter.bat build appbundle --release --dart-define=API_BASE_URL=https://api.seudominio.com.br
```
Arquivo gerado: `mobile/build/app/outputs/bundle/release/app-release.aab`.

### iOS (Apple App Store — requer macOS + Xcode)
```bash
cd mobile
flutter build ipa --release --dart-define=API_BASE_URL=https://api.seudominio.com.br
```

---

## 7. Checklist Final de Seguranca e LGPD em Producao

- [ ] `SPRING_PROFILES_ACTIVE=prod` ativo na API (usa `application-prod.yml`).
- [ ] `JWT_SECRET` unico e aleatorio com 64+ caracteres (nunca reusar a chave de dev).
- [ ] `SWAGGER_ENABLED=false` em producao (documentacao fechada ao publico).
- [ ] HTTPS obrigatorio em `seudominio.com.br`, `app.seudominio.com.br` e `api.seudominio.com.br`.
- [ ] `CORS_ALLOWED_ORIGINS` restrito apenas aos seus dominios reais (sem `*`).
- [ ] Portas do MySQL (`3306`) e MinIO (`9000`) fechadas para a internet (apenas rede interna Docker).
- [ ] Rotina diaria de backup do MySQL agendada com [deploy/scripts/backup-mysql.sh](../deploy/scripts/backup-mysql.sh) (retencao de 14 dias em `.sql.gz`) e backup do bucket S3/MinIO.
- [ ] Conferir na tabela `registros_auditoria` se o `ip_origem` esta gravando o IP real do cliente (garantido por `server.forward-headers-strategy: framework` + headers `X-Forwarded-For` no proxy reverso).
- [ ] **Requisitos Google Play Store & Apple App Store atendidos:** botao de **Autoexclusao de Conta** (`POST /api/v1/auth/minha-conta/excluir`) e **Portabilidade de Dados LGPD** (`GET /api/v1/auth/minha-conta/exportar`) ativos dentro do App Flutter (Equipe e Portal do Cliente).
