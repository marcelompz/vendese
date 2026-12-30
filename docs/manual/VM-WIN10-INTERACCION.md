# Interacción headless con la VM Windows 10 (`win10`)

Guía para operar la VM **sin visor VNC (Remmina)**, directamente desde la
terminal Linux, y para **generar el binario/instalador de Windows paso a paso**.
Todo lo que se ve en pantalla se lee por **OCR**, y el teclado/ratón se inyecta
con `vncdo` (vncdotool).

> Filosofía: la VM se maneja como una caja negra a la que se le pulsen teclas y se le
> hacen *capturas*; el OCR nos "devuelve la vista". Para transferir ficheros se usa la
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
| Fuentes para la VM | `/opt/vms/compartidos/vendese-rebrand-src` → `C:\vendese-install-src` | **copia generada desde `git HEAD`**; nunca editar a mano |
| Script build completo | `VENDESE_CLEAN_INSTALL_VM.bat` (en el share) | build+test+instalador+instalación (9 pasos) |
| Script solo build | `BUILD_WINDOWS_VM_ONLY.bat` (en `docs/manual/`, copiar al share) | build+test+ZIPs+`.exe`, sin instalar; copia artefactos al share |
| Logs completo | `vendese_clean_install.log`, `.summary` (en el share) | salida de `VENDESE_CLEAN_INSTALL_VM.bat` |
| Logs solo build | `vendese_build_windows.log`, `.summary` (en el share) | salida de `BUILD_WINDOWS_VM_ONLY.bat` |
| JDK 17 (VM) | `C:\Program Files\Eclipse Adoptium\jdk-17*` (o `JAVA_HOME`) | Temurin 17 detectado automáticamente por los batches |
| Ant (VM) | `C:\tools\apache-ant-1.10.14` | Apache Ant 1.10.14 ya instalado en la VM |
| Inno Setup (VM) | `%LOCALAPPDATA%\InnoSetup6\ISCC.exe` | copia portable del share; también se busca en Program Files |

> El `runtime` que queda en `%LOCALAPPDATA%\vendese\runtime` es el Java **empaquetado
> dentro del instalador**, no el JDK de compilación. El build limpio borra y reinstala
> `%LOCALAPPDATA%\vendese`; no uses ese `runtime` como `JAVA_HOME` para compilar.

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

Después de `start`/`reboot`, esperá a que Windows muestre el escritorio antes de
lanzar comandos por VNC (`./vmwin10.sh screen`).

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

### Teclas "problemáticas" (`\`, `:`, `%`, `_`, `|`, `~`, `@`)

`vncdo type` **no** puede escribir `\`, `:`, `%`, `|`, `~`, `@` (ni `win`, `pageup/down`).
Además, si se envían varias teclas rápidamente, pueden concatenarse en la consola de la VM.
Esto impide usar `set PATH=%PATH%;...`, `set JAVA_HOME=...` con `%CD%`, o rutas UNC con `\\`.

**Workarounds verificados:**

1. **Rutas UNC del share**: usar barras dobles con slash en vez de backslash:
   `//192.168.122.1/compartidos/archivo.bat` (Windows acepta `/` en rutas).
2. **Variables de entorno**: evitar `%` al escribir desde vncdo. Crear un `.bat` en el share
   con `set`/`setx` dentro, copiarlo a la VM y ejecutarlo. No usar `%CD%` ni `%PATH%` en
   comandos tecleados manualmente.
3. **Un comando a la vez**: tras cada `type`, esperar con `pause` (2-5 s) antes del `key enter`,
   para evitar que la siguiente orden se concatene con la salida del comando anterior.
4. **File Explorer tapa a CMD**: antes de teclear, cerrar Explorador de archivos (click en X
   superior derecha) o pinchar la barra de título de CMD para llevarlo al frente.
5. **Alt+F4 abre "Apagar Windows"**: pulsar `esc` para cancelar; no usar Alt+F4 para cerrar
   ventanas. Usar click en el botón X de la barra de título.
6. **Ejecutar un `.bat` del share**: usar el helper (`./vmwin10.sh run NOMBRE` sin `.bat`)
   o teclear la ruta completa con slash y Enter:
   `//192.168.122.1/compartidos/VENDESE_CLEAN_INSTALL_VM.bat` + `key enter`.

---

## 5. Generar el binario/instalador de Windows paso a paso

Hay dos flujos:

- **A. Build completo (recomendado para validar un release):** compila, pasa tests,
  genera `_bin.zip`, `_src.zip` y `_windows_setup.exe`, y además desinstala/instala/verifica
  en la VM.
- **B. Solo binarios/instalador:** compila, pasa tests y genera los ZIPs + `.exe`
  **sin tocar la instalación** de la VM; al final copia los artefactos al share.

> **Regla de oro:** los dos flujos compilan desde `C:\vendese-install-src`, que se
> sincroniza desde `/opt/vms/compartidos/vendese-rebrand-src`. Esa carpeta del share
> debe contener una copia exacta de `git HEAD`. Si queda una copia vieja o mezclada
> (por ejemplo, fuentes nuevos con tests viejos), los tests fallan y `dist`/Inno no
> se generan. **No edites archivos directamente en el share ni solo en la VM.**

### Paso 1 — En Linux: validar el código y ver la versión

```bash
cd /opt/vendese
git switch main
git pull --ff-only
ant -f build.xml test
grep -n 'APP_VERSION' src-pos/com/openbravo/pos/forms/AppLocal.java
```

Debe terminar con `BUILD SUCCESSFUL` y `OK (<N> tests)`.
Si los tests fallan en Linux, corregí el código antes de ir a la VM.
Anotá la versión de `APP_VERSION` (por ejemplo `3.97.0`): los artefactos se llaman
`vendese_<versión>_bin.zip`, `vendese_<versión>_src.zip` y
`vendese_<versión>_windows_setup.exe`.

### Paso 2 — En Linux: publicar una copia exacta de `HEAD` en el share

```bash
SRC_SHARE=/opt/vms/compartidos/vendese-rebrand-src
rm -rf "$SRC_SHARE"
mkdir -p "$SRC_SHARE"
git archive HEAD | tar -x -C "$SRC_SHARE"
```

`git archive HEAD` copia solo archivos versionados (sin `.git`, `build/`, `jdk/`,
`runtime/` ni restos de builds anteriores). Repetí este paso **cada vez** que cambie
el código, la versión o los tests. Para el flujo B, copiá también el batch auxiliar:

```bash
cp docs/manual/BUILD_WINDOWS_VM_ONLY.bat /opt/vms/compartidos/
```

### Paso 3 — Arrancar la VM y abrir CMD

```bash
cd /opt/vendese/docs/manual
./vmwin10.sh state
./vmwin10.sh start          # solo si está "shut off"; esperar el escritorio
./vmwin10.sh cmd            # abre cmd.exe desde el menú Inicio
./vmwin10.sh screen cmd     # confirmar que se ve el prompt
```

Si el Explorador de archivos tapa la consola, cerrarlo antes de ejecutar el batch.

### Paso 4A — Flujo completo (build + instalación)

El batch `VENDESE_CLEAN_INSTALL_VM.bat` ya está en el share y hace los 9 pasos:
detecta JDK/Ant/Inno → detiene POS → respalda configuración/BD → sincroniza fuentes
→ `ant clean test dist` → `installer.windows` → desinstala instalación previa →
instala en silencio → verifica versión y artefactos.

```bash
./vmwin10.sh run VENDESE_CLEAN_INSTALL_VM
./vmwin10.sh progress 30
./vmwin10.sh summary
```

Criterios de éxito (`vendese_clean_install.summary` / `.log`):

- `FINAL_RC=0`
- `OK (<N> tests)`
- `OK vendese_<versión>_bin.zip`
- `OK vendese_<versión>_windows_setup.exe <bytes> bytes`
- `OK version instalada <versión>`
- `OK - vendese <versión> instalado en C:\Users\Marcelo\AppData\Local\vendese`

Los artefactos quedan en `C:\vendese-install-src\build\dist\`. Para copiarlos al
share y verlos desde Linux:

```bash
cat > /opt/vms/compartidos/COPY_WINDOWS_DIST.bat <<'EOF'
@echo off
copy /y "C:\vendese-install-src\build\dist\vendese_*_bin.zip" "\\192.168.122.1\compartidos\" >nul
copy /y "C:\vendese-install-src\build\dist\vendese_*_src.zip" "\\192.168.122.1\compartidos\" >nul
copy /y "C:\vendese-install-src\build\dist\vendese_*_windows_setup.exe" "\\192.168.122.1\compartidos\" >nul
echo COPY_OK > "\\192.168.122.1\compartidos\copy-dist-result.txt"
EOF
./vmwin10.sh run COPY_WINDOWS_DIST
cat /opt/vms/compartidos/copy-dist-result.txt
```

### Paso 4B — Solo generar ZIPs y `.exe` (sin instalar)

Con `BUILD_WINDOWS_VM_ONLY.bat` copiado al share en el Paso 2:

```bash
./vmwin10.sh run BUILD_WINDOWS_VM_ONLY
cat /opt/vms/compartidos/vendese_build_windows.summary
tail -40 /opt/vms/compartidos/vendese_build_windows.log
```

El batch sincroniza las fuentes del share a `C:\vendese-install-src`, ejecuta
`build-installer-windows.bat /NORUN` (que hace `ant clean test dist` y
`installer.windows`), verifica y **copia automáticamente** al share:

- `/opt/vms/compartidos/vendese_<versión>_bin.zip`
- `/opt/vms/compartidos/vendese_<versión>_src.zip`
- `/opt/vms/compartidos/vendese_<versión>_windows_setup.exe`

Criterios de éxito: `FINAL_RC=0`, `OK (<N> tests)`, `OK vendese_<versión>_bin.zip`,
`OK vendese_<versión>_src.zip`, `OK vendese_<versión>_windows_setup.exe <bytes> bytes`
y `OK copiados a \\192.168.122.1\compartidos`.

> La primera compilación descarga/cachea **Temurin JDK 17** (~180 MB) para empaquetarlo
> dentro del `.exe`; la parte de Inno Setup puede tardar 15-30 minutos y dejar la
> pantalla sin cambios. Seguí el avance por el `.log`/`.summary`, no por OCR.

---

## 6. Intercambio de ficheros (share Samba)

- **Linux → VM**: copia a `/opt/vms/compartidos/` y desde la VM se ve en
  `\\192.168.122.1\compartidos\`.
- **VM → Linux**: la VM escribe en `\\192.168.122.1\compartidos\...` y aparece en el
  share local (así salen `vendese_clean_install.log`, `.summary`, `vm-backup\...` y
  los artefactos copiados por los batches).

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

# flujo completo en VM (tras publicar HEAD en el share)
cd /opt/vendese/docs/manual && ./vmwin10.sh cmd && ./vmwin10.sh run VENDESE_CLEAN_INSTALL_VM && ./vmwin10.sh progress 30

# solo binarios/instalador (sin instalar), tras publicar HEAD + copiar el batch
cd /opt/vendese/docs/manual && ./vmwin10.sh cmd && ./vmwin10.sh run BUILD_WINDOWS_VM_ONLY
cat /opt/vms/compartidos/vendese_build_windows.summary
ls -lh /opt/vms/compartidos/vendese_*_windows_setup.exe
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

---

## 10. Solución de problemas frecuentes

- **`FAILURES!!! Tests run: N, Failures: X` y `BUILD FAILED`, sin `build/dist`:**
  `ant clean test dist` aborta en `test` antes de ejecutar `dist`; por eso no hay
  `.exe` ni `_bin.zip`. Si en Linux `ant -f build.xml test` pasa, la copia del share
  está desactualizada o mezclada. Repetir el **Paso 2** (`git archive HEAD` completo)
  y volver a ejecutar. No desactivar tests ni copiar solo algunos archivos.
  Fallos típicos de copia vieja: `ArchitectureBudgetTest`, `ThreadingContractTest`,
  `DatabaseUpgradePlanTest` y `SQLiteSchemaMigrationTest`.
- **`BUILD_NO_EXE` / `dist_dir_missing`:** los scripts viejos miraban
  `C:\vendese-main`. El directorio correcto del flujo limpio es
  `C:\vendese-install-src` (y el log `vendese_clean_install.log` indica el paso exacto
  que falló).
- **`FINAL_RC=1`:** abrir `vendese_clean_install.summary` y buscar la primera línea
  `ERROR:` en `vendese_clean_install.log`; corregir la causa, resincronizar fuentes y
  repetir. No alcanza con mirar la última captura OCR.
- **La pantalla parece congelada durante Inno Setup:** es normal mientras empaqueta
  el JDK; comprobar tamaño/crecimiento de `vendese_clean_install.log` (flujo A) o
  `vendese_build_windows.log` (flujo B).
- **Error de versión (`BrandIdentityTest`, `build.xml`, instalador):** la versión debe
  estar sincronizada en `AppLocal.APP_VERSION`, `build.xml` e `installer/vendese.iss`
  antes de publicar `HEAD` en el share.
- **Problemas al tipear por `vncdo`:** usar los batches del share y el helper
  `vmwin10.sh run`/slash UNC; ver sección 4.
