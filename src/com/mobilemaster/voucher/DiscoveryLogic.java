package com.mobilemaster.voucher;
import java.util.*;
/** Pure, testable discovery ordering + error classification. */
public final class DiscoveryLogic {
    private DiscoveryLogic() {}

    /** Strip brackets / zone / spaces: "[10.10.10.250]" -> "10.10.10.250". */
    public static String cleanIp(String v) {
        if (v == null) return "";
        v = v.trim().replace("[", "").replace("]", "").trim();
        int zone = v.indexOf('%');
        if (zone > 0) v = v.substring(0, zone);
        int slash = v.indexOf('/');
        if (slash > 0) v = v.substring(0, slash);
        return v.trim();
    }
    public static boolean isIpv4(String v) {
        v = cleanIp(v);
        if (!v.matches("\\d{1,3}(\\.\\d{1,3}){3}")) return false;
        for (String p : v.split("\\.")) {
            int n = Integer.parseInt(p);
            if (n < 0 || n > 255) return false;
        }
        return !"0.0.0.0".equals(v);
    }
    public static String subnetBase(String ip) {
        ip = cleanIp(ip);
        int d = ip.lastIndexOf('.');
        return (isIpv4(ip) && d > 0) ? ip.substring(0, d + 1) : "";
    }
    /** Legacy default must not override the real gateway.
     *  192.168.88.1 is the real main-LAN IP (WinBox photo 2026-12-13),
     *  so it is NOT stale. 192.168.100.1 is not on that router. */
    public static boolean isStaleDefaultIp(String ip) {
        ip = cleanIp(ip);
        return ip.isEmpty() || "192.168.100.1".equals(ip);
    }
    public static final String HOTSPOT_GATEWAY = "10.10.10.1";
    public static final String MAIN_LAN_IP = "192.168.88.1";

    /** Exact Burmese steps when API times out on the hotspot network.
     *  Photo 2026-12-13: api 8728 enabled, hotspot-bridge 10.10.10.1/24,
     *  main LAN bridge 192.168.88.1, RouterOS 6.49.24. An unauthenticated
     *  hotspot client is blocked from management/API until bypassed. */
    public static String hotspotGuidance(String phoneIp) {
        String ip = isIpv4(phoneIp) ? cleanIp(phoneIp) : "10.10.10.250";
        return "API service က Router မှာ ဖွင့်ထားပြီးသား ဖြစ်နိုင်ပါတယ် — ဖုန်းက Hotspot network (10.10.10.x) မှာ login/bypass မလုပ်ရသေးလို့ Router က ပိတ်ထားတာ ဖြစ်နိုင်ပါတယ်။\n"
            + "နည်း ၁ (Hotspot WiFi မှာပဲ ဆက်သုံးမယ်): WinBox > IP > Hotspot > Hosts မှာ ဖုန်း IP " + ip + " ကို ရှာပြီး Make Binding နှိပ်ပါ။ ပြီးရင် IP > Hotspot > IP Bindings မှာ အဲဒီ binding ရဲ့ Type ကို bypassed လို့ ထားပါ။ App Router IP ကို 10.10.10.1 ထည့်ပါ။\n"
            + "နည်း ၂ (အဓိက WiFi): 192.168.88.x IP ရတဲ့ ဆိုင် အဓိက WiFi ကို ချိတ်ပြီး App Router IP ကို 192.168.88.1 ထည့်ပါ။\n"
            + "နှစ်နည်းလုံး: mobile data ပိတ်ပါ၊ App ထဲမှာ Router admin Password ထည့်ပါ၊ ပြီးမှ Router ချိတ်စမ်းပါ။";
    }

    /**
     * Probe order: the saved router IP first (it is the address the
     * owner configured / last used successfully), then the real
     * gateway, then known defaults. A host that merely answers on a
     * port is not confirmed as the MikroTik — callers must not
     * auto-select or auto-login to an unverified candidate.
     */
    public static List<String> candidates(String gateway, String savedIp, List<String> phoneIps) {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        add(out, savedIp);         // saved/configured router IP first
        add(out, gateway);         // then the real gateway (e.g. 10.10.10.1)
        if (phoneIps != null) for (String ip : phoneIps) {
            String b = subnetBase(ip);
            if (!b.isEmpty()) add(out, b + "1"); // phone's actual subnet .1
        }
        add(out, HOTSPOT_GATEWAY); // hotspot-bridge (WinBox photo 2026-12-13)
        add(out, MAIN_LAN_IP);     // main LAN bridge (WinBox photo)
        add(out, "192.168.100.1"); // legacy only — not on current router
        add(out, "192.168.1.1"); add(out, "192.168.0.1");
        add(out, "10.5.50.1"); add(out, "10.0.0.1");
        if (phoneIps != null) for (String ip : phoneIps) out.remove(cleanIp(ip));
        return new ArrayList<>(out);
    }

    /**
     * Every host in the phone's /24, gateway first, then .1, then the rest.
     * e.g. phone 10.10.10.250, gateway 10.10.10.1 -> 10.10.10.1, .2 ... .254
     * (phone's own address excluded).
     */
    public static List<String> subnetHosts(String phoneIp, String gateway) {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        String base = subnetBase(phoneIp);
        if (base.isEmpty()) return new ArrayList<>();
        String gw = cleanIp(gateway);
        if (isIpv4(gw) && gw.startsWith(base)) out.add(gw);
        out.add(base + "1");
        for (int i = 1; i <= 254; i++) out.add(base + i);
        out.remove(cleanIp(phoneIp));
        return new ArrayList<>(out);
    }
    /** Subnets to scan, de-duplicated, phone subnet(s) only. */
    public static List<String> subnetBases(List<String> phoneIps) {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        if (phoneIps != null) for (String ip : phoneIps) {
            String b = subnetBase(ip);
            if (!b.isEmpty()) out.add(b);
        }
        return new ArrayList<>(out);
    }

    private static void add(Set<String> s, String v) {
        v = cleanIp(v);
        if (isIpv4(v)) s.add(v);
    }
    /** kind: open/refused/timeout/unreachable/other */
    public static String classify(String kind) {
        if ("open".equals(kind)) return "ဖွင့်ထား ✓";
        if ("refused".equals(kind)) return "ပိတ်ထား (refused) — host တွေ့တယ်၊ port ပိတ်ထားတယ်";
        if ("timeout".equals(kind)) return "အဖြေမရ (timeout) — IP/WiFi မှားနိုင်၊ Hotspot login မဝင်ရသေးနိုင်၊ firewall ပိတ်နိုင်";
        if ("unreachable".equals(kind)) return "ရောက်အောင် သွားမရပါ (unreachable) — WiFi/network မတူတာ ဖြစ်နိုင်တယ်";
        return "အမှား (" + kind + ")";
    }
    public static boolean isMikroTikLikely(boolean api, boolean winbox, boolean web) {
        return api || winbox; // web/80 alone may be ISP router - never auto-select
    }
    public static String verdict(boolean api, boolean winbox, boolean web) {
        // An open port alone never confirms this host is the owner's
        // MikroTik (any device can listen on 8728/8291), so the text
        // must not present an unverified host as the confirmed router.
        if (api) return "API port ပွင့်နေတယ် — MikroTik ဟုတ်/မဟုတ် မသေချာ၊ login စမ်းကြည့်မှ သေချာမယ်။ အလိုအလျောက် မရွေးထားပါ";
        if (winbox) return "WinBox port ပွင့်နေတယ် — MikroTik ဖြစ်နိုင်တယ်၊ API ပိတ်ထားတယ် — browser မှာ http://IP ဝင်ပြီး IP > Services > api Enable လုပ်ပါ";
        if (web) return "Web ပွင့်တယ် — MikroTik ဟုတ်/မဟုတ် မသေချာ (ISP router / hotspot portal ဖြစ်နိုင်)၊ browser မှာ http://IP ဝင်ကြည့်ပြီး WebFig login ပေါ်မှ IP > Services > api Enable လုပ်ပါ။ Hotspot voucher login ပေါ်ရင် အရင် login ဝင်ပါ။ အလိုအလျောက် မရွေးထားပါ";
        return "မတွေ့ပါ";
    }
}
