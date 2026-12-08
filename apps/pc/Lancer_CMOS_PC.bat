@echo off
rem Lance l application PC du projet CMOS (Java 17 ou plus requis)
where java >nul 2>nul
if errorlevel 1 (
  echo Java n est pas installe. Installez Java 17+ : https://adoptium.net
  pause
  exit /b 1
)
start "" javaw -jar "%~dp0CmosInverterPC.jar"
