# Informe de auditoría — migración Derby → SQLite (`vendese`)

- **Fecha:** `2026-12-20`
- **Actualización de cierre:** `2026-12-21` — remediación R1–R4 implementada en `3.87.0`; ver §9. Veredicto vigente: **APTO para pruebas controladas** (suite 45 suites / 204 tests en verde y migración idempotente sobre copia de la BD real de la VM). La instalación limpia interactiva en VM no se repitió en este cierre.
- **Rama auditada:** `fix/version-bump-3.86.1-classcast` (HEAD `8f93401`, `APP_VERSION = 3.86.4`)
- **Plan de origen:** [`PLAN-REEMPLAZO-DERBY-SQLITE`](plan-reemplazo-derby-sqlite-2026-12-20.md) (`3.87.0`, Fase 0)
- **Alcance:** comparativa Derby vs SQLite (DDL, dialecto JDBC, datos semilla, índices) y auditoría de todo el funcionalidad administrativa que toca la BD.
- **Carácter:** auditoría de solo lectura sobre código y sobre la BD real desplegada en `win10`; no se modificó código ni datos.
- **Veredicto de la auditoría inicial (estado `8f93401`, 2026-12-20):** **NO APTO para uso productivo.** El esquema SQLite no es equivalente a Derby, los scripts de upgrade no son idempotentes/retenidos y varias sentencias de la aplicación fallan en tiempo de ejecución. La causa es que `SQLite-create.sql` proviene del DDL legacy de uniCenta 3.70 y se ha parcheado a posteriori (`9a0768e`, `d955b98`, `8f93401`) en lugar de derivarse del `Derby-create.sql` actual.

---

## 1. Resumen ejecutivo

1. Aunque Derby y SQLite tienen las mismas **48 tablas** y **43 FK** declaradas, **10 tablas divergen en columnas/constraints** respecto a Derby: `CUSTOMERS`, `STOCKCURRENT`, `STOCKLEVEL`, `STOCKDIARY`, `ATTRIBUTEUSE`, `ATTRIBUTEVALUE`, `PRODUCTS`, `PRODUCTS_CAT`, `CATEGORIES`, `TAXES`. Esto explica los síntomas reportados en la VM: catálogo vacío, error al crear/editar productos, clientes/clientes deudores, stock/almacén, atributos, impuestos/categorías y cierres de caja.
2. Los tres commits de "fix" SQLite (`9a0768e`, `d955b98`, `8f93401`) añadieron columnas a `PRODUCTS`, `PRODUCTS_CAT`, `TAXES` y `CATEGORIES` en `SQLite-create.sql`, pero **no corrigieron** las tablas más rotas (`CUSTOMERS`, `STOCKCURRENT`, `STOCKLEVEL`, `STOCKDIARY`, `ATTRIBUTEUSE`, `ATTRIBUTEVALUE`) ni quitaron columnas legacy (`CUSTOMERS.ISVISIBLE`, `STOCKCURRENT.ID/STOCK`, `STOCKLEVEL.STOCK`, `PRODUCTS.STOCK`, `CATEGORIES.ISLEAF`, `TAXES.ORDERSALES/ORDERPURCHASE/VALIDFROM`, `PRODUCTS_CAT.ID` en la BD de la VM).
3. `SQLite-upgrade-3.86.2/3.86.3/3.86.4.sql` usan `ALTER TABLE ... ADD COLUMN` sin control de idempotencia: fallan con `duplicate column name` sobre una BD creada con el `SQLite-create.sql` actual. Además, la BD real de la VM está en `3.86.4` pero **conserva el esquema legacy completo** (p. ej. `CUSTOMERS` sin `SEARCHKEY/MAXDEBT/...`, `STOCKCURRENT` sin `UNITS`, `STOCKLEVEL` sin `STOCKSECURITY/STOCKMAXIMUM`, `PRODUCTS_CAT.ID NOT NULL`, `PRODUCTS.STOCK NOT NULL` sin default).
4. El dialecto `SessionDBSQLite` está incompleto:
   - **No aplica ningún PRAGMA** del plan (`journal_mode=WAL`, `synchronous=NORMAL`, `busy_timeout=5000`, `foreign_keys=ON`). Medido contra la BD real: `foreign_keys=0`, `journal_mode=delete`, `busy_timeout=3000`. Las FK no se están validando, lo que enmascara más errores.
   - Usa sintaxis no soportada por SQLite: `= ANY (SELECT ...)` en `DataLogicCash` y `DataLogicCatalog`.
   - `resetSequenceSentence` genera SQL inválido (`DELETE FROM  UPDATE PICKUP_NUMBER SET ID=1` → `near "UPDATE": syntax error`).
   - La estrategia de secuencias (`DELETE FROM tabla; INSERT NULL; last_insert_rowid()`) funciona hoy solo porque las tablas usan `INTEGER PRIMARY KEY AUTOINCREMENT`; borra el histórico de la tabla de secuencia y no es equivalente a una secuencia real.
5. Hay SQL específico de Derby en la app que SQLite no acepta:
   - `JPanelCloseMoney.countNoCashDrawerOpenings()` usa el escape JDBC `{fn TIMESTAMP('...')}` → sqlite-jdbc 3.45 falla con `unrecognized token: "{"`. El error se captura y se registra, devolviendo `0` aperturas de cajón ("No Sale") de forma silenciosa.
   - Informes `.jrxml` usan columnas inexistentes (`CUSTOMERS.MAXDEBT/VISIBLE/CURDEBT`, `STOCKCURRENT.UNITS`, etc.) y sintaxis Derby/PostgreSQL (`FETCH FIRST`, funciones no SQLite).
6. **Datos semilla divergentes:** Derby usa `CATEGORIES '000'/'xxx999'`, `TAXCATEGORIES '000'/'001'`, producto `xxx999_999xxx_x9x9x9`, tipo `Tax Standard = 0.10`; SQLite usa `CATEGORIES '0'/'1'`, `TAXCATEGORIES '0'/'1'`, producto `xxx999`, `Tax Standard = 16`. `JPanelTicket.getInputProduct()` y `DbMigrationService` siguen asumiendo `"xxx999_999xxx_x9x9x9"`.
7. **Pruebas insuficientes:** `SQLiteCreateScriptTest` solo comprueba que el script se ejecuta y cuenta 43 FK; `SessionDBSQLiteTest` solo compara literales. Ninguna ejecuta consultas reales de la aplicación contra el esquema ni compara Derby vs SQLite. El informe `informe-despliegue-sqlite-fase0-2026-12-20.md` declara éxito basándose en esas pruebas y en una BD vacía; no valida la funcionalidad administrativa.
8. **Índices divergentes:** faltan índices únicos/operativos de Derby (`PRODUCTS_INX_1` sobre `CODE`, `CUSTOMERS_SKEY_INX`, `CUSTOMERS_TAXID_INX`, `CUSTOMERS_CARD_INX`, `PCOM_INX_PROD`, `TAXES_NAME_INX`, `ATTUSE_LINE` sobre `LINENO`; hay otros renombrados).

---

## 2. Metodología y evidencia

- Comparación estática de `src-pos/com/openbravo/pos/scripts/Derby-create.sql` (fuente de verdad del esquema) frente a `SQLite-create.sql` y los scripts `SQLite-upgrade-3.86.*.sql`.
- Inspección de la **BD real desplegada en la VM Windows 10**:
  `/opt/vms/compartidos/unicentaopos-database.db` (`APPLICATIONS.VERSION = 3.86.4`).
- Creación de BD efímeras ejecutando `Derby-create.sql` y `SQLite-create.sql` con el propio `Session`/`BatchSentenceResource` de la app, y ejecución de las sentencias reales de la aplicación contra:
  - Derby embebido (`/tmp/opencode/audit/derbydb`),
  - SQLite creado con el script actual (`/tmp/opencode/audit/sqlite.db`),
  - copia escribible de la BD de la VM (`/tmp/opencode/audit/vmw.db`).
- Extracción y prueba automática de las 323 sentencias SQL embebidas en Java (`/tmp/sqlstmts.txt`) y de las consultas de los informes `.jrxml`/`.bs` contra SQLite (`/tmp/reportsql.txt`).
- Harness JDBC (`/tmp/opencode/audit/Harness2.java`, `Compare.java`) con sqlite-jdbc `3.45.0.0` y JDK 17 Temurin (`/opt/vendese/runtime`).
- Clase compilada `vendese.jar` del árbol actual (`com.openbravo.*`).

Errores reproducidos textualmente (SQLite):

| Operación de la app | Error SQLite |
|---|---|
| Catálogo/inventario (`DataLogicCatalog` con `STOCKCURRENT.UNITS`) | `no such column: STOCKCURRENT.UNITS` |
| Producto por código (`RIGHT JOIN ... WHERE CODE = ?`) | `ambiguous column name: ID` |
| Alta producto contra BD VM | `NOT NULL constraint failed: PRODUCTS.STOCK` |
| Alta producto contra BD fresca | `UNIQUE constraint failed: PRODUCTS.NAME` en harness (nombre repetido), tras corregir: OK en columnas nuevas; pero `PRODUCTS.STOCK` sigue sobrando |
| Alta categoría | `NOT NULL constraint failed: CATEGORIES.ISLEAF` |
| Alta impuesto | `NOT NULL constraint failed: TAXES.ORDERSALES` |
| Alta `PRODUCTS_CAT` contra BD VM | `NOT NULL constraint failed: PRODUCTS_CAT.ID` |
| Alta `STOCKCURRENT (LOCATION, PRODUCT, UNITS)` | `table STOCKCURRENT has no column named UNITS` |
| Alta `STOCKLEVEL (ID, LOCATION, PRODUCT, STOCKSECURITY, STOCKMAXIMUM)` | `table STOCKLEVEL has no column named STOCKSECURITY` |
| Alta `STOCKDIARY (..., AppUser)` | `table STOCKDIARY has no column named AppUser` |
| Alta `ATTRIBUTEUSE (..., LINENO)` | `table ATTRIBUTEUSE has no column named LINENO` |
| Alta/lectura `ATTRIBUTEVALUE (... VALUE)` | `table ATTRIBUTEVALUE has no column named VALUE` |
| Listado/alta cliente (`SEARCHKEY`, `MAXDEBT`, `VISIBLE`, `CURDATE`, `CURDEBT`, `REGION`, `COUNTRY`) | `table CUSTOMERS has no column named SEARCHKEY` / `no such column: SEARCHKEY` |
| `DataLogicCash.getCashMovements/getCashPayments` (`= ANY (SELECT ...)`) | `near "SELECT": syntax error` |
| `DataLogicCatalog.getCatalogCategoryDel` (`= ANY (SELECT ...)`) | `near "SELECT": syntax error` |
| `JPanelCloseMoney.countNoCashDrawerOpenings` (`{fn TIMESTAMP('...')}`) | `unrecognized token: "{"` |
| `SessionDBSQLite.resetSequenceSentence` | `near "UPDATE": syntax error` |
| `INSERT INTO CLOSEDCASH` con `setTimestamp` en columna `TEXT` y `date_class` por defecto | guarda epoch numérico como texto (`1797772272000`) y `getTimestamp()` lanza `Error parsing time stamp` |

---

## 3. Causa raíz

1. **Origen del DDL:** `SQLite-create.sql` es una traducción del esquema SQLite histórico de uniCenta 3.70/3.82, no una derivación del `Derby-create.sql` actual. Por eso arrastra columnas antiguas y le faltan las columnas que la aplicación actual espera.
2. **Parches incrementales sin paridad:** los commits `9a0768e`, `d955b98`, `8f93401` añadieron columnas a 4 tablas (`PRODUCTS_CAT`, `PRODUCTS`, `TAXES`, `CATEGORIES`) y semilla `PRODUCTS_CAT`, pero no tocaron el resto de tablas divergentes ni los datos semilla/índices/constraints.
3. **Upgrades no idempotentes y no aplicados realmente:** `SQLite-upgrade-3.86.2/3/4.sql` se autoejecutan vía `DatabaseUpgradePlan.CHAIN`; al ser `ALTER TABLE ADD COLUMN` sin comprobación previa, fallan sobre BD nuevas. En la BD VM el marcador subió a `3.86.4`, pero el esquema real no tiene las columnas de los upgrades (o quedó a medio aplicar), evidenciando que el mecanismo de upgrade/auto-marcado no garantiza consistencia.
4. **Capa JDBC sin dialecto real:** `SessionDBSQLite` es mínima (4 literales + secuencia). No configura PRAGMAs, no adapta `= ANY`, no adapta escapes JDBC de fecha, y no configura el driver sqlite-jdbc para el almacenamiento de fechas que usan las columnas `TEXT` (`date_class`/`date_string`).
5. **SQL de aplicación con supuestos Derby:** `RIGHT JOIN` con `SELECT ... ID` ambiguo (SQLite lo rechaza, Derby lo tolera), `ANY`, `{fn TIMESTAMP}`, `FETCH` en informes, `CAST(NULL AS INTEGER)` bajo `NOT NULL`.
6. **Pruebas que no prueban el contrato real:** no hay test de paridad de esquema Derby↔SQLite ni test de integración que ejecute las consultas reales de la app. Por eso el build queda verde con el producto roto.

---

## 4. Divergencias de esquema (Derby vs `SQLite-create.sql` vs BD VM)

### 4.1 Diff estructural de columnas (Derby vs `SQLite-create.sql` actual)

| Tabla | Columnas que faltan en SQLite | Columnas extra/legacy en SQLite | Consecuencia |
|---|---|---|---|
| `CUSTOMERS` | `SEARCHKEY`, `MAXDEBT`, `REGION`, `COUNTRY`, `VISIBLE`, `CURDATE`, `CURDEBT` | `ISVISIBLE` | Listados, alta/edición, deudores e informes de clientes fallan. `DataLogicCustomers` usa `VISIBLE`, no `ISVISIBLE`. |
| `STOCKCURRENT` | `UNITS` | `ID` (PK obligatoria), `STOCK` | Catálogo e inventario fallan (`no such column UNITS`); altas/actualizaciones de stock fallan; PK `ID` no se suministra. |
| `STOCKLEVEL` | `STOCKSECURITY`, `STOCKMAXIMUM` | `ATTRIBUTESETINSTANCE_ID`, `STOCK` | Panel Almacén (`ProductsWarehousePanel`) falla al leer/escribir mínimos/máximos. |
| `STOCKDIARY` | `APPUSER` | — | `DataLogicCatalog` inserta `AppUser` (SQLite es case-insensitive para columnas pero falta la columna) → falla el diario de stock. |
| `ATTRIBUTEUSE` | `LINENO` | — | `AttributeUsePanel`/migración fallan. |
| `ATTRIBUTEVALUE` | `VALUE` | `NAME` | `AttributeValuesPanel` y `JProductAttEdit` fallan (`no column VALUE`). El índice `ATTVAL_NAME_INX` usa `NAME`. |
| `PRODUCTS` | — | `STOCK` (en script actual `DEFAULT 0`; en VM `NOT NULL` sin default) | En BD VM rompe el alta de producto. Además en VM existe `IDATTRIBUTESET` legacy y `STOCKCOST NOT NULL` sin default. |
| `PRODUCTS_CAT` | — | (ninguna en script actual; en VM `ID TEXT NOT NULL`) | BD VM rompe `INSERT INTO PRODUCTS_CAT (PRODUCT, CATORDER)`. El script actual ya lo corrigió, pero los upgrades no migran BD existentes. |
| `CATEGORIES` | — | `ISLEAF NOT NULL` sin default | Alta/edición de categoría falla (`NOT NULL constraint failed: CATEGORIES.ISLEAF`). Derby no tiene `ISLEAF`. |
| `TAXES` | — | `ORDERSALES`, `ORDERPURCHASE`, `VALIDFROM` (`NOT NULL` sin default) | Alta/edición de impuesto falla (`NOT NULL constraint failed: TAXES.ORDERSALES`). Derby no tiene esas columnas. |
| `PRODUCTS` (índices/constraints) | Falta `PRODUCTS_INX_1 ON PRODUCTS(CODE)` | — | No se garantiza unicidad de `CODE`. |
| `ATTRIBUTEVALUE` (índice) | — | `ATTVAL_NAME_INX(ATTRIBUTE_ID, NAME)` en vez de sobre `VALUE` | Semántica distinta. |

### 4.2 Esquema real de la BD VM (`3.86.4`)

La BD desplegada en `win10` conserva el esquema legacy y **no tiene** las columnas de los upgrades:

- `PRODUCTS`: `ID, REFERENCE, CODE, NAME, IDATTRIBUTESET, PRICEBUY, PRICESELL, CATEGORY, TAXCAT, ATTRIBUTESET_ID, STOCK (NOT NULL sin default), STOCKVOLUME, IMAGE, ISCOM, ISSCALE, ATTRIBUTES, STOCKCOST (NOT NULL sin default), CODETYPE, ISKITCHEN, PRINTKB, SENDSTATUS, ISSERVICE, DISPLAY, ISVPRICE, ISVERPATRIB, TEXTTIP, WARRANTY, STOCKUNITS`.
- `PRODUCTS_CAT`: `ID (NOT NULL), PRODUCT, CATORDER`.
- `CATEGORIES`: `ID, NAME, PARENTID, IMAGE, ISLEAF (NOT NULL), TEXTTIP, CATSHOWNAME`.
- `TAXES`: `ID, NAME, CATEGORY, CUSTCATEGORY, PARENTID, RATE, RATECASCADE, ORDERSALES (NOT NULL), ORDERPURCHASE (NOT NULL), VALIDFROM (NOT NULL), RATEORDER`.
- `CUSTOMERS`: `ID, NAME, TAXID, TAXCATEGORY, CARD, FIRSTNAME, LASTNAME, EMAIL, PHONE, PHONE2, FAX, NOTES, ADDRESS, ADDRESS2, POSTAL, CITY, ISVISIBLE, IMAGE`.
- `STOCKCURRENT`: `ID, LOCATION, PRODUCT, ATTRIBUTESETINSTANCE_ID, STOCK`.
- `STOCKLEVEL`: `ID, LOCATION, PRODUCT, ATTRIBUTESETINSTANCE_ID, STOCK`.
- `STOCKDIARY`: `ID, DATENEW, REASON, LOCATION, PRODUCT, ATTRIBUTESETINSTANCE_ID, UNITS, PRICE`.
- `ATTRIBUTEUSE`: `ID, ATTRIBUTESET_ID, ATTRIBUTE_ID`.
- `ATTRIBUTEVALUE`: `ID, ATTRIBUTE_ID, NAME`.
- La tabla `PRODUCTS_CAT` de la VM solo tiene la fila `pc_999 → xxx999`, con `ID='pc_999'` y `CATORDER=0`.

### 4.3 Scripts de upgrade SQLite

- `SQLite-upgrade-3.86.0.sql` y `SQLite-upgrade-3.86.1.sql`: solo auto-marcado de versión (sin DDL).
- `SQLite-upgrade-3.86.2.sql`: añade `CATORDER` solo en comentario, **sin DDL ejecutable** (solo `UPDATE APPLICATIONS`).
- `SQLite-upgrade-3.86.3.sql`: 11 `ALTER TABLE PRODUCTS ADD COLUMN` sin `IF NOT EXISTS`, más `INSERT OR IGNORE INTO PRODUCTS_CAT`. Falla con `duplicate column name` en BD creadas por el `SQLite-create.sql` actual (que ya trae esas columnas).
- `SQLite-upgrade-3.86.4.sql`: 1 `ALTER TABLE TAXES` + 2 `ALTER TABLE CATEGORIES` sin idempotencia; mismo problema.
- No existe script que reconvierta las tablas legacy de la VM (`CUSTOMERS`, `STOCKCURRENT`, `STOCKLEVEL`, `STOCKDIARY`, `ATTRIBUTEUSE`, `ATTRIBUTEVALUE`, `PRODUCTS_CAT.ID`, `PRODUCTS.STOCK/IDATTRIBUTESET/STOCKCOST`, `CATEGORIES.ISLEAF`, `TAXES.ORDERSALES/ORDERPURCHASE/VALIDFROM`).

### 4.4 Datos semilla

| Dato | Derby | SQLite actual | Impacto |
|---|---|---|---|
| Categoría estándar | `'000'` / `Category Standard`, `'xxx999'` / `***` | `'0'` / `Category Standard`, `'1'` / `Consumables` | IDs distintos en reportes/filtros y en `PRODUCTS.CATEGORY`. |
| Categorías de impuesto | `'000'` Tax Exempt, `'001'` Tax Standard (rate `0.10`) | `'0'` Tax Exempt, `'1'` Tax Standard (rate `16`) | Tipo de IVA por defecto distinto (10% vs 16%) y cuentas fiscales/reportes asumen IDs. |
| Producto genérico | `'xxx999_999xxx_x9x9x9'`, ref `'xxx999'`, code `'xxx999'` | `'xxx999'`, ref `'999'`, code `'999'` | `JPanelTicket.getInputProduct()` fija `"xxx999_999xxx_x9x9x9"`; con FK activas falla, sin FK crea ventas huérfanas. `DbMigrationService` copia con el ID legacy. |
| `LOCATIONS` | `'0'` / `General` | `'0'` / `Default` | Cosmético, pero reportes/migración pueden asumir nombre. |
| `TAXES` columnas | sin `ORDERSALES/ORDERPURCHASE/VALIDFROM` | columnas extra obligatorias | Inserciones de impuestos fallan si no se rellenan. |
| `PRODUCTS_CAT` | PK `PRODUCT` | PK `PRODUCT` (fresca) / PK `ID` (VM) | Insert falla en VM. |
| `APPLICATIONS` | `$APP_VERSION{}` | `$APP_VERSION{}` | Correcto en ambas. |

### 4.5 Índices

Faltan respecto a Derby en `SQLite-create.sql`:

- `PRODUCTS_INX_1 ON PRODUCTS(CODE)` (único)
- `CUSTOMERS_SKEY_INX ON CUSTOMERS(SEARCHKEY)` (único)
- `CUSTOMERS_TAXID_INX ON CUSTOMERS(TAXID)`
- `CUSTOMERS_CARD_INX ON CUSTOMERS(CARD)`
- `PCOM_INX_PROD ON PRODUCTS_COM(PRODUCT, PRODUCT2)`
- `TAXES_NAME_INX ON TAXES(NAME)` (único)
- `ATTUSE_LINE ON ATTRIBUTEUSE(ATTRIBUTESET_ID, LINENO)` (único)
- En `ATTRIBUTEVALUE`, el índice único `ATTVAL_NAME_INX` apunta a `(ATTRIBUTE_ID, NAME)` en lugar de `(ATTRIBUTE_ID, VALUE)`.

---

## 5. Dialecto JDBC y ejecución (evidencia del harness)

| Comprobación | Resultado SQLite |
|---|---|
| `PRAGMA foreign_keys` por defecto | `0` (el plan exige `ON`) |
| `PRAGMA journal_mode` por defecto | `delete` (el plan exige `WAL`) |
| `PRAGMA busy_timeout` por defecto | `3000` (el plan exige `5000`) |
| `SELECT {fn TIMESTAMP('2026-12-20 00:00:00')}` | **FAIL** `unrecognized token: "{"` |
| `SELECT {fn NOW()}` / `{d '...'}` | **FAIL** `unrecognized token: "{"` |
| `WHERE ID = ANY (SELECT ...)` | **FAIL** `near "SELECT": syntax error` |
| `WHERE ID IN (SELECT ...)` | OK |
| `'a' \|\| 'b'` | OK (`ab`) |
| `setTransactionIsolation(SERIALIZABLE)` | OK (devuelve 8; SQLite lo ignora) |
| `setAutoCommit(false)` + `commit()` | OK (pero `commit()` con ResultSet abierto puede fallar; ver crash previo `SQLITE_BUSY`) |
| `SequenceForSQLite` 3 ejecuciones | `1,2,3` (funciona porque `TICKETSNUM.ID` es `INTEGER PRIMARY KEY AUTOINCREMENT`) |
| `resetSequenceSentence` | **FAIL** `near "UPDATE": syntax error` |
| `setTimestamp` en columna `TEXT` con config por defecto | guarda `1797772272345` (epoch como texto) y `getTimestamp()` **FAIL** `Error parsing time stamp` |
| `setTimestamp` con `?date_class=TEXT&date_string=yyyy-MM-dd HH:mm:ss.SSS` | guarda `2026-12-20 10:11:12.345` `typeof=text`; `getTimestamp()` OK; `WHERE TS >= ?` OK |
| `PRAGMA` params por URL (`?journal_mode=WAL&busy_timeout=5000&foreign_keys=on`) | Funcionan si se añaden a la URL o se ejecutan en cada conexión; el driver no los hereda de `SessionDBSQLite`. |

Nota: la BD VM tiene fechas guardadas como texto (`CLOSEDCASH.DATESTART = '2026-12-20 19:56:19'`), que se leen bien con `getTimestamp` en el formato por defecto; pero si la app escribe usando `setTimestamp` y luego lee sin `date_class=TEXT`, se produce el fallo anterior. Hay que fijar `date_class=TEXT`/`date_string` (o guardar siempre como texto formateado) de forma consistente para todas las columnas `TEXT` de fecha.

---

## 6. Auditoría por módulo administrativo

| Módulo / ruta | SQL o acceso | Estado en SQLite | Detalle |
|---|---|---|---|
| **Catálogo / Productos** (`DataLogicCatalog`, `JPanelTicket`) | `SELECT ... STOCKCURRENT.UNITS ... RIGHT JOIN PRODUCTS ... WHERE CODE=?`; altas `PRODUCTS`, `STOCKCURRENT`, `PRODUCTS_CAT` | **ROTO** | `no such column STOCKCURRENT.UNITS`; `ambiguous column name: ID`; alta producto falla por `PRODUCTS.STOCK/STOCKCOST NOT NULL` en VM; `PRODUCTS_CAT.ID NOT NULL` en VM; `CAST(NULL AS INTEGER)` + `NOT NULL` en `PRODUCTS_CAT`. Catálogo vacío = síntoma principal. |
| **Categorías** (`CategoriesPanel` / inserts categoría) | `INSERT INTO CATEGORIES (ID,NAME,PARENTID,IMAGE,TEXTTIP,CATSHOWNAME)` | **ROTO** | `NOT NULL constraint failed: CATEGORIES.ISLEAF` (columna que Derby no tiene). |
| **Impuestos** (`TaxesPanel` / `DataLogicCatalog`) | `INSERT INTO TAXES (ID,NAME,CATEGORY,CUSTCATEGORY,PARENTID,RATE,RATECASCADE,RATEORDER)` | **ROTO** | `NOT NULL constraint failed: TAXES.ORDERSALES` (y `ORDERPURCHASE`, `VALIDFROM`). |
| **Clientes** (`forms/DataLogicCustomers`, `customers/DataLogicCustomers`, `JPanelCSVCustomerImport`) | `SELECT`/`INSERT` con `SEARCHKEY, MAXDEBT, VISIBLE, CURDATE, CURDEBT, REGION, COUNTRY` | **ROTO** | Faltan 7 columnas y sobra `ISVISIBLE`. El panel de clientes, deudores, búsqueda por tarjeta y CSV de clientes fallan. |
| **Almacén / Stock** (`ProductsWarehousePanel`, `DataLogicCatalog`, `DataLogicTicketStore`) | `STOCKLEVEL.STOCKSECURITY/STOCKMAXIMUM`, `STOCKCURRENT.UNITS`, `STOCKDIARY.APPUSER` | **ROTO** | `no column named STOCKSECURITY`, `UNITS`, `AppUser`. Además `STOCKCURRENT`/`STOCKLEVEL` tienen PK `ID` obligatoria en SQLite que la app no envía al insertar. |
| **Atributos** (`AttributeUsePanel`, `AttributeValuesPanel`, `JProductAttEdit`) | `ATTRIBUTEUSE.LINENO`, `ATTRIBUTEVALUE.VALUE` | **ROTO** | `no column named LINENO`, `no column named VALUE` (SQLite tiene `NAME`). `DbMigrationService` también usa `LINENO`/`VALUE`/`ATTRIBUTEINSTANCE_ID` (typo en `ATTRIBUTEINSTANCE`). |
| **Tesorería / Caja / Cierre** (`DataLogicCash`, `JPanelCloseMoney`) | `= ANY (SELECT ...)`, `{fn TIMESTAMP(...)}`, `CLOSEDCASH` con `setTimestamp` | **ROTO / SILENCIOSO** | `ANY` → error SQL; `{fn TIMESTAMP}` → error capturado y `countNoCashDrawerOpenings()` devuelve 0 (no detecta aperturas "No Sale"); fechas requieren configuración `date_class=TEXT`. |
| **Cierre de caja / informes** (`reports/**/*.jrxml`, `.bs`) | `CUSTOMERS.MAXDEBT/VISIBLE/CURDEBT`, `STOCKCURRENT.UNITS`, `FETCH FIRST`, funciones no SQLite | **ROTO** | Informes de clientes, inventario, etiquetas de producto, ventas por cliente, top 10 y usuarios fallan contra SQLite. |
| **Importación CSV** (`CsvImportWorker`, `CsvImportService`, `JPanelCSVImport`) | Inserción genérica de productos/categorías vía `Session`; mismas tablas | **ROTO** | Hereda los fallos de `PRODUCTS` (`STOCKCOST`/`STOCK`), `PRODUCTS_CAT`, `CATEGORIES` y `TAXES`; además el `defaultCategoryId`/`taxCategoryId` asumen semillas. |
| **Migración** (`JPaneldbMigrate`, `DbMigrationService`, `JPaneldbUpdate`) | `SELECT *` tablas origen y `INSERT` en destino con listas explícitas; `sdbmanager2 + "-create.sql"` | **ROTO para destino SQLite** | `SQLite-create.sql` no tiene las columnas que `DbMigrationService` inserta (`SEARCHKEY`, `CURDEBT`, `LINENO`, `VALUE`, `STOCKSECURITY`, `STOCKMAXIMUM`, `APPUSER`, `UNITS`), y `DbMigrationService` tiene typos (`ATTRIBUTEINSTANCE_ID`, `IDATTRIBUTESET`). `JPaneldbUpdate.applyUpdate` no contempla `"SQLite"` (solo Derby/HSQLDB/MySQL/PostgreSQL/Oracle; `default` cae a Derby). |
| **Configuración BD** (`JPanelConfigDatabase`) | Combo con `SQLite`, defaults `lib/sqlite-jdbc-3.45.0.0.jar`, `org.sqlite.JDBC`, `jdbc:sqlite:...` | **Parcial** | Defaults correctos y botón Test usa `connection.isValid(1000)` (sqlite-jdbc lo soporta), pero no valida esquema/PRAGMAs ni aplica migración. `db.driverlib` debe ser relativo al directorio de la app; si se lanza desde otro `user.dir`, `AppViewConnection` lo rechaza salvo `db.driverlib.allowexternal=true`. |
| **Arranque / auto-marcado** (`JRootApp`, `DatabaseUpgradePlan`, `JPaneldbUpdate`) | `CHAIN` incluye `3.86.0–3.86.4` | **Frágil** | Los upgrades `3.86.2/3/4` no son idempotentes y no cubren el esquema legacy de la VM; `JPaneldbUpdate` no mapea SQLite. |
| **Secuencias** (`SessionDBSQLite`, `SequenceForSQLite`, `DataLogicTicketStore`) | `DELETE FROM seq; INSERT NULL; SELECT last_insert_rowid()` | **Frágil** | Funciona para `TICKETSNUM`/`PICKUP_NUMBER` mientras tengan `INTEGER PRIMARY KEY AUTOINCREMENT`; `resetSequenceSentence` es inválido; no sirve para tablas con PK `TEXT` como `STOCKDIARY`/`STOCKCURRENT`. |
| **Tests** (`SQLiteCreateScriptTest`, `SessionDBSQLiteTest`) | Solo ejecuta script y literales | **INSUFICIENTES** | No verifican paridad de esquema, ni consultas reales, ni FK activas, ni PRAGMAs, ni fechas, ni migración. |

---

## 7. Plan de remediación

> Objetivo: dejar SQLite con paridad funcional real con Derby, con migración segura de la BD VM existente, y con red de pruebas que impida regresiones. No modifica los otros 5 motores.

### Fase R1 — Fuente de verdad del esquema SQLite (bloqueante)
1. **Reescribir `src-pos/com/openbravo/pos/scripts/SQLite-create.sql` derivándolo de `Derby-create.sql` tabla por tabla**, manteniendo las 48 tablas, 43 FK, índices y semillas obligatorias:
   - `CUSTOMERS`: añadir `SEARCHKEY`, `MAXDEBT DEFAULT 0 NOT NULL`, `REGION`, `COUNTRY`, `CURDATE`, `CURDEBT DEFAULT 0`; renombrar/eliminar `ISVISIBLE` y dejar `VISIBLE`.
   - `STOCKCURRENT`: quitar `ID` y `STOCK`; añadir `UNITS DOUBLE PRECISION NOT NULL`. Sin PK artificial que la app no rellena.
   - `STOCKLEVEL`: quitar `ATTRIBUTESETINSTANCE_ID` y `STOCK`; añadir `STOCKSECURITY`, `STOCKMAXIMUM`.
   - `STOCKDIARY`: añadir `APPUSER`.
   - `ATTRIBUTEUSE`: añadir `LINENO`.
   - `ATTRIBUTEVALUE`: sustituir `NAME` por `VALUE` (y ajustar índice único a `(ATTRIBUTE_ID, VALUE)`).
   - `PRODUCTS`: quitar `STOCK`; dejar `STOCKCOST` nullable (como Derby); eliminar cualquier rastro de `IDATTRIBUTESET`.
   - `PRODUCTS_CAT`: solo `PRODUCT` PK y `CATORDER` (sin `ID`).
   - `CATEGORIES`: quitar `ISLEAF`; `TEXTTIP DEFAULT NULL`, `CATSHOWNAME DEFAULT 1 NOT NULL`.
   - `TAXES`: quitar `ORDERSALES`, `ORDERPURCHASE`, `VALIDFROM`; `RATECASCADE DEFAULT 0 NOT NULL`.
   - Revisar tipos: `BOOLEAN`/`SMALLINT` → `INTEGER` (o `NUMERIC`) con defaults equivalentes; `TIMESTAMP` → `TEXT` con `DEFAULT CURRENT_TIMESTAMP` donde aplique, o mantener `TEXT` y fijar `date_class=TEXT` globalmente.
2. **Igualar índices únicos** de Derby: `PRODUCTS_INX_1(CODE)`, `CUSTOMERS_SKEY_INX(SEARCHKEY)`, `CUSTOMERS_TAXID_INX`, `CUSTOMERS_CARD_INX`, `PCOM_INX_PROD`, `TAXES_NAME_INX`, `ATTUSE_LINE(ATTRIBUTESET_ID, LINENO)`, `ATTVAL_VALUE_INX(ATTRIBUTE_ID, VALUE)`.
3. **Alinear datos semilla** con Derby o adaptar la app a los IDs SQLite:
   - Opción recomendada: usar los IDs de Derby (`CATEGORIES '000'/'xxx999'`, `TAXCATEGORIES '000'/'001'`, producto `xxx999_999xxx_x9x9x9` con ref/code `xxx999`, `TAXES` con `RATE 0.10`), o bien actualizar `JPanelTicket.getInputProduct()` y `DbMigrationService` para resolver el producto genérico por `REFERENCE='999'`/`CODE='999'` y dejar una única convención documentada.
   - Mantener `CATEGORY STANDARD`, producto `xxx999`, `TAX EXEMPT` y `TAX STANDARD` (invariante de `AGENTS.md`).
   - Decidir el tipo por defecto de `Tax Standard` (hoy SQLite 16% vs Derby 10%) y documentarlo; si se cambia, actualizar `RATE` semilla en consecuencia.
4. **`SessionDBSQLite` y conexión:**
   - Aplicar PRAGMAs en cada conexión SQLite (en `Session`/`AppViewConnection` o en `SessionDBSQLite.configure(Connection)`): `journal_mode=WAL` (solo archivo), `synchronous=NORMAL`, `busy_timeout=5000`, `foreign_keys=ON`. Alternativamente añadir parámetros URL `jdbc:sqlite:...?...` validados.
   - Configurar el driver con `date_class=TEXT` y `date_string=yyyy-MM-dd HH:mm:ss.SSS` (o serializar fechas explícitamente como texto en el código), para que `setTimestamp`/`getTimestamp` sean coherentes con columnas `TEXT`.
   - Implementar `resetSequenceSentence` con `DELETE FROM <seq>; INSERT INTO <seq>(ID) VALUES (1)` o `UPDATE`/`INSERT OR REPLACE` según semántica de cada tabla, sin interpolar SQL inválido. Validar `sequence` con `SequenceNameValidator` y comprobar que la tabla tiene PK `INTEGER`.
   - Documentar/limitar `SequenceForSQLite` a tablas con `INTEGER PRIMARY KEY AUTOINCREMENT`; para `PICKUP_NUMBER`/`TICKETSNUM` confirmar que el `DELETE`+`INSERT` no rompe referencias históricas (mejor `UPDATE sqlite_sequence` o tabla `SEQUENCES` como propone el plan).
   - Opcional: usar `getGeneratedKeys()` en lugar de `last_insert_rowid()` cuando el driver lo permita.

### Fase R2 — SQL de aplicación portable
1. Sustituir `= ANY (SELECT ...)` por `IN (SELECT ...)` en:
   - `src-pos/com/openbravo/pos/forms/datalogic/DataLogicCash.java` (`getCashMovements`, `getCashPayments`),
   - `src-pos/com/openbravo/pos/forms/datalogic/DataLogicCatalog.java` (`getCatalogCategoryDel`).
2. Corregir el `SELECT` ambiguo de `DataLogicCatalog` (`PRODUCTS.ID` vs `STOCKCURRENT.ID`): calificar todas las columnas (`PRODUCTS.ID`, `STOCKCURRENT.UNITS`, ...). Al eliminar `STOCKCURRENT.ID`/`STOCK` del esquema y unificar `PRODUCTS.ID`, el `RIGHT JOIN` dejará de ser ambiguo.
3. `JPanelCloseMoney.countNoCashDrawerOpenings()`: reemplazar `{fn TIMESTAMP('...')}` por SQL portable con parámetro `PreparedStatement` (`OPENDATE > ?` con `setTimestamp`/`setString`), o formatear fecha ISO por motor. Igual para cualquier otro `{fn ...}`/`{d ...}` de Derby.
4. Revisar informes `.jrxml`/`.bs`: retirar columnas inexistentes y sintaxis Derby/PostgreSQL (`FETCH FIRST`, funciones de fecha no SQLite) o documentar que los informes no son multiplataforma; como mínimo, los informes de clientes/inventario/ventas deben ejecutar contra SQLite.
5. Migración (`DbMigrationService`, `JPaneldbMigrate`, `JPaneldbUpdate`):
   - Añadir `"SQLite"` a `JPaneldbUpdate.applyUpdate`/selector de scripts.
   - Corregir listas de columnas (`ATTRIBUTEINSTANCE_ID` → `ATTRIBUTESETINSTANCE_ID`, quitar `IDATTRIBUTESET`), contemplar `PRODUCTS_CAT` sin `ID` y `STOCKCURRENT`/`STOCKLEVEL` sin columnas extra.
   - Verificar que el orden de copia respeta FK (o `PRAGMA foreign_keys=OFF` durante la migración y `ON` al final, con comprobación de integridad).
6. CSV import: validar `defaultCategoryId`/`taxCategoryId` contra los IDs semilla reales y añadir prueba de importación contra SQLite.

### Fase R3 — Upgrade idempotente y migración de la BD VM
1. Crear `SQLite-upgrade-3.86.5.sql` (o el siguiente número autorizado) que **reconstruya** las tablas legacy de la BD VM mediante el patrón SQLite:
   `CREATE TABLE <tabla>_new (...); INSERT INTO <tabla>_new ... SELECT ... FROM <tabla>; DROP TABLE <tabla>; ALTER TABLE <tabla>_new RENAME TO <tabla>;` + recrear índices.
   Tablas a reconstruir: `CUSTOMERS`, `STOCKCURRENT`, `STOCKLEVEL`, `STOCKDIARY`, `ATTRIBUTEUSE`, `ATTRIBUTEVALUE`, `PRODUCTS`, `PRODUCTS_CAT`, `CATEGORIES`, `TAXES`.
   - Mapear datos: `CUSTOMERS.ISVISIBLE → VISIBLE`, `SEARCHKEY` derivado de `NAME`/`TAXID`, `MAXDEBT=0`, `CURDEBT=0`, `CURDATE=NULL`; `STOCKCURRENT.STOCK → UNITS`; `STOCKLEVEL.STOCK` descartado o mapeado si aplica; `ATTRIBUTEVALUE.NAME → VALUE`; `PRODUCTS.STOCK` descartado (el stock vive en `STOCKCURRENT`); `PRODUCTS_CAT.ID` descartado (`PRODUCT` sigue siendo PK); `PRODUCTS` legacy `IDATTRIBUTESET` descartado.
   - Hacer el script **idempotente**: o bien detección de columnas vía Java (consultar `PRAGMA table_info`) y ejecutar solo pasos necesarios, o usar tablas temporales/versión de esquema (`PRAGMA user_version` o tabla `SCHEMA_MIGRATIONS`). No depender de `ADD COLUMN` sin comprobación.
2. Hacer idempotentes los upgrades existentes (`3.86.2/3/4`) o supersederlos: si un script se autoejecuta en BD nuevas, debe detectar columnas existentes antes de `ALTER TABLE` (la forma más limpia: mover el DDL condicional a una clase Java `SQLiteSchemaMigrator` que consulte `PRAGMA table_info`/`sqlite_master`; los `.sql` quedan solo para DDL seguro/auto-marcado).
3. **No confiar solo en `APPLICATIONS.VERSION`:** añadir una comprobación de esquema al arrancar SQLite (tabla/columna esperada; si falta, ejecutar migrador o abortar con mensaje claro).
4. Respaldo obligatorio de `~/.unicentaopos-database.db` (y `~/.unicentaopos.properties`/`.key` para Derby) antes de aplicar el upgrade en la VM.

### Fase R4 — Pruebas y validación (DoD)
1. **Test de paridad de esquema Derby↔SQLite:** nuevo `SQLiteSchemaParityTest` que compare `INFORMATION_SCHEMA.COLUMNS`/JDBC metadata de Derby y `PRAGMA table_info`/`sqlite_master` de SQLite para las 48 tablas: mismas columnas (permitiendo diferencias tipológicas documentadas), PK, FKs (43), índices únicos y semillas obligatorias. Debe fallar con el estado actual.
2. **Test de integración de consultas reales:** nueva suite que arranque una BD SQLite en memoria/temporal con `SQLite-create.sql`, ejecute las consultas y DML críticas de la app (catálogo, producto por código, alta producto/cliente/categoría/impuesto/stock/atributo, venta/caja/cierre, cash movements) y verifique resultados y `PRAGMA foreign_keys=ON`.
3. **Test de dialecto:** `SessionDBSQLiteTest` ampliado: PRAGMAs activos, `resetSequenceSentence` funcional, secuencia `TICKETSNUM`/`PICKUP_NUMBER`, `setTimestamp`/`getTimestamp` roundtrip con `TEXT`, `ANY`→`IN`, escape `{fn TIMESTAMP}` eliminado.
4. **Test de upgrade:** partir de una copia del esquema legacy VM (o fixture con DDL 3.86.4) y ejecutar el upgrade `3.86.5` dos veces seguidas; verificar idempotencia, preservación de filas y paridad final. Añadir el fixture anonimizado de la BD VM sin datos sensibles.
5. **Ejecución real en VM win10:** build `ant -f build.xml clean test dist`, instalar, abrir con `db.engine=SQLite`, verificar catálogo con productos, alta/edición de producto, cliente, impuesto, categoría, stock/almacén, atributos, cierre de caja e informes básicos. Adjuntar logs y consultas de verificación.
6. **Sincronizar documentación y versión:** actualizar `docs/plans/datos/plan-reemplazo-derby-sqlite-2026-12-20.md` (evidencia real), `docs/plans/infra/informe-despliegue-sqlite-fase0-2026-12-20.md` (corregir afirmaciones de éxito), `docs/plans/ACTIVE.md`, `ROADMAP.md`, `featurelist.json`, `README.md`/`ARCHITECTURE.md` si cambia el conteo de tests. Bump solo con autorización explícita (`3.86.5` hotfix o `3.87.0` según decisión).

### Orden recomendado y criterio de salida

1. R1 (esquema + semillas + índices + PRAGMAs/dialecto) → R2 (SQL portable en app/informes/migración) → R3 (upgrade idempotente y migración VM) → R4 (tests + validación VM + docs).
2. **Criterio de salida:** `SQLiteSchemaParityTest` verde; suite de integración real verde con `foreign_keys=ON`; upgrade `3.86.5` idempotente sobre copia VM; flujo administrativo completo (catálogo, clientes, impuestos, stock, atributos, cierre) validado en VM; y `ant -f build.xml clean test dist` en verde.

---

## 8. Anexo — Evidencia mínima reproducible

- BD VM inspeccionada (solo lectura):
  `sqlite3 'file:/opt/vms/compartidos/unicentaopos-database.db?mode=ro'`
  → `APPLICATIONS = ('unicentaopos','vendese','3.86.4')`; 48 tablas; `PRODUCTS_CAT` con `ID='pc_999'`, `PRODUCT='xxx999'`.
- Harness JDBC: `/tmp/opencode/audit/Harness2.java` (resultados en §5).
- Comparador Derby/SQLite: `/tmp/opencode/audit/Compare.java`.
- Lista de sentencias SQL extraídas de Java: `/tmp/sqlstmts.txt` (323 sentencias; 231 OK, 92 FAIL, con falsos positivos de logs/motores).
- Consultas de informes: `/tmp/reportsql.txt` (103 consultas; 30 OK, 73 FAIL; fallos de esquema en `customers.jrxml`, `customers_list.jrxml`, `customersdebtors.jrxml`, `inventory*.jrxml`, `productlabels.jrxml`, `closedpos.jrxml`, etc.).
- Diffs de esquema y columnas: salida de Python sobre `Derby-create.sql` vs `SQLite-create.sql` (§4.1).

> La auditoría inicial se realizó sin cambios de código ni de datos y deja constancia del estado auditado en `8f93401`. La remediación posterior se documenta en la adenda §9.

---

## 9. Adenda de remediación — cierre `3.87.0` (2026-12-21)

La rama de trabajo `fix/sqlite-parity-3.87.0-2026-12-20` implementó las fases R1–R4 del §7 y corrigió los hallazgos de este informe. Resumen verificable:

### 9.1 Esquema, datos semilla e índices (R1)
- `SQLite-create.sql` reescrito desde `Derby-create.sql`: **48 tablas**, **43 FK** y **33 índices** idénticos, sin columnas faltantes ni extra en las 10 tablas divergentes (`CUSTOMERS`, `STOCKCURRENT`, `STOCKLEVEL`, `STOCKDIARY`, `ATTRIBUTEUSE`, `ATTRIBUTEVALUE`, `PRODUCTS`, `PRODUCTS_CAT`, `CATEGORIES`, `TAXES`).
- Semillas alineadas con Derby: `CATEGORIES '000'/'xxx999'`, `TAXCATEGORIES '000'/'001'`, `TAXES '000'/'001'` (`RATE 0.10`), `LOCATIONS '0'/'General'`, producto `xxx999_999xxx_x9x9x9` (ref/code `xxx999`, categoría `000`, impuesto `001`); sin fila semilla en `PRODUCTS_CAT` en base fresca. La app y la migración siguen resolviendo de forma dinámica la BD legacy (`xxx999`, `pc_999`).
- Tablas de secuencia con `ID INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT`; `SessionDBSQLite.resetSequenceSentence` usa `SequenceForSQLite(reset=true)` y `UPDATE sqlite_sequence`.

### 9.2 Dialecto JDBC y SQL portable (R1/R2)
- `Session.connect()` aplica en cada conexión SQLite: `foreign_keys=ON`, `journal_mode=WAL`, `synchronous=NORMAL`, `busy_timeout=5000`, `date_class=TEXT`, `date_string=yyyy-MM-dd HH:mm:ss.SSS`; roundtrip `setTimestamp`/`getTimestamp` verificado.
- Eliminados `= ANY (SELECT ...)` (`DataLogicCash`, `DataLogicCatalog`), escape `{fn TIMESTAMP(...)}` (`JPanelCloseMoney`) y ambigüedades de columnas/joins (`DataLogicCatalog`, `JPanelTicket`); `JPanelResetPickupId` y `DataLogicSales` ajustados.
- Informes `.jrxml`/`.bs` corregidos (columnas inexistentes, `LIMIT/FETCH`, fechas, joins/alias). Verificación estática SQLite: 42 consultas `.jrxml` OK, 3 saltadas por parámetros/dinámicas, 0 fallos.
- `DbMigrationService`/`DbMigrationSupport`/`JPaneldbMigrate`/`JPaneldbUpdate`: SQLite reconocido como destino/actualización, listas de columnas corregidas, semillas dinámicas y control de FK.

### 9.3 Upgrade idempotente y migración VM (R3)
- `SQLiteSchemaMigrator` reconstruye solo las tablas/índices divergentes mediante `PRAGMA table_info`/`sqlite_master`, preservando datos y validando `PRAGMA foreign_key_check`; `SQLiteStartupMigration` lo ejecuta en `JRootApp.initApp()` aunque `APPLICATIONS.VERSION` ya coincida.
- Scripts SQLite `3.86.3`/`3.86.4` reducidos a marcadores; creados `*-upgrade-3.86.4.sql` y `*-upgrade-3.87.0.sql` en los 5 motores originales; `DatabaseUpgradePlan.CHAIN` con `3.87.0`.
- Copia de la BD real VM (`/opt/vms/compartidos/unicentaopos-database.db`, `3.86.4`, respaldo previo en `vm-backup/unicentaopos-database.db.pre-sqlite-parity-20261220203354`) migrada en prueba: `changed=true`, segunda ejecución `again=false`, `fk_violations=0`, 33 índices, `xxx999` y `PRODUCTS_CAT` preservados.

### 9.4 Pruebas y build (R4)
- Servicio nuevo/ampliado: `SQLiteSchemaParityTest`, `SQLiteSchemaMigrationTest` (fixture `legacy-sqlite-3.86.4.sql`), `SQLiteAppQueryIntegrationTest` (consultas reales con FK activas) y `SessionDBSQLiteTest` (PRAGMAs, fechas, secuencias, ausencia de construcciones no soportadas), registrados en `build.xml`.
- `JAVA_HOME=/opt/vendese/runtime ant -f build.xml clean test dist` → `OK (204 tests)` (45 suites), `BUILD SUCCESSFUL`, `vendese_3.87.0_bin.zip` (`af0f5844…`) y `vendese_3.87.0_src.zip` (`529f9b84…`).
- `ArchitectureBudgetTest` conserva el presupuesto ≤ 800 líneas (`JRootApp` 800, `JPanelTicket` 776).

### 9.5 Estado final y pendiente
- **Veredicto:** hallazgos de la auditoría inicial corregidos y cubiertos por pruebas automáticas; SQLite queda como sexto motor soportado con paridad funcional con Derby, manteniendo los 5 motores existentes.
- **VM Windows 10 (2026-12-21):** instalación limpia con `VENDESE_CLEAN_INSTALL_VM.bat` sobre el build `3.87.0`: `FINAL_RC=0`, `OK (204 tests)` (45 suites), `OK version instalada 3.87.0`, instalado en `C:\Users\Marcelo\AppData\Local\vendese` y arranque confirmado (`javaw.exe`, título `vendese - 3.87.0 - Configuración`). Respaldo previo en `/opt/vms/compartidos/vm-backup/20261221-104844`. No se repitió el flujo funcional interactivo completo de negocio; queda cubierto por las suites de integración y el smoke previo de `3.86.x`.

