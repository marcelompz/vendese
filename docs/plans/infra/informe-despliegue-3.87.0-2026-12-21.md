# Informe de despliegue 3.87.0 — paridad Derby→SQLite y release

- **Fecha:** `2026-12-21`
- **Versión:** `3.87.0` (cierre de `PLAN-REEMPLAZO-DERBY-SQLITE`; bump de `AppLocal.APP_VERSION`, `build.xml` e `installer/vendese.iss`)
- **Tipo de cambio:** paridad de esquema/dialecto Derby→SQLite, migración idempotente de bases SQLite legacy y marcadores de upgrade en los 5 motores originales. SQLite queda como **sexto motor configurable** (`db.engine=SQLite`, `db.driver=org.sqlite.JDBC`, `db.driverlib=lib/sqlite-jdbc-3.45.0.0.jar`, URL `jdbc:sqlite:<ruta>.db`); **Derby sigue siendo el motor por defecto**.
- **Targets:** Derby, HSQLDB, MySQL, PostgreSQL, Oracle y SQLite.
- **Estado de validación:** build/test completos en verde (local y VM), CI en verde, migración de copia real de la BD SQLite de la VM verificada e instalación limpia + arranque en VM Windows 10 confirmados.

## 1. Resumen ejecutivo

`3.87.0` cierra la remediación R1–R4 de la auditoría Derby↔SQLite del 2026-12-20. `SQLite-create.sql` se derivó de `Derby-create.sql` (48 tablas, 43 FK, 33 índices y semillas equivalentes), `SessionDBSQLite`/`Session` aplican PRAGMAs (`foreign_keys=ON`, WAL, `synchronous=NORMAL`, `busy_timeout=5000`) y fechas `TEXT`, y `SQLiteSchemaMigrator` + `SQLiteStartupMigration` normalizan bases SQLite legacy de forma idempotente en el arranque. El SQL de aplicación, informes y migración se hizo portable (sin `= ANY`, `{fn TIMESTAMP}` ni alias/joins incompatibles) y se añadieron `SQLiteSchemaParityTest`, `SQLiteSchemaMigrationTest` y `SQLiteAppQueryIntegrationTest`.

La suite completa queda en **45 suites / 204 tests** (`OK (204 tests)`). No hay cambios de DDL para los 5 motores originales: se añadieron los scripts de auto-marcado `*-upgrade-3.86.4.sql` y `*-upgrade-3.87.0.sql`, y `DatabaseUpgradePlan.CHAIN` incluye `3.87.0`.

## 2. Targets, scripts y migración

| Target | Script desde `3.86.4` | Script self de `3.87.0` | Notas de despliegue |
|---|---|---|---|
| Derby | `Derby-upgrade-3.86.4.sql` | `Derby-upgrade-3.87.0.sql` | Sin DDL; solo marcador `APPLICATIONS.VERSION` |
| HSQLDB | `HSQLDB-upgrade-3.86.4.sql` | `HSQLDB-upgrade-3.87.0.sql` | Sin DDL; solo marcador |
| MySQL | `MySQL-upgrade-3.86.4.sql` | `MySQL-upgrade-3.87.0.sql` | Sin DDL; solo marcador |
| PostgreSQL | `PostgreSQL-upgrade-3.86.4.sql` | `PostgreSQL-upgrade-3.87.0.sql` | Sin DDL; solo marcador |
| Oracle | `Oracle-upgrade-3.86.4.sql` | `Oracle-upgrade-3.87.0.sql` | Sin DDL; solo marcador |
| SQLite | `SQLite-upgrade-3.87.0.sql` | `SQLite-upgrade-3.87.0.sql` | Normalización idempotente de tablas legacy al arrancar (`SQLiteSchemaMigrator`); `SQLite-upgrade-3.86.3/3.86.4` quedan como auto-marcadores |

Procedimiento común antes de actualizar:

1. **Respaldo obligatorio:** copia de la base completa y de `unicentaopos.properties` / `vendese.properties` y `.unicentaopos.key` / `.vendese.key` (o volcado lógico del motor). Para SQLite, copiar también `unicentaopos-database.db` (y sus `-wal`/`-shm` si existen).
2. **Verificar versión actual:** `APPLICATIONS.VERSION` debe ser `3.86.4` (o localizar la versión real de la BD) antes de aplicar el script correspondiente.
3. **Actualizar:** arrancar `vendese` `3.87.0` para que `JRootApp` aplique el marcador; o ejecutar `*-upgrade-3.86.4.sql` con `$APP_VERSION{}=3.87.0` en el motor y luego arrancar la aplicación.
4. **Verificar:** `APPLICATIONS.VERSION = 3.87.0` y `NAME = vendese`; en SQLite comprobar `PRAGMA foreign_key_check` sin filas y 33 índices; validar login y una operación básica de negocio.
5. **Rollback:** restaurar el respaldo previo. En SQLite, restaurar el archivo `.db` y, si la actualización ya arrancó, el backup conserva el esquema legacy intacto.

## 3. Evidencia de build, CI y VM

### 3.1 Local (JDK 17 Temurin, bytecode Java 7)

- `ant -f build.xml clean test dist` → **`OK (204 tests)` (45 suites), `BUILD SUCCESSFUL`**.
- Artefactos locales: `vendese_3.87.0_bin.zip` (SHA-256 `af0f58442575b9d2f3c3b9bd5d439aa09f14995374d615b937efa1c9a567853e`) y `vendese_3.87.0_src.zip` (SHA-256 `529f9b8475c3292c782dd72c5fae6d1ff21571840215ec0309c5fcb906e663b3`).
- `SQLiteSchemaParityTest` (48 tablas, 43 FK, 33 índices, semillas equivalentes), `SQLiteSchemaMigrationTest` (fixture legacy `3.86.4`, mapeo de datos e idempotencia), `SQLiteAppQueryIntegrationTest` (consultas reales con `foreign_keys=ON`) y `SessionDBSQLiteTest` ampliado.

### 3.2 Migración sobre copia real de la BD VM

- Copia de `/opt/vms/compartidos/unicentaopos-database.db` (`3.86.4`) migrada con respaldo previo en `/opt/vms/compartidos/vm-backup/unicentaopos-database.db.pre-sqlite-parity-20261220203354`: `changed=true`, segunda ejecución `again=false`, `fk_violations=0`, 33 índices, producto `xxx999` y `PRODUCTS_CAT` preservados.

### 3.3 Instalación limpia y arranque en VM Windows 10

- Ejecutado `VENDESE_CLEAN_INSTALL_VM.bat` el **2026-12-21** con JDK 17 Temurin (Windows) e Inno Setup 6:
  - `VERSION=3.87.0`
  - `OK (204 tests)` (45 suites), `BUILD SUCCESSFUL`
  - `OK vendese_3.87.0_windows_setup.exe 228761476 bytes` (instalador construido en la VM)
  - `OK version instalada 3.87.0` en `C:\Users\Marcelo\AppData\Local\vendese`
  - **`FINAL_RC=0`**
  - Respaldo de configuración/BD: `/opt/vms/compartidos/vm-backup/20261221-104844`
  - Logs: `/opt/vms/compartidos/vendese_clean_install.log` y `vendese_clean_install.summary`
- Arranque del POS instalado verificado: proceso `javaw.exe` con título `vendese - 3.87.0 - Configuración`; proceso detenido tras el smoke. No se repitió el flujo funcional interactivo completo de negocio (cubierto por las suites de integración y el smoke previo de `3.86.x`).

### 3.4 CI y release

- CI del merge `7eb3611` en verde — run [`50814128641`](https://github.com/marcelompz/vendese/actions/runs/50814128641): `build (8)`, `build (17)` e `installer-windows` en `success`; workflow `security` (run [`50814129188`](https://github.com/marcelompz/vendese/actions/runs/50814129188)) con `gitleaks` en verde.
- Release [`v3.87.0`](https://github.com/marcelompz/vendese/releases/tag/v3.87.0) assets (artefactos de CI):
  - `vendese_3.87.0_bin.zip` (CI JDK 8, 73.803.696 bytes) — SHA-256 `75483e34f87b8dc0da7b7158dee79168d3122052253b6e38c9812a0182489220`
  - `vendese_3.87.0_src.zip` (CI JDK 8, 75.065.540 bytes) — SHA-256 `87311c33edb1753eaf44352453d58caf5eef0e8afda6cda231336c6152676a3e`
  - `vendese_3.87.0_windows_setup.exe` (CI `installer-windows`, 229.244.126 bytes) — SHA-256 `d8177201312f9150da62d8196f23971379e279a9d039fc4508dc928e7ff8b0c6`
  - `informe-despliegue-3.87.0-2026-12-21.md` (este informe)

## 4. Limitaciones y siguiente paso

- La validación de la VM cubre instalación limpia y arranque del POS `3.87.0`; el smoke funcional interactivo completo (catálogo, venta, cierre) sobre la VM con SQLite no se repitió en esta sesión y se apoya en `SQLiteAppQueryIntegrationTest` y las pruebas previas de `3.86.x`.
- Para producción en SQLite: respaldar el `.db`, actualizar y verificar `PRAGMA foreign_key_check`; para los 5 motores originales el script solo actualiza el marcador y no requiere migración de datos.
- Próximos frentes activos: `3.88.0` integración OmniFlow (Fases 2–3) y `3.89.0` apertura de caja (propuesta); `3.90.0` SaaS/PostgreSQL permanece diferido.
