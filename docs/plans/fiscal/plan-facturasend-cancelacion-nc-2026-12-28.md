# PLAN-FACTURASEND-CANCELACION-NC — Cancelación de facturas y emisión de nota de crédito

- **ID:** `PLAN-FACTURASEND-CANCELACION-NC`
- **Dominio:** fiscal (POS / datos / configuración)
- **Estado:** en_progreso
- **Versión objetivo:** 3.91.1 (PATCH de 3.91.0)
- **Fecha:** 2026-12-28
- **Plan de origen:** `PLAN-FACTURACION-ELECTRONICA-FACTURASEND` (3.91.0)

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
   - Actualizar `ROADMAP.md` (3.91.1)
   - Actualizar `ACTIVE.md`
   - Actualizar `featurelist.json`

## 4. Criterios de aceptación (DoD)

- [ ] Cancelación envía evento SIFEN y actualiza FE_DOCUMENT a CANCELLED
- [ ] NC se emite con tipo documento 5 y referencia a factura original
- [ ] Dispatcher procesa CANCEL y EMIT (NC) correctamente
- [ ] UI permite cancelar factura y emitir NC
- [ ] Tests pasando (`ant -f build.xml clean test`)
- [ ] Validación E2E contra servidor FacturaSend test
- [ ] Documentación sincronizada

## 5. Evidencia

- Commits:
- Tests / validaciones ejecutadas:
