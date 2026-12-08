#!/bin/bash
# Downloads the Godot editor and the export templates into ~/godot and the templates dir.
set -euo pipefail
VER=4.7.2-stable
mkdir -p "$HOME/godot"
cd "$HOME/godot"
curl -sL -o editor.zip "https://github.com/godotengine/godot/releases/download/$VER/Godot_v${VER}_linux.x86_64.zip"
unzip -o -q editor.zip
mv "Godot_v${VER}_linux.x86_64" godot
chmod +x godot
curl -sL -o templates.tpz "https://github.com/godotengine/godot/releases/download/$VER/Godot_v${VER}_export_templates.tpz"
rm -rf /tmp/tpl && mkdir -p /tmp/tpl
unzip -o -q templates.tpz -d /tmp/tpl
mkdir -p "$HOME/.local/share/godot/export_templates/4.7.2.stable"
mv /tmp/tpl/templates/* "$HOME/.local/share/godot/export_templates/4.7.2.stable/"
rm -f editor.zip templates.tpz
"$HOME/godot/godot" --version
ls "$HOME/.local/share/godot/export_templates/4.7.2.stable" | grep -i android
