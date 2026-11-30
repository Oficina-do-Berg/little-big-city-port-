@echo off
setlocal
cd /d "%~dp0"

if "%RECOMPLAUNCHER%"=="1" goto :recomp_mode
if not "%~1"=="" goto :recomp_mode

call "%~dp0Jogar Little Big City PC.bat"
exit /b %ERRORLEVEL%

:recomp_mode
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\recomp-entry.ps1" %*
exit /b %ERRORLEVEL%
