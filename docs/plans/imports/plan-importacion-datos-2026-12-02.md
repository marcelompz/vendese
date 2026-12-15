# Plan — Mejora de importación de datos

- **id:** PLAN-IMPORTACION-DATOS-2026-12-02
- **dominio:** imports / inventory / customers
- **estado:** en_progreso
- **versión objetivo:** 3.83.7 (mejoras incrementales; bump de FEATURE pendiente de autorización)
- **fecha:** 2026-12-02

## Objetivo

Ampliar la importación por CSV del POS para cubrir imágenes de producto y
clientes, y adaptar la terminología local (RUC en vez de NIF).

## Alcance

1. **Imagen de producto en el importador CSV** (`JPanelCSVImport`): detectar
   automáticamente una columna de ruta de fotografía (image/imagen/foto/photo/
   path/ruta), validar que el archivo exista y sea una imagen legible, y adjuntar
   el `BufferedImage` al producto (`myprod[11]`). Rutas relativas se resuelven
   contra el directorio del CSV. Se reporta un resumen de imágenes no cargadas.
2. **Importar clientes** (`JPanelCSVCustomerImport`): nuevo panel en el menú
   Utilidades → Importar. Reconoce columnas por encabezado (name/nombre,
   taxid/ruc/nif, address/direccion, phone/telefono, email, notes/notas, city,
   postal, country, firstname, lastname, searchkey). Descarta registros sin
   nombre y omite duplicados por RUC/NIF o nombre. Inserta con `SaveProvider`
   sobre `CUSTOMERS`.
3. **Etiqueta NIF → RUC**: `label.taxid` en los bundles `es` pasa de `CIF/NIF`
   a `RUC`.

## Pasos

- [x] Importador de productos: columna de imagen auto-detectada + validación.
- [x] Panel de importación de clientes + enlace en `Menu.Root.txt` + claves i18n.
- [x] `label.taxid=RUC` en `locales/pos_messages_es.properties` y `Spanish/...`.
- [x] Build `ant -f build.xml clean test dist` → `OK (84 tests)`.
- [ ] Validación en VM (importar CSV de prueba con imágenes y clientes).
- [ ] Bump de versión (FEATURE) y release cuando el usuario lo autorice.

## Criterios de aceptación (DoD)

- El importador de productos adjunta la imagen cuando la ruta es válida y avisa
  cuando no puede cargarla.
- El panel de clientes importa correctamente, descarta sin-nombre y duplicados.
- La etiqueta de impuesto en clientes muestra `RUC`.
- Tests en verde y evidencia en VM.

## Evidencia

- VM Windows 10 (2026-12-14): el smoke del PR #4 valido en la VM la parte PYG/buscador de `3.83.7` (formato `G.` sin centimos y denominaciones fijas en el pago); el importador de productos/clientes y la etiqueta `RUC` no se ejercitaron, por lo que el plan sigue `en_progreso`.

- Commits: `c751b66` (imagen producto + RUC), `cb29e0f` (clientes).
- `ant -f build.xml clean test dist` BUILD SUCCESSFUL, `OK (84 tests)` con JDK 17.
- VM Windows 10 (2026-12-03): instalación limpia de `3.83.7` en
  `C:\Users\Marcelo\AppData\Local\vendese` y arranque verificado
  (título `vendese - 3.83.7`, login operativo). Queda pendiente ejecutar una
  importación CSV de prueba con imágenes y clientes dentro de la VM.