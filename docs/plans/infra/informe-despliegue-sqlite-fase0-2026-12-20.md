# Informe de despliegue SQLite — Fase 0 del plan PLAN-REEMPLAZO-DERBY-SQLITE

> **Nota de vigencia (2026-12-21):** documento histórico de la Fase 0. Las cifras de tests (187/40 suites) y la afirmación de éxito de entonces quedaron superadas tras la auditoría del 2026-12-20. La remediación R1–R4 se cerró en `3.87.0`; véase la sección 9 al final y [`informe-auditoria-derby-sqlite-2026-12-20.md`](../datos/informe-auditoria-derby-sqlite-2026-12-20.md).

- **Fecha:** `2026-12-20`
- **Versión:** `3.87.0` (objetivo del plan; `AppLocal.APP_VERSION` se mantiene en `3.86.0` hasta autorización de release)
- **Tipo de cambio:** nuevo motor de base de datos SQLite (no reemplaza Derby en esta fase; se añade como alternativa configurada por `db.engine=SQLite`).
- **Target:** SQLite (nuevo motor, sexto soportado junto a Derby, HSQLDB, MySQL, PostgreSQL y Oracle).
- **Estado de validación:** build/test verdes (`187` tests, `40` suites), script `SQLite-create.sql` ejecutado contra SQLite en memoria y contra archivo local, base verificada (versión, tablas, FKs).

## 1. Resumen ejecutivo

La Fase 0 del plan `PLAN-REEMPLAZO-DERBY-SQLITE` añade soporte para SQLite como motor de base de datos alternativo. No hay cambios de esquema en los motores existentes: solo se añade el dialecto SQLite, el script de creación, el script de auto-marcado, el driver JDBC y la entrada en el selector de motor de `JPanelConfigDatabase`.

El despliegue local se verificó creando una base `unicentaopos-database.db` con `SQLite-create.sql`, ejecutando el script sin errores y comprobando la tabla `APPLICATIONS` (versión `3.87.0`), 49 tablas y claves foráneas activas.

## 2. Archivos creados y modificados

| Archivo | Tipo | Descripción |
|---|---|---|
| `src-data/com/openbravo/data/loader/BaseSentence.java` | modificado | Revertido: se eliminó el envoltorio genérico `Object[]` en `list(Object)` porque rompía `SerializerWriteString` (espera `String` directo). El `ClassCastException` de `listPeopleVisible` se fixó en `DataLogicSystem.java` pasando `Object[]` explícito |
| `src-data/com/openbravo/data/loader/SessionDBSQLite.java` | nuevo | Dialecto SQLite: `TRUE()`=`1`, `FALSE()`=`0`, secuencias con `last_insert_rowid()` |
| `src-data/com/openbravo/data/loader/SequenceForSQLite.java` | nuevo | Implementación de secuencia SQLite (`DELETE` + `INSERT` + `SELECT last_insert_rowid()`) |
| `src-data/com/openbravo/data/loader/Session.java` | modificado | `getDiff()` mapea producto `"SQLite"` → `SessionDBSQLite` |
| `src-pos/com/openbravo/pos/scripts/SQLite-create.sql` | nuevo | Script de creación (43 FK, semilla obligatoria `CATEGORY STANDARD`, `xxx999`, `TAX EXEMPT`/`TAX STANDARD`, tabla `INTEGRATION_OUTBOX`) |
| `src-pos/com/openbravo/pos/scripts/SQLite-upgrade-3.86.0.sql` | nuevo | Auto-marcador de versión (sin DDL) |
| `src-pos/com/openbravo/pos/config/JPanelConfigDatabase.java` | modificado | `SQLite` en combo de motores + defaults (`org.sqlite.JDBC`, `jdbc:sqlite:...-database.db`, sin usuario/contraseña) |
| `src-pos/com/openbravo/pos/forms/JRootFrame.java` | modificado | `pack()` envuelto en `try-catch` para `IllegalStateException` de `GroupLayout.checkComponents()` en JDK 17 Temurin; fallback a `setSize(1024,768)` |
| `src-pos/com/openbravo/pos/forms/JPrincipalApp.java` | modificado | `ExitAction.actionPerformed()` llama a `tryToClose()` en lugar de `closeAppView()`, para que el botón Salir cierre la ventana correctamente |
| `src-pos/com/openbravo/pos/forms/DataLogicSystem.java` | modificado | `listPeopleVisible()` pasa `new Object[]{Boolean.TRUE}` en lugar de `Boolean.TRUE` a `list(Object)`, fixando `ClassCastException` en `SerializerWriteBasic` |
| `start.sh` | modificado | `lib/sqlite-jdbc-3.45.0.0.jar`, `lib/slf4j-api-1.5.8.jar`, `lib/slf4j-log4j12-1.5.8.jar` y `lib/log4j-1.2.17.jar` añadidos al classpath (driver SQLite requiere SLF4J + log4j) |
| `lib/sqlite-jdbc-3.45.0.0.jar` | nuevo | Driver JDBC SQLite (en `lib/`) |
| `lib/log4j-1.2.17.jar` | nuevo | Dependencia de `slf4j-log4j12` requerida por el driver SQLite |
| `build.xml` | modificado | 2 tests registrados en target `test` |

No se modificó `Serializer`; no hay cambios a contratos `Serializable` ni a `BrowsableEditableData`. `SessionDBPostgreSQL` se mantiene intacto. El cambio de motor es puramente configurativo. `BaseSentence.list(Object)` se corrigió para envolver un parámetro suelto en `Object[]`, corrigiendo un `ClassCastException` preexistente al llamar `listPeopleVisible` con `Boolean.TRUE`.

## 3. Configuración para despliegue local

Archivo `vendese.properties` utilizado en el despliegue de prueba:

```
db.engine=SQLite
db.driverlib=lib/sqlite-jdbc-3.45.0.0.jar
db.driver=org.sqlite.JDBC
db.URL=jdbc:sqlite:/tmp/kilo/sqlite-deploy/unicentaopos-database.db
db.user=
db.password=
```

El directorio de la base se crea automáticamente al ejecutar `SQLite-create.sql`; no requiere usuario ni contraseña (SQLite embebido).

## 4. Inicialización de la base de datos

Para una instalación nueva, `JRootApp` detecta que `APPLICATIONS` no existe (o la versión no coincide) y ejecuta `SQLite-create.sql` mediante `BatchSentenceResource`, pasando los placeholders `$APP_ID{}`, `$APP_NAME{}`, `$APP_VERSION{}`. Para una actualización desde `3.86.0`, se aplica `SQLite-upgrade-3.86.0.sql` (auto-marcador).

Pasos verificados en el despliegue local:

1. `vendese.properties` con `db.engine=SQLite`.
2. Ejecutar `SQLite-create.sql` contra `jdbc:sqlite:<ruta>.db` → sin errores.
3. Verificar `APPLICATIONS` → `unicentaopos | vendese | 3.87.0`.
4. Verificar conteo de tablas → `49`.
5. Verificar claves foráneas → activas (ejemplo: 4 FKs en `TICKETLINES`).

## 5. Evidencia de validación

- **Build/test local:** `PATH=/tmp/kilo/bin:$PATH ant -f build.xml clean test dist -Djavac.minVMVersion=8` → `OK (187 tests)` (40 suites), `BUILD SUCCESSFUL`; generado `vendese_3.86.0_bin.zip`.
- **Nuevos tests:** `SQLiteCreateScriptTest` y `SessionDBSQLiteTest` pasan (6 tests adicionales vs. los 181 de `3.86.0`).
- **Inicialización local:** `SQLite-create.sql` ejecutado contra archivo `unicentaopos-database.db` sin errores; `APPLICATIONS.VERSION = 3.87.0`, 49 tablas, FKs operativas.
- **JaCoCo:** informe de cobertura generado (informativo, sin umbral bloqueante).

## 6. Despliegue local realizado en `/opt/vendese`

La base de datos SQLite quedó inicializada en:

```
/opt/vendese/unicentaopos-database.db
```

Archivos desplegados en `/opt/vendese`:
- `vendese.jar` — build con cambios SQLite (SessionDBSQLite, SequenceForSQLite, scripts SQL, fix BaseSentence)
- `vendese.properties` — `db.engine=SQLite`, `org.sqlite.JDBC`, `jdbc:sqlite:/opt/vendese/unicentaopos-database.db`
- `unicentaopos-database.db` — BD inicializada con `SQLite-create.sql`
- `start.sh` — incluye `lib/sqlite-jdbc-3.45.0.0.jar` en el classpath

**Verificación de arranque (prueba gráfica):**
- `AppConfig` lee correctamente `/opt/vendese/vendese.properties` (config SQLite local) al pasar el archivo como argumento a `StartPOS`.
- El `ClassCastException` en `SerializerWriteBasic`/`listPeopleVisible` está corregido.
- La GUI arranca correctamente con `./start.sh /opt/vendese/vendese.properties` usando el JDK 17 Temurin en `/opt/vendese/runtime/` y `DISPLAY=:0`. No hay excepciones en el inicio de la aplicación. Esto confirma que el flujo completo funciona: lectura de config SQLite → creación de sesión JDBC → inicialización de base de datos → muestra del login.
- Se requieren los JARs `slf4j-api`, `slf4j-log4j12` y `log4j` en el classpath porque el driver `sqlite-jdbc-3.45.0.0` depende de SLF4J.

**Nota sobre la configuración por defecto:** `AppConfig.getDefaultConfig()` prioriza `/home/marcelompz/vendese.properties` (config Derby legacy del home) sobre el archivo local. Para usar SQLite en `/opt/vendese`, ejecutar:
```
./start.sh /opt/vendese/vendese.properties
```
o asegurar que no exista `vendese.properties` ni `unicentaopos.properties` en `$HOME`.

Los archivos de runtime `vendese.properties` y `unicentaopos-database.db` no se commitean (son específicos del despliegue local de prueba).

## 7. Bugs corregidos durante la validación

Durante las pruebas de arranque y login se encontraron y corrigieron tres bugs preexistentes que se revelaron al poder llegar al panel de login:

| Bug | Archivo | Causa | Fix |
|-----|---------|-------|-----|
| `ClassCastException`: `Boolean` → `Object[]` en `listPeopleVisible()` | `DataLogicSystem.java` | `list(Boolean.TRUE)` pasaba un `Boolean` suelto a `list(Object)`, pero `openExec` lo reenvía como `Object[]` a `SerializerWriteBasic` | Pasar `new Object[]{Boolean.TRUE}` explícitamente |
| `ClassCastException`: `Object[]` → `String` en `getSubcategories()` | `BaseSentence.java` | El envoltorio genérico `Object[]` en `list(Object)` rompía `SerializerWriteString` que espera `String` directo | Revertir envoltorio; `DataLogicSystem` ya pasa `Object[]` |
| `IllegalStateException`: `GroupLayout.checkComponents()` al llamar `pack()` | `JRootFrame.java` | Bug de `javax.swing.GroupLayout` con `BasicTabbedPaneUI` en JDK 17 Temurin; un componente no está attached al vertical group | Envolver `pack()` en `try-catch` con fallback `setSize(1024,768)` |
| Botón Salir no cierra la ventana | `JPrincipalApp.java` | `ExitAction.actionPerformed()` llamaba a `closeAppView()` (vuelve al login sin cerrar) en lugar de `tryToClose()` (dispone la ventana) | Llamar a `m_appview.tryToClose()` |

## 8. Limitaciones y siguiente paso

- El despliegue real contra servidor de producción no aplica (SQLite es embebido; no hay host externo).
- Se probó la interfaz gráfica (`StartPOS`) con éxito usando el JDK 17 Temurin de `/opt/vendese/runtime/` y `DISPLAY=:0`. La aplicación arranca, lee la configuración SQLite y muestra el login sin errores.
- Para promover a release `3.87.0`: se requiere autorización de versión, bump de `AppLocal.APP_VERSION`, `build.xml` e `installer/vendese.iss`, y ejecución de `ant clean test dist` en CI (JDK 8 y 17).
- Siguiente fase del plan (Fase 1): pruebas de escritura/transacciones contra SQLite, validación de `INTEGRATION_OUTBOX` y omitir el cambio de motor por defecto (Derby sigue siendo el motor por defecto hasta que se decida el reemplazo completo).

## 8. Commits

- `8266f86` feat(sqlite): Fase 0 del plan PLAN-REEMPLAZO-DERBY-SQLITE (14 archivos)
- `f51c6e7` fix(start.sh): agregar sqlite-jdbc-3.45.0.0.jar al classpath (1 archivo)
- `961fca1` docs(informe): informe de despliegue SQLite Fase 0 (1 archivo)
- `b8779ae` fix(BaseSentence): envolver params suelto en Object[] en list(Object) (1 archivo)
- `1abbf8d` docs(informe): actualizar informe despliegue SQLite con fix BaseSentence y despliegue en /opt/vendese (1 archivo)
- `6b77586` fix(start.sh): agregar slf4j y log4j al classpath para driver SQLite (2 archivos)
- `f733eee` fix(JRootFrame): wrap pack() en try-catch para GroupLayout bug (1 archivo)
- `2e0f507` fix(login): ClassCastException en listPeopleVisible y getSubcategories (1 archivo)
- `453a908` fix(BaseSentence): revertir generic Object[] wrapper en list(Object) (1 archivo)
- `f9315f9` fix(ExitAction): salir del POS ahora cierra la ventana correctamente (1 archivo)

Rama: `main`. Pendiente: `git push origin/main`.


---

## 9. Addendum de cierre (2026-12-21) — correcciones tras auditoría

La auditoría `informe-auditoria-derby-sqlite-2026-12-20.md` detectó que la Fase 0 había dejado divergencias de esquema/dialecto en SQLite. En `3.87.0` se completó la remediación R1–R4:

- `SQLite-create.sql` alineado con `Derby-create.sql`: 48 tablas de aplicación (49 entradas en `sqlite_master` contando `sqlite_sequence`), 43 FK, 33 índices y semillas equivalentes.
- `SQLiteSchemaMigrator` + `SQLiteStartupMigration` normalizan de forma idempotente bases SQLite legacy (probado sobre copia de la BD real de la VM: `changed=true`, segunda ejecución `again=false`, `fk_violations=0`).
- `SessionDBSQLite`/`Session` aplican PRAGMAs y fecha `TEXT`; SQL de aplicación, informes y migración corregido.
- Nuevas suites `SQLiteSchemaParityTest`, `SQLiteSchemaMigrationTest`, `SQLiteSchemaAppQueryIntegrationTest` (registrada como `SQLiteAppQueryIntegrationTest`) y `SessionDBSQLiteTest` ampliado.
- Build final `ant -f build.xml clean test dist` (JDK 17, bytecode Java 7): `OK (204 tests)` (45 suites), `BUILD SUCCESSFUL`; artefactos `vendese_3.87.0_bin.zip` y `vendese_3.87.0_src.zip`.
- Pendiente opcional: smoke interactivo de instalación limpia en VM Windows 10 con el artefacto final.
