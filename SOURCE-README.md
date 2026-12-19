# Mobile Master Voucher — Source Code v6.6

Package: com.mobilemaster.voucher
Version: 6.6 (versionCode 113)

## Files
- src/com/mobilemaster/voucher/MainActivity.java — main UI (Home / Plan / Voucher / Customers / Settings), grouped UI, medium readable type, one-screen Router dashboard
- src/com/mobilemaster/voucher/MikroTikClient.java — MikroTik API client (RouterOS 6.49 + 7.x, port 8728)
- src/com/mobilemaster/voucher/ValidityLogic.java — 1 code = 1 device + first-login validity (MMV2 router script/scheduler logic)
- src/com/mobilemaster/voucher/PortalThemes.java — portal themes, single-code login, status info
- src/com/mobilemaster/voucher/Lang.java — Burmese/English UI translation dictionary (Settings > Language, default Burmese; portal/print stay Burmese)
- src/com/mobilemaster/voucher/EscPosLogic.java — Bluetooth 58mm/80mm ESC/POS printer logic
- src/com/mobilemaster/voucher/SecretStore.java — router password encryption (Android Keystore, AES-GCM)
- src/com/mobilemaster/voucher/PlanLogic.java / VoucherLogic.java / DiscoveryLogic.java — plan, voucher/customer and router-discovery logic
- AndroidManifest.xml, res/ — manifest and resources
- test/ — unit tests and mock RouterOS tests
- build.sh — manual build (javac + d8 + aapt2 + zipalign + apksigner, no Gradle)
- .github/workflows/build.yml — CI: unit tests first, then APK build

## Build
Needs JDK 17 and Android SDK build-tools 34 + platform android-34.
build.sh finds them in tools/jdk17 + tools/android-sdk when present,
otherwise from JAVA_HOME / ANDROID_HOME. Then:

  KEYSTORE_PASSWORD=your-password ./build.sh

The password is never printed by the script.

## Signing key (important)
The original debug.keystore is NOT in this repo (see .gitignore) and must
never be committed. build.sh REFUSES to build when debug.keystore is
missing, so a new key is never created silently — an APK signed with a
new key cannot install over the existing app (data would be lost on
uninstall). Put the original keystore in this folder before building.
Only for a brand-new app identity: ALLOW_NEW_KEYSTORE=1 ./build.sh
Keep the original keystore private and backed up; do not share it publicly.
In CI the keystore comes from the KEYSTORE_BASE64 / KEYSTORE_PASSWORD
GitHub secrets, and the workflow fails if either secret is missing.
