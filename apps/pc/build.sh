#!/bin/sh
# Recompile l'application PC (JDK 17+ requis)
cd "$(dirname "$0")"
rm -rf build && mkdir build
javac --release 17 -encoding UTF-8 -d build src/fr/isen/cmos/*.java
printf "Main-Class: fr.isen.cmos.MainApp\n" > build/manifest.txt
jar cfm CmosInverterPC.jar build/manifest.txt -C build fr
echo "OK : CmosInverterPC.jar"
