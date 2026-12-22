package com.mobilemaster.voucher;

import java.util.List;

/**
 * Starlink monthly data saver (owner request 2026-12-22).
 *
 * A RouterOS scheduler (mm-starlink, every minute) counts ether1
 * rx+tx continuously on the router itself, so app-closed days and
 * phone absence no longer lose traffic. Totals persist in the
 * scheduler's comment ("MMSTAR total=<bytes> last=<counter>
 * cycle=<wallEpoch>"), surviving router reboots.
 *
 * The same script paces usage against the monthly cap: it compares
 * the used fraction of the cap with the elapsed fraction of the
 * billing cycle and scales every plan profile's rate-limit by a
 * saver factor, so speed follows the plan but shrinks automatically
 * when the month is burning too fast, and returns to full plan
 * speed when pace is healthy again. Minimum 256k so customers are
 * slowed, never cut off, before the cap.
 */
public final class StarlinkLogic {
    private StarlinkLogic() {}

    public static final String SCHEDULER = "mm-starlink";
    public static final String COMMENT_MARK = "MMSTAR";

    /** Saver factor percent for pace = usedFrac / elapsedFrac. */
    public static int factorPct(double usedFrac, double elapsedFrac) {
        if (usedFrac >= 0.98) return 15;
        if (elapsedFrac <= 0.01) return 100;
        double pace = usedFrac / elapsedFrac;
        if (pace <= 1.0) return 100;
        if (pace <= 1.25) return 70;
        if (pace <= 1.6) return 50;
        if (pace <= 2.2) return 30;
        return 15;
    }

    /** Scaled rate-limit string for a base Mbps at factor percent. */
    public static String scaledRate(double baseMbps, int pct) {
        long kbps = Math.max(256L,
                Math.round(baseMbps * 1000.0 * pct / 100.0));
        return kbps + "k/" + kbps + "k";
    }

    /** total= value from a scheduler comment, or -1. */
    public static long totalFromComment(String comment) {
        return valueFromComment(comment, "total=");
    }

    public static long valueFromComment(String comment, String key) {
        if (comment == null) return -1;
        int at = comment.indexOf(key);
        if (at < 0) return -1;
        int start = at + key.length();
        int end = start;
        while (end < comment.length()
                && Character.isDigit(comment.charAt(end))) end++;
        if (end == start) return -1;
        try {
            return Long.parseLong(comment.substring(start, end));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static String comment(long total, long last, long cycleWall) {
        return COMMENT_MARK + " total=" + total + " last=" + last
                + " cycle=" + cycleWall;
    }

    /**
     * Router script body. profiles: [profileName, baseKbps] pairs.
     * capBytes and cycle start/end are wall-clock-as-UTC epochs,
     * matching ValidityLogic's convention. All arithmetic is integer
     * (RouterOS has no floats); pace is compared in permille.
     */
    public static String script(long capBytes, long cycleStartWall,
                                long cycleEndWall,
                                List<String[]> profiles) {
        StringBuilder sb = new StringBuilder();
        sb.append(":local ids [/system scheduler find where name=\"")
                .append(SCHEDULER).append("\"];\n");
        sb.append(":if ([:len $ids] > 0) do={\n");
        sb.append("  :local sid [:pick $ids 0];\n");
        sb.append("  :local c [/system scheduler get $sid comment];\n");
        // Parse total=/last= from comment (digits after key).
        sb.append(parseKey("total", "total"));
        sb.append(parseKey("last", "last"));
        sb.append("  :local cur ([/interface get [find name=ether1] rx-byte]"
                + " + [/interface get [find name=ether1] tx-byte]);\n");
        sb.append("  :local delta 0;\n");
        sb.append("  :if ($last >= 0) do={ :if ($cur >= $last) do={"
                + " :set delta ($cur - $last); } else={ :set delta $cur; } };\n");
        sb.append("  :if ($total < 0) do={ :set total 0; };\n");
        sb.append("  :set total ($total + $delta);\n");
        sb.append("  /system scheduler set $sid comment=(\"")
                .append(COMMENT_MARK)
                .append(" total=\" . $total . \" last=\" . $cur"
                        + " . \" cycle=").append(cycleStartWall).append("\");\n");
        // Now epoch (wall-clock-as-UTC), same method as ValidityLogic.
        sb.append(NOW_EPOCH);
        sb.append("  :if ($now >= ").append(cycleEndWall)
                .append(") do={ :set total 0; };\n");
        long span = Math.max(1, cycleEndWall - cycleStartWall);
        sb.append("  :local usedPm 0;\n");
        sb.append("  :if (").append(capBytes).append(" > 0) do={"
                + " :set usedPm (($total * 1000) / ").append(capBytes)
                .append("); };\n");
        sb.append("  :local elPm ((($now - ").append(cycleStartWall)
                .append(") * 1000) / ").append(span).append(");\n");
        sb.append("  :if ($elPm < 10) do={ :set elPm 10; };\n");
        sb.append("  :if ($elPm > 1000) do={ :set elPm 1000; };\n");
        // pacePm = usedPm*1000/elPm ; factor tiers mirror factorPct().
        sb.append("  :local pacePm (($usedPm * 1000) / $elPm);\n");
        sb.append("  :local pct 100;\n");
        sb.append("  :if ($usedPm >= 980) do={ :set pct 15; } else={");
        sb.append(" :if ($pacePm > 2200) do={ :set pct 15; } else={");
        sb.append(" :if ($pacePm > 1600) do={ :set pct 30; } else={");
        sb.append(" :if ($pacePm > 1250) do={ :set pct 50; } else={");
        sb.append(" :if ($pacePm > 1000) do={ :set pct 70; } } } } };\n");
        for (String[] p : profiles) {
            if (p[0] == null || !p[0].matches("[A-Za-z0-9_-]+")) continue;
            try { Long.parseLong(p[1]); } catch (Exception e) { continue; }
            sb.append("  :do { :local k ((").append(p[1])
                    .append(" * $pct) / 100);"
                            + " :if ($k < 256) do={ :set k 256; };"
                            + " /ip hotspot user profile set"
                            + " [find name=\"").append(p[0])
                    .append("\"] rate-limit=($k . \"k/\" . $k . \"k\");"
                            + " } on-error={};\n");
        }
        sb.append("}\n");
        return sb.toString();
    }

    private static String parseKey(String var, String key) {
        return "  :local " + var + " -1;\n"
                + "  :local p" + var + " [:find $c \"" + key + "=\"];\n"
                + "  :if ([:typeof $p" + var + "] != \"nil\") do={\n"
                + "    :local s" + var + " ($p" + var + " + "
                + (key.length() + 1) + ");\n"
                + "    :local e" + var + " $s" + var + ";\n"
                + "    :while (($e" + var + " < [:len $c])"
                + " && ([:typeof [:find \"0123456789\" [:pick $c $e" + var
                + " ($e" + var + " + 1)]]] != \"nil\")) do={"
                + " :set e" + var + " ($e" + var + " + 1); };\n"
                + "    :if ($e" + var + " > $s" + var + ") do={"
                + " :set " + var + " [:tonum [:pick $c $s" + var
                + " $e" + var + "]]; };\n"
                + "  };\n";
    }

    private static final String NOW_EPOCH = String.join("\n",
            "  :local d [/system clock get date];",
            "  :local t [/system clock get time];",
            "  :local y 0; :local mon 0; :local day 0;",
            "  :if ([:pick $d 4 5] = \"-\") do={",
            "    :set y [:tonum [:pick $d 0 4]];",
            "    :set mon [:tonum [:pick $d 5 7]];",
            "    :set day [:tonum [:pick $d 8 10]];",
            "  } else={",
            "    :local ms \"janfebmaraprmayjunjulaugsepoctnovdec\";",
            "    :set mon (([:find $ms [:pick $d 0 3]] / 3) + 1);",
            "    :set day [:tonum [:pick $d 4 6]];",
            "    :set y [:tonum [:pick $d 7 11]];",
            "  };",
            "  :local yy $y;",
            "  :if ($mon <= 2) do={ :set yy ($yy - 1); };",
            "  :local era ($yy / 400);",
            "  :local yoe ($yy - ($era * 400));",
            "  :local mp (($mon + 9) % 12);",
            "  :local doy (((153 * $mp + 2) / 5) + $day - 1);",
            "  :local doe (($yoe * 365) + ($yoe / 4) - ($yoe / 100) + $doy);",
            "  :local days (($era * 146097) + $doe - 719468);",
            "  :local now (($days * 86400)"
                    + " + ([:tonum [:pick $t 0 2]] * 3600)"
                    + " + ([:tonum [:pick $t 3 5]] * 60)"
                    + " + [:tonum [:pick $t 6 8]]);",
            "");
}
