package com.mobilemaster.voucher;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;
public class UnitTest {
    static void checkLen(int len, int... expected) {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        MikroTikClient.writeLength(b, len);
        byte[] got = b.toByteArray();
        if (got.length != expected.length) throw new AssertionError(len + " len bytes " + got.length);
        for (int i = 0; i < expected.length; i++)
            if ((got[i] & 0xFF) != expected[i])
                throw new AssertionError(len + " byte " + i + " got " + (got[i]&0xFF) + " want " + expected[i]);
        System.out.println("length " + len + " OK " + Arrays.toString(got));
    }
    public static void main(String[] args) throws Exception {
        checkLen(0, 0x00);
        checkLen(5, 0x05);
        checkLen(0x7F, 0x7F);
        checkLen(0x80, 0x80, 0x80);
        checkLen(0x3FFF, 0xBF, 0xFF);
        checkLen(0x4000, 0xC0, 0x40, 0x00);
        checkLen(0x1FFFFF, 0xDF, 0xFF, 0xFF);
        checkLen(0x200000, 0xE0, 0x20, 0x00, 0x00);
        byte[] ch = MikroTikClient.hexToBytes("0123456789abcdeffedcba9876543210");
        if (ch.length != 16 || ch[0] != 0x01 || (ch[15] & 0xFF) != 0x10)
            throw new AssertionError("hexToBytes");
        String md5 = MikroTikClient.md5Hex("secret123", ch);
        System.out.println("md5=" + md5);
        // Known vector: MD5(0x00 + "secret123" + 0123...3210)
        if (!md5.equals("241da92759fb55648e1e3438e4db7434"))
            throw new AssertionError("md5 known vector " + md5);
        if (args.length > 0 && !md5.equals(args[0]))
            throw new AssertionError("md5 mismatch want " + args[0]);
        String resp = MikroTikClient.loginResponse("secret123",
                "0123456789abcdeffedcba9876543210");
        if (!resp.equals("00241da92759fb55648e1e3438e4db7434"))
            throw new AssertionError("legacy login response " + resp);
        System.out.println("legacy login response OK " + resp);
        // v6.2: saved IP first, then gateway, then known defaults
        java.util.List<String> c=DiscoveryLogic.candidates("10.10.10.1","192.168.88.1",java.util.Arrays.asList("10.10.10.250"));
        if(!c.get(0).equals("192.168.88.1")||!c.get(1).equals("10.10.10.1")) throw new AssertionError("candidates saved-first "+c);
        if(c.contains("10.10.10.250")) throw new AssertionError("own ip in candidates");
        if(c.indexOf("192.168.100.1") < c.indexOf("192.168.88.1")) throw new AssertionError("legacy demoted "+c);
        java.util.List<String> c2=DiscoveryLogic.candidates("192.168.1.1","",java.util.Arrays.asList("192.168.1.50"));
        if(!c2.get(1).equals("10.10.10.1")||!c2.get(2).equals("192.168.88.1")) throw new AssertionError("hotspot/main priority "+c2);
        if(DiscoveryLogic.isMikroTikLikely(false,false,true)) throw new AssertionError("web-only must not auto-select");
        if(!DiscoveryLogic.isMikroTikLikely(false,true,false)) throw new AssertionError("winbox likely");
        if(!DiscoveryLogic.classify("refused").contains("refused")) throw new AssertionError("classify refused");
        if(!DiscoveryLogic.classify("timeout").contains("timeout")) throw new AssertionError("classify timeout");
        // v2.0: real diagnostic — phone 10.10.10.250, gateway 10.10.10.1
        java.util.List<String> c3=DiscoveryLogic.candidates("10.10.10.1","192.168.88.1",java.util.Arrays.asList("[10.10.10.250]"));
        if(!c3.get(0).equals("192.168.88.1")) throw new AssertionError("saved first "+c3);
        if(!c3.get(1).equals("10.10.10.1")) throw new AssertionError("gateway second "+c3);
        if(c3.contains("10.10.10.250")) throw new AssertionError("own ip "+c3);
        java.util.List<String> hosts=DiscoveryLogic.subnetHosts("[10.10.10.250]","10.10.10.1");
        if(hosts.size()!=253) throw new AssertionError("subnet size "+hosts.size());
        if(!hosts.get(0).equals("10.10.10.1")) throw new AssertionError("subnet gateway first "+hosts.get(0));
        if(!hosts.contains("10.10.10.254")||hosts.contains("10.10.10.250")||hosts.contains("10.10.10.0")||hosts.contains("10.10.10.255"))
            throw new AssertionError("subnet range "+hosts);
        // v6.28: phone on 10.30.0.x, gateway 10.30.0.1, API also at
        // 10.10.10.1 — both must be candidates, saved IP first.
        java.util.List<String> c30=DiscoveryLogic.candidates("10.30.0.1","10.30.0.1",java.util.Arrays.asList("10.30.0.235"));
        if(!c30.get(0).equals("10.30.0.1")||!c30.contains("10.10.10.1")||c30.contains("10.30.0.235"))
            throw new AssertionError("10.30 candidates "+c30);
        java.util.List<String> c30b=DiscoveryLogic.candidates("10.30.0.1","10.10.10.1",java.util.Arrays.asList("10.30.0.235"));
        if(!c30b.get(0).equals("10.10.10.1")||!c30b.get(1).equals("10.30.0.1"))
            throw new AssertionError("10.30 saved-api candidates "+c30b);
        if(!DiscoveryLogic.cleanIp("[10.10.10.250]").equals("10.10.10.250")) throw new AssertionError("cleanIp brackets");
        if(!DiscoveryLogic.cleanIp(" 192.168.100.1 ").equals("192.168.100.1")) throw new AssertionError("cleanIp trim");
        if(!DiscoveryLogic.isStaleDefaultIp("192.168.100.1")
                ||DiscoveryLogic.isStaleDefaultIp("192.168.88.1")
                ||DiscoveryLogic.isStaleDefaultIp("10.10.10.1"))
            throw new AssertionError("stale default");
        String guide=DiscoveryLogic.hotspotGuidance("10.10.10.250");
        for(String need: new String[]{"IP > Hotspot > Hosts","10.10.10.250","Make Binding",
                "IP Bindings","bypassed","10.10.10.1","192.168.88.1","mobile data","Password"})
            if(!guide.contains(need)) throw new AssertionError("guidance missing "+need);
        System.out.println("v2.1 hotspot guidance OK");
        if(!DiscoveryLogic.classify("unreachable").contains("unreachable")) throw new AssertionError("classify unreachable");
        if(!DiscoveryLogic.verdict(false,false,true).contains("မသေချာ")) throw new AssertionError("web verdict");
        System.out.println("v2.1 subnet logic OK hosts="+hosts.size()+" first="+hosts.get(0));
        System.out.println("discovery logic OK "+c);

        // ---- v2.2 plan logic ----
        // Burmese digits + commas (likely silent-fail cause in v2.1)
        if (!Integer.valueOf(3000).equals(PlanLogic.parseIntOrNull("၃,၀၀၀")))
            throw new AssertionError("burmese digits price");
        if (!Integer.valueOf(1).equals(PlanLogic.parseIntOrNull(" ၁ ")))
            throw new AssertionError("burmese digit dur");
        if (!Double.valueOf(2.5).equals(PlanLogic.parseDoubleOrNull("၂.၅")))
            throw new AssertionError("burmese decimal");
        if (PlanLogic.parseIntOrNull("") != null || PlanLogic.parseIntOrNull("abc") != null)
            throw new AssertionError("invalid int must be null");
        // profile naming v6.2: exact safe names unchanged, everything
        // else gets sanitized base + 8-hex hash so names never collide
        String spaceProfile = PlanLogic.profileNameFor("1 day","1d",3000);
        if (!spaceProfile.startsWith("1-day-") || !PlanLogic.isSafeProfile(spaceProfile)
                || !spaceProfile.substring(6).matches("[0-9a-f]{8}"))
            throw new AssertionError("space profile "+spaceProfile);
        if (!PlanLogic.profileNameFor("1day","1d",3000).equals("1day"))
            throw new AssertionError("plain profile");
        if (!PlanLogic.profileNameFor("2000","1d",2000).equals("2000"))
            throw new AssertionError("numeric profile unchanged");
        String mm = PlanLogic.profileNameFor("တရက် အထူး","1d",3000);
        if (!mm.startsWith("MM-Custom-1d-3000-") || !PlanLogic.isSafeProfile(mm)
                || !mm.substring(mm.length()-8).matches("[0-9a-f]{8}"))
            throw new AssertionError("burmese profile fallback "+mm);
        String punct = PlanLogic.profileNameFor("  7days!! ","7d",5000);
        if (!punct.startsWith("7days-") || !PlanLogic.isSafeProfile(punct))
            throw new AssertionError("sanitize profile "+punct);
        // rate-limit formatting incl. decimal speed via k
        if (!PlanLogic.rateLimit(5).equals("5M/5M")) throw new AssertionError("rate 5");
        if (!PlanLogic.rateLimit(2.5).equals("2500k/2500k")) throw new AssertionError("rate 2.5");
        if (PlanLogic.speedFromRate("5M/5M") != 5) throw new AssertionError("speed parse M");
        if (PlanLogic.speedFromRate("2500k/2500k") != 2.5) throw new AssertionError("speed parse k");
        if (PlanLogic.speedFromRate("") != -1) throw new AssertionError("speed empty");
        // duration + data conversion
        if (!PlanLogic.limitString(2,false).equals("2h")) throw new AssertionError("limit h");
        if (!PlanLogic.limitString(30,true).equals("30d")) throw new AssertionError("limit d");
        int[] lim = PlanLogic.parseLimit("24h");
        if (lim == null || lim[0] != 24 || lim[1] != 0) throw new AssertionError("parseLimit 24h");
        if (PlanLogic.gbToBytes(5) != 5368709120L) throw new AssertionError("gb bytes");
        if (PlanLogic.gbToBytes(0) != 0) throw new AssertionError("gb unlimited");
        // validation: clear Burmese, field-specific
        if (PlanLogic.validate("1day",1,true,3000,5.0,5.0) != null)
            throw new AssertionError("valid plan rejected");
        if (PlanLogic.validate("",1,true,3000,5.0,5.0) == null
                || !PlanLogic.validateField("",1,true,3000,5.0,5.0).equals("name"))
            throw new AssertionError("validate name");
        if (!PlanLogic.validateField("x",0,true,3000,5.0,5.0).equals("dur"))
            throw new AssertionError("validate dur");
        if (!PlanLogic.validateField("x",1,true,null,5.0,5.0).equals("price"))
            throw new AssertionError("validate price");
        if (!PlanLogic.validateField("x",1,true,3000,0.0,5.0).equals("speed"))
            throw new AssertionError("validate speed");
        if (!PlanLogic.validateField("x",1,true,3000,5.0,-1.0).equals("data"))
            throw new AssertionError("validate data");
        if (PlanLogic.validate("x",1,true,3000,5.0,0.0) != null)
            throw new AssertionError("data 0 unlimited must be valid");
        // RouterOS 6.49 profile args: no per-user fields on profile
        String addArgs = String.join(" ", PlanLogic.profileAddArgs("7days","5M/5M",5000));
        for (String need : new String[]{"/ip/hotspot/user/profile/add","=name=7days",
                "=rate-limit=5M/5M","=shared-users=1","=add-mac-cookie=yes",
                "=mac-cookie-timeout=30d"})
            if (!addArgs.contains(need)) throw new AssertionError("add args missing "+need);
        if (!"1d".equals(PlanLogic.cookieTimeout("1d"))
                || !"2d".equals(PlanLogic.cookieTimeout("2d"))
                || !"2h".equals(PlanLogic.cookieTimeout("2h"))
                || !"30d".equals(PlanLogic.cookieTimeout("bad"))
                || !"30d".equals(PlanLogic.cookieTimeout(null)))
            throw new AssertionError("cookie timeout per plan");
        for (String bad : new String[]{"limit-bytes","limit-uptime","=price=","=comment="})
            if (addArgs.contains(bad)) throw new AssertionError("add args must not contain "+bad);
        String setArgs = String.join(" ", PlanLogic.profileSetArgs("*3","2500k/2500k",2000));
        if (!setArgs.contains("=.id=*3") || !setArgs.contains("=rate-limit=2500k/2500k"))
            throw new AssertionError("set args "+setArgs);
        // v6.3 regression: hotspot user PROFILES have no comment
        // property on RouterOS 6.49 — =comment= traps
        // "unknown parameter" and blocked all voucher creation.
        if (setArgs.contains("=comment="))
            throw new AssertionError("profile set must not send comment");
        String addFull = String.join(" ",
                PlanLogic.profileAddArgs("2hours","5M/5M",1000,1,true));
        if (addFull.contains("=comment="))
            throw new AssertionError("profile add must not send comment");
        // stage-labelled errors name the failing step
        String staged = PlanLogic.stageMessage("ပလန် profile စစ်/ပြင် (2hours)",
                "unknown parameter");
        if (!staged.contains("2hours") || !staged.contains("unknown parameter"))
            throw new AssertionError("stage message "+staged);
        // trap translation
        if (!PlanLogic.translateTrap("failure: already have user profile with this name")
                .contains("ရှိပြီးသား")) throw new AssertionError("trap duplicate");
        if (!PlanLogic.translateTrap("failure: profile is in use")
                .contains("ဖျက်မရပါ")) throw new AssertionError("trap in use");
        if (!PlanLogic.translateTrap("invalid value for rate-limit")
                .contains("လက်မခံပါ")) throw new AssertionError("trap invalid");
        // ---- v3.0 download/upload, user limit, MAC bind ----
        // rate-limit rx/tx = upload/download from router side
        if (!PlanLogic.rateLimit(10, 2).equals("2M/10M"))
            throw new AssertionError("rate down/up "+PlanLogic.rateLimit(10,2));
        if (!PlanLogic.rateLimit(2.5, 1.5).equals("1500k/2500k"))
            throw new AssertionError("rate decimal down/up");
        if (PlanLogic.downloadFromRate("2M/10M") != 10)
            throw new AssertionError("downloadFromRate");
        if (PlanLogic.uploadFromRate("2M/10M") != 2)
            throw new AssertionError("uploadFromRate");
        String add3 = String.join(" ",
                PlanLogic.profileAddArgs("7days","2M/10M",5000,3,false));
        for (String need : new String[]{"=rate-limit=2M/10M","=shared-users=3",
                "=add-mac-cookie=no"})
            if (!add3.contains(need)) throw new AssertionError("v3 add missing "+need);
        String set3 = String.join(" ",
                PlanLogic.profileSetArgs("*3","2M/10M",5000,1,true));
        for (String need : new String[]{"=shared-users=1","=add-mac-cookie=yes",
                "=mac-cookie-timeout=30d"})
            if (!set3.contains(need)) throw new AssertionError("v3 set missing "+need);
        System.out.println("v3.0 plan logic OK");
        // ---- v3.2 portal themes + delete helpers ----
        if (PortalThemes.THEMES.length != 4)
            throw new AssertionError("portal themes count");
        java.util.List<String[]> portalPlans = java.util.Arrays.asList(
                new String[]{"1day", "3,000 Ks"},
                new String[]{"Zp", "30,000 Ks"});
        java.util.Set<String> logins = new java.util.HashSet<>();
        for (int i = 0; i < 4; i++) {
            java.util.Map<String,String> f = PortalThemes.files(i,
                    "Mobile Master", "Mobile Master WiFi", portalPlans);
            if (f.size() != 6) throw new AssertionError("theme files "+f.keySet()); // +md5.js v6.4
            String login = f.get("login.html");
            logins.add(login);
            for (String need : new String[]{"$(link-login-only)", "$(link-orig)",
                    "$(chap-id)", "$(chap-challenge)", "$(if error)", "$(error)",
                    "hexMD5", "md5.js", "Mobile", "Master",
                    "Internet သုံးမယ်"})
                if (!login.contains(need))
                    throw new AssertionError("theme "+i+" login missing "+need);
            for (String bad : new String[]{"http://", "https://", "cdn"})
                if (login.toLowerCase().contains(bad))
                    throw new AssertionError("theme "+i+" external asset "+bad);
            if (!f.get("status.html").contains("$(link-logout)")
                    || !f.get("status.html").contains("$(username)")
                    || !f.get("status.html").contains("$(uptime)"))
                throw new AssertionError("theme "+i+" status vars");
            if (!f.get("logout.html").contains("$(link-login)")
                    || !f.get("error.html").contains("$(error)"))
                throw new AssertionError("theme "+i+" logout/error vars");
            String preview = PortalThemes.previewHtml(i, "Mobile Master",
                    "Mobile Master WiFi", portalPlans);
            if (preview.contains("$("))
                throw new AssertionError("theme "+i+" preview left variables");
        }
        if (logins.size() != 4) throw new AssertionError("themes must differ");
        if (!PortalThemes.THEMES[0].name.contains("အပြာ")
                || !PortalThemes.THEMES[1].name.contains("အဖြူ")
                || !PortalThemes.THEMES[2].name.contains("ခရမ်း")
                || !PortalThemes.THEMES[3].name.contains("အနက်"))
            throw new AssertionError("theme names");
        if (PortalThemes.clampTheme(99) != 3 || PortalThemes.clampTheme(-1) != 0)
            throw new AssertionError("clamp theme");
        String escaped = PortalThemes.loginHtml(0, "<b>Shop</b>", "WiFi",
                portalPlans);
        if (escaped.contains("<b>Shop</b>") || !escaped.contains("&lt;b&gt;"))
            throw new AssertionError("portal escaping");
        System.out.println("v3.2 portal themes OK");
        // ---- v3.3 single code field + upload targeting ----
        for (int i = 0; i < 4; i++) {
            String login = PortalThemes.files(i, "Mobile Master",
                    "Mobile Master WiFi", portalPlans).get("login.html");
            // exactly one visible text input, no Username/Password fields
            int textInputs = login.split("type=\"text\"", -1).length - 1;
            if (textInputs != 1)
                throw new AssertionError("theme "+i+" visible inputs "+textInputs);
            for (String bad : new String[]{"placeholder=\"Username\"",
                    "placeholder=\"Password\"",
                    "Please log in to use the internet"})
                if (login.contains(bad))
                    throw new AssertionError("theme "+i+" must not contain "+bad);
            for (String need : new String[]{"ဘောက်ချာ Code", ".toUpperCase()",
                    "id=\"code\"", "name=\"username\"", "name=\"password\"",
                    "document.login.username.value=c",
                    "document.login.password.value=c",
                    "hexMD5('$(chap-id)'+c+'$(chap-challenge)')",
                    "Code မှားနေပါတယ်", PortalThemes.MARKER})
                if (!login.contains(need))
                    throw new AssertionError("theme "+i+" v3.3 missing "+need);
            if (!PortalThemes.hasMarker(login))
                throw new AssertionError("theme "+i+" marker");
        }
        if (PortalThemes.hasMarker("Powered by MikroTik RouterOS"))
            throw new AssertionError("default page must not pass marker");
        // normalizeDir / uploadPath
        if (!PortalThemes.normalizeDir(" /flash/hotspot/ ").equals("flash/hotspot"))
            throw new AssertionError("normalize flash");
        if (!PortalThemes.normalizeDir("").equals("")
                || !PortalThemes.normalizeDir(null).equals("hotspot"))
            throw new AssertionError("normalize default");
        if (!PortalThemes.normalizeDir("custom//dir/").equals("custom/dir"))
            throw new AssertionError("normalize custom");
        if (!PortalThemes.uploadPath("flash/hotspot/", "login.html")
                .equals("flash/hotspot/login.html"))
            throw new AssertionError("uploadPath flash");
        if (!PortalThemes.uploadPath("", "login.html").equals("login.html"))
            throw new AssertionError("uploadPath root");
        // htmlDirectories: live server profile wins, unused default ignored,
        // disabled server ignored, multiple servers -> all dirs
        java.util.Map<String,String> profDef = new java.util.HashMap<>();
        profDef.put("name","default"); profDef.put("html-directory","hotspot");
        java.util.Map<String,String> profLive = new java.util.HashMap<>();
        profLive.put("name","hsprof"); profLive.put("html-directory","flash/hotspot/");
        java.util.Map<String,String> profCustom = new java.util.HashMap<>();
        profCustom.put("name","custom"); profCustom.put("html-directory","myportal");
        java.util.Map<String,String> srvLive = new java.util.HashMap<>();
        srvLive.put("name","hotspot1"); srvLive.put("profile","hsprof");
        srvLive.put("disabled","no");
        java.util.Map<String,String> srvOff = new java.util.HashMap<>();
        srvOff.put("name","old"); srvOff.put("profile","custom");
        srvOff.put("disabled","yes");
        java.util.List<String> dirs1 = PortalThemes.htmlDirectories(
                java.util.Arrays.asList(srvLive, srvOff),
                java.util.Arrays.asList(profDef, profLive, profCustom));
        if (!dirs1.equals(java.util.Arrays.asList("flash/hotspot")))
            throw new AssertionError("live html dir "+dirs1);
        java.util.Map<String,String> srvCustom = new java.util.HashMap<>();
        srvCustom.put("name","hotspot2"); srvCustom.put("profile","custom");
        srvCustom.put("disabled","no");
        java.util.List<String> dirs2 = PortalThemes.htmlDirectories(
                java.util.Arrays.asList(srvLive, srvCustom),
                java.util.Arrays.asList(profDef, profLive, profCustom));
        if (!dirs2.equals(java.util.Arrays.asList("flash/hotspot","myportal")))
            throw new AssertionError("multi html dirs "+dirs2);
        if (!PortalThemes.htmlDirectories(
                java.util.Collections.emptyList(),
                java.util.Collections.emptyList())
                .equals(java.util.Arrays.asList("hotspot")))
            throw new AssertionError("html dir fallback");
        // actualDirs: profile "hotspot" but files in flash/hotspot (root cause)
        if (!PortalThemes.actualDirs(java.util.Arrays.asList("hotspot"),
                java.util.Arrays.asList("flash/hotspot/login.html",
                        "flash/hotspot/md5.js", "webfig/index.html"))
                .equals(java.util.Arrays.asList("flash/hotspot")))
            throw new AssertionError("actualDirs flash");
        if (!PortalThemes.actualDirs(java.util.Arrays.asList("myportal"),
                java.util.Arrays.asList("flash/hotspot/login.html"))
                .equals(java.util.Arrays.asList("myportal")))
            throw new AssertionError("actualDirs custom kept");
        if (!PortalThemes.actualDirs(
                java.util.Arrays.asList("hotspot","myportal"),
                java.util.Arrays.asList("flash/hotspot/login.html",
                        "myportal/login.html"))
                .equals(java.util.Arrays.asList("flash/hotspot","myportal")))
            throw new AssertionError("actualDirs multi");
        // parseFileSize
        if (PortalThemes.parseFileSize("1234") != 1234
                || PortalThemes.parseFileSize("1.5KiB") != 1536
                || PortalThemes.parseFileSize("2MiB") != 2097152
                || PortalThemes.parseFileSize("") != -1
                || PortalThemes.parseFileSize(null) != -1
                || PortalThemes.parseFileSize("0") != 0)
            throw new AssertionError("parseFileSize");
        System.out.println("v3.3 portal single-code + targeting OK");

        // ---- v3.6 portal: no plan/price on login, code info after login ----
        java.util.List<String[]> priced = java.util.Arrays.asList(
                new String[]{"3min", "1,000 ကျပ်"},
                new String[]{"1day", "3,000 ကျပ်"},
                new String[]{"Zp", "30,000 ကျပ်"});
        for (int i = 0; i < 4; i++) {
            java.util.Map<String,String> f = PortalThemes.files(i,
                    "Mobile Master", "Mobile Master WiFi", priced);
            for (java.util.Map.Entry<String,String> e : f.entrySet()) {
                for (String bad : new String[]{"3min", "1day", "Zp",
                        "1,000", "3,000", "30,000", "ကျပ်", "Ks",
                        "class=\"plans\"", "class=\"plan\""})
                    if (e.getValue().contains(bad))
                        throw new AssertionError("theme "+i+" "+e.getKey()
                                +" must not show plan/price: "+bad);
            }
            String status = f.get("status.html");
            for (String need : new String[]{"ဘောက်ချာ Code", "$(username)",
                    "ချိတ်ဆက်ပြီး", "သုံးချိန်", "$(uptime)",
                    "$(if session-time-left)", "ကျန်ချိန်", "$(session-time-left)",
                    "Download", "$(bytes-out-nice)",
                    "Upload", "$(bytes-in-nice)",
                    "$(if remain-bytes-total)", "ကျန် Data",
                    "$(remain-bytes-total)", "Data ကုန်တော့မယ်",
                    "အချိန် ကုန်တော့မယ်", "$(link-logout)", "$(link-orig)",
                    "Logout လုပ်မယ်"})
                if (!status.contains(need))
                    throw new AssertionError("theme "+i+" status missing "+need);
            String alogin = f.get("alogin.html");
            if (!alogin.contains("$(link-status)")
                    || !alogin.contains("Code အချက်အလက် ကြည့်မယ်")
                    || !alogin.contains("url=$(link-status)"))
                throw new AssertionError("theme "+i+" alogin -> status");
            if (!f.get("logout.html").contains("$(link-login)")
                    || !f.get("error.html").contains("$(link-login)"))
                throw new AssertionError("theme "+i+" back to login");
            String sp = PortalThemes.previewStatusHtml(i, "Mobile Master",
                    "Mobile Master WiFi");
            if (sp.contains("$(") || !sp.contains("နမူနာ")
                    || !sp.contains("ကျန် Data"))
                throw new AssertionError("theme "+i+" status preview");
            String lp = PortalThemes.previewHtml(i, "Mobile Master",
                    "Mobile Master WiFi", priced);
            if (lp.contains("3min") || lp.contains("ကျပ်") || lp.contains("$("))
                throw new AssertionError("theme "+i+" login preview clean");
        }
        System.out.println("v3.6 portal no-price login + code info OK");

        // ---- v3.4 voucher status / filter / batch / customers ----
        java.util.function.Function<String[], java.util.Map<String,String>> row = kv -> {
            java.util.Map<String,String> m = new java.util.HashMap<>();
            for (int i = 0; i + 1 < kv.length; i += 2) m.put(kv[i], kv[i+1]);
            return m;
        };
        java.util.Set<String> printedSet = new java.util.HashSet<>(
                java.util.Arrays.asList("PRINTED1"));
        java.util.Set<String> onlineSet = new java.util.HashSet<>(
                java.util.Arrays.asList("ONLINE1", "EXPIREDONLINE"));
        java.util.List<java.util.Map<String,String>> vrows = java.util.Arrays.asList(
            row.apply(new String[]{"name","UNUSED1","profile","1day","uptime","0s","bytes-in","0","bytes-out","0","comment","MM 3000 2026-12-13"}),
            row.apply(new String[]{"name","PRINTED1","profile","1day","uptime","0s","bytes-in","0","bytes-out","0","_batch","2026-12-13 07:40"}),
            row.apply(new String[]{"name","INUSE1","profile","2000","uptime","1h","limit-uptime","1d","bytes-in","100","bytes-out","200"}),
            row.apply(new String[]{"name","ONLINE1","profile","2000","uptime","30m","limit-uptime","1d","bytes-in","10","bytes-out","10"}),
            row.apply(new String[]{"name","EXPIRED1","profile","1day","uptime","1d","limit-uptime","1d"}),
            row.apply(new String[]{"name","EXPIREDONLINE","profile","1day","uptime","2d","limit-uptime","1d"}),
            row.apply(new String[]{"name","DISABLED1","profile","Zp","disabled","yes"}),
            row.apply(new String[]{"name","DATALIMIT","profile","Zp","uptime","1h","bytes-in","600","bytes-out","600","limit-bytes-total","1000"}));
        if (VoucherLogic.status(vrows.get(0), printedSet, onlineSet) != VoucherLogic.UNUSED)
            throw new AssertionError("status unused");
        if (VoucherLogic.status(vrows.get(1), printedSet, onlineSet) != VoucherLogic.PRINTED)
            throw new AssertionError("status printed");
        if (VoucherLogic.status(vrows.get(2), printedSet, onlineSet) != VoucherLogic.IN_USE)
            throw new AssertionError("status in use");
        if (VoucherLogic.status(vrows.get(3), printedSet, onlineSet) != VoucherLogic.ONLINE)
            throw new AssertionError("status online");
        if (VoucherLogic.status(vrows.get(5), printedSet, onlineSet) != VoucherLogic.EXPIRED)
            throw new AssertionError("expired wins over online");
        // v6.2: disabled but never used is NOT expired; disabled+used is
        if (VoucherLogic.status(vrows.get(6), printedSet, onlineSet) != VoucherLogic.UNUSED)
            throw new AssertionError("disabled unused must not be expired");
        // Live session bytes count toward the cap even when the user
        // counter is still 0 (RouterOS 6.49 lags until logout).
        if (VoucherLogic.status(row.apply(new String[]{"name","LIVE1",
                "uptime","0s","bytes-in","0","bytes-out","0",
                "_session-bytes","1200","limit-bytes-total","1000"}),
                printedSet, onlineSet) != VoucherLogic.EXPIRED)
            throw new AssertionError("session bytes reach data cap");
        // Calendar expiry: EXP in the past wins; old unmarked used
        // code created longer ago than its validity is expired, but
        // unused old stock is not aged out (validity starts at login).
        long nowMs = System.currentTimeMillis();
        if (VoucherLogic.status(row.apply(new String[]{"name","EXP1",
                "uptime","1h","limit-uptime","2d",
                "comment","MM EXP=" + (nowMs / 1000L
                        + java.util.TimeZone.getDefault().getOffset(nowMs) / 1000L
                        - 60)}),
                printedSet, onlineSet) != VoucherLogic.EXPIRED)
            throw new AssertionError("EXP past is expired");
        if (VoucherLogic.status(row.apply(new String[]{"name","OLD1",
                "uptime","1h","bytes-in","100","limit-uptime","2d",
                "_created", String.valueOf(nowMs - 7L * 86400000L)}),
                printedSet, onlineSet) != VoucherLogic.EXPIRED)
            throw new AssertionError("old used unmarked is expired");
        if (VoucherLogic.status(row.apply(new String[]{"name","OLD2",
                "uptime","0s","bytes-in","0","bytes-out","0",
                "limit-uptime","2d",
                "_created", String.valueOf(nowMs - 7L * 86400000L)}),
                printedSet, onlineSet) != VoucherLogic.UNUSED)
            throw new AssertionError("old unused stock not aged out");
        if (VoucherLogic.status(row.apply(new String[]{"name","DISUSED",
                "disabled","yes","uptime","2h","limit-uptime","1d"}),
                printedSet, onlineSet) != VoucherLogic.IN_USE)
            throw new AssertionError("disabled used is not expired");
        // v6.28: VAL code past cumulative limit-uptime but before
        // calendar EXP is still in use, not expired.
        if (VoucherLogic.status(row.apply(new String[]{"name","VAL1",
                "uptime","2d","limit-uptime","1d",
                "comment","MM 500 2027-01-01 MMV2 VAL=86400 EXP="
                        + (nowMs / 1000L
                        + java.util.TimeZone.getDefault()
                                .getOffset(nowMs) / 1000L + 3600)}),
                printedSet, onlineSet) != VoucherLogic.IN_USE)
            throw new AssertionError("VAL not expired by uptime");
        // counts() folds PRINTED into UNUSED (chip semantics, matches
        // filter UNUSED including printed): raw UNUSED=2 (UNUSED1 +
        // DISABLED1), PRINTED=1, so chip UNUSED=3; EXPIRED=3.
        int[] vc = VoucherLogic.counts(vrows, printedSet, onlineSet);
        if (vc[VoucherLogic.UNUSED] != 3 || vc[VoucherLogic.PRINTED] != 1
                || vc[VoucherLogic.IN_USE] != 1 || vc[VoucherLogic.ONLINE] != 1
                || vc[VoucherLogic.EXPIRED] != 3)
            throw new AssertionError("voucher counts "+java.util.Arrays.toString(vc));
        if (VoucherLogic.filter(vrows, VoucherLogic.ALL, null, null, "",
                printedSet, onlineSet).size() != 8)
            throw new AssertionError("filter all");
        // UNUSED chip includes printed: UNUSED1 + PRINTED1 on plan 1day
        if (VoucherLogic.filter(vrows, VoucherLogic.UNUSED, "1day", null, "",
                printedSet, onlineSet).size() != 2)
            throw new AssertionError("filter unused+plan");
        if (VoucherLogic.filter(vrows, VoucherLogic.ALL, null, "2026-12-13", "",
                printedSet, onlineSet).size() != 1)
            throw new AssertionError("filter batch from comment");
        if (VoucherLogic.filter(vrows, VoucherLogic.ALL, null, null, "online1",
                printedSet, onlineSet).size() != 1)
            throw new AssertionError("filter search code");
        // v7.1 regression (2027-01-01): gateway held 314 enabled
        // vouchers but home showed Voucher 0. limit-uptime=0s
        // (calendar-validity) users of every profile must count
        // and list — 0s is "no cumulative limit", never expired
        // and never filtered out.
        java.util.List<java.util.Map<String,String>> zeroRows =
                new java.util.ArrayList<>();
        for (String prof : new String[]{"3min","500","2000","3000","30days"})
            zeroRows.add(row.apply(new String[]{"name","Z"+prof,
                    "profile",prof,"uptime","0s","limit-uptime","0s",
                    "bytes-in","0","bytes-out","0","disabled","no",
                    "comment","MM 500 2027-01-01 MMV2 VAL=86400"}));
        int[] zc = VoucherLogic.counts(zeroRows, printedSet, onlineSet);
        if (zc[VoucherLogic.UNUSED] != 5 || zc[VoucherLogic.EXPIRED] != 0)
            throw new AssertionError("limit-uptime=0s counts "
                    + java.util.Arrays.toString(zc));
        if (VoucherLogic.filter(zeroRows, VoucherLogic.ALL, null, null, "",
                printedSet, onlineSet).size() != 5)
            throw new AssertionError("limit-uptime=0s filter all");
        System.out.println("v7.1 limit-uptime=0s count/list OK");
        if (!VoucherLogic.batchOf(vrows.get(2)).equals("မသိပါ"))
            throw new AssertionError("batch unknown");
        if (VoucherLogic.priceFromComment("MM 3000 2026-12-13") != 3000
                || VoucherLogic.priceFromComment("") != 0)
            throw new AssertionError("price from comment");
        // 562-voucher filter performance logic
        java.util.List<java.util.Map<String,String>> many = new java.util.ArrayList<>();
        for (int i = 0; i < 562; i++) {
            many.add(row.apply(new String[]{"name", "CODE" + i,
                    "profile", i % 2 == 0 ? "1day" : "2000",
                    "uptime", i % 3 == 0 ? "1h" : "0s",
                    "limit-uptime", "1d", "bytes-in", "0", "bytes-out", "0",
                    "comment", "MM 3000 2026-12-13"}));
        }
        long t0 = System.nanoTime();
        java.util.List<java.util.Map<String,String>> mf = VoucherLogic.filter(
                many, VoucherLogic.UNUSED, "1day", "2026-12-13", "code1",
                printedSet, onlineSet);
        long ms = (System.nanoTime() - t0) / 1000000;
        if (mf.isEmpty() || ms > 1000)
            throw new AssertionError("562 filter slow/empty "+mf.size()+" "+ms+"ms");
        System.out.println("v3.4 voucher filter OK 562 rows in "+ms+"ms, matched "+mf.size());
        // customers merge: active + host + lease + binding + queue
        java.util.List<java.util.Map<String,String>> active = java.util.Arrays.asList(
            row.apply(new String[]{".id","*1","user","CODEAAA","address","10.10.10.50",
                    "mac-address","AA:BB:CC:DD:EE:01","uptime","1h","bytes-in","1000",
                    "bytes-out","2000","server","hotspot1"}));
        java.util.List<java.util.Map<String,String>> host = java.util.Arrays.asList(
            row.apply(new String[]{".id","*2","address","10.10.10.50",
                    "mac-address","AA:BB:CC:DD:EE:01","uptime","2h",
                    "bytes-in","500","bytes-out","500","authorized","yes","server","hotspot1"}),
            row.apply(new String[]{".id","*3","address","10.10.10.51",
                    "mac-address","AA:BB:CC:DD:EE:02","uptime","10m",
                    "bytes-in","10","bytes-out","10","authorized","no","server","hotspot1"}));
        java.util.List<java.util.Map<String,String>> lease = java.util.Arrays.asList(
            row.apply(new String[]{"address","10.10.10.50","mac-address","AA:BB:CC:DD:EE:01",
                    "host-name","TestPhone","status","bound","last-seen","1h"}),
            row.apply(new String[]{"address","10.10.10.52","mac-address","AA:BB:CC:DD:EE:03",
                    "host-name","OldPhone","status","waiting"}));
        java.util.List<java.util.Map<String,String>> binding = java.util.Arrays.asList(
            row.apply(new String[]{".id","*4","mac-address","AA:BB:CC:DD:EE:02","type","blocked"}),
            row.apply(new String[]{".id","*5","mac-address","AA:BB:CC:DD:EE:09","type","bypassed"}),
            row.apply(new String[]{".id","*6","mac-address","AA:BB:CC:DD:EE:08","type","bypassed","disabled","yes"}));
        java.util.List<java.util.Map<String,String>> queue = java.util.Arrays.asList(
            row.apply(new String[]{".id","*7","name","MM-10.10.10.50","target","10.10.10.50/32","max-limit","2M/10M"}),
            row.apply(new String[]{".id","*8","name","other","target","10.10.10.99/32","max-limit","1M/1M"}));
        java.util.List<VoucherLogic.Client> clients = VoucherLogic.mergeCustomers(
                active, host, lease, binding, queue);
        VoucherLogic.Client c0 = null, c1 = null, cBypass = null;
        int presentCount = 0;
        for (VoucherLogic.Client cl : clients) {
            if (cl.present) presentCount++;
            if (cl.mac.endsWith(":01")) c0 = cl;
            if (cl.mac.endsWith(":02")) c1 = cl;
            if (cl.mac.endsWith(":09")) cBypass = cl;
        }
        if (c0 == null || !c0.online || !c0.hasVoucher() || c0.badgeKind() != 0
                || !c0.name.equals("TestPhone") || c0.bytes != 3000 || c0.sessionBytes <= 0 || c0.sessionBytes > c0.bytes
                || !c0.queueRate.equals("2M/10M") || !c0.activeId.equals("*1"))
            throw new AssertionError("customer merge online");
        if (c1 == null || !c1.isBlocked() || c1.badgeKind() != 3 || c1.hasVoucher())
            throw new AssertionError("customer merge blocked/no voucher");
        if (cBypass == null || cBypass.present || !cBypass.isBypassed()
                || cBypass.badgeKind() != 2)
            throw new AssertionError("customer merge bypass-only");
        if (presentCount != 2)
            throw new AssertionError("present count "+presentCount);
        if (!VoucherLogic.isOwnDevice(c0,
                new java.util.HashSet<>(java.util.Arrays.asList("10.10.10.50"))))
            throw new AssertionError("own device");
        String bindArgs = String.join(" ",
                VoucherLogic.bindingAddArgs("aa:bb:cc:dd:ee:02", "blocked"));
        if (!bindArgs.contains("/ip/hotspot/ip-binding/add")
                || !bindArgs.contains("=mac-address=AA:BB:CC:DD:EE:02")
                || !bindArgs.contains("=type=blocked"))
            throw new AssertionError("binding args "+bindArgs);
        String qArgs = String.join(" ",
                VoucherLogic.speedQueueAddArgs("10.10.10.50", 10, 2));
        if (!qArgs.contains("/queue/simple/add")
                || !qArgs.contains("=target=10.10.10.50/32")
                || !qArgs.contains("=max-limit=2M/10M"))
            throw new AssertionError("queue args "+qArgs);
        if (!VoucherLogic.fmtBytes(1048576).equals("1.0 MB"))
            throw new AssertionError("fmtBytes");
        java.util.List<java.util.Map<String,String>> restrictedActive =
                java.util.Arrays.asList(row.apply(new String[]{
                        "user", "LIMITUSER", "uptime", "3m"}));
        java.util.List<VoucherLogic.Client> fallbackClients =
                VoucherLogic.mergeCustomers(restrictedActive, null, null, null, null);
        if (fallbackClients.size() != 1 || !fallbackClients.get(0).online
                || !fallbackClients.get(0).present
                || !fallbackClients.get(0).name.equals("LIMITUSER"))
            throw new AssertionError("restricted active fallback");
        System.out.println("v3.4 customers merge OK clients="+clients.size());

        // ---- v3.7 create vouchers logic ----
        java.util.Random rng = new java.util.Random(42);
        for (int type : new int[]{VoucherLogic.CODE_NUMERIC,
                VoucherLogic.CODE_ALNUM, VoucherLogic.CODE_LETTERS}) {
            for (int len : VoucherLogic.CODE_LENGTHS) {
                java.util.Set<String> seen = new java.util.HashSet<>();
                for (int i = 0; i < 200; i++) {
                    String code = VoucherLogic.generateCode(rng, type, len);
                    if (code.length() != len)
                        throw new AssertionError("code length "+code);
                    for (char cc : code.toCharArray()) {
                        if (VoucherLogic.codeAlphabet(type).indexOf(cc) < 0)
                            throw new AssertionError("code alphabet "+code);
                        if (type != VoucherLogic.CODE_NUMERIC
                                && "0O1IL".indexOf(cc) >= 0)
                            throw new AssertionError("confusing char "+code);
                        if (type == VoucherLogic.CODE_NUMERIC
                                && !Character.isDigit(cc))
                            throw new AssertionError("numeric code "+code);
                        if (type == VoucherLogic.CODE_LETTERS
                                && !Character.isLetter(cc))
                            throw new AssertionError("letters code "+code);
                    }
                    seen.add(code);
                }
                if (len >= 6 && seen.size() < 190)
                    throw new AssertionError("code uniqueness "+seen.size());
            }
        }
        if (VoucherLogic.validateQuantity(1) != null
                || VoucherLogic.validateQuantity(500) != null
                || VoucherLogic.validateQuantity(0) == null
                || VoucherLogic.validateQuantity(501) == null
                || VoucherLogic.validateQuantity(null) == null)
            throw new AssertionError("quantity validation");
        if (!Integer.valueOf(500).equals(PlanLogic.parseIntOrNull("၅၀၀")))
            throw new AssertionError("burmese quantity");
        if (VoucherLogic.codeSpaceWarning(500, VoucherLogic.CODE_NUMERIC, 4) == null)
            throw new AssertionError("500x4digit warning");
        if (VoucherLogic.codeSpaceWarning(10, VoucherLogic.CODE_ALNUM, 6) != null)
            throw new AssertionError("small batch no warning");
        String warn6 = VoucherLogic.codeSpaceWarning(
                500, VoucherLogic.CODE_NUMERIC, 4);
        if (!warn6.contains("6"))
            throw new AssertionError("warning suggests longer "+warn6);
        String[] vAddArgs = VoucherLogic.userAddArgs(
                "ABC234", "XYZ789", "1day", "1d",
                PlanLogic.gbToBytes(5),
                VoucherLogic.batchComment(3000, "2026-12-13 10:20"));
        String addJoined = String.join(" ", vAddArgs);
        for (String need : new String[]{"/ip/hotspot/user/add",
                "=name=ABC234", "=password=XYZ789", "=profile=1day",
                "=limit-uptime=1d", "=limit-bytes-total=5368709120",
                "=comment=MM 3000 2026-12-13 10:20"})
            if (!addJoined.contains(need))
                throw new AssertionError("user add args missing "+need);
        String[] singleArgs = VoucherLogic.userAddArgs(
                "123456", "123456", "2000", "1d", 0, "MM 2000 2026-12-13 10:20");
        if (String.join(" ", singleArgs).contains("limit-bytes-total"))
            throw new AssertionError("unlimited data must omit limit");
        if (!VoucherLogic.isDuplicateTrap("already have user with name")
                || VoucherLogic.isDuplicateTrap("invalid value"))
            throw new AssertionError("duplicate trap");
        if (!VoucherLogic.batchOf(row.apply(new String[]{
                "comment", "MM 3000 2026-12-13 10:20"})).equals("2026-12-13"))
            throw new AssertionError("batch from comment");
        System.out.println("v3.7 create vouchers logic OK");
        // v3.8 ESC/POS printer logic
        if (EscPosLogic.dotsForPaper(58) != 384
                || EscPosLogic.dotsForPaper(80) != 576
                || EscPosLogic.clampPaper(58) != 58
                || EscPosLogic.clampPaper(99) != 58)
            throw new AssertionError("paper dots");
        int[] px = new int[384 * 200];
        java.util.Arrays.fill(px, 0xFFFFFFFF);
        px[0] = 0xFF000000;               // top-left black
        px[7] = 0xFF000000;               // bit 7 of first byte
        px[384 * 199] = 0xFF000000;       // last row
        java.util.List<byte[]> chunks =
                EscPosLogic.rasterChunks(px, 384, 200);
        if (chunks.size() != 3)
            throw new AssertionError("raster chunks " + chunks.size());
        byte[] chunk0 = chunks.get(0);
        if (chunk0[0] != 0x1D || chunk0[1] != 0x76 || chunk0[2] != 0x30 || chunk0[3] != 0
                || (chunk0[4] & 0xFF) != 48 || chunk0[5] != 0
                || (chunk0[6] & 0xFF) != EscPosLogic.CHUNK_ROWS)
            throw new AssertionError("GS v 0 header");
        if ((chunk0[8] & 0xFF) != 0x81)
            throw new AssertionError("first raster byte " + (chunk0[8] & 0xFF));
        if (chunk0.length != 8 + 48 * EscPosLogic.CHUNK_ROWS)
            throw new AssertionError("chunk length");
        byte[] lastChunk = chunks.get(2);
        int lastRows = 200 - 2 * EscPosLogic.CHUNK_ROWS;
        if ((lastChunk[6] & 0xFF) != lastRows
                || (lastChunk[8 + 48 * (lastRows - 1)] & 0xFF) != 0x80)
            throw new AssertionError("last chunk");
        if (EscPosLogic.init()[0] != 0x1B || EscPosLogic.feed(3)[2] != 3
                || EscPosLogic.cut()[0] != 0x1D)
            throw new AssertionError("escpos commands");
        System.out.println("v3.8 escpos printer logic OK");
        // v3.9 selectable voucher designs
        if (EscPosLogic.DESIGN_NAMES.length != 4
                || EscPosLogic.clampDesign(99) != 0
                || EscPosLogic.clampDesign(-1) != 0
                || EscPosLogic.clampDesign(3) != 3)
            throw new AssertionError("design clamp");
        int classicH = 0, compactH = 0, bigCodeSize = 0, classicCodeSize = 0;
        for (int d = 0; d < 4; d++) {
            java.util.List<String[]> lines = EscPosLogic.receiptLines(d,
                    "Mobile Master WiFi", "1day 3000Ks", "ABC123", null,
                    "MobileMaster");
            boolean hasCode = false;
            int sum = 0;
            for (String[] l : lines) {
                sum += Integer.parseInt(l[1]);
                if (l[0].equals("ABC123")) {
                    hasCode = true;
                    if (d == EscPosLogic.DESIGN_BIG_CODE)
                        bigCodeSize = Integer.parseInt(l[1]);
                    if (d == EscPosLogic.DESIGN_CLASSIC)
                        classicCodeSize = Integer.parseInt(l[1]);
                }
            }
            if (!hasCode) throw new AssertionError("design " + d + " code");
            if (d == EscPosLogic.DESIGN_CLASSIC) classicH = sum;
            if (d == EscPosLogic.DESIGN_COMPACT) compactH = sum;
            // separate username/password renders in every design
            java.util.List<String[]> sep = EscPosLogic.receiptLines(d,
                    "Mobile Master WiFi", "1day", "user01", "pass02",
                    "MobileMaster");
            String joined = "";
            for (String[] l : sep) joined += l[0] + "|";
            if (!joined.contains("user01") || !joined.contains("pass02"))
                throw new AssertionError("design " + d + " separate login");
        }
        if (compactH >= classicH)
            throw new AssertionError("compact must be shorter");
        if (bigCodeSize <= classicCodeSize)
            throw new AssertionError("big code must be larger");
        System.out.println("v3.9 voucher designs OK");

        // ---- v6.2 validity / 1 code = 1 device ----
        if (!ValidityLogic.MARKER.equals("MMV2 VAL=")
                || !ValidityLogic.DEVICE_MARKER.equals("MMV2 DEV=1")
                || !ValidityLogic.CHECKER_NAME.equals("mmv2-check")
                || !ValidityLogic.SCRIPT_BEGIN.equals("# MMV2-BEGIN")
                || !ValidityLogic.SCRIPT_END.equals("# MMV2-END")
                || !ValidityLogic.OLD_EXPIRY_MARK.equals("# MMV-EXPIRY"))
            throw new AssertionError("validity constants");
        // comment markers: validity vs device-only
        String valComment = ValidityLogic.voucherComment(
                3000, "2026-12-19 10:00", "1d", true);
        if (!valComment.equals("MM 3000 2026-12-19 10:00 MMV2 VAL=86400"))
            throw new AssertionError("val comment "+valComment);
        String devComment = ValidityLogic.voucherComment(
                3000, "2026-12-19 10:00", "1d", false);
        if (!devComment.equals("MM 3000 2026-12-19 10:00 MMV2 DEV=1"))
            throw new AssertionError("dev comment "+devComment);
        // validity mode but unparseable limit -> still DEV marker
        if (!ValidityLogic.voucherComment(3000, "b", "", true)
                .endsWith(" MMV2 DEV=1")
                || !ValidityLogic.voucherComment(3000, "b", "0d", true)
                .endsWith(" MMV2 DEV=1"))
            throw new AssertionError("val fallback to dev");
        if (!ValidityLogic.isMarked(valComment)
                || !ValidityLogic.isMarked(devComment)
                || ValidityLogic.isMarked("MM 3000 2026-12-13")
                || ValidityLogic.isMarked(null))
            throw new AssertionError("isMarked");
        // v6.28: VAL codes carry limit-uptime=0s, uptime-mode keeps
        // the plan limit, unparseable validity falls back to DEV+limit.
        if (!ValidityLogic.effectiveLimitUptime("1d", true).equals("0s")
                || !ValidityLogic.effectiveLimitUptime("3m", true)
                        .equals("0s")
                || !ValidityLogic.effectiveLimitUptime("1d", false)
                        .equals("1d")
                || !ValidityLogic.effectiveLimitUptime("", true).equals("")
                || !ValidityLogic.effectiveLimitUptime(null, true)
                        .equals(""))
            throw new AssertionError("effectiveLimitUptime");
        if (!ValidityLogic.isValidityMarked(valComment)
                || ValidityLogic.isValidityMarked(devComment)
                || ValidityLogic.validityFromComment(valComment) != 86400
                || ValidityLogic.validityFromComment(devComment) != 0
                || ValidityLogic.validityFromComment(null) != 0)
            throw new AssertionError("validityFromComment");
        // VAL add args: code-only, no =server=, limit-uptime=0s.
        String[] valArgs = VoucherLogic.userAddArgs(
                "6581", "6581", "500", "0s", 536870912L, valComment);
        String valJoined = String.join(" ", valArgs);
        if (!valJoined.contains("=name=6581")
                || !valJoined.contains("=password=6581")
                || !valJoined.contains("=profile=500")
                || !valJoined.contains("=limit-uptime=0s")
                || !valJoined.contains("=limit-bytes-total=536870912")
                || valJoined.contains("=server="))
            throw new AssertionError("VAL add args " + valJoined);
        // Read-back verification: correct row passes (server unset
        // or all), each mismatch is caught.
        java.util.Map<String,String> good = new java.util.HashMap<>();
        good.put("name","6581"); good.put("password","6581");
        good.put("profile","500"); good.put("limit-uptime","0s");
        good.put("limit-bytes-total","536870912");
        good.put("comment", valComment); good.put("disabled","no");
        if (VoucherLogic.verifyCreatedUser(good, "6581", "500", 0,
                536870912L, valComment) != null)
            throw new AssertionError("verify good row");
        good.put("server","all");
        if (VoucherLogic.verifyCreatedUser(good, "6581", "500", 0,
                536870912L, valComment) != null)
            throw new AssertionError("verify server=all row");
        String[][] badRows = {
            {"password","9999"}, {"profile","2000"},
            {"server","hs-hapwifi"}, {"limit-uptime","1d"},
            {"limit-bytes-total","0"}, {"comment","MM 500 x"},
            {"disabled","yes"}};
        for (String[] bad : badRows) {
            java.util.Map<String,String> r2 =
                    new java.util.HashMap<>(good);
            r2.put(bad[0], bad[1]);
            if (VoucherLogic.verifyCreatedUser(r2, "6581", "500", 0,
                    536870912L, valComment) == null)
                throw new AssertionError("verify must catch " + bad[0]);
        }
        if (VoucherLogic.verifyCreatedUser(null, "6581", "500", 0,
                0, valComment) == null)
            throw new AssertionError("verify missing row");
        System.out.println("v6.28 VAL limit-uptime + read-back verify OK");
        if (ValidityLogic.validitySeconds("3m") != 180
                || ValidityLogic.validitySeconds("2h") != 7200
                || ValidityLogic.validitySeconds("24h") != 86400
                || ValidityLogic.validitySeconds("30d") != 2592000
                || ValidityLogic.validitySeconds("1w") != 604800
                || ValidityLogic.validitySeconds("abc") != 0
                || ValidityLogic.validitySeconds(null) != 0
                || ValidityLogic.validitySeconds("0d") != 0)
            throw new AssertionError("validitySeconds");
        // EXP extraction / wall text / clock year both formats
        String expComment = valComment + " EXP=1766188800";
        if (ValidityLogic.expiryEpoch(expComment) != 1766188800L
                || ValidityLogic.expiryEpoch(valComment) != 0
                || ValidityLogic.expiryEpoch(null) != 0
                || ValidityLogic.expiryEpoch("MM 1 b EXP=abc") != 0)
            throw new AssertionError("expiryEpoch");
        // Legacy backdating: comment date Dec 13 + 30d = Jan 12 wall.
        long legacy = ValidityLogic.legacyExpiryWallEpoch(
                "MM 50 2026-12-13", 0, 30L * 86400, 23400);
        if (legacy != 1799712000L)
            throw new AssertionError("legacyExpiry comment " + legacy);
        // Meta creation ms wins over comment date; tz shift applied.
        long legacyMeta = ValidityLogic.legacyExpiryWallEpoch(
                "MM 50 2026-12-13", 1765584000000L, 86400, 23400);
        if (legacyMeta != 1765584000L + 23400 + 86400)
            throw new AssertionError("legacyExpiry meta " + legacyMeta);
        if (ValidityLogic.legacyExpiryWallEpoch("MM 50", 0, 86400, 0) != 0
                || ValidityLogic.legacyExpiryWallEpoch(
                        "MM 50 2026-12-13", 0, 0, 0) != 0)
            throw new AssertionError("legacyExpiry zero");
        if (ValidityLogic.expiryWallText(expComment).isEmpty()
                || !ValidityLogic.expiryWallText(valComment).isEmpty())
            throw new AssertionError("expiryWallText");
        if (ValidityLogic.clockYear("2026-12-19") != 2026
                || ValidityLogic.clockYear("dec/19/2026") != 2026
                || ValidityLogic.clockYear(null) != 0
                || ValidityLogic.clockYear("junk") != 0)
            throw new AssertionError("clockYear");
        if (!ValidityLogic.oldSchedulerName("ABC123").equals("mmv-ABC123"))
            throw new AssertionError("oldSchedulerName");
        // script contents: markers fence, both markers handled, MAC bind,
        // checker only removes VAL users past EXP
        String onLogin = ValidityLogic.ON_LOGIN_SCRIPT;
        if (!onLogin.startsWith(ValidityLogic.SCRIPT_BEGIN + "\n")
                || !onLogin.endsWith("\n" + ValidityLogic.SCRIPT_END)
                || !onLogin.contains(ValidityLogic.MARKER)
                || !onLogin.contains(ValidityLogic.DEVICE_MARKER)
                || !onLogin.contains("mac-address=$\"mac-address\"")
                || !onLogin.contains(" EXP=")
                || !onLogin.contains("/ip hotspot active remove")
                || !onLogin.contains("/ip hotspot cookie remove")
                || !onLogin.contains("/ip hotspot user remove"))
            throw new AssertionError("on-login script contents");
        String checker = ValidityLogic.CHECKER_SCRIPT;
        if (!checker.contains(ValidityLogic.MARKER)
                || checker.contains(ValidityLogic.DEVICE_MARKER)
                || !checker.contains("limit-uptime")
                || !checker.contains("limit-bytes-total")
                || !checker.contains("/ip hotspot active remove")
                || !checker.contains("/ip hotspot cookie remove")
                || !checker.contains("/ip hotspot user disable")
                || !checker.contains("/ip hotspot user remove"))
            throw new AssertionError("checker script contents");
        // Limit guard must add live-session counters: on RouterOS 6.49
        // the user counter stays 0 mid-session, so user-only sums let
        // a 5 GB voucher reach 7.40 GB in one session uncut.
        // v6.28: cumulative limit-uptime must not cut VAL codes.
        if (!checker.contains("[:typeof [:find $c \"MMV2 VAL=\"]] = \"nil\")"
                        + " && ($lu > 0s)"))
            throw new AssertionError("checker VAL uptime guard");
        if (!checker.contains(
                        "[/ip hotspot active find where user=$uname]")
                || !checker.contains(
                        ":set bi ($bi + [/ip hotspot active get $aid bytes-in])")
                || !checker.contains(
                        ":set bo ($bo + [/ip hotspot active get $aid bytes-out])")
                || !checker.contains(
                        ":set uu ($uu + [/ip hotspot active get $aid uptime])"))
            throw new AssertionError("checker must sum active session");
        // merge/strip preserving the owner's prior script exactly
        String prior = ":log info \"owner script\"\n:local x 1";
        String merged = ValidityLogic.mergeScript(prior);
        if (!merged.equals(prior + "\n" + onLogin))
            throw new AssertionError("merge appends after prior");
        if (!ValidityLogic.stripScript(merged).equals(prior))
            throw new AssertionError("strip restores prior exactly");
        if (!ValidityLogic.mergeScript(merged).equals(merged))
            throw new AssertionError("merge idempotent");
        if (!ValidityLogic.mergeScript("").equals(onLogin)
                || !ValidityLogic.mergeScript(null).equals(onLogin)
                || !ValidityLogic.stripScript(onLogin).equals("")
                || !ValidityLogic.stripScript(null).equals("")
                || !ValidityLogic.stripScript(prior).equals(prior))
            throw new AssertionError("merge/strip empty cases");
        // old v6.1 expiry script (prepended) removed, prior preserved
        String oldScript = "# MMV-EXPIRY\n"
                + ":local u $user\n"
                + ":local id [/ip hotspot user find where name=$u]\n"
                + ":if ([:len $id] > 0) do={\n"
                + ":local lu [/ip hotspot user get $id limit-uptime]\n"
                + ":if ([/ip hotspot user get $id uptime] = 0s) do={\n"
                + "/system scheduler add name=(\"mmv-\" . $u) interval=$lu\n"
                + "}\n}";
        if (!ValidityLogic.stripScript(oldScript + "\n" + prior).equals(prior))
            throw new AssertionError("strip old expiry keeps prior");
        if (!ValidityLogic.stripScript(oldScript).equals(""))
            throw new AssertionError("strip old expiry alone");
        String migrated = ValidityLogic.mergeScript(oldScript + "\n" + prior);
        if (migrated.contains(ValidityLogic.OLD_EXPIRY_MARK)
                || !migrated.equals(prior + "\n" + onLogin))
            throw new AssertionError("merge migrates old expiry");
        // old expiry + existing MMV2 together
        if (!ValidityLogic.stripScript(oldScript + "\n" + prior + "\n" + onLogin)
                .equals(prior))
            throw new AssertionError("strip old+mmv2 keeps prior");
        System.out.println("v6.2 validity logic OK");

        // ---- v6.2 profile name collisions ----
        if (PlanLogic.profileNameFor("A B","1d",3000)
                .equals(PlanLogic.profileNameFor("A-B","1d",3000)))
            throw new AssertionError("A B vs A-B must differ");
        if (!PlanLogic.profileNameFor("A-B","1d",3000).equals("A-B"))
            throw new AssertionError("exact safe A-B unchanged");
        String longA = PlanLogic.profileNameFor(
                "abcdefghijklmnopqrstuvwxyz0123456789AAAA","1d",3000);
        String longB = PlanLogic.profileNameFor(
                "abcdefghijklmnopqrstuvwxyz0123456789BBBB","1d",3000);
        if (longA.equals(longB) || longA.length() > 32 || longB.length() > 32
                || !PlanLogic.isSafeProfile(longA)
                || !PlanLogic.isSafeProfile(longB))
            throw new AssertionError("long names differing after 32: "
                    + longA + " / " + longB);
        String mmA = PlanLogic.profileNameFor("တရက်","1d",3000);
        String mmB = PlanLogic.profileNameFor("နှစ်ရက်","1d",3000);
        if (mmA.equals(mmB) || !mmA.startsWith("MM-Custom-")
                || !mmA.substring(mmA.length()-8).matches("[0-9a-f]{8}")
                || !PlanLogic.isSafeProfile(mmA))
            throw new AssertionError("burmese-only names "+mmA+" / "+mmB);
        if (!PlanLogic.profileNameFor("1 day","1d",3000)
                .equals(PlanLogic.profileNameFor("1 day","1d",3000)))
            throw new AssertionError("profile name stable");
        System.out.println("v6.2 profile collisions OK");

        // ---- v6.2 sales summary ----
        java.util.Set<String> soldPrinted = new java.util.HashSet<>(
                java.util.Arrays.asList("PRINTED1"));
        java.util.List<java.util.Map<String,String>> saleRows =
                java.util.Arrays.asList(
            // unsold unused unprinted stock: not counted
            row.apply(new String[]{"name","STOCK1","uptime","0s",
                    "bytes-in","0","bytes-out","0",
                    "comment","MM 3000 2026-12-19"}),
            // printed but unused: sold
            row.apply(new String[]{"name","PRINTED1","uptime","0s",
                    "bytes-in","0","bytes-out","0",
                    "comment","MM 3000 2026-12-19"}),
            // used, not printed: sold
            row.apply(new String[]{"name","USED1","uptime","1h",
                    "comment","MM 2000 2026-12-19"}),
            // same row twice: counts once
            row.apply(new String[]{"name","USED1","uptime","1h",
                    "comment","MM 2000 2026-12-19"}),
            // code name reused in a new batch: counts again
            row.apply(new String[]{"name","USED1","uptime","30m",
                    "comment","MM 2000 2026-12-20"}),
            // online right now: sold
            row.apply(new String[]{"name","ONLINE9","uptime","0s",
                    "_online","yes","comment","MM 5000 2026-12-19"}));
        long[] sales = VoucherLogic.salesSummary(saleRows, soldPrinted);
        if (sales[0] != 4 || sales[1] != 12000)
            throw new AssertionError("salesSummary "
                    + java.util.Arrays.toString(sales));
        long[] noSales = VoucherLogic.salesSummary(null, null);
        if (noSales[0] != 0 || noSales[1] != 0)
            throw new AssertionError("salesSummary null");
        long[] stockOnly = VoucherLogic.salesSummary(
                java.util.Arrays.asList(saleRows.get(0)), null);
        if (stockOnly[0] != 0 || stockOnly[1] != 0)
            throw new AssertionError("unsold stock not income");
        System.out.println("v6.2 sales summary OK");

        // ---- v6.2 duplicate trap + binding server ----
        if (!VoucherLogic.isDuplicateTrap(
                    "failure: already have user with this name")
                || VoucherLogic.isDuplicateTrap(
                    "failure: already have user profile with this name")
                || VoucherLogic.isDuplicateTrap("already exists")
                || VoucherLogic.isDuplicateTrap(null))
            throw new AssertionError("duplicate trap narrowing");
        String bindSrv = String.join(" ", VoucherLogic.bindingAddArgs(
                "aa:bb:cc:dd:ee:02", "bypassed", "hotspot1"));
        if (!bindSrv.contains("=server=hotspot1")
                || !bindSrv.contains("=type=bypassed"))
            throw new AssertionError("binding server "+bindSrv);
        if (String.join(" ", VoucherLogic.bindingAddArgs(
                "aa:bb:cc:dd:ee:02", "blocked", "all")).contains("=server=")
                || String.join(" ", VoucherLogic.bindingAddArgs(
                "aa:bb:cc:dd:ee:02", "blocked", "")).contains("=server=")
                || String.join(" ", VoucherLogic.bindingAddArgs(
                "aa:bb:cc:dd:ee:02", "blocked", null)).contains("=server="))
            throw new AssertionError("binding all/empty server omitted");
        System.out.println("v6.2 duplicate trap + binding OK");

        // ---- v6.2 EscPos null/short guards ----
        java.util.List<String[]> nullLines = EscPosLogic.receiptLines(
                0, null, null, null, null, null);
        if (nullLines.isEmpty())
            throw new AssertionError("receiptLines nulls empty");
        for (String[] l : nullLines)
            if (l[0] == null)
                throw new AssertionError("receiptLines null text");
        if (!EscPosLogic.rasterChunks(null, 384, 200).isEmpty()
                || !EscPosLogic.rasterChunks(new int[10], 384, 200).isEmpty()
                || !EscPosLogic.rasterChunks(new int[100], 0, 10).isEmpty()
                || !EscPosLogic.rasterChunks(new int[100], 10, -1).isEmpty()
                || !EscPosLogic.rasterChunks(new int[100],
                        Integer.MAX_VALUE, 10).isEmpty())
            throw new AssertionError("rasterChunks guards");
        java.util.List<byte[]> shortChunks = EscPosLogic.rasterChunks(
                new int[384 * 10], 384, 200);
        if (shortChunks.size() != 1
                || shortChunks.get(0).length != 8 + 48 * 10)
            throw new AssertionError("rasterChunks clamps to available rows");
        System.out.println("v6.2 escpos guards OK");

        // ---- v6.2 discovery verdict + client caps ----
        String apiVerdict = DiscoveryLogic.verdict(true, false, false);
        if (!apiVerdict.contains("မသေချာ")
                || apiVerdict.contains("သုံးလို့ရပြီ"))
            throw new AssertionError("api verdict unverified "+apiVerdict);
        if (DiscoveryLogic.verdict(false, true, false).contains("Router တွေ့တယ်"))
            throw new AssertionError("winbox verdict unverified");
        if (MikroTikClient.MAX_WORD_LENGTH != 4_000_000
                || MikroTikClient.MAX_ROWS != 20_000)
            throw new AssertionError("client caps");
        System.out.println("v6.2 discovery verdict OK");
        // v6.4: binary-API booleans true/false normalize to yes/no
        if (!"yes".equals(MikroTikClient.normalizeBool("disabled", "true"))
                || !"no".equals(MikroTikClient.normalizeBool("dynamic", "false"))
                || !"yes".equals(MikroTikClient.normalizeBool("active", "yes"))
                || !"true".equals(MikroTikClient.normalizeBool("name", "true")))
            throw new AssertionError("v6.4 boolean normalize");
        // v6.4: tiny positive speed never becomes 0k (unlimited)
        if (!PlanLogic.rateLimit(0.0001).equals("1k/1k")
                || !PlanLogic.rateLimit(5, 0).equals("0/5M"))
            throw new AssertionError("v6.4 rate clamp " + PlanLogic.rateLimit(0.0001));
        // v6.4: login.html fits RouterOS 6.x ~4KiB file-contents limit
        for (int t = 0; t < PortalThemes.THEMES.length; t++) {
            String login = PortalThemes.loginHtml(t, "Mobile Master",
                    "Mobile Master WiFi", null);
            int bytes = PortalThemes.utf8ByteLength(login);
            if (bytes >= 4096)
                throw new AssertionError("v6.4 login.html too big theme "
                        + t + ": " + bytes);
            if (!login.contains(PortalThemes.MARKER)
                    || !login.contains("md5.js"))
                throw new AssertionError("v6.4 login marker/md5 theme " + t);
            java.util.Map<String, String> pf = PortalThemes.files(t,
                    "Mobile Master", "Mobile Master WiFi", null);
            for (java.util.Map.Entry<String, String> e : pf.entrySet())
                if (PortalThemes.utf8ByteLength(e.getValue()) >= 4096)
                    throw new AssertionError("v6.4 portal file too big "
                            + e.getKey() + " theme " + t);
            if (!pf.getOrDefault("md5.js", "").contains("function hexMD5"))
                throw new AssertionError("v6.4 md5.js missing theme " + t);
        }
        // v6.4: html-directory-override wins over html-directory
        java.util.Map<String, String> srv = new java.util.HashMap<>();
        srv.put("name", "hotspot1"); srv.put("profile", "hsprof1");
        srv.put("disabled", "no");
        java.util.Map<String, String> prof = new java.util.HashMap<>();
        prof.put("name", "hsprof1"); prof.put("html-directory", "hotspot");
        prof.put("html-directory-override", "flash/custom");
        java.util.List<String> dirs = PortalThemes.htmlDirectories(
                java.util.Arrays.asList(srv), java.util.Arrays.asList(prof));
        if (!dirs.equals(java.util.Arrays.asList("flash/custom")))
            throw new AssertionError("v6.4 html override " + dirs);
        System.out.println("v6.4 boolean/rate/portal-size OK");
        // Production ledger: stable ids, router isolation, status totals, and tolerant restore.
        SalesLedger ledger = new SalesLedger();
        SalesLedger.Sale paid = SalesLedger.Sale.create("router-a", "SP001",
                "1GB / 1 day", "09-123456789", 1500, 1700000000000L,
                SalesLedger.PAID, "counter");
        SalesLedger.Sale unpaid = SalesLedger.Sale.create("router-a", "SP002",
                "5GB / 1 day", "", 3000, 1700000001000L,
                SalesLedger.UNPAID, "");
        SalesLedger.Sale otherRouter = SalesLedger.Sale.create("router-b", "SP001",
                "1GB / 1 day", "", 9999, 1700000002000L,
                SalesLedger.PAID, "");
        if (!paid.id.equals(SalesLedger.idFor("router-a", "SP001", 1700000000000L)))
            throw new AssertionError("ledger stable id");
        ledger.upsert(paid); ledger.upsert(unpaid); ledger.upsert(otherRouter);
        ledger.upsert(paid); // duplicate id must update, not create a second row
        if (ledger.size() != 3 || ledger.totalRevenue("router-a", false) != 1500
                || ledger.totalRevenue("router-b", false) != 9999
                || ledger.count("router-a", SalesLedger.UNPAID) != 1)
            throw new AssertionError("ledger scope/totals");
        if (ledger.voidSale(paid.id, "refund") == null
                || ledger.totalRevenue("router-a", false) != 0
                || ledger.totalRevenue("router-a", true) != 1500)
            throw new AssertionError("ledger void total");
        SalesLedger restored = SalesLedger.deserialize(ledger.serialize()
                + "\nmalformed|record\n");
        if (restored.size() != 3 || restored.find(paid.id) == null
                || !SalesLedger.VOID.equals(restored.find(paid.id).status)
                || !SalesLedger.PAID.equals(restored.find(otherRouter.id).status))
            throw new AssertionError("ledger round trip/malformed restore");
        if (!restored.toCsv().startsWith("id,router_id,code,plan,customer,price"))
            throw new AssertionError("ledger csv header");
        System.out.println("production sales ledger OK");
        // Starlink saver tiers: pace 1.0 full, 1.9/5TB at 8/31 days
        // (used .38, elapsed .258, pace 1.47) -> 50%.
        if (StarlinkLogic.factorPct(0.2, 0.25) != 100
                || StarlinkLogic.factorPct(0.38, 0.258) != 50
                || StarlinkLogic.factorPct(0.99, 0.5) != 15
                || StarlinkLogic.factorPct(0.1, 0.0) != 100)
            throw new AssertionError("starlink factor");
        if (!"2500k/2500k".equals(StarlinkLogic.scaledRate(5, 50))
                || !"256k/256k".equals(StarlinkLogic.scaledRate(1, 15)))
            throw new AssertionError("starlink scaled rate");
        String sc = StarlinkLogic.script(5000000000000L, 1797000000L,
                1799700000L, java.util.Collections.singletonList(
                        new String[]{"30-day", "5000"}));
        if (!sc.contains("mm-starlink") || !sc.contains("30-day")
                || !sc.contains("pacePm") || !sc.contains("ether1"))
            throw new AssertionError("starlink script");
        if (StarlinkLogic.totalFromComment(
                "MMSTAR total=12345 last=999 cycle=111") != 12345
                || StarlinkLogic.totalFromComment("x") != -1)
            throw new AssertionError("starlink comment");
        System.out.println("starlink saver OK");
        // v7.0: English mode must not leak Burmese on the strings
        // added/fixed in the redesign audit.
        String[] enSamples = {
            "ဘောက်ချာ စီမံခန့်ခွဲမှု",
            "⚠ ပျောက်နေတဲ့ profile ပြန်ဆောက်ပြီးပြီ: 500",
            "gateway ထဲမှာ code မတွေ့ပါ",
            "password က code နဲ့ မတူပါ",
            "code က disabled ဖြစ်နေပါတယ်",
            "နောက်ထပ် 5 ယောက် ရှိသေးပါတယ်။",
            "ပုံမှန် အရွယ်အစား၊ ရှင်းရှင်းလင်းလင်း",
            "စုစုပေါင်း ",
            "တနေ့ %.0f GB  •  %d ရက်ကျန်",
        };
        for (String sample : enSamples) {
            String en = Lang.tr(sample, true);
            for (int i = 0; i < en.length(); i++) {
                char ech = en.charAt(i);
                if (ech >= '\u1000' && ech <= '\u109F')
                    throw new AssertionError("v7 english leftover: " + en);
            }
        }
        if (!"Voucher management".equals(
                Lang.tr("ဘောက်ချာ စီမံခန့်ခွဲမှု", true)))
            throw new AssertionError("v7 lang subtitle");
        System.out.println("v7.0 english completeness OK");
        // v7.0 audit: NaN/Infinity must never become a voucher limit.
        if (PlanLogic.parseDoubleOrNull("NaN") != null
                || PlanLogic.parseDoubleOrNull("Infinity") != null
                || PlanLogic.parseIntOrNull("9999999999.0") != null
                || PlanLogic.parseDoubleOrNull("2.5") == null)
            throw new AssertionError("v7 nan guard");
        // Boolean normalization covers any boolean property, but
        // literal text keys keep their exact value.
        if (!"yes".equals(MikroTikClient.normalizeBool("some-flag", "true"))
                || !"no".equals(MikroTikClient.normalizeBool("x", "false"))
                || !"true".equals(MikroTikClient.normalizeBool("name", "true")))
            throw new AssertionError("v7 boolean normalize");
        System.out.println("v7.0 audit guards OK");
        // v7.2 resync: legacy meta (no plan) parses as unknown-plan,
        // extended meta round-trips plan data.
        java.util.Map<String, ResyncLogic.LocalCode> meta =
                ResyncLogic.parseMeta(
                        "111111\t1000\t2027-01-01 10:00\n"
                        + "222222\t2000\t2027-01-01 11:00\t500\t500\t1d"
                        + "\t0.5\t0\tunverified\n"
                        + "333333\t3000\t2027-01-01 12:00\t3000\t3000\t1d"
                        + "\t5.0\t0\tverified");
        if (meta.size() != 3 || meta.get("111111").hasPlan()
                || !meta.get("222222").hasPlan()
                || !"500".equals(meta.get("222222").profile)
                || meta.get("222222").price != 500
                || meta.get("222222").dataGb != 0.5)
            throw new AssertionError("v7.2 meta parse");
        java.util.Map<String, ResyncLogic.LocalCode> meta2 =
                ResyncLogic.parseMeta(ResyncLogic.serializeMeta(meta));
        if (!meta2.get("333333").hasPlan()
                || !"verified".equals(meta2.get("333333").state)
                || meta2.get("111111").hasPlan())
            throw new AssertionError("v7.2 meta roundtrip");
        // Missing detection: on-router excluded, printed/ledger-only
        // codes included, duplicates collapsed.
        java.util.Set<String> routerNames =
                new java.util.HashSet<>(java.util.Arrays.asList(
                        "333333", "999999"));
        java.util.Set<String> extra =
                new java.util.HashSet<>(java.util.Arrays.asList(
                        "444444", "333333", "111111"));
        java.util.List<ResyncLogic.LocalCode> missing =
                ResyncLogic.missing(meta, extra, routerNames);
        if (missing.size() != 3)
            throw new AssertionError("v7.2 missing count " + missing.size());
        // Split: stored-plan + ledger-plan known, legacy unknown.
        java.util.List<java.util.List<ResyncLogic.LocalCode>> split =
                ResyncLogic.splitByPlan(missing,
                        new java.util.HashSet<>(
                                java.util.Collections.singletonList("444444")));
        if (split.get(0).size() != 2 || split.get(1).size() != 1
                || !"111111".equals(split.get(1).get(0).code))
            throw new AssertionError("v7.2 split by plan");
        // Unknown-plan codes are never auto-resent: no plan, no send.
        if (split.get(1).get(0).hasPlan())
            throw new AssertionError("v7.2 unknown must stay unknown");
        // Present codes heal unverified state.
        if (!ResyncLogic.presentCodes(meta, routerNames)
                .contains("333333")
                || ResyncLogic.presentCodes(meta, routerNames)
                        .contains("222222"))
            throw new AssertionError("v7.2 present codes");
        // Resync button strings translate fully.
        String enResync = Lang.tr(
                "🔄  Gateway မှာ မရှိတဲ့ code တွေ ပြန်ပို့မယ်", true);
        for (int i = 0; i < enResync.length(); i++) {
            char ech = enResync.charAt(i);
            if (ech >= '\u1000' && ech <= '\u109F')
                throw new AssertionError("v7.2 english leftover: "
                        + enResync);
        }
        System.out.println("v7.2 resync OK");
        // v7.3 clear resync screen strings translate fully.
        String[] en73 = {
            "🔄  Router မှာ မရှိတဲ့ code စစ်မယ်",
            "Router မှာ မရှိတဲ့ code မရှိပါ ✅",
            "မရှိတဲ့ code — 3 ခု",
            "ဒီ code တွေ Router ထဲမှာ မရှိလို့ customer ထည့်လို့ မရတာပါ။",
            "အားလုံးကို ဒီပလန်", "ပလန် ရွေးပါ", "ပလန် ရွေးပေးပါ",
            "အဆင်သင့်ပါ — ပို့လို့ ရပါပြီ", "အားလုံး ပို့မယ်",
            "အောင်မြင် 3 ခု ✅\nမအောင် 0 ခု", "ပို့ပြီးပါပြီ",
            "%.0f%% သုံးပြီး  •  %.0f GB/နေ့  •  %d ရက်ကျန်",
        };
        for (String sample : en73) {
            String en = Lang.tr(sample, true);
            for (int i = 0; i < en.length(); i++) {
                char ech = en.charAt(i);
                if (ech >= '\u1000' && ech <= '\u109F')
                    throw new AssertionError("v7.3 english leftover: " + en);
            }
        }
        System.out.println("v7.3 clear resync OK");
        // v7.4: old codes hidden by default, search finds old,
        // send is selected-only (1700+ list explosion fix).
        long now = 1_800_000_000_000L;
        long day = 24L * 60 * 60 * 1000;
        java.util.List<ResyncLogic.LocalCode> manyOld =
                new java.util.ArrayList<>();
        for (int i = 0; i < 1700; i++) {
            ResyncLogic.LocalCode oc = new ResyncLogic.LocalCode();
            oc.code = "old" + i;
            oc.createdMs = now - 90 * day - i;
            oc.state = ResyncLogic.VERIFIED;
            manyOld.add(oc);
        }
        ResyncLogic.LocalCode recent1 = new ResyncLogic.LocalCode();
        recent1.code = "111111";
        recent1.createdMs = now - day;
        recent1.state = ResyncLogic.VERIFIED;
        manyOld.add(recent1);
        ResyncLogic.LocalCode unverified = new ResyncLogic.LocalCode();
        unverified.code = "222222";
        unverified.createdMs = now - 30 * day;
        unverified.state = ResyncLogic.UNVERIFIED;
        manyOld.add(unverified);
        ResyncLogic.LocalCode noDate = new ResyncLogic.LocalCode();
        noDate.code = "333333";
        manyOld.add(noDate);
        java.util.List<java.util.List<ResyncLogic.LocalCode>> parts =
                ResyncLogic.partitionRecent(manyOld, now);
        if (parts.get(0).size() != 2 || parts.get(1).size() != 1701)
            throw new AssertionError("v7.4 partition recent="
                    + parts.get(0).size() + " old=" + parts.get(1).size());
        // Newest first in recent list.
        if (!"111111".equals(parts.get(0).get(0).code))
            throw new AssertionError("v7.4 newest first");
        // Search finds an old code exactly; empty query finds none.
        java.util.List<ResyncLogic.LocalCode> found =
                ResyncLogic.search(manyOld, "old42");
        if (found.isEmpty() || !"old42".equals(found.get(0).code))
            throw new AssertionError("v7.4 search old code");
        if (!ResyncLogic.search(manyOld, "  ").isEmpty()
                || !ResyncLogic.search(manyOld, "zzzz").isEmpty())
            throw new AssertionError("v7.4 search empty/none");
        // Selected-only: unticked codes are never sent.
        java.util.List<ResyncLogic.LocalCode> sel =
                ResyncLogic.selectedOnly(manyOld,
                        new java.util.HashSet<>(java.util.Arrays.asList(
                                "111111", "old42")));
        if (sel.size() != 2)
            throw new AssertionError("v7.4 selected only " + sel.size());
        if (!ResyncLogic.selectedOnly(manyOld,
                new java.util.HashSet<>()).isEmpty())
            throw new AssertionError("v7.4 selected none");
        // v7.4 strings translate fully.
        String[] en74 = {
            "code တစ်ခု ရှာပြီး ပို့မယ်", "code ရိုက်ထည့်ပါ", "ရှာမယ်",
            "မကြာသေးတဲ့ code — 2 ခု",
            "၇ ရက်အတွင်း ထုတ်ထားတာတွေပဲ ပြထားပါတယ်။\ncode အဟောင်း 1701 ခု ရှိပါတယ် — မပို့ပါ။",
            "ထုတ်ချိန် — 2027-01-01", "ထုတ်ချိန် မသိပါ (code အဟောင်း)",
            "ရွေးထားတာ ပို့မယ် (2 ခု)",
            "ပို့ချင်တဲ့ code ကို အမှန်ခြစ်ပေးပါ",
            "ဒီ code Router ထဲမှာ ရှိပြီးသားပါ ✅ ပို့စရာ မလိုပါ။",
            "ရှာတွေ့တဲ့ code — 1 ခု",
            "ပလန် ရွေးပြီး အမှန်ခြစ်ထားရင် ပို့လို့ ရပါပြီ။",
            "ရွေးထားတဲ့ code 2 ခုကို Router ထဲ ပို့ပါမယ်။\n",
            "ပို့မှာ သေချာလား", "ပို့မယ်",
        };
        for (String sample : en74) {
            String en = Lang.tr(sample, true);
            for (int i = 0; i < en.length(); i++) {
                char ech = en.charAt(i);
                if (ech >= '\u1000' && ech <= '\u109F')
                    throw new AssertionError("v7.4 english leftover: " + en);
            }
        }
        System.out.println("v7.4 resync recent/search/selected OK");
        // v7.5: local-record hints only, never usage. A missing
        // code has no usage record, so hints say printed/ledger/
        // batch/unverified — and nothing when no record exists.
        ResyncLogic.LocalCode hinted = new ResyncLogic.LocalCode();
        hinted.code = "444444";
        hinted.createdMs = now - day;
        hinted.batch = "2026-12-31";
        hinted.state = ResyncLogic.UNVERIFIED;
        int hf = ResyncLogic.hintFlags(hinted, true, false);
        if ((hf & ResyncLogic.HINT_PRINTED) == 0
                || (hf & ResyncLogic.HINT_LEDGER) != 0
                || (hf & ResyncLogic.HINT_BATCH) == 0
                || (hf & ResyncLogic.HINT_UNVERIFIED) == 0
                || (hf & ResyncLogic.HINT_RECORD) == 0)
            throw new AssertionError("v7.5 hint flags " + hf);
        ResyncLogic.LocalCode sold = new ResyncLogic.LocalCode();
        sold.code = "555555";
        int sf = ResyncLogic.hintFlags(sold, false, true);
        if ((sf & ResyncLogic.HINT_LEDGER) == 0
                || (sf & ResyncLogic.HINT_PRINTED) != 0)
            throw new AssertionError("v7.5 ledger hint " + sf);
        // Searched code with no local record at all: no hints.
        ResyncLogic.LocalCode bare = new ResyncLogic.LocalCode();
        bare.code = "666666";
        if (ResyncLogic.hintFlags(bare, false, false) != 0)
            throw new AssertionError("v7.5 bare code hints");
        if (ResyncLogic.hintFlags(null, true, true) != 0)
            throw new AssertionError("v7.5 null hints");
        // v7.5 strings translate fully.
        String[] en75 = {
            "⚠️ သုံးပြီး/မသုံးပြီး မသိနိုင်ပါ — လက်ထဲမှာ မရောင်းရသေးတဲ့ code ပဲ ရွေးပို့ပါ။",
            "customer ပြန်လာပြတဲ့ code ကိုလည်း ပို့လို့ ရပါတယ်။",
            "code ရွေးပေးပါ", "မှတ်တမ်း မရှိပါ",
            "ဖုန်းထဲက မှတ်တမ်း — ပုံနှိပ်ပြီး • ရောင်းမှတ်တမ်း မရှိပါ • Batch — 2026-12-31",
            "ဖုန်းထဲက မှတ်တမ်း — ပုံနှိပ် မှတ်တမ်း မရှိပါ • ရောင်းမှတ်တမ်း ရှိပါတယ်",
            "Router ကို ရောက်မရောက် မသေချာသေးပါ",
        };
        for (String sample : en75) {
            String en = Lang.tr(sample, true);
            for (int i = 0; i < en.length(); i++) {
                char ech = en.charAt(i);
                if (ech >= '\u1000' && ech <= '\u109F')
                    throw new AssertionError(
                            "v7.5 english leftover: " + en);
            }
        }
        // v7.5 share list: full CSV for the gateway checker.
        java.util.Map<String, String> planByCode =
                new java.util.HashMap<>();
        planByCode.put("444444", "2000");
        String csv = ResyncLogic.exportCsv(
                java.util.Arrays.asList(hinted, bare), planByCode,
                new java.util.HashSet<>(
                        java.util.Arrays.asList("444444")),
                new java.util.HashSet<>());
        String[] csvLines = csv.split("\n");
        if (csvLines.length != 3
                || !"code,plan,created_date,printed,sale_record,batch"
                        .equals(csvLines[0])
                || !csvLines[1].startsWith("444444,2000,")
                || !csvLines[1].endsWith(",yes,no,2026-12-31")
                || !"666666,unknown,,no,no,".equals(csvLines[2]))
            throw new AssertionError("v7.5 export csv:\n" + csv);
        String[] enShare = {
            "📤 စာရင်း ပို့မယ်",
            "ဒီစာရင်းထဲမှာ သုံးလို့ရတဲ့ code အစစ်တွေ ပါပါတယ်။\nManus ကိုပဲ ပို့ပါ။ တခြားသူကို မပို့ပါနဲ့။",
            "Router မှာ မရှိတဲ့ code စာရင်း",
        };
        for (String sample : enShare) {
            String en = Lang.tr(sample, true);
            for (int i = 0; i < en.length(); i++) {
                char ech = en.charAt(i);
                if (ech >= '\u1000' && ech <= '\u109F')
                    throw new AssertionError(
                            "v7.5 share english leftover: " + en);
            }
        }
        System.out.println("v7.5 resync hints/warning/share OK");
        // v7.6 chunking: every part under the chat limit.
        StringBuilder big = new StringBuilder(
                "code,plan,created_date,printed,sale_record,batch");
        for (int i = 0; i < 407; i++)
            big.append("\n").append(100000 + i)
               .append(",2000,2026-12-31,yes,yes,2026-12-31");
        java.util.List<String> csvParts =
                ResyncLogic.chunkText(big.toString(), 2500);
        if (csvParts.size() < 5)
            throw new AssertionError("v7.6 chunk count " + csvParts.size());
        int chunkedRows = 0;
        for (int i = 0; i < csvParts.size(); i++) {
            String part = csvParts.get(i);
            if (part.length() >= 2500)
                throw new AssertionError("v7.6 part too long "
                        + part.length());
            if (!part.startsWith("\u1021\u1015\u102d\u102f"
                    + "\u1004\u103a\u1038 " + (i + 1) + "/"
                    + csvParts.size() + "\ncode,plan,"))
                throw new AssertionError("v7.6 part header: "
                        + part.substring(0, 40));
            chunkedRows += part.split("\n").length - 2;
        }
        if (chunkedRows != 407)
            throw new AssertionError("v7.6 chunked rows " + chunkedRows);
        if (!ResyncLogic.chunkText("", 2500).isEmpty()
                || ResyncLogic.chunkText("a,b\n1,2", 2500).size() != 1)
            throw new AssertionError("v7.6 chunk edge");
        String[] en76 = {
            "အပိုင်းလိုက် ပို့မယ်", " — file တွဲထားပါတယ်", "အပိုင်း",
            "ဒီအပိုင်းကို ပို့ပြီးရင် နောက်အပိုင်း ပေါ်လာပါမယ်။",
            "ဒီအပိုင်း ပို့မယ်",
        };
        for (String sample : en76) {
            String en = Lang.tr(sample, true);
            for (int i = 0; i < en.length(); i++) {
                char ech = en.charAt(i);
                if (ech >= '\u1000' && ech <= '\u109F')
                    throw new AssertionError(
                            "v7.6 english leftover: " + en);
            }
        }
        System.out.println("v7.6 csv chunking OK (" + csvParts.size()
                + " parts)");
        // v7.7 sale filter: unsold = no sale-ledger record.
        java.util.List<ResyncLogic.LocalCode> saleItems =
                java.util.Arrays.asList(hinted, sold, bare);
        java.util.Set<String> ledger77 =
                new java.util.HashSet<>(java.util.Arrays.asList("555555"));
        if (ResyncLogic.filterBySale(saleItems, ledger77,
                    ResyncLogic.SALE_ALL).size() != 3
                || ResyncLogic.filterBySale(saleItems, ledger77,
                    ResyncLogic.SALE_UNSOLD).size() != 2
                || ResyncLogic.filterBySale(saleItems, ledger77,
                    ResyncLogic.SALE_SOLD).size() != 1
                || ResyncLogic.filterBySale(saleItems, null,
                    ResyncLogic.SALE_UNSOLD).size() != 3
                || !ResyncLogic.filterBySale(null, ledger77,
                    ResyncLogic.SALE_UNSOLD).isEmpty())
            throw new AssertionError("v7.7 sale filter");
        String[] en77 = {
            "အားလုံး", "မရောင်းရသေး", "ရောင်းပြီး",
            "ဖုန်းထဲက ရောင်းမှတ်တမ်းအရပဲ ခွဲထားတာပါ — မရောင်းရသေးတာ အတိအကျ မဟုတ်ပါ။",
            "ဒီအဖွဲ့ အားလုံး ရွေးမယ်", "ရွေးထားတာ ဖြုတ်မယ်",
            "⚠️ သုံးပြီး/မသုံးပြီး မသိနိုင်ပါ — လက်ထဲမှာ မရောင်းရသေးတဲ့ code ပဲ ရွေးပို့ပါ။ မှတ်တမ်း မှားရင် သုံးပြီးသား code အလကား ပြန်ရသွားနိုင်ပါတယ်။",
        };
        for (String sample : en77) {
            String en = Lang.tr(sample, true);
            for (int i = 0; i < en.length(); i++) {
                char ech = en.charAt(i);
                if (ech >= '\u1000' && ech <= '\u109F')
                    throw new AssertionError(
                            "v7.7 english leftover: " + en);
            }
        }
        System.out.println("v7.7 unsold filter OK");
        // v7.8 multi-card entry: parse + match.
        java.util.List<String> typed78 = ResyncLogic.parseCardCodes(
                "111111, 222222\n\u1043\u1043\u1043\u1043\u1043\u1043"
                        + " 111111;abc123\t999999");
        if (!typed78.equals(java.util.Arrays.asList(
                "111111", "222222", "333333", "abc123", "999999")))
            throw new AssertionError("v7.8 parse " + typed78);
        if (!ResyncLogic.parseCardCodes("").isEmpty()
                || !ResyncLogic.parseCardCodes(null).isEmpty()
                || !ResyncLogic.parseCardCodes(" , ;\n").isEmpty())
            throw new AssertionError("v7.8 parse empty");
        ResyncLogic.LocalCode cardA = new ResyncLogic.LocalCode();
        cardA.code = "111111"; cardA.profile = "2000";
        cardA.limit = "2d";
        ResyncLogic.LocalCode cardB = new ResyncLogic.LocalCode();
        cardB.code = "ABC123";
        ResyncLogic.CardMatch match78 = ResyncLogic.matchCardCodes(
                typed78, java.util.Arrays.asList(cardA, cardB),
                new java.util.HashSet<>(
                        java.util.Arrays.asList("222222")));
        if (match78.found.size() != 2
                || !"111111".equals(match78.found.get(0).code)
                || !"ABC123".equals(match78.found.get(1).code)
                || !match78.onRouter.equals(
                        java.util.Arrays.asList("222222"))
                || !match78.notFound.equals(
                        java.util.Arrays.asList("333333", "999999")))
            throw new AssertionError("v7.8 match");
        String[] en78 = {
            "card က code တွေ ထည့်မယ်",
            "လက်ထဲက မရောင်းရသေး card ပေါ်က code တွေကို တစ်ကြောင်းတစ်ခု ရိုက်ထည့်ပါ။",
            "code တွေ ရိုက်ထည့်ပါ", "စစ်မယ်",
            "card က code တွေ အရင် ရိုက်ထည့်ပါ။",
            "card code တွေ့တာ — ",
            "တွေ့တဲ့ code တွေ အမှန်ခြစ်ထားပြီးသားပါ — ပလန် စစ်ပြီး ပို့လို့ ရပါပြီ။",
            "Router မှာ ရှိပြီးသား — ", "မတွေ့တဲ့ code — ",
            "မတွေ့တဲ့ code ကို မပို့ပါ — ရိုက်တာ မှန်မမှန် ပြန်စစ်ပါ။",
        };
        for (String sample : en78) {
            String en = Lang.tr(sample, true);
            for (int i = 0; i < en.length(); i++) {
                char ech = en.charAt(i);
                if (ech >= '\u1000' && ech <= '\u109F')
                    throw new AssertionError(
                            "v7.8 english leftover: " + en);
            }
        }
        System.out.println("v7.8 card codes OK");
        System.out.println("UNIT TESTS PASS");
    }
}
