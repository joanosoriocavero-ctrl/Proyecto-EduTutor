# EduTutor

Sistema web de gestión de tutorías académicas (IESP Horizonte) — Trabajo del curso **Open-Source Software (1FIS0303)**, UPC.

| Carpeta  | Contenido                                                                 |
|----------|---------------------------------------------------------------------------|
| `back/`  | API REST en **Spring Boot** (Java 17, Spring Data JPA, PostgreSQL, Flyway, Spring Security + JWT) con enfoque **DDD** |
| `front/` | SPA en **Angular** + **Angular Material**                                 |

## Requisitos

- Java 17+ (el proyecto trae Maven Wrapper, no hace falta instalar Maven)
- Node.js 22+ y npm
- Docker (para levantar PostgreSQL local)
- VS Code con las extensiones recomendadas (`.vscode/extensions.json`): *Extension Pack for Java*, *Spring Boot Extension Pack* y *Angular Language Service*

## Levantar en local

```bash
# 1. Base de datos
cp .env.example .env
docker compose up -d

# 2. Backend  -> http://localhost:8080  (Swagger: /swagger-ui.html)
cd back
./mvnw spring-boot:run

# 3. Frontend -> http://localhost:4200
cd front
npm install
npm start
```

## Módulos (bounded contexts)

| Módulo | Contexto      | Historias      | Responsable                    |
|--------|---------------|----------------|--------------------------------|
| M1     | `iam`, `academic` | HU01–HU04  | Jonathan Murrugarra Díaz       |
| M2     | `scheduling`  | HU05–HU08      | Leyda Jennyfer Romero Prado    |
| M3     | `sessions`    | HU09–HU12      | Fernando Solórzano Cajahuanca  |
| M4     | `tracking`    | HU13–HU16      | Joan Jean Paul Osorio Cavero   |

## Flujo de trabajo

- Ramas: `main` (estable) ← `develop` ← `feature/HUxx-descripcion`
- Toda integración a `develop` requiere Pull Request revisado por otro integrante.
