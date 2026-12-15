# PLAN-TOTAL-PYG-2026-12-02 — Total resaltado y denominaciones PYG en el pago

- **ID:** `PLAN-TOTAL-PYG-2026-12-02`
- **Dominio:** `pos` (ticket / pago)
- **Estado:** `cerrado` el 2026-12-15 (venta de prueba en VM Windows 10 el 2026-12-14, ver §5); los ajustes PYG de `3.83.7` sobre este mismo plan también **cerrados** el 2026-12-15
- **Versión objetivo:** `3.83.5` (PATCH de la línea `3.83`)
- **Fecha:** `2026-12-02`

## 1. Objetivo y alcance
1. Resaltar el total del ticket: tipografía 2 pt mayor y color verde fluor.
2. En el pago en efectivo, cuando la moneda es PYG, mostrar denominaciones de
   billetes (100.000, 50.000, 20.000, 10.000, 5.000, 2.000) y monedas
   (1.000, 500, 100, 50) con imágenes.

## 2. Archivos / módulos afectados
- `src-pos/com/openbravo/pos/sales/JPanelTicket.java` (total)
- `src-pos/com/openbravo/pos/payment/JPaymentCashPos.java` (denominaciones)
- `src-pos/com/openbravo/pos/templates/pyg.*.jpg` (10 imágenes)
- `src-pos/com/openbravo/pos/forms/AppLocal.java`, `build_working.xml`,
  `installer/vendese.iss`, `test/.../BrandIdentityTest.java` (versión)
- `src-pos/com/openbravo/pos/scripts/*-upgrade-3.83.4.sql` (no-op, 5 motores)

## 3. Pasos de implementación
1. `m_jTotalEuros` → Arial bold 20 pt, foreground `(0,255,0)`.
2. Imágenes PYG reducidas a 256 px en `templates/`.
3. `JPaymentCashPos`: si `format.currency` contiene `G.`, `addPYGButtons()`
   en lugar del script `payment.cash`.
4. Bump de versión y script no-op `*-upgrade-3.83.4.sql`.

## 4. Criterios de aceptación (DoD)
- [x] Compilación y tests pasando (`ant -f build.xml clean test dist`, 84 tests).
- [x] Versión sincronizada.
- [x] Script no-op `*-upgrade-3.83.4.sql` en los 5 motores.
- [x] Documentación actualizada.
- [x] Validación en VM Windows 10 (total verde + denominaciones PYG): instalacion y arranque validados el 2026-12-03 con `3.83.7`, y **venta de prueba el 2026-12-14**: el dialogo de pago mostro las denominaciones PYG (billetes G. 100.000 a 2.000 y monedas 1.000 a 50) y el total del ticket se verifico en verde fluor por pixeles de la captura.

## 5. Evidencia
- Commit: (pendiente de registrar).
- Tests: `ant -f build.xml clean test dist` BUILD SUCCESSFUL, `OK (84 tests)` con JDK 17.
- VM Windows 10 (2026-12-03): build e instalador `3.83.7` generados en la VM con JDK 17
  (`OK (84 tests)`, `FINAL_RC=0`), desinstalación previa e instalación limpia en
  `C:\Users\Marcelo\AppData\Local\vendese`; `db.driverlib` corregido al `lib\derby.jar`
  empaquetado y arranque verificado con título `vendese - 3.83.7` y login con roles
  Employee/Guest/Manager.
- VM Windows 10 (2026-12-14): venta completa con cobro en efectivo; el dialogo «Pago»
  mostro las denominaciones PYG y el total del ticket (G. 20.047) con el formato
  resaltado; confirmacion por pixeles del verde fluor en la zona del total
  (smoke del PR #4, plan de calidad §9.4).
- VM Windows 10 (2026-12-15): el usuario confirmó verificados en VM los ajustes
  `3.83.7` de `Ctrl+F` enfoca **Nombre** y Cambio amarillo.
- Cierre `3.83.7` (2026-12-15): con la venta VM del 2026-12-14 (formato `G.` sin
  céntimos y denominaciones PYG fijas en el pago, ver arriba) y la confirmación
  del usuario del 2026-12-15 (`Ctrl+F`→**Nombre**, Cambio amarillo), quedan
  validados todos los ajustes PYG de este plan; la importación CSV asociada se
  cerró en `PLAN-IMPORTACION-DATOS-2026-12-02`.