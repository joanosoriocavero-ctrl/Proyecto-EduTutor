# EduTutor

Sistema web de gestión de tutorías académicas (IESP Horizonte) — Trabajo del curso **Open-Source Software (1FIS0303)**, UPC.

| Carpeta  | Contenido                                                                 |
|----------|---------------------------------------------------------------------------|
| `back/`  | API REST en **Spring Boot 4.1** (Java 17, Spring Data JPA, PostgreSQL, Flyway, Spring Security + JWT, springdoc) con enfoque **DDD** |
| `front/` | SPA en **Angular 21** + **Angular Material** (componentes standalone, signals) |

## Requisitos

- Java 17+ (el proyecto trae Maven Wrapper, no hace falta instalar Maven)
- Node.js 22.12+ o 24+ y npm
- VS Code con las extensiones recomendadas (`.vscode/extensions.json`): *Extension Pack for Java*, *Spring Boot Extension Pack* y *Angular Language Service*

## Levantar en local

```bash
# 1. Backend  -> http://localhost:8080  (Swagger: /swagger-ui.html, BD: /h2-console)
cd back
./mvnw spring-boot:run

# 2. Frontend -> http://localhost:4200
cd front
npm install
npm start
```

La base de datos es **H2 en archivo** (`back/data/`), no requiere instalar nada. Las tablas las crea Flyway al arrancar.
Para usar PostgreSQL local (base `edututor`, usuario/clave `postgres`): `./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres`.

Usuario inicial (se crea si la BD está vacía): `coordinador@horizonte.edu.pe` / `Coordinador2026*`.

## Pruebas

```bash
cd back && ./mvnw test          # JUnit 5 + Mockito
cd front && npm test            # Vitest
```

## Estructura del backend (DDD)

Cada bounded context (`iam`, `academic`, `scheduling`, `sessions`, `tracking`) replica las capas:

```
<contexto>/
├── domain/          # agregados, value objects, reglas de negocio
├── application/     # servicios de comandos y consultas (@Transactional)
├── infrastructure/  # JPA, seguridad, JWT, hashing
└── interfaces/rest/ # controladores y recursos (DTO)
```

`shared/` contiene lo común: excepciones de dominio, `GlobalExceptionHandler`, auditoría, seguridad y OpenAPI.

## Avance

- [x] Sprint 0: estructura, esquema de BD (Flyway V1), seguridad base
- [x] HU01 Iniciar sesión (back + front)
- [ ] HU02, HU04 (M1) · HU05–HU07 (M2) · HU09–HU10 (M3)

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
