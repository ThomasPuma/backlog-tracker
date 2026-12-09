# Backlog Tracker

Aplicación web full-stack para llevar el seguimiento personal de **videojuegos, anime, series y lectura** (novelas, manga y cómic), registrando avances con notas, calificaciones y autocompletado desde catálogos públicos.

## Stack tecnológico

- **Backend:** Java 21 + Spring Boot 4 (Spring WebMVC, Spring Data JPA, Jakarta Validation, `RestClient`)
- **Base de datos:** PostgreSQL 18 (`CHECK` constraints, `FOREIGN KEY` con `ON DELETE CASCADE`, índices y consultas `GROUP BY`)
- **Frontend:** Angular 18 (Standalone Components, `HttpClient`, `ReactiveFormsModule`)

## Estructura del proyecto

- `database/schema.sql` y `database/seed.sql` — Esquema relacional en PostgreSQL y datos iniciales.
- `backend/` — API REST en Spring Boot (puerto `8080`) con arquitectura en capas (`controller → service → repository`, `model`, `dto`, `exception`).
- `frontend/` — Aplicación Angular (puerto `4200`).

## Cómo ejecutar en local

1. **Base de datos PostgreSQL:** crear `backlog_tracker_db` y cargar `database/schema.sql` (y opcionalmente `database/seed.sql`).
2. **Backend (Spring Boot):**
   ```powershell
   cd backend
   .\mvnw.cmd spring-boot:run
   ```
3. **Frontend (Angular):**
   ```powershell
   cd frontend
   npx ng serve
   ```
4. Abrir `http://localhost:4200`.
