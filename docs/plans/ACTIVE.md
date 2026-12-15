# Registro de planes activos — @vendese

Índice de mejoras e iniciativas para mantener el control de cambios y evitar solapamientos. Las iniciativas **no cerradas** se listan primero; las cerradas se conservan debajo como referencia. Antes de iniciar trabajo no trivial, revisar este registro, [`AGENTS.md`](../../AGENTS.md), [`IMPROVEMENT_PLAN.md`](IMPROVEMENT_PLAN.md) y el [`ROADMAP.md`](../../ROADMAP.md) / [`featurelist.json`](../../featurelist.json).

- **Regla normativa:** secciones *"Criterio de versionamiento y hoja de ruta"* y *"Planes de trabajo y ciclo de vida documental"* en [`AGENTS.md`](../../AGENTS.md).
- **Última actualización:** 2026-12-15 (criterio `MAYOR.FEATURE.PATCH`: base `3.82.0`; `3.83.0`, `3.83.1`, `3.83.2`, `3.83.3`, `3.83.4`, `3.83.5`, `3.83.6`, `3.83.7`, `3.83.8`, `3.83.9`, `3.83.10` y `3.84.0` **cerrados** (`3.83.3`–`3.83.5` cerradas el 2026-12-15 con la validacion operativa en VM del 2026-12-14; `3.83.6`/`3.83.7` cerradas el 2026-12-15 con validación VM de PDF virtual e importación CSV, incluido el fix de filas `null` de Jasper); `3.83.2` rebranding cerrado con fase 3/5 validadas en VM y `3.83.9` normaliza el `Window.Title` heredado al mostrarlo). `AppLocal.APP_VERSION`/build = `3.83.10`. La factura preimpresa solo se validó en PDF virtual, sin papel real. `3.84.0` cubre JDK 8/17 y drivers JDBC modernos en VM Windows 10; JDK 21 y conexiones reales a BD quedan diferidos. Quedan activos los planes de calidad, datos, SaaS, la línea `3.83.3`–`3.83.7` (cerrada el 2026-12-15 con validación operativa en VM) y la integración con el ecosistema OmniFlow (`3.88.0`, borrador, corregida desde `3.84+`). Se añade como **propuesta** la apertura de caja obligatoria con fondo inicial y arqueo (`3.89.0`, plan [`PLAN-APERTURA-CAJA-2026-12-03`](pos/plan-apertura-caja-2026-12-03.md)), que reutiliza `CLOSEDCASH`, `PAYMENTS` y el panel de movimientos existente; no hay código ni bump hasta autorización. Hay un cronograma propuesto al final de este registro.

---

## Iniciativas activas y de referencia

## Iniciativas pendientes o en curso

| id | dominio | título | estado | versión objetivo | alcance breve | enlace |
|---|---|---|---|---|---|---|
| `PLAN-MEJORA-FASE-4-CALIDAD` | calidad (arquitectura / refactorización / tests) | Calidad y arquitectura: God classes ≤ 800 líneas, más tests, hilos y deuda mecánica | **en_progreso** | 3.85.0 (reservada) | Fase A entregada (2026-12-13). Fase B entregada en esta rama (2026-12-15): `TicketStateMachine`, `TicketPricingService` (`checkout()`), `TicketPrintService`, `TicketScriptRunner`, `TicketEventHandler`, `TicketForm`, `ScriptArg` y `ScriptObject` extraídos de `JPanelTicket`; `JPanelTicket` reducido de 2.660 a 775 líneas (≤ 800) y retirado de la allowlist de `ArchitectureBudgetTest`; tests nuevos `QBFBuilderTest` (6) y `TicketPricingServiceTest` (2), registrados en `build_working.xml`. Pendiente para cerrar `3.85.0`: fases C (dividir `DataLogicSales`/`JPanelConfigPeripheral`, servicio CSV), D (`SwingWorker` en CSV, `Session` serializado) y E (higiene/JaCoCo). Smoke VM 2026-12-15 sobre la rama: detectó y corrigió un NPE en `JPanelTicket.init()` (`ticketForm` usado antes de crearse); tras el fix, venta completa con cobro PYG OK (impresión del ticket sin PDF verificable en esa corrida). `APP_VERSION` sigue en 3.83.10 hasta el cierre. | [`plan-mejora-fase-4-calidad-2026-12-13.md`](calidad/plan-mejora-fase-4-calidad-2026-12-13.md) |
| `PLAN-MEJORA-FASE-5-DATOS` | datos | Parametrización completa de SQL (`QBFBuilder`/`NormalBuilder`) y endurecimiento de esquema | **en_progreso** | 3.86.0 (reservada) | Implementadas 28 sentencias `PreparedSentence`. `NormalBuilder` parametrizado (`ArrayList<String>` en lugar de raw `ArrayList`). `QBFBuilderTest` nuevo (6 tests) y registrado en `build_working.xml`; `NormalBuilderTest` existente (3 tests). Esquema verificado consistente en los 5 `*-create.sql` (seed data: `xxx999`, `Tax Exempt`, `Tax Standard`, `Category Standard` en todos). Pendiente: parametrizar `QBFBuilder` (hoy solo tests de caracterización), eliminar SQL concatenado residual, añadir constraints/pool y evaluar migraciones versionadas. | [`IMPROVEMENT_PLAN.md`](IMPROVEMENT_PLAN.md) |
| `PLAN-SAAS-POSTGRESQL` | saas / datos | Evolución de despliegue como SaaS con PostgreSQL | **borrador** | 3.87.0 (por definir) | Preparar `@vendese` / backend asociado para operación SaaS sobre PostgreSQL (driver `42.7.7` con `scram-sha-256`, auditar `SessionDBPostgreSQL`, modelo multi-tenant por decidir y empaquetado de servidor). Plan borrador creado el 2026-12-15; sin código ni conexión real a PostgreSQL todavía. | [`plan-saas-postgresql-2026-12-15.md`](saas/plan-saas-postgresql-2026-12-15.md) |
| `PLAN-INTEGRACION-OMNIFLOW-ECOSYSTEM` | integracion (POS / datos / configuración) | Integración desacoplada con OmniGastro, OmniLedger y OmniBI (ecosistema OmniFlow) | **en_progreso** (Fase 1 emisor/outbox implementada 2026-12-13; E2E offline y Fases 2–3 pendientes) | 3.88.0 (reservada) | Contratos REST/JSON y patrón *outbox* offline-first, importador de pre-cuentas, sincronización de catálogo y eventos fiscales/analíticos; tabla `INTEGRATION_OUTBOX` en los 5 motores y `*-upgrade-3.82.sql`. Sin código propietario en la JVM GPLv3. Corrige la versión heredada `3.84+`. | [`plan-integracion-omniflow-ecosystem-2026-11-27.md`](integracion/plan-integracion-omniflow-ecosystem-2026-11-27.md) |
| `PLAN-INSTALACION-AUTONOMA-JAVA-2026-12-03` | infra (empaquetado / instalación / documentación) | Instalador de Windows autónomo (Java incluido) y guía de instalación simplificada | **cerrado el 2026-12-03** | 3.83.8 | El `.exe` descarga y empaqueta Temurin JDK 17 (x86 por RXTX) en `runtime\`; `start.bat`/`configure.bat` lo prefieren y `VENDESE_JAVA_HOME` permite override. README reescrito sin paso de Java en Windows, con descargas oficiales y guía detallada para Debian/Ubuntu, Fedora/RHEL y Linux genérico/servidor. Instalador validado en VM y publicado como asset del release `v3.83.8` (rebuild 2026-12-13 con fase 3 de rebranding). Sin cambios de esquema. | [`plan-instalacion-autonoma-java-2026-12-03.md`](infra/plan-instalacion-autonoma-java-2026-12-03.md) |
| `PLAN-APERTURA-CAJA-2026-12-03` | pos (caja / arqueo / ventas) | Apertura de caja con fondo inicial, movimientos y cierre con diferencia | **propuesto** | 3.89.0 (reservada) | Modo estricto configurable (`till.cash.opening.required`): exige apertura con fondo antes de vender; reutiliza `JPanelPayments` para `cashin`/`cashout` con motivo y responsable; calcula `esperado = apertura + efectivo + entradas − salidas − devoluciones`; cierre con contado, diferencia, umbral y aprobación; saldo sugerido del cierre anterior. Amplía `CLOSEDCASH` en los 5 motores y `*-upgrade-<versión_vigente>.sql`. | [`plan-apertura-caja-2026-12-03.md`](pos/plan-apertura-caja-2026-12-03.md) |
| `PLAN-AJUSTES-2026-12-15` | infra (higiene de repositorio / CI / seguridad) | Plan de ajustes transversal: higiene, CI, dependencias, seguridad y modernización | **propuesto** | sin línea propia | Alineado el 2026-12-15 contra `ACTIVE.md`/`ROADMAP.md`/`featurelist.json`, el código, el SQL y la CI: se mantiene lo planificado originalmente (5 motores; `3.87.0` SaaS/PostgreSQL; multi-tenencia abierta en la Fase 2 del plan SaaS; sin SQLite). Sus acciones aterrizan en las versiones de cada plan activo (`3.85.0`–`3.89.0`), sin bump propio. Acción conservada: mover el DDL de `INTEGRATION_OUTBOX` a `*-upgrade-3.83.10.sql` en los 5 motores (verificado: el de `*-upgrade-3.82.sql` es inalcanzable para BDs ya en `3.83.x`). | [`plan-ajustes-2026-12-15.md`](infra/plan-ajustes-2026-12-15.md) |

## Cerradas (referencia)

| id | dominio | título | estado | versión objetivo | alcance breve | enlace |
|---|---|---|---|---|---|---|
| `PLAN-BUSQUEDA-TECLADO-2026-12-02` | pos (venta / buscador) | Atajo de teclado para abrir el buscador de productos | **cerrado el 2026-12-15** | 3.83.3 | `F2` y `Ctrl+F` abren `JProductFinder` desde la venta (`JPanelTicket.openProductSearch()`), reutilizando la acción del botón de búsqueda. Sin cambios de esquema; script no-op `*-upgrade-3.83.2.sql`. Validación VM el 2026-12-14: `F2` abrió el buscador desde la venta (smoke PR #4); `Ctrl+F` registra la misma acción. | [`plan-busqueda-teclado-2026-12-02.md`](pos/plan-busqueda-teclado-2026-12-02.md) |
| `PLAN-BUSQUEDA-STOCK-2026-12-02` | pos (venta / buscador) | El buscador obvia el stock por defecto | **cerrado el 2026-12-15** | 3.83.4 | `ProductFilterSales` arranca en `COMP_NONE` (combo `getMandatoryNumber()`) y no fuerza `GREATER 0`; muestra productos con o sin stock. Sin cambios de esquema; script no-op `*-upgrade-3.83.3.sql`. Validación VM el 2026-12-14: el buscar con el filtro por defecto listó un producto con `In Stock: 0` y permitió agregarlo. | [`plan-busqueda-stock-2026-12-02.md`](pos/plan-busqueda-stock-2026-12-02.md) |
| `PLAN-TOTAL-PYG-2026-12-02` | pos (ticket / pago) | Total resaltado y denominaciones PYG en el pago | **cerrado el 2026-12-15** | 3.83.5 | Total en Arial bold 20 pt verde fluor; con moneda PYG, botones de billetes/monedas con imágenes `pyg.*.jpg` en `templates/`. Sin cambios de esquema; script no-op `*-upgrade-3.83.4.sql`. Validación VM el 2026-12-14: venta de prueba con denominaciones PYG visibles en el pago y total en verde fluor verificado por píxeles. | [`plan-total-pyg-2026-12-02.md`](pos/plan-total-pyg-2026-12-02.md) |
| `PLAN-FACTURA-JASPER-2026-12-02` | impresion | Factura preimpresa con JasperReports (diseño visual) | **cerrado el 2026-12-15** | 3.83.6 | `invoice.jrxml` (página = formulario, márgenes 0) e `InvoiceJasperService` (fill + `printPageToImage` + `PrinterJob`), activable con `machine.invoice.jasper=true`. Validación VM 2026-12-15 con PDF virtual (sin formulario real, aceptado por el usuario): `RENDER_OK pages=1`, `PRINT_RESULT=true` vía PDFCreator, totales `G. 1.405`; hallazgo `null` en filas de relleno corregido en `padRows` + `InvoiceJasperServiceTest`. | [`plan-factura-jasper-2026-12-02.md`](impresion/plan-factura-jasper-2026-12-02.md) |
| `PLAN-TOTAL-PYG-2026-12-02` | pos (ticket / pago / buscador) | Ajustes PYG y buscador | **cerrado el 2026-12-15** | 3.83.7 | Moneda PYG por defecto sin céntimos (`Formats`), denominaciones PYG fijas en el pago, Cambio amarillo, total más grande y `Ctrl+F` enfoca **Nombre**. Sin cambios de esquema; script no-op `*-upgrade-3.83.6.sql`. Venta VM 2026-12-14 confirmó formato `G.` sin céntimos y denominaciones fijas; `Ctrl+F`→Nombre y Cambio amarillo verificados en VM (confirmado por el usuario el 2026-12-15). | [`plan-total-pyg-2026-12-02.md`](pos/plan-total-pyg-2026-12-02.md) |
| `PLAN-IMPORTACION-DATOS-2026-12-02` | imports / inventory / customers | Imagen de producto y clientes en el importador CSV; NIF → RUC | **cerrado el 2026-12-15** | 3.83.7 | `JPanelCSVImport` adjunta imagen por columna auto-detectada; nuevo `JPanelCSVCustomerImport` enlazado al menú; `label.taxid=RUC`. Sin cambios de esquema. Validación VM 2026-12-15 contra la Derby instalada: clientes 2 importados/1 duplicado/1 sin nombre verificados por RUC en `CUSTOMERS`; producto `TESTCLOSE001` nuevo con imagen verificada en `PRODUCTS.IMAGE`. Sin bump nuevo: el runtime ya está en `3.83.10`. | [`plan-importacion-datos-2026-12-02.md`](imports/plan-importacion-datos-2026-12-02.md) |
| `PLAN-WINDOW-TITLE-HEREDADO-2026-12-13` | ui (título de ventana / recursos persistidos en BD) | Marca `vendese` en el `Window.Title` heredado | **cerrado el 2026-12-13** | 3.83.9 | `AppLocal.normalizeVisibleBrand` reemplaza `uniCenta oPOS`/`unicenta POS`/`Openbravo POS` por `vendese` al pintar la barra de título, sin modificar el dato persistido en `RESOURCES` ni el esquema (`ac1de31`). Rebuild e instalación limpia en VM Windows 10: `OK (94 tests)`, `FINAL_RC=0`, título `vendese - 3.83.9` y `Window.Title` heredado mostrado como `vendese`; la BD aplicó `*-upgrade-3.83.8.sql`. Instalador publicado como asset del release `v3.83.9` (SHA-256 `1c7276186fa5af3f…`). Script no-op `*-upgrade-3.83.8.sql` en los 5 motores. | [`plan-window-title-heredado-2026-12-13.md`](ui/plan-window-title-heredado-2026-12-13.md) |
| PR #2 `fix/calidad-presupuesto-jpanelticket` (absorbe PR #1 `chore/github-kilo-agent`) | infra / calidad (CI, agente GitHub, presupuesto) | Cierre CI: agente GitHub de Kilo manual y presupuesto de líneas restaurado | **cerrado el 2026-12-14** | 3.83.10 | `.github/workflows/kilo.yml` (`/kilo`, `/kc`, `use_github_token`, modelo `kilo/anthropic/claude-sonnet-4.6`); `JPanelTicket` 2672→2660 (fuera scaffolding sin uso de Fase B) y `JRootApp` 1020→1018 (`IntegrationConfig.activateAndStart`). PR #2 fusionado (`7ee690a`) con CI verde completa; script no-op `*-upgrade-3.83.9.sql` en los 5 motores. Bump `3.83.10` sincronizado en `AppLocal`/`build_working.xml`/`vendese.iss`/`README.md`/`ROADMAP.md`/`featurelist.json`. Pendiente: secrets `KILO_API_KEY`/`KILO_ORG_ID` para activar `/kilo`. Rebuild VM 2026-12-15 desde `9cfa344`: `FINAL_RC=0`, `OK (124 tests)` y assets del release `v3.83.10` reemplazados (setup 217.678.897 bytes, SHA-256 `e189e84e…`). | PR #2 / PR #1 |
| `PLAN-INFRA-UPGRADE-RUNTIME-BD` | infra | Runtime JDK 8/17 LTS y drivers JDBC modernos | **cerrado el 2026-11-28** | 3.84.0 | Compatibilidad verificada en VM Windows 10 con JDK 8 y 17 manteniendo bytecode Java 7; drivers PostgreSQL 42.7.7, MariaDB 3.5.3 y MySQL Connector/J 8.4.0; JasperReports con `javac` externo. JDK 21 y conexiones reales a servidores quedan diferidos. | [`PLAN-INFRA-UPGRADE-RUNTIME-BD.md`](PLAN-INFRA-UPGRADE-RUNTIME-BD/PLAN-INFRA-UPGRADE-RUNTIME-BD.md) |
| `PLAN-versionamiento-roadmap-featurelist-2026-11-27` | infra (documentación / proceso) | Criterio de versionamiento `MAYOR.FEATURE.PATCH`, `ROADMAP.md` y `featurelist.json` | **cerrado el 2026-11-27** | 3.83.0 (documentación; sin bump de código) | Define base `3.82.0`, `3.83.0` para la factura preimpresa y `3.83.1` para sus ajustes; reserva `3.84.0`–`3.87.0` para los planes activos. Sin cambios en `AppLocal.APP_VERSION` (sigue en `3.82`). | [`plan-versionamiento-roadmap-featurelist-2026-11-27.md`](infra/plan-versionamiento-roadmap-featurelist-2026-11-27.md) · [`ROADMAP.md`](../../ROADMAP.md) · [`featurelist.json`](../../featurelist.json) |
| `PLAN-impresion-factura-preimpresa-vendese-2026-11-27` | impresion (transversal: POS / ticket / reportes) | Impresión de factura preimpresa en @vendese con plantilla en mm y validación en VM Windows 10 | **cerrado el 2026-11-27** | 3.83.0 | Render Java2D + `PrinterJob`, dos copias, `invoice-template.properties` ajustable sin recompilar y un único disparador en el cierre de venta. 71 tests OK en Linux/Windows, PDF virtual validado; sin papel real por decisión del usuario. Sin cambios de esquema. | [`plan-impresion-factura-preimpresa-vendese-2026-11-27.md`](impresion/plan-impresion-factura-preimpresa-vendese-2026-11-27.md) |
| `PLAN-ajuste-impresion-factura-pdf-vm-2026-11-27` | impresion (VM / configuración) | Ajustes a la factura preimpresa: impresora PDF en VM y activación por propiedades | **cerrado el 2026-11-27** | 3.83.1 (PATCH de 3.83.0) | *Microsoft Print to PDF* no existe en la imagen; se instaló PDFCreator 6.3.1 (GPL v3). Verificado `PrintServiceLookup`, activados `machine.invoice.preprinted` / `machine.invoice.printername=PDFCreator`, reiniciado el POS y generado el PDF desde `PrinterJob` (`PRINT_OK=true`). Sin papel real sin autorización nueva. | [`plan-ajuste-impresion-factura-pdf-vm-2026-11-27.md`](impresion/plan-ajuste-impresion-factura-pdf-vm-2026-11-27.md) |
| `PLAN-MEJORA-FASES-0-3` | seguridad / build | Endurecimiento base (PBKDF2, AES-GCM, RMI loopback, ScriptSecurity) y build Ant/CI | **cerrado** | 3.81.0 / 3.82.0 (legado) | Fases 0–3 implementadas y verificadas (build unificado, hash PBKDF2, AES-GCM v2, RMI `127.0.0.1` + token, validación de scripts y `db.driverlib`, suite JUnit). | [`IMPROVEMENT_PLAN.md`](IMPROVEMENT_PLAN.md) |
| `PLAN-REBRANDING-VENDESE-2026-11-28` | ui (transversal: documentación / infra / locales / build) | Rebranding a vendese: marca visible en portada/splash/login y renombrado de artefactos y archivos de configuración con compatibilidad heredada | **cerrado el 2026-12-13** | 3.83.2 | Fases 0–2 fusionadas (`ddc280c`); fase 3 validada en VM Win10 (`ant clean test` `OK (93 tests)` con `LegacyConfigMigrationTest`). Fase 5 completada: instalación limpia `FINAL_RC=0`, arranque legacy y guardado en Configuración (2026-12-13) creó `vendese.properties` (2.472 bytes, misma `db.URL`) y `.vendese.key` (32 bytes) sin tocar `unicentaopos.properties/.key` ni crear `vendese-database`. CI `build (8)`, `build (17)` e `installer-windows` en verde; instalador publicado en el release `v3.83.8`. Backup: `/opt/vms/compartidos/vm-backup/fase5-20261211-162517/`. Título heredado `Window.Title` normalizado al mostrarse (`ac1de31`), sin modificar la BD. | [`plan-rebranding-vendese-2026-11-28.md`](ui/plan-rebranding-vendese-2026-11-28.md) |


---

## Plantilla rápida para nuevos planes (`docs/plans/<dominio>/<plan>.md`)

Al agregar una mejora nueva, crea un archivo Markdown en `docs/plans/<dominio>/` con esta estructura y regístralo en la tabla superior:

```markdown
# PLAN-<AREA>-<NOMBRE> — <Título>

- **ID:** `PLAN-<AREA>-<NOMBRE>`
- **Dominio:** `<pos | datos | ui | saas | infra>`
- **Estado:** `borrador | propuesto | aprobado | en_progreso | entregado | cerrado`
- **Versión objetivo:** `3.83.0` (o `3.83.1` si es un ajuste de esa misma feature; tres componentes siempre)
- **Fecha:** `YYYY-MM-DD`

## 1. Objetivo y alcance
Qué problema resuelve y qué queda fuera de alcance.

## 2. Archivos / módulos afectados
Lista de rutas estimadas (`src-pos/...`, `scripts/...`, `test/...`).

## 3. Pasos de implementación
1. ...
2. ...

## 4. Criterios de aceptación (DoD)
- [ ] Compilación y tests pasando (`ant -f build.xml clean test dist`).
- [ ] Nuevas clases `*Test` registradas en `build_working.xml`.
- [ ] Scripts SQL actualizados en los 5 motores + upgrade (si cambia esquema).
- [ ] Documentación actualizada (`README.md` / `ARCHITECTURE.md` / `ACTIVE.md` / `ROADMAP.md` / `featurelist.json`).

## 5. Evidencia
- Commits:
- Tests / validaciones ejecutadas:
```

## Notas de mantenimiento

- Cuando una iniciativa pase a `cerrado` (o `supersedido` / `archivado`), actualiza su estado final con evidencia en su documento fuente y retira o marca la fila en este registro.
- Todo cambio de versión o estado debe replicarse en [`ROADMAP.md`](../../ROADMAP.md) y [`featurelist.json`](../../featurelist.json) con la misma descripción, fecha y plan de origen.
- Si una mejora afecta el arranque, la configuración o los requisitos de instalación, sincroniza también [`README.md`](../../README.md).

---

## Cronograma propuesto (2026-11-30 → 2027-02-21)

Plan orientativo de avance para los planes activos. Las fechas son sugerencias de trabajo, no compromisos de release: ningún bump de `AppLocal.APP_VERSION`, commit, push ni publicación se realiza sin autorización explícita.

| Semana | Rango | Foco principal | Avance esperado / hito | Capacidad |
|---|---|---|---|---|
| S1 | 2026-11-30 → 2026-12-06 | `PLAN-REBRANDING-VENDESE` (`3.83.2`), fase 0–1 | Hecho: títulos, visor, bundles y portada del README con `vendese`, validados en VM con JDK 8/17. Pendiente en esta semana: aprobación de las specs de logo/splash/iconos. | Normal |
| S2 | 2026-12-07 → 2026-12-13 | `PLAN-REBRANDING-VENDESE`, fase 2 | Manifiesto `build_working.xml`, JAR/ZIP, instalador y rutas `vendese*` con lectura no destructiva de las heredadas `unicentaopos`. | Normal |
| S3 | 2026-12-14 → 2026-12-20 | `PLAN-REBRANDING-VENDESE`, fase 3 | Splash/login y recursos gráficos aprobados integrados; validación con `ant -f build.xml clean test dist` de los nombres `vendese*` en artefactos (la validación de la fase 0–1 ya está completada). | Normal |
| S4 | 2026-12-21 → 2026-12-27 | Cierre documental del rebranding | Evidencia, sincronización de `ROADMAP.md` / `featurelist.json` / `AGENTS.md` / `README.md` y cierre del plan `3.83.2` si se cumple el DoD. | Reducida (cierre de año) |
| S5 | 2026-12-28 → 2027-01-03 | Revisión y diseño | Ajustes de compatibilidad heredada del rebranding; diseño de contratos JSON y del *outbox* de OmniFlow (sin tocar esquema todavía). | Reducida (cierre de año) |
| S6 | 2027-01-04 → 2027-01-10 | Calidad y datos | Siguiente lote incremental de `3.85.0` (división de `JPanelTicket` / `SwingWorker`) y de `3.86.0` (`PreparedSentence`); consenso sobre el orden de sentencias en `*-upgrade-3.82.sql`. | Normal |
| S7–S9 | 2027-01-11 → 2027-01-31 | Calidad / datos / integración | Refactorizaciones y tests nuevos registrados en `build_working.xml`; fase 1 de OmniFlow (eventos canónicos + `INTEGRATION_OUTBOX` en los 5 motores y el incremento `3.82`). | Normal |
| S10–S12 | 2027-02-01 → 2027-02-21 | SaaS e integración | Plan detallado de `3.87.0` (driver, multi-tenant, empaquetado) y fase 2 de `3.88.0` (puente de pre-cuentas con OmniGastro); revisión de este cronograma. | Normal |

**Reglas de ejecución del cronograma:**

- El rebranding `3.83.2` es la prioridad S1–S6; el resto de planes avanza en paralelo sin bloquearlo.
- Calidad (`3.85.0`) y datos (`3.86.0`) son incrementales: cada lote debe dejar `ant -f build.xml clean test dist` en verde.
- SaaS (`3.87.0`) e integración (`3.88.0`) permanecen en diseño hasta tener plan detallado y coordinar `*-upgrade-3.82.sql` con `3.86.0`; no se crea `upgrade-3.88.sql`.
- S4–S5 asumen capacidad reducida por cierre de año: si un hito se desplaza, se actualiza esta tabla en el mismo cambio que el plan afectado.
