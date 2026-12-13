# Requirement update from Master Soe (2026-12-12)

He wants to CREATE HIS OWN PACKAGES AND PRICES himself in the app, not fixed presets.

- Burmese "Package အသစ် ဆောက်မယ်" section: package name (free text), duration amount + unit (နာရီ / ရက်), price in Kyat, speed Mbps (default 3), big save button.
- Save locally in SharedPreferences (survive restart); create/update hotspot user profile on router via API (ASCII-safe profile name, rate-limit=speedM/speedM, shared-users=1). If router unreachable, save locally and ensure-profile at generation time.
- Voucher spinner lists his saved packages (name — price ကျပ်). Presets only as deletable defaults; allow deleting a package.
- limit-uptime from package duration; comment includes his price.
- Friendly Burmese validation errors. Update Burmese README.

If the first build does not include this, revise the app before delivering the APK to Master Soe.
