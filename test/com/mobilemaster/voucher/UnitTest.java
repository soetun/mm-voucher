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
        java.util.List<String> c=DiscoveryLogic.candidates("10.10.10.1","192.168.88.1",java.util.Arrays.asList("10.10.10.250"));
        if(!c.get(0).equals("10.10.10.1")||!c.get(1).equals("192.168.88.1")) throw new AssertionError("candidates "+c);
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
        if(!c3.get(0).equals("10.10.10.1")) throw new AssertionError("gateway first "+c3);
        if(!c3.get(1).equals("192.168.88.1")) throw new AssertionError("main LAN second "+c3);
        if(c3.contains("10.10.10.250")) throw new AssertionError("own ip "+c3);
        java.util.List<String> hosts=DiscoveryLogic.subnetHosts("[10.10.10.250]","10.10.10.1");
        if(hosts.size()!=253) throw new AssertionError("subnet size "+hosts.size());
        if(!hosts.get(0).equals("10.10.10.1")) throw new AssertionError("subnet gateway first "+hosts.get(0));
        if(!hosts.contains("10.10.10.254")||hosts.contains("10.10.10.250")||hosts.contains("10.10.10.0")||hosts.contains("10.10.10.255"))
            throw new AssertionError("subnet range "+hosts);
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
        // profile naming: spaces do not collide, Burmese falls back safely
        if (!PlanLogic.profileNameFor("1 day","1d",3000).equals("1-day"))
            throw new AssertionError("space profile "+PlanLogic.profileNameFor("1 day","1d",3000));
        if (!PlanLogic.profileNameFor("1day","1d",3000).equals("1day"))
            throw new AssertionError("plain profile");
        String mm = PlanLogic.profileNameFor("တရက် အထူး","1d",3000);
        if (!mm.startsWith("MM-Custom-1d-3000-") || !PlanLogic.isSafeProfile(mm))
            throw new AssertionError("burmese profile fallback "+mm);
        if (!PlanLogic.profileNameFor("  7days!! ","7d",5000).equals("7days"))
            throw new AssertionError("sanitize profile");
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
                "=mac-cookie-timeout=3d","=comment=MobileMaster price 5000 Ks"})
            if (!addArgs.contains(need)) throw new AssertionError("add args missing "+need);
        for (String bad : new String[]{"limit-bytes","limit-uptime","=price="})
            if (addArgs.contains(bad)) throw new AssertionError("add args must not contain "+bad);
        String setArgs = String.join(" ", PlanLogic.profileSetArgs("*3","2500k/2500k",2000));
        if (!setArgs.contains("=.id=*3") || !setArgs.contains("=rate-limit=2500k/2500k"))
            throw new AssertionError("set args "+setArgs);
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
                "=mac-cookie-timeout=3d"})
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
            if (f.size() != 5) throw new AssertionError("theme files "+f.keySet());
            String login = f.get("login.html");
            logins.add(login);
            for (String need : new String[]{"$(link-login-only)", "$(link-orig)",
                    "$(chap-id)", "$(chap-challenge)", "$(if error)", "$(error)",
                    "hexMD5", "function hexMD5", "Mobile", "Master", "မိုဘိုင်း မာစတာ",
                    "Internet သုံးမယ်",
                    "ဖုန်းရောင်း", "ငွေလွှဲ/ငွေထုတ်"})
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
                    "placeholder=\"Password\"", "md5.js",
                    "Please log in to use the internet"})
                if (login.contains(bad))
                    throw new AssertionError("theme "+i+" must not contain "+bad);
            for (String need : new String[]{"ဘောက်ချာ Code ထည့်ပါ",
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
        if (!PortalThemes.normalizeDir("").equals("hotspot")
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
                    "ချိတ်ဆက်ပြီး", "သုံးထားချိန်", "$(uptime)",
                    "$(if session-time-left)", "ကျန်ချိန်", "$(session-time-left)",
                    "Download သုံးထားတာ", "$(bytes-out-nice)",
                    "Upload သုံးထားတာ", "$(bytes-in-nice)",
                    "$(if remain-bytes-total)", "ကျန် Data",
                    "$(remain-bytes-total)", "$(if ip)", "$(ip)",
                    "$(if mac)", "$(mac)", "$(link-logout)", "$(link-orig)",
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
        int[] vc = VoucherLogic.counts(vrows, printedSet, onlineSet);
        if (vc[VoucherLogic.UNUSED] != 1 || vc[VoucherLogic.PRINTED] != 1
                || vc[VoucherLogic.IN_USE] != 1 || vc[VoucherLogic.ONLINE] != 1
                || vc[VoucherLogic.EXPIRED] != 4)
            throw new AssertionError("voucher counts "+java.util.Arrays.toString(vc));
        if (VoucherLogic.filter(vrows, VoucherLogic.ALL, null, null, "",
                printedSet, onlineSet).size() != 8)
            throw new AssertionError("filter all");
        if (VoucherLogic.filter(vrows, VoucherLogic.UNUSED, "1day", null, "",
                printedSet, onlineSet).size() != 1)
            throw new AssertionError("filter unused+plan");
        if (VoucherLogic.filter(vrows, VoucherLogic.ALL, null, "2026-12-13", "",
                printedSet, onlineSet).size() != 1)
            throw new AssertionError("filter batch from comment");
        if (VoucherLogic.filter(vrows, VoucherLogic.ALL, null, null, "online1",
                printedSet, onlineSet).size() != 1)
            throw new AssertionError("filter search code");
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
                || !c0.name.equals("TestPhone") || c0.bytes != 3000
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
        System.out.println("UNIT TESTS PASS");
    }
}
