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
Para usar PostgreSQL local (base `edututor`, usuario/clave `postgres` por defecto): `./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres`.

### Variables de entorno

El secreto JWT y las credenciales se leen de variables de entorno. Los valores por defecto sirven **solo para desarrollo local**; en cualquier otro entorno defínalos siempre.

| Variable | Uso | Por defecto (solo desarrollo) |
|----------|-----|-------------------------------|
| `JWT_SECRET` | Clave HMAC de los tokens (32+ caracteres) | clave de desarrollo |
| `JWT_EXPIRATION_MINUTES` | Vigencia del token | `480` |
| `SEED_COORDINADOR_EMAIL` / `SEED_COORDINADOR_PASSWORD` | Coordinador inicial | `coordinador@horizonte.edu.pe` / `Coordinador2026*` |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Conexión del perfil `postgres` | `jdbc:postgresql://localhost:5432/edututor`, `postgres`, `postgres` |
| `CORS_ALLOWED_ORIGINS` | Orígenes permitidos (separados por coma) | `http://localhost:4200` |

### Con Docker

```bash
cp .env.example .env        # cambie JWT_SECRET, DB_PASSWORD y SEED_COORDINADOR_PASSWORD
docker compose up --build   # PostgreSQL + API (perfil postgres) + front
```

Front en http://localhost:4200, API en http://localhost:8080. `.env` está en `.gitignore`: no lo suba.

Usuario inicial (se crea si la BD está vacía): `coordinador@horizonte.edu.pe` / `Coordinador2026*`.

## Pruebas

```bash
cd back && ./mvnw test               # JUnit 5 + Mockito + MockMvc (@WebMvcTest)
cd back && ./mvnw verify             # + JaCoCo en back/target/site/jacoco/index.html; falla si líneas < 95 %
cd front && npm test                 # Vitest
cd front && npm run test:coverage    # + cobertura en front/coverage/edututor (html y lcov); falla si líneas < 95 %
```

El umbral del back está en `back/pom.xml` (`jacoco.line.minimum`) y el del front en `front/angular.json` (`test.options.coverageThresholds`).

### Pruebas de API (Postman + Newman)

`docs/postman/EduTutor.postman_collection.json` recorre el flujo completo: sign-in de cada rol, usuarios, cursos y asignación, disponibilidad, búsqueda y reserva, agenda, asistencia, observación, historial, alertas, dashboard, evaluación y cancelación, con asserts del código HTTP y del formato de error. Cada corrida crea datos nuevos, así que se puede repetir.

```bash
cd back && ./mvnw spring-boot:run   # en otra terminal
cd front && npm run test:api        # Newman con docs/postman/EduTutor.local.postman_environment.json
```

Como una reserva exige 2 h de anticipación, contra un servidor real la sesión aún no empieza: para asistencia, observación y evaluación la colección comprueba que la API aplique esas reglas (422). El camino feliz completo lo cubren `TutoriaFlowIntegrationTest` y `SeguimientoFlowIntegrationTest`, que usan un reloj controlado.

### SonarQube

```bash
docker compose -f docker-compose.sonarqube.yml up -d   # http://localhost:9000 (admin/admin la primera vez)
# Cree un token en My Account > Security y expórtelo; no lo guarde en el repositorio
export SONAR_TOKEN=...

cd back && ./mvnw verify sonar:sonar -Dsonar.token=$SONAR_TOKEN             # usa el reporte de JaCoCo
cd front && npm run test:coverage && npx @sonar/scan -Dsonar.token=$SONAR_TOKEN   # usa coverage/edututor/lcov.info
```

La configuración está en `back/pom.xml` (propiedades `sonar.*`) y en `front/sonar-project.properties`.

### Integración continua

`.github/workflows/ci.yml` corre `./mvnw verify` y `ng test --coverage` en cada Pull Request a `develop` y publica los reportes de cobertura como artefactos.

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
- [x] Backend de HU01–HU16 (M1–M4)
- [x] Frontend de HU02–HU16 (M1–M4)

## API REST (v1)

Todas las rutas, salvo `/auth/sign-in`, requieren `Authorization: Bearer <token>`. Documentación interactiva en `/swagger-ui.html`.

| HU | Método y ruta | Rol |
|----|---------------|-----|
| HU01 | `POST /api/v1/auth/sign-in` | público |
| HU02 | `GET /api/v1/usuarios/me` | cualquiera |
| HU02 | `GET, POST /api/v1/usuarios` · `GET, PUT /api/v1/usuarios/{id}` | COORDINADOR |
| HU02 | `PATCH /api/v1/usuarios/{id}/estado` · `PATCH /api/v1/usuarios/{id}/password` | COORDINADOR |
| HU04 | `GET /api/v1/cursos` · `GET /api/v1/cursos/{id}` · `GET /api/v1/cursos/{id}/tutores` | cualquiera |
| HU04 | `POST /api/v1/cursos` · `PUT /api/v1/cursos/{id}` · `PATCH /api/v1/cursos/{id}/estado` | COORDINADOR |
| HU04 | `GET /api/v1/tutores` · `GET /api/v1/tutores/{id}` | cualquiera |
| HU03 | `POST, DELETE /api/v1/tutores/{id}/cursos/{cursoId}` (409 si ya está asignado) · `PUT /api/v1/tutores/{id}/cursos` (reemplaza todos) | COORDINADOR |
| HU05 | `POST /api/v1/disponibilidades` · `GET /api/v1/disponibilidades/mias` · `DELETE /api/v1/disponibilidades/{id}` | TUTOR |
| HU06 | `GET /api/v1/disponibilidades?cursoId=&fecha=&modalidad=&tutorId=` | ALUMNO, COORDINADOR |
| HU07 | `POST /api/v1/reservas` · `GET /api/v1/reservas/mias` · `GET /api/v1/reservas/{id}` | ALUMNO |
| HU08 | `PATCH /api/v1/reservas/{id}/cancelar` · `PATCH /api/v1/reservas/{id}/reprogramar` | ALUMNO |
| HU09 | `GET /api/v1/agenda?desde=&hasta=&estado=` · `GET /api/v1/agenda/{sesionId}` | TUTOR |
| HU10 | `POST, GET /api/v1/sesiones/{sesionId}/asistencia` | TUTOR |
| HU11 | `POST, GET /api/v1/sesiones/{sesionId}/observaciones` | TUTOR |
| HU12 | `GET /api/v1/alumnos/me/historial` | ALUMNO |
| HU12 | `GET /api/v1/alumnos/{alumnoId}/historial` | ALUMNO (solo el suyo), TUTOR (alumnos que atendió), COORDINADOR |
| HU13 | `POST /api/v1/alertas` | TUTOR, COORDINADOR |
| HU14 | `GET /api/v1/alertas?estado=&motivo=&alumnoId=&page=&size=` · `GET /api/v1/alertas/alumnos-en-riesgo` | TUTOR, COORDINADOR |
| HU14 | `PATCH /api/v1/alertas/{id}/estado` | COORDINADOR |
| HU15 | `GET /api/v1/reportes/dashboard?desde=&hasta=` | COORDINADOR |
| HU16 | `POST /api/v1/sesiones/{sesionId}/evaluacion` | ALUMNO |
| HU16 | `GET /api/v1/sesiones/{sesionId}/evaluacion` | ALUMNO, TUTOR (de sus sesiones), COORDINADOR |

Errores con formato uniforme `{timestamp, status, error, message, path}`: 400 validación, 401 sin token, 403 sin permiso, 404 no existe, 409 duplicado o conflicto (p. ej. horario ya reservado), 422 regla de negocio.

Reglas principales:
- **Asignación de cursos:** solo cursos activos; asignar un curso que el tutor ya tiene responde 409 y retirar uno que no tiene, 404.
- **Usuarios:** al desactivar un alumno se cancelan sus reservas futuras; al desactivar un tutor se cancelan las sesiones de sus bloques futuros y esos bloques se bloquean.
- **Disponibilidad:** bloques de 30 a 120 min entre las 07:00 y las 22:00, solo a futuro, sin cruces con otros bloques del tutor y sin superar sus horas máximas por semana.
- **Reserva:** el bloque debe estar libre y empezar dentro de 2 h o más, el tutor debe dictar el curso (activo), el alumno no puede tener otra reserva a la misma hora y tiene un máximo de 3 reservas activas por semana. Hay bloqueo optimista para que dos alumnos no tomen el mismo bloque.
- **Cancelar / reprogramar:** con 24 h o más de anticipación la sesión queda `CANCELADA`; con menos, `CANCELADA_TARDIA`. En ambos casos el bloque vuelve a `LIBRE`. Reprogramar mueve la reserva a otro bloque libre del mismo tutor en una sola transacción.
- **Asistencia:** solo el tutor de la sesión, desde la hora de inicio hasta 48 h después y una única vez. `ASISTIO` y `TARDANZA` dejan la sesión en `REALIZADA`, y `NO_ASISTIO` en `NO_ASISTIO`.
- **Observaciones:** solo en sesiones `REALIZADA` de la agenda del tutor.
- **Alertas:** las manuales no se duplican si el alumno ya tiene una activa (`ABIERTA` o `EN_SEGUIMIENTO`) por el mismo motivo (409). Con la 3.ª inasistencia, sessions publica un `InasistenciaRegistradaEvent` y tracking crea una alerta `AUTOMATICA` de motivo `INASISTENCIA`. Los estados van de `ABIERTA` a `EN_SEGUIMIENTO` a `CERRADA` (o de `ABIERTA` directo a `CERRADA`), y una alerta cerrada no se reabre. Mientras un alumno tenga alertas activas figura en riesgo.
- **Dashboard:** por defecto muestra los últimos 30 días. Tasa de asistencia = realizadas / (realizadas + no asistió) × 100. Las horas por tutor salen de las sesiones `REALIZADA`.
- **Evaluación:** solo el alumno de la sesión, si está `REALIZADA` (es decir, asistió), hasta 7 días después del fin, una vez y con puntuación de 1 a 5.

## Pantallas del frontend

| Ruta | Mockup | HU | Rol |
|------|--------|----|-----|
| `/login` | M01 | HU01 | público |
| `/usuarios` | M02 | HU02 | COORDINADOR |
| `/cursos` (pestañas *Catálogo* y *Tutores y cursos*) | M02 | HU04, HU03 | COORDINADOR |
| `/disponibilidad` | M03 | HU05 | TUTOR |
| `/tutores` | M04 | HU06, HU07 | ALUMNO |
| `/reservas` | M05 | HU08, HU16 | ALUMNO |
| `/historial` · `/historial/:alumnoId` | M05 | HU12 | ALUMNO (el suyo) · TUTOR, COORDINADOR |
| `/agenda` | M06, M07 | HU09, HU10, HU11 | TUTOR |
| `/alertas` | M08 | HU13, HU14 | TUTOR, COORDINADOR |
| `/dashboard` | M09 | HU15 | COORDINADOR |

Cada contexto del front (`iam`, `academic`, `scheduling`, `sessions`, `tracking`) tiene sus `services/` y `pages/`. Lo común está en `core/` (modelos, guards, interceptors) y `shared/` (pipes, chip de estado, diálogo de confirmación, utilidades de fechas). Las pruebas de servicios, reglas y pantallas están en `src/app/testing/`.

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
