@echo off
REM    uniCenta oPOS - configuration dialog
REM    Copyright (c) 2009-2014 uniCenta
REM    http://sourceforge.net/projects/unicentaopos
REM
REM    This file is part of uniCenta oPOS, released under the GNU GPL v3.

setlocal
pushd "%~dp0" >nul

REM --- Locate Java 17+: VENDESE_JAVA_HOME, bundled runtime/tmp-jdk17, JAVA_HOME, PATH, common folders ---
set "JAVAX="
if defined VENDESE_JAVA_HOME if exist "%VENDESE_JAVA_HOME%\bin\javaw.exe" set "JAVAX=%VENDESE_JAVA_HOME%\bin\javaw.exe"
if not defined JAVAX if exist "%~dp0runtime\bin\javaw.exe" set "JAVAX=%~dp0runtime\bin\javaw.exe"
if not defined JAVAX if exist "%~dp0jre\bin\javaw.exe" set "JAVAX=%~dp0jre\bin\javaw.exe"
if not defined JAVAX if exist "%~dp0tmp-jdk17\bin\javaw.exe" set "JAVAX=%~dp0tmp-jdk17\bin\javaw.exe"
if not defined JAVAX if exist "%~dp0..\tmp-jdk17\bin\javaw.exe" set "JAVAX=%~dp0..\tmp-jdk17\bin\javaw.exe"
if not defined JAVAX if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javaw.exe" set "JAVAX=%JAVA_HOME%\bin\javaw.exe"
if not defined JAVAX for %%J in ("javaw.exe") do set "JAVAX=%%~$PATH:J"
if not defined JAVAX (
    for /d %%D in ("C:\tools\jdk*") do if exist "%%D\bin\javaw.exe" set "JAVAX=%%D\bin\javaw.exe"
)
if not defined JAVAX (
    for /d %%D in ("%ProgramFiles%\Eclipse Adoptium\jdk-*") do if exist "%%D\bin\javaw.exe" set "JAVAX=%%D\bin\javaw.exe"
)
if not defined JAVAX (
    for /d %%D in ("%ProgramFiles(x86)%\Eclipse Adoptium\jdk-*") do if exist "%%D\bin\javaw.exe" set "JAVAX=%%D\bin\javaw.exe"
)
if not defined JAVAX (
    echo.
    echo No se encontro Java 17 o superior ^(javaw.exe^).
    echo El instalador de Windows ya incluye Java 17. Si usa el ZIP portable,
    echo instale un JDK 17+ o defina la variable JAVA_HOME.
    echo.
    pause
    popd
    endlocal
    exit /b 1
)

REM Expose the selected runtime on PATH and reject Java < 17.
for %%J in ("%JAVAX%") do set "JAVA_DIR=%%~dpJ"
set "PATH=%JAVA_DIR%;%PATH%"
set "JAVA_VERSION="
for /f "tokens=2 delims=\"" %%V in ('java.exe -version 2^>^&1 ^| findstr /i "version"') do if not defined JAVA_VERSION set "JAVA_VERSION=%%V"
set "JAVA_MAJOR=0"
if defined JAVA_VERSION for /f "tokens=1 delims=." %%M in ("%JAVA_VERSION%") do set "JAVA_MAJOR=%%M"
if %JAVA_MAJOR% LSS 17 (
    echo.
    echo Se requiere Java 17 o superior ^(se encontro Java %JAVA_VERSION%^).
    echo Instale Temurin JDK 17 ^(https://adoptium.net^) o defina la variable JAVA_HOME.
    echo.
    pause
    popd
    endlocal
    exit /b 1
)

REM Java 17 modules need explicit opens for legacy Swing/Substance reflection.
set "JAVA9_OPTS="
for %%J in ("%JAVAX%") do set "JAVA_TEST=%%~dpJjava.exe"
if exist "%JAVA_TEST%" (
    "%JAVA_TEST%" --add-opens java.base/java.lang=ALL-UNNAMED -version >nul 2>&1
    if not errorlevel 1 set "JAVA9_OPTS=--add-opens java.base/java.lang=ALL-UNNAMED --add-opens java.base/java.util=ALL-UNNAMED --add-opens java.desktop/java.awt=ALL-UNNAMED"
)

set "APPJAR=vendese.jar"
if not exist "%APPJAR%" set "APPJAR=unicentaopos.jar"
set "CP=%APPJAR%;lib\*;locales;reports"
start "" "%JAVAX%" %JAVA9_OPTS% -cp "%CP%" -Ddirname.path=./ com.openbravo.pos.config.JFrmConfig %*

popd
endlocal
