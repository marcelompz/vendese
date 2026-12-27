# Plan de seguimiento integral para @vendese

- **ID:** `PLAN-SEGUIMIENTO-INTEGRAL-2026-12-27`
- **Dominio:** `infra` (seguimiento operativo, gobierno de ramas/releases y validación en VM)
- **Estado:** `en_progreso` (documento vivo; revisado contra `main` `0d7c970` / release `3.93.0`)
- **Versión objetivo:** sin línea propia (guía transversal; el estado de referencia es `3.93.0` y se actualiza con cada release)
- **Fecha:** 2026-12-27

Esta guía consolida el seguimiento operativo, técnico, de release y de validación en VM para @vendese a partir de `AGENTS.md`, `ARCHITECTURE.md`, `docs/plans/ACTIVE.md`, `ROADMAP.md` y `featurelist.json`. No reemplaza esas fuentes de verdad: si hay diferencias, prevalecen `AGENTS.md` y el registro `ACTIVE.md`/`ROADMAP.md`/`featurelist.json`.

**Estado base verificado (2026-12-27):** versión `3.93.0`, línea base **Java 17** (`source/target 17`, bytecode 61), SQLite como motor por defecto desde `3.87.1` (6 motores), 50 suites / 239 tests en `build.xml`, CI de `main` en verde y release `3.93.0` publicado.

## 1. Pre-vuelo y gobierno de ramas

- Crear una rama desde `main` (`feat/<area>-<desc>`, `fix/<area>-<desc>`, `docs/<desc>` o `chore/<desc>`) y verificar que no exista otra rama activa del mismo equipo o área.
- Revisar `docs/plans/ACTIVE.md`, `ROADMAP.md` y `featurelist.json` antes de abrir un plan o tocar código para evitar solapamientos.
- Si el trabajo es no trivial, registrar el plan en `docs/plans/<dominio>/` con metadatos (`id`, `dominio`, `estado`, `versión objetivo`, `fecha`), objetivo, alcance, pasos, criterios de aceptación (DoD) y sección de evidencia, y listarlo en `docs/plans/ACTIVE.md` mientras no esté `cerrado`.
- Respaldar la base de datos y los archivos locales antes de migrar o probar en entorno real:
  - configuración preferida `vendese.properties` (fallback legacy `unicentaopos.properties`);
  - clave local AES-128-GCM v2 `.vendese.key` (fallback no destructivo `.unicentaopos.key`);
  - token de instancia `.vendese.instance` (fallback legacy `.unicentaopos.instance`);
  - base de datos del motor en uso (`SQLite`, `Derby`, `MySQL/MariaDB`, `PostgreSQL`, `Oracle`, `HSQLDB`).
- En la VM Windows 10, el respaldo previo del flujo limpio queda en `/opt/vms/compartidos/vm-backup/<fecha-hora>/` (visible como `\\192.168.122.1\compartidos\vm-backup\...`).

## 2. Invariantes técnicas y de seguridad en cada cambio

| Eje | Control de seguimiento |
| :---- | :---- |
| Compilación y build | Mantener **`source/target 17`** (bytecode 61), `encoding="UTF-8"`, Ant único (`build.xml`) y sin dependencias de NetBeans. Los scripts de arranque/configuración/migración deben rechazar Java < 17 y no reintroducir compatibilidad Java 7/8. JDK 21 no forma parte de la matriz de CI. |
| Seguridad | Respetar PBKDF2-HMAC-SHA256 (`600.000` iteraciones, sal aleatoria, comparación en tiempo constante y migración legacy), AES-128-GCM v2, RMI en `127.0.0.1:1099` con `InstanceToken`, `ScriptSecurity`/`BeanNameValidator` (sin pasar `dbPassword` real a scripts) y validación de `db.driverlib` (solo dentro de la app salvo `db.driverlib.allowexternal=true`). |
| Base de datos y semillas | Aplicar cambios de esquema en los **6** `*-create.sql` (`SQLite`, `Derby`, `MySQL`, `PostgreSQL`, `Oracle`, `HSQLDB`) y en los scripts `*-upgrade-<versión_anterior>.sql`, manteniendo `DatabaseUpgradePlan.CHAIN` y la paridad que valida `UpgradeScriptsTest`. Usar `PreparedSentence` y conservar `CATEGORY STANDARD`, `xxx999`, `TAX EXEMPT` y `TAX STANDARD`. |
| Cobertura conocida a cerrar | `UpgradeScriptsTest` y `SchemaConsistencyTest` todavía declaran `ENGINES` con los 5 motores originales (sin SQLite); al tocar esquemas, verificar también SQLite hasta que se amplíe la cobertura (pendiente de `PLAN-AJUSTES-2026-12-15`). |
| Idioma y licencia | Mantener `es_ES` por defecto (`AppConfig.loadDefault()` / `StartPOS.ensureDefaultSpanish()`, actualizando `*_es.properties`) y conservar cabeceras/atribuciones GPL v3 y la atribución a uniCenta/Jack Gerrard y al fork. |
| Gotchas operativos | Registrar manualmente cada `*Test.java` en `build.xml`; actualizar `start.sh`/`configure.sh` (classpath manual) si entran JARs en `lib/`; no usar `build_original.xml` ni BitRock. El instalador Windows empaqueta Temurin JDK 17 x86 (por las DLL RXTX de 32 bits). |

## 3. Ciclo de ejecución y verificación (local y CI)

1. Implementar cambios atómicos en la rama y registrar las pruebas nuevas en `build.xml`.
2. Ejecutar verificación local con JDK 17 (por ejemplo `JAVA_HOME=/opt/vendese/runtime` en este entorno):
   - `ant -f build.xml clean test dist` (o `test` / `jar` según el alcance).
   - Resultado de referencia al 2026-12-27: `OK (239 tests)` (50 suites), `BUILD SUCCESSFUL`, `APP_VERSION="3.93.0"` y bytecode 61.
3. Verificar la CI (`.github/workflows/`):
   - `ci.yml` → job `build` en `ubuntu-latest`, **solo JDK 17** (ya no existe JDK 8), con `ant -f build.xml clean test dist` y subida de `build/dist/*.zip`; job `installer-windows` en `windows-latest` con JDK 17, Ant + Inno Setup 6 y subida del `.exe`.
   - `security.yml` → Gitleaks en push/PR y OWASP Dependency-Check semanal/manual en modo reporte sobre `lib/`.
   - `kilo.yml` → agente manual `/kilo` y `/kc`, restringido a comentarios de owner/member/collaborator; revisar permisos mínimos y alcance de secrets (pendiente en `PLAN-AJUSTES-2026-12-15`).
   - Brecha conocida: la CI todavía no ejecuta una matriz PostgreSQL/MySQL con service containers; PostgreSQL se validó manualmente en Fase 0 del plan SaaS (2026-12-27).
4. Para actualizaciones sin instalador en Linux/macOS, validar el reemplazo de `vendese.jar` y el arranque con `./start.sh` usando Java 17+.

## 4. Validación headless en VM Windows 10 (`win10`)

- Operar `win10` con `virsh`, `vncdo` y OCR (`rapidocr_onnxruntime`) usando `docs/manual/vmwin10.sh` (`state`, `screen`, `click`, `type`, `key`, `cmd`, `run`, `log`, `progress`, `summary`) y el share `/opt/vms/compartidos` ↔ `\\192.168.122.1\compartidos`.
- Ejecutar `VENDESE_CLEAN_INSTALL_VM.bat` desde el share (vive fuera del repo y ya está actualizado para detectar solo JDK 17, con el parseo de versión de los `.bat` corregido). El flujo tiene 9 pasos: detección JDK/Ant/ISCC, cierre del POS, respaldo, sync de fuentes, `ant clean test dist`, instalador Inno, desinstalación, instalación silenciosa y verificación.
- Exigir `FINAL_RC=0` y revisar `vendese_clean_install.log`/`.summary`. Marcadores esperados para `3.93.0`: `VERSION=3.93.0`, `OK (239 tests)`, `BUILD SUCCESSFUL`, `OK vendese_3.93.0_windows_setup.exe`, `OK version instalada 3.93.0`.
- El respaldo previo de configuración/DB se guarda en `vm-backup/`; conservarlo hasta validar la instalación.
- Evitar caracteres problemáticos del `KEYMAP` de `vncdo` (`\ | ~ : @ win pageup/down`) usando `write` por stdin o keysym numérico.

## 5. Seguimiento de iniciativas activas y estado

**Estado base:** `3.93.0` (release publicado). Hitos cerrados recientes que enmarcan el seguimiento: `3.85.0` (calidad, allowlist funcional vacía), `3.86.x` (datos + fixes SQLite), `3.87.0`–`3.87.2` (paridad SQLite, SQLite por defecto, base FacturaSend y Compras MVP), `3.93.0` (`PLAN-JAVA-17-BASELINE`, JDK 17 único).

| Plan / iniciativa | Estado de referencia | Versión objetivo | Próximo control de seguimiento |
| :---- | :---- | :---- | :---- |
| `PLAN-INTEGRACION-OMNIFLOW-ECOSYSTEM` | `en_progreso` | `3.88.0` | Emisor/outbox y Fase 2 de pre-cuentas ya en `main`; cerrar E2E offline de 50 ventas, catálogo y verificaciones de Fases 2–3 |
| `PLAN-APERTURA-CAJA-2026-12-03` | `propuesto` | `3.89.0` | Autorización explícita, esquema en 6 motores y flujo de apertura/arqueo/cierre |
| `PLAN-SAAS-POSTGRESQL` | `diferido` | `3.90.0` | Reactivación solo con autorización explícita; Fase 0 auditada contra PostgreSQL 15.19 el 2026-12-27; faltan Fase 1 (pool/timeouts/CI), multi-tenant y empaquetado |
| `PLAN-FACTURACION-ELECTRONICA-FACTURASEND` | `en_progreso` | `3.91.0` | Fases 0 y 1.1/1.2 integradas en `3.87.1`; falta dispatcher/sondeo E2E, KuDE/QR y validación real en staging/VM |
| `PLAN-MODULO-LIGERO-COMPRAS-VENDESE` | `en_progreso` | `3.92.0` | Esquema y `DataLogicPurchases`/`SuppliersPanel` en `main` (`3.87.2`); falta UI completa de órdenes/recepción y validación VM |
| `PLAN-AJUSTES-2026-12-15` | `en_progreso` | sin línea propia | Revisado el 2026-12-27 sobre `3.93.0`: fases 0–1 cerradas, 2–3 parciales. Próximos controles: verificación SHA-256/firma en `UpdateService`; `SAVEPOINT`/`SKIP LOCKED`/`https://` obligatorio en outbox; CI con PostgreSQL/MySQL y cobertura SQLite en tests de esquema; revisar permisos `kilo.yml`; primer arranque con Administrator obligatorio; duplicidad `log4j`/`reload4j`; corregir README y respaldos (`.vendese.key`, migración y SQLite) |

## 6. Sincronización de release y cierre documental

- El versionamiento es `MAYOR.FEATURE.PATCH` (en este proyecto «cambio mayor» es el salto de `FEATURE`, no un `MAJOR` semver; `3.93.0` fue bump de `FEATURE` por retirar Java 8).
- Al autorizar un release, actualizar en el mismo cambio:
  - `AppLocal.APP_VERSION` en `src-pos/com/openbravo/pos/forms/AppLocal.java`;
  - `<property name="version" value="..."/>` en `build.xml`;
  - `#define MyAppVersion "..."` en `installer/vendese.iss`;
  - `BrandIdentityTest` (comprueba `APP_VERSION` y marca);
  - si cambia el esquema o el marcador de versión: scripts `*-upgrade-<versión_anterior>.sql` en los 6 motores, `DatabaseUpgradePlan.CHAIN`, `UpgradeScriptsTest` y `JRootApp` (`APPLICATIONS.VERSION` vs `APP_VERSION`);
  - `README.md` (y `ARCHITECTURE.md` si cambia arquitectura, versión o conteo de tests);
  - `ROADMAP.md`, `featurelist.json` y `docs/plans/ACTIVE.md` (estado, fecha y evidencia), además del plan de origen.
- Publicación y cierre:
  - antes de cerrar, CI de `main` en verde, `ant -f build.xml clean test dist` local/VM OK y evidencia vinculada (commits, tests, validaciones, release y assets);
  - solo pasar un plan a `cerrado` cuando se cumpla su DoD y estén sincronizados `ACTIVE.md`, `ROADMAP.md`/`featurelist.json` y `README.md`/`ARCHITECTURE.md` si aplica;
  - verificar el release: tag, notas, assets `vendese_<versión>_bin.zip`, `vendese_<versión>_src.zip` y `vendese_<versión>_windows_setup.exe`, tamaños/SHA-256 e instalación limpia en VM;
  - realizar `push` a `origin/main` o publicar releases únicamente bajo solicitud o autorización explícita.

## 7. Plantilla de bitácora semanal (copiar por corte)

- Rama / commit:
- Plan(es) y versión objetivo:
- JDK usado (debe ser 17+) y resultado local (`ant -f build.xml clean test dist` → tests/estado):
- Cambios e invariantes verificadas (seguridad, 6 motores SQL, `es_ES`, sin NetBeans, `source/target 17`):
- CI (workflow/run ID y estado, incluidos `security` si aplica):
- Validación VM (`FINAL_RC`, marcadores del log, `version instalada`, ruta del backup):
- Release/tag/activos (si aplica: nombres, tamaños, SHA-256):
- Pendientes, bloqueos y deuda de higiene (incluida cobertura SQLite en tests de esquema y CI PostgreSQL/MySQL):
- Sincronización documental (`ACTIVE.md`, `ROADMAP.md`, `featurelist.json`, `README.md`, `ARCHITECTURE.md`):

## 8. Mantenimiento de esta guía

- **DoD de la guía:** cada release actualiza el estado base (versión y commit), la tabla de iniciativas activas y los próximos controles; antes de usarla, contrastarla contra `AGENTS.md`/`ACTIVE.md`/`ROADMAP.md`.
- **Evidencia:** este documento no genera versión propia; su vigencia se verifica en cada cierre de release. Última revisión: 2026-12-27 sobre `main` `0d7c970` (`3.93.0`), 50 suites / 239 tests, `source/target 17`. Informe de seguimiento asociado: [`informe-estado-arte-2026-12-27.md`](informe-estado-arte-2026-12-27.md).
