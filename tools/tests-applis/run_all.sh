#!/bin/sh
# Campagne complete de non-regression : modele (PC/Android/web), application PC (Swing, sous Xvfb), simulateur web.
# Usage : ./run_all.sh <dossier_apps> [dossier_sortie] [largeurxhauteur_ecran]
#   <dossier_apps> : dossier qui contient pc/, android/ et web/ (ex. ../../apps depuis ce dossier)
# Prerequis : JDK 17+, node, python3 + playwright, google-chrome ou chromium, xvfb-run.
set -e
APPS=$(cd "$1" && pwd); H=$(cd "$(dirname "$0")" && pwd)
OUT=${2:-$H/../out}; SCREEN=${3:-1366x768}
mkdir -p "$OUT/captures"; OUT=$(cd "$OUT" && pwd); rm -f "$OUT/gui_results.txt"
B=$(mktemp -d); mkdir -p "$B/pc" "$B/gh"
echo "== 1. Modele physique"; "$H/run_model_tests.sh" "$APPS" "$OUT" || true
echo "== 2. Application PC ($SCREEN, locale fr_FR)"
javac -nowarn -encoding UTF-8 -d "$B/pc" "$APPS"/pc/src/fr/isen/cmos/*.java
javac -nowarn -encoding UTF-8 -cp "$B/pc" -d "$B/gh" "$H/GuiTest.java" "$H/RecG.java"
# le test serie cree le pseudo-port "COM3" dans le dossier courant : on travaille dans le dossier temporaire
( cd "$B" && xvfb-run -a -s "-screen 0 ${SCREEN}x24" java -Dstdout.encoding=UTF-8 -Duser.language=fr -Duser.country=FR \
    -cp "$B/pc:$B/gh" harness.GuiTest "$OUT" "$H" ) || echo "GuiTest : code de sortie non nul"
echo "== 3. Simulateur web"
python3 "$H/web_ui_test.py" "$APPS/web/CMOS_Inverter_App.html" "$OUT" || echo "web_ui_test : echec"
rm -rf "$B"
echo "Resultats : $OUT/physique.md, $OUT/gui_results.txt, $OUT/web_results.txt, captures dans $OUT/captures"
