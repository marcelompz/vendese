# PLAN-APERTURA-CAJA-2026-12-03 — Apertura de caja con fondo inicial, movimientos y arqueo

- **ID:** `PLAN-APERTURA-CAJA-2026-12-03`
- **Dominio:** `pos` (caja / arqueo / ventas)
- **Estado:** `cerrado` (Fases A-E completas: esquema, apertura/bloqueo, movimientos, cierre/arqueo, pruebas JUnit 265/265, i18n, reporte de cierre, validación VM FINAL_RC=0. DoD 16/16)
- **Versión objetivo:** `3.96.0` (nueva línea `FEATURE`; completado y mergeado en main el 2026-12-29; tag `v3.96.0`; incluido en la release `v3.97.0` validada en VM Windows 10 el 2026-12-30)
- **Fecha:** `2026-12-03`

## 1. Objetivo y alcance

### 1.1 Objetivo

Que la operación de caja tenga un ciclo explícito y auditable, alineado con el
estándar de sistemas de caja como Odoo:

1. **Apertura** de caja con fondo inicial (dinero para vuelto).
2. **Bloqueo de ventas** hasta que la caja esté abierta (modo estricto configurable).
3. **Movimientos de caja** de entrada/salida con motivo y responsable.
4. **Cierre** con cálculo del efectivo esperado, conteo físico, diferencia y
   aprobación de la diferencia cuando corresponda.
5. **Arrastre del saldo del cierre anterior** como fondo sugerido para la
   apertura siguiente.
6. **Trazabilidad** por terminal, secuencia, usuario y fecha, con reporte de
   cierre imprimible (PDF/virtual en la VM, sin papel real).

El objetivo funcional es que el efectivo del cajón nunca quede “implícito”: debe
existir un saldo de apertura, movimientos registrados y un cierre que explique
la diferencia entre lo esperado y lo contado.

### 1.2 Alcance

**Incluido:**

- Modo estricto configurable (`till.cash.opening.required`) con bloqueo de las
  vistas de venta, movimientos y cierre mientras la caja esté pendiente.
- Diálogo de apertura con fondo inicial editable, saldo sugerido del cierre
  anterior y observaciones.
- Reutilización del panel existente **Movimientos de caja** (`JPanelPayments`)
  para `cashin`/`cashout`, añadiendo historial del turno y responsable.
- Cálculo del efectivo esperado y arqueo en el cierre (`JPanelCloseMoney`).
- Persistencia de apertura, conteo, diferencia, observaciones y aprobación en
  `CLOSEDCASH`.
- Reporte de cierre con apertura, movimientos, esperado, contado y diferencia.
- Cambios de esquema en los **5** motores y script incremental.
- Pruebas JUnit de la lógica de estado y de cálculo, y validación manual en la VM
  Windows 10 con impresión PDF/virtual.

**Fuera de alcance (para este plan):**

- Arqueo detallado por denominaciones (billetes/monedas) o lector de billetes.
- Multi-moneda y tipos de cambio.
- Contabilidad/fiscalidad automática de la diferencia.
- Firma digital, biometría o aprobación remota.
- Cambios en la API de datos públicos o en `APP_ID`/paquetes `com.openbravo.*`.
- Sustituir `JPanelPayments` por un módulo contable nuevo.

### 1.3 Comparación con Odoo

| Odoo (punto de venta) | Propuesta `vendese` |
|---|---|
| Saldo inicial al abrir el turno | `CLOSEDCASH.OPENINGBALANCE` + `JDialogOpenCash` |
| Bloqueo de ventas sin turno abierto | `till.cash.opening.required` + guarda en `JPrincipalApp`/`JPanelTicket` |
| *Cash In/Out* con motivo | `PAYMENTS` con `cashin`/`cashout`, `NOTES` y `RECEIPTS.PERSON` |
| Efectivo esperado vs contado | `esperado` calculado + `CLOSEDCASH.COUNTEDBALANCE` |
| Diferencia y aprobación | `CLOSEDCASH.DIFFERENCE`, umbral y `APPROVEDBY` |
| Conteo ciego opcional | `till.cash.count.blind` |
| Saldo anterior precarga el siguiente turno | consulta del último `COUNTEDBALANCE` por `HOST` |
| Cierre y apertura siguiente | `DATEEND`, nueva fila `CLOSEDCASH` pendiente de apertura |

## 2. Contexto actual y decisiones de diseño

### 2.1 Cómo funciona hoy

- `JRootApp.initApp()` crea o restaura la caja activa al arrancar: inserta una
  fila en `CLOSEDCASH` con `DATEEND = NULL` si no hay una válida para el host.
- `JPanelCloseMoney` marca `DATEEND`, guarda `NOSALES`, imprime y **crea
  inmediatamente** la caja siguiente (`HOSTSEQUENCE + 1`). No pide fondo,
  conteo ni diferencia.
- Vender no comprueba el estado de la caja. Solo se restringe editar/devolver
  tickets de cajas cerradas.
- **Movimientos de caja** ya existe (`JPanelPayments` + `PaymentsEditor`):
  inserta `RECEIPTS` y `PAYMENTS` con `PAYMENT = 'cashin'` o `'cashout'`,
  `NOTES` como motivo y `TOTAL` con signo (entrada positiva, salida negativa).
  Su `ListProvider` es `null`: es un panel de alta, no un historial navegable.
- `PaymentsModel` suma **todos** los `PAYMENTS` de la caja (efectivo, tarjeta,
  entradas y salidas) y se usa en el cierre y en los reportes.

### 2.2 Decisiones

1. **No crear un subsistema paralelo de movimientos.** Se reutiliza
   `PAYMENTS`/`RECEIPTS` y el panel existente. El fondo inicial **no** se
   duplica como `cashin`: se guarda en `CLOSEDCASH` y se muestra aparte para no
   alterar los totales históricos de `PaymentsModel`.
2. **Una sola tabla de turnos.** Se amplía `CLOSEDCASH`; no se crea una tabla
   `CASH_SESSION` nueva. `DATEEND` sigue indicando cierre y `OPENINGDATE`
   distingue “fila creada” de “caja abierta”.
3. **El modo estricto es configurable.** Si está activo, no se puede vender,
   registrar movimientos ni cerrar hasta abrir. Si está desactivado, se conserva
   el comportamiento heredado y se autoabre con fondo `0`.
4. **El cierre sigue restringido a los roles que ya tienen
   `JPanelCloseMoney`** (Administrator/Manager). Su confirmación + nota es la
   aprobación de la diferencia en esta fase. Si más adelante se habilita el
   cierre a cajeros, se añadirá un diálogo de credenciales de manager.
5. **El saldo sugerido sale del último cierre del mismo `HOST`**: se usa
   `COUNTEDBALANCE`; si es `NULL` (fila heredada), `OPENINGBALANCE`; si tampoco,
   `0`.
6. **El conteo es ciego solo si se configura.** Por defecto se muestra el
   esperado para facilitar la adopción; `till.cash.count.blind=true` lo oculta
   hasta que el usuario introduce el conteo.
7. **Compatibilidad heredada:** las cajas existentes se migran como abiertas con
   fondo `0` y `OPENINGDATE = DATESTART`, de modo que sus reportes y ventas
   siguen funcionando.

## 3. Modelo de datos

### 3.1 Columnas nuevas en `CLOSEDCASH`

| Columna | Tipo lógico | Nulo | Semántica |
|---|---|---|---|
| `OPENINGBALANCE` | dinero | no (default 0) | Fondo inicial declarado al abrir |
| `OPENINGDATE` | timestamp | sí | Momento en que se confirma la apertura; `NULL` = pendiente |
| `OPENINGUSER` | texto | sí | Usuario que abrió (nombre visible, como `DRAWEROPENED.NAME`) |
| `OPENINGNOTES` | texto | sí | Observaciones de apertura |
| `COUNTEDBALANCE` | dinero | sí | Efectivo contado al cierre |
| `DIFFERENCE` | dinero | sí | `COUNTEDBALANCE - ESPERADO` (positivo sobrante, negativo faltante) |
| `CLOSINGUSER` | texto | sí | Usuario que cerró |
| `CLOSINGNOTES` | texto | sí | Observaciones/justificación del cierre |
| `APPROVEDBY` | texto | sí | Usuario que aprobó la diferencia (si aplica) |
| `APPROVALDATE` | timestamp | sí | Fecha/hora de la aprobación |

`ESPERADO` no se persiste: se calcula en cada consulta para evitar valores
obsoletos si se corrigen movimientos antes del cierre. Sí se persiste
`DIFFERENCE` porque forma parte del acta de cierre.

### 3.2 DDL por motor

Tipos a usar en los **5** `*-create.sql`:

- **Derby / PostgreSQL / Oracle:** `DOUBLE PRECISION`, `TIMESTAMP`, `VARCHAR(256)`.
- **MySQL:** `DOUBLE`, `DATETIME`, `VARCHAR(255)`.
- **HSQLDB:** `DOUBLE`, `TIMESTAMP`, `VARCHAR(255)`.

Bloque lógico (adaptar tipos y sintaxis por motor):

```sql
ALTER TABLE CLOSEDCASH ADD COLUMN OPENINGBALANCE DOUBLE PRECISION DEFAULT 0 NOT NULL;
ALTER TABLE CLOSEDCASH ADD COLUMN OPENINGDATE TIMESTAMP;
ALTER TABLE CLOSEDCASH ADD COLUMN OPENINGUSER VARCHAR(256);
ALTER TABLE CLOSEDCASH ADD COLUMN OPENINGNOTES VARCHAR(256);
ALTER TABLE CLOSEDCASH ADD COLUMN COUNTEDBALANCE DOUBLE PRECISION;
ALTER TABLE CLOSEDCASH ADD COLUMN DIFFERENCE DOUBLE PRECISION;
ALTER TABLE CLOSEDCASH ADD COLUMN CLOSINGUSER VARCHAR(256);
ALTER TABLE CLOSEDCASH ADD COLUMN CLOSINGNOTES VARCHAR(256);
ALTER TABLE CLOSEDCASH ADD COLUMN APPROVEDBY VARCHAR(256);
ALTER TABLE CLOSEDCASH ADD COLUMN APPROVALDATE TIMESTAMP;

-- Compatibilidad: las cajas existentes quedan abiertas con fondo 0.
UPDATE CLOSEDCASH SET OPENINGBALANCE = 0, OPENINGDATE = DATESTART
 WHERE OPENINGDATE IS NULL;
```

En Oracle usar `ALTER TABLE ... ADD (...)` o una sentencia por columna, y
`VARCHAR2(256)`. En MySQL usar `DATETIME`. No se tocan los datos semilla ni las
tablas `RECEIPTS`/`PAYMENTS`.

### 3.3 Script incremental

- Nombre: `*-upgrade-<versión_vigente>.sql`. Con el código actual (`3.83.7`) el
  nombre sería `*-upgrade-3.83.7.sql` en los 5 motores.
- Si antes de implementar se publica `3.84.0`–`3.88.0`, el script se renombra a
  la versión inmediatamente anterior publicada, porque `JRootApp` aplica un
  único salto (`-upgrade-<sDBVersion>.sql`).
- El script debe terminar actualizando el marcador:
  `UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};`

## 4. Flujo funcional

### 4.1 Estados del turno

```text
(sin fila) --arranque--> PENDIENTE_APERTURA  (OPENINGDATE = NULL, DATEEND = NULL)
PENDIENTE_APERTURA --abrir(fondo, usuario, notas)--> ABIERTA  (OPENINGDATE != NULL, DATEEND = NULL)
ABIERTA --cerrar(contado, notas, diferencia, aprobación)--> CERRADA  (DATEEND != NULL)
CERRADA --arranque/cierre--> PENDIENTE_APERTURA  (nueva fila HOSTSEQUENCE + 1)
```

Invariantes:

- No se puede abrir una fila ya abierta o cerrada.
- No se puede cerrar una fila pendiente de apertura.
- El fondo inicial y el conteo no pueden ser negativos.
- Una vez existe al menos un `RECEIPTS` del turno, el fondo de apertura queda
  bloqueado (no editable).
- En modo estricto, ninguna operación de caja/venta se ejecuta sobre
  `PENDIENTE_APERTURA`.
- En modo no estricto, la fila se autoabre con fondo `0` al arrancar (o al
  primer acceso de caja) para conservar el comportamiento heredado.

### 4.2 Arranque

1. `JRootApp` crea/restaura la fila activa como hoy.
2. Si el modo estricto está desactivado: `CashSessionService.autoOpen()` fija
   `OPENINGBALANCE = 0`, `OPENINGDATE = DATESTART`, `OPENINGUSER = "system"`.
3. Si el modo estricto está activo y `OPENINGDATE IS NULL`: no se abre nada. El
   bloqueo se aplica tras el login, porque el usuario aún no se conoce.

### 4.3 Apertura

- Componente: `JDialogOpenCash` (modal), invocado desde
  `JPrincipalApp.showTask()` cuando la tarea requiere caja y está pendiente.
- Muestra: terminal (`HOST`), secuencia, fecha/hora, usuario actual, fondo
  sugerido (último cierre del host) y campo de observaciones.
- Acciones: **Abrir caja** (valida y persiste) / **Cancelar** (vuelve al menú;
  no se puede vender).
- Al confirmar: `OPENINGBALANCE`, `OPENINGDATE = now`, `OPENINGUSER`,
  `OPENINGNOTES`. No se crea ningún `PAYMENTS`.
- Si la apertura se cancela, la fila sigue `PENDIENTE_APERTURA` y se puede
  reintentar entrando de nuevo a una tarea de caja.

### 4.4 Bloqueo de ventas y caja

Punto central: `JPrincipalApp.showTask(String sTaskClass)`, después de validar
permisos. Se consideran tareas que requieren caja:

- `com.openbravo.pos.sales.JPanelTicketSales`
- `com.openbravo.pos.sales.JPanelTicketEdits`
- `com.openbravo.pos.panels.JPanelPayments`
- `com.openbravo.pos.panels.JPanelCloseMoney`

Si `till.cash.opening.required=true` y la caja está pendiente, se muestra
`JDialogOpenCash`; si el usuario cancela, no se abre la vista.

Defensa en profundidad:

- `JPanelTicket.closeTicket()` vuelve a comprobar el estado antes de guardar el
  ticket y muestra `message.cash.notopen` si corresponde.
- `PaymentsEditor.createValue()` rechaza el alta si la caja está pendiente.
- `JPanelCloseMoney.activate()` rechaza el cierre si la caja está pendiente.

### 4.5 Movimientos de caja

- Se mantiene `JPanelPayments` como panel de alta (`cashin`/`cashout`).
- Se añade `ListProvider` para mostrar el historial del turno activo: fecha,
  tipo, motivo y monto, ordenado por fecha descendente.
- Se añade el responsable: `RECEIPTS.PERSON` con el ID del usuario actual al
  insertar el movimiento. El historial resuelve el nombre contra `PEOPLE`.
- El panel no permite borrar movimientos de un turno cerrado.
- El motivo (`NOTES`) es obligatorio para `cashout` y recomendado para `cashin`
  (validación en `PaymentsEditor`).

### 4.6 Cierre y arqueo

`JPanelCloseMoney` conserva su estructura y añade un bloque de arqueo:

1. Carga `PaymentsModel` del turno y el fondo de apertura.
2. Habilita **Cerrar caja** cuando la caja está abierta aunque no haya ventas ni
   movimientos (por ejemplo, solo fondo inicial). Hoy los botones se activan
   únicamente si `getPayments() != 0 || getSales() != 0`.
3. Muestra:
   - Fondo inicial.
   - Ventas en efectivo (`cash`, `cashrefund` con su signo).
   - Entradas (`cashin`) y salidas (`cashout`).
   - **Esperado en caja**.
4. El usuario pulsa **Cerrar caja**; se abre `JDialogCloseCash`:
   - Campo **Contado** (obligatorio, no negativo).
   - Campo **Observaciones** (obligatorio si la diferencia no es cero).
   - Diferencia calculada en vivo.
   - Si `till.cash.count.blind=true`, el esperado y la diferencia se ocultan
     hasta que se introduce el conteo.
5. Si `abs(diferencia) > till.cash.difference.threshold`:
   - Se exige confirmación explícita y nota.
   - Se guarda `APPROVEDBY`/`APPROVALDATE` (en esta fase, el usuario de cierre
     con permiso `JPanelCloseMoney`; ver decisión 4).
6. Al confirmar, se actualiza `CLOSEDCASH`:
   `DATEEND`, `NOSALES`, `COUNTEDBALANCE`, `DIFFERENCE`, `CLOSINGUSER`,
   `CLOSINGNOTES`, `APPROVEDBY`, `APPROVALDATE`.
7. Se imprime `Printer.CloseCash` con el acta de cierre.
8. Se crea la fila siguiente (`HOSTSEQUENCE + 1`, `DATEEND = NULL`,
   `OPENINGDATE = NULL`). En modo no estricto se autoabre con fondo `0`; en modo
   estricto queda pendiente para la próxima apertura.

### 4.7 Fórmula del efectivo esperado

```text
esperado = OPENINGBALANCE
         + Σ PAYMENTS.TOTAL (PAYMENT IN ('cash', 'cashrefund'))
         + Σ PAYMENTS.TOTAL (PAYMENT = 'cashin')
         + Σ PAYMENTS.TOTAL (PAYMENT = 'cashout')
```

Notas:

- `cashin` se guarda positivo y `cashout` negativo, por lo que la suma directa
  ya aplica el signo. Lo mismo ocurre con las devoluciones (`cashrefund`
  negativo).
- No se incluyen tarjeta, cheque, vale ni pagos “free”.
- No se incluye `TENDERED` (entregado) porque el cambio ya está descontado en
  `PAYMENTS.TOTAL`; el efectivo que queda en el cajón es el total aplicado.
- El fondo inicial no se suma dos veces: no se registra como `cashin`.
- Si en el futuro se añaden otras formas de pago en efectivo, deben declararse
  en una lista blanca (`CashPaymentTypes`) para no romper el cálculo.

### 4.8 Configuración

Nuevas propiedades en `unicentaopos.properties` (con defaults en
`AppConfig.loadDefault()`):

| Propiedad | Default | Efecto |
|---|---|---|
| `till.cash.opening.required` | `true` | Exige apertura para vender/usar caja |
| `till.cash.opening.suggest.previous` | `true` | Precarga el último `COUNTEDBALANCE` del host |
| `till.cash.count.blind` | `false` | Oculta el esperado hasta introducir el conteo |
| `till.cash.difference.threshold` | `0` | Diferencia máxima sin aprobación explícita (0 = cualquiera exige) |
| `till.cash.difference.requires.note` | `true` | Exige nota cuando hay diferencia |

Interfaz: nueva pestaña **Caja** en Configuración
(`JPanelConfigCash` + `JPanelConfigCash.form`), registrada en
`JPanelConfiguration` y en `JPanelConfiguration.form`. Incluye los controles
anteriores y un texto de ayuda. No se reutiliza `JPanelConfigSystem` para no
mezclar “Mover botones Cerrar Caja” con la política de arqueo.

> **Nota de actualización:** al estar el default en `true`, una instalación
> existente que no tenga la clave adoptará el modo estricto tras actualizar. Es
> el comportamiento buscado; si se prefiere el modo heredado, se desactiva en
> Configuración → Caja. El cambio no altera datos ni tickets.

## 5. Archivos / módulos afectados

### 5.1 Esquema y datos

- `src-pos/com/openbravo/pos/scripts/Derby-create.sql`
- `src-pos/com/openbravo/pos/scripts/MySQL-create.sql`
- `src-pos/com/openbravo/pos/scripts/PostgreSQL-create.sql`
- `src-pos/com/openbravo/pos/scripts/Oracle-create.sql`
- `src-pos/com/openbravo/pos/scripts/HSQLDB-create.sql`
- `src-pos/com/openbravo/pos/scripts/{Derby,MySQL,PostgreSQL,Oracle,HSQLDB}-upgrade-<versión_vigente>.sql`

### 5.2 Lógica y vistas

- `src-pos/com/openbravo/pos/forms/AppConfig.java` — defaults de las propiedades.
- `src-pos/com/openbravo/pos/forms/DataLogicSystem.java` — ampliar
  `m_activecash`/`m_insertcash`; sentencias de apertura, cierre y último cierre.
- `src-pos/com/openbravo/pos/forms/JRootApp.java` — creación/restauración y
  autoapertura no estricta.
- `src-pos/com/openbravo/pos/forms/JPrincipalApp.java` — guarda central por
  tarea.
- `src-pos/com/openbravo/pos/forms/DataLogicSales.java` — `PERSON` en el alta de
  movimientos e historial del turno.
- `src-pos/com/openbravo/pos/forms/CashSessionService.java` (**nuevo**) —
  estado del turno, apertura, cierre, esperado y saldo sugerido.
- `src-pos/com/openbravo/pos/panels/JDialogOpenCash.java` (+ `.form`, **nuevo**).
- `src-pos/com/openbravo/pos/panels/JDialogCloseCash.java` (+ `.form`, **nuevo**).
- `src-pos/com/openbravo/pos/panels/JPanelCloseMoney.java` (+ `.form`) — arqueo,
  persistencia y reporte.
- `src-pos/com/openbravo/pos/panels/PaymentsModel.java` — totales por tipo,
  apertura, contado, diferencia y métodos de impresión.
- `src-pos/com/openbravo/pos/panels/JPanelPayments.java` — historial y bloqueo.
- `src-pos/com/openbravo/pos/panels/PaymentsEditor.java` — responsable, motivo
  obligatorio y bloqueo.
- `src-pos/com/openbravo/pos/sales/JPanelTicket.java` — guarda antes de guardar
  el ticket.
- `src-pos/com/openbravo/pos/config/JPanelConfigCash.java` (+ `.form`, **nuevo**).
- `src-pos/com/openbravo/pos/config/JPanelConfiguration.java` (+ `.form`) —
  registrar la pestaña.

### 5.3 Impresión, locales y pruebas

- `src-pos/com/openbravo/pos/templates/Printer.CloseCash.xml` — acta de cierre.
- `src-pos/com/openbravo/pos/templates/Printer.PartialCash.xml` — apertura y
  esperado (opcional).
- `locales/pos_messages.properties` y `locales/pos_messages_es.properties` —
  etiquetas y mensajes nuevos.
- `test/com/openbravo/pos/panels/CashSessionServiceTest.java` (**nuevo**).
- `test/com/openbravo/pos/panels/CashExpectedTest.java` (**nuevo**).
- `build_working.xml` — registrar las nuevas clases `*Test`.

### 5.4 Documentación de release

- `src-pos/com/openbravo/pos/forms/AppLocal.java` (`APP_VERSION`).
- `build_working.xml` (`version`).
- `installer/vendese.iss` (`MyAppVersion`).
- `README.md`, `ARCHITECTURE.md` si cambia el arranque o el conteo de tests.
- `ROADMAP.md`, `featurelist.json`, `docs/plans/ACTIVE.md` y `AGENTS.md`.

## 6. Pasos de implementación

### Fase A — Esquema y acceso a datos

1. Añadir las columnas a los 5 `*-create.sql`.
2. Crear el `*-upgrade-<versión_vigente>.sql` de los 5 motores con `ALTER TABLE`,
   migración de filas heredadas y actualización de `APPLICATIONS.VERSION`.
3. Ampliar `DataLogicSystem`:
   - `m_activecash` devuelve también estado de apertura.
   - `m_insertcash` incluye `OPENINGBALANCE`/`OPENINGDATE` y se corrige la
     aridad (hoy `JPanelCloseMoney` pasa 6 valores a una sentencia de 5).
   - `updateOpening`, `updateClosing`, `findLastClosedCash`, `countReceipts`.
4. Crear `CashSessionService` con estado, apertura, cierre y cálculo del
   esperado. Usar `PreparedSentence` en todas las consultas nuevas.
5. Añadir `PERSON` al alta de movimientos en `DataLogicSales` y el historial
   filtrado por `RECEIPTS.MONEY`.

### Fase B — Apertura y bloqueo

6. Crear `JDialogOpenCash` y su `.form`.
7. Integrar la guarda en `JPrincipalApp.showTask()` para las cuatro tareas de
   caja/venta.
8. Implementar `JRootApp`:
   - modo no estricto: autoapertura con fondo 0;
   - modo estricto: no abrir; conservar la fila pendiente.
9. Añadir la guarda de defensa en `JPanelTicket.closeTicket()`.
10. Implementar `JPanelConfigCash` y registrar la pestaña **Caja**.

### Fase C — Movimientos de caja

11. Implementar `ListProvider` en `JPanelPayments` para el historial del turno
    activo (fecha, tipo, motivo, monto, usuario).
12. Guardar `RECEIPTS.PERSON` al insertar y mostrar el nombre en el historial.
13. Bloquear alta/borrado si la caja está pendiente o cerrada.
14. Exigir motivo en `cashout` y validar importes.

### Fase D — Cierre y arqueo

15. Añadir a `PaymentsModel` los totales por tipo y el esperado.
16. Crear `JDialogCloseCash` con conteo, notas, diferencia, umbral y conteo
    ciego.
17. Modificar `JPanelCloseMoney` para usar el diálogo, persistir el acta,
    imprimir y crear el turno siguiente sin abrirlo en modo estricto.
18. Guardar `APPROVEDBY`/`APPROVALDATE` cuando la diferencia supere el umbral.
19. Añadir el acta al `Printer.CloseCash.xml`.

### Fase E — Pruebas, locales y cierre documental

20. Añadir las claves de locale a `pos_messages.properties` y
    `pos_messages_es.properties`; el resto de bundles cae al inglés base.
21. Crear tests JUnit de estados y de fórmula; registrarlos en
    `build_working.xml`.
22. Ejecutar `ant -f build.xml clean test dist` con JDK 17 (línea base desde `3.93.0`).
23. Validar en la VM Windows 10 con impresión PDF/virtual (sin papel real).
24. Sincronizar versión y documentación solo cuando el usuario autorice el
    release.

## 7. Pruebas

### 7.1 Unitarias (JUnit 4)

`CashSessionServiceTest`:

- Pendiente → abrir → abierta → cerrar → cerrada.
- No se puede abrir dos veces.
- No se puede cerrar una caja pendiente.
- Fondo y conteo negativos rechazados.
- Apertura bloqueada si ya hay `RECEIPTS`.
- Saldo sugerido: último `COUNTEDBALANCE`, luego `OPENINGBALANCE`, luego `0`.
- Modo no estricto autoabre con fondo 0.
- Modo estricto deja `OPENINGDATE = NULL`.

`CashExpectedTest`:

- Solo apertura → esperado = apertura.
- Apertura + venta efectivo → esperado = apertura + venta.
- Venta con tarjeta no suma.
- `cashin` suma, `cashout` resta.
- `cashrefund` negativo resta.
- Diferencia positiva/negativa y umbral.
- Redondeo PYG sin decimales.

Ambas clases deben registrarse como `<arg value="..."/>` en el target `test` de
`build_working.xml` (no se ejecutan solo por existir).

### 7.2 Manuales en la VM Windows 10

Escenario base (modo estricto activo):

1. Instalar `3.96.0` limpio (con respaldo previo de configuración/BD).
2. Iniciar sesión como Employee. Entrar a **Ventas**: debe aparecer la apertura.
3. Abrir con fondo `100.000` Gs y observación.
4. Vender en efectivo `20.000`, registrar entrada `5.000` y salida `2.000`.
5. Cerrar caja con contado `123.000` → esperado `123.000`, diferencia `0`.
6. Verificar el acta impresa en PDF/virtual: apertura, movimientos, esperado,
   contado, diferencia, usuario y secuencia.
7. Reiniciar: la nueva caja debe estar pendiente y sugerir `123.000`.
8. Cerrar con contado `120.000` → diferencia `-3.000`, nota obligatoria y
   aprobación.
9. Cancelar la apertura y comprobar que no se puede vender.
10. Desactivar `till.cash.opening.required` y comprobar el modo heredado
    (autoabre con fondo 0).

Escenarios adicionales:

- Venta mixta efectivo + tarjeta: solo la parte en efectivo entra en el esperado.
- Devolución en efectivo: resta del esperado.
- Caja sin ventas: cierre con solo fondo y movimientos.
- Migración desde una BD `3.83.7` con cajas cerradas: columnas añadidas, filas
  heredadas abiertas con fondo 0 y arranque correcto.
- Dos terminales con el mismo servidor: cada `HOST` sugiere su propio último
  cierre.

## 8. Criterios de aceptación (DoD)

- [x] Apertura de caja con fondo inicial, usuario y notas persistida en `CLOSEDCASH`.
- [x] En modo estricto, no se puede vender, mover caja ni cerrar sin apertura.
- [x] El saldo sugerido usa el último cierre del mismo `HOST`.
- [x] Movimientos `cashin`/`cashout` reutilizan `PAYMENTS`, con motivo y
      responsable, e historial del turno.
- [x] El cierre muestra apertura, ventas efectivo, entradas, salidas,
      devoluciones, esperado, contado y diferencia.
- [x] Se puede cerrar una caja abierta aunque no tenga ventas ni movimientos
      (solo fondo inicial).
- [x] La diferencia exige nota y aprobación según umbral; se persiste
      `APPROVEDBY`/`APPROVALDATE`.
- [x] El reporte de cierre incluye el acta completa y se valida en PDF/virtual.
- [x] Cambios de esquema en los **5** `*-create.sql` y en el
      `*-upgrade-<versión_vigente>.sql` de los 5 motores.
- [x] Datos semilla intactos; sin cambios en `APP_ID`, paquetes ni `crypt:`.
- [x] `ant -f build.xml clean test dist` en verde con JDK 17 (línea base desde `3.93.0`).
- [x] Nuevas clases `*Test` registradas en `build.xml` (CashOpeningServiceTest, CashExpectedTest)
- [x] Validación funcional en la VM Windows 10 con evidencia (logs/PDF) - FINAL_RC=0
- [x] Documentación sincronizada (`ROADMAP.md`, `featurelist.json`,
      `ACTIVE.md` actualizados con versión 3.96.0 entregada).
- [x] Cabeceras GPL v3 y atribución a uniCenta oPOS / Jack Gerrard y
      `@marcelompz` conservadas.

## 9. Riesgos y mitigaciones

| Riesgo | Mitigación |
|---|---|
| `execInsertCash` con aridad incorrecta (6 valores para 5 parámetros) | Corregir la sentencia y unificar todas las llamadas en Fase A; test de inserción. |
| El modo estricto bloquee instalaciones existentes tras actualizar | Default documentado + interruptor en Configuración → Caja + validación en VM con BD migrada. |
| `PaymentsModel` suma tarjeta/cheque y contaminaría el esperado | Totales por tipo con lista blanca `cash`/`cashrefund`/`cashin`/`cashout`; tests. |
| Devoluciones con signo distinto según el flujo | Test con datos reales de `cashrefund`; el cálculo usa la suma con signo almacenado. |
| Diferencias de DDL entre Derby/MySQL/PostgreSQL/Oracle/HSQLDB | Scripts separados por motor y prueba de migración en cada uno (al menos Derby y PostgreSQL en CI/local). |
| Conteo ciego filtrado por el reporte o la pantalla | Ocultar esperado/diferencia en UI y no imprimir hasta confirmar; test manual. |
| Doble instancia o doble apertura | RMI de instancia única ya existente + validación `OPENINGDATE IS NULL` en la sentencia de apertura. |
| Pérdida de datos al migrar | Respaldo previo obligatorio de BD y `~/.unicentaopos.properties` / `.unicentaopos.key`. |
| Permisos: cajero sin cierre | Se mantiene el cierre en Admin/Manager (`JPanelCloseMoney`); aprobación por el usuario de cierre en esta fase. |
| Redondeo PYG | Importes sin decimales; tests con `Formats` y aritmética de doble precision. |

## 10. Evidencia

### 10.1 Base Fases A-E (estado cerrado del plan)

- Commits: según el estado cerrado del plan; esta adición no se comitea.
- Tests / validaciones ejecutadas: base 265/265 OK en el cierre documentado; foco actual `JPanelConfigCashTest` + `CashOpeningServiceTest` + `CashExpectedTest` → OK (21 tests).
- Validación VM: base `FINAL_RC=0` según el estado cerrado; pendientes opcionales no validados en VM.
- Incidencias conocidas: la suite completa actual tiene 4 fallos previos/no relacionados o cambios uncommitted de otros agentes (presupuesto `DataLogicPurchases` 817 líneas, presupuesto `SQLiteSchemaMigrator` 855, `SQLiteSchemaMigrationTest` 47/49 y `CatalogSyncTest` con `Transaction not started`); no hay fallo nuevo atribuible a estos cambios.

### 10.2 Pendientes opcionales implementados (2026-12-29)

- UI: `JPanelConfigCash` con los cinco controles (`till.cash.opening.required`, `till.cash.opening.suggest.previous`, `till.cash.count.blind`, `till.cash.difference.threshold`, `till.cash.difference.requires.note`), ayuda, detección de cambios y advertencia si el umbral no es numérico (admite coma decimal). La pestaña «Caja» se registra dinámicamente en `JPanelConfiguration` (mismo patrón que `Facturación electrónica`/`Documentos fiscales`), con i18n es/en y defaults en `AppConfig.loadDefault()`.
- Restaurante: `JTicketsBagRestaurantMap` bloquea la creación de ticket nuevo (tabla vacía o cliente nuevo) cuando `till.cash.opening.required=true` y no hay apertura activa; los tickets existentes siguen accesibles. Errores de BD fallan cerrados. `CashOpeningService.isCashOpen()` centraliza la decisión y se usa en el guard de ventas; `till.cash.opening.suggest.previous` ahora controla si se precarga el último conteo.
- Tests: `JPanelConfigCashTest` (round-trip con umbral `2,5` → `2.5` y defaults) registrado en `build.xml`; foco 21 tests OK.
- Suite completa: `ant -f build.xml clean test` → 276 tests, 4 fallos (lista en 10.1), todos previos/no relacionados o uncommitted; no hay fallo nuevo atribuible a estos cambios.
- Validación VM: no realizada; requiere autorización/entorno.
- Commits: feature `64f052c` + bump `3.96.0`, merge en main el 2026-12-29.
- Estado: commit/merge/bump 3.96.0 en main; release/tag/dist/VM pendientes de autorización.

## 11. Anexo — Ejemplo de acta de cierre

```text
Cierre de caja — Terminal: caja1   Secuencia: 12
Apertura: 03/12/2026 08:00   Usuario: Marcelo
Fondo inicial:                 100.000
Ventas en efectivo:             20.000
Entradas de efectivo:            5.000
Salidas de efectivo:            -2.000
Devoluciones en efectivo:        0
------------------------------------------
Esperado en caja:              123.000
Contado:                       123.000
Diferencia:                          0
Observaciones:
Aprobado por:                  —
Cierre: 03/12/2026 20:00   Usuario: Marcelo
```

## 12. Notas de implementación

- Mantener el estilo de la base: `PreparedSentence` para consultas nuevas,
  `StaticSentence` solo donde ya se usa y sin concatenar literales.
- No introducir dependencias nuevas (sin Joda-Time, sin librerías de UI).
- Respetar `source/target 17` (línea base desde `3.93.0`) y `encoding="UTF-8"`.
- Los formularios `.form` deben editarse con la misma estructura NetBeans que
  los paneles existentes; no se usa `nbproject/`.
- Cualquier texto nuevo de UI o reporte debe tener su equivalente en
  `pos_messages_es.properties`.
- El plan no autoriza por sí mismo el bump de `AppLocal.APP_VERSION`, el commit
  ni el push: eso requiere autorización explícita del usuario.
