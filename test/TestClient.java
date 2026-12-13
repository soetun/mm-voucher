import com.mobilemaster.voucher.MikroTikClient;
import com.mobilemaster.voucher.PlanLogic;
import com.mobilemaster.voucher.PortalThemes;
public class TestClient {
    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(args[0]);
        MikroTikClient c = new MikroTikClient();
        c.connect("::1", port, "admin", "secret123");
        MikroTikClient.Reply r = c.command("/system/identity/print");
        System.out.println("identity=" + r.rows.get(0).get("name"));
        MikroTikClient.Reply r2 = c.command("/ip/hotspot/user/add", "=name=ABC234", "=password=ABC234", "=profile=MM-1Day");
        System.out.println("add ok, doneAttrs=" + r2.doneAttrs);
        try {
            c.command("/ip/hotspot/user/add", "=name=ABC234");
            System.out.println("ERROR: trap not thrown");
            System.exit(1);
        } catch (MikroTikClient.MikroTikException e) {
            System.out.println("trap caught: " + e.getMessage());
        }
        // v2.2 plan profile flow (mock RouterOS 6.49)
        MikroTikClient.Reply none = c.command(
            "/ip/hotspot/user/profile/print", "?name=7days");
        if (!none.rows.isEmpty()) throw new AssertionError("7days should not exist yet");
        c.command(PlanLogic.profileAddArgs("7days", PlanLogic.rateLimit(5), 5000));
        MikroTikClient.Reply rows = c.command(
            "/ip/hotspot/user/profile/print", "?name=7days");
        if (rows.rows.size() != 1) throw new AssertionError("profile print "+rows.rows);
        String pid = rows.rows.get(0).get(".id");
        if (!"5M/5M".equals(rows.rows.get(0).get("rate-limit")))
            throw new AssertionError("rate-limit stored "+rows.rows.get(0));
        System.out.println("plan add/print OK id=" + pid);
        try {
            c.command(PlanLogic.profileAddArgs("7days", "5M/5M", 5000));
            throw new AssertionError("duplicate profile not trapped");
        } catch (MikroTikClient.MikroTikException e) {
            System.out.println("duplicate trap OK: " + e.getMessage());
            if (!PlanLogic.translateTrap(e.getMessage()).contains("ရှိပြီးသား"))
                throw new AssertionError("duplicate translation");
        }
        c.command(PlanLogic.profileSetArgs(pid, PlanLogic.rateLimit(2.5), 6000));
        rows = c.command("/ip/hotspot/user/profile/print", "?name=7days");
        if (!"2500k/2500k".equals(rows.rows.get(0).get("rate-limit")))
            throw new AssertionError("profile set rate "+rows.rows.get(0));
        System.out.println("plan edit OK");
        // voucher on the new plan, then profile delete must trap (in use)
        c.command("/ip/hotspot/user/add", "=name=PLAN01", "=password=PLAN01",
            "=profile=7days", "=limit-uptime=7d",
            "=limit-bytes-total=" + PlanLogic.gbToBytes(5));
        try {
            c.command("/ip/hotspot/user/profile/remove", "=.id=" + pid);
            throw new AssertionError("in-use profile remove not trapped");
        } catch (MikroTikClient.MikroTikException e) {
            System.out.println("in-use trap OK: " + e.getMessage());
        }
        // a second, unused plan can be deleted
        c.command(PlanLogic.profileAddArgs("temp1", "5M/5M", 1000));
        rows = c.command("/ip/hotspot/user/profile/print", "?name=temp1");
        c.command("/ip/hotspot/user/profile/remove",
            "=.id=" + rows.rows.get(0).get(".id"));
        rows = c.command("/ip/hotspot/user/profile/print", "?name=temp1");
        if (!rows.rows.isEmpty()) throw new AssertionError("temp1 not removed");
        System.out.println("plan delete OK");
        // v3.2 single voucher delete, then in-use plan can be deleted
        MikroTikClient.Reply urows = c.command(
            "/ip/hotspot/user/print", "?name=PLAN01");
        if (urows.rows.size() != 1) throw new AssertionError("PLAN01 print "+urows.rows);
        c.command("/ip/hotspot/user/remove", "=.id=" + urows.rows.get(0).get(".id"));
        urows = c.command("/ip/hotspot/user/print", "?name=PLAN01");
        if (!urows.rows.isEmpty()) throw new AssertionError("PLAN01 not removed");
        System.out.println("voucher delete OK");
        c.command("/ip/hotspot/user/profile/remove", "=.id=" + pid);
        rows = c.command("/ip/hotspot/user/profile/print", "?name=7days");
        if (!rows.rows.isEmpty()) throw new AssertionError("7days not removed after voucher delete");
        System.out.println("plan delete after voucher cleanup OK");
        // v3.2 bulk delete simulation (expired/used cleanup loop)
        c.command("/ip/hotspot/user/add", "=name=EXP001", "=password=EXP001", "=profile=default");
        c.command("/ip/hotspot/user/add", "=name=EXP002", "=password=EXP002", "=profile=default");
        urows = c.command("/ip/hotspot/user/print", "?profile=default");
        int bulk = 0;
        for (java.util.Map<String,String> row : urows.rows) {
            if (row.get("name").startsWith("EXP")) {
                c.command("/ip/hotspot/user/remove", "=.id=" + row.get(".id"));
                bulk++;
            }
        }
        if (bulk != 2) throw new AssertionError("bulk removed "+bulk);
        urows = c.command("/ip/hotspot/user/print", "?profile=default");
        for (java.util.Map<String,String> row : urows.rows)
            if (row.get("name").startsWith("EXP"))
                throw new AssertionError("bulk leftovers "+urows.rows);
        System.out.println("bulk voucher delete OK");
        // v3.2 portal theme upload via API file store
        MikroTikClient.Reply hs = c.command("/ip/hotspot/profile/print");
        String dir = hs.rows.get(0).get("html-directory");
        if (!"hotspot".equals(dir)) throw new AssertionError("html-directory "+dir);
        java.util.List<String[]> plans = java.util.Arrays.asList(
            new String[]{"1day", "3,000 Ks"}, new String[]{"Zp", "30,000 Ks"});
        java.util.Map<String,String> themeFiles =
            PortalThemes.files(3, "Mobile Master", "Mobile Master WiFi", plans);
        for (java.util.Map.Entry<String,String> f : themeFiles.entrySet())
            c.command("/file/add", "=name=" + dir + "/" + f.getKey(),
                      "=contents=" + f.getValue());
        MikroTikClient.Reply login = c.command(
            "/file/print", "?name=hotspot/login.html");
        if (login.rows.size() != 1
                || !login.rows.get(0).get("contents").contains("$(link-login-only)")
                || login.rows.get(0).get("contents").contains("Zp")
                || login.rows.get(0).get("contents").contains("3,000")
                || login.rows.get(0).get("contents").contains("ကျပ်"))
            throw new AssertionError("portal login stored clean, no price");
        MikroTikClient.Reply statusPage = c.command(
            "/file/print", "?name=hotspot/status.html");
        if (statusPage.rows.size() != 1
                || !statusPage.rows.get(0).get("contents").contains("$(username)")
                || !statusPage.rows.get(0).get("contents").contains("ကျန် Data"))
            throw new AssertionError("portal status stored code info");
        // re-upload same theme page via /file/set (existing file path)
        c.command("/file/set", "=.id=" + login.rows.get(0).get(".id"),
                  "=contents=" + PortalThemes.loginHtml(0, "Mobile Master",
                      "Mobile Master WiFi", plans));
        login = c.command("/file/print", "?name=hotspot/login.html");
        if (!login.rows.get(0).get("contents").contains("#0e7490"))
            throw new AssertionError("portal theme update stored");
        System.out.println("portal upload OK files=" + themeFiles.size());
        c.close();
        System.out.println("TEST PASS port=" + port);
    }
}
