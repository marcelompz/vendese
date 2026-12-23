# Manual de Usuario — Facturación Electrónica (FacturaSend / SIFEN)

**vendese** v3.87.1 — Paraguay
Motor de base de datos predeterminado: **SQLite**

---

## 1. Introducción

vendese incorpora la generación de Documentos Electrónicos (DE) conforme al
esquema de FacturaSend (SIFEN, Paraguay). El módulo no envía documentos por
red: construye el payload JSON del DE y lo deja listo para ser transmitido
por el cliente mediante el endpoint de FacturaSend.

### Archivos del módulo fiscal

| Archivo | Responsabilidad |
|---|---|
| `FacturaSendConfig.java` | Configuración del emisor (tenant, establecimiento, punto) |
| `FacturaSendClient.java` | Cliente HTTP para endpoints de FacturaSend |
| `FacturaSendMapper.java` | Mapeo de `TicketInfo` → JSON de documento electrónico |
| `FiscalPayloadValidator.java` | Validación de tickets antes de generar el DE |
| `FiscalNumberingService.java` | Numeración atómica de documentos fiscales |
| `FiscalJson.java` | Constructor de objetos JSON |
| `SifenConstants.java` | Constantes SIFEN (tipos de documento, IVA, moneda, etc.) |
| `SifenLocationCatalog.java` | Catálogo de departamentos, distritos y ciudades |

Captura de la estructura de código fuente:

![FacturaSend source files](screenshots/facturasend-FacturaSendMapper.png)

---

## 2. Configuración previa

### 2.1 Motor de base de datos

vendese 3.87.1 utiliza **SQLite** como motor predeterminado. Si migra desde
Derby, los datos se copian automáticamente al primer arranque.

Archivo de configuración (`~/vendese.properties`):

```properties
db.URL=jdbc:sqlite:${user.home}/vendese-database/vendese.db
db.driver=org.sqlite.JDBC
db.driverlib=lib/sqlite-jdbc-3.45.0.0.jar
db.engine=SQLite
```

### 2.2 Configuración de FacturaSend

Desde el menú **Configuración → FacturaSend**, complete los campos:

| Campo | Descripción | Ejemplo |
|---|---|---|
| Tenant ID | Identificador del emisor en FacturaSend | `80000000` |
| Establecimiento | Número de establecimiento SIFEN | `001` |
| Punto | Punto de exposición SIFEN | `001` |
| Serie | Serie opcional del documento | (vacío) |

![Configuración FacturaSend](screenshots/facturasend-FacturaSendConfig.png)

### 2.3 Datos del cliente (SIFEN)

En la ficha de cliente, complete los campos SIFEN obligatorios para facturación
electrónica:

| Campo | Descripción |
|---|---|
| RUC / Cédula | Identificación tributaria |
| Tipo de contribuyente | Natural o jurídico |
| Departamento | Código SIFEN del departamento |
| Distrito | Código SIFEN del distrito |
| Ciudad | Código SIFEN de la ciudad |
| Nombre de fantasía | Nombre comercial |
| Número de casa | Número de dirección |

### 2.4 Datos del producto (SIFEN)

En la ficha de producto, complete:

| Campo | Descripción |
|---|---|
| NCM | Código NOMCLA del producto |
| Código de unidad | Unidad de medida SIFEN |
| Tipo de IVA | 0 = exento, 10 = gravado |
| Proporción IVA | Porcentaje de IVA aplicable |

![Constantes SIFEN](screenshots/facturasend-SifenConstants.png)

---

## 3. Casos de uso

### Caso de uso 1: Generar un Documento Electrónico desde un ticket de venta

**Precondiciones:**
- El punto de venta está configurado con FacturaSend
- El cliente tiene sus datos SIFEN completos (si es contribuyente)
- Los productos tienen NCM y unidad de medida asignados

**Pasos:**

1. Realice una venta normalmente desde el punto de venta.
2. Al finalizar el ticket, seleccione **"Emitir documento electrónico"**.
3. El sistema valida el ticket (`FiscalPayloadValidator`):
   - RUC del cliente válido (algoritmo mod 11)
   - Tasas de IVA permitidas (0%, 5%, 10%)
   - Cuadrado del total (suma de líneas = total del ticket)
4. Si la validación pasa, `FiscalNumberingService` asigna un número de documento
   secuencial desde la tabla `FE_NUMBERING`.
5. `FacturaSendMapper` construye el payload JSON del DE.
6. El JSON se guarda en la tabla `FE_OUTBOX` para posterior envío.

**Resultado esperado:** El documento electrónico se crea con estado `PENDIENTE`
en `FE_DOCUMENT` y queda en cola en `FE_OUTBOX`.

![Flujo de mapeo ticket → DE](screenshots/facturasend-FiscalPayloadValidator.png)

---

### Caso de uso 2: Consultar el estado de un documento enviado

**Pasos:**

1. Desde **Consultas → Documentos Electrónicos**, busque el CDC del documento.
2. El sistema llama a `FacturaSendClient.getDeEstado()` para consultar el estado.
3. Se muestra el estado actual: `ACEPTADO`, `RECHAZADO`, `PENDIENTE`.

**Resultado esperado:** Se muestra el estado del documento ante la SET (Subsecretaría
de Estado de Tributación).

---

### Caso de uso 3: Reintentar envío de documento fallido

**Pasos:**

1. Desde **Documentos Electrónicos → Bandeja de salida**, seleccione un documento
   con estado `ERROR`.
2. Pulse **"Reintentar envío"**.
3. El sistema reenvía el payload JSON desde `FE_OUTBOX` a FacturaSend.

**Resultado esperado:** El documento pasa a estado `ENVIADO` o `ACEPTADO`.

---

### Caso de uso 4: Obtener el XML firmado de un documento aceptado

**Pasos:**

1. Desde **Documentos Electrónicos → Historial**, busque un documento `ACEPTADO`.
2. Pulse **"Descargar XML"**.
3. El sistema llama a `FacturaSendClient.getDeXml()` y guarda el archivo.

**Resultado esperado:** Se descarga el archivo `.xml` con el documento electrónico
firmado por la SET.

---

### Caso de uso 5: Obtener el KUDE (código de identificación)

**Pasos:**

1. Desde un documento `ACEPTADO`, pulse **"Ver KUDE"**.
2. El sistema llama a `FacturaSendClient.getDeKude()`.
3. Se muestra el código KUDE del documento.

**Resultado esperado:** Se muestra el KUDE para imprimir en el comprobante.

---

## 4. Estructura de base de datos (3.87.1)

Se agregaron las siguientes tablas para soporte fiscal:

| Tabla | Descripción |
|---|---|
| `FE_NUMBERING` | Numeración secuencial de documentos por tipo |
| `FE_DOCUMENT` | Registro de documentos electrónicos generados |
| `FE_OUTBOX` | Cola de salida para envío a FacturaSend |

Columnas SIFEN agregadas a `CUSTOMERS` y `PRODUCTS`:

**CUSTOMERS:** `SIFEN_DEPT_CODE`, `SIFEN_DIST_CODE`, `SIFEN_CITY_CODE`,
`SIFEN_COUNTRY_CODE`, `SIFEN_FANTASY_NAME`, `SIFEN_TAXPAYER_TYPE`,
`SIFEN_DOC_TYPE`, `SIFEN_DOC_NUMBER`, `SIFEN_ADDRESS_NUMBER`

**PRODUCTS:** `SIFEN_NCM`, `SIFEN_UNIT_CODE`, `SIFEN_IVA_TIPO`,
`SIFEN_IVA_PROPORTION`

![Directorio de distribución](screenshots/dist-directory.png)

---

## 5. Validación de payload fiscal

Antes de generar el DE, el sistema verifica:

1. **RUC del cliente:** algoritmo de validación módulo 11 para RUC paraguayo.
2. **Tasas de IVA:** solo se permiten 0%, 5% y 10%.
3. **Cuadrado del total:** la suma de las líneas debe coincidir con el total del
   ticket (diferencia menor a 0.01).
4. **Líneas del ticket:** debe haber al menos un producto con cantidad > 0.

![Validador de payload fiscal](screenshots/facturasend-FiscalPayloadValidator.png)

---

## 6. Numeración de documentos

`FiscalNumberingService` asigna números de documento de forma atómica usando
una sentencia `UPDATE ... WHERE NEXT_NUMBER = ?` con reintentos. Esto garantiza
que no haya duplicados incluso con múltiples puntos de venta concurrentes.

La numeración se almacena en la tabla `FE_NUMBERING` con un registro por tipo
de documento (factura, nota de crédito, etc.).

![Servicio de numeración](screenshots/facturasend-FiscalNumberingService.png)

---

## 7. Solución de problemas

| Problema | Causa posible | Solución |
|---|---|---|
| Error de validación de RUC | RUC inválido o con formato incorrecto | Verificar que el RUC tenga 8-9 dígitos y pase el módulo 11 |
| Error de cuadrado | Diferencia entre suma de líneas y total | Revisar precios y cantidades de las líneas del ticket |
| Sin número de documento | Tabla `FE_NUMBERING` vacía | Ejecutar el script de upgrade 3.87.1 para inicializar la numeración |
| Documento no se envía | Falta configuración de FacturaSend | Completar tenant, establecimiento y punto en Configuración |
| Producto sin NCM | Campo NCM vacío en la ficha del producto | Asignar código NOMCLA al producto |

---

## 8. Capturas de pantalla

### Vista previa de la aplicación (JNLP)

![Página de preview](screenshots/preview-page.png)

### Directorio de distribución

![Distribución](screenshots/dist-directory.png)

### Código fuente del módulo fiscal

![FacturaSend Mapper](screenshots/facturasend-FacturaSendMapper.png)
![FacturaSend Config](screenshots/facturasend-FacturaSendConfig.png)
![Validador Fiscal](screenshots/facturasend-FiscalPayloadValidator.png)
![Servicio de Numeración](screenshots/facturasend-FiscalNumberingService.png)
![Constantes SIFEN](screenshots/facturasend-SifenConstants.png)

---

## 9. Referencias

- [SIFEN — Sistema de Facturación Electrónica de Paraguay](https://www.set.gov.py/)
- [FacturaSend API Documentation](https://api.facturasend.com/)
- [AGENTS.md — Protocolo operativo de vendese](AGENTS.md)
- [LICENSE.md — GPL v3](LICENSE.md)

---

*Manual generado automáticamente con capturas de pantalla via Playwright/Chrome Headless.*
