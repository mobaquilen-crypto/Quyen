@echo off
title Contest Testing System
echo ================================================
echo   Contest Testing System - IOI/ICPC Tool
echo ================================================
echo.

REM Check Java version
java -version >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Java not found! Please install JDK 17+
    echo Download: https://adoptium.net/
    pause
    exit /b 1
)

REM Check if JAR exists
if not exist "target\ContestTestingSystem-1.0.0.jar" (
    echo [INFO] JAR not found. Building with Maven...
    call mvn package -q
    if errorlevel 1 (
        echo [ERROR] Build failed. Run: mvn package
        pause
        exit /b 1
    )
)

echo [INFO] Starting application...
java -Xmx512m -Xms128m ^
     -Dfile.encoding=UTF-8 ^
     -Dawt.useSystemAAFontSettings=on ^
     -Dswing.aatext=true ^
     -jar target\ContestTestingSystem-1.0.0.jar

pause
