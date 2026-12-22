package com.mobilemaster.voucher;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Four Mobile Master hotspot portal themes (v6.2).
 * Pure Java (no Android deps) so the generated MikroTik pages are unit
 * testable. All CSS is inline — no CDN / external assets, works offline
 * inside the hotspot walled garden. Login keeps the RouterOS CHAP/MD5
 * flow ($(chap-id) / $(chap-challenge) + inline MD5, no external
 * md5.js dependency) and falls back to plain password (PAP) when
 * CHAP is not offered. Login shows ONLY the shop name, ONE
 * voucher-code field and the Internet button (plus the RouterOS
 * error message when present): no hint, WiFi chip, code label,
 * services footer or plan/price. JS trims/uppercases the code, then
 * fills hidden username=password=code (voucher users are created
 * that way), so lowercase entry works for CHAP and PAP alike.
 * Code/time/data details appear only on the status page.
 */
public final class PortalThemes {

    public static final class Theme {
        public final String name;      // Burmese display name
        public final String sub;       // short Burmese description
        public final int swatchStart;  // Android preview gradient colours
        public final int swatchEnd;
        final String css;
        final String loginCss;

        Theme(String name, String sub, int swatchStart, int swatchEnd, String vars) {
            this.name = name;
            this.sub = sub;
            this.swatchStart = swatchStart;
            this.swatchEnd = swatchEnd;
            this.css = baseCss(vars);
            this.loginCss = loginCss(vars);
        }
    }

    private static String baseCss(String vars) {
        // Compact (v6.4): every portal file must stay under the
        // RouterOS 6.x ~4 KiB /file contents limit.
        return ":root{" + vars + "}"
                + "*{box-sizing:border-box;margin:0;padding:0}"
                + "body{font-family:system-ui,sans-serif;min-height:100vh;"
                + "background:var(--bg);color:var(--text);display:flex;"
                + "align-items:center;justify-content:center;padding:18px}"
                + ".card{width:100%;max-width:400px;background:var(--card);"
                + "border:1px solid var(--line);border-radius:24px;"
                + "padding:28px 24px 22px;text-align:center}"
                + ".logo{width:72px;height:72px;margin:0 auto 12px;"
                + "border-radius:22px;background:var(--logo);display:flex;"
                + "align-items:center;justify-content:center;font-size:36px}"
                + "h1{font-size:30px;line-height:1.15;color:var(--title)}"
                + "h1 span{color:var(--accent)}"
                + ".mm{font-size:17px;color:var(--muted);margin-top:4px}"
                + ".wifi,.online{display:inline-block;margin:14px 0 4px;"
                + "padding:6px 14px;border-radius:999px;background:var(--chip);"
                + "border:1px solid var(--line);color:var(--accent);font-size:14px}"
                + ".online{font-weight:700}"
                + ".hint{color:var(--muted);font-size:15px;margin:12px 0 16px;"
                + "line-height:1.6}"
                + "input{width:100%;margin-top:20px;padding:16px;"
                + "border-radius:14px;border:2px solid var(--line);"
                + "background:var(--input);color:var(--inputText);font-size:23px;"
                + "font-weight:700;text-align:center;letter-spacing:4px;"
                + "outline:none;text-transform:uppercase}"
                + "input:focus{border-color:var(--accent)}"
                + ".btn{display:block;width:100%;margin-top:14px;padding:16px;"
                + "border:0;border-radius:14px;background:var(--btn);"
                + "color:var(--btnText);font-size:20px;font-weight:800;"
                + "cursor:pointer;text-decoration:none}"
                + ".btn2{display:block;width:100%;margin-top:10px;padding:14px;"
                + "border:1px solid var(--line);border-radius:14px;"
                + "background:transparent;color:var(--accent);font-size:17px;"
                + "font-weight:700;text-decoration:none}"
                + ".err{background:rgba(239,68,68,.15);"
                + "border:1px solid rgba(248,113,113,.6);color:var(--err);"
                + "border-radius:12px;padding:12px;margin-top:16px;font-size:15px}"
                + ".info{margin-top:18px;text-align:left}"
                + ".row{display:flex;justify-content:space-between;gap:14px;"
                + "padding:11px 2px;border-bottom:1px solid var(--line);"
                + "font-size:15px}"
                + ".row:last-child{border-bottom:0}"
                + ".row span{color:var(--muted)}"
                + ".row b{color:var(--title);text-align:right;word-break:break-all}"
                + ".foot{margin-top:20px;padding-top:14px;"
                + "border-top:1px solid var(--line);color:var(--muted);"
                + "font-size:14px;line-height:1.8}"
                + ".body{font-size:17px;line-height:1.9;color:var(--muted);"
                + "margin-top:8px}";
    }

    /** Minimal login-only CSS (v6.4): keeps login.html under the
     *  RouterOS 6.x ~4 KiB /file contents limit (MD5 JS alone is
     *  ~2.2 KB). Only shop name + code field + button are shown. */
    private static String loginCss(String vars) {
        return ":root{" + vars + "}"
                + "*{box-sizing:border-box;margin:0;padding:0}"
                + "body{font-family:system-ui,sans-serif;min-height:100vh;"
                + "background:var(--bg);color:var(--text);display:flex;"
                + "align-items:center;justify-content:center;padding:20px}"
                + ".card{width:100%;max-width:400px;background:var(--card);"
                + "border:1px solid var(--line);border-radius:24px;"
                + "padding:30px 24px;text-align:center;}"
                + "h1{font-size:30px;line-height:1.2;color:var(--title)}"
                + "input{width:100%;margin-top:22px;padding:16px;border-radius:14px;"
                + "border:2px solid var(--line);background:var(--input);"
                + "color:var(--inputText);font-size:23px;font-weight:700;"
                + "text-align:center;letter-spacing:4px;outline:none;"
                + "text-transform:uppercase}"
                + "input:focus{border-color:var(--accent)}"
                + ".btn{display:block;width:100%;margin-top:16px;padding:16px;"
                + "border:0;border-radius:14px;background:var(--btn);"
                + "color:var(--btnText);font-size:20px;font-weight:800;"
                + "cursor:pointer;}"
                + ".err{background:rgba(239,68,68,.15);"
                + "border:1px solid rgba(248,113,113,.6);color:var(--err);"
                + "border-radius:12px;padding:12px;margin-top:18px;font-size:15px}";
    }

    public static final Theme[] THEMES = {
            new Theme("အပြာ-အစိမ်း", "Mobile Master မူရင်း ပုံစံ",
                    0xFF123A6D, 0xFF0D9488,
                    "--bg:linear-gradient(160deg,#0b1e3a 0%,#123a6d 45%,#0e7490 100%);"
                            + "--card:rgba(255,255,255,.08);--line:rgba(255,255,255,.25);"
                            + "--text:#ffffff;--title:#ffffff;--muted:#bfdbfe;"
                            + "--accent:#5eead4;--chip:rgba(94,234,212,.16);"
                            + "--logo:linear-gradient(145deg,#38bdf8,#2563eb 55%,#0d9488);"
                            + "--input:rgba(255,255,255,.95);--inputText:#0f2340;"
                            + "--btn:linear-gradient(90deg,#2563eb,#0d9488);--btnText:#ffffff;"
                            + "--err:#fecaca;"),
            new Theme("အဖြူ-အပြာ သန့်ရှင်း", "ဖြူသန့်ပြီး ဖတ်ရလွယ်တဲ့ ပုံစံ",
                    0xFFFFFFFF, 0xFF2563EB,
                    "--bg:linear-gradient(160deg,#eff6ff 0%,#dbeafe 55%,#ffffff 100%);"
                            + "--card:#ffffff;--line:#bfdbfe;"
                            + "--text:#0f2340;--title:#0f2340;--muted:#475569;"
                            + "--accent:#2563eb;--chip:#eff6ff;"
                            + "--logo:linear-gradient(145deg,#60a5fa,#2563eb);"
                            + "--input:#f8fafc;--inputText:#0f2340;"
                            + "--btn:linear-gradient(90deg,#2563eb,#0ea5e9);--btnText:#ffffff;"
                            + "--err:#b91c1c;"),
            new Theme("ခရမ်း-ပန်းရောင်", "ခေတ်မီ အရောင်တောက် ပုံစံ",
                    0xFF7C3AED, 0xFFEC4899,
                    "--bg:linear-gradient(160deg,#2e1065 0%,#7c3aed 50%,#db2777 100%);"
                            + "--card:rgba(255,255,255,.10);--line:rgba(255,255,255,.28);"
                            + "--text:#ffffff;--title:#ffffff;--muted:#f5d0fe;"
                            + "--accent:#f9a8d4;--chip:rgba(249,168,212,.18);"
                            + "--logo:linear-gradient(145deg,#a78bfa,#ec4899);"
                            + "--input:rgba(255,255,255,.95);--inputText:#3b0764;"
                            + "--btn:linear-gradient(90deg,#7c3aed,#ec4899);--btnText:#ffffff;"
                            + "--err:#fecaca;"),
            new Theme("အနက်-ရွှေ", "အဆင့်မြင့် premium ပုံစံ",
                    0xFF111111, 0xFFB45309,
                    "--bg:linear-gradient(160deg,#050505 0%,#171717 55%,#292524 100%);"
                            + "--card:rgba(255,255,255,.05);--line:rgba(245,197,66,.35);"
                            + "--text:#fafaf9;--title:#fafaf9;--muted:#d6d3d1;"
                            + "--accent:#f5c542;--chip:rgba(245,197,66,.12);"
                            + "--logo:linear-gradient(145deg,#f5c542,#b45309);"
                            + "--input:rgba(255,255,255,.95);--inputText:#1c1917;"
                            + "--btn:linear-gradient(90deg,#d97706,#f5c542);--btnText:#1c1917;"
                            + "--err:#fecaca;"),
    };


    /** Marker written into every login page; used to verify upload. */
    public static final String MARKER = "Mobile Master Portal v6.4";

    /**
     * Inline MD5 (RFC 1321), byte-string semantics (charCode & 0xff) so
     * RouterOS CHAP id/challenge binary strings hash correctly.
     * Verified against known vectors incl. binary input. Embedding it
     * removes the old dependency on a router-side md5.js file, which
     * is missing when the theme lands in a custom html-directory.
     */
    static final String MD5_JS =
            "function hexMD5(s){function L(x,n){return (x<<n)|(x>>> (32-n));}function A(x,y){var l=(x&0xffff)+(y&0xffff),h=(x>>16)+(y>>16)+(l>>16);return (h<<16)|(l&0xffff);}function F(x,y,z){r"
            + "eturn (x&y)|(~x&z);}function G(x,y,z){return (x&z)|(y&~z);}function H(x,y,z){return x^y^z;}function I(x,y,z){return y^(x|~z);}var K=[0xd76aa478,0xe8c7b756,0x242070db,0xc1bdceee,0xf"
            + "57c0faf,0x4787c62a,0xa8304613,0xfd469501,0x698098d8,0x8b44f7af,0xffff5bb1,0x895cd7be,0x6b901122,0xfd987193,0xa679438e,0x49b40821,0xf61e2562,0xc040b340,0x265e5a51,0xe9b6c7aa,0xd62f1"
            + "05d,0x02441453,0xd8a1e681,0xe7d3fbc8,0x21e1cde6,0xc33707d6,0xf4d50d87,0x455a14ed,0xa9e3e905,0xfcefa3f8,0x676f02d9,0x8d2a4c8a,0xfffa3942,0x8771f681,0x6d9d6122,0xfde5380c,0xa4beea44,"
            + "0x4bdecfa9,0xf6bb4b60,0xbebfbc70,0x289b7ec6,0xeaa127fa,0xd4ef3085,0x04881d05,0xd9d4d039,0xe6db99e5,0x1fa27cf8,0xc4ac5665,0xf4292244,0x432aff97,0xab9423a7,0xfc93a039,0x655b59c3,0x8f"
            + "0ccc92,0xffeff47d,0x85845dd1,0x6fa87e4f,0xfe2ce6e0,0xa3014314,0x4e0811a1,0xf7537e82,0xbd3af235,0x2ad7d2bb,0xeb86d391];var S=[7,12,17,22,5,9,14,20,4,11,16,23,6,10,15,21];var n=s.len"
            + "gth,x=[],i;for(i=0;i<n;i++)x[i>>2]|=(s.charCodeAt(i)&0xff)<<((i%4)*8);x[n>>2]|=0x80<<((n%4)*8);x[(((n+8)>>6)<<4)+14]=n*8;var a=0x67452301,b=0xefcdab89,c=0x98badcfe,d=0x10325476;for"
            + "(i=0;i<x.length;i+=16){var A0=a,B0=b,C0=c,D0=d;for(var j=0;j<64;j++){var f,g;if(j<16){f=F(b,c,d);g=j;}else if(j<32){f=G(b,c,d);g=(5*j+1)%16;}else if(j<48){f=H(b,c,d);g=(3*j+5)%16;}"
            + "else{f=I(b,c,d);g=(7*j)%16;}var t=d;d=c;c=b;b=A(b,L(A(A(a,f),A(K[j],x[i+g]||0)),S[(j>>4)*4+(j%4)]));a=t;}a=A(a,A0);b=A(b,B0);c=A(c,C0);d=A(d,D0);}function hx(v){var o='';for(var k="
            + "0;k<4;k++){var by=(v>>(k*8))&0xff;o+=(by<16?'0':'')+by.toString(16);}return o;}return hx(a)+hx(b)+hx(c)+hx(d);}";

    // ------------------------------------------------ upload targeting

    /**
     * Normalize an html-directory value: " /flash/hotspot/ " ->
     * "flash/hotspot". An explicitly empty value ("" or "/") is the
     * router ROOT and stays "" — it must never be rewritten to
     * "hotspot", or the theme would land in a folder the hotspot
     * does not serve. Only null (attribute absent from the profile
     * row) falls back to the RouterOS default "hotspot".
     */
    public static String normalizeDir(String dir) {
        if (dir == null) return "hotspot";
        String d = dir.trim().replace('\\', '/');
        while (d.contains("//")) d = d.replace("//", "/");
        while (d.startsWith("/")) d = d.substring(1);
        while (d.endsWith("/")) d = d.substring(0, d.length() - 1);
        return d;
    }

    /** uploadPath("", "login.html") -> "login.html" (router root). */
    public static String uploadPath(String dir, String file) {
        String d = normalizeDir(dir);
        return d.isEmpty() ? file : d + "/" + file;
    }

    /**
     * html-directories actually in use: join enabled hotspot servers
     * (/ip/hotspot print: name, profile, disabled) to their server
     * profiles (/ip/hotspot/profile print: name, html-directory).
     * v3.2 took the FIRST profile only, which may be an unused default
     * profile while the live server serves another directory — the
     * customer then still saw the default MikroTik page. Exactly the
     * directories referenced by enabled servers are returned (a
     * profile html-directory="" yields "" = router root). If an
     * enabled server references a profile that is not in the profile
     * list, its directory is unknown: return only the directories
     * that did resolve (possibly none) instead of guessing
     * "hotspot" and overwriting an unreferenced folder. With no
     * enabled server, fall back to directories referenced by
     * disabled servers, then to every profile directory, then to
     * the RouterOS default "hotspot" when nothing is known at all.
     */
    public static List<String> htmlDirectories(
            List<Map<String, String>> servers,
            List<Map<String, String>> profiles) {
        Map<String, String> byProfile = new LinkedHashMap<>();
        if (profiles != null) {
            for (Map<String, String> r : profiles) {
                if (r == null) continue;
                // html-directory-override (6.34+) wins when set.
                String override = r.get("html-directory-override");
                byProfile.put(r.getOrDefault("name", ""),
                        normalizeDir(override != null
                                && !override.trim().isEmpty()
                                ? override : r.get("html-directory")));
            }
        }
        Set<String> dirs = new LinkedHashSet<>();
        Set<String> disabledDirs = new LinkedHashSet<>();
        boolean sawEnabled = false;
        if (servers != null) {
            for (Map<String, String> srv : servers) {
                if (srv == null) continue;
                String disabled = srv.getOrDefault("disabled", "no");
                boolean off = "yes".equals(disabled)
                        || "true".equals(disabled);
                String dir = byProfile.get(srv.getOrDefault("profile", ""));
                if (off) {
                    if (dir != null) disabledDirs.add(dir);
                } else {
                    sawEnabled = true;
                    if (dir != null) dirs.add(dir);
                }
            }
        }
        if (dirs.isEmpty() && !sawEnabled) dirs.addAll(disabledDirs);
        if (dirs.isEmpty() && !sawEnabled) dirs.addAll(byProfile.values());
        if (dirs.isEmpty() && !sawEnabled) dirs.add("hotspot");
        return new ArrayList<>(dirs);
    }

    /**
     * Resolve configured html-directories to the real file paths on
     * this router, exactly ONE actual directory per configured
     * directory. On flash devices the profile says "hotspot" but
     * files live in "flash/hotspot"; uploading to "hotspot/login.html"
     * then creates a folder the hotspot never serves. Existing
     * login.html locations reveal the truth, but a backup copy (e.g.
     * "backup/hotspot/login.html" next to "flash/hotspot/login.html")
     * must never be overwritten too: prefer an existing directory
     * matching the configured html-directory exactly, then
     * "flash/<dir>", then a single suffix match; if several suffix
     * matches remain, pick one deterministically (non-"backup"
     * paths first, then shallower, then lexicographic). A configured
     * root ("") stays root. Empty/null input returns an empty list
     * rather than guessing a directory to overwrite.
     */
    public static List<String> actualDirs(List<String> htmlDirs,
                                          List<String> existingFiles) {
        List<String> existingLoginDirs = new ArrayList<>();
        if (existingFiles != null) {
            for (String name : existingFiles) {
                if (name == null) continue;
                String n = name.trim().replace('\\', '/');
                while (n.startsWith("/")) n = n.substring(1);
                if (n.equals("login.html")) {
                    if (!existingLoginDirs.contains("")) existingLoginDirs.add("");
                } else if (n.endsWith("/login.html")) {
                    String d = normalizeDir(
                            n.substring(0, n.length() - "/login.html".length()));
                    if (!existingLoginDirs.contains(d)) existingLoginDirs.add(d);
                }
            }
        }
        Set<String> out = new LinkedHashSet<>();
        if (htmlDirs != null) {
            for (String raw : htmlDirs) {
                out.add(resolveActualDir(normalizeDir(raw),
                        existingLoginDirs));
            }
        }
        return new ArrayList<>(out);
    }

    private static String resolveActualDir(String dir,
                                           List<String> existingLoginDirs) {
        if (existingLoginDirs.contains(dir)) return dir;
        if (dir.isEmpty()) return ""; // explicit root: never guess a subdir
        List<String> suffix = new ArrayList<>();
        for (String actual : existingLoginDirs) {
            if (actual.endsWith("/" + dir)) suffix.add(actual);
        }
        if (suffix.isEmpty()) return dir;
        String flash = "flash/" + dir;
        if (suffix.contains(flash)) return flash;
        if (suffix.size() == 1) return suffix.get(0);
        suffix.sort((a, b) -> {
            int byBackup = Boolean.compare(hasBackupSegment(a),
                    hasBackupSegment(b));
            if (byBackup != 0) return byBackup;
            int byDepth = Integer.compare(a.split("/").length,
                    b.split("/").length);
            return byDepth != 0 ? byDepth : a.compareTo(b);
        });
        return suffix.get(0);
    }

    private static boolean hasBackupSegment(String dir) {
        for (String seg : dir.split("/")) {
            if (seg.equalsIgnoreCase("backup")) return true;
        }
        return false;
    }

    /** RouterOS /file size: "1234", "1.2KiB", "3MiB" -> bytes, -1 unknown. */
    public static long parseFileSize(String size) {
        if (size == null) return -1;
        String v = size.trim().replace(",", "");
        if (v.isEmpty()) return -1;
        try {
            String lower = v.toLowerCase(java.util.Locale.US);
            double mult = 1;
            if (lower.endsWith("kib")) { mult = 1024; v = v.substring(0, v.length() - 3); }
            else if (lower.endsWith("mib")) { mult = 1024 * 1024; v = v.substring(0, v.length() - 3); }
            else if (lower.endsWith("kb")) { mult = 1000; v = v.substring(0, v.length() - 2); }
            else if (lower.endsWith("mb")) { mult = 1000 * 1000; v = v.substring(0, v.length() - 2); }
            return Math.round(Double.parseDouble(v.trim()) * mult);
        } catch (Exception e) {
            return -1;
        }
    }

    /**
     * True when fetched/file content is our Mobile Master portal:
     * the current MARKER comment, or a pre-v6.2 page (recognised by
     * the old branding + code label) so an old install is still
     * detected — e.g. to avoid backing it up as the "default" page.
     */
    public static boolean hasMarker(String content) {
        return content != null && (content.contains(MARKER)
                || (content.contains("Mobile Master")
                        && content.contains("ဘောက်ချာ Code")));
    }

    /**
     * Verify uploaded file content against what was sent: true only
     * when actual equals expected after normalising line endings
     * (CRLF/CR -> LF), stripping a BOM and trimming outer whitespace.
     * Exact equality implies marker, length and hash all match, so a
     * truncated or stale file fails. Use for /file contents read
     * back after upload; for the HTTP-served login page (RouterOS
     * substitutes $(...) variables, so it never equals the template)
     * use hasMarker instead. If /file contents come back truncated,
     * combine hasMarker(contents) with
     * parseFileSize(size) == utf8ByteLength(expected).
     */
    public static boolean contentMatches(String expected, String actual) {
        if (expected == null || actual == null) return false;
        String e = normalizeContent(expected);
        String a = normalizeContent(actual);
        return !e.isEmpty() && e.equals(a);
    }

    private static String normalizeContent(String content) {
        String c = content.replace("\r\n", "\n").replace('\r', '\n');
        if (c.startsWith("\uFEFF")) c = c.substring(1);
        return c.trim();
    }

    /**
     * Expected /file size in bytes for content uploaded as UTF-8
     * (Burmese text is multi-byte, so this is not String.length()).
     * -1 for null. Compare with parseFileSize(size) to verify an
     * upload landed complete even when contents are not read back.
     */
    public static int utf8ByteLength(String content) {
        if (content == null) return -1;
        return content.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
    }

    private PortalThemes() { }

    public static int clampTheme(int idx) {
        return Math.max(0, Math.min(THEMES.length - 1, idx));
    }

    /**
     * Escape user-supplied shop/WiFi names for HTML text/attributes.
     * Also encodes "$" so a name like "$(error)" cannot inject a
     * RouterOS hotspot variable into the served page.
     */
    static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;")
                .replace("'", "&#39;").replace("$", "&#36;");
    }

    private static String shopDisplay(String shop) {
        return shop == null || shop.trim().isEmpty()
                ? "Mobile Master" : shop.trim();
    }

    private static String head(Theme t, String title, String shop,
                               String wifi, String extra) {
        return head(t, title, shop, wifi, extra, false);
    }

    /**
     * Page head + card opening. The login variant (minimal=true)
     * shows ONLY the shop name: no logo, Burmese subtitle or WiFi
     * chip. Post-login pages keep the fuller branding header.
     */
    private static String head(Theme t, String title, String shop,
                               String wifi, String extra, boolean minimal) {
        String open = "<!DOCTYPE html><html lang=\"my\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "<title>" + esc(title) + " — " + esc(shopDisplay(shop)) + "</title>"
                + extra + "<style>" + (minimal ? t.loginCss : t.css)
                + "</style></head><body>"
                + "<div class=\"card\">";
        if (minimal) {
            return open + "<h1>" + esc(shopDisplay(shop)) + "</h1>";
        }
        return open + "<div class=\"logo\">📱</div>"
                + "<h1>Mobile <span>Master</span></h1>"
                + "<div class=\"mm\">မိုဘိုင်း မာစတာ</div>"
                + "<div class=\"wifi\">🛜 " + esc(wifi) + "</div>";
    }

    /** Services footer for post-login pages; never on the login page. */
    private static String foot(String shop) {
        return "<div class=\"foot\">ဖုန်းရောင်း • ဖုန်းပြင် • ပစ္စည်းများ • "
                + "ငွေလွှဲ/ငွေထုတ်<br>"
                + esc(shopDisplay(shop)) + " မှ ကြိုဆိုပါတယ် 🙏</div>"
                + "</div></body></html>";
    }

    /** Card/page closing with no footer (login page). */
    private static String closePage() {
        return "</div></body></html>";
    }

    public static String loginHtml(int themeIdx, String shop, String wifi,
                                   List<String[]> plans) {
        Theme t = THEMES[clampTheme(themeIdx)];
        // Login page: shop name + ONE code field + Internet button
        // only (error area appears only when RouterOS sets $(error)).
        // wifi/plans are deliberately not shown here.
        return head(t, "WiFi Login", shop, wifi, "", true)
                + "<!-- " + MARKER + " -->"
                + "$(if error)<div class=\"err\" id=\"err\">⚠ $(error)</div>$(endif)"
                + "<form name=\"login\" action=\"$(link-login-only)\" method=\"post\""
                + " onsubmit=\"return doLogin()\">"
                + "<input type=\"hidden\" name=\"dst\" value=\"$(link-orig)\">"
                + "<input type=\"hidden\" name=\"popup\" value=\"true\">"
                + "<input id=\"code\" type=\"text\" placeholder=\"CODE\""
                + " aria-label=\"ဘောက်ချာ Code\""
                + " autocomplete=\"one-time-code\" autocapitalize=\"characters\""
                + " autocorrect=\"off\" spellcheck=\"false\" required>"
                + "<input type=\"hidden\" name=\"username\">"
                + "<input type=\"hidden\" name=\"password\">"
                + "<button class=\"btn\" type=\"submit\">🚀 Internet သုံးမယ်</button>"
                + "</form>"
                // MD5 in its own md5.js (uploaded alongside, v6.4):
                // inlining it pushed login.html past the RouterOS 6.x
                // ~4 KiB /file contents limit.
                + "<script src=\"md5.js\"></script><script>"
                + "function doLogin(){"
                // Trim/remove whitespace AND uppercase before the code
                // is used as username, PAP password or CHAP MD5 input,
                // so a lowercase-typed code still matches the voucher.
                + "var c=document.getElementById('code').value"
                + ".replace(/\\s+/g,'').toUpperCase();"
                + "if(!c){alert('Code ထည့်ပါ');"
                + "document.getElementById('code').focus();return false;}"
                + "document.login.username.value=c;"
                + "$(if chap-id)"
                + "document.login.password.value=(typeof hexMD5==='function')"
                + "?hexMD5('$(chap-id)'+c+'$(chap-challenge)'):c;"
                + "$(else)"
                + "document.login.password.value=c;"
                + "$(endif)"
                + "return true;}"
                + "(function(){var e=document.getElementById('err');if(!e)return;"
                + "var m=e.textContent;"
                + "if(m.indexOf('invalid username or password')>=0)"
                + "e.textContent='⚠ Code မှားနေပါတယ်။ ဘောက်ချာပေါ်က Code ကို ပြန်စစ်ပြီး ထည့်ပါ။';"
                + "else if(m.indexOf('no more sessions')>=0||m.indexOf('already')>=0)"
                + "e.textContent='⚠ ဒီ Code ကို တခြားဖုန်းမှာ သုံးနေပြီးသားပါ။';"
                + "else if(m.indexOf('uptime limit')>=0||m.indexOf('traffic limit')>=0)"
                + "e.textContent='⚠ ဒီ Code သက်တမ်း / Data ကုန်သွားပါပြီ။ အသစ် ဝယ်ပါ။';"
                + "})();</script>"
                + closePage();
    }

    private static String simpleHtml(int themeIdx, String heading, String body,
                                     String shop, String wifi, String extra) {
        Theme t = THEMES[clampTheme(themeIdx)];
        return head(t, heading, shop, wifi, extra)
                + "<p class=\"hint\" style=\"font-size:22px;font-weight:700\">"
                + esc(heading) + "</p><div class=\"body\">" + body + "</div>"
                + foot(shop);
    }

    private static String row(String label, String valueHtml) {
        return "<div class=\"row\"><span>" + label + "</span><b>"
                + valueHtml + "</b></div>";
    }

    /**
     * Status page shown AFTER the code is entered: the code's real
     * info from RouterOS hotspot variables only. Plan name/price are
     * not provided by the portal, so they are never faked here.
     * bytes-in = uploaded by the client, bytes-out = downloaded.
     */
    public static String statusHtml(int themeIdx, String shop, String wifi) {
        Theme t = THEMES[clampTheme(themeIdx)];
        // Compact head (login CSS + rows only) so status.html also
        // stays under the RouterOS 6.x ~4 KiB file limit (v6.4).
        return "<!DOCTYPE html><html lang=\"my\"><head>"
                + "<meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "<meta http-equiv=\"refresh\" content=\"30\">"
                + "<title>Code အချက်အလက် — " + esc(shopDisplay(shop)) + "</title>"
                + "<style>" + t.loginCss
                + ".online{display:inline-block;margin-top:14px;padding:6px 14px;"
                + "border-radius:999px;background:var(--chip);"
                + "border:1px solid var(--line);color:var(--accent);"
                + "font-size:14px;font-weight:700}"
                + ".info{margin-top:16px;text-align:left}"
                + ".row{display:flex;justify-content:space-between;gap:14px;"
                + "padding:11px 2px;border-bottom:1px solid var(--line);"
                + "font-size:15px}"
                + ".row:last-child{border-bottom:0}"
                + ".row span{color:var(--muted)}"
                + ".row b{color:var(--title);text-align:right;word-break:break-all}"
                + ".btn2{display:block;width:100%;margin-top:10px;padding:14px;"
                + "border:1px solid var(--line);border-radius:14px;"
                + "color:var(--accent);font-size:17px;font-weight:700;"
                + "text-decoration:none}</style></head><body>"
                + "<div class=\"card\"><h1>" + esc(shopDisplay(shop)) + "</h1>"
                + "<div class=\"online\">● ချိတ်ဆက်ပြီး</div>"
                + "<div id=\"warn\" style=\"display:none;margin-top:10px;"
                + "padding:10px;border-radius:12px;background:#7f1d1d;"
                + "color:#fff;font-weight:700\"></div>"
                + "<div class=\"info\">"
                + row("ဘောက်ချာ Code", "$(username)")
                + row("သုံးချိန်", "$(uptime)")
                + "$(if session-time-left)"
                + row("ကျန်ချိန်",
                        "<span id=\"tleft\">$(session-time-left)</span>")
                + "$(endif)"
                + row("Download", "$(bytes-out-nice)")
                + row("Upload", "$(bytes-in-nice)")
                + "$(if remain-bytes-total)"
                + row("ကျန် Data",
                        "<span id=\"remain\" data-bytes=\"$(remain-bytes-total)\">"
                        + "$(remain-bytes-total)</span>")
                + "$(endif)"
                + "</div>"
                + "<a class=\"btn\" href=\"$(link-orig)\">🚀 Internet သုံးမယ်</a>"
                + "<a class=\"btn2\" href=\"$(link-logout)\">Logout လုပ်မယ်</a>"
                + "<script>(function(){var msgs=[];"
                + "var e=document.getElementById('remain');"
                + "if(e){var n=parseFloat(e.getAttribute('data-bytes'));"
                + "if(!isNaN(n)){var u=['B','KB','MB','GB','TB'],i=0,v=n;"
                + "while(v>=1024&&i<u.length-1){v/=1024;i++;}"
                + "e.textContent=(i==0?v:Math.round(v*100)/100)+' '+u[i];"
                + "if(n<524288000)msgs.push('⚠ Data ကုန်တော့မယ် — ကျန် '"
                + "+e.textContent);}}"
                + "var t=document.getElementById('tleft');"
                + "if(t){var s=t.textContent,m=0,g;"
                + "g=s.match(/([0-9]+)w/);if(g)m+=g[1]*10080;"
                + "g=s.match(/([0-9]+)d/);if(g)m+=g[1]*1440;"
                + "g=s.match(/([0-9]+)h/);if(g)m+=g[1]*60;"
                + "g=s.match(/([0-9]+)m/);if(g)m+=+g[1];"
                + "if(m>0&&m<60)msgs.push('⚠ အချိန် ကုန်တော့မယ် — ကျန် '+s);}"
                + "if(msgs.length){var w=document.getElementById('warn');"
                + "w.textContent=msgs.join('  ');w.style.display='block';"
                + "if(navigator.vibrate)navigator.vibrate(200);}})();</script>"
                + closePage();
    }

    /** All hotspot pages for one theme, ready to upload. */
    public static Map<String, String> files(int themeIdx, String shop,
                                            String wifi, List<String[]> plans) {
        // plans argument kept for call-site compatibility; portal
        // pages deliberately show no plan names or prices anywhere.
        Map<String, String> files = new LinkedHashMap<>();
        files.put("login.html", loginHtml(themeIdx, shop, wifi, plans));
        files.put("md5.js", MD5_JS);
        files.put("alogin.html", simpleHtml(themeIdx, "ချိတ်ဆက်ပြီးပါပြီ ✓",
                "Code မှန်ပါတယ်။ Internet သုံးလို့ရပါပြီ။<br><br>"
                        + "<a class=\"btn\" href=\"$(link-status)\">"
                        + "Code အချက်အလက် ကြည့်မယ်</a>"
                        + "<a class=\"btn2\" href=\"$(link-orig)\">"
                        + "🚀 Internet သုံးမယ်</a>",
                shop, wifi,
                "<meta http-equiv=\"refresh\" content=\"3; url=$(link-status)\">"));
        files.put("status.html", statusHtml(themeIdx, shop, wifi));
        files.put("logout.html", simpleHtml(themeIdx, "Logout ပြီးပါပြီ",
                "Mobile Master WiFi ကို သုံးတဲ့အတွက် ကျေးဇူးတင်ပါတယ်။<br><br>"
                        + "<a class=\"btn\" href=\"$(link-login)\">ပြန်ဝင်မယ်</a>",
                shop, wifi, ""));
        files.put("error.html", simpleHtml(themeIdx, "အမှားဖြစ်နေပါတယ်",
                "$(error)<br><br>"
                        + "<a class=\"btn\" href=\"$(link-login)\">ပြန်ကြိုးစားမယ်</a>",
                shop, wifi, ""));
        return files;
    }

    /** Status page with sample values, for in-app preview (နမူနာ). */
    public static String previewStatusHtml(int themeIdx, String shop,
                                           String wifi) {
        return statusHtml(themeIdx, shop, wifi)
                .replace("<meta http-equiv=\"refresh\" content=\"30\">", "")
                .replace("$(username)", "123456 (နမူနာ)")
                .replace("$(uptime)", "25m 10s")
                .replace("$(if session-time-left)", "")
                .replace("$(session-time-left)", "23h 34m")
                .replace("$(bytes-out-nice)", "128.5 MiB")
                .replace("$(bytes-in-nice)", "12.3 MiB")
                .replace("$(if remain-bytes-total)", "")
                .replace("$(remain-bytes-total)", "5368709120")
                .replace("$(if ip)", "")
                .replace("$(ip)", "10.10.10.250")
                .replace("$(if mac)", "")
                .replace("$(mac)", "AA:BB:CC:DD:EE:FF")
                .replace("$(link-orig)", "#")
                .replace("$(link-logout)", "#")
                .replace("$(endif)", "");
    }

    /** Login page with RouterOS variables replaced, for in-app preview. */
    public static String previewHtml(int themeIdx, String shop, String wifi,
                                     List<String[]> plans) {
        return loginHtml(themeIdx, shop, wifi, plans)
                .replace("$(if error)<div class=\"err\" id=\"err\">⚠ $(error)</div>$(endif)", "")
                .replace("$(link-login-only)", "#")
                .replace("$(link-orig)", "")
                .replace("hexMD5('$(chap-id)'+c+'$(chap-challenge)')", "c")
                .replace("<script src=\"md5.js\"></script>", "")
                .replace("$(if chap-id)", "")
                .replace("$(else)", "")
                .replace("$(endif)", "")
                .replace("$(chap-id)", "")
                .replace("$(chap-challenge)", "")
                .replace("$(error)", "");
    }
}
