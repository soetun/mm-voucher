package com.mobilemaster.voucher;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import javax.net.SocketFactory;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimal MikroTik RouterOS API client (raw TCP, port 8728).
 *
 * Pure Java with no Android imports, so the protocol logic can also be
 * tested on a desktop JVM against a mock server.
 *
 * Protocol summary:
 *  - A "sentence" is a sequence of length-prefixed "words" terminated by
 *    a single zero byte (an empty word).
 *  - Word length encoding:
 *      len < 0x80        : 1 byte
 *      len < 0x4000      : 2 bytes, value | 0x8000
 *      len < 0x200000    : 3 bytes, value | 0xC00000
 *      len < 0x10000000  : 4 bytes, value | 0xE0000000
 *      otherwise         : 0xF0 followed by 4-byte length
 *  - Replies are sentences starting with !re (data row), !done (end),
 *    !trap (error, followed by !done) or !fatal (connection closing).
 */
public class MikroTikClient {

    /**
     * Hard caps against a hostile/broken endpoint (e.g. an unverified
     * host that merely has port 8728 open): a single word may not
     * exceed 4 MB and one reply may not exceed 20000 rows, so a bogus
     * length prefix can never trigger a huge allocation / OOM.
     */
    public static final int MAX_WORD_LENGTH = 4_000_000;
    public static final int MAX_ROWS = 20_000;
    static final int MAX_WORDS_PER_SENTENCE = 10_000;

    /** Error reported by the router (!trap / !fatal) or a protocol problem. */
    public static class MikroTikException extends Exception {
        public final boolean trap;
        public MikroTikException(String message, boolean trap) {
            super(message);
            this.trap = trap;
        }
    }

    /** Parsed reply: data rows from !re sentences plus attributes on !done. */
    public static class Reply {
        public final List<Map<String, String>> rows = new ArrayList<>();
        public final Map<String, String> doneAttrs = new LinkedHashMap<>();
    }

    private Socket socket;
    private InputStream in;
    private OutputStream out;

    /**
     * Connect and log in. Supports both the modern plain login
     * (RouterOS >= 6.43) and the legacy MD5 challenge-response login.
     */
    public void connect(String host, int port, String username, String password)
            throws IOException, MikroTikException {
        connect(host, port, username, password, null, 5000);
    }
    public void connect(String host, int port, String username, String password,
                        SocketFactory factory, int connectTimeoutMs)
            throws IOException, MikroTikException {
        socket = factory != null ? factory.createSocket() : new Socket();
        try {
        socket.connect(new InetSocketAddress(host, port), connectTimeoutMs);
        } catch (IOException e) { close(); throw e; }
        try {
            socket.setSoTimeout(10000);
            in = socket.getInputStream();
            out = socket.getOutputStream();
            // RouterOS >= 6.43 (incl. 6.49.24): plain login succeeds here
            // with a bare !done and no =ret=.
            Reply reply = commandRaw("/login",
                    "=name=" + username,
                    "=password=" + password);
            String challenge = reply.doneAttrs.get("ret");
            if (challenge != null && !challenge.isEmpty()) {
                // Older RouterOS: !done carries =ret=<challenge>; answer it.
                commandRaw("/login",
                        "=name=" + username,
                        "=response=" + loginResponse(password, challenge));
            }
        } catch (IOException | MikroTikException e) {
            close();
            throw e;
        }
    }

    /** TLS (api-ssl 8729) with certificate pinning. pinnedSha256
     *  empty = trust on first use, fingerprint returned via out[0]. */
    public void connectTls(String host, String username, String password,
                           SocketFactory factory, int connectTimeoutMs,
                           String pinnedSha256, String[] fingerprintOut)
            throws IOException, MikroTikException {
        final String[] seen = {""};
        try {
            javax.net.ssl.TrustManager[] tm = {
                new javax.net.ssl.X509TrustManager() {
                    public void checkClientTrusted(
                            java.security.cert.X509Certificate[] c,
                            String a) { }
                    public void checkServerTrusted(
                            java.security.cert.X509Certificate[] c,
                            String a)
                            throws java.security.cert.CertificateException {
                        try {
                            byte[] d = MessageDigest.getInstance("SHA-256")
                                    .digest(c[0].getEncoded());
                            StringBuilder sb = new StringBuilder();
                            for (byte b : d)
                                sb.append(String.format("%02x", b));
                            seen[0] = sb.toString();
                        } catch (Exception e) {
                            throw new java.security.cert
                                    .CertificateException(e);
                        }
                        if (pinnedSha256 != null
                                && !pinnedSha256.isEmpty()
                                && !pinnedSha256.equals(seen[0]))
                            throw new java.security.cert
                                    .CertificateException(
                                            "Router certificate changed");
                    }
                    public java.security.cert.X509Certificate[]
                            getAcceptedIssuers() {
                        return new java.security.cert
                                .X509Certificate[0];
                    }
                }};
            javax.net.ssl.SSLContext ctx =
                    javax.net.ssl.SSLContext.getInstance("TLS");
            ctx.init(null, tm, null);
            Socket plain = factory != null ? factory.createSocket()
                    : new Socket();
            plain.connect(new InetSocketAddress(host, 8729),
                    connectTimeoutMs);
            socket = ctx.getSocketFactory().createSocket(plain, host,
                    8729, true);
            socket.setSoTimeout(10000);
            ((javax.net.ssl.SSLSocket) socket).startHandshake();
            if (fingerprintOut != null && fingerprintOut.length > 0)
                fingerprintOut[0] = seen[0];
            in = socket.getInputStream();
            out = socket.getOutputStream();
            Reply reply = commandRaw("/login",
                    "=name=" + username, "=password=" + password);
            String challenge = reply.doneAttrs.get("ret");
            if (challenge != null && !challenge.isEmpty())
                commandRaw("/login", "=name=" + username,
                        "=response=" + loginResponse(password, challenge));
        } catch (IOException | MikroTikException e) {
            close();
            throw e;
        } catch (Exception e) {
            close();
            throw new IOException("TLS: " + e.getMessage(), e);
        }
    }

    public void close() {
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
        socket = null;
    }

    /** Send one command sentence and return the parsed reply. Throws on !trap. */
    public Reply command(String... words) throws IOException, MikroTikException {
        return commandRaw(words);
    }

    private Reply commandRaw(String... words) throws IOException, MikroTikException {
        writeSentence(words);
        Reply reply = new Reply();
        String trapMessage = null;
        while (true) {
            List<String> sentence = readSentence();
            if (sentence.isEmpty()) continue;
            String type = sentence.get(0);
            Map<String, String> attrs = parseAttrs(sentence);
            if ("!re".equals(type)) {
                if (reply.rows.size() >= MAX_ROWS) {
                    throw new MikroTikException(
                            "Reply too large: more than " + MAX_ROWS
                                    + " rows", false);
                }
                reply.rows.add(attrs);
            } else if ("!done".equals(type)) {
                reply.doneAttrs.putAll(attrs);
                if (trapMessage != null) {
                    throw new MikroTikException(trapMessage, true);
                }
                return reply;
            } else if ("!trap".equals(type)) {
                trapMessage = attrs.getOrDefault("message", "Router error");
                // !done follows; keep reading until it arrives.
            } else if ("!fatal".equals(type)) {
                String msg = attrs.getOrDefault("message", "Connection closed by router");
                throw new MikroTikException(msg, true);
            }
            // Unknown sentence types are ignored.
        }
    }

    /** RouterOS binary API returns booleans as true/false, while the
     *  app (like the CLI) compares yes/no. Normalize known boolean
     *  keys at parse time (v6.4) so every comparison site is correct. */
    private static final java.util.Set<String> BOOLEAN_KEYS =
            new java.util.HashSet<>(java.util.Arrays.asList(
                    "disabled", "dynamic", "active", "running", "invalid",
                    "authorized", "bypassed", "default-forwarding",
                    "client-isolation", "allow-remote-requests",
                    "add-mac-cookie", "transparent-proxy", "advertise",
                    "ddns-enabled", "use-peer-dns", "use-peer-ntp"));

    // Keys whose literal value could legitimately be "true"/"false".
    private static final java.util.Set<String> LITERAL_KEYS =
            new java.util.HashSet<>(java.util.Arrays.asList(
                    "name", "comment", "password", "identity", "user",
                    "profile", "server", "address", "mac-address"));

    static String normalizeBool(String key, String value) {
        if (value == null || LITERAL_KEYS.contains(key)) return value;
        // Any property whose whole value is true/false is a RouterOS
        // boolean; normalizing only a known list left other boolean
        // properties reading as false against "yes" comparisons.
        if ("true".equals(value)) return "yes";
        if ("false".equals(value)) return "no";
        return value;
    }

    private Map<String, String> parseAttrs(List<String> sentence) {
        Map<String, String> attrs = new LinkedHashMap<>();
        for (int i = 1; i < sentence.size(); i++) {
            String w = sentence.get(i);
            if (w.startsWith("=")) {
                int eq = w.indexOf('=', 1);
                if (eq > 0) {
                    String key = w.substring(1, eq);
                    attrs.put(key, normalizeBool(key, w.substring(eq + 1)));
                } else {
                    attrs.put(w.substring(1), "");
                }
            }
        }
        return attrs;
    }

    // ---- wire encoding ----

    private void writeSentence(String... words) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        for (String word : words) {
            byte[] bytes = word.getBytes(StandardCharsets.UTF_8);
            writeLength(buf, bytes.length);
            buf.write(bytes);
        }
        buf.write(0); // end of sentence
        out.write(buf.toByteArray());
        out.flush();
    }

    static void writeLength(ByteArrayOutputStream buf, int len) {
        if (len < 0x80) {
            buf.write(len);
        } else if (len < 0x4000) {
            int v = len | 0x8000;
            buf.write((v >> 8) & 0xFF);
            buf.write(v & 0xFF);
        } else if (len < 0x200000) {
            int v = len | 0xC00000;
            buf.write((v >> 16) & 0xFF);
            buf.write((v >> 8) & 0xFF);
            buf.write(v & 0xFF);
        } else if (len < 0x10000000) {
            int v = len | 0xE0000000;
            buf.write((v >> 24) & 0xFF);
            buf.write((v >> 16) & 0xFF);
            buf.write((v >> 8) & 0xFF);
            buf.write(v & 0xFF);
        } else {
            buf.write(0xF0);
            buf.write((len >> 24) & 0xFF);
            buf.write((len >> 16) & 0xFF);
            buf.write((len >> 8) & 0xFF);
            buf.write(len & 0xFF);
        }
    }

    private List<String> readSentence() throws IOException, MikroTikException {
        List<String> words = new ArrayList<>();
        long totalBytes = 0;
        while (true) {
            String word = readWord();
            totalBytes += word.length();
            if (totalBytes > 32_000_000L)
                throw new MikroTikException("Reply too large", false);
            if (word.isEmpty()) return words; // zero-length word ends the sentence
            if (words.size() >= MAX_WORDS_PER_SENTENCE) {
                throw new MikroTikException(
                        "Reply sentence too large: more than "
                                + MAX_WORDS_PER_SENTENCE + " words", false);
            }
            words.add(word);
        }
    }

    private String readWord() throws IOException, MikroTikException {
        int len = readLength();
        if (len == 0) return "";
        if (len < 0 || len > MAX_WORD_LENGTH) {
            throw new MikroTikException(
                    "Invalid word length from router: " + len, false);
        }
        byte[] bytes = new byte[len];
        int read = 0;
        while (read < len) {
            int n = in.read(bytes, read, len - read);
            if (n < 0) throw new IOException("Connection closed by router");
            read += n;
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private int readLength() throws IOException, MikroTikException {
        int b = in.read();
        if (b < 0) throw new IOException("Connection closed by router");
        int len;
        if ((b & 0x80) == 0) {
            len = b;
        } else if ((b & 0xC0) == 0x80) {
            len = ((b & 0x3F) << 8) | readByte();
        } else if ((b & 0xE0) == 0xC0) {
            len = ((b & 0x1F) << 16) | (readByte() << 8) | readByte();
        } else if ((b & 0xF0) == 0xE0) {
            len = ((b & 0x0F) << 24) | (readByte() << 16) | (readByte() << 8) | readByte();
        } else if (b == 0xF0) {
            // 32-bit length: can decode negative or absurdly huge.
            len = (readByte() << 24) | (readByte() << 16) | (readByte() << 8) | readByte();
        } else {
            throw new MikroTikException("Invalid length byte from router: " + b, false);
        }
        if (len < 0 || len > MAX_WORD_LENGTH) {
            throw new MikroTikException(
                    "Invalid word length from router: " + len, false);
        }
        return len;
    }

    private int readByte() throws IOException {
        int b = in.read();
        if (b < 0) throw new IOException("Connection closed by router");
        return b;
    }

    // ---- helpers for legacy login ----

    static byte[] hexToBytes(String hex) throws MikroTikException {
        if (hex == null || hex.length() % 2 != 0)
            throw new MikroTikException("Bad login challenge", false);
        byte[] out = new byte[hex.length() / 2];
        try {
            for (int i = 0; i < out.length; i++)
                out[i] = (byte) Integer.parseInt(
                        hex.substring(i * 2, i * 2 + 2), 16);
        } catch (NumberFormatException e) {
            throw new MikroTikException("Bad login challenge", false);
        }
        return out;
    }

    /** Legacy login response: "00" + MD5(0x00 + password + challenge). */
    static String loginResponse(String password, String challengeHex)
            throws MikroTikException {
        return "00" + md5Hex(password, hexToBytes(challengeHex));
    }

    static String md5Hex(String password, byte[] challenge) throws MikroTikException {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            md.update((byte) 0);
            md.update(password.getBytes(StandardCharsets.UTF_8));
            md.update(challenge);
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new MikroTikException("MD5 failed: " + e.getMessage(), false);
        }
    }
}
