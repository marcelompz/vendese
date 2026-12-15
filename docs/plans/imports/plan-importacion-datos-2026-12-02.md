# Plan — Mejora de importación de datos

- **id:** PLAN-IMPORTACION-DATOS-2026-12-02
- **dominio:** imports / inventory / customers
- **estado:** cerrado el 2026-12-15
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
- [x] Validación en VM (importar CSV de prueba con imágenes y clientes): 2026-12-15 en VM Windows 10 contra la Derby instalada de `3.83.10` (backup previo de la BD en el share); clientes: 2 importados, 1 duplicado omitido, 1 sin nombre, 0 errores, verificados en `CUSTOMERS` por RUC; productos: 1 nuevo (`TESTCLOSE001`) con imagen adjunta verificada en `PRODUCTS.IMAGE`, 0 categorías malas.
- [x] Bump de versión: sin bump nuevo — el runtime ya está en `3.83.10` (release publicada, posterior a `3.83.7`); cierre documental.

## Criterios de aceptación (DoD)

- El importador de productos adjunta la imagen cuando la ruta es válida y avisa
  cuando no puede cargarla.
- El panel de clientes importa correctamente, descarta sin-nombre y duplicados.
- La etiqueta de impuesto en clientes muestra `RUC`.
- Tests en verde y evidencia en VM.

## Evidencia

- VM Windows 10 (2026-12-14): el smoke del PR #4 valido en la VM la parte PYG/buscador de `3.83.7` (formato `G.` sin centimos y denominaciones fijas en el pago); el importador de productos/clientes y la etiqueta `RUC` no se ejercitaron, por lo que el plan sigue `en_progreso` (cerrado el 2026-12-15, ver abajo).

- Commits: `c751b66` (imagen producto + RUC), `cb29e0f` (clientes).
- `ant -f build.xml clean test dist` BUILD SUCCESSFUL, `OK (84 tests)` con JDK 17.
- VM Windows 10 (2026-12-03): instalación limpia de `3.83.7` en
  `C:\Users\Marcelo\AppData\Local\vendese` y arranque verificado
  (título `vendese - 3.83.7`, login operativo).
- VM Windows 10 (2026-12-15): importadores ejercitados con harness Java sobre los
  paneles reales (`JPanelCSVCustomerImport` y `JPanelCSVImport`) contra la Derby
  `unicentaopos-database` de la instalación `3.83.10` (backup previo en el share,
  `db-backup-20261215`); el selector de archivos GUI no se ejercitó. Clientes
  (`clientes.csv`): log «Clientes importados: 2 | duplicados omitidos: 1 | sin
  nombre: 1 | errores: 0» y 2 filas verificadas por JDBC (`80010001-1`,
  `80010002-9`). Productos (`productos.csv` + `foto.jpg`): `jTextNew=1`,
  `jTextBadCats=0`, fila `TESTCLOSE001` verificada por JDBC con
  `IMAGE` de 117.618 bytes. Hallazgo de la corrida: la categoría semilla válida
  es `Category Standard` (nombre), no `Standard`.