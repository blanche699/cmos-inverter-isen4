@echo off
rem Recompile l application PC (JDK 17+ requis)
cd /d "%~dp0"
if exist build rmdir /s /q build
mkdir build
javac --release 17 -encoding UTF-8 -d build src\fr\isen\cmos\*.java
echo Main-Class: fr.isen.cmos.MainApp> build\manifest.txt
jar cfm CmosInverterPC.jar build\manifest.txt -C build fr
echo OK : CmosInverterPC.jar
pause
