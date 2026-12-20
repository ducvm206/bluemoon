@echo off
setlocal
cd /d "%~dp0" || exit /b 1
powershell.exe -NoLogo -NoProfile -ExecutionPolicy RemoteSigned -File "%~dp0scripts\Stop-BlueMoon.ps1" %*
if errorlevel 1 (
    echo.
    echo Khong the tat het dich vu. Kiem tra thong bao o tren.
    pause
    exit /b 1
)
exit /b 0
