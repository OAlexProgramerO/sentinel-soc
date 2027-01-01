# Sentinel SOC

**Backend defensivo de Centro de Operaciones de Seguridad · Java 25 LTS · Spring Boot**

Sentinel SOC es un backend defensivo y una API REST versionada. El objetivo a largo plazo es recibir eventos de seguridad autorizados, normalizarlos, evaluar reglas de detección explicables y permitir la clasificación de alertas y la investigación de incidentes. La implementación actual, verificada hasta **V0.6.0**, aplica límites modulares verificables y sigue siendo una base inicial: un registro sintético de activos y su historial de auditoría. No implementa ingesta ni procesamiento de eventos, reglas de detección, alertas ni flujos de incidentes. Los límites del nombre y la descripción cuentan puntos de código Unicode de forma coherente en la API, la validación Java y PostgreSQL. Las solicitudes inválidas de activos devuelven detalles seguros y específicos del campo cuando es posible identificarlos. Las pruebas automáticas verifican que el OpenAPI generado en runtime para las rutas, parámetros y respuestas existentes de activos y auditoría coincida con el contrato versionado. Las pruebas de integración PostgreSQL también verifican que el rol de runtime no pueda modificar, eliminar ni truncar registros de auditoría existentes. Los endpoints públicos de liveness y readiness solo informan `UP` o `DOWN`; un fallo de readiness devuelve HTTP 503 sin diagnósticos de base de datos. GitHub Actions verifica las etiquetas de versión anotadas y válidas contra `main` y publica un GitHub Release después de la verificación Maven; otra auditoría no bloqueante informa inconsistencias entre etiquetas, releases y versiones documentadas. Sentinel SOC no es un SOC, SIEM, EDR o XDR completo ni está certificado para uso en producción.

V0.6.0 está publicado como GitHub Release estable (no prerelease); esto no afirma estabilidad de producción.

La consola Angular `sentinel-console` es un proyecto futuro separado. Este repositorio no contiene frontend y no depende de `sentinel-console` ni de otros proyectos de la hoja de ruta.

## Qué está implementado

La aplicación es un monolito modular: un proceso Spring Boot, una API HTTP versionada y una base de datos PostgreSQL. El flujo actual de una solicitud es:

```mermaid
flowchart LR
    Client[Cliente API] --> Security[Spring Security<br/>principal autenticado y permisos]
    Security --> Controllers[Controladores HTTP y validación de DTO]
    Controllers --> AssetService[Aplicación de activos]
    AssetService --> AssetPort[Puerto de persistencia de activos]
    AssetService --> AuditContract[Contrato de aplicación de auditoría]
    AuditContract --> AuditService[Aplicación de auditoría]
    AssetPort --> AssetJdbc[Adaptador JDBC de activos]
    AuditService --> AuditPort[Puerto de persistencia de auditoría]
    AuditPort --> AuditJdbc[Adaptador JDBC de auditoría]
    AssetJdbc --> PostgreSQL[(PostgreSQL<br/>esquema administrado por Flyway)]
    AuditJdbc --> PostgreSQL
    AssetService -->|misma transacción| AuditService
```

Las solicitudes protegidas requieren que un adaptador de seguridad confiable proporcione un `SentinelPrincipal` y autoridades de rol concedidas. Este repositorio **no** configura proveedor de identidad, inicio de sesión, validación de tokens ni un adaptador de autenticación para producción. El diagrama representa el límite de la aplicación; no implica que esas piezas externas estén incluidas.

La modificación de un activo y su registro de auditoría comparten una transacción de base de datos:

```mermaid
sequenceDiagram
    actor Client as Cliente
    participant Security as Spring Security
    participant API as AssetController
    participant Service as AssetService
    participant AssetRepo as Adaptador JDBC de activos
    participant Audit as Contrato de aplicación de auditoría
    participant AuditRepo as Adaptador JDBC de auditoría
    Client->>Security: Solicitud asset:manage autenticada
    Security->>API: Solicitud autorizada con SentinelPrincipal
    API->>Service: register / update / deactivate más ID del actor
    Service->>AssetRepo: Cambiar activo
    Service->>Audit: Agregar evento en la transacción activa
    Audit->>AuditRepo: Insertar registro de auditoría
    AuditRepo-->>Service: Ambas escrituras se confirman juntas
    Service-->>Client: Respuesta segura del activo
```

Las lecturas de activos, el historial y los detalles de eventos usan el permiso existente `asset:read`. El historial está acotado y ordenado cronológicamente. El endpoint de detalles busca un evento persistido por UUID y devuelve solo su ID, el ID del activo objetivo, la acción y la hora de ocurrencia.

## Arquitectura y límites de paquetes

La estructura de paquetes refleja el código existente. Los documentos de diseño también describen módulos futuros, pero esas propuestas no son módulos implementados.

| Paquete | Responsabilidad actual |
|---|---|
| `asset.api` | Rutas HTTP de activos, validación de solicitudes y DTO de respuesta seguros. |
| `asset.application` | Casos de uso del ciclo de vida, filtros y límites transaccionales; depende de su puerto de persistencia y del contrato de auditoría. |
| `asset.domain` | Estado e invariantes del ciclo de vida de activos. |
| `asset.application.port`, `asset.infrastructure` | Contrato de persistencia de activos y su implementación JDBC parametrizada. |
| `audit.application` | Operaciones de auditoría, contrato de aplicación, consultas acotadas y tipos de respuesta. |
| `audit.application.port`, `audit.infrastructure` | Contrato de persistencia y adaptador JDBC; es propietario del SQL de auditoría. |
| `identity.application`, `identity.application.port`, `identity.infrastructure` | Caso de uso de actores, contratos de identidad/roles, puerto y adaptador JDBC. No hay proveedor de identidad configurado. |
| `shared.security` | Resolución de principal confiable, adaptación de Spring Security y errores de autenticación seguros. |
| `shared.web`, `api.web` | Correlación de solicitudes y soporte Problem Details; el adaptador API centraliza el mapeo HTTP entre módulos. |
| `health.api`, `health.application` | Comprobaciones públicas de actividad y disponibilidad de la base de datos. |
| `info.api`, `info.application` | Nombre, versión y ruta base de API no sensibles. |
| `shared.configuration` | Propiedades de la aplicación y configuración de metadatos OpenAPI. |

El flujo de escritura actual es síncrono. No hay broker de mensajes ni transacción distribuida. `AssetService` posee la transacción conjunta de activo y auditoría; la escritura de auditoría exige una transacción activa. Identidad, activos y auditoría tienen puertos de persistencia y adaptadores JDBC separados. Flyway es el único mecanismo de evolución del esquema. Se eliminó la dependencia no utilizada de Spring Data JPA/Hibernate; la persistencia sigue usando JDBC.

## Tecnologías

Las versiones siguientes reflejan la compilación y la configuración de contenedores actuales, no los valores propuestos en el documento de planificación anterior.

| Tecnología | Uso actual |
|---|---|
| Java 25 LTS | Runtime de la aplicación y las pruebas; Maven lo exige y también se usa en el contenedor y CI. |
| Spring Boot 4.1.2 | Configuración de aplicación, gestión de dependencias, empaquetado e inicio. |
| Spring MVC | Controladores REST versionados y manejo HTTP/JSON. |
| Spring Security | Autorización de solicitudes sin estado y comprobación de permisos. No hay proveedor de identidad ni adaptador de tokens configurado. |
| Jakarta Bean Validation | Validación en el límite para DTO de solicitudes y parámetros. |
| PostgreSQL 17 | Almacenamiento relacional de actores, activos y auditoría; Compose y Testcontainers usan `postgres:17-alpine`. |
| Spring JDBC (`JdbcTemplate`) | Consultas parametrizadas de activos, actores y auditoría. |
| Flyway 12.4.0 | Migraciones versionadas en `src/main/resources/db/migration`. |
| PostgreSQL JDBC 42.7.14 / Spring JDBC 7.0.10 | Versiones resueltas de dependencias de persistencia. |
| Spring Boot Actuator | Infraestructura de salud; las comprobaciones públicas son `/api/v1/health/live` y `/api/v1/health/ready`. |
| Springdoc OpenAPI 3.2.0 | Descripción de API en runtime en perfiles local/test; el contrato versionado está en `docs/api/openapi.yaml`. |
| Maven Wrapper 3.10.2 | Punto de entrada de compilación reproducible (`mvnw` / `mvnw.cmd`). |
| JUnit Jupiter, Spring Boot Test, Testcontainers | Pruebas unitarias, MVC/seguridad e integración con PostgreSQL. Las pruebas de integración requieren Docker y se omiten si no está disponible. |
| Spotless 3.12.0 y Google Java Format 2.0.0 | Comprobación de formato Java en el ciclo de verificación Maven. |
| ArchUnit 1.4.1 | Reglas de límites modulares y dirección de dependencias en pruebas. |
| Docker Compose | Entorno local de PostgreSQL y aplicación; CI también valida Compose e inicia el stack. |

El BOM de gestión de dependencias de Maven proporciona las versiones de las dependencias que no están fijadas por separado en `pom.xml`.

## Versiones implementadas hasta V0.6.0

| Versión | Capacidad implementada |
|---|---|
| `V0.2.0` | Primitivas independientes del proveedor para actores/roles y base del registro sintético de activos. Estas primitivas no proporcionan autenticación. |
| `V0.2.1` | Validación de activos, ciclo activo/inactivo, lecturas acotadas, límites de autorización y auditoría transaccional para registro, actualización y desactivación. |
| `V0.2.2` | Filtros exactos `assetType` y `status`, búsqueda literal acotada sin distinguir mayúsculas/minúsculas, paginación determinista y totales filtrados exactos. |
| `V0.2.3` | Historial de auditoría de solo lectura y acotado para un activo existente. Las respuestas exponen acción y hora; el orden es cronológico con desempate estable. |
| `V0.2.4` | Filtros opcionales `eventType`, `from` y `to` para el historial. Los límites son inclusivos y usan fecha/hora ISO-8601 con desplazamiento; se aplican antes de paginar. |
| `V0.2.5` | Consulta de solo lectura de un evento de auditoría de activo por UUID, que devuelve ID de evento, ID de activo, acción y hora. |
| `V0.3.0` | Los límites del nombre y la descripción cuentan puntos de código Unicode de forma coherente con PostgreSQL; las pruebas de integración verifican los resultados del inventario activo/inactivo al desactivar un activo. |
| `V0.3.1` | Acciones de CI actualizadas a versiones mantenidas con Node.js 24; se conserva el comportamiento de Maven, las pruebas, Compose y PostgreSQL. |
| `V0.4.0` | Verificación de permisos de ADMIN/ANALYST/AUDITOR en las rutas existentes de activos, incluido el rechazo por defecto y errores de autorización seguros. |
| `V0.4.1` | Metadatos de versión alineados y documentación README, changelog, hoja de ruta, OpenAPI y registro de verificación sincronizados; no cambió la funcionalidad del backend. |
| `V0.5.1` | Se añadieron detalles seguros de validación por campo para parámetros inválidos y pruebas PostgreSQL de paginación filtrada, rollback transaccional y conflictos concurrentes del ciclo de vida. No se añadieron capacidades SOC ni rutas nuevas. |
| `V0.5.2` | Se verificaron con PostgreSQL el orden y la paginación del historial de auditoría cuando páginas consecutivas dividen registros con la misma hora. La consulta existente `occurred_at ASC, id ASC` ya era determinista; no cambió el comportamiento en runtime. |
| `V0.5.3` | Se añadieron comprobaciones automáticas de rutas, parámetros, esquemas y respuestas OpenAPI para la API existente de activos; se documentó la respuesta segura `500` que ya existía. No se añadieron endpoints ni capacidades SOC. |
| `V0.5.5` | Se añadieron comprobaciones del OpenAPI de runtime contra el contrato versionado y se corrigieron las restricciones de parámetros y definiciones de respuestas generadas. No cambiaron las rutas API, la autorización, la base de datos ni las capacidades SOC. |
| `V0.5.6` | Se reforzó la cobertura de integración PostgreSQL para denegar `UPDATE`, `DELETE` y `TRUNCATE` sobre una tabla de auditoría con datos usando el rol de runtime, y se verificó que el registro permanece intacto. No cambiaron los permisos de la base de datos ni el comportamiento de la aplicación. |
| `V0.5.7` | Se añadió verificación y publicación de GitHub Release en GitHub Actions para etiquetas de versión anotadas `vMAJOR.MINOR.PATCH` cuyo commit pertenece a `main`. No cambió el comportamiento de la aplicación ni se añadieron capacidades SOC. |
| `V0.5.8` | Se añadió una auditoría no bloqueante del historial de versiones Git para destinos de etiquetas, pertenencia al historial de `main`, GitHub Releases, versiones documentadas y metadatos de prerelease; los informes están disponibles en resúmenes y artefactos de workflows. No se modifican etiquetas ni releases automáticamente. |
| `V0.5.9` | Se añadieron pruebas de health para liveness, readiness correcto, fallos de conexión/validación de base de datos, cuerpos exactos, códigos HTTP y ausencia de diagnósticos de base de datos; se corrigieron las descripciones OpenAPI y los esquemas de respuesta de health. El comportamiento en runtime no cambia. |
| `V0.5.10`–`V0.5.13` | Se verificaron configuración segura, cabeceras HTTP, Problem Details y correlación de solicitudes; no cambiaron rutas ni comportamiento de negocio. |
| `V0.6.0` | Se separan las responsabilidades de identidad, activos, auditoría, API y plataforma; la persistencia queda tras puertos de aplicación; auditoría se comunica mediante un contrato de aplicación y sus escrituras se unen a la transacción de activos. ArchUnit verifica dependencias prohibidas, capas de dominio, adaptadores REST y ciclos. Se preservan la API y la semántica de base de datos. |

### Rutas API

La ruta base de la API es `/api/v1`.

| Ruta | Acceso | Comportamiento |
|---|---|---|
| `GET /info` | Público | Devuelve información no sensible de la aplicación. |
| `GET /health/live` | Público | Informa si el proceso está activo. |
| `GET /health/ready` | Público | Comprueba la conexión a la base de datos e informa disponibilidad. |
| `GET /assets` | `asset:read` | Lista activos con filtros opcionales `assetType`, `status` y `search`, además de `page`/`size` acotados. |
| `POST /assets` | `asset:manage` | Registra un activo sintético y agrega su auditoría en la misma transacción. |
| `GET /assets/{assetId}` | `asset:read` | Consulta un activo. |
| `PUT /assets/{assetId}` | `asset:manage` | Actualiza un activo activo y agrega su auditoría en la misma transacción. |
| `POST /assets/{assetId}/deactivate` | `asset:manage` | Desactiva un activo activo y agrega su auditoría en la misma transacción. |
| `GET /assets/{assetId}/audit-history` | `asset:read` | Consulta historial acotado y filtrado con totales exactos. |
| `GET /assets/audit-events/{eventId}` | `asset:read` | Consulta detalles seguros de un evento; un ID desconocido devuelve `404 AUDIT_EVENT_NOT_FOUND`. |

El rango de páginas del inventario es 0–1000 y el tamaño es 1–100. El historial usa los mismos límites. El filtro de tipo de evento acepta `ASSET_REGISTERED`, `ASSET_UPDATED` y `ASSET_DEACTIVATED`. Los filtros inválidos devuelven una respuesta Problem Details segura. Consulta el [contrato OpenAPI](docs/api/openapi.yaml) y los contratos de [consulta de activos](docs/asset-inventory-query.md), [historial de auditoría](docs/asset-audit-history.md) y [detalles de evento](docs/asset-audit-event-details.md) para conocer la semántica exacta.

## Seguridad, autorización y auditoría

- La autorización es sin estado, de mínimo privilegio y de rechazo predeterminado. Las rutas no reconocidas se deniegan.
- El mapeador reconoce `ROLE_SENTINEL_SOC_ADMIN`, `ROLE_SENTINEL_SOC_ANALYST` y `ROLE_SENTINEL_SOC_AUDITOR`. Los administradores reciben `asset:read` y `asset:manage`; analistas y auditores reciben `asset:read`.
- Esas autoridades deben provenir de un adaptador de autenticación confiable. Esta versión no configura OIDC, pantalla de inicio, validación de tokens ni integración de roles con claims.
- Las operaciones de escritura agregan una acción exitosa (`ASSET_REGISTERED`, `ASSET_UPDATED`, `ASSET_DEACTIVATED`) en la misma transacción que el cambio del activo.
- Los registros de auditoría guardan referencias al actor y al activo objetivo. Las pruebas de integración PostgreSQL verifican que el rol de runtime no puede modificarlos, eliminarlos ni truncarlos cuando la tabla tiene datos, y que el registro permanece intacto. Este límite de permisos no constituye una afirmación de inmutabilidad criptográfica o inviolable.
- El historial solo expone acción y hora. Los detalles del evento también exponen ID del evento e ID del activo objetivo. Ninguna respuesta expone el UUID del actor ni la columna de resultado.
- Los errores de validación y dominio usan Problem Details seguro según RFC 9457. Los logs estructurados evitan incluir payloads sensibles por defecto.
- Las respuestas de actividad y disponibilidad no revelan detalles de la base de datos; disponibilidad solo comprueba conectividad.

Consulta el [modelo de amenazas](docs/security/threat-model.md), la [lista de verificación de seguridad](docs/security/verification-checklist.md) y las [decisiones abiertas](docs/06-open-decisions.md). Estos documentos son artefactos de planificación y revisión; su existencia no significa que todos los controles propuestos estén implementados o certificados.

## Ejecutar localmente

### Requisitos

- JDK 25 LTS.
- Docker Engine/Desktop con Docker Compose para la ejecución local más sencilla y las pruebas de integración PostgreSQL.
- El repositorio incluye Maven Wrapper; no se requiere instalación global de Maven.

### Iniciar la aplicación y la base de datos

En PowerShell:

```powershell
git clone https://github.com/OAlexProgramerO/sentinel-soc.git
Set-Location sentinel-soc
Copy-Item .env.example .env
# Asigna valores locales únicos a POSTGRES_ADMIN_PASSWORD, DB_PASSWORD y DB_MIGRATION_PASSWORD en .env.
.\mvnw.cmd clean package
docker compose up --build
```

O en Bash:

```bash
git clone https://github.com/OAlexProgramerO/sentinel-soc.git
cd sentinel-soc
cp .env.example .env
# Asigna valores locales únicos a POSTGRES_ADMIN_PASSWORD, DB_PASSWORD y DB_MIGRATION_PASSWORD en .env.
./mvnw clean package
docker compose up --build
```

Los puertos predeterminados de la aplicación y PostgreSQL son `8080` y `5432`, enlazados a localhost. Los datos de PostgreSQL se guardan en el volumen con nombre `sentinel-postgres-data`. Comprueba las rutas públicas en:

```text
http://localhost:8080/api/v1/health/live
http://localhost:8080/api/v1/health/ready
http://localhost:8080/api/v1/info
```

Las rutas protegidas de activos no se pueden usar como usuario autenticado hasta que un adaptador de autenticación confiable proporcione el principal y las autoridades necesarias. Iniciar el stack local no configura un acceso ni crea credenciales. Detén el stack con `docker compose down`; el volumen de la base de datos se conserva.

### Ejecutar la verificación

```powershell
.\mvnw.cmd clean verify
```

```bash
./mvnw clean verify
```

El comando compila con Java 25, ejecuta pruebas unitarias y MVC/seguridad, ejecuta pruebas de integración PostgreSQL/Testcontainers si Docker está disponible, empaqueta la aplicación y verifica el formato Java. Si Docker no está disponible, las pruebas PostgreSQL se omiten; no deben considerarse aprobadas. GitHub Actions ejecuta Maven, valida la configuración de Compose e inicia la aplicación con PostgreSQL.

## Mapa del repositorio

```text
.
├── .github/workflows/ci.yml       # Verificación Maven, Compose e inicio
├── .mvn/                          # Configuración de Maven Wrapper
├── docker/postgres/               # Inicialización de roles de base local
├── docs/                          # Arquitectura, API, seguridad, hoja de ruta y evidencia
├── prompts/                       # Prompts de ingeniería
├── src/main/java/io/sentinel/soc/
│   ├── asset/{api,application,application.port,domain,infrastructure}/
│   ├── audit/{application,application.port,infrastructure}/
│   ├── api/web/
│   ├── health/{api,application}/
│   ├── identity/{application,application.port,infrastructure}/
│   ├── info/{api,application}/
│   └── shared/{configuration,security,web}/
├── src/main/resources/db/migration/ # Historial del esquema Flyway
├── src/test/java/io/sentinel/soc/   # Pruebas unitarias, MVC, seguridad y PostgreSQL
├── Dockerfile
├── compose.yaml
├── .env.example
├── pom.xml
├── mvnw / mvnw.cmd
├── README.md
└── README.es.md
```

## Límites actuales y dirección hacia V1.0.0

La base de arquitectura V0.6.0 sigue siendo una implementación pequeña de activos y auditoría. **No** implementa ingesta de eventos, registro de fuentes, normalización de eventos, reglas de detección, alertas, flujos de incidentes, frontend, integraciones externas ni despliegue de producción. No hay proveedor de autenticación configurado. La licencia, el proveedor de identidad, los límites de volumen/tamaño de eventos, la retención y el destino de despliegue siguen abiertos; consulta [Q-004 y el registro de decisiones](docs/06-open-decisions.md).

Las siguientes capacidades son propuestas, no funcionalidad entregada. La propuesta anterior de detección para `V0.5.0` no se implementó; las versiones `V0.5.x` posteriores se centraron en calidad de API y documentación. No se han aprobado versiones futuras para asignar a nuevas funcionalidades.

| Capacidad propuesta | Estado |
|---|---|
| Ingesta autorizada de eventos, registro de fuentes y normalización | No implementado; el esquema, la identidad de fuentes y decisiones del producto siguen siendo requisitos previos. |
| Reglas de detección versionadas y evidencia explicable | No implementado; requiere un modelo de eventos aprobado y definir el alcance de ingesta. |
| Ciclo de vida y clasificación autorizada de alertas | No implementado; depende de aprobar el comportamiento entre detección y alertas. |
| Flujo de incidentes | No implementado; el alcance y los criterios de cierre siguen siendo propuestas. |
| Métricas operativas, retención, respaldo/restauración y guía de despliegue | No implementado; faltan decisiones y evidencia operativa. |
| Fortalecimiento de seguridad/rendimiento y validación de candidato a release | No implementado como hitos de la hoja de ruta; requiere mediciones, revisión de amenazas y evidencia de instalación de extremo a extremo. |
| Versión estable `V1.0.0` | Es solo un objetivo; requiere requisitos aprobados por el propietario y evidencia de verificación satisfactoria. |

Consulta la [hoja de ruta de implementación](docs/implementation-roadmap.md), el [alcance del proyecto](docs/01-product-scope.md) y el [registro de verificación](docs/verification-record.md). Los diagramas y descripciones de módulos de la hoja de ruta son propuestas salvo que se indiquen explícitamente como implementados.

## Licencia e idioma

No se ha seleccionado una licencia para el repositorio. El código fuente, los contratos API y la documentación de ingeniería se mantienen en inglés. El README raíz contiene primero la guía completa en inglés y luego su traducción bajo `## Español`.

