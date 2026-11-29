@echo off
REM ============================================================
REM SIGEIV-Volcano: Empaquetado de Aplicacion Independiente (Fases 1 a 7)
REM Soporte Hibrido: Supabase Cloud PostgreSQL + SQLite Local
REM ============================================================

echo ========================================
echo   1. Compilando clases con soporte PostgreSQL y SQLite...
echo ========================================
if not exist "bin" mkdir bin
javac --release 17 -encoding UTF-8 -d bin -cp "lib\sqlite-jdbc-3.41.2.1.jar;lib\postgresql-42.7.13.jar" src\com\sigeiv\util\*.java src\com\sigeiv\modelo\*.java src\com\sigeiv\dao\*.java src\com\sigeiv\controlador\*.java src\com\sigeiv\vista\*.java src\com\sigeiv\test\*.java

if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] La compilacion fallo.
    pause
    exit /b 1
)

echo.
echo ========================================
echo   2. Preparando archivos y librerias para empaquetado...
echo ========================================
if not exist "build" mkdir build
if not exist "build\lib" mkdir build\lib
copy "lib\sqlite-jdbc-3.41.2.1.jar" "build\lib\" /Y >nul
copy "lib\postgresql-42.7.13.jar" "build\lib\" /Y >nul
if exist "config.properties" copy "config.properties" "build\" /Y >nul

echo Manifest-Version: 1.0> build\MANIFEST.MF
echo Main-Class: com.sigeiv.vista.LoginFrame>> build\MANIFEST.MF
echo Class-Path: lib/sqlite-jdbc-3.41.2.1.jar lib/postgresql-42.7.13.jar>> build\MANIFEST.MF
echo.>> build\MANIFEST.MF

jar cvfm build\SIGEIV-Volcano.jar build\MANIFEST.MF -C bin .

if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Fallo la creacion del JAR.
    pause
    exit /b 1
)

REM Copiar JAR ejecutable a la raiz de APP
copy "build\SIGEIV-Volcano.jar" "SIGEIV-Volcano.jar" /Y >nul

echo.
echo ========================================
echo   3. Generando ejecutable independiente con jpackage...
echo ========================================
if exist "dist_standalone" rmdir /s /q "dist_standalone"

jpackage --type app-image --name "SIGEIV-Volcano" --input build --main-jar SIGEIV-Volcano.jar --dest dist_standalone

if %ERRORLEVEL% NEQ 0 (
    echo [ADVERTENCIA] jpackage no pudo generar app-image directa. Se conserva JAR ejecutable en SIGEIV-Volcano.jar.
    goto finalizacion
)

echo.
echo ========================================
echo   4. Comprimiendo en un unico archivo .exe (SFX)...
echo ========================================
if exist "SIGEIV-Volcano-Unico.exe" del "SIGEIV-Volcano-Unico.exe"

REM Copiar base de datos y configuracion a la carpeta del ejecutable
if exist "sigeiv_volcano.db" copy "sigeiv_volcano.db" "dist_standalone\SIGEIV-Volcano\" /Y >nul
if exist "config.properties" copy "config.properties" "dist_standalone\SIGEIV-Volcano\" /Y >nul

REM Crear archivo de configuracion para WinRAR
if exist "C:\Program Files\WinRAR\WinRAR.exe" (
    >> sfx_config.txt echo Path=%%TEMP%%\SIGEIV-Volcano
    >> sfx_config.txt echo Setup=SIGEIV-Volcano.exe
    >> sfx_config.txt echo Silent=1
    >> sfx_config.txt echo Overwrite=1

    cd dist_standalone\SIGEIV-Volcano
    "C:\Program Files\WinRAR\WinRAR.exe" a -sfx -z"..\..\sfx_config.txt" -r "..\..\SIGEIV-Volcano-Unico.exe" *
    cd ..\..
    if exist sfx_config.txt del sfx_config.txt
) else (
    echo [ADVERTENCIA] WinRAR no encontrado en C:\Program Files\WinRAR\WinRAR.exe. Se conserva el ejecutable en dist_standalone\SIGEIV-Volcano\SIGEIV-Volcano.exe
)

:finalizacion
echo.
echo ========================================
echo   EMPAQUETADO EXITOSO
echo ========================================
echo Archivos generados:
echo  1) JAR ejecutable: APP\SIGEIV-Volcano.jar
echo  2) Aplicacion standalone: APP\dist_standalone\SIGEIV-Volcano\SIGEIV-Volcano.exe
if exist "SIGEIV-Volcano-Unico.exe" echo  3) Ejecutable unico portable: APP\SIGEIV-Volcano-Unico.exe
echo.
