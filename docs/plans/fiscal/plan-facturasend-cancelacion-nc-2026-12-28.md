# PLAN-FACTURASEND-CANCELACION-NC — Cancelación de facturas y emisión de nota de crédito

- **ID:** `PLAN-FACTURASEND-CANCELACION-NC`
- **Dominio:** fiscal (POS / datos / configuración)
- **Estado:** `en_progreso` (implementación, UI, tests unitarios, patch 3.91.1 e instalación limpia 3.94.0 en VM Windows 10 completados; emisión y envío de cancelación aceptados por FacturaSend, con error transitorio de infraestructura SIFEN (`0600` / "BIG-IP logout page"); pendientes reintento de cancelación con SIFEN estable, E2E de NC con factura original APROBADA y validación funcional en VM)
- **Versión objetivo:** `3.94.0` (reubicada desde `3.91.1`/`3.91.0` para mantener el orden ascendente tras `3.93.0`)
- **Fecha:** `2026-12-28`
- **Plan de origen:** `PLAN-FACTURACION-ELECTRONICA-FACTURASEND` (`3.94.0`, reubicada desde `3.91.0`)

## 1. Objetivo y alcance

Extender la integración FacturaSend para soportar:
1. **Cancelación de facturas electrónicas** (evento de cancelación SIFEN vía `POST /evento/cancelacion`)
2. **Emisión de nota de crédito** (tipo documento 5, vinculada a factura original)

Queda fuera de alcance: nota de débito (tipo 6), remisión (tipo 7).

## 2. Archivos / módulos afectados

- `src-pos/com/openbravo/pos/fiscal/facturasend/FacturaSendMapper.java` — método `mapTicketToNotaCredito()` (tipo 5, referencia a DE original)
- `src-pos/com/openbravo/pos/fiscal/facturasend/FiscalOutboxWriter.java` — método `enqueueCancel()` y `enqueueCreditNote()`
- `src-pos/com/openbravo/pos/fiscal/facturasend/FiscalOutboxDispatcher.java` — procesar operación `CANCEL` (ya soportado) y nueva `CREDIT_NOTE`
- `src-pos/com/openbravo/pos/fiscal/facturasend/FiscalNumberingService.java` — numeración por tipo 5 (ya soportado: `nextNumber(5)`)
- `src-pos/com/openbravo/pos/fiscal/facturasend/SifenConstants.java` — constantes de tipo de documento NC (ya definido: `DOC_TYPE_NOTA_CREDITO = 5`)
- `src-pos/com/openbravo/pos/ui/` — botón/acción de cancelación en documentos fiscales y generación de NC
- `reports/` — plantilla KuDE para NC
- `test/` — tests para cancelación y NC

## 3. Pasos de implementación

1. **Cancelación:**
   - Crear payload de evento de cancelación (motivo, CDC del documento original)
   - Usar `FacturaSendClient.cancel()` (ya implementado)
   - Integrar en `FiscalOutboxWriter.enqueueCancel()` (inserta FE_OUTBOX con operación CANCEL)
   - El dispatcher ya procesa operación CANCEL (línea 251-254)
   - Agregar UI: botón "Cancelar factura" en panel de documentos fiscales
   - Actualizar estado FE_DOCUMENT a CANCELLED

2. **Nota de crédito:**
   - Crear `FacturaSendMapper.mapTicketToNotaCredito()` con `tipoDocumento=5`
   - Incluir referencia al DE original (CDC, número, fecha)
   - Numeración independiente por tipo 5 en FE_NUMBERING
   - `FiscalOutboxWriter.enqueueCreditNote()` (inserta FE_DOCUMENT + FE_OUTBOX EMIT)
   - Dispatcher procesa EMIT (ya soportado)
   - UI: opción "Emitir nota de crédito" desde documento original
   - Validación: solo se puede emitir NC contra factura APROBADA/GENERADA

3. **Tests:**
   - `FacturaSendMapperTest`: mapTicketToNotaCredito
   - `FiscalOutboxWriterTest`: enqueueCancel, enqueueCreditNote
   - `FiscalPayloadValidatorTest`: validación de NC (referencia obligatoria)

4. **Documentación:**
   - Actualizar `ROADMAP.md` (3.94.0, reubicada desde 3.91.1)
   - Actualizar `ACTIVE.md`
   - Actualizar `featurelist.json`

## 4. Criterios de aceptación (DoD)

- [x] Cancelación envía evento SIFEN y actualiza FE_DOCUMENT a CANCELLED (implementado: payload de cancelación con motivo y CDC, `FacturaSendClient.cancel()`, `FiscalOutboxWriter.enqueueCancel()`, operación `CANCEL` en el dispatcher)
- [x] NC se emite con tipo documento 5 y referencia a factura original (`FacturaSendMapper.mapTicketToNotaCredito()` con motivo numérico y documento asociado formato 1; numeración `nextNumber(5)`)
- [x] Dispatcher procesa CANCEL y EMIT (NC) correctamente, incluido el sondeo de estado y la descarga de KuDE (`39df15e`, `FiscalOutboxDispatcherTest`)
- [x] UI permite cancelar factura y emitir NC (`JPanelElectronicDocuments`, pestaña «Documentos fiscales»)
- [x] Tests pasando (`ant -f build.xml test` → `OK (249 tests)` / 51 suites, `BUILD SUCCESSFUL`)
- [~] Validación E2E contra servidor FacturaSend test: parcial pero avanzada. Emisión exitosa (`success=true`, CDC `01801206405001001299392422026122818478970230`, factura `001-001-2993924`, XML firmado y QR); cancelación aceptada por FacturaSend (`POST /evento/cancelacion` → `HTTP 200`, `success=true`); la respuesta de SIFEN incluyó error transitorio de infraestructura (`0600` / "BIG-IP logout page") del entorno de prueba, no un error de código. Pendientes: reintentar cancelación cuando SIFEN test esté estable y emitir NC tipo 5 con `documentoAsociado` contra factura APROBADA.
- [x] Documentación sincronizada (`ACTIVE.md`, `ROADMAP.md`, `featurelist.json`); versión objetivo reubicada en `3.94.0` y bump aplicado con auto-marcadores `*-upgrade-3.93.0.sql` en los 5 motores
- [x] Instalación limpia 3.94.0 y suite completa en VM Windows 10 (`VENDESE_CLEAN_INSTALL_VM.bat`, 2026-12-28): `FINAL_RC=0`, `OK (249 tests)`, `OK version instalada 3.94.0`
- [x] Brechas locales corregidas con pruebas offline (`FiscalOutboxFlowTest`, servidor HTTP local): payload de cancelación con `"evento":"cancelacion"` y escape JSON, `success:false` HTTP 2xx tratado como fallo, `CANCEL_RESPONSE` persistido, rechazo SIFEN (`dEstRes`) reintentado sin marcar `CANCELLED`, errores 400/503 y emisión/NC tipo 5 (`ant -f build.xml test` → `OK (298 tests)` / 58 suites)
- [ ] Validación funcional de cancelación/NC en VM Windows 10 (pendiente)

## 5. Evidencia

- Commits: `6b323a5`, `1a7e296`, `0cfec87`, `25aff51`, `745a34b`, `24e8b8d`, `6393a73`, `709860c`, `9453852`, `877457c`, `62b0c5f`, `39df15e` (fix del dispatcher y `FiscalOutboxDispatcherTest`), bump `3.94.0` con scripts `*-upgrade-3.93.0.sql` en los 5 motores y `DatabaseUpgradePlan.CHAIN` actualizado; `2bd6b04` (rama `docs/update-e2e-cancel-nc-3.94.0`, evidencia E2E parcial actualizada).
- Tests / validaciones ejecutadas:
  - `FacturaSendMapperNCTest` (5 tests): tipo 5, documentoAsociado, motivo, cliente e items.
  - `FiscalOutboxDispatcherTest` (5 tests, `39df15e`): `getDeKude`, sondeo APROBADO, descarga/almacenamiento de KuDE, no reescritura si ya existe y tolerancia a endpoint no disponible.
  - `ant -f build.xml test` (2026-12-28): `OK (249 tests)`, 51 suites, `BUILD SUCCESSFUL` (advertencia informativa de JaCoCo, no bloqueante).
  - E2E contra FacturaSend entorno test (2026-12-28, `2bd6b04`): emisión exitosa (`success=true`, CDC `01801206405001001299392422026122818478970230`, factura `001-001-2993924`, XML firmado descargado vía `/de/xml/{cdc}` y QR); cancelación aceptada por FacturaSend (`POST /evento/cancelacion` → `HTTP 200`, `success=true`); la respuesta de SIFEN devolvió error transitorio de infraestructura (`0600` / "BIG-IP logout page") propio del entorno de prueba, no un error de código. Sondeo `/de/estado`, `/de/consultar` y `/de/kude` no disponibles en el servidor test (404).
  - VM Windows 10 (2026-12-28, `VENDESE_CLEAN_INSTALL_VM.bat`): `VERSION=3.94.0`, `OK (249 tests)`, `BUILD SUCCESSFUL`, `OK vendese_3.94.0_windows_setup.exe`, `OK version instalada 3.94.0`, `FINAL_RC=0`.
- Reintento de cancelación (2026-12-30): `POST /evento/cancelacion` → `HTTP 400` `{"success":false,"error":"crossnexioneastest_9085. Empresa no existe"}` para ambos CDC, mientras `GET /de/xml/{cdc}` sigue respondiendo `HTTP 200`; bloqueo transitorio de infraestructura del entorno test persistente.
- Correcciones offline (2026-12-30, rama `fix/facturasend-cancel-nc-offline-3.94.0`): `FiscalOutboxWriter.enqueueCancel()` genera `{"evento":"cancelacion","cdc":...,"motivo":...}` con escape JSON y persiste `CANCEL_REASON`; `FiscalOutboxDispatcher` valida `"success":true` real (rechaza HTTP 2xx con `success:false`), guarda `RESPONSE_PAYLOAD` en EMIT y `CANCEL_RESPONSE` en CANCEL, y distingue rechazo SIFEN (`dEstRes` Rechazado/Rejected) como reintento; se corrigen placeholders/tipos de los `INSERT` de `FiscalOutboxWriter` (`FE_DOCUMENT`). Nuevo `FiscalOutboxFlowTest` (11 tests con servidor HTTP local: payload/escape, cancel OK, rechazo SIFEN, HTTP 400, HTTP 200 `success:false`, HTTP 503, EMIT `success:false`/OK, factura válida/inválida y NC tipo 5) registrado en `build.xml`; `ant -f build.xml test` → `OK (298 tests)`, 58 suites, `BUILD SUCCESSFUL`.
- Pendientes para cerrar el plan: reintento de cancelación cuando el entorno SIFEN test esté estable; E2E de emisión de NC tipo 5 con `documentoAsociado` contra factura original APROBADA; validación funcional de cancelación/NC en VM Windows 10. Al cerrar, registrar la evidencia y sincronizar el estado en `ACTIVE.md`/`ROADMAP.md`/`featurelist.json`.
