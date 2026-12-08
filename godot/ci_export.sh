#!/bin/bash
# Exports the Godot project to build/goal-ci.apk using a throwaway CI keystore.
set -euo pipefail
GODOT="$HOME/godot/godot"
if [ ! -x "$GODOT" ]; then
  GODOT=$(ls "$HOME"/godot/Godot_v* 2>/dev/null | head -1)
fi
echo "godot=$GODOT"
mkdir -p build

keytool -genkeypair -keystore build/ci.jks -storepass cipass123 -keypass cipass123 \
  -alias ci -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=ci" >/dev/null 2>&1 || true

sed -i "s|^keystore/debug=.*|keystore/debug=\"$PWD/build/ci.jks\"|" export_presets.cfg
sed -i "s|^keystore/debug_user=.*|keystore/debug_user=\"ci\"|" export_presets.cfg
sed -i "s|^keystore/debug_password=.*|keystore/debug_password=\"cipass123\"|" export_presets.cfg

"$GODOT" --headless --path . --quit 2>&1 | tail -3 || true
"$GODOT" --headless --path . --export-debug "Android" build/goal-ci.apk 2>&1 | grep -viE '^\[|first_scan|update_scripts|reimport|ADDING' | tail -15
ls -l build/goal-ci.apk
