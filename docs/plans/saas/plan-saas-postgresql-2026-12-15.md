# PLAN-SAAS-POSTGRESQL — Evolución a despliegue SaaS con PostgreSQL

- **ID:** `PLAN-SAAS-POSTGRESQL`
- **Dominio:** `saas` / `datos`
- **Estado:** `borrador`
- **Versión objetivo:** `3.87.0` (reservada; nueva línea de feature)
- **Fecha:** 2026-12-15
- **Plan de origen:** [`IMPROVEMENT_PLAN.md`](../IMPROVEMENT_PLAN.md) (Fase 6, SaaS); alcance detallado fijado en este documento el 2026-12-15

> **Nota de versión:** `3.87.0` está reservada entre `3.86.0` (Fase 5 datos) y `3.88.0` (OmniFlow). No hay bump de `AppLocal.APP_VERSION` ni código hasta que este plan pase a `aprobado` con autorización explícita del usuario.

## 1. Objetivo

Permitir operar `@vendese` contra una base PostgreSQL central (una terminal o varias compartiendo servidor) y dejar preparada la evolución a SaaS multi-tenant, sin romper el modo actual de terminal única con Derby embebida.

## 2. Contexto verificado (2026-12-15)

- Drivers en `lib/`: moderno `postgresql-42.7.7.jar` (`org.postgresql.Driver`, soporta `scram-sha-256` de PostgreSQL 14+) junto al legacy `postgresql-9.2-1003.jdbc4.jar` (compatibilidad histórica). La selección exige que coincidan `db.driverlib`, `db.driver` y `db.URL` (ver `AGENTS.md`).
- `PLAN-INFRA-UPGRADE-RUNTIME-BD` (`3.84.0`, cerrado) validó en VM Windows 10 la compatibilidad JDK 8/17 y los drivers modernos, pero **sin conexión real a un servidor PostgreSQL**: quedan diferidos JDK 21 y conexiones reales.
- `SessionDBPostgreSQL` existe; sospecha a revisar en Fase 0: `resetSequenceSentence` usa `ALTER SEQUENCE ... RESTART WITH '0'` (con comillas simples), a verificar contra `ResetSeq`.
- Esquema: scripts `*-create.sql` para los 5 motores (incluido PostgreSQL) en `src-pos/com/openbravo/pos/scripts/`; cualquier cambio debe aplicarse en los 5 motores y en los incrementales `*-upgrade-<anterior>.sql`.
- Supuesto actual de terminal única/monocompañía implícito en el esquema (caja, usuarios y almacenes sin aislamiento por tenant); no existe columna de tenant ni routing por empresa.

## 3. Alcance propuesto por fases

### Fase 0 — Inventario y conexión real (sin cambios de esquema)
- Levantar PostgreSQL de referencia (local/docker) versión soportada 14+ con `scram-sha-256` y probar conexión real desde `@vendese` (JDK 8 y 17) con el driver `42.7.7`.
- Auditar `SessionDBPostgreSQL` (incluido el `resetSequenceSentence` citado) y el script `PostgreSQL-create.sql` contra un servidor real: secuencias, tipos, funciones y datos semilla obligatorios (`CATEGORY STANDARD`, producto `xxx999`, impuestos `TAX EXEMPT`/`TAX STANDARD`).
- Documentar gotchas (codificación, `current_schema`, mayúsculas/minúsculas de identificadores) en `AGENTS.md` si aparecen.

### Fase 1 — Hardening del acceso a datos
- Parametrización completa de SQL pendiente en `3.86.0` (`QBFBuilder` y residual concatenado) como prerrequisito: un SaaS multi-terminal amplifica el riesgo de inyección y de colisiones.
- Pool de conexiones acotado y timeouts explícitos en el nivel `Session`/`AppViewConnection` (hoy conexión directa por terminal), con pruebas de concurrencia multi-terminal contra el PG de referencia.
- Tests de integración contra PostgreSQL efímero (contenedor) registrados en `build_working.xml`; Derby/MySQL siguen cubiertos por la suite existente.

### Fase 2 — Modelo multi-tenant (decisión de arquitectura)
- Decidir y documentar una opción: (a) *schema por tenant* en una misma BD, (b) BD por tenant, o (c) columna `tenant_id` transversal. Criterios: costo de migración desde el esquema actual, aislamiento de caja/stock/reportes y compatibilidad con los 5 motores.
- Si aplica cambio de esquema: aplicarlo en los 5 `*-create.sql` y en `*-upgrade-<vigente>.sql`, con backup previo obligatorio y datos semilla intactos.
- Alta/baja de tenant y aprovisionamiento de la primera caja/usuario por tenant, sin tocar el flujo de terminal única existente.

### Fase 3 — Empaquetado de servidor
- Modo headless documentado (sin UI Swing) solo si se requiere refresco/agregación server-side; en caso contrario, el "servidor" es la BD PostgreSQL + backups programados y la terminal sigue siendo la app desktop actual.
- Guía operativa: instalación en servidor, `db.driverlib` dentro del directorio de la app (o `db.driverlib.allowexternal=true` explícito), copias de seguridad y restauración ensayadas.
- Opcional según decisión de Fase 2: sincronización entre terminales vía OmniFlow (`3.88.0`) en lugar de BD compartida; ambas vías no se implementan a la vez.

## 4. Fuera de alcance

- Pages web de administración del tenant (sería otro producto; la integración OmniFlow ya cubre la capa de servicios).
- Migración automática de datos Derby→PostgreSQL de terminales existentes (se evalúa como herramienta aparte si la Fase 0 lo justifica).
- Cambiar `APP_ID`, `KEY_SALT`, el formato `crypt:` ni los paquetes `com.openbravo.*`.
- Dependencias de NetBeans y cualquier subida de `source/target` por encima de 7.

## 5. Riesgos y mitigación

| Riesgo | Probabilidad | Mitigación |
|---|---|---|
| Incompatibilidades PGCreate/`SessionDBPostgreSQL` no vistas sin servidor real | Media | Fase 0 con PG de referencia antes de cualquier cambio |
| Fuga de datos entre tenants por consultas sin filtro | Alta | Decisión de Fase 2 con tests de aislamiento por tenant; `PreparedSentence` siempre |
| Regresión del modo Derby embebido (instalaciones actuales) | Media | CI con los 5 motores intactos; Derby sigue siendo el default |
| Doble vía de sincronización (BD compartida vs OmniFlow) | Media | Decisión explícita en Fase 3; no implementar ambas |

## 6. Criterios de aceptación (DoD propio de `3.87.0`)

- [ ] Conexión real documentada contra PostgreSQL 14+ (`scram-sha-256`) desde JDK 8 y JDK 17, con `ant -f build.xml clean test dist` en verde.
- [ ] `SessionDBPostgreSQL` auditada (incluido `resetSequenceSentence`) y tests de integración contra PG efímero registrados en `build_working.xml`.
- [ ] Decisión multi-tenant documentada y, si hay cambio de esquema, aplicada en los 5 `*-create.sql` + incremental, con datos semilla intactos.
- [ ] Dos terminales concurrentes contra el mismo PG sin errores de secuencia ni de bloqueo en venta/cierre de caja (evidencia en VM o CI).
- [ ] Guía operativa de servidor (instalación, driver, backup/restore) y sincronización de [`ACTIVE.md`](../ACTIVE.md), [`ROADMAP.md`](../../../ROADMAP.md) y [`featurelist.json`](../../../featurelist.json); bump a `3.87.0` solo con autorización de release.

## 7. Evidencia

- 2026-12-15: plan creado en estado `borrador` a partir de la reserva `3.87.0` de `ROADMAP.md`/`ACTIVE.md` y de la Fase 6 de `IMPROVEMENT_PLAN.md`. Sin código ni conexión real a PostgreSQL todavía; la base verificada es la de `3.84.0` (drivers modernos empaquetados y compilación JDK 8/17 en VM, sin servidor PG).
