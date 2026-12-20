# PLAN-REEMPLAZO-DERBY-SQLITE — Reemplazo de Derby Embebida por SQLite

- **ID:** `PLAN-REEMPLAZO-DERBY-SQLITE`
- **Dominio:** `datos`
- **Estado:** `aprobado` (aprobado el 2026-12-20; arranque de Fase 0 inmediato)
- **Versión objetivo:** `3.87.0` (nueva línea de feature; desplaza a `3.88.0` OmniFlow y `3.89.0` apertura de caja una posición, y a `3.90.0` SaaS/PostgreSQL diferido)
- **Fecha:** `2026-12-20` (aprobado: `2026-12-20`)
- **Plan de origen:** decisión de usuario el 2026-12-20 (priorizar SQLite sobre SaaS/PostgreSQL)

## 1. Objetivo y alcance

Reemplazar Apache Derby Embebida por SQLite como motor de base de datos por defecto en instalaciones nuevas y monocompañía, manteniendo la compatibilidad de lectura con bases Derby existentes (migración opcional). El objetivo es reducir la huella de dependencias, eliminar el classpath de RXTX/derby del instalador portable y simplificar el despliegue en terminal única.

**Dentro de alcance:**
- Driver JDBC SQLite (`org.sqlite.JDBC`, versión moderna) empaquetado en `lib/`
- Nueva clase `SessionDBSQLite` en `src-data/com/openbravo/data/loader/` siguiendo el patrón de las otras `SessionDB*`
- Script `SQLite-create.sql` con las mismas tablas, FK, índices y datos semilla obligatorios (`CATEGORY STANDARD`, producto `xxx999`, impuestos `TAX EXEMPT`/`TAX STANDARD`)
- Scripts `SQLite-upgrade-<versión>.sql` para migración de versión de aplicación
- Soporte en `AppViewConnection` y `JRootApp` para seleccionar SQLite como motor
- Opción en el wizard `JPanelConfigDatabase` para elegir SQLite
- Tests de integración contra SQLite efímero registrados en `build.xml`
- Documentación de migración Derby → SQLite (export/import de datos, no conversión in-place de archivos Derby)

**Fuera de alcance:**
- Conversión binaria in-place de archivos `.db` de Derby a SQLite (se migra por export/import de datos)
- Eliminación de los 5 motores existentes (Derby, MySQL, PostgreSQL, Oracle, HSQLDB se mantienen como invariante de `AGENTS.md`)
- Cambio de `APP_ID`, paquetes `com.openbravo.*`, formato `crypt:` ni `KEY_SALT`
- Subida de `source/target` por encima de 7

## 2. Archivos / módulos afectados (estimados)

- `lib/sqlite-jdbc-<version>.jar` (nueva dependencia)
- `src-data/com/openbravo/data/loader/SessionDBSQLite.java` (nueva)
- `src-data/com/openbravo/data/loader/AppViewConnection.java` (modificación: soporte a driver/URL SQLite)
- `src-pos/com/openbravo/pos/forms/JRootApp.java` (modificación: detección/arranque con SQLite)
- `src-pos/com/openbravo/pos/config/JPanelConfigDatabase.java` (modificación: agregar SQLite al combo de motores)
- `src-pos/com/openbravo/pos/scripts/SQLite-create.sql` (nuevo)
- `src-pos/com/openbravo/pos/scripts/SQLite-upgrade-3.86.0.sql` y siguientes (nuevos)
- `test/com/openbravo/data/loader/SessionDBSQLiteTest.java` (nuevo, registrado en `build.xml`)
- `test/com/openbravo/data/loader/SQLiteCreateScriptTest.java` (nuevo, ejecuta DDL en SQLite en memoria)
- `docs/` (guía de migración Derby → SQLite)

## 3. Fase 0 — Driver SQLite y `SessionDBSQLite` (en curso)

1. Agregar driver SQLite JDBC (`sqlite-jdbc-<version>.jar`) a `lib/`.
2. Actualizar `start.sh` y `start.bat` para incluir el JAR de SQLite en el classpath.
3. Crear `SessionDBSQLite.java` en `src-data/com/openbravo/data/loader/` siguiendo el patrón de las otras `SessionDB*`:
   - Conexión con driver `org.sqlite.JDBC`
   - PRAGMAs al abrir: `journal_mode=WAL`, `synchronous=NORMAL`, `busy_timeout=5000`, `foreign_keys=ON`
   - Soporte para `LAST_INSERT_ROWID()` como equivalente de identidad autogenerada
   - Manejo de secuencias mediante tabla interna `SEQUENCES` (SQLite no tiene secuencias nativas)
   - `resetSequenceSentence` adaptado a SQLite
4. Crear `SQLite-create.sql` con las mismas tablas, FK, índices y datos semilla obligatorios.
5. Registrar `SessionDBSQLiteTest` y `SQLiteCreateScriptTest` en `build.xml`.
6. Ejecutar `ant -f build.xml clean test dist` y validar tests verdes.

## 4. Criterios de aceptación (DoD propio de `3.87.0`)

- [ ] Driver SQLite empaquetado en `lib/` y conexión real probada desde JDK 8 y JDK 17.
- [ ] `SessionDBSQLite` implementada y testeada (conexión, secuencias, reset).
- [ ] `SQLite-create.sql` ejecuta en memoria sin errores y tiene las 43 FK y datos semilla.
- [ ] Wizard de configuración permite seleccionar SQLite y probar la conexión.
- [ ] Instalación limpia con SQLite embebida arranca el POS y permite venta/cierre básico.
- [ ] `ant -f build.xml clean test dist` en verde con los tests de SQLite registrados.
- [ ] Documentación de migración Derby → SQLite publicada.
- [ ] Bump a `3.87.0` solo con autorización explícita de release.

## 5. Riesgos y mitigación

| Riesgo | Probabilidad | Mitigación |
|---|---|---|
| Diferencias de SQL dialecto (Derby vs SQLite) en secuencias y FK | Media | Probar `SQLite-create.sql` contra SQLite real antes de cerrar |
| Regresión del modo Derby embebido (instalaciones actuales) | Media | Derby se mantiene como motor soportado; SQLite es adicional, no sustituto forzado |
| Falta de driver SQLite en `lib/` y classpath en scripts de arranque | Baja | Verificar `start.sh`/`start.bat` incluyen el JAR |
| Tipo de datos `DECIMAL`/`NUMERIC` y fechas en SQLite | Baja | Validar mapeo en `SessionDBSQLite` y formularios |

## 6. Evidencia

- 2026-12-20: plan creado en estado `propuesto` a partir de la decisión de usuario de priorizar SQLite sobre SaaS/PostgreSQL.
- 2026-12-20: plan aprobado; Fase 0 iniciada (driver SQLite + `SessionDBSQLite`). Sin código ni driver SQLite en el repo todavía.
