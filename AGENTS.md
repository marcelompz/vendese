# AGENTS.md — @vendese

> Protocolo operativo compacto para agentes y colaboradores. Antes de cambios no triviales, lee [`ARCHITECTURE.md`](ARCHITECTURE.md) (mapa completo del código) e [`IMPROVEMENT_PLAN.md`](docs/plans/IMPROVEMENT_PLAN.md) (fases previas 0–5).
> **@vendese** = marca/fork público ([`marcelompz/vendese`](https://github.com/marcelompz/vendese), licencia GPL v3 en [`LICENSE.md`](LICENSE.md)). Internamente el código conserva los paquetes `com.openbravo.*` e identificador `unicentaopos` (`AppLocal.APP_ID`).

## Stack y estructura (Java + Apache Ant)

- **Lenguaje y build:** Java 17 (`source/target 17`, compilado y validado en CI con **JDK 17 Temurin**) + **Apache Ant** (build único en `build.xml`; consolidado el 2026-12-15, antes `build_working.xml`). Java 8 dejó de estar soportado (línea base `3.93.0`); JDK 21 no forma parte de la matriz de CI.
- **Módulos fuente** (se compilan **juntos** en un único `javac` porque `src-beans` referencia clases de `src-pos`):
  - `src-beans/` — widgets táctiles, `Formats`, `LocaleResources`.
  - `src-data/` — micro-ORM propio (`Session`, `SessionDB*`, `BaseSentence`, `BrowsableEditableData`).
  - `src-pos/` — aplicación POS (`forms`, `sales`, `ticket`, `payment`, `printer`, `inventory`, `customers`, `admin`, `epm`, `reports`, `updates`, `scripting`, `scripts/`, `templates/`).
  - `test/` — 58 suites JUnit 4 ejecutadas mediante `org.junit.runner.JUnitCore` (298 tests; sin depender de `ant-junit.jar`).
- **Recursos y empaquetado:**
  - `lib/` — dependencias JAR y librerías nativas RXTX (`lib/Linux/`, `lib/Windows/i368-mingw32/`, `lib/Mac_OS_X/`).
  - `locales/` — 16 idiomas; idioma enviado por defecto: **español (`es_ES`)**.
  - `reports/` — plantillas Jasper (`.jrxml`), definiciones BeanShell (`.bs`) y bundles `.properties`.
  - `buildtools/` — herramientas solo de build: JaCoCo 0.8.12 (`buildtools/jacoco/`, cobertura informativa) y `ReproducibleArchive.java` (ZIP/JAR reproducibles). No se empaqueta en el ZIP `bin`; sí en `src` porque `build.xml` lo referencia.
  - `installer/vendese.iss` — instalador Windows sin elevación con Inno Setup 6 (nombre heredado: `installer/unicentaopos.iss` en historial).
- **Estado en runtime (directorio personal `$HOME` / `%USERPROFILE%`):**
  - `unicentaopos.properties` (configuración), `.unicentaopos.key` (clave local AES-128-GCM v2), `.unicentaopos.instance` (token RMI), `unicentaopos-database/` (base SQLite por defecto), `.unicentaopos-updates/`.

## Comandos verificados

```bash
# Compilar, ejecutar tests JUnit y generar ZIPs de distribución (build/dist/*.zip)
ant -f build.xml clean test dist

# Solo compilar y ejecutar las pruebas unitarias
ant -f build.xml test

# Solo generar JAR (build/jar/vendese.jar)
ant -f build.xml jar

# Release completa en Windows (requiere Inno Setup 6)
ant -f build.xml installer.windows -Dinnosetup="C:\Program Files (x86)\Inno Setup 6"
ant -f build.xml release

# Ejecución local (requiere vendese.jar en la raíz o usar build/dist/*_bin.zip; los scripts también aceptan unicentaopos.jar legacy)
./configure.sh          # Linux/macOS (Windows: configure.bat)
./start.sh              # Linux/macOS (Windows: start.bat)

# Actualización del sistema (sin instalador): `start.sh` carga `$DIRNAME/vendese.jar`, por lo que
# actualizar equivale a reemplazar ese JAR por el recién compilado:
cp build/jar/vendese.jar vendese.jar   # tras `ant -f build.xml jar` o `dist`
./start.sh
```

- **CI (`.github/workflows/ci.yml`):**
  - Job `build` (`ubuntu-latest`, JDK 17 + Ant): `ant -f build.xml clean test dist` → sube `build/dist/*.zip` (artefacto `unicenta-dist-jdk17`).
  - Job `installer-windows` (`windows-latest`, JDK 17 + Ant + Inno Setup): `ant -f build.xml installer.windows -Dinnosetup="C:\Program Files (x86)\Inno Setup 6"` → sube `build/dist/*setup.exe`.

## Invariantes de arquitectura y seguridad (no romper)

1. **Compilación unificada y línea base Java 17:** mantener `source/target 17`, `encoding="UTF-8"` y no introducir dependencias de NetBeans (`nbproject/` no existe). Los scripts de arranque/configuración/migración deben rechazar Java < 17; no reintroducir compatibilidad con Java 7/8.
2. **Fronteras de seguridad (Fases 1–3):**
   - **Contraseñas de usuario:** PBKDF2-HMAC-SHA256 (`PasswordHasher` / `Hashcypher`); conservar lectura de formatos legacy (`sha1:`, `plain:`, `empty:`) para migración transparente al login.
   - **Secretos de configuración (`crypt:`):** AES-128-GCM v2 (`SecureEncrypter` / `AltEncrypter` + `~/.unicentaopos.key`); 3DES queda solo para lectura legacy.
   - **Instancia única RMI (`InstanceManager`):** enlazar únicamente a `127.0.0.1:1099` y validar `InstanceToken`. Nunca exponer en `0.0.0.0`.
   - **Scripts dinámicos (`ScriptSecurity` + `BeanNameValidator`):** todo script BeanShell en `RESOURCES` se contrasta con `/com/openbravo/pos/templates/`; nunca pasar `dbPassword` real a scripts; mantener la lista blanca de clases en `BeanNameValidator`.
   - **Drivers JDBC (`AppViewConnection`):** `db.driverlib` debe apuntar dentro del directorio de la app salvo `db.driverlib.allowexternal=true` explícito.
3. **Esquemas SQL y multi-BD:**
   - Cualquier cambio de esquema debe aplicarse de forma consistente en los **5** `*-create.sql` (`SQLite` por defecto, `MySQL`, `PostgreSQL`, `Oracle`, `HSQLDB`) **y** en los scripts incrementales `*-upgrade-<version_anterior>.sql` en `src-pos/com/openbravo/pos/scripts/`.
   - Preferir `PreparedSentence` (parámetros enlazados) para nuevas consultas; no agregar SQL concatenado con literales en `StaticSentence`.
   - No eliminar los datos semilla obligatorios (`CATEGORY STANDARD`, producto `xxx999`, impuestos `TAX EXEMPT` y `TAX STANDARD`).
4. **Idioma por defecto (`es_ES`):** `AppConfig.loadDefault()` y `StartPOS.ensureDefaultSpanish()` fijan español; si agregas textos de UI o reportes, actualiza también los bundles `*_es.properties`.
5. **Licencia y atribuciones:** conservar cabeceras GPL v3, [`LICENSE.md`](LICENSE.md) y la atribución del proyecto original (uniCenta oPOS / Jack Gerrard) y del fork (`@marcelompz`).

## Criterio de versionamiento y hoja de ruta

- **Formato:** `MAYOR.FEATURE.PATCH` (`3.<línea de feature>.<ajuste>`). La línea base heredada `3.82` se documenta como **`3.82.0`**.
- **Reglas:**
  - `MAYOR` (primer dígito): solo cambios incompatibles de arquitectura o API de datos; hoy `3` (pasaría a `4.0.0`).
  - `FEATURE` (segundo dígito): nueva funcionalidad relevante o «cambio mayor funcional»; al subir, el `PATCH` vuelve a `0` (`3.82.0 → 3.83.0`, impresión de factura preimpresa).
  - `PATCH` (tercer dígito): mejoras o correcciones dentro de la misma línea de feature (`3.83.0 → 3.83.1`, ajustes de esa impresión en la VM).
- **Resumen (detalle en `ROADMAP.md`):** `3.82.0` base heredada; `3.83.0` factura preimpresa (cerrada); `3.83.1` ajustes en VM (cerrados: `PDFCreator` en la VM y PDF desde `PrinterJob`; sin papel real); `3.83.2` rebranding a `vendese` (**cerrado** el 2026-12-13: fase 0–2 fusionada en `origin/main` en `ddc280c`, fase 3 de fallback legacy y fase 5 en VM con guardado GUI validadas, sin cambios de esquema); `3.83.3`–`3.83.7` cerradas el 2026-12-15 con validación operativa en VM (Jasper a PDF virtual tras fix de filas `null` en `InvoiceJasperService.padRows`, importación CSV de productos/clientes ejercitada contra la Derby instalada); `3.84.0` runtime/BD (cerrado el 2026-11-28: JDK 8/17 y drivers JDBC modernos validados en VM; JDK 21 y conexiones reales diferidos); `3.83.8` instalador de Windows con Java incluido y guía de instalación simplificada (**cerrado**, plan `PLAN-INSTALACION-AUTONOMA-JAVA-2026-12-03`, bump `AppLocal.APP_VERSION` a `3.83.8` sincronizado); `3.83.9` marca `vendese` en el `Window.Title` heredado (solo al mostrarlo, sin tocar el dato; **cerrado** el 2026-12-13, plan `PLAN-WINDOW-TITLE-HEREDADO-2026-12-13`); `3.83.10` cierre CI (agente GitHub de Kilo manual `/kilo`·`/kc` + fix del presupuesto `ArchitectureBudgetTest`; **cerrado** el 2026-12-14, PR #2, script no-op `*-upgrade-3.83.9.sql`); `3.83.11` preferencia de `vendese.properties` en todo el runtime (**cerrado** el 2026-12-17, PR #26, `AppConfig.getDefaultConfig()` reutilizado por `JEditorNumber`/`JPaymentCashPos`/`TicketInfoPrinter`, sin cambios de esquema); `3.85.0` Fase 4 calidad (**cerrado** el 2026-12-20: fases A–E entregadas el 2026-12-19, allowlist funcional vacía, 40 suites / 179 tests, `DatabaseExecutor`/`ThreadingContractTest`, JaCoCo informativo y build reproducible; bump de `APP_VERSION` a `3.85.0`, scripts no-op `3.83.11`/`3.85.0` en los 5 motores y `DatabaseUpgradePlan.CHAIN` actualizado); `3.86.0` Fase 5 datos (**cerrado** el 2026-12-20: Fase 5 entregada y verificada, auto-marcado `*-upgrade-3.86.0.sql` en los 5 motores, `CHAIN` actualizado, 40 suites / 181 tests y build dist verde; sin cambios de esquema); `3.86.1`–`3.86.4` patches de corrección de `ClassCastException` y esquema SQLite; `3.87.0` paridad Derby→SQLite y migración idempotente (**cerrado** el 2026-12-21: 48 tablas, 43 FK, 33 índices, semillas alineadas, PRAGMAs/fechas TEXT, SQL portable, `SQLiteSchemaMigrator`/`SQLiteStartupMigration`, 45 suites / 204 tests); `3.87.1` (**entregado** el 2026-12-22: SQLite motor por defecto en `AppConfig.loadDefault()`, cierre de venta restaurado con `TicketCheckoutFinalizer` y base SIFEN/FacturaSend con `FE_*` en los 6 motores vigentes en esa fecha; Derby se retiró en `3.93.0` y hoy son 5); `3.87.2` (**entregado** el 2026-12-23: compras MVP `pos.purchases` en los 6 motores vigentes en esa fecha — 55 tablas/51 FK/47 índices, PostgreSQL 51 —, `GlobalClickLogger`, vista previa obligatoria del ticket y `TicketPrintServiceTest`, 50 suites / 239 tests); `3.88.0` integración OmniFlow (en_progreso); `3.89.0` apertura de caja (entregada; completa en `3.96.0` con pestaña Caja y bloqueo en restaurante); `3.90.0` SaaS PostgreSQL (entregado sobre `3.97.0`: pool/timeouts, multi-tenant y empaquetado de servidor); `3.91.0` FE FacturaSend y `3.91.1` cancelación/NC (supersedidas y reubicadas en `3.94.0`); `3.94.0` FacturaSend + cancelación/NC (en_progreso; bump aplicado con scripts `*-upgrade-3.93.0.sql` en los 5 motores y `CHAIN` actualizado; E2E de emisión validado, dispatcher corregido en `39df15e`, mapper/UI/tests de NC; pendientes E2E con factura APROBADA y validación funcional VM); `3.92.0` Compras MVP (supersedido por `3.95.0`: UI de órdenes/recepción y bump entregados el 2026-12-29); `3.93.0` línea base Java 17 y retiro de Apache Derby (**cerrado** el 2026-12-27: retiro de Java 8 y de Derby en `63a4935`, posterior al tag `3.93.0`, `source/target 17`/bytecode 61, CI/instalador solo JDK 17 y scripts que exigen Java 17+ tras corregir el parseo de versión en `.bat`; local `OK (239 tests)` en el cierre, instalación limpia en VM Windows 10 `FINAL_RC=0` con `OK version instalada 3.93.0`, release `3.93.0`; cambio de plataforma incompatible para ZIP portable/Linux/macOS con Java 8; SQLite queda como único motor embebido y por defecto); `3.95.0` Compras UI de órdenes/recepción (tag `v3.95.0`); `3.96.0` apertura de caja, pestaña Caja y bloqueo en restaurante (tag `v3.96.0`); `3.97.0` SaaS PostgreSQL + OmniFlow catálogo incremental con paginación por cursor (**release `v3.97.0` publicado** el 2026-12-29 con `bin.zip`, `src.zip` y `windows_setup.exe`; instalación limpia en VM Windows 10 el 2026-12-30: `FINAL_RC=0`, `OK (287 tests)`, `OK version instalada 3.97.0`, setup `vendese_3.97.0_windows_setup.exe` 225.525.317 bytes, SHA-256 `6891558c336935fcac76d623037fe05a6acc185177e44db4e31b14a90e4f41ab`). Estado actual (2026-12-30): versión `3.97.0`, 5 motores, 58 suites / 298 tests (rama `fix/facturasend-cancel-nc-offline-3.94.0` con `FiscalOutboxFlowTest`, 11 tests offline de cancelación/NC).
- **Fuentes de verdad:** [`ROADMAP.md`](ROADMAP.md) y [`featurelist.json`](featurelist.json). Toda versión nueva se añade en ambos con la misma descripción, estado, fecha y plan de origen, y se refleja en [`docs/plans/ACTIVE.md`](docs/plans/ACTIVE.md) y en el `versión objetivo` del plan correspondiente.
- **No confundir:** en este proyecto «cambio mayor» es el salto de `FEATURE`, no un `MAJOR` semver. `AppLocal.APP_VERSION` se actualiza en cada release autorizado (actualmente `3.97.0`) y la versión se documenta en `ROADMAP.md`; las versiones reservadas `3.88+` no cambian el código hasta su propia autorización.
- **Proceso:** [`PLAN-versionamiento-roadmap-featurelist-2026-11-27`](docs/plans/infra/plan-versionamiento-roadmap-featurelist-2026-11-27.md).

## Sincronización de versión (obligatoria en releases)

Al preparar una nueva versión (`3.82.0` → `3.83.0`, o un ajuste `3.83.0` → `3.83.1`), actualizar **todos** estos puntos en el mismo cambio:
1. `AppLocal.APP_VERSION` en `src-pos/com/openbravo/pos/forms/AppLocal.java`.
2. `<property name="version" value="..."/>` en `build.xml`.
3. `#define MyAppVersion "..."` en `installer/vendese.iss`.
4. Scripts `*-upgrade-<version_anterior>.sql` si hubo cambios de base de datos (`JRootApp` compara `APPLICATIONS.VERSION` con `APP_VERSION`). Para `3.83.0` el script heredado es `*-upgrade-3.82.sql`; un `PATCH` sin cambios de esquema no añade script.
5. Referencias de versión en [`README.md`](README.md) (y [`ARCHITECTURE.md`](ARCHITECTURE.md) si cambia arquitectura o conteo de tests).
6. [`ROADMAP.md`](ROADMAP.md), [`featurelist.json`](featurelist.json) y [`docs/plans/ACTIVE.md`](docs/plans/ACTIVE.md): estado, fecha y evidencia de la versión, además del plan de origen.

## Planes de trabajo y ciclo de vida documental

- **Antes de iniciar trabajo no trivial:** revisar [`docs/plans/ACTIVE.md`](docs/plans/ACTIVE.md), [`IMPROVEMENT_PLAN.md`](docs/plans/IMPROVEMENT_PLAN.md) y [`ROADMAP.md`](ROADMAP.md) para evitar duplicaciones o solapamientos.
- **Planificar cada mejora:** crear un plan en `docs/plans/<dominio>/` (por ejemplo `pos/`, `datos/`, `saas/`, `infra/`, `ui/`) con metadatos mínimos (`id`, `dominio`, `estado`, `versión objetivo`, `fecha`), objetivo, alcance, pasos, criterios de aceptación (DoD) y sección de evidencia. La `versión objetivo` usa tres componentes (`3.83.0`, `3.83.1`) y debe figurar también en `ROADMAP.md` y `featurelist.json`.
- **Estados permitidos:** `borrador → propuesto → aprobado → en_progreso → entregado → cerrado` (o `supersedido` / `archivado`). Mientras no esté cerrado, debe figurar en [`docs/plans/ACTIVE.md`](docs/plans/ACTIVE.md).
- **Cierre obligatorio sincronizado:** solo marcar como `cerrado` cuando se cumpla el DoD, pasen los tests (`ant -f build.xml clean test dist`), exista evidencia vinculada (commits/tests/validaciones) y estén sincronizados `docs/plans/ACTIVE.md`, `ROADMAP.md`/`featurelist.json` y `README.md`/`ARCHITECTURE.md` si aplica.

## Flujo de ramas y cambios

- **Regla obligatoria:** TODO trabajo (código, documentación, configuración) se realiza en una **rama propia** creada desde `main` (`feat/<area>-<desc>`, `fix/<area>-<desc>`, `docs/<desc>`, `chore/<desc>`). Nunca se commitea directo a `main`: varios equipos comparten el repositorio y el trabajo concurrente sobre `main` provoca conflictos y sobrescrituras. Antes de empezar, crear la rama y verificar que no exista ya una rama activa del mismo equipo/área.
- Trabajar mejoras nuevas en ramas desde `main`: `feat/<area>-<desc>`, `fix/<area>-<desc>`, `docs/<desc>`, `chore/<desc>`.
- Commits descriptivos y atómicos; hacer `push` a `origin/main` o crear releases solo cuando el usuario lo solicite/autorice explícitamente.
- Antes de migrar o probar actualizaciones contra una base de datos real, respaldar la BD y los archivos `~/.unicentaopos.properties` y `~/.unicentaopos.key`.

## Interacción headless con la VM Windows 10 (`win10`)

- **Sin visor VNC (Remmina):** operar la VM por terminal con `virsh` (libvirt/KVM) + `vncdo` (vncdotool) + OCR (`rapidocr_onnxruntime`); la pantalla se "ve" por OCR y el teclado/ratón se inyecta con `vncdo`. Display VNC: el que reporte `virsh domdisplay win10` (hoy `127.0.0.1:5900`, display `:0`).
- **Puente de ficheros:** share Samba `/opt/vms/compartidos` ↔ `\\192.168.122.1\compartidos` (build, logs `vendese_clean_install.{log,summary}`, backups `vm-backup\`).
- **Manual y helper:** [`docs/manual/VM-WIN10-INTERACCION.md`](docs/manual/VM-WIN10-INTERACCION.md) y [`docs/manual/vmwin10.sh`](docs/manual/vmwin10.sh) (`state|screen|click|type|key|cmd|run|log|progress|summary`).
- **Conexión correcta:** usar `virsh --connect qemu:///system list --all`; el dominio `win10` puede estar `running` y no aparecer con `virsh` sin `--connect`. Verificar el estado antes de asumir que la VM está apagada o inexistente.
- **Build en la VM:** `VENDESE_CLEAN_INSTALL_VM.bat` (9 pasos: JDK/Ant/ISCC → kill POS → backup → sync fuentes → `ant clean test dist` → instalador Inno → desinstalar → instalar → verificar); éxito = `FINAL_RC=0`.
- **Gotcha:** `KEYMAP` de `vncdo` no mapea `\ | ~ : @ win pageup/down`; usar `write` (stdin) o keysym numérico. `guestfish`/`virt-*` no están instalados hoy.

## Gotchas conocidos

- **Registro manual de tests en `build.xml`:** crear un `*Test.java` en `test/` **no** lo ejecuta automáticamente; hay que añadir la clase como `<arg value="..."/>` en el target `test` de `build.xml`.
- **Classpath manual en `start.sh` / `configure.sh`:** a diferencia de `start.bat` (`lib\*`), `start.sh` enumera cada `.jar` a mano. Si agregas una librería a `lib/`, añádela también a `start.sh` (y `configure.sh` si se usa en configuración).
- **Compatibilidad Ant 1.7.1:** `build.xml` omite intencionalmente `includeantruntime="false"` en `<javac>`.
- **URLs de actualización/instalador (fase 2):** `UpdateSettings.DEFAULT_URL` apunta a `https://api.github.com/repos/marcelompz/vendese/releases/latest` y `installer/vendese.iss` a `https://github.com/marcelompz/vendese`; falta validar el flujo real de releases y el fallback completo de estado legacy en fase 3.
- **Drivers JDBC en `lib/`:** para MySQL 8 usar `mysql-connector-j-8.4.0.jar` con `com.mysql.cj.jdbc.Driver`, para MariaDB usar `mariadb-java-client-3.5.3.jar` con `org.mariadb.jdbc.Driver` / `jdbc:mariadb://...`, y para PostgreSQL moderno usar `postgresql-42.7.7.jar` con `org.postgresql.Driver`. Los JAR legacy `mysql-connector-java-5.1.26-bin.jar` y `postgresql-9.2-1003.jdbc4.jar` fueron podados en la Fase 3 de ajustes (2026-12-15): `AppViewConnection.resolveBundledDriverLibrary` remapea esos nombres a los drivers modernos, y el 8.4.0 aún provee la clase legacy `com.mysql.jdbc.Driver`. Deben coincidir `db.driverlib`, `db.driver` y `db.URL`.
- **PostgreSQL `resetSequenceSentence`:** `SessionDBPostgreSQL.java` usa `SELECT setval('secuencia', 1, true)` (validado contra PostgreSQL 15.19 el 2026-12-27); la variante histórica `ALTER SEQUENCE ... RESTART WITH '0'` fallaba por el literal entrecomillado y por `MINVALUE 1`.
- **Windows RXTX 32-bit:** las DLL nativas en `lib/Windows/i368-mingw32` son de 32 bits; si un terminal usa puerto serie con RXTX en Windows requiere JVM x86.
- **Scripts legacy/obsoletos:** `migrate.sh` fue reescrito el 2026-12-15 desde `start.sh` (clase `JFrmMigrate`); `build_original.xml` fue eliminado en la misma consolidación (queda en el historial git) y `unicentaopos_*_installer.xml` (BitRock) no debe usarse.
