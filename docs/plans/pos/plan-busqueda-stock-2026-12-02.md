# PLAN-BUSQUEDA-STOCK-2026-12-02 — El buscador obvia el stock por defecto

- **ID:** `PLAN-BUSQUEDA-STOCK-2026-12-02`
- **Dominio:** `pos` (venta / buscador de productos)
- **Estado:** `en_progreso`
- **Versión objetivo:** `3.83.4` (PATCH de la línea `3.83`)
- **Fecha:** `2026-12-02`

## 1. Objetivo y alcance
Que el buscador de productos muestre todos los artículos con o sin stock por
defecto, para poder encontrar el producto siempre. El usuario puede filtrar por
stock manualmente. Alcance: `ProductFilterSales` (usado por `JProductFinder`).

## 2. Archivos / módulos afectados
- `src-pos/com/openbravo/pos/ticket/ProductFilterSales.java`
- `src-pos/com/openbravo/pos/forms/AppLocal.java` (versión)
- `build_working.xml`, `installer/vendese.iss` (versión)
- `test/com/openbravo/pos/forms/BrandIdentityTest.java` (versión)
- `src-pos/com/openbravo/pos/scripts/*-upgrade-3.83.3.sql` (no-op, 5 motores)

## 3. Pasos de implementación
1. Usar `ListQBFModelNumber.getMandatoryNumber()` (incluye `COMP_NONE`).
2. `activate()` selecciona índice 0 (`COMP_NONE`) y valor 0.
3. `createValue()` no fuerza `GREATER 0`; si el valor es nulo, `COMP_NONE`.
4. Eliminar `System.out.println` de depuración.
5. Bump de versión y script no-op `*-upgrade-3.83.3.sql`.

## 4. Criterios de aceptación (DoD)
- [x] Compilación y tests pasando (`ant -f build.xml clean test dist`, 84 tests).
- [x] Versión sincronizada (`AppLocal`, `build_working.xml`, `vendese.iss`, `BrandIdentityTest`).
- [x] Script no-op `*-upgrade-3.83.3.sql` en los 5 motores.
- [x] Documentación actualizada (`ROADMAP.md`, `featurelist.json`, `ACTIVE.md`, `README.md`, `ARCHITECTURE.md`).
- [ ] Validación en VM Windows 10 (buscador muestra productos sin stock).

## 5. Evidencia
- Commit: (pendiente de registrar).
- Tests: `ant -f build.xml clean test dist` BUILD SUCCESSFUL, `OK (84 tests)` con JDK 17.