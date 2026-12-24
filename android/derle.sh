#!/usr/bin/env bash
# Gradle'sız derleme: Android SDK'nın kendi araçları yeter. Sonuç: android/cikti/tarayici.apk
# ANAHTAR (base64 anahtar deposu, GitHub Secrets) varsa onunla imzalanır; yoksa yalnızca denemelik geçici anahtar üretilir.
set -euo pipefail
cd "$(dirname "$0")"
BT=$(ls -d "$ANDROID_HOME"/build-tools/*/ | grep -E '/[0-9.]+/$' | sort -V | tail -1)
PL=$(ls -d "$ANDROID_HOME"/platforms/android-*/ | grep -E 'android-[0-9.]+/$' | sort -V | tail -1)
echo "build-tools: $BT platform: $PL"
SURUM=${1:-1}
rm -rf cikti && mkdir -p cikti/sinif cikti/gen cikti/dex
"$BT/aapt2" compile --dir res -o cikti/res.zip
"$BT/aapt2" link -I "$PL/android.jar" --manifest AndroidManifest.xml --java cikti/gen \
  --min-sdk-version 26 --target-sdk-version 34 --version-code "$SURUM" --version-name "1.$SURUM" -o cikti/ham.apk cikti/res.zip
javac -encoding UTF-8 -source 11 -target 11 -Xlint:-options -classpath "$PL/android.jar" -d cikti/sinif $(find src cikti/gen -name '*.java')
"$BT/d8" --release --min-api 26 --lib "$PL/android.jar" --output cikti/dex $(find cikti/sinif -name '*.class')
(cd cikti/dex && zip -q ../ham.apk classes.dex)
"$BT/zipalign" -f 4 cikti/ham.apk cikti/hizali.apk
if [ -n "${ANAHTAR:-}" ]; then printf %s "$ANAHTAR" | tr -d ' \r\n' | base64 -d > cikti/anahtar.jks
else keytool -genkeypair -keystore cikti/anahtar.jks -storepass tarayici -keypass tarayici -alias t -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Tarayici" 2>/dev/null; fi
"$BT/apksigner" sign --ks cikti/anahtar.jks --ks-pass pass:tarayici --out cikti/tarayici.apk cikti/hizali.apk
"$BT/apksigner" verify --print-certs cikti/tarayici.apk
rm cikti/anahtar.jks
ls -l cikti/tarayici.apk
