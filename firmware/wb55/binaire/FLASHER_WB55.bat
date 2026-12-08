@echo off
echo Programmation de la NUCLEO-WB55RG (maquette CMOS)...
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0flash_cmos_wb55.ps1"
echo.
echo Termine. Vous pouvez fermer cette fenetre.
pause
