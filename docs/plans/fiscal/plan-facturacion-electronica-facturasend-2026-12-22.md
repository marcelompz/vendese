# PLAN-FACTURACION-ELECTRONICA-FACTURASEND — Facturación electrónica SIFEN en `vendese` con FacturaSend

- **ID:** `PLAN-FACTURACION-ELECTRONICA-FACTURASEND`
- **Dominio:** `fiscal` (transversal: pos / datos / configuración / impresión)
- **Estado:** `en_progreso` (Fase 0 y Fases 1.1/1.2 integradas en `main` en `3.87.1`; E2E de emisión validado 2026-12-27/28: `POST /lote/create` → `200 OK success=true`, CDC `01801206405001002000000122026122718419366395`, documento `001-002-0000001`, XML firmado 10.522 bytes vía `/de/xml/{cdc}` y QR; mapper rework (nested objects, campos `unidadMedida`/`moneda`/`presencia`); `JPanelElectronicDocuments` con pestaña «Documentos fiscales» (cancelación/NC); fix del dispatcher fiscal `FiscalOutboxDispatcher` (`39df15e`: `pollDocumentStatus` selecciona `ID`/`CDC`/`KUDE`, consultas migradas a `PreparedSentence` y `.list()`, `buildStatusParams` actualiza `APPROVED_AT`/`NEXT_POLL_AT`; nuevo `FiscalOutboxDispatcherTest` con 5 tests); `ant -f build.xml test` → `OK (249 tests)` / 51 suites, `BUILD SUCCESSFUL`; validación VM Windows 10 (`VENDESE_CLEAN_INSTALL_VM.bat`): `FINAL_RC=0`, `OK (249 tests)`, `OK version instalada 3.94.0`; manual de usuario actualizado en `docs/manual/FACTURACION-ELECTRONICA.md` para v3.94.0 con UI, cancelación, NC, dispatcher y solución de problemas. Pendientes: E2E de sondeo con POS corriendo (endpoint `/de/kude` no disponible en entorno test; XML sí), validación funcional de FacturaSend/cancelación-NC en VM; E2E de cancelación/NC parcial: cancelación aceptada por FacturaSend (`POST /evento/cancelacion` → `HTTP 200`, `success=true`) con respuesta SIFEN de error transitorio de infraestructura `0600` / "BIG-IP logout page"; pendientes reintento con SIFEN estable y NC tipo 5 contra factura APROBADA.)
- **Versión objetivo:** `3.94.0` (reubicada desde `3.91.0` para mantener el orden ascendente tras `3.93.0`; incluye cancelación/NC del plan `PLAN-FACTURASEND-CANCELACION-NC`; base integrada en `3.87.1`)
- **Fecha:** `2026-12-22` (revisión y estado: `2026-12-28`)
- **Referencias de diseño (repositorio externo `/opt/orderflow`):** `docs/plans/fiscal/planes/PLAN_FACTURASEND_INTEGRATION.md`, `docs/guides/FacturaSend.md` y la implementación `backend/src/integrations/facturasend/*`.

> **Nota de versión:** `3.88.0` está reservada para OmniFlow (en progreso), `3.89.0` para apertura de caja (propuesta) y `3.90.0` para SaaS/PostgreSQL (diferida). Las líneas `3.91.0` y `3.91.1` (cancelación/NC) quedaron reubicadas en `3.94.0` (`en_progreso`); el release solo se autoriza explícitamente. La línea base del proyecto es Java 17 y `AppLocal.APP_VERSION` está en `3.94.0`.

---

## 1. Objetivo y alcance

### 1.1 Objetivo

Permitir que `vendese` emita **Documentos Electrónicos (DE)** de Paraguay (SIFEN) a través de la API de **FacturaSend**, replicando la lógica funcional ya existente en OrderFlow (`emitDirect`, `toDeFromDirect`, `toCancelEvent`, `toCreditNote`, sondeo de estado, persistencia y auditoría) pero adaptada a las restricciones reales de un POS de escritorio:

- Java 17 (línea base desde `3.93.0`, `source/target 17`), Swing, Ant, sin runtime de Node ni ORM.
- Funcionamiento **offline-first**: una caída de red, de FacturaSend o de SIFEN **nunca** impide cobrar, guardar el ticket ni imprimir el comprobante de venta.
- Base de datos local con cinco motores: SQLite (por defecto desde `3.87.1`), MySQL/MariaDB, PostgreSQL, Oracle y HSQLDB (Derby se retiró en `3.93.0`).
- Instalación de un solo local/terminal o varias terminales contra la misma BD.
- Licencia GPLv3: la integración se hace **por HTTP contra un servicio externo**, sin enlazar código propietario en la JVM de `vendese` y sin introducir dependencias nuevas sin revisión de licencia.

El flujo objetivo es:

```text
Cobro en vendese
  └─ transacción de venta (RECEIPTS + TICKETS + TICKETLINES + PAYMENTS + TAXLINES)
       ├─ asigna número local FE_NUMBERING (según establecimiento/punto/tipo)
       ├─ guarda snapshot FE_DOCUMENT (PENDING) + FE_OUTBOX (EMIT)   ← misma transacción
       └─ el POS continúa: imprime ticket y cierra la venta

Dispatche* en segundo plano (hilo daemon con Session propia)
  └─ POST /lote/create?draft=&xml=true&qr=true&tax=true
       ├─ éxito → CDC / estado / XML / QR + FE_DOCUMENT actualizado
       ├─ error transitorio → reintento con backoff (FE_OUTBOX)
       └─ error de validación → ERROR visible para el operador

Sondeo de estado
  └─ GET /de/estado/{cdc} hasta Aprobado / Rechazado / Cancelado

Operador
  └─ panel “Facturación electrónica”: ver, reintentar, actualizar, XML, KuDE/QR, cancelar, (fase posterior) NC
```

### 1.2 Incluido en este plan

- Configuración de FacturaSend en `vendese.properties` (URL base, tenant, API key cifrada, establecimiento/punto, datos del emisor/responsable, modo borrador, parámetros de reintento).
- Modelo de datos fiscal (`FE_NUMBERING`, `FE_DOCUMENT`, `FE_OUTBOX`) en los **5** motores y scripts de creación/actualización.
- Extensión de `CUSTOMERS` (códigos SIFEN de ubicación, país, tipo de contribuyente, etc.) y `PRODUCTS` (NCM, unidad de medida, tipo/proporción de IVA).
- Catálogo de ubicaciones SIFEN offline (con opción de actualización desde la API).
- Mapeo `TicketInfo`/`TICKETLINES`/`TAXES`/`PAYMENTS` → JSON DE de FacturaSend.
- Emisión asíncrona mediante outbox transaccional, reintentos, sondeo de estado y auditoría.
- Panel de configuración con “Probar conexión” y panel de documentos con reimpresión de KuDE/QR, XML y cancelación.
- Pruebas JUnit por unidad, esquema/paridad SQLite, outbox y cliente HTTP; validación manual en VM Windows 10 con SQLite.
- Corrección previa (Fase 0) de una regresión del flujo de cierre de venta detectada en el código actual.

### 1.3 Fuera de alcance (fases posteriores o nunca)

- Firmar XML, gestionar certificados digitales o hablar directamente con SIFEN: **FacturaSend** encapsula firma, envío y CDC.
- Sustituir la factura preimpresa/Jasper existente (`PLAN-impresion-factura-preimpresa-vendese-2026-11-27`, `PLAN-FACTURA-JASPER-2026-12-02`); esta integración agrega el comprobante fiscal electrónico.
- Contabilidad, libros, conciliación bancaria o integración ERP/Odoo.
- Facturación multi-moneda (fase 1 solo PYG; FacturaSend soporta más monedas, pero `vendese` es PYG-céntrico y no guarda tipo de cambio en el ticket).
- Autofactura, factura de remisión, notas de débito y nota de crédito completa: se contemplan en el modelo y en la hoja de ruta, pero la **Fase 1 emite facturas (tipo 1) de ventas normales**; las devoluciones/NC se implementan en fase posterior con vínculo al CDC original.
- Facturación electrónica “en la nube” desde OmniLedger: este plan implementa el modo **directo desde el POS**. La Fase 4 de `PLAN-INTEGRACION-OMNIFLOW-ECOSYSTEM` seguía delegando SIFEN en OmniLedger; se documenta la convivencia y la regla de no duplicar emisión.
- Multi-tenant SaaS/PostgreSQL (`3.90.0`): las tablas nuevas llevan `TENANT_ID` para no cerrar la puerta, pero no se implementa aislamiento multi-tenant.

### 1.4 Relación con OmniFlow

- `PLAN-INTEGRACION-OMNIFLOW-ECOSYSTEM` (`3.88.0`) ya tiene emisor/outbox para eventos `sale.completed`, `sale.voided`, `shift.closed` y una tabla `INTEGRATION_OUTBOX`.
- Este plan **no reutiliza** `INTEGRATION_OUTBOX` ni `OutboxDispatcher` para FacturaSend: los estados, payloads y ciclo de vida fiscal son distintos. Se **reutiliza el patrón** (outbox transaccional, hilo daemon, `Session` propia, backoff, nunca bloquear la venta) en un paquete y tablas propias.
- Si en una instalación están activos OmniFlow y FacturaSend directo, debe existir una única autoridad de emisión fiscal. Regla propuesta: `facturasend.enabled=true` emite desde `vendese`; si la instalación usa OmniLedger para SIFEN, `facturasend.enabled=false`. No se emite el mismo ticket por dos vías.

---

## 2. Datos de conexión FacturaSend (entorno de prueba)

Tomados de `/opt/orderflow/docs/guides/FacturaSend.md` y verificados contra `facturasend.constants.ts`/`facturasend.client.ts`. **No se hardcodean en el código**; se cargan desde la configuración cifrada del POS.

| Parámetro | Valor de prueba |
|---|---|
| URL base | `http://174.138.49.55:85/api/crossnexioneastest_9085` |
| `tenantInPath` | `false` (la URL base ya contiene el path del tenant) |
| API key | `api_key_D7B70187-F641-45A7-B974-AF31A6C4E5B6` |
| Usuario/password del portal | `soporte@crossnexion.com` / `Cross1983_` (credenciales del portal; **no** las usa la API del POS) |
| Autenticación API | `Authorization: Bearer <apiKey>` |
| Modo borrador | `draftMode=true` por defecto en pruebas (no envía a SIFEN) |
| Producción (referencia) | `https://api.facturasend.com.py`, con `tenantInPath=true` si corresponde |

> **Seguridad:** el entorno de prueba usa HTTP sin TLS. La API key viaja en claro por la red; usarlo **solo** para pruebas controladas. La configuración debe advertir si la URL no es HTTPS y no está marcada como entorno de prueba. En producción se exige HTTPS y credenciales emitidas para el tenant real. Rotar la clave de prueba si el repositorio o los logs se hacen públicos.

### 2.1 Endpoints a implementar en `FacturaSendClient`

| Método | Ruta | Uso |
|---|---|---|
| `GET` | `/test` | Probar conexión (el cliente de OrderFlow usa `GET`; la guía menciona `POST`: confirmar contra el servidor de prueba antes de cerrar la implementación) |
| `POST` | `/lote/create?draft=&xml=&qr=&tax=` | Crear DE; body = array JSON `[de]`; usar `xml=true`, `qr=true`, `tax=true` |
| `GET` | `/de/estado/{cdc}` | Consultar estado SIFEN asíncrono |
| `GET` | `/de/xml/{cdc}` | Obtener XML del DE |
| `GET` | `/de/kude/{cdc}` | Obtener KuDE (respuesta `{ kude, pdf_url }`) |
| `GET` | `/de/consultar/{cdc}` | Consultar detalle del DE |
| `POST` | `/evento/cancelacion` | Evento de cancelación (`{ evento: "cancelacion", cdc, motivo }`) |
| `GET` | `/ubicaciones/departamentos` | Catálogo SIFEN de departamentos |
| `GET` | `/ubicaciones/distritos` | Catálogo SIFEN de distritos |
| `GET` | `/ubicaciones/ciudades` | Catálogo SIFEN de ciudades |

Construcción de URL: `baseUrl` sin barra final + `/<tenantId>` solo si `tenantInPath=true` + ruta. Timeout de conexión/lectura 10 s. Envío de `Authorization`, `Content-Type: application/json; charset=utf-8` y `Accept: application/json`. En `/ubicaciones/*`, OrderFlow no envía `Authorization`; en `vendese` se enviará igualmente el Bearer y se verificará en la prueba de integración.

---

## 3. Línea base de `vendese` y brechas detectadas

### 3.1 Arquitectura y restricciones

- `vendese` es un POS Java 17/Swing con Ant (`build.xml`), build reproducible y presupuesto de clases de 800 líneas (`ArchitectureBudgetTest`). Las clases nuevas deben ser pequeñas y cohesionadas.
- La capa de datos es propia (`Session`, `PreparedSentence`, `DataParams`, `Transaction`, `SentenceExec`), no JPA/Hibernate. Las consultas deben ser SQL portable para los 5 motores.
- La cadena de migraciones es `DatabaseUpgradePlan` en `src-data`; cada versión tiene `*-upgrade-<versión>.sql` por motor y un `CHAIN` que enumera las versiones. `*-create.sql` debe reflejar el esquema final.
- `JRootApp` instala la configuración de OmniFlow con `IntegrationConfig.activateAndStart(m_props)` y un `OutboxDispatcher` daemon que abre su propia `Session`. La configuración de secretos usa `AltEncrypter` con valores `crypt:`.
- No hay librería JSON genérica en `lib/` (solo `jasperreports-json.jar`, no adecuada como API general). `IntegrationEventFactory`/`GastroOrderParser` ya construyen/parsean JSON a mano. Se mantiene esa línea: utilidad JSON interna pequeña y testeada, sin agregar Jackson/Gson.
- No hay generador QR en `lib/`: `barcode4j-2.0` solo cubre Code128/EAN13/DataMatrix/PDF417 y `iText-2.1.7` no trae QR. La impresión de KuDE/QR requiere decisión explícita (ver §9 y §13).
- `TicketInfo` expone `ticketId`, `tickettype`, `date`, `user`, `customer`, `activeCash`, `lines`, `payments`, `taxes`, `properties`, `transactionID`; `TicketLineInfo` expone producto, unidades, precio, impuesto (`TAXID`/`TAXES.RATE`), atributos y `getPrice()`/`getPriceTax()`. `TAXLINES` guarda base e impuesto por tasa.

### 3.2 Brecha bloqueante: regresión en el cierre de venta actual

En el código actual (`src-pos/com/openbravo/pos/sales/ticket/TicketPricingService.java`, `checkout()`), el flujo posterior al pago **solo ejecuta** `executeEvent(ticket, ticketext, "ticket.save")` y devuelve `resultok=true` si el script no devuelve error. Ya **no** ejecuta:

1. `dlSales.saveTicket(ticket, m_App.getInventoryLocation())`;
2. `executeEvent(ticket, ticketext, "ticket.close", new ScriptArg("print", paymentdialog.isPrintSelected()))`;
3. `printTicket("Printer.Ticket"/"Printer.Ticket2", ...)`;
4. `InvoiceJasperService`/`InvoicePrintService` para `RECEIPT_NORMAL`;
5. limpieza de mesa en modo restaurant (`restDB.clear...`).

El flujo histórico de `239df5f^:JPanelTicket.java` (método `closeTicket`, líneas ~1034–1055) sí hacía todo lo anterior. En la BD exportada de la instalación activa, `Ticket.Buttons` no tiene mapeo para `ticket.save`, por lo que el evento devuelve `null` sin guardar ni imprimir. Esto coincide con la extracción de servicios de la Fase 4 (`239df5f`) y debe tratarse como **prerrequisito bloqueante** de FE: el outbox fiscal se engancha en `DataLogicTicketStore.saveTicket`, por lo que si el ticket no se persiste, no hay documento fiscal ni impresión.

**Fase 0 (obligatoria, antes de FE):** restaurar el flujo de guardado/impresión en `TicketPricingService.checkout()` (idealmente extrayendo la finalización transaccional a un método/servicio testeable) y añadir pruebas que verifiquen que una venta normal llama a `saveTicket`, dispara `ticket.close`, imprime el ticket y ejecuta la factura preimpresa/Jasper. Definir si el fallo de `saveTicket` debe seguir considerando la venta “OK” como el código histórico (hoy muestra mensaje pero continúa) o, preferiblemente, devolver `false` para no cerrar el diálogo de venta; documentar la decisión. Esta corrección puede publicarse como PATCH independiente (`3.87.1`) si se autoriza, o como primer paso de la línea `3.91.0`.

**Decisión y estado de Fase 0 (2026-12-22):** se restauró el flujo completo en `TicketPricingService.checkout()` delegando el cierre posterior al cobro en `TicketCheckoutFinalizer` (`saveTicket` → `ticket.close` → impresión `Printer.Ticket`/`Printer.Ticket2` → factura Jasper/preimpresa → limpieza de mesa). Si `saveTicket` falla, se muestra el aviso y **se devuelve `false`**, sin imprimir ni marcar la venta como completada, para permitir reintentar. Se añadieron pruebas en `TicketCheckoutFinalizerTest` (registradas en `build.xml`): orden del flujo, aborto ante fallo de guardado, `ScriptArg("print")`, selección de recurso de impresión, factura solo para venta normal, limpieza de mesa y delegación desde `TicketPricingService`. Validación automatizada local: `OK` en las pruebas nuevas y en `TicketPricingServiceTest`/`ArchitectureBudgetTest`. Pendiente de Fase 0 para cierre definitivo: prueba manual de venta completa en VM Windows 10 + SQLite (Derby ya no forma parte del proyecto), dado que el entorno de ejecución de entonces no tenía Windows/impresora y el `ant test` completo falla por dos causas preexistentes ajenas a este cambio (falta de `javac` en el `PATH` para compilar reportes Jasper y `BrandIdentityTest` esperando `3.87.0` tras el bump concurrente a `3.87.1`).

### 3.3 Brechas de datos

- `CUSTOMERS` no tiene códigos SIFEN de departamento/distrito/ciudad/país, nombre de fantasía, tipo de contribuyente ni documento del consumidor. Hoy tiene `TAXID`, `NAME`, `ADDRESS`, `CITY`, `REGION`, `COUNTRY`, `EMAIL`, `PHONE`, etc. (texto libre).
- `PRODUCTS` no tiene NCM, unidad de medida SIFEN ni tipo/proporción de IVA. `TAXCAT` es una categoría de impuesto (`TAXCATEGORIES`), y la tasa real de la línea sale de `TAXES.RATE`.
- Los datos semilla de `TAXES` solo traen `Tax Exempt` (0) y `Tax Standard` (0.10). No existe semilla de IVA 5%; el administrador puede crear una tasa `0.05`.
- `PAYMENTS` guarda nombres de medio de pago (`cash`, `cashrefund`, `debt`, `cashin`, `cashout`, etc.) y montos; no hay tipo SIFEN ni datos de tarjeta/cheque.
- `TICKETS` tiene `TICKETTYPE` (`0` normal, `1` refund, `2` payment, `3` nosale), `CUSTOMER`, `ID`, `TICKETID`; no hay vínculo directo entre una devolución y el ticket/CDC original. `RECEIPTS.ATTRIBUTES` guarda propiedades XML del ticket (potencial lugar para referencias, pero no se usa hoy para NC).
- `TicketInfo` no almacena moneda ni tipo de cambio; `Formats` está orientado a PYG sin decimales.

---

## 4. Decisiones de diseño

| Tema | Decisión propuesta |
|---|---|
| Acoplamiento | Paquete nuevo `com.openbravo.pos.fiscal` (con subpaquete `facturasend`), sin extender `com.openbravo.pos.integration` de OmniFlow. |
| Emisión | Outbox transaccional propio: `FE_DOCUMENT` + `FE_OUTBOX`, insertado en la misma transacción que `RECEIPTS/TICKETS/TICKETLINES/PAYMENTS/TAXLINES`. |
| Bloqueo de venta | La emisión remota nunca corre en el hilo de UI ni dentro de la transacción de venta. Si el esquema fiscal no existe o falla el encolado, se registra el error y la venta continúa. |
| Numeración | Secuencia local `FE_NUMBERING` por `(TENANT_ID, ESTABLECIMIENTO, PUNTO, DOC_TYPE)`, asignada dentro de la transacción de venta; el CDC lo devuelve FacturaSend. |
| Estado | Estado local (`STATUS`) + estado SIFEN informado (`SIFEN_ESTADO`) + estado de operaciones en cola. UI muestra ambos con etiquetas legibles. |
| Secretos | `facturasend.api.key` y credenciales sensibles como `crypt:` con `AltEncrypter` y passphrase `"cypherkey" + tenantId` (convención `IntegrationConfig`/`db.password`). Nunca en logs ni en el repositorio. |
| Entorno | `facturasend.environment=test|prod`; en test se permite HTTP con advertencia, `draftMode` por defecto `true`; en prod se exige HTTPS. |
| Multi-terminal | Varias terminales contra la misma BD comparten numeración y documentos; el dispatcher reclama trabajos con lease optimista (`LOCKED_BY`, `LOCKED_UNTIL`) y la secuencia usa `UPDATE ... WHERE NEXT_NUMBER=?` con reintentos. |
| Impresión | El ticket de venta normal sigue imprimiéndose como hoy. El KuDE/QR se imprime/reimprime cuando el DE tiene CDC/QR (o KuDE del proveedor); no se bloquea el cobro esperando a SIFEN. |
| Coexistencia con FacturaSend vía OmniLedger | Regla de autoridad única: `facturasend.enabled` directo o eventos a OmniLedger, nunca ambos para el mismo ticket. |

---

## 5. Modelo de datos

### 5.1 Tablas nuevas

Tipos lógicos por motor (seguir el estilo de `INTEGRATION_OUTBOX` en cada `*-create.sql`/`*-upgrade-*.sql`):
`VARCHAR(n)`, `INTEGER`/`SMALLINT`, `TIMESTAMP`, `DOUBLE PRECISION` (MySQL: `DOUBLE`), `CLOB`/`TEXT`/`LONGTEXT`/`CLOB`, `BOOLEAN`/`SMALLINT`.

#### `FE_NUMBERING`

| Columna | Tipo | Nulo | Semántica |
|---|---|---|---|
| `TENANT_ID` | VARCHAR(64) | no | Tenant/configuración FacturaSend |
| `ESTABLECIMIENTO` | INTEGER | no | Número de establecimiento SIFEN |
| `PUNTO` | VARCHAR(8) | no | Punto de exposición (ej. `001`) |
| `DOC_TYPE` | INTEGER | no | 1=Factura, 5=NC, 6=ND, 7=Remisión |
| `SERIE` | VARCHAR(8) | sí | Serie opcional |
| `NEXT_NUMBER` | INTEGER | no | Próximo número a asignar (inicia en 1) |
| `UPDATED_AT` | TIMESTAMP | no | Última asignación |

PK: `(TENANT_ID, ESTABLECIMIENTO, PUNTO, DOC_TYPE)`.

#### `FE_DOCUMENT`

| Columna | Tipo | Nulo | Semántica |
|---|---|---|---|
| `ID` | VARCHAR(256) | no | UUID local del documento fiscal |
| `TENANT_ID` | VARCHAR(64) | no | Tenant/configuración |
| `ENVIRONMENT` | VARCHAR(16) | no | `test` / `prod` |
| `DRAFT` | SMALLINT | no | 1 si se envió en modo borrador; default 1 |
| `TICKET_ID` | VARCHAR(256) | sí | `RECEIPTS.ID` (sin FK: el histórico fiscal sobrevive a borrados) |
| `TICKET_TYPE` | INTEGER | sí | `TICKETS.TICKETTYPE` al emitir |
| `DOC_TYPE` | INTEGER | no | Tipo de DE |
| `ESTABLECIMIENTO` | INTEGER | no | Copia del numerador |
| `PUNTO` | VARCHAR(8) | no | Copia del numerador |
| `SERIE` | VARCHAR(8) | sí | Serie opcional |
| `DOC_NUMBER` | INTEGER | no | Número asignado por `FE_NUMBERING` |
| `NUMBER_TEXT` | VARCHAR(32) | sí | Texto `001-001-0000001` (derivado/actualizado al responder) |
| `CDC` | VARCHAR(44) | sí | Código de control de 44 dígitos devuelto por FacturaSend |
| `STATUS` | VARCHAR(24) | no | Estado local: `PENDING`, `PROCESSING`, `GENERATED`, `APPROVED`, `REJECTED`, `ERROR`, `REVIEW`, `CANCEL_PENDING`, `CANCELLED` |
| `SIFEN_ESTADO` | VARCHAR(64) | sí | Estado crudo informado por FacturaSend/SIFEN (ej. `0-Generado`, `Aprobado`) |
| `RELATED_DOCUMENT_ID` | VARCHAR(256) | sí | Documento local original (para NC/ND) |
| `RELATED_CDC` | VARCHAR(44) | sí | CDC original referenciado por NC/ND |
| `TOTAL` | DOUBLE PRECISION | sí | Total del ticket al emitir (control/cuadratura) |
| `CURRENCY` | VARCHAR(3) | no | `PYG` en fase 1 |
| `CUSTOMER_ID` | VARCHAR(256) | sí | `CUSTOMERS.ID` (si existe) |
| `CUSTOMER_RUC` | VARCHAR(32) | sí | RUC normalizado sin guiones |
| `CUSTOMER_NAME` | VARCHAR(1024) | sí | Razón social/consumidor usado |
| `REQUEST_PAYLOAD` | CLOB | sí | Snapshot JSON del DE enviado/por enviar |
| `RESPONSE_PAYLOAD` | CLOB | sí | Última respuesta JSON de FacturaSend |
| `XML` | CLOB | sí | XML del DE devuelto/obtenido |
| `QR` | VARCHAR(2048) | sí | URL del QR SIFEN |
| `KUDE` | CLOB | sí | Respuesta/contenido KuDE si se descarga |
| `ERROR` | VARCHAR(1024) | sí | Último error legible |
| `CANCEL_REASON` | VARCHAR(512) | sí | Motivo de cancelación |
| `CANCEL_RESPONSE` | CLOB | sí | Respuesta del evento de cancelación |
| `POLL_ATTEMPTS` | INTEGER | no | Intentos de sondeo; default 0 |
| `CREATED_AT` | TIMESTAMP | no | Alta |
| `UPDATED_AT` | TIMESTAMP | no | Última modificación |
| `SENT_AT` | TIMESTAMP | sí | Primer envío exitoso/recibido por FacturaSend |
| `APPROVED_AT` | TIMESTAMP | sí | Aprobación SIFEN |
| `CANCELED_AT` | TIMESTAMP | sí | Cancelación confirmada |
| `NEXT_POLL_AT` | TIMESTAMP | sí | Próximo sondeo de estado |

Restricciones/índices:
- PK `FE_DOCUMENT(ID)`.
- Único `FE_DOC_NUM_UQ (TENANT_ID, ENVIRONMENT, ESTABLECIMIENTO, PUNTO, DOC_TYPE, DOC_NUMBER)`.
- Índices `FE_DOC_CDC_IDX(CDC)`, `FE_DOC_STATUS_IDX(STATUS, NEXT_POLL_AT)`, `FE_DOC_TICKET_IDX(TICKET_ID)`.

#### `FE_OUTBOX`

| Columna | Tipo | Nulo | Semántica |
|---|---|---|---|
| `ID` | VARCHAR(256) | no | UUID de la operación |
| `DOCUMENT_ID` | VARCHAR(256) | no | `FE_DOCUMENT.ID` |
| `OPERATION` | VARCHAR(16) | no | `EMIT` o `CANCEL` (el sondeo de estado se agenda en `FE_DOCUMENT.NEXT_POLL_AT`) |
| `IDEMPOTENCY_KEY` | VARCHAR(256) | no | Clave estable; para estas operaciones `documentId + ":" + OPERATION` |
| `PAYLOAD` | CLOB | sí | Payload de la operación (p. ej. motivo de cancelación) |
| `STATUS` | VARCHAR(16) | no | `PENDING`, `PROCESSING`, `SENT`, `FAILED`, `DEAD` |
| `ATTEMPTS` | INTEGER | no | Reintentos realizados; default 0 |
| `LAST_ERROR` | VARCHAR(512) | sí | Último error |
| `NEXT_ATTEMPT_AT` | TIMESTAMP | sí | Próximo intento (backoff) |
| `LOCKED_BY` | VARCHAR(128) | sí | Terminal/hilo que tomó el trabajo |
| `LOCKED_UNTIL` | TIMESTAMP | sí | Vencimiento del lease |
| `CREATED_AT` | TIMESTAMP | no | Alta |
| `UPDATED_AT` | TIMESTAMP | no | Última modificación |

PK `FE_OUTBOX(ID)`; único `FE_OUTBOX_IDEM_UQ(IDEMPOTENCY_KEY)`; índice `FE_OUTBOX_DUE_IDX(STATUS, NEXT_ATTEMPT_AT)`; índice `FE_OUTBOX_DOC_IDX(DOCUMENT_ID)`.

> **Nota de integridad:** no se crean FK hacia `RECEIPTS`, `TICKETS`, `CUSTOMERS` ni `PRODUCTS`: la auditoría fiscal debe sobrevivir al borrado de un ticket (`deleteTicket`) o de un maestro. Las relaciones con esas tablas se guardan como IDs y se muestran en la UI con `LEFT JOIN`.

### 5.2 Columnas nuevas en `CUSTOMERS`

| Columna | Tipo | Nulo | Semántica |
|---|---|---|---|
| `SIFEN_DEPT_CODE` | INTEGER | sí | Código FacturaSend/SIFEN de departamento |
| `SIFEN_DIST_CODE` | INTEGER | sí | Código de distrito |
| `SIFEN_CITY_CODE` | INTEGER | sí | Código de ciudad |
| `SIFEN_COUNTRY_CODE` | VARCHAR(3) | sí | País ISO/SIFEN; default lógico `PRY` |
| `SIFEN_FANTASY_NAME` | VARCHAR(256) | sí | Nombre de fantasía |
| `SIFEN_TAXPAYER_TYPE` | INTEGER | sí | 1 persona física, 2 persona jurídica (si falta, inferir por RUC) |
| `SIFEN_DOC_TYPE` | INTEGER | sí | Tipo de documento del receptor (si aplica) |
| `SIFEN_DOC_NUMBER` | VARCHAR(32) | sí | Número de documento (si aplica) |
| `SIFEN_ADDRESS_NUMBER` | VARCHAR(32) | sí | Número de casa/dirección |

Se mantienen `TAXID` (RUC), `NAME` (razón social), `ADDRESS`, `CITY`, `REGION`, `COUNTRY`, `EMAIL`, `PHONE`, `NOTES`. Los campos nuevos son **nullable** para compatibilidad; la UI de cliente muestra una pestaña “Facturación electrónica” con combos en cascada departamento → distrito → ciudad (catálogo offline, ver §5.4).

### 5.3 Columnas nuevas en `PRODUCTS`

| Columna | Tipo | Nulo | Semántica |
|---|---|---|---|
| `SIFEN_NCM` | VARCHAR(20) | sí | Nomenclatura arancelaria (NCM) |
| `SIFEN_UNIT_CODE` | INTEGER | sí | Código SIFEN de unidad de medida; default lógico 77 (Unidad) |
| `SIFEN_IVA_TIPO` | INTEGER | sí | 1 Gravado, 2 Exonerado, 3 Exento, 4 Gravado parcial |
| `SIFEN_IVA_PROPORTION` | DOUBLE PRECISION | sí | Proporción de IVA (porcentaje, default lógico 100) |

Reglas de mapeo de IVA:
- `iva` (0/5/10) se deriva de `TAXES.RATE` de la línea: `0 → 0`, `0.05 → 5`, `0.10 → 10`; tasas distintas se reportan como error de validación (no se inventa una tasa).
- `ivaTipo`: `PRODUCTS.SIFEN_IVA_TIPO` si está definido; si es `NULL`, tasa > 0 → `1` (gravado) y tasa 0 → `3` (exento). El administrador puede corregirlo por producto para exonerado/gravado parcial.
- `ivaProporcion`: `PRODUCTS.SIFEN_IVA_PROPORTION` si está definido; si no, `100`.
- Para IVA 5% se crea una tasa en `TAXES` con `RATE=0.05` (no se agrega semilla automática para no alterar catálogos existentes; se documenta en la guía).
- La UI de producto agrega una pestaña/sección “Facturación electrónica” (implementada en una clase auxiliar para no superar el límite de 800 líneas de `ProductsEditor`/formularios).

### 5.4 Catálogo de ubicaciones SIFEN

- Recurso empaquetado (`sifen-locations` en `templates/` o `resources/`) con departamentos, distritos y ciudades (código + descripción + padre), generado desde la API de FacturaSend/SIFEN y versionado en el repositorio.
- `SifenLocationCatalog` carga el recurso (sin red) para que la edición de clientes funcione offline.
- Opción “Actualizar ubicaciones” en el panel de configuración (o mantenimiento) consulta `/ubicaciones/*`, valida y escribe una caché local en el home del usuario (archivo, no BD) con *fallback* al recurso si falla o no existe. No se crea tabla nueva para ubicaciones.
- En `CUSTOMERS`, los códigos se guardan como enteros; si el cliente no tiene códigos, la emisión puede usar la ubicación por defecto del emisor (configurable) para consumidor final; para B2B con RUC se recomienda exigir ubicación y mostrar el error en el documento fiscal (sin bloquear la venta).

### 5.5 Scripts SQL y migración

- Actualizar los **5** `*-create.sql` (MySQL, PostgreSQL, Oracle, HSQLDB, SQLite) con tablas, columnas, índices y restricciones.
- Crear los **5** `*-upgrade-<versión_vigente>.sql` con `CREATE TABLE` de las tres tablas, `ALTER TABLE ... ADD COLUMN` de `CUSTOMERS`/`PRODUCTS`, índices y actualización final del marcador `APPLICATIONS` (`UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};`). La versión vigente al implementar era `3.87.0` (se publicó como `*-upgrade-3.87.1.sql` en los 5 motores).
- Registrar la versión en `DatabaseUpgradePlan.CHAIN` y crear el script de auto-marcado correspondiente al nuevo `APP_VERSION` solo cuando se autorice el bump.
- SQLite exige un `ALTER TABLE ... ADD COLUMN` por sentencia; Oracle/MySQL/HSQLDB usar sus tipos equivalentes (`CLOB`, `LONGTEXT`, `CLOB`, etc.). El orden de `ADD COLUMN` debe ser compatible con las pruebas de paridad.
- Las columnas nuevas son nullable/default para no romper datos existentes ni versiones anteriores del POS. Las tablas nuevas no son destructivas.
- **Backup obligatorio** de la BD (SQLite u otro motor) antes de cualquier validación de migración; verificar segunda ejecución idempotente/no-op y violaciones FK = 0.

---

## 6. Configuración, secretos y UI de administración

### 6.1 Propiedades (`vendese.properties`, con fallback heredado ya existente)

| Propiedad | Default | Descripción |
|---|---|---|
| `facturasend.enabled` | `false` | Interruptor maestro; desactivado = POS idéntico al actual |
| `facturasend.environment` | `test` | `test` o `prod`; controla advertencias y validaciones de URL |
| `facturasend.api.url` | `https://api.facturasend.com.py` | URL base (en prueba, URL con path incluido) |
| `facturasend.tenant.id` | vacío | Identificador del tenant; también es la sal de la passphrase de cifrado (`cypherkey` + tenantId) |
| `facturasend.tenant.inpath` | `true` | Si `false`, no agrega `/<tenantId>` a la URL (prueba) |
| `facturasend.api.key` | vacío | API key, guardada con prefijo `crypt:` |
| `facturasend.draft.mode` | `true` | `true` genera borrador sin enviar a SIFEN |
| `facturasend.establishment` | `1` | Establecimiento SIFEN |
| `facturasend.point` | `001` | Punto de exposición |
| `facturasend.series` | vacío | Serie opcional |
| `facturasend.issuer.*` | — | RUC, razón social, dirección, teléfono, email, actividad económica del emisor para el KuDE |
| `facturasend.responsible.*` | — | `documentoTipo`, `documentoNumero`, `nombre`, `cargo`, `email` del usuario responsable (`usuario` del DE) |
| `facturasend.tax.type` | `1` | Tipo de impuesto por defecto (IVA) |
| `facturasend.iva.rate` | `10` | Tasa por defecto solo como fallback/validación |
| `facturasend.iva.type` | `1` | Tipo de IVA por defecto si el producto no lo define |
| `facturasend.iva.proportion` | `100` | Proporción por defecto |
| `facturasend.transaction.type` | `1` | Tipo de transacción SIFEN por defecto (venta de mercadería) |
| `facturasend.default.dept/dist/city` | — | Ubicación por defecto para consumidor final sin ubicación |
| `facturasend.poll.seconds` | `30` | Intervalo base del dispatcher |
| `facturasend.max.attempts` | `10` | Máximo de intentos transitorios antes de `DEAD`/revisión |

Los campos del emisor y responsable pueden guardarse como propiedades planas o como un JSON en una propiedad; se prefiere plano en el panel para simplicidad de edición y se serializa al payload al momento de emitir.

### 6.2 Panel `JPanelConfigFacturaSend` (implementa `PanelConfig`)

- Nueva pestaña “Facturación electrónica” registrada en `JPanelConfiguration` (lista `m_panelconfig`) sin romper las pestañas existentes.
- Campos: enabled, entorno, URL base, tenant, tenantInPath, API key (password), modo borrador, establecimiento, punto, serie, datos del emisor, usuario responsable, defaults de IVA/ubicación, polling/max intentos.
- Carga/guardado con `AppConfig`, `DirtyManager` y patrón `crypt:` de `JPanelConfigERP`/`IntegrationConfig` (mostrar valor descifrado solo en el campo password; nunca loguear).
- Botón **“Probar conexión”** con `SwingWorker` (no red en EDT): llama `GET /test` con timeout y muestra resultado; también puede ofrecer “Actualizar ubicaciones”.
- Validaciones de UI: si `environment=prod` y URL no es HTTPS, impedir guardar o advertir fuertemente; si falta API key/tenant, disabled; no se exige conexión para guardar (permite configurar offline).

### 6.3 UI de documentos fiscales

- Nuevo `JPanelElectronicDocuments` (y bean/clase registrada en `Menu.Root.txt`, por ejemplo bajo `Menu.SalesManagement` o `Menu.Utilities`: “Facturación electrónica”).
- Lista/tabla con filtros por fecha, estado y búsqueda por CDC/ticket; columnas: fecha, ticket, tipo, número, CDC, estado local, estado SIFEN, cliente, total, último error.
- Acciones (con confirmación y permisos): reintentar emisión (solo sin CDC / error local), actualizar estado (agenda `NEXT_POLL_AT=ahora`), ver/exportar XML, ver/imprimir KuDE/QR, cancelar DE (motivo obligatorio), ver payload/última respuesta (modo soporte), y en fase posterior emitir NC.
- Todas las operaciones de red se ejecutan en `SwingWorker`/servicio en background; la tabla se refresca con consultas locales. No bloquear el EDT.
- Registro en `Role.Administrator.xml`/`Role.Manager.xml` y permisos nuevos (`fiscal.documents.view`, `fiscal.documents.retry`, `fiscal.documents.cancel`, etc.); documentar que en BD existentes los roles personalizados deben habilitar la clase/permisos desde Administración → Roles, porque el script de upgrade no debe sobrescribir roles de usuario. La configuración (`JPanelConfiguration`) ya está restringida a Administrator/Manager.

---

## 7. Reglas de mapeo `TicketInfo` → DE de FacturaSend

Replicar la semántica de `FacturaSendMapper` de OrderFlow, adaptando nombres y fuentes:

| Campo DE | Fuente en `vendese` | Reglas |
|---|---|---|
| `tipoDocumento` | `TICKETS.TICKETTYPE` / operación | `RECEIPT_NORMAL` → 1 (Factura); devoluciones → 5 (NC) en fase posterior, nunca factura negativa; `RECEIPT_PAYMENT`/`RECEIPT_NOSALE` no emiten |
| `establecimiento`, `punto`, `numero` | Config + `FE_NUMBERING` | Entero/punto/número; `numero` se asigna en la transacción de venta |
| `fecha` | `TicketInfo.getDate()` | Formato ISO `yyyy-MM-dd'T'HH:mm:ss` con la fecha de la venta (no la de envío), para emisiones offline diferidas |
| `tipoImpuesto` | Config | `"1"` (IVA) |
| `tipoTransaccion` | Config default | `1` mercadería; configurable por empresa (2 servicios); no se guarda por producto en fase 1 |
| `moneda` | Fijo `PYG` | Fase 1 solo PYG; no se envía `cambio` o se envía 0/1 según API; validar que el ticket no use otra moneda |
| `cliente.contribuyente` | `CUSTOMERS.TAXID` | `true` si hay RUC válido y no `000000`; `false` en consumidor final |
| `cliente.ruc` | `CUSTOMERS.TAXID` | Quitar guiones/espacios; validar dígito verificador (módulo 11) localmente y mostrar advertencia/error de validación |
| `cliente.razonSocial` | `CUSTOMERS.NAME` | Fallback `SIN NOMBRE`/“Consumidor Final” configurable |
| `cliente.nombreFantasia` | `CUSTOMERS.SIFEN_FANTASY_NAME` | Fallback `NAME` |
| `cliente.tipoOperacion` | Deriva / override | RUC → 1 (B2B); sin RUC y país `PRY` → 2 (B2C); sin RUC y país ≠ `PRY` → 4 (B2F) |
| `cliente.pais` / `paisDescripcion` | `SIFEN_COUNTRY_CODE` default `PRY` | Código ISO/SIFEN; descripción desde catálogo |
| `cliente.codigo` | `CUSTOMERS.ID`/`SEARCHKEY` | 3–15 caracteres; sanear/truncar de forma estable; fallback `000000` |
| `cliente.direccion`, `numeroCasa` | `ADDRESS`, `SIFEN_ADDRESS_NUMBER` | Texto; si falta usar default de emisor o error según validación |
| `cliente.departamento`, `distrito`, `ciudad` + descripciones | `SIFEN_DEPT_CODE`, `SIFEN_DIST_CODE`, `SIFEN_CITY_CODE` | Desde catálogo SIFEN; descripciones en el payload como en OrderFlow |
| `cliente.telefono`, `celular`, `email` | `PHONE`, `PHONE2`, `EMAIL` | Limpiar nulos |
| `cliente.tipoContribuyente` | `SIFEN_TAXPAYER_TYPE` | Fallback por longitud de RUC (≥8 → jurídica=2; si no, física=1) |
| `cliente.documentoTipo`, `documentoNumero` | `SIFEN_DOC_TYPE`, `SIFEN_DOC_NUMBER` | Si es contribuyente, `documentoNumero` puede ser el RUC; respetar override |
| `items[].codigo` | `PRODUCTS.CODE`/`REFERENCE`/ID | Fallback ID; sanear; si es línea libre sin producto, usar código configurable |
| `items[].descripcion` | `TICKETLINES`/`PRODUCTS.NAME` | Respetar descripción de la línea si existe; truncar a límite SIFEN |
| `items[].cantidad` | `TICKETLINES.UNITS` | Positiva para factura; valor de devolución negativo solo para NC en fase posterior |
| `items[].precioUnitario` | `TICKETLINES.PRICE` normalizado | **Precio unitario neto (sin IVA)**; si el ticket se trabaja con impuesto incluido, descomponer con la tasa de la línea (`getPrice()`/`getPriceTax()` según `taxesincluded`). Redondear según reglas SIFEN/PYG y cuadrar contra el total del ticket |
| `items[].ivaTipo` | `PRODUCTS.SIFEN_IVA_TIPO` | 1 gravado / 2 exonerado / 3 exento / 4 gravado parcial; default por tasa (§5.3) |
| `items[].ivaProporcion` | `PRODUCTS.SIFEN_IVA_PROPORTION` | Default 100 |
| `items[].iva` | `TAXES.RATE` de la línea | 0, 5 o 10; tasa no soportada → error de validación |
| `items[].ncm` | `PRODUCTS.SIFEN_NCM` | Opcional según FacturaSend; enviar si existe |
| `items[].unidadMedida` | `PRODUCTS.SIFEN_UNIT_CODE` | Default 77 (Unidad); catálogo de unidades en config/constantes |
| `items[].observacion` | `PRODUCTS.TEXTTIP`/descripción | Opcional |
| `items[].descuento` | No existe campo de descuento por línea | Fase 1: el precio efectivo ya refleja descuentos/descuentos manuales; si se requiere desglose, fase posterior con campo explícito |
| `condicion.tipo` | `PAYMENTS` | Contado (1) salvo pago `debt` (crédito, 2); `cashin`/`cashout` no forman parte de una venta |
| `condicion.entregas[]` | `PAYMENTS` de la venta | Agrupar por medio de pago y mapear a tipo SIFEN: `cash`/`cashrefund` → efectivo (1); `cheque` → cheque (2); tarjeta → 3/4 según configuración; monto y moneda PYG; `cambio=0` |
| `condicion.credito` | Pago `debt` | Configurar plazo/cuotas default (p. ej. 30 días) o pedir al operador; si no hay datos suficientes, validación/ERROR antes de enviar |
| `usuario` | `facturasend.responsible.*` | `{ documentoTipo, documentoNumero, nombre, cargo, email }` |
| `extras` | `FE_DOCUMENT`/ticket | `{ vendese_document_id, vendese_ticket_id, terminal, cash_session, tenant }` para trazabilidad |
| `documentoAsociado` | `RELATED_CDC` | Solo NC/ND: `{ formato: 1, cdc: originalCdc }` (fase posterior) |

### 7.1 Validaciones previas al envío

`FiscalPayloadValidator` debe validar y devolver una lista de errores legibles, sin lanzar excepciones que rompan la venta:

- RUC/`TAXID` con formato y dígito verificador si es contribuyente; país y tipo de operación coherentes.
- Ubicación SIFEN completa para B2B (o defaults configurados para B2C).
- Al menos una línea; cantidades > 0; total del ticket > 0 para factura; moneda PYG.
- Tasa de IVA soportada (0/5/10) y coherencia `ivaTipo`/`iva`/`ivaProporcion` (exento/exonerado debe tener `iva=0`; gravado 5/10 según tasa).
- Cuadratura de importes: suma de bases + IVA contra `TicketInfo.getTotal()` con tolerancia de redondeo PYG (definir y testear; p. ej. ±1 Gs); si no cuadra, `ERROR VALIDATION` con detalle para corregir antes de reintentar.
- Si la validación falla, el documento queda `ERROR` (sin `EMIT` en outbox) y visible en el panel; la venta ya fue cobrada y guardada.

---

## 8. Flujo de emisión, outbox y estados

### 8.1 Encolado transaccional (sin bloquear la venta)

- Punto de enganche: dentro de `DataLogicTicketStore.saveTicket` (después de insertar `RECEIPTS`, `TICKETS`, `TICKETLINES`, `PAYMENTS`, `TAXLINES`, y antes de `return null`), llamar a `FiscalOutboxWriter.enqueueInvoice(session, ticket)`.
- `enqueueInvoice`:
  1. Si `FacturaSendConfig.current()` es nulo o `!isEnabled()` → no-op total.
  2. Solo emite para `RECEIPT_NORMAL` en Fase 1 (refund/payment/nosale según §1.3).
  3. Construye el DE con `FacturaSendMapper` y valida; asigna número con `FiscalNumberingService` (misma sesión/transacción) si la validación es satisfactoria.
  4. Inserta `FE_DOCUMENT` y `FE_OUTBOX(EMIT)` con la misma `Session` (se commitean o revierten con el ticket).
  5. Si la validación falla, inserta/registra `FE_DOCUMENT` en `ERROR` con detalle (sin outbox) si el esquema está disponible.
  6. Captura **todas** las excepciones (tabla inexistente por BD sin migrar, error de SQL, etc.) y las loguea con `Level.SEVERE`; **nunca** propaga a la venta (patrón `OutboxWriter` de OmniFlow).
- El `ticket.save` script event y la impresión del ticket siguen su curso normal (tras Fase 0). El envío HTTP ocurre solo en el dispatcher.

### 8.2 Estados y transiciones

```text
[Ticket guardado + validación OK]
        │
        ▼
PENDING ──EMIT──► PROCESSING ──éxito API──► GENERATED ──poll──► APPROVED
        │                  │                     │                  │
        │                  ├─error transitorio──►PENDING (backoff)   ├─cancel──► CANCEL_PENDING ──► CANCELLED
        │                  ├─400/422/401/403───►ERROR (visible)      └─rechazo SIFEN──► REJECTED
        │                  └─resultado ambiguo──►REVIEW (revisión manual)
        │
        └─validación local──► ERROR (sin envío)
```

- `PENDING`: documento local encolado; `FE_OUTBOX` con `EMIT` `PENDING`.
- `PROCESSING`: trabajo reclamado por el dispatcher con lease; si el proceso muere sin confirmar, el lease vence y el trabajo se recupera (si la operación es `EMIT` y existe riesgo de ambigüedad, pasar a `REVIEW`, no reenviar a ciegas).
- `GENERATED`: FacturaSend devolvió `success=true` y `deList[0]` con CDC; el estado SIFEN puede ser `0-Generado` u otro no terminal. Se guarda CDC/XML/QR/estado y se agenda `NEXT_POLL_AT`.
- `APPROVED` / `REJECTED` / `CANCELLED`: terminales (si llega nuevo estado, actualizar; no sondear más).
- `ERROR`: error de validación local o rechazo definitivo de API sin CDC; el operador corrige datos y reintenta el mismo documento/número (si no hay CDC) o crea uno nuevo si corresponde.
- `REVIEW`: resultado incierto (timeout/5xx durante `POST /lote/create` o lease vencido en `PROCESSING`); **no se reintenta automáticamente** para evitar DE duplicados; el operador verifica en FacturaSend/portal y decide. Investigar si FacturaSend ofrece idempotencia o consulta por `extras`; si no, documentar como limitación y mantener la protección.
- `CANCEL_PENDING` → `CANCELLED`: `FE_OUTBOX(CANCEL)` enviado y confirmado; se guarda respuesta y motivo.

### 8.3 Dispatcher (`FiscalOutboxDispatcher`)

- Hilo daemon dedicado, nombre `vendese-facturasend-outbox`, con `Session` propia creada vía `AppViewConnection.createSession(props)` como `OutboxDispatcher` de OmniFlow. Se inicia en `JRootApp` después de aplicar las migraciones de esquema y solo si `facturasend.enabled=true`; nunca toca Swing ni la `Session` de la UI.
- Ciclo de polling (intervalo configurable, default 30 s):
  1. Reclamar `FE_OUTBOX` con `STATUS IN ('PENDING')` y `NEXT_ATTEMPT_AT <= now` (o `NULL`), ordenar por `CREATED_AT`, tomar lote (p. ej. 20), y hacer `UPDATE ... SET STATUS='PROCESSING', LOCKED_BY=?, LOCKED_UNTIL=? WHERE ID=? AND STATUS='PENDING'` de forma condicional (si 0 filas, otro terminal lo tomó).
  2. Recuperar trabajos `PROCESSING` con `LOCKED_UNTIL < now` (lease vencido): si `EMIT` y pudo haberse enviado, `FE_DOCUMENT.STATUS='REVIEW'` + outbox `FAILED` (no reenvío ciego); si es seguro (no iniciado), devolver a `PENDING`.
  3. Procesar `EMIT`: leer `REQUEST_PAYLOAD` de `FE_DOCUMENT`; `POST /lote/create` con query `draft` actual, `xml=true`, `qr=true`, `tax=true`; interpretar respuesta:
     - HTTP 2xx + `success=true` + `deList[0]`: actualizar doc (`CDC`, `SIFEN_ESTADO`, `XML`, `QR`, `STATUS=GENERATED`, `SENT_AT`), outbox `SENT`; si `draft=true`, no agendar sondeo SIFEN (o agendar solo si FacturaSend informa estado no terminal); si no, `NEXT_POLL_AT=now+poll`.
     - HTTP 2xx + `success=false` / 400 / 422: `STATUS=ERROR` (o `REJECTED` si hay detalle definitivo), outbox `FAILED`; guardar `ERROR`/`RESPONSE_PAYLOAD`; no reintentar automáticamente.
     - 401/403: `ERROR` con mensaje de credenciales; `FAILED` (no reintentar hasta corregir config).
     - 408/429/5xx, `IOException` de conexión rechazada: backoff exponencial 30 s, 1 m, 2 m… tope 1 h, hasta `facturasend.max.attempts`; al superar → `DEAD` y doc con error visible. Si el fallo ocurre después de establecer conexión/posible envío (timeout de lectura, reset durante respuesta) → `REVIEW` como se indicó.
  4. Procesar `CANCEL`: `POST /evento/cancelacion`; 2xx → doc `CANCELLED`, guardar `CANCEL_RESPONSE`/fecha, outbox `SENT`; transitorio → backoff; definitivo → doc con error y outbox `FAILED` (permitir reintento manual).
  5. Sondeo de estado: consultar `FE_DOCUMENT` con `STATUS IN ('GENERATED')` (u otros estados no terminales con `CDC` no nulo) y `NEXT_POLL_AT <= now`; llamar `GET /de/estado/{cdc}`; actualizar `SIFEN_ESTADO` y `STATUS` (normalizar `Aprobado`→`APPROVED`, `Rechazado`→`REJECTED`, `Cancelado`→`CANCELLED`, `0-Generado`/pendiente→`GENERATED`); guardar `RESPONSE_PAYLOAD`; si sigue pendiente, reprogramar `NEXT_POLL_AT` con backoff suave (p. ej. 30 s inicial, tope 30–60 min) y `POLL_ATTEMPTS++`; errores transitorios reprograman, errores de auth/validación dejan error visible sin perder el documento. Opcional: si falta XML y el estado es aprobado, obtener `/de/xml/{cdc}`.
- Todas las actualizaciones son puntuales y portables; nunca se mantiene una transacción abierta durante la llamada HTTP.
- `FacturaSendClient` implementa reintentos de red solo a nivel de conexión/timeout configurados y clasificación de errores; la política de reintentos persistente vive en el dispatcher/outbox (no duplicar bucles agresivos que multipliquen envíos).

### 8.4 Reintento manual y corrección

- Desde el panel, “Reintentar”:
  - Si `STATUS=ERROR` sin CDC (validación local o rechazo API): reconstruye/valida el payload con los datos maestros actuales, actualiza `REQUEST_PAYLOAD`, mantiene número/documento, pone `PENDING` y reabre el outbox `EMIT` (`ATTEMPTS=0`, `NEXT_ATTEMPT_AT=NULL`). Registrar el intento anterior en `RESPONSE_PAYLOAD`/logs.
  - Si `STATUS=REVIEW`: no reenvía automáticamente; abre diálogo explicando el riesgo de duplicado y exige confirmación explícita (o marca resuelto/descarta con motivo).
  - Si `STATUS=DEAD` por transitorios: reabrir el mismo `EMIT` con contador reiniciado.
- “Actualizar estado” sobre un doc con CDC: fija `NEXT_POLL_AT=now` y despierta al dispatcher (o ejecuta una consulta puntual en `SwingWorker`).

### 8.5 Cancelación y notas de crédito

- **Cancelación** (fase 4, incluida en el MVP si el flujo de prueba lo permite):
  - Solo para documentos con CDC; pide motivo obligatorio y confirmación; requiere permiso `fiscal.documents.cancel`.
  - Inserta/reabre `FE_OUTBOX(CANCEL)` con `PAYLOAD={ motive }`; no modifica el ticket de venta ni borra el documento.
  - Si SIFEN/FacturaSend rechaza la cancelación (plazo, estado), mostrar respuesta y mantener estado; permitir reintento/corrección.
- **Nota de crédito** (fase 5):
  - No emitir factura con importes negativos (`TICKETTYPE=RECEIPT_REFUND`). La NC es un nuevo `FE_DOCUMENT` con `DOC_TYPE=5`, `RELATED_DOCUMENT_ID`/`RELATED_CDC` del documento original aprobado, ítems/montos de la devolución y `documentoAsociado` según `toCreditNote`.
  - Requiere UI para seleccionar el DE original por CDC/ticket y vincularlo a la devolución; si el original aún no está `APPROVED`, bloquear la NC o dejar la devolución en cola hasta que se apruebe (decisión a validar con el contador).
  - Si se emite NC, la devolución de stock/caja sigue su flujo actual; auditar ambos documentos.

---

## 9. Impresión de KuDE/QR y XML

- **Ticket de venta:** sigue usando `TicketPrintService`/`Printer.Ticket`/`Printer.Ticket2` y la factura preimpresa/Jasper existentes; en Fase 1 puede incluir una leyenda “Comprobante electrónico pendiente / CDC: ... / Reimprimir KuDE desde Facturación electrónica” sin bloquear la impresión.
- **KuDE/QR:**
  - Fuente primaria posible: `GET /de/kude/{cdc}` devuelve `{ kude, pdf_url }` (en OrderFlow `kude` es un string, posible base64/HTML; `pdf_url` un enlace). Verificar formato real contra el entorno de prueba.
  - Estrategia recomendada para POS offline/impresora térmica: **generar localmente una versión imprimible del KuDE** a partir del snapshot del DE (`FE_DOCUMENT.REQUEST_PAYLOAD` + CDC/QR/estado) usando Jasper/Java2D y un template `Printer.KuDE` (o reporte `kude.jrxml`), con el QR renderizado como imagen.
  - **QR:** no hay encoder QR en las librerías actuales. Se evaluará y, si se aprueba, agregar una dependencia pequeña compatible con GPLv3 y Java 17 (por ejemplo `com.google.zxing:core` 3.4.x o superior, Apache-2.0) en `lib/` con nota de licencia/seguridad, o implementar/generar el QR por un método propio si el proveedor entrega la imagen. Sin decisión/aprobación de dependencia, la impresión de KuDE no se considera cerrada; se puede mostrar/guardar el XML/QR y abrir `pdf_url` cuando el entorno lo permita.
  - `TicketParser` ya soporta `<image>` desde `RESOURCES`; para un QR dinámico por venta se necesita un `PrintItem`/tag nuevo o inyectar una imagen temporal en memoria (no escribir recursos en la BD por cada venta). El diseño preferido es un `PrintItemQR`/renderer Java2D en el nuevo módulo de impresión fiscal, sin ensuciar `RESOURCES`.
  - Reimpresión: acción desde `JPanelElectronicDocuments` (y opcionalmente desde consulta de tickets) que usa el CDC del documento y no requiere reenviar nada a FacturaSend.
- **XML:** almacenar el XML devuelto; si falta y hay CDC, ofrecer “Obtener XML” (`GET /de/xml/{cdc}`) y “Guardar como...”. El XML no se imprime en el ticket térmico.
- **Permisos/impresora:** respetar `machine.invoice.printername`/impresora predeterminada; validar en VM con PDF virtual (PDFCreator ya instalado) y sin papel real, igual que los planes de impresión previos.

---

## 10. Archivos y módulos afectados (estimación)

**Nuevos (paquete `src-pos/com/openbravo/pos/fiscal/`):**
- `FiscalConfig.java` / `FacturaSendConfig.java` (propiedades, URL, secretos `crypt:`).
- `FacturaSendClient.java` (HTTP compatible con Java 17, endpoints, auth, parseo de respuestas).
- `FacturaSendMapper.java`, `FiscalPayloadValidator.java`.
- `FiscalJson.java` (writer/parser mínimo, escape/Unicode/números).
- `FiscalDocument.java`, `FiscalDocumentStatus.java`, `FiscalNumberingService.java`.
- `FiscalOutboxWriter.java`, `FiscalOutboxDispatcher.java`, `FiscalDocumentService.java` (consultas, reintentos, cancelación).
- `SifenLocationCatalog.java`, `SifenRucValidator.java`.
- `KudePrintService.java` / `FiscalQrRenderer.java` (según decisión de QR).
- UI: `JPanelConfigFacturaSend.java`, `JPanelElectronicDocuments.java`, modelos de tabla/renderers.
- Recursos: catálogo `sifen-locations`, plantilla `Printer.KuDE`/reporte KuDE, iconos si aplica.
- Tests en `test/com/openbravo/pos/fiscal/...`.

**Modificados:**
- `src-pos/com/openbravo/pos/sales/ticket/TicketPricingService.java` (Fase 0: restaurar guardado/impresión; opcional extraer finalización).
- `src-pos/com/openbravo/pos/forms/datalogic/DataLogicTicketStore.java` (hook `FiscalOutboxWriter.enqueueInvoice` en `saveTicket`).
- `src-pos/com/openbravo/pos/forms/JRootApp.java` (activar/arrancar dispatcher tras migraciones).
- `src-pos/com/openbravo/pos/config/JPanelConfiguration.java` y `JPanelConfigFacturaSend.java`.
- `src-pos/com/openbravo/pos/templates/Menu.Root.txt`, `Role.Administrator.xml`, `Role.Manager.xml` (clase/permisos).
- `src-pos/com/openbravo/pos/customers/CustomerInfoExt.java`, `CustomersView.java`, `CustomersViewForm.java`, `DataLogicCustomers.java` (y `forms/DataLogicSales`/fachada si lee clientes), `JPanelCSVCustomerImport` (fase posterior).
- `src-pos/com/openbravo/pos/inventory/ProductsEditor.java`, `ProductsEditorForm.java` o panel auxiliar, `ProductInfoExt.java`, `forms/datalogic/DataLogicCatalog.java`.
- `src-pos/com/openbravo/pos/scripts/{MySQL,PostgreSQL,Oracle,HSQLDB,SQLite}-create.sql` y `*-upgrade-<versión>.sql`.
- `src-data/com/openbravo/data/loader/DatabaseUpgradePlan.java` (`CHAIN` al bump autorizado).
- `locales/pos_messages_es.properties` (y bundle por defecto/inglés si aplica) con etiquetas/mensajes.
- `build.xml` (registrar tests nuevos en el target `test`).
- Documentación: `README.md`, `ARCHITECTURE.md`, `docs/plans/ACTIVE.md`, `ROADMAP.md`, `featurelist.json`, guía de usuario/administrador de FacturaSend en `vendese`, y actualizar la nota de SIFEN de `PLAN-AJUSTES`/OmniFlow si se aprueba el modo directo.

---

## 11. Fases de implementación (sin código en esta entrega)

### Fase 0 — Prerrequisito: restaurar cierre de venta
1. Corregir `TicketPricingService.checkout()` para ejecutar `saveTicket`, `ticket.close`, impresión de ticket, factura preimpresa/Jasper y limpieza de restaurant, respetando el flujo histórico y permisos.
2. Decidir comportamiento ante fallo de `saveTicket` (recomendado: no marcar la venta como exitosa si no se guardó; documentar).
3. Extraer si hace falta una unidad testeable para el flujo de finalización y agregar tests que cubran guardado + impresión + eventos. Registrar tests en `build.xml`.
4. Validar en VM Windows 10 + SQLite: venta completa visible en `TICKETS`/`RECEIPTS` y ticket impreso/PDF. Sin este paso, FE no puede validarse de punta a punta.

### Fase 1 — Base técnica y configuración
1. Crear `FiscalJson`, `FacturaSendConfig`, `FacturaSendClient`, constantes de tipos SIFEN, `SifenLocationCatalog` inicial y pruebas unitarias (sin tocar todavía el flujo de venta).
2. Implementar `JPanelConfigFacturaSend` + pestaña en `JPanelConfiguration`, cifrado `crypt:`, “Probar conexión” y validación de URL/entorno.
3. Probar `GET /test`, `POST /lote/create` en modo borrador con un payload mínimo contra el entorno de prueba (desde un harness/consola de desarrollo, no desde caja aún).

### Fase 2 — Esquema y datos maestros
1. Escribir DDL en los 6 `*-create.sql` y `*-upgrade-<vigente>.sql`, actualizar `CHAIN` (cuando corresponda), índices, pruebas de paridad/esquema/migración.
2. Extender `CUSTOMERS` (`CustomerInfoExt`, lectura/escritura, vista/editor) con pestaña fiscal y catálogo de ubicaciones.
3. Extender `PRODUCTS` (editor/persistencia/`ProductInfoExt`) con NCM, unidad, IVA tipo/proporción; actualizar `ProductInfoExtMappingTest`/pruebas de catálogo.
4. Validar migración sobre copias de BD SQLite reales (y PostgreSQL de pruebas); segunda ejecución no-op; `fk_violations=0`.

### Fase 3 — Emisión offline (outbox + mapper)
1. Implementar `FacturaSendMapper`, `FiscalPayloadValidator`, `FiscalNumberingService`, `FiscalOutboxWriter` y el hook en `DataLogicTicketStore.saveTicket`.
2. Implementar `FiscalOutboxDispatcher`: reclamo con lease, `EMIT`, backoff, `REVIEW` para resultados ambiguos, sondeo `STATUS`.
3. Implementar `JPanelElectronicDocuments` (listado local, detalle, reintentar, actualizar estado, ver payload/XML).
4. Pruebas: transaction hook, outbox, dispatcher con servidor HTTP falso, numeración concurrente, venta con FE deshabilitado (inerte) y con error de esquema (no rompe venta).
5. Prueba manual E2E en borrador con cliente RUC/consumidor final, producto 10%/5%/exento, PYG, pago efectivo/tarjeta; verificar `FE_DOCUMENT` y `FE_OUTBOX`, CDC/QR/estado.

### Fase 4 — Operación fiscal y KuDE
1. Implementar cancelación (`FE_OUTBOX(CANCEL)`, UI con motivo/permiso), exportación de XML y obtención de XML/KuDE faltante.
2. Resolver e implementar impresión KuDE/QR (decisión de encoder/dependencia y template; pruebas de render con PDF virtual; sin papel real sin autorización).
3. Añadir permisos/roles, textos/localización, documentación de operación y manejo de errores.
4. Validar en VM Win10 con SQLite: emisión no-borrador en entorno de prueba si el proveedor lo permite, sondeo hasta estado final, cancelación de prueba, reimpresión KuDE, offline con URL inaccesible y drenaje al volver la red.

### Fase 5 — Devoluciones / Nota de crédito y mejoras
1. Diseñar/flujo de NC para `RECEIPT_REFUND`: vínculo con ticket/CDC original, permiso, UI de selección y envío con `documentoAsociado.cdc`; validar con el contador/proveedor.
2. Evaluar IVA 5% en importación CSV de productos/clientes, notas de débito/remisión, multi-moneda y reintento masivo.
3. Revisar logs/auditoría, límites de tamaño de payload/XML, retención y exportación para contador.

### Fase 6 — Release (solo con autorización)
1. Sincronizar `ROADMAP.md`, `featurelist.json`, `ACTIVE.md`, `README.md`, `ARCHITECTURE.md`, guía FacturaSend de `vendese`.
2. Bump `AppLocal.APP_VERSION`/`build.xml`/`installer/vendese.iss` a `3.94.0` (reubicada desde `3.91.0`), crear scripts auto-marcadores `*-upgrade-3.93.0.sql`, actualizar `CHAIN` con `3.92.0`/`3.93.0`, build reproducible `ant -f build.xml clean test dist`.
3. Publicar/validar en VM y conservar evidencia (no commit/push/release sin autorización explícita).

---

## 12. Pruebas y criterios de aceptación (DoD)

### 12.1 Pruebas automatizadas (registrar cada clase en `build.xml`)

- `FacturaSendConfigTest`: defaults, opt-in, URL con/sin `tenant.id` en path, descifrado `crypt:`, validación HTTPS/prod, nunca loguea API key.
- `FiscalJsonTest` / `FacturaSendMapperTest`: escaping JSON/Unicode, B2B/B2C/B2F, RUC con guiones, RUC inválido, ubicaciones, ítems 10%/5%/exento/exonerado/gravado parcial, redondeo PYG, pagos contado/crédito, fecha de ticket, `extras`, validaciones y errores legibles.
- `FacturaSendClientTest`: servidor HTTP local falso; `Authorization: Bearer`; query `draft/xml/qr/tax`; `[de]` array; parseo `deList`, `success=false`, errores 400/422 sin reintento, 401/403, 5xx/408/429; `/test`; `/de/estado`, `/de/xml`, `/de/kude`, `/de/consultar`; `/evento/cancelacion`; timeouts.
- `FiscalNumberingServiceTest`: secuencia por establecimiento/punto/tipo/tenant; concurrencia/reintento optimista; rollback no consume número (si se prueba dentro de transacción).
- `FiscalOutboxWriterTest` / `FiscalTicketHookTest`: venta normal crea `FE_DOCUMENT`+`FE_OUTBOX` en la misma transacción; FE deshabilitado no inserta nada; fallo de esquema/validación no propaga a venta; refund no emite factura en Fase 1.
- `FiscalOutboxDispatcherTest`: reclamo con lease, envío exitoso, backoff transitorio, `ERROR` permanente, `REVIEW` ante timeout ambiguo, sondeo hasta aprobado/rechazado, cancelación, recuperación de lease vencido, sin doble envío entre dos dispatchers.
- `SifenLocationCatalogTest`, `SifenRucValidatorTest`, `KudeRenderTest` (si aplica QR/plantilla).
- `TicketPricingServiceTest` ampliado o `TicketCheckoutFlowTest` (Fase 0).
- `SchemaConsistencyTest`, `SQLiteSchemaMigrationTest`, `SQLiteCreateScriptTest`, `HsqldbCreateScriptTest`, `UpgradeScriptsTest`, `DatabaseUpgradePlanTest`: nuevas tablas/columnas/índices y scripts en los 5 motores, cadena de upgrade (`SQLiteSchemaParityTest` se retiró junto con Derby en `3.93.0`).
- `ArchitectureBudgetTest`: clases nuevas ≤800 líneas; `ProductsEditor`/`CustomersView` sin superar presupuesto.

### 12.2 Criterios de aceptación

- [ ] Fase 0 verificada: venta normal guarda `RECEIPTS`/`TICKETS`/`TICKETLINES`/`PAYMENTS`/`TAXLINES`, imprime ticket y ejecuta factura preimpresa/Jasper; tests nuevos en verde (2026-12-22) y prueba manual en VM pendiente.
- [ ] `ant -f build.xml clean test dist` en verde (JDK 17; bytecode Java 17); tests nuevos registrados en `build.xml`; build reproducible.
- [ ] Esquema y migración correctos en los 5 motores; upgrade test; instalación limpia y BD existente migrada sin pérdida; segunda ejecución no-op.
- [ ] Configuración cifrada (`crypt:`) desde `JPanelConfigFacturaSend`; “Probar conexión” funciona contra entorno de prueba; sin API key hardcodeada ni en logs; URL HTTP de prueba solo permitida como `test`.
- [ ] Venta con FE activo: ticket impreso y guardado aun con red caída; `FE_DOCUMENT`/`FE_OUTBOX` creados; al restablecer red se envía y actualiza CDC/estado; reintentos/backoff y `ERROR`/`REVIEW` funcionales.
- [ ] Mapeo validado para PYG, IVA 10/5/0, exento/exonerado, B2B/B2C/B2F, cliente con/sin RUC; cuadratura de totales contra ticket; ubicaciones SIFEN editables por cliente.
- [ ] Estado SIFEN sondeado hasta `Aprobado`/`Rechazado`/`Cancelado`; cancelación con motivo y permiso; XML visualizable/exportable; KuDE/QR impreso o solución proveedor aprobada y probada en PDF virtual.
- [ ] Documentación actualizada (README, ARCHITECTURE, guía FacturaSend, ACTIVE, ROADMAP/featurelist al aprobar versión) y evidencia de validación VM + SQLite registrada.
- [ ] Ningún cambio de `APP_VERSION`/commit/push/release sin autorización explícita.

---

## 13. Riesgos, decisiones abiertas y mitigaciones

1. **Regresión de cierre de venta (Fase 0):** impacto crítico y bloqueante; sin `saveTicket` no hay venta persistida ni hook fiscal. Mitigación: corregir y validar primero, preferentemente en patch separado.
2. **Ambigüedad de idempotencia en `POST /lote/create`:** un timeout/5xx tras enviar puede haber creado el DE; reintentar a ciegas duplicaría. Mitigación: `REVIEW` + verificación manual; consultar a FacturaSend si soporta clave de idempotencia o búsqueda por `extras`; nunca auto-reintentar tras posible envío.
3. **Endpoint `/test` GET vs POST y estados exactos:** la guía y el cliente de OrderFlow difieren; confirmar contra el servidor de prueba y dejar cliente tolerante a formatos de estado (`estado`/`status`, mayúsculas/minúsculas).
4. **QR/KuDE sin librería en `lib/`:** decidir dependencia ZXing core (Apache-2.0, Java 17) o solución basada en KuDE del proveedor; revisar licencia GPLv3, tamaño, seguridad y build reproducible. Sin esto, la impresión fiscal local no está completa.
5. **Formato de `kude`:** base64/HTML/PDF/URL en `pdf_url` no está documentado en tipos de OrderFlow; probar en entorno real y almacenar como snapshot si es necesario. No abrir URLs arbitrarias del proveedor en el POS sin validación.
6. **Datos maestros incompletos:** clientes sin ubicación/RUC y productos sin NCM/unidad/IVA tipo; no se puede bloquear el cobro. Mitigación: defaults configurables, validación que produce `ERROR` fiscal visible, UI de edición y reporte/listado para limpiar datos.
7. **IVA 5%:** no existe semilla; crear tasa `0.05` y documentar; validar mapeo `0.05` exacto evitando errores de coma flotante (usar tolerancia/centavos).
8. **Concurrencia multi-terminal:** secuencias y sondeo compartidos en una BD; usar lease y updates condicionales; probar SQLite (WAL) y PostgreSQL con dos dispatchers/hilos; tener en cuenta bloqueos de SQLite.
9. **Devoluciones/NC:** `TICKETTYPE` no vincula el ticket original; fase posterior necesitará UI/selección y probablemente guardar la referencia en `FE_DOCUMENT`/propiedades; no emitir negativos como factura.
10. **Crédito (`debt`):** `PAYMENTS` no guarda vencimiento/cuotas; usar config o pedir datos; si no se define, validar error antes de enviar.
11. **Convivencia con OmniFlow/OmniLedger:** evitar doble emisión; documentar regla de autoridad única y actualizar el plan de integración/`PLAN-AJUSTES` cuando se apruebe este plan.
12. **Credenciales de prueba en documentación:** la guía de OrderFlow ya contiene API key/password de prueba; no replicarlas en código/logs. Rotar si corresponde y restringir acceso al repositorio.
13. **Roles existentes:** los roles se guardan en BD; el upgrade no debe sobrescribirlos. Documentar cómo habilitar menú/permisos en instalaciones existentes.
14. **Tamaño de XML/payload:** usar CLOB/TEXT con lectura segura (patrón `Clob` de `OutboxDispatcher`) y límites de truncado solo para `LAST_ERROR`/`ERROR`; no truncar XML silenciosamente.
15. **Alcance/versión:** la línea `3.91.0`/`3.91.1` quedó reubicada en `3.94.0` (por encima de `3.93.0`) en `ACTIVE/ROADMAP/featurelist`; el bump y los scripts auto-marcadores `*-upgrade-3.93.0.sql` ya están aplicados.

---

## 14. Evidencia

- **Estado (revisión 2026-12-30):** plan `en_progreso`. Fase 0 y Fases 1.1/1.2 integradas en `main` en `3.87.1` (tabla `FE_*` y columnas SIFEN en los 5 motores vigentes; `JPanelConfigFacturaSend`, `FiscalOutboxDispatcher`/`FiscalOutboxWriter` en `JRootApp`). E2E de emisión validado contra el entorno test de FacturaSend el 2026-12-27/28, fix del dispatcher el 2026-12-28 (`39df15e`) y bump a `3.94.0` con scripts `*-upgrade-3.93.0.sql`/`CHAIN`. Cancelación/NC (reubicada en `3.94.0`) tiene plan propio `PLAN-FACTURASEND-CANCELACION-NC`: cancelación enviada y aceptada por FacturaSend (`POST /evento/cancelacion` → `HTTP 200`, `success=true`), con respuesta SIFEN de error transitorio `0600` / "BIG-IP logout page". Pendientes: reintento de cancelación con SIFEN estable, E2E de NC contra factura APROBADA, sondeo/KuDE E2E con POS corriendo y validación funcional en VM Windows 10.
- **Análisis base realizado:**
  - Revisión de `src-pos/com/openbravo/pos/sales/ticket/TicketPricingService.java`, `DataLogicTicketStore.java`, `JPanelTicket.java` y flujo histórico en `239df5f^` (regresión de guardado/impresión documentada en §3.2).
  - Revisión de `IntegrationConfig`/`OutboxWriter`/`OutboxDispatcher`/`VendeseHttpClient`, esquema/semillas SQLite (Derby estaba vigente entonces y se retiró en `3.93.0`), `DatabaseUpgradePlan`, `JPanelConfiguration`, `CustomersView`/`DataLogicCustomers`, `ProductsEditor`/`DataLogicCatalog`, impresión (`TicketParser`, `PrintItemBarcode`) y librerías de `lib/` (sin encoder QR).
  - Revisión de `PLAN_FACTURASEND_INTEGRATION.md`, `FacturaSend.md` y `backend/src/integrations/facturasend/*` de OrderFlow (constantes, cliente, mapper, servicio, auth, ubicaciones, tipos y credenciales de prueba).
- **Fase 0 (2026-12-22):** nuevos `TicketCheckoutFinalizer.java` y `TicketCheckoutFinalizerTest.java`; getters de servicios de factura en `JPanelTicket`; flujo restaurado y decisión de fallo de guardado en `TicketPricingService`. Pruebas dirigidas: `OK (13 tests)` incluyendo `TicketCheckoutFinalizerTest`, `TicketPricingServiceTest` y `ArchitectureBudgetTest`.
- **Fases 1.1/1.2 y E2E (2026-12-27/28):** `GET /test` → `200 OK`; `POST /lote/create` → `200 OK success=true` con CDC `01801206405001002000000122026122718419366395`, documento `001-002-0000001`, XML firmado (10.522 bytes vía `/de/xml/{cdc}`) y QR para cliente PESALLACCIA ZALDIVAR, MARCELO MARTIN (RUC 3203042-8) en entorno test. Mapper rework (nested objects; campos `unidadMedida`/`moneda`/`presencia`). `FiscalOutboxDispatcherTest` (5 tests, `39df15e`); `ant -f build.xml test` → `OK (249 tests)` / 51 suites. Validación VM Windows 10 (2026-12-28, `VENDESE_CLEAN_INSTALL_VM.bat`): `FINAL_RC=0`, `OK (249 tests)`, `OK vendese_3.94.0_windows_setup.exe`, `OK version instalada 3.94.0`.
- **Cancelación/NC E2E parcial (2026-12-28, `2bd6b04`):** segunda emisión exitosa (`POST /lote/create` → `200 OK success=true`, CDC `01801206405001001299392422026122818478970230`, factura `001-001-2993924`, XML firmado de 10.520 bytes vía `/de/xml/{cdc}` y QR). Cancelación aceptada por FacturaSend (`POST /evento/cancelacion` → `HTTP 200`, `success=true`); la respuesta SIFEN devolvió error transitorio de infraestructura `0600` / "BIG-IP logout page" (entorno test, no error de código). `/de/estado`, `/de/consultar` y `/de/kude` respondieron 404 en el servidor test.
- **Correcciones offline FacturaSend (2026-12-30, rama `fix/facturasend-cancel-nc-offline-3.94.0`):** `enqueueCancel()` con `"evento":"cancelacion"` y escape JSON + `CANCEL_REASON`; dispatcher con detección real de `"success":true`, `success:false` en HTTP 2xx como fallo, `RESPONSE_PAYLOAD`/`CANCEL_RESPONSE` persistidos y rechazo SIFEN (`dEstRes`) reintentado; fixes de placeholders/tipos en `INSERT` de `FiscalOutboxWriter`. Nuevo `FiscalOutboxFlowTest` (11 tests con servidor HTTP local); `ant -f build.xml test` → `OK (298 tests)` / 58 suites, `BUILD SUCCESSFUL`.
- **Próxima acción:** reintentar cancelación cuando SIFEN test esté estable y emitir NC tipo 5 con `documentoAsociado` contra factura APROBADA; completar E2E de sondeo de estado con POS corriendo y KuDE (el endpoint `/de/kude` no está disponible en el entorno test; el XML sí) y validación funcional en VM Windows 10.
