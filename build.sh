#!/bin/bash
set -euo pipefail
export PATH="$PWD/dev/android-15:$PATH"
JAR="$PWD/dev/android-35/android.jar"
mkdir -p work/classes work/dex work/assets
cp {index.html,style.css,app.js,icon.svg,icon.png,small.png,app.webmanifest} tv/assets/* tv/*LICENSE* work/assets/
# Pin fallback assets to one coherent revision, even during the first download.
sed -i -E 's/const MOBILE=[0-9]+;/const MOBILE=700;/' work/assets/app.js
sed -i 's/"style.css"/"style.css?rev=700"/;s/"app.js"/"app.js?rev=700"/' work/assets/index.html
aapt package -f -M tv/AndroidManifest.xml -S tv/res -A work/assets -I "$JAR" -F work/base.apk
java -jar dev/ecj.jar -nowarn -1.8 -proc:none -encoding UTF-8 -bootclasspath "$JAR" -classpath "dev/zxing.jar:dev/http.jar:dev/android-15/core-lambda-stubs.jar" -d work/classes tv/src/*.java
(cd work/classes;zip -q -r ../app.jar .)
d8 --min-api 26 --lib "$JAR" --output work/dex work/app.jar dev/http.jar dev/zxing.jar
(cd work/dex;zip -q ../base.apk classes.dex)
zipalign -f 4 work/base.apk work/unsigned.apk
if [[ ! -f work/key.p12 ]];then
 if [[ -z "${LUMO_PASS:-}" ]];then echo "Set LUMO_PASS"; exit 1;fi
 keytool -genkeypair -alias lumo -keyalg RSA -keysize 3072 -validity 7000 -keystore work/key.p12 -storepass:env LUMO_PASS -dname "CN=Lumo TV"
fi
apksigner sign --ks work/key.p12 --ks-pass env:LUMO_PASS --out Lumo-TV.apk work/unsigned.apk
apksigner verify --verbose Lumo-TV.apk
