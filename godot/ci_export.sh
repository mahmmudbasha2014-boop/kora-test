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

# The first run imports the project. Bounded, because an import that hangs used to eat the whole
# job (run 50859998893 was cancelled after 60 minutes inside this step with no log at all).
timeout 300 "$GODOT" --headless --path . --quit 2>&1 | tail -3 || echo "import timed out or exited $?"

TPL="$HOME/.local/share/godot/export_templates/4.7.2.stable"
echo "templates: $(ls "$TPL" 2>/dev/null | tr '\n' ' ')"
# Install the Android build template by hand: `--install-android-build-template` is what the docs
# say, but it hung headless here. android_source.zip is the same payload the editor unpacks.
if [ ! -f android/build/build.gradle ]; then
  rm -rf /tmp/tplx && mkdir -p /tmp/tplx
  unzip -o -q "$TPL/android_source.zip" -d /tmp/tplx || { echo "no android_source.zip in the templates"; exit 1; }
  # The editor looks for res://android/build/build.gradle (export_plugin.cpp, has_valid_export_configuration),
  # so the template belongs in android/build/, not android/.
  mkdir -p android/build
  if [ -d /tmp/tplx/android ]; then cp -a /tmp/tplx/android/. ./android/build/; else cp -a /tmp/tplx/. ./android/build/; fi
fi
# build.gradle under android/build is exactly what the editor checks before it will export.
[ -f android/build/build.gradle ] || { echo "the android build template is still missing"; ls -la android android/build 2>/dev/null; exit 1; }
printf '%s' "$(cat "$TPL/version.txt" 2>/dev/null | tr -d '\n')" > android/.build_version
echo "android template: $(ls android/build | tr '\n' ' ')"
# Only this CI build runs the clock 20x, so a whole 90-minute match fits in one job.
printf '{"sim_speed": 20}' > ci_config.json
# The file alone is not enough (res:// only sees packed resources), so the same value goes in as a
# project setting, which the exported build does read.
grep -q '^\[goal\]' project.godot || printf '\n[goal]\nci_sim_speed=1000\n' >> project.godot
# The emulator's Vulkan swapchain presents incompletely ("Couldn't present to Vulkan queue, VkResult 5")
# and the frame loop stalls at a fraction of a frame per second. The CI build uses the GL compatibility
# renderer so the match is actually drawn; production exports keep the mobile (Vulkan) renderer.
cp project.godot project.godot.ci-bak
sed -i 's|^renderer/rendering_method="mobile"|renderer/rendering_method="gl_compatibility"|; s|^renderer/rendering_method.mobile="mobile"|renderer/rendering_method.mobile="gl_compatibility"|' project.godot
grep -n "rendering_method" project.godot
timeout 1500 "$GODOT" --headless --path . --export-debug "Android" build/goal-ci.apk 2>&1 | grep -viE '^\[|first_scan|update_scripts|reimport|ADDING' | tail -20
rm -f ci_config.json
if [ -f project.godot.ci-bak ]; then mv project.godot.ci-bak project.godot; fi
ls -l build/goal-ci.apk
