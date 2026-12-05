#!/bin/bash
set -euo pipefail
BT=$(ls -d $ANDROID_HOME/build-tools/* | sort -V | tail -1); export PATH="$BT:$PATH"
AJAR=$ANDROID_HOME/platforms/android-34/android.jar
[ -f "$AJAR" ] || AJAR=$(ls $ANDROID_HOME/platforms/*/android.jar | sort -V | tail -1)
VC=${VERSION_CODE:-2}
VN=${VERSION_NAME:-1.1}
rm -rf build && mkdir -p build/classes build/dex build/gen assets
sed "s|<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\">|<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\" package=\"app.mahmoud.kora\" android:versionCode=\"$VC\" android:versionName=\"$VN\"><uses-sdk android:minSdkVersion=\"26\" android:targetSdkVersion=\"33\"/>|" AndroidManifest.xml > build/AndroidManifest.xml
aapt2 compile --dir res -o build/res.zip
aapt2 link -I "$AJAR" --manifest build/AndroidManifest.xml -A assets --java build/gen -o build/base.apk build/res.zip
javac -encoding UTF-8 --release 11 -cp "$AJAR" -d build/classes $(find src build/gen -name '*.java')
d8 --release --min-api 26 --lib "$AJAR" --output build/dex $(find build/classes -name '*.class')
cp build/base.apk build/app.apk
(cd build/dex && zip -q -j ../app.apk classes.dex)
zipalign -f -p 4 build/app.apk build/aligned.apk
keytool -genkeypair -keystore build/ci.jks -storepass cipass123 -keypass cipass123 -alias ci -keyalg RSA -keysize 2048 -validity 30 -dname "CN=ci" >/dev/null 2>&1
apksigner sign --ks build/ci.jks --ks-pass pass:cipass123 --key-pass pass:cipass123 --out build/kora-ci.apk build/aligned.apk
cp build/aligned.apk build/kora-unsigned.apk
ls -la build/kora-ci.apk build/kora-unsigned.apk
