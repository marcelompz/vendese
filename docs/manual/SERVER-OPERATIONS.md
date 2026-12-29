# Guía operativa — Servidor @vendese (modo headless, PostgreSQL)

Este documento describe cómo instalar, configurar y operar el servidor
@vendese en modo headless (sin UI Swing), usando PostgreSQL como motor de
base de datos y Docker para el empaquetado. Corresponde a la **Fase 3 —
Empaquetado de servidor** del plan `PLAN-SAAS-POSTGRESQL` (versión objetivo
`3.90.0`, implementado sobre `3.97.0`).

## 1. Arquitectura

El "servidor" de @vendese es:

- **Base de datos:** PostgreSQL 15+ (contenedor `postgres:15-alpine`) con
  `scram-sha-256`, escuchando en `5432` dentro de la red Docker.
- **Aplicación:** JAR de vendese (`build/jar/vendese.jar`) ejecutándose en
  JDK 17 Temurin, en modo headless (`VENDESE_HEADLESS=true`), sin UI Swing.
  La app se conecta a PostgreSQL vía JDBC y expone el servicio RMI de
  instancia única en `127.0.0.1:1099` (solo loopback dentro del contenedor).

La terminal desktop sigue siendo la app `@vendese` clásica; el servidor
centraliza la BD para escenarios multi-terminal o multi-tenant.

## 2. Requisitos previos

- Docker y Docker Compose instalados en el host servidor.
- JDK 17 + Apache Ant en el host de build (para generar `vendese.jar`).
- El JAR compilado: `build/jar/vendese.jar` (generado con
  `ant -f build.xml jar`).

## 3. Build del JAR

Desde la raíz del repositorio:

```bash
ant -f build.xml clean test jar
```

Esto produce `build/jar/vendese.jar`, necesario para construir la imagen
Docker del servidor.

## 4. Despliegue con Docker

### 4.1 Copiar variables de entorno

```bash
cp .env.example .env
# Editar .env: ajustar POSTGRES_PASSWORD, DB_TENANT_ID, etc.
```

### 4.2 Levantar el stack

```bash
docker compose up -d
```

Esto inicia:
- `vendese-postgres` (PostgreSQL 15, puerto host `5434`)
- `vendese-server` (app vendese, modo headless, puerto RMI `1099`)

### 4.3 Verificar estado

```bash
docker compose ps
docker compose logs vendese-server
```

El healthcheck de PostgreSQL usa `pg_isready`; el de vendese usa `jcmd 0 ping`.

## 5. Configuración del driver JDBC

Según la invariante de seguridad del proyecto:

> `db.driverlib` debe apuntar dentro del directorio de la app salvo
> `db.driverlib.allowexternal=true` explícito.

En el `Dockerfile` y `docker-compose.yml` se usa:

```
DB_DRIVERLIB=/opt/vendese/lib/postgresql-42.7.7.jar
```

El JAR del driver PostgreSQL (`postgresql-42.7.7.jar`) se copia dentro de la
imagen en `/opt/vendese/lib/` junto a `vendese.jar`. No se permiten drivers
externos salvo que se establezca `DB_DRIVERLIB_ALLOWEXTERNAL=true`.

La combinación válida para PostgreSQL moderna es:

| db.engine | db.driver | db.driverlib | db.URL ejemplo |
|-----------|-----------|--------------|----------------|
| PostgreSQL | `org.postgresql.Driver` | `postgresql-42.7.7.jar` | `jdbc:postgresql://postgres:5432/vendese_test` |

## 6. Copias de seguridad y restauración

### 6.1 Backup (volcado lógico de PostgreSQL)

```bash
docker exec vendese-postgres pg_dump -U vendese -d vendese_test \
  > backup-$(date +%Y%m%d-%H%M%S).sql
```

### 6.2 Restauración

```bash
# 1. Detener la app para evitar escrituras durante el restore
docker stop vendese-server

# 2. Restaurar el volcado
cat backup-XXXX.sql | docker exec -i vendese-postgres psql -U vendese -d vendese_test

# 3. Reiniciar la app
docker start vendese-server
```

### 6.3 Backup del volumen de datos (físico)

```bash
docker run --rm \
  -v vendese-pgdata:/pgdata:ro \
  -v $(pwd):/backup \
  alpine tar czf /backup/pgdata-$(date +%Y%m%d-%H%M%S).tar.gz -C /pgdata .
```

## 7. Modo multi-tenant

El esquema incluye la columna `tenant_id` en las tablas que requieren
aislamiento (aplicaciones, personas, roles, categorías, impuestos, productos,
ubicaciones, stock, tickets, cierres, pagos, recibos, FE_*, IntegrationOutbox,
ExternalEntityMap). El filtrado se aplica automáticamente en `PreparedSentence`
y `StaticSentence` cuando `Session.isMultiTenant()` es true.

Para operar en modo multi-tenant, establecer `DB_TENANT_ID` (o `TENANT_ID` en
el entorno del contenedor) con el identificador del tenant. Dejarlo vacío
activa el modo terminal única (monotenant, `tenant_id = NULL`).

## 8. Puerto RMI e instancia única

El servicio RMI de instancia única (`InstanceManager`) se vincula
únicamente a `127.0.0.1:1099` (loopback dentro del contenedor) y valida
el `InstanceToken`. Nunca se expone en `0.0.0.0`. El puerto `1099` se
expone en el contenedor solo para administración local; en producción
se recomienda no publicarlo en el host salvo que sea necesario.

## 9. Variables de entorno resumidas

| Variable | Valor por defecto | Descripción |
|----------|-------------------|-------------|
| `POSTGRES_DB` | `vendese_test` | Nombre de la base de datos |
| `POSTGRES_USER` | `vendese` | Usuario de PostgreSQL |
| `POSTGRES_PASSWORD` | `41c51e0a1fdaa234815dafd3cfa28659` | Contraseña de PostgreSQL |
| `DB_ENGINE` | `PostgreSQL` | Motor de BD |
| `DB_URL` | `jdbc:postgresql://postgres:5432/vendese_test` | URL JDBC |
| `DB_DRIVER` | `org.postgresql.Driver` | Clase del driver JDBC |
| `DB_DRIVERLIB` | `/opt/vendese/lib/postgresql-42.7.7.jar` | Ruta del JAR del driver |
| `DB_APPUSER` | `vendese` | Usuario de la aplicación |
| `DB_PASSWORD` | `vendese` | Contraseña de la aplicación |
| `DB_POOL_MAX` | `10` | Máximo conexiones en el pool |
| `DB_POOL_TIMEOUT_MS` | `30000` | Timeout de checkout del pool |
| `DB_CONNECT_TIMEOUT_MS` | `10000` | Timeout de conexión JDBC |
| `DB_SOCKET_TIMEOUT_MS` | `30000` | Timeout de socket JDBC |
| `TENANT_ID` | (vacío) | Identificador de tenant (vacío = monotenant) |
| `VENDESE_HEADLESS` | `true` | Modo sin UI Swing |

## 10. Notas de seguridad

- `InstanceManager` solo en `127.0.0.1:1099` (nunca `0.0.0.0`).
- Secretos de configuración (`crypt:`) usan AES-128-GCM v2 con clave en
  `~/.unicentaopos.key` (montar como volumen si se persiste fuera del contenedor).
- No pasar `dbPassword` real a scripts dinámicos (BeanShell).
- Los drivers JDBC deben residir dentro del directorio de la app
  (`lib/`) salvo `db.driverlib.allowexternal=true`.
