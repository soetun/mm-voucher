package com.mobilemaster.voucher;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Pure logic for the v3.4 Vouchers + Customers pages (like Master Soe's
 * screenshots): voucher status/filter/batch and customer merging.
 * No Android dependencies so it is unit-testable on the JVM.
 */
public final class VoucherLogic {
    private VoucherLogic() { }

    // Voucher status codes
    public static final int ALL = -1;
    public static final int UNUSED = 0;
    public static final int PRINTED = 1;
    public static final int IN_USE = 2;
    public static final int ONLINE = 3;
    public static final int EXPIRED = 4;

    public static long parseLong(String v) {
        if (v == null) return 0;
        try { return Long.parseLong(v.trim()); } catch (Exception e) { return 0; }
    }

    /** RouterOS duration ("1d2h3m4s", "01:02:03") to seconds. */
    public static long durationSeconds(String v) {
        if (v == null || v.isEmpty()) return 0;
        long total = 0;
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(\\d+)\\s*([wdhms])").matcher(v);
        boolean any = false;
        while (m.find()) {
            any = true;
            long n;
            try { n = Long.parseLong(m.group(1)); }
            catch (NumberFormatException e) { return Long.MAX_VALUE / 4; }
            if (n > 100000000L) return Long.MAX_VALUE / 4;
            switch (m.group(2)) {
                case "w": total += n * 604800; break;
                case "d": total += n * 86400; break;
                case "h": total += n * 3600; break;
                case "m": total += n * 60; break;
                default: total += n; break;
            }
        }
        if (any) return total;
        String[] parts = v.split(":");
        if (parts.length == 3) {
            try {
                return Long.parseLong(parts[0]) * 3600
                        + Long.parseLong(parts[1]) * 60
                        + Long.parseLong(parts[2]);
            } catch (Exception ignored) { }
        }
        return 0;
    }

    /**
     * Status of one hotspot user row.
     * Expired wins, then Online now (in /ip/hotspot/active), then
     * In use (used some), then Printed, else Unused. A disabled user
     * counts as Expired only when it was actually used or a limit was
     * reached (the old expiry script disabled spent codes); a manually
     * disabled, never-used code is not "expired" — it shows as
     * Printed/Unused so stock counts stay honest.
     */
    public static int status(Map<String, String> r, Set<String> printed,
                             Set<String> onlineUsers) {
        if (r == null) return UNUSED;
        long uptime = durationSeconds(r.getOrDefault("uptime", ""))
                + durationSeconds(r.getOrDefault("_session-uptime", ""));
        long limitUp = durationSeconds(r.getOrDefault("limit-uptime", ""));
        // User counter + live session (counter lags until logout).
        long bytes = parseLong(r.get("bytes-in")) + parseLong(r.get("bytes-out"))
                + parseLong(r.get("_session-bytes"));
        long limitBytes = parseLong(r.get("limit-bytes-total"));
        boolean disabled = "yes".equals(r.getOrDefault("disabled", "no"));
        boolean used = uptime > 0 || bytes > 0;
        // Calendar validity: MMV2 writes EXP=<epoch> at first login.
        // Older unmarked codes have no EXP and RouterOS only counts
        // cumulative online time, so a 2-day code created a week ago
        // still looked "in use" (and still worked). For a used code
        // with a known creation time, creation + validity in the past
        // counts as expired; unused stock is never aged out here,
        // because its validity starts at first login.
        // EXP is router wall-clock-as-UTC; compare in that convention.
        long nowMs = System.currentTimeMillis();
        long nowSec = nowMs / 1000L + java.util.TimeZone.getDefault()
                .getOffset(nowMs) / 1000L;
        long exp = 0;
        java.util.regex.Matcher em = java.util.regex.Pattern
                .compile(" EXP=(\\d+)")
                .matcher(r.getOrDefault("comment", ""));
        if (em.find()) exp = parseLong(em.group(1));
        boolean calendarExpired = exp > 0 && nowSec >= exp;
        if (!calendarExpired && exp == 0 && used && limitUp > 0
                && !r.getOrDefault("comment", "").contains("MMV2")) {
            long createdMs = parseLong(r.get("_created"));
            if (createdMs > 0
                    && nowMs / 1000L >= createdMs / 1000L + limitUp)
                calendarExpired = true;
        }
        // VAL codes expire on calendar EXP only; a leftover
        // cumulative limit-uptime (pre-v6.28 stock) must not mark
        // them expired early.
        boolean valMarked = r.getOrDefault("comment", "")
                .contains("MMV2 VAL=");
        boolean limitReached = calendarExpired
                || (!valMarked && limitUp > 0 && uptime >= limitUp)
                || (limitBytes > 0 && bytes >= limitBytes);
        // A manually disabled code is not expired: bulk-clean must
        // never delete a paid code the owner only paused.
        if (limitReached) return EXPIRED;
        String name = r.getOrDefault("name", "");
        if ((onlineUsers != null && onlineUsers.contains(name))
                || "yes".equals(r.getOrDefault("_online", ""))) return ONLINE;
        if (uptime > 0 || bytes > 0) return IN_USE;
        if (printed != null && printed.contains(name)) return PRINTED;
        return UNUSED;
    }

    public static String statusName(int status) {
        switch (status) {
            case UNUSED: return "မသုံးရသေး";
            case PRINTED: return "ထုတ်ပြီး";
            case IN_USE: return "သုံးနေဆဲ";
            case ONLINE: return "အခု Online";
            case EXPIRED: return "သက်တမ်းကုန်";
            default: return "အားလုံး";
        }
    }

    /** Batch label: local record first, then "MM price yyyy-MM-dd"
     *  comment date, else unknown. Never invents a batch. */
    public static String batchOf(Map<String, String> r) {
        String b = r.getOrDefault("_batch", "").trim();
        if (!b.isEmpty()) return b;
        String comment = r.getOrDefault("comment", "");
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(\\d{4}-\\d{2}-\\d{2})").matcher(comment);
        if (m.find()) return m.group(1);
        return "မသိပါ";
    }

    /** Distinct batch labels, newest-looking first, unknown last. */
    public static List<String> batches(List<Map<String, String>> rows) {
        java.util.TreeSet<String> set = new java.util.TreeSet<>(
                Comparator.reverseOrder());
        boolean unknown = false;
        for (Map<String, String> r : rows) {
            String b = batchOf(r);
            if (b.equals("မသိပါ")) unknown = true; else set.add(b);
        }
        List<String> out = new ArrayList<>(set);
        if (unknown) out.add("မသိပါ");
        return out;
    }

    /** Counts indexed by status code (UNUSED..EXPIRED). */
    public static int[] counts(List<Map<String, String>> rows,
                               Set<String> printed, Set<String> onlineUsers) {
        int[] c = new int[5];
        for (Map<String, String> r : rows) c[status(r, printed, onlineUsers)]++;
        // "Unused" means never logged in, whether or not it was printed.
        c[UNUSED] += c[PRINTED];
        return c;
    }

    /**
     * Filter vouchers by status chip, plan profile, batch and search
     * text (code / plan / comment). Fast enough for 500+ rows: single
     * pass, no allocations per row beyond the result list.
     */
    public static List<Map<String, String>> filter(
            List<Map<String, String>> rows, int statusFilter,
            String planProfile, String batch, String search,
            Set<String> printed, Set<String> onlineUsers) {
        String q = search == null ? "" : search.trim().toLowerCase(Locale.US);
        List<Map<String, String>> out = new ArrayList<>();
        for (Map<String, String> r : rows) {
            if (statusFilter != ALL) {
                int st = status(r, printed, onlineUsers);
                if (st != statusFilter
                        && !(statusFilter == UNUSED && st == PRINTED)) continue;
            }
            if (planProfile != null && !planProfile.isEmpty()
                    && !planProfile.equals(r.getOrDefault("profile", ""))) continue;
            if (batch != null && !batch.isEmpty()
                    && !batch.equals(batchOf(r))) continue;
            if (!q.isEmpty()) {
                String code = r.getOrDefault("name", "").toLowerCase(Locale.US);
                String profile = r.getOrDefault("profile", "").toLowerCase(Locale.US);
                String comment = r.getOrDefault("comment", "").toLowerCase(Locale.US);
                if (!code.contains(q) && !profile.contains(q)
                        && !comment.contains(q)) continue;
            }
            out.add(r);
        }
        return out;
    }

    /** Price from a "MM 3000 2026-12-13" comment, 0 if absent. */
    public static int priceFromComment(String comment) {
        if (comment == null) return 0;
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("^MM\\s+(\\d+)").matcher(comment.trim());
        if (m.find()) {
            try { return Integer.parseInt(m.group(1)); }
            catch (Exception ignored) { }
        }
        return 0;
    }

    // ------------------------------------------------- create vouchers (v3.7)

    // Login types
    public static final int LOGIN_SINGLE = 0;   // username = password = code
    public static final int LOGIN_SEPARATE = 1; // username + password apart
    // Code types
    public static final int CODE_NUMERIC = 0;
    public static final int CODE_ALNUM = 1;
    public static final int CODE_LETTERS = 2;
    public static final int MAX_QUANTITY = 500;
    public static final int[] CODE_LENGTHS = {4, 6, 8, 10};

    /**
     * Characters for a code type. Letters/alphanumeric exclude the
     * confusing 0/O and 1/I/L so customers do not mistype codes;
     * numeric keeps all digits (like the reference screenshots).
     */
    public static String codeAlphabet(int codeType) {
        switch (codeType) {
            case CODE_NUMERIC: return "0123456789";
            case CODE_LETTERS: return "ABCDEFGHJKMNPQRSTUVWXYZ";
            default: return "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
        }
    }

    public static String generateCode(java.util.Random random, int codeType,
                                      int length) {
        String alphabet = codeAlphabet(codeType);
        int len = Math.max(1, length);
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++)
            sb.append(alphabet.charAt(random.nextInt(alphabet.length())));
        return sb.toString();
    }

    /** Total possible codes; capped so huge spaces stay finite. */
    public static double codeSpace(int codeType, int length) {
        return Math.pow(codeAlphabet(codeType).length(), Math.max(1, length));
    }

    /** Burmese error for a quantity, or null when 1..500. */
    public static String validateQuantity(Integer qty) {
        if (qty == null || qty <= 0)
            return "အရေအတွက် ထည့်ပါ။ ဥပမာ — 10";
        if (qty > MAX_QUANTITY)
            return "တခါတည်း အများဆုံး ၅၀၀ ခုပဲ ထုတ်လို့ရပါတယ်။ "
                    + "အရေအတွက် လျှော့ပါ။";
        return null;
    }

    /**
     * Warning when the quantity fills too much of the code space
     * (duplicates become likely, e.g. 500 x 4-digit numeric), with a
     * longer-code suggestion. Null when the space is comfortable.
     */
    public static String codeSpaceWarning(int qty, int codeType, int length) {
        double space = codeSpace(codeType, length);
        if (qty < space * 0.05) return null;
        int suggest = length;
        for (int len : CODE_LENGTHS) {
            if (len > length && qty < codeSpace(codeType, len) * 0.05) {
                suggest = len;
                break;
            }
        }
        return "အရေအတွက် " + qty + " ခုအတွက် Code " + length
                + " လုံးက တိုလွန်းနိုင်ပါတယ် — ထပ်တဲ့ Code တွေ "
                + "များလာနိုင်ပါတယ်။"
                + (suggest > length
                    ? " Code အရှည် " + suggest + " လုံး ပြောင်းတာ ပိုကောင်းပါတယ်။"
                    : "");
    }

    /** Router comment carrying price + batch date/time for filtering. */
    public static String batchComment(int price, String batch) {
        return "MM " + Math.max(0, price) + " " + (batch == null ? "" : batch);
    }

    /** /ip/hotspot/user/add args with plan limits applied per voucher. */
    public static String[] userAddArgs(String name, String password,
                                       String profile, String limitUptime,
                                       long limitBytesTotal, String comment) {
        java.util.List<String> args = new ArrayList<>();
        args.add("/ip/hotspot/user/add");
        args.add("=name=" + name);
        args.add("=password=" + password);
        args.add("=profile=" + profile);
        if (limitUptime != null && !limitUptime.isEmpty())
            args.add("=limit-uptime=" + limitUptime);
        if (limitBytesTotal > 0)
            args.add("=limit-bytes-total=" + limitBytesTotal);
        if (comment != null && !comment.isEmpty())
            args.add("=comment=" + comment);
        return args.toArray(new String[0]);
    }

    /**
     * Read-back check of a just-created hotspot user (v6.28): the
     * code is only sellable when the router row really carries
     * username=password=code (code-only login), the plan profile,
     * no single-server restriction (server unset or "all", so every
     * hotspot portal accepts it), the expected limit-uptime
     * (0 for calendar-validity codes), the expected data cap, the
     * MMV2 marker comment, and is enabled. Returns a Burmese
     * mismatch reason, or null when the row is correct.
     */
    public static String verifyCreatedUser(Map<String, String> r,
            String code, String profile, long expectedLimitUptimeSec,
            long expectedLimitBytes, String expectedComment) {
        if (r == null || r.isEmpty())
            return "gateway ထဲမှာ code မတွေ့ပါ";
        if (!code.equals(r.getOrDefault("name", "")))
            return "code နာမည် မမှန်ပါ";
        if (!code.equals(r.getOrDefault("password", "")))
            return "password က code နဲ့ မတူပါ";
        if (!profile.equals(r.getOrDefault("profile", "")))
            return "profile မမှန်ပါ (" + r.getOrDefault("profile", "?")
                    + ")";
        String server = r.getOrDefault("server", "").trim();
        if (!server.isEmpty() && !"all".equalsIgnoreCase(server))
            return "hotspot server တစ်ခုတည်းမှာပဲ သုံးလို့ရနေပါတယ် ("
                    + server + ")";
        long lu = durationSeconds(r.getOrDefault("limit-uptime", ""));
        if (lu != expectedLimitUptimeSec)
            return "limit-uptime မမှန်ပါ (" + lu + "s)";
        long lb = parseLong(r.get("limit-bytes-total"));
        if (lb != expectedLimitBytes)
            return "data limit မမှန်ပါ (" + lb + ")";
        if (expectedComment != null && !expectedComment.isEmpty()
                && !expectedComment.equals(
                        r.getOrDefault("comment", "")))
            return "သက်တမ်း marker မမှန်ပါ";
        if ("yes".equals(r.getOrDefault("disabled", "no")))
            return "code က disabled ဖြစ်နေပါတယ်";
        return null;
    }

    /**
     * True only for a duplicate hotspot USER trap (RouterOS:
     * "already have user with this name"). A duplicate profile trap
     * ("already have user profile with this name") or any other
     * "already ..." message is not a voucher-code duplicate and must
     * not be swallowed as one.
     */
    public static boolean isDuplicateTrap(String msg) {
        String m = msg == null ? "" : msg.toLowerCase(Locale.US);
        return m.contains("already") && m.contains("user")
                && !m.contains("profile");
    }

    /**
     * Sales summary {soldCount, totalKyats} over voucher rows.
     * A voucher counts as sold only when there is evidence it left
     * the shop: it was printed (name in the printed set) or it was
     * used (uptime > 0, bytes > 0, or currently online). Unsold,
     * unused, unprinted stock is not income. Price comes from the
     * "MM <price> ..." comment. Rows are de-duplicated by
     * name+comment: the same row listed twice counts once, while a
     * code name reused in a later batch (different comment) counts
     * again.
     */
    public static long[] salesSummary(List<Map<String, String>> rows,
                                      Set<String> printed) {
        long count = 0;
        long total = 0;
        if (rows == null) return new long[]{0, 0};
        Map<String, Integer> priceByKey = new LinkedHashMap<>();
        Set<String> soldKeys = new java.util.HashSet<>();
        for (Map<String, String> r : rows) {
            if (r == null) continue;
            String name = r.getOrDefault("name", "");
            String comment = r.getOrDefault("comment", "");
            String key = name + "\u0000" + comment;
            priceByKey.putIfAbsent(key, priceFromComment(comment));
            boolean used = durationSeconds(r.getOrDefault("uptime", "")) > 0
                    || parseLong(r.get("bytes-in"))
                            + parseLong(r.get("bytes-out")) > 0
                    || "yes".equals(r.getOrDefault("_online", ""));
            boolean wasPrinted = printed != null && printed.contains(name);
            if (used || wasPrinted) soldKeys.add(key);
        }
        for (String key : soldKeys) {
            count++;
            total += priceByKey.getOrDefault(key, 0);
        }
        return new long[]{count, total};
    }

    // ---------------------------------------------------------- customers

    /** One customer device merged from active/host/lease/binding/queue. */
    public static final class Client {
        public String mac = "";
        public String ip = "";
        public String name = "";        // device host-name, else MAC
        public String user = "";        // voucher code in use, "" if none
        public String server = "";      // hotspot server / network name
        public long bytes = 0;          // max(host, active) traffic
        public long sessionBytes = 0;   // active session only
        public String uptime = "";      // active or host uptime
        public String since = "";       // lease last-seen if known
        public boolean present = false; // seen in active/host/bound lease
        public boolean online = false;  // in /ip/hotspot/active
        public boolean authorized = false;
        public String bindingType = ""; // bypassed / blocked / regular / ""
        public String bindingId = "";
        public String activeId = "";
        public String hostId = "";
        public String queueId = "";
        public String queueRate = "";   // simple queue max-limit

        public boolean hasVoucher() { return user != null && !user.isEmpty(); }
        public boolean isBypassed() { return "bypassed".equals(bindingType); }
        public boolean isBlocked() { return "blocked".equals(bindingType); }
        /** Badge kind: 0 voucher code, 1 no voucher, 2 bypass, 3 blocked. */
        public int badgeKind() {
            if (isBlocked()) return 3;
            if (isBypassed()) return 2;
            if (hasVoucher()) return 0;
            return 1;
        }
    }

    private static String keyOf(String mac, String ip) {
        String m = mac == null ? "" : mac.trim().toUpperCase(Locale.US);
        if (!m.isEmpty()) return "M:" + m;
        String a = ip == null ? "" : ip.trim();
        return a.isEmpty() ? "" : "I:" + a;
    }

    private static Client getOrCreate(Map<String, Client> map,
                                      String mac, String ip) {
        String key = keyOf(mac, ip);
        if (key.isEmpty()) return null;
        Client c = map.get(key);
        if (c == null) {
            // Same device may first appear by IP only, later by MAC.
            if (key.startsWith("M:") && ip != null && !ip.trim().isEmpty()) {
                c = map.remove("I:" + ip.trim());
                if (c != null) map.put(key, c);
            }
        }
        if (c == null) {
            c = new Client();
            map.put(key, c);
        }
        if (mac != null && !mac.trim().isEmpty())
            c.mac = mac.trim().toUpperCase(Locale.US);
        if (ip != null && !ip.trim().isEmpty()) c.ip = ip.trim();
        return c;
    }

    /**
     * Merge RouterOS rows into customer devices.
     * active: /ip/hotspot/active, host: /ip/hotspot/host,
     * lease: /ip/dhcp-server/lease, binding: /ip/hotspot/ip-binding,
     * queue: /queue/simple. Any list may be null/empty.
     * Binding/queue-only entries are included with present=false so
     * quick-action lists can show them; the main list filters present.
     */
    public static List<Client> mergeCustomers(
            List<Map<String, String>> active,
            List<Map<String, String>> host,
            List<Map<String, String>> lease,
            List<Map<String, String>> binding,
            List<Map<String, String>> queue) {
        Map<String, Client> map = new LinkedHashMap<>();
        if (lease != null) for (Map<String, String> r : lease) {
            Client c = getOrCreate(map, r.get("mac-address"), r.get("address"));
            if (c == null) continue;
            String hostName = r.getOrDefault("host-name", "").trim();
            if (!hostName.isEmpty()) c.name = hostName;
            if ("bound".equals(r.getOrDefault("status", ""))) c.present = true;
            String seen = r.getOrDefault("last-seen", "").trim();
            if (!seen.isEmpty()) c.since = seen;
        }
        if (host != null) for (Map<String, String> r : host) {
            Client c = getOrCreate(map, r.get("mac-address"), r.get("address"));
            if (c == null) continue;
            c.present = true;
            c.hostId = r.getOrDefault(".id", "");
            c.server = r.getOrDefault("server", c.server);
            if (c.uptime.isEmpty()) c.uptime = r.getOrDefault("uptime", "");
            long b = parseLong(r.get("bytes-in")) + parseLong(r.get("bytes-out"));
            if (b > c.bytes) c.bytes = b;
            if ("yes".equals(r.getOrDefault("authorized", ""))) c.authorized = true;
            if ("yes".equals(r.getOrDefault("bypassed", ""))
                    && c.bindingType.isEmpty()) c.bindingType = "bypassed";
        }
        if (active != null) for (Map<String, String> r : active) {
            Client c = getOrCreate(map, r.get("mac-address"), r.get("address"));
            // Some restricted RouterOS API users receive active rows without
            // address/mac fields. Keep those online users visible by user
            // name instead of silently dropping the row.
            if (c == null) {
                String fallback = r.getOrDefault("user", "").trim();
                if (!fallback.isEmpty()) {
                    c = map.get("U:" + fallback);
                    if (c == null) {
                        c = new Client();
                        map.put("U:" + fallback, c);
                    }
                }
            }
            if (c == null) continue;
            c.present = true;
            c.online = true;
            c.authorized = true;
            c.activeId = r.getOrDefault(".id", "");
            c.user = r.getOrDefault("user", "").trim();
            c.server = r.getOrDefault("server", c.server);
            c.uptime = r.getOrDefault("uptime", c.uptime);
            long b = parseLong(r.get("bytes-in")) + parseLong(r.get("bytes-out"));
            if (b > c.bytes) c.bytes = b;
            // Active-session bytes only (host counter can include
            // traffic from before this voucher login).
            if (b > c.sessionBytes) c.sessionBytes = b;
        }
        if (binding != null) for (Map<String, String> r : binding) {
            if ("yes".equals(r.getOrDefault("disabled", "no"))) continue;
            Client c = getOrCreate(map, r.get("mac-address"), r.get("address"));
            if (c == null) continue;
            c.bindingType = r.getOrDefault("type", "").trim();
            c.bindingId = r.getOrDefault(".id", "");
        }
        if (queue != null) for (Map<String, String> r : queue) {
            if ("yes".equals(r.getOrDefault("disabled", "no"))) continue;
            // Dynamic hotspot queues come from profile rate-limit;
            // never adopt them as our MM- speed limit.
            if ("yes".equals(r.getOrDefault("dynamic", "no"))) continue;
            if (!r.getOrDefault("name", "").startsWith("MM-")) continue;
            String target = r.getOrDefault("target", "").trim();
            String ip = target.split("/")[0].trim();
            // Only attach queues that target a known device IP, or our
            // own MobileMaster queues; never invent a customer for a
            // random queue.
            Client c = null;
            for (Client known : map.values()) {
                if (!ip.isEmpty() && ip.equals(known.ip)) { c = known; break; }
            }
            if (c == null && r.getOrDefault("name", "").startsWith("MM-"))
                c = getOrCreate(map, "", ip);
            if (c == null) continue;
            c.queueId = r.getOrDefault(".id", "");
            c.queueRate = r.getOrDefault("max-limit", "");
        }
        List<Client> out = new ArrayList<>(map.values());
        for (Client c : out) {
            if (c.name == null || c.name.isEmpty())
                c.name = c.user != null && !c.user.isEmpty() ? c.user
                        : (c.mac.isEmpty() ? c.ip : c.mac.toLowerCase(Locale.US));
        }
        // Online first, then voucher users, then name.
        out.sort((a, b) -> {
            if (a.online != b.online) return a.online ? -1 : 1;
            if (a.present != b.present) return a.present ? -1 : 1;
            return a.name.compareToIgnoreCase(b.name);
        });
        return out;
    }

    /** True if this client looks like Master Soe's own phone. */
    public static boolean isOwnDevice(Client c, Set<String> ownIps) {
        return c != null && ownIps != null && ownIps.contains(c.ip);
    }

    /** /ip/hotspot/ip-binding/add args for block or bypass. */
    public static String[] bindingAddArgs(String mac, String type) {
        return bindingAddArgs(mac, type, null);
    }

    /**
     * Binding args scoped to one hotspot server. RouterOS ip-binding
     * defaults to server=all; on a multi-hotspot router a block/bypass
     * meant for one network must name its server, otherwise it leaks
     * onto the other hotspots. A null/empty/"all" server keeps the
     * router default (no =server= argument).
     */
    public static String[] bindingAddArgs(String mac, String type,
                                          String server) {
        List<String> args = new ArrayList<>();
        args.add("/ip/hotspot/ip-binding/add");
        args.add("=mac-address=" + (mac == null ? ""
                : mac.trim().toUpperCase(Locale.US)));
        String srv = server == null ? "" : server.trim();
        if (!srv.isEmpty() && !"all".equalsIgnoreCase(srv))
            args.add("=server=" + srv);
        args.add("=type=" + type);
        args.add("=comment=MobileMaster");
        return args.toArray(new String[0]);
    }

    /** /queue/simple/add args: per-device speed limit by IP.
     *  max-limit is upload/download, e.g. 2M/10M. */
    public static String[] speedQueueAddArgs(String ip, double downMbps,
                                             double upMbps) {
        String rate = PlanLogic.rateLimit(downMbps, upMbps);
        return new String[]{"/queue/simple/add",
                "=name=MM-" + ip.trim(),
                "=target=" + ip.trim() + "/32",
                "=max-limit=" + rate,
                "=comment=MobileMaster speed limit"};
    }

    public static String[] speedQueueSetArgs(String id, double downMbps,
                                             double upMbps) {
        return new String[]{"/queue/simple/set",
                "=.id=" + id,
                "=max-limit=" + PlanLogic.rateLimit(downMbps, upMbps),
                "=disabled=no"};
    }

    /** Human data size for customer/voucher cards. */
    public static String fmtBytes(long b) {
        if (b <= 0) return "0 B";
        double gb = b / 1073741824.0;
        if (gb >= 1) return String.format(Locale.US, "%.2f GB", gb);
        double mb = b / 1048576.0;
        if (mb >= 1) return String.format(Locale.US, "%.1f MB", mb);
        double kb = b / 1024.0;
        if (kb >= 1) return String.format(Locale.US, "%.0f KB", kb);
        return b + " B";
    }
}

/**
 * Missing-voucher resync (v7.2): codes the app created/printed that
 * never reached the gateway. Kept in this file because build/CI
 * compile an explicit file list. Local record format:
 * code \t createdMillis \t batch \t profile \t price \t limit
 *      \t dataGb \t expiryMode \t state
 * Legacy 3-field lines have no plan: unknown-plan, never guessed.
 */

final class ResyncLogic {
    private ResyncLogic() { }

    public static final String VERIFIED = "verified";
    public static final String UNVERIFIED = "unverified";

    /** One locally recorded code with whatever plan data we stored. */
    public static final class LocalCode {
        public String code = "";
        public long createdMs = 0;
        public String batch = "";
        public String profile = "";
        public int price = 0;
        public String limit = "";
        public double dataGb = 0;
        public int expiryMode = 0;
        public String state = "";

        /** True when the stored record alone can rebuild the user. */
        public boolean hasPlan() {
            return !profile.trim().isEmpty() && !limit.trim().isEmpty();
        }
    }

    private static String clean(String s) {
        return s == null ? "" : s.replace('\t', ' ').replace('\n', ' ')
                .replace('\r', ' ').trim();
    }

    /** Parse voucher_meta text; legacy 3-field lines stay unknown-plan. */
    public static Map<String, LocalCode> parseMeta(String saved) {
        Map<String, LocalCode> map = new LinkedHashMap<>();
        if (saved == null || saved.isEmpty()) return map;
        for (String line : saved.split("\n")) {
            String[] p = line.split("\t", -1);
            if (p.length < 3) continue;
            LocalCode c = new LocalCode();
            c.code = clean(p[0]);
            if (c.code.isEmpty()) continue;
            c.createdMs = VoucherLogic.parseLong(p[1]);
            c.batch = clean(p[2]);
            if (p.length > 3) c.profile = clean(p[3]);
            if (p.length > 4) c.price = (int) VoucherLogic.parseLong(p[4]);
            if (p.length > 5) c.limit = clean(p[5]);
            if (p.length > 6) {
                try { c.dataGb = Double.parseDouble(p[6].trim()); }
                catch (Exception ignored) { c.dataGb = 0; }
            }
            if (p.length > 7) c.expiryMode =
                    (int) VoucherLogic.parseLong(p[7]);
            if (p.length > 8) c.state = clean(p[8]);
            map.put(c.code, c);
        }
        return map;
    }

    public static String serializeMeta(Map<String, LocalCode> map) {
        StringBuilder sb = new StringBuilder();
        for (LocalCode c : map.values()) {
            if (c.code == null || c.code.trim().isEmpty()) continue;
            if (sb.length() > 0) sb.append("\n");
            sb.append(clean(c.code)).append('\t').append(c.createdMs)
                    .append('\t').append(clean(c.batch))
                    .append('\t').append(clean(c.profile))
                    .append('\t').append(c.price)
                    .append('\t').append(clean(c.limit))
                    .append('\t').append(c.dataGb)
                    .append('\t').append(c.expiryMode)
                    .append('\t').append(clean(c.state));
        }
        return sb.toString();
    }

    /**
     * Local codes missing on the router. Candidates come from the
     * meta records plus extra local evidence (printed codes, sales
     * ledger codes) that may have no meta row. Anything already on
     * the router is excluded — resync never duplicates, and codes
     * the owner deleted in the app have their meta/printed record
     * removed at delete time so they are not resurrected.
     */
    public static List<LocalCode> missing(Map<String, LocalCode> meta,
            Set<String> extraLocalCodes, Set<String> routerNames) {
        Map<String, LocalCode> candidates = new LinkedHashMap<>();
        if (meta != null) candidates.putAll(meta);
        if (extraLocalCodes != null) {
            for (String code : extraLocalCodes) {
                String c = clean(code);
                if (!c.isEmpty() && !candidates.containsKey(c)) {
                    LocalCode lc = new LocalCode();
                    lc.code = c;
                    candidates.put(c, lc);
                }
            }
        }
        List<LocalCode> out = new ArrayList<>();
        for (LocalCode c : candidates.values()) {
            if (c.code.isEmpty() || "default-trial".equals(c.code))
                continue;
            if (routerNames != null && routerNames.contains(c.code))
                continue;
            out.add(c);
        }
        return out;
    }

    /** Default resync window: only codes from the last 7 days
     *  (plus unverified attempts) are shown. Older local records
     *  are mostly used/expired/deleted codes the router cleanup
     *  already removed — listing them all (1700+) is wrong and
     *  a send-all would resurrect them (v7.4). */
    public static final long RECENT_MS = 7L * 24 * 60 * 60 * 1000;

    /** True when a missing code plausibly still matters: an
     *  unverified create attempt, or created within 7 days.
     *  No creation date (printed/ledger-only legacy) = old. */
    public static boolean isRecent(LocalCode c, long nowMs) {
        if (c == null) return false;
        if (UNVERIFIED.equals(c.state)) return true;
        return c.createdMs > 0 && c.createdMs >= nowMs - RECENT_MS;
    }

    private static void sortNewestFirst(List<LocalCode> list) {
        list.sort((a, b) -> {
            int byDate = Long.compare(b.createdMs, a.createdMs);
            return byDate != 0 ? byDate : a.code.compareTo(b.code);
        });
    }

    /** [recent, old], each newest first. Old is count-only in UI. */
    public static List<List<LocalCode>> partitionRecent(
            List<LocalCode> missing, long nowMs) {
        List<LocalCode> recent = new ArrayList<>();
        List<LocalCode> old = new ArrayList<>();
        if (missing != null) {
            for (LocalCode c : missing)
                (isRecent(c, nowMs) ? recent : old).add(c);
        }
        sortNewestFirst(recent);
        sortNewestFirst(old);
        List<List<LocalCode>> out = new ArrayList<>();
        out.add(recent);
        out.add(old);
        return out;
    }

    /** Search ALL missing codes (old included) by typed code.
     *  Exact match first, then contains, newest first. */
    public static List<LocalCode> search(List<LocalCode> missing,
                                         String query) {
        List<LocalCode> out = new ArrayList<>();
        String q = clean(query).toLowerCase(java.util.Locale.US);
        if (q.isEmpty() || missing == null) return out;
        List<LocalCode> partial = new ArrayList<>();
        for (LocalCode c : missing) {
            String code = c.code.toLowerCase(java.util.Locale.US);
            if (code.equals(q)) out.add(c);
            else if (code.contains(q)) partial.add(c);
        }
        sortNewestFirst(out);
        sortNewestFirst(partial);
        out.addAll(partial);
        return out;
    }

    // Local-record hints for a missing code (v7.5). A code that
    // is not on the router has NO usage record anywhere, so
    // used/unused can never be shown — these flags only say what
    // the phone itself recorded (printed / sale ledger / batch /
    // unverified create), never whether a customer used it.
    public static final int HINT_PRINTED = 1;
    public static final int HINT_LEDGER = 2;
    public static final int HINT_BATCH = 4;
    public static final int HINT_UNVERIFIED = 8;
    public static final int HINT_RECORD = 16;

    public static int hintFlags(LocalCode c, boolean printed,
                                boolean inLedger) {
        if (c == null) return 0;
        int flags = 0;
        if (printed) flags |= HINT_PRINTED;
        if (inLedger) flags |= HINT_LEDGER;
        if (c.batch != null && !c.batch.trim().isEmpty())
            flags |= HINT_BATCH;
        if (UNVERIFIED.equals(c.state)) flags |= HINT_UNVERIFIED;
        if (c.createdMs > 0 || c.hasPlan()) flags |= HINT_RECORD;
        return flags;
    }

    // Sale filter (v7.7). Audit: a sale-ledger entry is only
    // created for a code that WAS on the router and printed or
    // used (updateSales) — generation alone never creates one.
    // So "no sale record" is the best unsold signal available,
    // but NOT proof: a code sold by hand with no record looks
    // unsold. UI wording must say phone record only.
    public static final int SALE_ALL = 0;
    public static final int SALE_UNSOLD = 1;
    public static final int SALE_SOLD = 2;

    public static List<LocalCode> filterBySale(List<LocalCode> items,
            Set<String> ledgerCodes, int mode) {
        List<LocalCode> out = new ArrayList<>();
        if (items == null) return out;
        for (LocalCode c : items) {
            boolean sold = ledgerCodes != null
                    && ledgerCodes.contains(c.code);
            if (mode == SALE_UNSOLD && sold) continue;
            if (mode == SALE_SOLD && !sold) continue;
            out.add(c);
        }
        return out;
    }

    // Multi-card entry (v7.8). He holds unsold printed cards
    // but every missing code has a sale record, so no filter can
    // identify them — he types/pastes the codes off the cards.
    /** Parse typed/pasted card codes: space, comma, semicolon
     *  or newline separated; Burmese numerals accepted;
     *  duplicates removed, order kept. */
    public static List<String> parseCardCodes(String text) {
        List<String> out = new ArrayList<>();
        if (text == null) return out;
        StringBuilder norm = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= '\u1040' && c <= '\u1049')
                c = (char) ('0' + (c - '\u1040'));
            norm.append(c);
        }
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (String tok : norm.toString().split("[\\s,;]+")) {
            String code = tok.trim();
            if (code.isEmpty()) continue;
            if (seen.add(code.toLowerCase(java.util.Locale.US)))
                out.add(code);
        }
        return out;
    }

    /** Result of matching card codes against missing/router. */
    public static final class CardMatch {
        public final List<LocalCode> found = new ArrayList<>();
        public final List<String> notFound = new ArrayList<>();
        public final List<String> onRouter = new ArrayList<>();
    }

    /** Match typed card codes: found = in missing list (all,
     *  old included, canonical code/plan kept); onRouter =
     *  already on gateway, never resent; notFound = no local
     *  record, never guessed or sent. Case-insensitive. */
    public static CardMatch matchCardCodes(List<String> typed,
            List<LocalCode> missing, Set<String> routerNames) {
        CardMatch m = new CardMatch();
        Map<String, LocalCode> byLower = new HashMap<>();
        if (missing != null)
            for (LocalCode c : missing)
                byLower.put(c.code.toLowerCase(java.util.Locale.US), c);
        java.util.Set<String> routerLower = new java.util.HashSet<>();
        if (routerNames != null)
            for (String n : routerNames)
                routerLower.add(n.toLowerCase(java.util.Locale.US));
        if (typed != null) {
            for (String code : typed) {
                String key = code.toLowerCase(java.util.Locale.US);
                LocalCode hit = byLower.get(key);
                if (hit != null) m.found.add(hit);
                else if (routerLower.contains(key)) m.onRouter.add(code);
                else m.notFound.add(code);
            }
        }
        return m;
    }

    private static String csvCell(String s) {
        String v = s == null ? "" : s;
        if (v.contains(",") || v.contains("\"")
                || v.contains("\n") || v.contains("\r"))
            return "\"" + v.replace("\"", "\"\"") + "\"";
        return v;
    }

    /**
     * Plain CSV of missing codes for the gateway checker
     * (Manus): code, plan, created date, phone-record hints.
     * Contains LIVE codes — the UI warns to send it only to
     * the checker, never to anyone else (v7.5).
     */
    public static String exportCsv(List<LocalCode> items,
            Map<String, String> planByCode,
            Set<String> printedCodes, Set<String> ledgerCodes) {
        StringBuilder sb = new StringBuilder(
                "code,plan,created_date,printed,sale_record,batch");
        java.text.SimpleDateFormat df = new java.text.SimpleDateFormat(
                "yyyy-MM-dd", java.util.Locale.US);
        if (items != null) {
            for (LocalCode c : items) {
                String plan = planByCode == null ? null
                        : planByCode.get(c.code);
                if (plan == null || plan.trim().isEmpty())
                    plan = c.profile;
                if (plan == null || plan.trim().isEmpty())
                    plan = "unknown";
                sb.append("\n")
                        .append(csvCell(c.code)).append(",")
                        .append(csvCell(plan.trim())).append(",")
                        .append(c.createdMs > 0
                                ? df.format(new java.util.Date(c.createdMs))
                                : "")
                        .append(",")
                        .append(printedCodes != null
                                && printedCodes.contains(c.code)
                                ? "yes" : "no")
                        .append(",")
                        .append(ledgerCodes != null
                                && ledgerCodes.contains(c.code)
                                ? "yes" : "no")
                        .append(",").append(csvCell(c.batch));
            }
        }
        return sb.toString();
    }

    /**
     * Split CSV text into numbered parts, each shorter than
     * maxChars, for chat apps with a character limit (Manus
     * 3000; the full list was 21745). Header repeats in every
     * part. Fallback only — file share is the main route (v7.6).
     */
    public static java.util.List<String> chunkText(String csv,
                                                   int maxChars) {
        java.util.List<String> parts = new java.util.ArrayList<>();
        if (csv == null || csv.isEmpty()) return parts;
        int limit = Math.max(200, maxChars);
        String[] lines = csv.split("\n", -1);
        String header = lines.length > 0 ? lines[0] : "";
        // Reserve room for the "part i/n" title line.
        int budget = limit - 24;
        java.util.List<String> bodies = new java.util.ArrayList<>();
        StringBuilder cur = new StringBuilder(header);
        for (int i = 1; i < lines.length; i++) {
            String line = lines[i];
            // A single over-long line is hard-split.
            while (line.length() > budget - header.length() - 1) {
                int room = budget - cur.length() - 1;
                if (room <= 0) {
                    bodies.add(cur.toString());
                    cur = new StringBuilder(header);
                    continue;
                }
                cur.append("\n").append(line, 0, room);
                line = line.substring(room);
                bodies.add(cur.toString());
                cur = new StringBuilder(header);
            }
            if (cur.length() + 1 + line.length() > budget
                    && cur.length() > header.length()) {
                bodies.add(cur.toString());
                cur = new StringBuilder(header);
            }
            cur.append("\n").append(line);
        }
        if (cur.length() > header.length() || bodies.isEmpty())
            bodies.add(cur.toString());
        int total = bodies.size();
        for (int i = 0; i < total; i++)
            parts.add("\u1021\u1015\u102d\u102f\u1004\u103a\u1038 "
                    + (i + 1) + "/" + total + "\n" + bodies.get(i));
        return parts;
    }

    /** Only the codes the owner ticked — never send-all. */
    public static List<LocalCode> selectedOnly(
            List<LocalCode> items, Set<String> selectedCodes) {
        List<LocalCode> out = new ArrayList<>();
        if (items == null || selectedCodes == null) return out;
        for (LocalCode c : items)
            if (selectedCodes.contains(c.code)) out.add(c);
        return out;
    }

    /** Split missing codes into plan-known (safe to resend) and
     *  unknown-plan (owner must choose; never guessed). */
    public static List<List<LocalCode>> splitByPlan(
            List<LocalCode> missing, Set<String> ledgerPlanCodes) {
        List<LocalCode> known = new ArrayList<>();
        List<LocalCode> unknown = new ArrayList<>();
        for (LocalCode c : missing) {
            boolean ledgerPlan = ledgerPlanCodes != null
                    && ledgerPlanCodes.contains(c.code);
            if (c.hasPlan() || ledgerPlan) known.add(c);
            else unknown.add(c);
        }
        List<List<LocalCode>> out = new ArrayList<>();
        out.add(known);
        out.add(unknown);
        return out;
    }

    /** Codes recorded locally that ARE on the router (state heal). */
    public static Set<String> presentCodes(Map<String, LocalCode> meta,
            Set<String> routerNames) {
        Set<String> out = new LinkedHashSet<>();
        if (meta == null || routerNames == null) return out;
        for (String code : meta.keySet())
            if (routerNames.contains(code)) out.add(code);
        return out;
    }
}
