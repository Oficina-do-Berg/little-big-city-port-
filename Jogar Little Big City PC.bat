@echo off
setlocal
cd /d "%~dp0"

:: Fast-path instant launch (<0.1s) when already extracted & compiled for Windows
if exist "%~dp0build\install\little-big-city-pc\lib\lbc-core.jar" (
    if exist "%~dp0build\install\little-big-city-pc\lib\lwjgl-glfw-*-natives-windows*.jar" (
        if exist "%~dp0game-resources\assets\800x480\0" (
            where javaw >nul 2>nul
            if not errorlevel 1 (
                start "" javaw -Dfile.encoding=UTF-8 -Djava.awt.headless=true -Xmx512m -Xverify:none -cp "%~dp0build\install\little-big-city-pc\lib\*" lbc.pc.Main
                exit /b 0
            )
        )
    )
)

:: First-time interactive wizard (auto-detects Java 21, opens APK file picker if needed, extracts & builds)
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\setup-and-play.ps1"
if errorlevel 1 pause
