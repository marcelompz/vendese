#!/usr/bin/env bash
# vmwin10.sh - Interaccion headless con la VM Windows 10 (win10) via libvirt + VNC.
# No requiere visor VNC (Remmina): usa vncdo (vncdotool) + OCR (RapidOCR).
# Documentacion: docs/manual/VM-WIN10-INTERACCION.md
set -u

VIRSH="virsh --connect qemu:///system"
VNCDO="/home/marcelompz/vncenv/bin/vncdo"
PY="/home/marcelompz/vncenv/bin/python"
SERVER="${VNCDO_SERVER:-127.0.0.1::5900}"          # VNC display (domdisplay win10)
SHARE="/opt/vms/compartidos"
SHOTDIR="/tmp/opencode"
LOG="$SHARE/vendese_clean_install.log"
SUMMARY="$SHARE/vendese_clean_install.summary"

mkdir -p "$SHOTDIR"

ocr() { # ocr <png>
  local img="$1"
  "$PY" - "$img" <<'PY'
import sys
from rapidocr_onnxruntime import RapidOCR
img = sys.argv[1]
res, _ = RapidOCR()(img)
if not res:
    print('NO_TEXT'); sys.exit(0)
out = []
for b, t, _ in res:
    x0 = int(min(p[0] for p in b)); y0 = int(min(p[1] for p in b))
    x1 = int(max(p[0] for p in b)); y1 = int(max(p[1] for p in b))
    out.append(f'{t}\t[{x0},{y0}]-[{x1},{y1}]')
print('\n'.join(out)[:1800])
PY
}

snap() { # snap [name] -> captura + OCR
  local name="${1:-shot}"
  local img="$SHOTDIR/$name.png"
  "$VNCDO" -s "$SERVER" capture "$img" >/dev/null 2>&1
  echo "== $img =="
  ocr "$img"
}

send_text() { # send_text <texto> [extra vncdo args...]
  local text="$1"; shift
  local -a args=()
  local rest="$text"
  while [[ "$rest" == *_* ]]; do
    local prefix="${rest%%_*}"
    [ -n "$prefix" ] && args+=(type "$prefix")
    args+=(key shift-minus)
    rest="${rest#*_}"
  done
  [ -n "$rest" ] && args+=(type "$rest")
  "$VNCDO" -s "$SERVER" "${args[@]}" "$@" >/dev/null 2>&1
}

case "${1:-help}" in
  state)    $VIRSH domstate win10 ;;
  start)    $VIRSH start win10 ;;
  reboot)   $VIRSH reboot win10 ;;
  stop)     $VIRSH destroy win10 ;;
  shutdown) $VIRSH shutdown win10 ;;
  display)  $VIRSH domdisplay win10 ;;

  screen)   snap "${2:-shot}" ;;
  ocr)      ocr "${2:?falta png}" ;;
  click)    "$VNCDO" -s "$SERVER" move "${2:?x}" "${3:?y}" click 1 >/dev/null 2>&1; echo "click ${2},${3}" ;;
  move)     "$VNCDO" -s "$SERVER" move "${2:?x}" "${3:?y}" >/dev/null 2>&1; echo "move ${2},${3}" ;;
  type)     send_text "${2:?texto}"; echo "typed" ;;
  key)      "$VNCDO" -s "$SERVER" key "${2:?tecla}" >/dev/null 2>&1; echo "key ${2}" ;;
  write)
    if [ $# -ge 2 ]; then
      send_text "$2"
    else
      send_text "$(cat)"
    fi
    echo "typed(stdin)"
    ;;

  # Abre el menu Inicio, escribe cmd y lo lanza (flujo Win10).
  cmd)
    "$VNCDO" -s "$SERVER" move 20 745 click 1 pause 2 type cmd pause 2 key enter >/dev/null 2>&1
    echo "cmd lanzado"; snap cmd ;;
  # Ejecuta un .bat del share dentro de la VM (requiere una consola abierta).
  run)
    "$VNCDO" -s "$SERVER" key esc pause 0.5 >/dev/null 2>&1
    send_text "\\\\192.168.122.1\\compartidos\\${2:?bat}.bat" pause 1 key enter
    echo "run ${2}"
    ;;

  log)      tail -n "${2:-20}" "$LOG" ;;
  summary)  cat "$SUMMARY" 2>/dev/null ;;
  progress) grep -aE '^(STEP|OK|ERROR|WARN|VERSION|FINAL_RC)|OK \([0-9]+ tests\)|BUILD ' "$LOG" 2>/dev/null | tail -n "${2:-15}" ;;

  help|*)
    cat <<'EOF'
vmwin10.sh - VM win10 headless (sin Remmina)
  state | start | reboot | stop | shutdown | display
  screen [name]        captura PNG + OCR
  ocr <png>            OCR de una captura existente
  click X Y | move X Y | type TEXT | key KEY | write TEXT(stdin)
  cmd                  abre cmd.exe por menu Inicio
  run <bat>            ejecuta <bat>.bat del share en la consola abierta
  log [n] | summary | progress [n]
Atajos: key enter|tab|esc|space|ctrl-c|delete|up|down|left|right|super
EOF
    ;;
esac