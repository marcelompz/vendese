#!/bin/sh
#    @vendese oPOS Touch Friendly Point of Sale designed for Touch Screen
#    Copyright (C) 2026-2027 @vendese
#    http://
#
#    This file is part of @vendese oPOS.
#
#    @vendese oPOS is free software: you can redistribute it and/or modify
#    it under the terms of the GNU General Public License as published by
#    the Free Software Foundation, either version 3 of the License, or
#    (at your option) any later version.
#
#    @vendese oPOS is distributed in the hope that it will be useful,
#    but WITHOUT ANY WARRANTY; without even the implied warranty of
#    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
#    GNU General Public License for more details.
#
#    You should have received a copy of the GNU General Public License
#    along with @vendese oPOS.  If not, see <http://www.gnu.org/licenses/>.

# Herramienta gráfica de migración entre motores de BD (JFrmMigrate).
# Reescrito el 2026-12-15 (Fase 1 de PLAN-AJUSTES-2026-12-15): el script anterior
# estaba corrupto (todo en una línea y $DIRNAME/libjasperreports sin "/").
# Reutiliza exactamente el classpath y la detección de JDK de start.sh;
# solo cambia la clase principal. Uso: ./migrate.sh [args de AppConfig]

DIRNAME=$(dirname "$0")
APPJAR="$DIRNAME/vendese.jar"
if [ ! -f "$APPJAR" ]; then
    APPJAR="$DIRNAME/unicentaopos.jar"
fi

# SQLite JDBC native library is extracted at runtime to java.io.tmpdir;
# prefer a dedicated writable temp dir beside the app, falling back to the
# system temp when the app directory is not writable.
APP_TMP="$DIRNAME/tmp"
if mkdir -p "$APP_TMP" 2>/dev/null; then
    JAVA_TMP="$APP_TMP"
else
    JAVA_TMP="${TMPDIR:-/tmp}"
fi
CP="$APPJAR"
CP=$CP:$DIRNAME/lib/jasperreports-4.5.1.jar
CP=$CP:$DIRNAME/lib/jcommon-1.0.15.jar
CP=$CP:$DIRNAME/lib/jfreechart-1.0.12.jar
CP=$CP:$DIRNAME/lib/jdt-compiler-3.1.1.jar
CP=$CP:$DIRNAME/lib/commons-beanutils-1.8.3.jar
CP=$CP:$DIRNAME/lib/commons-digester-2.1.jar
CP=$CP:$DIRNAME/lib/iText-2.1.7.jar
CP=$CP:$DIRNAME/lib/poi-3.8-20120326.jar
CP=$CP:$DIRNAME/lib/barcode4j-2.0.jar
CP=$CP:$DIRNAME/lib/commons-codec-1.4.jar
CP=$CP:$DIRNAME/lib/velocity-1.7-dep.jar
CP=$CP:$DIRNAME/lib/oro-2.0.8.jar
CP=$CP:$DIRNAME/lib/commons-collections-3.2.1.jar
CP=$CP:$DIRNAME/lib/commons-lang-2.4.jar
CP=$CP:$DIRNAME/lib/bsh-core-2.0b4.jar
CP=$CP:$DIRNAME/lib/RXTXcomm.jar
CP=$CP:$DIRNAME/lib/jpos1121.jar
CP=$CP:$DIRNAME/lib/swingx-all-1.6.4.jar
CP=$CP:$DIRNAME/lib/slf4j-api-1.5.8.jar
CP=$CP:$DIRNAME/lib/slf4j-log4j12-1.5.8.jar
CP=$CP:$DIRNAME/lib/reload4j-1.2.26.jar
CP=$CP:$DIRNAME/lib/swing-layout-1.0.4.jar
CP=$CP:$DIRNAME/lib/trident.jar
CP=$CP:$DIRNAME/lib/substance.jar
CP=$CP:$DIRNAME/lib/substance-swingx.jar

# Modern JDBC drivers (scram-sha-256 / caching_sha2_password).
CP=$CP:$DIRNAME/lib/postgresql-42.7.7.jar
CP=$CP:$DIRNAME/lib/mariadb-java-client-3.5.3.jar
CP=$CP:$DIRNAME/lib/mysql-connector-j-8.4.0.jar

# Apache Axis SOAP libraries.
CP=$CP:$DIRNAME/lib/axis.jar
CP=$CP:$DIRNAME/lib/jaxrpc.jar
CP=$CP:$DIRNAME/lib/saaj.jar
CP=$CP:$DIRNAME/lib/wsdl4j-1.5.1.jar
CP=$CP:$DIRNAME/lib/commons-discovery-0.4.jar
CP=$CP:$DIRNAME/lib/commons-logging-1.1.jar
CP=$CP:$DIRNAME/locales/
CP=$CP:$DIRNAME/reports/

# Select the library folder
case "`uname -s`" in
    Linux)
    case "`uname -m`" in
    i686) LIBRARYPATH=/lib/Linux/i686-unknown-linux-gnu;;
    ia64) LIBRARYPATH=/lib/Linux/ia64-unknown-linux-gnu;;
    x86_64|amd64) LIBRARYPATH=/lib/Linux/x86_64-unknown-linux-gnu;;
    esac;;
    SunOS)
    case "`uname -m`" in
    sparc32) LIBRARYPATH=/Solaris/sparc-solaris/sparc32-sun-solaris2.8;;
    sparc64) LIBRARYPATH=/Solaris/sparc-solaris/sparc64-sun-solaris2.8;;
    esac;;
Darwin) LIBRARYPATH=/lib/Mac_OS_X;;
CYGWIN*|MINGW32*) LIBRARYPATH=/lib/Windows/i368-mingw32;;
esac
# Locate Java 17+ independent of the environment:
# VENDESE_JAVA_HOME, then bundled runtime/tmp-jdk17 next to the app,
# then JAVA_HOME, and finally java on PATH.
JAVA_BIN=""
JAVA_HOME_DIR=""
for CANDIDATE in "$VENDESE_JAVA_HOME" "$DIRNAME/runtime" "$DIRNAME/jre" "$DIRNAME/tmp-jdk17" "$DIRNAME/../tmp-jdk17" "$JAVA_HOME"; do
    if [ -n "$CANDIDATE" ] && [ -x "$CANDIDATE/bin/java" ]; then
        JAVA_BIN="$CANDIDATE/bin/java"
        JAVA_HOME_DIR="$CANDIDATE"
        break
    fi
done
if [ -z "$JAVA_BIN" ]; then
    JAVA_BIN=java
fi
if [ -n "$JAVA_HOME_DIR" ]; then
    PATH="$JAVA_HOME_DIR/bin:$PATH"
    export PATH
fi
if ! command -v "$JAVA_BIN" >/dev/null 2>&1; then
    echo "No se encontro Java 17 o superior. Coloque un JDK 17+ en runtime/ junto a vendese o defina JAVA_HOME." >&2
    exit 1
fi
JAVA_VERSION_LINE=$("$JAVA_BIN" -version 2>&1 | sed -n '1s/.*version "\([^"]*\)".*/\1/p')
JAVA_VERSION_MAJOR=${JAVA_VERSION_LINE%%.*}
case "$JAVA_VERSION_MAJOR" in
    ''|*[!0-9]*) ;;
    *)
        if [ "$JAVA_VERSION_MAJOR" -lt 17 ]; then
            echo "Se requiere Java 17 o superior (se encontro Java $JAVA_VERSION_LINE)." >&2
            exit 1
        fi
        ;;
esac

# Java 17 modules need explicit opens for legacy Swing/Substance/Jasper reflection.
JAVA9_OPTS=""
if "$JAVA_BIN" --add-opens java.base/java.lang=ALL-UNNAMED -version >/dev/null 2>&1; then
    JAVA9_OPTS="--add-opens java.base/java.lang=ALL-UNNAMED --add-opens java.base/java.util=ALL-UNNAMED --add-opens java.desktop/java.awt=ALL-UNNAMED"
fi

# start herramienta de migración @vendese (JFrmMigrate)
"$JAVA_BIN" $JAVA9_OPTS -cp "$CP" -Dswing.defaultlaf=javax.swing.plaf.metal.MetalLookAndFeel -Djava.library.path=$DIRNAME$LIBRARYPATH -Ddirname.path=$DIRNAME/ -Djava.io.tmpdir="$JAVA_TMP" com.openbravo.pos.migrate.JFrmMigrate "$@"
