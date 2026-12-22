package com.mobilemaster.voucher;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Small, dependency-free sales ledger for voucher sales.
 *
 * The ledger is deliberately router-scoped: callers include the router id in
 * every sale, so two routers can safely contain the same voucher code. It is
 * pure Java so the Android UI, CI JVM tests, and future SQLite repository can
 * share the same validation/export behavior.
 */
public final class SalesLedger {
    public SalesLedger() { }

    public static final String PAID = "paid";
    public static final String UNPAID = "unpaid";
    public static final String VOID = "void";

    public static final class Sale {
        public final String id;
        public final String routerId;
        public final String code;
        public final String plan;
        public final String customer;
        public final long price;
        public final long createdAt;
        public final String status;
        public final String note;

        public Sale(String id, String routerId, String code, String plan,
                    String customer, long price, long createdAt,
                    String status, String note) {
            this.id = clean(id);
            this.routerId = clean(routerId);
            this.code = clean(code);
            this.plan = clean(plan);
            this.customer = clean(customer);
            this.price = Math.max(0, price);
            this.createdAt = Math.max(0, createdAt);
            this.status = normalizeStatus(status);
            this.note = clean(note);
        }

        public static Sale create(String routerId, String code, String plan,
                                  String customer, long price, long createdAt,
                                  String status, String note) {
            String rid = clean(routerId);
            String c = clean(code);
            long at = Math.max(0, createdAt);
            return new Sale(idFor(rid, c, at), rid, c, plan, customer, price,
                    at, status, note);
        }

        public Sale withStatus(String nextStatus, String nextNote) {
            return new Sale(id, routerId, code, plan, customer, price,
                    createdAt, nextStatus, nextNote);
        }

        public String[] csvRow() {
            return new String[]{id, routerId, code, plan, customer,
                    String.valueOf(price), isoTime(createdAt), status, note};
        }
    }

    private final LinkedHashMap<String, Sale> rows = new LinkedHashMap<>();

    public void upsert(Sale sale) {
        if (sale == null || sale.id.isEmpty())
            throw new IllegalArgumentException("sale id is required");
        rows.put(sale.id, sale);
    }

    /** Existing sale for a code on a router, any date (stable identity). */
    public Sale findByCode(String routerId, String code) {
        for (Sale s : rows.values())
            if (s.routerId.equals(clean(routerId))
                    && s.code.equals(clean(code))) return s;
        return null;
    }

    public Sale find(String id) {
        return id == null ? null : rows.get(id.trim());
    }

    public Sale voidSale(String id, String reason) {
        Sale old = find(id);
        if (old == null) return null;
        Sale next = old.withStatus(VOID, reason);
        rows.put(next.id, next);
        return next;
    }

    public List<Sale> list() {
        return new ArrayList<>(rows.values());
    }

    public int size() { return rows.size(); }

    public long totalRevenue(String routerId, boolean includeVoided) {
        String rid = clean(routerId);
        long total = 0;
        for (Sale s : rows.values()) {
            if (!s.routerId.equals(rid)) continue;
            if (!includeVoided && VOID.equals(s.status)) continue;
            if (!UNPAID.equals(s.status)) total += s.price;
        }
        return total;
    }

    public int count(String routerId, String status) {
        String rid = clean(routerId);
        String st = normalizeStatus(status);
        int count = 0;
        for (Sale s : rows.values())
            if (s.routerId.equals(rid) && s.status.equals(st)) count++;
        return count;
    }

    /** Compact, newline-safe local storage format; all text fields are Base64. */
    public String serialize() {
        StringBuilder out = new StringBuilder();
        for (Sale s : rows.values()) {
            if (out.length() > 0) out.append('\n');
            out.append(pack(s.id)).append('|').append(pack(s.routerId)).append('|')
                    .append(pack(s.code)).append('|').append(pack(s.plan)).append('|')
                    .append(pack(s.customer)).append('|').append(s.price).append('|')
                    .append(s.createdAt).append('|').append(pack(s.status)).append('|')
                    .append(pack(s.note));
        }
        return out.toString();
    }

    public static SalesLedger deserialize(String value) {
        SalesLedger ledger = new SalesLedger();
        if (value == null || value.trim().isEmpty()) return ledger;
        for (String line : value.split("\\n")) {
            try {
                String[] p = line.split("\\|", -1);
                if (p.length != 9) continue;
                ledger.upsert(new Sale(unpack(p[0]), unpack(p[1]), unpack(p[2]),
                        unpack(p[3]), unpack(p[4]), Long.parseLong(p[5]),
                        Long.parseLong(p[6]), unpack(p[7]), unpack(p[8])));
            } catch (Exception ignored) { }
        }
        return ledger;
    }

    public String toCsv() {
        StringBuilder out = new StringBuilder(
                "id,router_id,code,plan,customer,price,created_at,status,note\n");
        for (Sale s : rows.values()) {
            String[] row = s.csvRow();
            for (int i = 0; i < row.length; i++) {
                if (i > 0) out.append(',');
                out.append(csv(row[i]));
            }
            out.append('\n');
        }
        return out.toString();
    }

    public static String idFor(String routerId, String code, long createdAt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            String raw = clean(routerId) + "\u0000" + clean(code) + "\u0000" + createdAt;
            byte[] digest = md.digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(24);
            for (int i = 0; i < 12; i++)
                hex.append(String.format(Locale.US, "%02x", digest[i] & 0xff));
            return "sale-" + hex;
        } catch (Exception e) {
            return "sale-" + Math.abs((clean(routerId) + code + createdAt).hashCode());
        }
    }

    private static String clean(String s) {
        return s == null ? "" : s.replace('\n', ' ').replace('\r', ' ')
                .replace('\t', ' ').trim();
    }

    private static String normalizeStatus(String s) {
        String v = clean(s).toLowerCase(Locale.US);
        return PAID.equals(v) || UNPAID.equals(v) || VOID.equals(v) ? v : UNPAID;
    }

    private static String pack(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(
                clean(s).getBytes(StandardCharsets.UTF_8));
    }

    private static String unpack(String s) {
        if (s == null || s.isEmpty()) return "";
        return new String(Base64.getUrlDecoder().decode(s), StandardCharsets.UTF_8);
    }

    private static String csv(String s) {
        String v = s == null ? "" : s;
        // Formula injection guard for Excel/Sheets.
        if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0)
            v = "'" + v;
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }

    private static String isoTime(long epoch) {
        if (epoch <= 0) return "";
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                .format(new Date(epoch));
    }
}
