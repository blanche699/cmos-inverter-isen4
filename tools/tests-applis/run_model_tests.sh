#!/bin/sh
# Tests du modele physique PC / Android / web.
# Usage : ./run_model_tests.sh <dossier_apps> [dossier_sortie]
#   <dossier_apps> contient pc/src, android/app/src/main/java et web/CMOS_Inverter_App.html
set -e
APPS=$(cd "$1" && pwd); H=$(cd "$(dirname "$0")" && pwd); OUT=${2:-$H/../out}; mkdir -p "$OUT"; OUT=$(cd "$OUT" && pwd)
B=$(mktemp -d)
mkdir -p "$B/pc" "$B/android" "$B/harness"
javac -nowarn -encoding UTF-8 -d "$B/pc" "$APPS"/pc/src/fr/isen/cmos/*.java
javac -nowarn -encoding UTF-8 -d "$B/android" "$APPS"/android/app/src/main/java/fr/isen/cmos/CmosModel.java
javac -nowarn -encoding UTF-8 -d "$B/harness" "$H/ModelCheck.java"
java -cp "$B/harness" harness.ModelCheck pc "$B/pc" "$OUT/model_pc.json" "$H/cases.txt"
java -cp "$B/harness" harness.ModelCheck android "$B/android" "$OUT/model_android.json" "$H/cases.txt"
node "$H/web_model.js" "$APPS/web/CMOS_Inverter_App.html" "$H/cases.txt" "$OUT/model_web.json"
if python3 "$H/compare.py" "$OUT" > /dev/null; then echo "Physique : toutes les verifications attendues OK"; else echo "Physique : ECHECS (voir $OUT/physique.md)"; rm -rf "$B"; exit 1; fi
echo "Rapport : $OUT/physique.md"
rm -rf "$B"
