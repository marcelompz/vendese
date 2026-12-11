# Interacción headless con la VM Windows 10 (`win10`)

Guía para operar la VM **sin visor VNC (Remmina)**, directamente desde la
terminal Linux. Todo lo que se ve en pantalla se lee por **OCR**, y el teclado/ratón
se inyecta con `vncdo` (vncdotool).

> Filosofía: la VM se maneja como una caja negra a la que se le pulsa teclas y se le
> hacen *capturas*; el OCR nos "devuelve la vista". Para transferir ficheros se usa el
> **carpeta compartida** (Samba), no el portapapeles.

---

## 1. Arquitectura en 30 segundos

| Pieza | Valor | Qué es |
|-------|-------|--------|
| Hipervisor | `virsh --connect qemu:///system` | libvirt/KVM local |
| Dominio | `win10` | la VM Windows 10 |
| Consola VNC | `127.0.0.1:5900` (display `:0`, según `domdisplay`) | `virsh domdisplay win10` → `vnc://127.0.0.1:0` |
| Cliente VNC | `/home/marcelompz/vncenv/bin/vncdo` | envía teclas/ratón, captura PNG |
| OCR | `/home/marcelompz/vncenv/bin/python` + `rapidocr_onnxruntime` | convierte PNG → texto con coordenadas |
| Share | `/opt/vms/compartidos` ↔ `\\192.168.122.1\compartidos` | intercambio de ficheros Linux↔VM |
| Script de build | `VENDESE_CLEAN_INSTALL_VM.bat` (en el share) | build+test+instalador+instalación (9 pasos) |
| Logs | `vendese_clean_install.log`, `.summary` (en el share) | salida del batch |

El helper `vmwin10.sh` (junto a este manual) envuelve todo lo anterior.

---

## 2. Ciclo de vida (libvirt)

```bash
virsh --connect qemu:///system domstate win10        # running | shut off
virsh --connect qemu:///system domdisplay win10      # p. ej. vnc://127.0.0.1:0 (puerto 5900)
virsh --connect qemu:///system reboot win10          # reinicio (mantiene estado)
virsh --connect qemu:///system start win10           # arrancar si está apagada
virsh --connect qemu:///system shutdown win10        # apagado ACPI (si el SO lo acepta)
virsh --connect qemu:///system destroy win10         # apagado "duro" (como tirar del cable)
```

Esperar a que vuelva a estar `running` tras un reinicio:

```bash
virsh --connect qemu:///system reboot win10 2>&1 | tail -2
for i in $(seq 1 20); do
  s=$(virsh --connect qemu:///system domstate win10 2>/dev/null | tr -d '\n')
  [ "$s" = "running" ] && { echo "running after ${i}0s"; break; }
  sleep 10
done
```

---

## 3. Ver la pantalla sin verla (OCR)

`vncdo ... capture` guarda un PNG; el OCR lo lee y devuelve **texto + bounding box**
`[x0,y0]-[x1,y1]`. Con esas coordenadas sabes *dónde* pinchar.

```bash
cd /tmp/opencode
/home/marcelompz/vncenv/bin/vncdo -s 127.0.0.1::5900 capture net2.png >/dev/null 2>&1
/home/marcelompz/vncenv/bin/python - <<'PY'
from rapidocr_onnxruntime import RapidOCR
res, _ = RapidOCR()('/tmp/opencode/net2.png')
print('NO_TEXT' if not res else '\n'.join(
    f'{t}\t[{int(min(p[0] for p in b))},{int(min(p[1] for p in b))}]-'
    f'[{int(max(p[0] for p in b))},{int(max(p[1] for p in b))}]'
    for b, t, _ in res)[:1800])
PY
```

Salida típica (menú Inicio con `cmd` visible):

```
This PC	[9,42]
...
cmd	[12,698]
 Shut down	[274,699]
7:17 AM	[962,731]
```

→ `cmd` está en `[12,698]`; para lanzarlo: `move 60 330 click 1` (o pinchar su bbox).

Con el helper es una línea:

```bash
./vmwin10.sh screen            # captura + OCR
./vmwin10.sh click 60 330      # pincha "cmd"
./vmwin10.sh screen cmd1       # verifica
```

---

## 4. Teclado y ratón (vncdo)

```bash
S=127.0.0.1::5900
V=/home/marcelompz/vncenv/bin/vncdo

$V -s $S move 320 503 click 1          # mover + clic izqdo
$V -s $S type "cmd"                    # escribir texto
$V -s $S key enter                     # tecla especial
$V -s $S key ctrl-c                    # combinación
$V -s $S capture shot.png              # captura
$V -s $S pause 6                       # esperar (segundos)
```

### Atajos de teclado válidos (`key`)

`enter tab esc space delete up down left right home end super ctrl alt shift`
(`ctrl-c`, `ctrl-v`… combinaciones con `-`). `KEYMAP` **no** trae `win`, `bar`,
`backslash`, `asciitilde`, `colon`, `at`, `bracketleft/right`, `pageup/down`.

### Teclas "problemáticas" (`_`, `|`, `~`, `:`, `@`)

`vncdo type` envía `_` como `-` y tampoco lee `stdin` con `type -` (para `stdin` es `typefile -`). Dos vías:

1. **Helper `vmwin10.sh` (`write` / `type` / `run`)**: convierte `_` a `key shift-minus` y `run` envía `esc` previo por si la consola quedó en modo *Select*.
2. **keysym / combinación explícita**: `vncdo -s $S key shift-minus` para `_` (y `typefile -` si se pasa un archivo/`stdin`).

Para rutas UNC del share, `type` sí escribe `\` correctamente (`\\192.168.122.1\...`); usar `vmwin10.sh run <bat>` o `type` con `\` duplicados y `shift-minus` para `_`.

---

## 5. Lanzar el build/instalación (flujo completo)

El batch `VENDESE_CLEAN_INSTALL_VM.bat` del share hace los 9 pasos (JDK/Ant/ISCC →
kill POS → backup → sync fuentes → `ant clean test dist` → instalador Inno → desinstalar
→ instalar → verificar). Se lanza **dentro** de la VM:

```bash
# 1) abrir cmd.exe por el menú Inicio
./vmwin10.sh cmd
# 2) ejecutar el batch del share (requiere la consola ya abierta)
./vmwin10.sh run VENDESE_CLEAN_INSTALL_VM
# 3) seguir el progreso desde Linux (sin tocar la VM)
./vmwin10.sh progress
./vmwin10.sh log tail
./vmwin10.sh summary
```

`progress` filtra `STEP/OK/ERROR/WARN/VERSION/FINAL_RC` y `OK (N tests)`. El final
correcto es `FINAL_RC=0` y `OK - vendese X.Y.Z instalado ...`.

> Gotcha: antes de `rmdir` del `SRC` el propio `cmd` no debe tener ese directorio como
> cwd → el batch hace `cd /d "%TEMP%"` (ya parcheado).

---

## 6. Intercambio de ficheros (share Samba)

- **Linux → VM**: copia a `/opt/vms/compartidos/` y desde la VM se ve en
  `\\192.168.122.1\compartidos\`.
- **VM → Linux**: la VM escribe en `\\192.168.122.1\compartidos\...` y aparece en el
  share local (así salen `vendese_clean_install.log`, `.summary`, `vm-backup\...`).

No hace falta portapapeles ni arrastrar: el share es el puente.

---

## 7. Acceso a disco/registro sin arrancar la VM (guestfish)

Si se instalan `libguestfs-tools` / `virt-win-reg`, se puede inspeccionar el disco
**apagada** sin GUI:

```bash
command -v guestfish virt-win-reg virt-cat virt-ls   # comprobar si están
virt-ls -l -d win10 /Windows/System32/config         # listar ficheros del disco
virt-win-reg --unsafe win10 'HKLM\SOFTWARE\Microsoft\Windows NT\CurrentVersion' ProductName
virt-cat -d win10 /Windows/System32/drivers/etc/hosts
```

> En esta máquina **no** están instalados ahora mismo (el `command -v` sale vacío); se
> documentan como interfaz disponible si se añaden.

---

## 8. Recetas rápidas (copiar/pegar)

```bash
# ¿está viva?
virsh --connect qemu:///system domstate win10

# ver menú Inicio y leerlo
cd /tmp/opencode && /home/marcelompz/vncenv/bin/vncdo -s 127.0.0.1::5900 capture s.png
/home/marcelompz/vncenv/bin/python -c "from rapidocr_onnxruntime import RapidOCR as R;print('\n'.join(f'{t} [{int(min(p[0] for p in b))},{int(min(p[1] for p in b))}]' for b,t,_ in (R()(  's.png')[0] or [])))"

# abrir cmd y lanzar el batch, luego ver progreso
./vmwin10.sh cmd && ./vmwin10.sh run VENDESE_CLEAN_INSTALL_VM && ./vmwin10.sh progress
```

---

## 9. Helper `vmwin10.sh`

```bash
./vmwin10.sh state | start | reboot | stop | shutdown | display
./vmwin10.sh screen [name]      # captura + OCR
./vmwin10.sh ocr <png>
./vmwin10.sh click X Y | move X Y | type TEXT | key KEY | write TEXT(stdin)
./vmwin10.sh cmd                # abre cmd.exe por menú Inicio
./vmwin10.sh run <bat>          # ejecuta <bat>.bat del share en la consola abierta
./vmwin10.sh log [n] | summary | progress [n]
```

Variables configurables al inicio del script: `SERVER` (display VNC), `SHARE`, `SHOTDIR`.