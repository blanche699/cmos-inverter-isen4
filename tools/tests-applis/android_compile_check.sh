#!/bin/sh
# Verification "niveau compilation" du code Java Android avec des bouchons de l'API (pas de SDK ici).
# Les bouchons ne reproduisent que les signatures utilisees : un succes ne remplace PAS une compilation Gradle.
# Usage : ./android_compile_check.sh <dossier_apps>
set -e
APPS=$(cd "$1" && pwd); H=$(cd "$(dirname "$0")" && pwd); B=$(mktemp -d)
SRC="$APPS/android/app/src/main"
# classe R generee a partir des android:id du layout
{ echo "package fr.isen.cmos; public final class R { public static final class layout { public static final int activity_main=1; } public static final class id {";
  grep -o 'android:id="@+id/[A-Za-z0-9_]*"' "$SRC"/res/layout/*.xml | sed 's/.*@+id\/\([A-Za-z0-9_]*\)"/public static final int \1=__N__;/' | awk '{gsub("__N__", NR+100); print}';
  echo "} }"; } > "$B/R.java"
find "$H/android_stubs" -name '*.java' > "$B/stubs.txt"
javac -nowarn -encoding UTF-8 -d "$B/stubs" @"$B/stubs.txt"
javac -Xlint:all -encoding UTF-8 -cp "$B/stubs" -d "$B/app" "$B/R.java" "$SRC"/java/fr/isen/cmos/*.java && echo "Android : compilation Java (bouchons API 34) OK"
rm -rf "$B"
