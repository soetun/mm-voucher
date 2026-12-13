#!/bin/bash
# Manual Android build (no Gradle): javac + d8 + aapt2 + zipalign + apksigner.
# Requires tools/jdk17 and tools/android-sdk (platforms/android-34, build-tools/34.0.0).
set -e
cd "$(dirname "$0")"
export JAVA_HOME="$PWD/tools/jdk17"
export PATH="$JAVA_HOME/bin:$PATH"
SDK="$PWD/tools/android-sdk"
BT="$SDK/build-tools/34.0.0"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
OUT="$PWD/build"
rm -rf "$OUT"
mkdir -p "$OUT/classes" "$OUT/dex" "$OUT/res-compiled"

echo "== compile Java =="
javac -encoding UTF-8 -source 11 -target 11 -cp "$ANDROID_JAR" \
  -d "$OUT/classes" \
  src/com/mobilemaster/voucher/MikroTikClient.java \
  src/com/mobilemaster/voucher/SecretStore.java \
  src/com/mobilemaster/voucher/DiscoveryLogic.java \
  src/com/mobilemaster/voucher/PlanLogic.java \
  src/com/mobilemaster/voucher/PortalThemes.java \
  src/com/mobilemaster/voucher/VoucherLogic.java \
  src/com/mobilemaster/voucher/EscPosLogic.java \
  src/com/mobilemaster/voucher/MainActivity.java

echo "== dex =="
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output "$OUT/dex" \
  $(find "$OUT/classes" -name '*.class')

echo "== compile resources =="
"$BT/aapt2" compile --dir res -o "$OUT/res-compiled/res.zip"

echo "== link APK =="
"$BT/aapt2" link -o "$OUT/app-unsigned.apk" \
  -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  --min-sdk-version 26 --target-sdk-version 34 \
  "$OUT/res-compiled/res.zip"

echo "== add dex =="
cd "$OUT/dex" && zip -q "$OUT/app-unsigned.apk" classes.dex && cd "$OLDPWD"

echo "== zipalign =="
"$BT/zipalign" -f 4 "$OUT/app-unsigned.apk" "$OUT/app-aligned.apk"

echo "== keystore =="
: "${KEYSTORE_PASSWORD:?Set KEYSTORE_PASSWORD}"
if [ ! -f "$PWD/debug.keystore" ]; then
  keytool -genkeypair -keystore "$PWD/debug.keystore" -storepass "$KEYSTORE_PASSWORD" \
    -alias androiddebugkey -keypass "$KEYSTORE_PASSWORD" -keyalg RSA -keysize 2048 \
    -validity 10000 -dname "CN=Mobile Master, O=Mobile Master, C=MM"
fi

echo "== sign =="
java -jar "$BT/lib/apksigner.jar" sign \
  --ks "$PWD/debug.keystore" --ks-pass pass:$KEYSTORE_PASSWORD \
  --key-pass pass:$KEYSTORE_PASSWORD --ks-key-alias androiddebugkey \
  --out "$OUT/MobileMaster-Voucher.apk" "$OUT/app-aligned.apk"

echo "== verify =="
java -jar "$BT/lib/apksigner.jar" verify --verbose "$OUT/MobileMaster-Voucher.apk"
"$BT/aapt2" dump badging "$OUT/MobileMaster-Voucher.apk"
ls -lh "$OUT/MobileMaster-Voucher.apk"
