# Arquitectura de uniCenta oPOS — informe de lectura exhaustiva

> Documento generado tras recorrer línea a línea la totalidad del código fuente y los recursos del
> repositorio. Incluye el estado tras las Fases 1-5 del plan de mejora (`IMPROVEMENT_PLAN.md`).
> Fecha: 2026-12-30 (actualizado sobre `main` `3ccbfba` + release `v3.97.0`; runtime `3.97.0`). Versión de runtime: **3.97.0**; entregas documentadas y planes cerrados: `3.83.0`–`3.83.11`, `3.84.0`, `3.85.0`, `3.86.0`–`3.86.4`, `3.87.0`, `3.87.1`, `3.87.2`, `3.93.0`, `3.94.0`, `3.95.0`, `3.96.0` y `3.97.0` (SaaS PostgreSQL + OmniFlow catálogo incremental).

---

## 1. Ficha técnica y magnitudes

| Concepto | Dato |
|---|---|
| Versión | **3.97.0** (SaaS PostgreSQL + OmniFlow catálogo incremental; línea base Java 17 desde `3.93.0`; SQLite por defecto desde `3.87.1`; base SIFEN/FacturaSend y cierre de venta vía `TicketCheckoutFinalizer`; módulo ligero de compras `pos.purchases`, `GlobalClickLogger` y vista previa obligatoria del ticket en `3.87.2`; `3.87.0` paridad Derby→SQLite; `3.86.x` Fase 5 datos y fixes SQLite; `3.85.0` Fase 4 calidad; `3.83.x` factura preimpresa, rebranding `vendese`, PYG, CSV e instalador autónomo) |
| Naturaleza | TPV/POS de código abierto para pantalla táctil, descendiente directo de Openbravo POS 1.x |
| Licencia | GPL v3 (`LICENSE.md`); algunas clases Jasper adaptadas son LGPL |
| Lenguaje | Java 17 (target `17`; línea base `3.93.0`), Swing, JDBC, BeanShell, Velocity, JasperReports, JavaPOS/ESC-POS, RMI, RXTX |
| Módulos fuente | `src-beans` (34 archivos / 5.981 líneas), `src-data` (129 / 14.594), `src-pos` (497 / 98.631), `test` (52 / 6.313; incluye `SQLiteTestSupport.java`) |
| Total Java | **712 archivos (660 de producción), 125.519 líneas** (58 suites JUnit / 298 tests) |
| Recursos | 194 `.sql` en `src-pos/.../scripts/`, 56 `.bs`, 48 `.jrxml`, 571 `.properties`, 144 `.form`, 33 `.xml` en `src-pos/`, 16 idiomas |
| Artefactos | `vendese.jar`, `vendese_3.97.0_bin.zip`, `vendese_3.97.0_src.zip`, `vendese_3.97.0_windows_setup.exe` (release `v3.97.0`; scripts compatibles con `unicentaopos.jar` legacy) |
| Build | Ant (`build.xml` único desde el 2026-12-15) + CI en GitHub Actions (JDK 17; `source/target 17`) |

---

## 2. Mapa general: cómo está estructurado el programa

```
unicentaopos.jar  (todos los módulos compilados juntos en build/classes)
│
├── com.openbravo.basic          excepción transversal BasicException
├── com.openbravo.beans          widgets táctiles (teclado, calendario, diálogos, border)
├── com.openbravo.editor         framework de edición tipada + teclado en pantalla
├── com.openbravo.format         Formats (13 estrategias de formato) + validadores
│
├── com.openbravo.data.loader    DAL artesanal: Session, Sentence, Serializer, SessionDB
├── com.openbravo.data.model     metadatos Table/Row/Column/Field/PrimaryKey → SQL CRUD
├── com.openbravo.data.user      capa MVC de mantenimiento (BrowsableEditableData, providers)
├── com.openbravo.data.gui       widgets reutilizables (JFind, JNavigator, JSaver, mensajes)
│
└── com.openbravo.pos            APLICACIÓN
    ├── forms        arranque, sesión, contenedor BeanFactory, menú, DAO del sistema/ventas
    ├── instance     monoinstancia RMI (endurecida en Fase 2)
    ├── scripting    motores BeanShell/Velocity + frontera de confianza (Fase 3)
    ├── config       diálogo de configuración (8 pestañas, ~2.164 líneas la de periféricos)
    ├── updates      módulo de actualización silenciosa (check/descarga/install opcional)
    ├── sales        TPV, bolsa de tickets, restaurante, impuestos, impresión de comandas
    ├── ticket       modelo de ticket, líneas, impuestos, productos
    ├── payment      51 clases: 11 métodos de pago, 9 pasarelas, lectores de banda
    ├── printer      56 clases: ESC/POS, JavaPOS, visores, cajón, impresora fiscal, pantalla
    ├── inventory    44 clases: productos, stock, atributos, impuestos, almacenes
    ├── customers    fichas, deuda, buscador, reservas
    ├── admin        usuarios, roles, permisos, recursos
    ├── epm          fichaje, pausas y bajas de empleados
    ├── reports      base Jasper + cargador asíncrono + parámetros reutilizables
    ├── panels       infraestructura de mantenimiento y cierre de caja
    ├── catalog      parrilla táctil de categorías/productos
    ├── promotion    6 tipos de promoción
    ├── scale        5 drivers de báscula
    ├── scanpal2     protocolo serie del escáner de mano
    ├── mant         salas y mesas
    ├── migrate      migración manual entre motores de BD
    ├── dbupdate     actualizador legacy (desactivado)
    ├── imports      importación CSV de productos y clientes
    ├── fiscal       facturación electrónica SIFEN / FacturaSend (`facturasend/`)
    ├── integration  integración OmniFlow (outbox, cliente HTTP, pre-cuentas OmniGastro)
    ├── purchases    módulo ligero de compras (proveedores, órdenes y recepción)
    └── util         criptografía, imágenes, códigos de barras, visor Jasper adaptado
```

**Separación real de capas:** no es un MVC limpio. Es una arquitectura de **four-capas con pegamento
dinámico**: la capa `data` es un micro-ORM propio; la capa `pos` mezcla vista y controlador en `JPanel*`;
y el "inyector de dependencias" es `JRootApp.getBean()`, que resuelve clases por reflexión y scripts
BeanShell desde la base de datos. Los `DataLogic*` son los DAO/servicios.

---

## 3. Arranque y ciclo de vida (fully traced)

1. **`StartPOS.main(String[])`** (todo dentro de `EventQueue.invokeLater`):
   - `registerApp()`: consulta por RMI el objeto `AppMessage` en `127.0.0.1:1099` y llama a
     `restoreWindow(InstanceToken.get())`. Si otra instancia respondió, `System.exit(1)`.
   - `new AppConfig(args).load()` lee `%USERPROFILE%\unicentaopos.properties` (o `args[0]`).
   - Fija `Locale`, los patrones globales `Formats` (moneda/fecha/hora) y el `LookAndFeel`
     (Swing estándar o `SubstanceSkin`) por reflexión.
   - `TicketInfo.setHostname(machine.hostname)`.
   - Según `machine.screenmode`: `JRootKiosk` (undecorated, pantalla completa) o `JRootFrame`.

2. **`JRootFrame/Kiosk.initFrame(props)`** crea `JRootApp` y llama a `initApp(props)`.
   Si falla, abre `JFrmConfig`. Tras el éxito registra `InstanceManager` solo si
   `machine.uniqueinstance=true`, coloca el icono/título y muestra la ventana.

3. **`JRootApp.initApp(props)`** (~1.000 líneas) — el verdadero bootstrap:
   - `AppViewConnection.createSession(props)`: valida `db.driverlib`, carga el driver desde un
     `URLClassLoader`, descifra `db.password` (`crypt:` → `AltEncrypter`) y crea `Session`.
   - Obtiene `DataLogicSystem` vía `getBean()` (validado por `BeanNameValidator`).
    - Compara `findVersion()` con `APP_VERSION=3.97.0`; si difiere ejecuta
     `<Motor>-create.sql` o `<Motor>-upgrade-<versión>.sql` desde `/com/openbravo/pos/scripts/`
     mediante `BatchSentenceResource` (sustituye `$FILE{}` y `$PARAM{}`).
   - Carga propiedades por host (`<host>/properties` en la tabla `RESOURCES`), crea/recupera la
     **caja activa** (UUID + secuencia) y el almacén (`location`, por defecto `"0"`).
   - Inicializa `DeviceTicket`, `TicketParser`, `DeviceScale`, `DeviceScanner` y el reloj del título.
   - `showLogin()`: selector de usuarios, lector de tarjeta por `KeyListener`, mensaje en el visor.

4. **Login:** `AppUser.authenticate()` (sin password) o `JPasswordDialog` + `Hashcypher.authenticate`.
   Tras un login correcto, `upgradePasswordIfNeeded()` rehashea contraseñas legacy a PBKDF2 y lo
   persiste con `DataLogicSystem.execChangePassword`. `openAppView()` crea `JPrincipalApp`.

5. **`JPrincipalApp`** construye el menú ejecutando `Menu.Root` con BeanShell, pero **solo después**
   de que `ScriptSecurity.resolve()` verifique que el script de la BD coincide con la plantilla
   versionada. Cada entrada se filtra por `AppUser.hasPermission(...)` (XML de `ROLES.PERMISSIONS`).
   `showTask()`/`executeTask()` resuelven la vista con `AppView.getBean()` y la montan en un
   `CardLayout` junto al panel de menú.

6. **Cierre:** `JRootApp.tryToClose()` limpia el visor, cierra la `Session` y hace `dispose()`.

---

## 4. Patrones de diseño identificados

| Patrón | Dónde |
|---|---|
| **Session + Strategy** | `Session` (una `Connection`) delega el dialecto a `SessionDB{MySQL,PostgreSQL,Oracle,HSQLDB,SQLite,Generic}` elegido por `DatabaseMetaData` |
| **Command + Template Method** | `BaseSentence` define `exec/list/find` como `final`; `StaticSentence`, `PreparedSentence`, `MetaSentence`, `BatchSentence`, `SequenceFor*` implementan `openExec/closeExec` |
| **Serializer / micro-ORM** | Pares `SerializerRead`/`SerializerWrite` (funcionales) y `SerializableRead`/`SerializableWrite` (la entidad se auto-mapea). Implementaciones singleton por tipo escalar + `...Builder` que crea una instancia por fila |
| **Factory / IoC casero** | `JRootApp.getBean()` con caché `Map<String,BeanFactory>`, `BeanFactoryCache`, `BeanFactoryData`, `BeanFactoryDataSingle`, `BeanFactoryScript` |
| **MVP light** | `AppView`/`AppUserView` (controller) + `JPanelView` (vista) + `DataLogic*` (servicio) |
| **MVC de mantenimiento** | `BrowsableEditableData` (controlador con estados `ST_INSERT/UPDATE/DELETE`), `BrowsableData` (ListModel), `EditorRecord` (vista), `JNavigator`/`JSaver`/`JCounter` (observadores vía `BrowseListener`/`StateListener`/`DirtyListener`) |
| **Strategy/Flyweight** | `Formats` con 13 singletons; `Datas` con 10 tipos; `QBFCompareEnum` con 10 comparadores |
| **Observer** | `JNumberEvent`, `PropertyChange("Date"/"Edition"/"image")`, `EventListenerList` |
| **Composite / Null Object** | `EditorCreatorComposed`, `SerializerWriteComposed`, `CompoundIcon`; `DevicePrinterNull`, `NullIcon`, `DocumentLoaderBasic`, `Formats.NULL` |
| **Adapter** | `JDBCDataResultSet`, `SentenceUpdateResultSet`, `DriverWrapper`, `JRDataSourceBasic`, `PrintableBasicTicket` |
| **Builder** | `NormalBuilder`, `QBFBuilder`, `TableDefinition` (CRUD genérico), `ThumbNailBuilder` |
| **Fachada** | `DeviceTicket` (todos los periféricos), `Hashcypher` (autenticación), `AppConfig` (configuración) |

---

## 5. La capa de datos (`src-data`) en detalle

### 5.1 Flujo de una consulta

```
DataLogic*.getXxx()
  → Sentence.list()/find()/exec()            [BaseSentence, métodos final]
  → openExec(params)
       ├─ PreparedSentence: PreparedStatement + SerializerWrite.writeValues(PreparedSentencePars)
       │    y SerializerRead para cada fila        ← VÍA SEGURA (parámetros enlazados)
       └─ StaticSentence: ISQLBuilderStatic.getSQL() → Statement.execute(sql)
            ├─ NormalBuilder: sustituye ? por literales formateados
            └─ QBFBuilder: sustituye ?(QBF_FILTER) por (campo LIKE '...' AND ...)
  → JDBCDataResultSet envuelve java.sql.ResultSet
  → fetchAll/fetchPage/fetchOne  → SRS.getCurrent() → SerializerRead.readValues(DataRead)
  → DataRead.getInt/getString/... (1-based) → DTO / Object[]
  → SRS.close() + closeExec()
```

Tras la Fase 5, **28 sentencias** de `DataLogicSystem`/`DataLogicSales` pasaron de `StaticSentence` a
`PreparedSentence`. Quedan las que usan `QBFBuilder` (incompatibles con `PreparedSentence` sin reescribir
el builder) y el `m_dummy`.

### 5.2 Transacciones

`Session.begin()` desactiva `autoCommit`; `Transaction<T>.execute()` sigue el patrón "si ya hay
transacción, únete; si no, begin→transact→commit", con rollback ante `BasicException`.
`SentenceExecTransaction` envuelve operaciones compuestas (por ejemplo `saveTicket`: inserta
`RECEIPTS`/`TICKETS`/`TICKETLINES`/`PAYMENTS`/`TAXLINES`, descuenta stock y actualiza deuda).
Limitaciones: una sola conexión no thread-safe, sin savepoints, rollback solo para `BasicException`,
y `BaseSentence` no usa `try/finally` (fuga de `ResultSet` si falla el fetch).

### 5.3 Estrategias por motor

| Motor | TRUE/FALSE | Secuencia | Observaciones |
|---|---|---|---|
| SQLite (por defecto) | 1/0 | `DELETE`+`INSERT`+`last_insert_rowid()` (`SequenceForSQLite`) | BD embebida en `user.home/unicentaopos-database/unicentaopos.db`; PRAGMAs y fechas TEXT; `AUTOINCREMENT`/`sqlite_sequence` en reset |
| MySQL | TRUE/FALSE | `UPDATE ... LAST_INSERT_ID()` | Atómica por conexión |
| PostgreSQL | True/False | `NEXTVAL('seq')` | Reset con `SELECT setval('seq', 1, true)` (validado en PostgreSQL 15.19) |
| Oracle | 1/0 | `seq.NEXTVAL FROM DUAL` | El "reset" solo avanza |
| HSQLDB | TRUE/FALSE | `CALL NEXT VALUE FOR seq` | El "reset" solo avanza |
| Generic | TRUE/FALSE | `NEXTVAL('seq')` | Fallback |

### 5.4 Modelo de datos

55 tablas en `SQLite-create.sql` (51 en `PostgreSQL-create.sql`, que usa secuencias en lugar de 4 tablas de numeración): `APPLICATIONS`, `ROLES`, `PEOPLE`, `RESOURCES`, `CUSTOMERS`,
`CATEGORIES`, `TAXCATEGORIES`, `TAXES`, `ATTRIBUTE*`, `PRODUCTS*`, `LOCATIONS`, `STOCKDIARY`,
`STOCKLEVEL`, `STOCKCURRENT`, `CLOSEDCASH`, `RECEIPTS`, `TICKETS*`, `TICKETLINES`, `PAYMENTS`,
`TAXLINES`, `FLOORS`, `PLACES`, `RESERVATIONS*`, `THIRDPARTIES`, `SHAREDTICKETS`, `SHIFTS`,
`LEAVES`, `BREAKS`, `MOORERS`, `CSVIMPORT`, `DRAWEROPENED`, las tablas fiscales `FE_*` y las de compras `SUPPLIERS`/`PRODUCT_SUPPLIER`/`PURCHASE_ORDERS`/`PURCHASE_ORDERLINES`. Las relaciones están en el DDL (51 FK y 47 índices) y en los `JOIN` escritos a mano en los DAO; **no hay entidades JPA ni foreign keys modeladas en Java**
(aparte de los scripts `-DropFK`/`SQL-CreateFK` del migrador).

---

## 6. Subsistema `beans`: la capa de UI táctil

- **`Formats`** es el servicio global de formato/parseo (13 estrategias singleton) configurado desde
  `StartPOS` con los patrones del `.properties`.
- **`JEditorAbstract` → `JEditorNumber`/`JEditorText` → editores concretos** implementan el framework
  de entrada táctil; `JEditorKeys` es el teclado en pantalla con modos string/double/integer.
  *Nota:* `JEditorNumber` depende de `AppConfig`/`AppLocal` (capa superior) — acoplamiento inverso.
- **`JNumberKeys`/`JPasswordDialog`/`JCalendarDialog`** son los diálogos modales reutilizados por
  básculas, login y edición.
- **`LocaleResources`** fusiona bundles con fallback `** clave **`; base de `AppLocal`, `LocalRes`.
- Deuda: `Vector`/`Enumeration` raw, `Calendar` estático compartido, textos en inglés hardcodeados.

---

## 7. Subsistema `pos`: la aplicación

### 7.1 `forms` — el núcleo

- `AppConfig`: 60 claves por defecto (SQLite embebido y motor por defecto desde `3.87.1`, LAF Metal, `screenmode=window`,
  `ticketsbag=standard`, `payment.gateway=external`, tamaños de papel, `machine.uniqueinstance`…).
- `AppUser`: permisos desde XML, ~60 renombrados de clases legacy, `authenticate()` con hash migrado.
- `JRootApp` (1.022 líneas): bootstrap, login, `getBean()` con whitelist, cierre.
- `JPrincipalApp` (636): menú scriptable, permisos, `CardLayout`, cambio de contraseña.
- `DataLogicSales` (1.742): catálogo, promociones, tickets, impuestos, caja, deuda, stock.
- `DataLogicSystem` (648): versión, recursos, roles, caja, CSV, deduplicación de productos.
- `BeanFactory*`: contenedor IoC propio; `BeanNameValidator` limita qué se puede instanciar.

### 7.2 Flujo de venta completo (end-to-end)

1. `JPanelTicket.init()` obtiene beans, construye `JTicketLines` (columnas Velocity desde `Ticket.Line`),
   `JPanelButtons` (botones/eventos desde `Ticket.Buttons`), la bolsa y el catálogo.
2. `setActiveTicket()` fija usuario/caja/fecha; en restaurante escribe `CUSTOMER`, `WAITER`, `TICKETID`
   en `PLACES`; ejecuta el evento BeanShell `ticket.show`.
3. **Añadir líneas:** por teclado (`stateTransition`: dígitos, `*`, `+`/`-`, `§` báscula, EAN-8/13
   con prefijos 20-28, `c` tarjeta cliente) o por catálogo. `TaxesLogic` resuelve el impuesto
   (cascada + categoría fiscal del cliente). Eventos `ticket.addline` → `ticket.change`.
   *Convención crítica:* si un evento devuelve un valor no-nulo, la operación se **cancela**.
4. **Totales:** `TaxesLogic.calculateTaxes(ticket)` agrupa por impuesto en `TicketTaxInfo`.
5. **Cobro:** `closeTicket()` → `warrantyCheck()` → `ticket.total` → total en visor →
   `JPaymentSelectReceipt/Refund` (efectivo, cheque, paper, tarjeta, free, debt, banco) →
   `ticket.save` → `DataLogicSales.saveTicket()` (número de ticket, stock, deuda) →
   `ticket.close` → impresión `Printer.Ticket`/`Ticket2` con Velocity + `TicketParser` →
   limpieza de mesa en restaurante → nueva venta (y auto-logoff si configurado).
6. **Cocina:** `script.SendOrder` vía BeanShell + tabla `KITCHENDISPLAY`.

`JPanelTicket` fue la **God class** histórica (2.613 líneas en versiones antiguas); tras la Fase 4 calidad quedó en 792 líneas (tope 800 en `ArchitectureBudgetTest`), con UI, máquina de estados de entrada, fiscalidad, scripting, impresión y configuración delegando en servicios extraídos.

### 7.3 Bolsa de tickets

| Modo (`machine.ticketsbag`) | Clase | Persistencia |
|---|---|---|
| `standard` | `JTicketsBagShared` | `SHAREDTICKETS` (UUID); "tomar" un ticket = leer + borrar |
| `simple` | `JTicketsBagSimple` | Ninguna; cadaactivate crea un ticket nuevo |
| restaurante | `JTicketsBagRestaurantMap` (845 líneas) | `SHAREDTICKETS` con id = id de mesa + `PLACES` |
| edición/devolución | `JTicketsBagTicket` | Tickets guardados; prepara copias `RECEIPT_REFUND` |

### 7.4 Pagos (51 clases)

- `JPaymentInterface` → 11 pantallas; `JPaymentSelect` (807 líneas) orquesta pestañas y pagos
  parciales acumulados en `PaymentInfoList`.
- `PaymentInfo`: efectivo, free, ticket (cheque/paper/bank/debt/refunds) y magcard (3 pistas,
  detección de marca por prefijo, Luhn).
- Lectores: `Intelligent` (TAB/LF), `Generic` (autómata ABA), `Keyboard` (tecleo) o pasarela externa.
- Pasarelas (`PaymentGatewayFac`): external, Authorize.Net AIM, BluePay (2), La Caixa/Sermepa,
  Planetauthorize, LinkPoint/First Data (PKCS12), PayPoint/SecPay (SOAP Axis), PaymentsGateway.net.
  Secretos cifrados en el `.properties` con `crypt:` (ahora AES-GCM v2).

### 7.5 Impresión (56 clases)

- `DeviceTicket` es la fachada: lee `machine.printer[.2..6]`, `machine.display`,
  `machine.fiscalprinter` con sintaxis `tipo:param1,param2`.
- `TicketParser` (SAX) interpreta el DTD `ticket.dtd`: `<ticket>`, `<line>`, `<text>`, `<image>`,
  `<barcode>`, `<display animation=...>`, `<opendrawer>`, `<play>`, `<fiscalreceipt/zreport/xreport>`.
- Destinos: pantalla (`JTicket`/`JTicketContainer`), impresora del SO (`javax.print`),
  ESC/POS (Epson/Ithaca/TMU220/Star/SurePOS + `UnicodeTranslator*`), JavaPOS, fiscal, archivo/serie.
- Visor con 5 animadores (flyer, scroll, blink, curtain, null) sobre `DeviceDisplayBase` (Timer 50 ms).
- Cajón: ESC/POS y JavaPOS lo abren realmente; los demás hacen `beep()` y registran `DRAWEROPENED`.
- **Factura preimpresa (opcional):** `printer/invoice/InvoicePrintService.java` imprime un `Printable` Java2D independiente de `DeviceTicket`, con coordenadas en mm desde `reports/invoice-template.properties` (override en `%USERPROFILE%`). Se activa con `machine.invoice.preprinted=true` y se dispara una sola vez desde `JPanelTicket.closeTicket()` para ventas normales, sin duplicar `Printer.Ticket`/`Ticket2`. El modelo `InvoiceData` toma cliente, líneas, impuestos agrupados y total de `TicketInfo`; no introduce dependencias ni cambios de esquema. Registrado como `3.83.0` y ajustado en `3.83.1` (planes cerrados, solo PDF virtual). Ver `docs/plans/impresion/`.

### 7.6 Reportes

`JPanelReport` (base) → `PanelReportBean` (configurable desde `.bs`). Cada reporte tiene un `.bs` que
construye el bean con título, ruta, bundle, sentencia SQL y `JParams*`. `JasperReportLoader` (Fase 4)
carga `.ser` o compila `.jrxml`, y ahora se ejecuta en un `SwingWorker`. Con JDK 9+ usa
`vendese-jasperreports.properties` (compilación de expresiones con `javac` externo) para evitar que
otros JARs hagan *shadowing* de la configuración genérica. `JRDataSourceBasic` puentea
`BaseSentence` → Jasper. El visor es una copia adaptada de `JRViewer` (LGPL, 2.302 líneas).

### 7.7 Módulo de actualizaciones silenciosas (`pos.updates`)
- **Pestaña "Actualizaciones"** en el diálogo de configuración (`JPanelConfigUpdates`), con
  activación, modo silencioso, instalación automática opcional, URL del servidor, intervalo y
  directorio de descarga. El botón "Buscar ahora" usa un `SwingWorker`: toda la comprobación y
  descarga ocurren fuera del EDT y el resultado se muestra solo en una etiqueta (sin diálogos).
- **`UpdateService`** consulta por HTTPS el endpoint de GitHub "latest release" (sin librerías
  externas), compara versiones numéricamente (ignorando sufijos como `-hardened-1`, para no
  ofrecer siempre la misma release) y descarga el instalador a `~/.unicentaopos-updates`.
- **Instalación diferida:** Windows no puede sobrescribir los JAR mientras el POS está abierto
  (instalación inmediata devuelve exit=5). Por eso tanto el botón manual como el check automático
  escriben un `install-pending.cmd` que espera a que termine el PID actual y luego ejecuta el
  instalador con `/VERYSILENT /SUPPRESSMSGBOXES /NORESTART` en el directorio de la aplicación;
  el script se autodestruye. Verificado de extremo a extremo con un directorio temporal.
- **`StartPOS`** inicia un hilo daemon que comprueba silenciosamente al arrancar y cada N horas;
  todos los resultados se registran en `java.util.logging`. Por seguridad, `update.enabled=false`
  por defecto y la URL solo acepta HTTPS.

### 7.8 Precios por cantidad (tramos de descuento)
- Nueva tabla `PRODUCTS_PRICEBREAKS(ID, PRODUCT, MINQUANTITY, PRICESELL)` en los 5 motores, creada
  por los `*-create.sql` y por los `*-upgrade-3.81.sql` (versión 3.82). Sin FK para permitir guardar
  los tramos antes de que exista la fila de producto en altas.
- `ProductsEditor` añade la pestaña **"Precios por cantidad"** (`JPanelPriceBreaks`): check de
  activación, tabla de tramos "cantidad desde → precio", alta/baja de líneas. Se carga en
  `writeValueEdit`.
- **Persistencia:** `createValue()` devuelve 26 posiciones: las 25 columnas de `PRODUCTS` y, en la 25,
  la lista de tramos. `getProductCatInsert()` / `getProductCatUpdate()` guardan los tramos con
  DELETE+INSERT **dentro de la misma transacción** del producto, de modo que un fallo revierte todo y
  el editor muestra el error. Guardado verificado contra una copia de la BD real.
- `JPanelTicket` guarda el precio base en la propiedad `product.pricebase` de la línea, para que
  `JProductLineEdit` recalcule los tramos al cambiar cantidad sin depender de la vista obsoleta
  `getProductInfo` (que tenía un `GROUP BY` inválido, corregido).
- `ProductPricing.getUnitPrice(base, unidades, tramos)` aplica el **precio más bajo** entre los
  tramos cuya cantidad mínima esté cubierta; el precio base actúa como techo (un tramo nunca encarece).
- Se aplica al crear líneas en `JPanelTicket.addTicketLine(...)` y al cambiar la cantidad en
  `JProductLineEdit` (con guardia anti-bucle al sincronizar los editores de precio).
- 6 tests JUnit (`ProductPricingTest`) + validación del DDL en SQLite y en los tests de esquema de los 5 motores.

### 7.9 Periféricos, presencia y mantenimiento

- Básculas: Casio PD1, Samsung ESP, serie genérica, diálogo y falsa (`DeviceScale` según `machine.scale`).
- Escáner ScanPal2: protocolo serie READ/CIPHER/ACK/OVER para descargar conteos y subir catálogo.
- EPM: `SHIFTS`/`SHIFT_BREAKS`/`BREAKS`/`LEAVES`, fichaje del usuario y control de de bajas.
- Inventario: 44 clases con `JPanelTable`/`JPanelTable2` + `EditorRecord` + `TableDefinition`.
  `ProductsEditor` (1.587 líneas) gestiona 25 campos de producto con managers de precio/margen.
- Clientes: ficha de 25 campos, deuda, reservas y un esqueleto incompleto para pedidos mobile.
- Administración: PEOPLE/ROLES/RESOURCES, permisos XML, editor de recursos texto/imagen/binario.

---

## 8. Internacionalización y scripts

- 16 carpetas de idioma en `locales/` (Albanian, American, Arabic, Argentinian, Brazilian,
  Croatian, Dutch, English, Estonian, French, German, Italian, Mexican, Portuguese, Slovenian, Spanish),
  cada una con `pos_messages_xx`, `erp_messages`, `data_messages`, `beans_messages` y los bundles de
  reportes. Inglés UK por defecto.
- **BeanShell** se usa en: menú (`Menu.Root`), eventos de ticket (`script.*`), botones (`payment.cash`),
  definiciones de reportes (`.bs`) y `BeanFactoryScript` (carga desde classpath, por tanto confiable).
- **Velocity** se usa en plantillas de ticket/visor y celdas de `JTicketLines`.
- Tras la Fase 3, `ScriptSecurity` compara cada script de la BD con su plantilla embebida en
  `/com/openbravo/pos/templates/`: si difiere, se usa la original; si no hay original, se rechaza salvo
  `-Dunicenta.scripts.allowdb=true`. Las credenciales de BD ya no se entregan a los scripts.

---

## 9. Seguridad: estado actual

| Riesgo histórico | Estado |
|---|---|
| SHA-1 sin sal para passwords | **Resuelto**: PBKDF2-HMAC-SHA256, 120k iteraciones, sal de 16 B, migración transparente al login |
| 3DES-ECB con clave derivada del usuario | **Resuelto**: AES-128-GCM v2 con secreto local en `~/.unicentaopos.key`; 3DES solo para leer valores antiguos |
| RMI expuesto en 0.0.0.0 | **Resuelto**: `127.0.0.1` + token por usuario |
| BeanShell desde la BD = RCE | **Mitigado**: verificación contra plantilla + whitelist de clases + `dbPassword` redactado |
| `\'` en escapes SQL | **Corregido**: `'` → `''` (estándar SQL) |
| Driver JAR arbitrario desde properties | **Resuelto**: validación de ruta dentro del directorio de aplicación |
| SQL con datos en logs INFO | **Corregido**: nivel FINE |
| `StaticSentence` con literales | **Parcial**: 28 convertidas a `PreparedSentence`; quedan `QBFBuilder` y SQL crudo en varias clases |
| Contraseña hardcodeada en `PropertyUtils` | **Pendiente** (placeholder heredado, usado por `PromoEditor`) |

⚠️ Operativamente: respaldar `~/.unicentaopos.key` y `~/.unicentaopos.instance` junto con el
`.properties`; sin la clave los valores `v2` son irrecuperables.

---

## 10. Calidad y deuda técnica

**Presupuesto de tamaño (Fase 4, `ArchitectureBudgetTest`):** ninguna clase funcional supera 800 líneas; solo queda `JRViewer300` (2.302, código de terceros) en la allowlist permanente. Mayores clases funcionales actuales: `TicketInfo` 799, `JRootApp` 799, `JPanelCloseMoney` 794, `JPanelTicket` 776, `StockManagement` 774, `JPanelCSVImportForm` 761, `StockDiaryEditor` 750, `JTicketsBagRestaurantMap` 749, `PromoEditor` 742, `DbMigrationService` 734, `DataLogicTicketStore` 734, `DataLogicSales` 731. `JPanelConfigPeripheral` quedó en 109 líneas tras dividirse en `JPanelConfig{Display,Printer,ReportsPrinter,Scale,Scanner}`; `ProductsEditor` (692 + `ProductsEditorForm` 707 + `ProductPricingSupport` 262), `PromoEditor` (742 + `PromoEditorForm` 386 + `PromoEditorSupport` 338) y `JPaneldbMigrate` (648 + `DbMigrationService` 734) completaron la extracción el 2026-12-19.

**Duplicación / código muerto detectado y parcialmente limpiado:**
- Eliminados: `TicketLineInfo1`, `SalesDetailInfo_1`, `TicketsBagRestaurantMap` (stub) y `dlSales.java`.
- Conservados por uso real: `PaymentInfoCash_original`, `JRViewer300`, `JRPrinterAWT300`.
- Duplicaciones vivas: impresión preview/real, `executeEvent` vs `executeEventAndRefresh`, 7 bloques
  de reset de pickup ID, `getWindow()` recursivo en 4 diálogos, mapas de renombrado legacy duplicados.

**Bugs latentes identificados durante la lectura (no corregidos):**
- `JTicketCatalogLines.removeActionListener()` llama a `addActionListener`.
- `ReceiptSplit.accepted` no se reinicia al reabrir.
- `m_KitchenPrint` se oculta justo después de habilitarse por permiso.
- `PromoInfo` tiene varios setters con asignación invertida.
- `TaxCategoriesPanel` usa `TaxCustCategoriesEditor`.
- `RoleTreeInfo.getKey()` lanza `UnsupportedOperationException`; `JRolesTree` no está cableado.
- `DeviceScale` mapea `dialog1` a `ScaleComm` en vez de `ScaleDialog`.
- `SessionDBMySQL.resetSequenceSentence` genera SQL inválido; HSQLDB/Oracle no resetean.
- `DataLogicPresenceManagement.m_isonbreak` no filtra por turno.
- `QBFCompareEnum.COMP_RE` y `COMP_EQUALS` comparten código `3`; `COMP_RE` no escapa `%`/`_`.
- `NormalBuilder` sustituye `?` incluso dentro de literales/comentarios.
- `InactivityListener` interpreta segundos como milisegundos.
- `TicketInfo.printId()` recarga properties en cada llamada; `HostInfo` descarta el parámetro `money`.
- SQL concatenado en `RestaurantDBUtils`, `JMooringDetails`, `PromoEditor`, `KitchenDisplay`,
  `JProductAttEdit` y `ProductsEditor.setCurrentStock()` (este último con credenciales de prueba).

**Convencciones:** comentarios de parches (`JG`, `John L`, `JDL`, `TSirwani`) sin limpiar, `double`
para importes, `List`/`ArrayList` raw, `new Integer(...)`, `System.out.println`, `JOptionPane` en la
lógica de negocio, `System.exit` en utilidades, y ~500 líneas de `initComponents` generado por
NetBeans imposibles de testear.

---

## 11. Recursos y configuración (detalle)

### 11.1 Reportes Jasper
- **47 `.jrxml` + 56 `.bs` + 42 `.properties`** en `reports/com/openbravo/reports/`; 9 `.bs` no tienen
  JRXML propio (reutilizan otro diseño) y **ningún JRXML queda sin `.bs`**.
- Cada `.bs` sigue el mismo esqueleto: crea un `PanelReportBean`, fija título/ruta/bundle,
  construye una SQL con `String` + el marcador `?(QBF_FILTER)`, añade parámetros (`JParamsDatesInterval`,
  `JParamsCustomer`, `JParamsLocationWithFirst`, `ProductFilter`, `JParamsReason`) y campos `Datas.XXX`.
  Ejemplo: `productsales.bs` suma unidades e importes de `TICKETLINES` agrupando por producto.
- Variantes por motor: `top10sales.bs`
  (`FETCH FIRST 10 ROWS ONLY`) vs `top10salesMySQL.bs` (`LIMIT 10`), `productsalesprofit_1.bs` (la variante `categorysalesderby.bs` se retiró con Derby en `3.93.0`).
- Los `.jrxml` llevan `<queryString>` de diseño (iReport) que **no se ejecuta en runtime**: el panel
  pasa un `JRDataSourceBasic` con los resultados de la `.bs`. Solo 4 tienen gráficos (barra 3D,
  tarta 3D, series temporales, barra); no hay subreports.
- Anomalías: `performancereport.bs` no instancia el bean; `badprice.bs` apunta al reporte
  `newproducts`; `taxcatsales_message(s).properties` duplicados; `cherry.jpg` huérfana.

### 11.2 Localización
- 4 bundles en la raíz (`beans`, `data`, `erp` —obsoleto—, `pos` de 679 líneas) y **16 carpetas de
  idioma con 517 `.properties`** (513 en subcarpetas). Sufijos: `es`, `es_AR`, `es_MX`, `pt`, `pt_BR`,
  `it`, `fr`, `de`, `nl`, `hr`, `et`, `ar`, `en_US`, `al_SQ`; English y Slovenian usan los nombres
  sin sufijo (bundles por defecto).
- **Idioma por defecto: español (es_ES).** `AppConfig.loadDefault()` fija `user.language=es`,
  `user.country=ES`; `StartPOS` llama a `ensureDefaultSpanish()`, que migra una vez las instalaciones
  antiguas (marcador `locale.migration=es-3.81`) y guarda el `.properties`. Se añadieron variantes
  `*_es.properties` de los 4 bundles en `locales/` y 39 bundles de reportes en
  `reports/com/openbravo/reports/`, manteniendo los ingleses como fallback. El usuario puede cambiar
  el idioma en Configuración → Locale.
- Cada idioma tiene `locales/<bundle>_<sufijo>.properties` y `reports/com/openbravo/reports/*_messages_<sufijo>.properties`.
  Brazilian y Portuguese solo traen los 4 bundles de aplicación; Arabic tiene los 4 directamente en
  la carpeta (sin el subdirectorio `locales/`).
- La instalación de locales y el cambio de idioma se documentan en `README.md` (§5.3); los archivos `README*` heredados de uniCenta quedaron fuera de seguimiento y en `.gitignore`.

### 11.3 Scripts SQL y migraciones
- **194 `.sql`** en `src-pos/com/openbravo/pos/scripts/`: `*-create.sql` para los 5 motores (HSQLDB, MySQL, Oracle, PostgreSQL y SQLite; **55 tablas** en HSQLDB, MySQL, Oracle y SQLite; **51** en PostgreSQL porque usa `SEQUENCE` en lugar de 4 tablas de numeración), **51 foreign keys** y **47 índices** en todos, más `*-upgrade-<versión>.sql` (incluidos `*-upgrade-3.87.1.sql` para FE/Compras y `*-upgrade-3.93.0.sql` para el salto a `3.94.0`). Derby fue eliminado en `3.93.0`.
- `BatchSentence` los parsea línea a línea, ignora `--`, detecta `;` y sustituye `$FILE{...}` (bytes de
  un recurso) y `$PARAM{...}` por parámetros enlazados. `JRootApp` elige el script comparando
  `APPLICATIONS.VERSION` con `3.81`.
- **La migración es estrictamente secuencial**: de 3.70 → `upgrade-3.70.sql`, luego 3.80 →
  `upgrade-3.80.sql`. Existen dos tipos: "recarga completa" (recrea `RESOURCES` y tablas EPM, ~11 KB)
  e incrementales pequeños (columnas nuevas, versión). `SQL-CreateFK.sql` concentra 43 foreign keys;
  `*-DropFK.sql` son sus inversos para el migrador.
- Incidencias: cabeceras desalineadas, referencias a plantillas inexistentes (`script.script.ServiceCharge.txt`,
  `script.ReceiptConsolidate.xml`), y el instalador 3.81 sigue citando `RN_380.txt`.
- `JPaneldbMigrate` solo migra a MySQL/PostgreSQL copiando ~39 tablas y preservando secuencias.

### 11.4 Plantillas (`/com/openbravo/pos/templates/`)
- **79 archivos**: 32 `.xml`, 20 `.txt`, 26 `.png`, 1 sin extensión. Se siembran en la tabla
  `RESOURCES` al crear la BD y se recuperan por nombre.
- Los "XML" son en realidad cuatro cosas distintas:
  1. **Plantillas Velocity de impresión** (`Printer.Ticket.xml` 195 líneas, `TicketNew`, `TicketKitchen`,
     `CloseCash`, `PartialCash`, `FiscalTicket`, `TicketPreview`, …): `<output>` con `<ticket>`,
     `<display>`, `<opendrawer/>`, expresiones `#foreach ($ticketline in $ticket.getLines())`.
  2. **Permisos por rol** (`Role.*.xml`): `<permissions><class name=.../></permissions>` en `ROLES.PERMISSIONS`.
  3. **BeanShell con extensión `.xml`** (`event.change.xml` 298 líneas con 5 tipos de promoción,
     `event.addline.xml`, `Ticket.Close.xml`, …).
  4. **Configuración de UI** (`Ticket.Buttons.xml`, `Ticket.Line.xml`).
- Los `.txt` son BeanShell: `Menu.Root.txt` (153 líneas, define todo el menú), descuentos, stock,
  `script.SendOrder`, `payment.cash.txt`, etc. `ticket.change.txt` **contiene credenciales embebidas**
  (`new Session("jdbc:mysql://...", "root", "pass123")`) — las plantillas versionadas conservan el
  código original aunque en runtime `dbPassword` llega redactado.

### 11.5 Build, arranque y documentación
- `build.xml` único (versión 3.97.0, `default=dist`; consolidado el 2026-12-15 desde el anterior `build_working.xml`): compilación
  unificada de los 3 módulos, `jar` con `Main-Class`, ZIPs bin/src, targets de test con JUnitCore y
  targets de instaladores BitRock/JWS.
- `start.bat/sh` y `configure.bat/sh`: classpath con ~25 JARs (`lib/`), `locales/`, `reports/` →
  `StartPOS` / `JFrmConfig`; `start.sh` detecta el SO. Los scripts detectan Java 17+ en este orden:
  `VENDESE_JAVA_HOME`, runtime incluido (`runtime\` o `jre\`), `JAVA_HOME` y `PATH` (o `C:\tools\jdk*`),
  verifican que la versión sea ≥ 17 (rechazan Java 8/11), añaden `--add-opens` condicionales para
  los módulos de Java 17 y requieren `javac` para JasperReports.
  `migrate.sh` reescrito el 2026-12-15 desde `start.sh` (misma detección de JDK y classpath;
  clase principal `JFrmMigrate`). `ResetSeq.bat` → `JResetPickupID`.
- Drivers JDBC: se conservan los JAR legacy y se añaden `mariadb-java-client-3.5.3.jar`
  (`org.mariadb.jdbc.Driver`, `jdbc:mariadb://...`), `mysql-connector-j-8.4.0.jar`
  (`com.mysql.cj.jdbc.Driver`) y `postgresql-42.7.7.jar` (`scram-sha-256`). `JdbcDriverCompatibilityTest`
  valida sus contratos dentro de la suite de 51 clases / 249 tests.
- **Instalador Windows:** los targets BitRock originales (`installer.pos.*`) requieren un `builder`
  propietario y un `installer/installer.xml` que no está en el repo, por lo que no generaban nada.
  Se añadió `installer/vendese.iss` (Inno Setup 6, gratuito; originalmente `unicentaopos.iss`) y los targets `stage.installer`,
  `installer.windows` y `release`. El instalador se instala sin elevación (`PrivilegesRequired=lowest`,
  directorio por defecto `%LOCALAPPDATA%\vendese`), crea accesos directos y desinstalador, y
  fue verificado con `/VERYSILENT` (827 archivos, incluidos los 517 `.properties` de locales).
  Desde `3.83.8` el target `prepare.jdk` descarga **Temurin JDK 17** (x86 por defecto, para las DLL
  RXTX de 32 bits; `-Dwindows.jdk.arch=x64` para 64 bits) y `stage.installer` lo copia a `runtime\`,
  de modo que el `.exe` es autónomo. `-Dskip.jdk.bundle=true` genera un instalador que usa el Java
  del sistema. Los scripts `start.bat`/`configure.bat` prefieren `runtime\bin\javaw.exe`.
- Documentación: `README.md` (guía vigente; v3.97.0), `LICENSE.md` (GPL v3), `docs/` (6 PDFs + esquema HTML), `ROADMAP.md`, `featurelist.json`, `AGENTS.md` y `docs/plans/`. Los documentos heredados de uniCenta (`README`, `README_First.txt`, `README_Locales.txt` y `Release Notes/`) quedaron fuera del repositorio y están en `.gitignore`; el historial propio está en `ROADMAP.md`/`featurelist.json`.

---

## 12. Estado del plan de mejora

| Fase | Estado | Resumen |
|---|---|---|
| 0 — Entorno | ✅ | JDK 8 y 17 + Ant instalados; build y tests verificados en VM Windows 10 con ambos JDK |
| 1 — Seguridad básica | ✅ | PBKDF2, escape SQL, 2 bugs, logging, 16 tests |
| 2 — Credenciales/periféricos | ✅ | AES-GCM, RMI loopback+token, driver validado, 6 tests |
| 3 — Scripts | ✅ | ScriptSecurity, sin dbPassword en scripts, whitelist, 10 tests |
| 4 — Calidad | ✅ (cerrada) | Fases A–E entregadas el 2026-12-19: `JPanelTicket` 776 líneas (≤ 800) con servicios extraídos; `DataLogicSales`, `JPanelConfigPeripheral`, `JPanelCSVImport`, `CustomersView`, `ProductsEditor`, `PromoEditor` y `JPaneldbMigrate` divididos; allowlist funcional vacía (solo `JRViewer300`); deuda mecánica en meta (`printStackTrace` 0, `System.out/err` 10, `List` raw 4, `TODO` 10); `DatabaseExecutor` + `CsvImportWorker` con progreso/cancelación y `ThreadingContractTest`; JaCoCo 0.8.12 informativo y build reproducible; 40 suites / 179 tests |
| 5 — Datos | ✅ (cerrado) | `QBFBuilder`/`NormalBuilder` parametrizados; SQL concatenado de valores eliminado; 5 esquemas con las 43 FK y HSQLDB ejecutado en memoria; migración secuencial `DatabaseUpgradePlan` desde 3.70. Cierre/bump de `3.86.0` aplicado el 2026-12-20 con auto-marcado en los 5 motores y `CHAIN` actualizado; sin cambios de esquema |
| 3.86.1–3.86.4 — Correcciones SQLite | ✅ | `ClassCastException` en login/subcategorías corregido y esquema SQLite alineado incrementalmente (`PRODUCTS_CAT.CATORDER`, 11 columnas de `PRODUCTS`, `TAXES.RATEORDER` y `CATEGORIES.TEXTTIP/CATSHOWNAME`); auto-marcadores en los 5 motores. |
| 3.93.0 — Línea base Java 17 y retiro de Derby | ✅ (cerrado) | Retiro de Java 8 y de Apache Derby: `build.xml` compila con `source/target 17` (bytecode 61), CI e instalador Windows solo con JDK 17, y `start`/`configure`/`migrate` (`.sh`/`.bat`) exigen Java 17+ con detección explícita de versión (parseo corregido en los `.bat`). El instalador Windows ya empaquetaba JDK 17 desde `3.83.8`; el ZIP portable y las instalaciones Linux/macOS con Java 8 dejan de estar soportados. Derby (`63a4935`): eliminados `lib/derby*.jar`, scripts `Derby-*.sql`, `SessionDBDerby`/`SequenceForDerby` y la ruta legacy de `AppConfig`; SQLite queda como único motor embebido y por defecto (5 motores vigentes). Validación local JDK 17.0.21.1: `OK (239 tests)` al cierre, `BUILD SUCCESSFUL`, `StartPOS` major version 61; instalación limpia en VM Windows 10 `FINAL_RC=0`, `OK version instalada 3.93.0`; release `3.93.0` publicado. |
| 3.94.0 — FacturaSend + cancelación/NC y cierre del dispatcher KuDE | ✅ (cerrado) | Bump sobre `3.93.0` para entregar FacturaSend/NC (líneas `3.91.0`/`3.91.1` reubicadas): mapper DE/NC, outbox/dispatcher con sondeo de estado y descarga de KuDE (`39df15e`), panel «Documentos fiscales» y auto-marcadores `*-upgrade-3.93.0.sql` en los 5 motores (`CHAIN` con `3.92.0`/`3.93.0`). Validación local: `OK (249 tests)` / 51 suites; VM Windows 10 (2026-12-28): `FINAL_RC=0`, `OK (249 tests)`, `OK version instalada 3.94.0`. |
| 3.95.0 — Compras MVP: UI de órdenes y recepción | ✅ (entregado) | `JPanelPurchaseOrders` (listado, editor modal cabecera/líneas, DRAFT→ORDERED, solo lectura en recibidos) y `JPanelPurchaseReceive` (recepción parcial/total con `STOCKDIARY`/`STOCKCURRENT`); `PeopleInfo`/`DataLogicPurchases.listPeople()`, i18n `purchases.*`. Sin cambios de esquema: reutiliza esquema de `3.87.2`; auto-marcadores `*-upgrade-3.95.0.sql` y `CHAIN` con `3.94.0`/`3.95.0`. Tag `v3.95.0` e incluido en la release `v3.97.0` (instalador validado en VM Windows 10 el 2026-12-30: `FINAL_RC=0`, `OK (287 tests)`, `OK version instalada 3.97.0`). |
| 3.96.0 — Apertura de caja: modo estricto y bloqueo restaurante | ✅ (entregado) | Pestaña Caja con `JPanelConfigCash` (propiedades `till.cash.*`), defaults/i18n y bloqueo de ticket nuevo en modo restaurante cuando la caja está pendiente en modo estricto. Sin cambios de esquema: auto-marcadores `*-upgrade-3.96.0.sql` y `CHAIN` con `3.95.0`/`3.96.0`. Tag `v3.96.0` e incluido en la release `v3.97.0` (instalador validado en VM Windows 10 el 2026-12-30: `FINAL_RC=0`, `OK (287 tests)`, `OK version instalada 3.97.0`). |
| 3.97.0 — SaaS PostgreSQL + OmniFlow catálogo incremental | ✅ (entregado) | Pool de conexiones con timeouts, filtrado multi-tenant con `tenant_id` en `PreparedSentence`/`StaticSentence`, `TenantContext`, `Dockerfile` (JDK 17 Temurin headless), `docker-compose.yml` (PostgreSQL 15), guía `docs/manual/SERVER-OPERATIONS.md`; OmniFlow Fase 3: `CatalogParser` (formato OrderFlow `"changes"`), `CatalogSync.SyncResult` (count/nextCursor/hasMore), bucle de paginación en `CatalogSyncDispatcher`. Auto-marcadores `*-upgrade-3.97.0.sql` en los 5 motores y `CHAIN` con `3.97.0`. PR #36 mergeado; release `v3.97.0` publicada con `bin.zip`, `src.zip` y `windows_setup.exe` (225.525.317 bytes, SHA-256 `6891558c336935fcac76d623037fe05a6acc185177e44db4e31b14a90e4f41ab`); validación VM Windows 10 (2026-12-30): `FINAL_RC=0`, `OK (287 tests)`, `OK version instalada 3.97.0`. |
| 3.87.0 — Paridad Derby→SQLite | ✅ (cerrado) | `SQLite-create.sql` derivado de Derby (48 tablas, 43 FK, 33 índices, semillas equivalentes); `SessionDBSQLite`/`Session` con PRAGMAs y fechas TEXT; SQL portable en app, informes y migración; `SQLiteSchemaMigrator` + `SQLiteStartupMigration` idempotentes; nuevas suites `SQLiteSchemaParityTest`, `SQLiteSchemaMigrationTest`, `SQLiteAppQueryIntegrationTest` y `SessionDBSQLiteTest` ampliado; 45 suites / 204 tests, build dist verde. En aquel corte SQLite era el sexto motor configurable y Derby seguía por defecto; SQLite pasó a ser el motor por defecto en `3.87.1` y Derby se retiró en `3.93.0` (hoy 5 motores). |
| 3.83 — Factura preimpresa | ✅ | `InvoicePrintService` + `PreprintedInvoicePrintable` (Java2D/`PrinterJob`, mm), plantilla con override, 5 suites nuevas. Planes `3.83.0`/`3.83.1` cerrados; solo PDF virtual. |
| 3.84 — Runtime y BD | ✅ | JDK 8/17 LTS con `source/target 1.7`, matrices de CI y `--add-opens` condicionales; drivers PostgreSQL 42.7.7, MariaDB 3.5.3 y MySQL Connector/J 8.4.0; Jasper con `javac` externo. Cerrado el 2026-11-28 en VM Windows 10; JDK 21 y conexiones reales quedan diferidos. |
| 3.83.2 — Rebranding | ✅ | Fase 0–1 fusionada (`ddc280c`): nombre visible `vendese`, textos de login/about, 19 bundles y `BrandIdentityTest`; fase 2 con artefactos `vendese*`, assets gráficos y bump a `3.83.2`; fase 3 y 5 validadas en VM Windows 10 (2026-12-13): arranque legacy, `vendese.properties`/`.vendese.key` creados sin tocar los legacy, instalador `v3.83.8` publicado. |
| 3.83.3 — Buscador por teclado | ✅ | `JPanelTicket` registra `F2`/`Ctrl+F` (`WHEN_IN_FOCUSED_WINDOW`) → `openProductSearch()` abre `JProductFinder`; sin cambios de esquema, script no-op `*-upgrade-3.83.2.sql`. Validación VM 2026-12-14: `F2` abrió el buscador. |
| 3.83.4 — Buscador sin filtro de stock | ✅ | `ProductFilterSales` arranca en `COMP_NONE` (combo `getMandatoryNumber()`) y no fuerza `GREATER 0`; el buscador muestra productos con o sin stock. Sin cambios de esquema, script no-op `*-upgrade-3.83.3.sql`. Validación VM 2026-12-14: producto con `In Stock: 0` visible y seleccionable. |
| 3.83.5 — Total y denominaciones PYG | ✅ | `JPanelTicket` total en Arial bold 20 pt verde fluor; `JPaymentCashPos` añade botones de denominación PYG (billetes 100.000–2.000, monedas 1.000–50) con imágenes `pyg.*.jpg` en `templates/` cuando `format.currency` contiene `G.`. Sin cambios de esquema, script no-op `*-upgrade-3.83.4.sql`. Validación VM 2026-12-14 confirmada por píxeles y por el usuario. |
| 3.83.6 — Factura Jasper | ✅ | `reports/com/openbravo/reports/invoice.jrxml` (página = formulario, márgenes 0, detalle con relleno fijo) + `InvoiceJasperService` (fill + `printPageToImage` + `PrinterJob`), activable con `machine.invoice.jasper=true`. Sin cambios de esquema, script no-op `*-upgrade-3.83.5.sql`. Validación VM 2026-12-15 con PDF virtual (`RENDER_OK pages=1`, `PRINT_RESULT=true`, fix de filas `null` en `padRows`). |
| 3.83.7 — Ajustes PYG, buscador e importación | ✅ | Moneda PYG sin céntimos (`'G.' #,##0`), denominaciones PYG fijas, Cambio amarillo, total más grande, `Ctrl+F` enfoca **Nombre**, importador CSV con imagen y `JPanelCSVCustomerImport` (`label.taxid=RUC`). Sin cambios de esquema, script no-op `*-upgrade-3.83.6.sql`. Validación VM 2026-12-14/15 (venta, CSV sobre Derby instalada, `Ctrl+F` y Cambio amarillo). |
| 3.83.8 — Instalador autónomo | ✅ | Instalador Windows con Temurin JDK 17 (x86) en `runtime\`; `start.bat`/`configure.bat` lo prefieren y `VENDESE_JAVA_HOME` permite override; README con guía simplificada. Instalador validado en VM y publicado en `v3.83.8`. |
| 3.83.9 — `Window.Title` heredado | ✅ | `AppLocal.normalizeVisibleBrand` muestra `vendese` al pintar el título heredado sin reescribir el dato en `RESOURCES`; `BrandIdentityTest` cubre variantes; rebuild/instalación VM `FINAL_RC=0`. |
| 3.83.10 — Cierre CI | ✅ | Workflow manual `.github/workflows/kilo.yml` (`/kilo`, `/kc`), presupuesto de líneas restaurado (`JPanelTicket` 2660, `JRootApp` 1018) y arranque OmniFlow en `IntegrationConfig.activateAndStart`; CI verde JDK 8/17 e instalador. |
| 3.83.11 — Preferencia `vendese.properties` | ✅ | `AppConfig.getDefaultConfig()` público reutilizado por `JEditorNumber`, `JPaymentCashPos` y `TicketInfoPrinter`; leen `vendese.properties` con fallback legacy. CI verde JDK 8/17 e instalador (`b8c7e66`, merge `71943a2`); local `OK (170 tests)`. |

**Resultado verificado:** CI de `main` en verde en `f836a0e` (JDK 8, JDK 17 e instalador Windows) y suite local `ant -f build.xml clean test` → `BUILD SUCCESSFUL`, `OK (170 tests)` (39 suites) con JDK 17.0.21.1. El smoke VM del 2026-12-15 sobre el refactor de `JPanelTicket` superó login, venta, cobro PYG y cierre tras corregir el NPE de `init()`. `APP_VERSION`/build/instalador están sincronizados en `3.83.11`; `ROADMAP.md`, `featurelist.json`, `README.md`, este documento y `ACTIVE.md` se sincronizaron el 2026-12-19.

---

## 13. Conclusiones

uniCenta oPOS es un sistema **funcional, extensible y muy completo en funcionalidad POS** (multi-BD,
16 idiomas, 9 pasarelas, impresión ESC/POS y JavaPOS, restaurante, stock, EPM, reportes), construido
sobre una arquitectura **heredada y artesanal**: micro-ORM propio, contenedor IoC por reflexión y
BeanShell como pegamento. Su mayor riesgo no era funcional sino de **confianza**: casi toda la lógica
ejecutable podía venir de la base de datos. Las fases 1-3 cerraron ese frente sin romper la
compatibilidad con instalaciones antiguas; las fases 4-5 continúan reduciendo deuda con cambios
pequeños y verificados. La refactorización que queda (God classes, QBF parametrizado, migraciones
versionadas) es de gran envergadura y debe hacerse con tests de caracterización y prueba en terminal
real, no en una sola pasada.
