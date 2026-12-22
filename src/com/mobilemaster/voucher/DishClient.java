package com.mobilemaster.voucher;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimal Starlink dish status reader: HTTP/2 cleartext + gRPC +
 * protobuf, hand-rolled so no external library is needed.
 * Dish gRPC: 192.168.100.1:9200 SpaceX.API.Device.Device/Handle
 * Request get_status = field 1004, response dish_get_status = 2004.
 * Unofficial local API; firmware may change it.
 */
public final class DishClient {
    private DishClient() { }

    public static final class Status {
        public int state;              // 1 connected 2 searching 3 booting
        public float downBps, upBps, latencyMs, dropRate, obstructed;
        public boolean currentlyObstructed;
        public long uptimeS;
    }

    public static Status fetch() throws Exception {
        return fetch(null);
    }

    public static Status fetch(javax.net.SocketFactory factory)
            throws Exception {
        // Request{ get_status: {} } -> field 1004, length 0
        ByteArrayOutputStream req = new ByteArrayOutputStream();
        writeVarint(req, (1004L << 3) | 2);
        req.write(0);
        byte[] grpc = new byte[5 + req.size()];
        grpc[0] = 0;
        int len = req.size();
        grpc[1] = (byte) (len >> 24); grpc[2] = (byte) (len >> 16);
        grpc[3] = (byte) (len >> 8); grpc[4] = (byte) len;
        System.arraycopy(req.toByteArray(), 0, grpc, 5, len);

        try (Socket s = factory == null ? new Socket()
                : factory.createSocket()) {
            s.connect(new InetSocketAddress("192.168.100.1", 9200), 4000);
            s.setSoTimeout(6000);
            OutputStream out = s.getOutputStream();
            InputStream in = s.getInputStream();
            out.write("PRI * HTTP/2.0\r\n\r\nSM\r\n\r\n"
                    .getBytes(StandardCharsets.US_ASCII));
            frame(out, 0x4, 0, 0, new byte[0]);            // SETTINGS
            ByteArrayOutputStream h = new ByteArrayOutputStream();
            h.write(0x83);                                  // :method POST
            h.write(0x86);                                  // :scheme http
            literal(h, 4, "/SpaceX.API.Device.Device/Handle");
            literal(h, 1, "192.168.100.1:9200");
            literalNew(h, "content-type", "application/grpc");
            literalNew(h, "te", "trailers");
            literalNew(h, "user-agent", "mobile-master-voucher");
            frame(out, 0x1, 0x4, 1, h.toByteArray());       // HEADERS END_HEADERS
            frame(out, 0x0, 0x1, 1, grpc);                  // DATA END_STREAM
            out.flush();

            ByteArrayOutputStream data = new ByteArrayOutputStream();
            byte[] head = new byte[9];
            while (true) {
                if (!readFully(in, head)) break;
                int flen = ((head[0] & 0xff) << 16) | ((head[1] & 0xff) << 8)
                        | (head[2] & 0xff);
                int type = head[3] & 0xff, flags = head[4] & 0xff;
                int stream = ((head[5] & 0x7f) << 24) | ((head[6] & 0xff) << 16)
                        | ((head[7] & 0xff) << 8) | (head[8] & 0xff);
                if (flen < 0 || flen > 1_000_000
                        || data.size() + flen > 2_000_000)
                    throw new Exception("dish frame too large");
                byte[] payload = new byte[flen];
                if (flen > 0 && !readFully(in, payload)) break;
                if (type == 0x4 && (flags & 0x1) == 0)
                    frame(out, 0x4, 0x1, 0, new byte[0]);  // SETTINGS ACK
                else if (type == 0x0 && stream == 1)
                    data.write(payload);
                else if (type == 0x7) break;                // GOAWAY
                if (stream == 1 && (flags & 0x1) != 0
                        && (type == 0x0 || type == 0x1)) break;
            }
            byte[] all = data.toByteArray();
            if (all.length < 5) throw new Exception("dish no response");
            if (all[0] != 0) throw new Exception("dish compressed");
            int mlen = ((all[1] & 0xff) << 24) | ((all[2] & 0xff) << 16)
                    | ((all[3] & 0xff) << 8) | (all[4] & 0xff);
            if (mlen < 0) throw new Exception("dish bad length");
            byte[] msg = new byte[Math.min(mlen, all.length - 5)];
            System.arraycopy(all, 5, msg, 0, msg.length);
            return parse(msg);
        }
    }

    static Status parse(byte[] response) throws Exception {
        Map<Integer, List<Object>> top = fields(response);
        List<Object> dish = top.get(2004);
        if (dish == null || dish.isEmpty())
            throw new Exception("dish status missing");
        if (!(dish.get(0) instanceof byte[])) throw new Exception("dish bad");
        Map<Integer, List<Object>> st = fields((byte[]) dish.get(0));
        Status r = new Status();
        r.state = (int) varint(st, 1006);
        r.downBps = fixed32(st, 1007);
        r.upBps = fixed32(st, 1008);
        r.latencyMs = fixed32(st, 1009);
        r.dropRate = fixed32(st, 1003);
        List<Object> obs = st.get(1004);
        if (obs != null && !obs.isEmpty()) {
            Map<Integer, List<Object>> o = obs.get(0) instanceof byte[]
                    ? fields((byte[]) obs.get(0)) : new HashMap<>();
            r.obstructed = fixed32(o, 1);
            r.currentlyObstructed = varint(o, 5) != 0;
        }
        List<Object> dev = st.get(2);
        if (dev != null && !dev.isEmpty())
            r.uptimeS = dev.get(0) instanceof byte[]
                    ? varint(fields((byte[]) dev.get(0)), 1) : 0;
        return r;
    }

    /** Generic protobuf field map: Long, Float, or byte[]. */
    static Map<Integer, List<Object>> fields(byte[] b) {
        Map<Integer, List<Object>> map = new HashMap<>();
        int[] pos = {0};
        while (pos[0] < b.length) {
            long tag = readVarint(b, pos);
            int num = (int) (tag >> 3), wire = (int) (tag & 7);
            Object v;
            switch (wire) {
                case 0: v = readVarint(b, pos); break;
                case 5: {
                    if (pos[0] + 4 > b.length) return map;
                    int bits = (b[pos[0]] & 0xff) | ((b[pos[0] + 1] & 0xff) << 8)
                            | ((b[pos[0] + 2] & 0xff) << 16)
                            | ((b[pos[0] + 3] & 0xff) << 24);
                    pos[0] += 4;
                    v = Float.intBitsToFloat(bits);
                    break;
                }
                case 1:
                    if (pos[0] + 8 > b.length) return map;
                    pos[0] += 8; v = 0L; break;
                case 2: {
                    int n = (int) readVarint(b, pos);
                    if (n < 0 || pos[0] + n > b.length) return map;
                    byte[] sub = new byte[n];
                    System.arraycopy(b, pos[0], sub, 0, n);
                    pos[0] += n;
                    v = sub;
                    break;
                }
                default: return map;
            }
            map.computeIfAbsent(num, k -> new ArrayList<>()).add(v);
        }
        return map;
    }

    private static long varint(Map<Integer, List<Object>> m, int f) {
        List<Object> v = m.get(f);
        return v == null || v.isEmpty() || !(v.get(0) instanceof Long)
                ? 0 : (Long) v.get(0);
    }

    private static float fixed32(Map<Integer, List<Object>> m, int f) {
        List<Object> v = m.get(f);
        return v == null || v.isEmpty() || !(v.get(0) instanceof Float)
                ? 0 : (Float) v.get(0);
    }

    private static long readVarint(byte[] b, int[] pos) {
        long v = 0; int shift = 0;
        while (pos[0] < b.length) {
            int cur = b[pos[0]++] & 0xff;
            v |= (long) (cur & 0x7f) << shift;
            if ((cur & 0x80) == 0) break;
            shift += 7;
        }
        return v;
    }

    private static void writeVarint(ByteArrayOutputStream o, long v) {
        while (true) {
            int cur = (int) (v & 0x7f);
            v >>= 7;
            if (v == 0) { o.write(cur); return; }
            o.write(cur | 0x80);
        }
    }

    private static void frame(OutputStream out, int type, int flags,
                              int stream, byte[] payload) throws Exception {
        out.write((payload.length >> 16) & 0xff);
        out.write((payload.length >> 8) & 0xff);
        out.write(payload.length & 0xff);
        out.write(type); out.write(flags);
        out.write((stream >> 24) & 0x7f);
        out.write((stream >> 16) & 0xff);
        out.write((stream >> 8) & 0xff);
        out.write(stream & 0xff);
        out.write(payload);
    }

    /** HPACK literal without indexing, indexed name. */
    private static void literal(ByteArrayOutputStream h, int nameIdx,
                                String value) {
        h.write(nameIdx & 0x0f);
        hpackString(h, value);
    }

    private static void literalNew(ByteArrayOutputStream h, String name,
                                   String value) {
        h.write(0);
        hpackString(h, name);
        hpackString(h, value);
    }

    private static void hpackString(ByteArrayOutputStream h, String s) {
        byte[] b = s.getBytes(StandardCharsets.US_ASCII);
        if (b.length < 127) h.write(b.length);
        else {
            h.write(127);
            int n = b.length - 127;
            while (n >= 128) { h.write((n & 0x7f) | 0x80); n >>= 7; }
            h.write(n);
        }
        h.write(b, 0, b.length);
    }

    private static boolean readFully(InputStream in, byte[] buf)
            throws Exception {
        int off = 0;
        while (off < buf.length) {
            int n = in.read(buf, off, buf.length - off);
            if (n < 0) return false;
            off += n;
        }
        return true;
    }
}
