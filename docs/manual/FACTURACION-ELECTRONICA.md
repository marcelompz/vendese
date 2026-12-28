# Manual de Usuario — Facturación Electrónica (FacturaSend / SIFEN)

**vendese** v3.94.0 — Paraguay
Motor de base de datos predeterminado: **SQLite**

---

## 1. Introducción

vendese incorpora la generación de Documentos Electrónicos (DE) conforme al
esquema de FacturaSend (SIFEN, Paraguay). El módulo opera de forma
offline-first: la emisión remota nunca bloquea la venta ni la impresión del
ticket. Los documentos se encolan en una tabla de salida (`FE_OUTBOX`) y se
transmiten en segundo plano por un hilo daemon dedicado.

### Flujo general

```
Venta en vendese
  └─ Transacción de venta (RECEIPTS + TICKETS + TICKETLINES + PAYMENTS)
       ├─ Asigna número local FE_NUMBERING
       ├─ Guarda snapshot FE_DOCUMENT (PENDING) + FE_OUTBOX (EMIT)
       └─ El POS continúa: imprime ticket y cierra la venta

Dispatcher (hilo daemon, sesión propia de BD)
  └─ POST /lote/create → CDC / estado / XML / QR
       ├─ Éxito → FE_DOCUMENT actualizado (GENERATED → APPROVED)
       ├─ Error transitorio → reintento con backoff
       └─ Error de validación → ERROR visible para el operador

Sondeo de estado
  └─ GET /de/estado/{cdc} hasta Aprobado / Rechazado / Cancelado

Operador
  └─ Panel "Facturación electrónica": ver, reintentar, XML, KuDE/QR, cancelar, NC
```

### Archivos del módulo fiscal

| Archivo | Responsabilidad |
|---|---|
| `FacturaSendConfig.java` | Configuración del emisor (tenant, establecimiento, punto, API key) |
| `FacturaSendClient.java` | Cliente HTTP para endpoints de FacturaSend |
| `FacturaSendMapper.java` | Mapeo de `TicketInfo` → JSON de documento electrónico |
| `FiscalPayloadValidator.java` | Validación de tickets antes de generar el DE |
| `FiscalNumberingService.java` | Numeración atómica de documentos fiscales |
| `FiscalJson.java` | Constructor de objetos JSON |
| `SifenConstants.java` | Constantes SIFEN (tipos de documento, IVA, moneda, etc.) |
| `SifenLocationCatalog.java` | Catálogo offline de departamentos, distritos y ciudades |
| `FiscalOutboxWriter.java` | Escritor transaccional del outbox (encola dentro de la venta) |
| `FiscalOutboxDispatcher.java` | Dispatcher daemon (envía, sondea, cancela) |

---

## 2. Configuración

### 2.1 Acceso al panel de configuración

Menú: **Configuración → Facturación electrónica** (pestaña en el panel de
configuración, restringida a roles Administrator/Manager).

### 2.2 Campos de configuración

| Campo | Descripción | Ejemplo |
|---|---|---|
| Habilitado | Interruptor maestro del módulo. Desactivado = POS idéntico al actual | `true` / `false` |
| Entorno | `test` (pruebas, permite HTTP) o `prod` (producción, exige HTTPS) | `test` |
| URL base | URL del API de FacturaSend (en prueba ya contiene el path del tenant) | `http://174.138.49.55:85/api/crossnexioneastest_9085` |
| Tenant ID | Identificador del emisor en FacturaSend (también es sal de cifrado) | `80000000` |
| Tenant en path | Si `false`, no agrega `/<tenantId>` a la URL (usar en prueba) | `false` |
| API key | Clave de API, guardada cifrada con `crypt:` | `api_key_...` |
| Modo borrador | `true` genera borrador sin enviar a SIFEN (recomendado en pruebas) | `true` / `false` |
| Establecimiento | Número de establecimiento SIFEN | `1` |
| Punto | Punto de exposición SIFEN | `001` |
| Serie | Serie opcional del documento | (vacío) |
| Poll (seg) | Intervalo de sondeo del dispatcher (default 30) | `30` |
| Max intentos | Máximo de reintentos transitorios antes de DEAD (default 10) | `10` |

### 2.3 Probar conexión

Pulse **"Probar conexión"** para verificar la conectividad con FacturaSend.
El test ejecuta `GET /test` con timeout de 10 s y muestra el resultado.
La prueba corre en un hilo en segundo plano (no bloquea la interfaz).

### 2.4 Datos del cliente (SIFEN)

En la ficha de cliente, complete los campos SIFEN para facturación electrónica:

| Campo | Descripción | Obligatorio |
|---|---|---|
| RUC / Cédula | Identificación tributaria (validación módulo 11) | Sí (B2B) |
| Tipo de contribuyente | Natural (1) o jurídico (2) | Sí |
| Departamento | Código SIFEN del departamento | Sí (B2B) |
| Distrito | Código SIFEN del distrito | Sí (B2B) |
| Ciudad | Código SIFEN de la ciudad | Sí (B2B) |
| Nombre de fantasía | Nombre comercial | No |
| Número de casa | Número de dirección | No |
| País | Código ISO (default PRY) | No |

Para consumidor final (sin RUC), el sistema usa los datos por defecto del emisor.

### 2.5 Datos del producto (SIFEN)

En la ficha de producto, complete:

| Campo | Descripción | Default |
|---|---|---|
| NCM | Código de nomenclatura arancelaria | (vacío) |
| Código de unidad | Unidad de medida SIFEN | 77 (Unidad) |
| Tipo de IVA | 1=gravado, 2=exonerado, 3=exento, 4=gravado parcial | Inferido por tasa |
| Proporción IVA | Porcentaje de IVA aplicable | 100 |

### 2.6 Catálogo de ubicaciones SIFEN

El sistema incluye un catálogo offline de departamentos, distritos y ciudades
de Paraguay. La edición de clientes funciona sin conexión. Opcionalmente se
puede actualizar desde la API de FacturaSend con "Actualizar ubicaciones".

---

## 3. Panel de documentos electrónicos

Menú: **Configuración → Documentos fiscales** (pestaña "Documentos fiscales"
en el panel de configuración).

### 3.1 Campos de la interfaz

| Campo | Descripción |
|---|---|
| ID documento | UUID local del FE_DOCUMENT a operar |
| CDC | Código de control de 44 dígitos del documento |
| Motivo | Motivo de cancelación (obligatorio para cancelar) |

### 3.2 Botones disponibles

| Botón | Acción |
|---|---|
| **Cancelar factura** | Encola la cancelación del documento (operación CANCEL en FE_OUTBOX). Requiere ID y CDC. |
| **Emitir nota de crédito** | Requiere ticket de devolución desde el POS (no disponible directamente en el panel). |

### 3.3 Estados de documento

| Estado | Descripción |
|---|---|
| `PENDING` | Documento encolado, pendiente de envío |
| `PROCESSING` | Trabajo reclamado por el dispatcher |
| `GENERATED` | FacturaSend devolvió CDC; estado SIFEN pendiente |
| `APPROVED` | Aprobado por SIFEN (terminal) |
| `REJECTED` | Rechazado por SIFEN (terminal) |
| `ERROR` | Error de validación local o rechazo definitivo de API |
| `REVIEW` | Resultado incierto (timeout/5xx); requiere revisión manual |
| `CANCEL_PENDING` | Cancelación encolada |
| `CANCELLED` | Cancelación confirmada (terminal) |

### 3.4 Flujo de cancelación

1. Ingrese el **ID documento** y el **CDC** del documento a cancelar.
2. Ingrese el **Motivo** de cancelación.
3. Pulse **"Cancelar factura"**.
4. El sistema encola la operación `CANCEL` en `FE_OUTBOX` (misma sesión de BD).
5. El dispatcher procesa la cancelación: `POST /evento/cancelacion`.
6. Al confirmarse, el documento pasa a estado `CANCELLED`.

### 3.5 Flujo de nota de crédito

1. Se genera desde un ticket de devolución (RECEIPT_REFUND) en el POS.
2. El sistema crea un nuevo `FE_DOCUMENT` con `DOC_TYPE=5` (Nota de crédito).
3. Se vincula al documento original mediante `RELATED_DOCUMENT_ID` y `RELATED_CDC`.
4. El mapper construye el JSON con `tipoDocumento=5`, `documentoAsociado` (CDC, número, fecha del original) y `notaCreditoDebito` con motivo numérico.
5. Se encola en `FE_OUTBOX` con operación `EMIT`.
6. El dispatcher envía y sondea hasta aprobación.

**Requisito:** solo se puede emitir NC contra una factura `APPROVED` o `GENERATED`.

---

## 4. Casos de uso

### Caso de uso 1: Generar un Documento Electrónico desde un ticket de venta

**Precondiciones:**
- FacturaSend habilitado en Configuración
- El cliente tiene datos SIFEN completos (si es contribuyente)
- Los productos tienen NCM y unidad de medida asignados

**Pasos:**

1. Realice una venta normalmente desde el punto de venta.
2. El sistema valida el ticket (`FiscalPayloadValidator`):
   - RUC del cliente válido (algoritmo mod 11)
   - Tasas de IVA permitidas (0%, 5%, 10%)
   - Cuadrado del total (suma de líneas = total del ticket)
3. Si la validación pasa, `FiscalNumberingService` asigna un número de documento
   secuencial desde la tabla `FE_NUMBERING`.
4. `FacturaSendMapper` construye el payload JSON del DE.
5. El JSON se guarda en `FE_DOCUMENT` y `FE_OUTBOX` en la misma transacción que la venta.
6. El ticket se imprime normalmente (sin esperar a SIFEN).

**Resultado esperado:** El documento electrónico se crea con estado `PENDING`
y queda en cola en `FE_OUTBOX`. El dispatcher lo envía en segundo plano.

### Caso de uso 2: Consultar el estado de un documento

**Pasos:**

1. Desde **Configuración → Documentos fiscales**, ingrese el ID y CDC del documento.
2. El dispatcher sondea automáticamente `GET /de/estado/{cdc}` cada 30 s.
3. El estado se actualiza en `FE_DOCUMENT` (GENERATED → APPROVED/REJECTED/CANCELLED).

**Resultado esperado:** El documento refleja el estado informado por SIFEN.

### Caso de uso 3: Cancelar una factura emitida

**Pasos:**

1. Desde **Configuración → Documentos fiscales**, ingrese ID documento, CDC y motivo.
2. Pulse **"Cancelar factura"**.
3. El sistema encola la operación `CANCEL` en `FE_OUTBOX`.
4. El dispatcher envía `POST /evento/cancelacion` a FacturaSend.
5. Al confirmarse, el documento pasa a estado `CANCELLED`.

**Resultado esperado:** El documento se cancela en SIFEN y el estado local se actualiza.

### Caso de uso 4: Emitir nota de crédito

**Pasos:**

1. Realice una devolución (ticket de tipo RECEIPT_REFUND) vinculada a una factura original.
2. El sistema crea un FE_DOCUMENT con tipo 5 (NC) referenciando el CDC original.
3. El mapper construye el JSON con `documentoAsociado` (CDC, número, fecha del original).
4. Se encola en `FE_OUTBOX` con operación `EMIT`.
5. El dispatcher envía y sondea hasta aprobación.

**Resultado esperado:** Se emite una nota de crédito vinculada a la factura original.

### Caso de uso 5: Reintentar envío de documento fallido

**Pasos:**

1. Desde la bandeja de salida, seleccione un documento con estado `ERROR`.
2. Pulse **"Reintentar envío"**.
3. El sistema reenvía el payload JSON desde `FE_OUTBOX` a FacturaSend.

**Resultado esperado:** El documento pasa a estado `ENVIADO` o `APPROVED`.

### Caso de uso 6: Obtener el XML firmado

**Pasos:**

1. Desde el historial, busque un documento `APPROVED`.
2. Pulse **"Descargar XML"**.
3. El sistema llama a `GET /de/xml/{cdc}` y guarda el archivo.

**Resultado esperado:** Se descarga el archivo `.xml` con el documento electrónico
firmado.

### Caso de uso 7: Obtener el KUDE

**Pasos:**

1. Desde un documento `APPROVED`, pulse **"Ver KUDE"**.
2. El sistema llama a `GET /de/kude/{cdc}`.
3. Se muestra el código KUDE del documento.

**Nota:** El endpoint `/de/kude` no está disponible en el entorno de prueba de
FacturaSend. En producción, devuelve el KuDE para imprimir en el comprobante.

---

## 5. Estructura de base de datos (3.94.0)

Se agregaron las siguientes tablas para soporte fiscal:

| Tabla | Descripción |
|---|---|
| `FE_NUMBERING` | Numeración secuencial de documentos por tipo (PK: tenant, establecimiento, punto, doc_type) |
| `FE_DOCUMENT` | Registro de documentos electrónicos (ID, CDC, STATUS, SIFEN_ESTADO, XML, QR, KUDE, etc.) |
| `FE_OUTBOX` | Cola de salida para envío a FacturaSend (operación EMIT o CANCEL) |

Columnas SIFEN agregadas a `CUSTOMERS`:

`SIFEN_DEPT_CODE`, `SIFEN_DIST_CODE`, `SIFEN_CITY_CODE`, `SIFEN_COUNTRY_CODE`,
`SIFEN_FANTASY_NAME`, `SIFEN_TAXPAYER_TYPE`, `SIFEN_DOC_TYPE`,
`SIFEN_DOC_NUMBER`, `SIFEN_ADDRESS_NUMBER`

Columnas SIFEN agregadas a `PRODUCTS`:

`SIFEN_NCM`, `SIFEN_UNIT_CODE`, `SIFEN_IVA_TIPO`, `SIFEN_IVA_PROPORTION`

### Estados de FE_DOCUMENT

`PENDING` → `PROCESSING` → `GENERATED` → `APPROVED` / `REJECTED` / `CANCELLED`
`PENDING` → `ERROR` (validación local fallida)
`GENERATED` → `REVIEW` (resultado ambiguo, requiere revisión manual)

---

## 6. Validación de payload fiscal

Antes de generar el DE, el sistema verifica:

1. **RUC del cliente:** algoritmo de validación módulo 11 para RUC paraguayo.
2. **Tasas de IVA:** solo se permiten 0%, 5% y 10%.
3. **Cuadrado del total:** la suma de las líneas debe coincidir con el total del
   ticket (diferencia menor a 0.01).
4. **Líneas del ticket:** debe haber al menos un producto con cantidad > 0.
5. **Moneda:** solo PYG en fase 1.
6. **Ubicación SIFEN:** completa para B2B (o defaults configurados para B2C).

---

## 7. Numeración de documentos

`FiscalNumberingService` asigna números de documento de forma atómica usando
una sentencia `UPDATE ... WHERE NEXT_NUMBER = ?` con reintentos. Esto garantiza
que no haya duplicados incluso con múltiples puntos de venta concurrentes.

La numeración se almacena en `FE_NUMBERING` con un registro por tipo de
documento (factura=1, nota de crédito=5, nota de débito=6, remisión=7).

---

## 8. Dispatcher (hilo daemon)

El dispatcher corre en un hilo daemon (`vendese-facturasend-outbox`) con su
propia sesión de BD. Se inicia en `JRootApp` solo si `facturasend.enabled=true`.

Ciclo de polling (default 30 s):
1. Reclamar trabajos `PENDING` con `NEXT_ATTEMPT_AT <= now` (lease optimista)
2. Recuperar trabajos `PROCESSING` con lease vencido (EMIT → REVIEW, CANCEL → PENDING)
3. Procesar `EMIT`: `POST /lote/create` → actualizar CDC/estado/XML/QR
4. Procesar `CANCEL`: `POST /evento/cancelacion` → actualizar estado a CANCELLED
5. Sondear estados de documentos `GENERATED` con `NEXT_POLL_AT <= now`

El dispatcher nunca bloquea la venta ni la UI.

---

## 9. Solución de problemas

| Problema | Causa posible | Solución |
|---|---|---|
| Error de validación de RUC | RUC inválido o con formato incorrecto | Verificar que el RUC tenga 8-9 dígitos y pase el módulo 11 |
| Error de cuadrado | Diferencia entre suma de líneas y total | Revisar precios y cantidades de las líneas del ticket |
| Sin número de documento | Tabla `FE_NUMBERING` vacía | Ejecutar el script de upgrade para inicializar la numeración |
| Documento no se envía | Falta configuración de FacturaSend | Completar tenant, establecimiento y punto en Configuración |
| Producto sin NCM | Campo NCM vacío en la ficha del producto | Asignar código NOMCLA al producto |
| Cancelación rechazada | Documento no APROBADO o plazo vencido | Verificar que el documento esté en estado APPROVED/GENERATED |
| NC no se emite | Factura original no APROBADA | Esperar aprobación de SIFEN antes de emitir NC |
| Error BIG-IP (0600) | Infraestructura SIFEN inestable | Reintentar más tarde; el dispatcher reintenta automáticamente |
| KuDE no disponible | Endpoint `/de/kude` no disponible en entorno test | Usar `/de/xml/{cdc}` para obtener el XML del documento |
| Documento en REVIEW | Resultado incierto (timeout/5xx) | Verificar en el portal de FacturaSend y decidir manualmente |

---

## 10. Referencias

- [SIFEN — Sistema de Facturación Electrónica de Paraguay](https://www.set.gov.py/)
- [FacturaSend API Documentation](https://api.facturasend.com/)
- [AGENTS.md — Protocolo operativo de vendese](AGENTS.md)
- [LICENSE.md — GPL v3](LICENSE.md)
- [ROADMAP.md — Hoja de ruta de versiones](ROADMAP.md)

---

*Manual actualizado para v3.94.0 — incluye cancelación y nota de crédito.*
