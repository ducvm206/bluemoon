@echo off
setlocal
cd /d "%~dp0" || exit /b 1
powershell.exe -NoLogo -NoProfile -ExecutionPolicy RemoteSigned -File "%~dp0scripts\Setup-BlueMoon.ps1" %*
if errorlevel 1 (
    echo.
    echo Setup chua hoan tat. Xem thong bao o tren.
    pause
    exit /b 1
)
echo Setup OK. Mo Start-BlueMoon.bat de chay.
exit /b 0
