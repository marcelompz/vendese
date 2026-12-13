# PLAN-INSTALACION-AUTONOMA-JAVA-2026-12-03 — Instalador de Windows autónomo y guía de instalación simplificada

- **ID:** `PLAN-INSTALACION-AUTONOMA-JAVA-2026-12-03`
- **Dominio:** `infra` (empaquetado / instalación / documentación)
- **Estado:** `cerrado`
- **Versión objetivo:** `3.83.8` (PATCH de la línea 3.83; sin cambios de esquema)
- **Fecha:** `2026-12-03`

## 1. Objetivo y alcance

Reducir la fricción de instalación para una persona sin conocimientos técnicos:

1. **Windows:** que el `.exe` sea autónomo e incluya Java, de modo que el usuario solo descargue el instalador desde GitHub Releases y haga clic en Siguiente/Instalar/Finalizar.
2. **Documentación:** reescribir el README para que la guía de Windows no tenga un paso de Java y para que, después de Windows, haya una guía detallada de Linux (Debian/Ubuntu, Fedora/RHEL y Linux genérico/servidor).
3. **Descargas:** dejar enlaces oficiales de las herramientas previas (Temurin JDK 17, MariaDB/MySQL, Ant, Inno Setup) para quienes usen el ZIP portable, Linux/macOS o un instalador anterior.

**Fuera de alcance:**

- No se publica un release ni se cambia `AppLocal.APP_VERSION` sin autorización explícita. El plan queda en `en_progreso` y la versión `3.83.8` es la objetivo propuesta.
- No se empaqueta Java para Linux/macOS: el ZIP sigue siendo portable y la guía explica cómo instalar el JDK del sistema.
- No se modifica el esquema SQL ni se agregan scripts `*-upgrade-*.sql`.
- No se valida el `.exe` final en la VM Windows 10 dentro de este cambio (requiere Inno Setup/VM); queda como evidencia pendiente.

## 2. Archivos / módulos afectados

- `build_working.xml` — targets `prepare.jdk`, `verify.jdk`, `stage.jdk.runtime` y `stage.installer`; descarga de Temurin JDK 17 y copia del runtime a `stage/runtime`.
- `installer/vendese.iss` — instalador bilingüe español/inglés y textos de tareas; el payload recursivo ya incluye `runtime\`.
- `start.bat` y `configure.bat` — prioridad de `VENDESE_JAVA_HOME`, `runtime\bin\javaw.exe`, `jre\bin\javaw.exe`, `JAVA_HOME`, `PATH` y carpetas habituales.
- `start.sh` y `configure.sh` — soporte de `JAVA_HOME` en `configure.sh` y mensaje claro si no hay Java.
- `README.md` — guía de Windows sin paso de Java, tabla de descargas, guía detallada de Linux y Anexo C de instalación manual de Java.
- `ROADMAP.md`, `featurelist.json`, `docs/plans/ACTIVE.md` y `AGENTS.md` — registro y sincronización de la versión objetivo `3.83.8`.
- `ARCHITECTURE.md` — nota del instalador autónomo y del runtime incluido.

## 3. Pasos de implementación

1. Agregar a `build_working.xml` la descarga reproducible de **Temurin JDK 17** para Windows (por defecto `x86`, para compatibilidad con las DLL RXTX de 32 bits; `-Dwindows.jdk.arch=x64` para 64 bits).
2. Extraer el JDK en `build/cache/jdk-runtime` (sin la carpeta superior del ZIP) y copiarlo a `build/installerpos/stage/runtime` antes de invocar Inno Setup.
3. Permitir `-Dskip.jdk.bundle=true` para generar un instalador que use el Java del sistema.
4. Hacer que `start.bat`/`configure.bat` prefieran el runtime incluido y permitir el override explícito `VENDESE_JAVA_HOME`.
5. Agregar español como idioma por defecto del instalador y localizar las tareas/descripciones.
6. Reescribir el README: guía Windows en 5 pasos, tabla de descargas oficiales, guía Linux detallada (Debian/Ubuntu, Fedora/RHEL, genérico/servidor) y Anexo C de Java manual.
7. Sincronizar `ROADMAP.md`, `featurelist.json`, `ACTIVE.md`, `AGENTS.md` y `ARCHITECTURE.md`.
8. Ejecutar el build y las pruebas; preparar el stage del instalador y verificar que `runtime\bin\java.exe` exista.

## 4. Criterios de aceptación (DoD)

- [x] `ant -f build.xml clean test dist` termina en `BUILD SUCCESSFUL` con `OK (84 tests)`.
- [x] `ant -f build.xml prepare.jdk` descarga y prepara Temurin JDK 17.
- [x] `ant -f build.xml stage.installer` incluye `stage/runtime/bin/java.exe`, `javaw.exe` y `javac.exe`.
- [x] `README.md` permite instalar en Windows sin instalar Java y contiene enlaces oficiales de descarga.
- [x] `README.md` incluye guía detallada para Debian/Ubuntu, Fedora/RHEL y Linux genérico/servidor.
- [x] Sin cambios de esquema; no se agregan scripts `*-upgrade-*.sql`.
- [x] Generar el `.exe` con Inno Setup 6 (`ant -f build.xml installer.windows`) y validar instalación/arranque en VM Windows 10.
- [x] Bump autorizado de `AppLocal.APP_VERSION` a `3.83.8` y sincronización en `build_working.xml`, `installer/vendese.iss` y `README.md`; release `v3.83.8` publicado en GitHub con el instalador como asset.

## 5. Evidencia

- `ant -f build.xml clean test dist` con Temurin JDK 17.0.21.1+2 y Ant 1.10.14: `BUILD SUCCESSFUL`, `OK (84 tests)`.
- `ant -f build.xml prepare.jdk`: descarga `OpenJDK17U-jdk_x86-32_windows_hotspot_17.0.17_10.zip` (API Adoptium, 178 MB) y prepara `build/cache/jdk-runtime` (287 MB).
- `ant -f build.xml stage.installer`: copia 485 archivos a `build/installerpos/stage/runtime`; el stage completo ocupa ~359 MB.
- `ant -f build.xml stage.installer -Dskip.jdk.bundle=true`: no crea `stage/runtime` y no reutiliza un runtime cacheado de una compilación anterior (target `stage.jdk.runtime` separado).
- `build/cache/jdk-runtime/README-vendese-java.txt`: deja registrados origen, versión, URL y licencia del runtime incluido.
- Verificación de binarios: `stage/runtime/bin/java.exe`, `javaw.exe` y `javac.exe` existen.
- Bump de `AppLocal.APP_VERSION` a `3.83.8` sincronizado en `src-pos/com/openbravo/pos/forms/AppLocal.java`, `build_working.xml`, `installer/vendese.iss` y `README.md`.
- Instalador generado y validado en VM Windows 10: `vendese_3.83.8_windows_setup.exe` (217.655.071 bytes), instalación limpia `FINAL_RC=0`, stage con `runtime\bin\java.exe` y arranque con login OK.
- Release `v3.83.8` publicado en GitHub con el instalador como asset: https://github.com/marcelompz/vendese/releases/tag/v3.83.8. Rebuild del 2026-12-13 desde `main` (`f31c8d3`, incluye fallback legacy de rebranding fase 3); SHA-256 `7e8bd2915a51e491604a826e0ac6646b487509041b5c36f4f47299e1ec09fabf`.

## 6. Notas

- El runtime incluido es un **JDK completo** (no solo JRE) para que `javac` siga disponible para JasperReports.
- Se eligió **x86** por defecto porque funciona en Windows de 32 y 64 bits y coincide con las DLL RXTX de 32 bits de `lib/Windows/i368-mingw32`. En un equipo de 64 bits se puede generar el instalador con `-Dwindows.jdk.arch=x64`.
- El `README.md` y el código usan la versión `3.83.8`; el release final quedó cerrado con la generación del `.exe` en VM, su validación y la publicación en GitHub (`v3.83.8`). El asset se reconstruyó el 2026-12-13 para incluir la fase 3 del rebranding (fallback legacy no destructivo).
