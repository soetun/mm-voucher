# Mobile Master Voucher — Source Code v4.3

Package: com.mobilemaster.voucher
Version: 4.3 (versionCode 27)

## Files
- src/com/mobilemaster/voucher/MainActivity.java — main UI (Home / Plan / Voucher / Customers / Settings), compact grouped UI
- src/com/mobilemaster/voucher/MikroTikClient.java — MikroTik API client (RouterOS 6.49 + 7.x)
- src/com/mobilemaster/voucher/PortalThemes.java — 4 portal themes, single-code login, status info
- src/com/mobilemaster/voucher/EscPosLogic.java — Bluetooth 58mm/80mm ESC/POS printer logic
- src/com/mobilemaster/voucher/PlanLogic.java / VoucherLogic.java / DiscoveryLogic.java
- AndroidManifest.xml, res/ — manifest and resources
- test/ — unit tests and mock RouterOS tests
- build.sh — manual build (javac + d8 + aapt2 + zipalign + apksigner, no Gradle)

## Build
Needs JDK 17 and Android SDK build-tools 34 + platform android-34.
Set paths in build.sh for your machine, then:
  KEYSTORE_PASSWORD=your-password ./build.sh

## Signing key (important)
The original debug.keystore is NOT included in this zip for security.
build.sh can generate a new keystore, but an APK signed with a new key
cannot install over the existing app (data would be lost on uninstall).
Keep the original keystore private and backed up; do not share it publicly.
