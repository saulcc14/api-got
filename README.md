# api-got — API de gestión de órdenes de transporte

API REST para una empresa de movilidad: gestiona **órdenes de transporte**, **conductores** y la
**asignación** de un conductor a una orden, con adjuntos (PDF e imágenes).

Resuelve el *Examen Técnico – Desarrollador Backend SR (Java / Spring Boot)*.

## Stack

| Tema | Elección |
|---|---|
| Lenguaje / framework | Java 21, Spring Boot 3.5 (Web, Validation, Data JPA, Security, Actuator) |
| Base de datos | PostgreSQL 16, esquema versionado con Flyway |
| Seguridad | Spring Security + OAuth2 Resource Server con JWT HS256 |
| Documentación | springdoc-openapi (Swagger UI) |
| Mapeo | MapStruct (entidad → DTO) |
| Pruebas | JUnit 5, Mockito, MockMvc, H2 (modo PostgreSQL), JaCoCo |
| Contenedores | Dockerfile multi-etapa + docker-compose (API + PostgreSQL) |
| Logging | JSON estructurado (formato ECS) nativo de Spring Boot, con `traceId` por petición |

> El examen menciona `javax.validation`; en Spring Boot 3 el paquete es `jakarta.validation`
> (mismas anotaciones `@Valid`, `@NotBlank`, etc.).

## Cómo ejecutarlo

### Opción 1: Docker (recomendada, solo necesitas Docker)

```bash
docker compose up --build
```

- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health

Usuario por defecto para pedir el token: `admin` / `admin123`. Para cambiarlo (y el secreto JWT),
copia `.env.example` como `.env` y edita los valores antes de levantar.

### Opción 2: local con Maven

Requisitos: JDK 21 y un PostgreSQL. Puedes levantar solo la base con Docker:

```bash
docker compose up -d postgres
./mvnw spring-boot:run          # perfil dev (por defecto)
```

En Windows usa `mvnw.cmd`. El perfil `dev` trae valores por defecto (`localhost:5432/api_got`,
usuario `api_got`/`api_got`, credenciales `admin`/`admin123`).

### Ambientes

Igual que en ms-header, el perfil lo fija Maven al empaquetar y solo se incluye su archivo:

```bash
./mvnw package -Pdev    # application-dev.properties  (default)
./mvnw package -Pstg    # application-stg.properties
./mvnw package -Pprod   # application-prod.properties
```

| Variable | Uso | dev | stg / prod |
|---|---|---|---|
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | Conexión PostgreSQL | con defaults | obligatorias (puerto 5432 por defecto) |
| `JWT_SECRET` | Clave HMAC del JWT (≥ 32 caracteres) | con default | obligatoria |
| `API_USER` / `API_PASSWORD` | Usuario que puede pedir tokens | `admin` / `admin123` | usuario `admin` por defecto, contraseña obligatoria |
| `JWT_EXPIRATION` | Vigencia del token (ISO-8601) | `PT1H` | `PT1H` |
| `PORT` | Puerto HTTP | `8080` | `8080` |
| `LOG_PATH` | Carpeta del log JSON | `./logs` | `./logs` (`/app/logs` en Docker) |
| `STORAGE_PATH` | Carpeta de adjuntos | `./storage` | `./storage` (`/app/storage` en Docker) |

### Pruebas

```bash
./mvnw verify
```

Corre las pruebas unitarias y la de punta a punta (H2 en memoria con las mismas migraciones Flyway,
no necesita PostgreSQL ni Docker). El reporte de cobertura queda en `target/site/jacoco/index.html`.

## Uso rápido

```bash
# 1. Token
TOKEN=$(curl -s -X POST localhost:8080/api/v1/auth/token \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"admin123"}' | jq -r .accessToken)
AUTH="Authorization: Bearer $TOKEN"

# 2. Conductor y orden
DRIVER=$(curl -s -X POST localhost:8080/api/v1/drivers -H "$AUTH" -H 'Content-Type: application/json' \
  -d '{"name":"Ana López","licenseNumber":"LIC-CDMX-0001"}' | jq -r .id)
ORDER=$(curl -s -X POST localhost:8080/api/v1/orders -H "$AUTH" -H 'Content-Type: application/json' \
  -d '{"origin":"Ciudad de México","destination":"Puebla"}' | jq -r .id)

# 3. Asignación y adjuntos
curl -s -X PUT localhost:8080/api/v1/orders/$ORDER/assignment -H "$AUTH" \
  -H 'Content-Type: application/json' -d "{\"driverId\":\"$DRIVER\"}"
curl -s -X POST localhost:8080/api/v1/orders/$ORDER/assignment/documents -H "$AUTH" -F file=@guia.pdf
curl -s -X POST localhost:8080/api/v1/orders/$ORDER/assignment/images -H "$AUTH" -F file=@foto.jpg

# 4. Cambio de estado y búsqueda
curl -s -X PATCH localhost:8080/api/v1/orders/$ORDER/status -H "$AUTH" \
  -H 'Content-Type: application/json' -d '{"status":"IN_TRANSIT"}'
curl -s "localhost:8080/api/v1/orders?status=IN_TRANSIT&origin=méxico&createdFrom=2026-01-01T00:00:00Z" -H "$AUTH"
```

## Endpoints

Todos bajo `/api/v1` y, salvo el token, requieren `Authorization: Bearer <token>`.

| Método | Ruta | Descripción | Éxito |
|---|---|---|---|
| POST | `/auth/token` | Obtener JWT | 200 |
| POST | `/orders` | Crear orden (nace en `CREATED`) | 201 + `Location` |
| GET | `/orders/{id}` | Consultar orden | 200 |
| GET | `/orders` | Listar con filtros `status`, `origin`, `destination`, `createdFrom`, `createdTo` + `page`, `size`, `sort` | 200 |
| PATCH | `/orders/{id}/status` | Cambiar estado validando el flujo | 200 |
| POST | `/drivers` | Crear conductor (`active` opcional, `true` por defecto) | 201 |
| GET | `/drivers` | Listar conductores activos | 200 |
| PUT | `/orders/{id}/assignment` | Asignar conductor (idempotente) | 200 |
| GET | `/orders/{id}/assignment` | Ver asignación y archivos | 200 |
| POST | `/orders/{id}/assignment/documents` | Adjuntar PDF (`multipart/form-data`, campo `file`) | 201 |
| POST | `/orders/{id}/assignment/images` | Adjuntar PNG/JPG (`multipart/form-data`, campo `file`) | 201 |
| GET | `/orders/{id}/assignment/files/{fileId}` | Descargar adjunto | 200 |

Filtros del listado: `origin` y `destination` buscan *contiene* sin distinguir mayúsculas;
`createdFrom`/`createdTo` son fechas ISO-8601 inclusivas; por defecto ordena por `createdAt` descendente,
20 por página (máximo 100).

## Reglas de negocio

```
CREATED ──► IN_TRANSIT ──► DELIVERED
   │             │
   └──► CANCELLED ◄┘
```

- El flujo de estados vive en un solo lugar: `OrderStatus.nextStates()`. `DELIVERED` y `CANCELLED` son finales.
- Para pasar a `IN_TRANSIT` la orden debe tener conductor asignado (decisión propia: una orden no puede
  estar en tránsito sin quien la transporte).
- Solo se asigna conductor si está **activo** y la orden está en **CREATED**. Mientras siga en `CREATED`
  se puede cambiar de conductor; repetir la misma asignación no modifica nada.
- Los adjuntos requieren conductor asignado. El tipo se valida por la **firma real del contenido**
  (magic bytes), no por la extensión ni el `Content-Type` del cliente. Máximo 10 MB por archivo.
- La licencia del conductor es única.
- Las órdenes usan bloqueo optimista (`@Version`): dos cambios simultáneos sobre la misma orden
  no se pisan; el segundo recibe 409 `CONCURRENT_MODIFICATION`.

## Errores

Todas las respuestas de error siguen RFC 7807 (`application/problem+json`):

```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "No se puede pasar de CREATED a DELIVERED; permitidos: [IN_TRANSIT, CANCELLED]",
  "instance": "/api/v1/orders/…/status",
  "code": "INVALID_STATUS_TRANSITION",
  "traceId": "4f0c…",
  "timestamp": "2026-04-01T08:00:00Z"
}
```

Los errores de validación agregan `errors: [{ "field": "origin", "message": "must not be blank" }]`.
El catálogo de códigos y su estado HTTP está en `ErrorCode`.

| HTTP | Códigos |
|---|---|
| 400 | `VALIDATION_ERROR`, `INVALID_DATE_RANGE`, `EMPTY_FILE`, `INVALID_SORT_PROPERTY`, `BAD_REQUEST` |
| 401 | `INVALID_CREDENTIALS` (usuario o contraseña incorrectos en `/auth/token`; sin token o con token inválido la respuesta es 401 sin cuerpo y cabecera `WWW-Authenticate`) |
| 404 | `ORDER_NOT_FOUND`, `DRIVER_NOT_FOUND`, `FILE_NOT_FOUND` |
| 409 | `INVALID_STATUS_TRANSITION`, `DRIVER_REQUIRED`, `ORDER_NOT_ASSIGNABLE`, `DRIVER_INACTIVE`, `ASSIGNMENT_REQUIRED`, `DUPLICATE_LICENSE`, `CONCURRENT_MODIFICATION` |
| 413 | archivo mayor a 10 MB |
| 415 | `UNSUPPORTED_FILE_TYPE` |
| 500 | `INTERNAL_ERROR` (el detalle técnico solo va al log, ligado por `traceId`) |

## Logging

- Formato JSON ECS (Elastic Common Schema) en `${LOG_PATH}/api-got.log` en todos los ambientes,
  y también en consola en `stg` y `prod` (en `dev` la consola es legible).
- Cada petición recibe un `traceId` (o reutiliza un `X-Request-Id` válido), que se devuelve en la
  cabecera `X-Request-Id`, aparece en cada línea de log y en las respuestas de error.
- Los eventos de negocio se registran con campos clave-valor (`orderId`, `driverId`, `from`, `to`…),
  y cada petición deja una línea de acceso con método, ruta, estado y duración.

## Estructura

Organizado por módulo de negocio; cada módulo sigue la convención de ms-header
(`controller` → `service` (`I*Service` + `*ServiceImpl`) → `repository` (`I*Repository`) → `entity`, con `dto` y `mapper`).

```
com.ait.examen.api.got
├── order        órdenes: entidad TransportOrder, OrderStatus (flujo), filtros con Specifications
├── driver       conductores
├── assignment   asignación conductor ↔ orden y adjuntos (FileKind, almacenamiento IFileStorage)
├── security     JWT: configuración, emisión de tokens
└── common       errores (ErrorCode, ApiException, GlobalExceptionHandler), logging, config, PageResponse
src/main/resources/db/migration   migraciones Flyway
```

Las entidades no tienen setters: el estado solo cambia por sus métodos de negocio (`changeStatus`,
`assignDriver`), que son lógica pura y se prueban sin Spring.

## Glosario

| Término | Significado |
|---|---|
| Orden (`TransportOrder`) | Solicitud de traslado de un origen a un destino. Se llama así porque `ORDER` es palabra reservada en SQL. |
| Estado (`OrderStatus`) | `CREATED`, `IN_TRANSIT`, `DELIVERED`, `CANCELLED`. |
| Conductor (`Driver`) | Persona que realiza el traslado; solo los activos pueden recibir órdenes. |
| Asignación | Vínculo entre una orden en `CREATED` y un conductor activo, con su fecha (`assignedAt`). |
| Adjunto (`AssignmentFile`) | Documento PDF o imagen PNG/JPG asociado a la asignación. |
| Categoría (`FileCategory`) | `DOCUMENT` (PDF) o `IMAGE` (PNG/JPG). |
| traceId | Identificador de correlación de una petición en logs y errores. |

## Decisiones y pendientes

- **Spring Boot 3.5** en lugar del 4.x que propone Initializr, porque el examen pide 2.7+ o 3.x.
- **Sin Eureka** (a diferencia de ms-header): la API es independiente.
- **Usuario en memoria** para emitir tokens: el examen pide JWT básico, no gestión de usuarios.
- **Almacenamiento local** de adjuntos detrás de `IFileStorage`; para producción con varias réplicas
  conviene una implementación sobre S3 o similar sin tocar el resto del código.
- No hay endpoint para borrar adjuntos ni para editar/desactivar conductores porque el examen no lo pide.
