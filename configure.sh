#!/bin/sh
#    uniCenta oPOS Touch Friendly Point of Sale designed for Touch Screen
#    Copyright (c) 2009-2014 uniCenta & previous Openbravo POS works
#    http://sourceforge.net/projects/unicentaopos
#
#    This file is part of uniCenta oPOS.
#
#    uniCenta oPOS is free software: you can redistribute it and/or modify
#    it under the terms of the GNU General Public License as published by
#    the Free Software Foundation, either version 3 of the License, or
#    (at your option) any later version.
#
#    uniCenta oPOS is distributed in the hope that it will be useful,
#    but WITHOUT ANY WARRANTY; without even the implied warranty of
#    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
#    GNU General Public License for more details.
#
#    You should have received a copy of the GNU General Public License
#    along with uniCenta oPOS.  If not, see <http://www.gnu.org/licenses/>.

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
CP="$APPJAR:$DIRNAME/locales/:$DIRNAME/lib/swingx-all-1.6.4.jar:$DIRNAME/lib/swing-layout-1.0.4.jar:$DIRNAME/lib/trident.jar:$DIRNAME/lib/substance.jar:$DIRNAME/lib/substance-swingx.jar"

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

# Java 17 modules need explicit opens for legacy Swing/Substance reflection.
JAVA9_OPTS=""
if "$JAVA_BIN" --add-opens java.base/java.lang=ALL-UNNAMED -version >/dev/null 2>&1; then
    JAVA9_OPTS="--add-opens java.base/java.lang=ALL-UNNAMED --add-opens java.base/java.util=ALL-UNNAMED --add-opens java.desktop/java.awt=ALL-UNNAMED"
fi

"$JAVA_BIN" $JAVA9_OPTS -cp "$CP" -Dswing.defaultlaf=javax.swing.plaf.metal.MetalLookAndFeel -Djava.io.tmpdir="$JAVA_TMP" com.openbravo.pos.config.JFrmConfig
