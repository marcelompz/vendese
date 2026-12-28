# Informe de estado del arte — 2026-12-27

- **Fecha:** `2026-12-27` (nota de actualización: `2026-12-28`)
- **Base:** `main` `0d7c970` (release `3.93.0`; corte posterior sobre `main` `62b0c5f` + rama `docs/estado-arte-2026-12-28`)
- **Rama de trabajo:** `docs/realinear-plan-ajustes-3.93.0` (`ec47620`, `7531590`) en el corte original; actualización sobre `docs/estado-arte-2026-12-28`
- **Alcance:** estado del proyecto y de los planes tras incorporar `PLAN-AJUSTES-2026-12-15` y `PLAN-SEGUIMIENTO-INTEGRAL-2026-12-27`; nota de actualización con avances FacturaSend/KuDE del 2026-12-28.
- **Tipo de cambio:** solo documentación; sin cambios de código, esquema ni pruebas.
- **Seguimiento:** [`PLAN-SEGUIMIENTO-INTEGRAL-2026-12-27`](plan-seguimiento-integral-2026-12-27.md) · [`ACTIVE.md`](../ACTIVE.md)

> **Nota de actualización (2026-12-28):** se corrige la referencia histórica a «6 motores»: Apache Derby fue retirado en `3.93.0` (`63a4935`) y el estado vigente es **5 motores** (SQLite por defecto, MySQL/MariaDB, PostgreSQL, Oracle y HSQLDB). `build.xml` registra **51 suites / 249 tests** tras añadir `FiscalOutboxDispatcherTest` en `39df15e` (fix de sondeo de estado y descarga de KuDE). FacturaSend: E2E de emisión validado (`POST /lote/create` → `200 OK success=true`, XML firmado y QR), `PLAN-FACTURASEND-CANCELACION-NC` (`3.91.1`) en progreso con mapper NC, `enqueueCancel`/`enqueueCreditNote`, UI y tests; pendientes E2E con factura original APROBADA y validación VM Windows 10. `PLAN-AJUSTES-2026-12-15` quedó `cerrado` el 2026-12-27 con backlog transversal documentado. `ci.yml` ya declara service containers PostgreSQL 15 y MySQL 8.

## 1. Estado base del proyecto

- Release **`3.93.0`** publicada sobre `main` (`0d7c970`), con línea base **Java 17** (`source/target 17`, bytecode 61).
- **SQLite** es el motor por defecto desde `3.87.1`; el estado vigente son **5 motores** (SQLite, MySQL/MariaDB, PostgreSQL, Oracle y HSQLDB; Derby se retiró en `3.93.0`).
- **51 suites / 249 tests** en `build.xml` (corte 2026-12-28; al corte original 2026-12-27 eran 50/239); CI de `main` en verde.
- Instalación limpia en VM Windows 10 con `FINAL_RC=0` y `OK version instalada 3.93.0` (validación de `3.93.0`).

## 2. Cambios documentales incorporados

| Commit | Contenido |
|---|---|
| `ec47620` | Realineación de `PLAN-AJUSTES-2026-12-15` y `ACTIVE.md` contra `3.93.0` |
| `7531590` | Nueva guía `PLAN-SEGUIMIENTO-INTEGRAL-2026-12-27`, registrada en `ACTIVE.md` |

### Planes actualizados

- **`PLAN-AJUSTES-2026-12-15` → `en_progreso`**
  - Fases 0 y 1: cerradas.
  - Fases 2 y 3: parciales, con lo hecho y lo pendiente explícitos.
  - Fase 4: actualizada a 5 motores con SQLite (Derby retirado en `3.93.0`); `INTEGRATION_OUTBOX` ya resuelto.
  - Fases 5 y 6: pendientes (pruebas PYG/redondeo, multi-caja, respaldos, Maven/Gradle, librerías y firma del instalador).
- **`PLAN-SEGUIMIENTO-INTEGRAL-2026-12-27` → `en_progreso`**
  - Documento vivo con gobierno de ramas, invariantes, ciclo local/CI, validación VM, seguimiento de releases y bitácora semanal.
  - Corregido el error crítico `source/target 1.7` → **17** y eliminadas las referencias a JDK 8.
  - Registrado formalmente en `docs/plans/ACTIVE.md`.

## 3. Estado de las iniciativas activas

| Plan | Versión | Estado |
|---|---|---|
| OmniFlow | `3.88.0` | `en_progreso` |
| Apertura de caja | `3.89.0` | `propuesto` |
| SaaS/PostgreSQL | `3.90.0` | `diferido` (Fase 0 auditada) |
| FacturaSend | `3.91.0` | `en_progreso` (E2E emisión validado; dispatcher corregido) |
| FacturaSend cancelación/NC | `3.91.1` | `en_progreso` (mapper/UI/tests; E2E final y VM pendientes) |
| Compras MVP | `3.92.0` | `en_progreso` (`SuppliersPanel` en `main`; UI órdenes/recepción pendiente) |
| Java 17 | `3.93.0` | `cerrado` |
| Ajustes transversales | sin línea propia | `cerrado` (backlog transversal documentado) |
| Seguimiento integral | sin línea propia | `en_progreso` |

## 4. Pendientes principales del backlog

1. ~~Verificación SHA-256/firma del instalador descargado por `UpdateService`.~~ SHA-256 y `https://` verificados; falta firma Authenticode del instalador.
2. ~~Outbox PostgreSQL: `SAVEPOINT`, `SKIP LOCKED` y exigir `https://`.~~ Implementado y probado (transacción abortada y 2 cajas concurrentes).
3. ~~CI con service containers PostgreSQL/MySQL y cobertura SQLite en `UpgradeScriptsTest`/`SchemaConsistencyTest`.~~ `ci.yml` declara PostgreSQL 15 y MySQL 8; `ALL_ENGINES` incluye SQLite (cobertura de integración real aún parcial).
4. Revisar permisos de `kilo.yml`.
5. ~~Primer arranque con Administrator obligatorio.~~ Implementado en `LoginPeoplePanel`/`AdminPasswordPrompt`.
6. ~~Corregir `README.md` (SQLite por defecto, `.vendese.key`, cadena de migración y respaldos).~~ Corregido en la actualización documental.
7. Pruebas de PYG/redondeo, multi-caja y restauración de backups (verificadas el 2026-12-27); pendientes E2E de cancelación/NC con factura APROBADA y validación operativa en VM.

## 5. Conclusión y siguiente paso

El estado documental ya está alineado con `3.93.0`; los cambios están en la rama local `docs/realinear-plan-ajustes-3.93.0` sin publicar. Todo lo funcional sigue igual que en `main`: no se modificó código, esquema ni pruebas. Para incorporarlo a `main` falta autorización para `push` y PR/merge.

## 6. Evidencia

- `git status --short --branch`: rama `docs/realinear-plan-ajustes-3.93.0` con commits `ec47620` y `7531590`.
- `git diff --stat main...HEAD`: 3 archivos documentales modificados/creados.
- `docs/plans/ACTIVE.md`: filas de `PLAN-AJUSTES-2026-12-15` y `PLAN-SEGUIMIENTO-INTEGRAL-2026-12-27` en `en_progreso`.
- Enlaces relativos verificados sin roturas y `git diff --check` OK.
