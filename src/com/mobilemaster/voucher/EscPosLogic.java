package com.mobilemaster.voucher;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Pure ESC/POS helpers for 58mm / 80mm Bluetooth thermal printers (v3.8).
 * No Android dependencies so the raster encoding is unit-testable.
 */
public final class EscPosLogic {
    private EscPosLogic() { }

    public static final int PAPER_58 = 58;
    public static final int PAPER_80 = 80;
    /** Rows per GS v 0 command; small chunks avoid overflowing cheap
     *  printer buffers. */
    public static final int CHUNK_ROWS = 96;

    /** Printable width in dots: 58mm printers are 384, 80mm are 576. */
    public static int dotsForPaper(int paperMm) {
        return paperMm == PAPER_80 ? 576 : 384;
    }

    public static int clampPaper(int paperMm) {
        return paperMm == PAPER_80 ? PAPER_80 : PAPER_58;
    }


    // ---- v3.9 selectable voucher print designs ----
    public static final int DESIGN_CLASSIC = 0;
    public static final int DESIGN_COMPACT = 1;
    public static final int DESIGN_BIG_CODE = 2;
    public static final int DESIGN_BORDER = 3;
    public static final String[] DESIGN_NAMES = {
            "ပုံမှန်", "ကျစ်လစ်", "Code ကြီး", "ဘောင်ကတ်"};
    public static final String[] DESIGN_DESCS = {
            "ပုံမှန် အရွယ်အစား၊ ရှင်းရှင်းလင်းလင်း",
            "တိုတိုကျစ်ကျစ်၊ စက္ကူ သက်သာတယ်",
            "Code စာလုံး အကြီးကြီး၊ ဖတ်ရလွယ်တယ်",
            "ဘောင်ပါတဲ့ ကတ်ပုံစံ"};

    public static int clampDesign(int design) {
        return design >= 0 && design < DESIGN_NAMES.length
                ? design : DESIGN_CLASSIC;
    }

    public static String designName(int design) {
        return DESIGN_NAMES[clampDesign(design)];
    }

    /**
     * Receipt text lines for a design: {text, size, bold(1/0)}.
     * pass == null/empty means single-code login (user is the code);
     * otherwise separate Username + Password.
     */
    public static List<String[]> receiptLines(int design, String shopWifi,
            String plan, String user, String pass, String wifi) {
        int d = clampDesign(design);
        // Null-safe: a missing shop/user/wifi string renders as empty
        // text instead of crashing the print flow.
        if (shopWifi == null) shopWifi = "";
        if (user == null) user = "";
        boolean separate = pass != null && !pass.isEmpty();
        List<String[]> lines = new ArrayList<>();
        // Show the network name only when it adds something the shop line lacks.
        boolean sameName = wifi == null || wifi.isEmpty()
                || shopWifi.toLowerCase().startsWith(wifi.toLowerCase());
        boolean big = d == DESIGN_BIG_CODE;
        int shopSize = 22, planSize = 16, labelSize = 14;
        int codeSize = d == DESIGN_COMPACT ? 34 : big ? 52 : 40;
        int credSize = d == DESIGN_COMPACT ? 26 : big ? 38 : 30;
        lines.add(new String[]{shopWifi, String.valueOf(shopSize), "1"});
        if (plan != null && !plan.isEmpty())
            lines.add(new String[]{plan, String.valueOf(planSize), "0"});
        if (separate) {
            lines.add(new String[]{"Username: " + user, String.valueOf(credSize), "1"});
            lines.add(new String[]{"Password: " + pass, String.valueOf(credSize), "1"});
        } else {
            lines.add(new String[]{user, String.valueOf(codeSize), "1"});
        }
        if (!sameName)
            lines.add(new String[]{"WiFi: " + wifi, String.valueOf(planSize), "0"});
        lines.add(new String[]{"1 code = 1 phone", String.valueOf(labelSize), "0"});
        return lines;
    }

    /** ESC @ — initialise printer. */
    public static byte[] init() {
        return new byte[]{0x1B, 0x40};
    }

    /** ESC d n — feed n lines. */
    public static byte[] feed(int lines) {
        int n = Math.max(0, Math.min(255, lines));
        return new byte[]{0x1B, 0x64, (byte) n};
    }

    /** GS V 66 0 — partial cut after feeding; ignored by printers
     *  without a cutter (most 58mm portables just tear off). */
    public static byte[] cut() {
        return new byte[]{0x1D, 0x56, 0x42, 0x00};
    }

    /**
     * Convert a monochrome image to ESC/POS raster commands (GS v 0),
     * split into chunks of at most CHUNK_ROWS rows.
     *
     * @param pixels ARGB pixels, row-major, length width*height.
     *               A pixel prints black when it is mostly opaque and dark.
     */
    public static List<byte[]> rasterChunks(int[] pixels, int width, int height) {
        List<byte[]> chunks = new ArrayList<>();
        if (pixels == null || width <= 0 || height <= 0) return chunks;
        // GS v 0 carries bytes-per-row in 16 bits; anything wider
        // cannot be encoded (and would overflow the row math).
        long bytesPerRowLong = ((long) width + 7) / 8;
        if (bytesPerRowLong > 0xFFFF) return chunks;
        int bytesPerRow = (int) bytesPerRowLong;
        // Short pixel array: clamp to the rows actually present
        // instead of reading past the end.
        int availableRows = pixels.length / width;
        if (height > availableRows) height = availableRows;
        if (height <= 0) return chunks;
        for (int y0 = 0; y0 < height; y0 += CHUNK_ROWS) {
            int rows = Math.min(CHUNK_ROWS, height - y0);
            ByteArrayOutputStream out =
                    new ByteArrayOutputStream(8 + bytesPerRow * rows);
            // GS v 0 m xL xH yL yH  (m=0 normal size)
            out.write(0x1D); out.write(0x76); out.write(0x30); out.write(0);
            out.write(bytesPerRow & 0xFF);
            out.write((bytesPerRow >> 8) & 0xFF);
            out.write(rows & 0xFF);
            out.write((rows >> 8) & 0xFF);
            for (int y = y0; y < y0 + rows; y++) {
                for (int bx = 0; bx < bytesPerRow; bx++) {
                    int b = 0;
                    for (int bit = 0; bit < 8; bit++) {
                        int x = bx * 8 + bit;
                        if (x < width && isBlack(
                                pixels[(int) ((long) y * width + x)])) {
                            b |= (0x80 >> bit);
                        }
                    }
                    out.write(b);
                }
            }
            chunks.add(out.toByteArray());
        }
        return chunks;
    }

    static boolean isBlack(int argb) {
        int alpha = (argb >>> 24) & 0xFF;
        if (alpha < 128) return false;
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        // Perceived luminance; threshold keeps Burmese strokes solid.
        int lum = (r * 299 + g * 587 + b * 114) / 1000;
        return lum < 160;
    }
}
