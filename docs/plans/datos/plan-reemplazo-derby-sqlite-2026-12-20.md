# PLAN-REEMPLAZO-DERBY-SQLITE — Reemplazo de Derby Embebida por SQLite

- **ID:** `PLAN-REEMPLAZO-DERBY-SQLITE`
- **Dominio:** `datos`
- **Estado:** `cerrado` (aprobado el 2026-12-20; cerrado el 2026-12-21)
- **Versión objetivo:** `3.87.0` (nueva línea de feature; desplaza a `3.88.0` OmniFlow y `3.89.0` apertura de caja una posición, y a `3.90.0` SaaS/PostgreSQL diferido)
- **Fecha:** `2026-12-20` (aprobado: `2026-12-20`; cerrado: `2026-12-21`)
- **Plan de origen:** decisión de usuario el 2026-12-20 (priorizar SQLite sobre SaaS/PostgreSQL)

## 1. Objetivo y alcance

Incorporar SQLite como motor de base de datos soportado en instalaciones nuevas y monocompañía, con paridad funcional real respecto de Derby y migración segura de bases SQLite existentes. El objetivo de la fase de remediación fue eliminar los fallos de esquema, dialecto JDBC, informes y migración detectados en la auditoría [`informe-auditoria-derby-sqlite-2026-12-20.md`](informe-auditoria-derby-sqlite-2026-12-20.md) (R1–R4).

**Dentro de alcance:**
- Driver JDBC SQLite (`org.sqlite.JDBC`, `lib/sqlite-jdbc-3.45.0.0.jar`) empaquetado en `lib/`
- `SessionDBSQLite` con PRAGMAs (`foreign_keys=ON`, `journal_mode=WAL`, `synchronous=NORMAL`, `busy_timeout=5000`), fechas `TEXT` (`date_class=TEXT`, `date_string=yyyy-MM-dd HH:mm:ss.SSS`), literales de dialecto y secuencias con reset compatible con `AUTOINCREMENT`
- `SQLite-create.sql` derivado de `Derby-create.sql`: 48 tablas, 43 FK, 33 índices y datos semilla equivalentes
- Migrador idempotente `SQLiteSchemaMigrator` para bases SQLite legacy (hasta `3.86.4`), invocado al arrancar mediante `SQLiteStartupMigration`
- Scripts `SQLite-upgrade-*.sql` y marcadores `*-upgrade-3.86.4.sql` / `*-upgrade-3.87.0.sql` para los 5 motores originales
- SQL portable en aplicación, informes y migración (`= ANY` → `IN`, fechas sin escape JDBC, columnas/joins por motor, mapeo de `DbMigrationService`/`JPaneldbMigrate`/`JPaneldbUpdate`)
- Tests de paridad, migración, integración de consultas reales y dialecto registrados en `build.xml`
- Documentación de migración Derby → SQLite y sincronización de versión `3.87.0`

**Fuera de alcance / decisión conservada:**
- Conversión binaria in-place de archivos Derby a SQLite (se migra por export/import de datos)
- Eliminación de los 5 motores existentes (Derby, MySQL, PostgreSQL, Oracle, HSQLDB se mantienen como motores soportados)
- Forzar SQLite como motor por defecto en instalaciones existentes: queda seleccionable en el wizard `JPanelConfigDatabase` y por `db.engine=SQLite`; Derby continúa como valor configurado por defecto
- Cambio de `APP_ID`, paquetes `com.openbravo.*`, formato `crypt:` ni `KEY_SALT`
- Subida de `source/target` por encima de 7

## 2. Archivos / módulos afectados

- `src-data/com/openbravo/data/loader/SessionDBSQLite.java`, `SequenceForSQLite.java`, `Session.java`, `DatabaseUpgradePlan.java`
- `src-data/com/openbravo/data/loader/SQLiteSchemaMigrator.java` (nuevo)
- `src-pos/com/openbravo/pos/forms/SQLiteStartupMigration.java` (nuevo) y `JRootApp.java`
- `src-pos/com/openbravo/pos/config/JPanelConfigDatabase.java` (opción SQLite ya existente)
- `src-pos/com/openbravo/pos/forms/datalogic/DataLogicCash.java`, `DataLogicCatalog.java`, `DataLogicSales.java`, `JPanelTicket.java`
- `src-pos/com/openbravo/pos/panels/JPanelCloseMoney.java`, `src-pos/com/openbravo/pos/sales/JPanelResetPickupId.java`
- `src-pos/com/openbravo/pos/migrate/DbMigrationService.java`, `DbMigrationSupport.java` (nuevo), `JPaneldbMigrate.java`, `JPaneldbUpdate.java`
- `src-pos/com/openbravo/pos/scripts/SQLite-create.sql`, `SQLite-upgrade-*.sql`, `*-upgrade-3.86.4.sql`, `*-upgrade-3.87.0.sql`
- `reports/com/openbravo/reports/*.bs` y `*.jrxml` (consultas portables)
- `test/com/openbravo/data/loader/{SessionDBSQLiteTest,SQLiteSchemaParityTest,SQLiteSchemaMigrationTest,SQLiteAppQueryIntegrationTest,SQLiteTestSupport}.java`, fixture `legacy-sqlite-3.86.4.sql`

## 3. Fases R1–R4 entregadas

### R1 — Esquema, semillas, índices y dialecto JDBC
- `SQLite-create.sql` reescrito tabla por tabla desde `Derby-create.sql`: 48 tablas, 43 FK, 33 índices idénticos (incluidos `PRODUCTS_INX_1`, `CUSTOMERS_SKEY_INX`, `TAXES_NAME_INX`, `ATTVAL_VALUE_INX`), columnas legacy eliminadas (`CUSTOMERS.ISVISIBLE`, `STOCKCURRENT.ID/STOCK`, `STOCKLEVEL.ATTRIBUTESETINSTANCE_ID/STOCK`, `PRODUCTS.STOCK/IDATTRIBUTESET`, `PRODUCTS_CAT.ID`, `CATEGORIES.ISLEAF`, `TAXES.ORDERSALES/ORDERPURCHASE/VALIDFROM`) y faltantes añadidas (`SEARCHKEY`, `MAXDEBT`, `REGION`, `COUNTRY`, `CURDATE`, `CURDEBT`, `UNITS`, `STOCKSECURITY`, `STOCKMAXIMUM`, `APPUSER`, `LINENO`, `VALUE`, `TEXTTIP`, `CATSHOWNAME`, `RATEORDER`).
- Semillas alineadas con Derby: `CATEGORIES '000'/'xxx999'`, `TAXCATEGORIES '000'/'001'`, `TAXES '000'/'001'` con `RATE 0.10`, `LOCATIONS '0'/'General'`, producto `xxx999_999xxx_x9x9x9` (ref/code `xxx999`, categoría `000`, impuesto `001`); `PRODUCTS_CAT` sin fila semilla en base fresca. Las consultas de aplicación y migración resuelven los datos semilla de forma dinámica (compatibilidad con BD legacy `xxx999`/`pc_999`).
- Tablas de secuencia (`TICKETSNUM`, `TICKETSNUM_REFUND`, `TICKETSNUM_PAYMENT`, `PICKUP_NUMBER`) con `ID INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT`.
- `Session.connect()` aplica propiedades/PRAGMAs SQLite en cada conexión; `SessionDBSQLite.resetSequenceSentence` usa `SequenceForSQLite(reset=true)` y `UPDATE sqlite_sequence`.

### R2 — SQL portable en aplicación, informes y migración
- `DataLogicCash`/`DataLogicCatalog`: `= ANY (SELECT ...)` → `IN (SELECT ...)`; alias y columnas calificadas en `DataLogicCatalog`/`JPanelTicket`; `JPanelCloseMoney` sin `{fn TIMESTAMP(...)}`; `JPanelResetPickupId` portable.
- Informes `.bs`/`.jrxml` corregidos para SQLite y otros motores: columnas inexistentes eliminadas, `LIMIT/FETCH` por motor, `CAST` de fechas, joins/alias de inventario, ventas por cliente, etiquetas, top 10, series temporales y `ClosedPOS`. Verificación estática con SQLite: 42 consultas `.jrxml` OK, 3 saltadas por parámetros/dinámicas, 0 fallos.
- `DbMigrationService`/`DbMigrationSupport`/`JPaneldbMigrate`/`JPaneldbUpdate`: `"SQLite"` reconocido en actualización; listas de columnas corregidas (`ATTRIBUTESETINSTANCE_ID`, sin `IDATTRIBUTESET`/`ID` de `PRODUCTS_CAT`, sin columnas extra de stock), mapeo dinámico de semillas y comprobación de FK.

### R3 — Upgrade idempotente y migración de la BD VM
- `SQLiteSchemaMigrator` detecta mediante `PRAGMA table_info`/`sqlite_master` las tablas divergentes (`CUSTOMERS`, `STOCKCURRENT`, `STOCKLEVEL`, `STOCKDIARY`, `ATTRIBUTEUSE`, `ATTRIBUTEVALUE`, `PRODUCTS`, `PRODUCTS_CAT`, `CATEGORIES`, `TAXES`, más las 4 tablas de secuencia), las reconstruye en transacción preservando datos, recrea los 33 índices y valida `PRAGMA foreign_key_check`.
- `SQLiteStartupMigration.normalizeIfNeeded()` se ejecuta en `JRootApp.initApp()` antes de la comprobación de versión, de modo que la normalización ocurre aunque `APPLICATIONS.VERSION` ya coincida.
- Scripts `SQLite-upgrade-3.86.3.sql`/`3.86.4.sql` convertidos en auto-marcadores; creados `*-upgrade-3.86.4.sql` y `*-upgrade-3.87.0.sql` para los 5 motores originales; `DatabaseUpgradePlan.CHAIN` incluye `3.87.0`.
- Copia de la BD real de la VM (`/opt/vms/compartidos/unicentaopos-database.db`, `3.86.4`) migrada en banco de pruebas con backup previo: primera ejecución `changed=true`, segunda `again=false`, `fk_violations=0`, 33 índices, `xxx999` y `PRODUCTS_CAT` preservados, `APPLICATIONS.VERSION` intacta hasta el marcador de la app.

### R4 — Pruebas, documentación y versión
- Tests nuevos/ampliados: `SQLiteSchemaParityTest` (paridad Derby↔SQLite, 48 tablas/43 FK/33 índices/semillas), `SQLiteSchemaMigrationTest` (fixture legacy `3.86.4`, mapeo de datos e idempotencia), `SQLiteAppQueryIntegrationTest` (consultas reales de catálogo/stock/clientes/atributos/caja/cierre con FK activas), `SessionDBSQLiteTest` (PRAGMAs, roundtrip de timestamp, secuencias, ausencia de `= ANY`/`{fn`).
- Registro de las 3 suites nuevas en `build.xml`; total **45 suites / 204 tests**.
- Informe de auditoría actualizado con adenda de cierre; plan, `ROADMAP.md`, `featurelist.json`, `ACTIVE.md`, `README.md`, `ARCHITECTURE.md` y `AGENTS.md` sincronizados con `3.87.0`.

## 4. Criterios de aceptación (DoD propio de `3.87.0`)

- [x] Driver SQLite empaquetado en `lib/` y conexión real probada con JDK 17 local (bytecode `source/target 1.7`; CI JDK 8/17 configurada en el build).
- [x] `SessionDBSQLite` implementada y testeada (conexión, PRAGMAs, fechas, secuencias y reset).
- [x] `SQLite-create.sql` ejecuta en memoria sin errores y tiene 48 tablas, 43 FK, 33 índices y datos semilla equivalentes a Derby.
- [x] Wizard de configuración permite seleccionar SQLite y probar la conexión (Fase 0 conservada).
- [x] Migración de la BD legacy de la VM validada sobre copia real y suite de integración con `foreign_keys=ON`; instalación limpia en la VM Windows 10 con el build `3.87.0` (`VENDESE_CLEAN_INSTALL_VM.bat`) completada el 2026-12-21 (`FINAL_RC=0`, `OK (204 tests)` de 45 suites, versión instalada `3.87.0`) y arranque del POS instalado verificado (`vendese - 3.87.0 - Configuración`); el smoke funcional interactivo de negocio no se repitió (cubierto por las suites de integración y el smoke previo de `3.86.x`).
- [x] `ant -f build.xml clean test dist` en verde con los tests de SQLite registrados.
- [x] Documentación de migración Derby → SQLite actualizada y auditoría con resultado de remediación.
- [x] Bump a `3.87.0` aplicado con autorización explícita de cierre.

## 5. Riesgos y mitigación

| Riesgo | Probabilidad | Mitigación |
|---|---|---|
| Diferencias de SQL dialecto (Derby vs SQLite) en secuencias y FK | Media | `SQLiteSchemaParityTest` + `SQLiteAppQueryIntegrationTest` contra SQLite real con FK activas |
| Regresión del modo Derby embebido (instalaciones actuales) | Media | Derby se mantiene como motor soportado y por defecto; solo se añade SQLite configurable |
| Diferencias de esquema en BD SQLite existentes | Alta (detectada) | `SQLiteSchemaMigrator` idempotente con detección por `PRAGMA` y backup previo obligatorio |
| Fechas `TEXT` y timestamps inconsistentes | Media | `date_class=TEXT`/`date_string` configurados en cada conexión SQLite y roundtrip probado |
| Informes con SQL no portable | Media | Consultas `.bs`/`.jrxml` corregidas y verificadas estáticamente contra SQLite |

## 6. Evidencia

- 2026-12-20: plan creado en estado `propuesto` a partir de la decisión de usuario de priorizar SQLite sobre SaaS/PostgreSQL; aprobado e iniciada la Fase 0 (driver + `SessionDBSQLite`).
- 2026-12-20: auditoría `informe-auditoria-derby-sqlite-2026-12-20.md` documenta los fallos de paridad y propone remediación R1–R4.
- 2026-12-21: R1–R4 implementadas en la rama `fix/sqlite-parity-3.87.0-2026-12-20`; `ant -f build.xml clean test dist` (JDK 17, target Java 7) → `OK (204 tests)` (45 suites), `BUILD SUCCESSFUL`; artefactos `vendese_3.87.0_bin.zip` (SHA-256 `af0f58442575b9d2f3c3b9bd5d439aa09f14995374d615b937efa1c9a567853e`) y `vendese_3.87.0_src.zip` (SHA-256 `529f9b8475c3292c782dd72c5fae6d1ff21571840215ec0309c5fcb906e663b3`).
- 2026-12-21: smoke de migración sobre copia de la BD VM `3.86.4`: `changed=true`, segunda ejecución `again=false`, `fk_violations=0`, 33 índices, producto `xxx999` y `PRODUCTS_CAT` preservados. Respaldo previo en `/opt/vms/compartidos/vm-backup/unicentaopos-database.db.pre-sqlite-parity-20261220203354`.
- 2026-12-21: sincronización documental y bump `3.87.0` en `AppLocal.APP_VERSION`, `build.xml`, `installer/vendese.iss`, `BrandIdentityTest`, `ROADMAP.md`, `featurelist.json`, `ACTIVE.md`, `README.md`, `ARCHITECTURE.md`, `AGENTS.md`; cierre del plan.
- 2026-12-21: instalación limpia en VM Windows 10 (JDK 17 Temurin, `VENDESE_CLEAN_INSTALL_VM.bat`): `VERSION=3.87.0`, `OK (204 tests)` (45 suites), `BUILD SUCCESSFUL`, `OK vendese_3.87.0_windows_setup.exe 228761476 bytes`, `OK version instalada 3.87.0`, `OK - vendese 3.87.0 instalado en C:\Users\Marcelo\AppData\Local\vendese`, `FINAL_RC=0`; respaldo previo en `/opt/vms/compartidos/vm-backup/20261221-104844`. Arranque del POS instalado confirmado por `javaw.exe` con título `vendese - 3.87.0 - Configuración` (proceso detenido tras el smoke).
- 2026-12-21: CI del merge `7eb3611` en verde (run `50814128641`: `build (8)`, `build (17)` e `installer-windows`; `security`/`gitleaks` en verde) y release `v3.87.0` con `vendese_3.87.0_bin.zip` (`75483e34…`), `vendese_3.87.0_src.zip` (`87311c33…`), `vendese_3.87.0_windows_setup.exe` (`d8177201…`) e informe [`informe-despliegue-3.87.0-2026-12-21.md`](../infra/informe-despliegue-3.87.0-2026-12-21.md).
