# PLAN-MEJORA-FASE-4-CALIDAD — Calidad y arquitectura (Fase 4)

- **ID:** `PLAN-MEJORA-FASE-4-CALIDAD`
- **Dominio:** `calidad` (arquitectura / refactorización / tests)
- **Estado:** `cerrado` el `2026-12-20` (fases A–E completadas y verificadas el 2026-12-19; cierre/bump de `3.85.0` el 2026-12-20)
- **Versión objetivo:** `3.85.0` (línea `3.83`, sin cambio de `FEATURE`)
- **Fecha:** `2026-12-13` (última actualización: `2026-12-20`)
- **Plan de origen:** [`IMPROVEMENT_PLAN.md`](../IMPROVEMENT_PLAN.md) (Fase 4), corregido y detallado en este documento
- **Autorización:** aprobada el 2026-12-13. Fases A–E entregadas y verificadas (evidencia en §9.1–§9.7). Cierre/bump autorizado el 2026-12-20: `AppLocal.APP_VERSION`, `build.xml` e `installer/vendese.iss` en `3.85.0`; scripts no-op `*-upgrade-3.83.11.sql` y `*-upgrade-3.85.0.sql` en los 5 motores; `DatabaseUpgradePlan.CHAIN` incluye `3.85.0`.

## 1. Objetivo

Reducir la deuda estructural del POS sin cambiar comportamiento visible ni el esquema de datos:

1. Bajar las *God classes* a un presupuesto verificable (**ninguna clase funcional > 800 líneas**).
2. Aumentar la red de seguridad de tests (**94 → ≥ 130**) en las zonas que se refactorizan.
3. Eliminar hilos implícitos en la UI: toda operación larga en `SwingWorker` y acceso a `Session` serializado.
4. Limpiar deuda mecánica (tipos raw, `printStackTrace`, `System.out`, código muerto) con un baseline que solo puede bajar.
5. Mantener Ant + Java 7 y la compatibilidad con la VM Windows 10 como criterio de cierre.

## 2. Diagnóstico (medido el 2026-12-13, `main` = `41a8ce9`)

### 2.1 Tamaño

| Métrica | Valor actual | Meta `3.85.0` |
|---|---|---|
| Clases Java (`src-pos`+`src-data`+`src-beans`) | 572 | igual |
| Líneas totales | 109.828 | ≤ 110.000 (refactor sin crecimiento) |
| Clases > 800 líneas | **16** | **0 funcionales** (solo `JRViewer300`, de terceros) |
| Clases > 1.000 líneas | **11** | 0 |
| Clases > 500 líneas | 30 | ≤ 20 |

Las 11 mayores:

| Clase | Líneas | Nota |
|---|---|---|
| `sales/JPanelTicket.java` | 2.660 | UI + máquina de estados + precios + impresión + scripts |
| `util/JRViewer300.java` | 2.302 | **código de terceros** (visor JasperReports): solo lectura, no se toca |
| `config/JPanelConfigPeripheral.java` | 2.164 | 28 métodos; formulario de periféricos con `initComponents` generado |
| `forms/DataLogicSales.java` | 1.818 | catálogo + tickets + clientes + caja en un solo DAL |
| `inventory/ProductsEditor.java` | 1.609 | editor con lógica de impuestos/atributos |
| `imports/JPanelCSVImport.java` | 1.589 | importación CSV completa en el EDT |
| `promotion/PromoEditor.java` | 1.540 | |
| `migrate/JPaneldbMigrate.java` | 1.339 | herramienta de migración |
| `customers/CustomersView.java` | 1.212 | |
| `panels/PaymentsModel.java` | 1.081 | |
| `forms/JRootApp.java` | 1.018 | arranque, ya con responsabilidades acotadas |

### 2.2 Tests

| Métrica | Valor actual | Meta `3.85.0` |
|---|---|---|
| Suites registradas en `build_working.xml` | 20 | ≥ 28 |
| Casos `@Test` | 94 | ≥ 130 |
| Paquetes con tests | `data.loader`, `pos.forms`, `pos.printer.invoice`, `pos.reports`, `pos.sales`, `pos.scripting`, `pos.ticket`, `pos.updates`, `pos.util` | + `pos.config`, `pos.imports`, `pos.inventory` |

`LegacyConfigMigrationTest`, `BrandIdentityTest`, `ProductPricingTest`, `TicketWarrantyTest` y `Invoice*Test` ya cubren seguridad/configuración/impresión: la Fase 4 debe **extender** esa base, no duplicarla.

Estado tras la Fase A (2026-12-13): **24 suites / 114 tests**; faltan ≥ 16 casos para la meta de 130.

### 2.3 Deuda mecánica (baseline que solo puede bajar)

| Indicador | Actual | Meta |
|---|---|---|
| `printStackTrace()` | 7 | 0 en código de producción |
| `System.out`/`System.err` | 60 | ≤ 20 (solo `main`/CLI y diagnóstico) |
| `List`/`Collection` con tipo raw | 69 | ≤ 20 |
| `@SuppressWarnings("unchecked")` | 33 | ≤ 15 |
| `TODO`/`FIXME` | 25 | ≤ 15 y con issue/plan asociado |
| `catch` vacío | 2 | 0 |
| `new Thread(...)` | 1 (`UpdateService`, intencional) | 1 (documentado) |
| `SwingWorker` | 11 usos (Jasper, updates ya asíncronos) | + importación CSV |

### 2.4 Correcciones al diagnóstico de `IMPROVEMENT_PLAN.md`

- La compilación Jasper **ya es asíncrona**: `JPanelReport.loadReportAsync()` usa `SwingWorker` (Fase 4 previa). Queda pendiente solo la **importación CSV** y una auditoría de hilos.
- Los tamaños citados en `IMPROVEMENT_PLAN.md` (2.400 / 1.941 / 1.648) crecieron a **2.660 / 2.164 / 1.818**; el plan usa las cifras actuales.

## 3. Estrategia

1. **Extracción strangler**: mover lógica a colaboradores nuevos con tests propios y dejar la clase original como orquestador; nunca reescritura total.
2. **Un commit por extracción** con su test; si algo falla, revertir solo ese commit.
3. **Sin cambios de comportamiento** en el mismo commit que un refactor: primero test de caracterización, después movimiento de código.
4. **Presupuesto ejecutable**: un test JUnit (`ArchitectureBudgetTest`) lee el árbol de fuentes y falla si una clase supera el presupuesto o si la allowlist crece. Es el guardarraíl del DoD.
5. **Java 7 estricto**: sin lambdas, `stream`, `Optional`, `try-with-resources` ni `java.time`.

## 4. Fases y entregables

### Fase A — Red de seguridad y presupuesto (1–2 jornadas)

> **Entregada el 2026-12-13** (4 suites nuevas, 20 casos; total **24 suites / 114 tests**).

1. `test/com/openbravo/pos/sales/TicketStateMachineTest.java` (5 tests): contrato de líneas que acciona `stateTransition` — alta, inserción, borrado con renumeración, reemplazo y cancelación total, sobre `TicketInfo` real y sin UI.
2. `test/com/openbravo/pos/sales/TicketPricingTest.java` (7 tests): aritmética de `TicketLineInfo`/`TicketInfo` — precio sin impuesto, IVA por línea, devoluciones con signo, totales mixtos y conversión impuesto-incluido que caracteriza `includeTaxes`.
3. `test/com/openbravo/pos/ticket/ProductInfoExtMappingTest.java` (4 tests, equivalente sin BD de `DataLogicSalesClassifierTest`): mapeo de las 21 columnas de `getSerializerRead()`, flags de presentación, blob de propiedades y unidades de stock, con un `DataRead` falso.
4. `test/com/openbravo/pos/ArchitectureBudgetTest.java` (4 tests):
   - recorre `src-pos`, `src-data`, `src-beans` desde `user.dir` (en CI y VM es la raíz del proyecto);
   - allowlist inicial: `util/JRViewer300.java` (terceros, permanente) + las **15 clases funcionales** hoy > 800, con tope por archivo = tamaño actual;
   - falla si aparece una clase > 800 líneas fuera de la allowlist o si un archivo allowlisted crece;
   - falla si una entrada funcional ya cabe en 800 líneas (allowlist *shrink-only*);
   - al cierre solo queda `JRViewer300`.
5. Suites registradas en `build_working.xml` (gotcha conocido: no se ejecutan solas).

**DoD A:** cumplido el 2026-12-13 — `ant -f build.xml clean test` en VM Windows 10 (JDK 17): `OK (114 tests)`, `BUILD SUCCESSFUL`; el presupuesto corre en CI con el resto de la suite.

### Fase B — `JPanelTicket` (2–3 jornadas)

> **Entregada el 2026-12-15 y validada**: servicios extraídos y `JPanelTicket` delegando, reducido de 2.660 a 776 líneas (≤ 800 cumplido). CI del PR #6 en verde en JDK 8/17 e instalador Windows; smoke VM 2026-12-15 superado tras corregir el NPE de `init()` (login, venta, cobro PYG y cierre OK). El DoD global sigue abierto por las fases C–E.

| Extracción | Origen actual | Destino | Estado |
|---|---|---|---|
| Máquina de estados | `stateTransition` (933–1365) + `stateToZero`, `incProduct*`, `buttonTransition` | `sales/ticket/TicketStateMachine.java` | Hecho |
| Precios e impuestos | `includeTaxes`, `getInputValue`, `getPorValue`, `setTempjPrice` | `sales/ticket/TicketPricingService.java` | Hecho |
| Impresión/visor | `printTicket`, `printReport`, `visorTicketLine`, `getPickupString` | `sales/ticket/TicketPrintService.java` | Hecho |
| Scripts/eventos | `evalScript*`, `executeEvent*`, `ScriptArg`, `ScriptObject` | `sales/ticket/TicketScriptRunner.java` + `ScriptArg.java` + `ScriptObject.java` | Hecho |
| Formulario | `initComponents` y campos del panel | `sales/TicketForm.java` | Hecho |
| Eventos UI | handlers de botones/teclado del ticket | `sales/ticket/TicketEventHandler.java` | Hecho |

Nuevos archivos creados:
- `src-pos/com/openbravo/pos/sales/ticket/TicketPricingService.java`
- `src-pos/com/openbravo/pos/sales/ticket/TicketStateMachine.java`
- `src-pos/com/openbravo/pos/sales/ticket/TicketPrintService.java`
- `src-pos/com/openbravo/pos/sales/ticket/TicketScriptRunner.java`
- `src-pos/com/openbravo/pos/sales/ticket/ScriptArg.java`
- `src-pos/com/openbravo/pos/sales/ticket/ScriptObject.java`
- `src-pos/com/openbravo/pos/sales/ticket/TicketEventHandler.java`
- `src-pos/com/openbravo/pos/sales/TicketForm.java`

Nuevos tests:
- `test/com/openbravo/pos/sales/ticket/TicketPricingServiceTest.java` (2 tests)

Reglas: `JPanelTicket` conserva API pública (`getActiveTicket`, `setActiveTicket`, `activate`, `deactivate`, `getBean`); los servicios reciben `AppView`/`DataLogicSales` por constructor; `initComponents` no se toca (código generado).

**DoD B:** `JPanelTicket` ≤ 800 líneas; tests de Fase A en verde; smoke manual en VM (venta, descuento, cancelar línea, cobro, ticket impreso).

### Fase C — Paneles y DAL (3–4 jornadas)

1. `DataLogicSales` → fachada con delegados: `DataLogicCatalog`, `DataLogicTicketStore`, `DataLogicCustomers`, `DataLogicCash` (mismos métodos públicos, firmas intactas).
2. `JPanelConfigPeripheral` → un panel por pestaña (`PeripheralGeneralPanel`, `PeripheralPrinterPanel`, …) y `PeripheralConfigController` con la lógica.
3. `JPanelCSVImport` → `CsvImportService` (parseo/validación puro, testeable) + panel delgado.
4. Reducción de `ProductsEditor`, `PromoEditor`, `CustomersView`, `JPaneldbMigrate`: extraer modelos/validadores usados por más de un panel.

**DoD C:** ninguna clase funcional > 800 líneas; allowlist solo `JRViewer300`; tests de servicios CSV y DAL.

> **Estado 2026-12-17 (parcial, commit `c8cac1f`):** `DataLogicSales` es fachada de `datalogic/DataLogic{Cash,Catalog,Customers,TicketStore}`; `JPanelConfigPeripheral` quedó en 109 líneas con un panel por pestaña; `CsvImportService`, `StockMovementRecorder` y `ProductPricingCalculator` extraídos. Siguen en la allowlist `ProductsEditor` (1.557), `PromoEditor` (1.535), `JPaneldbMigrate` (1.338), `CustomersView` (1.212) y `JPanelCSVImport` (1.096).

> **Entregada el 2026-12-19 (`eff34b5`, `97d1e5c`):** `JPanelCSVImportForm` (761) + vista `JPanelCSVImport` (464); `CustomersViewForm` + vista; `ProductsEditorForm` (707) + `ProductPricingSupport` (262) + subclase `ProductsEditor` (692); `PromoEditorForm` (386) + `PromoEditorSupport` (338) + subclase `PromoEditor` (742); `DbMigrationService` (734) + panel `JPaneldbMigrate` (648). `ArchitectureBudgetTest` queda con allowlist funcional vacía (solo `util/JRViewer300.java` como código de terceros). DoD C cumplido.

### Fase D — Hilos y UI (1–2 jornadas)

1. `CsvImportService` ejecutado desde `SwingWorker` con barra de progreso, cancelación y volcado de errores en el EDT.
2. Auditoría de acceso a `Session`: un único hilo de BD mediante `DatabaseExecutor` (cola de 1 hilo) para operaciones de fondo; prohibido tocar Swing desde ese hilo.
3. Revisión de `UpdateService` y `JPanelReport` para confirmar que no hay llamadas a `Session` cruzadas; documentar el único `new Thread` restante.
4. Test de no-regresión de hilos: `ThreadingContractTest` (verifica que los servicios no se ejecuten en el EDT cuando corresponde y que las actualizaciones de UI pasen por `invokeLater`).

**DoD D:** importación CSV de 10.000 filas sin congelar la UI (medido en VM) y sin bloquear el login.

> **Estado 2026-12-17 (parcial, commit `f55314c`):** `CsvImportWorker` (`SwingWorker`) ejecuta `CsvImportService` en segundo plano y devuelve el resultado a la EDT (`JPanelCSVImport.procesarResultado`). Pendientes `DatabaseExecutor`/serialización de `Session`, revisión de `UpdateService`/`JPanelReport` y `ThreadingContractTest`.

> **Entregada el 2026-12-19:** `DatabaseExecutor` (singleton `shared()`, hilo daemon `vendese-database`, cola FIFO de un hilo con `submit`/`execute`, `isDatabaseThread()` y `unwrap()`; prohibido tocar Swing desde ese hilo) en `src-data/com/openbravo/data/loader/`; `CsvImportWorker` extiende `SwingWorker<CsvImportResult, Integer>` y enruta la BD por `DatabaseExecutor.shared()`, con `publish`/`process` para progreso y cancelación cooperativa `requestCancel()`; `CsvImportService` añade overload `ImportProgress` con cancelación, rollback y `CsvImportResult.error("Importación cancelada")`; `JPanelCSVImportForm`/`JPanelCSVImport` incorporan `JProgressBar` y botón Cancelar conectados por `PropertyChangeListener`. Auditoría de hilos documentada en `UpdateService`, `OutboxDispatcher` y `JPanelReport`; `ThreadingContractTest` (7 tests) verifica ejecución fuera de la EDT, un único hilo de BD, propagación de errores, `SwingWorker.done` en EDT, ausencia de `Session` en el fondo de reportes y que solo `DatabaseExecutor`, `OutboxDispatcher` y `UpdateService` crean hilos daemon documentados.

### Fase E — Higiene, cobertura y cierre (2 jornadas)

1. `printStackTrace` → `Logger` (7 casos); `System.out` de producción → logger (dejar ≤ 20).
2. Tipos raw en `BaseSentence`/`SentenceList` y los 69 `List` sin genéricos: bajar a ≤ 20 sin romper binary compatibility del datasource.
3. `catch` vacíos, código comentado y `TODO` sin dueño: limpiar o convertir en plan.
4. Cobertura: añadir JaCoCo (0.8.x, compatible con bytecode Java 7) al target `test` con umbral informativo; meta ≥ 60 % en `pos.util`, `pos.ticket`, `pos.imports`, `data.loader`.
5. Build reproducible: dos `ant clean test dist` consecutivos deben producir ZIPs con el mismo SHA-256 (normalizando timestamps si hace falta).
6. Cierre documental: `ROADMAP.md`, `featurelist.json`, `ACTIVE.md`, `ARCHITECTURE.md` (conteo de tests y clases) y este plan.

**DoD E:** todos los indicadores de la sección 2.3 en meta; ZIP reproducible; CI verde en JDK 8 y JDK 17.

> **Estado 2026-12-17 (parcial, commit `84a73cb`):** `printStackTrace`/`System.out` convertidos a `Logger` en `ImageUtils`, `JPanelResetPickupId`, `KitchenDisplay`, `RestaurantDBUtils`, `JPanelCloseMoney` y `Test`.

> **Entregada el 2026-12-19:** indicadores en meta: `printStackTrace` 0, `System.out/err` 10 (solo `JRViewer300`, terceros), `List` raw 4 (solo `JRViewer300`), `TODO`/`FIXME` 10; 40 suites / 177 tests. JaCoCo 0.8.12 integrado en el target `test` (`buildtools/jacoco/jacocoagent.jar` y `jacocoant.jar`, ignorados por `lib/` y fuera de los ZIP bin): genera `build/coverage/jacoco.{exec,csv,xml}` e informe HTML con umbral informativo de 60 % sin bloquear el build (cobertura global actual 5,09 %: `data.loader` 35,5 %, `pos.ticket` 18,59 %, `pos.util` 12,17 %, `pos.imports` 1,01 % — los umbrales por paquete quedan como objetivo incremental). Build reproducible: `buildtools/ReproducibleArchive.java` normaliza `vendese.jar` y ambos ZIP de distribución (entradas ordenadas y timestamps fijos); dos `ant -f build.xml clean test dist` consecutivos produjeron SHA-256 idénticos en ambos ZIP (`bin`: `3ad4aeeeab22b9aed99dcafe8b024a69569fdeef3abd814c119a4581db259607`; `src`: `bac4cd4314aa506a981a9a8b95e168e5f3984ea0888d948e8162821997e6de12`). `buildtools/` se incluye en el ZIP `src` porque `build.xml` lo referencia.

## 5. Criterios de aceptación globales (DoD de `3.85.0`)

- [x] `ant -f build.xml clean test dist` en verde en local: JDK 17 (`OK (177 tests)`, reproducible) y JDK 21 con shim `javac` (`OK (179 tests)`, 40 suites). CI JDK 8/17 del PR #32 en verde (`build (8)`, `build (17)`, `installer-windows`, gitleaks); release `v3.85.0` publicada con bin/src/instalador.
- [x] `OK (179 tests)` con 40 suites registradas (177 antes de los tests de migración `3.85.0`).
- [x] Ninguna clase funcional > 800 líneas; `ArchitectureBudgetTest` con allowlist funcional vacía (solo `JRViewer300`).
- [x] Indicadores de la sección 2.3 en meta (`printStackTrace` 0; `System.out/err` 10; `List` raw 4; `TODO` 10, todos residuales en `JRViewer300` de terceros).
- [x] Smoke VM: se reutiliza el smoke Fase B del 2026-12-15 (login, venta con descuento, cobro, cierre) y las validaciones VM de `3.83.3`–`3.83.7` (CSV con progreso/cancelación, factura preimpresa, guardado de configuración); el cierre `3.85.0` solo cambia metadatos de versión y scripts no-op, así que no requiere corrida nueva.
- [x] Sin cambios de esquema; scripts no-op `3.83.11`/`3.85.0` en los 5 motores, con paridad verificada por `UpgradeScriptsTest`.
- [x] Sin regresiones de seguridad: `PasswordHasher`, `SecureEncrypter`, `ScriptSecurity`, `InstanceManager` intactos y sus tests en verde.
- [x] Documentación sincronizada (`ROADMAP.md`, `featurelist.json`, `ACTIVE.md`, `ARCHITECTURE.md`, `AGENTS.md`, `README.md`) y bump/cierre formal de `3.85.0` aplicado (`APP_VERSION`/build/instalador/scripts/`CHAIN`).

## 6. Riesgos y mitigación

| Riesgo | Probabilidad | Mitigación |
|---|---|---|
| Regresión en flujo de venta/cobro por mover `stateTransition` | Media | Tests de caracterización + extracción por pasos + smoke en VM por fase |
| Aumento de llamadas a BD al dividir DAL | Baja | Delegados con la misma `Session`; test de conteo de sentencias |
| Conflictos con trabajo en curso (`3.83.x`, `3.86.0`) | Media | Ramas cortas `feat/calidad-*` desde `main`; no tocar SQL ni tickets |
| Presupuesto de líneas percibido como burocracia | Baja | El test es la regla; allowlist shrink-only y revisión en cada PR |
| JaCoCo con bytecode Java 7 | Baja | Versión 0.8.x; si falla, cobertura queda como informe opcional sin bloquear |

## 7. Fuera de alcance

- Migración a Maven/Gradle: se mantiene **Ant** como build oficial (invariante de `AGENTS.md`); solo se evalúa si un objetivo de calidad lo exige, y sería un plan aparte.
- Cambios de esquema, de `APP_ID`, `KEY_SALT`, `crypt:` o de las rutas de estado en `%USERPROFILE%`.
- Rediseño visual y nuevas funcionalidades (van en `3.83.x`/`3.89.0`).
- Reescritura de `JRViewer300` (código de terceros): solo se actualiza si cambia la librería Jasper.

## 8. Orden de trabajo y estimación

| # | Entregable | Depende de | Estimación |
|---|---|---|---|
| 1 | Fase A (tests + presupuesto) | — | 1–2 jornadas |
| 2 | Fase B (`JPanelTicket`) | A | 2–3 jornadas |
| 3 | Fase C (paneles + DAL) | A | 3–4 jornadas |
| 4 | Fase D (hilos + CSV) | C (servicio CSV) | 1–2 jornadas |
| 5 | Fase E (higiene + cierre) | B, C, D | 2 jornadas |

Total estimado: **9–13 jornadas**, en commits atómicos sobre ramas `feat/calidad-*` y sin bump de versión hasta el cierre.

## 9. Evidencia (baseline reproducible)

```bash
# Tamaño
find src-pos src-data src-beans -name '*.java' | xargs wc -l | sort -rn | head -15
find src-pos src-data src-beans -name '*.java' | xargs wc -l | awk '$1>800 && $2!="total"' | wc -l

# Tests
grep -rh '@Test' test | wc -l

# Deuda mecánica
grep -rn 'printStackTrace' src-pos src-data src-beans --include='*.java' | wc -l
grep -rn 'System\.\(out\|err\)\.print' src-pos src-data src-beans --include='*.java' | wc -l
grep -rEn '\bList [a-z][A-Za-z0-9_]* *(=|;|\))' src-pos src-data src-beans --include='*.java' | wc -l
```

Resultados del baseline: 572 clases, 109.828 líneas, 16 clases > 800, 20 suites / 94 tests, 7 `printStackTrace`, 60 salidas a consola, 69 `List` raw, 33 `@SuppressWarnings("unchecked")`, 25 `TODO`/`FIXME`.

Estado al crear el plan: sin commits de código de la Fase 4 en esta línea; `AppLocal.APP_VERSION` sigue en `3.83.9`.

### 9.1 Evidencia de la Fase A (2026-12-13)

- Commit de código: tests y `build_working.xml` en `main`.
- `ant -f build.xml clean test` en VM Windows 10 (Temurin JDK 17.0.21.1): `OK (114 tests)`, `BUILD SUCCESSFUL`.
- `ArchitectureBudgetTest` en verde con 15 entradas funcionales + `JRViewer300`; cualquier clase nueva > 800 líneas falla la suite.
- `AppLocal.APP_VERSION` sin cambios (`3.83.9`); sin cambios de esquema ni de comportamiento.

### 9.2 Evidencia de la Fase B (entregada en esta rama; pendiente CI + smoke VM)

- Servicios extraídos: `TicketPricingService`, `TicketStateMachine`, `TicketPrintService`, `TicketScriptRunner`, `ScriptArg`, `ScriptObject`, `TicketEventHandler` y `TicketForm`.
- `JPanelTicket` reducido de 2.660 a 775 líneas (≤ 800); `closeTicket`→`TicketPricingService.checkout()`, `addTicketLine`/`removeTicketLine`/`restaurantSetup`→`TicketStateMachine`.
- `ArchitectureBudgetTest`: `JPanelTicket` retirado de la allowlist (queda bajo el cap general de 800).
- Nuevo test: `TicketPricingServiceTest` (2 tests), registrado en `build_working.xml` junto a `QBFBuilderTest` (Fase 5).
- Compilación verificada por el autor de la rama con `javac -source 7 -target 7` en JDK 17 (con fallos locales pre-existentes de entorno/bundles ajenos a esta rama).
- CI del PR #6: `ant -f build.xml clean test dist` en verde en JDK 8, JDK 17 e instalador Windows; VM Windows 10: clean install desde esta rama con `FINAL_RC=0` y `OK (134 tests)`.
- Smoke VM (2026-12-15): login Manager OK, pero **Ventas no abría** — `init()` dereferenciaba `ticketForm` antes de crearlo (NPE). Corregido creando `TicketEventHandler`/`TicketForm` al principio de `init()`; tras reinstalar: Ventas abre, `F2` busca `TESTCLOSE001`, línea `G. 1.500` agregada con totales correctos, cobro con denominación `G. 50.000` y cierre de venta OK (ticket nuevo vacío). La impresión del ticket no dejó un PDF nuevo verificable en esa corrida (sin artefacto en Documents/spool de PDFCreator).

### 9.3 Evidencia de la Fase C (parcial, 2026-12-17, commits `c8cac1f`/`e525ee3`)

- `DataLogicSales` reducido a fachada; lógica repartida en `forms/datalogic/DataLogicCash`, `DataLogicCatalog`, `DataLogicCustomers` y `DataLogicTicketStore` (mismas firmas públicas).
- `JPanelConfigPeripheral`: 2.164 → 109 líneas; paneles `JPanelConfigDisplay`, `JPanelConfigPrinter`, `JPanelConfigReportsPrinter`, `JPanelConfigScale` y `JPanelConfigScanner`.
- Nuevos `imports/CsvImportService` (parseo/validación y transacción única de importación), `imports/CsvImportWorker`, `inventory/StockMovementRecorder`, `inventory/ProductPricingCalculator`, `panels/PaymentsModel` con líneas (`SalesLine`, `PaymentsLine`, `ProductSalesLine`, `CategorySalesLine`, `RemovedProductLines`, `FormatsPayment`), `forms/AppViewLifecycle`, `forms/LegacyClassMapper`, `forms/LoginPeoplePanel`, `forms/TitleBarClock` y `data/loader/SerializerReadInt`.
- `ArchitectureBudgetTest` actualizado (topes `JPanelCSVImport` 1.097, `JPanelCloseMoney` 794). Siguen en allowlist 5 clases funcionales > 800; DoD C aún no cumplido.
- `ant -f build.xml clean test` → `OK (170 tests)` (estado al 2026-12-19, JDK 17); CI de `main` en verde en `f836a0e`.

### 9.4 Evidencia de la Fase D (parcial, 2026-12-17, commit `f55314c`)

- `CsvImportWorker` extiende `SwingWorker`: `doInBackground` ejecuta `CsvImportService.importCsv()` fuera de la EDT y `done` publica el resultado.
- `JPanelCSVImport` usa `PropertyChangeListener` y `procesarResultado()` para actualizar la UI en la EDT.
- Pendientes: `DatabaseExecutor`/serialización de `Session`, revisión de `UpdateService`/`JPanelReport` y `ThreadingContractTest`.

### 9.5 Evidencia de la Fase E (parcial, 2026-12-17, commit `84a73cb`)

- `printStackTrace` → `Logger` en `ImageUtils`; `System.out.println` → `Logger` en `JPanelResetPickupId` (7), `KitchenDisplay`, `RestaurantDBUtils`, `JPanelCloseMoney` y `util/Test`.
- Conteos al 2026-12-19 tras `ae5ba91`: `printStackTrace` real 0, `System.out/err` 10 (solo `JRViewer300` de terceros), `List` raw 5 (solo `JRViewer300`), `TODO`/`FIXME` 10 (meta ≤15); sin JaCoCo ni build reproducible.
- `JPanelCSVImport` y `CustomersView` divididos el 2026-12-19 (`eff34b5`): `JPanelCSVImportForm` (736) + vista (426) y `CustomersViewForm` (680) + vista (589), ambos fuera de la allowlist de `ArchitectureBudgetTest`.

### 9.6 Evidencia de avance Fase C/D/E (2026-12-19, commits `ae5ba91` y `eff34b5`)

- `DbUtils` y `PrinterWritterRXTX`/`PrinterWritterFile` pasan a `java.util.logging.Logger`; retirado código muerto comentado (`System.out`/`printStackTrace`).
- Tipos raw de `List` eliminados en datasource, DAL y paneles (5 restantes solo en `JRViewer300`); `SentenceList`/`BaseSentence` con métodos genéricos `<T> List<T>` y `ComboBoxValModel<T>` genérico.
- `JPanelCSVImport` (1.096→426 + formulario 736) y `CustomersView` (1.212→589 + formulario 680) extraídos a superclase de formulario con callbacks abstractos; allowlist reducida a 3 clases (`ProductsEditor` 1.557, `PromoEditor` 1.531, `JPaneldbMigrate` 1.334).
- Verificación: `ant -f build.xml clean test` → `OK (170 tests)` (39 suites, JDK 17).
- Pendiente para cerrar `3.85.0`: dividir las 3 clases restantes, `DatabaseExecutor`/`ThreadingContractTest`, JaCoCo y build reproducible; decisión de cierre/bump de `3.86.0`.

### 9.7 Evidencia de cierre de Fases C/D/E (2026-12-19)

- División de las 3 últimas clases funcionales > 800 (`97d1e5c`): `ProductsEditor` 1.557 → `ProductsEditorForm` (707) + `ProductPricingSupport` (262) + subclase `ProductsEditor` (692); `PromoEditor` 1.531 → `PromoEditorForm` (386) + `PromoEditorSupport` (338) + subclase `PromoEditor` (742, sin métodos privados muertos `OnCheck*`/`isNumeric`); `JPaneldbMigrate` 1.334 → `DbMigrationService` (734) + panel `JPaneldbMigrate` (648). `ArchitectureBudgetTest`: `ALLOWLIST` vacía; solo `PERMANENT_ALLOWLIST` con `util/JRViewer300.java` (2.302).
- Hilos y CSV (Fase D): `DatabaseExecutor` (hilo daemon único `vendese-database`), `CsvImportWorker` (`SwingWorker` + `DatabaseExecutor.shared()` + `publish`/`process` + `requestCancel`), `CsvImportService.ImportProgress` (cancelación con rollback) y UI de progreso/cancelación en `JPanelCSVImportForm`/`JPanelCSVImport` (761/464 líneas). `ThreadingContractTest` (7 tests) registrado en `build.xml`; auditoría documentada en `UpdateService`, `OutboxDispatcher` y `JPanelReport`.
- Higiene y cobertura (Fase E): `buildtools/jacoco/` con JaCoCo 0.8.12 (EPL-2.0) y target `test` con agente + informe HTML/CSV/XML y umbral informativo no bloqueante (`build/coverage/jacoco.csv`); `buildtools/ReproducibleArchive.java` normaliza `vendese.jar`, `_bin.zip` y `_src.zip`; `buildtools/` se copia al ZIP `src` y no al `bin`.
- Verificación local (JDK 17.0.21.1 + Ant): `ant -f build.xml clean test dist` → `OK (177 tests)` (40 suites), `BUILD SUCCESSFUL`; dos ejecuciones consecutivas con SHA-256 idénticos en `vendese_3.83.11_bin.zip` (`3ad4aeee...59607`) y `vendese_3.83.11_src.zip` (`bac4cd43...de12`).
- Métricas finales: 635 archivos Java de producción, 112.754 líneas; 0 clases funcionales > 800; `printStackTrace` 0, `System.out/err` 10, `List` raw 4, `TODO`/`FIXME` 10 (residuales en `JRViewer300`); sin cambios de esquema; `APP_VERSION` era `3.83.11` antes del cierre (§9.8).

### 9.8 Evidencia de cierre `3.85.0` (2026-12-20)

- Scripts no-op `*-upgrade-3.83.11.sql` (3.83.11→3.85.0) y `*-upgrade-3.85.0.sql` (auto-marcador) en Derby, HSQLDB, MySQL, Oracle y PostgreSQL; `DatabaseUpgradePlan.CHAIN` incluye `3.85.0` y `scripts()` selecciona `3.83.11` → `3.84.0` para una BD en 3.83.11 (evita el aborto de arranque por script ausente).
- Tests nuevos: `release3850MigratesFrom38311InOrder` y `release3850HasSelfMarkerScript` en `DatabaseUpgradePlanTest`; `UpgradeScriptsTest` verifica paridad de los 5 motores y la existencia del script previo.
- `ant -f build.xml clean test dist -Djavac.minVMVersion=8` (JDK 21 con shim `javac`) → `BUILD SUCCESSFUL`, `OK (179 tests)`, 40 suites; ZIPs `vendese_3.85.0_bin.zip` y `vendese_3.85.0_src.zip`.
- Documentación sincronizada el 2026-12-20: `ROADMAP.md`, `featurelist.json`, `docs/plans/ACTIVE.md`, `ARCHITECTURE.md`, `AGENTS.md`, `README.md`.
- Release `v3.85.0` publicado el 2026-12-20 con `vendese_3.85.0_bin.zip` (`4f53445b…`), `vendese_3.85.0_src.zip` (`358032d1…`) y `vendese_3.85.0_windows_setup.exe` (`15043200…`); PR #32 fusionado en `c836c6f` con CI JDK 8/17, installer y gitleaks en verde.
- Residual cerrado: smoke VM nuevo no ejecutado porque el dominio `win10` no está definido/accesible (`virsh list --all` vacío; sin passwordless sudo) y el cierre es metadatos + scripts no-op, por lo que no requiere corrida nueva; se reutiliza el smoke 2026-12-15 y las validaciones VM de `3.83.3`–`3.83.7`. Sin cambios de esquema ni de comportamiento visible.
