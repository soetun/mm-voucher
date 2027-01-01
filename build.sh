#!/bin/bash
# Manual Android build (no Gradle): javac + d8 + aapt2 + zipalign + apksigner.
# JDK 17 and Android SDK (platforms/android-36, build-tools/36.0.0) are taken
# from tools/jdk17 + tools/android-sdk when present, otherwise from
# JAVA_HOME / ANDROID_HOME (or ANDROID_SDK_ROOT).
set -euo pipefail
cd "$(dirname "$0")"

# ---- locate JDK ----
if [ -x "$PWD/tools/jdk17/bin/javac" ]; then
  export JAVA_HOME="$PWD/tools/jdk17"
elif [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
  : # use the caller's JAVA_HOME
elif command -v javac >/dev/null 2>&1; then
  JAVA_HOME="$(dirname "$(dirname "$(command -v javac)")")"
  export JAVA_HOME
else
  echo "JDK 17 မတွေ့ပါ / JDK 17 not found: put it in tools/jdk17 or set JAVA_HOME." >&2
  exit 1
fi
export PATH="$JAVA_HOME/bin:$PATH"

# ---- locate Android SDK ----
if [ -d "$PWD/tools/android-sdk" ]; then
  SDK="$PWD/tools/android-sdk"
elif [ -n "${ANDROID_HOME:-}" ] && [ -d "$ANDROID_HOME" ]; then
  SDK="$ANDROID_HOME"
elif [ -n "${ANDROID_SDK_ROOT:-}" ] && [ -d "$ANDROID_SDK_ROOT" ]; then
  SDK="$ANDROID_SDK_ROOT"
else
  echo "Android SDK မတွေ့ပါ / Android SDK not found: put it in tools/android-sdk or set ANDROID_HOME." >&2
  exit 1
fi
BT="$SDK/build-tools/36.0.0"
ANDROID_JAR="$SDK/platforms/android-36/android.jar"
if [ ! -f "$ANDROID_JAR" ] || [ ! -x "$BT/aapt2" ]; then
  echo "SDK မပြည့်စုံပါ / SDK incomplete: need platforms/android-36 and build-tools/36.0.0 under $SDK" >&2
  exit 1
fi

# ---- keystore guard: never silently create a new signing key ----
# A new key produces an APK that cannot install over the existing app
# (data would be lost on uninstall), so refuse unless explicitly allowed.
: "${KEYSTORE_PASSWORD:?Set KEYSTORE_PASSWORD (it is never printed)}"
if [ ! -f "$PWD/debug.keystore" ]; then
  if [ "${ALLOW_NEW_KEYSTORE:-}" = "1" ]; then
    echo "== keystore: creating a NEW keystore (ALLOW_NEW_KEYSTORE=1) =="
    echo "သတိ: key အသစ်နဲ့ ဆောက်တဲ့ APK က app အဟောင်းပေါ် တင်၍မရပါ။"
    keytool -genkeypair -keystore "$PWD/debug.keystore" \
      -storepass "$KEYSTORE_PASSWORD" \
      -alias androiddebugkey -keypass "$KEYSTORE_PASSWORD" \
      -keyalg RSA -keysize 2048 \
      -validity 10000 -dname "CN=Mobile Master, O=Mobile Master, C=MM"
  else
    echo "debug.keystore မတွေ့ပါ — build ရပ်လိုက်ပါတယ်။" >&2
    echo "မူရင်း debug.keystore ကို ဒီ folder ထဲ အရင်ထည့်ပါ။" >&2
    echo "Key အသစ် ဆောက်မိရင် APK က app အဟောင်းပေါ် တင်၍မရဘဲ data ပျောက်နိုင်ပါတယ်။" >&2
    echo "Refusing to build without debug.keystore (no silent new key)." >&2
    echo "Only for a brand-new app identity: ALLOW_NEW_KEYSTORE=1 ./build.sh" >&2
    exit 1
  fi
fi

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
  src/com/mobilemaster/voucher/ValidityLogic.java \
  src/com/mobilemaster/voucher/SalesLedger.java \
  src/com/mobilemaster/voucher/EscPosLogic.java \
  src/com/mobilemaster/voucher/Lang.java \
  src/com/mobilemaster/voucher/StarlinkLogic.java \
  src/com/mobilemaster/voucher/DishClient.java \
  src/com/mobilemaster/voucher/CsvFileProvider.java \
  src/com/mobilemaster/voucher/MainActivity.java

echo "== dex =="
# shellcheck disable=SC2046
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output "$OUT/dex" \
  $(find "$OUT/classes" -name '*.class')

echo "== compile resources =="
"$BT/aapt2" compile --dir res -o "$OUT/res-compiled/res.zip"

echo "== link APK =="
"$BT/aapt2" link -o "$OUT/app-unsigned.apk" \
  -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  --min-sdk-version 26 --target-sdk-version 36 \
  "$OUT/res-compiled/res.zip"

echo "== add dex =="
(cd "$OUT/dex" && zip -q "$OUT/app-unsigned.apk" classes.dex)

echo "== zipalign =="
"$BT/zipalign" -f 4 "$OUT/app-unsigned.apk" "$OUT/app-aligned.apk"

echo "== sign =="
java -jar "$BT/lib/apksigner.jar" sign \
  --ks "$PWD/debug.keystore" --ks-pass "pass:$KEYSTORE_PASSWORD" \
  --key-pass "pass:$KEYSTORE_PASSWORD" --ks-key-alias androiddebugkey \
  --out "$OUT/MobileMaster-Voucher.apk" "$OUT/app-aligned.apk"

echo "== verify =="
java -jar "$BT/lib/apksigner.jar" verify --verbose "$OUT/MobileMaster-Voucher.apk"
"$BT/aapt2" dump badging "$OUT/MobileMaster-Voucher.apk"
ls -lh "$OUT/MobileMaster-Voucher.apk"
