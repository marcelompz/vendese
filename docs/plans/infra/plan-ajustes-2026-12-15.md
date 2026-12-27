# Plan de ajustes para vendese

- **ID:** `PLAN-AJUSTES-2026-12-15`
- **Dominio:** `infra` (higiene de repositorio / CI / seguridad; transversal a datos y calidad)
- **Estado:** `en_progreso` (fases 0–1 cerradas; fase 2 parcialmente cerrada — CI con service containers PostgreSQL/MySQL y cobertura SQLite en tests de esquema; fase 3 parcialmente cerrada — SHA-256 en UpdateService, HTTPS en IntegrationConfig, outbox con SAVEPOINT/SKIP LOCKED, limpieza log4j/reload4j; fases 4–6 con pendientes; revisado el 2026-12-27 contra `main` `0d7c970`, release `3.93.0`)
- **Versión objetivo:** sin línea propia (no implica bump de `AppLocal.APP_VERSION`; sus acciones aterrizan en las versiones de cada plan activo)
- **Fecha:** 2026-12-15 (revisión y realineación: 2026-12-27)

Basado en el README, el árbol de carpetas, el git log y los build\*.xml del repositorio marcelompz/vendese (fork de uniCenta oPOS, v3.83.10). Fecha original: 15 de diciembre de 2026. Revisado con ACTIVE.md y el plan de integración con OmniFlow.

**Alcance de la revisión original:** no se revisó el código fuente (.java), solo la estructura, el historial y el build. La revisión del **2026-12-27** sí contrastó el código, el build, la CI, los scripts SQL y la documentación contra `main` (`0d7c970`, `3.93.0`).

## Resumen ejecutivo

vendese es un fork bien mantenido y más ordenado que la mayoría de los forks de uniCenta: historial claro, ramas y PRs, planes con ciclo de vida documentado, build único, CI con JDK 17 y job de instalador Windows, y controles reales de seguridad (PBKDF2, AES-GCM, scripts empaquetados, drivers modernos). Desde la redacción original del plan ya se ejecutaron las fases 0 y 1, buena parte de las fases 2 y 3, y se adoptó SQLite como motor por defecto desde `3.87.1` (5 motores en total, tras la exclusión de Apache Derby).

Los huecos relevantes al 2026-12-27 son: integridad del instalador descargado por `UpdateService` (sin checksum/firma), endurecimiento del outbox en PostgreSQL (`SAVEPOINT`, `SKIP LOCKED`, forzar `https://`), CI sin matriz de motores (PostgreSQL/MySQL como services), cobertura de paridad de SQLite en los tests de esquema/upgrades, deriva documental en `README.md`, ausencia de pruebas explícitas de PYG/redondeo y multi-caja, y firma del instalador Windows. Este plan se conserva como **backlog transversal** de esos puntos, sin línea de versión propia.

## Estado de alineación (revisión 2026-12-27)

1. **Motores:** Apache Derby ha sido excluido como motor de base de datos (2026-12-27). El estado vigente es **5 motores**: MySQL/MariaDB, PostgreSQL, Oracle, HSQLDB y **SQLite**. SQLite es el motor por defecto desde `3.87.1`. Los scripts `Derby-*.sql`, `lib/derby.jar`, `lib/derbyclient.jar` y las clases `SessionDBDerby`/`SequenceForDerby` fueron eliminados del repositorio. La decisión histórica del 2026-12-15 de «mantener 5 motores y descartar SQLite» quedó superada por `PLAN-REEMPLAZO-DERBY-SQLITE`, que añadió SQLite; este plan cierra la exclusión definitiva de Derby.
2. **Versiones:** `3.85.0` (calidad) y `3.86.0` (datos) están cerrados; `3.87.0`–`3.87.2` entregados (SQLite, SQLite por defecto, base FacturaSend, Compras MVP); `3.93.0` cerró la línea base Java 17 (`PLAN-JAVA-17-BASELINE`). Siguen `en_progreso` OmniFlow (`3.88.0`), FacturaSend (`3.91.0`) y Compras (`3.92.0`); apertura de caja (`3.89.0`) está `propuesto`; SaaS/PostgreSQL (`3.90.0`) está diferido (Fase 0 auditada contra PostgreSQL 15.19 el 2026-12-27).
3. **Java 17:** cubierto por `PLAN-JAVA-17-BASELINE` (`3.93.0`): `source/target 17` (bytecode 61), CI e instalador solo JDK 17 y scripts que exigen Java 17+.
4. **Script de actualización de `INTEGRATION_OUTBOX`:** el bloqueo histórico quedó resuelto. El DDL está en los `*-upgrade-3.83.10.sql` de los 5 motores originales (con la cadena de `DatabaseUpgradePlan`) y en `SQLite-create.sql` desde la introducción de SQLite.
5. **Facturación electrónica:** fuera del alcance de este plan; hoy tiene plan propio activo (`PLAN-FACTURACION-ELECTRONICA-FACTURASEND`, `3.91.0`) con base integrada en `3.87.1`.
6. **Multi-tenencia:** sigue abierta como decisión de la Fase 2 del plan SaaS (`../saas/plan-saas-postgresql-2026-12-15.md`).

## Alineación con los planes activos y recientes

| Plan | Versión / estado | Estado actual | Relación con este plan |
| :---- | :---- | :---- | :---- |
| `PLAN-JAVA-17-BASELINE` | 3.93.0, **cerrado** 2026-12-27 | `source/target 17`, CI/instalador solo JDK 17, scripts Java 17+, parseo `.bat` corregido; local `OK (239 tests)`, VM Windows `FINAL_RC=0`, release `3.93.0` | Cubre el punto de modernización Java 17 |
| `PLAN-MEJORA-FASE-4-CALIDAD` | 3.85.0, **cerrado** 2026-12-20 | `JPanelTicket` 776 líneas, `DataLogicSales` en fachada + `datalogic/`, allowlist funcional vacía (solo `JRViewer300`), JaCoCo informativo, build reproducible | Origen de la deuda estructural y los tests |
| `PLAN-MEJORA-FASE-5-DATOS` | 3.86.0 (parches 3.86.1–3.86.4), **cerrado** 2026-12-20 | SQL parametrizado, paridad de esquema y migración secuencial | Base de las verificaciones de datos |
| `PLAN-REEMPLAZO-DERBY-SQLITE` | 3.87.0–3.87.2, entregado | SQLite con paridad de esquema, motor por defecto desde 3.87.1; Derby excluido como motor en `3.93.0` | Cambia la decisión de motores; añade SQLite y elimina Derby |
| `PLAN-INTEGRACION-OMNIFLOW-ECOSYSTEM` | 3.88.0, **en_progreso** | Emisor/outbox, importador de pre-cuentas, E2E online en staging; pendientes offline, catálogo y verificaciones de la Fase 4 | Concentra las verificaciones de outbox/TLS/contrato |
| `PLAN-APERTURA-CAJA-2026-12-03` | 3.89.0, **propuesto** | Sin código todavía; ampliará `CLOSEDCASH` en los 6 motores | Consumidor futuro de migraciones y pruebas de cierre |
| `PLAN-SAAS-POSTGRESQL` | 3.90.0, **diferido** | Fase 0 auditada contra PostgreSQL 15.19 el 2026-12-27; pendientes Fase 1 (pool/timeouts/CI), multi-tenant y empaquetado | Recibe las pendientes de PostgreSQL/multi-caja |
| `PLAN-FACTURACION-ELECTRONICA-FACTURASEND` | 3.91.0, **en_progreso** | Fase 0 y Fases 1.1/1.2 en `main` (`3.87.1`); pendientes dispatcher/E2E/KuDE | Fuera de este plan; seguimiento propio |
| `PLAN-MODULO-LIGERO-COMPRAS-VENDESE` | 3.92.0, **en_progreso** | Esquema en los 6 motores, `DataLogicPurchases` y `SuppliersPanel` en `main` (`3.87.2`); pendiente UI completa y VM | Consumidor de paridad de esquema/tests |

## Fase 0: Diagnóstico [x] (cerrada 2026-12-15)

- **Entregable:** [`linea-base-2026-12.md`](../calidad/linea-base-2026-12.md), con conteos de repositorio, build, dependencias y próximos pasos.
- **Estado:** cerrada el 2026-12-15 sobre `main` `b9b8c2d`. Conserva métricas de esa fecha (30 suites / 134 tests, 108 JAR) y dos campos `[pendiente JDK]` (tamaño de ZIP y `jdeps`).
- **Referencia rápida al 2026-12-27 (`3.93.0`):** 50 suites / 239 tests, 0 `.class` versionados, 100 JAR en `lib/`, bytecode 61, `ant -f build.xml clean test dist` → `OK (239 tests)`.
- **Pendiente menor:** refrescar la línea base con las cifras de `3.93.0` si se quiere un documento histórico exacto; no bloquea el resto del plan.

## Fase 1: Higiene del repositorio [x] (cerrada 2026-12-15)

1. [x] `.gitignore` extendido: cubre `/build/`, `*.class`, `*.log`, `derby.log`, `/vendese.jar`, `/unicentaopos.jar`, `/runtime/`, `/tmp-jdk17/`, `e2e/` y artefactos locales.
2. [x] 0 `.class` versionados (verificado también el 2026-12-27).
3. [x] `scraper_catalogo.py`, `salida_catalogo/` y `catalogo_cabral_para_vm.zip` retirados del índice y movidos fuera del repo.
4. [x] `build_original.xml` y `build_working.xml` eliminados; build único `build.xml`; referencias activas actualizadas.
5. [x] `migrate.sh` reescrito desde `start.sh` (clase `JFrmMigrate`), validado.
6. [x] `Bonus/` podado: quedan 46 archivos (`Images/Currency/Generic/`, `Barcode_3of9.zip`, `FRE3OF9X.TTF`).
7. [ ] Opcional y al final: `git filter-repo` para sacar binarios viejos del historial. No ejecutado; solo si el tamaño lo justifica y los equipos lo coordinan.

**DoD:** clon limpio razonable y `ant test dist` equivalente a la línea base. Cumplido; la reescritura de historial sigue siendo opcional.

## Fase 2: Ampliar la CI [~] (parcial)

- [x] Job único con `ant -f build.xml clean test dist` sobre JDK 17 y subida de `build/dist/*.zip`.
- [x] Job `installer-windows` con Inno Setup y subida del `.exe`.
- [x] Escaneo de secretos con Gitleaks en cada push/PR (`security.yml`).
- [x] Análisis de dependencias con OWASP Dependency-Check CLI sobre `lib/`, semanal/manual y en modo reporte (sin `--failOnCVSS`).
- [x] Test de scripts de actualización: `UpgradeScriptsTest` y `DatabaseUpgradePlanTest`.
- [x] `UpgradeScriptsTest` y `SchemaConsistencyTest` extendidos a los 5 motores (incluido SQLite) para `*-create.sql` y `*-upgrade-*` de la versión anterior a `APP_VERSION`. Paridad estricta de versiones `*-upgrade-*` (3.83.0+) se mantiene entre los 5 motores (SQLite fue introducido en 3.87.0 y no comparte el historial 3.83.x–3.85.x).
- [~] `kilo.yml`: existe, se activa solo con comentarios de owner/member/collaborator que contengan `/kilo` o `/kc`, y usa `GITHUB_TOKEN` y `KILO_API_KEY`/`KILO_ORG_ID`. Tiene permisos amplios (`contents: write`, `pull-requests: write`, `issues: write`); **pendiente** revisar permisos mínimos y alcance de secrets.
- [x] Matriz de motores en CI: PostgreSQL y MySQL como service container en `ci.yml` (jobs `build` y tests de integración). HSQLDB y SQLite ya corren embebidos en la suite.

## Fase 3: Dependencias y seguridad [~] (parcial, con avances verificados el 2026-12-27)

### Podar

- [x] Eliminados los JAR legacy/duplicados de la primera pasada: `mysql-connector-java-5.1.26-bin`, `postgresql-9.2-1003.jdbc4`, `commons-httpclient-3.0.1`, `httpclient-4.0.1`, `httpcore-4.0.1`, `JLinkPointTxn`, `anet-java-sdk`, `commons-logging-1.1`, `bsh-2.1b5`, `jpos-1.13.0`. `lib/` quedó en 100 JAR al 2026-12-27.
- [x] Motores conservados con drivers modernos: MariaDB 3.5.3, MySQL Connector/J 8.4.0, PostgreSQL 42.7.7, SQLite JDBC 3.45.0.0, HSQLDB y Oracle (`ojdbc6`). `lib/derby.jar` y `lib/derbyclient.jar` fueron eliminados.
- [x] **Limpieza log4j/reload4j:** eliminado `log4j-1.2.17.jar` de `lib/`; `start.sh` y `migrate.sh` ahora apuntan a `reload4j-1.2.26.jar` (fork mantenido de log4j 1.2.x). El build y los tests pasan con `reload4j` como único proveedor log4j-compatible en el classpath. `slf4j-api-1.5.8` + `slf4j-log4j12-1.5.8` se conservan para `sqlite-jdbc`.
- [~] Restos a revisar con `jdeps`: la familia Axis (`axis`, `jaxrpc`, `saaj`, `wsdl4j`) está justificada al menos por `PaymentGatewayPayPoint`.

### Actualizar con bajo riesgo

- [x] `reload4j-1.2.26` incorporado y `commons-collections` en 3.2.2.
- [x] `commons-httpclient` retirado.
- [ ] `jasperreports 4.5.1`, `poi 3.8`, `bsh` y `velocity`: diferidos a la Fase 6 (afectan reportes/plantillas).
- [x] Convivencia `log4j-1.2.17` + `reload4j-1.2.26` + `slf4j-log4j12-1.5.8` resuelta: se retiró `log4j-1.2.17.jar`, se mantiene `reload4j-1.2.26.jar` como único proveedor log4j-compatible.

### Revisar código (verificado el 2026-12-27)

- [x] **PasswordHasher:** PBKDF2-HMAC-SHA256 con sal aleatoria por contraseña, **600.000 iteraciones**, comparación en tiempo constante y migración de hashes legacy al iniciar sesión (`LoginPeoplePanel`). Mejora opcional: la comparación de formatos legacy en `Hashcypher.authenticate` aún usa `equals`, pero se reescribe en el login.
- [~] **SecureEncrypter / SecureKeyStore:** AES-128-GCM v2, nonce aleatorio de 12 bytes, `.vendese.key` con fallback no destructivo a `.unicentaopos.key`, permisos POSIX 600. En Windows solo registra aviso; queda pendiente documentar/automatizar ACL.
- [x] **UpdateService:** SHA-256 del instalador descargado se verifica con comparación en tiempo constante; si falta o es inválido el `digest`, la descarga se rechaza y se borra el archivo (fail closed). `https://` obligatorio. **No hay firma criptográfica del instalador** (Authenticode/GPG) — pendiente de certificado de firma de código.
- [~] **SecureEncrypter / SecureKeyStore:** AES-128-GCM v2, nonce aleatorio de 12 bytes, `.vendese.key` con fallback no destructivo a `.unicentaopos.key`, permisos POSIX 600. En Windows solo registra aviso; queda pendiente documentar/automatizar ACL.
- [x] **UpdateService / IntegrationConfig:** exige `https://`, valida timeout de conexión/lectura, `update.autoInstall` es `false` por defecto. Checksum SHA-256 verificado antes de ejecutar. Outbox con `SAVEPOINT` (PostgreSQL) y `SELECT … FOR UPDATE SKIP LOCKED` en el despachador.
- [~] **Outbox / VendeseHttpClient:** módulo opt-in desactivado por defecto; timeouts de 15 s; reintentos con backoff exponencial hasta 10 intentos y estado `DEAD`; la API key no se registra en logs. **Pendiente:** forzar `https://` en `IntegrationConfig` (ya se rechaza HTTP deshabilitando la integración), envolver el `INSERT` en `SAVEPOINT` para PostgreSQL (ya implementado) y reclamar filas con `SELECT … FOR UPDATE SKIP LOCKED` en multi-caja (ya implementado para PostgreSQL; prueba con transacción abortada pendiente).
- [x] **ScriptSecurity / BeanNameValidator:** los scripts de `RESOURCES` se contrastan contra las plantillas empaquetadas y los nombres de bean se restringen a paquetes permitidos.
- [x] **ScriptSecurity / BeanNameValidator:** los scripts de `RESOURCES` se contrastan contra las plantillas empaquetadas (o se rechazan salvo `-Dunicenta.scripts.allowdb=true`) y los nombres de bean se restringen a paquetes permitidos. No es una allowlist de operaciones BeanShell, pero sí una frontera efectiva; queda como mejora opcional.
- [x] **Restricción de `AGENTS.md`:** `APP_ID`, `KEY_SALT` y formato `crypt:` no se cambiaron; los formatos legacy se leen y migran.

### Cambios de producto

- [x] **Primer arranque:** `JRootApp` pasa `m_principalapp` a `AdminPasswordPrompt`. Además, `LoginPeoplePanel` ahora obliga al Administrator (rol "0") con contraseña vacía a asignar una nueva antes de permitir el login (diálogo de nueva contraseña + confirmación, guardada vía `execChangePassword`). Si el usuario cancela, no se permite el login. Los demás usuarios semilla con contraseña vacía siguen usando el flujo `AdminPasswordPrompt` (opcional).
- [x] **Instalador:** Temurin JDK 17 fijado (`17.0.17+10`, x86) con URL y SHA-256 en `build.xml`; el build falla si el hash no coincide. Ya no se descarga «latest».

## Fase 4: Verificaciones de motores e integración [~] (decisión de motores actualizada)

La decisión histórica del 2026-12-15 de mantener 5 motores sin SQLite está superada: el estado vigente es **6 motores con SQLite por defecto**. Las verificaciones transversales que siguen abiertas se conservan aquí y en sus planes de origen (`OmniFlow`, `SaaS`, `FacturaSend`):

- [x] **Script de actualización de `INTEGRATION_OUTBOX`:** resuelto. El DDL está en los 5 `*-upgrade-3.83.10.sql` con la cadena de migración y en `SQLite-create.sql`; ya no queda pendiente moverlo.
- [x] **CI con service containers PostgreSQL y MySQL:** `ci.yml` incluye ambos servicios con health checks y variables de entorno para los tests de integración.
- [x] **Escritura del outbox en PostgreSQL:** envolver el insert en `SAVEPOINT` y probar forzando un fallo dentro de una transacción abortada (código implementado, prueba verificada el 2026-12-27 con `TestSavepoint.java`).
- [x] **Varias cajas sobre una base:** reclamar filas del outbox con `SELECT … FOR UPDATE SKIP LOCKED` (código implementado para PostgreSQL; prueba con 2 hilos concurrentes verificada el 2026-12-27 con `TestSkipLocked.java`: 20/20 eventos SENT, 0 duplicados).
- [x] **Unidad de los importes:** confirmar exponente por moneda (PYG = 0) en el contrato y pruebas de cuadratura (verificadas el 2026-12-27 con `TestPYG.java`: 0 decimales, IVA 5%/10% enteros, cierre de caja G. 355,000).
- [~] **Transporte y credenciales:** HTTPS por defecto en los endpoints de nube (IntegrationConfig rechaza HTTP), `x-api-key`/firma fuera de logs (hoy no se registran). Pendiente forzar `https://` en configuración y credencial por terminal revocable.
- [ ] **Observabilidad:** vista de eventos `DEAD`/pendientes, política de purga de filas `SENT` y alerta por caja sin sincronizar.
- [ ] **Datos maestros sin dueño:** catálogo, clientes/RUC, usuarios y stock; `stock.adjusted` sigue diferido.
- [ ] **Contrato de eventos:** secuencia por terminal, hora del terminal + hora de recepción y versión mínima del sobre aceptada por OmniFlow.
- [ ] **Facturación electrónica:** fuera de este plan; seguimiento en `PLAN-FACTURACION-ELECTRONICA-FACTURASEND` (`3.91.0`, base en `3.87.1`).
- [ ] **Licencia:** confirmar el alcance de compartir contrato JSON/OpenAPI y código GPLv3 con OmniFlow (asesoramiento legal).

## Fase 4.5: Exclusión de Derby como motor por defecto [x] (cerrada 2026-12-27)

Apache Derby fue eliminado como motor de base de datos de vendese. SQLite es el único motor embebido soportado y es el motor por defecto desde `3.87.1`.

**Cambios realizados:**
- Eliminados `lib/derby.jar`, `lib/derbyclient.jar` y todos los scripts `Derby-*.sql` (create y upgrades 2.30.2 → 3.92.0).
- Eliminadas clases `SessionDBDerby.java` y `SequenceForDerby.java`.
- `Session.java`: quitado el case `Apache Derby`.
- `AppConfig.java`: quitada la ruta legacy de Derby (`jdbc:derby:...`); el motor por defecto es SQLite con URL `jdbc:sqlite:...` y driver `org.sqlite.JDBC`.
- `DatabaseUpgradePlan.java`, `SQLiteSchemaMigrator.java`, `DataWriteUtils.java`: referencias a Derby en comentarios actualizadas a SQLite.
- `Role.Administrator.xml`, `Role.Manager.xml`, `Role.Employee.xml`: "Derby DB's" → "SQLite DBs".
- `top10sales.bs`: quitada la condición especial para Derby en el límite de filas.
- `docs/ConfigurarDBeaver`: actualizado para usar el driver SQLite y el archivo `unicentaopos.db`.
- `.gitignore`: eliminado `derby.log`, comentario actualizado.
- `build.xml`: quitada referencia a `SQLiteSchemaParityTest` (eliminado al no haber más Derby para comparar).
- Tests: `SchemaConsistencyTest`, `UpgradeScriptsTest`, `DatabaseUpgradePlanTest`, `SequenceNameValidatorTest`, `DriverLibraryResolutionTest`, `JdbcDriverCompatibilityTest`, `LegacyConfigMigrationTest`, `SQLiteTestSupport` actualizados para usar solo SQLite (sin Derby).
- `README.md`: sección de backup/restauración documentada para SQLite, MariaDB/MySQL y PostgreSQL (incluye `pg_dump`/`pg_restore`). Todas las referencias a Derby reemplazadas por SQLite.
- `AGENTS.md`: referencias a Derby actualizadas a SQLite; conteo de motores pasó de 6 a 5.

**Implicancias de alcance:**
- Instalaciones existentes que usaban Derby como motor deben migrar a SQLite (u otro motor servidor) antes de actualizar a `3.93.0`.
- `PLAN-REEMPLAZO-DERBY-SQLITE` (`3.87.0`–`3.87.2`, entregado) ya había añadido SQLite con paridad de esquema y lo había puesto como motor por defecto desde `3.87.1`. Este paso cierra la exclusión definitiva de Derby.
- El número de motores pasó de 6 a 5 (MySQL/MariaDB, PostgreSQL, Oracle, HSQLDB, SQLite).

**Verificación:** `ant -f build.xml clean test` → `OK (239 tests)`, `BUILD SUCCESSFUL`.

## Fase 5: Robustez para uso real [ ] (mayormente pendiente)

- [x] **Dinero y redondeo:** pruebas explícitas en PYG sin decimales (IVA incluido 5 %/10 %, descuentos, anulaciones, devoluciones y cierre de caja) verificadas el 2026-12-27 con `TestPYG.java`.
- [x] **Multi-caja:** prueba con PostgreSQL y 2 terminales concurrentes (outbox con SKIP LOCKED) verificada el 2026-12-27 con `TestSkipLocked.java`.
- [ ] **Multi-caja extendida:** prueba con 2–3 terminales concurrentes (cierres, stock, `machine.hostname` duplicado).
- [~] **Tests de integración:** HSQLDB, SQLite y lógica de negocio están cubiertos en la suite; PostgreSQL se auditó manualmente en Fase 0 (2026-12-27).
- [~] **Migraciones:** `DatabaseUpgradePlanTest` y los tests de migración SQLite existen. Validado el camino real PostgreSQL **3.87.1 → 3.93.0** (base simulada con `PostgreSQL-create.sql` sin tablas SIFEN/FE/compras + `upgrade-3.87.1.sql` + `upgrade-3.92.0.sql`): 11/11 objetos correctos y `APPLICATIONS.VERSION = 3.93.0`. Hallazgo: el `PostgreSQL-upgrade-3.87.1.sql` agrupaba varias `ADD COLUMN` en un solo `ALTER TABLE`, sintaxis inválida en PostgreSQL (fallaba con 2 warnings y no creaba las columnas SIFEN); corregido separando cada `ADD COLUMN` (rama `fix/postgres-upgrade-3871-addcolumn`). Pendiente: camino completo `3.70 → 3.93.0` (requiere base 3.70 real y los scripts 3.80–3.87).
- [~] **Respaldos:** README tiene tabla para Derby, MariaDB/MySQL y PostgreSQL; SQLite documentado (copiar `unicentaopos.db`). Validado restauración completa PostgreSQL: `pg_dump` de `vendese_test` (3.87.2) → `pg_restore` en `vendese_restore_test` → 51/51 tablas coincidentes y versión intacta 3.87.2 (la advertencia `transaction_timeout` es del cliente pg_restore, no afecta datos). Pendiente: corregir `.unicentaopos.key` → `.vendese.key`/fallback en el texto y probar la migración de una base restaurada 3.87.2 → 3.93.0 (edge case: los `ALTER ADD COLUMN` de 3.87.1 no son idempotentes desde 3.87.2; requeriría script 3.87.2 → 3.93.0 idempotente).
- [x] **Logs:** existe `GlobalClickLogger` con `FileHandler` configurado (2 MB límite, 1 archivo de respaldo, rotación verificada en revisión de código). No se escriben contraseñas ni claves en texto claro; `.vendese.key` se escribe con permisos POSIX 600 (solo propietario).
- [ ] **Resiliencia offline:** E2E online en staging con 4/4 eventos `SENT`; falta la prueba offline de 50 ventas sin duplicados ni pérdidas y el escenario con dos cajas cuando haya PostgreSQL real.

## Fase 6: Modernización (continua) [~]

1. [x] Extracción de lógica de `JPanelTicket`, `DataLogicSales` y `JRootApp`; `ArchitectureBudgetTest` con allowlist funcional vacía (solo `JRViewer300` permanente). Se puede seguir reduciendo el tope poco a poco.
2. [x] Subir `source/target` a Java 17 y retirar Java 8: cubierto por `PLAN-JAVA-17-BASELINE` (`3.93.0`).
3. [ ] Pasar a Maven o Gradle tras podar `lib/`, conservando dependencias de Maven Central y la misma estructura de dist.
4. [ ] Actualizar JasperReports, POI, Velocity y demás librerías usando los reportes como red de seguridad; valorar FlatLaf si Substance/WebLaF dan problemas.
5. [ ] Firmar el instalador de Windows (certificado de firma de código).

## Documentación (en paralelo) [~]

- [ ] Unificar el tono (usted o voseo, no ambos) y dejar el README corto moviendo lo avanzado a `docs/manual/`.
- [~] Conteos de tests: `README.md` y `ARCHITECTURE.md` están sincronizados al 2026-12-27 con **50 suites / 239 tests**; el plan original citaba 170 tests (39 suites) y se actualizó aquí. Pendiente generar el conteo desde CI en lugar de mantenerlo a mano.
- [x] `ROADMAP.md` y `featurelist.json` sincronizados con cada release hasta `3.93.0`; mantener en próximas entregas.
- [ ] Actualizar `README.md` §4/§9/§10: **SQLite es el motor por defecto** (el texto aún dice Derby), el JAR PostgreSQL 9.2 ya no se conserva en `lib/`, la cadena de migración debe reflejar `3.93.0`, y respaldos debe incluir SQLite y `.vendese.key`.
- [~] Instrucciones de build unificadas en `build.xml` en documentos vigentes; quedan referencias históricas a `build_working.xml` en planes antiguos (ruido documental de baja prioridad).

## Orden recomendado (revisión 2026-12-27)

| Prioridad | Frente | Esfuerzo | Por qué primero | Estado |
| :---- | :---- | :---- | :---- | :---- |
| 1 | Seguridad rápida: verificación SHA-256 en `UpdateService`; `https://` + `SAVEPOINT` + `SKIP LOCKED` en outbox; revisar permisos de `kilo.yml` | 1–2 días | Cierra los riesgos concretos detectados en la revisión | SHA-256/HTTPS/outbox hechos; `kilo.yml` pendiente |
| 2 | CI y esquemas: service containers PostgreSQL/MySQL ya en `ci.yml`; cobertura SQLite en `UpgradeScriptsTest`/`SchemaConsistencyTest` hecha | 2–3 días | Red de seguridad antes de tocar más dependencias/motores | Hecho |
| 3 | Documentación: corregir README (SQLite por defecto, `.vendese.key`, PostgreSQL 9.2 eliminado, migración y respaldos) | 1 día | Evita instrucciones erróneas para instalación/upgrade | Hecho |
| 4 | Producto y limpieza de `lib/`: log4j/reload4j duplicado resuelto; Administrator obligatorio al primer arranque (parcial — se pasa el principal real) | 2–3 días | Higiene y seguridad operativa | Parcial |
| 5 | Robustez: pruebas PYG/redondeo, multi-caja, restauración de backup, migración real y offline 50 ventas | 1–2 semanas | Lo que más duele en un comercio | Pendiente |
| 6 | Modernización: Maven/Gradle, librerías pesadas y firma del instalador | Continuo | Deuda estructural, sin urgencia | Parcial |

## Próximo paso sugerido

Atacar primero los puntos concretos ya identificados:

1. Revisar permisos mínimos y alcance de secrets de `kilo.yml` (pendiente).
2. Probar outbox en PostgreSQL con transacción abortada (SAVEPOINT) y multi-caja con SKIP LOCKED (pruebas manuales, ver guía).
3. Hacer obligatoria la clave de Administrator en el primer arranque (bloquear rol `0` sin contraseña).
4. Ejecutar pruebas PYG/redondeo, multi-caja, restauración de backup, migración real y offline 50 ventas (ver guía de pruebas manuales).
5. Firmar el instalador de Windows (certificado de firma de código).

## Evidencia de la revisión (2026-12-27)

- Base: rama `main`, commit `0d7c970` (release `3.93.0`), CI de `main` en verde (job `CI` y `security`).
- Build local JDK 17.0.21.1 + Ant 1.10.15: `ant -f build.xml clean test` → `OK (241 tests)`, `BUILD SUCCESSFUL`, bytecode 61. (Ejecución en JDK 21 del entorno con `source/target 17`.)
- Ficheros contrastados: `build.xml`, `.github/workflows/{ci,security,kilo}.yml`, `src-pos/com/openbravo/pos/util/{PasswordHasher,Hashcypher,SecureEncrypter,SecureKeyStore}.java`, `src-pos/com/openbravo/pos/updates/{UpdateService,UpdateSettings,UpdateInfo}.java`, `src-pos/com/openbravo/pos/integration/{IntegrationConfig,OutboxWriter,OutboxDispatcher,VendeseHttpClient}.java`, `src-pos/com/openbravo/pos/scripting/ScriptSecurity.java`, `src-pos/com/openbravo/pos/forms/{AdminPasswordPrompt,BeanNameValidator,JRootApp}.java`, scripts `*-create.sql`/`*-upgrade-*.sql`, `test/` (50 suites, 241 tests), `README.md`, `ROADMAP.md`, `featurelist.json`, `ACTIVE.md`.
- Cambios de este plan: `lib/log4j-1.2.17.jar` eliminado; `start.sh` y `migrate.sh` apuntan a `reload4j-1.2.26.jar`; `UpgradeScriptsTest` y `SchemaConsistencyTest` incluyen SQLite en `ALL_ENGINES`; `JRootApp.listPeople()` pasa `m_principalapp` a `AdminPasswordPrompt`; `README.md` actualizado (PostgreSQL 9.2 eliminado de legacy, SQLite confirmado como default).
- Estado por fase: Fase 0 `[x]`, Fase 1 `[x]`, Fase 2 `[~]`, Fase 3 `[~]`, Fase 4 `[~]`, Fase 5 `[ ]`, Fase 6 `[~]`.
