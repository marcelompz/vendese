# Informe de despliegue 3.86.0 — 5 motores de base de datos

- **Fecha:** `2026-12-20`
- **Versión:** `3.86.0` (cierre de Fase 5 / Datos; bump de `AppLocal.APP_VERSION`, `build.xml` e `installer/vendese.iss`)
- **Tipo de cambio:** sin cambios de esquema; solo auto-marcado de versión en `APPLICATIONS`.
- **Targets:** Derby, HSQLDB, MySQL, PostgreSQL y Oracle (los 5 motores soportados).
- **Estado de validación:** scripts, paridad entre motores y build/test verdes. Despliegue real contra servidores de BD no ejecutado en esta sesión: no hay credenciales o hosts de los 5 targets disponibles. El informe documenta el procedimiento y los controles de aceptación para cada motor.

## 1. Resumen ejecutivo

La versión `3.86.0` cierra la Fase 5 de datos. El cambio no añade DDL ni modifica esquemas: añade el script de auto-marcado de la versión actual (`*-upgrade-3.86.0.sql`) en los cinco motores y actualiza `DatabaseUpgradePlan.CHAIN` para que `JRootApp` seleccione la ruta correcta desde `3.86.0`. Las rutas `3.85.0 → 3.86.0` siguen usando el script `*-upgrade-3.85.0.sql` existente, con `$APP_VERSION` sustituido por `3.86.0` por el runtime.

Los scripts son idempotentes y solo actualizan el marcador de la aplicación:

```sql
UPDATE APPLICATIONS SET NAME = $APP_NAME{}, VERSION = $APP_VERSION{} WHERE ID = $APP_ID{};
```

No hay migración de datos, no hay DDL y no hay cambios de comportamiento visible. El cierre se validó con la suite completa (`181` tests, `40` suites), build dist y paridad estática de los cinco motores.

## 2. Targets y scripts

| Target | Script para BD en `3.85.0` → `3.86.0` | Script self de `3.86.0` | Estado |
|---|---|---|---|
| Derby (Apache Derby Embedded / servidor) | `Derby-upgrade-3.85.0.sql` (existente, auto-marca a `3.86.0`) | `Derby-upgrade-3.86.0.sql` (nuevo) | listo |
| HSQLDB | `HSQLDB-upgrade-3.85.0.sql` (existente) | `HSQLDB-upgrade-3.86.0.sql` (nuevo) | listo |
| MySQL | `MySQL-upgrade-3.85.0.sql` (existente) | `MySQL-upgrade-3.86.0.sql` (nuevo) | listo |
| PostgreSQL | `PostgreSQL-upgrade-3.85.0.sql` (existente) | `PostgreSQL-upgrade-3.86.0.sql` (nuevo) | listo |
| Oracle | `Oracle-upgrade-3.85.0.sql` (existente) | `Oracle-upgrade-3.86.0.sql` (nuevo) | listo |

Los scripts `*-upgrade-3.85.0.sql` ya existían y contenían el mismo auto-marcado; los `*-upgrade-3.86.0.sql` son nuevos y tienen el mismo contrato para la versión actual `3.86.0`. La paridad se verifica con `UpgradeScriptsTest` (paridad en los 5 motores y existencia del script de la versión anterior) y con `DatabaseUpgradePlanTest` (rutas `3.85.0 → 3.86.0`, `3.86.0 → 3.86.0` y marcado `3.86.0`).

## 3. Ruta de actualización aplicada por `JRootApp`

`JRootApp` compara `findVersion()` con `APP_VERSION=3.86.0` y usa `DatabaseUpgradePlan.scripts(current, target, prefix)`:

- Si la BD está en `3.86.0` y el destino es `3.86.0` o posterior, aplica `*-upgrade-3.86.0.sql` (self-marker de la versión actual).
- Si la BD está en `3.85.0` y el destino es `3.86.0`, aplica `*-upgrade-3.85.0.sql`; el runtime sustituye `$APP_VERSION` por `3.86.0`.
- Si la BD está por debajo de `3.85.0`, aplica la cadena `3.83.11 → 3.84.0 → 3.85.0` y, según el destino, los scripts intermedios; para `3.85.0 → 3.86.0` no hay saltos intermedios.
- Si la versión ya es mayor o igual al destino, aplica solo el script de la versión actual.

Los placeholders `$APP_NAME{}`, `$APP_VERSION{}` y `$APP_ID{}` se resuelven con el nombre de aplicación, la versión objetivo y el identificador de la fila de `APPLICATIONS`.

## 4. Procedimiento por target (para despliegue real)

1. **Respaldo:** copia completa de la base y de `unicentaopos.properties` / `.unicentaopos.key` (o volcado lógico del motor, según el caso).
2. **Verificar versión actual:** consultar `APPLICATIONS.VERSION` y `APPLICATIONS.NAME` en la tabla de aplicación.
3. **Aplicar el script del runtime:** para una BD en `3.85.0`, ejecutar `<Motor>-upgrade-3.85.0.sql` con el parámetro de versión objetivo `3.86.0`; para una BD ya en `3.86.0`, ejecutar `<Motor>-upgrade-3.86.0.sql`.
4. **Verificar el marcador:** `APPLICATIONS.VERSION = 3.86.0` (y `NAME = vendese`) tras la ejecución.
5. **Arranque:** abrir `vendese`, completar login y validar una operación básica (venta/cierre o equivalente) en el entorno de pruebas.
6. **Rollback:** si falla, restaurar el respaldo. No hay DDL que deshacer; si el marcador quedó inconsistente, restaurar la fila de `APPLICATIONS` desde el respaldo o ejecutar el script de la versión anterior con la versión objetivo correcta.

Controles de aceptación por target: el script se ejecuta sin error, el marcador queda en `3.86.0`, la aplicación arranca y el smoke funcional pasa. Para Derby/HSQLDB embebida, el respaldo incluye el directorio de la base; para MySQL/PostgreSQL/Oracle, el volcado y la configuración de conexión.

## 5. Evidencia de validación

- **Build/test local:** `PATH=/tmp/kilo/bin:$PATH ant -f build.xml clean test dist -Djavac.minVMVersion=8` → `OK (181 tests)` (40 suites), `BUILD SUCCESSFUL`; generados `vendese_3.86.0_bin.zip` y `vendese_3.86.0_src.zip`.
- **Paridad:** `UpgradeScriptsTest` verifica los 5 motores y el script de la versión anterior; `DatabaseUpgradePlanTest` añade `release3860MigratesFrom3850InOrder` y `release3860HasSelfMarkerScript`.
- **CI:** matriz JDK 8/17, `installer-windows` y `gitleaks` en verde (ver release/PR correspondiente).
- **Artefactos locales:** `vendese_3.86.0_bin.zip` SHA-256 `973e2d5ba2d6a1f74e7a75135df2b7b3ead6985dade88f49495d5fc37c19f222`; `vendese_3.86.0_src.zip` SHA-256 `3415c1043baf4d004e8b5c62d80c56b2ca030fd87a5ddb6c441f600e89c817f0` (build local JDK 21 target 8). Los artefactos de release se construyen en CI JDK 8.
- **Despliegue real:** no ejecutado; se requieren hosts/credenciales de los 5 motores. Este informe es el contrato de despliegue y los controles a registrar en cada target.

## 6. Limitaciones y siguiente paso

- No se dispone de servidores MySQL/PostgreSQL/Oracle ni de bases Derby/HSQLDB de destino en esta sesión; la validación es estática y de build/test, no una instalación real.
- Antes de aplicar en producción: respaldo, verificación de versión, ejecución del script y smoke por motor; registrar el resultado en una tabla `Motor | Versión antes | Versión después | Script | Resultado | Fecha | Responsable`.
- El instalador Windows y los ZIPs se publican en el release `v3.86.0`; este informe se adjunta como asset para trazabilidad.