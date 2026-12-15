# PLAN-FACTURA-JASPER-2026-12-02 — Factura preimpresa con JasperReports (diseño visual)

- **ID:** `PLAN-FACTURA-JASPER-2026-12-02`
- **Dominio:** `impresion` (transversal: POS / ticket / reportes)
- **Estado:** `cerrado` el 2026-12-15
- **Versión objetivo:** `3.83.6` (PATCH de la línea `3.83`)
- **Fecha:** `2026-12-02`

## 1. Objetivo y alcance
Ofrecer una vía **visual** (WYSIWYG) para diseñar y ajustar la factura preimpresa
usando **Jaspersoft Studio** y el motor **JasperReports** ya integrado, como
alternativa a la plantilla de coordenadas en mm
(`reports/invoice-template.properties`).

Fuera de alcance: la factura fiscal legal (timbrado/SAT), y la impresión sobre
papel preimpreso real sin autorización.

## 2. Archivos / módulos afectados (estimados)
- `reports/invoice.jrxml` (nuevo diseño visual).
- `src-pos/com/openbravo/pos/printer/invoice/` (nuevo servicio de render JRX).
- `src-pos/com/openbravo/pos/sales/JPanelTicket.java` (selección de servicio).
- `build_working.xml` (empaquetar/compilar `.jrxml`).
- `docs/impresion/` (guía de uso de Jaspersoft Studio).

## 3. Pasos de implementación
1. Crear `invoice.jrxml` con **tamaño de página = formulario** (p. ej. 209.9 × 329.8 mm)
   y **márgenes 0**; posicionar campos en mm.
2. Definir `parameters`/`fields` (cliente, RUC, ítems, totales, impuestos).
3. Rellenar con un datasource y **renderizar a PDF**; imprimir con `PrinterJob`.
4. Empaquetar el `.jrxml` (o `.jasper` compilado) en `reports/`.
5. Documentar el flujo en Jaspersoft Studio y la calibración contra el formulario.

## 4. Criterios de aceptación (DoD)
- [x] Diseño visual en Jaspersoft Studio alineado al formulario físico (`invoice.jrxml`).
- [x] Render a imagen y `PrinterJob` con área completa (probado: 1191×1871, 1 página).
- [x] `ant -f build.xml clean test dist` en verde (84 tests).
- [x] Documentación y plan sincronizados (`ACTIVE.md`, `ROADMAP.md`, `featurelist.json`).
- [x] Validación en VM Windows 10 con **PDF virtual** (sin formulario real, aceptado por el usuario el 2026-12-15 como en `3.83.0`/`3.83.1`): render Jasper a PDF + impresión `PrinterJob`→PDFCreator OK. Hallazgo: las filas de relleno imprimían `null` literal → corregido en `InvoiceJasperService.padRows` (claves con `""`) con `InvoiceJasperServiceTest`.

## 5. Evidencia
- `reports/com/openbravo/reports/invoice.jrxml` (página 595×935 pt = 209.9×329.8 mm, márgenes 0).
- `InvoiceJasperService` (fill + `printPageToImage` + `PrinterJob`), flag `machine.invoice.jasper=true`.
- Test de render: `RENDER_OK pages=1 img=1191x1871`.
- `ant clean test dist` BUILD SUCCESSFUL, `OK (84 tests)`.
- VM Windows 10 (2026-12-14): el smoke del PR #4 imprimio el ticket normal a PDFCreator, **sin ejercitar la factura Jasper** (`machine.invoice.jasper=true`); sigue pendiente la validacion de impresion sobre el formulario fisico.
- VM Windows 10 (2026-12-15, instalación `3.83.10`, JDK 17): harness Java sobre el `InvoiceJasperService` real con ticket de muestra (exento + IVA5 + IVA10). `REPORT_LOADED=true`, `RENDER_OK pages=1` (PDF exportado 1.593 bytes tras el fix; texto: líneas `Producto Exento/IVA5/IVA10`, totales `G. 200/105/1.100`, impuestos `G. 5/100`, total `G. 1.405` y monto en palabras, sin `null`), e impresión de producción `PRINT_RESULT=true` vía `PrinterJob`→PDFCreator (spool PDFCreator de 6.688.551 bytes, 2026-12-15 16:20:07). La primera corrida destapó que las filas de relleno (mapas vacíos) se pintaban como `null` literal en JR 4.5.1; fix en `padRows` + `InvoiceJasperServiceTest` (2 tests) y re-validación sin `null`. Sin papel/formulario real, por decisión del usuario.