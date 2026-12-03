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

DIRNAME=`dirname $0`
APPJAR="$DIRNAME/vendese.jar"
if [ ! -f "$APPJAR" ]; then
    APPJAR="$DIRNAME/unicentaopos.jar"
fi
CP="$APPJAR:$DIRNAME/locales/:$DIRNAME/lib/substance.jar"

# Allow JAVA_HOME to select JDK 8/17 while keeping Java 7 bytecode.
JAVA_BIN=java
if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    JAVA_BIN="$JAVA_HOME/bin/java"
    PATH="$JAVA_HOME/bin:$PATH"
    export PATH
fi
if ! command -v "$JAVA_BIN" >/dev/null 2>&1; then
    echo "No se encontro Java 8 o 17. Instale un JDK o defina JAVA_HOME." >&2
    exit 1
fi

# JDK 9+ needs explicit opens for legacy Swing/Substance reflection.
JAVA9_OPTS=""
if "$JAVA_BIN" --add-opens java.base/java.lang=ALL-UNNAMED -version >/dev/null 2>&1; then
    JAVA9_OPTS="--add-opens java.base/java.lang=ALL-UNNAMED --add-opens java.base/java.util=ALL-UNNAMED --add-opens java.desktop/java.awt=ALL-UNNAMED"
fi

"$JAVA_BIN" $JAVA9_OPTS -cp "$CP" -Dswing.defaultlaf=javax.swing.plaf.metal.MetalLookAndFeel com.openbravo.pos.config.JFrmConfig
