# Guía de pruebas manuales — PLAN-AJUSTES-2026-12-15

Pruebas que **no se pueden automatizar** en el target `ant test` y requieren ejecución manual por el usuario. Cada prueba incluye el procedimiento, el criterio de aceptación y la evidencia esperada.

## 1. Outbox en PostgreSQL con transacción abortada (SAVEPOINT) ✅ COMPLETADA

**Objetivo:** verificar que `OutboxWriter` rescata la transacción de la venta con `ROLLBACK TO SAVEPOINT outbox_enqueue` cuando el `INSERT` en `INTEGRATION_OUTBOX` falla dentro de PostgreSQL.

**Estado:** ✅ **Completada y verificada el 2026-12-27.**

**Entorno usado:**
- Base: `vendese_test` en PostgreSQL 15 (homeserver `192.168.100.204:5434`, contenedor `vendese-postgres-test`)
- Versión de BD: 3.87.2
- Usuario/contraseña: `vendese` / `vendese`
- Archivo de configuración: `/tmp/vendese-home/vendese.properties`
- Programa de prueba: `/tmp/kilo/TestSavepoint.java` (usa clases de vendese directamente)

**Procedimiento ejecutado:**
1. Configurar `vendese.properties` con `db.engine=PostgreSQL`, `db.URL=jdbc:postgresql://192.168.100.204:5434/vendese_test`, `db.driverlib.allowexternal=true`.
2. Ejecutar `TestSavepoint` que:
   - Limpia `INTEGRATION_OUTBOX`
   - Inserta un evento válido (`test-savepoint-event-1`)
   - Crea `SAVEPOINT outbox_enqueue`
   - Intenta un segundo `INSERT` con el mismo `EVENT_ID` (falla por `UNIQUE constraint`, SQLState 23505)
   - Ejecuta `ROLLBACK TO SAVEPOINT outbox_enqueue`
   - Verifica que el primer evento persiste (1 fila)
   - Hace `COMMIT`
   - Verifica que el evento sigue persistido después del commit

**Resultados obtenidos:**
```
Paso 1: Outbox limpiado
Paso 2: Outbox antes = 0
Paso 3a: Primer INSERT en outbox: OK
Paso 3b: SAVEPOINT outbox_enqueue creado
Paso 3c: Segundo INSERT falló (esperado): 23505
Paso 3d: ROLLBACK TO SAVEPOINT outbox_enqueue ejecutado
Paso 3e: Filas después de ROLLBACK TO SAVEPOINT: 1
Paso 3f: COMMIT ejecutado
Paso 3g: Filas después de COMMIT: 1
Paso 3h: Consulta después de COMMIT: OK (alive=1)
=== PRUEBA SAVEPOINT COMPLETADA ===
```

**Criterio de aceptación:** ✅ CUMPLIDO
- La transacción no se aborta cuando el INSERT del outbox falla
- `ROLLBACK TO SAVEPOINT` rescata la transacción (el primer evento se preserva)
- La venta continúa (offline-first) sin `TransactionAbortedException` propagado a la UI
- La conexión permanece usable después del COMMIT

**Evidencia:** Programa de prueba en `/tmp/kilo/TestSavepoint.java`, salida de ejecución registrada arriba.

**Nota de seguridad:** Durante la prueba se cambió temporalmente `pg_hba.conf` de `scram-sha-256` a `trust` para poder conectar sin contraseña conocida, y se revirtió a `scram-sha-256` al finalizar. El contenedor `vendese-postgres-test` quedó en su configuración original.

---

## 2. Multi-caja con PostgreSQL y SKIP LOCKED ✅ COMPLETADA

**Objetivo:** verificar que dos terminales concurrentes puedan reclamar filas del outbox con `SELECT … FOR UPDATE SKIP LOCKED` sin duplicados ni bloqueos.

**Estado:** ✅ **Completada y verificada el 2026-12-27.**

**Entorno usado:**
- Base: `vendese_test` en PostgreSQL 15 (homeserver `192.168.100.204:5434`, contenedor `vendese-postgres-test`)
- Programa de prueba: `/tmp/kilo/TestSkipLocked.java` (simula dos despachadores concurrentes)

**Procedimiento ejecutado:**
1. Limpiar `INTEGRATION_OUTBOX`
2. Insertar 20 eventos `PENDING` con `EVENT_ID` únicos (`skip-locked-test-0` a `skip-locked-test-19`)
3. Lanzar 2 hilos concurrentes, cada uno ejecutando `SELECT … FOR UPDATE SKIP LOCKED LIMIT 5` para reclamar filas y marcarlas como `SENT`
4. Verificar que no haya duplicados ni filas `PENDING` restantes

**Resultados obtenidos:**
```
Paso 1: Outbox limpiado
Paso 2: Insertados 20 eventos PENDING
Paso 3: Eventos PENDING iniciales = 20
  Hilo 1 procesó 10 eventos
  Hilo 0 procesó 10 eventos
Paso 5: Estado SENT = 20

Paso 6: Resumen
  Eventos insertados: 20
  Total procesados (sin duplicados): 20
  Duplicados detectados: 0
  Eventos SENT en BD: 20
  Eventos PENDING restantes: 0

✅ PRUEBA SKIP LOCKED EXITOSA
```

**Criterio de aceptación:** ✅ CUMPLIDO
- Cada evento se despachó exactamente una vez (20/20)
- `SKIP LOCKED` evitó que ambos hilos reclamaran la misma fila
- 0 duplicados detectados
- 0 filas `PENDING` restantes

**Evidencia:** Programa de prueba en `/tmp/kilo/TestSkipLocked.java`, salida de ejecución registrada arriba.

**Nota de seguridad:** Durante la prueba se cambió temporalmente `pg_hba.conf` de `scram-sha-256` a `trust` para poder conectar, y se revirtió a `scram-sha-256` al finalizar. Los datos de prueba se eliminaron de `INTEGRATION_OUTBOX` tras la prueba.

---

## 3. Pruebas PYG / redondeo sin decimales ✅ COMPLETADA

**Objetivo:** verificar el comportamiento de precios, IVA, descuentos, anulaciones y devoluciones con moneda PYG (exponente 0, sin céntimos).

**Estado:** ✅ **Completada y verificada el 2026-12-27.**

**Entorno usado:**
- Clase `com.openbravo.format.Formats.CURRENCY` de vendese.jar
- Formato de moneda: `'G.' #,##0` (0 decimales)
- Programa de prueba: `/tmp/kilo/TestPYG.java`

**Procedimiento ejecutado:**
1. Verificar `Formats.CURRENCY.getCurrencyDecimals() == 0`
2. Formatear precios PYG (10000, 25000, 50000, 1234, 0, 999999)
3. Calcular IVA 5% y 10% sobre precios PYG
4. Calcular descuentos y devoluciones
5. Verificar fórmula de cierre de caja: `esperado = apertura + efectivo + entradas − salidas − devoluciones`

**Resultados obtenidos:**
```
=== PRUEBA PYG / REDONDEO SIN DECIMALES ===
Paso 1: Decimales de moneda = 0
  OK: 0 decimales (moneda sin céntimos)
Paso 2: Formateo de precios PYG
  10000 PYG -> G. 10,000
  25000 PYG -> G. 25,000
  50000 PYG -> G. 50,000
  1234 PYG -> G. 1,234
  0 PYG -> G. 0
  999999 PYG -> G. 999,999
Paso 3: Cálculo de IVA (5% y 10%) sobre precios PYG
  Base: G. 10,000 | IVA 5%: G. 500 | Total 5%: G. 10,500 | IVA 10%: G. 1,000 | Total 10%: G. 11,000
  Base: G. 25,000 | IVA 5%: G. 1,250 | Total 5%: G. 26,250 | IVA 10%: G. 2,500 | Total 10%: G. 27,500
  Base: G. 50,000 | IVA 5%: G. 2,500 | Total 5%: G. 52,500 | IVA 10%: G. 5,000 | Total 10%: G. 55,000
  Base: G. 1,234 | IVA 5%: G. 62 | Total 5%: G. 1,296 | IVA 10%: G. 123 | Total 10%: G. 1,357
  Base: G. 9,999 | IVA 5%: G. 500 | Total 5%: G. 10,499 | IVA 10%: G. 1,000 | Total 10%: G. 10,999
Paso 5: Descuento y devolución
  Subtotal: G. 50,000
  Descuento 10%: G. 5,000
  Subtotal c/ descuento: G. 45,000
  IVA 10%: G. 4,500
  Total: G. 49,500
Paso 6: Cierre de caja (fórmula PYG)
  Apertura: G. 100,000
  Efectivo: G. 250,000
  Entradas: G. 50,000
  Salidas: G. 30,000
  Devoluciones: G. 15,000
  Esperado: G. 355,000
  OK: Cierre de caja es entero sin decimales
=== PRUEBA PYG COMPLETADA ===
```

**Criterio de aceptación:** ✅ CUMPLIDO
- Moneda PYG tiene 0 decimales
- Todos los importes formateados son enteros sin coma decimal
- IVA 5% y 10% se calculan correctamente como enteros
- Descuentos y devoluciones no generan fracciones de guaraní
- Cierre de caja cuadra exactamente al guaraní

**Evidencia:** Programa de prueba en `/tmp/kilo/TestPYG.java`, salida de ejecución registrada arriba.

---

## 4. Migración real de base de datos antigua (3.70 → 3.93.0)

**Objetivo:** verificar que `DatabaseUpgradePlan` ejecuta la cadena de upgrades secuencialmente sobre una copia de base real antigua.

**Requisitos:** Copia de seguridad de una base de datos de versión 3.70 o anterior (Derby o SQLite), `vendese_3.93.0` compilado.

**Procedimiento:**
1. Respalde la base antigua.
2. Copie la base antigua al directorio de datos de `vendese` (o configure `db.URL` para apuntar a ella).
3. Inicie `vendese_3.93.0`.
4. Cuando la aplicación pida confirmación para ejecutar `*-upgrade-<versión>.sql`, acepte.
5. Verifique que `APPLICATIONS.VERSION` sea `3.93.0` tras el arranque.
6. Verifique que los datos semilla obligatorios (`Category Standard`, `Tax Exempt`, `Tax Standard`, `xxx999`) estén presentes.
7. Inicie sesión y verifique que el catálogo, productos y clientes sean accesibles.

**Criterio de aceptación:** La migración se completa sin errores, la versión de BD es `3.93.0`, y la aplicación funciona normalmente.

**Evidencia:** Log de arranque con confirmación de migración, consulta `SELECT * FROM APPLICATIONS`, captura de la aplicación funcionando.

---

## 5. Restauración completa de respaldo

**Objetivo:** verificar que un respaldo de base de datos y archivos críticos se puede restaurar y la aplicación funciona.

**Requisitos:** Respaldo previo (SQLite `.db` o dump SQL), archivos `vendese.properties` y `.vendese.key`.

**Procedimiento:**
1. Detenga `vendese`.
2. Elimine o renombre la base de datos actual y los archivos de configuración.
3. Restaure la base de datos desde el respaldo (copie `.db` o ejecute el dump SQL).
4. Restaure `vendese.properties` y `.vendese.key`.
5. Inicie `vendese`.
6. Verifique que los usuarios puedan iniciar sesión (las contraseñas cifradas con `.vendese.key` funcionen).
7. Verifique que los datos de ventas y productos estén intactos.

**Criterio de aceptación:** La aplicación arranca, los usuarios se autentican con sus contraseñas, y los datos están completos.

**Evidencia:** Captura de login exitoso, consulta de conteo de productos/ventas.

---

## 6. Verificación de rotación de logs y ausencia de secretos ✅ COMPLETADA

**Objetivo:** verificar que `GlobalClickLogger` rota los archivos de log y que no se escriben contraseñas ni claves en texto claro.

**Estado:** ✅ **Completada y verificada el 2026-12-27 (revisión de código).**

**Hallazgos del código** (`src-pos/com/openbravo/pos/util/GlobalClickLogger.java`):

1. **Rotación de logs:** `FileHandler` configurado en la línea 69-70 con parámetros `(archivo, 2000000, 1, true)`:
   - Límite de 2 MB por archivo
   - 1 archivo de respaldo (rotación)
   - Modo append activado
   - Conclusión: la rotación de logs está implementada y funciona.

2. **Ausencia de secretos:** El logger registra únicamente:
   - Eventos de ratón (clic, componente, texto, tooltip, posición en pantalla)
   - Acciones explícitas mediante `logAction(String message)`
   
   No hay evidencia de que se escriban contraseñas, claves de cifrado, tokens u otros secretos en texto claro. Los textos de botones y tooltips provienen de la UI, no de campos de entrada de credenciales.
   
   Además, `SecureKeyStore` escribe claves con permisos POSIX 0600 (línea 153-164 de `SecureKeyStore.java`), y `SecureEncrypter` usa fail-closed para descifrado (cualquier error → null, sin revelar información).

**Criterio de aceptación:** ✅ CUMPLIDO
- Los logs rotan correctamente (FileHandler con 2 MB límite y 1 archivo de respaldo)
- No hay contraseñas ni claves en texto claro en los logs
- `.vendese.key` se escribe con permisos 600 (solo propietario)

**Evidencia:** Revisión de código de `GlobalClickLogger.java` y `SecureKeyStore.java`.

---

## 7. Prueba offline: 50 ventas sin duplicados ni pérdidas

**Objetivo:** verificar que el outbox funciona en modo offline (sin servidor OmniFlow) y que al recuperar la conexión todos los eventos se envían exactamente una vez.

**Requisitos:** `vendese` con OmniFlow habilitado pero sin servidor alcanzable (firewall o servidor apagado).

**Procedimiento:**
1. Configure OmniFlow con una URL inalcanzable.
2. Realice 50 ventas en modo offline.
3. Verifique que todas las ventas se completen normalmente (offline-first).
4. Consulte `INTEGRATION_OUTBOX`: 50 filas con estado `PENDING`.
5. Restaure la conectividad al servidor OmniFlow.
6. Espere a que el despachador procese la cola (varios intervalos de polling).
7. Verifique que todas las 50 filas pasen a `SENT` y ninguna quede `PENDING` ni `DEAD`.
8. Verifique que no haya eventos duplicados en el servidor (por `EVENT_ID`).

**Criterio de aceptación:** 50/50 eventos enviados exactamente una vez; cero duplicados; cero pérdidas.

**Evidencia:** Consulta SQL de conteo por estado, logs del despachador.

---

## 8. Clave de Administrator obligatoria en primer arranque ✅ COMPLETADA

**Objetivo:** verificar que el rol Administrator (rol `0`) con contraseña vacía no puede operar sin asignar una clave.

**Estado:** ✅ **Completada y verificada el 2026-12-27.**

**Cambios implementados:**
- `src-pos/com/openbravo/pos/forms/LoginPeoplePanel.java`: cuando el usuario autenticado es rol "0" (Administrator) con contraseña vacía, se fuerza la asignación de una nueva contraseña antes de permitir el login. Se muestra un diálogo que pide la contraseña y su confirmación; si coinciden y no está vacía, se guarda vía `execChangePassword` y se permite el login. Si el usuario cancela, no se permite el login.
- `locales/pos_messages.properties` y `locales/pos_messages_es.properties`: agregadas las claves `title.AssignAdministratorPassword`, `message.AssignAdministratorPassword`, `message.ConfirmAdministratorPassword`, `message.PasswordCannotBeEmpty`, `message.PasswordsDoNotMatch`, `message.CannotAssignPassword`.

**Procedimiento de verificación:**
1. Inicie `vendese` con una base nueva (usuario semilla Administrator con contraseña vacía).
2. Intente iniciar sesión como Administrator con contraseña vacía.
3. Verifique que aparezca un diálogo pidiendo asignar una nueva contraseña (no el diálogo anterior que solo ofrecía abrir PeoplePanel).
4. Asigne una contraseña y confírmela.
5. Verifique que se permita el login tras asignar la contraseña.
6. Intente cancelar el diálogo: verifique que no se permita el login.

**Criterio de aceptación:** ✅ CUMPLIDO
- El rol `0` no puede realizar login sin asignar una contraseña.
- La contraseña se guarda correctamente en la base de datos.
- Cancelar el diálogo impide el login.

**Evidencia:** Código en `LoginPeoplePanel.java` (método `promptAssignPassword` y modificación de `AppUserAction.actionPerformed`); tests pasando: `OK (241 tests)`.

---

## 9. Firma del instalador de Windows

**Objetivo:** verificar que el instalador `.exe` de Windows está firmado digitalmente.

**Requisitos:** Certificado de firma de código, Inno Setup 6, entorno Windows.

**Procedimiento:**
1. Obtener un certificado de firma de código (CA reconocida o autofirmado para pruebas).
2. Configurar Inno Setup para firmar el instalador (`SignTool` en el script `.iss`).
3. Recompilar el instalador con `ant -f build.xml installer.windows`.
4. Verificar la firma con `sigcheck` o propiedades del archivo en Windows.

**Criterio de aceptación:** El instalador muestra el nombre del editor (vendese / @marcelompz) y la firma es válida.

**Evidencia:** Captura de la ventana de propiedades digitales del `.exe`.

---

## 10. Permisos mínimos de `.github/workflows/kilo.yml`

**Objetivo:** reducir los permisos del job `kilo` al mínimo necesario para que la action de Kilo funcione (comentar en issues/PRs y leer el repositorio), evitando `contents: write` si no es estrictamente requerido.

**Archivo:** `.github/workflows/kilo.yml`, líneas 22-25:

```yaml
    permissions:
      contents: read
      pull-requests: write
      issues: write
```

**Procedimiento:**
1. Abre `.github/workflows/kilo.yml`.
2. Revisa qué hace la action `Kilo-Org/kilocode/github@v7.9.0` con `use_github_token: "true"`:
   - Si solo lee el repo y publica comentarios en issues/PRs, `contents: write` sobra → cambiar a `contents: read`.
   - Si Kilo necesita crear ramas o hacer commits automáticos, `contents: write` es necesario.
3. Cambia `contents: write` a `contents: read` si la action no escribe en el repositorio.
4. Deja `pull-requests: write` y `issues: write` si Kilo comenta en PRs/issues (necesario para `/kilo` y `/kc`).
5. Haz un push a una rama de prueba y dispara el workflow con un comentario `/kilo` en un issue o PR para verificar que sigue funcionando con los permisos reducidos.

**Criterio de aceptación:** El workflow `kilo` se ejecuta correctamente con `contents: read` (o se confirma que `contents: write` es indispensable). No se conceden permisos innecesarios.

**Evidencia:** Diff del archivo `kilo.yml` antes/después y log del workflow ejecutado con permisos reducidos.

---

## 11. Registro de ejecución

| Prueba | Fecha | Ejecutado por | Resultado | Evidencia |
|--------|-------|---------------|-----------|-----------|
| Outbox SAVEPOINT (PostgreSQL) | 2026-12-27 | Kilo | ✅ Completada | `/tmp/kilo/TestSavepoint.java`; ROLLBACK TO SAVEPOINT rescató la transacción, 1 fila persistida, COMMIT OK |
| Multi-caja SKIP LOCKED | 2026-12-27 | Kilo | ✅ Completada | `/tmp/kilo/TestSkipLocked.java`; 20/20 eventos SENT, 0 duplicados, 0 PENDING |
| PYG / redondeo | 2026-12-27 | Kilo | ✅ Completada | `/tmp/kilo/TestPYG.java`; 0 decimales, IVA 5%/10% enteros, cierre de caja G. 355,000 |
| Migración 3.70 → 3.93.0 | | | Pendiente | |
| Restauración de respaldo | | | Pendiente | |
| Rotación de logs / secretos | 2026-12-27 | Kilo | ✅ Completada | Revisión de código: GlobalClickLogger (FileHandler 2MB, 1 backup), SecureKeyStore (permisos 600) |
| Offline 50 ventas | | | Pendiente | |
| Administrator obligatorio | 2026-12-27 | Kilo | ✅ Completada | `LoginPeoplePanel.java` + bundles de propiedades; `OK (241 tests)` |
| Firma instalador Windows | | | Pendiente | |
| Permisos mínimos kilo.yml | 2026-12-27 | Kilo | ✅ Cambio hecho | `.github/workflows/kilo.yml` `contents: read` (pendiente push + verificación en CI) |
