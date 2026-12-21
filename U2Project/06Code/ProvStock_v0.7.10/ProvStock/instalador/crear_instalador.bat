@echo off
REM ============================================================
REM  ProvStock v0.7.10 - Crea el setup.exe (Windows) y la carpeta para MacOS
REM  @author Andrés Pachacama, ByteWorks, @ESPE
REM  Uso: esta carpeta "instalador" va junto a pom.xml.
REM       1) NetBeans: Clean and Build   2) doble clic en este archivo
REM ============================================================
setlocal
chcp 65001 >nul
cd /d "%~dp0.."

set VERSION=0.7.10
set JAR=target\ProvStock-%VERSION%.jar
set MAIN=ec.edu.espe.provstock.view.ProvStockSplashScreen

if not exist "%JAR%" (
    echo [ERROR] No existe %JAR%. En NetBeans haga Clean and Build y vuelva a abrir este archivo.
    pause & exit /b 1
)

REM ---- 1. Buscar jpackage (viene con el JDK 17 o superior) ----
set "JPACKAGE="
where jpackage >nul 2>nul && set "JPACKAGE=jpackage"
if not defined JPACKAGE if defined JAVA_HOME if exist "%JAVA_HOME%\bin\jpackage.exe" set "JPACKAGE=%JAVA_HOME%\bin\jpackage.exe"
if not defined JPACKAGE for /d %%D in ("C:\Program Files\Java\jdk*" "C:\Program Files\Eclipse Adoptium\jdk*" "C:\Program Files\Microsoft\jdk*") do if exist "%%~D\bin\jpackage.exe" set "JPACKAGE=%%~D\bin\jpackage.exe"
if not defined JPACKAGE (
    echo [ERROR] No encuentro jpackage. En NetBeans: Tools ^> Java Platforms, copie la carpeta del JDK
    echo         y ejecute:  set JAVA_HOME=C:\ruta\del\jdk   y luego otra vez este archivo.
    pause & exit /b 1
)
echo Usando: %JPACKAGE%

REM ---- 2. Programa de Windows con su propio Java adentro ----
if exist dist rmdir /s /q dist
mkdir dist\input
copy /y "%JAR%" dist\input\ >nul
echo Creando el programa (tarda 1 o 2 minutos)...
"%JPACKAGE%" --type app-image --name ProvStock --app-version %VERSION% --vendor "ByteWorks ESPE" ^
  --icon instalador\ProvStock.ico --input dist\input --main-jar ProvStock-%VERSION%.jar --main-class %MAIN% ^
  --add-modules java.se,jdk.naming.dns,jdk.crypto.ec,jdk.crypto.cryptoki,jdk.localedata,jdk.charsets,jdk.unsupported,jdk.zipfs ^
  --dest dist
if errorlevel 1 ( echo [ERROR] jpackage fallo. & pause & exit /b 1 )

REM ---- 3. setup.exe con Inno Setup ----
set "ISCC="
for %%V in (6 7) do (
  if exist "%ProgramFiles(x86)%\Inno Setup %%V\ISCC.exe" set "ISCC=%ProgramFiles(x86)%\Inno Setup %%V\ISCC.exe"
  if exist "%ProgramFiles%\Inno Setup %%V\ISCC.exe" set "ISCC=%ProgramFiles%\Inno Setup %%V\ISCC.exe"
  if exist "%LOCALAPPDATA%\Programs\Inno Setup %%V\ISCC.exe" set "ISCC=%LOCALAPPDATA%\Programs\Inno Setup %%V\ISCC.exe"
)
if not defined ISCC (
    echo [ERROR] No encuentro Inno Setup. Abra instalador\ProvStock.iss en Inno Setup y presione Build ^> Compile.
    pause & exit /b 1
)
echo Creando setup.exe...
"%ISCC%" /Q instalador\ProvStock.iss
if errorlevel 1 ( echo [ERROR] Inno Setup fallo. & pause & exit /b 1 )

REM ---- 4. Carpeta para MacOS ----
set MAC=dist\ProvStock_MacOS
mkdir "%MAC%"
copy /y "%JAR%" "%MAC%\ProvStock.jar" >nul
REM config.properties NO se copia: tiene la contraseña de MongoDB Atlas y se entrega aparte
copy /y config.example.properties "%MAC%\" >nul
copy /y instalador\mac\ProvStock.command "%MAC%\" >nul
copy /y instalador\mac\LEEME_Mac.txt "%MAC%\" >nul
powershell -NoProfile -Command "Compress-Archive -Path '%MAC%' -DestinationPath 'dist\ProvStock_MacOS.zip' -Force"

rmdir /s /q dist\input
echo.
echo ============================================================
echo  LISTO. En la carpeta dist:
echo    setup.exe              ^<- instalador para Windows
echo    ProvStock_MacOS\       ^<- carpeta para MacOS (tambien en .zip)
echo.
echo  Ninguno lleva config.properties: entreguelo aparte (ver LEEME.txt)
echo ============================================================
explorer dist
pause
