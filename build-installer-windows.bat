@echo off
rem =====================================================================
rem  vendese - genera el instalador Windows (.exe) en esta PC
rem
rem  Requisitos: JDK 8 o 17, Apache Ant 1.10.x, Inno Setup 6.
rem  El JDK que se empaqueta dentro del instalador se descarga solo
rem  (requiere Internet la primera vez).
rem
rem  Uso (desde la raiz del repo):
rem    build-installer-windows.bat           -> compila, genera .exe e instala
rem    build-installer-windows.bat /NORUN    -> solo genera el .exe
rem
rem  Salida: build\dist\vendese_<version>_windows_setup.exe
rem =====================================================================
setlocal enabledelayedexpansion
cd /d "%~dp0"

set "RUN_AFTER=1"
if /I "%~1"=="/NORUN" set "RUN_AFTER=0"
if /I "%~1"=="--no-run" set "RUN_AFTER=0"

echo.
echo === vendese - build instalador Windows ===
echo.

if not exist "build.xml" (
    echo ERROR: ejecute este .bat desde la raiz del repositorio vendese.
    exit /b 1
)

echo [1/4] Detectando JDK...
set "JAVAHOME="
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVAHOME=%JAVA_HOME%"
if not defined JAVAHOME for /f "delims=" %%D in ('dir /b /ad "C:\tools\jdk17*" 2^>nul') do if not defined JAVAHOME set "JAVAHOME=C:\tools\%%D"
if not defined JAVAHOME for /f "delims=" %%D in ('dir /b /ad "C:\tools\jdk8*" 2^>nul') do if not defined JAVAHOME set "JAVAHOME=C:\tools\%%D"
if not defined JAVAHOME for /f "delims=" %%D in ('dir /b /ad "%ProgramFiles%\Eclipse Adoptium\jdk-17*" 2^>nul') do if not defined JAVAHOME set "JAVAHOME=%ProgramFiles%\Eclipse Adoptium\%%D"
if not defined JAVAHOME for /f "delims=" %%D in ('dir /b /ad "%ProgramFiles%\Eclipse Adoptium\jdk-8*" 2^>nul') do if not defined JAVAHOME set "JAVAHOME=%ProgramFiles%\Eclipse Adoptium\%%D"
if not defined JAVAHOME for /f "delims=" %%D in ('dir /b /ad "%ProgramFiles%\Java\jdk-17*" 2^>nul') do if not defined JAVAHOME set "JAVAHOME=%ProgramFiles%\Java\%%D"
if not defined JAVAHOME for /f "delims=" %%D in ('dir /b /ad "%ProgramFiles%\Java\jdk1.8*" 2^>nul') do if not defined JAVAHOME set "JAVAHOME=%ProgramFiles%\Java\%%D"
if not defined JAVAHOME (
    echo ERROR: no se encontro JDK 8/17.
    echo Instale Temurin JDK 17 ^(https://adoptium.net^) o defina JAVA_HOME.
    exit /b 1
)
set "JAVA_HOME=%JAVAHOME%"
set "PATH=%JAVAHOME%\bin;%PATH%"
echo      JAVA_HOME=%JAVAHOME%
java -version
if errorlevel 1 exit /b 1

echo.
echo [2/4] Detectando Apache Ant...
set "ANT="
if exist "%ANT_HOME%\bin\ant.bat" set "ANT=%ANT_HOME%\bin\ant.bat"
if not defined ANT if exist "C:\tools\apache-ant-1.10.14\bin\ant.bat" set "ANT=C:\tools\apache-ant-1.10.14\bin\ant.bat"
if not defined ANT for /d %%D in ("C:\tools\apache-ant-*") do if exist "%%~D\bin\ant.bat" set "ANT=%%~D\bin\ant.bat"
if not defined ANT for /d %%D in ("%ProgramFiles%\apache-ant-*") do if exist "%%~D\bin\ant.bat" set "ANT=%%~D\bin\ant.bat"
if not defined ANT (
    echo ERROR: no se encontro Apache Ant.
    echo Instale Ant 1.10.x y defina ANT_HOME, o coloquelo en C:\tools\apache-ant-*
    exit /b 1
)
echo      ANT=%ANT%

echo.
echo [3/4] Detectando Inno Setup 6...
set "ISCC="
for %%P in ("%LOCALAPPDATA%\Programs\Inno Setup 6" "C:\Program Files (x86)\Inno Setup 6" "C:\Program Files\Inno Setup 6" "C:\tools\Inno Setup 6") do (
    if not defined ISCC if exist "%%~P\ISCC.exe" set "ISCC=%%~P\ISCC.exe"
)
if not defined ISCC if exist "%INNOSETUP%\ISCC.exe" set "ISCC=%INNOSETUP%\ISCC.exe"
if not defined ISCC (
    echo ERROR: no se encontro Inno Setup 6 ^(ISCC.exe^).
    echo Instale Inno Setup 6 ^(https://jrsoftware.org/isinfo.php^) o defina INNOSETUP.
    exit /b 1
)
for %%I in ("!ISCC!") do set "INNODIR=%%~dpI"
set "INNODIR=!INNODIR:~0,-1!"
echo      ISCC=!ISCC!

echo.
echo [4/4] Compilando, testeando y generando instalador...
call "%ANT%" -f build.xml clean test dist
if errorlevel 1 (
    echo.
    echo ERROR: fallo la compilacion/tests.
    exit /b 1
)

call "%ANT%" -f build.xml installer.windows -Dinnosetup="!INNODIR!"
if errorlevel 1 (
    echo.
    echo ERROR: fallo la generacion del instalador.
    exit /b 1
)

set "SETUP="
for %%F in ("build\dist\vendese_*_windows_setup.exe") do set "SETUP=%%~fF"
if not defined SETUP (
    echo ERROR: no se encontro el .exe generado en build\dist\
    exit /b 1
)

echo.
echo ========================================
echo  OK - Instalador generado:
echo  !SETUP!
for %%S in ("!SETUP!") do echo  Tamano: %%~zS bytes
echo ========================================

if "%RUN_AFTER%"=="1" (
    echo.
    echo Iniciando instalador...
    start "" "!SETUP!"
) else (
    echo.
    echo Ejecute el instalador para instalar/actualizar vendese.
)

endlocal
exit /b 0
