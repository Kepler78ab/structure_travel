@echo off
setlocal
REM Structure Travel 打包（0.1 默认）。双击或: package.bat [版本号]
cd /d "%~dp0"
set "VER=%~1"
if "%VER%"=="" set "VER=0.2.0"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0package.ps1" -Version "%VER%"
exit /b %ERRORLEVEL%
