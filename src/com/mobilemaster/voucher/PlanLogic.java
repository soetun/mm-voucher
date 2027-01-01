package com.mobilemaster.voucher;

import java.util.Locale;

/**
 * Pure-Java plan (hotspot user profile) logic, unit-testable on a desktop JVM.
 *
 * RouterOS 6.49 notes:
 *  - /ip/hotspot/user/profile/add accepts name, rate-limit (rx/tx, e.g.
 *    5M/5M or 2500k/2500k), shared-users, add-mac-cookie,
 *    mac-cookie-timeout (time, e.g. 30d), session-timeout, idle-timeout,
 *    keepalive-timeout, status-autorefresh, address-pool,
 *    transparent-proxy and on-login/on-logout. NOTE: unlike hotspot
 *    USERS, user PROFILES have no "comment" property on RouterOS
 *    6.49 (or 7.x) — sending =comment= traps "unknown parameter"
 *    (real-router bug found in v6.2, fixed in v6.3).
 *  - Data cap (limit-bytes-total) and validity (limit-uptime) are
 *    per-voucher USER properties, not profile properties, so they are
 *    kept locally on the plan and applied when a voucher is generated.
 *  - Price is local-only metadata (kept on the plan + voucher user
 *    comment); it is never sent to the profile.
 */
public final class PlanLogic {
    private PlanLogic() {}

    /** Burmese digits -> ASCII, drop commas/spaces/underscores. */
    public static String normalizeNumber(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (char c : s.trim().toCharArray()) {
            if (c >= '\u1040' && c <= '\u1049') sb.append((char) ('0' + (c - '\u1040')));
            else if (c == ',' || c == ' ' || c == '_' || c == '\u00A0') { /* skip */ }
            else sb.append(c);
        }
        return sb.toString();
    }

    public static Integer parseIntOrNull(String s) {
        String n = normalizeNumber(s);
        if (n.isEmpty()) return null;
        try {
            // Allow "3000.0" style input for whole-number fields.
            if (n.contains(".")) {
                double d = Double.parseDouble(n);
                if (!Double.isFinite(d) || d != Math.floor(d)
                        || d < Integer.MIN_VALUE || d > Integer.MAX_VALUE)
                    return null;
                return (int) d;
            }
            return Integer.valueOf(n);
        } catch (NumberFormatException e) { return null; }
    }

    public static Double parseDoubleOrNull(String s) {
        String n = normalizeNumber(s);
        if (n.isEmpty()) return null;
        try {
            double d = Double.valueOf(n);
            // NaN/Infinity (pasted) must never become a voucher limit:
            // NaN comparisons are all false, so validation would pass
            // and the data cap would silently become unlimited.
            return Double.isFinite(d) ? d : null;
        } catch (NumberFormatException e) { return null; }
    }

    /** Trim, collapse whitespace, strip tabs/newlines (storage separators). */
    public static String cleanName(String s) {
        if (s == null) return "";
        return s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ')
                .trim().replaceAll("\\s+", " ");
    }

    /**
     * ASCII-safe, collision-resistant RouterOS profile name.
     * A simple exact profile-safe name (e.g. "1day", "2000") stays
     * unchanged so existing plans keep their profile. Anything else
     * (spaces, punctuation, Burmese, over-long) gets a sanitized base
     * plus "-" plus an 8-hex-digit stable hash of the full display
     * name + limit + price, so "A B" vs "A-B", and long names that
     * differ only after char 32, never silently share one profile.
     * Burmese-only names fall back to MM-Custom-...-<hash>; the
     * Burmese display name is kept locally on the plan card.
     */
    public static String profileNameFor(String displayName, String limit, int price) {
        String name = cleanName(displayName);
        if (name.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,31}")) return name;
        String hash = stableHash8(name + "\n" + (limit == null ? "" : limit)
                + "\n" + price);
        String base = sanitizeProfileBase(name);
        if (base.isEmpty()) {
            String middle = sanitizeProfileBase(
                    (limit == null ? "" : limit) + "-" + price);
            String prefix = "MM-Custom-";
            int room = 32 - prefix.length() - 1 - hash.length();
            if (middle.length() > room) middle = middle.substring(0, room)
                    .replaceAll("[-_]+$", "");
            return middle.isEmpty() ? prefix + hash
                    : prefix + middle + "-" + hash;
        }
        int room = 32 - 1 - hash.length();
        if (base.length() > room) base = base.substring(0, room)
                .replaceAll("[-_]+$", "");
        if (base.isEmpty()) base = "MM-Custom";
        return base + "-" + hash;
    }

    /** Keep [A-Za-z0-9_-], spaces -> '-', drop the rest, tidy edges. */
    private static String sanitizeProfileBase(String name) {
        StringBuilder sb = new StringBuilder();
        for (char c : name.toCharArray()) {
            if ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')
                    || (c >= '0' && c <= '9') || c == '_' || c == '-') {
                sb.append(c);
            } else if (c == ' ') {
                sb.append('-');
            }
            // other characters (incl. Burmese) are dropped
        }
        return sb.toString().replaceAll("-+", "-")
                .replaceAll("^[-_]+", "").replaceAll("[-_]+$", "");
    }

    /** FNV-1a 32-bit over UTF-8 bytes -> exactly 8 lower-case hex digits. */
    private static String stableHash8(String s) {
        int h = 0x811c9dc5;
        for (byte b : s.getBytes(java.nio.charset.StandardCharsets.UTF_8)) {
            h ^= (b & 0xFF);
            h *= 0x01000193;
        }
        return String.format(Locale.US, "%08x", h);
    }

    public static boolean isSafeProfile(String p) {
        return p != null && p.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,31}");
    }

    /** Mbps -> RouterOS rate-limit rx/tx. Decimal speeds use k to stay valid. */
    public static String rateLimit(double mbps) {
        String one = rateOne(mbps);
        return one + "/" + one;
    }

    private static String rateOne(double mbps) {
        if (mbps <= 0) return "0"; // one-sided 0 = unlimited (queue)
        if (mbps == Math.floor(mbps) && mbps >= 1) return ((long) mbps) + "M";
        // Never emit 0k (= unlimited) for a tiny positive speed.
        return Math.max(1, Math.round(mbps * 1000.0)) + "k";
    }

    /**
     * Download/Upload Mbps -> RouterOS rate-limit.
     * RouterOS hotspot rate-limit is rx/tx from the router side:
     * rx = client upload, tx = client download, so order is upload/download.
     */
    public static String rateLimit(double downloadMbps, double uploadMbps) {
        return rateOne(uploadMbps) + "/" + rateOne(downloadMbps);
    }

    /** Download Mbps from rate-limit (tx, second side); -1 if unparseable. */
    public static double downloadFromRate(String rate) {
        if (rate == null) return -1;
        String[] parts = rate.trim().split("/");
        return speedFromRate(parts.length > 1 ? parts[1] : parts[0]);
    }

    /** Upload Mbps from rate-limit (rx, first side); -1 if unparseable. */
    public static double uploadFromRate(String rate) {
        return speedFromRate(rate);
    }

    /** First side of a rate-limit string -> Mbps, or -1 if unparseable. */
    public static double speedFromRate(String rate) {
        if (rate == null || rate.trim().isEmpty()) return -1;
        String first = rate.trim().split("/")[0].trim();
        try {
            char last = first.charAt(first.length() - 1);
            if (last == 'M' || last == 'm')
                return Double.parseDouble(first.substring(0, first.length() - 1));
            if (last == 'k' || last == 'K')
                return Double.parseDouble(first.substring(0, first.length() - 1)) / 1000.0;
            if (last == 'G' || last == 'g')
                return Double.parseDouble(first.substring(0, first.length() - 1)) * 1000.0;
            return Double.parseDouble(first) / 1000000.0; // raw bps
        } catch (Exception e) { return -1; }
    }

    public static String formatSpeed(double mbps) {
        if (mbps == Math.floor(mbps)) return String.valueOf((long) mbps);
        String s = String.format(Locale.US, "%.3f", mbps);
        return s.replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    public static String limitString(int amount, boolean days) {
        return amount + (days ? "d" : "h");
    }

    /** "1d"/"24h"/"1w" -> {amount, days?1:0}; null if unparseable. */
    public static int[] parseLimit(String limit) {
        if (limit == null) return null;
        String s = limit.trim().toLowerCase(Locale.US);
        try {
            if (s.endsWith("w"))
                return new int[]{Integer.parseInt(s.substring(0, s.length() - 1)) * 7, 1};
            if (s.endsWith("d"))
                return new int[]{Integer.parseInt(s.substring(0, s.length() - 1)), 1};
            if (s.endsWith("h"))
                return new int[]{Integer.parseInt(s.substring(0, s.length() - 1)), 0};
        } catch (Exception ignored) { }
        return null;
    }

    public static long gbToBytes(double gb) {
        if (gb <= 0) return 0;
        return Math.round(gb * 1073741824.0);
    }

    /**
     * Validate plan form values. Returns a clear Burmese error, or null.
     * Field order matches the form so the first problem is reported first.
     */
    public static String validate(String name, Integer dur, boolean days,
                                  Integer price, Double speed, Double dataGb) {
        if (cleanName(name).isEmpty())
            return "ပလန် နာမည် ထည့်ပါ။ ဥပမာ — 1day";
        if (cleanName(name).length() > 40)
            return "ပလန် နာမည် ရှည်လွန်းပါတယ်။ စာလုံး ၄၀ အတွင်း ထားပါ။";
        if (dur == null || dur <= 0)
            return "သက်တမ်း ဂဏန်း ထည့်ပါ။ ဥပမာ — 1 (ရက်) သို့မဟုတ် 2 (နာရီ)";
        if (days && dur > 365) return "သက်တမ်း အများဆုံး ၃၆၅ ရက် ပဲ ရပါတယ်။";
        if (!days && dur > 720) return "သက်တမ်း အများဆုံး ၇၂၀ နာရီ ပဲ ရပါတယ်။";
        if (price == null || price <= 0)
            return "ဈေးနှုန်း ထည့်ပါ။ ဥပမာ — 3000 (ကျပ်)";
        if (price > 10000000) return "ဈေးနှုန်း များလွန်းပါတယ်။ ပြန်စစ်ပါ။";
        if (speed == null || speed <= 0)
            return "Speed ထည့်ပါ။ ဥပမာ — 5 (Mbps)";
        if (speed > 100) return "Speed အများဆုံး ၁၀၀ Mbps ပဲ ရပါတယ်။";
        if (dataGb == null || dataGb < 0)
            return "Data GB ထည့်ပါ။ ဥပမာ — 5 ၊ အကန့်အသတ်မရှိရင် 0 ထည့်ပါ။";
        if (dataGb > 10000) return "Data GB များလွန်းပါတယ်။ ပြန်စစ်ပါ။";
        return null;
    }

    /** Which form field a validate() error belongs to: name/dur/price/speed/data */
    public static String validateField(String name, Integer dur, boolean days,
                                       Integer price, Double speed, Double dataGb) {
        if (cleanName(name).isEmpty() || cleanName(name).length() > 40) return "name";
        if (dur == null || dur <= 0 || (days && dur > 365) || (!days && dur > 720)) return "dur";
        if (price == null || price <= 0 || price > 10000000) return "price";
        if (speed == null || speed <= 0 || speed > 100) return "speed";
        if (dataGb == null || dataGb < 0 || dataGb > 10000) return "data";
        return "";
    }

    /** Profile add arguments (full, RouterOS 6.49/7.x-valid). */
    public static String[] profileAddArgs(String profile, String rate, int price) {
        return profileAddArgs(profile, rate, price, 1, true);
    }

    /** MAC-cookie lifetime = plan validity (1d plan remembers 1d). */
    public static String cookieTimeout(String limit) {
        if (limit != null && limit.trim().matches("[0-9]+[hdm]"))
            return limit.trim();
        return "30d";
    }

    public static String[] profileAddArgs(String profile, String rate, int price,
                                          int sharedUsers, boolean macBind) {
        return profileAddArgs(profile, rate, price, sharedUsers, macBind, null);
    }

    public static String[] profileAddArgs(String profile, String rate, int price,
                                          int sharedUsers, boolean macBind,
                                          String limit) {
        int shared = Math.max(1, Math.min(100, sharedUsers));
        return new String[]{
                "/ip/hotspot/user/profile/add",
                "=name=" + profile,
                "=rate-limit=" + rate,
                "=shared-users=" + shared,
                "=add-mac-cookie=" + (macBind ? "yes" : "no"),
                "=mac-cookie-timeout=" + cookieTimeout(limit)};
    }

    /** Minimal fallback if a router rejects an optional property. */
    public static String[] profileAddArgsMinimal(String profile, String rate) {
        return new String[]{
                "/ip/hotspot/user/profile/add",
                "=name=" + profile,
                "=rate-limit=" + rate,
                "=shared-users=1"};
    }

    public static String[] profileSetArgs(String id, String rate, int price) {
        return profileSetArgs(id, rate, price, 1, true);
    }

    public static String[] profileSetArgs(String id, String rate, int price,
                                          int sharedUsers, boolean macBind) {
        return profileSetArgs(id, rate, price, sharedUsers, macBind, null);
    }

    public static String[] profileSetArgs(String id, String rate, int price,
                                          int sharedUsers, boolean macBind,
                                          String limit) {
        int shared = Math.max(1, Math.min(100, sharedUsers));
        return new String[]{
                "/ip/hotspot/user/profile/set",
                "=.id=" + id,
                "=rate-limit=" + rate,
                "=shared-users=" + shared,
                "=add-mac-cookie=" + (macBind ? "yes" : "no"),
                "=mac-cookie-timeout=" + cookieTimeout(limit)};
    }

    public static String[] profileSetArgsMinimal(String id, String rate) {
        return new String[]{
                "/ip/hotspot/user/profile/set",
                "=.id=" + id,
                "=rate-limit=" + rate,
                "=shared-users=1"};
    }

    /**
     * Burmese stage label + original router message, so a failure
     * dialog names WHICH step failed (profile sync, MMV2 install,
     * backup, scheduler, ...) instead of a bare "unknown parameter".
     */
    public static String stageMessage(String stage, String msg) {
        String m = msg == null ? "" : msg.trim();
        return "အဆင့်: " + stage + (m.isEmpty() ? "" : "\nRouter မူရင်းစာ: " + m);
    }

    /** Translate a RouterOS !trap message to clear Burmese + next step. */
    public static String translateTrap(String msg) {
        String m = msg == null ? "" : msg;
        String low = m.toLowerCase(Locale.US);
        String head;
        if (low.contains("already have") || low.contains("already exists")
                || low.contains("already have user profile")) {
            head = "Router မှာ ဒီနာမည်နဲ့ ပလန် ရှိပြီးသားပါ။ နာမည်အသစ် ပြောင်းပါ၊ "
                    + "ဒါမှမဟုတ် ရှိပြီးသား ပလန်ကိုပဲ ပြင်သုံးပါ။";
        } else if (low.contains("invalid user name or password")
                || low.contains("not allowed") || low.contains("login failure")) {
            head = "Router Login မအောင်မြင်ပါ။ ဆက်တင်များမှာ Username / Password "
                    + "မှန်မမှန် စစ်ပါ။";
        } else if (low.contains("in use") || low.contains("used by")
                || low.contains("cannot remove") || low.contains("can't remove")) {
            head = "ဒီပလန်ကို ဘောက်ချာ/အသုံးပြုသူ ရှိနေလို့ ဖျက်မရပါ။ "
                    + "အရင် အဲဒီ ဘောက်ချာတွေ ကုန်မှ ဖျက်ပါ၊ ဒါမှမဟုတ် "
                    + "ဖုန်းထဲကပဲ ဖျက်ပါ။";
        } else if (low.contains("no such item") || low.contains("no such command")) {
            head = "Router မှာ ဒီပလန် မတွေ့ပါ။ ပလန်စာရင်းကို ⟳ နှိပ်ပြီး "
                    + "ပြန်ကြည့်ပါ။";
        } else if (low.contains("invalid value") || low.contains("bad parameter")
                || low.contains("unknown parameter") || low.contains("syntax")) {
            head = "ထည့်ထားတဲ့ တန်ဖိုး တခု Router က လက်မခံပါ။ နာမည်၊ Speed၊ "
                    + "သက်တမ်းကို ပြန်စစ်ပါ။";
        } else {
            head = "Router က ငြင်းလိုက်ပါတယ်။ အောက်က မူရင်း စာကို ကြည့်ပါ။";
        }
        return m.isEmpty() ? head : head + "\n\nRouter မူရင်းစာ: " + m;
    }
}
