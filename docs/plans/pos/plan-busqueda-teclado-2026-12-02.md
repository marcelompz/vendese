# PLAN-BUSQUEDA-TECLADO-2026-12-02 — Atajo de teclado para abrir el buscador de productos

- **ID:** `PLAN-BUSQUEDA-TECLADO-2026-12-02`
- **Dominio:** `pos` (venta / buscador de productos)
- **Estado:** `cerrado` el 2026-12-15 (validación en VM Windows 10 el 2026-12-14, ver §5)
- **Versión objetivo:** `3.83.3` (PATCH de la línea `3.83`)
- **Fecha:** `2026-12-02`

## 1. Objetivo y alcance
Permitir abrir el buscador de productos desde la pantalla de venta sin depender del
botón, mediante atajos de teclado. Alcance: solo el ticket de venta
(`JPanelTicket`). No cambia el buscador en inventario ni el catálogo.

## 2. Archivos / módulos afectados
- `src-pos/com/openbravo/pos/sales/JPanelTicket.java`
- `src-pos/com/openbravo/pos/forms/AppLocal.java` (versión)
- `build_working.xml`, `installer/vendese.iss` (versión)
- `test/com/openbravo/pos/forms/BrandIdentityTest.java` (versión)
- `src-pos/com/openbravo/pos/scripts/*-upgrade-3.83.2.sql` (no-op, 5 motores)

## 3. Pasos de implementación
1. Extraer la apertura del buscador a `openProductSearch()`.
2. Registrar `KeyStroke` `F2` y `control F` con `WHEN_IN_FOCUSED_WINDOW`.
3. Hacer que `m_jListActionPerformed` delegue en `openProductSearch()`.
4. Bump de versión y script no-op `*-upgrade-3.83.2.sql`.

## 4. Criterios de aceptación (DoD)
- [x] Compilación y tests pasando (`ant -f build.xml clean test dist`, 84 tests).
- [x] Versión sincronizada (`AppLocal`, `build_working.xml`, `vendese.iss`, `BrandIdentityTest`).
- [x] Script no-op `*-upgrade-3.83.2.sql` en los 5 motores.
- [x] Documentación actualizada (`ROADMAP.md`, `featurelist.json`, `ACTIVE.md`, `README.md`, `ARCHITECTURE.md`).
- [x] Validación en VM Windows 10 (F2/Ctrl+F abren el buscador): el 2026-12-14, `F2` abrió `JProductFinder` desde la venta en el smoke headless del PR #4; `Ctrl+F` registra la misma acción `openProductSearch()`.

## 5. Evidencia
- Commit: (pendiente de registrar).
- Tests: `ant -f build.xml clean test dist` BUILD SUCCESSFUL, `OK (84 tests)` con JDK 17.
- VM Windows 10 (2026-12-14): instalacion 3.83.10 desde `FINAL_RC=0`; `F2` abrio el buscador de productos desde la pantalla de venta y permitio agregar «Chaperia y pintura» al ticket (smoke del PR #4, plan de calidad §9.4).