# Projeto Advogado — SaaS de Gestao para Escritorio de Advocacia

Monorepo com **Docker (MySQL 8.4 + Adminer)**, **Backend Java 27 + Spring Boot 4.2 + Flyway + Swagger** e **App Mobile Flutter**.

## Estrutura
- `docker-compose.yml` — MySQL 8.4 (`localhost:3307`, schema `projetoadvogado`) e Adminer (`http://localhost:8081`)
- `backend/` — API REST Multi-Tenant (`@TenantId`), JWT, RBAC e Flyway (`com.projetoadvogado`)
- `mobile/` — App Flutter conectado a API

## Como rodar localmente

### 1. Subir banco MySQL + Adminer
```powershell
docker compose up -d
```
*(Para abrir no MySQL Workbench local: Host `127.0.0.1`, Porta `3307`, Usuario `projetoadvogado`, Senha `projetoadvogado123`, Schema `projetoadvogado`.)*

### 2. Rodar Backend (API + Swagger)
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```
- Swagger UI: http://localhost:8080/swagger-ui.html
- Adminer (MySQL): http://localhost:8081

### 3. Rodar App Flutter
```powershell
cd mobile
flutter run -d chrome
```
