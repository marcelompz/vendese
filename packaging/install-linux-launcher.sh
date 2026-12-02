#!/bin/sh
# Genera e instala el lanzador .desktop de vendese para Linux.
# Uso:  ./packaging/install-linux-launcher.sh
# Crea ~/.local/share/applications/vendese.desktop (y copia al escritorio si existe)
# con rutas absolutas al start.sh y al icono, e instala el icono en el tema hicolor.
set -e

APPDIR=$(cd "$(dirname "$0")/.." && pwd)
ICON="$APPDIR/vendese.png"
[ -f "$ICON" ] || ICON="$APPDIR/src-beans/com/openbravo/images/vendese_128.png"
if [ ! -f "$ICON" ]; then
    echo "ERROR: no se encontro un icono (vendese.png / vendese_128.png)" >&2
    exit 1
fi
if [ ! -f "$APPDIR/start.sh" ]; then
    echo "ERROR: no se encontro $APPDIR/start.sh" >&2
    exit 1
fi

DESKTOP_DIR="$HOME/.local/share/applications"
ICON_DIR="$HOME/.local/share/icons/hicolor/256x256/apps"
mkdir -p "$DESKTOP_DIR" "$ICON_DIR"
cp "$ICON" "$ICON_DIR/vendese.png"

cat > "$DESKTOP_DIR/vendese.desktop" <<EOF
[Desktop Entry]
Type=Application
Name=vendese
Comment=vendese POS - Touch Friendly Point Of Sale
Exec=$APPDIR/start.sh
Icon=$ICON_DIR/vendese.png
Terminal=false
Categories=Office;Finance;
StartupNotify=true
EOF

chmod +x "$APPDIR/start.sh" "$DESKTOP_DIR/vendese.desktop"
if [ -d "$HOME/Desktop" ]; then
    cp "$DESKTOP_DIR/vendese.desktop" "$HOME/Desktop/vendese.desktop"
    chmod +x "$HOME/Desktop/vendese.desktop"
fi
echo "Lanzador instalado: $DESKTOP_DIR/vendese.desktop"