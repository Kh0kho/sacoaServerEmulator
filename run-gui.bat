@echo off
cd /d "%~dp0"

:: Option 1 — use the pre-built exe (no build step needed, requires Java 17+)
set EXE=build\launch4j\SacoaServerEmulator.exe
if exist "%EXE%" (
    "%EXE%"
    exit /b %errorlevel%
)

:: Option 2 — fall back to running the fat JAR directly
set JAR=build\libs\sacoa-server-emulator-gui-1.0.0.jar
if not exist "%JAR%" (
    echo Building fat JAR...
    call gradlew.bat shadowJar
    if errorlevel 1 ( echo Build failed. & pause & exit /b 1 )
)
java --enable-native-access=ALL-UNNAMED -jar "%JAR%"
