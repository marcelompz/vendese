@echo off
REM    uniCenta oPOS - Touch Friendly Point of Sale
REM    Copyright (c) 2009-2014 uniCenta
REM    http://sourceforge.net/projects/unicentaopos
REM
REM    This file is part of uniCenta oPOS
REM
REM    uniCenta oPOS is free software: you can redistribute it and/or modify
REM    it under the terms of the GNU General Public License as published by
REM    the Free Software Foundation, either version 3 of the License, or
REM    (at your option) any later version.
REM
REM    uniCenta oPOS is distributed in the hope that it will be useful,
REM    but WITHOUT ANY WARRANTY; without even the implied warranty of
REM    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
REM    GNU General Public License for more details.
REM
REM    You should have received a copy of the GNU General Public License
REM    along with uniCenta oPOS.  If not, see http://www.gnu.org/licenses/>

setlocal
pushd "%~dp0" >nul

REM Dedicated writable temp dir for SQLite JDBC native library extraction.
REM Fall back to %TEMP% when the app directory is not writable.
set "TMPDIR=tmp"
if not exist "%TMPDIR%" mkdir "%TMPDIR%" 2>nul
if not exist "%TMPDIR%" set "TMPDIR=%TEMP%"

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

REM JasperReports 4.5.1 uses external javac for report expressions; expose it on PATH.
for %%J in ("%JAVAX%") do set "JAVA_DIR=%%~dpJ"
set "PATH=%JAVA_DIR%;%PATH%"

REM Java 17 is the minimum supported runtime (bytecode target 17).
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

REM lib\* expands to every JAR in lib (Java 6+); locales and reports are resources.
set "APPJAR=vendese.jar"
if not exist "%APPJAR%" set "APPJAR=unicentaopos.jar"
set "CP=%APPJAR%;lib\*;locales;reports"

REM JDK 9+ needs explicit opens for legacy Swing/Substance/Jasper reflection.
set "JAVA9_OPTS="
for %%J in ("%JAVAX%") do set "JAVA_TEST=%%~dpJjava.exe"
if exist "%JAVA_TEST%" (
    "%JAVA_TEST%" --add-opens java.base/java.lang=ALL-UNNAMED -version >nul 2>&1
    if not errorlevel 1 set "JAVA9_OPTS=--add-opens java.base/java.lang=ALL-UNNAMED --add-opens java.base/java.util=ALL-UNNAMED --add-opens java.desktop/java.awt=ALL-UNNAMED"
)

REM Java 17 is the build/runtime baseline (source/target 17).
start "" "%JAVAX%" %JAVA9_OPTS% -cp "%CP%" -Djava.library.path="lib\Windows\i368-mingw32" -Ddirname.path=./ -Djava.io.tmpdir="%TMPDIR%" -splash:vendese_splash.png com.openbravo.pos.forms.StartPOS %*

popd
endlocal
