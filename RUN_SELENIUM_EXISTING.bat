@echo off
setlocal
cd /d "%~dp0"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\Run-Asm.ps1" -Suite full -ExistingOnly
set RC=%ERRORLEVEL%
echo Exit code: %RC%
pause
exit /b %RC%
