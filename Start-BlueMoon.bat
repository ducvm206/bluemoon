@echo off
setlocal
cd /d "%~dp0" || exit /b 1
powershell.exe -NoLogo -NoProfile -ExecutionPolicy RemoteSigned -File "%~dp0scripts\Start-BlueMoon.ps1" %*
if errorlevel 1 (
    echo.
    echo Blue Moon chua khoi dong xong. Kiem tra loi o tren.
    pause
    exit /b 1
)
exit /b 0
