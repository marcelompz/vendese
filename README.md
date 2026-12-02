# vendese — Guía de instalación y manual de uso (v3.83.7)

Punto de venta táctil (**POS**) para comercios minoristas y gastronómicos. Esta guía está pensada para que una persona sin conocimientos de programación pueda instalar y dejar funcionando `@vendese` en una PC con Windows, y también documenta el uso avanzado (servidor de base de datos, compilación, migraciones y respaldos).

- **Fork de:** **uniCenta oPOS** mantenido por **Marcelo Pesallaccia** (`@marcelompz`) — https://github.com/marcelompz/vendese
- **Proyecto original:** uniCenta oPOS por Jack Gerrard (uniCenta) — http://www.unicenta.com
- **Comunidad original:** http://www.sourceforge.net/projects/unicentaopos
- **Licencia:** GNU General Public License v3. Véase [LICENSE.md](LICENSE.md).

> **Nombres heredados (es normal):** aunque la marca visible es **vendese**, internamente se conservan los identificadores de uniCenta oPOS. Por eso los archivos de configuración se llaman `unicentaopos.properties`, la base de datos embebida `unicentaopos-database` y el JAR puede aparecer como `unicentaopos.jar` en instalaciones antiguas. No es un error.

---

## Índice

1. [Instalación en Windows en 6 pasos (usuario final)](#1-instalación-en-windows-en-6-pasos-usuario-final)
2. [Requisitos del sistema](#2-requisitos-del-sistema)
3. [Preparación de la base de datos](#3-preparación-de-la-base-de-datos)
4. [Configuración detallada](#4-configuración-detallada)
5. [Primer arranque, usuarios y datos iniciales](#5-primer-arranque-usuarios-y-datos-iniciales)
6. [Instalación en Linux y macOS](#6-instalación-en-linux-y-macos)
7. [Compilar desde el código fuente](#7-compilar-desde-el-código-fuente)
8. [Instalación desatendida y varias cajas](#8-instalación-desatendida-y-varias-cajas)
9. [Actualización y migración](#9-actualización-y-migración)
10. [Copias de seguridad](#10-copias-de-seguridad)
11. [Solución de problemas](#11-solución-de-problemas)
12. [Catálogo desde CabralShop (utilidad de datos)](#12-catálogo-desde-cabralshop-utilidad-de-datos)
13. [Anexo A — Rutas y archivos importantes](#13-anexo-a--rutas-y-archivos-importantes)
14. [Anexo B — Documentación para desarrolladores](#14-anexo-b--documentación-para-desarrolladores)

---

## 1. Instalación en Windows en 6 pasos (usuario final)

Escenario típico: **una sola PC** con una caja, sin servidor de base de datos. Tiempo estimado: **15 minutos**.

> **Resumen:** instalar Java 17 → verificar Java → instalar `vendese_3.83.7_windows_setup.exe` → dejar la base de datos por defecto (Derby) → abrir **vendese Configuration** → abrir **vendese**. El detalle de cada paso está debajo.

### Paso 1 — Instalar Java 17 (Eclipse Temurin)

`vendese` necesita Java para funcionar. Se recomienda **JDK 17 LTS de Eclipse Temurin (Adoptium)**. También funciona **JDK 8**; no use JDK 21 o superior (el proyecto todavía compila bytecode Java 7).

1. Abra https://adoptium.net/temurin/releases/?version=17
2. Elija **Operating System: Windows**, **Architecture: x64**, **Package Type: JDK**, **Version: 17 - LTS**.
3. Descargue el archivo **`.msi`** (por ejemplo `OpenJDK17U-jdk_x64_windows_hotspot_17.0.x_y.msi`; los números cambian con cada actualización).
4. Ejecute el `.msi` → **Next**.
5. En la pantalla **Custom Setup**, deje habilitadas las opciones:
   - **Set JAVA_HOME variable**
   - **Add to PATH**
6. **Next** → **Install** → **Finish**.

Queda instalado en `C:\Program Files\Eclipse Adoptium\jdk-17.x.y-hotspot\`.

> **Instalación silenciosa de Java** (para despliegues repetidos, sin clics):
> ```cmd
> msiexec /i "OpenJDK17U-jdk_x64_windows_hotspot_17.0.x_y.msi" ADDLOCAL=FeatureMain,FeatureEnvironment,FeatureJavaHome /qn /norestart
> ```

### Paso 2 — Verificar Java y configurar las variables de entorno

1. Abra una consola **nueva**: tecla **Windows + R** → escriba `cmd` → **Enter**.
2. Ejecute:
   ```cmd
   java -version
   echo %JAVA_HOME%
   ```
3. Debe responder algo como `openjdk version "17.0.x"` y mostrar la ruta del JDK.

**Si `java` no se reconoce**, configure las variables a mano (una sola vez):

**Opción recomendada — ventana gráfica**

1. **Windows + R** → `sysdm.cpl` → **Enter**.
2. Pestaña **Opciones avanzadas** → botón **Variables de entorno…**
3. En **Variables de usuario**:
   - **Nueva…** → Nombre: `JAVA_HOME` → Valor: la ruta real, por ejemplo `C:\Program Files\Eclipse Adoptium\jdk-17.0.13.11-hotspot`
   - Seleccione **Path** → **Editar…** → **Nuevo** → escriba `%JAVA_HOME%\bin` → **Aceptar** en todas las ventanas.
4. **Cierre la consola y abra una nueva** (los cambios no se aplican a ventanas ya abiertas) y repita la verificación.

**Opción rápida — PowerShell**

```powershell
$jdk = (Get-ChildItem 'C:\Program Files\Eclipse Adoptium\jdk-17*' -Directory | Select-Object -First 1).FullName
[Environment]::SetEnvironmentVariable('JAVA_HOME', $jdk, 'User')
$p = [Environment]::GetEnvironmentVariable('Path', 'User')
if ($p -notlike "*$jdk\bin*") { [Environment]::SetEnvironmentVariable('Path', "$jdk\bin;$p", 'User') }
"JAVA_HOME=$jdk"
```

> **No use `setx PATH "%PATH%;..."`.** Mezcla el `PATH` de la máquina con el del usuario y lo trunca a 1024 caracteres, lo que puede romper otros programas. Use la ventana gráfica o PowerShell como arriba.
>
> **Nota:** `start.bat` y `configure.bat` buscan Java en este orden: `JAVA_HOME` → `PATH` → `C:\tools\jdk*` → `%ProgramFiles%\Eclipse Adoptium\jdk-*`. Si instaló Temurin con las opciones por defecto, `vendese` lo encuentra aunque no configure nada. Las variables son necesarias para usar `java` y `ant` desde la consola y para convivir con varias versiones de Java instaladas.

### Paso 3 — Instalar vendese

1. Descargue el instalador desde la página de releases:
   https://github.com/marcelompz/vendese/releases/latest
   Archivo: **`vendese_3.83.7_windows_setup.exe`** (el número corresponde a la versión publicada).
2. Ejecute el `.exe`. **No requiere permisos de administrador** y no modifica archivos del sistema.
3. En el asistente:
   - Ruta de instalación por defecto: `%LOCALAPPDATA%\vendese` (por ejemplo `C:\Users\Marcelo\AppData\Local\vendese`).
   - Puede marcar **Create a desktop icon**.
   - **Next** → **Install** → **Finish**.
4. En el Menú Inicio quedan dos accesos: **vendese** y **vendese Configuration**.

> **Aviso de Windows SmartScreen:** el instalador no está firmado digitalmente con un certificado comercial. Si aparece "Windows protegió su PC", pulse **Más información** → **Ejecutar de todas formas**. Verifique siempre que el archivo provenga de este repositorio.

> **Instalación silenciosa:**
> ```cmd
> vendese_3.83.7_windows_setup.exe /VERYSILENT /SUPPRESSMSGBOXES /NORESTART /SP-
> ```

### Paso 4 — Elegir la base de datos

| Situación | Motor | Qué hacer |
|---|---|---|
| **Una sola PC / una caja** | **Apache Derby Embedded** *(por defecto)* | Nada. La base se crea sola en el primer arranque. |
| **Varias cajas en red** o varios programas usando los mismos datos | **MariaDB** (recomendado) o MySQL 8 | Instalar el servidor y crear una base vacía — véase [sección 3.2](#32-mariadb-o-mysql-servidor-local-o-varias-cajas). |

Si eligió Derby, pase directamente al **Paso 5**.

### Paso 5 — Configurar vendese por primera vez

1. Menú Inicio → **vendese Configuration** (o `%LOCALAPPDATA%\vendese\configure.bat`).
2. **Pestaña Database:**
   - Motor: `Apache Derby Embedded` (o `MySQL` si usa MariaDB/MySQL 8).
   - Los campos de librería, clase de driver y URL se completan solos al elegir el motor.
   - Si usa MariaDB/MySQL, ingrese **usuario** y **contraseña** de la base.
   - Pulse **Test**. Debe responder que la conexión es correcta.
3. **Pestaña General:** revise el **nombre de máquina** (identifica esta caja en cierres y reportes), el modo de pantalla y la apariencia.
4. **Pestaña Locale:** el idioma por defecto es **español (`es_ES`)**; ajuste formatos de fecha, números y moneda si hace falta.
5. Guarde y cierre la ventana de configuración.

El detalle de cada pestaña está en la [sección 4](#4-configuración-detallada). La configuración se guarda en `%USERPROFILE%\unicentaopos.properties`.

### Paso 6 — Primer arranque

1. Menú Inicio → **vendese** (o el acceso directo del Escritorio).
2. Si la base está vacía, aparecerá un aviso de que **no existe una base de datos inicializada** y preguntará si desea crearla. Elija **Sí**.
3. El sistema crea las tablas, roles, usuarios y plantillas iniciales. Espere a que termine; no cierre la ventana.
4. Ingrese con el usuario **`Administrator`** (sin contraseña). Inmediatamente:
   - Cambie la contraseña en **Mantenimiento → Personas**.
   - **No elimine** los registros predeterminados: categoría `CATEGORY STANDARD`, producto `xxx999` e impuestos `TAX EXEMPT` / `TAX STANDARD` (puede renombrarlos, pero no borrarlos).
   - Configure impuestos, categorías, productos, logotipo y plantillas de ticket.
   - Haga su primera copia de seguridad ([sección 10](#10-copias-de-seguridad)).

### Lista de verificación rápida

| ✔ | Comprobación |
|---|---|
| ☐ | `java -version` responde en una consola nueva |
| ☐ | El instalador terminó y existe `%LOCALAPPDATA%\vendese\vendese.jar` |
| ☐ | **vendese Configuration → Test** conecta correctamente |
| ☐ | El POS abre y el título de la ventana muestra `vendese - 3.83.7` |
| ☐ | `Administrator` tiene contraseña nueva |
| ☐ | Existe una copia de seguridad de `unicentaopos-database` (Derby) o un `dump` (MariaDB) |

---

## 2. Requisitos del sistema

### 2.1 Software obligatorio (ejecución)

- **Sistema operativo:** Windows 10/11, Linux o macOS.
- **Java:** **JRE/JDK 8 o JDK 17 LTS** (el bytecode sigue siendo Java 7 / target `1.7`; probado con Eclipse Adoptium / Temurin 8 y 17).
  - En **Windows**, `start.bat` y `configure.bat` buscan `javaw.exe` en este orden:
    1. Variable de entorno `JAVA_HOME` (`%JAVA_HOME%\bin\javaw.exe`).
    2. Variable `PATH`.
    3. `C:\tools\jdk*` (por ejemplo `jdk8` o `jdk17`).
    4. `%ProgramFiles%\Eclipse Adoptium\jdk-*` o `%ProgramFiles(x86)%\Eclipse Adoptium\jdk-*`.
  - Con JDK 9+ los scripts añaden automáticamente los `--add-opens` mínimos para Swing/Substance/Jasper. Bajo Java 8 no se añaden flags.
  - **Validado en CI y en VM Windows 10:** JDK 8 y JDK 17 LTS con `source/target 1.7`. JDK 21 no se soporta todavía porque `javac` 21 rechaza `source 7`.
  - **Periféricos serie (RXTX) en Windows:** las librerías nativas de `lib/Windows/i368-mingw32` (`rxtxSerial.dll`, `rxtxParallel.dll`) son de **32 bits**. Si usa impresora, balanza o visor por puerto serie/paralelo mediante RXTX, necesita una JVM **x86 (32 bits)**.

### 2.2 Software adicional (solo para compilar)

- **JDK 8 o 17 LTS** completo (con `javac`).
- **Apache Ant** (`ant`).
- **Inno Setup 6** (solo para generar el instalador `.exe` de Windows).

### 2.3 Espacio y hardware

- ~500 MB de disco para la aplicación, Java y la base de datos inicial.
- Se recomienda pantalla táctil de 15" o mayor (1024×768 mínimo), lector de códigos, impresora de tickets y cajón portamonedas según el comercio.

---

## 3. Preparación de la base de datos

### 3.1 Apache Derby Embedded (por defecto)

No requiere instalación ni pasos previos. En el primer arranque la aplicación crea la base embebida en:

- **Windows:** `%USERPROFILE%\unicentaopos-database`
- **Linux/macOS:** `$HOME/unicentaopos-database`

Ventajas: cero administración, ideal para una caja. Limitación: **un solo proceso** puede abrir la base a la vez (no compartir esa carpeta por red).

### 3.2 MariaDB o MySQL (servidor local o varias cajas)

Se recomienda **MariaDB** por su menor consumo; para **MySQL 8** el procedimiento es idéntico. Antes de iniciar `vendese`, instale el servidor y cree una **base vacía** y un usuario con permisos sobre ella. **No cree tablas manualmente**: la aplicación ejecuta el script de creación en el primer arranque.

1. Instale el servidor:
   - **Windows:** instalador MSI desde https://mariadb.org/download/ (marque *Use UTF8 as default server's character set* y defina la contraseña de `root`).
   - **Linux:** `sudo apt install mariadb-server` o `sudo dnf install mariadb-server` y luego `sudo mariadb-secure-installation`.
2. Abra una consola de base de datos (`mariadb -u root -p` o *MySQL Command Line Client*) y ejecute:

```sql
CREATE DATABASE unicentaopos CHARACTER SET utf8 COLLATE utf8_general_ci;
CREATE USER 'vendese'@'localhost' IDENTIFIED BY 'tu_password_segura';
GRANT ALL PRIVILEGES ON unicentaopos.* TO 'vendese'@'localhost';
FLUSH PRIVILEGES;
```

3. Si otras cajas se conectarán por red, repita el `CREATE USER`/`GRANT` con la subred (por ejemplo `'vendese'@'192.168.0.%'`) y habilite el puerto **3306** en el firewall del servidor.
4. En **vendese Configuration → Database**, elija **MySQL** y complete:

| Campo | MariaDB | MySQL 8 |
|---|---|---|
| Librería del driver | `lib\mariadb-java-client-3.5.3.jar` | `lib\mysql-connector-j-8.4.0.jar` |
| Clase del driver | `org.mariadb.jdbc.Driver` | `com.mysql.cj.jdbc.Driver` |
| URL | `jdbc:mariadb://192.168.0.10:3306/unicentaopos` | `jdbc:mysql://192.168.0.10:3306/unicentaopos` |
| Usuario / Contraseña | `vendese` / la definida | `vendese` / la definida |

> Al elegir **MySQL** en el desplegable, el asistente precarga el conector *legacy* `mysql-connector-java-5.1.26-bin.jar` con `com.mysql.jdbc.Driver`. Está incluido para compatibilidad, pero para servidores nuevos conviene cambiarlo por los valores de la tabla (más rápidos y con autenticación moderna `caching_sha2_password` / `ed25519`).

### 3.3 Otros motores disponibles

| Motor | Librería en `lib/` | Observaciones |
|---|---|---|
| Apache Derby Client/Server | `derbyclient.jar` | Varias cajas contra un servidor Derby. |
| PostgreSQL | `postgresql-42.7.7.jar` | Compatible con `scram-sha-256`; el JAR 9.2 se conserva como legacy. |
| Oracle 11g Express | `ojdbc6.jar` | Requiere servidor Oracle. |
| HSQLDB | `hsqldb.jar` | **No recomendado**: error conocido con campos BLOB (véase `README_First.txt`). |

> **Importante — `db.driverlib`:** por seguridad, el POS solo carga drivers JDBC que estén **dentro de la carpeta de la aplicación** (`lib\`). Si mueve o reinstala la aplicación y la ruta anterior ya no existe o apunta a otra carpeta, `vendese` usa automáticamente el JAR del mismo nombre empaquetado en su propio `lib\` (deja un aviso `WARNING` en el log) y la conexión sigue funcionando. Si usa un driver distinto, vuelva a seleccionarlo en **vendese Configuration** (o edite `db.driverlib` a mano; véase [sección 4.1](#41-pestaña-database)). Para permitir un driver externo, agregue `db.driverlib.allowexternal=true` en `unicentaopos.properties` (no recomendado).

---

## 4. Configuración detallada

Ejecute la configuración con:
- **Windows:** Menú Inicio → **vendese Configuration**, o `%LOCALAPPDATA%\vendese\configure.bat`.
- **Linux / macOS:** `./configure.sh`.

La configuración se guarda en `unicentaopos.properties`, dentro del directorio personal:
- **Windows:** `%USERPROFILE%\unicentaopos.properties`
- **Linux / macOS:** `$HOME/unicentaopos.properties`

*(También puede pasar una ruta alternativa de archivo `.properties` como argumento a `start.bat`/`start.sh`.)*

### 4.1 Pestaña Database

1. Seleccione el motor en el desplegable: `Apache Derby Embedded`, `MySQL` (sirve para **MariaDB** y **MySQL**), `PostgreSQL`, `Apache Derby Client/Server`, `Oracle 11g Express` o `HSQLDB`.
2. Al elegir un motor se autocompletan **librería del driver** (`db.driverlib`), **clase** (`db.driver`) y **URL** (`db.URL`).
3. Ingrese **usuario** y **contraseña** y pulse **Test** para confirmar la conexión.
4. **Edición manual de `unicentaopos.properties`:** las rutas de Windows se escapan con `\` y `:`. Ejemplo Derby:
   ```properties
   db.driverlib=C\:\\Users\\Marcelo\\AppData\\Local\\vendese\\lib\\derby.jar
   db.driver=org.apache.derby.jdbc.EmbeddedDriver
   db.URL=jdbc\:derby\:C\:\\Users\\Marcelo\\unicentaopos-database;create\=true
   ```
   La contraseña se guarda cifrada con el prefijo `crypt:` y la clave local `.unicentaopos.key`; no la escriba en texto plano.

### 4.2 Pestaña General

- **Nombre de máquina** (`machine.hostname`): identifica la caja en cierres, reportes y propiedades.
- Modo de pantalla (`window` o `fullscreen`), bolsa de tickets (`standard`, `simple` o `restaurant`) y apariencia visual (*Look & Feel*).

### 4.3 Pestaña Locale

El idioma predeterminado es **español (`es_ES`)**. Aquí puede cambiarlo junto con los formatos numéricos, de fecha y moneda. Los textos del sistema provienen de `locales/`; para agregar traducciones, copie y edite los bundles `*_es.properties`.

### 4.4 Periféricos y configuración de ticket

- **Impresora de tickets:** `screen` (muestra el ticket en pantalla, ideal para pruebas), impresora del sistema, ESC/POS o JavaPOS.
- **Visor de cliente**, **cajón portamonedas**, **balanza** y **lector de códigos**.
- **Diseño de ticket** en *Mantenimiento → Recursos → Plantillas*.

### 4.5 Pagos

- Método/pasarela (`external` por defecto).
- Lector de banda magnética si aplica.

### 4.6 Sistema

- **Instancia única** (`machine.uniqueinstance=true`): evita abrir dos veces el POS en el mismo equipo; usa RMI enlazado a `127.0.0.1:1099`.

### 4.7 Actualizaciones

- Desactivadas por defecto (`update.enabled=false`). Si las habilita, consultan los lanzamientos del repositorio mediante HTTPS.

### 4.8 Factura preimpresa (opcional)

Además del ticket térmico, `@vendese` puede imprimir una **factura sobre formulario preimpreso** con posiciones en milímetros. Está desactivada por defecto. Para habilitarla, agregue a `unicentaopos.properties`:

```properties
machine.invoice.preprinted=true
machine.invoice.printername=(Default)
```

- Use `machine.invoice.printername` para elegir una impresora concreta. Para validar sin gastar papel se verificó `PDFCreator` (GPL v3) en Windows 10; *Microsoft Print to PDF* no está disponible en todas las imágenes de Windows. El nombre debe coincidir exactamente con el del `PrintService`.
- Las coordenadas viven en `reports/invoice-template.properties`. Copie ese archivo a `%USERPROFILE%\invoice-template.properties` y ajuste las claves en milímetros sin recompilar.
- El diseño de referencia y el origen de cada dato están en [`docs/plans/impresion/diseno-factura-preimpresa-vendese.md`](docs/plans/impresion/diseno-factura-preimpresa-vendese.md). La alineación debe validarse contra el formulario físico antes de usar papel real.
- Las entregas `3.83.0` y `3.83.1` están **cerradas**; la validación autorizada fue únicamente PDF virtual. Imprimir sobre papel preimpreso real requiere una autorización nueva y explícita.

**Alternativa con JasperReports (diseño visual, desde 3.83.6):** en lugar del render en mm, puede usar la plantilla `reports/com/openbravo/reports/invoice.jrxml`, editable en **Jaspersoft Studio** (app aparte, gratuita). Para activarla:

```properties
machine.invoice.jasper=true
machine.invoice.printername=PDFCreator
```

- El `.jrxml` está en `%LOCALAPPDATA%\vendese\reports\com\openbravo\reports\invoice.jrxml`; se recompila en runtime (requiere JDK con `javac`).
- `machine.invoice.jasper=true` tiene prioridad sobre `machine.invoice.preprinted`.
- Los informes del menú **Reports** (`*.jrxml` en la misma carpeta) se editan igual.

### 4.9 Novedades de uso (3.83.3 a 3.83.7)

- **Buscador por teclado (3.83.3):** en la pantalla de venta, `F2` o `Ctrl+F` abren el buscador de productos.
- **Buscador sin filtro de stock (3.83.4):** por defecto muestra productos con y sin stock; puede filtrar por stock manualmente.
- **Total y pago resaltados (3.83.5):** el total del ticket y los campos de la ventana de pago usan fondo **verde fluor** con texto negro y tipografía 2 pt mayor.
- **Denominaciones PYG (3.83.5):** con moneda PYG (`format.currency` con `G.`), la ventana de pago muestra botones de billetes (100.000–2.000) y monedas (1.000–50) con imágenes.
- **Factura Jasper (3.83.6):** factura preimpresa con diseño visual (ver 4.8).
- **Ajustes PYG y buscador (3.83.7):** moneda PYG por defecto sin céntimos (`'G.' #,##0`), denominaciones PYG fijas en el pago, Cambio con fondo amarillo, total más grande y `Ctrl+F` enfoca el campo **Nombre**.

### 4.10 Importación de datos (CSV)

En **Utilidades → Herramientas → Importar**:

- **Importar Archivo CSV (productos):** además del mapeo de columnas habitual, si el CSV incluye una columna de ruta de fotografía (encabezado `image`, `imagen`, `foto`, `photo`, `path` o `ruta`), el sistema valida que el archivo exista y sea una imagen legible y la adjunta al producto. Las rutas relativas se resuelven contra la carpeta del CSV; si una imagen no se puede cargar, se avisa al final (el producto se importa igual).
- **Importar Clientes CSV:** nuevo panel que reconoce automáticamente las columnas por su encabezado (`name`/`nombre`, `taxid`/`ruc`/`nif`, `address`/`direccion`, `phone`/`telefono`, `email`, `notes`/`notas`, `city`, `postal`, `country`, `firstname`, `lastname`, `searchkey`). Descarta registros sin nombre y omite duplicados por RUC/NIF o nombre. La etiqueta de impuesto del cliente ahora es **RUC**.

---

## 5. Primer arranque, usuarios y datos iniciales

1. Inicie la aplicación:
   - **Windows:** acceso directo **vendese** o `%LOCALAPPDATA%\vendese\start.bat`.
   - **Linux / macOS:** `./start.sh`.
2. Contra una base vacía, el sistema avisa que no está inicializada y pregunta si desea crearla. Elija **Sí** y espere.
3. Se ejecuta el script `*-create.sql` del motor elegido: tablas, roles, usuarios y plantillas iniciales.

### Usuarios iniciales

El sistema crea cuatro usuarios **sin contraseña**:

- **Administrator** *(rol Administrador — acceso completo)*
- **Manager** *(rol Gerente)*
- **Employee** *(rol Empleado)*
- **Guest** *(rol Invitado)*

### Primeros pasos obligatorios

1. **Asignar contraseña a `Administrator`:** ingrese con `Administrator` y cámbiela en *Mantenimiento → Personas*. Las contraseñas nuevas se almacenan con **PBKDF2-HMAC-SHA256**.
2. **No eliminar los registros predeterminados** (advertencia heredada de uniCenta oPOS):
   - Categoría: `CATEGORY STANDARD`
   - Producto con referencia: `xxx999`
   - Impuestos: `TAX EXEMPT` y `TAX STANDARD`

   > Puede **renombrarlos**, pero **no los elimine**.
3. Configure impuestos, categorías, productos, logotipo y plantillas de ticket en *Mantenimiento → Recursos*.
4. Realice su primera copia de seguridad.

---

## 6. Instalación en Linux y macOS

`vendese` también se distribuye como paquete binario portátil (`vendese_3.83.7_bin.zip`).

1. Instale Java 17 (o 8):
   - **Debian/Ubuntu:** `sudo apt install openjdk-17-jdk`
   - **Fedora:** `sudo dnf install java-17-openjdk`
   - **macOS (Homebrew):** `brew install --cask temurin@17`
2. Descomprima el ZIP en el directorio deseado (`/opt/vendese`, `~/vendese`, etc.).
3. Verifique que existan `vendese.jar`, `lib/`, `locales/`, `reports/`, `licensing/`, `start.sh` y `configure.sh`.
4. Asigne permisos de ejecución:
   ```bash
   chmod +x start.sh configure.sh
   ```
5. Ejecute `./configure.sh` y luego `./start.sh`.

> En Linux, si usa puertos serie, agregue su usuario al grupo correspondiente (`dialout` en Debian/Ubuntu, `uucp` en otras distribuciones) y cierre sesión para aplicar el cambio.

---

## 7. Compilar desde el código fuente

Requisitos: JDK 8 o 17, Apache Ant. El proyecto se compila con `source/target 1.7`.

```bash
git clone -b feat/ui-rebranding-vendese-fase2 https://github.com/marcelompz/vendese.git
cd vendese
ant -f build.xml clean test dist
```

> La rama `feat/ui-rebranding-vendese-fase2` incluye los últimos arreglos (resolución de `db.driverlib`, scripts `*-upgrade-3.82.sql` y el texto "Powered by @vendese"). Cuando se fusione a `main`, puede usar `git clone` sin `-b`.

Esto genera:

- `build/jar/vendese.jar`
- `build/dist/vendese_3.83.7_bin.zip` (paquete listo para usar)
- `build/dist/vendese_3.83.7_src.zip` (código fuente empaquetado)

Pruebas unitarias: **19 suites / 84 tests** (JUnit 4, ejecutadas con `org.junit.runner.JUnitCore`; no requieren `ant-junit.jar`).

Para generar el instalador `.exe` de Windows con Inno Setup 6:

```cmd
ant -f build.xml installer.windows -Dinnosetup="C:\Program Files (x86)\Inno Setup 6"
```

El ejecutable queda en `build/dist/vendese_3.83.7_windows_setup.exe`.

Para ejecutar desde el directorio del proyecto tras compilar, copie `build/jar/vendese.jar` a la raíz o use el contenido de `build/dist/vendese_3.83.7_bin.zip`.

> No use `build_original.xml` ni los targets BitRock (`installer.pos.*`); el build vigente es `build.xml` (que importa `build_working.xml`).

---

## 8. Instalación desatendida y varias cajas

### 8.1 Instalador silencioso

```cmd
vendese_3.83.7_windows_setup.exe /VERYSILENT /SUPPRESSMSGBOXES /NORESTART /SP-
```

Se instala por usuario en `%LOCALAPPDATA%\vendese` y **no** pide elevación. Para registrar un log:

```cmd
vendese_3.83.7_windows_setup.exe /VERYSILENT /SUPPRESSMSGBOXES /NORESTART /SP- /LOG="%TEMP%\vendese_install.log"
```

### 8.2 Desinstalación

- **Configuración → Aplicaciones → vendese → Desinstalar**, o
- `%LOCALAPPDATA%\vendese\unins000.exe`.

La desinstalación **no borra** la configuración ni la base de datos, que viven en el perfil del usuario.

### 8.3 Varias cajas con una sola base

1. Monte MariaDB en una PC o servidor ([sección 3.2](#32-mariadb-o-mysql-servidor-local-o-varias-cajas)).
2. Instale `vendese` en cada caja.
3. En cada caja, configure la misma URL, usuario y contraseña, y un **`machine.hostname` distinto** por terminal.
4. Los cierres y reportes consolidados se obtienen desde cualquier caja con rol Administrador.

---

## 9. Actualización y migración

### 9.1 Actualización desde versiones anteriores

- Las migraciones de esquema son **estrictamente secuenciales** (`3.70` → `3.80` → `3.81` → `3.82` → `3.83.7`).
- Haga siempre una **copia de seguridad completa** de la base de datos y de `unicentaopos.properties` / `.unicentaopos.key` antes de actualizar.
- Al iniciar la nueva versión contra una base compatible anterior, la aplicación lee la versión en la tabla `APPLICATIONS` y solicita confirmación para ejecutar `*-upgrade-<versión>.sql`.
- Un cambio de `PATCH` sin cambios de esquema (como `3.83.7`) **sí** requiere un script `*-upgrade-<versión_anterior>.sql` sin cambios de esquema, que solo actualiza el marcador de versión en `APPLICATIONS`. Sin él, la aplicación no puede arrancar y muestra "no es posible actualizar la base de datos automáticamente". Para `3.83.7` el script es `*-upgrade-3.83.6.sql`.

### 9.2 Reinstalar o mover la aplicación

Si reinstala en otra carpeta, `db.driverlib` puede quedar apuntando a la instalación anterior (por ejemplo `C:\unicenta\lib\derby.jar`). Si el archivo ya no existe o está fuera de la carpeta instalada, la aplicación toma el JAR equivalente de su propio `lib\` y la conexión sigue funcionando. Si aparece `driver library does not exist` con un driver que no viene incluido, abra **vendese Configuration → Database** y vuelva a seleccionar la librería (o corrija la ruta a mano).

### 9.3 Migración entre motores de base de datos

Para migrar datos (por ejemplo, de Derby Embedded a MariaDB/MySQL):

- **Windows:** ejecute `Migrate.bat`.
- **Linux/macOS:** la herramienta gráfica es `com.openbravo.pos.migrate.JFrmMigrate`. Ejecútela con Java usando el mismo `CLASSPATH` de `start.sh`:
  ```bash
  java -cp "vendese.jar:lib/*:locales:reports" com.openbravo.pos.migrate.JFrmMigrate
  ```
  (El script `migrate.sh` de esta versión tiene errores de formato; no lo use.)

---

## 10. Copias de seguridad

Respalde **la base de datos** y **tres archivos** del directorio personal (`%USERPROFILE%` en Windows, `$HOME` en Linux/macOS).

### 10.1 Base de datos

| Motor | Cómo respaldar |
|---|---|
| Derby Embedded | Cerrar el POS y copiar la carpeta `unicentaopos-database` completa. |
| MariaDB / MySQL | `mariadb-dump -u root -p unicentaopos > respaldo.sql` (o `mysqldump`). |
| PostgreSQL | `pg_dump -U postgres unicentaopos > respaldo.sql`. |

### 10.2 Archivos críticos

- `unicentaopos.properties` — configuración de la terminal y credenciales cifradas.
- `.unicentaopos.key` — clave local **AES-128-GCM** para descifrar las contraseñas guardadas (`crypt:`). **Sin este archivo los secretos cifrados no se pueden recuperar.**
- `.unicentaopos.instance` — token de instancia local.

> Recomendación: guarde las copias fuera del equipo (pendrive, NAS o nube) y etiquételas con la fecha. Antes de actualizar, migrar de motor o probar sobre datos reales, haga un respaldo adicional.

---

## 11. Solución de problemas

- **`'java' is not recognized...` / `No se encontro Java 8 o superior (javaw.exe)`:**
  Instale JDK 8 o 17 (Temurin) y configure `JAVA_HOME` + `PATH` como en el [Paso 2](#paso-2--verificar-java-y-configurar-las-variables-de-entorno). Abra una consola **nueva** después de cambiar las variables. Para verificar la ruta que usará el POS:
  ```cmd
  echo %JAVA_HOME%
  where java
  ```
- **`Database driver library is outside the application directory`:**
  Es el mensaje de versiones anteriores a `3.83.6`. Desde `3.83.6` la aplicación usa el JAR del mismo nombre que trae su propio `lib\` cuando la ruta configurada quedó fuera (por ejemplo `C:\unicenta\lib\derby.jar`). Si el error persiste, el `.jar` del driver debe estar dentro de `lib\` de la aplicación instalada: vuelva a seleccionarlo en **vendese Configuration**, o agregue `db.driverlib.allowexternal=true` en `unicentaopos.properties` (no recomendado).
- **Error al conectar con MariaDB/MySQL:** confirme que el servicio esté iniciado, el puerto `3306` abierto en el firewall y que el usuario tenga permisos sobre esa base. Pruebe con `mariadb -u vendese -p -h IP` desde la caja.
- **La aplicación no abre o se cierra de inmediato:**
  Ejecute `start.bat` desde una consola para ver la excepción. Si ya hay otra instancia (`machine.uniqueinstance=true`, RMI en `127.0.0.1:1099`), ciérrela primero.
- **Al instalar, SmartScreen bloquea el `.exe`:** **Más información → Ejecutar de todas formas**. Es esperable en instaladores sin firma comercial; verifique el origen del archivo.
- **El splash o los logos no aparecen:** confirme que existan `vendese_splash.png`, `vendese.png` y `vendese.ico` en la carpeta de instalación. En instalaciones antiguas (ZIP descomprimido a mano) pueden faltar; reinstale con el `.exe`.
- **Acceso a puertos serie en Linux:** agregue su usuario al grupo con permisos sobre `/dev/ttyS*` o `/dev/ttyUSB*` (`dialout`/`uucp`) y cierre sesión.
- **Puerto serie en Windows con RXTX:** las DLL de `lib/Windows/i368-mingw32` son de 32 bits; use una JVM x86.
- **Error con HSQLDB al abrir Ventas:** el driver HSQLDB 2.x falla al leer BLOB (documentado en `README_First.txt`). Use Derby Embedded o MariaDB/MySQL.

---

## 12. Catálogo desde CabralShop (utilidad de datos)

`scraper_catalogo.py` genera un catálogo listo para importar en el POS usando el entorno virtual de Python del repositorio:

```bash
.venv/bin/python scraper_catalogo.py
```

Salidas en `salida_catalogo/`:

- `catalogo_pos_import.csv`: columnas `name`, `reference`, `barcode`, `buy`, `sell` y `category` para el menú **Utilidades → Herramientas → Importar CSV → Importar Archivo CSV**. Los nombres, referencias y códigos de barras son únicos.
- `catalogo.csv` y `catalogo.json`: exportación completa con URLs de categoría, producto e imagen.
- `imagenes/`: fotos descargadas. El importador CSV de `@vendese` no importa imágenes; esta carpeta queda como referencia.
- `IMPORTAR_EN_VM.txt`: pasos para copiar e importar el catálogo en una VM con Windows 10.

El sitio no publica precios, por lo que `buy` y `sell` se generan en `0`: complételos antes de importar o ajústelos después desde **Productos**. El paquete `catalogo_cabral_para_vm.zip` reúne todos los archivos para trasladarlos a la VM.

---

## 13. Anexo A — Rutas y archivos importantes

| Elemento | Windows | Linux / macOS |
|---|---|---|
| Aplicación instalada | `%LOCALAPPDATA%\vendese` | carpeta donde descomprimió el ZIP |
| Programa principal | `vendese.jar` | `vendese.jar` |
| Arranque | `start.bat` | `./start.sh` |
| Configuración | `configure.bat` | `./configure.sh` |
| Configuración guardada | `%USERPROFILE%\unicentaopos.properties` | `$HOME/unicentaopos.properties` |
| Clave de secretos | `%USERPROFILE%\.unicentaopos.key` | `$HOME/.unicentaopos.key` |
| Token de instancia | `%USERPROFILE%\.unicentaopos.instance` | `$HOME/.unicentaopos.instance` |
| Base Derby | `%USERPROFILE%\unicentaopos-database` | `$HOME/unicentaopos-database` |
| Actualizaciones descargadas | `%USERPROFILE%\.unicentaopos-updates` | `$HOME/.unicentaopos-updates` |
| Desinstalador | `%LOCALAPPDATA%\vendese\unins000.exe` | — |

---

## 14. Anexo B — Documentación para desarrolladores

- [`ARCHITECTURE.md`](ARCHITECTURE.md) — mapa del código, módulos `src-beans`, `src-data`, `src-pos` y fronteras de seguridad.
- [`AGENTS.md`](AGENTS.md) — protocolo operativo, comandos verificados e invariantes que no deben romperse.
- [`ROADMAP.md`](ROADMAP.md) y [`featurelist.json`](featurelist.json) — versiones, estado y plan de cada entrega.
- [`docs/plans/ACTIVE.md`](docs/plans/ACTIVE.md) — planes en curso.
- [`docs/plans/IMPROVEMENT_PLAN.md`](docs/plans/IMPROVEMENT_PLAN.md) — fases de mejora 0–5.

---

**Autor del fork:** Marcelo Pesallaccia (`@marcelompz`) — https://github.com/marcelompz/vendese
**Basado en:** uniCenta oPOS por Jack Gerrard
