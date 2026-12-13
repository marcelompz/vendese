# PLAN-WINDOW-TITLE-HEREDADO-2026-12-13 — Marca `vendese` en el `Window.Title` heredado

- **ID:** `PLAN-WINDOW-TITLE-HEREDADO-2026-12-13`
- **Dominio:** `ui` (título de ventana / recursos persistidos en BD)
- **Estado:** `cerrado`
- **Versión objetivo:** `3.83.9` (PATCH de la línea `3.83`)
- **Fecha:** `2026-12-13`
- **Plan de origen:** este documento (residual detectado al cerrar [`PLAN-REBRANDING-VENDESE-2026-11-28`](plan-rebranding-vendese-2026-11-28.md))

## 1. Objetivo y alcance

1. Las bases de datos creadas por versiones anteriores conservan en `RESOURCES` el recurso
   `Window.Title` con el texto heredado («uniCenta oPos - Touch Friendly Point Of Sale»), que
   `JRootApp` muestra en la barra de título. El rebranding cambió las plantillas para
   instalaciones nuevas, pero no los datos ya persistidos.
2. Mostrar la marca actual (`vendese`) sin modificar el dato almacenado y sin agregar
   migraciones de esquema ni reescribir `RESOURCES`.

Fuera de alcance: cambiar el dato en la BD, tocar `KEY_SALT`/`crypt:`, o renombrar los
enlaces e identificadores de atribución a uniCenta.

## 2. Archivos / módulos afectados

- `src-pos/com/openbravo/pos/forms/AppLocal.java` (`normalizeVisibleBrand`, patrón de marcas heredadas).
- `src-pos/com/openbravo/pos/forms/JRootApp.java` (título de ventana en login y pantalla principal).
- `test/com/openbravo/pos/forms/BrandIdentityTest.java` (casos de normalización y bump de versión).
- `src-pos/com/openbravo/pos/scripts/*-upgrade-3.83.8.sql` (no-op, 5 motores).
- Versión sincronizada en `build_working.xml`, `installer/vendese.iss` y `README.md`.

## 3. Pasos de implementación

1. `AppLocal.normalizeVisibleBrand(String)`: reemplaza `uniCenta oPOS`, `unicenta POS` y
   `Openbravo POS` (sin distinguir mayúsculas) por `vendese`; devuelve `null` para `null`.
2. `JRootApp`: aplica la normalización al texto de `Window.Title` al pintar el título.
3. `BrandIdentityTest`: cubre variantes heredadas, texto ya branded y `null`.
4. Bump de `AppLocal.APP_VERSION` a `3.83.9` + script no-op `*-upgrade-3.83.8.sql` (5 motores).

## 4. Criterios de aceptación (DoD)

- [x] Código y tests: `LegacyConfigMigrationTest` y `BrandIdentityTest` en verde (`OK (94 tests)` en la VM).
- [x] El dato persistido `Window.Title` no se modifica; solo cambia lo mostrado.
- [x] Sin scripts de esquema nuevos (el `*-upgrade-3.83.8.sql` solo actualiza `APPLICATIONS.VERSION`).
- [x] Versión `3.83.9` sincronizada (`AppLocal`, `build_working.xml`, `installer/vendese.iss`, `README.md`).
- [x] Instalación limpia en VM Windows 10 con `FINAL_RC=0` y título `vendese - 3.83.9`.
- [x] Release `v3.83.9` publicado con el instalador como asset.

## 5. Evidencia

- Commit funcional: `ac1de31` (`fix: mostrar marca vendese en Window.Title heredado`).
- Rebuild en VM Windows 10 (2026-12-13, JDK 17): `OK (94 tests)`, `FINAL_RC=0`, instalado en
  `%LOCALAPPDATA%\vendese`; login y pantalla principal muestran `vendese - 3.83.9` /
  `vendese - Touch Friendly Point Of Sale` con la BD legacy intacta (`Window.Title` heredado en `RESOURCES`).
- La BD legacy (`APPLICATIONS.VERSION` = `3.83.8`) pidió actualizar y aplicó `*-upgrade-3.83.8.sql`;
  tras aceptar, el login cargó con normalidad (sin `vendese-database` nueva).
- Release [`v3.83.9`](https://github.com/marcelompz/vendese/releases/tag/v3.83.9) publicado con
  `vendese_3.83.9_windows_setup.exe` (217.649.179 bytes) como asset; SHA-256
  `1c7276186fa5af3f19fba2fd972866771599be6f26540c9900cc8f13e27acaa9`.
