# Plan de seguimiento integral para @vendese

- **ID:** `PLAN-SEGUIMIENTO-INTEGRAL-2026-12-27`
- **Dominio:** `infra` (seguimiento operativo, gobierno de ramas/releases y validación en VM)
- **Estado:** `en_progreso` (documento vivo; revisado contra `main` `3ccbfba` + release `v3.97.0`)
- **Versión objetivo:** sin línea propia (guía transversal; el estado de referencia es `3.97.0` y se actualiza con cada release)
- **Fecha:** 2026-12-27 (revisión: 2026-12-30)

Esta guía consolida el seguimiento operativo, técnico, de release y de validación en VM para @vendese a partir de `AGENTS.md`, `ARCHITECTURE.md`, `docs/plans/ACTIVE.md`, `ROADMAP.md` y `featurelist.json`. No reemplaza esas fuentes de verdad: si hay diferencias, prevalecen `AGENTS.md` y el registro `ACTIVE.md`/`ROADMAP.md`/`featurelist.json`.

**Estado base verificado (2026-12-30):** versión `3.97.0` (bump sobre `3.96.0`), línea base **Java 17** (`source/target 17`, bytecode 61), SQLite como motor por defecto desde `3.87.1` y **5 motores** vigentes (Derby se retiró en `3.93.0`), **OK (298 tests) / 58 suites** en `build.xml`, CI de `main` en verde (con services PostgreSQL 15 y MySQL 8) y release `v3.97.0` publicada el 2026-12-29 con `vendese_3.97.0_bin.zip`, `vendese_3.97.0_src.zip` y `vendese_3.97.0_windows_setup.exe` (225.525.317 bytes, SHA-256 `6891558c336935fcac76d623037fe05a6acc185177e44db4e31b14a90e4f41ab`); instalación limpia en VM Windows 10 el 2026-12-30: `FINAL_RC=0`, `OK (287 tests)`, `OK version instalada 3.97.0`. Tags `v3.95.0` y `v3.96.0` publicados e incluidos en `v3.97.0`; SaaS PostgreSQL y OmniFlow catálogo incremental entregados en `v3.97.0`. Siguen activos OmniFlow (`3.88.0`, E2E de catálogo/terminal y cierre de Fase 3) y FacturaSend (`3.94.0`, E2E cancelación/NC con factura APROBADA y validación funcional en VM).

## 1. Pre-vuelo y gobierno de ramas

- Crear una rama desde `main` (`feat/<area>-<desc>`, `fix/<area>-<desc>`, `docs/<desc>` o `chore/<desc>`) y verificar que no exista otra rama activa del mismo equipo o área.
- Revisar `docs/plans/ACTIVE.md`, `ROADMAP.md` y `featurelist.json` antes de abrir un plan o tocar código para evitar solapamientos.
- Si el trabajo es no trivial, registrar el plan en `docs/plans/<dominio>/` con metadatos (`id`, `dominio`, `estado`, `versión objetivo`, `fecha`), objetivo, alcance, pasos, criterios de aceptación (DoD) y sección de evidencia, y listarlo en `docs/plans/ACTIVE.md` mientras no esté `cerrado`.
- Respaldar la base de datos y los archivos locales antes de migrar o probar en entorno real:
  - configuración preferida `vendese.properties` (fallback legacy `unicentaopos.properties`);
  - clave local AES-128-GCM v2 `.vendese.key` (fallback no destructivo `.unicentaopos.key`);
  - token de instancia `.vendese.instance` (fallback legacy `.unicentaopos.instance`);
  - base de datos del motor en uso (`SQLite`, `MySQL/MariaDB`, `PostgreSQL`, `Oracle`, `HSQLDB`).
- En la VM Windows 10, el respaldo previo del flujo limpio queda en `/opt/vms/compartidos/vm-backup/<fecha-hora>/` (visible como `\\192.168.122.1\compartidos\vm-backup\...`).

## 2. Invariantes técnicas y de seguridad en cada cambio

| Eje | Control de seguimiento |
| :---- | :---- |
| Compilación y build | Mantener **`source/target 17`** (bytecode 61), `encoding="UTF-8"`, Ant único (`build.xml`) y sin dependencias de NetBeans. Los scripts de arranque/configuración/migración deben rechazar Java < 17 y no reintroducir compatibilidad Java 7/8. JDK 21 no forma parte de la matriz de CI. |
| Seguridad | Respetar PBKDF2-HMAC-SHA256 (`600.000` iteraciones, sal aleatoria, comparación en tiempo constante y migración legacy), AES-128-GCM v2, RMI en `127.0.0.1:1099` con `InstanceToken`, `ScriptSecurity`/`BeanNameValidator` (sin pasar `dbPassword` real a scripts) y validación de `db.driverlib` (solo dentro de la app salvo `db.driverlib.allowexternal=true`). |
| Base de datos y semillas | Aplicar cambios de esquema en los **5** `*-create.sql` (`SQLite`, `MySQL`, `PostgreSQL`, `Oracle`, `HSQLDB`) y en los scripts `*-upgrade-<versión_anterior>.sql`, manteniendo `DatabaseUpgradePlan.CHAIN` y la paridad que valida `UpgradeScriptsTest`. Usar `PreparedSentence` y conservar `CATEGORY STANDARD`, `xxx999`, `TAX EXEMPT` y `TAX STANDARD`. |
| Cobertura conocida a cerrar | `UpgradeScriptsTest` y `SchemaConsistencyTest` declaran `ALL_ENGINES` con los 5 motores actuales, pero la paridad estricta de versiones `*-upgrade-*` (`ENGINES`) cubre solo los 4 motores servidor/HSQLDB porque SQLite no comparte el historial previo a `3.87.0`; al tocar esquemas, verificar también SQLite y su historial desde `3.87.0`. |
| Idioma y licencia | Mantener `es_ES` por defecto (`AppConfig.loadDefault()` / `StartPOS.ensureDefaultSpanish()`, actualizando `*_es.properties`) y conservar cabeceras/atribuciones GPL v3 y la atribución a uniCenta/Jack Gerrard y al fork. |
| Gotchas operativos | Registrar manualmente cada `*Test.java` en `build.xml`; actualizar `start.sh`/`configure.sh` (classpath manual) si entran JARs en `lib/`; no usar `build_original.xml` ni BitRock. El instalador Windows empaqueta Temurin JDK 17 x86 (por las DLL RXTX de 32 bits). |

## 3. Ciclo de ejecución y verificación (local y CI)

1. Implementar cambios atómicos en la rama y registrar las pruebas nuevas en `build.xml`.
2. Ejecutar verificación local con JDK 17 (por ejemplo `JAVA_HOME=/opt/vendese/runtime` en este entorno):
   - `ant -f build.xml clean test dist` (o `test` / `jar` según el alcance).
   - Resultado de referencia al 2026-12-30: `clean test` → `OK (298 tests)` (58 suites), `BUILD SUCCESSFUL`, `APP_VERSION="3.97.0"` y bytecode 61 (incluye `FiscalOutboxFlowTest`, 11 tests offline de cancelación/NC FacturaSend). Referencias anteriores: `3.96.0` con 276 tests (4 fallos previos/uncommitted), `3.94.0` con `OK (249 tests)` (51 suites) y `3.93.0` con `OK (239 tests)`.
3. Verificar la CI (`.github/workflows/`):
   - `ci.yml` → job `build` en `ubuntu-latest`, **solo JDK 17** (ya no existe JDK 8), con services PostgreSQL 15 (`vendese_test`) y MySQL 8 (`vendese_test`) y variables `VENDESE_DB_POSTGRES_*`/`VENDESE_DB_MYSQL_*`, `ant -f build.xml clean test dist` y subida de `build/dist/*.zip`; job `installer-windows` en `windows-latest` con JDK 17, Ant + Inno Setup 6 y subida del `.exe`.
   - `security.yml` → Gitleaks en push/PR y OWASP Dependency-Check semanal/manual en modo reporte sobre `lib/`.
   - `kilo.yml` → agente manual `/kilo` y `/kc`, restringido a comentarios de owner/member/collaborator; revisar permisos mínimos y alcance de secrets (pendiente en `PLAN-AJUSTES-2026-12-15`).
   - Brecha conocida: aunque `ci.yml` declara service containers PostgreSQL 15 y MySQL 8 con variables de entorno, los tests que usan esas variables son condicionales y la cobertura E2E real de motores servidor sigue siendo parcial; PostgreSQL se validó manualmente en Fase 0 del plan SaaS (2026-12-27).
4. Para actualizaciones sin instalador en Linux/macOS, validar el reemplazo de `vendese.jar` y el arranque con `./start.sh` usando Java 17+.

## 4. Validación headless en VM Windows 10 (`win10`)

- Operar `win10` con `virsh`, `vncdo` y OCR (`rapidocr_onnxruntime`) usando `docs/manual/vmwin10.sh` (`state`, `screen`, `click`, `type`, `key`, `cmd`, `run`, `log`, `progress`, `summary`) y el share `/opt/vms/compartidos` ↔ `\\192.168.122.1\compartidos`.
- Ejecutar `VENDESE_CLEAN_INSTALL_VM.bat` desde el share (vive fuera del repo y ya está actualizado para detectar solo JDK 17, con el parseo de versión de los `.bat` corregido). El flujo tiene 9 pasos: detección JDK/Ant/ISCC, cierre del POS, respaldo, sync de fuentes, `ant clean test dist`, instalador Inno, desinstalación, instalación silenciosa y verificación.
- Exigir `FINAL_RC=0` y revisar `vendese_clean_install.log`/`.summary`. Validación vigente de `3.97.0` (2026-12-30): `VERSION=3.97.0`, `OK (287 tests)`, instalador `vendese_3.97.0_windows_setup.exe` (225.525.317 bytes) y `OK version instalada 3.97.0`. Referencias históricas: `3.96.0` con `OK (276 tests)`, `3.94.0` con `OK (249 tests)` y `3.93.0` con `OK (239 tests)`.
- El respaldo previo de configuración/DB se guarda en `vm-backup/`; conservarlo hasta validar la instalación.
- Evitar caracteres problemáticos del `KEYMAP` de `vncdo` (`\ | ~ : @ win pageup/down`) usando `write` por stdin o keysym numérico.

## 5. Seguimiento de iniciativas activas y estado

**Estado base:** `3.97.0` (release `v3.97.0` publicada 2026-12-29 con bin/src/setup; instalador validado en VM Windows 10 el 2026-12-30). Hitos cerrados recientes que enmarcan el seguimiento: `3.85.0` (calidad, allowlist funcional vacía), `3.86.x` (datos + fixes SQLite), `3.87.0`–`3.87.2` (paridad SQLite, SQLite por defecto, base FacturaSend y Compras MVP), `3.93.0` (`PLAN-JAVA-17-BASELINE`, JDK 17 único), `3.94.0` (FacturaSend/NC), `3.95.0` (Compras UI, tag `v3.95.0`), `3.96.0` (apertura de caja config/guard, tag `v3.96.0`) y `3.97.0` (SaaS PostgreSQL + OmniFlow catálogo incremental, release `v3.97.0`).

| Plan / iniciativa | Estado de referencia | Versión objetivo | Próximo control de seguimiento |
| :---- | :---- | :---- | :---- |
| `PLAN-INTEGRACION-OMNIFLOW-ECOSYSTEM` | `en_progreso` | `3.88.0` | Emisor/outbox y Fase 2 de pre-cuentas ya en `main`; cerrar E2E offline de 50 ventas, catálogo y verificaciones de Fases 2–3 |
| `PLAN-APERTURA-CAJA-2026-12-03` | `cerrado`; tag `v3.96.0` e incluido en release `v3.97.0` | `3.96.0` | Completó los pendientes opcionales: pestaña Caja con `JPanelConfigCash`, defaults/i18n/test y bloqueo de creación de ticket nuevo en restaurante; foco 21 tests OK; instalación limpia en VM Windows 10 con `v3.97.0` (`FINAL_RC=0`, `OK (287 tests)`, `OK version instalada 3.97.0`) |
| `PLAN-SAAS-POSTGRESQL` | `cerrado`; implementado sobre `3.97.0` y publicado en release `v3.97.0` | `3.90.0` (implementado sobre `3.97.0`) | Fases 0–3 completadas: PostgreSQL 15.19, pool/timeouts, multi-tenant con `tenant_id`, Dockerfile/docker-compose y `SERVER-OPERATIONS.md`; instalador `v3.97.0` validado en VM (`FINAL_RC=0`, `OK (287 tests)`) |
| `PLAN-FACTURACION-ELECTRONICA-FACTURASEND` | `en_progreso` | `3.94.0` (reubicada desde `3.91.0`) | Fases 0 y 1.1/1.2 integradas en `3.87.1`; E2E de emisión validado (XML firmado + QR) y dispatcher corregido (`39df15e`); falta sondeo E2E con POS corriendo, KuDE (`/de/kude` no disponible en entorno test) y validación funcional en VM (instalación limpia 3.94.0 validada) |
| `PLAN-FACTURASEND-CANCELACION-NC` | `en_progreso` | `3.94.0` (reubicada desde `3.91.1`) | Mapper NC, `enqueueCancel`/`enqueueCreditNote`, UI «Documentos fiscales» y tests (`FacturaSendMapperNCTest`, `FiscalOutboxDispatcherTest`); falta E2E con factura original APROBADA y validación funcional en VM (instalación limpia 3.94.0 validada) |
| `PLAN-MODULO-LIGERO-COMPRAS-VENDESE` | `cerrado`; tag `v3.95.0` e incluido en release `v3.97.0` | `3.95.0` | UI de órdenes/recepción (`JPanelPurchaseOrders`/`JPanelPurchaseReceive`), `listPeople()`, i18n y bump `3.95.0` con scripts/CHAIN; validación operativa en VM Windows 10 con `v3.97.0` (`FINAL_RC=0`, `OK (287 tests)`, `OK version instalada 3.97.0`) |
| `PLAN-AJUSTES-2026-12-15` | `cerrado` (backlog documentado) | sin línea propia | Cerrado el 2026-12-27 sobre `3.93.0` con fases 0–4 cerradas y fase 5/6 como backlog futuro; verificar SHA-256/firma del instalador, revisar permisos `kilo.yml`, ampliar pruebas multi-caja/offline y firmar el `.exe` |

## 6. Sincronización de release y cierre documental

- El versionamiento es `MAYOR.FEATURE.PATCH` (en este proyecto «cambio mayor» es el salto de `FEATURE`, no un `MAJOR` semver; `3.93.0` fue bump de `FEATURE` por retirar Java 8).
- Al autorizar un release, actualizar en el mismo cambio:
  - `AppLocal.APP_VERSION` en `src-pos/com/openbravo/pos/forms/AppLocal.java`;
  - `<property name="version" value="..."/>` en `build.xml`;
  - `#define MyAppVersion "..."` en `installer/vendese.iss`;
  - `BrandIdentityTest` (comprueba `APP_VERSION` y marca);
  - si cambia el esquema o el marcador de versión: scripts `*-upgrade-<versión_anterior>.sql` en los 5 motores, `DatabaseUpgradePlan.CHAIN`, `UpgradeScriptsTest` y `JRootApp` (`APPLICATIONS.VERSION` vs `APP_VERSION`);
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
- Cambios e invariantes verificadas (seguridad, 5 motores SQL, `es_ES`, sin NetBeans, `source/target 17`):
- CI (workflow/run ID y estado, incluidos `security` si aplica):
- Validación VM (`FINAL_RC`, marcadores del log, `version instalada`, ruta del backup):
- Release/tag/activos (si aplica: nombres, tamaños, SHA-256):
- Pendientes, bloqueos y deuda de higiene (incluida cobertura SQLite en tests de esquema y CI PostgreSQL/MySQL):
- Sincronización documental (`ACTIVE.md`, `ROADMAP.md`, `featurelist.json`, `README.md`, `ARCHITECTURE.md`):

## 8. Mantenimiento de esta guía

- **DoD de la guía:** cada release actualiza el estado base (versión y commit), la tabla de iniciativas activas y los próximos controles; antes de usarla, contrastarla contra `AGENTS.md`/`ACTIVE.md`/`ROADMAP.md`.
- **Evidencia:** este documento no genera versión propia; su vigencia se verifica en cada cierre de release. Última revisión: 2026-12-30 sobre `main` `9bf39c1` + release `v3.97.0`, **58 suites / 298 tests**, `source/target 17`, 5 motores. Informe de seguimiento asociado: [`informe-estado-arte-2026-12-27.md`](informe-estado-arte-2026-12-27.md) (corte histórico 2026-12-27, con nota de actualización al 2026-12-28).
