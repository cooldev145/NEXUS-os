#!/usr/bin/env bash
set -euo pipefail
out="$(mktemp -d)"
sdk="$ANDROID_HOME"
jar=$(find "$sdk/platforms" -name android.jar | grep -E '/android-[0-9]+/android.jar$' | sort -V | tail -1)
bt=$(find "$sdk/build-tools" -name aapt2 | grep -E '/[0-9]+\.[0-9]+\.[0-9]+/aapt2$' | sort -V | tail -1)
bt=$(dirname "$bt")
mkdir -p "$out/classes" "$out/dex"
"$bt/aapt2" compile --dir rom/res -o "$out/res.zip"
"$bt/aapt2" link -o "$out/base.apk" -I "$jar" --manifest rom/AndroidManifest.xml --min-sdk-version 30 --target-sdk-version 35 --version-code 3 --version-name 0.3 "$out/res.zip"
javac --release 11 -encoding UTF-8 -classpath "$jar" -d "$out/classes" rom/src/*.java
jar cf "$out/code.jar" -C "$out/classes" .
"$bt/d8" --min-api 30 --lib "$jar" --output "$out/dex" "$out/code.jar"
(cd "$out/dex" && zip -q "$out/base.apk" classes.dex)
"$bt/zipalign" -f 4 "$out/base.apk" "$out/aligned.apk"
keytool -genkeypair -alias test -keystore "$out/debug.p12" -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 3650 -dname "CN=Nexus Test"
apk=NexusHome-0.3.apk
"$bt/apksigner" sign --ks "$out/debug.p12" --ks-pass pass:android --out "$apk" "$out/aligned.apk"
"$bt/apksigner" verify --verbose "$apk"
"$bt/aapt2" dump badging "$apk" > "$out/badging"
grep -F "launchable-activity: name='org.nexusvr.home.Launcher'" "$out/badging"
sha256sum "$apk" | tee "$apk.sha256"
