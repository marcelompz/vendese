# PLAN-REBRANDING-VENDESE-2026-11-28 — Rebranding de uniCenta oPOS a vendese

- **ID:** `PLAN-REBRANDING-VENDESE-2026-11-28`
- **Dominio:** `ui` (transversal: documentación / infra / locales / build)
- **Estado:** `cerrado` (fases 0–5 completadas; fase 3 y validación manual de fase 5 verificadas en VM Windows 10 el 2026-12-13). El recurso `Window.Title` heredado de la BD se normaliza al mostrarlo (`ac1de31`) sin modificar el dato; solo permanece el enlace de atribución a uniCenta.
- **Versión objetivo:** `3.83.2` (PATCH de la línea `3.83`; decisión explícita del usuario)
- **Fecha:** `2026-11-28`
- **Cierre documentado:** `2026-12-13` (evidencia local JDK 8/17, CI y VM Windows 10).
- **Plan de origen:** este documento

## Decisiones acordadas

| Decisión | Elección | Consecuencia |
|---|---|---|
| Alcance | **Marca visible + artefactos** | Se renombran JAR/ZIP/exe, directorio e instalador, y archivos de configuración, con lectura de los nombres heredados. No se renombran identificadores internos. |
| «Portada» | **Ambas** | Se actualiza la cabecera del `README.md`/documentación y la portada visual de la aplicación (splash, login y barra de título). |
| Gráficos | **Solo especificaciones** | El plan inventaría los activos y define requisitos y nombres; no se generan imágenes nuevas en esta fase. |
| Nombre comercial | **`vendese` como texto; `@vendese` solo como handle** | En RR. SS. y enlaces se usa `@vendese`; en títulos, mensajes, artefactos y texto accesible se escribe `vendese` sin `@`. El logotipo usa `@` como sustituto gráfico de la letra `a`; su posición exacta se define al aprobar los assets en Fase 0. |
| Versión | **`3.83.2` (PATCH)** | Se registra como PATCH por decisión del usuario, aunque por la regla general de [`AGENTS.md`](../../../AGENTS.md) sería una nueva línea `FEATURE`. No hay cambios de esquema, por lo que **no** corresponde script `*-upgrade-*.sql`. |

**Nota de ordenación:** `3.84.0` ya está cerrada. `3.83.2` se inserta en el registro como PATCH de la línea `3.83` sin reabrir ni modificar `3.84.0`; las versiones `3.85.0`–`3.87.0` conservan sus reservas.

---

## 1. Objetivo y alcance

Sustituir el nombre comercial **uniCenta oPOS** por **vendese** en todo lo que ve el usuario (interfaz, portada documental, splash, instalador y artefactos distribuidos), manteniendo la compatibilidad con instalaciones ya desplegadas y las invariantes de seguridad, licencias y esquema de [`AGENTS.md`](../../../AGENTS.md).

**Nombre comercial canónico:** `vendese` (minúsculas, sin `@`) en UI, títulos, mensajes, artefactos y documentación; `@vendese` únicamente como handle de RR. SS. y en enlaces del repositorio. El logotipo usa el carácter `@` en lugar de la letra `a` como recurso gráfico (indicación del usuario); ese grafema no se traslada a cadenas de texto, nombres de archivo ni texto accesible. Se conserva la atribución: *Basado en uniCenta oPOS, por Jack Gerrard (GPL v3)* y el fork de Marcelo Pesallaccia (`@marcelompz`).

### Dentro de alcance

1. **Identidad visible:** `AppLocal.APP_NAME`, título de ventanas principal/configuración/migración/actualización, visor del cliente, mensajes de base de datos, `Visor.Title` y portada del `README.md`.
2. **Artefactos:** nombre del JAR, ZIPs bin/src, instalador `.exe`, directorio de instalación, accesos directos, manifiesto del JAR, project/property de Ant, `.iss`, scripts de arranque y URLs de actualización.
3. **Estado en `$HOME` / `%USERPROFILE%`:** `vendese.properties`, `.vendese.key`, `.vendese.instance` y `.vendese-updates/`, con lectura y migración no destructiva de los nombres `unicentaopos*`.
4. **Activos gráficos:** sustitución de referencias y nombres de archivo conforme a las especificaciones de la sección 3. Las imágenes definitivas quedan pendientes de aprobación.

### Fuera de alcance

- Cambiar `AppLocal.APP_ID` (`unicentaopos`), el paquete `com.openbravo.*`, el ID RMI, `$APP_ID{}` en SQL ni el esquema de base de datos. Ver invariante 1 y 3 de [`AGENTS.md`](../../../AGENTS.md).
- Cambiar `SecureEncrypter.KEY_SALT` (`unicentaopos.crypt.v2`), `PREFIX` (`v2`) ni el formato `crypt:`: invalidaría todos los secretos cifrados existentes.
- Renombrar en masa las cabeceras GPL: hay **4.013 líneas con la marca en 558 archivos Java** y cientos de `.properties`; son atribución legal a uniCenta/Jack Gerrard/Openbravo. Se conservan; los archivos nuevos añadirán la atribución `@vendese`.
- Mover o convertir bases de datos existentes sin respaldo y autorización explícita (regla de [`AGENTS.md`](../../../AGENTS.md)).
- Reescribir `APPLICATIONS.NAME` en bases de datos ya creadas: el cambio de `APP_NAME` solo se aplica en scripts `*-create.sql`/`*-upgrade-*.sql`; en instalaciones existentes el valor heredado no es visible y evita añadir un script de migración a este PATCH.
- Modificar plantillas funcionales de `RESOURCES`, `ScriptSecurity`, `Menu.Root` ni scripts BeanShell con lógica de negocio.
- Solaparse con `PLAN-MEJORA-FASE-4-CALIDAD`, `PLAN-MEJORA-FASE-5-DATOS`, `PLAN-SAAS-POSTGRESQL` ni `PLAN-INTEGRACION-OMNIFLOW-ECOSYSTEM`.

---

## 2. Inventario verificado en el repositorio

| Superficie | Puntos concretos |
|---|---|
| Nombre central | `src-pos/com/openbravo/pos/forms/AppLocal.java`: `APP_NAME` (l. 33), `APP_ID` (l. 38, **no tocar**), `APP_VERSION` (l. 43). |
| Títulos en runtime | `JRootFrame.java:84`, `JRootKiosk.java:79`, `JFrmConfig.java:53`, `JdbUpdate.java:55`, `JFrmMigrate.java:50`, `JResetPickupID.java:60`; visor en `JRootApp.java:575,580`; nombre de trabajo de impresión en `DevicePrinterPrinter.java:263`. |
| Portada visual de la app | `JRootApp.java:283` (`images/logo.png`), `:832` (`images/poweredby_uni.png`), `:854` (`images/unicenta.png`); `JPanelConfigDatabase.java:228` (`images/uniCenta_logo_vert_100.png`). |
| Splash | `start.bat:64`, `start_v3_90.bat:55`, `start_digital_receipt.bat:54` → `uniCenta_splash_dark.png` / `unicenta_splash.png`. Existe copia en raíz y en `src-beans/com/openbravo/images/`. |
| Activos gráficos | Raíz: `v_logo_dark.png` (130×312), `uniCenta_splash_dark.png` (500×352), `uniCenta_logo_500_222.png` (500×222), `unicentaopos.png` / `unicentaopos_dark.png` (48×48), `poweredby_uni.png` (103×34), `unicentaopos.ico` (48×48). En `src-beans/com/openbravo/images/`: `logo.png`, `unicenta.png`, `uniCenta_logo_vert_100.png`, `uniCenta_splash_dark.png`, `poweredby_uni.png` y los iconos `unicentaopos_16/32/_128.png`. |
| Localización | `locales/pos_messages*.properties` y las 16 carpetas de idioma: claves `Visor.Title`, `message.DBDefault`, `message.databasesuccess`, `message.updatedatabase`, `message.noupdatescript`. Hay variantes heredadas (`uniCenta POS`, `Openbravo POS`, `EPOS`, árabe) que deben quedar consistentes. Idioma por defecto `es_ES`. |
| Build | `build_working.xml`: `name` (l. 10), `version` (l. 13), JAR (l. 138), manifiesto (l. 142-143), copias de PNG (l. 215, 277, 314), referencia al `.iss` (l. 335), firma JAR (l. 410) y copia final (l. 445). `build.xml:10-11`. |
| Instalador | `installer/vendese.iss` (antes `unicentaopos.iss`): `MyAppName`, `MyAppPublisher`, `MyAppURL`, `DefaultDirName`, `UninstallDisplayIcon`, `OutputBaseFilename` y los tres accesos directos. |
| Config/runtime | `AppConfig.java:73,221` deriva `unicentaopos.properties` y `unicentaopos-database` de `APP_ID`; `SecureEncrypter.java:48-49`; `InstanceToken.java:35`; `PropertyUtils.java:38`; `UpdateSettings.java:39-41` (`scanby/unicenta`, `.unicentaopos-updates`). |
| Scripts de arranque | `start.sh:22`, `configure.sh:22`, `start.bat:53`, `configure.bat:32`, más `start_v3_90.bat` y `start_digital_receipt.bat`. En Linux el classpath es manual (gotcha documentado). |
| Documentación | `README.md` (portada y Rutas de instalación/config), `README_Locales.txt`, `README_First.txt`, `README`, `AGENTS.md`, `ARCHITECTURE.md`, `ROADMAP.md`, `featurelist.json` y `docs/plans/ACTIVE.md`. Los `README` heredados (`README`, `README_First.txt`, `README_Locales.txt`) y `Release Notes/` quedaron fuera de seguimiento y en `.gitignore`; la guía vigente es `README.md` (v3.87.0). |

---

## 3. Especificación de activos (sin generar imágenes todavía)

| Uso | Archivo destino propuesto | Requisitos |
|---|---|---|
| Splash | `vendese_splash.png` | 500×352 PNG, mismo espacio seguro que `uniCenta_splash_dark.png`; texto `vendese` legible y atribución GPL pequeña. Debe actualizarse `-splash:` en los tres `.bat`. |
| Login / portada app | `vendese.png`, `vendese_login.png` | Sustituir `logo.png` y `unicenta.png` manteniendo el tamaño que espera `JRootApp` (comprobar `getPreferredSize` en `initComponents`). |
| Barra de título | `poweredby_vendese.png` | 103×34 PNG con transparencia; etiqueta con `preferredSize` 180×34 en `JRootApp.java:833-837`. |
| Logo vertical de configuración | `vendese_logo_vert_100.png` | Misma altura que el actual `uniCenta_logo_vert_100.png` para no romper `JPanelConfigDatabase`. |
| Iconos | `vendese_16.png`, `vendese_32.png`, `vendese_48.png`, `vendese.ico` | ICO con 16/32/48 px; PNG 48×48 para `UninstallDisplayIcon` y accesos directos. |
| Marca de agua raíz | `v_logo_dark.png` | Candidato existente (130×312); decidir si se conserva como activo fuente o se sustituye. |

Reglas: el logotipo puede usar `@` en lugar de la `a`, pero la cadena visible y accesible en títulos, visor, splash, mensajes y nombres de archivo es siempre `vendese`; `@vendese` queda reservado a RR. SS. y enlaces. Mantener licencia GPL v3 y atribución original; siempre empaquetar los assets nuevos dentro de `src-beans/com/openbravo/images/` (classpath) y, cuando aplique, copiarlos a la raíz del ZIP. No borrar los archivos heredados hasta verificar que ninguna referencia viva los sigue usando.

---

## 4. Estrategia de compatibilidad (nombres heredados)

Se introduce una constante nueva de **nombre de archivo**, por ejemplo `AppLocal.BRAND_ID = "vendese"`, separada de `APP_ID = "unicentaopos"`.

| Elemento | Nombre nuevo | Comportamiento con instalación antigua |
|---|---|---|
| `~/.vendese.properties` | preferido | Si no existe y sí existe `~/.unicentaopos.properties`, se lee este último; en el primer `save()` se escribe el nuevo **sin borrar el antiguo**. Un `args[0]` explícito tiene siempre prioridad. |
| `~/.vendese.key` | preferido | `SecureEncrypter` intenta el nuevo y, si falta, usa `.unicentaopos.key`; al crear la clave se copia a ambos nombres si el legacy ya existía. `KEY_SALT`/formato `v2` intactos. |
| `~/.vendese.instance` | preferido | `InstanceToken` aplica el mismo patrón de lectura/copia que la clave; el token RMI sigue en `127.0.0.1`. |
| `~/.vendese-updates/` | preferido | Si existe el directorio heredado, se reutiliza; `UpdateSettings.DEFAULT_URL` pasa a `https://api.github.com/repos/marcelompz/vendese/releases/latest` (HTTPS). |
| `~/vendese-database/` | solo instalaciones nuevas | Si existe `~/unicentaopos-database/`, `AppConfig.loadDefault()` sigue apuntando a él y **no** mueve datos. La migración manual se documenta en `README.md` con respaldo previo. |
| `vendese.jar`, ZIPs, EXE | preferidos | Los scripts `start.*`/`configure.*` prueban primero el JAR nuevo y caen al antiguo; el instalador genera solo nombres nuevos y desinstala limpiamente el directorio anterior. |
| `installer/vendese.iss` | preferido | Actualizar la ruta del target `installer.windows` en `build_working.xml` y los comandos documentados en `AGENTS.md`/`README.md`. |

---

## 5. Pasos de implementación

### Fase 0 — Contrato de marca y assets (bloqueante)
1. Fijar la cadena visible exacta (`vendese`, versión `3.83.2`) y el texto de atribución.
2. Aprobar las especificaciones de la sección 3. **Dependencia:** sin estos activos no se ejecuta la Fase 2.

### Fase 1 — Nombre visible en código y bundles
1. `AppLocal.APP_NAME = "vendese"`; añadir `BRAND_ID` sin tocar `APP_ID`.
2. Actualizar los títulos listados en el inventario y el visor (`JRootApp`), revisando `DevicePrinterPrinter` por si el nombre del trabajo de impresión debe cambiar.
3. Sustituir los textos visibles —**no las cabeceras de licencia**— en `locales/pos_messages_es.properties`, `locales/pos_messages.properties`, `locales/English/locales/pos_messages.properties` y las variantes de los 16 idiomas; verificar que ninguna clave quede con `uniCenta`, `Openbravo POS` o `EPOS` en el valor.
4. Añadir un test JUnit que compruebe `APP_NAME`, `BRAND_ID` y `APP_ID` (registrarlo en el target `test` de `build_working.xml`).

### Fase 2 — Artefactos, build e instalador
1. Renombrar el JAR a `vendese.jar` y los ZIPs a `vendese_<version>_{bin,src}.zip`: `build_working.xml` (property `name`, target `jar`, manifiesto `Implementation-Vendor`/`Implementation-Title`, copias de assets, firma y `stage.installer`).
2. `git mv installer/unicentaopos.iss installer/vendese.iss`; cambiar `MyAppName`, `MyAppPublisher`, `MyAppURL`, `DefaultDirName`, `OutputBaseFilename`, iconos y accesos directos. El `AppId` se mantiene para que el desinstalador de Inno Setup reconozca la instalación anterior.
3. Renombrar los iconos/splash del ZIP y raíz; actualizar referencias en Java y en `start.bat`, `start_v3_90.bat`, `start_digital_receipt.bat`, `start.sh`, `configure.sh`, `configure.bat` (incluir el nuevo JAR en el classpath manual de Linux).
4. `UpdateSettings.DEFAULT_URL` → repositorio `marcelompz/vendese`; conservar validación HTTPS.

### Fase 3 — Compatibilidad del estado del usuario
1. `AppConfig`: resolver nombre de properties con fallback, migración en `save()` y `db.URL` con fallback de directorio Derby.
2. `SecureEncrypter`/`SecureKeyStore` e `InstanceToken`: nombres nuevos con lectura/copia del legacy; sin cambios de sal ni de formato.
3. `PropertyUtils`: misma resolución para el archivo en el directorio de trabajo.
4. Tests JUnit nuevos con `java.io.tmpdir` que cubran: archivo nuevo, legacy, ambos presentes, y que el legacy no se borre. Registrar las suites en `build_working.xml`.

### Fase 4 — Portada documental y sincronización de versión
1. `README.md`: cabecera `# vendese`, instrucciones de instalación, rutas por defecto, notas de migración y atribución; `README_Locales.txt`, `README_First.txt` y `README` según corresponda.
2. `ARCHITECTURE.md` y `AGENTS.md`: actualizar título, artefactos, comandos del instalador y rutas de runtime. Mantener la atribución a uniCenta/Jack Gerrard y las invariantes.
3. Solo al autorizar el release: `AppLocal.APP_VERSION = "3.83.2"`, `<property name="version">` en `build_working.xml` y `#define MyAppVersion` en `installer/vendese.iss`. Sin script `*-upgrade-*.sql` (no hay cambios de esquema).
4. Cerrar `3.83.2` en `ROADMAP.md`, `featurelist.json`, `docs/plans/ACTIVE.md` y este plan, con evidencia.

### Fase 5 — Validación
1. `ant -f build.xml clean test dist` con JDK 8 y JDK 17; comprobar nombres de ZIP/JAR y manifiesto.
2. VM Windows 10: instalador silencioso, directorio `%LOCALAPPDATA%\vendese`, accesos directos, splash, login, título `vendese - 3.83.2`, visor y generación de factura/PDF ya validada en `3.83.1` (sin papel real).
3. Comprobar arranque con una copia de una instalación legacy: properties, clave cifrada, token y BD antiguos leídos sin errores.

---

## 6. Criterios de aceptación (DoD)

- [x] `ant clean test` correcto en VM Windows 10 con JDK 17.0.21.1 (2026-12-11): `OK (93 tests)`, `FINAL_RC=0` (`vendese_test_only.summary/log`). Nuevas suites registradas (`LegacyConfigMigrationTest` incluida). Instalación limpia VM: `FINAL_RC=0`, instalador `vendese_3.83.8_windows_setup.exe` generado/instalado y rebuild 2026-12-13 desde `f31c8d3`. CI de `main`: jobs `build (8)`, `build (17)` e `installer-windows` en verde (`49110873481`).
- [x] Ningún texto `uniCenta`/`unicenta` visible en títulos, visor, splash, login, mensajes de BD ni portada del README; solo permanece en atribución/licencia e identificadores internos documentados. (El recurso `Window.Title` de la BD legacy se normaliza al mostrarse desde `ac1de31`; el dato almacenado no cambia.)
- [x] `AppLocal.APP_ID`, `KEY_SALT` y formato `crypt:` sin cambios; secretos cifrados existentes descifrables (fase 3, código + test; `ant clean test` en JDK 8/17 y VM).
- [x] Artefactos `vendese.jar`, `vendese_<version>_bin.zip`, `vendese_<version>_src.zip` y `vendese_<version>_windows_setup.exe` generados con manifiesto y URLs `@vendese`; instalador publicado como asset del release `v3.83.8`.
- [x] Instalación antigua lee properties/clave/token/BD heredados; el primer guardado crea los archivos nuevos sin borrar los antiguos (fase 3), validado en GUI el 2026-12-13 (guardado en Configuración → creación de `vendese.properties` y `.vendese.key`, legacy intacto y `unicentaopos-database` reutilizada).
- [x] Idioma por defecto `es_ES` actualizado y fallback en inglés/otros idiomas consistente.
- [x] Sin cambios de esquema: no se añaden scripts SQL `*-upgrade-*.sql`; `ScriptSecurity` continúa validando plantillas de `RESOURCES`.
- [x] Documentación sincronizada (`README.md`, `AGENTS.md`, `ARCHITECTURE.md`, `ACTIVE.md`, `ROADMAP.md`, `featurelist.json`) con la misma descripción, estado y fecha.
- [x] Evidencia de VM Windows 10 y de Linux/JDK adjunta en la sección 8 antes de marcar `cerrado`.

**Cierre (2026-12-13):** fase 3 implementada y validada (fallback no destructivo `vendese.*` ↔ `unicentaopos.*`, Derby heredada reutilizada) y fase 5 completada en VM Windows 10: instalador limpio `FINAL_RC=0`, arranque con estado legacy real y guardado de configuración desde la GUI. El guardado creó `vendese.properties` (2.472 bytes, misma `db.URL` que el legacy) y `.vendese.key` (32 bytes) sin modificar `unicentaopos.properties`/`.unicentaopos.key` y sin crear `vendese-database`. CI de `main` en verde con JDK 8, JDK 17 e instalador Windows.

## 7. Riesgos y mitigaciones

| Riesgo | Mitigación |
|---|---|
| Cambiar `KEY_SALT` o el nombre de la clave sin copia | Secretos `crypt:` irrecuperables. Mantener sal y formato; copiar el archivo legacy antes de usar el nuevo. |
| Renombrar properties sin fallback | Pérdida de configuración de terminales existentes. Lectura legacy + copia en `save()`; `args[0]` prioritario. |
| Mover la BD Derby automáticamente | Pérdida de datos. Solo new-install usa la nueva ruta; migrating manual con respaldo y autorización. |
| Reemplazo masivo de cabeceras GPL | Pérdida de atribución legal. No tocar las 4.013 líneas heredadas; añadir atribución solo en archivos nuevos. |
| Cambios en plantillas de `RESOURCES` | `ScriptSecurity` podría descartar scripts personalizados. No tocar plantillas funcionales ni sus claves. |
| `3.83.2` registrado tras `3.84.0` | Excepción documentada por decisión del usuario; no reabrir `3.84.0` ni alterar sus reservas. |
| `start.sh` con classpath manual | Actualizar `start.sh`, `configure.sh`, `start.bat`, `configure.bat` y los `.bat` auxiliares en el mismo cambio. |
| Cambiar `DefaultDirName` manteniendo el mismo `AppId` de Inno Setup | Probar instalación sobre una versión anterior: el instalador podría conservar el directorio viejo. Verificar ruta final, accesos directos y desinstalador antes de cerrar. |
| Activos aún no aprobados | La Fase 0 es bloqueante; no sustituir imágenes «de prueba» en el artefacto release. |

- Fase 3 (2026-12-11, código + VM): `AppConfig` prefiere `vendese.properties` y hace fallback a `unicentaopos.properties` (save migra a `vendese.properties` sin borrar el legacy); `resolveDefaultDatabase()` reutiliza `unicentaopos-database` existente y solo usa `vendese-database` en instalaciones nuevas. `SecureKeyStore.get(name, legacy, size)` + `SecureEncrypter` usan `.vendese.key` con copia no destructiva desde `.unicentaopos.key` (sin cambio de `KEY_SALT`/formato). `InstanceToken` usa `.vendese.instance` con fallback `.unicentaopos.instance`. `PropertyUtils` resuelve `vendese.properties` con fallback legacy en el directorio de trabajo. Nuevo test `LegacyConfigMigrationTest` (9 casos) registrado en `build_working.xml`. **Validado en VM Windows 10 (JDK 17.0.21.1, 2026-12-11):** `ant -f build.xml clean test` = `OK (93 tests)`, `FINAL_RC=0` (`/opt/vms/compartidos/vendese_test_only.summary`).

## 8. Evidencia

- Rama de trabajo: `feat/ui-rebranding-vendese`, publicada como `origin/feat/ui-rebranding-vendese` y fusionada en `origin/main` mediante fast-forward en `ddc280c`.
- Fase 0–1 implementada: `AppLocal.APP_NAME = vendese`, `BRAND_ID`, `ATTRIBUTION`, textos del login/about centralizados en `JRootApp.aboutText()`, `User-Agent` del actualizador y portada del `README.md`.
- Locales: 62 sustituciones en 19 bundles `pos_messages*.properties` (incluye `Visor.Title` árabe codificado y el `Openbravo ERP` del mensaje francés); solo valores visibles, sin tocar cabeceras GPL, URLs de atribución, codificaciones ni finales de línea.
- Test nuevo: `BrandIdentityTest` registrado en el target `test` de `build_working.xml`; la suite fuente pasa a 18 clases / 78 tests.
- VM Windows 10 restaurada (`virsh --connect qemu:///system start win10`, IP `192.168.122.16`). Fuente sincronizada desde el commit `96fd741` a `C:\rebrand-src` mediante ISO `VENDESE_SRC`.
- Validación JDK 8 (`C:\temp\rebrand_build_jdk8.log`): `openjdk version "1.8.0_512"`, `[java] OK (78 tests)`, `BUILD SUCCESSFUL`, `ANT_RC=0`.
- Validación JDK 17 (`C:\temp\rebrand_build_jdk17.log`): `openjdk version "17.0.21.1"`, `[java] OK (78 tests)`, `BUILD SUCCESSFUL`, `ANT_RC=0`.
- Despliegue verificado: `C:\unicenta\unicentaopos.jar` SHA256 `03c2987fbada603b5d53eb0aefd4706eaaca46a201338761d7d882b703cfb3f1`; `Visor.Title=vendese` en bundles root/es/árabe; constantes `APP_NAME`/`BRAND_ID` = `vendese`, `APP_ID` = `unicentaopos`, `APP_VERSION` = `3.82`.
- Arranque verificado (`C:\temp\winlist.out`): POS en sesión Console 1 con `C:\tools\jdk17\bin\javaw.exe` y `--add-opens`, título de ventana **`vendese - 3.82`**. No se imprimió sobre papel preimpreso real.
- Commits: `bd14416` (fase 0–1), `0f9e679` (bundles árabe/francés), `78fe55a`/`96fd741` (evidencia), `1acd9c3`/`ddc280c` (sincronización documental) en `feat/ui-rebranding-vendese`, publicada y fusionada en `origin/main` en `ddc280c`.
- Fase 2 iniciada en rama local `feat/ui-rebranding-vendese-fase2` (no publicada): `build_working.xml` genera `vendese.jar` y ZIPs `vendese_*`, `build.xml` renombrado, `installer/unicentaopos.iss` movido a `installer/vendese.iss`, scripts `start/configure` con fallback a `unicentaopos.jar`, `UpdateSettings.DEFAULT_URL` → `https://api.github.com/repos/marcelompz/vendese/releases/latest` y `DEFAULT_DIR=.vendese-updates` con fallback legacy. Pendiente: `ant clean test dist`, validación VM de artefactos/instalador y assets aprobados.
- Fase 2 — cableado de assets y referencias (commit `9e3707f`): `build_working.xml` copia `vendese.png`/`vendese.ico` al ZIP, stage del instalador y `jws`; `installer/vendese.iss` usa `SetupIconFile=..\vendese.ico`, `UninstallDisplayIcon={app}\vendese.ico` e `IconFilename` de accesos directos a `vendese.ico`; Java sustituye `favicon.png`→`vendese_favicon.png` (`JRootFrame`, `JFrmConfig`, `JdbUpdate`, `JFrmMigrate`, `JResetPickupID`), `logo.png`→`vendese.png` y `unicenta.png`→`vendese_login.png` (`JRootApp`, incl. `.form`), `uniCenta_logo_vert_100.png`→`vendese_logo_vert_100.png` y URL `unicenta.com`→`github.com/marcelompz/vendese` (`JPanelConfigDatabase`); splash `unicenta_splash_dark.png`/`unicenta_splash.png`→`vendese_splash.png` en `start.bat`, `start_v3_90.bat`, `start_digital_receipt.bat`. Verificado estáticamente que todos los archivos referenciados existen (raíz `vendese.png`/`vendese.ico`/`vendese_splash.png`; classpath `vendese_favicon/16/32/48/128.png`, `vendese.png`, `vendese_login.png`, `vendese_logo_vert_100.png`, `vendese.ico`). Pendiente en fase 2: badge de título `poweredby_uni.png` (JRootApp:838) sin activo `poweredby_vendese.png` a 103×34 (el de `assets/` es 2752×1536), validación `ant clean test dist` y VM.
- Fase 2 — build local previo al bump (Linux, portable Temurin + Ant 1.10.14, 2026-12-01): `ant -f build.xml clean test dist` **BUILD SUCCESSFUL** con **JDK 8** (`1.8.0_514`) y **JDK 17** (`17.0.21.1+2`); `[java] OK (78 tests)` en ambos; artefactos `build/jar/vendese.jar` y `build/dist/vendese_3.82_bin.zip` + `vendese_3.82_src.zip`. Tras el bump a `3.83.2` se sincronizó `BrandIdentityTest` y se revalidará en VM; los ZIP esperados pasan a `vendese_3.83.2_*`. `rebrand_build_vm.bat` usa `vendese.jar` + `vendese_*_bin.zip` y la fuente del share debe reflejar este commit.
- VM Windows 10: **pendiente de ejecución manual**. Canal de automatización (`cmdNNN.txt`→`outNNN.txt` sobre `\\192.168.122.1\compartidos`) no persistente / sin watcher activo; `VENDESE_BUILD_ALL.bat` dejado en el share (ejecutar una vez desde la VM, autodetecta JDK 8/17 en `C:\tools\jdk*` y `ProgramFiles\Eclipse Adoptium`). Al terminar deja `vendese_build_all.summary` y `rebrand_build_jdk{8,17}.log/.done`. Cuando esté disponible, validar: instalador `.exe` (Inno Setup, `OutputBaseFilename=vendese_{version}_windows_setup`), splash `vendese_splash.png`, login `vendese_login.png`, título `vendese - 3.83.2` y arranque con instalación legacy (properties/clave/token/BD heredados leídos sin borrado).
- Bump de versión a `3.83.2` aplicado en `AppLocal.APP_VERSION`, `<property name="version">` de `build_working.xml` y `#define MyAppVersion` de `installer/vendese.iss`; `BrandIdentityTest` sincronizado a `3.83.2`. Sin script `*-upgrade-*.sql` (no hay cambios de esquema).
- Reinstalación limpia preparada en el share (`\\192.168.122.1\compartidos`): `VENDESE_CLEAN_INSTALL_VM.bat` respalda `unicentaopos.properties`/`.unicentaopos.key`/`.unicentaopos.instance`/`unicentaopos-database` en `vm-backup\<fecha-hora>\`, compila con `ant clean test dist`, genera `vendese_3.83.2_windows_setup.exe` con Inno Setup 6.7.4 (incluido y verificado por SHA256 `a5499293…0e8c`), desinstala la instalación previa e instala en `%LOCALAPPDATA%\vendese`; `VENDESE_LAUNCH_VM.bat` arranca el POS y registra la ventana. La fuente del share `vendese-rebrand-src/` se reemplazó por el árbol exacto de `HEAD` (sin archivos obsoletos). Resultado pendiente de ejecución en la VM.

- README reescrito como guía para usuario final (v3.83.2): instalación de JDK 17 Temurin con capturas de pasos del MSI, configuración de `JAVA_HOME`/`PATH` por interfaz gráfica y PowerShell (con la advertencia de truncado de `setx PATH`), instalación del `.exe`, elección Derby vs. MariaDB, configuración inicial, primer arranque, usuarios, respaldos, instalación en Linux/macOS, compilación, despliegue silencioso, migraciones, solución de problemas y anexos de rutas. Se preservan atribución GPL/uniCenta y todas las referencias de versión `3.83.2`; los 20 enlaces internos del índice se validaron contra los títulos reales.
- `configure.bat`: la detección de Java solo contemplaba `Eclipse Adoptium\jdk-8*`, por lo que un equipo con únicamente Temurin 17 instalado no podía abrir la configuración sin `JAVA_HOME`/`PATH` (caso reportado en la VM). Ahora replica el orden de `start.bat` (`JAVA_HOME` → `PATH` → `C:\tools\jdk*` → `%ProgramFiles%\Eclipse Adoptium\jdk-*`), agrega `--add-opens` bajo JDK 9+ y actualiza el mensaje de error a «Java 8 o superior».
- Inno Setup portable: el primer intento de instalación limpia falló en el paso 6 porque el compilador copiado al perfil no incluía `WizModernImage.bmp`/`WizModernSmallImage.bmp` (el `.iss` no declara imágenes propias). Se agregaron los cuatro BMP oficiales al share, el script ahora refresca la copia con `robocopy /IS` y valida su presencia antes de compilar. El fallo ocurrió antes de desinstalar o renombrar nada, por lo que la instalación previa quedó intacta.
- `installer/vendese.iss` usa `ArchitecturesAllowed=x86 x64` para compilar tanto con 6.0.5 portable como con 6.7.4 (los modificadores `x64compatible` requieren 6.3+); `build_working.xml` incluye `vendese_splash.png` en el ZIP y en el stage del instalador, y el verificador de la VM exige `vendese.jar`, `vendese.ico`, `vendese.png`, `vendese_splash.png`, `locales/` y `reports/`.
- Migración del estado local: el `unicentaopos.properties` de la VM apuntaba `db.driverlib` a `C:\unicenta\lib\derby.jar`; al renombrar la instalación legacy el POS no arrancaría (`AppViewConnection` rechaza drivers fuera del directorio de la app). `VENDESE_FIX_DRIVERLIB_VM.bat` + `fix_driverlib.ps1` reescriben la clave a `%LOCALAPPDATA%\vendese\lib\derby.jar` con respaldo `unicentaopos.properties.bak-<fecha>` y se ejecutan desde `VENDESE_LAUNCH_VM.bat` antes del primer arranque.
- El bloqueo de Zona de Internet en la carpeta compartida impidió la ejecución directa de los `.ps1` del share; los scripts auxiliares se guardan normalizados a CRLF/ASCII y el `.bat` del entorno portable se creó como `VENDESE_ENV_VM.bat` para sesiones sin `java` en `PATH`.
- `db.driverlib` heredado resuelto en código: `AppViewConnection.resolveBundledDriverLibrary(...)` compara la ruta configurada con el directorio de la aplicación (`dirname.path`) y, si el JAR externo ya no existe o quedó fuera, usa el de igual nombre empaquetado en `lib/` (log `WARNING`); `validateDriverLibrary` sigue rechazando cualquier ruta externa salvo `db.driverlib.allowexternal=true`. Esto elimina el error `Database driver library is outside the application directory: C:\unicenta\lib\derby.jar` tras reinstalar o mover instalaciones, sin editar el `.properties` a mano.
- Test nuevo `DriverLibraryResolutionTest` (6 métodos: ruta heredada inexistente, ruta externa existente, ruta interna intacta, `allowexternal=true`, driver desconocido y configuración vacía) registrado en `build_working.xml`; la suite pasa a **19 clases / 84 tests** y los conteos se sincronizaron en `AGENTS.md`, `README.md` y `ARCHITECTURE.md` (589 archivos Java / 110.221 líneas).
- Validación local del cambio (Linux, 2026-12-01): `ant -f build.xml clean test dist` **BUILD SUCCESSFUL** con **JDK 8** Temurin `1.8.0_514` + Ant 1.10.14, `[java] OK (84 tests)`; `build/dist/vendese_3.83.2_bin.zip` (60 MB) contiene `README.md`, `README` heredado, `vendese_splash.png` y `configure.bat` corregido; `vendese_3.83.2_src.zip` (61 MB). Con **JDK 17** Temurin `17.0.21.1+2`, `ant -f build.xml clean test` → `[java] OK (84 tests)` y **BUILD SUCCESSFUL** (solo warnings de `source/target 7` obsoleto). Se corrigió además un `illegal unicode escape` en el javadoc del método nuevo (secuencia `\u` dentro de `C:\unicenta\...`) que impedía compilar con `javac`.
- Fase 3 validada en VM Windows 10 (2026-12-11, JDK 17.0.21.1): `ant -f build.xml clean test` → `OK (93 tests)`, `FINAL_RC=0` (`vendese_test_only.summary/log`), con `LegacyConfigMigrationTest` registrado. Instalación limpia `FINAL_RC=0`; rebuild del instalador 2026-12-13 desde `main` (`f31c8d3`).
- Fase 5 manual completada en VM Windows 10 (2026-12-13) con el instalador rebuild instalado en `%LOCALAPPDATA%\vendese` y estado legacy real (`unicentaopos.properties` 2.472 bytes del 2026-12-03, `.unicentaopos.key` 32 bytes del 2026-11-27, `unicentaopos-database`):
  - Cierre de configuración (2026-12-17, `3.83.11`, PR #26, `b8c7e66`/`71943a2`): `AppConfig.getDefaultConfig()` público y reutilizado por `JEditorNumber`, `JPaymentCashPos` y `TicketInfoPrinter` para que todo el runtime prefiera `vendese.properties` con fallback legacy `unicentaopos.properties`. CI en verde JDK 8/17 e instalador; suite local `OK (170 tests)`.
  - Arranque y login como `Manager`; título `vendese - 3.83.8`.
  - Configuración → pestaña **Database Setup** mostró `jdbc:derby:C:\Users\Marcelo\unicentaopos-database;create=true` (BD heredada reutilizada) y se pulsó **Guardar** (diálogo de confirmación aceptado).
  - Post-guardado (`vdir.bat` por el share): `vendese.properties=exists` (2.472 bytes, 2026-12-13 10:37; misma `db.URL` que el legacy), `.vendese.key=exists` (32 bytes, 10:34), `unicentaopos.properties`/`.unicentaopos.key`/`unicentaopos-database=exists` **sin cambios de fecha**, `vendese-database=missing`, `.vendese.instance=missing` (el token no se creó en esta sesión).
- CI de `main` (`gh run view 49110873481`): jobs `build (8)`, `build (17)` e `installer-windows` con conclusión `success`. Release `v3.83.8` publicado con el instalador rebuild como asset (SHA-256 `7e8bd2915a51e491604a826e0ac6646b487509041b5c36f4f47299e1ec09fabf`).
- Residual resuelto (2026-12-13, `ac1de31`): `AppLocal.normalizeVisibleBrand` reemplaza `uniCenta oPOS`/`unicenta POS`/`Openbravo POS` al mostrar textos de la BD y `JRootApp` lo aplica al título de ventana; `BrandIdentityTest` suma el caso de variantes heredadas. Rebuild limpio en VM: `OK (94 tests)`, `FINAL_RC=0`, instalado en `%LOCALAPPDATA%\vendese`. Verificación GUI con la BD legacy: login y pantalla principal muestran **`vendese - Touch Friendly Point Of Sale`**; el recurso almacenado sigue siendo el heredado.

## 9. Decisiones pendientes

- Sin pendientes funcionales: fase 3 implementada y validada, fase 5 completada en VM y release `v3.83.8` publicado con el instalador rebuild.
- Resuelto (2026-12-13, `ac1de31`): la BD legacy conserva el dato `Window.Title`, pero `AppLocal.normalizeVisibleBrand` lo muestra con la marca `vendese`; el enlace de atribución a uniCenta se conserva.
- `assets/poweredby_vendese.png` sigue truncado (sin `IEND`); no se usa en runtime porque el badge es texto («Powered by @vendese»).

**Resueltas:** el nombre comercial se escribe `vendese`; `@vendese` es el handle de RR. SS. y el `@` del logotipo es solo un sustituto gráfico de la `a`, no parte del texto. Assets derivados del logo aprobados por el usuario (splash 16:9 a 800×450, iconos y variantes por reescalado). Bump a `3.83.2` autorizado y aplicado.
