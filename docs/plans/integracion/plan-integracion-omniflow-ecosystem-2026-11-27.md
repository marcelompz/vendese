# PLAN-INTEGRACION-OMNIFLOW-ECOSYSTEM — Integración de `vendese` con el ecosistema OmniFlow

- **ID:** `PLAN-INTEGRACION-OMNIFLOW-ECOSYSTEM`
- **Dominio:** `integracion` (transversal: POS / datos / configuración)
- **Estado:** `en_progreso` (Fases 1–2 implementadas y Fase 3 de catálogo incremental publicada en `v3.97.0`: `CatalogParser` formato OrderFlow `"changes"`, `CatalogSync.SyncResult` con `nextCursor`/`hasMore` y bucle de paginación en `CatalogSyncDispatcher`; hoy cubierto por una prueba E2E de paginación por cursor (`syncPaginacionCursorSigueHastaAgotarPaginas` con servidor stub multipage) y `ant -f build.xml test` verde con 288 tests el 2026-12-30; E2E de staging online verificado 2026-12-14 y E2E local del 2026-12-16 aprobado con clases reales del POS: pre-cuenta cobrada con `delta_cents=0`, lote offline 50/50 `SENT`, `mismatches=0`; E2E de catálogo contra el backend OrderFlow local validado el 2026-12-30 (`CatalogSync.sync` → 1 producto sincronizado, EXTERNAL_ENTITY_MAP, cursor server_time; `?since=` vacío cuando since=null); pendientes consumidor de catálogo, piloto en terminal/staging físicos y E2E con OmniLedger/OmniBI reales. Estado integral coordinado en el plan canónico de OrderFlow.)
- **Versión objetivo:** `3.88.0` (reservada; nueva línea de feature)
- **Fecha:** `2026-11-27` (corregida e integrada el 2026-11-28)
- **Plan de origen:** este documento (detalle técnico POS/emisor)
- **Plan integral coordinador:** [`PLAN-INTEGRACION-ORDERFLOW-VENDESE`](../../../../orderflow/docs/plans/vendese/integracion_vendese.md) en `/opt/orderflow`; fuente de estado transversal, fases compartidas y DoD integral.

> **Nota de versión:** la versión original `3.84+` no cumplía el formato `MAYOR.FEATURE.PATCH` de [`AGENTS.md`](../../../AGENTS.md). Se asigna `3.88.0` porque `3.85.0` (calidad), `3.86.0` (datos) y `3.87.0` (SaaS) ya están reservadas, y `3.83.2` es el PATCH de rebranding. No hay bump de `AppLocal.APP_VERSION` hasta un release autorizado.

## 1. Objetivo y alcance

Establecer una arquitectura de integración desacoplada entre `vendese` (terminal POS de escritorio bajo licencia GPLv3) y la suite **OmniFlow** (**OmniGastro**, **OmniLedger**, **OmniBI**), permitiendo operar ventas locales con resiliencia offline mientras se delega la operación gastronómica avanzada, la contabilidad/facturación electrónica y la inteligencia de negocios a servicios externos.

**Principios rectores:**
- **Separación de procesos y licencias:** toda comunicación se realiza por contratos externos (API REST/JSON, webhooks o cola de eventos en BD/HTTP) sin enlazar código propietario dentro de la JVM GPLv3 de `vendese`.
- **Resiliencia local (*Offline-first*):** `vendese` nunca bloquea un cobro ni una impresión por caída de red; persiste eventos localmente y sincroniza de forma asíncrona e idempotente.
- **Fuente única de verdad por dominio:** catálogo/precios maestros desde OmniFlow; comandas de salón/KDS en OmniGastro; cobro, cierre de caja y periféricos físicos en `vendese`; asientos contables y documentos fiscales en `OmniLedger`.

**Fuera de alcance:**
- Embeber interfaces web/móviles de OmniGastro dentro de Java Swing.
- Reemplazar el motor de tickets/impresión local de `vendese` (cubierto por `PLAN-impresion-factura-preimpresa-vendese-2026-11-27` y su PATCH `3.83.1`).
- Refactorización interna de clases heredadas (cubierta por `PLAN-MEJORA-FASE-4-CALIDAD` y `PLAN-MEJORA-FASE-5-DATOS`).
- Rebranding y renombrado de artefactos/rutas de configuración (cubierto por `PLAN-REBRANDING-VENDESE-2026-11-28`, `3.83.2`).
- Cambiar `APP_ID`, `KEY_SALT`, el formato `crypt:` ni los paquetes `com.openbravo.*`.

## 2. Archivos / módulos afectados

- `src-pos/com/openbravo/pos/integration/` *(nuevo paquete desacoplado)*:
  - Cliente HTTP/REST ligero, serialización JSON de eventos y trabajador asíncrono de despacho (*Outbox Worker*).
  - Adaptadores de recepción/importación de pre-cuentas desde OmniGastro y sincronización incremental de catálogo.
- `src-pos/com/openbravo/pos/sales/JPanelTicket.java` y `DataLogicSales.java`:
  - Hooks mínimos al confirmar venta, anular ticket, cerrar caja o importar orden de mesa (sin añadir lógica de negocio pesada en UI).
- `src-pos/com/openbravo/pos/config/` y `%USERPROFILE%/vendese.properties` (con fallback heredado a `unicentaopos.properties` según `PLAN-REBRANDING-VENDESE-2026-11-28`):
  - Parámetros de conexión (`omniflow.api.url`, `omniflow.tenant.id`, credenciales/tokens cifrados con AES-GCM v2 sin cambiar `KEY_SALT` ni el formato `crypt:`, intervalos de sincronización).
- `src-pos/com/openbravo/pos/scripts/` (los 5 motores `*-create.sql` y el incremental `*-upgrade-3.82.sql`):
  - Nueva tabla de cola transaccional (`INTEGRATION_OUTBOX`) y mapeo de identificadores externos (`EXTERNAL_ENTITY_MAP` / columnas `external_id`, `sync_status`).
  - Como `AppLocal.APP_VERSION` sigue en `3.82`, los cambios de esquema pendientes de `3.86.0` y de este plan se consolidan en el mismo `*-upgrade-3.82.sql`; no se crea un `upgrade-3.88.sql` independiente.
- `test/com/openbravo/pos/integration/`:
  - Suite JUnit con mocks HTTP para idempotencia, reintentos ante fallo de red, traducción de modificadores/impuestos y conciliación de cierre.

## 2.1 Dependencias y solapamientos

- `PLAN-REBRANDING-VENDESE-2026-11-28` (`3.83.2`): fija el nombre `vendese` y los archivos de configuración; este plan solo añade claves `omniflow.*`.
- `PLAN-MEJORA-FASE-4-CALIDAD` (`3.85.0`): los hooks en `JPanelTicket`/`DataLogicSales` deben aplicarse tras la división de esas clases o como parches mínimos que no conflictúen.
- `PLAN-MEJORA-FASE-5-DATOS` (`3.86.0`): comparte los scripts SQL de los 5 motores; acordar el orden de sentencias en `*-upgrade-3.82.sql`.
- `PLAN-SAAS-POSTGRESQL` (`3.87.0`): el aislamiento multi-tenant condiciona `omniflow.tenant.id` y el mapeo `EXTERNAL_ENTITY_MAP`.

## 3. Pasos de implementación (Fases macro)

### Fase 1: Contrato de datos y patrón Outbox en `vendese`
1. Definir el esquema JSON canónico de eventos (`sale.completed`, `sale.voided`, `shift.closed`, `stock.adjusted`) con `event_id` (UUID), `idempotency_key`, desglose de líneas, modificadores, impuestos, medios de pago y metadatos de terminal/cajero.
2. Crear la tabla `INTEGRATION_OUTBOX` en los 5 `*-create.sql` y en `*-upgrade-3.82.sql` para registrar eventos dentro de la misma transacción de cierre de venta.
3. Implementar el `OutboxDispatcher` en segundo plano con reintentos exponenciales, manejo de errores transitorios/permanentes y cifrado de credenciales en configuración.

### Fase 2: Puente operativo con `OmniGastro` (Salón, KDS y Caja)
1. Definir el flujo de cuenta consolidada: OmniGastro gestiona mesas, comandas desde tablets/QR y estados de cocina/barra (KDS), exponiendo la orden lista para cobro mediante API o evento hacia `vendese`.
2. Implementar en `vendese` el importador de pre-cuentas de OmniGastro hacia un ticket activo (mapeando platos, guarniciones/modificadores, descuentos y propinas sin pérdida de precisión decimal).
3. Emitir el webhook/evento de confirmación de pago desde `vendese` hacia OmniGastro para liberar la mesa, actualizar el estado en KDS/sala y disparar la impresión local correspondiente.

### Fase 3: Sincronización de maestros (OmniFlow → `vendese`)
1. Implementar un sincronizador incremental (`GET /catalog/changes?since=...`) para actualizar categorías, productos, códigos de barras, listas de precios e impuestos en la base local de `vendese`.
2. Garantizar resolución determinista de conflictos (los cambios maestros provienen de OmniFlow; el stock operativo local reporta movimientos de salida/ajuste sin sobrescribir precios).

### Fase 4: Integración fiscal y contable con `OmniLedger`
1. Conectar los eventos `sale.completed`, `sale.voided` y `shift.closed` al pipeline de `OmniLedger` para generación automática de asientos contables y emisión/validación de facturación electrónica.
2. Permitir que `vendese` consulte o reciba de forma asíncrona el estado fiscal/CDC/timbrado o comprobante electrónico asociado para reimpresión o auditoría en caja.

### Fase 5: Alimentación analítica hacia `OmniBI`
1. Exponer desde el bus de eventos de OmniFlow (alimentado por el *outbox* de `vendese` y `OmniGastro`) los hechos normalizados de ventas, márgenes, tiempos de despacho KDS, desempeño por turno/cajero y comparativa multi-sucursal.
2. Validar cuadratura diaria entre el reporte de cierre Z de `vendese`, los asientos de `OmniLedger` y los tableros de `OmniBI`.

## 4. Criterios de aceptación (DoD)

- [x] Compilación y tests pasando (`ant -f build_working.xml test` en Docker JDK17+Ant: **124 tests, 1 fallo preexistente** `ArchitectureBudgetTest` por `JPanelTicket.java` 2672>2660 del commit `c5b811c`, ajeno a esta fase; `build.xml` no define target `test`) sobre el runtime actual (`AppLocal.APP_VERSION=3.82`; bump solo al publicar `3.88.0`).
- [x] Nuevas clases `*Test` de integración registradas en el target `test` de `build_working.xml` (`IntegrationEventFactoryTest`, `IntegrationConfigTest`, `VendeseHttpClientTest`).
- [x] Scripts SQL (`INTEGRATION_OUTBOX`) actualizados en los 5 `*-create.sql` y en los 5 `*-upgrade-3.82.sql` (DDL por motor, índice por `(STATUS, NEXT_ATTEMPT_AT)`), sin duplicar los cambios de `PLAN-MEJORA-FASE-5-DATOS`.
- [x] Secretos `omniflow.*` cifrados con AES-GCM v2 (vía `AltEncrypter`/`SecureEncrypter`, `crypt:` + `KEY_SALT`/`v2` intactos, pass-phrase `cypherkey+tenantId` como en `db.password`).
- [ ] Prueba de resiliencia offline: 50 ventas registradas sin conexión se sincronizan sin duplicados ni pérdida de datos al restablecer red.
- [ ] Cuadratura verificada de centavos/impuestos entre ticket de `vendese`, pre-cuenta de `OmniGastro`, asiento en `OmniLedger` y métrica en `OmniBI`.
- [ ] Documentación actualizada (`README.md`, `ARCHITECTURE.md`, `AGENTS.md`, `docs/plans/ACTIVE.md`, `ROADMAP.md` y `featurelist.json`) con la misma descripción, estado y fecha.

## 5. Evidencia

- Commits: `90e390d` (IntegrationConfig/Factory), `43df23c` (OutboxWriter), `9a98b7f` (dispatcher, cliente HTTP, hooks `DataLogicSales`/`JRootApp`/`JPanelCloseMoney`, SQL en `c5b811c` colateral) sobre `main` el 2026-12-13; fixes Java-7/tests en rama `feat/integracion-omniflow-emisor`.
- Tests / validaciones ejecutadas: `docker eclipse-temurin:17-jdk + Ant 1.10.14` → `ant -f build_working.xml test`: **124 tests corridos, 123 pasan**; único fallo `ArchitectureBudgetTest` por crecimiento preexistente de `JPanelTicket.java` (2672 vs tope 2660, commit `c5b811c`). Los hooks de esta fase son neutros en líneas en los archivos con tope (`DataLogicSales` 1818, `JRootApp` 1019, `JPanelCloseMoney` 863, todos en su tope). Tests nuevos: envelope v1.0 con centavos/escaping/referencias gastro opcionales, config opt-in + secretos `crypt:`, HMAC contra vector RFC 4231.
- Implementado (Fase 1): paquete `com.openbravo.pos.integration` (`IntegrationConfig` opt-in `omniflow.enabled=false` por defecto, `IntegrationEventFactory`, `OutboxWriter` transaccional que nunca bloquea una venta, `OutboxDispatcher` con reintentos exponenciales→`DEAD`, `VendeseHttpClient` con `X-Signature-256`); eventos `sale.completed` (saveTicket NORMAL), `sale.voided` (deleteTicket) y `shift.closed` (cierre de caja). `stock.adjusted` diferido (evitar doble emisión con el stock de saveTicket; se engancha en `StockDiaryEditor` en la iteración siguiente).
- **Prueba E2E en staging (2026-12-14):** POS real en workstation (JDK/JRE 17 Temurin, DB Derby embebida nueva en `user.home` aislado) contra OrderFlow staging en homeserver vía túnel SSH (`127.0.0.1:13010 -> 10.42.0.1:3010`). Resultado: **2 ventas + 2 cierres de caja, 4/4 eventos en `INTEGRATION_OUTBOX` con `STATUS=SENT` al primer intento** (sin reintentos), aceptados por el receptor (`sale.completed` bruto 1.375¢ y 1.400.000¢ con IVA; verificado con `GET /reconciliation`). Fixes que lo habilitaron: `VendeseHttpClient` envía `x-api-key` además de `Bearer` (commit `dbd5809`, el guard de OrderFlow solo lee `x-api-key`) y, del lado OrderFlow, `TERMINAL_PERMISSIONS` incluye `integrations:webhook:receive`/`integrations:read`. Pendiente en ese momento: `bill_id` de OmniGastro en la venta (Fase 2) para `delta_cents=0` —implementado el 2026-12-16, ver evidencia siguiente—, y downstream OmniLedger/OmniBI (B2).
- **E2E offline de 50 ventas aprobado en local (2026-12-16):** 50 envelopes `sale.completed` generados con `IntegrationEventFactory` encolados `PENDING` en una `INTEGRATION_OUTBOX` Derby embebida; `OutboxDispatcher.pollOnce` real (`BATCH_SIZE = 50`) los despachó **50/50 `SENT` al primer intento** contra el receptor localhost; el receptor registró 50 `processed` (51 con la pre-cuenta) y `GET /reconciliation` dio `mismatches=0`. Pendiente: repetir en terminal/staging físicos; Fase 3 (catálogo incremental) implementada y publicada en `v3.97.0` (2026-12-29) con paginación por cursor, pendiente E2E de catálogo contra servidor real y cierre de Fase 3.
- **Fase 2 implementada (2026-12-16):** importador de pre-cuentas `GET /api/v1/integrations/vendese/gastro/orders` — `GastroOrder`/`GastroOrderParser` (parser tolerante sin librería JSON, Java 7), `VendeseHttpClient.getGastroOrders` (`x-api-key` + Bearer, sin HMAC por no llevar body), `GastroPreAccountLoader` (líneas al ticket vía state machine; tags `omniflow.order_id` siempre y `omniflow.bill_id` si viene, para que `IntegrationEventFactory` los emita en `sale.completed`) y `GastroPreAccountAction` (worker + picker); botón «OmniFlow» en `TicketForm` visible solo con `omniflow.enabled`. Commit `26680aa` en `main` vía PR #21 (merge de `feat/integracion-gastro-precuentas`); `GastroOrderParserTest` registrado en `build.xml`. Validación: `ant -f build.xml clean test` en Docker `eclipse-temurin:17-jdk` → **148 tests OK, BUILD SUCCESSFUL**. **E2E local de pre-cuenta (2026-12-16):** harness con las clases reales del POS (`GastroPreAccountLoader.fetchOpenOrders`, parser, `IntegrationEventFactory`, `VendeseHttpClient` HMAC) contra el stack localhost sembrado (tenant + producto + 51 órdenes/bills de 22000 con IVA 2000). Detectó un defecto real: `stringFieldIfPresent` duplicaba la coma (`,,`) en `bill_id`/`order_id` → JSON inválido (HTTP 400) siempre que el ticket lleva referencia gastro; corregido en `0fe0ace` (PR #24, CI verde, suite 148 OK). Tras el fix: fetch de 51 órdenes con la pre-cuenta parseada (`bill_id=null`, como en producción), cobro con la bill resuelta desde `order_id` únicamente (`pos_effect=paid`, `delta_cents=0`, bill `PAID`). Pendiente: E2E en terminal/staging físicos. **Deuda `pos_session_id` resuelta con sync de caja (2026-12-16, opción 3):** nuevo evento `shift.opened` —hook en `JRootApp.setActiveCash` (inicio y reapertura tras cierre)— que el receptor espeja en `pos_sessions` de OrderFlow (`external_*`, migración `20261216120000`); `shift.closed` la cierra y `sale.completed` imputa a esa sesión (lazy-sync si el opened aún no llegó). E2E local opened→sale→closed OK (suite 148 OK). Código en main de ambos repos y desplegado como `1.59.0` en los 5 targets el 2026-12-16 (migración `20261216120000` aplicada en cada uno; informe en el repo OrderFlow: `INFORME_DESPLIEGUE_v1.59.0_2026-12-16.md`).
- **Nota de alineación (2026-12-15, `PLAN-AJUSTES-2026-12-15`):** el DDL de `INTEGRATION_OUTBOX` está hoy en los 5 `*-create.sql` y en los 5 `*-upgrade-3.82.sql`, pero `JRootApp` ejecuta solo `*-upgrade-<versión guardada>.sql`; una BD ya en `3.83.x` nunca recibe la tabla al actualizar. En el próximo bump de versión debe viajar también en `*-upgrade-3.83.10.sql` (los 5 motores), con el orden de sentencias acordado con `PLAN-MEJORA-FASE-5-DATOS` (`3.86.0`). Pendiente hasta ese bump; no bloquea la Fase 1 (BDs nuevas ya crean la tabla vía `*-create.sql`).
- **E2E de paginación por cursor (2026-12-30):** `CatalogSyncTest.syncPaginacionCursorSigueHastaAgotarPaginas` usa un servidor HTTP embebido (`PaginatedStubServer`) que devuelve una página por cursor (`since=null` → 2 categorías con `next_cursor=page2`/`has_more=true`; luego `since=page2` → 1 categoría con `has_more=false`). Verifica que `CatalogSync.sync` avanza el cursor, que el bucle del dispatcher agota el feed y que las 3 categorías y 3 entradas de `EXTERNAL_ENTITY_MAP` quedan persistidas en SQLite (in-memory) sin duplicados.
- **E2E de catálogo contra backend OrderFlow local (2026-12-30):** `CatalogSync.sync` ejecutado contra `http://127.0.0.1:3010` (tenant `E2E Vendese`, API key `e2e-vendese-local-key-20261216`): `count=1`, `hasMore=false`, `nextCursor=server_time`; producto `E2E Producto` persistido en SQLite in-memory con fila en `EXTERNAL_ENTITY_MAP`. Corrige `catalogChangesUrl` para enviar `?since=` vacío cuando `since=null` (el backend exige ISO-8601 o ausencia) y añade `CatalogParser.extractServerTime` para avanzar el cursor tras la última página. `ant -f build.xml test` → `OK (288 tests)`, `BUILD SUCCESSFUL`.
- **E2E de 50 ventas offline en localhost (2026-12-30):** 50 envelopes `sale.completed` generados con UUIDs nuevos y `bill_id` apuntando a bills PAID existentes (`e2e-bill-1..50`, `total_cents=2200000`) encolados `PENDING` en `INTEGRATION_OUTBOX` de SQLite in-memory; `OutboxDispatcher.pollOnce` los despachó contra `http://127.0.0.1:3010` (tenant `E2E Vendese`, API key y HMAC `VENDESE_WEBHOOK_SECRET` reales) → **50/50 `SENT` en el primer intento (0 `FAILED`, 0 pendientes)**. El backend registró 50 procesados y `GET /reconciliation` dio `events=50, gross_cents=110000000, mismatches=0`. `ledger_delivered`/`bi_delivered` quedaron en 0 porque el tenant no tiene URLs downstream configuradas (concern de fan-out, no del despacho offline). Harnesses reproducibles en `scripts/e2e/` (`run-e2e.sh` + `E2E50.java`/`E2ECatalog.java` + `bills.example.csv`).
- Cronograma: ver sección «Cronograma propuesto (2026-11-30 → 2027-02-21)» en [`ACTIVE.md`](../ACTIVE.md).
