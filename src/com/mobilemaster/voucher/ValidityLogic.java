package com.mobilemaster.voucher;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * One voucher code = one device, with optional wall-clock validity
 * counted from the first login (v6.2).
 *
 * How it works, and why old codes are untouched:
 *  - Only vouchers created by v6.2+ carry a marker in their RouterOS
 *    comment: "MMV2 VAL=<seconds>" when calendar validity is on, or
 *    "MMV2 DEV=1" when only the one-device binding is wanted. The
 *    on-login script and the expiry checker both ignore every user
 *    without a marker, so codes issued before v6.2 keep behaving
 *    exactly as before.
 *  - On the first login of a marked code, the profile on-login script
 *    binds the user to that device's MAC address (so the same code is
 *    rejected on any other device). For VAL codes it also appends
 *    "EXP=<epoch>" to the comment once, where epoch is first-login
 *    time + validity. The epoch is computed from the router's local
 *    clock fields treated as UTC; the checker uses the same
 *    convention, so the difference is exact in a no-DST timezone such
 *    as Asia/Yangon.
 *  - A scheduler runs the checker every 30 seconds. Once EXP is
 *    reached it removes the active session, the cookie and the user
 *    itself, so the device is asked for a new code. Offline time
 *    counts: validity is calendar time, not cumulative online time.
 *    VAL vouchers therefore carry limit-uptime=0s (v6.28): a
 *    cumulative limit-uptime equal to the validity would cut a code
 *    that is online continuously before its calendar expiry and
 *    needed a gateway-side normalize script to undo. The data cap
 *    (limit-bytes-total) still applies, so it can end a code earlier.
 *    Uptime-mode (DEV) vouchers keep their cumulative limit-uptime.
 *  - Device reset (phone changed) clears only the MAC binding; on the
 *    next login the script re-binds to the new device. EXP is kept,
 *    so validity does not restart.
 *  - The script segment is fenced by SCRIPT_BEGIN / SCRIPT_END lines
 *    so it can be merged into / stripped from a profile's existing
 *    on-login script without touching the owner's own script text.
 *    mergeScript/stripScript also remove the old v6.1 "# MMV-EXPIRY"
 *    script (which applied to every user and only disabled them).
 */
public final class ValidityLogic {
    private ValidityLogic() {}

    public static final String MARKER = "MMV2 VAL=";
    public static final String DEVICE_MARKER = "MMV2 DEV=1";
    public static final String CHECKER_NAME = "mmv2-check";
    public static final String SCRIPT_BEGIN = "# MMV2-BEGIN";
    public static final String SCRIPT_END = "# MMV2-END";
    public static final String OLD_EXPIRY_MARK = "# MMV-EXPIRY";

    /** Exact v6.1 expiry script, for clean removal during migration. */
    private static final String OLD_EXPIRY_SCRIPT = OLD_EXPIRY_MARK + "\n"
            + ":local u $user\n"
            + ":local id [/ip hotspot user find where name=$u]\n"
            + ":if ([:len $id] > 0) do={\n"
            + ":local lu [/ip hotspot user get $id limit-uptime]\n"
            + ":if ([/ip hotspot user get $id uptime] = 0s && $lu > 0s && "
            + "[:len [/system scheduler find where name=(\"mmv-\" . $u)]] = 0) do={\n"
            + ":local ev (\"/ip hotspot user disable [find name=\\\"\" . $u . \"\\\"]; "
            + "/ip hotspot active remove [find user=\\\"\" . $u . \"\\\"]; "
            + "/ip hotspot cookie remove [find user=\\\"\" . $u . \"\\\"]; "
            + "/system scheduler remove [find name=\\\"mmv-\" . $u . \"\\\"]\")\n"
            + "/system scheduler add name=(\"mmv-\" . $u) interval=$lu "
            + "start-date=[/system clock get date] start-time=[/system clock get time] "
            + "on-event=$ev comment=\"MMV expiry\"\n"
            + "}\n}";

    /** RouterOS snippet: sets :local now to local-clock epoch seconds. */
    private static final String NOW_EPOCH = String.join("\n",
            ":local d [/system clock get date];",
            ":local t [/system clock get time];",
            ":local y 0; :local mon 0; :local day 0;",
            ":if ([:pick $d 4 5] = \"-\") do={",
            "  :set y [:tonum [:pick $d 0 4]];",
            "  :set mon [:tonum [:pick $d 5 7]];",
            "  :set day [:tonum [:pick $d 8 10]];",
            "} else={",
            "  :local ms \"janfebmaraprmayjunjulaugsepoctnovdec\";",
            "  :set mon (([:find $ms [:pick $d 0 3]] / 3) + 1);",
            "  :set day [:tonum [:pick $d 4 6]];",
            "  :set y [:tonum [:pick $d 7 11]];",
            "}",
            ":local yy $y;",
            ":if ($mon <= 2) do={ :set yy ($yy - 1); }",
            ":local era ($yy / 400);",
            ":local yoe ($yy - ($era * 400));",
            ":local mp (($mon + 9) % 12);",
            ":local doy (((153 * $mp + 2) / 5) + $day - 1);",
            ":local doe (($yoe * 365) + ($yoe / 4) - ($yoe / 100) + $doy);",
            ":local days (($era * 146097) + $doe - 719468);",
            ":local now (($days * 86400)"
                    + " + ([:tonum [:pick $t 0 2]] * 3600)"
                    + " + ([:tonum [:pick $t 3 5]] * 60)"
                    + " + [:tonum [:pick $t 6 8]]);");

    /** Extract the digits after a token in $c into :local out. */
    private static String extractDigits(String token, String out) {
        return String.join("\n",
                ":local " + out + " 0;",
                ":local tp [:find $c \"" + token + "\"];",
                ":if ([:typeof $tp] != \"nil\") do={",
                "  :local vs ($tp + " + token.length() + ");",
                "  :local ve $vs;",
                "  :while (($ve < [:len $c]) && ([:typeof [:find"
                        + " \"0123456789\" [:pick $c $ve ($ve + 1)]]]"
                        + " != \"nil\")) do={ :set ve ($ve + 1); }",
                "  :if ($ve > $vs) do={"
                        + " :set " + out + " [:tonum [:pick $c $vs $ve]]; }",
                "}");
    }

    /** Re-bind to the current device when the binding was cleared. */
    private static final String REBIND_IF_CLEARED = String.join("\n",
            "      :local cur [:tostr"
                    + " [/ip hotspot user get $uid mac-address]];",
            "      :if (($cur = \"00:00:00:00:00:00\")"
                    + " || ([:len $cur] = 0)) do={",
            "        /ip hotspot user set $uid"
                    + " mac-address=$\"mac-address\";",
            "      }");

    /**
     * Profile on-login script segment, including the begin/end marker
     * lines. $user / $"mac-address" are the variables RouterOS
     * provides to hotspot on-login scripts. Only marked users (VAL or
     * DEV) are affected; old codes are untouched.
     */
    public static final String ON_LOGIN_SCRIPT = String.join("\n",
            SCRIPT_BEGIN,
            ":local ids [/ip hotspot user find where name=$user];",
            ":if ([:len $ids] > 0) do={",
            "  :local uid [:pick $ids 0];",
            "  :local c [/ip hotspot user get $uid comment];",
            // Inline typeof/find tests only (constructs already proven
            // on RouterOS 6.49); no boolean locals.
            "  :if (([:typeof [:find $c \"" + MARKER + "\"]] != \"nil\")"
                    + " || ([:typeof [:find $c \"" + DEVICE_MARKER
                    + "\"]] != \"nil\")) do={",
            "    :local ep [:find $c \" EXP=\"];",
            "    :if (([:typeof [:find $c \"" + MARKER
                    + "\"]] != \"nil\")"
                    + " && ([:typeof $ep] = \"nil\")) do={",
            // First login of a validity code: start the clock, bind device.
            extractDigits(MARKER, "val"),
            NOW_EPOCH,
            "      :set c ($c . \" EXP=\" . ($now + $val));",
            "      /ip hotspot user set $uid comment=$c"
                    + " mac-address=$\"mac-address\";",
            "      :log info \"MobileMaster voucher first login:"
                    + " device bound, validity started\";",
            "    } else={",
            "      :if (([:typeof [:find $c \"" + MARKER
                    + "\"]] != \"nil\")"
                    + " && ([:typeof $ep] != \"nil\")) do={",
            // Later login of a validity code: expired -> remove entirely.
            extractDigits(" EXP=", "exp"),
            NOW_EPOCH,
            "        :if (($exp > 0) && ($now >= $exp)) do={",
            "          /ip hotspot active remove [find user=$user];",
            "          /ip hotspot cookie remove [find user=$user];",
            "          /ip hotspot user remove $uid;",
            "          :log info \"MobileMaster voucher expired at login:"
                    + " removed\";",
            "        } else={",
            REBIND_IF_CLEARED,
            "        }",
            "      } else={",
            // DEV-only code (or VAL without EXP handled above): bind /
            // re-bind-if-cleared, no expiry clock.
            REBIND_IF_CLEARED,
            "      }",
            "    }",
            "  }",
            "}",
            SCRIPT_END);

    /**
     * Expiry/limit checker body for the mmv2-check scheduler (every 30s).
     * On RouterOS 6.49 the hotspot user counters (bytes-in/out, uptime)
     * only absorb a session's traffic at logout, so mid-session they can
     * still read 0 while the active session is far past the cap (seen:
     * 7.40 GB used on a 5 GB voucher, user counter 0). The guard therefore
     * sums user counter + active session counters before comparing with
     * limit-bytes-total / limit-uptime, then removes the active
     * session/cookie and disables the voucher as soon as either
     * cumulative limit is reached.
     * The wall-clock VAL expiry remains separate and removes only marked VAL
     * users past EXP; DEV-only and unmarked users are not wall-clock removed.
     */
    public static final String CHECKER_SCRIPT = String.join("\n",
            NOW_EPOCH,
            ":foreach uid in=[/ip hotspot user find] do={",
            "  :do {",
            "  :local c [/ip hotspot user get $uid comment];",
            "  :local lu [/ip hotspot user get $uid limit-uptime];",
            "  :local lb [/ip hotspot user get $uid limit-bytes-total];",
            "  :local uu [/ip hotspot user get $uid uptime];",
            "  :local bi [/ip hotspot user get $uid bytes-in];",
            "  :local bo [/ip hotspot user get $uid bytes-out];",
            "  :local uname [/ip hotspot user get $uid name];",
            // Add the live session: user counters lag until logout.
            "  :foreach aid in=[/ip hotspot active find where"
                    + " user=$uname] do={",
            "    :set bi ($bi + [/ip hotspot active get $aid bytes-in]);",
            "    :set bo ($bo + [/ip hotspot active get $aid bytes-out]);",
            "    :set uu ($uu + [/ip hotspot active get $aid uptime]);",
            "  }",
            "  :local reached false;",
            // VAL codes: calendar EXP governs, never cumulative
            // uptime (older VAL codes may still carry limit-uptime
            // from before v6.28; do not cut them early).
            "  :if (([:typeof [:find $c \"" + MARKER + "\"]] = \"nil\")"
                    + " && ($lu > 0s) && ($uu >= $lu))"
                    + " do={ :set reached true; }",
            "  :if (($lb > 0) && (($bi + $bo) >= $lb)) do={ :set reached true; }",
            "  :if ($reached = true) do={",
            "    /ip hotspot active remove [find user=$uname];",
            "    /ip hotspot cookie remove [find user=$uname];",
            "    /ip hotspot user disable $uid;",
            "    :log info \"MobileMaster voucher limit reached: disabled\";",
            "  }",
            "  :if (([:typeof [:find $c \"" + MARKER + "\"]] != \"nil\")"
                    + " && ([:typeof [:find $c \" EXP=\"]] != \"nil\")) do={",
            extractDigits(" EXP=", "exp"),
            "    :if (($exp > 0) && ($now >= $exp)) do={",
            "      /ip hotspot active remove [find user=$uname];",
            "      /ip hotspot cookie remove [find user=$uname];",
            "      /ip hotspot user remove $uid;",
            "      :log info \"MobileMaster voucher validity expired:"
                    + " removed\";",
            "    }",
            "  }",
            "  } on-error={}",
            "}");

    /**
     * On-login script with any old MMV-EXPIRY script and any existing
     * MMV2 segment removed, then the MMV2 segment appended. Other
     * user script text is preserved exactly. Idempotent.
     */
    public static String mergeScript(String currentOnLogin) {
        String rest = stripScript(currentOnLogin);
        if (rest.isEmpty()) return ON_LOGIN_SCRIPT;
        return rest + "\n" + ON_LOGIN_SCRIPT;
    }

    /**
     * Remaining on-login script with the MMV2 segment and the old
     * MMV-EXPIRY script removed ("" if nothing else remains). The old
     * script was prepended before the owner's prior script with a
     * "\n" separator; that prior script is preserved.
     */
    public static String stripScript(String currentOnLogin) {
        if (currentOnLogin == null) return "";
        String s = currentOnLogin;
        // Remove every MMV2 segment (begin line through end line).
        while (true) {
            int begin = lineStartIndexOf(s, SCRIPT_BEGIN);
            if (begin < 0) break;
            int endMark = s.indexOf(SCRIPT_END, begin);
            if (endMark < 0) break; // unterminated: leave text alone
            int end = endMark + SCRIPT_END.length();
            s = removeSegment(s, begin, end);
        }
        // Remove the old v6.1 expiry script: exact known block first,
        // then a shape-based fallback (mark line through its closing
        // "}\n}"), in case it was lightly edited on the router.
        while (true) {
            int at = s.indexOf(OLD_EXPIRY_SCRIPT);
            if (at >= 0) {
                s = removeSegment(s, at, at + OLD_EXPIRY_SCRIPT.length());
                continue;
            }
            int mark = lineStartIndexOf(s, OLD_EXPIRY_MARK);
            if (mark < 0) break;
            int close = s.indexOf("\n}\n}", mark);
            if (close < 0) break; // unknown shape: leave text alone
            s = removeSegment(s, mark, close + 4);
        }
        return s;
    }

    /** Index of token at the start of a line, or -1. */
    private static int lineStartIndexOf(String s, String token) {
        int at = s.indexOf(token);
        while (at >= 0) {
            if (at == 0 || s.charAt(at - 1) == '\n') return at;
            at = s.indexOf(token, at + 1);
        }
        return -1;
    }

    /**
     * Remove s[begin,end) plus one separator newline: the preceding
     * one when the segment follows other text, otherwise the
     * following one. Keeps merge/strip round-trips exact.
     */
    private static String removeSegment(String s, int begin, int end) {
        if (begin > 0 && s.charAt(begin - 1) == '\n') {
            return s.substring(0, begin - 1) + s.substring(end);
        }
        if (end < s.length() && s.charAt(end) == '\n') {
            return s.substring(0, begin) + s.substring(end + 1);
        }
        return s.substring(0, begin) + s.substring(end);
    }

    /** "30s"/"3m"/"2h"/"1d"/"1w" (also "24h", "30d") -> seconds; 0 if unknown. */
    public static long validitySeconds(String limit) {
        if (limit == null) return 0;
        String s = limit.trim().toLowerCase(Locale.US);
        if (s.length() < 2) return 0;
        long mult;
        char unit = s.charAt(s.length() - 1);
        if (unit == 's') mult = 1L;
        else if (unit == 'm') mult = 60L;
        else if (unit == 'h') mult = 3600L;
        else if (unit == 'd') mult = 86400L;
        else if (unit == 'w') mult = 604800L;
        else return 0;
        try {
            long amount = Long.parseLong(s.substring(0, s.length() - 1));
            return amount > 0 ? amount * mult : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * Router comment for a new v6.2+ voucher: base batch comment plus
     * the VAL marker in validity mode, otherwise the DEV marker
     * (device binding only). Validity mode with an unparseable/zero
     * limit still gets the DEV marker so 1 code = 1 device holds.
     */
    public static String voucherComment(int price, String batch,
                                        String limit, boolean validityMode) {
        String base = VoucherLogic.batchComment(price, batch);
        long val = validityMode ? validitySeconds(limit) : 0;
        return val > 0 ? base + " " + MARKER + val
                : base + " " + DEVICE_MARKER;
    }

    /**
     * limit-uptime to store on a new voucher. Calendar-validity
     * (VAL) vouchers get "0s" so RouterOS cumulative-online-time
     * limiting can never fight the first-login calendar expiry;
     * uptime-mode vouchers keep the plan limit. Validity mode with
     * an unparseable limit falls back to DEV marking, so it keeps
     * the plan limit too.
     */
    public static String effectiveLimitUptime(String limit,
                                              boolean validityMode) {
        return validityMode && validitySeconds(limit) > 0
                ? "0s" : (limit == null ? "" : limit);
    }

    /** True when a comment carries the calendar-validity marker. */
    public static boolean isValidityMarked(String comment) {
        return comment != null && comment.contains(MARKER);
    }

    /** VAL seconds from a comment, or 0 when not a VAL code. */
    public static long validityFromComment(String comment) {
        if (comment == null) return 0;
        int at = comment.indexOf(MARKER);
        if (at < 0) return 0;
        int start = at + MARKER.length();
        int end = start;
        while (end < comment.length()
                && Character.isDigit(comment.charAt(end))) end++;
        if (end == start) return 0;
        try {
            return Long.parseLong(comment.substring(start, end));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** True when a comment carries either MMV2 marker. */
    public static boolean isMarked(String comment) {
        return comment != null
                && (comment.contains(MARKER)
                        || comment.contains(DEVICE_MARKER));
    }

    /** EXP epoch from a comment, or 0 when validity has not started. */
    public static long expiryEpoch(String comment) {
        if (comment == null) return 0;
        int at = comment.indexOf(" EXP=");
        if (at < 0) return 0;
        int start = at + 5;
        int end = start;
        while (end < comment.length()
                && Character.isDigit(comment.charAt(end))) end++;
        if (end == start) return 0;
        try {
            return Long.parseLong(comment.substring(start, end));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * Wall-clock EXP epoch for a pre-MMV2 code the owner chose to
     * backdate: creation time + validity. Creation comes from the
     * phone's local meta (real epoch ms, shifted by the local UTC
     * offset into the router wall-clock-as-UTC convention) or, when
     * meta is missing, the "MM price yyyy-MM-dd" comment date at
     * local midnight. Returns 0 when neither is known.
     */
    public static long legacyExpiryWallEpoch(String comment,
            long createdMs, long limitSec, long tzOffsetSec) {
        if (limitSec <= 0) return 0;
        if (createdMs > 0)
            return createdMs / 1000L + tzOffsetSec + limitSec;
        if (comment != null) {
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("(\\d{4})-(\\d{2})-(\\d{2})"
                            + "(?: (\\d{2}):(\\d{2}))?")
                    .matcher(comment);
            if (m.find()) {
                try {
                    SimpleDateFormat fmt = new SimpleDateFormat(
                            m.group(4) != null ? "yyyy-MM-dd HH:mm"
                                    : "yyyy-MM-dd", Locale.US);
                    fmt.setTimeZone(TimeZone.getTimeZone("UTC"));
                    fmt.setLenient(false);
                    long day = fmt.parse(m.group(0)).getTime() / 1000L;
                    return day + limitSec;
                } catch (Exception ignored) { }
            }
        }
        return 0;
    }

    /**
     * Expiry as router wall-clock text. EXP was computed from local
     * clock fields as if UTC, so format it back in UTC to show the
     * same wall time the router will act on.
     */
    public static String expiryWallText(String comment) {
        long exp = expiryEpoch(comment);
        if (exp <= 0) return "";
        SimpleDateFormat fmt = new SimpleDateFormat(
                "MMM d, h:mm a", Locale.US);
        fmt.setTimeZone(TimeZone.getTimeZone("UTC"));
        return fmt.format(new Date(exp * 1000L));
    }

    /** Year from a RouterOS clock date in either 7.x or 6.x format. */
    public static int clockYear(String date) {
        if (date == null) return 0;
        String d = date.trim();
        try {
            if (d.length() >= 10 && d.charAt(4) == '-')
                return Integer.parseInt(d.substring(0, 4));
            if (d.length() >= 11)
                return Integer.parseInt(d.substring(7, 11));
        } catch (NumberFormatException ignored) { }
        return 0;
    }

    /** Per-user scheduler name used by the old v6.1 expiry script. */
    public static String oldSchedulerName(String user) {
        return "mmv-" + (user == null ? "" : user);
    }
}
