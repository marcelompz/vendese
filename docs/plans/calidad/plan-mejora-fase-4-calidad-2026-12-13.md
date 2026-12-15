# PLAN-MEJORA-FASE-4-CALIDAD — Calidad y arquitectura (Fase 4)

- **ID:** `PLAN-MEJORA-FASE-4-CALIDAD`
- **Dominio:** `calidad` (arquitectura / refactorización / tests)
- **Estado:** `en_progreso`
- **Versión objetivo:** `3.85.0` (línea `3.83`, sin cambio de `FEATURE`)
- **Fecha:** `2026-12-13`
- **Plan de origen:** [`IMPROVEMENT_PLAN.md`](../IMPROVEMENT_PLAN.md) (Fase 4), corregido y detallado en este documento
- **Autorización:** aprobada el 2026-12-13. Fase A entregada; Fase B en curso (incremento de precios/impresión el 2026-12-14, ver §9.2). Sin bump de `AppLocal.APP_VERSION` (sigue `3.83.10`) hasta el cierre de la versión.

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

| Extracción | Origen actual | Destino |
|---|---|---|
| Máquina de estados | `stateTransition` (933–1365) + `stateToZero`, `incProduct*`, `buttonTransition` | `sales/ticket/TicketStateMachine.java` |
| Precios e impuestos | `includeTaxes`, `getInputValue`, `getPorValue`, `setTempjPrice` | `sales/ticket/TicketPricingService.java` |
| Impresión/visor | `printTicket`, `printReport`, `visorTicketLine`, `getPickupString` | `sales/ticket/TicketPrintService.java` |
| Scripts/eventos | `evalScript*`, `executeEvent*`, `ScriptArg`, `ScriptObject` | `sales/ticket/TicketScriptRunner.java` |

Reglas: `JPanelTicket` conserva API pública (`getActiveTicket`, `setActiveTicket`, `activate`, `deactivate`, `getBean`); los servicios reciben `AppView`/`DataLogicSales` por constructor; `initComponents` no se toca (código generado).

**DoD B:** `JPanelTicket` ≤ 800 líneas; tests de Fase A en verde; smoke manual en VM (venta, descuento, cancelar línea, cobro, ticket impreso).

> **Incremento B1 (2026-12-14, rama `feat/calidad-jpanelticket-refactor`):** extraídos `TicketPricingService` (conversión de impuestos, `parseInputValue`, `parsePorValue`, `formatTempPrice`) y `TicketPrintService` (formateo del pickup id de `getPickupString`), con 18 tests nuevos de caracterización; `JPanelTicket` delega conservando firmas y API pública, se eliminó el método muerto sin usos `excludeTaxes`, y se retiraron los scaffolding vacíos sin uso `TicketStateMachine`/`TicketScriptRunner` (recuperables desde `a64c2cb`). `JPanelTicket` baja de 2.660 a 2.635 líneas (tope actualizado en `ArchitectureBudgetTest`). Quedan en B: máquina de estados (`stateTransition`), impresión/scripting completos y el smoke en VM; el DoD B no está cerrado.
>
> **Incremento B2 (2026-12-14, mismo PR #4):** las 5 divisiones inline restantes `amount / (1.0 + tax.getRate())` (precio variable en `addTicketLine`, `incProductByCodePrice` y las tres del código de barras variable/peso de `stateTransition`) pasan por `TicketPricingService` (`netValue`/`netFromTaxIncluded`); ya nadie desreferencia el impuesto sin comprobar nulos en el panel (categoría desconocida = tasa 0, antes NPE). 2 tests nuevos; `JPanelTicket` queda en 2.631 líneas (tope actualizado). Ver §9.3.

### Fase C — Paneles y DAL (3–4 jornadas)

1. `DataLogicSales` → fachada con delegados: `DataLogicCatalog`, `DataLogicTicketStore`, `DataLogicCustomers`, `DataLogicCash` (mismos métodos públicos, firmas intactas).
2. `JPanelConfigPeripheral` → un panel por pestaña (`PeripheralGeneralPanel`, `PeripheralPrinterPanel`, …) y `PeripheralConfigController` con la lógica.
3. `JPanelCSVImport` → `CsvImportService` (parseo/validación puro, testeable) + panel delgado.
4. Reducción de `ProductsEditor`, `PromoEditor`, `CustomersView`, `JPaneldbMigrate`: extraer modelos/validadores usados por más de un panel.

**DoD C:** ninguna clase funcional > 800 líneas; allowlist solo `JRViewer300`; tests de servicios CSV y DAL.

### Fase D — Hilos y UI (1–2 jornadas)

1. `CsvImportService` ejecutado desde `SwingWorker` con barra de progreso, cancelación y volcado de errores en el EDT.
2. Auditoría de acceso a `Session`: un único hilo de BD mediante `DatabaseExecutor` (cola de 1 hilo) para operaciones de fondo; prohibido tocar Swing desde ese hilo.
3. Revisión de `UpdateService` y `JPanelReport` para confirmar que no hay llamadas a `Session` cruzadas; documentar el único `new Thread` restante.
4. Test de no-regresión de hilos: `ThreadingContractTest` (verifica que los servicios no se ejecuten en el EDT cuando corresponde y que las actualizaciones de UI pasen por `invokeLater`).

**DoD D:** importación CSV de 10.000 filas sin congelar la UI (medido en VM) y sin bloquear el login.

### Fase E — Higiene, cobertura y cierre (2 jornadas)

1. `printStackTrace` → `Logger` (7 casos); `System.out` de producción → logger (dejar ≤ 20).
2. Tipos raw en `BaseSentence`/`SentenceList` y los 69 `List` sin genéricos: bajar a ≤ 20 sin romper binary compatibility del datasource.
3. `catch` vacíos, código comentado y `TODO` sin dueño: limpiar o convertir en plan.
4. Cobertura: añadir JaCoCo (0.8.x, compatible con bytecode Java 7) al target `test` con umbral informativo; meta ≥ 60 % en `pos.util`, `pos.ticket`, `pos.imports`, `data.loader`.
5. Build reproducible: dos `ant clean test dist` consecutivos deben producir ZIPs con el mismo SHA-256 (normalizando timestamps si hace falta).
6. Cierre documental: `ROADMAP.md`, `featurelist.json`, `ACTIVE.md`, `ARCHITECTURE.md` (conteo de tests y clases) y este plan.

**DoD E:** todos los indicadores de la sección 2.3 en meta; ZIP reproducible; CI verde en JDK 8 y JDK 17.

## 5. Criterios de aceptación globales (DoD de `3.85.0`)

- [ ] `ant -f build.xml clean test dist` en verde con **JDK 8** y **JDK 17**.
- [ ] `OK (≥ 130 tests)` con ≥ 28 suites registradas.
- [ ] Ninguna clase funcional > 800 líneas; `ArchitectureBudgetTest` con allowlist vacía (solo `JRViewer300`).
- [ ] Indicadores de la sección 2.3 en meta.
- [ ] Smoke en VM Windows 10: login, venta con descuento, cobro, cierre de caja, factura preimpresa, importación CSV, guardado de configuración.
- [ ] Sin cambios de esquema ni scripts `*-upgrade-*.sql` nuevos (si no hay cambio de datos).
- [ ] Sin regresiones de seguridad: `PasswordHasher`, `SecureEncrypter`, `ScriptSecurity`, `InstanceManager` intactos y sus tests en verde.
- [ ] Documentación sincronizada y versión `3.85.0` en los 4 puntos + `README.md`.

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

### 9.2 Evidencia del incremento B1 (2026-12-14)

- Rama `feat/calidad-jpanelticket-refactor` desde `main` (`08608fa`); sin cambios de esquema, sin bump de versión (`3.83.10` vigente) y sin tocar las invariantes de seguridad.
- `TicketPricingService` (antes scaffolding vacío en `a64c2cb`) implementa la lógica pura de precios; `JPanelTicket.includeTaxes/getInputValue/getPorValue/setTempjPrice` delegan en él y `getPickupString` delega en `TicketPrintService.formatPickup`. Se elimina `excludeTaxes` (sin ningún uso en todo el árbol) y los shells sin uso `TicketStateMachine`/`TicketScriptRunner`.
- Tests nuevos: `TicketPricingServiceTest` (13 casos) y `TicketPrintServiceTest` (5 casos), registrados en el target `test` de `build_working.xml`; total **29 suites / 142 tests**.
- Tope de `JPanelTicket` en `ArchitectureBudgetTest`: 2.660 → **2.635** (solo baja, como exige el presupuesto).
- Validación local (Linux, Temurin JDK 17, Ant 1.10.14): `ant -f build.xml clean test dist` → `BUILD SUCCESSFUL` (suite completa en verde, incluidos los 18 casos nuevos). Pendiente: CI (JDK 8/17) de la rama y smoke de venta/impresión en VM Windows 10 antes de fusionar.

### 9.3 Evidencia del incremento B2 (2026-12-14, PR #4)

- `TicketPricingService.netValue(tcid, customer, gross)` concentra la conversión que antes repetían 5 divisiones inline en `JPanelTicket` (`addTicketLine` de precio variable, `incProductByCodePrice`, códigos de barras variables 20/21/22, 28 y la rama de peso con toggle de impuestos). Verificado con `grep`: sin divisiones `1.0 + tax.getRate()` en el panel.
- Único cambio de comportamiento, acotado: donde antes se desreferenciaba el impuesto sin comprobar (`tax.getRate()` → NPE si la categoría no resolveía impuesto), ahora la tasa es 0 y el importe queda intacto. Con impuesto resuelto, el resultado es idéntico.
- 2 tests nuevos en `TicketPricingServiceTest` (`netValue` con categoría conocida y desconocida); total **29 suites / 144 tests**. Tope de `JPanelTicket`: 2.635 → **2.631**.
- Validación local: `ant -f build.xml clean test` en verde (JDK 17). El CI JDK 8/17 corre sobre el PR #4.

### 9.4 Smoke en VM Windows 10 (2026-12-14, PR #4)

Ejecutado headless con `docs/manual/vmwin10.sh` sobre la VM `win10` (fuentes de la rama sincronizadas al share `vendese-rebrand-src`):

- `VENDESE_CLEAN_INSTALL_VM.bat` → **`FINAL_RC=0`**: `OK (144 tests)` y `BUILD SUCCESSFUL` en la VM, instalador Inno `vendese_3.83.10_windows_setup.exe` (217.679.952 bytes), desinstalación/instalación limpia silenciosa y verificación `OK - vendese 3.83.10 instalado`. Log/summary en el share (`vendese_clean_install.{log,summary}`).
- POS abierto con título `vendese - 3.83.10`; login como **Administrator**.
- Venta por buscador (F2): línea «Chaperia y pintura» (neto G. 9.091 + IVA 10% 909 = G. 10.000) y segunda línea «Alfombra para Volkswagen» (G. 9.134 + 913 = 10.047); totales agregados Subtotal G. 18.225 / Impuestos G. 1.822 / Total G. 20.047. Una segunda venta con «Polarizado» (9.095 + 910 = 10.005) reprodujo el mismo cálculo.
- Cobro en efectivo exacto (diálogo «Cash payment», cambio G. 0) e **impresión del ticket a PDFCreator**: el PDF (`vendese - Document.pdf`, copiado al share como `ticket-smoke.pdf`) se verificó con `pdftotext` del lado host: recibo nº 10, fecha, terminal, ítems con precio/cantidad, Total G. 20.047, Tendered/Cambio y Neto/Impuestos. Este recorrido ejerce `closeTicket` → `printTicket`, que usa `TicketPrintService.formatPickup` (`getPickupString`) sin errores.
- **No concluyente en VM** (queda para smoke con teclado físico o botones visibles): el alta por código `CABRAL-###` no se pudo teclear por VNC (el layout ES de la VM no produce `-` con las teclas de `vncdo`), así que no se ejercitaron el toggle `+` de impuestos incluidos ni las rutas de precio variable/código de barras con precio (`TicketPricingService.netValue` sí está cubierto por tests unitarios); la cancelación de línea y el descuento `%` tampoco se pudieron accionar por teclado (botones de solo icono, sin atajo de teclado).
