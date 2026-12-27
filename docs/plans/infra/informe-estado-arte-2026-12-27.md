# Informe de estado del arte — 2026-12-27

- **Fecha:** `2026-12-27`
- **Base:** `main` `0d7c970` (release `3.93.0`)
- **Rama de trabajo:** `docs/realinear-plan-ajustes-3.93.0` (`ec47620`, `7531590`)
- **Alcance:** estado del proyecto y de los planes tras incorporar `PLAN-AJUSTES-2026-12-15` y `PLAN-SEGUIMIENTO-INTEGRAL-2026-12-27`.
- **Tipo de cambio:** solo documentación; sin cambios de código, esquema ni pruebas.
- **Seguimiento:** [`PLAN-SEGUIMIENTO-INTEGRAL-2026-12-27`](plan-seguimiento-integral-2026-12-27.md) · [`ACTIVE.md`](../ACTIVE.md)

## 1. Estado base del proyecto

- Release **`3.93.0`** publicada sobre `main` (`0d7c970`), con línea base **Java 17** (`source/target 17`, bytecode 61).
- **SQLite** es el motor por defecto desde `3.87.1`; existen **6 motores** en total (SQLite, Derby, MySQL/MariaDB, PostgreSQL, Oracle y HSQLDB).
- **50 suites / 239 tests** en `build.xml`; CI de `main` en verde.
- Instalación limpia en VM Windows 10 con `FINAL_RC=0` y `OK version instalada 3.93.0`.

## 2. Cambios documentales incorporados

| Commit | Contenido |
|---|---|
| `ec47620` | Realineación de `PLAN-AJUSTES-2026-12-15` y `ACTIVE.md` contra `3.93.0` |
| `7531590` | Nueva guía `PLAN-SEGUIMIENTO-INTEGRAL-2026-12-27`, registrada en `ACTIVE.md` |

### Planes actualizados

- **`PLAN-AJUSTES-2026-12-15` → `en_progreso`**
  - Fases 0 y 1: cerradas.
  - Fases 2 y 3: parciales, con lo hecho y lo pendiente explícitos.
  - Fase 4: actualizada a 6 motores con SQLite; `INTEGRATION_OUTBOX` ya resuelto.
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
| FacturaSend | `3.91.0` | `en_progreso` |
| Compras MVP | `3.92.0` | `en_progreso` |
| Java 17 | `3.93.0` | `cerrado` |
| Ajustes transversales | sin línea propia | `en_progreso` |
| Seguimiento integral | sin línea propia | `en_progreso` |

## 4. Pendientes principales del backlog

1. Verificación SHA-256/firma del instalador descargado por `UpdateService`.
2. Outbox PostgreSQL: `SAVEPOINT`, `SKIP LOCKED` y exigir `https://`.
3. CI con service containers PostgreSQL/MySQL y cobertura SQLite en `UpgradeScriptsTest`/`SchemaConsistencyTest`.
4. Revisar permisos de `kilo.yml`.
5. Primer arranque con Administrator obligatorio.
6. Corregir `README.md` (SQLite por defecto, `.vendese.key`, cadena de migración y respaldos).
7. Pruebas de PYG/redondeo, multi-caja y restauración de backups.

## 5. Conclusión y siguiente paso

El estado documental ya está alineado con `3.93.0`; los cambios están en la rama local `docs/realinear-plan-ajustes-3.93.0` sin publicar. Todo lo funcional sigue igual que en `main`: no se modificó código, esquema ni pruebas. Para incorporarlo a `main` falta autorización para `push` y PR/merge.

## 6. Evidencia

- `git status --short --branch`: rama `docs/realinear-plan-ajustes-3.93.0` con commits `ec47620` y `7531590`.
- `git diff --stat main...HEAD`: 3 archivos documentales modificados/creados.
- `docs/plans/ACTIVE.md`: filas de `PLAN-AJUSTES-2026-12-15` y `PLAN-SEGUIMIENTO-INTEGRAL-2026-12-27` en `en_progreso`.
- Enlaces relativos verificados sin roturas y `git diff --check` OK.
