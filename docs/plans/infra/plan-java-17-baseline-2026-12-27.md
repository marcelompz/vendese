# PLAN-JAVA-17-BASELINE — Línea base Java 17 y retiro de Java 8

- **ID:** `PLAN-JAVA-17-BASELINE`
- **Dominio:** `infra` (build / CI / runtime / documentación)
- **Estado:** `cerrado` (2026-12-27)
- **Versión objetivo:** `3.93.0` (liberada: bump aplicado en `AppLocal.APP_VERSION`, `build.xml`, `installer/vendese.iss` y `BrandIdentityTest`)
- **Fecha:** `2026-12-27`

## 1. Objetivo y alcance

Retirar el soporte de Java 8 y fijar **Java 17 (Temurin LTS)** como única línea base de compilación y
ejecución de `@vendese`. Es un **cambio de plataforma incompatible** para quienes usan el ZIP portable
o instalaciones Linux/macOS con Java 8: deberán actualizar a Java 17 o superior. El instalador de
Windows ya empaqueta Temurin JDK 17 (x86, por las DLL RXTX de 32 bits) desde `3.83.8`, por lo que los
usuarios del `.exe` no requieren acción.

En alcance:
- `build.xml`: `javac.minVMVersion` de `1.7` a `17` (compilación y tests con `source/target 17`).
- CI `.github/workflows/ci.yml`: job `build` con JDK 17 y job `installer-windows` con JDK 17.
- Scripts `start.sh`, `configure.sh`, `migrate.sh`, `start.bat`, `configure.bat`, `Migrate.bat` y
  `build-installer-windows.bat`: detección de Java 17+, rechazo explícito de versiones < 17 y
  eliminación de mensajes/fallbacks de Java 8.
- Documentación vigente (`README.md`, `ARCHITECTURE.md`, `AGENTS.md`, `ROADMAP.md`,
  `featurelist.json`, `docs/plans/ACTIVE.md`) y planes activos afectados.
- Aclarar el comportamiento de compilación con `source/target 1.7` bajo JDK 17: `javac` emitía
  bytecode major version 51 y avisos de `source`/`target` obsoletos y de bootstrap classpath; con
  `source/target 17` el bytecode pasa a major version 61 sin esos avisos.

Fuera de alcance:
- JDK 21, Maven, JUnit 5, actualización de dependencias o `jpackage`.
- Cambios de esquema SQL o scripts `*-upgrade-*.sql` (no aplica).
- Bump de versión fuera de este plan: autorizado y ejecutado en el release `3.93.0`
  (`AppLocal.APP_VERSION`, `build.xml`, `installer/vendese.iss`, `BrandIdentityTest` y documentación).

## 2. Archivos / módulos afectados

- `build.xml`
- `.github/workflows/ci.yml`
- `start.sh`, `configure.sh`, `migrate.sh`
- `start.bat`, `configure.bat`, `Migrate.bat`, `build-installer-windows.bat`
- `README.md`, `ARCHITECTURE.md`, `AGENTS.md`
- `ROADMAP.md`, `featurelist.json`, `docs/plans/ACTIVE.md`
- `docs/plans/saas/plan-saas-postgresql-2026-12-15.md` (retiro del pendiente de conexión JDK 8)
- `docs/plans/pos/plan-apertura-caja-2026-12-03.md`,
  `docs/plans/fiscal/plan-facturacion-electronica-facturasend-2026-12-22.md` y
  `docs/plans/infra/plan-ajustes-2026-12-15.md` (referencias a JDK 8/17 y `source/target 1.7`)
- `test/com/openbravo/pos/forms/JdbcDriverCompatibilityTest.java` (comentario desactualizado)

## 3. Pasos de implementación

1. Cambiar `javac.minVMVersion` a `17` en `build.xml` y verificar que todos los `<javac>` (producción,
   tests y `buildtools`) usan `source/target 17`.
2. Reducir la CI a JDK 17 en ambos jobs (`build` e `installer-windows`).
3. Actualizar los scripts Unix y Windows para buscar Java 17+, exponer el runtime seleccionado en
   `PATH` cuando corresponde y abortar con un mensaje claro si la versión detectada es < 17.
4. Actualizar `build-installer-windows.bat` para detectar solo JDK 17 (sin rutas `jdk8`/`jdk1.8`).
5. Sincronizar la documentación y los planes activos; eliminar el pendiente de conexión JDK 8 del
   plan SaaS PostgreSQL.
6. Ejecutar localmente `ant -f build.xml clean test dist` con
   `JAVA_HOME=/opt/vendese/runtime` (Temurin 17.0.21.1), comprobar `OK (239 tests)`, que no aparezcan
   avisos de `source 7`/`target 7`/bootstrap classpath y que el bytecode de `StartPOS` sea major
   version 61.

## 4. Criterios de aceptación (DoD)

- [x] `build.xml` compila con `source/target 17`.
- [x] CI e instalador Windows usan JDK 17; no queda matriz JDK 8.
- [x] Scripts de arranque/configuración/migración exigen Java 17+ y rechazan Java 8.
- [x] Documentación vigente y planes activos sincronizados con la línea base Java 17.
- [x] `ant -f build.xml clean test dist` en verde con JDK 17 y bytecode major version 61.
- [x] CI en verde en la rama y validación en VM Windows 10 (incluye instalador `.exe`).
- [x] Commit, push y merge autorizados; release/versionado `3.93.0` publicado.
- [x] Sin cambios de esquema ni scripts `*-upgrade-*.sql` (verificado: el diff no toca SQL).

## 5. Evidencia

- Rama de trabajo original: `feat/infra-java-17-baseline` (desde `main` en `d0bf585`), fusionada
  fast-forward en `main` en `1dce420`; rama de release: `chore/release-3.93.0`.
- Baseline antes del cambio (JDK 17.0.21.1): `ant -f build.xml clean compile` → `BUILD SUCCESSFUL`,
  `major version: 51`, avisos `source value 7 is obsolete`, `target value 7 is obsolete` y
  `bootstrap class path not set in conjunction with -source 7`.
- Cambio aplicado: `javac.minVMVersion=17`, CI solo JDK 17, scripts con verificación de versión,
  documentación y planes actualizados. Sin cambios en scripts `*-upgrade-*.sql`.
- Validación local con `3.93.0` (2026-12-27, JDK 17.0.21.1 Temurin + Ant 1.10.15):
  `ant -f build.xml clean test dist` → `ANT_RC=0`, `OK (239 tests)` (50 suites), `BUILD SUCCESSFUL`;
  `javap -verbose build/classes/com/openbravo/pos/forms/StartPOS.class` → `major version: 61`;
  `javap -constants` de `AppLocal` → `APP_VERSION = "3.93.0"`; sin avisos de `source 7`/`target 7`/
  bootstrap classpath. Artefactos locales: `build/dist/vendese_3.93.0_bin.zip` y
  `build/dist/vendese_3.93.0_src.zip` (reconstruidos tras el cierre documental).
- Pruebas de scripts Unix: `sh -n start.sh configure.sh migrate.sh` → OK; con un `java` simulado
  `1.8.0_512`, los tres scripts salen con código 1 y `Se requiere Java 17 o superior (se encontro Java 1.8.0_512)`.
- Hallazgo y corrección en VM Windows 10: la primera corrida falló en el paso 1 porque
  `for /f "tokens=2 delims=\""` no es válido en `cmd.exe`; se corrigió en `start.bat`,
  `configure.bat`, `Migrate.bat` y `build-installer-windows.bat` a
  `for /f "tokens=3" %%V in ('java.exe -version 2^>^&1 ^| findstr /i "version"') do ... %%~V`
  (`0722e0c`) y se validó en la VM: `TEST_VERSION=[17.0.21.1] MAJOR=[17]`.
- Validación final en VM Windows 10 (`win10`, Temurin `17.0.21.1`, Ant `1.10.14`, Inno Setup `6.0.5`),
  script `VENDESE_CLEAN_INSTALL_VM.bat` actualizado a JDK 17+ (respaldo previo en
  `vm-backup/`): `FINAL_RC=0`; `OK (239 tests)` y `BUILD SUCCESSFUL` en paso 5/9;
  `OK vendese_3.93.0_bin.zip`; `OK vendese_3.93.0_windows_setup.exe 228873820 bytes (SHA-256 `cb73a6787e2200529b05aadedff670683067dac6930f2f3f1b57b9713133578c`)` en paso 6/9;
  instalación silenciosa en `C:\Users\Marcelo\AppData\Local\vendese` y verificación
  `OK version instalada 3.93.0`, assets `vendese.png` y `start.bat` presentes.
- Release: bump `7e8fadf`; commit documental de cierre en `main`; tag y release `3.93.0` con assets
  `vendese_3.93.0_bin.zip`, `vendese_3.93.0_src.zip` y `vendese_3.93.0_windows_setup.exe`; CI de
  `main` en verde.
