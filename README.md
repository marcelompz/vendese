# vendese — Guía de instalación y manual de uso (v3.97.0)

Punto de venta táctil (**POS**) para comercios minoristas y gastronómicos. Esta guía está pensada para que una persona sin conocimientos de programación pueda instalar y dejar funcionando `@vendese`. La primera parte es una guía rápida para **Windows**; después hay una guía detallada para **Linux y otros entornos**, y al final el manual avanzado (base de datos, compilación, migraciones, respaldos y solución de problemas).

- **Fork de:** **uniCenta oPOS** mantenido por **Marcelo Pesallaccia** (`@marcelompz`) — https://github.com/marcelompz/vendese
- **Proyecto original:** uniCenta oPOS por Jack Gerrard (uniCenta) — http://www.unicenta.com
- **Comunidad original:** http://www.sourceforge.net/projects/unicentaopos
- **Licencia:** GNU General Public License v3. Véase [LICENSE.md](LICENSE.md).

> **Nombres heredados (es normal):** aunque la marca visible es **vendese**, internamente se conservan los identificadores de uniCenta oPOS. Por eso los archivos de configuración se llaman `unicentaopos.properties`, la base de datos embebida `unicentaopos-database` y el JAR puede aparecer como `unicentaopos.jar` en instalaciones antiguas. No es un error.

---

## Índice

1. [Instalación en Windows en 5 pasos (usuario final)](#1-instalación-en-windows-en-5-pasos-usuario-final)
2. [Requisitos y descargas oficiales](#2-requisitos-y-descargas-oficiales)
3. [Instalación en Linux y otros entornos](#3-instalación-en-linux-y-otros-entornos)
4. [Preparación de la base de datos](#4-preparación-de-la-base-de-datos)
5. [Configuración detallada](#5-configuración-detallada)
6. [Primer arranque, usuarios y datos iniciales](#6-primer-arranque-usuarios-y-datos-iniciales)
7. [Compilar desde el código fuente](#7-compilar-desde-el-código-fuente)
8. [Instalación desatendida y varias cajas](#8-instalación-desatendida-y-varias-cajas)
9. [Actualización y migración](#9-actualización-y-migración)
10. [Copias de seguridad](#10-copias-de-seguridad)
11. [Solución de problemas](#11-solución-de-problemas)
12. [Catálogo desde CabralShop (utilidad de datos)](#12-catálogo-desde-cabralshop-utilidad-de-datos)
13. [Anexo A — Rutas y archivos importantes](#13-anexo-a--rutas-y-archivos-importantes)
14. [Anexo B — Documentación para desarrolladores](#14-anexo-b--documentación-para-desarrolladores)
15. [Anexo C — Instalar Java manualmente (solo si hace falta)](#15-anexo-c--instalar-java-manualmente-solo-si-hace-falta)

---

## 1. Instalación en Windows en 5 pasos (usuario final)

Escenario típico: **una sola PC** con una caja, sin servidor de base de datos. Tiempo estimado: **10 minutos**.

> **Lo más importante:** el instalador de Windows **ya incluye Java 17**. No hace falta descargar ni instalar Java por separado.

> **Antes de empezar:** Windows 10 u 11, conexión a internet y el archivo `vendese_<versión>_windows_setup.exe`. No se necesitan permisos de administrador.

### Paso 1 — Descargar el instalador

1. Abra https://github.com/marcelompz/vendese/releases/latest
2. En la sección **Assets** (activos), haga clic en el archivo que termina en `_windows_setup.exe`.
3. Guarde el archivo en la carpeta **Descargas**.

> **¿No ve "Assets"?** Haga clic en la versión más reciente de la lista y desplácese hasta el final de la página.

### Paso 2 — Ejecutar el instalador

1. Haga doble clic en el archivo descargado.
2. Si Windows muestra **"Windows protegió su PC"**, pulse **Más información** → **Ejecutar de todas formas**. Es normal: el instalador no tiene firma comercial.
3. En el asistente: **Siguiente** → **Instalar** → **Finalizar**.
   - Ruta por defecto: `%LOCALAPPDATA%\vendese` (por ejemplo `C:\Users\Marcelo\AppData\Local\vendese`).
   - Puede marcar **Crear un icono en el escritorio**.
4. Al terminar, se abre **vendese Configuration**. Si no se abre, use **Menú Inicio → vendese Configuration**.

> El instalador no pide permisos de administrador y no modifica archivos del sistema.

### Paso 3 — Configurar la base de datos (una sola PC)

Para una sola caja, deje la opción que viene marcada.

1. En la pestaña **Database**, verifique que el motor sea **SQLite** (el motor por defecto).
2. Pulse **Test**. Debe responder que la conexión es correcta.
3. Pestaña **General**: revise el **nombre de máquina** (identifica esta caja en cierres y reportes).
4. Pestaña **Locale**: el idioma por defecto es **español (`es_ES`)**.
5. Pulse **Guardar** y cierre la ventana.

> **¿Varias cajas o una base compartida?** No use SQLite. Vea la sección 4.2 (MariaDB, MySQL o PostgreSQL).

### Paso 4 — Abrir vendese por primera vez

1. **Menú Inicio → vendese** (o el icono del Escritorio).
2. Si la base está vacía, aparecerá un aviso de que **no existe una base de datos inicializada**. Elija **Sí**.
3. Espere a que el sistema cree las tablas, roles, usuarios y plantillas. No cierre la ventana.
4. Ingrese con el usuario **`Administrator`** (sin contraseña).
5. **Cambie la contraseña ahora:** **Mantenimiento → Personas**.
6. Configure impuestos, categorías, productos, logotipo y plantillas de ticket.

> **No elimine** los registros predeterminados: categoría `CATEGORY STANDARD`, producto `xxx999` e impuestos `TAX EXEMPT` / `TAX STANDARD`. Puede renombrarlos, pero no borrarlos.

### Paso 5 — Hacer la primera copia de seguridad

Antes de cargar datos reales, haga una copia de la base y de la configuración:

- **Base SQLite:** cierre vendese y copie el archivo `unicentaopos.db` del directorio de datos (o la carpeta `unicentaopos-database` completa).
- **Configuración:** copie `%USERPROFILE%\unicentaopos.properties` y `%USERPROFILE%\.unicentaopos.key`.

Guarde la copia en un pendrive, NAS o nube. El detalle está en la sección 10.

### Lista de verificación rápida

| ✔ | Comprobación |
|---|---|
| ☐ | El instalador terminó y existe `%LOCALAPPDATA%\vendese\vendese.jar` |
| ☐ | Existe `%LOCALAPPDATA%\vendese\runtime\bin\javaw.exe` (Java incluido) |
| ☐ | **vendese Configuration → Test** conecta correctamente |
| ☐ | El POS abre y el título muestra `vendese - 3.97.0` |
| ☐ | `Administrator` tiene una contraseña nueva |
| ☐ | Hay una copia de seguridad de la base y de `.unicentaopos.key` |

> **Si el instalador que descargaste es anterior y no incluye Java**, seguí el **Anexo C** para instalarlo manualmente. El POS también puede usar un Java del sistema si existe.

---

## 2. Requisitos y descargas oficiales

### 2.1 Descargas

| Herramienta | Cuándo se necesita | Enlace oficial |
|---|---|---|
| **Instalador de vendese (Windows)** | Siempre, en Windows | https://github.com/marcelompz/vendese/releases/latest |
| **Paquete portable (ZIP)** | Linux/macOS o Windows sin instalador | https://github.com/marcelompz/vendese/releases/latest (archivo `*_bin.zip`) |
| **Java 17 (Eclipse Temurin)** | Solo si usás el ZIP, Linux/macOS o un instalador antiguo | https://adoptium.net/temurin/releases/?version=17 |
| **MariaDB** | Varias cajas o base compartida (recomendado) | https://mariadb.org/download/ |
| **MySQL 8** | Alternativa a MariaDB | https://dev.mysql.com/downloads/ |
| **Apache Ant** | Solo para compilar desde el código fuente | https://ant.apache.org/bindownload.cgi |
| **Inno Setup 6** | Solo para generar el instalador `.exe` | https://jrsoftware.org/isdl.php |
| **Jaspersoft Studio** | Opcional, para editar facturas/reportes `.jrxml` | https://community.jaspersoft.com/download-jaspersoft/community-edition/ |
| **PDFCreator** | Opcional, para probar la factura preimpresa sin papel | https://www.pdfforge.org/pdfcreator |

> **Descarga directa de Java 17 por sistema:** en la página de Adoptium elegí **Operating System**, **Architecture** y **Package Type: JDK**. Para Windows, el archivo `.msi`; para Linux, el `.tar.gz`; para macOS, el `.pkg` o `.tar.gz`. Elegí **JDK** (no solo JRE) si querés editar reportes Jasper, porque necesitan `javac`.

### 2.2 Requisitos

- **Sistema operativo:** Windows 10/11, Linux o macOS.
- **Java:** el instalador de Windows **incluye Java 17**. En Linux/macOS, o si usás el ZIP portable, instalá **JDK 17 LTS** o superior. Desde la línea `3.93.0` se requiere Java 17+: **Java 8 ya no está soportado** y el proyecto compila bytecode Java 17.
- **Disco:** ~800 MB para la aplicación, Java incluido y la base inicial.
- **Pantalla:** se recomienda táctil de 15" o mayor (mínimo 1024×768).
- **Periféricos:** lector de códigos, impresora de tickets y cajón portamonedas según el comercio.

### 2.3 Qué incluye el instalador de Windows

- La aplicación (`vendese.jar`), las librerías (`lib/`), los idiomas (`locales/`), los reportes (`reports/`) y las licencias.
- Un **runtime Java 17** en la carpeta `runtime\`, de 32 bits, para máxima compatibilidad con las DLL RXTX de 32 bits incluidas.
- Los accesos **vendese** y **vendese Configuration** en el Menú Inicio.
- **No** incluye la base de datos: SQLite se crea sola en el primer arranque.

> **Si necesitás Java de 64 bits** (por ejemplo, para otro uso), podés usar el ZIP portable y un JDK x64. En ese caso, definí `VENDESE_JAVA_HOME` o `JAVA_HOME` antes de abrir `start.bat`.

---

## 3. Instalación en Linux y otros entornos

`vendese` se distribuye como **paquete binario portátil** (`vendese_<versión>_bin.zip`). No hay instalador `.exe`: se descomprime y se ejecuta. Necesitás Java 17 o superior y un entorno gráfico (X11 o Wayland).

### 3.1 Comprobar Java

Abra una terminal y ejecute:

```bash
java -version
javac -version
```

Debe responder `17.x` o superior. Si `javac` no aparece, instalá el **JDK** completo, no solo el JRE.

### 3.2 Debian/Ubuntu

1. Instale Java y `unzip`:
   ```bash
   sudo apt update
   sudo apt install -y openjdk-17-jdk unzip
   ```
   > Alternativa: Temurin 17 desde el repositorio oficial de Adoptium. Instrucciones: https://adoptium.net/installation/linux/
2. Descargue el ZIP desde https://github.com/marcelompz/vendese/releases/latest (archivo `*_bin.zip`).
3. Descomprima y ejecute:
   ```bash
   mkdir -p "$HOME/vendese"
   unzip ~/Descargas/vendese_*_bin.zip -d "$HOME/vendese"
   cd "$HOME/vendese"
   chmod +x start.sh configure.sh
   ./configure.sh
   ./start.sh
   ```
4. Si querés instalarlo para todos los usuarios:
   ```bash
   sudo mkdir -p /opt/vendese
   sudo unzip ~/Descargas/vendese_*_bin.zip -d /opt/vendese
   sudo chown -R "$USER":"$USER" /opt/vendese
   chmod +x /opt/vendese/start.sh /opt/vendese/configure.sh
   /opt/vendese/configure.sh
   /opt/vendese/start.sh
   ```
5. **Puertos serie** (balanza, impresora, visor): agregue su usuario al grupo `dialout` y cierre sesión:
   ```bash
   sudo usermod -aG dialout "$USER"
   ```
   Verifique el dispositivo con `ls -l /dev/ttyUSB0` o `/dev/ttyS0`.

### 3.3 Fedora/RHEL

1. Instale Java (JDK, incluye `javac`) y `unzip`:
   ```bash
   sudo dnf install -y java-17-openjdk java-17-openjdk-devel unzip
   ```
2. Descargue y descomprima el ZIP igual que en Debian/Ubuntu:
   ```bash
   mkdir -p "$HOME/vendese"
   unzip ~/Descargas/vendese_*_bin.zip -d "$HOME/vendese"
   cd "$HOME/vendese"
   chmod +x start.sh configure.sh
   ./configure.sh
   ./start.sh
   ```
3. **SELinux:** si instalaste en `/opt/vendese` y el sistema bloquea la ejecución, ejecutá:
   ```bash
   sudo restorecon -Rv /opt/vendese
   ```
4. **Puertos serie:** el grupo suele ser `dialout` (en algunas versiones, `uucp`). Verifique con `ls -l /dev/ttyUSB0` y agregue su usuario al grupo correspondiente.
5. **Firewall (solo si esta PC es el servidor de base de datos):**
   ```bash
   sudo firewall-cmd --permanent --add-service=mysql
   sudo firewall-cmd --reload
   ```

### 3.4 Linux genérico o servidor

Para cualquier otra distribución (Arch, openSUSE, Alpine con glibc, etc.):

1. Instale un **JDK 17 LTS** y `unzip` con el gestor de paquetes de su distribución. Si no está en los repositorios, descargue Temurin desde https://adoptium.net/temurin/releases/?version=17.
2. Descomprima el ZIP en `/opt/vendese` o en `$HOME/vendese` y asigne permisos:
   ```bash
   chmod +x start.sh configure.sh
   ```
3. Ejecute `./configure.sh` y luego `./start.sh`.
4. **Acceso directo en el escritorio:** cree `~/.local/share/applications/vendese.desktop`:
   ```ini
   [Desktop Entry]
   Type=Application
   Name=vendese
   Comment=Punto de venta
   Exec=/opt/vendese/start.sh
   Icon=/opt/vendese/vendese.png
   Terminal=false
   Categories=Office;PointOfSale;
   ```
5. **Inicio automático:** copie ese archivo a `~/.config/autostart/` (cree la carpeta si no existe).
6. **Servidor de base de datos:** el POS es una aplicación gráfica. Si esta PC solo va a hospedar la base, instalá MariaDB/MySQL y configurá las cajas para conectarse por red (sección 4.2). No hace falta instalar vendese en el servidor.
7. **Arranque manual desde otra carpeta:** `start.sh` usa rutas relativas a su propia carpeta, así que podés ejecutarlo con la ruta completa (`/opt/vendese/start.sh`) sin cambiar de directorio.

### 3.5 macOS (opcional)

1. Instale Java 17:
   ```bash
   brew install --cask temurin@17
   ```
2. Descargue el ZIP, descomprímalo y ejecute:
   ```bash
   unzip ~/Downloads/vendese_*_bin.zip -d "$HOME/vendese"
   cd "$HOME/vendese"
   chmod +x start.sh configure.sh
   ./configure.sh
   ./start.sh
   ```
3. Si usás puertos serie, verificá que las librerías de `lib/Mac_OS_X/` estén presentes. Para periféricos USB genéricos puede hacer falta un driver del fabricante.

---

## 4. Preparación de la base de datos

### 4.1 SQLite (por defecto)

No requiere instalación ni pasos previos. En el primer arranque la aplicación crea la base SQLite en el directorio de datos por defecto (`unicentaopos.db` dentro de `unicentaopos-database`); las bases SQLite de versiones anteriores normalizan su esquema de forma idempotente al arrancar (`SQLiteSchemaMigrator`). Si la versión anterior usaba Derby (retirado en `3.93.0`), migre la base a SQLite u otro motor soportado antes de actualizar (ver §9.3).

Ventajas: cero administración, ideal para una caja. Limitación: **un solo proceso** puede abrir la base a la vez (no compartir ese archivo por red).

### 4.2 MariaDB o MySQL (servidor local o varias cajas)

Se recomienda **MariaDB** por su menor consumo; para **MySQL 8** el procedimiento es idéntico. Antes de iniciar `vendese`, instale el servidor y cree una **base vacía** y un usuario con permisos sobre ella. **No cree tablas manualmente**: la aplicación ejecuta el script de creación en el primer arranque.

1. Instale el servidor:
   - **Windows:** instalador MSI desde https://mariadb.org/download/ (marque *Use UTF8 as default server's character set* y defina la contraseña de `root`).
   - **Debian/Ubuntu:** `sudo apt install mariadb-server` y luego `sudo mariadb-secure-installation`.
   - **Fedora/RHEL:** `sudo dnf install mariadb-server` y luego `sudo mariadb-secure-installation`.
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

> Al elegir **MySQL** en el desplegable, el asistente precarga `mysql-connector-j-8.4.0.jar` con `com.mysql.cj.jdbc.Driver` (autenticación moderna `caching_sha2_password`). Las instalaciones antiguas cuyo `db.driverlib` apunta al JAR legacy `mysql-connector-java-5.1.26-bin.jar` (ya no incluido desde diciembre de 2026) se remapean automáticamente al conector moderno al arrancar; la clase legacy `com.mysql.jdbc.Driver` sigue disponible en el JAR 8.4.0.

### 4.3 Otros motores disponibles

| Motor | Librería en `lib/` | Observaciones |
|---|---|---|
| PostgreSQL | `postgresql-42.7.7.jar` | Compatible con `scram-sha-256`; el JAR legacy 9.2 fue eliminado en la modernización de drivers de diciembre de 2026. |
| Oracle 11g Express | `ojdbc6.jar` | Requiere servidor Oracle. |
| HSQLDB | `hsqldb.jar` | **No recomendado**: el driver 2.x tiene un error conocido al leer campos BLOB. |
| SQLite (por defecto) | `sqlite-jdbc-3.45.0.0.jar` | `db.engine=SQLite`, `org.sqlite.JDBC`, URL `jdbc:sqlite:<ruta>.db`, sin usuario/contraseña. Las bases SQLite de 3.86.x se normalizan de forma idempotente al arrancar (`SQLiteSchemaMigrator`), haga copia previa. |

> **Importante — `db.driverlib`:** por seguridad, el POS solo carga drivers JDBC que estén **dentro de la carpeta de la aplicación** (`lib\`). Si mueve o reinstala la aplicación y la ruta anterior ya no existe o apunta a otra carpeta, `vendese` usa automáticamente el JAR del mismo nombre empaquetado en su propio `lib\` (deja un aviso `WARNING` en el log) y la conexión sigue funcionando. Si usa un driver distinto, vuelva a seleccionarlo en **vendese Configuration** (o edite `db.driverlib` a mano; véase la sección 5.1). Para permitir un driver externo, agregue `db.driverlib.allowexternal=true` en `unicentaopos.properties` (no recomendado).

---

## 5. Configuración detallada

Ejecute la configuración con:

- **Windows:** Menú Inicio → **vendese Configuration**, o `%LOCALAPPDATA%\vendese\configure.bat`.
- **Linux / macOS:** `./configure.sh`.

La configuración se guarda en `unicentaopos.properties`, dentro del directorio personal:

- **Windows:** `%USERPROFILE%\unicentaopos.properties`
- **Linux / macOS:** `$HOME/unicentaopos.properties`

*(También puede pasar una ruta alternativa de archivo `.properties` como argumento a `start.bat`/`start.sh`.)*

### 5.1 Pestaña Database

1. Seleccione el motor en el desplegable: `MySQL` (sirve para **MariaDB** y **MySQL**), `PostgreSQL`, `Oracle 11g Express`, `HSQLDB` o `SQLite`.
2. Al elegir un motor se autocompletan **librería del driver** (`db.driverlib`), **clase** (`db.driver`) y **URL** (`db.URL`).
3. Ingrese **usuario** y **contraseña** y pulse **Test** para confirmar la conexión.
4. **Edición manual de `unicentaopos.properties`:** las rutas de Windows se escapan con `\` y `:`. Ejemplo SQLite:
   ```properties
   db.driverlib=C\:\\Users\\Marcelo\\AppData\\Local\\vendese\\lib\\sqlite-jdbc-3.45.0.0.jar
   db.driver=org.sqlite.JDBC
   db.URL=jdbc\:sqlite\:C\:\\Users\\Marcelo\\unicentaopos-database\\unicentaopos.db
   ```
   La contraseña se guarda cifrada con el prefijo `crypt:` y la clave local `.unicentaopos.key`; no la escriba en texto plano.

### 5.2 Pestaña General

- **Nombre de máquina** (`machine.hostname`): identifica la caja en cierres, reportes y propiedades.
- Modo de pantalla (`window` o `fullscreen`), bolsa de tickets (`standard`, `simple` o `restaurant`) y apariencia visual (*Look & Feel*).

### 5.3 Pestaña Locale

El idioma predeterminado es **español (`es_ES`)**. Aquí puede cambiarlo junto con los formatos numéricos, de fecha y moneda. Los textos del sistema provienen de `locales/`; para agregar traducciones, copie y edite los bundles `*_es.properties`.

**Instalar otro idioma incluido.** Cada carpeta `locales/<Idioma>/` (por ejemplo `locales/English/`, `locales/Portuguese/` o `locales/Spanish/`) trae los archivos listos para copiar:

1. Copie los `.properties` de `locales/<Idioma>/locales/` a la carpeta `locales/` de la instalación. El POS carga los bundles desde esa carpeta raíz (está en el classpath); los de las subcarpetas no se leen directamente.
2. Si `locales/<Idioma>/reports/` contiene traducciones de reportes, copie su contenido en `reports/` conservando la ruta (`reports/com/openbravo/reports/`).
3. Reinicie el POS y elija el idioma en **vendese Configuration → Locale**. Si falta un bundle o un reporte para ese idioma, se usa el valor por defecto en inglés.

> La guía heredada de uniCenta sobre locales está en `docs/manual/Locales Guide v1.pdf` (solo en el repositorio).

### 5.4 Periféricos y configuración de ticket

- **Impresora de tickets:** `screen` (muestra el ticket en pantalla, ideal para pruebas), impresora del sistema, ESC/POS o JavaPOS.
- **Visor de cliente**, **cajón portamonedas**, **balanza** y **lector de códigos**.
- **Diseño de ticket** en *Mantenimiento → Recursos → Plantillas*.

### 5.5 Pagos

- Método/pasarela (`external` por defecto).
- Lector de banda magnética si aplica.

### 5.6 Sistema

- **Instancia única** (`machine.uniqueinstance=true`): evita abrir dos veces el POS en el mismo equipo; usa RMI enlazado a `127.0.0.1:1099`.

### 5.7 Actualizaciones

- Desactivadas por defecto (`update.enabled=false`). Si las habilita, consultan los lanzamientos del repositorio mediante HTTPS.

### 5.8 Factura preimpresa (opcional)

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

### 5.9 Novedades de uso (3.83.3 a 3.83.7)

- **Buscador por teclado (3.83.3):** en la pantalla de venta, `F2` o `Ctrl+F` abren el buscador de productos.
- **Buscador sin filtro de stock (3.83.4):** por defecto muestra productos con y sin stock; puede filtrar por stock manualmente.
- **Total y pago resaltados (3.83.5):** el total del ticket y los campos de la ventana de pago usan fondo **verde fluor** con texto negro y tipografía 2 pt mayor.
- **Denominaciones PYG (3.83.5):** con moneda PYG (`format.currency` con `G.`), la ventana de pago muestra botones de billetes (100.000–2.000) y monedas (1.000–50) con imágenes.
- **Factura Jasper (3.83.6):** factura preimpresa con diseño visual (ver 5.8).
- **Ajustes PYG y buscador (3.83.7):** moneda PYG por defecto sin céntimos (`'G.' #,##0`), denominaciones PYG fijas en el pago, Cambio con fondo amarillo, total más grande y `Ctrl+F` enfoca el campo **Nombre**.

### 5.10 Importación de datos (CSV)

En **Utilidades → Herramientas → Importar**:

- **Importar Archivo CSV (productos):** además del mapeo de columnas habitual, si el CSV incluye una columna de ruta de fotografía (encabezado `image`, `imagen`, `foto`, `photo`, `path` o `ruta`), el sistema valida que el archivo exista y sea una imagen legible y la adjunta al producto. Las rutas relativas se resuelven contra la carpeta del CSV; si una imagen no se puede cargar, se avisa al final (el producto se importa igual).
- **Importar Clientes CSV:** nuevo panel que reconoce automáticamente las columnas por su encabezado (`name`/`nombre`, `taxid`/`ruc`/`nif`, `address`/`direccion`, `phone`/`telefono`, `email`, `notes`/`notas`, `city`, `postal`, `country`, `firstname`, `lastname`, `searchkey`). Descarta registros sin nombre y omite duplicados por RUC/NIF o nombre. La etiqueta de impuesto del cliente ahora es **RUC**.

---

## 6. Primer arranque, usuarios y datos iniciales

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

## 7. Compilar desde el código fuente

Requisitos: **JDK 17 o superior** y **Apache Ant**. El proyecto se compila con `source/target 17`.

```bash
git clone https://github.com/marcelompz/vendese.git
cd vendese
ant -f build.xml clean test dist
```

Esto genera:

- `build/jar/vendese.jar`
- `build/dist/vendese_3.97.0_bin.zip` (paquete listo para usar)
- `build/dist/vendese_3.97.0_src.zip` (código fuente empaquetado)

Pruebas unitarias: **58 suites / 298 tests** (JUnit 4, ejecutadas con `org.junit.runner.JUnitCore`; no requieren `ant-junit.jar`). El target `test` publica además la cobertura JaCoCo informativa en `build/coverage/` (HTML, CSV y XML) y el build normaliza `vendese.jar` y los ZIP de `build/dist/` para ser reproducible (mismo SHA-256 en ejecuciones consecutivas).

Para generar el instalador `.exe` de Windows con Inno Setup 6:

```cmd
ant -f build.xml installer.windows -Dinnosetup="C:\Program Files (x86)\Inno Setup 6"
```

Alternativa en una PC Windows con JDK 17, Ant e Inno Setup 6 instalados (detecta las herramientas, compila, prueba y genera el `.exe`; lo ejecuta al final salvo `/NORUN`):

```cmd
build-installer-windows.bat
```

> En la VM Windows 10 headless del proyecto, seguí el paso a paso de [`docs/manual/VM-WIN10-INTERACCION.md`](docs/manual/VM-WIN10-INTERACCION.md#5-generar-el-binarioinstalador-de-windows-paso-a-paso): primero hay que publicar una copia exacta de `git HEAD` en el share (`vendese-rebrand-src`) y después ejecutar `VENDESE_CLEAN_INSTALL_VM.bat` (flujo completo) o `BUILD_WINDOWS_VM_ONLY.bat` (solo ZIPs + `.exe`, sin instalar).

El target descarga automáticamente **Temurin JDK 17 x86** (~180 MB) y lo incluye en el `.exe`; el resultado queda en `build/dist/vendese_3.97.0_windows_setup.exe`. Opciones útiles:

```cmd
rem Usar Java de 64 bits dentro del instalador
ant -f build.xml installer.windows -Dwindows.jdk.arch=x64 -Dinnosetup="C:\Program Files (x86)\Inno Setup 6"

rem Generar un instalador que use el Java del sistema (sin runtime incluido)
ant -f build.xml installer.windows -Dskip.jdk.bundle=true -Dinnosetup="C:\Program Files (x86)\Inno Setup 6"

rem Preparar solo los archivos del instalador, sin ejecutar Inno Setup
ant -f build.xml stage.installer
```

> No use los targets BitRock (`installer.pos.*`); el build vigente es el único `build.xml` (Ant clásico, consolidado el 2026-12-15; antes `build_working.xml` + wrapper).

---

## 8. Instalación desatendida y varias cajas

### 8.1 Instalador silencioso

```cmd
vendese_3.97.0_windows_setup.exe /VERYSILENT /SUPPRESSMSGBOXES /NORESTART /SP-
```

Se instala por usuario en `%LOCALAPPDATA%\vendese`, **incluye Java** y **no** pide elevación. Para registrar un log:

```cmd
vendese_3.97.0_windows_setup.exe /VERYSILENT /SUPPRESSMSGBOXES /NORESTART /SP- /LOG="%TEMP%\vendese_install.log"
```

### 8.2 Desinstalación

- **Configuración → Aplicaciones → vendese → Desinstalar**, o
- `%LOCALAPPDATA%\vendese\unins000.exe`.

La desinstalación **no borra** la configuración ni la base de datos, que viven en el perfil del usuario.

### 8.3 Varias cajas con una sola base

1. Monte MariaDB en una PC o servidor (sección 4.2).
2. Instale `vendese` en cada caja.
3. En cada caja, configure la misma URL, usuario y contraseña, y un **`machine.hostname` distinto** por terminal.
4. Los cierres y reportes consolidados se obtienen desde cualquier caja con rol Administrador.

---

## 9. Actualización y migración

### 9.1 Actualización desde versiones anteriores

- Las migraciones de esquema son **estrictamente secuenciales** (`3.70` → `3.80` → `3.81` → `3.82` → `3.83.7` → `3.86.4` → `3.87.0` → `3.87.1` → `3.87.2` → `3.92.0` → `3.93.0` → `3.95.0` → `3.96.0` → `3.97.0`).
- Haga siempre una **copia de seguridad completa** de la base de datos y de `unicentaopos.properties` / `.unicentaopos.key` antes de actualizar.
- Al iniciar la nueva versión contra una base compatible anterior, la aplicación lee la versión en la tabla `APPLICATIONS` y solicita confirmación para ejecutar `*-upgrade-<versión>.sql`.
- Un cambio de `PATCH` sin cambios de esquema (como `3.87.0` o `3.87.2`) requiere un script `*-upgrade-<versión_anterior>.sql` cuando cambia la cadena de versiones en `APPLICATIONS`, que actualiza el marcador de versión (para `3.87.0` el script es `*-upgrade-3.86.4.sql`; para `3.87.1`, `*-upgrade-3.87.0.sql` y `*-upgrade-3.87.1.sql`, ambos con los cambios de esquema de FE y Compras; `3.87.2` no añade cambios de esquema respecto a `3.87.1`). SQLite además normaliza su esquema legacy en el arranque mediante `SQLiteSchemaMigrator`.

### 9.2 Reinstalar o mover la aplicación

Si reinstala en otra carpeta, `db.driverlib` puede quedar apuntando a la instalación anterior (por ejemplo `C:\unicenta\lib\sqlite-jdbc-3.45.0.0.jar` o `lib\mysql-connector-j-8.4.0.jar`). Si el archivo ya no existe o está fuera de la carpeta instalada, la aplicación toma el JAR equivalente de su propio `lib\` y la conexión sigue funcionando. Si aparece `driver library does not exist` con un driver que no viene incluido, abra **vendese Configuration → Database** y vuelva a seleccionar la librería (o corrija la ruta a mano).

### 9.3 Migración entre motores de base de datos

Para migrar datos (por ejemplo, de SQLite a MariaDB/MySQL o a PostgreSQL):

- **Windows:** ejecute `Migrate.bat`.
- **Linux/macOS:** la herramienta gráfica es `com.openbravo.pos.migrate.JFrmMigrate`. Ejecútela con Java usando el mismo `CLASSPATH` de `start.sh`:
  ```bash
  java -cp "vendese.jar:lib/*:locales:reports" com.openbravo.pos.migrate.JFrmMigrate
  ```
  O ejecute directamente `./migrate.sh` (reescrito el 2026-12-15 reutilizando el classpath de `start.sh`).

---

## 10. Copias de seguridad

Respalde **la base de datos** y **tres archivos** del directorio personal (`%USERPROFILE%` en Windows, `$HOME` en Linux/macOS).

### 10.1 Base de datos

| Motor | Cómo respaldar | Cómo restaurar |
|---|---|---|
| SQLite (por defecto) | Cerrar el POS y copiar `unicentaopos.db` (o la carpeta `unicentaopos-database` completa). | Cerrar el POS y copiar el archivo de respaldo sobre `unicentaopos.db` (o la carpeta completa). |
| MariaDB / MySQL | `mariadb-dump -u root -p unicentaopos > respaldo.sql` (o `mysqldump`). | `mariadb -u root -p unicentaopos < respaldo.sql`. |
| PostgreSQL | `pg_dump -U postgres unicentaopos > respaldo.sql`. | `pg_restore -U postgres -d unicentaopos respaldo.dump` (formato custom) o `psql -U postgres -d unicentaopos -f respaldo.sql` (formato SQL). |

> **Nota PostgreSQL:** si el dump se hizo con `-Fc` (formato custom), use `pg_restore`. Si se hizo como SQL plano, use `psql`. En ambos casos, la base de destino debe existir antes de restaurar.

### 10.2 Archivos críticos

- `unicentaopos.properties` — configuración de la terminal y credenciales cifradas.
- `.vendese.key` — clave local **AES-128-GCM** para descifrar las contraseñas guardadas (`crypt:`). **Sin este archivo los secretos cifrados no se pueden recuperar.** Las versiones anteriores guardan `.unicentaopos.key`; el fallback no destructivo sigue leyéndolo durante la migración.
- `.unicentaopos.instance` — token de instancia local.

> Recomendación: guarde las copias fuera del equipo (pendrive, NAS o nube) y etiquételas con la fecha. Antes de actualizar, migrar de motor o probar sobre datos reales, haga un respaldo adicional.

---

## 11. Solución de problemas

- **`'java' is not recognized...` / `No se encontro Java 17 o superior (javaw.exe)`:**
  - **Windows con instalador:** verifique que exista `%LOCALAPPDATA%\vendese\runtime\bin\javaw.exe`. Si falta, reinstale el `.exe` más reciente (incluye Java).
  - **Windows con ZIP o instalador antiguo:** instale JDK 17 (Temurin) y configure `JAVA_HOME` + `PATH` como en el **Anexo C**. Abra una consola **nueva** después de cambiar las variables.
  - **Linux/macOS:** instalá el JDK 17 y verificá con `java -version` y `javac -version`. Si Java está en otra ruta, definí `JAVA_HOME` antes de `./start.sh`.
  - Para verificar la ruta que usará el POS en Windows:
    ```cmd
    echo %JAVA_HOME%
    where java
    ```
- **`Database driver library is outside the application directory`:**
  Es el mensaje de versiones anteriores a `3.83.6`. Desde `3.83.6` la aplicación usa el JAR del mismo nombre que trae su propio `lib\` cuando la ruta configurada quedó fuera (por ejemplo `C:\unicenta\lib\sqlite-jdbc-3.45.0.0.jar`). Si el error persiste, el `.jar` del driver debe estar dentro de `lib\` de la aplicación instalada: vuelva a seleccionarlo en **vendese Configuration**, o agregue `db.driverlib.allowexternal=true` en `unicentaopos.properties` (no recomendado).
- **Error al conectar con MariaDB/MySQL:** confirme que el servicio esté iniciado, el puerto `3306` abierto en el firewall y que el usuario tenga permisos sobre esa base. Pruebe con `mariadb -u vendese -p -h IP` desde la caja.
- **La aplicación no abre o se cierra de inmediato:**
  Ejecute `start.bat` desde una consola para ver la excepción. Si ya hay otra instancia (`machine.uniqueinstance=true`, RMI en `127.0.0.1:1099`), ciérrela primero.
- **Al instalar, SmartScreen bloquea el `.exe`:** **Más información → Ejecutar de todas formas**. Es esperable en instaladores sin firma comercial; verifique el origen del archivo.
- **El splash o los logos no aparecen:** confirme que existan `vendese_splash.png`, `vendese.png` y `vendese.ico` en la carpeta de instalación. En instalaciones antiguas (ZIP descomprimido a mano) pueden faltar; reinstale con el `.exe`.
- **Acceso a puertos serie en Linux:** agregue su usuario al grupo con permisos sobre `/dev/ttyS*` o `/dev/ttyUSB*` (`dialout`/`uucp`) y cierre sesión.
- **Puerto serie en Windows con RXTX:** el instalador incluye un runtime Java **x86** que funciona con las DLL de `lib/Windows/i368-mingw32` (32 bits). Si usás el ZIP portable con un Java x64, instalá un JDK x86 y definí `VENDESE_JAVA_HOME` apuntando a él.
- **Error con HSQLDB al abrir Ventas:** el driver HSQLDB 2.x falla al leer BLOB. Use SQLite o MariaDB/MySQL.

---

## 12. Catálogo desde CabralShop (utilidad de datos)

`scraper_catalogo.py` (movido fuera de este repositorio el 2026-12-15, Fase 1.3 de `PLAN-AJUSTES-2026-12-15`; ya no se versiona acá) genera un catálogo listo para importar en el POS usando el entorno virtual de Python del repositorio:

```bash
.venv/bin/python scraper_catalogo.py
```

Salidas en `salida_catalogo/` (tampoco versionadas; viven junto a la herramienta fuera del repo):

- `catalogo_pos_import.csv`: columnas `name`, `reference`, `barcode`, `buy`, `sell` y `category` para el menú **Utilidades → Herramientas → Importar CSV → Importar Archivo CSV**. Los nombres, referencias y códigos de barras son únicos.
- `catalogo.csv` y `catalogo.json`: exportación completa con URLs de categoría, producto e imagen.
- `imagenes/`: fotos descargadas. El importador CSV de `@vendese` no importa imágenes; esta carpeta queda como referencia.
- `IMPORTAR_EN_VM.txt`: pasos para copiar e importar el catálogo en una VM con Windows 10.

El sitio no publica precios, por lo que `buy` y `sell` se generan en `0`: complételos antes de importar o ajústelos después desde **Productos**. El paquete `catalogo_cabral_para_vm.zip` (fuera del repo desde el 2026-12-15) reúne todos los archivos para trasladarlos a la VM.

---

## 13. Anexo A — Rutas y archivos importantes

| Elemento | Windows | Linux / macOS |
|---|---|---|
| Aplicación instalada | `%LOCALAPPDATA%\vendese` | carpeta donde descomprimió el ZIP |
| Programa principal | `vendese.jar` | `vendese.jar` |
| Java incluido (solo instalador Windows) | `%LOCALAPPDATA%\vendese\runtime\` | — |
| Arranque | `start.bat` | `./start.sh` |
| Configuración | `configure.bat` | `./configure.sh` |
| Configuración guardada | `%USERPROFILE%\unicentaopos.properties` | `$HOME/unicentaopos.properties` |
| Clave de secretos | `%USERPROFILE%\.vendese.key` (fallback `.unicentaopos.key`) | `$HOME/.vendese.key` (fallback `.unicentaopos.key`) |
| Token de instancia | `%USERPROFILE%\.unicentaopos.instance` | `$HOME/.unicentaopos.instance` |
| Base SQLite | `%USERPROFILE%\unicentaopos-database` | `$HOME/unicentaopos-database` |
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

## 15. Anexo C — Instalar Java manualmente (solo si hace falta)

El instalador de Windows **ya incluye Java 17**. Este anexo es para el ZIP portable, Linux/macOS o instaladores antiguos.

### Windows (JDK 17 Temurin)

1. Abra https://adoptium.net/temurin/releases/?version=17
2. Elija **Operating System: Windows**, **Architecture: x64** (o **x86** si el equipo o los periféricos serie son de 32 bits), **Package Type: JDK** y **Version: 17 - LTS**.
3. Descargue el archivo `.msi` y ejecútelo.
4. En **Custom Setup**, deje habilitadas las opciones **Set JAVA_HOME variable** y **Add to PATH**.
5. **Next** → **Install** → **Finish**.
6. Abra una consola **nueva** y verifique:
   ```cmd
   java -version
   echo %JAVA_HOME%
   ```

**Si `java` no se reconoce:**

1. **Windows + R** → `sysdm.cpl` → **Enter**.
2. Pestaña **Opciones avanzadas** → **Variables de entorno…**
3. En **Variables de usuario**:
   - **Nueva…** → Nombre: `JAVA_HOME` → Valor: la ruta del JDK, por ejemplo `C:\Program Files\Eclipse Adoptium\jdk-17.0.21.1-hotspot`.
   - Seleccione **Path** → **Editar…** → **Nuevo** → `%JAVA_HOME%\bin` → **Aceptar**.
4. Cierre y vuelva a abrir la consola.

> **No use `setx PATH "%PATH%;..."`.** Mezcla el `PATH` de la máquina con el del usuario y lo trunca a 1024 caracteres, lo que puede romper otros programas.

> **Para forzar un Java concreto en vendese (sin tocar el sistema):** abra una consola y ejecute `set VENDESE_JAVA_HOME=C:\ruta\al\jdk` antes de `start.bat`. Los scripts priorizan `VENDESE_JAVA_HOME`, luego el runtime incluido en `runtime\`, luego `JAVA_HOME`, `PATH` y las carpetas habituales.

### Linux

- **Debian/Ubuntu:** `sudo apt install openjdk-17-jdk`
- **Fedora/RHEL:** `sudo dnf install java-17-openjdk java-17-openjdk-devel`
- **Temurin (cualquier distribución):** https://adoptium.net/temurin/releases/?version=17

Verifique con `java -version` y `javac -version`.

### macOS

```bash
brew install --cask temurin@17
java -version
javac -version
```

### ¿Por qué JDK y no solo JRE?

Los reportes y la factura Jasper (`*.jrxml`) se recompilan en tiempo de ejecución y necesitan `javac`. Si usás solo un JRE, el POS funciona, pero la compilación de reportes puede fallar.

---

**Autor del fork:** Marcelo Pesallaccia (`@marcelompz`) — https://github.com/marcelompz/vendese
**Basado en:** uniCenta oPOS por Jack Gerrard
