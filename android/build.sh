#!/bin/bash
set -eu
cd "$(dirname "$0")"
: "${SDK:?Set SDK to extracted SDK directory}" "${KEYSTORE:?Supply signing keystore}"
tools="$SDK/android-15"
jar="$SDK/android-35/android.jar"
out=$(mktemp -d)
mkdir "$out/assets" "$out/classes"
cp ../{app.js,studio.css,index.html,manifest.json,LICENSE-lucide} "$out/assets"
java -jar "$SDK/ecj.jar" -8 -proc:none -bootclasspath "$jar:$tools/core-lambda-stubs.jar" -nowarn -d "$out/classes" Main.java
"$tools/d8" --lib "$jar" --min-api 26 --output "$out" "$out"/classes/studio/rashal/receipts/*.class
"$tools/aapt2" compile --dir res -o "$out/res.zip"
"$tools/aapt2" link -I "$jar" --manifest AndroidManifest.xml -A "$out/assets" -o "$out/base.apk" "$out/res.zip"
(cd "$out"; zip -q base.apk classes.dex)
"$tools/zipalign" -f 4 "$out/base.apk" "$out/aligned.apk"
"$tools/apksigner" sign --ks "$KEYSTORE" --ks-pass env:KS_PASS --out ../ReceiptStudio.apk "$out/aligned.apk"
"$tools/apksigner" verify --verbose ../ReceiptStudio.apk
