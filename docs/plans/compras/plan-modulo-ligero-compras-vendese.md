# PLAN-MODULO-LIGERO-COMPRAS-VENDESE — Módulo ligero de compras

- **ID:** `PLAN-MODULO-LIGERO-COMPRAS-VENDESE`
- **Dominio:** `compras` (POS / inventario / datos)
- **Estado:** `cerrado`; merge a `main`, bump a `3.95.0` y tag `v3.95.0` aplicados; incluido en la release `v3.97.0` validada en VM Windows 10 el 2026-12-30 (`FINAL_RC=0`, `OK (287 tests)`, `OK version instalada 3.97.0`)
- **Versión objetivo:** `3.95.0` (objetivo original `3.92.0`; rebased porque `3.94.0` ya es la versión runtime y `3.92.0` nunca se publicó)
- **Fecha:** `2026-12-22` (revisión y estado: `2026-12-29`)
- **Autor del plan:** borrador para discusión / implementación
- **Alcance:** *procure-to-stock* simple (sin cuentas corrientes ni contabilidad formal)

---

## 1. Contexto y motivación

Openbravo **ERP** sí tenía un módulo completo de compras (pedidos, albaranes de proveedor, facturas, evaluación de proveedores, etc.).

Openbravo **POS** (y por tanto uniCenta y vendese) **nunca** lo tuvo. Solo existe:

- Diario de stock (`STOCKDIARY`) con motivo `IN_PURCHASE`
- Campo `PRICEBUY` en productos
- Gestión de ubicaciones y transferencias

El objetivo de este plan es añadir un **módulo ligero de compras** reutilizando al máximo la arquitectura actual (Swing + DataLogic + StockDiary + scripts de upgrade multi-motor), sin pretender ser un ERP.

---

## 2. Objetivos y no-objetivos

### 2.1 Objetivos (MVP)

- Alta y mantenimiento de **Proveedores**
- **Pedidos de compra** (cabecera + líneas)
- **Recepción de mercancía** (parcial o total) que actualice stock vía `STOCKDIARY` con motivo `IN_PURCHASE`
- Asociación producto ↔ proveedor (precio de compra, código del proveedor, lead time opcional)
- Informes básicos: pedidos pendientes, recibidos, por proveedor
- Soporte multi-ubicación (respetar `LOCATIONS`)
- Scripts de upgrade en los 5 motores + compatibilidad con el esquema actual

### 2.2 No-objetivos (fase 1 / fuera de alcance)

- Facturas de proveedor / cuentas por pagar
- Órdenes de compra automáticas por punto de reorden (MRP)
- Devoluciones a proveedor con documento formal
- Flujos de aprobación / workflows
- Multi-moneda avanzada
- Integración contable
- Portal de proveedores

---

## 3. Modelo de datos

Todas las tablas nuevas se crean con scripts `*-upgrade-X.Y.Z.sql` en los **cinco motores** vigentes (MySQL/MariaDB, PostgreSQL, Oracle, HSQLDB y SQLite, que es el motor por defecto desde `3.87.1`; Derby se retiró en `3.93.0`) y se registran en la cadena `CHAIN`.

### 3.1 Tablas nuevas

| Tabla | Propósito | Campos principales |
|-------|-----------|--------------------|
| `SUPPLIERS` | Proveedores | `ID` (VARCHAR UUID), `TAXID`, `NAME`, `ADDRESS`, `CITY`, `POSTAL`, `PHONE`, `EMAIL`, `CONTACT`, `NOTES`, `VISIBLE` (BOOLEAN), `CREATED`, `UPDATED` |
| `PRODUCT_SUPPLIER` | Relación producto–proveedor | `ID`, `PRODUCT`, `SUPPLIER`, `SUPPLIER_CODE`, `PRICEBUY`, `MINORDER`, `LEADDAYS`, `PREFERRED` (BOOLEAN) |
| `PURCHASE_ORDERS` | Cabecera de pedido | `ID`, `SUPPLIER`, `DATE`, `STATUS`, `LOCATION`, `NOTES`, `PERSON` (usuario), `TOTAL`, `CREATED`, `UPDATED` |
| `PURCHASE_ORDERLINES` | Líneas del pedido | `ID`, `ORDER_ID`, `LINE`, `PRODUCT`, `ATTSETINSTANCE_ID` (nullable), `UNITS`, `PRICE`, `RECEIVED`, `NOTES` |

### 3.2 Estados del pedido (`STATUS`)

| Valor | Significado |
|-------|-------------|
| `DRAFT` | Borrador, editable |
| `ORDERED` | Confirmado / enviado al proveedor |
| `PARTIAL` | Recepción parcial |
| `RECEIVED` | Completamente recibido |
| `CANCELLED` | Anulado |

### 3.3 Relación con tablas existentes

- Al **recibir**: se inserta registro en `STOCKDIARY` con `REASON = IN_PURCHASE` y se actualiza `STOCKCURRENT`.
- Opcionalmente se actualiza `PRODUCTS.PRICEBUY` cuando el proveedor es el preferido.
- Se reutilizan `LOCATIONS`, `PRODUCTS`, `ATTRIBUTESETINSTANCE`, `PEOPLE` (usuarios).

### 3.4 Índices recomendados

- `SUPPLIERS(TAXID)`, `SUPPLIERS(NAME)`
- `PRODUCT_SUPPLIER(PRODUCT)`, `PRODUCT_SUPPLIER(SUPPLIER)`
- `PURCHASE_ORDERS(SUPPLIER)`, `PURCHASE_ORDERS(STATUS)`, `PURCHASE_ORDERS(DATE)`
- `PURCHASE_ORDERLINES(ORDER_ID)`, `PURCHASE_ORDERLINES(PRODUCT)`

---

## 4. Capas de software (alineación con arquitectura vendese)

### 4.1 DataLogic

Nuevo `DataLogicPurchases` (o extensión controlada de `DataLogicSales` / `DataLogicSystem`):

- CRUD de proveedores
- CRUD de pedidos + líneas
- Método clave de recepción:

```text
receiveOrderLine(orderLineId, units, location, user, notes)
```

Transacción atómica que:

1. Valida que `units > 0` y `units <= (UNITS - RECEIVED)`
2. Actualiza `RECEIVED` en la línea
3. Recalcula el estado del pedido (`PARTIAL` / `RECEIVED`)
4. Inserta en `STOCKDIARY` (`IN_PURCHASE`)
5. Actualiza `STOCKCURRENT`
6. (Opcional) actualiza `PRICEBUY` del producto si es proveedor preferido

Usar el patrón `SentenceExecTransaction` / `Session.begin()` existente.

### 4.2 Paneles Swing (patrón `JPanel*` + `BrowsableEditableData`)

| Panel | Función |
|-------|---------|
| `JPanelSuppliers` | Mantenimiento de proveedores (estilo clientes) |
| `JPanelProductSupplier` | Asignación de proveedores a productos (panel o pestaña en ficha de producto) |
| `JPanelPurchaseOrders` | Lista + editor de pedidos (cabecera + líneas) |
| `JPanelPurchaseReceive` | Pantalla de recepción (seleccionar pedido → indicar cantidades) |

Seguir el patrón MVC de mantenimiento ya usado en inventario/clientes (`BrowsableEditableData`, `EditorRecord`, `JNavigator`, `JSaver`).

### 4.3 Menú y permisos

Añadir sección **Compras** en el recurso `Menu.Root` (BeanShell):

- Proveedores
- Pedidos de compra
- Recepcionar pedidos
- Informes de compras

Nuevos permisos (ejemplo):

- `com.openbravo.pos.purchases.Suppliers`
- `com.openbravo.pos.purchases.Orders`
- `com.openbravo.pos.purchases.Receive`
- `com.openbravo.pos.purchases.Reports`

Incluirlos en los roles por defecto (Administrator / Manager) vía scripts de upgrade o recursos.

### 4.4 Informes (JasperReports)

Mínimo viable:

1. Pedidos pendientes de recepción
2. Historial de recepciones por proveedor / producto / rango de fechas
3. Comparativa precio de compra vs precio de venta (margen estimado)

Ubicación sugerida: `reports/com/openbravo/reports/purchases/`

### 4.5 Internacionalización

- Claves nuevas en `locales` (mínimo `es_ES` y `en_US`)
- Etiquetas de menú, estados, mensajes de validación y reportes

---

## 5. Flujo de usuario (MVP)

1. **Alta de proveedor** → `JPanelSuppliers`
2. **Asociar productos** al proveedor (código del proveedor + precio de compra + preferido)
3. **Crear pedido de compra**:
   - Elegir proveedor y ubicación destino
   - Agregar líneas (búsqueda de producto, cantidad, precio)
   - Guardar como `DRAFT` → pasar a `ORDERED`
4. **Recepcionar**:
   - Abrir pedido en estado `ORDERED` o `PARTIAL`
   - Indicar unidades recibidas por línea
   - Confirmar → genera movimientos de stock y actualiza estado
5. **Consultar** stock e informes

---

## 6. Fases de implementación

### Fase 0 — Preparación (0.5–1 día)

- Revisar `StockDiaryEditor`, `MovementReason`, métodos de stock en `DataLogicSales`
- Definir IDs de permisos y textos i18n base
- Crear entrada en `docs/plans/compras/` y registrar en `ROADMAP.md` / `featurelist.json` / `AGENTS.md`

### Fase 1 — Modelo de datos + DataLogic (2–3 días)

- Scripts de creación/upgrade en los 5 motores
- Entidades + `SerializerRead` / `SerializerWrite`
- `DataLogicPurchases` con tests JUnit básicos
- Migración de arranque idempotente donde aplique

**Criterio de salida:** tests de DataLogic en verde; scripts aplican limpios en SQLite y, al menos, un motor servidor.

### Fase 2 — Proveedores + relación producto (2 días)

- `JPanelSuppliers` (CRUD completo)
- Panel/pestaña Producto ↔ Proveedor
- (Opcional) importación CSV simple de proveedores (reutilizar patrón de clientes)

**Criterio de salida:** se pueden crear proveedores y asociarlos a productos desde la UI.

### Fase 3 — Pedidos de compra (3–4 días)

- Cabecera + líneas editables
- Estados y validaciones (no editar pedidos recibidos, etc.)
- Cálculo de total
- Impresión simple del pedido (Jasper o plantilla de ticket)

**Criterio de salida:** ciclo completo DRAFT → ORDERED funcionando.

### Fase 4 — Recepción e integración con stock (2–3 días)

- Pantalla de recepción
- Transacción atómica → `STOCKDIARY` + `STOCKCURRENT` + actualización de líneas/estado
- Pruebas en SQLite y al menos un motor servidor (MariaDB/MySQL o PostgreSQL)

**Criterio de salida:** recepción parcial y total actualizan stock correctamente; no hay inconsistencias de cantidades.

### Fase 5 — Informes, i18n, permisos y pulido (1–2 días)

- 2–3 reportes Jasper
- Textos en locales principales
- Roles y menú
- Guía de usuario corta (`docs/compras.md` o sección en README)

### Fase 6 — Validación y release

- Suite de tests (no romper los existentes + nuevos)
- Prueba manual en VM Windows con instalador
- Bump de `AppLocal.APP_VERSION`
- Scripts no-op si no hay más cambios de esquema
- Actualizar `ROADMAP.md`, `featurelist.json`, `ARCHITECTURE.md` (si corresponde)
- Publicar release

**Estimación total MVP:** 10–15 días de desarrollo concentrado.

---

## 7. Decisiones de diseño recomendadas

| Tema | Recomendación |
|------|---------------|
| Identificadores | UUID (como el resto del sistema) |
| Estados del pedido | Enum en Java + `VARCHAR` en BD |
| Recepción parcial | Sí, desde el día 1 |
| Precio de compra en línea | Se guarda en la línea del pedido (histórico) |
| Actualizar `PRODUCTS.PRICEBUY` | Solo si el proveedor está marcado como preferido |
| Motivo de stock | Reutilizar `MovementReason.IN_PURCHASE` |
| Multi-ubicación | Obligatorio respetar `LOCATION` del pedido |
| Impuestos en compra | Fuera de alcance del MVP (se puede añadir después) |
| Numeración de pedidos | Secuencia simple o UUID + campo legible opcional |

---

## 8. Riesgos y mitigaciones

| Riesgo | Mitigación |
|--------|------------|
| Inconsistencia stock al fallar la recepción | Transacción única; rollback ante cualquier `BasicException` |
| Scripts de upgrade incompletos en algún motor | Checklist de los 5 motores + test de aplicación en CI si es posible |
| Romper instalaciones existentes | Solo tablas nuevas; no modificar esquema crítico sin scripts de upgrade |
| Complejidad de UI en líneas de pedido | Reutilizar patrones de ticket / catálogo ya existentes |
| Alcance creep (facturas, devoluciones…) | Mantener el documento de no-objetivos visible en el plan y en PRs |

---

## 9. Criterios de aceptación del MVP

- [x] Se pueden crear, editar y desactivar proveedores
- [x] Se pueden asociar productos a proveedores con precio y código
- [x] Se puede crear un pedido en borrador, confirmarlo y recepcionarlo (total o parcial)
- [x] La recepción genera movimientos correctos en `STOCKDIARY` y actualiza `STOCKCURRENT`
- [x] El estado del pedido refleja correctamente parcial / recibido
- [x] Existen al menos dos informes útiles
- [x] Funciona en SQLite (motor por defecto, instalación típica Windows) y en al menos un motor servidor
- [x] Scripts de upgrade aplican en los 5 motores sin error
- [x] Permisos y menú integrados
- [x] Textos en español (es_ES) y inglés (en_US)
- [x] Tests automatizados de la lógica de recepción en verde
- [x] Documentación mínima de uso incluida

---

## 10. Posibles extensiones futuras (fuera del MVP)

- Facturas de proveedor y cuentas por pagar simples
- Devoluciones a proveedor (motivo de stock de salida)
- Punto de reorden / sugerencias de compra
- Importación de pedidos desde CSV/Excel
- Impuestos y retenciones en compra
- Multi-moneda
- Adjuntos (PDF del pedido del proveedor)
- Notificaciones de pedidos pendientes

---

## 11. Estructura de archivos sugerida

```text
src-pos/com/openbravo/pos/purchases/
  ├── DataLogicPurchases.java
  ├── JPanelSuppliers.java
  ├── SuppliersEditor.java
  ├── JPanelPurchaseOrders.java
  ├── PurchaseOrderEditor.java
  ├── PurchaseOrderLineEditor.java
  ├── JPanelPurchaseReceive.java
  └── MovementReasonPurchases.java   (si se necesitan constantes extra)

src-data/... (serializers / modelos si se separan)

reports/com/openbravo/reports/purchases/
  ├── pending_orders.jrxml
  ├── receptions_history.jrxml
  └── purchase_margin.jrxml

src-pos/com/openbravo/pos/scripts/
  ├── HSQLDB-upgrade-X.Y.Z.sql
  ├── MySQL-upgrade-X.Y.Z.sql
  ├── PostgreSQL-upgrade-X.Y.Z.sql
  ├── Oracle-upgrade-X.Y.Z.sql
  └── SQLite-upgrade-X.Y.Z.sql

docs/plans/compras/
  └── plan-modulo-ligero-compras-vendese.md   (este documento)

locales/
  ├── es_ES... (nuevas claves)
  └── en_US... (nuevas claves)
```

---

## 12. Checklist de arranque para el implementador

1. Leer `ARCHITECTURE.md` y la sección de `StockDiary` / `DataLogicSales`
2. Crear rama `feature/purchases-mvp`
3. Registrar la feature en `ROADMAP.md` y `featurelist.json`
4. Implementar Fase 1 (esquema + DataLogic) con tests
5. Iterar paneles (Fases 2–4)
6. Cerrar con informes, i18n, permisos y validación en VM
7. Release con notas claras: “Módulo ligero de compras (MVP) — sin facturas ni CxP”

---

## 13. Resumen ejecutivo

Se propone un **módulo ligero de compras** orientado a comercios que necesitan:

- registrar proveedores,
- armar pedidos,
- recepcionar mercancía,
- y que el stock se actualice de forma fiable,

sin convertir vendese en un ERP.

La implementación se apoya en los patrones ya existentes del proyecto (DataLogic, paneles de mantenimiento, StockDiary, scripts multi-motor y Jasper), con un MVP estimable en **10–15 días** de trabajo concentrado y una ruta clara de extensiones posteriores.

---

*Documento listo para adjuntar a un issue, PR o carpeta `docs/plans/compras/` del repositorio.*

## Estado real y evidencia (2026-12-28)

- **Integrado en `main` (3.87.2, `a0b6e2a`):** esquema de compras en los 5 motores (`SUPPLIERS`, `PRODUCT_SUPPLIER`, `PURCHASE_ORDERS`, `PURCHASE_ORDERLINES`; 55 tablas, PostgreSQL 51; 51 FK y 47 índices), `DataLogicPurchases`, entidades, `SuppliersPanel` (CRUD de proveedores) y `PurchasesDataLogicTest`; scripts `*-upgrade-3.92.0.sql` presentes como marcadores.
- **UI implementada (2026-12-29, rama `feat/compras-orders-reception-ui`):** `JPanelPurchaseOrders` con listado (proveedor/estado/total/recibido/pendiente), editor modal de cabecera (proveedor, ubicación, usuario, fecha, observaciones) y líneas editable (producto, unidades, precio, observaciones), total recalculado, guardar en DRAFT, confirmar a ORDERED, anular/eliminar solo DRAFT y visión de solo lectura para pedidos ya confirmados/recepcionados. `JPanelPurchaseReceive` con selector de pedidos abiertos (ORDERED/PARTIAL), ubicación y usuario, cantidades por línea, recepcionar selección o todo lo pendiente, con `STOCKDIARY` (`IN_PURCHASE`) + `STOCKCURRENT` y recálculo de estado dentro de la transacción de `DataLogicPurchases.receiveOrderLine`. Añadidos `PeopleInfo`/`DataLogicPurchases.listPeople()` y claves i18n `purchases.*` en `locales/pos_messages_es.properties` y `locales/pos_messages.properties`.
- **Tests:** `PurchasesDataLogicTest` → `OK (4 tests)` (incluye nuevo `listPeopleVisible`); compilación del proyecto correcta. La suite completa (`ant -f build.xml test`) reporta 268 tests con 4 fallos previos no relacionados con compras, causados por cambios en el working tree de otros frentes (`CatalogSyncTest`, `ArchitectureBudgetTest` por `SQLiteSchemaMigrator`, `SQLiteSchemaMigrationTest`).
- **Bump 3.95.0 (2026-12-29):** `AppLocal.APP_VERSION`, `build.xml`, `installer/vendese.iss`, `BrandIdentityTest` y `README` sincronizados a `3.95.0`; `*-upgrade-3.95.0.sql` auto-marcador agregado a los 5 motores y `DatabaseUpgradePlan.CHAIN` actualizado con `3.94.0`/`3.95.0`; nuevas pruebas `release3950MigratesFrom3940InOrder`, `release3950SelfVersionUsesMarker` y `release3950Includes3940ScriptFrom3930` en `DatabaseUpgradePlanTest`. Sin cambios de esquema adicionales: el script `*-upgrade-3.94.0.sql` ya llevaba el marcador `3.95.0` y el esquema de apertura de caja.
- **Cierre:** validación funcional en VM Windows 10 completada con la release `v3.97.0` (2026-12-30, `VENDESE_CLEAN_INSTALL_VM.bat`: `FINAL_RC=0`, `OK (287 tests)`, `OK version instalada 3.97.0`); tag `v3.95.0` publicado e incluido en `v3.97.0`.
