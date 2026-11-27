@echo off
REM Build and run Fire Service IRS without an IDE (needs JDK 17 or newer).
cd /d "%~dp0"
if exist bin rmdir /s /q bin
mkdir bin
javac -encoding UTF-8 -d bin -sourcepath src src\com\fireservice\Main.java
if errorlevel 1 (
  echo.
  echo Build failed. Check that the JDK is installed: run "javac -version".
  pause
  exit /b 1
)
java -cp bin com.fireservice.Main
