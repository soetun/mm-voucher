# Requirements summary (updated 2026-12-19)

Master Soe's requirements for the Mobile Master Voucher app:

- **His own packages and prices**: create/edit/delete packages himself in the
  app (name, duration in hours/days, price in Kyat, speed Mbps, data GB,
  validity vs usage-time mode). Saved locally in SharedPreferences (survive
  restart); hotspot user profile created/updated on the router via API.
  Seeded plans are only deletable defaults.
- **1 voucher code = 1 device**: a new code binds to the first device that
  logs in with it (MAC binding on the router). A second device cannot use
  the same code, even after the first device logs out. The app offers a
  device reset (phone changed) that does not change the expiry.
- **Validity from first login**: validity-mode plans expire by calendar time
  from the first login, including offline time (1 day = cut after 24 hours,
  a new code is required). A data cap can end it earlier. Applies to new
  codes only; existing codes are untouched. A 3-minute test code is provided
  to verify phone A in / phone B rejected / cut after 3 minutes.
- **Portal login page**: only the Mobile Master name, one voucher-code field
  and an Internet button — no plan/price text. Code details (time/data)
  show only after login. Lowercase code entry must work.
- **Clean, compact Burmese UI**: smaller readable text, similar functions
  grouped, no clutter. Voucher quantity up to 500 per batch.
- **Free to use, phone-only**: no PC, no account, no ads; 58mm Bluetooth
  voucher printing supported.
- **Safety**: router API (8728, plaintext) is LAN-only and must never be
  exposed to the WAN; the signing keystore stays private, backed up, and
  out of Git.
