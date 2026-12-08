@echo off
rem Builds Stormforged. Needs JDK 17. See README.md for how to get the Gradle wrapper.
cd /d "%~dp0"
if not exist gradlew.bat (
  where gradle >nul 2>nul
  if errorlevel 1 (
    echo No Gradle wrapper found. Copy gradlew, gradlew.bat and gradle\wrapper\gradle-wrapper.jar from a Forge 1.20.1 MDK
    echo into this folder, or install Gradle and run this again.
    exit /b 1
  )
  gradle wrapper --gradle-version 8.1.1
)
call gradlew.bat build
echo.
echo Done. Your mod is in build\libs\stormforged-1.0.0.jar
