@echo off
rem =====================================================================
rem  vendese - genera ZIPs (bin/src) + instalador .exe en la VM Win10
rem  sin desinstalar ni instalar el POS.
rem
rem  Antes de ejecutarlo, desde Linux publicar el HEAD actual en el share:
rem    rm -rf /opt/vms/compartidos/vendese-rebrand-src
rem    mkdir -p /opt/vms/compartidos/vendese-rebrand-src
rem    git archive HEAD | tar -x -C /opt/vms/compartidos/vendese-rebrand-src
rem
rem  Uso desde CMD de la VM:
rem    //192.168.122.1/compartidos/BUILD_WINDOWS_VM_ONLY.bat
rem
rem  Salida en C:\vendese-install-src\build\dist\ y copia en el share.
rem =====================================================================
setlocal enabledelayedexpansion

set "SHARE=\\192.168.122.1\compartidos"
set "SRC=C:\vendese-install-src"
set "LOG=%SHARE%\vendese_build_windows.log"
set "SUMMARY=%SHARE%\vendese_build_windows.summary"
set "APPVER="

del "%SUMMARY%" >nul 2>&1
> "%LOG%" echo === VENDESE BUILD WINDOWS %DATE% %TIME% ===
call :main >> "%LOG%" 2>&1
set "RC=!errorlevel!"
echo FINAL_RC=!RC! >> "%LOG%"
if not "!RC!"=="0" (
    >> "%SUMMARY%" echo FAIL rc=!RC! - ver vendese_build_windows.log
) else (
    >> "%SUMMARY%" echo OK - ver vendese_build_windows.log
)
>> "%SUMMARY%" echo.
type "%LOG%" | findstr /i "STEP OK FAIL ERROR WARN VERSION FINAL_RC" >> "%SUMMARY%"
endlocal
exit /b 0

:main
echo.
echo STEP 1/5 - sincronizar fuentes actuales desde el share
rem Evita que el propio cmd tenga como cwd el directorio a borrar.
cd /d "%TEMP%"
if exist "%SRC%" rmdir /s /q "%SRC%"
if exist "%SRC%" (
    timeout /t 3 /nobreak >nul
    rmdir /s /q "%SRC%" >nul 2>&1
)
if exist "%SRC%" (
    echo ERROR: no se pudo limpiar %SRC%
    exit /b 1
)
mkdir "%SRC%"
robocopy "%SHARE%\vendese-rebrand-src" "%SRC%" /E /R:1 /W:1
if errorlevel 8 (
    echo ERROR: fallo la copia de fuentes
    exit /b 1
)
cd /d "%SRC%"
if not exist "%SRC%\build.xml" (
    echo ERROR: no se copio build.xml
    exit /b 1
)
echo SRC=%SRC%

rem Version objetivo tomada de AppLocal.java para no quedar desfasada.
for /f "tokens=2 delims==" %%V in ('findstr /c:"APP_VERSION = " "%SRC%\src-pos\com\openbravo\pos\forms\AppLocal.java"') do set "APPVER=%%V"
set APPVER=!APPVER:"=!
set APPVER=!APPVER:;=!
set APPVER=!APPVER: =!
if not defined APPVER (
    echo ERROR: no se pudo leer APP_VERSION de AppLocal.java
    exit /b 1
)
echo VERSION=!APPVER!

echo.
echo STEP 2/5 - detectar Inno Setup 6
set "INNOSETUP="
if exist "%LOCALAPPDATA%\InnoSetup6\ISCC.exe" set "INNOSETUP=%LOCALAPPDATA%\InnoSetup6"
if not defined INNOSETUP if exist "%ProgramFiles(x86)%\Inno Setup 6\ISCC.exe" set "INNOSETUP=%ProgramFiles(x86)%\Inno Setup 6"
if not defined INNOSETUP if exist "%LOCALAPPDATA%\Programs\Inno Setup 6\ISCC.exe" set "INNOSETUP=%LOCALAPPDATA%\Programs\Inno Setup 6"
if not defined INNOSETUP if exist "C:\tools\Inno Setup 6\ISCC.exe" set "INNOSETUP=C:\tools\Inno Setup 6"
if not defined INNOSETUP (
    echo ERROR: no se encontro Inno Setup 6 ^(ISCC.exe^)
    exit /b 1
)
echo INNOSETUP=!INNOSETUP!

echo.
echo STEP 3/5 - ant clean test dist + installer.windows
call "%SRC%\build-installer-windows.bat" /NORUN
if errorlevel 1 (
    echo ERROR: fallo build-installer-windows.bat
    exit /b 1
)

echo.
echo STEP 4/5 - verificar artefactos
set "BIN=%SRC%\build\dist\vendese_!APPVER!_bin.zip"
set "SRCZIP=%SRC%\build\dist\vendese_!APPVER!_src.zip"
set "EXE=%SRC%\build\dist\vendese_!APPVER!_windows_setup.exe"
if not exist "!BIN!" (
    echo ERROR: no se genero vendese_!APPVER!_bin.zip
    exit /b 1
)
if not exist "!SRCZIP!" (
    echo ERROR: no se genero vendese_!APPVER!_src.zip
    exit /b 1
)
if not exist "!EXE!" (
    echo ERROR: no se genero vendese_!APPVER!_windows_setup.exe
    exit /b 1
)
echo OK vendese_!APPVER!_bin.zip
echo OK vendese_!APPVER!_src.zip
for %%S in ("!EXE!") do echo OK %%~nxS %%~zS bytes

echo.
echo STEP 5/5 - copiar artefactos al share
copy /y "!BIN!" "%SHARE%\" >nul
copy /y "!SRCZIP!" "%SHARE%\" >nul
copy /y "!EXE!" "%SHARE%\" >nul
if errorlevel 1 (
    echo ERROR: fallo la copia al share
    exit /b 1
)
echo OK copiados a %SHARE%
exit /b 0
