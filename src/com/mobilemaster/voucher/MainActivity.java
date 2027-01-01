package com.mobilemaster.voucher;

import android.Manifest;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.app.AlertDialog;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.AdapterView;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.net.wifi.WifiManager;
import android.net.wifi.WifiInfo;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.RouteInfo;
import android.net.DhcpInfo;
import android.content.Context;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothSocket;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.provider.Settings;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.TypedValue;

import java.io.IOException;
import java.io.OutputStream;
import java.util.UUID;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.InterfaceAddress;
import java.net.NetworkInterface;
import java.net.ConnectException;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import javax.net.SocketFactory;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Mobile Master Voucher — one simple Burmese screen to set up a MikroTik
 * hotspot and generate WiFi voucher codes. No account, no ads, free.
 */
public class MainActivity extends Activity {

    // ---- v7.0 design system -------------------------------------
    // One professional palette for every screen: deep navy brand,
    // teal primary action, gold accent, neutral surfaces. No rainbow
    // icon colours; status colours only where status is meant.
    private static final int TEAL = Color.rgb(14, 124, 102);
    private static final int TEAL_DARK = Color.rgb(10, 95, 79);
    private static final int AMBER = Color.rgb(176, 116, 18);
    private static final int GOLD = Color.rgb(201, 154, 46);
    private static final int BRAND = Color.rgb(11, 31, 58);
    // Palette is mutable for dark mode.
    private static int BG = Color.rgb(244, 246, 249);
    private static int NAVY = Color.rgb(11, 31, 58);
    private static int SKY = Color.rgb(231, 240, 247);
    private static int BLUE = Color.rgb(11, 95, 165);
    private static int SLATE = Color.rgb(91, 107, 130);
    private static int RED = Color.rgb(192, 45, 38);
    private static int LINE = Color.rgb(224, 231, 239);
    private static int FIELD_BG = Color.rgb(248, 250, 252);
    private static int CARD = Color.WHITE;
    private static int TEXT = Color.rgb(20, 33, 61);
    private static int MUTED = Color.rgb(91, 107, 130);

    /** Soft tint of a colour for icon/badge backgrounds. */
    private static int tint(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color),
                Color.blue(color));
    }

    /** Rounded surface used by cards, fields, chips and buttons. */
    private GradientDrawable surface(int fill, int radiusDp, int stroke) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(fill);
        bg.setCornerRadius(dp(radiusDp));
        if (stroke != 0) bg.setStroke(dp(1), stroke);
        return bg;
    }
    private boolean darkMode = false;
    private boolean english = false;

    /** v6.6: UI language. Default Burmese; English via Lang dictionary.
     *  Applied at every text-setting helper and around Burmese literals,
     *  so dialogs, toasts, status and errors follow the choice too. */
    private String tr(String s) { return Lang.tr(s, english); }

    private void applyPalette() {
        darkMode = prefs().getBoolean("dark_mode", false);
        english = "en".equals(prefs().getString("language", "my"));
        if (darkMode) {
            BG = Color.rgb(10, 16, 28);
            CARD = Color.rgb(21, 30, 48);
            TEXT = Color.rgb(234, 240, 248);
            NAVY = Color.rgb(234, 240, 248);
            MUTED = Color.rgb(159, 176, 198);
            LINE = Color.rgb(38, 51, 77);
            FIELD_BG = Color.rgb(16, 26, 44);
            SKY = Color.rgb(27, 46, 74);
            BLUE = Color.rgb(94, 168, 232);
            SLATE = Color.rgb(159, 176, 198);
            RED = Color.rgb(240, 138, 128);
        } else {
            // Palette fields are static: reset them, otherwise switching
            // dark -> light kept the dark colours after recreate().
            BG = Color.rgb(244, 246, 249);
            NAVY = Color.rgb(11, 31, 58);
            SKY = Color.rgb(231, 240, 247);
            BLUE = Color.rgb(11, 95, 165);
            SLATE = Color.rgb(91, 107, 130);
            RED = Color.rgb(192, 45, 38);
            LINE = Color.rgb(224, 231, 239);
            FIELD_BG = Color.rgb(248, 250, 252);
            CARD = Color.WHITE;
            TEXT = Color.rgb(20, 33, 61);
            MUTED = Color.rgb(91, 107, 130);
        }
    }

    /**
     * Dialog builder that follows dark mode.
     * v3.4 BUG (fixed in v3.5): the light-mode branch called dlg()
     * itself, so every dialog in light mode recursed until
     * StackOverflowError and the app exited — that is why tapping
     * any Settings item closed the app.
     */
    private AlertDialog.Builder dlg() {
        int theme = darkMode
                ? android.R.style.Theme_Material_Dialog_Alert
                : android.R.style.Theme_Material_Light_Dialog_Alert;
        // Background completions must never crash on a finished activity.
        return new AlertDialog.Builder(this, theme) {
            @Override public AlertDialog.Builder setTitle(CharSequence t) {
                return super.setTitle(tr(t == null ? null : t.toString()));
            }
            @Override public AlertDialog.Builder setMessage(CharSequence m) {
                return super.setMessage(tr(m == null ? null : m.toString()));
            }
            @Override public AlertDialog.Builder setPositiveButton(
                    CharSequence t, android.content.DialogInterface.OnClickListener l) {
                return super.setPositiveButton(
                        tr(t == null ? null : t.toString()), l);
            }
            @Override public AlertDialog.Builder setNegativeButton(
                    CharSequence t, android.content.DialogInterface.OnClickListener l) {
                return super.setNegativeButton(
                        tr(t == null ? null : t.toString()), l);
            }
            @Override public AlertDialog.Builder setNeutralButton(
                    CharSequence t, android.content.DialogInterface.OnClickListener l) {
                return super.setNeutralButton(
                        tr(t == null ? null : t.toString()), l);
            }
            @Override public AlertDialog.Builder setItems(
                    CharSequence[] items,
                    android.content.DialogInterface.OnClickListener l) {
                if (items != null) {
                    CharSequence[] out = new CharSequence[items.length];
                    for (int i = 0; i < items.length; i++)
                        out[i] = tr(items[i] == null ? null
                                : items[i].toString());
                    items = out;
                }
                return super.setItems(items, l);
            }
            @Override public AlertDialog show() {
                if (isFinishing() || isDestroyed()) return create();
                AlertDialog d = super.show();
                styleDialog(d);
                return d;
            }
        };
    }

    /** v6.4: dialogs match the app (rounded card bg, compact Burmese
     *  type, clear buttons) instead of the plain grey system look. */
    private void styleDialog(AlertDialog d) {
        try {
            if (d.getWindow() != null) {
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(CARD);
                bg.setCornerRadius(dp(20));
                bg.setStroke(dp(1), LINE);
                d.getWindow().setBackgroundDrawable(bg);
            }
            TextView title = d.findViewById(android.R.id.title);
            if (title != null) {
                title.setTextColor(NAVY);
                title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 19);
                title.setTypeface(Typeface.DEFAULT_BOLD);
                title.setLineSpacing(0, 1.15f);
            }
            TextView msg = d.findViewById(android.R.id.message);
            if (msg != null) {
                msg.setTextColor(TEXT);
                msg.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
                msg.setLineSpacing(0, 1.25f);
            }
            int[] ids = {AlertDialog.BUTTON_POSITIVE,
                    AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL};
            for (int id : ids) {
                Button b = d.getButton(id);
                if (b == null) continue;
                b.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
                b.setAllCaps(false);
                b.setTypeface(Typeface.DEFAULT_BOLD);
                b.setTextColor(id == AlertDialog.BUTTON_POSITIVE
                        ? BLUE : MUTED);
                b.setBackground(surface(id == AlertDialog.BUTTON_POSITIVE
                        ? SKY : Color.TRANSPARENT, 12, 0));
                LinearLayout.LayoutParams blp =
                        (LinearLayout.LayoutParams) b.getLayoutParams();
                if (blp != null) { blp.setMargins(dp(4), dp(4), dp(4), dp(4)); }
                b.setMinHeight(dp(48));
            }
            // Item-list dialogs (voucher/customer actions): compact rows.
            View decor = d.getWindow() == null ? null
                    : d.getWindow().getDecorView();
            if (decor != null) decor.post(() -> styleDialogList(decor));
        } catch (Throwable ignored) { }
    }

    private void styleDialogList(View v) {
        if (v instanceof android.widget.ListView) {
            android.widget.ListView lv = (android.widget.ListView) v;
            for (int i = 0; i < lv.getChildCount(); i++) {
                View child = lv.getChildAt(i);
                if (child instanceof TextView) {
                    TextView t = (TextView) child;
                    t.setTextColor(TEXT);
                    t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
                    t.setPadding(dp(20), dp(13), dp(20), dp(13));
                    t.setMinHeight(dp(52));
                }
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++)
                styleDialogList(g.getChildAt(i));
        }
    }

    /** Save a crash so it can be shown/shared on the next launch. */
    private void saveCrashLog(String where, Throwable e) {
        try {
            java.io.StringWriter sw = new java.io.StringWriter();
            e.printStackTrace(new java.io.PrintWriter(sw));
            String detail = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
                    Locale.US).format(new Date())
                    + "  " + where + "\n" + sw;
            if (detail.length() > 6000) detail = detail.substring(0, 6000);
            prefs().edit().putString("last_crash", detail).commit();
        } catch (Throwable ignored) { }
    }

    private static boolean crashHandlerInstalled = false;

    private void installCrashHandler() {
        if (crashHandlerInstalled) return;
        crashHandlerInstalled = true;
        final Thread.UncaughtExceptionHandler previous =
                Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, e) -> {
            saveCrashLog("uncaught", e);
            if (previous != null) previous.uncaughtException(thread, e);
        });
    }

    /**
     * Crash guard for Settings taps: an exception shows a Burmese
     * dialog with copy/share detail instead of exiting the app.
     */
    private void settingsError(String title, Throwable e) {
        saveCrashLog("settings: " + title, e);
        final String detail = tr("ဒီ ဆက်တင် ဖွင့်လို့ မရပါ — ") + title
                + tr("\n\nအကြောင်းရင်း: ") + e.getClass().getSimpleName()
                + (e.getMessage() == null ? "" : ": " + e.getMessage())
                + tr("\n\nApp မပိတ်ပါ။ ဒီစာကို Muse ကို ပို့ပေးပါ။");
        ui.post(() -> {
            try {
                if (isFinishing() || isDestroyed()) return;
                dlg().setTitle(tr("ဆက်တင် ဖွင့်လို့ မရပါ"))
                        .setMessage(detail)
                        .setPositiveButton(tr("Copy ကူးမယ်"), (d, w) -> {
                            ClipboardManager cm = (ClipboardManager)
                                    getSystemService(Context.CLIPBOARD_SERVICE);
                            if (cm != null) cm.setPrimaryClip(
                                    ClipData.newPlainText("Mobile Master error",
                                            detail));
                            toast(tr("Copy ကူးပြီးပါပြီ"));
                        })
                        .setNeutralButton(tr("Share ပို့မယ်"), (d, w) -> {
                            Intent send = new Intent(Intent.ACTION_SEND);
                            send.setType("text/plain");
                            send.putExtra(Intent.EXTRA_TEXT, detail);
                            startActivity(Intent.createChooser(send,
                                    tr("Error ပို့မယ်")));
                        })
                        .setNegativeButton(tr("ပိတ်မယ်"), null).show();
            } catch (Throwable ignored) {
                Toast.makeText(this, detail, Toast.LENGTH_LONG).show();
            }
        });
    }

    /** Spinner adapter with palette text colour (dark-mode safe). */
    private ArrayAdapter<String> coloredAdapter(java.util.List<String> items) {
        return new ArrayAdapter<String>(this,
                android.R.layout.simple_spinner_item, items) {
            public View getView(int pos, View convert, ViewGroup parent) {
                TextView t = (TextView) super.getView(pos, convert, parent);
                t.setText(tr(t.getText().toString()));
                t.setTextColor(TEXT);
                t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
                t.setPadding(dp(2), dp(4), dp(2), dp(4));
                return t;
            }
            public View getDropDownView(int pos, View convert,
                                                  ViewGroup parent) {
                TextView t = (TextView) super.getDropDownView(pos, convert, parent);
                t.setText(tr(t.getText().toString()));
                t.setTextColor(TEXT);
                t.setBackgroundColor(CARD);
                t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
                t.setPadding(dp(10), dp(10), dp(10), dp(10));
                return t;
            }
        };
    }

    private static final String PREFS = "mobile_master_voucher";
    private static final String WIFI_SSID = "Mobile Master WiFi";
    private static final String CODE_CHARS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"; // no 0/O/1/I/L

    /** A sellable package. Master Soe can add his own; defaults are presets. */
    static class Pkg {
        String label;      // shown in the spinner, Burmese
        String profile;    // RouterOS hotspot user profile name
        String limit;      // limit-uptime value, e.g. 1h, 1d, 7d, 30d
        int price;         // kyats
        String rate;       // rate-limit, e.g. 3M/3M
        String name;       // plan name shown on the card, e.g. 1day
        double dataGb;     // data limit in GB, 0 = unlimited
        int sharedUsers = 1;   // အသုံးပြုသူ ကန့်သတ်ချက်
        boolean macBind = true;
        int expiryMode = 0;    // 0 validity, 1 uptime (both limit-uptime)
        int planType = 0;      // 0 time+data, 1 time only, 2 data focus
        Pkg(String label, String profile, String limit, int price, String rate) {
            this(label, profile, limit, price, rate, profile, 0);
        }
        Pkg(String label, String profile, String limit, int price, String rate,
                String name, double dataGb) {
            this.label = label; this.profile = profile; this.limit = limit;
            this.price = price; this.rate = rate;
            this.name = name; this.dataGb = dataGb;
        }
        String serialize() {
            return PlanLogic.cleanName(label) + "\t" + profile + "\t" + limit
                    + "\t" + price + "\t" + rate
                    + "\t" + PlanLogic.cleanName(name) + "\t" + dataGb
                    + "\t" + sharedUsers + "\t" + (macBind ? 1 : 0)
                    + "\t" + expiryMode + "\t" + planType;
        }
        static Pkg parse(String line) {
            String[] p = line.split("\t", -1);
            try {
                if (p.length == 5) {
                    return new Pkg(p[0], p[1], p[2], Integer.parseInt(p[3]), p[4]);
                }
                if (p.length == 7) {
                    return new Pkg(p[0], p[1], p[2], Integer.parseInt(p[3]), p[4],
                            p[5], Double.parseDouble(p[6]));
                }
                if (p.length >= 11) {
                    Pkg pkg = new Pkg(p[0], p[1], p[2], Integer.parseInt(p[3]), p[4],
                            p[5], Double.parseDouble(p[6]));
                    // 1 code = 1 device is a hard rule in v6.2+.
                    pkg.sharedUsers = 1;
                    pkg.macBind = true;
                    pkg.expiryMode = Math.max(0,
                            Math.min(1, Integer.parseInt(p[9])));
                    pkg.planType = Integer.parseInt(p[10]);
                    return pkg;
                }
            } catch (NumberFormatException e) { return null; }
            return null;
        }
    }

    private final List<Pkg> packages = new ArrayList<>();
    private ArrayAdapter<String> pkgAdapter;

    private EditText ipField, userField, passField, qtyField;
    private EditText nameField, durField, priceField, speedField, dataField;
    private EditText userLimitField, uploadField;
    private Spinner planTypeSpinner, expirySpinner;
    private CheckBox macBindCheck;
    private TextView countPlan, countVoucher, countActive;
    private TextView salesToday, salesMonth, salesNote, starText, starSub;
    private boolean vouchersLoaded = false;
    private android.widget.ProgressBar starBar;
    private TextView pointText;
    private TextView savedRouterName, savedRouterStatus, savedRouterMeta;
    private int activeCount = -1;
    private LinearLayout planList, voucherList, planFormCard, planHead;
    private TextView planFormTitle;
    private int currentPage = 0;
    private TextView planStatus;
    private Button planSaveBtn, planDeleteBtn;
    private ScrollView mainScroll;
    private EditText voucherSearch;
    private Spinner voucherPlanFilter;
    private ArrayAdapter<String> voucherPlanAdapter;
    private Button[] voucherTabs;
    private int voucherTab = VoucherLogic.ALL; // chip filter, ALL default
    private final List<Map<String, String>> allVouchers = new ArrayList<>();
    private static final int[] VOUCHER_CHIP_STATUS = {
            VoucherLogic.ALL, VoucherLogic.UNUSED, VoucherLogic.IN_USE,
            VoucherLogic.ONLINE, VoucherLogic.PRINTED, VoucherLogic.EXPIRED};
    private TextView voucherSubtitle, voucherCountText, selectCountText;
    private Spinner voucherBatchFilter;
    private ArrayAdapter<String> voucherBatchAdapter;
    private LinearLayout selectBar;
    private Button loadMoreBtn, selectToggleBtn;
    private boolean selectMode = false;
    private final java.util.Set<String> selectedCodes = new HashSet<>();
    private int voucherShownLimit = 60;
    private String voucherBatchSel = "";
    // Customers page (v3.4)
    private LinearLayout customerList;
    private TextView customerCountText;
    private Button[] customerChips;
    private int customerFilter = 0; // 0 all, 1 no voucher
    private final List<VoucherLogic.Client> allCustomers = new ArrayList<>();
    private int editingPlan = -1;
    private List<String> lastCodes = new ArrayList<>();
    // v3.7 Create Vouchers screen + last batch (user/pass pairs)
    private Spinner createPlanSpinner, createLoginSpinner;
    private Spinner createCodeTypeSpinner, createCodeLenSpinner;
    private Button[] createQtyChips, createTypeChips, createLenChips;
    // Chip selections live in plain fields: the old code stored them in
    // detached Spinners whose setSelection never fired a listener, so
    // tapping a chip neither highlighted it nor reliably took effect.
    private int createCodeTypeSel = VoucherLogic.CODE_ALNUM;
    private int createCodeLenSel = 1; // 6 characters default
    private ArrayAdapter<String> createPlanAdapter;
    private EditText createQtyField;
    private CheckBox createPrintCheck;
    private TextView createSubtitle, createSummary, createProgressText;
    private ProgressBar createProgressBar;
    private Button createCancelBtn, createSubmitBtn;
    private volatile boolean createCancelled = false;
    private final List<String[]> lastCreated = new ArrayList<>(); // {user,pass}
    private Pkg lastCreatedPkg = null;
    private int lastLoginType = VoucherLogic.LOGIN_SINGLE;
    private Spinner pkgSpinner, unitSpinner;
    private TextView logView, codesView;
    private LinearLayout[] pages;
    private Button[] navButtons;
    private TextView infoName, infoStatus, infoModel, infoSerial, infoVersion,
            infoRouterIp, infoTime, infoTimezone, infoWan, infoHotspot,
            infoCpuText, infoRamText, infoDown, infoUp, infoUptime;
    private ProgressBar cpuBar, ramBar;
    private LinearLayout foundList;
    private TextView wifiStatus, homeLog;
    private LinearLayout routerSettingsBox, hotspotSetupBox, logBox, voucherActionBar;
    private TextView discoveryLogView;
    private volatile int discoveryGen = 0;
    private Button cancelFindBtn;
    private final List<Button> buttons = new ArrayList<>();

    // Separate queues: a slow auto-discovery scan must never block
    // settings / voucher actions (that made every button look dead).
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final ExecutorService discoveryExecutor = Executors.newSingleThreadExecutor();
    private int busyCount = 0;
    private boolean discovering = false;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final SecureRandom random = new SecureRandom();

    private String lastShareText = "";

    // ------------------------------------------------------------------ UI

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            buildUi(savedInstanceState);
        } catch (Throwable e) {
            // Never die silently on open: show the exact error so it
            // can be photographed and fixed.
            saveCrashLog("onCreate", e);
            ScrollView sv = new ScrollView(this);
            TextView tv = new TextView(this);
            tv.setText("App ဖွင့်ရာမှာ error ဖြစ်ပါတယ်\n\n"
                    + android.util.Log.getStackTraceString(e));
            tv.setTextSize(13);
            tv.setPadding(32, 32, 32, 32);
            tv.setTextIsSelectable(true);
            sv.addView(tv);
            setContentView(sv);
        }
    }

    private void buildUi(Bundle savedInstanceState) {
        installCrashHandler();
        bindWifiNetwork();
        applyPalette();
        loadPackages();

        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackgroundColor(BG);

        // ---------- Top bar ----------
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(16), dp(6), dp(16), dp(2));
        TextView brandMark = text("MM", 13, Color.WHITE, true);
        brandMark.setGravity(Gravity.CENTER);
        GradientDrawable brandBg = new GradientDrawable();
        brandBg.setOrientation(GradientDrawable.Orientation.TL_BR);
        brandBg.setColors(new int[]{BRAND, TEAL_DARK});
        brandBg.setCornerRadius(dp(12));
        brandBg.setStroke(dp(1), GOLD);
        brandMark.setBackground(brandBg);
        brandMark.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(38)));
        top.addView(brandMark);
        LinearLayout titleCol = column();
        titleCol.setPadding(dp(11), 0, 0, 0);
        titleCol.addView(text("Mobile Master", 16, NAVY, true));
        titleCol.addView(text(tr("ဘောက်ချာ စီမံခန့်ခွဲမှု"), 11, MUTED, false));
        top.addView(titleCol);
        TextView ver = text("v" + appVersion(), 11, BLUE, true);
        ver.setBackground(surface(SKY, 999, 0));
        ver.setPadding(dp(8), dp(2), dp(8), dp(2));
        top.addView(ver);
        Button topRefresh = outlineButton("⟳", BLUE);
        topRefresh.setTextSize(18);
        topRefresh.setMinWidth(0);
        topRefresh.setPadding(0, 0, 0, 0);
        topRefresh.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
        topRefresh.setOnClickListener(v -> {
            if (currentPage == 0) fetchRouterInfo();
            else if (currentPage == 1) fetchPlansFromRouter();
            else if (currentPage == 2) fetchVouchers();
            else if (currentPage == 3) fetchCustomers();
        });
        top.addView(gap());
        top.addView(topRefresh);
        shell.addView(top);

        ScrollView scroll = new ScrollView(this);
        mainScroll = scroll;
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(4), dp(16), dp(8));
        scroll.addView(root);
        shell.addView(scroll);

        pages = new LinearLayout[6]; // 5 tabs + Create Vouchers screen
        for (int i = 0; i < 6; i++) {
            pages[i] = new LinearLayout(this);
            pages[i].setOrientation(LinearLayout.VERTICAL);
            root.addView(pages[i]);
        }

        // ================= Page 1: Router (one-screen dashboard) ====
        // v6.5: everything fits ONE screen, no scrolling on a typical
        // phone. Status card, counts, 2-column info grid, Starlink/
        // Point summary, sales line, create button. Serial/timezone/
        // uptime live in the "အသေးစိတ်" dialog (still reachable).
        LinearLayout savedCard = new LinearLayout(this);
        savedCard.setOrientation(LinearLayout.VERTICAL);
        savedCard.setPadding(dp(14), dp(9), dp(14), dp(9));
        GradientDrawable savedBg = new GradientDrawable();
        savedBg.setOrientation(GradientDrawable.Orientation.TL_BR);
        savedBg.setColors(new int[]{BRAND, Color.rgb(9, 74, 84)});
        savedBg.setCornerRadius(dp(20));
        savedBg.setStroke(dp(1), tint(GOLD, 140));
        savedCard.setBackground(savedBg);
        savedCard.setElevation(dp(3));

        LinearLayout savedTop = row();
        savedTop.setGravity(Gravity.CENTER_VERTICAL);
        TextView savedIcon = text("◉", 15, Color.rgb(255, 214, 130), true);
        savedIcon.setGravity(Gravity.CENTER);
        GradientDrawable savedIconBg = new GradientDrawable();
        savedIconBg.setColor(Color.argb(55, 255, 255, 255));
        savedIconBg.setCornerRadius(dp(14));
        savedIcon.setBackground(savedIconBg);
        savedIcon.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(38)));
        savedTop.addView(savedIcon);
        LinearLayout savedCol = column();
        savedCol.setPadding(dp(12), 0, 0, 0);
        savedRouterName = text("Mobile Master Router", 16, Color.WHITE, true);
        savedRouterName.setSingleLine(true);
        savedRouterName.setEllipsize(android.text.TextUtils.TruncateAt.END);
        savedCol.addView(savedRouterName);
        LinearLayout statusRow = row();
        savedRouterStatus = text(tr("○ Local မချိတ်ရသေးပါ"), 12, Color.WHITE, true);
        GradientDrawable statusPill = new GradientDrawable();
        statusPill.setColor(Color.argb(55, 255, 255, 255));
        statusPill.setCornerRadius(dp(999));
        savedRouterStatus.setBackground(statusPill);
        savedRouterStatus.setPadding(dp(9), dp(3), dp(9), dp(3));
        statusRow.addView(savedRouterStatus);
        infoStatus = text("", 12, Color.rgb(165, 243, 252), true);
        infoStatus.setPadding(dp(8), 0, 0, 0);
        // Not added to the row: the pill already says connected, and the
        // duplicate truncated the model/version/IP meta (v6.5 screenshot).
        savedCol.addView(statusRow);
        savedRouterMeta = text("Local IP: "
                + prefs().getString("ip", "10.10.10.1"), 12,
                Color.rgb(210, 230, 255), false);
        savedRouterMeta.setSingleLine(true);
        savedRouterMeta.setEllipsize(android.text.TextUtils.TruncateAt.END);
        savedRouterMeta.setPadding(dp(10), 0, 0, 0);
        statusRow.addView(savedRouterMeta);
        savedTop.addView(savedCol);
        savedCard.addView(savedTop);
        savedCard.setClickable(true);
        savedCard.setOnClickListener(v -> routerConnectSheet());
        pages[0].addView(savedCard);
        infoName = text("Router", 15, NAVY, true); // detached, dialog use

        pages[0].addView(spacer(5));
        LinearLayout countRow = row();
        countPlan = countCard(countRow, "Plan", BLUE);
        countRow.addView(gap());
        countVoucher = countCard(countRow, "Voucher", AMBER);
        countVoucher.setText("--"); // until first gateway fetch, never a false 0
        countRow.addView(gap());
        countActive = countCard(countRow, "Active", TEAL);
        countActive.setText("--");
        pages[0].addView(countRow);
        ((View) countActive.getParent()).setClickable(true);
        ((View) countActive.getParent()).setOnClickListener(v -> showPage(3));

        pages[0].addView(spacer(5));
        LinearLayout routerCard = card(pages[0]);
        routerCard.setPadding(dp(14), dp(8), dp(14), dp(8));
        LinearLayout infoHead = row();
        infoHead.setGravity(Gravity.CENTER_VERTICAL);
        TextView infoTitle = text(tr("Router အချက်အလက်"), 14, NAVY, true);
        infoTitle.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        infoHead.addView(infoTitle);
        Button detailBtn = outlineButton(tr("အသေးစိတ် ›"), BLUE);
        detailBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        detailBtn.setLayoutParams(new LinearLayout.LayoutParams(dp(112), dp(32)));
        detailBtn.setOnClickListener(v -> routerDetailDialog());
        infoHead.addView(detailBtn);
        routerCard.addView(infoHead);
        // 2-column grid: label (small) over value, single-line values.
        infoVersion = infoCell(routerCard, null, "RouterOS");
        infoUptime = infoCell(routerCard, infoVersion, "Uptime");
        infoRouterIp = infoCell(routerCard, null, "Router IP");
        infoWan = infoCell(routerCard, infoRouterIp, "WAN IP");
        infoHotspot = infoCell(routerCard, null, "Hotspot IP");
        infoTime = infoCell(routerCard, infoHotspot, "Router Time");
        // CPU / RAM with bars
        LinearLayout statRow = row();
        LinearLayout cpuCol = column();
        LinearLayout cpuHead = row();
        cpuHead.addView(text("CPU", 12, MUTED, true));
        infoCpuText = text("--", 13, BLUE, true);
        infoCpuText.setPadding(dp(6), 0, 0, 0);
        cpuHead.addView(infoCpuText);
        cpuCol.addView(cpuHead);
        cpuBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        cpuBar.setMax(100);
        cpuBar.getProgressDrawable().setColorFilter(BLUE,
                android.graphics.PorterDuff.Mode.SRC_IN);
        cpuCol.addView(cpuBar);
        LinearLayout ramCol = column();
        LinearLayout ramHead = row();
        ramHead.addView(text("RAM", 12, MUTED, true));
        infoRamText = text("--", 13, BLUE, true);
        infoRamText.setPadding(dp(6), 0, 0, 0);
        infoRamText.setSingleLine(true);
        infoRamText.setEllipsize(android.text.TextUtils.TruncateAt.END);
        ramHead.addView(infoRamText);
        ramCol.addView(ramHead);
        ramBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        ramBar.setMax(100);
        ramBar.getProgressDrawable().setColorFilter(TEAL,
                android.graphics.PorterDuff.Mode.SRC_IN);
        ramCol.addView(ramBar);
        statRow.addView(cpuCol);
        statRow.addView(gap());
        statRow.addView(ramCol);
        statRow.setPadding(0, dp(2), 0, 0);
        routerCard.addView(statRow);
        infoDown = infoCell(routerCard, null, tr("↓ ဝင် data"));
        infoUp = infoCell(routerCard, infoDown, tr("↑ ထွက် data"));
        // Detached values shown in the detail dialog.
        infoModel = text("--", 13, NAVY, true);
        infoSerial = text("--", 13, NAVY, true);
        infoTimezone = text("--", 13, NAVY, true);

        pages[0].addView(spacer(5));
        LinearLayout starCard = card(pages[0]);
        starCard.setPadding(dp(14), dp(8), dp(14), dp(8));
        LinearLayout starHead = row();
        starHead.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout starCol = column();
        starText = text("", 13, NAVY, true);
        starText.setMaxLines(2);
        starCol.addView(starText);
        starSub = text("", 11, MUTED, false);
        starSub.setMaxLines(2);
        starCol.addView(starSub);
        starHead.addView(starCol);
        Button dailyBtn = outlineButton(tr("ရက်စွဲ ›"), BLUE);
        dailyBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        dailyBtn.setLayoutParams(new LinearLayout.LayoutParams(dp(88), dp(34)));
        dailyBtn.setOnClickListener(v -> dailyDialog());
        Button dishBtn = outlineButton("🛰 Dish", BLUE);
        dishBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        dishBtn.setLayoutParams(new LinearLayout.LayoutParams(dp(76), dp(34)));
        dishBtn.setOnClickListener(v -> dishStatusDialog());
        starHead.addView(dishBtn);
        starHead.addView(gap());
        starHead.addView(dailyBtn);
        starCard.addView(starHead);
        starBar = new android.widget.ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        starBar.setMax(1000);
        starBar.getProgressDrawable().setColorFilter(GOLD,
                android.graphics.PorterDuff.Mode.SRC_IN);
        starCard.addView(starBar);
        pointText = text("", 11, MUTED, false);
        pointText.setMaxLines(2);
        pointText.setPadding(0, dp(2), 0, 0);
        pointText.setClickable(true);
        pointText.setOnClickListener(v -> pointsDialog());
        starCard.addView(pointText);
        starCard.setOnClickListener(v -> starlinkSettings());
        updateStarlinkCard();
        updatePointCard();

        pages[0].addView(spacer(5));
        LinearLayout homeSalesCard = card(pages[0]);
        homeSalesCard.setPadding(dp(14), dp(8), dp(14), dp(8));
        LinearLayout salesRow = row();
        salesRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout todayCol = column();
        todayCol.addView(text(tr("ဒီနေ့ ရောင်း (ကျပ်)"), 12, MUTED, true));
        salesToday = text("0", 16, TEAL, true);
        todayCol.addView(salesToday);
        salesRow.addView(todayCol);
        LinearLayout monthCol = column();
        monthCol.addView(text(tr("ဒီလ ရောင်း (ကျပ်)"), 12, MUTED, true));
        salesMonth = text("0", 16, BLUE, true);
        monthCol.addView(salesMonth);
        salesRow.addView(monthCol);
        Button csvBtn = outlineButton(tr("CSV ပို့"), BLUE);
        csvBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        csvBtn.setLayoutParams(new LinearLayout.LayoutParams(dp(88), dp(38)));
        csvBtn.setOnClickListener(v -> shareSalesCsv());
        salesRow.addView(csvBtn);
        homeSalesCard.addView(salesRow);
        salesNote = text("", 11, MUTED, false);
        salesNote.setSingleLine(true);
        salesNote.setEllipsize(android.text.TextUtils.TruncateAt.END);
        homeSalesCard.addView(salesNote);

        pages[0].addView(spacer(5));
        Button homeCreate = bigButton(tr("+ ဘောက်ချာ ထုတ်မယ်"), BLUE);
        homeCreate.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50)));
        homeCreate.setOnClickListener(v -> openCreateVouchers());
        pages[0].addView(homeCreate);

        // ================= Page 2: Plan =================
        planHead = new LinearLayout(this);
        planHead.setOrientation(LinearLayout.HORIZONTAL);
        planHead.setGravity(Gravity.CENTER_VERTICAL);
        TextView planTitle = text(tr("Hotspot ပလန်များ"), 17, NAVY, true);
        planTitle.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        planHead.addView(planTitle);
        Button planRefresh = outlineButton("⟳", BLUE);
        planRefresh.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20);
        planRefresh.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(52)));
        planRefresh.setOnClickListener(v -> fetchPlansFromRouter());
        planHead.addView(planRefresh);
        planHead.addView(gap());
        Button newPlanBtn = bigButton(tr("+ ပလန်အသစ်"), BLUE);
        newPlanBtn.setLayoutParams(new LinearLayout.LayoutParams(dp(172), dp(52)));
        newPlanBtn.setOnClickListener(v -> openNewPlanForm());
        planHead.addView(newPlanBtn);
        pages[1].addView(planHead);
        pages[1].addView(spacer(8));
        // Form FIRST (above the list): in v2.1 it sat below 7 plan cards,
        // so tapping "+ ပလန်အသစ်" opened it off-screen and looked dead.
        planFormCard = card(pages[1]);
        planFormCard.setVisibility(View.GONE);
        LinearLayout g3 = planFormCard;
        LinearLayout formHead = row();
        formHead.setGravity(Gravity.CENTER_VERTICAL);
        Button formBack = outlineButton("‹", BLUE);
        formBack.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 22);
        formBack.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
        formBack.setOnClickListener(v -> closePlanForm());
        formHead.addView(formBack);
        planFormTitle = text(tr("ပလန်အသစ်"), 16, NAVY, true);
        planFormTitle.setPadding(dp(12), 0, 0, 0);
        formHead.addView(planFormTitle);
        g3.addView(formHead);
        planStatus = text("", 13, RED, false);
        planStatus.setVisibility(View.GONE);
        g3.addView(planStatus);
        g3.addView(sectionLabel(tr("ပလန်အချက်အလက်")));
        g3.addView(label(tr("ပလန်အမည် (ဥပမာ — 1day)")));
        nameField = field("", InputType.TYPE_CLASS_TEXT);
        nameField.setHint(tr("ဥပမာ - 1day"));
        g3.addView(nameField);
        LinearLayout userPriceRow = row();
        LinearLayout userCol2 = column();
        userCol2.addView(label(tr("Code တစ်ခု = device တစ်လုံး")));
        userLimitField = field("1", InputType.TYPE_CLASS_NUMBER);
        userLimitField.setEnabled(false);
        userLimitField.setTextColor(BLUE);
        userLimitField.setTypeface(Typeface.DEFAULT_BOLD);
        userLimitField.setGravity(Gravity.CENTER);
        userCol2.addView(userLimitField);
        LinearLayout priceCol = column();
        priceCol.addView(label(tr("ဈေးနှုန်း (ကျပ်)")));
        priceField = field("", InputType.TYPE_CLASS_NUMBER);
        priceField.setHint(tr("ဥပမာ - 3000"));
        priceCol.addView(priceField);
        userPriceRow.addView(userCol2);
        userPriceRow.addView(gap());
        userPriceRow.addView(priceCol);
        g3.addView(userPriceRow);
        g3.addView(sectionLabel(tr("ပလန်အမျိုးအစားနှင့် ကန့်သတ်ချက်")));
        g3.addView(label(tr("အမျိုးအစား ရွေးပါ")));
        planTypeSpinner = boxedSpinner(new String[]{
                tr("အချိန် + Data"), tr("အချိန်သီးသန့်"), tr("Data သီးသန့်")});
        g3.addView(planTypeSpinner);
        g3.addView(label(tr("သက်တမ်းကုန်မည့်ပုံစံ")));
        expirySpinner = boxedSpinner(new String[]{
                tr("သက်တမ်း (ပထမဝင်ချိန်မှ ရက်စွဲနဲ့ ကုန်မယ်)"),
                tr("သုံးချိန် (ချိတ်ထားချိန်ပဲ တွက်မယ်)")});
        g3.addView(expirySpinner);
        LinearLayout durRow = row();
        LinearLayout durCol = column();
        durCol.addView(label(tr("သက်တမ်း (ဂဏန်း)")));
        durField = field("1", InputType.TYPE_CLASS_NUMBER);
        durField.setHint(tr("ဥပမာ - 1"));
        durCol.addView(durField);
        LinearLayout unitCol = column();
        unitCol.addView(label(tr("နာရီ / ရက် ရွေးပါ")));
        unitSpinner = boxedSpinner(new String[]{tr("ရက်"), tr("နာရီ")});
        unitCol.addView(unitSpinner);
        durRow.addView(durCol);
        durRow.addView(gap());
        durRow.addView(unitCol);
        g3.addView(durRow);
        g3.addView(label("Data (GB)"));
        dataField = field("5", InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        dataField.setHint(tr("ဥပမာ - 5"));
        g3.addView(dataField);
        g3.addView(sectionLabel(tr("အမြန်နှုန်း ကန့်သတ်ချက်များ")));
        LinearLayout speedRow = row();
        LinearLayout downCol2 = column();
        downCol2.addView(label("Download (Mbps)"));
        speedField = field("5", InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        speedField.setHint(tr("ဥပမာ - 5"));
        downCol2.addView(speedField);
        LinearLayout upCol2 = column();
        upCol2.addView(label("Upload (Mbps)"));
        uploadField = field("5", InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        uploadField.setHint(tr("ဥပမာ - 5"));
        upCol2.addView(uploadField);
        speedRow.addView(downCol2);
        speedRow.addView(gap());
        speedRow.addView(upCol2);
        g3.addView(speedRow);
        g3.addView(sectionLabel(tr("အဆင့်မြင့်ဆက်တင်များ")));
        macBindCheck = new CheckBox(this);
        macBindCheck.setText(tr("Device တွဲထားမယ် (အမြဲ ဖွင့်)"));
        macBindCheck.setEnabled(false);
        macBindCheck.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        macBindCheck.setTextColor(NAVY);
        macBindCheck.setChecked(true);
        macBindCheck.setPadding(0, dp(8), 0, dp(8));
        g3.addView(macBindCheck);
        g3.addView(note(tr("ပထမဆုံး ချိတ်တဲ့ device နဲ့ code ကို တွဲထားပါမယ်။")));
        g3.addView(spacer(10));
        picker(durField, tr("အချိန်"),
                new String[]{tr("၁ နာရီ"), tr("၃ နာရီ"), tr("၄ နာရီ"), tr("၁ ရက်"), tr("၃ ရက်"), tr("၇ ရက်"), tr("၃၀ ရက်")},
                new String[]{"1h", "3h", "4h", "1", "3", "7", "30"});
        picker(dataField, "Data",
                new String[]{tr("အကန့်အသတ်မရှိ"), "500 MB", "1 GB", "2 GB", "5 GB", "10 GB"},
                new String[]{"0", "0.5", "1", "2", "5", "10"});
        String[] speeds = {"1", "2", "3", "5", "10", "20"};
        String[] mbps = {"1 Mbps", "2 Mbps", "3 Mbps", "5 Mbps", "10 Mbps", "20 Mbps"};
        picker(speedField, "Download speed", mbps, speeds);
        picker(uploadField, "Upload speed", mbps, speeds);
        planSaveBtn = bigButton(tr("သိမ်းမည်"), BLUE);
        planSaveBtn.setOnClickListener(v -> addOwnPackage());
        g3.addView(planSaveBtn);
        g3.addView(spacer(8));
        Button planCancelBtn = outlineButton(tr("မလုပ်တော့ပါ"), MUTED);
        planCancelBtn.setOnClickListener(v -> closePlanForm());
        g3.addView(planCancelBtn);
        g3.addView(spacer(8));
        planDeleteBtn = outlineButton(tr("ဒီပလန် ဖျက်မယ်"), RED);
        planDeleteBtn.setOnClickListener(v -> deleteSelectedPackage());
        planDeleteBtn.setVisibility(View.GONE);
        g3.addView(planDeleteBtn);
        pages[1].addView(spacer(8));

        planList = new LinearLayout(this);
        planList.setOrientation(LinearLayout.VERTICAL);
        pages[1].addView(planList);

        // ================= Page 3: Voucher =================
        LinearLayout voucherHead = row();
        voucherHead.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout voucherTitleCol = column();
        voucherTitleCol.addView(text(tr("ဘောက်ချာများ"), 17, NAVY, true));
        voucherSubtitle = text(wifiName(), 12, MUTED, false);
        voucherTitleCol.addView(voucherSubtitle);
        voucherHead.addView(voucherTitleCol);
        selectToggleBtn = outlineButton("☑", BLUE);
        selectToggleBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        selectToggleBtn.setLayoutParams(new LinearLayout.LayoutParams(dp(46), dp(46)));
        selectToggleBtn.setOnClickListener(v -> {
            selectMode = !selectMode;
            if (!selectMode) selectedCodes.clear();
            renderVouchers();
        });
        voucherHead.addView(selectToggleBtn);
        voucherHead.addView(gap());
        Button voucherRefresh = outlineButton("⟳", BLUE);
        voucherRefresh.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20);
        voucherRefresh.setLayoutParams(new LinearLayout.LayoutParams(dp(46), dp(46)));
        voucherRefresh.setOnClickListener(v -> fetchVouchers());
        voucherHead.addView(voucherRefresh);
        pages[2].addView(voucherHead);
        pages[2].addView(spacer(6));
        voucherSearch = field("", InputType.TYPE_CLASS_TEXT);
        voucherSearch.setHint(tr("Code / ပလန် ဖြင့် စစ်မည်..."));
        voucherSearch.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence c, int a, int b, int d) { }
            public void onTextChanged(CharSequence c, int a, int b, int d) {
                voucherShownLimit = 60;
                renderVouchers();
            }
            public void afterTextChanged(Editable e) { }
        });
        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        voucherSearch.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        searchRow.addView(voucherSearch);
        Button clearSearch = outlineButton("✕", RED);
        clearSearch.setLayoutParams(new LinearLayout.LayoutParams(
                dp(46), dp(46)));
        clearSearch.setOnClickListener(v -> voucherSearch.setText(""));
        searchRow.addView(gap());
        searchRow.addView(clearSearch);
        pages[2].addView(searchRow);
        pages[2].addView(spacer(6));
        // Status chips, horizontally scrollable like the screenshot.
        HorizontalScrollView chipScroll = new HorizontalScrollView(this);
        chipScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] chipNames = {tr("အားလုံး"), tr("မသုံးရသေး"), tr("သုံးနေဆဲ"),
                tr("အခု Online"), tr("ထုတ်ပြီး"), tr("သက်တမ်းကုန်")};
        voucherTabs = new Button[chipNames.length];
        for (int i = 0; i < chipNames.length; i++) {
            final int idx = i;
            Button t = new Button(this);
            t.setText(chipNames[i]);
            t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            t.setAllCaps(false);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setPadding(dp(10), 0, dp(10), 0);
            t.setMinWidth(0);
            t.setMinimumWidth(0);
            LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(44));
            chipLp.setMargins(0, 0, dp(8), 0);
            t.setLayoutParams(chipLp);
            t.setOnClickListener(v -> {
                voucherTab = VOUCHER_CHIP_STATUS[idx];
                voucherShownLimit = 60;
                renderVouchers();
            });
            voucherTabs[i] = t;
            chipRow.addView(t);
        }
        chipScroll.addView(chipRow);
        pages[2].addView(chipScroll);
        pages[2].addView(spacer(6));
        LinearLayout filterRow = row();
        voucherPlanFilter = new Spinner(this);
        styleSpinner(voucherPlanFilter);
        voucherPlanFilter.setLayoutParams(new LinearLayout.LayoutParams(
                0, dp(46), 1f));
        voucherPlanAdapter = coloredAdapter(voucherPlanLabels());
        voucherPlanFilter.setAdapter(voucherPlanAdapter);
        voucherPlanFilter.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    public void onItemSelected(AdapterView<?> p, View v, int i, long id) {
                        voucherShownLimit = 60;
                        renderVouchers();
                    }
                    public void onNothingSelected(AdapterView<?> p) { }
                });
        filterRow.addView(voucherPlanFilter);
        filterRow.addView(gap());
        voucherBatchFilter = new Spinner(this);
        styleSpinner(voucherBatchFilter);
        voucherBatchFilter.setLayoutParams(new LinearLayout.LayoutParams(
                0, dp(46), 1f));
        voucherBatchAdapter = coloredAdapter(batchLabels());
        voucherBatchFilter.setAdapter(voucherBatchAdapter);
        voucherBatchFilter.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    public void onItemSelected(AdapterView<?> p, View v, int i, long id) {
                        voucherBatchSel = i <= 0 ? ""
                                : String.valueOf(p.getItemAtPosition(i));
                        voucherShownLimit = 60;
                        renderVouchers();
                    }
                    public void onNothingSelected(AdapterView<?> p) { }
                });
        filterRow.addView(voucherBatchFilter);
        pages[2].addView(filterRow);
        pages[2].addView(spacer(6));
        voucherCountText = text(tr("ဘောက်ချာ ၀ ခု"), 12, MUTED, false);
        pages[2].addView(voucherCountText);
        pages[2].addView(spacer(6));
        // Multi-select bar (hidden until ☑ tapped)
        selectBar = new LinearLayout(this);
        selectBar.setOrientation(LinearLayout.VERTICAL);
        selectCountText = text(tr("ရွေးထားတာ ၀ ခု"), 14, NAVY, true);
        selectBar.addView(selectCountText);
        selectBar.addView(spacer(6));
        LinearLayout selectBtnRow = row();
        Button selDelete = outlineButton(tr("🗑 ဖျက်မယ်"), RED);
        selDelete.setLayoutParams(new LinearLayout.LayoutParams(0, dp(48), 1f));
        selDelete.setOnClickListener(v -> confirmSelectedDelete());
        selectBtnRow.addView(selDelete);
        selectBtnRow.addView(gap());
        Button selShare = outlineButton(tr("Share ပို့မယ်"), BLUE);
        selShare.setLayoutParams(new LinearLayout.LayoutParams(0, dp(48), 1f));
        selShare.setOnClickListener(v -> shareSelected());
        selectBtnRow.addView(selShare);
        selectBtnRow.addView(gap());
        Button selPrint = outlineButton(tr("Print ထုတ်မယ်"), TEAL);
        selPrint.setLayoutParams(new LinearLayout.LayoutParams(0, dp(48), 1f));
        selPrint.setOnClickListener(v -> printSelected());
        selectBtnRow.addView(selPrint);
        selectBar.addView(selectBtnRow);
        selectBar.setVisibility(View.GONE);
        pages[2].addView(selectBar);
        pages[2].addView(spacer(4));
        Button bulkCleanBtn = outlineButton(
                tr("🗑  သက်တမ်းကုန် / သုံးပြီး ဘောက်ချာများ ရှင်းမယ်"), RED);
        bulkCleanBtn.setOnClickListener(v -> bulkDeleteDialog());
        pages[2].addView(bulkCleanBtn);
        pages[2].addView(spacer(6));
        Button legacyExpBtn = outlineButton(
                tr("⏳  Code အဟောင်းတွေကို ကုန်ဆုံးရက် ထည့်မယ်"), AMBER);
        legacyExpBtn.setOnClickListener(v -> legacyExpiryDialog());
        pages[2].addView(legacyExpBtn);
        pages[2].addView(spacer(6));
        Button resyncBtn = outlineButton(
                tr("🔄  Router မှာ မရှိတဲ့ code စစ်မယ်"), TEAL);
        resyncBtn.setOnClickListener(v -> resyncMissingDialog());
        pages[2].addView(resyncBtn);
        pages[2].addView(spacer(6));
        voucherList = new LinearLayout(this);
        voucherList.setOrientation(LinearLayout.VERTICAL);
        pages[2].addView(voucherList);
        loadMoreBtn = outlineButton(tr("နောက်ထပ် ပြမယ်"), BLUE);
        loadMoreBtn.setVisibility(View.GONE);
        loadMoreBtn.setOnClickListener(v -> {
            voucherShownLimit += 60;
            renderVouchers();
        });
        pages[2].addView(loadMoreBtn);
        pages[2].addView(spacer(6));
        // v3.9: compact action group fixed on the Voucher page —
        // create / Print / design, similar actions together.
        LinearLayout voucherBtnRow = row();
        Button newVoucherBtn = bigButton(tr("+ ထုတ်မယ်"), BLUE);
        newVoucherBtn.setLayoutParams(new LinearLayout.LayoutParams(
                0, dp(52), 1f));
        newVoucherBtn.setOnClickListener(v -> openCreateVouchers());
        voucherBtnRow.addView(newVoucherBtn);
        voucherBtnRow.addView(gap());
        Button printVoucherBtn = bigButton("🖨 Print", TEAL);
        printVoucherBtn.setLayoutParams(new LinearLayout.LayoutParams(
                0, dp(52), 1.1f));
        printVoucherBtn.setOnClickListener(v -> printFromVoucherPage());
        voucherBtnRow.addView(printVoucherBtn);
        voucherBtnRow.addView(gap());
        Button designVoucherBtn = bigButton(tr("🎨 ဒီဇိုင်း"), AMBER);
        designVoucherBtn.setLayoutParams(new LinearLayout.LayoutParams(
                0, dp(52), 1f));
        designVoucherBtn.setOnClickListener(v -> designDialog());
        voucherBtnRow.addView(designVoucherBtn);
        voucherActionBar = voucherBtnRow;
        voucherActionBar.setPadding(dp(12), dp(4), dp(12), dp(4));
        voucherActionBar.setBackgroundColor(BG);
        voucherActionBar.setVisibility(View.GONE);

        // Generation fields live on the Create screen (openCreateVouchers);
        // these detached fields keep existing logic/selection working.
        pkgSpinner = new Spinner(this);
        pkgAdapter = coloredAdapter(packageLabels());
        pkgSpinner.setAdapter(pkgAdapter);
        qtyField = field("10", InputType.TYPE_CLASS_NUMBER);
        codesView = insetText("", 14);
        codesView.setTypeface(Typeface.MONOSPACE);


        // ================= Page 6: Create Vouchers (v3.7) =================
        // Clean full-screen form like Master Soe's screenshots, Burmese.
        LinearLayout createHead = row();
        createHead.setGravity(Gravity.CENTER_VERTICAL);
        Button createBack = outlineButton("‹", BLUE);
        createBack.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 22);
        createBack.setLayoutParams(new LinearLayout.LayoutParams(dp(46), dp(46)));
        createBack.setOnClickListener(v -> showPage(2));
        createHead.addView(createBack);
        LinearLayout createTitleCol = column();
        createTitleCol.setPadding(dp(12), 0, 0, 0);
        createTitleCol.addView(text(tr("ဘောက်ချာ ထုတ်မယ်"), 17, NAVY, true));
        createSubtitle = text(wifiName(), 12, MUTED, false);
        createTitleCol.addView(createSubtitle);
        createHead.addView(createTitleCol);
        pages[5].addView(createHead);
        pages[5].addView(spacer(6));

        // v6.4: two grouped cards, chips instead of extra spinners,
        // one-line portal note (login is always code-only now).
        LinearLayout createPlanCard = card(pages[5]);
        createPlanCard.addView(label(tr("ပလန် ရွေးပါ")));
        createPlanSpinner = new Spinner(this);
        styleSpinner(createPlanSpinner);
        createPlanAdapter = coloredAdapter(createPlanLabels());
        createPlanSpinner.setAdapter(createPlanAdapter);
        createPlanCard.addView(createPlanSpinner);
        createSummary = text("", 13, NAVY, true);
        createSummary.setLineSpacing(0, 1.3f);
        createSummary.setPadding(0, dp(8), 0, 0);
        createSummary.setVisibility(View.GONE);
        createPlanCard.addView(createSummary);
        TextView portalNote = note(tr("Portal မှာ Code တစ်ကွက်တည်းနဲ့ ဝင်ရပါမယ်။"));
        portalNote.setPadding(0, dp(6), 0, 0);
        createPlanCard.addView(portalNote);
        // Detached: login type is fixed code-only; kept for logic refs.
        createLoginSpinner = boxedSpinner(new String[]{
                tr("ဘောက်ချာ Code တခုတည်း")});

        pages[5].addView(spacer(8));
        LinearLayout createCodeCard = card(pages[5]);
        createCodeCard.addView(label(tr("အရေအတွက်")));
        LinearLayout qtyQuickRow = row();
        createQtyField = field("1", InputType.TYPE_CLASS_NUMBER);
        createQtyField.setHint("10");
        createQtyField.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams qtyLp = new LinearLayout.LayoutParams(
                dp(78), dp(48));
        qtyLp.setMargins(0, 0, dp(8), 0);
        createQtyField.setLayoutParams(qtyLp);
        createQtyField.addTextChangedListener(
                new android.text.TextWatcher() {
                    public void beforeTextChanged(CharSequence c, int a,
                            int b, int d) { }
                    public void onTextChanged(CharSequence c, int a,
                            int b, int d) { }
                    public void afterTextChanged(
                            android.text.Editable e) {
                        updateCreateSummary();
                    }
                });
        qtyQuickRow.addView(createQtyField);
        int[] quickQtys = {10, 50, 100, 500};
        createQtyChips = new Button[quickQtys.length];
        for (int i = 0; i < quickQtys.length; i++) {
            final int qty = quickQtys[i];
            Button qb = outlineButton(String.valueOf(qty), BLUE);
            LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(
                    0, dp(48), 1f);
            if (i < quickQtys.length - 1) qlp.setMargins(0, 0, dp(8), 0);
            qb.setLayoutParams(qlp);
            qb.setOnClickListener(v -> {
                createQtyField.setText(String.valueOf(qty));
                createQtyField.setError(null);
                updateCreateSummary();
            });
            createQtyChips[i] = qb;
            qtyQuickRow.addView(qb);
        }
        createCodeCard.addView(qtyQuickRow);

        createCodeTypeSpinner = boxedSpinner(new String[]{
                tr("ဂဏန်းပဲ"), tr("စာလုံးနဲ့ ဂဏန်း"), tr("စာလုံးပဲ")});
        createCodeTypeSpinner.setSelection(VoucherLogic.CODE_ALNUM);
        createCodeCard.addView(label(tr("Code အမျိုးအစား (0/O, 1/I/L မသုံးပါ)")));
        createTypeChips = chipRow(createCodeCard,
                new String[]{tr("ဂဏန်းပဲ"), tr("စာလုံး+ဂဏန်း"), tr("စာလုံးပဲ")},
                idx -> { createCodeTypeSel = idx; updateCreateSummary(); });

        createCodeLenSpinner = boxedSpinner(new String[]{
                tr("4 လုံး"), tr("6 လုံး"), tr("8 လုံး"), tr("10 လုံး")});
        createCodeLenSpinner.setSelection(1); // 6 characters default
        createCodeCard.addView(label(tr("Code အရှည်")));
        createLenChips = chipRow(createCodeCard,
                new String[]{tr("4 လုံး"), tr("6 လုံး"), tr("8 လုံး"), tr("10 လုံး")},
                idx -> { createCodeLenSel = idx; updateCreateSummary(); });

        pages[5].addView(spacer(8));
        LinearLayout printRow = new LinearLayout(this);
        printRow.setOrientation(LinearLayout.HORIZONTAL);
        printRow.setGravity(Gravity.CENTER_VERTICAL);
        printRow.setMinimumHeight(dp(48));
        printRow.setPadding(dp(12), dp(6), dp(12), dp(6));
        GradientDrawable printBg = new GradientDrawable();
        printBg.setColor(CARD);
        printBg.setCornerRadius(dp(16));
        printBg.setStroke(dp(1), LINE);
        printRow.setBackground(printBg);
        createPrintCheck = new CheckBox(this);
        printRow.addView(createPrintCheck);
        TextView printLab = text(tr("ထုတ်ပြီးရင် Print ထုတ်မယ်"), 14, TEXT, false);
        printLab.setPadding(dp(8), 0, 0, 0);
        printRow.addView(printLab);
        printRow.setClickable(true);
        printRow.setOnClickListener(v ->
                createPrintCheck.setChecked(!createPrintCheck.isChecked()));
        pages[5].addView(printRow);

        createProgressText = note("");
        createProgressText.setPadding(0, dp(12), 0, dp(6));
        createProgressText.setVisibility(View.GONE);
        pages[5].addView(createProgressText);
        createProgressBar = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        createProgressBar.setVisibility(View.GONE);
        pages[5].addView(createProgressBar);
        pages[5].addView(spacer(6));
        createCancelBtn = outlineButton(tr("ထုတ်တာ ရပ်မယ်"), RED);
        createCancelBtn.setVisibility(View.GONE);
        createCancelBtn.setOnClickListener(v -> {
            createCancelled = true;
            createProgressText.setText(tr("ရပ်နေပါတယ်… ထုတ်ပြီးသားတွေကို သိမ်းထားပါမယ်။"));
        });
        pages[5].addView(createCancelBtn);
        pages[5].addView(spacer(8));
        createSubmitBtn = bigButton(tr("ဘောက်ချာ ထုတ်မယ်"), BLUE);
        createSubmitBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
        createSubmitBtn.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));
        createSubmitBtn.setOnClickListener(v -> generateVouchers());
        pages[5].addView(createSubmitBtn);
        pages[5].addView(spacer(8));
        AdapterView.OnItemSelectedListener createSummaryListener =
                new AdapterView.OnItemSelectedListener() {
                    public void onItemSelected(AdapterView<?> p, View v,
                                               int i, long id) {
                        updateCreateSummary();
                    }
                    public void onNothingSelected(AdapterView<?> p) { }
                };
        createPlanSpinner.setOnItemSelectedListener(createSummaryListener);
        createLoginSpinner.setOnItemSelectedListener(createSummaryListener);
        createCodeTypeSpinner.setOnItemSelectedListener(createSummaryListener);
        createCodeLenSpinner.setOnItemSelectedListener(createSummaryListener);
        createQtyField.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence c, int a, int b, int d) { }
            public void onTextChanged(CharSequence c, int a, int b, int d) {
                updateCreateSummary();
            }
            public void afterTextChanged(Editable e) { }
        });

        // ================= Page 4: Customers =================
        LinearLayout customerHead = row();
        customerHead.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout customerTitleCol = column();
        customerTitleCol.addView(text(tr("ဖောက်သည်များ"), 17, NAVY, true));
        customerCountText = text(tr("အခု ၀ ယောက် ချိတ်ထားပါတယ်"), 12, MUTED, false);
        customerTitleCol.addView(customerCountText);
        customerHead.addView(customerTitleCol);
        Button customerRefresh = outlineButton("⟳", BLUE);
        customerRefresh.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20);
        customerRefresh.setLayoutParams(new LinearLayout.LayoutParams(dp(46), dp(46)));
        customerRefresh.setOnClickListener(v -> fetchCustomers());
        customerHead.addView(customerRefresh);
        pages[3].addView(customerHead);
        pages[3].addView(spacer(8));
        LinearLayout custChipRow = new LinearLayout(this);
        custChipRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] custChipNames = {tr("အားလုံး"), tr("ဘောက်ချာ မရှိသူ")};
        customerChips = new Button[custChipNames.length];
        for (int i = 0; i < custChipNames.length; i++) {
            final int idx = i;
            Button t = new Button(this);
            t.setText(custChipNames[i]);
            t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            t.setAllCaps(false);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setPadding(dp(12), 0, dp(12), 0);
            t.setMinWidth(0);
            t.setMinimumWidth(0);
            LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(44));
            chipLp.setMargins(0, 0, dp(8), 0);
            t.setLayoutParams(chipLp);
            t.setOnClickListener(v -> { customerFilter = idx; renderCustomers(); });
            customerChips[i] = t;
            custChipRow.addView(t);
        }
        pages[3].addView(custChipRow);
        pages[3].addView(spacer(8));
        LinearLayout quickCard = card(pages[3]);
        quickCard.addView(text(tr("အမြန် လုပ်ဆောင်ချက်"), 14, NAVY, true));
        quickCard.addView(spacer(6));
        LinearLayout quickRow = row();
        quickRow.addView(quickAction("👤", tr("Online\nသုံးသူများ"),
                v -> quickCustomers(0)));
        quickRow.addView(quickAction("🚫", tr("ပိတ်ထားသော\ndevice"),
                v -> quickCustomers(1)));
        quickRow.addView(quickAction("🔓", tr("ဘောက်ချာမလိုဘဲ\nခွင့်ပြုထားသူ"),
                v -> quickCustomers(2)));
        quickRow.addView(quickAction("🕐", tr("Speed\nကန့်သတ်ချက်"),
                v -> quickCustomers(3)));
        quickCard.addView(quickRow);
        pages[3].addView(spacer(8));
        customerList = new LinearLayout(this);
        customerList.setOrientation(LinearLayout.VERTICAL);
        pages[3].addView(customerList);

        // ================= Page 5: Settings =================
        // v4.0: similar functions grouped in their proper places,
        // each group its own compact card with a small header.
        pages[4].addView(text(tr("ဆက်တင်များ"), 17, NAVY, true));
        pages[4].addView(groupHeader("Router / Hotspot"));
        LinearLayout menuCard = card(pages[4]);
        menuRow(menuCard, "◎", BLUE, tr("Router ချိတ်ရန်"), v -> routerConnectDialog());
        menuRow(menuCard, "⌂", AMBER, tr("Hotspot ဆောက်ရန်"), v -> hotspotSetupDialog());
        menuRow(menuCard, "◉", BLUE, tr("အကောင့်အချက်အလက်"), v -> accountDialog());
        menuRow(menuCard, "▤", TEAL, "Router Identity", v -> identityDialog());
        menuRow(menuCard, "⚙", SLATE, tr("Router ဆက်တင်များ"),
                v -> routerSettingsDialog());
        menuRow(menuCard, "🔐", TEAL, "API-SSL (8729)",
                v -> apiSslDialog());
        menuRow(menuCard, "⚖", Color.rgb(139, 92, 246), "Load Balance",
                v -> loadBalanceDialog());
        menuRow(menuCard, "⏳", BLUE, tr("Code ၁ခု · Device ၁လုံး + သက်တမ်း"),
                v -> expiryDialog());
        menuRow(menuCard, "⬢", RED, "Hotspot Share Protection",
                v -> shareProtectionDialog());
        menuRow(menuCard, "⬣", BLUE, "Bypass Protection", v -> bypassDialog());
        menuRow(menuCard, "▣", Color.rgb(14, 165, 233), "Client Isolation",
                v -> clientIsolationDialog());
        menuRow(menuCard, "🌐", Color.rgb(139, 92, 246), "Remote Access",
                v -> remoteAccessDialog());
        menuRow(menuCard, "☁", BLUE, "Cloud Setup", v -> cloudDialog());

        pages[4].addView(groupHeader(tr("ရောင်းချမှု / ဖောက်သည်")));
        LinearLayout salesCard = card(pages[4]);
        menuRow(salesCard, "◈", AMBER, tr("ငွေစာရင်း"), v -> salesDialog());
        menuRow(salesCard, "▥", TEAL, tr("ဒေတာအသုံးပြုမှု"), v -> dataUsageDialog());
        menuRow(salesCard, "◎", Color.rgb(99, 102, 241), "Network Topology",
                v -> topologyDialog());
        menuRow(salesCard, "👥", TEAL, tr("ဖောက်သည်များ (Customers)"),
                v -> showPage(3));

        pages[4].addView(groupHeader("Printer"));
        LinearLayout printerCard = card(pages[4]);
        menuRow(printerCard, "🖨", BLUE, tr("Printer ချိတ်ဆက်ရန်"), v -> printerDialog());
        menuRow(printerCard, "🎨", TEAL, tr("ဘောက်ချာ ဒီဇိုင်း"), v -> designDialog());
        menuRow(printerCard, "▦", AMBER, tr("ထုတ်မည့် ဆက်တင်များ"), v -> printSettingsDialog());

        pages[4].addView(groupHeader("Portal / Login"));
        LinearLayout portalCard = card(pages[4]);
        menuRow(portalCard, "◐", Color.rgb(168, 85, 247), "Portal Theme",
                v -> portalDialog());

        pages[4].addView(groupHeader("App"));
        LinearLayout appCard = card(pages[4]);
        menuRow(appCard, "🔒", BLUE, tr("App PIN သတ်မှတ်ရန်"), v -> setPinDialog());
        menuRow(appCard, "◎", Color.rgb(14, 165, 233), tr("ဘာသာစကား"),
                v -> languageDialog());
        menuRow(appCard, "🌙", Color.rgb(99, 102, 241),
                tr("အမှောင် / အလင်း ပုံစံ"), v -> darkModeDialog());
        menuRow(appCard, "≡", SLATE, tr("မှတ်တမ်း"), v -> logDialog());
        menuRow(appCard, "ℹ", MUTED, tr("App အကြောင်း"), v -> aboutDialog());

        pages[4].addView(spacer(10));
        LinearLayout shutdownCard = card(pages[4]);
        menuRow(shutdownCard, "⏻", RED, "Shutdown", v -> shutdownDialog());
        pages[4].addView(spacer(10));

        LinearLayout detached1 = new LinearLayout(this);
        detached1.setOrientation(LinearLayout.VERTICAL);
        LinearLayout g1 = group(detached1, "◎", tr("Router ချိတ်ရန်"), "", TEAL);
        routerSettingsBox = g1;
        g1.addView(label("Router IP"));
        ipField = field("10.10.10.1", InputType.TYPE_CLASS_TEXT);
        g1.addView(ipField);
        LinearLayout userPassRow = row();
        LinearLayout userCol = column();
        userCol.addView(label("Username"));
        userField = field("admin", InputType.TYPE_CLASS_TEXT);
        userCol.addView(userField);
        LinearLayout passCol = column();
        passCol.addView(label("Password"));
        passField = field("", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        passField.setHint("Password");
        passCol.addView(passField);
        userPassRow.addView(userCol);
        userPassRow.addView(gap());
        userPassRow.addView(passCol);
        g1.addView(userPassRow);
        loadRouterPrefs();
        g1.addView(note(tr("Password မထည့်ရင် ချိတ်မရပါ။")));
        g1.addView(spacer(10));
        Button findBtn = bigButton(tr("Router အလိုအလျောက် ရှာမယ်"), BLUE);
        findBtn.setOnClickListener(v -> discoverRouters(true));
        g1.addView(findBtn);
        g1.addView(spacer(6));
        cancelFindBtn = outlineButton(tr("ရှာတာ ရပ်မယ်"), RED);
        cancelFindBtn.setOnClickListener(v -> { discoveryGen++; discovering=false; toast(tr("Router ရှာတာ ရပ်လိုက်ပါပြီ")); setDiscoveryLog(tr("⏹ Router ရှာတာ ရပ်လိုက်ပါပြီ။")); });
        g1.addView(cancelFindBtn);
        foundList = new LinearLayout(this);
        foundList.setOrientation(LinearLayout.VERTICAL);
        g1.addView(foundList);
        discoveryLogView = insetText("", 12);
        discoveryLogView.setVisibility(View.GONE);
        g1.addView(discoveryLogView);
        g1.addView(spacer(8));
        Button testBtn = bigButton(tr("Router ချိတ်စမ်းမယ်"), TEAL);
        testBtn.setOnClickListener(v -> testConnection());
        g1.addView(testBtn);
        g1.addView(spacer(8));
        Button diagBtn = outlineButton(tr("ချိတ်ဆက်မှု အကုန်စစ်မယ်"), BLUE);
        diagBtn.setOnClickListener(v -> runDiagnostics());
        g1.addView(diagBtn);
        g1.addView(spacer(4));
        pages[4].addView(spacer(10));

        LinearLayout detached2 = new LinearLayout(this);
        detached2.setOrientation(LinearLayout.VERTICAL);
        LinearLayout g2 = group(detached2, "⌂", tr("Hotspot ဆောက်ရန်"), "", AMBER);
        hotspotSetupBox = g2;
        Button setupBtn = bigButton(tr("Hotspot အလိုအလျောက် ဆောက်မယ်"), AMBER);
        setupBtn.setOnClickListener(v -> runSetup());
        g2.addView(setupBtn);
        g2.addView(spacer(8));
        g2.addView(note(tr("Hotspot ရှိပြီးသားဆိုရင် အသစ် ထပ်မဆောက်ပါ။")));
        g2.addView(spacer(8));
        Button backupBtn = outlineButton(tr("Router Backup သိမ်းမယ်"), BLUE);
        backupBtn.setOnClickListener(v -> withClient(tr("Backup သိမ်းနေပါတယ်"), client -> {
            StringBuilder sb = new StringBuilder();
            appendLog(sb, tr("✓ Router ထဲမှာ သိမ်းပြီးပါပြီ: ") + backupRouter(client));
            toast(tr("Backup သိမ်းပြီးပါပြီ"));
        }));
        g2.addView(backupBtn);
        pages[4].addView(spacer(10));

        LinearLayout detached3 = new LinearLayout(this);
        detached3.setOrientation(LinearLayout.VERTICAL);
        LinearLayout gLog = group(detached3, "≡", tr("မှတ်တမ်း"), "", SLATE);
        logBox = gLog;
        logView = insetText(tr("အဆင်သင့်ဖြစ်ပါပြီ။"), 14);
        gLog.addView(logView);

        // ---------- Bottom navigation ----------
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setPadding(dp(10), dp(8), dp(10), dp(10));
        nav.setBackgroundColor(CARD);
        nav.setElevation(dp(8));
        LinearLayout.LayoutParams navLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nav.setLayoutParams(navLp);

        String[] navIcons = {"⌂", "▤", "▦", "◉", "⚙"};
        String[] navLabels = {"ပင်မ", "ပလန်", "ဘောက်ချာ",
                "ဖောက်သည်", "ဆက်တင်များ"};
        navButtons = new Button[5];
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            Button b = new Button(this);
            b.setText(navIcons[i] + "\n" + tr(navLabels[i]));
            b.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            b.setAllCaps(false);
            b.setTypeface(Typeface.DEFAULT_BOLD);
            b.setPadding(0, dp(5), 0, dp(5));
            b.setMinWidth(0);
            b.setMinimumWidth(0);
            b.setLayoutParams(new LinearLayout.LayoutParams(
                    0, dp(62), 1f));
            b.setOnClickListener(v -> showPage(idx));
            navButtons[i] = b;
            nav.addView(b);
        }
        shell.addView(voucherActionBar);
        shell.addView(nav);

        // API 35/36 edge-to-edge: pad for status/nav bars.
        shell.setOnApplyWindowInsetsListener((v, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(
                        android.view.WindowInsets.Type.systemBars());
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            } else {
                v.setPadding(insets.getSystemWindowInsetLeft(),
                        insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(),
                        insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
        setContentView(shell);
        String lastCrash = prefs().getString("last_crash", "");
        if (lastCrash != null && !lastCrash.isEmpty() && logView != null) {
            logView.setText(tr("⚠ အရင်တခါ App ပိတ်သွားခဲ့ပါတယ်။\n")
                    + tr("ဆက်တင်များ > မှတ်တမ်း မှာ အသေးစိတ် ကြည့်ပြီး ")
                    + tr("Muse ကို ပို့ပေးပါ။\n\n") + lastCrash);
        }
        int returnPage = prefs().getInt("return_page", 0);
        if (returnPage != 0) prefs().edit().remove("return_page").apply();
        showPage(returnPage >= 0 && returnPage < 5 ? returnPage : 0);
        renderPlans();
        renderVouchers();
        requestWifiPermission(true);
        updateWifiStatus();
        // Do NOT silently scan on launch (feedback was hidden / looked dead).
        // User taps the big 🔍 button and sees a live log.
    }

    private boolean voucherAutoLoaded = false;

    private void showPlanForm() {
        if (planHead != null) planHead.setVisibility(View.GONE);
        if (planList != null) planList.setVisibility(View.GONE);
        if (planFormCard != null) planFormCard.setVisibility(View.VISIBLE);
        scrollToTop();
    }

    private void closePlanForm() {
        editingPlan = -1;
        if (planFormCard != null) planFormCard.setVisibility(View.GONE);
        if (planHead != null) planHead.setVisibility(View.VISIBLE);
        if (planList != null) planList.setVisibility(View.VISIBLE);
    }

    private void showBoxDialog(String title, LinearLayout box) {
        if (box == null || isFinishing() || isDestroyed()) return;
        if (box.getParent() instanceof ViewGroup)
            ((ViewGroup) box.getParent()).removeView(box);
        ScrollView sv = new ScrollView(this);
        sv.addView(box);
        dlg().setTitle(title).setView(sv)
                .setNegativeButton(tr("ပိတ်မယ်"), null).show();
    }

    private void routerConnectDialog() { showBoxDialog(tr("Router ချိတ်ရန်"), routerSettingsBox); }
    private void hotspotSetupDialog() { showBoxDialog(tr("Hotspot ဆောက်ရန်"), hotspotSetupBox); }
    private void logDialog() { showBoxDialog(tr("မှတ်တမ်း"), logBox); }

    /** Plan labels for Create screen: name • price • duration/data. */
    private List<String> createPlanLabels() {
        List<String> labels = new ArrayList<>();
        for (Pkg p : packages) labels.add(planSummary(p));
        if (labels.isEmpty()) labels.add(tr("ပလန် မရှိသေးပါ"));
        return labels;
    }

    private String planSummary(Pkg p) {
        if (p == null) return "";
        StringBuilder sb = new StringBuilder(p.name);
        if (p.price > 0) sb.append("  •  ").append(myNum(p.price)).append(tr(" ကျပ်"));
        int[] lim = PlanLogic.parseLimit(p.limit);
        if (lim != null) sb.append("  •  ").append(lim[0])
                .append(lim[1] == 1 ? tr(" ရက်") : tr(" နာရီ"));
        if (p.dataGb > 0) sb.append("  •  ")
                .append(PlanLogic.formatSpeed(p.dataGb)).append(" GB");
        return sb.toString();
    }

    /** English plan line for printed vouchers: name • price • time • data. */
    private String planSummaryEn(Pkg p) {
        if (p == null) return "";
        StringBuilder sb = new StringBuilder(p.name);
        if (p.price > 0)
            sb.append("  •  ").append(String.format(Locale.US, "%,d", p.price)).append(" Ks");
        int[] lim = PlanLogic.parseLimit(p.limit);
        if (lim != null) sb.append("  •  ").append(lim[0])
                .append(lim[1] == 1 ? (lim[0] == 1 ? " Day" : " Days")
                        : (lim[0] == 1 ? " Hour" : " Hours"));
        sb.append("  •  ").append(p.dataGb > 0
                ? PlanLogic.formatSpeed(p.dataGb) + " GB" : "Unlimited");
        return sb.toString();
    }

    private int createCodeLength() {
        int i = createCodeLenSel;
        if (i < 0 || i >= VoucherLogic.CODE_LENGTHS.length) i = 1;
        return VoucherLogic.CODE_LENGTHS[i];
    }

    /** Compact single-choice chip row (v6.4 Create screen). */
    private Button[] chipRow(LinearLayout parent, String[] labels,
                             java.util.function.IntConsumer onPick) {
        LinearLayout r = row();
        Button[] chips = new Button[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            Button b = outlineButton(labels[i], BLUE);
            b.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            b.setPadding(dp(2), 0, dp(2), 0);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, dp(48), 1f);
            if (i < labels.length - 1) lp.setMargins(0, 0, dp(8), 0);
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> onPick.accept(idx));
            chips[i] = b;
            r.addView(b);
        }
        parent.addView(r);
        return chips;
    }

    private void styleChoiceChips(Button[] chips, int selected) {
        if (chips == null) return;
        for (int i = 0; i < chips.length; i++) {
            if (i == selected) {
                chips[i].setBackground(surface(BLUE, 999, 0));
                chips[i].setTextColor(Color.WHITE);
            } else {
                chips[i].setBackground(surface(CARD, 999, LINE));
                chips[i].setTextColor(MUTED);
            }
        }
    }

    private void refreshCreateChips() {
        Integer qty = createQtyField == null ? null
                : PlanLogic.parseIntOrNull(createQtyField.getText().toString());
        int[] quickQtys = {10, 50, 100, 500};
        int qtySel = -1;
        if (qty != null)
            for (int i = 0; i < quickQtys.length; i++)
                if (qty == quickQtys[i]) qtySel = i;
        styleChoiceChips(createQtyChips, qtySel);
        styleChoiceChips(createTypeChips, createCodeTypeSel);
        styleChoiceChips(createLenChips, createCodeLenSel);
    }

    private void updateCreateSummary() {
        if (createSummary == null) return;
        int idx = createPlanSpinner == null ? -1
                : createPlanSpinner.getSelectedItemPosition();
        Pkg p = (idx >= 0 && idx < packages.size()) ? packages.get(idx) : null;
        Integer qty = createQtyField == null ? null
                : PlanLogic.parseIntOrNull(createQtyField.getText().toString());
        StringBuilder sb = new StringBuilder();
        if (p != null) sb.append(planSummary(p));
        if (qty != null && qty > 0 && p != null && p.price > 0)
            sb.append(tr("\nစုစုပေါင်း တန်ဖိုး: ")).append(myNum((long) qty * p.price))
                    .append(tr(" ကျပ်"));
        String warn = (qty != null && qty > 0)
                ? VoucherLogic.codeSpaceWarning(qty,
                        createCodeTypeSel,
                        createCodeLength()) : null;
        if (warn != null) sb.append("\n⚠ ").append(warn);
        createSummary.setText(sb.toString());
        createSummary.setVisibility(sb.length() == 0
                ? View.GONE : View.VISIBLE);
        createSummary.setTextColor(warn != null ? RED : NAVY);
        refreshCreateChips();
    }

    /** Open the clean full-screen Create Vouchers form (v3.7). */
    private void openCreateVouchers() {
        try {
            if (createPlanAdapter != null) {
                createPlanAdapter.clear();
                createPlanAdapter.addAll(createPlanLabels());
                createPlanAdapter.notifyDataSetChanged();
            }
            if (pkgSpinner != null && createPlanSpinner != null)
                createPlanSpinner.setSelection(Math.max(0,
                        pkgSpinner.getSelectedItemPosition()));
            if (createSubtitle != null) {
                String router = savedRouterName == null ? ""
                        : savedRouterName.getText().toString().trim();
                createSubtitle.setText(router.isEmpty()
                        || router.equals("Mobile Master Router")
                        ? wifiName() : router);
            }
            updateCreateSummary();
            showPage(5);
            scrollToTop();
        } catch (Throwable e) {
            settingsError(tr("ဘောက်ချာ ထုတ်မယ်"), e);
        }
    }

    @Override
    public void onBackPressed() {
        if (currentPage == 1 && planFormCard != null
                && planFormCard.getVisibility() == View.VISIBLE)
            closePlanForm();
        else if (currentPage == 5) showPage(2);
        else if (currentPage != 0) showPage(0);
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        discoveryGen++;
        executor.shutdownNow();
        discoveryExecutor.shutdownNow();
        ui.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void showPage(int idx) {
        currentPage = idx;
        if (voucherActionBar != null)
            voucherActionBar.setVisibility(idx == 2 ? View.VISIBLE : View.GONE);
        if (idx == 3 && passField != null
                && !passField.getText().toString().isEmpty()) {
            fetchCustomers();
        }
        if (idx == 2 && !voucherAutoLoaded && passField != null
                && !passField.getText().toString().isEmpty()
                && !vouchersLoaded) {
            voucherAutoLoaded = true;
            fetchVouchers();
        }
        int navIdx = idx == 5 ? 2 : idx; // Create screen = Voucher tab
        for (int i = 0; i < pages.length; i++)
            pages[i].setVisibility(i == idx ? View.VISIBLE : View.GONE);
        for (int i = 0; i < navButtons.length; i++) {
            navButtons[i].setBackground(i == navIdx
                    ? surface(SKY, 16, 0)
                    : surface(Color.TRANSPARENT, 16, 0));
            navButtons[i].setTextColor(i == navIdx ? BLUE : MUTED);
        }
    }

    /** Label on the left, value on the right — like a router info list. */
    private TextView infoRow(LinearLayout parent, String labelText) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(4), 0, dp(4));
        TextView lab = text(labelText, 12, MUTED, false);
        lab.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(lab);
        TextView val = text("--", 12, NAVY, true);
        val.setGravity(Gravity.END);
        val.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.7f));
        r.addView(val);
        parent.addView(r);
        View divider = new View(this);
        divider.setBackgroundColor(LINE);
        divider.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        parent.addView(divider);
        return val;
    }

    /** Compact 2-column grid cell for the one-screen Router tab.
     *  Pass the left cell's value view as `left` to add this cell as
     *  the right half of that row; pass null to start a new row.
     *  Returns the value TextView. */
    private TextView infoCell(LinearLayout parent, TextView left,
                              String labelText) {
        LinearLayout cell = column();
        cell.addView(text(labelText, 10, MUTED, true));
        TextView val = text("--", 12, NAVY, true);
        val.setSingleLine(true);
        val.setEllipsize(android.text.TextUtils.TruncateAt.END);
        cell.addView(val);
        if (left == null) {
            LinearLayout r = row();
            r.setPadding(0, dp(2), 0, 0);
            r.addView(cell);
            parent.addView(r);
        } else {
            LinearLayout r = (LinearLayout) left.getParent().getParent();
            r.addView(gap());
            r.addView(cell);
        }
        return val;
    }

    /** Full router detail (serial, timezone, uptime...) — kept off
     *  the one-screen dashboard but one tap away. */
    private void routerDetailDialog() {
        String body = "Router: " + infoName.getText()
                + "\nModel: " + infoModel.getText()
                + tr("\nစီရီးနံပါတ်: ") + infoSerial.getText()
                + "\nRouterOS: " + infoVersion.getText()
                + "\nUptime: " + infoUptime.getText()
                + "\nRouter IP: " + infoRouterIp.getText()
                + "\nWAN IP: " + infoWan.getText()
                + "\nHotspot IP: " + infoHotspot.getText()
                + "\nRouter Time: " + infoTime.getText()
                + "\nTime Zone: " + infoTimezone.getText()
                + "\nCPU: " + infoCpuText.getText()
                + "\nRAM: " + infoRamText.getText()
                + tr("\n↓ ဝင် data: ") + infoDown.getText()
                + tr("\n↑ ထွက် data: ") + infoUp.getText();
        infoDialog(tr("Router အသေးစိတ်"), body);
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveRouterPrefs();
    }

    // ------------------------------------------------------------- helpers

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    /** v6.5 type scale: Master Soe said v6.4 text was far too small.
     *  Callers pass the old v6.4 size; it is mapped up one clear step
     *  (11->13, 12->14, 13->15, 14->16, 15->17, 16->18, 17->20,
     *  18->21, 19->22). Fixed DIP, so the phone font-scale setting
     *  cannot inflate it back to the huge v6.2 look. */
    private static int typeScale(int sp) {
        switch (sp) {
            case 11: return 13;
            case 12: return 14;
            case 13: return 15;
            case 14: return 16;
            case 15: return 17;
            case 16: return 18;
            case 17: return 20;
            case 18: return 21;
            case 19: return 22;
            default: return sp + 2;
        }
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(tr(s));
        t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, typeScale(sp));
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private TextView label(String s) {
        TextView t = text(s, 12, NAVY, true);
        t.setPadding(0, dp(10), 0, dp(5));
        return t;
    }

    private TextView note(String s) {
        TextView t = text(s, 12, MUTED, false);
        t.setLineSpacing(0, 1.3f);
        t.setVisibility(s == null || s.isEmpty() ? View.GONE : View.VISIBLE);
        return t;
    }

    /** One clearly separated group: numbered badge + title + subtitle + card. */
    private LinearLayout group(LinearLayout parent, String number, String title,
                               String subtitle, int color) {
        LinearLayout c = card(parent);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView badge = text(number, 15, BLUE, true);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(surface(SKY, 10, 0));
        badge.setLayoutParams(new LinearLayout.LayoutParams(dp(36), dp(36)));
        head.addView(badge);

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(10), 0, 0, 0);
        titles.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        titles.addView(text(title, 15, NAVY, true));
        if (subtitle != null && !subtitle.isEmpty())
            titles.addView(text(subtitle, 12, MUTED, false));
        head.addView(titles);
        c.addView(head);

        View divider = new View(this);
        divider.setBackgroundColor(LINE);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        dlp.setMargins(0, dp(8), 0, dp(2));
        divider.setLayoutParams(dlp);
        c.addView(divider);
        return c;
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return r;
    }

    private LinearLayout column() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return c;
    }

    private View gap() {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(8), dp(1)));
        return v;
    }

    private void styleSpinner(Spinner sp) {
        sp.setMinimumHeight(dp(50));
        sp.setPadding(dp(10), 0, dp(10), 0);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(FIELD_BG);
        bg.setCornerRadius(dp(14));
        bg.setStroke(dp(1), LINE);
        sp.setBackground(bg);
        sp.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50)));
    }

    private Spinner boxedSpinner(String[] items) {
        Spinner sp = new Spinner(this);
        styleSpinner(sp);
        sp.setAdapter(coloredAdapter(java.util.Arrays.asList(items)));
        return sp;
    }

    private TextView insetText(String s, int sp) {
        TextView t = text(s, sp, TEXT, false);
        t.setTextIsSelectable(true);
        t.setPadding(dp(10), dp(8), dp(10), dp(8));
        t.setLineSpacing(0, 1.2f);
        t.setBackground(surface(FIELD_BG, 14, LINE));
        t.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return t;
    }

    private Button outlineButton(String s, int color) {
        Button b = new Button(this);
        b.setText(tr(s));
        b.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        b.setMinHeight(dp(48));
        b.setPadding(dp(8), 0, dp(8), 0);
        b.setTextColor(color);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setAllCaps(false);
        GradientDrawable bg = surface(CARD, 14,
                color == RED ? tint(RED, 90) : LINE);
        b.setElevation(0);
        b.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(
                        Color.argb(32, Color.red(color), Color.green(color), Color.blue(color))),
                bg, null));
        b.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));
        buttons.add(b);
        return b;
    }

    private View spacer(int h) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(h)));
        return v;
    }

    private LinearLayout card(LinearLayout parent) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        c.setBackground(surface(CARD, 18, LINE));
        c.setElevation(dp(1));
        parent.addView(c);
        return c;
    }

    private EditText field(String value, int inputType) {
        EditText e = new EditText(this);
        e.setText(value);
        e.setTextColor(TEXT);
        e.setHintTextColor(MUTED);
        e.setInputType(inputType);
        e.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        e.setMinHeight(dp(52));
        e.setPadding(dp(14), dp(6), dp(14), dp(6));
        e.setBackground(surface(FIELD_BG, 14, LINE));
        e.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return e;
    }

    private Button bigButton(String s, int color) {
        Button b = new Button(this);
        b.setText(tr(s));
        b.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(dp(8), 0, dp(8), 0);
        b.setTextColor(Color.WHITE);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setAllCaps(false);
        GradientDrawable bg = new GradientDrawable();
        if (color == BLUE) {
            // Primary action: brand navy into teal, same on every screen.
            bg.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);
            bg.setColors(new int[]{Color.rgb(11, 63, 110), TEAL_DARK});
        } else if (color == AMBER) {
            bg.setColor(Color.rgb(146, 96, 16));
        } else if (color == TEAL) {
            bg.setColor(TEAL_DARK);
        } else {
            bg.setColor(color);
        }
        bg.setCornerRadius(dp(14));
        b.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x40FFFFFF), bg, null));
        b.setElevation(dp(2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(56));
        b.setLayoutParams(lp);
        buttons.add(b);
        return b;
    }

    private void setBusy(boolean busy) {
        // Run immediately on the UI thread: posting let a fast second
        // tap through before buttons were disabled (double create).
        if (Looper.myLooper() == Looper.getMainLooper()) {
            applyBusy(busy);
        } else {
            ui.post(() -> applyBusy(busy));
        }
    }

    private void applyBusy(boolean busy) {
            if (buttons.size() > 400)
                buttons.removeIf(b -> b.getParent() == null
                        && b != createCancelBtn && b != cancelFindBtn);
            busyCount = Math.max(0, busyCount + (busy ? 1 : -1));
            for (Button b : buttons) {
                // Cancel buttons must stay usable while work is running.
                if (b == createCancelBtn || b == cancelFindBtn)
                    b.setEnabled(true);
                else {
                    b.setEnabled(busyCount == 0);
                    b.setAlpha(busyCount == 0 ? 1f : 0.5f);
                }
            }
    }

    /** v1.9: NEVER bindProcessToNetwork permanently (v1.8 could stick to
     *  the wrong/captive WiFi and break every socket, and withClient()
     *  never bound at all so voucher/settings went via mobile data).
     *  Use per-socket WiFi factory, fall back to default socket. */
    private void bindWifiNetwork() {
        try {
            ConnectivityManager cm=(ConnectivityManager)getSystemService(Context.CONNECTIVITY_SERVICE);
            if(cm!=null) cm.bindProcessToNetwork(null);
        } catch(Exception ignored){}
    }
    private Network wifiNetwork(){
        try{
            ConnectivityManager cm=(ConnectivityManager)getSystemService(Context.CONNECTIVITY_SERVICE);
            if(cm==null) return null;
            Network best=null;
            for(Network n: cm.getAllNetworks()){
                NetworkCapabilities cap=cm.getNetworkCapabilities(n);
                if(cap==null||!cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) continue;
                LinkProperties lp=cm.getLinkProperties(n);
                boolean hasV4=false;
                if(lp!=null) for(android.net.LinkAddress la: lp.getLinkAddresses()){
                    String h=la.getAddress().getHostAddress();
                    if(h!=null&&h.contains(".")&&!h.startsWith("169.254.")) hasV4=true;
                }
                if(hasV4) return n;
                if(best==null) best=n;
            }
            return best;
        }catch(Exception e){ return null; }
    }
    private SocketFactory wifiFactory(){ Network n=wifiNetwork(); return n==null?null:n.getSocketFactory(); }
    private Socket newSocket() throws IOException {
        SocketFactory f=wifiFactory();
        return f!=null?f.createSocket():new Socket();
    }
    /** Connect via WiFi socket first, then default socket. Login (trap)
     *  errors are NOT retried (that is password, not routing). */
    private MikroTikClient connectRouter(String ip,String user,String pass) throws Exception {
        MikroTikClient c=new MikroTikClient();
        SocketFactory f=wifiFactory();
        if (prefs().getBoolean("api_ssl", false)) {
            String[] fp = {""};
            c.connectTls(ip, user, pass, f, 5000,
                    prefs().getString("cert_pin", ""), fp);
            if (!fp[0].isEmpty())
                prefs().edit().putString("cert_pin", fp[0]).apply();
            return c;
        }
        if(f==null){ c.connect(ip,8728,user,pass,null,4000); return c; }
        try{ c.connect(ip,8728,user,pass,f,4000); return c; }
        catch(MikroTikClient.MikroTikException e){ throw e; }
        catch(IOException wifiErr){
            MikroTikClient c2=new MikroTikClient();
            try{ c2.connect(ip,8728,user,pass,null,3000); return c2; }
            catch(MikroTikClient.MikroTikException e){ throw e; }
            catch(IOException e2){
                // Report the WiFi attempt: that is the shop network that matters.
                throw wifiErr;
            }
        }
    }
    private static String joinIps(List<String> ips){
        if(ips==null||ips.isEmpty()) return "";
        StringBuilder sb=new StringBuilder();
        for(String ip: ips){ if(sb.length()>0) sb.append(", ");
            sb.append(DiscoveryLogic.cleanIp(ip)); }
        return sb.toString();
    }
    /** Real gateway wins over the legacy saved default (192.168.100.1,
     *  not on the current router). 192.168.88.1 is the real main LAN. */
    private void maybeAutoSetGatewayIp(String gw, java.util.function.Consumer<String> logFn){
        gw=DiscoveryLogic.cleanIp(gw);
        if(!DiscoveryLogic.isIpv4(gw)||ipField==null) return;
        String cur=ipField.getText().toString().trim();
        if(DiscoveryLogic.isStaleDefaultIp(cur) && !gw.equals(cur)){
            final String g=gw;
            ui.post(()->{ ipField.setText(g); saveRouterPrefs(); });
            if(logFn!=null) logFn.accept(tr("✓ Router IP ကို Gateway ")+g+tr(" လို့ အလိုအလျောက် ထည့်ထားပါတယ် (အဟောင်း ")+cur+tr(" အစား)။"));
        }
    }
    private String activeNetworkInfo(){
        try{
            ConnectivityManager cm=(ConnectivityManager)getSystemService(Context.CONNECTIVITY_SERVICE);
            if(cm==null) return tr("network မသိပါ");
            StringBuilder sb=new StringBuilder();
            for(Network n: cm.getAllNetworks()){
                NetworkCapabilities c=cm.getNetworkCapabilities(n);
                if(c==null) continue;
                if(c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) sb.append("WiFi ");
                if(c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) sb.append("MobileData ");
                if(c.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)) sb.append(tr("(Hotspot login လိုနိုင်) "));
            }
            Network act=cm.getActiveNetwork();
            NetworkCapabilities ac=act==null?null:cm.getNetworkCapabilities(act);
            sb.append(tr("| အဓိကသုံးနေတာ: ")).append(ac==null?tr("မရှိ"):
                ac.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)?"WiFi":
                ac.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)?tr("Mobile data ⚠ ပိတ်ပါ"):tr("အခြား"));
            return sb.toString().trim();
        }catch(Exception e){ return tr("network စစ်မရပါ"); }
    }
    private String wifiSsid(){
        try{ // Android 12+: SSID from WifiInfo transport info (NEARBY_WIFI_DEVICES)
            ConnectivityManager cm=(ConnectivityManager)getSystemService(Context.CONNECTIVITY_SERVICE);
            Network n=wifiNetwork();
            if(cm!=null&&n!=null){
                NetworkCapabilities cap=cm.getNetworkCapabilities(n);
                if(cap!=null&&Build.VERSION.SDK_INT>=31
                        && cap.getTransportInfo() instanceof WifiInfo){
                    String ssid=((WifiInfo)cap.getTransportInfo()).getSSID();
                    if(ssid!=null){ ssid=ssid.replace("\"","").trim();
                        if(!ssid.isEmpty()&&!ssid.contains("unknown")) return ssid; }
                }
            }
        }catch(Exception ignored){}
        try{
            WifiManager wm=(WifiManager)getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if(wm!=null&&wm.getConnectionInfo()!=null){
                String ssid=wm.getConnectionInfo().getSSID();
                if(ssid!=null){ ssid=ssid.replace("\"","").trim();
                    if(!ssid.isEmpty()&&!ssid.contains("unknown")) return ssid; }
            }
        }catch(Exception ignored){}
        return "";
    }
    private void requestWifiPermission(){ requestWifiPermission(false); }
    private void requestWifiPermission(boolean explain){
        try{
            final String perm = Build.VERSION.SDK_INT>=33 ? Manifest.permission.NEARBY_WIFI_DEVICES
                    : Manifest.permission.ACCESS_FINE_LOCATION;
            if(checkSelfPermission(perm)==PackageManager.PERMISSION_GRANTED) return;
            if(explain && !prefs().getBoolean("wifiPermExplained",false)){
                prefs().edit().putBoolean("wifiPermExplained",true).apply();
                dlg().setTitle(tr("WiFi နာမည် ကြည့်ခွင့်"))
                  .setMessage(tr("Router ကို အလိုအလျောက် ရှာနိုင်ဖို့ ဆိုင် WiFi နာမည်ကို ကြည့်ခွင့် လိုပါတယ်။\n\nဒါက တည်နေရာ လိုက်ကြည့်တာ မဟုတ်ပါ — WiFi နာမည် သိရုံပဲ သုံးပါမယ်။ မပေးလည်း Gateway/IP တွေကို ဆက်စမ်းပေးပါမယ်။"))
                  .setPositiveButton(tr("ခွင့်ပြုမယ်"),(d,w)->requestPermissions(new String[]{perm},42))
                  .setNegativeButton(tr("နောက်မှ"),null).show();
            } else {
                requestPermissions(new String[]{perm}, 42);
            }
        }catch(Exception ignored){}
    }
    private boolean wifiPermissionGranted(){
        try{
            String perm = Build.VERSION.SDK_INT>=33 ? Manifest.permission.NEARBY_WIFI_DEVICES
                    : Manifest.permission.ACCESS_FINE_LOCATION;
            return checkSelfPermission(perm)==PackageManager.PERMISSION_GRANTED;
        }catch(Exception e){ return false; }
    }
    @Override public void onRequestPermissionsResult(int rc,String[] perms,int[] res){
        super.onRequestPermissionsResult(rc,perms,res);
        if (rc == REQ_BLUETOOTH) {
            boolean granted = res.length > 0
                    && res[0] == PackageManager.PERMISSION_GRANTED;
            if (granted) {
                Runnable next = pendingPrinterAction;
                pendingPrinterAction = null;
                if (next != null) next.run(); else printerDialog();
            } else {
                pendingPrinterAction = null;
                infoDialog(tr("Printer ခွင့်ပြုချက် လိုပါတယ်"),
                        tr("Bluetooth printer နဲ့ ချိတ်ဖို့ ခွင့်ပြုချက် လိုပါတယ်။\n\n")
                        + tr("ဖုန်း Settings > Apps > Mobile Master Voucher > ")
                        + tr("Permissions မှာ Nearby devices ကို ခွင့်ပြုပေးပါ။\n\n")
                        + tr("ဒါမှမဟုတ် Android Print နဲ့ ထုတ်လို့လည်း ရပါတယ်။"));
            }
            return;
        }
        updateWifiStatus();
    }
    private void updateWifiStatus(){
        // No WiFi paragraph on Home (v3.1 clean UI); still auto-set gateway.
        if(wifiStatus==null){ maybeAutoSetGatewayIp(gatewayAddress(),null); return; }
        List<String> ips=wifiIpv4Addresses(); String gw=gatewayAddress(); String ssid=wifiSsid();
        maybeAutoSetGatewayIp(gw,null);
        String txt;
        if(ips.isEmpty()&&gw.isEmpty()){
            txt=tr("⚠ WiFi မတွေ့ပါ — ဆိုင် WiFi ချိတ်ပါ၊ mobile data ပိတ်ပါ။\n")
              +tr("Hotspot voucher WiFi ချိတ်ထားရင် အရင် code နဲ့ login ဝင်ပါ၊ ဒါမှမဟုတ် ဆိုင်ရဲ့ အဓိက WiFi ကို ချိတ်ပါ။");
        }else{
            txt=tr("✓ WiFi ချိတ်ထားပါတယ်")+(ssid.isEmpty()?tr(" (နာမည် မရပါ — permission လိုနိုင်)"):" : "+ssid)
              +tr("\nဖုန်း IP: ")+(ips.isEmpty()?"?":joinIps(ips))
              +"\nGateway: "+(gw.isEmpty()?"?":gw)
              +tr("\nMobile data ပိတ်ထားတာ အကောင်းဆုံးပါ။");
        }
        final String t=txt; ui.post(()->{ if(wifiStatus!=null) wifiStatus.setText(t); });
    }
    private void setDiscoveryLog(String t){
        ui.post(()->{ if(logView!=null) logView.setText(t);
            if(discoveryLogView!=null){ discoveryLogView.setText(t);
                discoveryLogView.setVisibility(t.isEmpty()?View.GONE:View.VISIBLE); } });
    }
    private void openBrowser(String ip){
        try{ startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("http://"+ip))); }
        catch(Exception e){ toast(tr("Browser ဖွင့်မရပါ: http://")+ip); }
    }

    /** Default gateway of the WiFi network = almost always the router. */
    private String gatewayAddress() {
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null) {
                for (Network n : cm.getAllNetworks()) {
                    NetworkCapabilities cap = cm.getNetworkCapabilities(n);
                    if (cap == null || !cap.hasTransport(
                            NetworkCapabilities.TRANSPORT_WIFI)) continue;
                    LinkProperties lp = cm.getLinkProperties(n);
                    if (lp == null) continue;
                    for (RouteInfo r : lp.getRoutes()) {
                        if (r.isDefaultRoute() && r.getGateway() != null) {
                            String g = r.getGateway().getHostAddress();
                            if (g != null && g.contains(".")
                                    && !g.equals("0.0.0.0")) return g;
                        }
                    }
                }
            }
        } catch (Exception ignored) { }
        try {
            WifiManager wm = (WifiManager) getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            if (wm != null) {
                DhcpInfo d = wm.getDhcpInfo();
                if (d != null && d.gateway != 0) {
                    int g = d.gateway;
                    return (g & 0xff) + "." + ((g >> 8) & 0xff) + "."
                            + ((g >> 16) & 0xff) + "." + ((g >> 24) & 0xff);
                }
            }
        } catch (Exception ignored) { }
        // No .1 guessing: gateway may be .254 or another address.
        return "";
    }

    /** IPv4 addresses on the WiFi interface only (never cellular). */
    private List<String> wifiIpv4Addresses() {
        List<String> out = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> ifaces =
                    NetworkInterface.getNetworkInterfaces();
            while (ifaces.hasMoreElements()) {
                NetworkInterface ni = ifaces.nextElement();
                String name = ni.getName() == null ? "" : ni.getName();
                if (!ni.isUp() || ni.isLoopback()) continue;
                if (!(name.startsWith("wlan") || name.startsWith("ap")
                        || name.startsWith("swlan"))) continue;
                for (InterfaceAddress ia : ni.getInterfaceAddresses()) {
                    String host = ia.getAddress().getHostAddress();
                    host = DiscoveryLogic.cleanIp(host);
                    if (DiscoveryLogic.isIpv4(host)) out.add(host);
                }
            }
        } catch (Exception ignored) { }
        if (out.isEmpty()) {
            // LinkProperties of the WiFi network (interface names vary by brand)
            try{
                ConnectivityManager cm=(ConnectivityManager)getSystemService(Context.CONNECTIVITY_SERVICE);
                Network n=wifiNetwork();
                if(cm!=null&&n!=null){ LinkProperties lp=cm.getLinkProperties(n);
                    if(lp!=null) for(android.net.LinkAddress la: lp.getLinkAddresses()){
                        String h=la.getAddress().getHostAddress();
                        h=DiscoveryLogic.cleanIp(h);
                        if(DiscoveryLogic.isIpv4(h)&&!h.startsWith("169.254.")) out.add(h);
                    } }
            }catch(Exception ignored){}
        }
        return out;
    }


    /** Returns open/refused/timeout/other — refused vs timeout matters:
     *  refused = host found, port closed (API off); timeout = wrong
     *  IP/WiFi, hotspot not logged in, or firewall drop. */
    /** Probe one port. Returns {kind, via} — via says which network the
     *  socket actually used, so diagnostics can prove WiFi vs mobile data. */
    private String[] portProbe(String host,int port,int timeoutMs){
        host=DiscoveryLogic.cleanIp(host);
        SocketFactory f=wifiFactory();
        String via=f!=null?"WiFi":"default";
        Socket sock=null;
        try{
            sock=f!=null?f.createSocket():new Socket();
            sock.connect(new InetSocketAddress(host,port),timeoutMs);
            String local="";
            try{ if(sock.getLocalAddress()!=null)
                local=" local="+DiscoveryLogic.cleanIp(sock.getLocalAddress().getHostAddress()); }catch(Exception ignored){}
            return new String[]{"open",via+local};
        }
        catch(ConnectException e){
            String m=e.getMessage()==null?"":e.getMessage().toLowerCase(Locale.US);
            if(m.contains("unreachable")) return new String[]{"unreachable",via};
            return new String[]{"refused",via};
        }
        catch(SocketTimeoutException e){ return new String[]{"timeout",via}; }
        catch(UnknownHostException e){ return new String[]{"unknown-host",via}; }
        catch(Exception e){
            String m=e.getMessage()==null?"":e.getMessage().toLowerCase(Locale.US);
            if(m.contains("refused")) return new String[]{"refused",via};
            if(m.contains("unreachable")) return new String[]{"unreachable",via};
            if(m.contains("timed out")||m.contains("timeout")) return new String[]{"timeout",via};
            // WiFi-factory socket itself failed (wrong/captive network):
            // fall back to a plain socket once, and say so in the log.
            if(f!=null){
                Socket s2=null;
                try{ s2=new Socket();
                    s2.connect(new InetSocketAddress(host,port),timeoutMs);
                    return new String[]{"open","default(fallback)"};
                }catch(ConnectException e2){ return new String[]{"refused","default(fallback)"}; }
                catch(SocketTimeoutException e2){ return new String[]{"timeout","default(fallback)"}; }
                catch(Exception e2){ return new String[]{e2.getClass().getSimpleName(),"default(fallback)"}; }
                finally{ try{if(s2!=null)s2.close();}catch(Exception ignored){} }
            }
            return new String[]{e.getClass().getSimpleName(),via};
        }
        finally{ try{if(sock!=null)sock.close();}catch(Exception ignored){} }
    }
    private String portResult(String host,int port,int timeoutMs){
        return portProbe(host,port,timeoutMs)[0];
    }
    /** Candidate probe: long timeout + one retry for priority hosts.
     *  v1.9 used 700-800ms — too short on a busy hotspot network. */
    private String[] probeCandidate(String host,int port,boolean priority){
        String[] r=portProbe(host,port,1600);
        if(priority && "timeout".equals(r[0])){
            String[] r2=portProbe(host,port,2000);
            if(!"timeout".equals(r2[0])) return r2;
            return new String[]{"timeout",r2[1]+" retry×2"};
        }
        return r;
    }
    private boolean portOpen(String host,int port,int timeoutMs){
        return "open".equals(portResult(host,port,timeoutMs));
    }


    private void runDiagnostics() {
        saveRouterPrefs(); updateWifiStatus(); requestWifiPermission();
        final String ip0 = ipField.getText().toString().trim();
        final String user = userField.getText().toString().trim();
        final String pass = passField.getText().toString();
        final int gen = ++discoveryGen; discovering=false;
        toast(tr("စစ်ဆေးနေပါတယ်... အောက်မှာ အဆင့်ဆင့် ပေါ်လာပါမယ် (subnet scan ပါ ပါလို့ စက္ကန့် ၂၀ လောက် ကြာနိုင်ပါတယ်)"));
        discoveryExecutor.execute(() -> {
            StringBuilder sb=new StringBuilder();
            java.util.function.Consumer<String> add=(line)->{ synchronized(sb){ sb.append(line).append("\n"); setDiscoveryLog(sb.toString()); } };
            add.accept("🔧 Mobile Master Voucher v"+appVersion()+tr(" — စစ်ဆေးချက်"));
            add.accept("Android: "+Build.VERSION.RELEASE+" (SDK "+Build.VERSION.SDK_INT+")");
            List<String> wifi=wifiIpv4Addresses(); String gw=gatewayAddress(); String ssid=wifiSsid();
            add.accept(tr("WiFi နာမည်: ")+(ssid.isEmpty()
                ?tr("မရပါ (permission ")+(wifiPermissionGranted()?tr("ပေးထားပြီး၊ SSID မရပါ"):tr("❌ မပေးရသေး — WiFi နာမည် ကြည့်ခွင့် ပေးပါ"))+")"
                :ssid));
            add.accept(tr("ဖုန်း WiFi IP: ")+(wifi.isEmpty()?tr("❌ မတွေ့ပါ — ဆိုင် WiFi ချိတ်ပါ၊ mobile data ပိတ်ပါ"):joinIps(wifi)));
            add.accept("Gateway: "+(gw.isEmpty()?tr("မတွေ့ပါ"):gw));
            add.accept("Network: "+activeNetworkInfo());
            maybeAutoSetGatewayIp(gw,add);
            final String ip = DiscoveryLogic.isStaleDefaultIp(ip0) && DiscoveryLogic.isIpv4(gw) ? gw : ip0;
            add.accept("App Router IP: "+ip+" / Username: "+user+" / Password: "
                +(pass.isEmpty()?tr("❌ မထည့်ရသေး — Password မထည့်ရင် API login မစမ်းနိုင်ပါ၊ ဘောက်ချာ/setting လည်း အလုပ်မလုပ်ပါ"):tr("ထည့်ထားပြီး")));
            add.accept("");
            List<String> targets=DiscoveryLogic.candidates(gw,ip,wifi);
            add.accept(tr("စမ်းမယ့် IP များ: ")+String.join(", ",targets));
            java.util.Map<String,String[]> results=new java.util.concurrent.ConcurrentHashMap<>();
            java.util.Map<String,String> vias=new java.util.concurrent.ConcurrentHashMap<>();
            ExecutorService pool=Executors.newFixedThreadPool(12);
            CountDownLatch latch=new CountDownLatch(targets.size());
            for(String t: targets){ pool.execute(()->{
                boolean prio=t.equals(gw)||t.equals("10.10.10.1")||t.equals("192.168.88.1");
                String[] a=probeCandidate(t,8728,prio);
                String[] w=probeCandidate(t,8291,prio);
                String[] web=probeCandidate(t,80,prio);
                results.put(t,new String[]{a[0],w[0],web[0]});
                vias.put(t,a[1]);
                latch.countDown(); }); }
            try{latch.await(25,TimeUnit.SECONDS);}catch(Exception ignored){}
            pool.shutdownNow();
            String apiHost="", winboxHost="";
            List<String> webHosts=new ArrayList<>();
            for(String t: targets){ String[] r=results.get(t); if(r==null) continue;
                add.accept(t+" — API8728: "+DiscoveryLogic.classify(r[0])
                    +" | WinBox8291: "+r[1]+" | Web80: "+r[2]
                    +" | socket: "+vias.getOrDefault(t,"?"));
                if("open".equals(r[0])&&apiHost.isEmpty()) apiHost=t;
                if("open".equals(r[1])&&winboxHost.isEmpty()) winboxHost=t;
                if("open".equals(r[2])&&!"open".equals(r[0])&&!"open".equals(r[1])) webHosts.add(t);
            }
            // Full subnet scan of the phone's actual /24 (e.g. 10.10.10.0/24)
            LinkedHashMap<String,Found> scanFound=new LinkedHashMap<>();
            if(apiHost.isEmpty() && winboxHost.isEmpty() && gen==discoveryGen){
                add.accept("");
                add.accept(tr("MNDP နဲ့ ထပ်ရှာနေပါတယ် (UDP 5678)..."));
                try{ LinkedHashMap<String,Found> m=new LinkedHashMap<>(); mndpDiscover(m);
                    for(Found f: m.values()){ add.accept(tr("MNDP တွေ့: ")+f.ip+" "+f.identity+" "+f.board); scanFound.put(f.ip,f); }
                    if(m.isEmpty()) add.accept(tr("MNDP အဖြေ မရပါ။"));
                }catch(Exception e){ add.accept(tr("MNDP အမှား: ")+e.getMessage()); }
                add.accept(tr("Subnet scan: ဖုန်း network ")+joinIps(wifi)+tr(" ရဲ့ /24 တခုလုံး (API/WinBox/Web) စမ်းနေပါတယ်..."));
                try{ subnetScan(scanFound,gen,add); }catch(Exception e){ add.accept(tr("Scan အမှား: ")+e.getMessage()); }
                for(Found f: scanFound.values()){
                    add.accept(tr("Scan ရလဒ်: ")+f.ip+" — "+f.note);
                    if(f.note.startsWith("API ဖွင့်")&&apiHost.isEmpty()) apiHost=f.ip;
                    else if(f.note.startsWith("Router တွေ့")&&winboxHost.isEmpty()) winboxHost=f.ip;
                    else if(f.note.startsWith("Web ပွင့်")&&!webHosts.contains(f.ip)) webHosts.add(f.ip);
                }
                if(scanFound.isEmpty()) add.accept(tr("Subnet scan: API/WinBox/Web ပွင့်တဲ့ device မတွေ့ပါ။"));
            }
            add.accept("");
            final String fApi=apiHost, fWin=winboxHost, fGw=gw;
            final List<String> fWeb=new ArrayList<>(webHosts);
            if(!apiHost.isEmpty() && !apiHost.equals(ip)){
                // Never send saved credentials to an unverified host and
                // never overwrite the saved router IP automatically.
                add.accept(tr("⚠ API ပွင့်တဲ့ device တွေ့ပါတယ် (")+apiHost+tr(") ဒါပေမယ့် App မှာ သတ်မှတ်ထားတဲ့ Router IP (")+ip+tr(") မဟုတ်လို့ login မစမ်းပါ၊ IP လည်း အလိုအလျောက် မပြောင်းပါ။"));
                add.accept(tr("ဒီ device က ဆိုင် router အစစ်ဆိုတာ သေချာမှ Router IP နေရာမှာ ")+apiHost+tr(" ကို ကိုယ်တိုင် ထည့်ပြီး ထပ်စစ်ပါ။"));
            } else if(!apiHost.isEmpty() && !pass.isEmpty()){
                MikroTikClient c=null;
                try{ c=connectRouter(apiHost,user,pass);
                    MikroTikClient.Reply r=c.command("/system/identity/print");
                    String name=r.rows.isEmpty()?"?":r.rows.get(0).getOrDefault("name","?");
                    add.accept(tr("✅ API login အောင်မြင်ပါတယ်: ")+name+" ("+apiHost+")");
                    add.accept(tr("ဘောက်ချာထုတ်တာ၊ setting တွေ အလုပ်လုပ်သင့်ပါတယ်။"));
                }catch(MikroTikClient.MikroTikException e){
                    add.accept(tr("❌ API ပွင့်ပေမယ့် login မရပါ — Username/Password မှားနေတာ ဖြစ်နိုင်ပါတယ်: ")+e.getMessage());
                }catch(Exception e){
                    add.accept(tr("❌ API login အမှား: ")+e.getClass().getSimpleName()+" "+e.getMessage());
                }finally{ if(c!=null)c.close(); }
            } else if(!apiHost.isEmpty()){
                add.accept(tr("✓ API ပွင့်ပါတယ် (")+apiHost+tr(")။"));
                add.accept(tr("⚠ Password မထည့်ရသေးလို့ login မစမ်းရသေးပါ။ ဆက်တင်များမှာ Router admin Password ထည့်ပြီး ထပ်စစ်ပါ။"));
                ui.post(()->{ ipField.setText(fApi); saveRouterPrefs(); });
            } else if(!winboxHost.isEmpty()){
                add.accept(tr("⚠ Router တွေ့တယ် (")+winboxHost+tr(") ဒါပေမယ့် API 8728 ပိတ်ထားတယ်။"));
                add.accept(tr("ဒါကြောင့် ဘောက်ချာ/setting အလုပ်မလုပ်တာပါ။"));
                add.accept(tr("ပြင်နည်း: Browser မှာ http://")+winboxHost+tr(" ဝင် → login → IP > Services > api (နဲ့ winbox) → Enable လုပ်ပါ။ Available From ကန့်သတ်ထားရင် ဖုန်း network ကို ခွင့်ပြုပါ။"));
                add.accept(tr("IP ကို အလိုအလျောက် မပြောင်းထားပါ — သေချာမှ ကိုယ်တိုင် ထည့်ပါ။"));
            } else {
                add.accept(tr("❌ MikroTik API/WinBox မတွေ့ပါ။"));
                if(!webHosts.isEmpty())
                    add.accept(tr("Web (80) ပဲ ပွင့်တာ: ")+String.join(", ",webHosts)
                        +tr(" — ဒါက MikroTik WebFig ဖြစ်နိုင်သလို ISP router / hotspot portal လည်း ဖြစ်နိုင်လို့ အလိုအလျောက် မရွေးထားပါ။"));
                add.accept(tr("နောက်တစ်ဆင့် ဒီအတိုင်း လုပ်ပါ:"));
                for(String line: DiscoveryLogic.hotspotGuidance(wifi.isEmpty()?"":wifi.get(0)).split("\n"))
                    add.accept(line);
                add.accept(tr("Browser စစ်ရန်: http://10.10.10.1 နဲ့ http://192.168.88.1 — WebFig login ပေါ်ရင် IP > Services > api ဖွင့်ထားလား စစ်ပါ။ Hotspot voucher login ပေါ်ရင် အပေါ်က Bypass / အဓိက WiFi နည်း လုပ်ပါ။"));
                if(pass.isEmpty())
                    add.accept(tr("⚠ Password လည်း မထည့်ရသေးပါ — API ဖွင့်ပြီးရင် ဆက်တင်များမှာ Router admin Password ထည့်ရပါမယ်။"));
                if(DiscoveryLogic.isIpv4(gw))
                    add.accept("Gateway "+fGw+tr(" ကို အလိုအလျောက် မသိမ်းထားပါ။"));
            }
            final String report=sb.toString();
            ui.post(()->{
                ScrollView sv=new ScrollView(this); TextView tv=text(report,14,TEXT,false);
                tv.setTextIsSelectable(true); tv.setPadding(dp(22),dp(16),dp(22),dp(16)); sv.addView(tv);
                AlertDialog.Builder b=dlg().setTitle(tr("🔧 စစ်ဆေးချက် အဖြေ")).setView(sv)
                    .setPositiveButton(tr("Muse ကို ပို့မယ်"),(d,w)->{
                        Intent i=new Intent(Intent.ACTION_SEND); i.setType("text/plain");
                        i.putExtra(Intent.EXTRA_TEXT,report);
                        startActivity(Intent.createChooser(i,tr("စစ်ဆေးချက် ပို့ရန်"))); })
                    .setNeutralButton(tr("Copy ကူးမယ်"),(d,w)->{
                        ClipboardManager cm=(ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);
                        if(cm!=null) cm.setPrimaryClip(ClipData.newPlainText("diagnostic",report));
                        toast(tr("Copy ကူးပြီးပါပြီ")); })
                    .setNegativeButton(tr("ပိတ်မယ်"),null);
                b.show();
                // Browser guidance as its own dialog when API/WinBox not found
                if(fApi.isEmpty() && fWin.isEmpty()){
                    String first=DiscoveryLogic.isIpv4(fGw)?fGw:"10.10.10.1";
                    String second="192.168.88.1".equals(first)?"10.10.10.1":"192.168.88.1";
                    AlertDialog.Builder g=dlg()
                        .setTitle(tr("Browser မှာ စစ်ကြည့်ပါ"))
                        .setMessage(tr("API/WinBox မတွေ့ပါ။\n\n")
                            +DiscoveryLogic.hotspotGuidance("")
                            +"\n\nBrowser: http://"+first+" / http://"+second)
                        .setPositiveButton("http://"+first+tr(" ဖွင့်မယ်"),(d,w)->openBrowser(first))
                        .setNegativeButton(tr("နောက်မှ"),null);
                    if(DiscoveryLogic.isIpv4(second) && !second.equals(first))
                        g.setNeutralButton("http://"+second+tr(" ဖွင့်မယ်"),(d,w)->openBrowser(second));
                    g.show();
                }
            });
        });
    }


    private void log(String s) {
        final String shown = tr(s);
        ui.post(() -> {
            if (logView != null) logView.setText(shown);
            if (s.startsWith("❌")) {
                dlg().setTitle(tr("အဆင်မပြေပါ"))
                        .setMessage(shown)
                        .setPositiveButton(tr("Router အလိုအလျောက် ရှာမယ်"), (d, w) -> {
                            showPage(4);
                            routerConnectDialog();
                            discoverRouters(true);
                        })
                        .setNegativeButton(tr("ပိတ်မယ်"), null).show();
            } else if (s.startsWith("✅")) {
                Toast.makeText(this, shown.split("\n")[0], Toast.LENGTH_LONG).show();
            }
        });
    }

    /** Saves a timestamped .backup file in the router's Files list. */
    private String backupRouter(MikroTikClient client) throws Exception {
        String name = "mmv-" + new java.text.SimpleDateFormat(
                "yyyyMMdd-HHmmss", Locale.US).format(new java.util.Date());
        client.command("/system/backup/save", "=name=" + name);
        return name + ".backup";
    }

    private void appendLog(StringBuilder sb, String s) {
        sb.append(s).append("\n");
        String snapshot = sb.toString();
        ui.post(() -> logView.setText(tr(snapshot)));
    }

    private void toast(String s) {
        ui.post(() -> Toast.makeText(this, tr(s), Toast.LENGTH_LONG).show());
    }

    // ------------------------------------------------------------- prefs

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private void loadRouterPrefs() {
        SharedPreferences p = prefs();
        String savedIp = p.getString("ip", "10.10.10.1");
        if (DiscoveryLogic.isStaleDefaultIp(savedIp)) savedIp = "10.10.10.1";
        ipField.setText(savedIp);
        userField.setText(p.getString("user", "admin"));
        passField.setText(loadRouterPassword(p));
    }

    private void saveRouterPrefs() {
        if (ipField == null) return;
        prefs().edit()
                .putString("ip", ipField.getText().toString().trim())
                .putString("user", userField.getText().toString().trim())
                .apply();
        saveRouterPassword(passField.getText().toString());
    }

    /** Reads the encrypted password; migrates the old plaintext value once. */
    private boolean passwordDecryptFailed = false;
    private String loadRouterPassword(SharedPreferences p) {
        String old = p.getString("pass", null);
        if (old != null) {
            saveRouterPassword(old);
            return old;
        }
        String enc = p.getString("pass_enc", "");
        if (enc.isEmpty()) return "";
        try {
            return SecretStore.decrypt(enc);
        } catch (Exception e) {
            passwordDecryptFailed = true;
            ui.post(() -> toast(tr("⚠ သိမ်းထားတဲ့ Router password ကို ")
                    + tr("ဖတ်မရပါ။ Password အသစ် ပြန်ထည့်ပါ — ")
                    + tr("မထည့်မချင်း အဟောင်းကို မဖျက်ထားပါ။")));
            return "";
        }
    }

    private void saveRouterPassword(String pass) {
        // Never overwrite an undecryptable saved password with empty.
        if ((pass == null || pass.isEmpty()) && passwordDecryptFailed
                && !prefs().getString("pass_enc", "").isEmpty()) return;
        try {
            prefs().edit()
                    .putString("pass_enc", SecretStore.encrypt(pass))
                    .remove("pass")
                    .commit();
            if (pass != null && !pass.isEmpty())
                passwordDecryptFailed = false;
        } catch (Exception e) {
            android.util.Log.w("MMV", "password not saved", e);
            ui.post(() -> toast(tr("⚠ Router password ကို သိမ်းမရပါ။ ")
                    + tr("App ပြန်ဖွင့်ရင် ပြန်ထည့်ရနိုင်ပါတယ်။")));
        }
    }

    private void loadPackages() {
        String saved = prefs().getString("packages", "");
        if (saved != null && !saved.isEmpty()) {
            StringBuilder corrupt = new StringBuilder();
            for (String line : saved.split("\n")) {
                if (line.trim().isEmpty()) continue;
                Pkg p = Pkg.parse(line);
                if (p != null) packages.add(p);
                else corrupt.append(line).append("\n");
            }
            if (corrupt.length() > 0) {
                // Preserve unreadable plan lines instead of silently
                // dropping them; a later save must not erase the evidence.
                prefs().edit().putString("packages_corrupt_backup",
                        corrupt.toString()).commit();
                ui.post(() -> toast(tr("⚠ ပလန်အချို့ကို ဖတ်မရလို့ ")
                        + tr("backup သိမ်းထားပါတယ်။ ပလန်စာရင်း စစ်ပါ။")));
            }
        }
        if (packages.isEmpty()) {
            // Master Soe's own plans, from his screenshots (2026-12-12).
            // Profile names match the router profiles he already uses.
            packages.add(new Pkg(tr("1day — ၃,၀၀၀ ကျပ်"), "1day", "1d", 3000, "5M/5M", "1day", 5));
            packages.add(new Pkg(tr("1month — ၅,၀၀၀ ကျပ်"), "1month", "30d", 5000, "5M/5M", "1month", 10));
            packages.add(new Pkg(tr("2000 — ၂,၀၀၀ ကျပ်"), "2000", "1d", 2000, "5M/5M", "2000", 3));
            packages.add(new Pkg(tr("24hr — ၂,၀၀၀ ကျပ်"), "24hr", "24h", 2000, "5M/5M", "24hr", 0));
            packages.add(new Pkg(tr("2hours — ၁,၀၀၀ ကျပ်"), "2hours", "2h", 1000, "5M/5M", "2hours", 1));
            packages.add(new Pkg(tr("30days — ၄၀,၀၀၀ ကျပ်"), "30days", "30d", 40000, "5M/5M", "30days", 50));
            packages.add(new Pkg(tr("3hours — ၃,၀၀၀ ကျပ်"), "3hours", "3h", 3000, "5M/5M", "3hours", 0));
        }
    }

    private void savePackages() {
        StringBuilder sb = new StringBuilder();
        for (Pkg p : packages) sb.append(p.serialize()).append("\n");
        prefs().edit().putString("packages", sb.toString()).commit(); // plan must survive restart
        if (pkgAdapter != null) {
            pkgAdapter.clear();
            pkgAdapter.addAll(packageLabels());
            pkgAdapter.notifyDataSetChanged();
        }
        if (voucherPlanAdapter != null) {
            voucherPlanAdapter.clear();
            voucherPlanAdapter.addAll(voucherPlanLabels());
            voucherPlanAdapter.notifyDataSetChanged();
        }
        if (createPlanAdapter != null) {
            createPlanAdapter.clear();
            createPlanAdapter.addAll(createPlanLabels());
            createPlanAdapter.notifyDataSetChanged();
        }
        if (planList != null) renderPlans();
    }

    private List<String> voucherPlanLabels() {
        List<String> labels = new ArrayList<>();
        labels.add(tr("ပလန်အားလုံး"));
        for (Pkg p : packages) labels.add(p.name);
        return labels;
    }

    private List<String> packageLabels() {
        List<String> labels = new ArrayList<>();
        for (Pkg p : packages) labels.add(p.label);
        return labels;
    }

    private Pkg selectedPackage() {
        int i = pkgSpinner.getSelectedItemPosition();
        if (i < 0 || i >= packages.size()) return null;
        return packages.get(i);
    }

    /** Convert western digits to Burmese digits for display. */
    private String myNum(long n) {
        String s = String.format(Locale.US, "%,d", n);
        if (english) return s;
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c >= '0' && c <= '9') sb.append((char) ('\u1040' + (c - '0')));
            else sb.append(c);
        }
        return sb.toString();
    }

    // ------------------------------------------------------- package admin

    private void scrollToTop() {
        if (mainScroll != null) mainScroll.post(() -> mainScroll.scrollTo(0, 0));
    }

    private void openNewPlanForm() {
        editingPlan = -1;
        nameField.setText("");
        durField.setText("1");
        unitSpinner.setSelection(0);
        priceField.setText("");
        speedField.setText("5");
        uploadField.setText("5");
        userLimitField.setText("1");
        dataField.setText("5");
        planTypeSpinner.setSelection(0);
        expirySpinner.setSelection(0);
        macBindCheck.setChecked(true);
        for (EditText f : new EditText[]{nameField, durField, priceField,
                speedField, uploadField, userLimitField, dataField}) f.setError(null);
        planSaveBtn.setText(tr("သိမ်းမည်"));
        planDeleteBtn.setVisibility(View.GONE);
        planFormTitle.setText(tr("ပလန်အသစ်"));
        planStatus.setText("");
        planStatus.setVisibility(View.GONE);
        showPlanForm();
        scrollToTop();
        nameField.requestFocus();
    }

    private void planDialog(String title, String msg) {
        ui.post(() -> dlg().setTitle(title)
                .setMessage(msg)
                .setPositiveButton(tr("ဟုတ်ကဲ့"), null).show());
    }

    private void addOwnPackage() {
        String name = PlanLogic.cleanName(nameField.getText().toString());
        Integer dur = PlanLogic.parseIntOrNull(durField.getText().toString());
        Integer price = PlanLogic.parseIntOrNull(priceField.getText().toString());
        Double speed = PlanLogic.parseDoubleOrNull(speedField.getText().toString());
        Double upload = PlanLogic.parseDoubleOrNull(uploadField.getText().toString());
        Integer userLimit = PlanLogic.parseIntOrNull(userLimitField.getText().toString());
        Double dataGb = PlanLogic.parseDoubleOrNull(dataField.getText().toString());
        boolean days = unitSpinner.getSelectedItemPosition() == 0;
        int planType = planTypeSpinner.getSelectedItemPosition();
        if (planType == 1) dataGb = 0.0;
        if (upload == null || upload <= 0 || upload > 100) {
            uploadField.setError(tr("Upload Speed ထည့်ပါ။ ဥပမာ — 5"));
            uploadField.requestFocus();
            planDialog(tr("ဖြည့်တာ စစ်ပါ"), tr("Upload Speed ထည့်ပါ။ ဥပမာ — 5 (Mbps)"));
            return;
        }
        if (planType == 2 && (dataGb == null || dataGb <= 0)) {
            dataField.setError(tr("Data GB ထည့်ပါ။ ဥပမာ — 5"));
            dataField.requestFocus();
            planDialog(tr("ဖြည့်တာ စစ်ပါ"), tr("Data ပလန်ဆိုရင် Data GB ထည့်ပါ။ ဥပမာ — 5"));
            return;
        }
        String err = PlanLogic.validate(name, dur, days, price, speed, dataGb);
        if (err != null) {
            String field = PlanLogic.validateField(name, dur, days, price, speed, dataGb);
            EditText bad = "name".equals(field) ? nameField
                    : "dur".equals(field) ? durField
                    : "price".equals(field) ? priceField
                    : "speed".equals(field) ? speedField : dataField;
            bad.setError(err);
            bad.requestFocus();
            planStatus.setVisibility(View.VISIBLE); planStatus.setText("" + err);
            planDialog(tr("ဖြည့်တာ စစ်ပါ"), err);
            return;
        }
        for (EditText f : new EditText[]{nameField, durField, priceField,
                speedField, uploadField, userLimitField, dataField}) f.setError(null);

        String limit = PlanLogic.limitString(dur, days);
        String label = name + " — " + myNum(price) + tr(" ကျပ်");
        String rate = PlanLogic.rateLimit(speed, upload);
        final int editIdx = (editingPlan >= 0 && editingPlan < packages.size())
                ? editingPlan : -1;
        String profile = editIdx >= 0 ? packages.get(editIdx).profile
                : PlanLogic.profileNameFor(name, limit, price);

        // Duplicate in the app list: never silently fail / overwrite.
        for (int i = 0; i < packages.size(); i++) {
            if (i == editIdx) continue;
            Pkg p = packages.get(i);
            if (p.profile.equalsIgnoreCase(profile)
                    || p.name.equalsIgnoreCase(name)) {
                final int dupIdx = i;
                planStatus.setVisibility(View.VISIBLE); planStatus.setText(tr("ဒီပလန် ရှိပြီးသားပါ: ") + p.label);
                dlg()
                        .setTitle(tr("ဒီပလန် ရှိပြီးသားပါ"))
                        .setMessage("\"" + p.name + tr("\" ပလန် ရှိပြီးသားပါ။\n\n")
                                + tr("အဲဒီပလန်ကို ပြင်ချင်ရင် \"ရှိပြီးသား ပြင်မယ်\" နှိပ်ပါ။\n")
                                + tr("ပလန်အသစ် သပ်သပ် ဆောက်ချင်ရင် နာမည်အသစ် ပြောင်းပါ။ ")
                                + tr("ဥပမာ — ") + name + "2")
                        .setPositiveButton(tr("ရှိပြီးသား ပြင်မယ်"),
                                (d, w) -> editPlan(dupIdx))
                        .setNegativeButton(tr("နာမည်ပြောင်းမယ်"), (d, w) -> {
                            nameField.requestFocus();
                            nameField.selectAll();
                        }).show();
                return;
            }
        }

        Pkg candidate = new Pkg(label, profile, limit, price, rate, name, dataGb);
        candidate.sharedUsers = 1;
        candidate.macBind = true;
        candidate.expiryMode = expirySpinner.getSelectedItemPosition();
        candidate.planType = planType;
        attemptRouterPlanSave(candidate, editIdx, false);
    }

    /**
     * Save a plan: router profile first (when login is known), then local.
     * Router trap -> form stays open, nothing claimed as saved.
     * Router unreachable / no password -> saved locally with a clear
     * warning; profile is ensured again when a voucher is generated.
     * Existing router profile (new plan) -> ask before touching it.
     */
    private void attemptRouterPlanSave(final Pkg candidate, final int editIdx,
                                       final boolean adoptExisting) {
        saveRouterPrefs();
        final String ip = ipField.getText().toString().trim();
        final String user = userField.getText().toString().trim();
        final String pass = passField.getText().toString();
        if (ip.isEmpty() || user.isEmpty() || pass.isEmpty()) {
            saveLocalPlan(candidate, editIdx);
            planDialog(tr("ဖုန်းထဲ သိမ်းပြီးပါပြီ ⚠"),
                    tr("ပလန် \"") + candidate.name + tr("\" ကို ဖုန်းထဲ သိမ်းပြီးပါပြီ။\n\n")
                    + tr("Router Password မထည့်ရသေးလို့ Router မှာ profile ")
                    + tr("မဆောက်ရသေးပါ။ ဆက်တင်များမှာ Password ထည့်ထားရင် ")
                    + tr("ဘောက်ချာထုတ်တဲ့အခါ အလိုအလျောက် ဆောက်ပေးပါမယ်။"));
            return;
        }
        planStatus.setVisibility(View.VISIBLE); planStatus.setText(tr("Router မှာ ပလန် ဆောက်နေပါတယ်... စောင့်ပါ\n")
                + candidate.label + "  (profile: " + candidate.profile + ")");
        setBusy(true);
        executor.execute(() -> {
            MikroTikClient client = new MikroTikClient();
            try {
                client = connectRouter(ip, user, pass);
                String result = ensureProfileForSave(client, candidate,
                        editIdx >= 0 || adoptExisting);
                ui.post(() -> {
                    setBusy(false);
                    if ("exists".equals(result)) {
                        planStatus.setVisibility(View.VISIBLE); planStatus.setText(tr("Router မှာ profile \"")
                                + candidate.profile + tr("\" ရှိပြီးသားပါ။"));
                        dlg()
                                .setTitle(tr("Router မှာ ရှိပြီးသားပါ"))
                                .setMessage(tr("Router မှာ \"") + candidate.profile
                                        + tr("\" profile ရှိပြီးသားပါ။ အရင်ဆုံး ")
                                        + tr("မပြင်ဘဲ ထားထားပါတယ်။\n\n")
                                        + tr("ဒီပလန်အတိုင်း Speed ပြင်ပြီး သုံးချင်ရင် ")
                                        + tr("\"Speed ပြင်ပြီး သုံးမယ်\" နှိပ်ပါ။\n")
                                        + tr("သပ်သပ် ပလန်အသစ် ဆိုရင် နာမည်ပြောင်းပါ။"))
                                .setPositiveButton(tr("Speed ပြင်ပြီး သုံးမယ်"),
                                        (d, w) -> attemptRouterPlanSave(
                                                candidate, editIdx, true))
                                .setNegativeButton(tr("နာမည်ပြောင်းမယ်"), (d, w) -> {
                                    nameField.requestFocus();
                                    nameField.selectAll();
                                }).show();
                    } else {
                        saveLocalPlan(candidate, editIdx);
                        planDialog(tr("✅ ပလန် ဆောက်ပြီးပါပြီ"),
                                tr("ပလန် \"") + candidate.name + tr("\" ဆောက်ပြီးပါပြီ။\n")
                                + candidate.label + "\n"
                                + tr("သက်တမ်း: ") + candidate.limit
                                + tr(" ၊ Data: ") + (candidate.dataGb > 0
                                        ? PlanLogic.formatSpeed(candidate.dataGb) + " GB"
                                        : tr("အကန့်အသတ်မရှိ"))
                                + tr(" ၊ Speed: ") + candidate.rate + "\n\n"
                                + tr("Router မှာလည်း profile \"")
                                + candidate.profile + tr("\" အဆင်သင့်ဖြစ်ပါပြီ။ ")
                                + tr("အခု ဘောက်ချာစာမျက်နှာမှာ ဒီပလန်နဲ့ ")
                                + tr("ဘောက်ချာ ထုတ်လို့ရပါပြီ။"));
                    }
                });
            } catch (MikroTikClient.MikroTikException e) {
                String msg = e.getMessage() == null ? "" : e.getMessage();
                ui.post(() -> {
                    setBusy(false);
                    planStatus.setVisibility(View.VISIBLE); planStatus.setText(tr("Router က ငြင်းလိုက်ပါတယ်။ ")
                            + tr("ပလန် မသိမ်းရသေးပါ။"));
                    planDialog(tr("ပလန် ဆောက်မရပါ ❌"),
                            PlanLogic.translateTrap(msg)
                            + tr("\n\nပလန်ကို မသိမ်းရသေးပါ။ ပြင်ပြီး ")
                            + tr("\"သိမ်းမယ်\" ပြန်နှိပ်ပါ။"));
                });
            } catch (Exception e) {
                ui.post(() -> {
                    setBusy(false);
                    saveLocalPlan(candidate, editIdx);
                    planDialog(tr("ဖုန်းထဲ သိမ်းပြီးပါပြီ ⚠"),
                            tr("ပလန် \"") + candidate.name
                            + tr("\" ကို ဖုန်းထဲ သိမ်းပြီးပါပြီ။\n\n")
                            + tr("Router နဲ့ အခု ချိတ်မရလို့ Router profile ")
                            + tr("မဆောက်ရသေးပါ။ ဆိုင် WiFi ချိတ်ပြီး ")
                            + tr("ဘောက်ချာထုတ်တဲ့အခါ အလိုအလျောက် ")
                            + tr("ဆောက်ပေးပါမယ်။\n\n(")
                            + e.getClass().getSimpleName() + ": "
                            + e.getMessage() + ")");
                });
            } finally {
                client.close();
            }
        });
    }

    private void saveLocalPlan(Pkg candidate, int editIdx) {
        if (editIdx >= 0 && editIdx < packages.size()) {
            packages.set(editIdx, candidate);
        } else if (!packages.contains(candidate)) {
            packages.add(candidate);
        }
        editingPlan = -1;
        savePackages();
        if (pkgSpinner != null) pkgSpinner.setSelection(packages.indexOf(candidate));
        closePlanForm();
        log(tr("✅ Package သိမ်းပြီးပါပြီ: ") + candidate.label);
    }

    private void deleteSelectedPackage() {
        if (editingPlan < 0 || editingPlan >= packages.size()) {
            planDialog(tr("အရင် ပလန် ရွေးပါ"),
                    tr("ဖျက်ချင်တဲ့ ပလန်ကတ်ပေါ်က \"🗑\" ကို နှိပ်ပါ။"));
            return;
        }
        confirmPlanDelete(editingPlan);
    }

    /** Clear, safe plan delete — always confirms, naming the plan. */
    private void confirmPlanDelete(final int idx) {
        if (idx < 0 || idx >= packages.size()) return;
        final Pkg p = packages.get(idx);
        if (packages.size() <= 1) {
            planDialog(tr("ဖျက်မရပါ"), tr("ပလန် အနည်းဆုံး တခု ရှိရပါမယ်။"));
            return;
        }
        dlg()
                .setTitle(tr("🗑 ပလန် ဖျက်မလား?"))
                .setMessage("\"" + p.name + tr("\" ပလန်ကို ဖျက်ပါမယ်။\n\n")
                        + tr("• ဖုန်းထဲကပဲ ဖျက်ရင် Router profile ကျန်နေပါမယ်။\n")
                        + tr("• Router ပါ ဖျက်ရင် profile ကိုပါ ဖျက်ပါမယ်။ ")
                        + tr("အဲဒီ profile နဲ့ ထုတ်ထားတဲ့ ဘောက်ချာ ရှိနေရင် ")
                        + tr("အရင် ရှင်းဖို့ မေးပါမယ်။"))
                .setPositiveButton(tr("Router ပါ ဖျက်မယ်"),
                        (d, w) -> deletePlanOnRouter(p, false))
                .setNeutralButton(tr("ဖုန်းထဲကပဲ ဖျက်မယ်"),
                        (d, w) -> removeLocalPlan(p, true))
                .setNegativeButton(tr("မဖျက်တော့ပါ"), null).show();
    }

    private void removeLocalPlan(Pkg p, boolean announce) {
        packages.remove(p);
        editingPlan = -1;
        closePlanForm();
        savePackages();
        if (pkgSpinner != null && !packages.isEmpty())
            pkgSpinner.setSelection(0);
        updateCounts();
        if (announce) planDialog(tr("ဖျက်ပြီးပါပြီ"),
                "\"" + p.name + tr("\" ကို ဖုန်းထဲက ဖျက်ပြီးပါပြီ။ ")
                + "Router profile \"" + p.profile + tr("\" ကျန်နေပါသေးတယ်။"));
    }

    private void deletePlanOnRouter(final Pkg p, final boolean withVouchers) {
        saveRouterPrefs();
        final String ip = ipField.getText().toString().trim();
        final String user = userField.getText().toString().trim();
        final String pass = passField.getText().toString();
        if (ip.isEmpty() || user.isEmpty() || pass.isEmpty()) {
            planDialog(tr("Password လိုပါတယ်"),
                    tr("Router profile ဖျက်ဖို့ ဆက်တင်များမှာ Router IP နဲ့ ")
                    + tr("Password အရင် ထည့်ပါ။ ပလန်ကို မဖျက်ရသေးပါ။"));
            return;
        }
        setBusy(true);
        toast(tr("Router မှာ ပလန် ဖျက်နေပါတယ်..."));
        executor.execute(() -> {
            MikroTikClient client = new MikroTikClient();
            final int[] removedBox = {0};
            try {
                client = connectRouter(ip, user, pass);
                if (withVouchers) {
                    for (Map<String, String> u : query(client,
                            "/ip/hotspot/user/print", "?profile=" + p.profile)) {
                        removeVoucherOnRouter(client, u);
                        removedBox[0]++;
                    }
                }
                int removedVouchers = removedBox[0];
                List<Map<String, String>> rows = query(client,
                        "/ip/hotspot/user/profile/print", "?name=" + p.profile);
                if (!rows.isEmpty()) {
                    client.command("/ip/hotspot/user/profile/remove",
                            "=.id=" + rows.get(0).get(".id"));
                }
                final int rv = removedVouchers;
                ui.post(() -> {
                    setBusy(false);
                    removeLocalPlan(p, false);
                    planDialog(tr("✅ ဖျက်ပြီးပါပြီ"),
                            "\"" + p.name + tr("\" ကို ဖုန်းထဲကရော Router ကပါ ")
                            + tr("ဖျက်ပြီးပါပြီ။")
                            + (rv > 0 ? tr("\nဘောက်ချာ ") + rv + tr(" ခုပါ ရှင်းလိုက်ပါတယ်။") : ""));
                });
            } catch (MikroTikClient.MikroTikException e) {
                String msg = e.getMessage() == null ? "" : e.getMessage();
                final int removedPartial = removedBox[0];
                ui.post(() -> {
                    setBusy(false);
                    if (removedPartial > 0) {
                        planDialog(tr("တပိုင်းတစ ဖျက်ပြီးပါပြီ ⚠"),
                                tr("ဘောက်ချာ ") + removedPartial + tr(" ခု ဖျက်ပြီးပါပြီ၊ ")
                                + tr("ဒါပေမယ့် ပလန် profile ကို ဖျက်မရသေးပါ။\n\n")
                                + PlanLogic.translateTrap(msg));
                        fetchVouchers();
                        return;
                    }
                    if (!withVouchers && msg.toLowerCase(Locale.US).contains("in use")) {
                        int[] cnt = {0, 0};
                        synchronized (allVouchers) {
                            for (Map<String, String> r : allVouchers)
                                if (p.profile.equals(r.getOrDefault(
                                        "profile", ""))) {
                                    cnt[0]++;
                                    if ("yes".equals(r.getOrDefault(
                                            "_online", ""))) cnt[1]++;
                                }
                        }
                        dlg()
                                .setTitle(tr("ဘောက်ချာ ရှိနေလို့ ဖျက်မရပါ"))
                                .setMessage("\"" + p.name + tr("\" profile နဲ့ ")
                                        + tr("ထုတ်ထားတဲ့ ဘောက်ချာ ")
                                        + cnt[0] + tr(" ခု ရှိနေပါတယ်")
                                        + (cnt[1] > 0 ? tr(" (အခု online ")
                                                + cnt[1] + tr(" ယောက် ပါပါတယ်)") : "")
                                        + tr("။\n\n")
                                        + tr("အဲဒီ ဘောက်ချာတွေပါ အရင် ဖျက်ပြီး ")
                                        + tr("ပလန်ပါ ဖျက်မလား?"))
                                .setPositiveButton(tr("ဘောက်ချာပါ ဖျက်ပြီး ပလန်ဖျက်မယ်"),
                                        (d, w) -> deletePlanOnRouter(p, true))
                                .setNeutralButton(tr("ဖုန်းထဲကပဲ ဖျက်မယ်"),
                                        (d, w) -> removeLocalPlan(p, true))
                                .setNegativeButton(tr("မဖျက်တော့ပါ"), null).show();
                    } else {
                        planDialog(tr("ဖျက်မရပါ ❌"), PlanLogic.translateTrap(msg)
                                + tr("\n\nပလန်ကို မဖျက်ရသေးပါ။"));
                    }
                });
            } catch (Exception e) {
                ui.post(() -> {
                    setBusy(false);
                    planDialog(tr("ဖျက်မရပါ ❌"),
                            tr("Router နဲ့ ချိတ်မရလို့ မဖျက်ရသေးပါ။ ")
                            + tr("ဆိုင် WiFi ချိတ်ထားလား စစ်ပြီး ထပ်ကြိုးစားပါ။\n\n(")
                            + e.getClass().getSimpleName() + ": "
                            + e.getMessage() + ")");
                });
            } finally {
                client.close();
            }
        });
    }

    private int parseInt(EditText e, int fallback) {
        Integer v = PlanLogic.parseIntOrNull(e.getText().toString());
        return v == null ? fallback : v;
    }

    // ------------------------------------------------------------ network

    private interface ClientWork {
        void run(MikroTikClient client) throws Exception;
    }

    /** Failure with the Burmese name of the step that failed, so the
     *  dialog never shows a bare router trap like "unknown parameter". */
    static class StageException extends Exception {
        StageException(String message) { super(message); }
    }

    private interface StageWork {
        void run() throws Exception;
    }

    private void runStage(String stage, StageWork work) throws Exception {
        try {
            work.run();
        } catch (StageException e) {
            throw e;
        } catch (Exception e) {
            throw new StageException(
                    PlanLogic.stageMessage(stage, e.getMessage()));
        }
    }

    private final java.util.Map<String, Long> lastActionAt =
            new java.util.HashMap<>();
    private final java.util.Set<String> inFlightActions =
            java.util.Collections.synchronizedSet(new HashSet<>());

    /** Connect on a background thread, run work, translate errors to Burmese. */
    private void withClient(String actionName, ClientWork work) {
        saveRouterPrefs();
        final String ip = ipField.getText().toString().trim();
        final String user = userField.getText().toString().trim();
        final String pass = passField.getText().toString();
        if (ip.isEmpty() || user.isEmpty() || pass.isEmpty()) {
            loginDialog(actionName, work);
            return;
        }
        long nowMs = System.currentTimeMillis();
        Long prev = lastActionAt.get(actionName);
        if (prev != null && nowMs - prev < 900) return; // double tap
        lastActionAt.put(actionName, nowMs);
        // Same router action already running/queued: never queue a
        // second create/delete/reboot from a repeated tap.
        if (!inFlightActions.add(actionName)) return;
        setBusy(true);
        log(actionName + tr(" ... စောင့်ပါ"));
        executor.execute(() -> {
            MikroTikClient client = new MikroTikClient();
            try {
                client = connectRouter(ip, user, pass);
                work.run(client);
            } catch (StageException e) {
                log("❌ " + actionName + tr(" မအောင်မြင်ပါ။\n")
                        + e.getMessage());
            } catch (MikroTikClient.MikroTikException e) {
                String msg = e.getMessage() == null ? "" : e.getMessage();
                if (msg.toLowerCase(Locale.US).contains("invalid user name or password")
                        || msg.toLowerCase(Locale.US).contains("not allowed")) {
                    log(tr("❌ Login မအောင်မြင်ပါ။\nUsername / Password မှန်မမှန် စစ်ပါ။\n(") + msg + ")");
                } else {
                    log(tr("❌ Router က ငြင်းလိုက်ပါတယ် (") + actionName
                            + "):\n" + msg);
                }
            } catch (IOException e) {
                String kind = e instanceof ConnectException ? "refused"
                        : e instanceof SocketTimeoutException ? "timeout" : "other";
                String why = "refused".equals(kind)
                    ? tr("Router ကို တွေ့ပေမယ့် API port 8728 ပိတ်ထားတယ်။ Browser မှာ http://")+ip+tr(" ဝင်ပြီး IP > Services > api Enable လုပ်ပါ။")
                    : "timeout".equals(kind)
                    ? tr("Router က အဖြေမပေးပါ (timeout)။\n")+DiscoveryLogic.hotspotGuidance(wifiIpv4Addresses().isEmpty()?"":wifiIpv4Addresses().get(0))
                    : tr("ချိတ်ဆက်မှု အမှား။");
                log(tr("❌ Router နဲ့ ချိတ်မရပါ (") + ip + tr(")။\n") + why + "\n"
                        + tr("အတိအကျသိဖို့ ဆက်တင်များ > \"🔧 ချိတ်ဆက်မှု အကုန်စစ်မယ်\" နှိပ်ပါ\n")
                        + "(" + e.getClass().getSimpleName() + ": " + e.getMessage() + ")");
            } catch (Exception e) {
                log(tr("❌ အမှားဖြစ်သွားပါတယ်: ") + e.getMessage());
            } finally {
                client.close();
                inFlightActions.remove(actionName);
                setBusy(false);
            }
        });
    }



    /** Ask for router login first, then run the action. */
    private void loginDialog(String actionName, ClientWork work) {
        String curIp=ipField.getText().toString().trim();
        String gw=gatewayAddress();
        if(DiscoveryLogic.isStaleDefaultIp(curIp) && DiscoveryLogic.isIpv4(gw)) curIp=gw;
        EditText ip = dialogField("Router IP", curIp);
        EditText user = dialogField("Username", userField.getText().toString());
        EditText pass = new EditText(this);
        pass.setHint("Router Password");
        pass.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        pass.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(6), dp(18), 0);
        box.addView(note(tr("⚠ Router admin Password မထည့်ရင် ချိတ်လို့ မရပါ — ဘောက်ချာ/setting အလုပ်မလုပ်ပါ။\n")
                + tr("Router IP က Gateway (")+(gw.isEmpty()?"?":gw)+tr(") ကို အလိုအလျောက် ထည့်ထားပါတယ်။ ")
                + tr("Hotspot WiFi ဆိုရင် 10.10.10.1၊ အဓိက WiFi ဆိုရင် 192.168.88.1 ပါ။ ")
                + tr("IP မသိရင် \"Auto ရှာမယ်\" အရင် နှိပ်ပါ။")));
        box.addView(label("Router IP"));
        box.addView(ip);
        box.addView(label("Username"));
        box.addView(user);
        box.addView(label("Password"));
        box.addView(pass);
        dlg().setTitle("Router Login")
                .setView(box)
                .setPositiveButton(tr("ချိတ်ပြီး ဆက်လုပ်မယ်"), (d, w) -> {
                    if(ip.getText().toString().trim().isEmpty()
                            || user.getText().toString().trim().isEmpty()
                            || pass.getText().toString().isEmpty()){
                        toast(tr("⚠ Router IP၊ Username၊ Password အကုန် ထည့်ပါ"));
                        // keep what they typed, then re-open so it is blocking
                        ipField.setText(ip.getText().toString().trim());
                        userField.setText(user.getText().toString().trim());
                        loginDialog(actionName, work);
                        return;
                    }
                    ipField.setText(ip.getText().toString().trim());
                    userField.setText(user.getText().toString().trim());
                    passField.setText(pass.getText().toString());
                    saveRouterPrefs();
                    withClient(actionName, work);
                })
                .setNeutralButton(tr("🔍 Auto ရှာမယ်"), (d, w) -> {
                    setCreateProgress(0, 1, false);
                    showPage(4);
                    routerConnectDialog();
                    discoverRouters(true);
                })
                .setNegativeButton(tr("မလုပ်တော့ပါ"),
                        (d, w) -> setCreateProgress(0, 1, false)).show();
    }

    // ------------------------------------------------------- auto discovery

    static class Found {
        String ip = "", identity = "", board = "", version = "", mac = "";
        String note = "";
        String label() {
            StringBuilder sb = new StringBuilder("🛜 ");
            sb.append(identity.isEmpty() ? "MikroTik Router" : identity);
            if (!board.isEmpty()) sb.append("  •  ").append(board);
            sb.append("\n").append(ip);
            if (!version.isEmpty()) sb.append("  •  RouterOS ").append(version);
            if (!note.isEmpty()) sb.append("\n").append(note);
            return sb.toString();
        }
    }


    private void discoverRouters(boolean announce) {
        final int gen = ++discoveryGen;
        discovering = true;
        updateWifiStatus(); requestWifiPermission();
        showPage(4); // results live in the router-connect dialog (Settings)
        final String savedIp = ipField==null?"":ipField.getText().toString().trim();
        StringBuilder live=new StringBuilder(tr("🔍 Router အလိုအလျောက် ရှာနေပါတယ်...\n"));
        setDiscoveryLog(live.toString());
        ui.post(()->{ foundList.removeAllViews();
            TextView t=note(tr("ရှာနေပါတယ်... အောက်မှာ အဆင့်ဆင့် ပေါ်လာပါမယ်")); t.setPadding(0,dp(10),0,0); foundList.addView(t); });
        discoveryExecutor.execute(() -> {
            java.util.function.Consumer<String> add=(line)->{ synchronized(live){ live.append(line).append("\n"); setDiscoveryLog(live.toString()); } };
            LinkedHashMap<String,Found> found=new LinkedHashMap<>();
            try{
                List<String> wifi=wifiIpv4Addresses(); String gw=gatewayAddress(); String ssid=wifiSsid();
                add.accept("WiFi: "+(ssid.isEmpty()?tr("နာမည်မရပါ (permission ")+(wifiPermissionGranted()?tr("ပေးထားပြီး"):tr("❌ မပေးရသေး"))+")":ssid)+tr(" | ဖုန်း IP: ")+(wifi.isEmpty()?tr("❌ မတွေ့ပါ"):joinIps(wifi))+" | Gateway: "+(gw.isEmpty()?"?":gw));
                add.accept("Network: "+activeNetworkInfo());
                maybeAutoSetGatewayIp(gw,add);
                if(wifi.isEmpty()) add.accept(tr("⚠ WiFi IP မတွေ့ပါ — ဆိုင် WiFi ချိတ်ပြီး mobile data ပိတ်ပါ။ ဒါပေမယ့် သိထားတဲ့ IP တွေကို ဆက်စမ်းပါမယ်။"));
                List<String> candidates=DiscoveryLogic.candidates(gw,savedIp,wifi);
                add.accept(tr("စမ်းမယ့် IP များ: ")+String.join(", ",candidates));
                // parallel probe candidates
                java.util.Map<String,String[]> res=new java.util.concurrent.ConcurrentHashMap<>();
                ExecutorService pool=Executors.newFixedThreadPool(12);
                CountDownLatch latch=new CountDownLatch(candidates.size());
                for(String c: candidates){ pool.execute(()->{
                    if(gen!=discoveryGen){ latch.countDown(); return; }
                    boolean prio=c.equals(gw)||c.equals("10.10.10.1")||c.equals("192.168.88.1");
                    String a=probeCandidate(c,8728,prio)[0], w=probeCandidate(c,8291,prio)[0];
                    String web=probeCandidate(c,80,prio)[0];
                    res.put(c,new String[]{a,w,web}); latch.countDown(); }); }
                latch.await(25,TimeUnit.SECONDS); pool.shutdownNow();
                if(gen!=discoveryGen) return;
                for(String c: candidates){ String[] r=res.get(c); if(r==null) continue;
                    boolean api="open".equals(r[0]), win="open".equals(r[1]), web="open".equals(r[2]);
                    add.accept(c+" → API:"+r[0]+" WinBox:"+r[1]+" Web:"+r[2]
                        +(api?tr("  ✓ Router သုံးလို့ရပြီ"):win?tr("  ⚠ Router တွေ့တယ် API ပိတ်ထား"):web?tr("  ? Web ပဲ ပွင့်တယ် (ISP router ဖြစ်နိုင်)"):""));
                    if(api||win||web){ Found f=new Found(); f.ip=c;
                        f.identity=api||win?"MikroTik Router":tr("Web ပွင့်တဲ့ device (မသေချာ)");
                        f.note=DiscoveryLogic.verdict(api,win,web).replace("http://IP","http://"+c);
                        found.put(c,f); }
                }
                boolean haveMikroTik=false;
                for(Found f: found.values()) if(f.note.startsWith("API")||f.note.startsWith("Router တွေ့")) haveMikroTik=true;
                if(!haveMikroTik && gen==discoveryGen){
                    add.accept(tr("MNDP နဲ့ ထပ်ရှာနေပါတယ် (UDP 5678)..."));
                    try{ LinkedHashMap<String,Found> m=new LinkedHashMap<>(); mndpDiscover(m);
                        for(Found f: m.values()){ add.accept(tr("MNDP တွေ့: ")+f.ip+" "+f.identity+" "+f.board);
                            Found old=found.get(f.ip);
                            if(old==null){ f.note="MNDP က တွေ့တာ — API စမ်းဖို့ ရွေးပါ"; found.put(f.ip,f); }
                            else { if(!f.identity.isEmpty())old.identity=f.identity; old.board=f.board; old.version=f.version; }
                        }
                        if(m.isEmpty()) add.accept(tr("MNDP အဖြေ မရပါ။"));
                    }catch(Exception e){ add.accept(tr("MNDP အမှား: ")+e.getMessage()); }
                }
                haveMikroTik=false;
                for(Found f: found.values()) if(!f.identity.startsWith("Web")) haveMikroTik=true;
                if(!haveMikroTik && gen==discoveryGen){
                    add.accept(tr("Subnet scan လုပ်နေပါတယ် (ဖုန်း WiFi network ထဲပဲ)..."));
                    try{ subnetScan(found,gen,add); }catch(Exception e){ add.accept(tr("Scan အမှား: ")+e.getMessage()); }
                }
            }catch(Exception e){ add.accept(tr("❌ ရှာတာ အမှား: ")+e.getClass().getSimpleName()+" "+e.getMessage()); }
            if(gen!=discoveryGen) return;
            List<Found> list=new ArrayList<>(found.values());
            // sort: API-open first, then WinBox, then MNDP, web-only last
            list.sort((a,b)->Integer.compare(rank(b),rank(a)));
            ui.post(()->{
                if(gen!=discoveryGen) return; // cancelled meanwhile
                discovering=false; foundList.removeAllViews();
                if(list.isEmpty()){
                    add.accept(tr("❌ Router မတွေ့ပါ။"));
                    for(String line: DiscoveryLogic.hotspotGuidance(wifiIpv4Addresses().isEmpty()?"":wifiIpv4Addresses().get(0)).split("\n"))
                        add.accept(line);
                    foundList.addView(note(tr("Router မတွေ့ပါ။ အပေါ်က log ကို ကြည့်ပြီး 🔧 အကုန်စစ်မယ် နှိပ်ပါ။")));
                    return;
                }
                foundList.addView(label(tr("တွေ့တာ (")+list.size()+tr(") — နှိပ်ပြီး ရွေးပါ")));
                for(Found f: list){
                    Button b=outlineButton(f.label(),BLUE);
                    b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
                    b.setPadding(dp(16),dp(8),dp(16),dp(8));
                    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
                    lp.setMargins(0,dp(6),0,0); b.setLayoutParams(lp);
                    b.setOnClickListener(v->{
                        if(f.note.startsWith("Web ပွင့်")){
                            dlg().setTitle(tr("Web ပဲ ပွင့်ပါတယ် — မသေချာပါ"))
                              .setMessage(f.ip+tr(" မှာ Web (80) ပဲ ပွင့်ပြီး API/WinBox မပွင့်ပါ။ MikroTik WebFig ဖြစ်နိုင်သလို ISP router / hotspot portal လည်း ဖြစ်နိုင်ပါတယ်။\n\nBrowser မှာ http://")+f.ip+tr(" ဝင်ကြည့်ပါ။ WebFig login ပေါ်ရင် IP > Services > api Enable လုပ်ပါ။ Hotspot voucher login ပေါ်ရင် အရင် login ဝင်ပါ / အဓိက LAN WiFi ချိတ်ပါ။"))
                              .setPositiveButton(tr("Browser ဖွင့်မယ်"),(d,w)->openBrowser(f.ip))
                              .setNeutralButton(tr("ဒီ IP ကိုပဲ သုံးမယ်"),(d,w)->selectFoundRouter(f))
                              .setNegativeButton(tr("ပိတ်မယ်"),null).show();
                            return;
                        }
                        selectFoundRouter(f);
                        if(f.note.contains("API ပိတ်ထား")){
                            dlg().setTitle(tr("API ပိတ်ထားပါတယ်"))
                              .setMessage(tr("Router တွေ့ပါတယ် (")+f.ip+tr(") ဒါပေမယ့် API 8728 ပိတ်ထားလို့ app က ချိတ်မရပါ။\n\nBrowser မှာ http://")+f.ip+tr(" ဝင်ပြီး IP > Services > api ကို Enable လုပ်ပါ။ ပြီးရင် ဒီ app ကို ပြန်လာပြီး ချိတ်စမ်းပါ။"))
                              .setPositiveButton(tr("Browser ဖွင့်မယ်"),(d,w)->openBrowser(f.ip))
                              .setNegativeButton(tr("ပိတ်မယ်"),null).show();
                        }
                    });
                    foundList.addView(b);
                }
                boolean hasApi=false;
                for(Found f: list) if(f.note.startsWith("API ဖွင့်")
                        || f.note.startsWith("Router တွေ့")) hasApi=true;
                if(hasApi){
                    // Never auto-select/save an unverified host: the user
                    // taps the exact device they recognise.
                    add.accept(tr("တွေ့တဲ့ device ကို ကိုယ်တိုင် နှိပ်ရွေးပါ — ")
                        + tr("အလိုအလျောက် မရွေးထားပါ၊ IP လည်း မသိမ်းထားပါ။"));
                } else {
                    add.accept(tr("⚠ သေချာတဲ့ MikroTik မတွေ့ပါ။ Web ပွင့်တာက ISP router / hotspot portal ဖြစ်နိုင်လို့ အလိုအလျောက် မရွေးထားပါ။"));
                    for(String line: DiscoveryLogic.hotspotGuidance(wifiIpv4Addresses().isEmpty()?"":wifiIpv4Addresses().get(0)).split("\n"))
                        add.accept(line);
                    String gw2=gatewayAddress();
                    if(DiscoveryLogic.isIpv4(gw2)){
                        Button bb=outlineButton(tr("🌐 Browser မှာ http://")+gw2+tr(" ဖွင့်မယ်"),BLUE);
                        bb.setOnClickListener(v->openBrowser(gw2));
                        foundList.addView(bb);
                    }
                    if(!"192.168.88.1".equals(gw2)){
                        Button bb2=outlineButton(tr("🌐 Browser မှာ http://192.168.88.1 ဖွင့်မယ်"),BLUE);
                        bb2.setOnClickListener(v->openBrowser("192.168.88.1"));
                        foundList.addView(bb2);
                    }
                    if(!"10.10.10.1".equals(gw2)){
                        Button bb3=outlineButton(tr("🌐 Browser မှာ http://10.10.10.1 ဖွင့်မယ်"),BLUE);
                        bb3.setOnClickListener(v->openBrowser("10.10.10.1"));
                        foundList.addView(bb3);
                    }
                    if(passField!=null && passField.getText().toString().isEmpty())
                        add.accept(tr("⚠ Password လည်း မထည့်ရသေးပါ — API ဖွင့်ပြီးရင် ဆက်တင်များမှာ Router admin Password ထည့်ရပါမယ်။"));
                }
            });
        });
    }
    private int rank(Found f){
        if(f.note.startsWith("API ဖွင့်")) return 3;
        if(f.note.startsWith("Router တွေ့")) return 2;
        if(f.note.startsWith("MNDP")) return 1;
        return 0;
    }

    private void selectFoundRouter(Found f) {
        ipField.setText(f.ip);
        saveRouterPrefs();
        if (!f.identity.isEmpty()) infoName.setText(f.identity);
        log(tr("✓ Router တွေ့ပါပြီ: ") + f.label().replace("\n", "  ")
                + tr("\nPassword ထည့်ပြီး \"Router ချိတ်စမ်းမယ်\" နှိပ်ပါ။"));
        toast(tr("Router IP ထည့်ပြီးပါပြီ: ") + f.ip);
    }

    /** MNDP: broadcast a discovery request on UDP 5678, parse TLV replies. */
    private void mndpDiscover(LinkedHashMap<String, Found> found) throws Exception {
        WifiManager.MulticastLock lock = null;
        try {
            WifiManager wm = (WifiManager) getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            if (wm != null) {
                lock = wm.createMulticastLock("mobilemaster-mndp");
                lock.setReferenceCounted(false);
                lock.acquire();
            }
        } catch (Exception ignored) { }
        DatagramSocket socket = null;
        try {
            socket = new DatagramSocket(null);
            socket.setReuseAddress(true);
            try {
                socket.bind(new InetSocketAddress(5678));
            } catch (Exception bindFail) {
                socket.bind(new InetSocketAddress(0));
            }
            socket.setBroadcast(true);
            try{ Network wn=wifiNetwork(); if(wn!=null) wn.bindSocket(socket); }catch(Exception ignored){}
            socket.setSoTimeout(700);
            byte[] request = new byte[]{0, 0, 0, 0, 0, 6, 0, 0};
            List<InetAddress> targets = new ArrayList<>();
            targets.add(InetAddress.getByName("255.255.255.255"));
            for (InetAddress b : broadcastAddresses()) {
                if (!targets.contains(b)) targets.add(b);
            }
            long deadline = System.currentTimeMillis() + 2500;
            long lastSent = 0;
            byte[] buf = new byte[2048];
            while (System.currentTimeMillis() < deadline) {
                if (System.currentTimeMillis() - lastSent > 700) {
                    for (InetAddress t : targets) {
                        try {
                            socket.send(new DatagramPacket(request, request.length, t, 5678));
                        } catch (Exception ignored) { }
                    }
                    lastSent = System.currentTimeMillis();
                }
                try {
                    DatagramPacket packet = new DatagramPacket(buf, buf.length);
                    socket.receive(packet);
                    Found f = parseMndp(packet.getData(), packet.getLength(),
                            packet.getAddress().getHostAddress());
                    if (f != null && !f.ip.isEmpty()
                            && !isOwnAddress(f.ip)) {
                        Found old = found.get(f.ip);
                        if (old == null || old.identity.isEmpty()) found.put(f.ip, f);
                    }
                } catch (IOException timeout) {
                    if (!found.isEmpty()) break;
                }
            }
        } finally {
            if (socket != null) socket.close();
            if (lock != null) {
                try { lock.release(); } catch (Exception ignored) { }
            }
        }
    }

    private Found parseMndp(byte[] data, int len, String sourceIp) {
        if (len < 8) return null;
        Found f = new Found();
        f.ip = sourceIp;
        int pos = 4;
        boolean any = false;
        while (pos + 4 <= len) {
            int type = ((data[pos] & 0xff) << 8) | (data[pos + 1] & 0xff);
            int vlen = ((data[pos + 2] & 0xff) << 8) | (data[pos + 3] & 0xff);
            pos += 4;
            if (vlen < 0 || pos + vlen > len) break;
            byte[] v = new byte[vlen];
            System.arraycopy(data, pos, v, 0, vlen);
            pos += vlen;
            any = true;
            switch (type) {
                case 1:
                    if (vlen == 6) {
                        StringBuilder mac = new StringBuilder();
                        for (int i = 0; i < 6; i++) {
                            if (i > 0) mac.append(':');
                            mac.append(String.format(Locale.US, "%02X", v[i]));
                        }
                        f.mac = mac.toString();
                    }
                    break;
                case 5: f.identity = new String(v, StandardCharsets.UTF_8).trim(); break;
                case 7: f.version = new String(v, StandardCharsets.UTF_8).trim(); break;
                case 10:
                case 12:
                case 13: {
                    String board = new String(v, StandardCharsets.UTF_8).trim();
                    if (!board.isEmpty() && f.board.isEmpty()) f.board = board;
                    break;
                }
                case 17:
                    // Ignore advertised IP: it can be spoofed. The UDP
                    // source address (f.ip) is the only address we trust.
                    break;
                default: break;
            }
        }
        return any ? f : null;
    }

    private List<InetAddress> broadcastAddresses() {
        List<InetAddress> out = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
            while (ifaces.hasMoreElements()) {
                NetworkInterface ni = ifaces.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                for (InterfaceAddress ia : ni.getInterfaceAddresses()) {
                    if (ia.getBroadcast() != null) out.add(ia.getBroadcast());
                }
            }
        } catch (Exception ignored) { }
        return out;
    }

    private List<String> ownIpv4Addresses() {
        List<String> out = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
            while (ifaces.hasMoreElements()) {
                NetworkInterface ni = ifaces.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                for (InterfaceAddress ia : ni.getInterfaceAddresses()) {
                    String host = ia.getAddress().getHostAddress();
                    if (host != null && host.contains(".") && !host.contains(":")) {
                        out.add(host);
                    }
                }
            }
        } catch (Exception ignored) { }
        return out;
    }

    private boolean isOwnAddress(String ip) {
        return ownIpv4Addresses().contains(ip);
    }


    /** Scan the phone's actual /24 (e.g. 10.10.10.1-254, gateway first)
     *  for API 8728 / WinBox 8291 / Web 80, in parallel, with live log.
     *  Web-only hosts are recorded but NEVER auto-selected as MikroTik. */
    private void subnetScan(LinkedHashMap<String,Found> found,int gen,
                            java.util.function.Consumer<String> add) throws Exception {
        List<String> wifi=wifiIpv4Addresses();
        List<String> bases=DiscoveryLogic.subnetBases(wifi);
        if(bases.isEmpty()){ add.accept(tr("Subnet scan: WiFi IP မရှိလို့ ကျော်လိုက်ပါတယ်။")); return; }
        String gw=gatewayAddress();
        // Build ordered host list: gateway first per subnet
        LinkedHashSet<String> hostSet=new LinkedHashSet<>();
        for(String ip: wifi) hostSet.addAll(DiscoveryLogic.subnetHosts(ip,gw));
        List<String> hosts=new ArrayList<>(hostSet);
        add.accept("Subnet scan: "+String.join(", ",bases)+"0/24 — host "+hosts.size()
            +tr(" လုံး၊ Gateway ")+(gw.isEmpty()?"?":gw)+tr(" ကို အရင်စမ်းပါမယ်..."));
        java.util.Map<String,String[]> hits=new java.util.concurrent.ConcurrentHashMap<>();
        java.util.concurrent.atomic.AtomicInteger done=new java.util.concurrent.atomic.AtomicInteger();
        ExecutorService pool=Executors.newFixedThreadPool(64);
        CountDownLatch latch=new CountDownLatch(hosts.size());
        for(String host: hosts){
            pool.execute(()->{ try{
                if(gen==discoveryGen){
                    String api=portResult(host,8728,900);
                    String win="open".equals(api)?portResult(host,8291,700):portResult(host,8291,900);
                    String web="-";
                    // Web only matters if host answered refused (alive) or is gateway/.1
                    if(!"open".equals(api) && !"open".equals(win)
                            && ("refused".equals(api)||"refused".equals(win)
                                || host.equals(gw)||host.endsWith(".1"))){
                        web=portResult(host,80,900);
                    } else if("open".equals(api)||"open".equals(win)){
                        web=portResult(host,80,700);
                    }
                    if("open".equals(api)||"open".equals(win)||"open".equals(web))
                        hits.put(host,new String[]{api,win,web});
                }
            }catch(Exception ignored){}
            finally{
                int d=done.incrementAndGet();
                if(d==hosts.size()/4||d==hosts.size()/2||d==hosts.size()*3/4)
                    add.accept("Subnet scan: "+d+" / "+hosts.size()+tr(" စစ်ပြီး..."));
                latch.countDown();
            }});
        }
        latch.await(30,TimeUnit.SECONDS); pool.shutdownNow();
        List<String> sorted=new ArrayList<>(hits.keySet());
        Collections.sort(sorted,(a,b)->{
            // gateway first, then numeric
            if(a.equals(gw)) return -1; if(b.equals(gw)) return 1;
            return a.compareTo(b);
        });
        for(String host: sorted){
            String[] r=hits.get(host);
            boolean api="open".equals(r[0]), win="open".equals(r[1]), web="open".equals(r[2]);
            Found f=found.get(host);
            if(f==null){ f=new Found(); f.ip=host; found.put(host,f); }
            if(api||win) f.identity=tr("API/WinBox ပွင့်တဲ့ device (MikroTik ဟုတ်/မဟုတ် မသေချာ)");
            else if(f.identity.isEmpty()) f.identity=tr("Web ပွင့်တဲ့ device (မသေချာ)");
            f.note=DiscoveryLogic.verdict(api,win,web).replace("http://IP","http://"+host);
            add.accept(tr("Scan တွေ့: ")+host+" → API:"+r[0]+" WinBox:"+r[1]+" Web:"+r[2]
                +(api?tr("  ? API ပွင့်တယ် (ကိုယ်တိုင် သေချာမှ ရွေးပါ)"):win?tr("  ? WinBox ပွင့်တယ် API ပိတ်ထား"):tr("  ? Web ပဲ ပွင့်တယ် (မသေချာ)")));
        }
        if(sorted.isEmpty())
            add.accept("Subnet scan: "+String.join(", ",bases)+tr("0/24 မှာ API/WinBox/Web ပွင့်တဲ့ device မတွေ့ပါ။ Hotspot login မဝင်ရသေးတာ / firewall ပိတ်ထားတာ ဖြစ်နိုင်ပါတယ်။"));
    }

    private void testConnection() {
        fetchRouterInfo();
    }

    /** Fill the Router page with live info from the router. */
    private void fetchRouterInfo() {
        final String requestedIp = ipField.getText().toString().trim();
        withClient(tr("Router အချက်အလက် ကြည့်နေပါတယ်"), client -> {
            warnProblems(client);
            String name = "-", model = "-", serial = "-", version = "-";
            String time = "-", timezone = "-", wan = "-", hotspotIp = "-", uptime = "-";
            int cpu = -1, ramPct = -1;
            String ramText = "--", down = "--", up = "--";
            try {
                MikroTikClient.Reply r = client.command("/system/identity/print");
                if (!r.rows.isEmpty()) name = r.rows.get(0).getOrDefault("name", "-");
            } catch (Exception ignored) { }
            try {
                MikroTikClient.Reply r = client.command("/system/resource/print");
                if (!r.rows.isEmpty()) {
                    Map<String, String> m = r.rows.get(0);
                    model = m.getOrDefault("board-name", "-");
                    version = m.getOrDefault("version", "-");
                    uptime = m.getOrDefault("uptime", "-");
                    cpu = parseNum(m.get("cpu-load"));
                    long total = parseLong(m.get("total-memory"));
                    long free = parseLong(m.get("free-memory"));
                    if (total > 0) {
                        ramPct = (int) Math.round(100.0 * (total - free) / total);
                        // Short form: the long used/total text truncated
                        // on the one-screen Router tab (v6.5 screenshot).
                        ramText = ramPct + "% (" + fmtBytes(total - free)
                                + ")";
                    }
                }
            } catch (Exception ignored) { }
            try {
                MikroTikClient.Reply r = client.command("/system/routerboard/print");
                if (!r.rows.isEmpty()) {
                    Map<String, String> m = r.rows.get(0);
                    if (!"-".equals(m.getOrDefault("model", "-"))) model = m.get("model");
                    serial = m.getOrDefault("serial-number", "-");
                }
            } catch (Exception ignored) { }
            try {
                MikroTikClient.Reply r = client.command("/system/clock/print");
                if (!r.rows.isEmpty()) {
                    Map<String, String> m = r.rows.get(0);
                    time = m.getOrDefault("date", "") + " " + m.getOrDefault("time", "");
                    timezone = m.getOrDefault("time-zone-name", "-");
                }
            } catch (Exception ignored) { }
            try {
                List<Map<String, String>> rows =
                        query(client, "/ip/address/print", "?interface=ether1");
                if (!rows.isEmpty()) wan = rows.get(0).getOrDefault("address", "-");
            } catch (Exception ignored) { }
            try {
                List<Map<String, String>> hs = query(client, "/ip/hotspot/print");
                if (!hs.isEmpty()) {
                    String profile = hs.get(0).getOrDefault("profile", "");
                    List<Map<String, String>> prof = query(client,
                            "/ip/hotspot/profile/print", "?name=" + profile);
                    if (!prof.isEmpty()) {
                        hotspotIp = prof.get(0).getOrDefault("hotspot-address", "-");
                    }
                }
            } catch (Exception ignored) { }
            try {
                activeCount = query(client, "/ip/hotspot/active/print").size();
            } catch (Exception ignored) { }
            try {
                List<Map<String, String>> rows =
                        query(client, "/interface/print", "?name=ether1");
                if (!rows.isEmpty()) {
                    down = fmtBytes(parseLong(rows.get(0).get("rx-byte")));
                    up = fmtBytes(parseLong(rows.get(0).get("tx-byte")));
                    trackStarlink(parseLong(rows.get(0).get("rx-byte"))
                            + parseLong(rows.get(0).get("tx-byte")));
                    try { ensureStarlinkSystem(client); }
                    catch (Exception ignored) { }
                }
            } catch (Exception ignored) { }
            try { trackPoints(client); } catch (Exception ignored) { }
            // Home Voucher count must come from the gateway too:
            // without this it showed a false 0 until the Voucher
            // tab was opened (v7.0 screenshot: Voucher 0, Active 25).
            try { fetchVouchersQuiet(client); } catch (Exception ignored) { }
            // Read-only here: validity system is installed/verified when
            // vouchers are created or from Settings, never silently here.

            final String fName = name, fModel = model, fSerial = serial,
                    fVersion = version, fTime = time, fTz = timezone,
                    fWan = wan, fHot = hotspotIp, fRam = ramText, fUptime = uptime,
                    fDown = down, fUp = up;
            final int fCpu = cpu, fRamPct = ramPct;
            final String routerIp = requestedIp;
            ui.post(() -> {
                infoName.setText(fName);
                infoStatus.setText(tr("✓ ချိတ်ဆက်ပြီး"));
                infoStatus.setTextColor(TEAL);
                if (savedRouterName != null) {
                    savedRouterName.setText(fName);
                    savedRouterStatus.setText(tr("● Local ချိတ်ဆက်ပြီး"));
                    savedRouterMeta.setText(fModel + "  •  " + fVersion
                            + "  •  " + routerIp);
                }
                updateCounts();
                infoModel.setText(fModel);
                infoSerial.setText(fSerial);
                infoVersion.setText(fVersion);
                infoUptime.setText(fUptime);
                infoRouterIp.setText(routerIp);
                infoTime.setText(fTime);
                infoTimezone.setText(fTz);
                infoWan.setText(fWan);
                infoHotspot.setText(fHot);
                if (fCpu >= 0) {
                    cpuBar.setProgress(Math.min(100, fCpu));
                    infoCpuText.setText(fCpu + "%");
                }
                if (fRamPct >= 0) {
                    ramBar.setProgress(Math.min(100, fRamPct));
                    infoRamText.setText(fRam);
                }
                infoDown.setText(fDown);
                infoUp.setText(fUp);
                // Stay on the page the user is looking at.
            });
            log(tr("✅ Router ချိတ်မိပါပြီ!\nModel: ") + fModel
                    + "\nRouterOS: " + fVersion);
        });
    }

    private int parseNum(String v) {
        try { return Integer.parseInt(v.trim()); } catch (Exception e) { return -1; }
    }

    private long parseLong(String v) {
        try { return Long.parseLong(v.trim()); } catch (Exception e) { return 0; }
    }

    private String fmtBytes(long b) {
        if (b <= 0) return "--";
        double gb = b / 1073741824.0;
        if (gb >= 1) return String.format(Locale.US, "%.2f GB", gb);
        double mb = b / 1048576.0;
        if (mb >= 1) return String.format(Locale.US, "%.1f MB", mb);
        return String.format(Locale.US, "%.0f KB", b / 1024.0);
    }

    // --------------------------------------------------------------- setup

    /** Print with a query; returns matching rows (empty if none). */
    private List<Map<String, String>> query(MikroTikClient c, String cmd, String... queries)
            throws Exception {
        String[] words = new String[queries.length + 1];
        words[0] = cmd;
        System.arraycopy(queries, 0, words, 1, queries.length);
        return c.command(words).rows;
    }

    private boolean exists(MikroTikClient c, String cmd, String... queries) throws Exception {
        return !query(c, cmd, queries).isEmpty();
    }

    private void runSetup() {
        dlg().setTitle(tr("Hotspot ဆောက်မလား? ⚠"))
                .setMessage(tr("Router ဆက်တင် အများကြီး ပြောင်းပါမယ်:\n")
                        + tr("• Backup အရင် ယူပါမယ်\n")
                        + "• Timezone Asia/Yangon\n"
                        + "• Bridge / WiFi / DHCP / Hotspot\n"
                        + "• DNS, NAT, Firewall\n\n"
                        + tr("ရှိပြီးသား Hotspot ရှိရင် အသစ် မဆောက်ပါ။ ")
                        + tr("PtP / ether3 / ether5 ကို မထိပါ။"))
                .setPositiveButton(tr("ဆောက်မယ်"), (d, w) -> runSetupConfirmed())
                .setNegativeButton(tr("မဆောက်တော့ပါ"), null).show();
    }

    private String detectWanInterface(MikroTikClient client) throws Exception {
        for (Map<String, String> r : query(client, "/ip/route/print")) {
            if ("0.0.0.0/0".equals(r.getOrDefault("dst-address", ""))
                    && !"yes".equals(r.getOrDefault("disabled", "no"))
                    && "yes".equals(r.getOrDefault("active", "yes"))) {
                // Route has no "interface" property; the egress
                // interface is in immediate-gw as "192.168.1.1%ether1".
                for (String key : new String[]{"immediate-gw", "gateway"}) {
                    String gw = r.getOrDefault(key, "");
                    if (gw.contains("%")) return gw.split("%", 2)[1];
                    if (!gw.isEmpty() && !gw.matches("[0-9.]+")) return gw;
                }
            }
        }
        return "ether1";
    }

    private void runSetupConfirmed() {
        withClient(tr("Hotspot ဆောက်နေပါတယ်"), client -> {
            StringBuilder sb = new StringBuilder();
            appendLog(sb, tr("Hotspot ဆောက်နေပါတယ်...\n"));

            // If a hotspot already exists (e.g. set up by another app),
            // do not create a second one — just prepare voucher profiles.
            try {
                List<Map<String, String>> existing = query(client, "/ip/hotspot/print");
                for (Map<String, String> h : existing) {
                    String iface = h.getOrDefault("interface", "");
                    boolean disabled = "yes".equals(h.getOrDefault("disabled", "no"));
                    if (!"bridge-hotspot".equals(iface)) {
                        if (disabled)
                            appendLog(sb, tr("⚠ Hotspot ရှိပေမယ့် ပိတ်ထားပါတယ် (")
                                    + iface + tr(") — အသစ် မဆောက်ဘဲ ")
                                    + tr("မူရင်းကို မဖွင့်/မပြင်ပါ။"));
                        appendLog(sb, tr("✓ Hotspot ရှိပြီးသားပါ (interface: ") + iface + ")");
                        appendLog(sb, tr("အသစ် ထပ်မဆောက်တော့ပါဘူး။"));
                        for (Pkg p : packages) ensureProfile(client, p);
                        appendLog(sb, tr("✓ Voucher package တွေ အဆင်သင့်ဖြစ်ပါပြီ"));
                        appendLog(sb, tr("\n🎉 အဆင်သင့်ဖြစ်ပါပြီ။ \"ဘောက်ချာ\" စာမျက်နှာမှာ Voucher ထုတ်လို့ရပါပြီ။"));
                        return;
                    }
                }
            } catch (Exception ignored) { }

            // Stop here if no backup can be made: nothing has changed yet
            appendLog(sb, "✓ Backup: " + backupRouter(client));

            // Time zone (warning only — do not block setup)
            try {
                List<Map<String, String>> clock =
                        query(client, "/system/clock/print");
                String tz = clock.isEmpty() ? ""
                        : clock.get(0).getOrDefault("time-zone-name", "");
                if (!"Asia/Yangon".equals(tz))
                    client.command("/system/clock/set",
                            "=time-zone-name=Asia/Yangon");
                appendLog(sb, tr("✓ အချိန် Asia/Yangon သတ်မှတ်ပြီးပါပြီ"));
            } catch (Exception e) {
                appendLog(sb, tr("• အချိန် သတ်မှတ်မရပါ (ဆက်လုပ်ပါမယ်): ") + e.getMessage());
            }

            // Bridge
            if (exists(client, "/interface/bridge/print", "?name=bridge-hotspot")) {
                appendLog(sb, tr("• bridge-hotspot ရှိပြီးသားပါ"));
            } else {
                client.command("/interface/bridge/add", "=name=bridge-hotspot");
                appendLog(sb, tr("✓ bridge-hotspot ဆောက်ပြီးပါပြီ"));
            }

            // Virtual AP — try old wireless package, then new wifi package
            if (exists(client, "/interface/print", "?name=wlan-hotspot")) {
                appendLog(sb, "• " + WIFI_SSID + tr(" WiFi ရှိပြီးသားပါ"));
            } else {
                boolean ok = false;
                StringBuilder errs = new StringBuilder();
                String[][] attempts = {
                    {"/interface/wireless/add", "wlan1"},
                    {"/interface/wifi/add", "wifi1"},
                    {"/interface/wifi/add", "wifi2"},
                    {"/interface/wifi/add", "wlan1"},
                };
                for (String[] a : attempts) {
                    if (ok) break;
                    try {
                        if (a[0].contains("wireless")) {
                            client.command(a[0],
                                    "=name=wlan-hotspot",
                                    "=master-interface=" + a[1],
                                    "=ssid=" + WIFI_SSID,
                                    "=mode=ap-bridge",
                                    "=disabled=no");
                        } else {
                            client.command(a[0],
                                    "=name=wlan-hotspot",
                                    "=master-interface=" + a[1],
                                    "=configuration.mode=ap",
                                    "=configuration.ssid=" + WIFI_SSID,
                                    "=disabled=no");
                        }
                        ok = true;
                    } catch (Exception e) {
                        errs.append(a[1]).append(": ").append(e.getMessage()).append("  ");
                    }
                }
                if (!ok) {
                    appendLog(sb, tr("❌ WiFi အသစ် ဆောက်မရပါ။\n")
                            + tr("Wireless interface နာမည် စစ်ပေးပါ။\n(") + errs + ")");
                    return;
                }
                appendLog(sb, "✓ " + WIFI_SSID + tr(" WiFi ဆောက်ပြီးပါပြီ"));
            }

            // Bridge port
            List<Map<String, String>> bp = query(client,
                    "/interface/bridge/port/print", "?interface=wlan-hotspot");
            if (!bp.isEmpty()
                    && "bridge-hotspot".equals(bp.get(0).getOrDefault("bridge", ""))) {
                appendLog(sb, tr("• WiFi ကို bridge ထဲ ထည့်ပြီးသားပါ"));
            } else if (!bp.isEmpty()) {
                throw new Exception(tr("wlan-hotspot က တခြား bridge (")
                        + bp.get(0).getOrDefault("bridge", "?")
                        + tr(") ထဲမှာ ရှိလို့ မရွှေ့ပါ"));
            } else {
                client.command("/interface/bridge/port/add",
                        "=bridge=bridge-hotspot", "=interface=wlan-hotspot");
                appendLog(sb, tr("✓ WiFi ကို bridge ထဲ ထည့်ပြီးပါပြီ"));
            }

            // IP address
            if (exists(client, "/ip/address/print",
                    "?interface=bridge-hotspot", "?address=10.5.50.1/24")) {
                appendLog(sb, tr("• IP 10.5.50.1 ရှိပြီးသားပါ"));
            } else {
                client.command("/ip/address/add",
                        "=address=10.5.50.1/24", "=interface=bridge-hotspot");
                appendLog(sb, tr("✓ IP 10.5.50.1 သတ်မှတ်ပြီးပါပြီ"));
            }

            // Pool
            List<Map<String, String>> pool =
                    query(client, "/ip/pool/print", "?name=hs-pool");
            if (!pool.isEmpty()) {
                if (!"10.5.50.10-10.5.50.254".equals(
                        pool.get(0).getOrDefault("ranges", "")))
                    client.command("/ip/pool/set",
                            "=.id=" + pool.get(0).get(".id"),
                            "=ranges=10.5.50.10-10.5.50.254");
                appendLog(sb, tr("• IP pool စစ်ပြီး/ပြင်ပြီးပါပြီ"));
            } else {
                client.command("/ip/pool/add",
                        "=name=hs-pool", "=ranges=10.5.50.10-10.5.50.254");
                appendLog(sb, tr("✓ IP pool ဆောက်ပြီးပါပြီ"));
            }

            // DHCP server
            List<Map<String, String>> dhcp =
                    query(client, "/ip/dhcp-server/print", "?name=dhcp-hotspot");
            if (dhcp.isEmpty()) {
                client.command("/ip/dhcp-server/add",
                        "=name=dhcp-hotspot",
                        "=interface=bridge-hotspot",
                        "=address-pool=hs-pool",
                        "=lease-time=1h",
                        "=disabled=no");
                appendLog(sb, tr("✓ DHCP ဆောက်ပြီးပါပြီ"));
            } else {
                client.command("/ip/dhcp-server/set",
                        "=.id=" + dhcp.get(0).get(".id"),
                        "=interface=bridge-hotspot",
                        "=address-pool=hs-pool", "=disabled=no");
                appendLog(sb, tr("• DHCP စစ်ပြီး/ပြင်ပြီးပါပြီ"));
            }

            // DHCP network
            List<Map<String, String>> dnet = query(client,
                    "/ip/dhcp-server/network/print", "?address=10.5.50.0/24");
            if (!dnet.isEmpty()) {
                client.command("/ip/dhcp-server/network/set",
                        "=.id=" + dnet.get(0).get(".id"),
                        "=gateway=10.5.50.1", "=dns-server=10.5.50.1");
                appendLog(sb, tr("• DHCP network စစ်ပြီး/ပြင်ပြီးပါပြီ"));
            } else {
                client.command("/ip/dhcp-server/network/add",
                        "=address=10.5.50.0/24",
                        "=gateway=10.5.50.1",
                        "=dns-server=10.5.50.1");
                appendLog(sb, tr("✓ DHCP network ဆောက်ပြီးပါပြီ"));
            }

            final String wanIface = detectWanInterface(client);
            appendLog(sb, "• WAN interface: " + wanIface);
            boolean dnsBlocked = false;
            try {
                blockWanDns(client, "udp", wanIface);
                blockWanDns(client, "tcp", wanIface);
                dnsBlocked = true;
                appendLog(sb, tr("✓ WAN ဘက် DNS ပိတ်ပြီးပါပြီ"));
            } catch (Exception e) {
                appendLog(sb, tr("⚠ WAN ဘက် DNS ပိတ်မရပါ: ") + e.getMessage());
            }
            try {
                List<Map<String, String>> dns =
                        query(client, "/ip/dns/print");
                String servers = dns.isEmpty() ? ""
                        : dns.get(0).getOrDefault("servers", "");
                if (servers.isEmpty())
                    client.command("/ip/dns/set",
                            "=servers=8.8.8.8,1.1.1.1");
                if (dnsBlocked)
                    client.command("/ip/dns/set",
                            "=allow-remote-requests=yes");
                else
                    appendLog(sb, tr("⚠ WAN DNS မပိတ်ရလို့ remote DNS ")
                            + tr("မဖွင့်ပါ"));
                appendLog(sb, tr("✓ DNS စစ်ပြီးပါပြီ"));
            } catch (Exception e) {
                appendLog(sb, tr("• DNS သတ်မှတ်မရပါ (ဆက်လုပ်ပါမယ်): ") + e.getMessage());
            }

            // Hotspot server profile
            List<Map<String, String>> hprof = query(client,
                    "/ip/hotspot/profile/print", "?name=hsprof");
            if (!hprof.isEmpty()) {
                client.command("/ip/hotspot/profile/set",
                        "=.id=" + hprof.get(0).get(".id"),
                        "=hotspot-address=10.5.50.1",
                        "=login-by=http-chap,http-pap,cookie");
                appendLog(sb, tr("• Hotspot profile စစ်ပြီး/ပြင်ပြီးပါပြီ"));
            } else {
                client.command("/ip/hotspot/profile/add",
                        "=name=hsprof",
                        "=hotspot-address=10.5.50.1",
                        "=dns-name=login.wifi",
                        "=login-by=http-chap,http-pap,cookie");
                appendLog(sb, tr("✓ Hotspot profile ဆောက်ပြီးပါပြီ"));
            }

            // Hotspot server
            List<Map<String, String>> hs =
                    query(client, "/ip/hotspot/print", "?name=hotspot1");
            if (hs.isEmpty()) {
                client.command("/ip/hotspot/add",
                        "=name=hotspot1",
                        "=interface=bridge-hotspot",
                        "=address-pool=hs-pool",
                        "=profile=hsprof",
                        "=disabled=no");
                appendLog(sb, tr("✓ Hotspot server ဆောက်ပြီးပါပြီ"));
            } else {
                client.command("/ip/hotspot/set",
                        "=.id=" + hs.get(0).get(".id"),
                        "=interface=bridge-hotspot",
                        "=address-pool=hs-pool", "=profile=hsprof",
                        "=disabled=no");
                appendLog(sb, tr("• Hotspot server စစ်ပြီး/ပြင်ပြီးပါပြီ"));
            }

            // NAT
            List<Map<String, String>> nat = query(client,
                    "/ip/firewall/nat/print", "?comment=MobileMasterVoucher");
            if (!nat.isEmpty()) {
                client.command("/ip/firewall/nat/set",
                        "=.id=" + nat.get(0).get(".id"),
                        "=chain=srcnat", "=src-address=10.5.50.0/24",
                        "=out-interface=" + wanIface,
                        "=action=masquerade", "=disabled=no");
                appendLog(sb, tr("• NAT စစ်ပြီး/ပြင်ပြီးပါပြီ"));
            } else {
                client.command("/ip/firewall/nat/add",
                        "=chain=srcnat",
                        "=src-address=10.5.50.0/24",
                        "=out-interface=" + wanIface,
                        "=action=masquerade",
                        "=comment=MobileMasterVoucher");
                appendLog(sb, tr("✓ Internet ထွက်ဖို့ NAT ဆောက်ပြီးပါပြီ"));
            }

            // Protect shop LAN from voucher users
            List<Map<String, String>> protect = query(client,
                    "/ip/firewall/filter/print",
                    "?comment=MobileMasterVoucher-ProtectLAN");
            if (!protect.isEmpty()) {
                client.command("/ip/firewall/filter/set",
                        "=.id=" + protect.get(0).get(".id"),
                        "=chain=forward", "=src-address=10.5.50.0/24",
                        "=dst-address=192.168.88.0/24",
                        "=action=drop", "=disabled=no");
                appendLog(sb, tr("• ဆိုင် network ကာကွယ်မှု စစ်ပြီးပါပြီ"));
            } else {
                List<String> words = new ArrayList<>(java.util.Arrays.asList(
                        "/ip/firewall/filter/add", "=chain=forward",
                        "=src-address=10.5.50.0/24",
                        "=dst-address=192.168.88.0/24", "=action=drop",
                        "=comment=MobileMasterVoucher-ProtectLAN"));
                for (Map<String, String> r :
                        query(client, "/ip/firewall/filter/print")) {
                    if (!"yes".equals(r.getOrDefault("dynamic", "no"))
                            && "forward".equals(r.getOrDefault("chain", ""))) {
                        words.add("=place-before=" + r.get(".id"));
                        break;
                    }
                }
                client.command(words.toArray(new String[0]));
                appendLog(sb, tr("✓ ဆိုင် network ကာကွယ်မှု ဆောက်ပြီးပါပြီ"));
            }

            // Default voucher profiles
            for (Pkg p : packages) {
                ensureProfile(client, p);
            }
            appendLog(sb, tr("✓ Voucher package တွေ အဆင်သင့်ဖြစ်ပါပြီ"));

            appendLog(sb, tr("\n🎉 အားလုံး ပြီးပါပြီ!\n")
                    + tr("Customer တွေက \"") + WIFI_SSID + tr("\" WiFi ကို ချိတ်ပြီး ")
                    + tr("voucher code ထည့်ရင် internet ရပါမယ်။\n")
                    + tr("အခု အောက်မှာ Voucher ထုတ်လို့ ရပါပြီ။"));
        });
    }

    /** Drop rule for port 53 on ether1, placed above the static rules. */
    private void blockWanDns(MikroTikClient client, String proto,
                             String wanIface) throws Exception {
        String comment = "MobileMasterVoucher-BlockDNS-" + proto;
        List<Map<String, String>> old = query(client,
                "/ip/firewall/filter/print", "?comment=" + comment);
        if (!old.isEmpty()) {
            client.command("/ip/firewall/filter/set",
                    "=.id=" + old.get(0).get(".id"),
                    "=chain=input", "=in-interface=" + wanIface,
                    "=protocol=" + proto, "=dst-port=53",
                    "=action=drop", "=disabled=no");
            return;
        }
        List<String> words = new java.util.ArrayList<>(java.util.Arrays.asList(
                "/ip/firewall/filter/add", "=chain=input",
                "=in-interface=" + wanIface,
                "=protocol=" + proto, "=dst-port=53", "=action=drop",
                "=comment=" + comment));
        for (Map<String, String> r : client.command("/ip/firewall/filter/print").rows) {
            if (!"yes".equals(r.get("dynamic"))) {
                words.add("=place-before=" + r.get(".id"));
                break;
            }
        }
        client.command(words.toArray(new String[0]));
    }

    /** Add profile with full protections. No silent minimal fallback:
     *  a trap is reported so shared-users/MAC settings are never
     *  dropped without the user knowing. */
    private void addProfile(MikroTikClient client, Pkg p) throws Exception {
        if (p.rate == null || p.rate.trim().isEmpty())
            throw new Exception(tr("ပလန် \"") + p.name + tr("\" မှာ Speed ")
                    + tr("မထည့်ရသေးပါ။ ပလန်ကို ပြင်ပြီး Speed ထည့်ပါ။"));
        client.command(PlanLogic.profileAddArgs(p.profile, p.rate, p.price,
                1, true, p.limit));
    }

    private void setProfile(MikroTikClient client, String id, Pkg p) throws Exception {
        if (p.rate == null || p.rate.trim().isEmpty())
            throw new Exception(tr("ပလန် \"") + p.name + tr("\" မှာ Speed ")
                    + tr("မထည့်ရသေးပါ။ ပလန်ကို ပြင်ပြီး Speed ထည့်ပါ။"));
        client.command(PlanLogic.profileSetArgs(id, p.rate, p.price,
                1, true, p.limit));
    }

    /**
     * Plan-save path. Returns "created", "updated", or "exists"
     * (existing router profile left untouched until user confirms).
     */
    private String ensureProfileForSave(MikroTikClient client, Pkg p,
                                        boolean updateExisting) throws Exception {
        List<Map<String, String>> rows =
                query(client, "/ip/hotspot/user/profile/print", "?name=" + p.profile);
        if (rows.isEmpty()) {
            addProfile(client, p);
            return "created";
        }
        if (!updateExisting) return "exists";
        setProfile(client, rows.get(0).get(".id"), p);
        return "updated";
    }

    /** Create the hotspot user profile if missing, else sync it to the
     *  app plan (speed, shared-users=1, MAC cookie). on-login script is
     *  not touched by profileSetArgs, so MMV2 binding is preserved. */
    private void ensureProfile(MikroTikClient client, Pkg p) throws Exception {
        runStage(tr("ပလန် profile စစ်/ပြင် (") + p.profile + ")", () -> {
            List<Map<String, String>> rows = query(client,
                    "/ip/hotspot/user/profile/print", "?name=" + p.profile);
            if (rows.isEmpty()) addProfile(client, p);
            else setProfile(client, rows.get(0).get(".id"), p);
        });
    }

    // ------------------------------------------------------------- vouchers

    private String randomCode() {
        return VoucherLogic.generateCode(random,
                VoucherLogic.CODE_ALNUM, 6);
    }

    /** Validate Create form, confirm large/warned batches, then create. */
    private void generateVouchers() {
        int planIdx = createPlanSpinner == null ? -1
                : createPlanSpinner.getSelectedItemPosition();
        final Pkg pkg = (planIdx >= 0 && planIdx < packages.size())
                ? packages.get(planIdx) : selectedPackage();
        if (pkg == null) {
            infoDialog(tr("ပလန် ရွေးပါ"),
                    tr("ပလန် မရှိသေးပါ။ ပလန် စာမျက်နှာမှာ အရင် ပလန် ဆောက်ပါ။"));
            return;
        }
        Integer qtyBox = createQtyField == null ? null
                : PlanLogic.parseIntOrNull(createQtyField.getText().toString());
        String qtyError = VoucherLogic.validateQuantity(qtyBox);
        if (qtyError != null) {
            if (createQtyField != null) {
                createQtyField.setError(qtyError);
                createQtyField.requestFocus();
            }
            toast(qtyError);
            return;
        }
        final int count = qtyBox;
        final int loginType = VoucherLogic.LOGIN_SINGLE;
        final int codeType = createCodeTypeSel;
        final int codeLen = createCodeLength();
        final boolean printAfter = createPrintCheck != null
                && createPrintCheck.isChecked();
        if (PlanLogic.parseLimit(pkg.limit) == null) {
            infoDialog(tr("ပလန် ပြင်ပါ"),
                    tr("ပလန် \"") + pkg.name + tr("\" မှာ သက်တမ်း မထည့်ရသေးပါ။ ")
                    + tr("သက်တမ်းမဲ့ Code တွေ မထုတ်မိအောင် ရပ်ထားပါတယ်။ ")
                    + tr("ပလန်စာမျက်နှာမှာ ဒီပလန်ကို ပြင်ပြီး သက်တမ်း ထည့်ပါ။"));
            return;
        }
        String warn = VoucherLogic.codeSpaceWarning(count, codeType, codeLen);
        if (count > 100 || warn != null) {
            StringBuilder msg = new StringBuilder();
            msg.append(planSummary(pkg)).append("\n");
            msg.append(tr("အရေအတွက်: ")).append(count).append(tr(" ခု\n"));
            msg.append("Code: ").append(codeLen).append(tr(" လုံး"));
            if (warn != null) msg.append("\n\n⚠ ").append(warn);
            if (count > 100)
                msg.append(tr("\n\nအရေအတွက် များလို့ အချိန် ခဏ ကြာနိုင်ပါတယ်။"));
            dlg().setTitle(tr("ဘောက်ချာ ") + count + tr(" ခု ထုတ်မလား?"))
                    .setMessage(msg.toString())
                    .setPositiveButton(tr("ဆက်ထုတ်မယ်"), (d, w) ->
                            startCreateVouchers(pkg, count, loginType,
                                    codeType, codeLen, printAfter))
                    .setNegativeButton(tr("မလုပ်တော့ပါ"), null).show();
            return;
        }
        startCreateVouchers(pkg, count, loginType, codeType, codeLen,
                printAfter);
    }

    private void setCreateProgress(int done, int total, boolean show) {
        ui.post(() -> {
            if (createProgressBar != null) {
                createProgressBar.setVisibility(show ? View.VISIBLE : View.GONE);
                createProgressBar.setMax(Math.max(1, total));
                createProgressBar.setProgress(done);
            }
            if (createProgressText != null) {
                createProgressText.setVisibility(show ? View.VISIBLE : View.GONE);
                if (show) createProgressText.setText(
                        tr("ထုတ်နေပါတယ်… ") + done + " / " + total + tr(" ခု"));
            }
            if (createCancelBtn != null)
                createCancelBtn.setVisibility(show ? View.VISIBLE : View.GONE);
        });
    }

    /**
     * Read a just-created voucher back from the gateway and verify
     * it (username=password=code, profile, server unset/all,
     * limit-uptime, data cap, marker, enabled). One repair attempt
     * via /ip/hotspot/user/set, then re-verify; a code that still
     * mismatches is disabled so it can never be sold broken.
     * Returns null when verified, else the Burmese mismatch reason.
     * IOException (connection lost) propagates to the caller.
     */
    private String verifyCreatedVoucher(MikroTikClient client,
            String code, String profile, String effLimit,
            long effLimitSec, long effBytes, String comment)
            throws Exception {
        for (int pass = 0; pass < 2; pass++) {
            List<Map<String, String>> rows = query(client,
                    "/ip/hotspot/user/print", "?name=" + code,
                    "=.proplist=.id,name,password,profile,server,"
                            + "limit-uptime,limit-bytes-total,disabled,"
                            + "comment");
            Map<String, String> row = rows.isEmpty() ? null : rows.get(0);
            String mismatch = VoucherLogic.verifyCreatedUser(row, code,
                    profile, effLimitSec, effBytes, comment);
            if (mismatch == null) return null;
            if (pass == 1 || row == null) {
                if (row != null) {
                    try {
                        client.command("/ip/hotspot/user/set",
                                "=.id=" + row.get(".id"),
                                "=disabled=yes");
                    } catch (Exception ignored) { }
                }
                return mismatch;
            }
            try {
                client.command("/ip/hotspot/user/set",
                        "=.id=" + row.get(".id"),
                        "=password=" + code,
                        "=profile=" + profile,
                        "=server=all",
                        "=limit-uptime=" + effLimit,
                        "=limit-bytes-total=" + effBytes,
                        "=comment=" + comment,
                        "=disabled=no");
            } catch (MikroTikClient.MikroTikException e) {
                return mismatch + " (" + e.getMessage() + ")";
            }
        }
        return tr("စစ်ဆေးမှု မအောင်မြင်ပါ");
    }

    /**
     * Bulk create on the background executor reusing one API connection.
     * Duplicate codes retry automatically; other traps count as failed
     * and the batch continues; Cancel keeps already-created vouchers.
     */
    private void startCreateVouchers(final Pkg pkg, final int count,
                                     final int loginType, final int codeType,
                                     final int codeLen,
                                     final boolean printAfter) {
        if (pkgSpinner != null) {
            int idx = packages.indexOf(pkg);
            if (idx >= 0) pkgSpinner.setSelection(idx);
        }
        if (qtyField != null) qtyField.setText(String.valueOf(count));
        createCancelled = false;
        setCreateProgress(0, count, true);
        withClient(tr("ဘောက်ချာ ") + count + tr(" ခု ထုတ်နေပါတယ်"), client -> {
            List<String[]> created = new ArrayList<>();
            int failed = 0;
            String failReason = "";
            try {
                ensureProfile(client, pkg);
                ensureValiditySystem(client);
                String batch = new SimpleDateFormat("yyyy-MM-dd HH:mm",
                        Locale.US).format(new Date());
                String comment = ValidityLogic.voucherComment(pkg.price,
                        batch, pkg.limit, pkg.expiryMode == 0);
                // Calendar validity: no cumulative limit-uptime
                // (0s) — EXP from first login governs (v6.28).
                String effLimit = ValidityLogic.effectiveLimitUptime(
                        pkg.limit, pkg.expiryMode == 0);
                long effLimitSec = VoucherLogic.durationSeconds(effLimit);
                long effBytes = PlanLogic.gbToBytes(pkg.dataGb);
                java.util.Set<String> used = new HashSet<>();
                synchronized (allVouchers) {
                    for (Map<String, String> r : allVouchers)
                        used.add(r.getOrDefault("name", ""));
                }
                for (int i = 0; i < count; i++) {
                    if (createCancelled) break;
                    boolean done = false;
                    for (int attempt = 0; attempt < 10 && !done; attempt++) {
                        String user = VoucherLogic.generateCode(
                                random, codeType, codeLen);
                        if (used.contains(user)) continue;
                        String pass = user;
                        // Record locally BEFORE sending, with plan:
                        // if the connection dies mid-add, the code
                        // is still known and resync can resend it
                        // instead of it silently never existing.
                        boolean hadMeta = localCodes().containsKey(user);
                        recordVoucherMeta(
                                java.util.Collections.singletonList(user),
                                batch, pkg, ResyncLogic.UNVERIFIED);
                        try {
                            client.command(VoucherLogic.userAddArgs(
                                    user, pass, pkg.profile, effLimit,
                                    effBytes, comment));
                            // Read the user back from the gateway:
                            // only a verified code is sellable.
                            String mismatch = verifyCreatedVoucher(
                                    client, user, pkg.profile,
                                    effLimit, effLimitSec, effBytes,
                                    comment);
                            used.add(user);
                            if (mismatch == null) {
                                recordVoucherMeta(
                                        java.util.Collections
                                                .singletonList(user),
                                        batch, pkg,
                                        ResyncLogic.VERIFIED);
                                created.add(new String[]{user, pass});
                            } else {
                                // Kept locally as unverified: resync
                                // can repair/resend it, never sold.
                                failed++;
                                if (failReason.isEmpty())
                                    failReason = tr("ဘောက်ချာ စစ်ဆေးမှု")
                                            + ": " + mismatch
                                            + tr(" — ဘောက်ချာစာမျက်နှာက ပြန်ပို့ခလုတ်နဲ့ ပြန်ပို့နိုင်ပါတယ်");
                            }
                            done = true;
                        } catch (java.io.IOException e) {
                            // Connection lost mid-batch: the attempted
                            // code stays recorded unverified (it may
                            // or may not be on the gateway); resync
                            // checks and resends only if missing.
                            failed++;
                            if (failReason.isEmpty())
                                failReason = tr("Router နဲ့ ချိတ်ဆက်မှု ပြတ်သွားပါတယ်")
                                        + tr(" — ဘောက်ချာစာမျက်နှာက ပြန်ပို့ခလုတ်နဲ့ စစ်ပြီး ပြန်ပို့နိုင်ပါတယ်");
                            done = true;
                            createCancelled = true;
                        } catch (MikroTikClient.MikroTikException e) {
                            if (VoucherLogic.isDuplicateTrap(e.getMessage())) {
                                // Existing gateway user, not ours:
                                // drop the record we just wrote.
                                if (!hadMeta) forgetVoucherMeta(user);
                                used.add(user);
                                continue; // retry with a new code
                            }
                            // Router rejected the add: code was
                            // never issued, do not keep/resync it.
                            if (!hadMeta) forgetVoucherMeta(user);
                            failed++;
                            if (failReason.isEmpty())
                                failReason = PlanLogic.stageMessage(
                                        tr("ဘောက်ချာ user ထည့်"),
                                        e.getMessage());
                            done = true; // counted failed, batch continues
                        }
                    }
                    if (!done) {
                        failed++;
                        if (failReason.isEmpty())
                            failReason = tr("Code အသစ် ထုတ်မရပါ (ထပ်နေလို့)");
                    }
                    if (i % 5 == 4 || i == count - 1)
                        setCreateProgress(created.size() + failed, count, true);
                }
                List<String> codes = new ArrayList<>();
                for (String[] pair : created) codes.add(pair[0]);
                lastCodes = new ArrayList<>(codes);
                lastCreated.clear();
                lastCreated.addAll(created);
                lastCreatedPkg = pkg;
                lastLoginType = loginType;
                if (!codes.isEmpty()) recordVoucherMeta(codes, batch,
                        pkg, ResyncLogic.VERIFIED);
                lastShareText = buildShareText(created, pkg, loginType);
                StringBuilder display = new StringBuilder(pkg.label).append("\n");
                for (String[] pair : created) {
                    display.append(pair[0]).append("\n");
                }
                ui.post(() -> codesView.setText(display.toString()));
                try { fetchVouchersQuiet(client); } catch (Exception ignored) { }
                final int fCreated = created.size();
                final int fFailed = failed;
                final String fReason = failReason;
                final boolean fCancelled = createCancelled;
                log(tr("✅ ဘောက်ချာ ") + fCreated + tr(" ခု ထုတ်ပြီးပါပြီ (")
                        + pkg.label + ")");
                ui.post(() -> {
                    if (printAfter && fCreated > 0) {
                        toast(tr("✅ ဘောက်ချာ ") + fCreated
                                + tr(" ခု ထုတ်ပြီးပါပြီ — Print ထုတ်နေပါတယ်"));
                        printVouchers();
                        showPage(2);
                        return;
                    }
                    StringBuilder msg = new StringBuilder();
                    msg.append(tr("✅ ဘောက်ချာ ")).append(fCreated)
                            .append(tr(" ခု ထုတ်ပြီးပါပြီ။\n"))
                            .append(planSummary(pkg));
                    if (fCancelled)
                        msg.append(tr("\n⏹ ရပ်လိုက်လို့ ကျန်တာ မထုတ်တော့ပါ။"));
                    if (fFailed > 0)
                        msg.append("\n❌ ").append(fFailed)
                                .append(tr(" ခု ထုတ်မရပါ။"))
                                .append(fReason.isEmpty() ? ""
                                        : tr("\nအကြောင်းရင်း: ") + fReason);
                    dlg().setTitle(tr("ဘောက်ချာ ထုတ်ပြီးပါပြီ"))
                            .setMessage(msg.toString())
                            .setPositiveButton(tr("Print ထုတ်မယ်"), (d, w) -> {
                                printVouchers();
                                showPage(2);
                            })
                            .setNeutralButton(tr("Share ပို့မယ်"), (d, w) -> {
                                shareCodes();
                                showPage(2);
                            })
                            .setNegativeButton(tr("ဘောက်ချာစာရင်း ကြည့်မယ်"),
                                    (d, w) -> showPage(2))
                            .show();
                });
            } finally {
                setCreateProgress(created.size() + failed, count, false);
            }
        });
    }

    private String buildShareText(List<String[]> created, Pkg pkg,
                                  int loginType) {
        StringBuilder share = new StringBuilder();
        share.append(shopName()).append(" WiFi\n");
        share.append(tr("ပလန်: ")).append(planSummary(pkg)).append("\n");
        share.append(tr("WiFi နာမည်: ")).append(wifiName()).append("\n");
        {
            share.append("Code");
            if (created.size() > 1) share.append(tr(" များ"));
            share.append(":\n");
            for (String[] pair : created) share.append(pair[0]).append("\n");
            share.append(tr("WiFi ချိတ်ပြီး code ထည့်ပါ။"));
        }
        share.append(tr(" Code တခုကို ဖုန်းတလုံးပဲ သုံးလို့ရပါတယ်။"));
        return share.toString();
    }

    private void shareCodes() {
        if (!lastCreated.isEmpty() && lastCreatedPkg != null)
            lastShareText = buildShareText(lastCreated, lastCreatedPkg,
                    lastLoginType);
        if (lastShareText.isEmpty()) {
            toast(tr("အရင် ဘောက်ချာ ထုတ်ပါ"));
            return;
        }
        final List<String> codes = new ArrayList<>(lastCodes);
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, lastShareText);
        startActivity(Intent.createChooser(intent, tr("Voucher ပို့ရန်")));
        confirmShared(codes);
    }

    /** Mark printed/sold only after the user confirms the share/print
     *  actually happened (chooser/Print cancel must not mark). */
    private void confirmShared(final List<String> codes) {
        if (codes == null || codes.isEmpty()) return;
        dlg().setTitle(tr("ပို့ပြီးပြီလား?"))
                .setMessage("Code " + codes.size() + tr(" ခုကို customer ဆီ ")
                        + tr("ပို့ပြီးရင် \"ပို့ပြီး မှတ်မယ်\" နှိပ်ပါ။ ")
                        + tr("မပို့ရသေးရင် မမှတ်ပါနဲ့။"))
                .setPositiveButton(tr("ပို့ပြီး မှတ်မယ်"),
                        (d, w) -> markPrinted(codes))
                .setNegativeButton(tr("မပို့ရသေးပါ"), null).show();
    }

    // ------------------------------------------------------ plan cards

    // Muted professional accents only (price chips), no rainbow.
    private static final int[] PLAN_COLORS = {
            Color.rgb(11, 95, 165), Color.rgb(14, 124, 102),
            Color.rgb(146, 96, 16), Color.rgb(71, 85, 119)};

    private String appVersion() {
        try {
            return getPackageManager()
                    .getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }

    /** "5000000/5000000" -> "5M/5M" for display only. */
    private static String shortRate(String rate) {
        return rate.replaceAll("000000(?!\\d)", "M")
                .replaceAll("000(?!\\d)", "k");
    }

    private TextView chip(String text, int color) {
        TextView c = text(text, 12, color, true);
        c.setBackground(surface(tint(color, 30), 999, 0));
        c.setPadding(dp(9), dp(3), dp(9), dp(3));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(8), 0, 0, 0);
        c.setLayoutParams(lp);
        return c;
    }

    private void renderPlans() {
        updateCounts();
        if (planList == null) return;
        planList.removeAllViews();
        for (int i = 0; i < packages.size(); i++) {
            final int idx = i;
            final Pkg p = packages.get(i);
            int color = PLAN_COLORS[i % PLAN_COLORS.length];
            LinearLayout cardLayout = new LinearLayout(this);
            cardLayout.setOrientation(LinearLayout.HORIZONTAL);
            cardLayout.setGravity(Gravity.CENTER_VERTICAL);
            cardLayout.setPadding(dp(14), dp(12), dp(14), dp(12));
            cardLayout.setBackground(surface(CARD, 18, LINE));
            cardLayout.setElevation(dp(1));
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            cardLp.setMargins(0, 0, 0, dp(8));
            cardLayout.setLayoutParams(cardLp);

            TextView icon = text("▤", 16, BLUE, true);
            icon.setGravity(Gravity.CENTER);
            icon.setBackground(surface(SKY, 13, 0));
            icon.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
            cardLayout.addView(icon);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(dp(12), 0, 0, 0);
            col.setLayoutParams(new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            LinearLayout nameRow = new LinearLayout(this);
            nameRow.setOrientation(LinearLayout.HORIZONTAL);
            nameRow.setGravity(Gravity.CENTER_VERTICAL);
            TextView planNameView = text(p.name, 14, NAVY, true);
            planNameView.setSingleLine(true);
            planNameView.setEllipsize(android.text.TextUtils.TruncateAt.END);
            col.addView(planNameView);
            nameRow.addView(chip(p.price > 0 ? myNum(p.price) + tr(" ကျပ်")
                    : tr("ဈေးမထည့်ရသေး"), color));
            if (p.macBind) nameRow.addView(chip("MAC", color));
            nameRow.setPadding(0, dp(4), 0, 0);
            for (int k = 0; k < nameRow.getChildCount(); k++)
                ((TextView) nameRow.getChildAt(k)).setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
            col.addView(nameRow);
            StringBuilder sub = new StringBuilder();
            int[] lim = PlanLogic.parseLimit(p.limit);
            sub.append(p.dataGb > 0
                    ? PlanLogic.formatSpeed(p.dataGb) + " GB"
                    : tr("Data အကန့်အသတ်မရှိ"));
            sub.append("   •   ").append(lim != null
                    ? myNum(lim[0]) + (lim[1] == 1 ? "d" : "h") : p.limit);
            TextView subView = text(sub.toString(), 12, MUTED, false);
            subView.setPadding(0, dp(2), 0, 0);
            col.addView(subView);
            cardLayout.addView(col);

            Button edit = outlineButton("✏", color);
            edit.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            edit.setLayoutParams(new LinearLayout.LayoutParams(dp(42), dp(42)));
            edit.setOnClickListener(v -> editPlan(idx));
            cardLayout.addView(edit);
            Button del = outlineButton("🗑", RED);
            del.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            LinearLayout.LayoutParams delLp =
                    new LinearLayout.LayoutParams(dp(42), dp(42));
            delLp.setMargins(dp(6), 0, 0, 0);
            del.setLayoutParams(delLp);
            del.setOnClickListener(v -> confirmPlanDelete(idx));
            cardLayout.addView(del);
            planList.addView(cardLayout);
        }
    }

    private void editPlan(int idx) {
        if (idx < 0 || idx >= packages.size()) return;
        editingPlan = idx;
        Pkg p = packages.get(idx);
        nameField.setText(p.name);
        int[] lim = PlanLogic.parseLimit(p.limit);
        if (lim != null) {
            durField.setText(String.valueOf(lim[0]));
            unitSpinner.setSelection(lim[1] == 1 ? 0 : 1);
        } else {
            durField.setText("");
            unitSpinner.setSelection(0);
        }
        priceField.setText(p.price > 0 ? String.valueOf(p.price) : "");
        double down = PlanLogic.downloadFromRate(p.rate);
        double up = PlanLogic.uploadFromRate(p.rate);
        speedField.setText(down > 0 ? PlanLogic.formatSpeed(down) : "");
        uploadField.setText(up > 0 ? PlanLogic.formatSpeed(up) : "");
        userLimitField.setText("1");
        planTypeSpinner.setSelection(Math.max(0, Math.min(2, p.planType)));
        expirySpinner.setSelection(Math.max(0, Math.min(1, p.expiryMode)));
        macBindCheck.setChecked(true);
        dataField.setText(PlanLogic.formatSpeed(p.dataGb));
        for (EditText f : new EditText[]{nameField, durField, priceField,
                speedField, uploadField, userLimitField, dataField}) f.setError(null);
        planSaveBtn.setText(tr("သိမ်းမည်"));
        planDeleteBtn.setVisibility(View.VISIBLE);
        planFormTitle.setText(tr("ပလန် ပြင်ရန်"));
        planStatus.setText("");
        planStatus.setVisibility(View.GONE);
        showPlanForm();
        scrollToTop();
        nameField.requestFocus();
    }

    /** Pull plans from the router and merge any we don't have yet.
     *  Existing local plans (price/limit/data) are never overwritten
     *  or duplicated; imported profiles get price 0 = "ဈေးမထည့်ရသေး"
     *  until Master Soe edits them. Merge happens on the UI thread. */
    private void fetchPlansFromRouter() {
        withClient(tr("ပလန်များ ကြည့်နေပါတယ်"), client -> {
            final List<Map<String, String>> rows =
                    query(client, "/ip/hotspot/user/profile/print");
            ui.post(() -> {
                int added = 0, total = 0;
                for (Map<String, String> r : rows) {
                    String name = r.getOrDefault("name", "");
                    if (name.isEmpty() || name.equals("default")) continue;
                    total++;
                    boolean known = false;
                    for (Pkg p : packages)
                        if (p.profile.equalsIgnoreCase(name)) known = true;
                    if (!known) {
                        // Import exactly what the router says. Unlimited
                        // rate stays blank and unknown duration stays
                        // blank (edit required) — never invent 5M/1d,
                        // and session-timeout is NOT voucher validity.
                        String rate = r.getOrDefault("rate-limit", "");
                        Pkg imported = new Pkg(name + tr(" — ဈေးမထည့်ရသေး"),
                                name, "", 0, rate, name, 0);
                        imported.sharedUsers = 1;
                        imported.macBind = true;
                        imported.expiryMode = 1; // uptime until edited
                        packages.add(imported);
                        added++;
                    }
                }
                savePackages();
                String msg = tr("Router မှာ ပလန် ") + total + tr(" ခု ရှိပါတယ်")
                        + (added > 0
                            ? tr("။ အသစ် ") + added + tr(" ခု စာရင်းထဲ ထည့်လိုက်ပါပြီ။ ")
                              + tr("ဈေးနှုန်းထည့်ဖို့ ကတ်ပေါ်က \"✏ ပြင်\" နှိပ်ပါ။")
                            : tr("။ စာရင်းထဲက ပလန်တွေနဲ့ တူပြီးသားပါ။"));
                log("✅ " + msg);
                planDialog(tr("ပလန်များ ပြန်ကြည့်ပြီးပါပြီ ✅"), msg);
            });
        });
    }

    // ---------------------------------------------------- voucher list

    private java.util.Set<String> printedCache = null;

    private java.util.Set<String> printedCodes() {
        if (printedCache != null) return printedCache;
        String saved = prefs().getString("printed_codes", "");
        java.util.Set<String> set = new java.util.HashSet<>();
        if (saved != null && !saved.isEmpty()) {
            for (String c : saved.split(",")) set.add(c);
        }
        printedCache = set;
        return set;
    }

    private void markPrinted(List<String> codes) {
        if (codes == null || codes.isEmpty()) return;
        java.util.Set<String> set = printedCodes();
        set.addAll(codes);
        StringBuilder sb = new StringBuilder();
        for (String c : set) {
            if (sb.length() > 0) sb.append(",");
            sb.append(c);
        }
        prefs().edit().putString("printed_codes", sb.toString()).apply();
        renderVouchers();
    }

    private void forgetPrinted(String code) {
        java.util.Set<String> set = printedCodes();
        if (set.remove(code)) {
            StringBuilder sb = new StringBuilder();
            for (String c : set) {
                if (sb.length() > 0) sb.append(",");
                sb.append(c);
            }
            prefs().edit().putString("printed_codes", sb.toString()).apply();
        }
    }

    /** Local generation records: code -> [createdMillis, batch]. */
    private Map<String, String[]> voucherMeta() {
        Map<String, String[]> map = new HashMap<>();
        for (ResyncLogic.LocalCode c : localCodes().values())
            map.put(c.code, new String[]{
                    String.valueOf(c.createdMs), c.batch});
        return map;
    }

    /** Full local records incl. plan data for resync (v7.2). */
    private Map<String, ResyncLogic.LocalCode> localCodes() {
        return ResyncLogic.parseMeta(
                prefs().getString("voucher_meta", ""));
    }

    private void saveLocalCodes(Map<String, ResyncLogic.LocalCode> map) {
        // commit (not apply): a code attempted right before a
        // connection loss / app kill must still be recorded.
        prefs().edit().putString("voucher_meta",
                ResyncLogic.serializeMeta(map)).commit();
    }

    private void recordVoucherMeta(List<String> codes, String batch) {
        recordVoucherMeta(codes, batch, null, "");
    }

    /**
     * Record created/attempted codes locally WITH their plan, so a
     * code that never reached the gateway can be resent later with
     * the original plan (v7.2 resync). state is verified/unverified.
     */
    private void recordVoucherMeta(List<String> codes, String batch,
                                   Pkg pkg, String state) {
        if (codes == null || codes.isEmpty()) return;
        Map<String, ResyncLogic.LocalCode> map = localCodes();
        long now = System.currentTimeMillis();
        for (String code : codes) {
            ResyncLogic.LocalCode c = map.get(code);
            if (c == null) {
                c = new ResyncLogic.LocalCode();
                c.code = code;
                c.createdMs = now;
                map.put(code, c);
            }
            if (batch != null && !batch.isEmpty()) c.batch = batch;
            if (pkg != null) {
                c.profile = pkg.profile;
                c.price = pkg.price;
                c.limit = pkg.limit;
                c.dataGb = pkg.dataGb;
                c.expiryMode = pkg.expiryMode;
            }
            if (state != null && !state.isEmpty()) c.state = state;
        }
        saveLocalCodes(map);
    }

    /** Forget a local record (deleted in app / rejected create), so
     *  resync never resurrects a code the owner removed. */
    private void forgetVoucherMeta(String code) {
        if (code == null || code.isEmpty()) return;
        Map<String, ResyncLogic.LocalCode> map = localCodes();
        if (map.remove(code) != null) saveLocalCodes(map);
    }

    // ------------------------------------------ missing-code resync

    /** Plan to rebuild one local code with, or null if unknown.
     *  Stored plan data wins over today's edited plan; a sales
     *  ledger profile is the fallback for legacy records. */
    private Pkg pkgForLocal(ResyncLogic.LocalCode c,
                            Map<String, String> ledgerPlanByCode) {
        if (c.hasPlan()) {
            Pkg base = planForProfile(c.profile);
            Pkg p = new Pkg(c.profile, c.profile, c.limit,
                    c.price > 0 ? c.price
                            : (base != null ? base.price : 0),
                    base != null ? base.rate : "5M/5M",
                    base != null ? base.name : c.profile, c.dataGb);
            if (base != null) {
                p.sharedUsers = base.sharedUsers;
                p.macBind = base.macBind;
                p.planType = base.planType;
            }
            p.expiryMode = c.expiryMode;
            return p;
        }
        String profile = ledgerPlanByCode == null ? null
                : ledgerPlanByCode.get(c.code);
        if (profile != null && !profile.isEmpty()) {
            Pkg base = planForProfile(profile);
            if (base != null) return base;
        }
        return null;
    }

    /** Ledger code -> profile, any router id (IP changes split ids). */
    private Map<String, String> ledgerPlanByCode() {
        Map<String, String> map = new HashMap<>();
        for (SalesLedger.Sale s : salesLedger().list())
            if (!s.code.isEmpty() && !s.plan.isEmpty()
                    && !SalesLedger.VOID.equals(s.status))
                map.putIfAbsent(s.code, s.plan);
        return map;
    }

    /**
     * Compare local created/printed codes with the gateway and
     * offer to resend the missing ones (v7.2). Plan-known codes
     * resend with their original plan; unknown-plan codes are
     * listed separately and only sent after the owner picks a
     * plan — never guessed. Nothing is ever deleted here.
     */
    private void resyncMissingDialog() {
        withClient(tr("Router မှာ မရှိတဲ့ code စစ်နေပါတယ်"), client -> {
            List<Map<String, String>> rows = query(client,
                    "/ip/hotspot/user/print",
                    "=.proplist=name,profile");
            java.util.Set<String> routerNames = new HashSet<>();
            for (Map<String, String> r : rows) {
                String n = r.getOrDefault("name", "").trim();
                if (!n.isEmpty()) routerNames.add(n);
            }
            Map<String, ResyncLogic.LocalCode> meta = localCodes();
            // Heal state: recorded codes that ARE on the gateway
            // (e.g. add succeeded before a connection loss).
            boolean healed = false;
            for (String code : ResyncLogic.presentCodes(meta,
                    routerNames)) {
                ResyncLogic.LocalCode c = meta.get(code);
                if (c != null && !ResyncLogic.VERIFIED.equals(c.state)) {
                    c.state = ResyncLogic.VERIFIED;
                    healed = true;
                }
            }
            if (healed) saveLocalCodes(meta);
            // Candidates: meta + printed only. The sales ledger is
            // plan evidence, NOT a candidate source — it keeps
            // every code ever sold, incl. expired/deleted ones,
            // and using it flooded the list with 1700+ old codes.
            java.util.Set<String> extra = new HashSet<>(printedCodes());
            Map<String, String> ledgerPlan = ledgerPlanByCode();
            List<ResyncLogic.LocalCode> missing =
                    ResyncLogic.missing(meta, extra, routerNames);
            ui.post(() -> showResyncDialog(missing, ledgerPlan,
                    routerNames, extra));
        });
    }

    /**
     * v7.4: default shows ONLY recent codes (unverified attempts
     * + created within 7 days). Old records (used/expired/deleted,
     * 1700+ on his phone) are hidden behind one count line and
     * never sent in bulk. A specific old code is fixed by search:
     * type it, pick its plan, tick it, send selected only.
     *
     * v7.5 safety: NOTHING is pre-ticked (407 recent codes all
     * ticked scared him, rightly). A code missing on the router
     * has no usage record, so used/unused is unknowable and the
     * UI says so; cards show only phone-record hints (printed /
     * sale ledger / batch). Only a code he typed in search
     * starts ticked, because he chose it deliberately.
     */
    /** Short code list for a message (first 20, then count). */
    private String joinCodes(List<String> codes) {
        StringBuilder sb = new StringBuilder();
        int shown = Math.min(codes.size(), 20);
        for (int i = 0; i < shown; i++) {
            if (i > 0) sb.append(", ");
            sb.append(codes.get(i));
        }
        if (codes.size() > shown)
            sb.append(tr(" … နောက်ထပ် "))
                    .append(myNum(codes.size() - shown)).append(tr(" ခု"));
        return sb.toString();
    }

    private void showResyncDialog(
            List<ResyncLogic.LocalCode> missing,
            Map<String, String> ledgerPlan,
            java.util.Set<String> routerNames,
            java.util.Set<String> printed) {
        List<List<ResyncLogic.LocalCode>> parts =
                ResyncLogic.partitionRecent(missing,
                        System.currentTimeMillis());
        List<ResyncLogic.LocalCode> recent = parts.get(0);
        List<ResyncLogic.LocalCode> old = parts.get(1);
        if (missing.isEmpty()) {
            infoDialog(tr("Router မှာ မရှိတဲ့ code မရှိပါ ✅"),
                    tr("ထုတ်ထားတဲ့ code အားလုံး Router ထဲမှာ ရှိပါတယ်။"));
            return;
        }
        Map<String, Pkg> assigned = new HashMap<>();
        for (ResyncLogic.LocalCode c : missing) {
            Pkg p = pkgForLocal(c, ledgerPlan);
            if (p != null) assigned.put(c.code, p);
        }
        // v7.5: nothing starts ticked. Resending a used code
        // gives free internet, and used/unused cannot be known
        // for a code missing on the router — he ticks only codes
        // he still holds unsold (or searches one deliberately).
        java.util.Set<String> selected = new HashSet<>();

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(6), dp(20), dp(16));

        // Plain warning first: used/unused is unknowable here.
        TextView warn = text(tr("⚠️ သုံးပြီး/မသုံးပြီး မသိနိုင်ပါ — "
                + "လက်ထဲမှာ မရောင်းရသေးတဲ့ code ပဲ ရွေးပို့ပါ။")
                + "\n" + tr("customer ပြန်လာပြတဲ့ code ကိုလည်း "
                        + "ပို့လို့ ရပါတယ်။"), 14, RED, true);
        warn.setPadding(dp(14), dp(10), dp(14), dp(10));
        warn.setBackground(surface(FIELD_BG, 14, LINE));
        box.addView(warn);
        box.addView(spacer(12));

        // Search one specific code (old ones included).
        box.addView(text(tr("code တစ်ခု ရှာပြီး ပို့မယ်"), 14, NAVY, true));
        box.addView(spacer(4));
        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        EditText searchField = field("",
                android.text.InputType.TYPE_CLASS_TEXT);
        searchField.setHint(tr("code ရိုက်ထည့်ပါ"));
        searchField.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        searchRow.addView(searchField);
        searchRow.addView(gap());
        Button searchBtn = outlineButton(tr("ရှာမယ်"), TEAL);
        searchBtn.setLayoutParams(new LinearLayout.LayoutParams(
                dp(96), dp(52)));
        searchRow.addView(searchBtn);
        box.addView(searchRow);
        box.addView(spacer(12));

        // v7.8: codes off physical unsold cards, many at once.
        // Sale record cannot identify them (all 410 show sold),
        // so he types/pastes the card codes and we match them.
        box.addView(text(tr("card က code တွေ ထည့်မယ်"),
                14, NAVY, true));
        box.addView(spacer(2));
        box.addView(text(tr("လက်ထဲက မရောင်းရသေး card ပေါ်က code "
                + "တွေကို တစ်ကြောင်းတစ်ခု ရိုက်ထည့်ပါ။"),
                12, MUTED, false));
        box.addView(spacer(4));
        EditText cardField = field("",
                android.text.InputType.TYPE_CLASS_TEXT
                        | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        cardField.setHint(tr("code တွေ ရိုက်ထည့်ပါ"));
        cardField.setMinLines(3);
        cardField.setGravity(Gravity.TOP);
        box.addView(cardField);
        box.addView(spacer(6));
        Button cardBtn = outlineButton(tr("စစ်မယ်"), TEAL);
        box.addView(cardBtn);
        box.addView(spacer(10));

        TextView count = text("", 19, NAVY, true);
        box.addView(count);
        TextView sub = text("", 13, MUTED, false);
        box.addView(sub);
        box.addView(spacer(8));
        // v7.7 sale filter. Default: no sale record (best unsold
        // signal; audit in ResyncLogic — not proof of unsold).
        int[] saleFilter = {ResyncLogic.SALE_UNSOLD};
        Runnable[] showDefaultRef = new Runnable[1];
        java.util.Set<String> ledgerCodes = ledgerPlan == null
                ? new HashSet<>() : ledgerPlan.keySet();
        int unsoldN = ResyncLogic.filterBySale(recent, ledgerCodes,
                ResyncLogic.SALE_UNSOLD).size();
        int soldN = recent.size() - unsoldN;
        String[] chipLabels = {
                tr("အားလုံး") + " " + myNum(recent.size()),
                tr("မရောင်းရသေး") + " " + myNum(unsoldN),
                tr("ရောင်းပြီး") + " " + myNum(soldN)};
        int[] chipModes = {ResyncLogic.SALE_ALL,
                ResyncLogic.SALE_UNSOLD, ResyncLogic.SALE_SOLD};
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        Button[] saleChips = new Button[3];
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            Button chip = new Button(this);
            chip.setText(chipLabels[i]);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            chip.setAllCaps(false);
            chip.setTypeface(Typeface.DEFAULT_BOLD);
            chip.setSingleLine(true);
            chip.setEllipsize(android.text.TextUtils.TruncateAt.END);
            chip.setPadding(dp(6), dp(6), dp(6), dp(6));
            chip.setMinWidth(0);
            chip.setMinimumWidth(0);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    0, dp(48), 1f);
            clp.setMargins(0, 0, i < 2 ? dp(8) : 0, 0);
            chip.setLayoutParams(clp);
            chip.setOnClickListener(v -> {
                saleFilter[0] = chipModes[idx];
                if (showDefaultRef[0] != null) showDefaultRef[0].run();
            });
            saleChips[i] = chip;
            chipRow.addView(chip);
        }
        box.addView(chipRow);
        box.addView(spacer(4));
        box.addView(text(tr("ဖုန်းထဲက ရောင်းမှတ်တမ်းအရပဲ ခွဲထားတာပါ — "
                + "မရောင်းရသေးတာ အတိအကျ မဟုတ်ပါ။"),
                12, MUTED, false));
        box.addView(spacer(8));
        LinearLayout selectRow = new LinearLayout(this);
        selectRow.setOrientation(LinearLayout.HORIZONTAL);
        Button selectAllBtn = outlineButton(
                tr("ဒီအဖွဲ့ အားလုံး ရွေးမယ်"), TEAL);
        selectAllBtn.setSingleLine(true);
        selectAllBtn.setEllipsize(
                android.text.TextUtils.TruncateAt.END);
        selectAllBtn.setLayoutParams(new LinearLayout.LayoutParams(
                0, dp(48), 1f));
        Button clearSelBtn = outlineButton(tr("ရွေးထားတာ ဖြုတ်မယ်"), MUTED);
        clearSelBtn.setSingleLine(true);
        clearSelBtn.setEllipsize(
                android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams clearLp =
                new LinearLayout.LayoutParams(0, dp(48), 1f);
        clearLp.setMargins(dp(8), 0, 0, 0);
        clearSelBtn.setLayoutParams(clearLp);
        selectRow.addView(selectAllBtn);
        selectRow.addView(clearSelBtn);
        box.addView(selectRow);
        box.addView(spacer(10));
        // Share the FULL recent list (not just ticked/shown) as
        // CSV so the gateway checker can verify each code.
        Button shareListBtn = outlineButton(
                tr("📤 စာရင်း ပို့မယ်") + " ("
                        + myNum(recent.size()) + tr(" ခု)"), TEAL);
        shareListBtn.setEnabled(!recent.isEmpty());
        shareListBtn.setAlpha(recent.isEmpty() ? 0.45f : 1f);
        shareListBtn.setOnClickListener(v -> {
            dlg().setTitle(tr("📤 စာရင်း ပို့မယ်"))
                    .setMessage(tr("ဒီစာရင်းထဲမှာ သုံးလို့ရတဲ့ "
                            + "code အစစ်တွေ ပါပါတယ်။\nManus ကိုပဲ "
                            + "ပို့ပါ။ တခြားသူကို မပို့ပါနဲ့။"))
                    .setPositiveButton(tr("ပို့မယ်"), (d, w) -> {
                        Map<String, String> planByCode =
                                new HashMap<>();
                        for (Map.Entry<String, Pkg> e
                                : assigned.entrySet())
                            planByCode.put(e.getKey(),
                                    e.getValue().profile);
                        String csv = ResyncLogic.exportCsv(recent,
                                planByCode, printed,
                                ledgerPlan == null ? null
                                        : ledgerPlan.keySet());
                        shareMissingCsvFile(csv, recent.size());
                    })
                    .setNeutralButton(tr("အပိုင်းလိုက် ပို့မယ်"),
                            (d, w) -> {
                        Map<String, String> planByCode =
                                new HashMap<>();
                        for (Map.Entry<String, Pkg> e
                                : assigned.entrySet())
                            planByCode.put(e.getKey(),
                                    e.getValue().profile);
                        String csv = ResyncLogic.exportCsv(recent,
                                planByCode, printed,
                                ledgerPlan == null ? null
                                        : ledgerPlan.keySet());
                        shareMissingCsvParts(csv, 0);
                    })
                    .setNegativeButton(tr("မလုပ်တော့ပါ"), null)
                    .show();
        });
        box.addView(shareListBtn);
        box.addView(spacer(10));
        LinearLayout listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        box.addView(listBox);

        String[] planItems = new String[packages.size() + 1];
        planItems[0] = tr("ပလန် ရွေးပါ");
        for (int i = 0; i < packages.size(); i++)
            planItems[i + 1] = planSummary(packages.get(i));

        Button sendBtn = bigButton(tr("ရွေးထားတာ ပို့မယ်"), TEAL);
        TextView hint = text("", 13, AMBER, true);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, dp(8), 0, dp(4));
        Button cancelBtn = outlineButton(tr("မလုပ်တော့ပါ"), MUTED);

        // Codes currently on screen; send uses ticked ones only.
        List<ResyncLogic.LocalCode> visible = new ArrayList<>();
        selectAllBtn.setOnClickListener(v -> {
            for (ResyncLogic.LocalCode c : visible) selected.add(c.code);
            if (showDefaultRef[0] != null) showDefaultRef[0].run();
        });
        clearSelBtn.setOnClickListener(v -> {
            selected.clear();
            if (showDefaultRef[0] != null) showDefaultRef[0].run();
        });

        Runnable refresh = () -> {
            List<ResyncLogic.LocalCode> sel =
                    ResyncLogic.selectedOnly(visible, selected);
            boolean planMissing = false;
            for (ResyncLogic.LocalCode c : sel)
                if (assigned.get(c.code) == null) planMissing = true;
            boolean ready = !sel.isEmpty() && !planMissing;
            sendBtn.setText(sel.isEmpty()
                    ? tr("code ရွေးပေးပါ")
                    : tr("ရွေးထားတာ ပို့မယ်") + " ("
                            + myNum(sel.size()) + tr(" ခု)"));
            sendBtn.setEnabled(ready);
            sendBtn.setAlpha(ready ? 1f : 0.45f);
            hint.setText(sel.isEmpty()
                    ? tr("ပို့ချင်တဲ့ code ကို အမှန်ခြစ်ပေးပါ")
                    : planMissing ? tr("ပလန် ရွေးပေးပါ")
                    : tr("အဆင်သင့်ပါ — ပို့လို့ ရပါပြီ"));
            hint.setTextColor(ready ? TEAL : AMBER);
        };

        // Rebuild the card list for a given set of codes.
        java.util.function.Consumer<List<ResyncLogic.LocalCode>>
                render = items -> {
            visible.clear();
            visible.addAll(items);
            listBox.removeAllViews();
            int shown = Math.min(items.size(), 60);
            SimpleDateFormat df = new SimpleDateFormat(
                    "yyyy-MM-dd", Locale.US);
            for (int i = 0; i < shown; i++) {
                ResyncLogic.LocalCode c = items.get(i);
                LinearLayout rowBox = new LinearLayout(this);
                rowBox.setOrientation(LinearLayout.VERTICAL);
                rowBox.setPadding(dp(14), dp(10), dp(14), dp(10));
                rowBox.setBackground(surface(FIELD_BG, 14, LINE));
                LinearLayout.LayoutParams rlp =
                        new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.setMargins(0, 0, 0, dp(8));
                rowBox.setLayoutParams(rlp);
                LinearLayout head = new LinearLayout(this);
                head.setOrientation(LinearLayout.HORIZONTAL);
                head.setGravity(Gravity.CENTER_VERTICAL);
                CheckBox tick = new CheckBox(this);
                tick.setChecked(selected.contains(c.code));
                tick.setOnCheckedChangeListener((btn, checked) -> {
                    if (checked) selected.add(c.code);
                    else selected.remove(c.code);
                    refresh.run();
                });
                head.addView(tick);
                TextView codeText = text(c.code, 17, NAVY, true);
                codeText.setTypeface(Typeface.MONOSPACE,
                        Typeface.BOLD);
                head.addView(codeText);
                rowBox.addView(head);
                rowBox.addView(text(c.createdMs > 0
                        ? tr("ထုတ်ချိန် — ")
                                + df.format(new Date(c.createdMs))
                        : tr("ထုတ်ချိန် မသိပါ (code အဟောင်း)"),
                        12, MUTED, false));
                // Phone-record hints only — never usage. A code
                // missing on the router has no usage record, so
                // used/unused must not be implied here (v7.5).
                int hints = ResyncLogic.hintFlags(c,
                        printed != null && printed.contains(c.code),
                        ledgerPlan != null
                                && ledgerPlan.containsKey(c.code));
                String hintLine;
                if (hints == 0) {
                    hintLine = tr("မှတ်တမ်း မရှိပါ");
                } else {
                    StringBuilder hb = new StringBuilder(
                            tr("ဖုန်းထဲက မှတ်တမ်း — "));
                    hb.append((hints & ResyncLogic.HINT_PRINTED) != 0
                            ? tr("ပုံနှိပ်ပြီး")
                            : tr("ပုံနှိပ် မှတ်တမ်း မရှိပါ"));
                    hb.append(" • ").append(
                            (hints & ResyncLogic.HINT_LEDGER) != 0
                                    ? tr("ရောင်းမှတ်တမ်း ရှိပါတယ်")
                                    : tr("ရောင်းမှတ်တမ်း မရှိပါ"));
                    if ((hints & ResyncLogic.HINT_BATCH) != 0)
                        hb.append(" • ").append(tr("Batch — "))
                                .append(c.batch);
                    if ((hints & ResyncLogic.HINT_UNVERIFIED) != 0)
                        hb.append(" • ").append(tr(
                                "Router ကို ရောက်မရောက် "
                                        + "မသေချာသေးပါ"));
                    hintLine = hb.toString();
                }
                rowBox.addView(text(hintLine, 12, MUTED, false));
                Pkg knownPkg = assigned.get(c.code);
                if (knownPkg != null) {
                    rowBox.addView(spacer(2));
                    rowBox.addView(text(tr("ပလန် — ")
                            + planSummary(knownPkg), 13, MUTED, false));
                } else if (!packages.isEmpty()) {
                    rowBox.addView(spacer(6));
                    Spinner picker = boxedSpinner(planItems);
                    picker.setOnItemSelectedListener(
                            new AdapterView.OnItemSelectedListener() {
                                public void onItemSelected(
                                        AdapterView<?> par, View v,
                                        int pos, long id) {
                                    if (pos <= 0)
                                        assigned.remove(c.code);
                                    else assigned.put(c.code,
                                            packages.get(pos - 1));
                                    refresh.run();
                                }
                                public void onNothingSelected(
                                        AdapterView<?> par) { }
                            });
                    rowBox.addView(picker);
                } else {
                    rowBox.addView(text(tr("ပလန် မရှိသေးပါ — ပလန် "
                            + "စာမျက်နှာမှာ အရင် ပလန် ဆောက်ပါ။"),
                            13, RED, true));
                }
                listBox.addView(rowBox);
            }
            if (items.size() > shown)
                listBox.addView(text(tr("… နောက်ထပ် ")
                        + myNum(items.size() - shown)
                        + tr(" ခု — အပေါ်မှာ code ရှာပြီး ပို့ပါ"),
                        13, MUTED, false));
            refresh.run();
        };

        Runnable showDefault = () -> {
            for (int i = 0; i < 3; i++) {
                boolean active = chipModes[i] == saleFilter[0];
                saleChips[i].setBackground(active
                        ? surface(BLUE, 999, 0)
                        : surface(CARD, 999, LINE));
                saleChips[i].setTextColor(active ? Color.WHITE : MUTED);
            }
            List<ResyncLogic.LocalCode> filtered =
                    ResyncLogic.filterBySale(recent, ledgerCodes,
                            saleFilter[0]);
            count.setText(tr("မကြာသေးတဲ့ code — ")
                    + myNum(filtered.size()) + tr(" ခု"));
            sub.setText(recent.isEmpty()
                    ? tr("မကြာသေးတဲ့ code မရှိပါ။ code အဟောင်း ")
                            + myNum(old.size())
                            + tr(" ခု ရှိပါတယ် — မပို့ပါ။ ပို့ချင်ရင် "
                                    + "အပေါ်မှာ code ရှာပါ။")
                    : tr("၇ ရက်အတွင်း ထုတ်ထားတာတွေပဲ ပြထားပါတယ်။")
                            + (old.isEmpty() ? ""
                                    : tr("\ncode အဟောင်း ")
                                            + myNum(old.size())
                                            + tr(" ခု ရှိပါတယ် — မပို့ပါ။")));
            render.accept(filtered);
        };
        showDefaultRef[0] = showDefault;

        searchBtn.setOnClickListener(v -> {
            String q = searchField.getText().toString().trim();
            if (q.isEmpty()) {
                showDefault.run();
                return;
            }
            if (q.contains(" ") || q.contains("\t")) {
                sub.setText(tr("code တစ်ခုတည်းပဲ ရိုက်ထည့်ပါ။"));
                return;
            }
            if (routerNames != null && routerNames.contains(q)) {
                count.setText(q);
                sub.setText(tr("ဒီ code Router ထဲမှာ ရှိပြီးသားပါ ✅ "
                        + "ပို့စရာ မလိုပါ။"));
                selected.remove(q);
                render.accept(new ArrayList<>());
                return;
            }
            List<ResyncLogic.LocalCode> found =
                    ResyncLogic.search(missing, q);
            if (found.isEmpty()) {
                // No local record at all: still let him send this
                // one code with a plan he picks (never guessed).
                ResyncLogic.LocalCode c = new ResyncLogic.LocalCode();
                c.code = q;
                found.add(c);
                Pkg p = pkgForLocal(c, ledgerPlan);
                if (p != null) assigned.put(c.code, p);
            }
            // Search result starts ticked; recent ticks stay but
            // are not on screen, so only this code can be sent.
            selected.add(found.get(0).code);
            count.setText(tr("ရှာတွေ့တဲ့ code — ")
                    + myNum(found.size()) + tr(" ခု"));
            sub.setText(tr("ပလန် ရွေးပြီး အမှန်ခြစ်ထားရင် ပို့လို့ "
                    + "ရပါပြီ။"));
            render.accept(found);
        });

        cardBtn.setOnClickListener(v -> {
            List<String> typed = ResyncLogic.parseCardCodes(
                    cardField.getText().toString());
            if (typed.isEmpty()) {
                sub.setText(tr("card က code တွေ အရင် ရိုက်ထည့်ပါ။"));
                return;
            }
            ResyncLogic.CardMatch m = ResyncLogic.matchCardCodes(
                    typed, missing, routerNames);
            // Only the found card codes are selected — nothing
            // ticked earlier rides along by accident.
            selected.clear();
            for (ResyncLogic.LocalCode c : m.found)
                selected.add(c.code);
            count.setText(tr("card code တွေ့တာ — ")
                    + myNum(m.found.size()) + tr(" ခု"));
            StringBuilder sb = new StringBuilder();
            sb.append(tr("တွေ့တဲ့ code တွေ အမှန်ခြစ်ထားပြီးသားပါ — "
                    + "ပလန် စစ်ပြီး ပို့လို့ ရပါပြီ။"));
            if (!m.onRouter.isEmpty())
                sb.append("\n").append(tr("Router မှာ ရှိပြီးသား — "))
                        .append(myNum(m.onRouter.size())).append(tr(" ခု: "))
                        .append(joinCodes(m.onRouter));
            if (!m.notFound.isEmpty())
                sb.append("\n").append(tr("မတွေ့တဲ့ code — "))
                        .append(myNum(m.notFound.size())).append(tr(" ခု: "))
                        .append(joinCodes(m.notFound))
                        .append("\n").append(tr(
                                "မတွေ့တဲ့ code ကို မပို့ပါ — "
                                        + "ရိုက်တာ မှန်မမှန် ပြန်စစ်ပါ။"));
            sub.setText(sb.toString());
            render.accept(m.found);
        });

        box.addView(hint);
        box.addView(sendBtn);
        box.addView(spacer(8));
        box.addView(cancelBtn);

        ScrollView sv = new ScrollView(this);
        sv.addView(box);
        AlertDialog dialog = dlg()
                .setTitle(tr("Router မှာ မရှိတဲ့ code"))
                .setView(sv).create();
        sendBtn.setOnClickListener(v -> {
            List<ResyncLogic.LocalCode> sel =
                    ResyncLogic.selectedOnly(visible, selected);
            if (sel.isEmpty()) return;
            for (ResyncLogic.LocalCode c : sel)
                if (assigned.get(c.code) == null) return;
            StringBuilder msg = new StringBuilder();
            msg.append(tr("ရွေးထားတဲ့ code ")).append(myNum(sel.size()))
                    .append(tr(" ခုကို Router ထဲ ပို့ပါမယ်။\n"));
            int shownCodes = Math.min(sel.size(), 10);
            for (int i = 0; i < shownCodes; i++)
                msg.append("\n• ").append(sel.get(i).code)
                        .append(" — ")
                        .append(planSummary(assigned.get(sel.get(i).code)));
            if (sel.size() > shownCodes)
                msg.append(tr("\n… နောက်ထပ် "))
                        .append(myNum(sel.size() - shownCodes))
                        .append(tr(" ခု"));
            msg.append("\n\n").append(tr(
                    "⚠️ သုံးပြီး/မသုံးပြီး မသိနိုင်ပါ — လက်ထဲမှာ "
                            + "မရောင်းရသေးတဲ့ code ပဲ ရွေးပို့ပါ။ "
                            + "မှတ်တမ်း မှားရင် သုံးပြီးသား code "
                            + "အလကား ပြန်ရသွားနိုင်ပါတယ်။"));
            dlg().setTitle(tr("ပို့မှာ သေချာလား"))
                    .setMessage(msg.toString())
                    .setPositiveButton(tr("ပို့မယ်"), (d, w) -> {
                        dialog.dismiss();
                        doResync(sel, new HashMap<>(assigned),
                                ledgerPlan);
                    })
                    .setNegativeButton(tr("မလုပ်တော့ပါ"), null)
                    .show();
        });
        cancelBtn.setOnClickListener(v -> dialog.dismiss());
        showDefault.run();
        dialog.show();
        styleDialog(dialog);
    }
    private void doResync(List<ResyncLogic.LocalCode> items,
                          Map<String, Pkg> assignedByCode,
                          Map<String, String> ledgerPlan) {
        withClient(tr("code တွေ ပို့နေပါတယ်"), client -> {
            ensureValiditySystem(client);
            int ok = 0, already = 0, failed = 0;
            List<String> failedCodes = new ArrayList<>();
            java.util.Set<String> ensured = new HashSet<>();
            String today = new SimpleDateFormat("yyyy-MM-dd HH:mm",
                    Locale.US).format(new Date());
            for (ResyncLogic.LocalCode c : items) {
                Pkg pkg = assignedByCode == null ? null
                        : assignedByCode.get(c.code);
                if (pkg == null) pkg = pkgForLocal(c, ledgerPlan);
                if (pkg == null) {
                    failed++;
                    failedCodes.add(c.code + tr(" — ပလန် မသိပါ"));
                    continue;
                }
                try {
                    // Never duplicate: re-check right before adding.
                    if (!query(client, "/ip/hotspot/user/print",
                            "?name=" + c.code).isEmpty()) {
                        already++;
                        recordVoucherMeta(
                                java.util.Collections.singletonList(c.code),
                                c.batch, pkg, ResyncLogic.VERIFIED);
                        continue;
                    }
                    if (ensured.add(pkg.profile)) {
                        if (planForProfile(pkg.profile) != null) {
                            ensureProfile(client, pkg);
                        } else if (query(client,
                                "/ip/hotspot/user/profile/print",
                                "?name=" + pkg.profile).isEmpty()) {
                            // Plan deleted and profile gone: do not
                            // invent speed/settings for it.
                            throw new Exception(tr("ပလန် profile မရှိတော့ပါ (")
                                    + pkg.profile + ")");
                        }
                    }
                    String batch = c.batch == null || c.batch.isEmpty()
                            ? today : c.batch;
                    String comment = ValidityLogic.voucherComment(
                            pkg.price, batch, pkg.limit,
                            pkg.expiryMode == 0);
                    String effLimit = ValidityLogic.effectiveLimitUptime(
                            pkg.limit, pkg.expiryMode == 0);
                    long effBytes = PlanLogic.gbToBytes(pkg.dataGb);
                    client.command(VoucherLogic.userAddArgs(
                            c.code, c.code, pkg.profile, effLimit,
                            effBytes, comment));
                    String mismatch = verifyCreatedVoucher(client,
                            c.code, pkg.profile, effLimit,
                            VoucherLogic.durationSeconds(effLimit),
                            effBytes, comment);
                    if (mismatch == null) {
                        ok++;
                        recordVoucherMeta(
                                java.util.Collections.singletonList(c.code),
                                batch, pkg, ResyncLogic.VERIFIED);
                    } else {
                        failed++;
                        failedCodes.add(c.code + " — " + mismatch);
                    }
                } catch (Exception e) {
                    failed++;
                    failedCodes.add(c.code + " — " + e.getMessage());
                }
            }
            try { fetchVouchersQuiet(client); } catch (Exception ignored) { }
            final int fOk = ok + already, fFailed = failed;
            final List<String> fFailedCodes = failedCodes;
            ui.post(() -> {
                StringBuilder msg = new StringBuilder();
                msg.append(tr("အောင်မြင် ")).append(myNum(fOk))
                        .append(tr(" ခု ✅\n"));
                msg.append(tr("မအောင် ")).append(myNum(fFailed))
                        .append(tr(" ခု"));
                int shownFail = Math.min(fFailedCodes.size(), 25);
                for (int i = 0; i < shownFail; i++)
                    msg.append("\n• ").append(fFailedCodes.get(i));
                if (fFailedCodes.size() > shownFail)
                    msg.append(tr("\n… နောက်ထပ် "))
                            .append(myNum(fFailedCodes.size() - shownFail))
                            .append(tr(" ခု"));
                infoDialog(tr("ပို့ပြီးပါပြီ"), msg.toString());
            });
        });
    }

    private List<String> batchLabels() {
        List<String> labels = new ArrayList<>();
        labels.add(tr("Batch အားလုံး"));
        synchronized (allVouchers) {
            labels.addAll(VoucherLogic.batches(allVouchers));
        }
        return labels;
    }

    private int voucherStatus(Map<String, String> r) {
        return VoucherLogic.status(r, printedCodes(), null);
    }

    private void fetchVouchers() {
        withClient(tr("ဘောက်ချာစာရင်း ကြည့်နေပါတယ်"), client -> {
            fetchVouchersQuiet(client);
            log(tr("✅ ဘောက်ချာ ") + allVouchers.size() + tr(" ခု ရှိပါတယ်။"));
        });
    }

    private void fetchVouchersQuiet(MikroTikClient client) throws Exception {
        List<Map<String, String>> rows = query(client,
                "/ip/hotspot/user/print",
                "=.proplist=.id,name,profile,uptime,limit-uptime,bytes-in,"
                        + "bytes-out,limit-bytes-total,disabled,comment,"
                        + "mac-address");
        java.util.Set<String> online = new HashSet<>();
        Map<String, Long> sessionBytes = new java.util.HashMap<>();
        Map<String, Long> sessionUptime = new java.util.HashMap<>();
        try {
            for (Map<String, String> a : query(client,
                    "/ip/hotspot/active/print",
                    "=.proplist=user,bytes-in,bytes-out,uptime")) {
                String u = a.getOrDefault("user", "").trim();
                if (u.isEmpty()) continue;
                online.add(u);
                // Live session traffic: the user counter only absorbs
                // it at logout, so Used/Remaining must add this.
                long b = VoucherLogic.parseLong(a.get("bytes-in"))
                        + VoucherLogic.parseLong(a.get("bytes-out"));
                sessionBytes.merge(u, b, Long::sum);
                sessionUptime.merge(u, VoucherLogic.durationSeconds(
                        a.getOrDefault("uptime", "")), Long::sum);
            }
            activeCount = online.size();
        } catch (Exception ignored) { }
        Map<String, String[]> meta = voucherMeta();
        synchronized (allVouchers) {
            allVouchers.clear();
            for (Map<String, String> r : rows) {
                String name = r.getOrDefault("name", "");
                if (name.isEmpty() || name.equals("default-trial")) continue;
                if (online.contains(name)) r.put("_online", "yes");
                Long sb = sessionBytes.get(name);
                if (sb != null && sb > 0)
                    r.put("_session-bytes", String.valueOf(sb));
                Long su = sessionUptime.get(name);
                if (su != null && su > 0)
                    r.put("_session-uptime", su + "s");
                String[] m = meta.get(name);
                if (m != null) {
                    r.put("_created", m[0]);
                    r.put("_batch", m[1]);
                }
                allVouchers.add(r);
            }
        }
        vouchersLoaded = true;
        healMissingProfiles(client, rows);
        ui.post(this::renderVouchers);
    }

    /** A deleted plan profile makes every voucher on it fail login
     *  with "unknown user profile". Recreate missing profiles for
     *  known plans; warn about orphan vouchers with no plan. */
    private void healMissingProfiles(MikroTikClient client,
            List<Map<String, String>> rows) {
        try {
            java.util.Set<String> have = new HashSet<>();
            for (Map<String, String> p : query(client,
                    "/ip/hotspot/user/profile/print",
                    "=.proplist=name"))
                have.add(p.getOrDefault("name", ""));
            for (Pkg pkg : new ArrayList<>(packages))
                if (!have.contains(pkg.profile)) {
                    ensureProfile(client, pkg);
                    log(tr("⚠ ပျောက်နေတဲ့ profile ပြန်ဆောက်ပြီးပြီ: ")
                            + pkg.profile);
                }
            int orphan = 0;
            for (Map<String, String> r : rows) {
                String prof = r.getOrDefault("profile", "");
                if (!prof.isEmpty() && !have.contains(prof)
                        && planForProfile(prof) == null) orphan++;
            }
            if (orphan > 0)
                log(tr("⚠ Plan မရှိတဲ့ ဘောက်ချာ ") + orphan
                        + tr(" ခု ရှိတယ် — အဲဒီ plan ကို ပြန်ဆောက်မှ "
                                + "code တွေ ဝင်လို့ရမယ်။"));
        } catch (Exception ignored) { }
    }

    private Pkg planForProfile(String profile) {
        for (Pkg pkg : packages)
            if (pkg.profile.equals(profile)) return pkg;
        return null;
    }

    private void renderVouchers() {
        updateCounts();
        if (voucherList == null) return;
        if (voucherSubtitle != null) {
            String router = savedRouterName == null ? ""
                    : savedRouterName.getText().toString().trim();
            voucherSubtitle.setText(router.isEmpty()
                    || router.equals("Mobile Master Router")
                    ? wifiName() : router);
        }
        // Sync batch spinner without losing the chosen batch.
        if (voucherBatchAdapter != null) {
            List<String> labels = batchLabels();
            if (!labels.equals(batchLabelsCache)) {
                batchLabelsCache = labels;
                voucherBatchAdapter.clear();
                voucherBatchAdapter.addAll(labels);
                voucherBatchAdapter.notifyDataSetChanged();
                int sel = voucherBatchSel.isEmpty() ? 0
                        : Math.max(0, labels.indexOf(voucherBatchSel));
                voucherBatchFilter.setSelection(sel);
            }
        }
        java.util.Set<String> printed = printedCodes();
        int[] counts;
        List<Map<String, String>> filtered;
        String search = voucherSearch == null ? ""
                : voucherSearch.getText().toString();
        int planIdx = voucherPlanFilter == null ? 0
                : voucherPlanFilter.getSelectedItemPosition();
        String planName = (planIdx > 0 && planIdx - 1 < packages.size())
                ? packages.get(planIdx - 1).profile : null;
        synchronized (allVouchers) {
            counts = VoucherLogic.counts(allVouchers, printed, null);
            filtered = VoucherLogic.filter(allVouchers, voucherTab,
                    planName, voucherBatchSel, search, printed, null);
        }
        String[] chipNames = {tr("အားလုံး"), tr("မသုံးရသေး"), tr("သုံးနေဆဲ"),
                tr("အခု Online"), tr("ထုတ်ပြီး"), tr("သက်တမ်းကုန်")};
        int total;
        synchronized (allVouchers) { total = allVouchers.size(); }
        for (int i = 0; i < voucherTabs.length; i++) {
            int st = VOUCHER_CHIP_STATUS[i];
            int n = st == VoucherLogic.ALL ? total : counts[st];
            voucherTabs[i].setText(chipNames[i] + "  " + n);
            voucherTabs[i].setBackground(st == voucherTab
                    ? surface(BLUE, 999, 0)
                    : surface(CARD, 999, LINE));
            voucherTabs[i].setTextColor(st == voucherTab ? Color.WHITE : MUTED);
        }
        if (voucherCountText != null) {
            voucherCountText.setText(tr("ဘောက်ချာ ") + total + tr(" ခု")
                    + (filtered.size() != total
                        ? tr("  •  စစ်ထားတာ ") + filtered.size() + tr(" ခု") : ""));
        }
        if (selectBar != null) {
            selectBar.setVisibility(selectMode ? View.VISIBLE : View.GONE);
            if (selectCountText != null)
                selectCountText.setText(tr("ရွေးထားတာ ")
                        + selectedCodes.size() + tr(" ခု"));
        }
        if (selectToggleBtn != null)
            selectToggleBtn.setText(selectMode ? "✕" : "☑");
        voucherList.removeAllViews();
        int shown = 0;
        for (Map<String, String> r : filtered) {
            if (shown >= voucherShownLimit) break;
            voucherList.addView(voucherCard(r,
                    VoucherLogic.status(r, printed, null)));
            shown++;
        }
        if (loadMoreBtn != null) {
            loadMoreBtn.setVisibility(filtered.size() > shown
                    ? View.VISIBLE : View.GONE);
            loadMoreBtn.setText(tr("နောက်ထပ် ပြမယ် (")
                    + (filtered.size() - shown) + tr(" ခု ကျန်)"));
        }
        if (shown == 0) {
            String q = voucherSearch == null ? ""
                    : voucherSearch.getText().toString().trim();
            TextView empty = note(total == 0
                    ? tr("ဘောက်ချာ မရှိသေးပါ။ အောက်က + ထုတ်မယ် နှိပ်ပါ။")
                    : !q.isEmpty()
                        ? "\"" + q + "\" " + tr("မတွေ့ပါ။ Search ရှင်းရန် ✕ နှိပ်ပါ။")
                        : tr("ဒီအမျိုးအစားထဲမှာ ဘောက်ချာ မရှိပါ။"));
            if (!q.isEmpty())
                empty.setOnClickListener(v -> voucherSearch.setText(""));
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(16), dp(24), dp(16), dp(24));
            empty.setBackground(surface(CARD, 18, LINE));
            voucherList.addView(empty);
        }
    }

    private List<String> batchLabelsCache = new ArrayList<>();

    private LinearLayout voucherCard(Map<String, String> r, int status) {
        int[] statusColors = {TEAL, BLUE, AMBER, TEAL, RED};
        int color = statusColors[Math.max(0, Math.min(4, status))];
        String code = r.getOrDefault("name", "-");
        LinearLayout cardLayout = new LinearLayout(this);
        cardLayout.setOrientation(LinearLayout.HORIZONTAL);
        cardLayout.setGravity(Gravity.CENTER_VERTICAL);
        cardLayout.setPadding(dp(14), dp(12), dp(14), dp(12));
        cardLayout.setBackground(surface(CARD, 18, LINE));
        cardLayout.setElevation(dp(1));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.setMargins(0, 0, 0, dp(10));
        cardLayout.setLayoutParams(cardLp);
        if (selectMode) {
            CheckBox check = new CheckBox(this);
            check.setChecked(selectedCodes.contains(code));
            check.setOnCheckedChangeListener((b, checked) -> {
                if (checked) selectedCodes.add(code);
                else selectedCodes.remove(code);
                if (selectCountText != null)
                    selectCountText.setText(tr("ရွေးထားတာ ")
                            + selectedCodes.size() + tr(" ခု"));
            });
            cardLayout.addView(check);
        }
        TextView icon = text("▦", 16, BLUE, true);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(surface(SKY, 13, 0));
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
        cardLayout.addView(icon);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(12), 0, 0, 0);
        col.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView vLabel = text("VOUCHER", 11, BLUE, true);
        vLabel.setLetterSpacing(0.08f);
        col.addView(vLabel);
        TextView codeView = text(code, 17, NAVY, true);
        codeView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        col.addView(codeView);
        String profile = r.getOrDefault("profile", "");
        Pkg pkg = planForProfile(profile);
        StringBuilder sub = new StringBuilder();
        sub.append(pkg != null ? pkg.name : profile);
        // The voucher's own limit/price, not today's edited plan:
        // editing a plan must not relabel stock already created.
        // VAL codes carry limit-uptime=0s (v6.28); their own
        // validity lives in the MMV2 VAL marker.
        long ownLimit = ValidityLogic.validityFromComment(
                r.getOrDefault("comment", ""));
        if (ownLimit <= 0)
            ownLimit = VoucherLogic.durationSeconds(
                    r.getOrDefault("limit-uptime", ""));
        if (ownLimit > 0) {
            if (ownLimit % 86400 == 0)
                sub.append("  •  ").append(ownLimit / 86400).append(tr(" ရက်"));
            else if (ownLimit % 3600 == 0)
                sub.append("  •  ").append(ownLimit / 3600).append(tr(" နာရီ"));
            else
                sub.append("  •  ").append(ownLimit / 60).append(tr(" မိနစ်"));
        } else if (pkg != null) {
            int[] lim = PlanLogic.parseLimit(pkg.limit);
            if (lim != null)
                sub.append("  •  ").append(lim[0])
                        .append(lim[1] == 1 ? tr(" ရက်") : tr(" နာရီ"));
        }
        int ownPrice = VoucherLogic.priceFromComment(
                r.getOrDefault("comment", ""));
        long showPrice = ownPrice > 0 ? ownPrice
                : (pkg != null ? pkg.price : 0);
        if (showPrice > 0)
            sub.append("  •  ").append(myNum(showPrice))
                    .append("\u00A0").append(tr("ကျပ်"));
        TextView subView = text(sub.toString(), 12, MUTED, false);
        subView.setPadding(0, dp(3), 0, 0);
        col.addView(subView);
        String created = r.getOrDefault("_created", "");
        String uptime = r.getOrDefault("uptime", "");
        String dateLine;
        if (!created.isEmpty()) {
            dateLine = tr("ထုတ်သည့်ရက် ") + new SimpleDateFormat(
                    "MMM d, h:mm a", Locale.US)
                    .format(new Date(VoucherLogic.parseLong(created)));
        } else if (!uptime.isEmpty() && !uptime.equals("0s")) {
            dateLine = tr("သုံးချိန် ") + uptime;
        } else {
            dateLine = tr("ထုတ်သည့်ရက် မသိပါ");
        }
        TextView dateView = text(dateLine, 12, MUTED, false);
        dateView.setPadding(0, dp(2), 0, 0);
        col.addView(dateView);
        long used = VoucherLogic.parseLong(r.getOrDefault("bytes-in", "0"))
                + VoucherLogic.parseLong(r.getOrDefault("bytes-out", "0"))
                + VoucherLogic.parseLong(
                        r.getOrDefault("_session-bytes", "0"));
        long limit = VoucherLogic.parseLong(
                r.getOrDefault("limit-bytes-total", "0"));
        if (used > 0 || limit > 0) {
            String usage = tr("📊 သုံးပြီး ") + gbText(used);
            if (limit > 0) usage += " / " + gbText(limit) + tr("  •  ကျန် ")
                    + gbText(Math.max(0, limit - used));
            col.addView(text(usage, 12, TEAL, true));
        }
        cardLayout.addView(col);
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setGravity(Gravity.END);
        right.addView(chip(VoucherLogic.statusName(status), color));
        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setPadding(0, dp(8), 0, 0);
        Button edit = outlineButton("✏", color);
        edit.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        edit.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
        edit.setOnClickListener(v -> voucherActions(r));
        btnRow.addView(edit);
        Button del = outlineButton("🗑", RED);
        del.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        LinearLayout.LayoutParams delLp =
                new LinearLayout.LayoutParams(dp(40), dp(40));
        delLp.setMargins(dp(6), 0, 0, 0);
        del.setLayoutParams(delLp);
        del.setOnClickListener(v -> confirmVoucherDelete(r));
        btnRow.addView(del);
        right.addView(btnRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        cardLayout.addView(right);
        cardLayout.setClickable(true);
        cardLayout.setOnClickListener(v -> {
            if (selectMode) {
                if (selectedCodes.contains(code)) selectedCodes.remove(code);
                else selectedCodes.add(code);
                renderVouchers();
            } else {
                voucherActions(r);
            }
        });
        return cardLayout;
    }

    private void voucherActions(Map<String, String> r) {
        String code = r.getOrDefault("name", "");
        String profile = r.getOrDefault("profile", "");
        String expiry = ValidityLogic.expiryWallText(
                r.getOrDefault("comment", ""));
        String title = code + "  •  " + profile
                + (expiry.isEmpty() ? "" : tr("\nသက်တမ်းကုန်မယ်: ") + expiry);
        dlg().setTitle(title)
                .setItems(new String[]{tr("Share / ပို့မယ်"),
                        tr("📱 Device အသစ် ပြောင်းမယ် (Reset)"),
                        tr("🗑 ဖျက်မယ်")}, (d, which) -> {
                    if (which == 0) {
                        Intent intent = new Intent(Intent.ACTION_SEND);
                        intent.setType("text/plain");
                        intent.putExtra(Intent.EXTRA_TEXT,
                                shopName() + tr(" WiFi\nပလန်: ") + profile
                                        + "\nCode: " + code
                                        + tr("\nWiFi ချိတ်ပြီး code ထည့်ပါ။ ")
                                        + tr("Code တခုကို ဖုန်းတလုံးပဲ သုံးလို့ရပါတယ်။"));
                        startActivity(Intent.createChooser(intent, tr("Voucher ပို့ရန်")));
                        confirmShared(java.util.Collections.singletonList(code));
                    } else if (which == 1) {
                        resetVoucherDevice(r);
                    } else {
                        confirmVoucherDelete(r);
                    }
                })
                .show();
    }

    /**
     * Backdate pre-MMV2 used codes (owner decision 2026-12-22):
     * stamp MMV2 VAL + EXP = creation + validity so the checker
     * ends them on calendar time. Unused stock is untouched (its
     * validity starts at first login); already-marked codes keep
     * their first-login EXP.
     */
    private void legacyExpiryDialog() {
        dlg().setTitle(tr("Code အဟောင်း ကုန်ဆုံးရက် ထည့်မလား?"))
                .setMessage(tr("သုံးပြီးသား code အဟောင်းတွေမှာ ")
                        + tr("ထုတ်တဲ့ရက် + သက်တမ်း နဲ့ ကုန်ဆုံးရက် ")
                        + tr("ထည့်ပေးပါမယ်။\n\n")
                        + tr("ဥပမာ — Dec 13 ထုတ် 30 ရက် code က ")
                        + tr("Jan 12 မှာ ပိတ်သွားပါမယ်။\n")
                        + tr("မသုံးရသေး code တွေကို မထိပါ။"))
                .setPositiveButton(tr("ထည့်မယ်"), (d, w) ->
                        withClient(tr("ကုန်ဆုံးရက် ထည့်နေပါတယ်"), client -> {
                            ensureValiditySystem(client);
                            List<Map<String, String>> rows = query(client,
                                    "/ip/hotspot/user/print",
                                    "=.proplist=.id,name,uptime,"
                                            + "limit-uptime,bytes-in,"
                                            + "bytes-out,disabled,comment");
                            Map<String, String[]> meta = voucherMeta();
                            java.util.Set<String> onlineNow = new HashSet<>();
                            try {
                                for (Map<String, String> a : query(client,
                                        "/ip/hotspot/active/print",
                                        "=.proplist=user")) {
                                    String u = a.getOrDefault("user", "")
                                            .trim();
                                    if (!u.isEmpty()) onlineNow.add(u);
                                }
                            } catch (Exception ignored) { }
                            long tz = java.util.TimeZone.getDefault()
                                    .getOffset(System.currentTimeMillis())
                                    / 1000L;
                            int stamped = 0, noDate = 0, failed = 0;
                            for (Map<String, String> r : rows) {
                                String name = r.getOrDefault("name", "");
                                String comment = r.getOrDefault(
                                        "comment", "");
                                if (name.isEmpty()
                                        || name.equals("default-trial")
                                        || ValidityLogic.isMarked(comment)
                                        || "yes".equals(r.getOrDefault(
                                                "disabled", "no")))
                                    continue;
                                long limit = VoucherLogic.durationSeconds(
                                        r.getOrDefault("limit-uptime", ""));
                                boolean used = onlineNow.contains(name)
                                        || VoucherLogic.durationSeconds(
                                        r.getOrDefault("uptime", "")) > 0
                                        || VoucherLogic.parseLong(
                                                r.get("bytes-in"))
                                        + VoucherLogic.parseLong(
                                                r.get("bytes-out")) > 0;
                                if (!used || limit <= 0) continue;
                                String[] m = meta.get(name);
                                long createdMs = m == null ? 0
                                        : VoucherLogic.parseLong(m[0]);
                                long exp = ValidityLogic
                                        .legacyExpiryWallEpoch(comment,
                                                createdMs, limit, tz);
                                if (exp <= 0) { noDate++; continue; }
                                try {
                                    client.command("/ip/hotspot/user/set",
                                            "=.id=" + r.get(".id"),
                                            // Calendar EXP governs now:
                                            // drop cumulative limit.
                                            "=limit-uptime=0s",
                                            "=comment=" + comment
                                                    + " " + ValidityLogic.MARKER
                                                    + limit + " EXP=" + exp);
                                    stamped++;
                                } catch (Exception e) { failed++; }
                            }
                            fetchVouchersQuiet(client);
                            final int fStamped = stamped, fNoDate = noDate,
                                    fFailed = failed;
                            ui.post(() -> infoDialog(tr("✅ ထည့်ပြီးပါပြီ"),
                                    tr("ကုန်ဆုံးရက် ထည့်ပြီး code ")
                                            + fStamped + tr(" ခု\n")
                                            + (fNoDate > 0
                                                ? tr("ထုတ်တဲ့ရက် မသိလို့ ကျော်ခဲ့တာ ")
                                                    + fNoDate + tr(" ခု\n")
                                                : "")
                                            + (fFailed > 0
                                                ? tr("ထည့်မရတာ ") + fFailed
                                                    + tr(" ခု")
                                                : "")));
                        }))
                .setNegativeButton(tr("မလုပ်တော့ပါ"), null).show();
    }

    /** Clear MAC binding only; validity EXP in comment is kept. */
    private void resetVoucherDevice(Map<String, String> r) {
        final String code = r.getOrDefault("name", "");
        dlg().setTitle(tr("Device အသစ် ပြောင်းမလား?"))
                .setMessage("Code " + code + tr(" ကို device အသစ်မှာ ")
                        + tr("သုံးလို့ရအောင် အရင် device တွဲထားတာကို ")
                        + tr("ဖြုတ်ပါမယ်။\n\nသက်တမ်းက မူလအတိုင်းပဲ ")
                        + tr("ဆက်တွက်ပါမယ် (အစက ပြန်မစပါ)။"))
                .setPositiveButton(tr("Reset လုပ်မယ်"), (d, w) ->
                        withClient(tr("Device reset လုပ်နေပါတယ်"), client -> {
                            List<Map<String, String>> rows = query(client,
                                    "/ip/hotspot/user/print", "?name=" + code);
                            if (rows.isEmpty())
                                throw new Exception(tr("Code မတွေ့ပါ: ") + code);
                            ensureValiditySystem(client);
                            String comment = rows.get(0).getOrDefault(
                                    "comment", "");
                            // Unmarked legacy code: stamp DEV marker or
                            // the reset code would never re-bind and
                            // could be shared on any device.
                            if (ValidityLogic.isMarked(comment)) {
                                if (ValidityLogic
                                        .isValidityMarked(comment)) {
                                    // VAL: EXP kept, cumulative
                                    // limit cleared (v6.28).
                                    client.command(
                                            "/ip/hotspot/user/set",
                                            "=.id=" + rows.get(0)
                                                    .get(".id"),
                                            "=mac-address=00:00:00:00:00:00",
                                            "=limit-uptime=0s");
                                } else {
                                    client.command(
                                            "/ip/hotspot/user/set",
                                            "=.id=" + rows.get(0)
                                                    .get(".id"),
                                            "=mac-address=00:00:00:00:00:00");
                                }
                            } else {
                                // Legacy code: stamp calendar expiry
                                // from creation, not DEV (which would
                                // make it cumulative-uptime forever).
                                long limitSec = VoucherLogic
                                        .durationSeconds(rows.get(0)
                                                .getOrDefault("limit-uptime",
                                                        ""));
                                String[] metaRow = voucherMeta().get(code);
                                long createdMs = metaRow == null ? 0
                                        : VoucherLogic.parseLong(metaRow[0]);
                                long exp = ValidityLogic
                                        .legacyExpiryWallEpoch(comment,
                                                createdMs, limitSec,
                                                java.util.TimeZone
                                                        .getDefault()
                                                        .getOffset(System
                                                                .currentTimeMillis())
                                                        / 1000L);
                                boolean usedCode = VoucherLogic
                                        .durationSeconds(rows.get(0)
                                                .getOrDefault("uptime", ""))
                                        > 0;
                                String stamp = limitSec > 0
                                        ? " MMV2 VAL=" + limitSec
                                                + (usedCode && exp > 0
                                                        ? " EXP=" + exp : "")
                                        : " " + ValidityLogic.DEVICE_MARKER;
                                if (limitSec > 0) {
                                    // Stamped VAL: calendar EXP
                                    // governs, clear cumulative limit.
                                    client.command("/ip/hotspot/user/set",
                                            "=.id=" + rows.get(0)
                                                    .get(".id"),
                                            "=mac-address=00:00:00:00:00:00",
                                            "=limit-uptime=0s",
                                            "=comment=" + comment + stamp);
                                } else {
                                    client.command("/ip/hotspot/user/set",
                                            "=.id=" + rows.get(0)
                                                    .get(".id"),
                                            "=mac-address=00:00:00:00:00:00",
                                            "=comment=" + comment + stamp);
                                }
                            }
                            removeSessionsForUser(client, code);
                            fetchVouchersQuiet(client);
                            ui.post(() -> infoDialog(tr("✅ Reset ပြီးပါပြီ"),
                                    "Code " + code + tr(" ကို device အသစ်မှာ ")
                                    + tr("ပထမဆုံး ဝင်တဲ့ device နဲ့ ")
                                    + tr("အလိုအလျောက် ပြန်တွဲပါမယ်။")));
                        }))
                .setNegativeButton(tr("မလုပ်တော့ပါ"), null).show();
    }

    private void removeSessionsForUser(MikroTikClient client, String user)
            throws Exception {
        for (String cmd : new String[]{"/ip/hotspot/active/print",
                "/ip/hotspot/cookie/print"}) {
            String remove = cmd.replace("/print", "/remove");
            for (Map<String, String> a : query(client, cmd, "?user=" + user))
                client.command(remove, "=.id=" + a.get(".id"));
        }
    }

    private List<Map<String, String>> selectedVoucherRows() {
        List<Map<String, String>> rows = new ArrayList<>();
        synchronized (allVouchers) {
            for (Map<String, String> r : allVouchers)
                if (selectedCodes.contains(r.getOrDefault("name", "")))
                    rows.add(r);
        }
        return rows;
    }

    private void confirmSelectedDelete() {
        List<Map<String, String>> rows = selectedVoucherRows();
        if (rows.isEmpty()) { toast(tr("ဘောက်ချာ အရင် ရွေးပါ")); return; }
        dlg().setTitle(tr("🗑 ရွေးထားတာ ဖျက်မလား?"))
                .setMessage(tr("ဘောက်ချာ ") + rows.size() + tr(" ခုလုံးကို ")
                        + tr("Router ကနေ ဖျက်ပါမယ်။ ဒီ code တွေနဲ့ ")
                        + tr("WiFi ဝင်လို့ မရတော့ပါ။"))
                .setPositiveButton(tr("ဖျက်မယ်"), (d, w) ->
                        withClient(tr("ဘောက်ချာ ") + rows.size()
                                + tr(" ခု ဖျက်နေပါတယ်"), client -> {
                            int done = 0, failed = 0;
                            String firstError = "";
                            for (Map<String, String> r : rows) {
                                try {
                                    removeVoucherOnRouter(client, r);
                                    forgetPrinted(r.get("name"));
                                    done++;
                                } catch (Exception e) {
                                    failed++;
                                    if (firstError.isEmpty())
                                        firstError = String.valueOf(
                                                e.getMessage());
                                }
                            }
                            final String fError = firstError;
                            selectedCodes.clear();
                            fetchVouchersQuiet(client);
                            final int fDone = done, fFailed = failed;
                            ui.post(() -> infoDialog(tr("✅ ဖျက်ပြီးပါပြီ"),
                                    tr("ဘောက်ချာ ") + fDone + tr(" ခု ဖျက်ပြီးပါပြီ။")
                                            + (fFailed > 0 ? "\n" + fFailed
                                                + tr(" ခု ဖျက်မရပါ။\n")
                                                + fError : "")));
                        }))
                .setNegativeButton(tr("မဖျက်တော့ပါ"), null).show();
    }

    private void shareSelected() {
        if (selectedCodes.isEmpty()) { toast(tr("ဘောက်ချာ အရင် ရွေးပါ")); return; }
        List<String> codes = new ArrayList<>(selectedCodes);
        StringBuilder sb = new StringBuilder();
        sb.append(shopName()).append(tr(" WiFi\nCode များ:\n"));
        for (String code : codes) sb.append(code).append("\n");
        sb.append(tr("WiFi ချိတ်ပြီး code ထည့်ပါ။"));
        lastShareText = sb.toString();
        lastCodes = codes;
        lastCreated.clear();
        lastCreatedPkg = null;
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, lastShareText);
        startActivity(Intent.createChooser(intent, tr("Voucher ပို့ရန်")));
        confirmShared(codes);
    }

    private void printSelected() {
        if (selectedCodes.isEmpty()) { toast(tr("ဘောက်ချာ အရင် ရွေးပါ")); return; }
        lastCodes = new ArrayList<>(selectedCodes);
        lastCreated.clear();
        lastCreatedPkg = null;
        printVouchers();
    }

    /** Clear, safe single-voucher delete — always confirms. */
    private void confirmVoucherDelete(Map<String, String> r) {
        final String code = r.getOrDefault("name", "");
        final String profile = r.getOrDefault("profile", "");
        dlg().setTitle(tr("🗑 ဘောက်ချာ ဖျက်မလား?"))
                .setMessage("Code: " + code + tr("\nပလန်: ") + profile
                        + tr("\n\nဖျက်လိုက်ရင် ဒီ code နဲ့ WiFi ဝင်လို့ ")
                        + tr("မရတော့ပါ။"))
                .setPositiveButton(tr("ဖျက်မယ်"), (d, w) ->
                        withClient(tr("ဘောက်ချာ ဖျက်နေပါတယ်"), client -> {
                            removeVoucherOnRouter(client, r);
                            forgetPrinted(code);
                            selectedCodes.remove(code);
                            fetchVouchersQuiet(client);
                            ui.post(() -> infoDialog(tr("✅ ဖျက်ပြီးပါပြီ"),
                                    "Code " + code + " (" + profile
                                            + tr(") ကို ဖျက်ပြီးပါပြီ။")));
                        }))
                .setNegativeButton(tr("မဖျက်တော့ပါ"), null).show();
    }

    private void removeVoucherOnRouter(MikroTikClient client,
                                       Map<String, String> r) throws Exception {
        String name = r.getOrDefault("name", "");
        // Kill live session + cookie first so the customer is cut now,
        // and remove any old per-user expiry scheduler so a reused code
        // is not disabled early by a stale scheduler.
        if (!name.isEmpty()) {
            removeSessionsForUser(client, name);
            for (Map<String, String> sch : query(client,
                    "/system/scheduler/print",
                    "?name=" + ValidityLogic.oldSchedulerName(name)))
                client.command("/system/scheduler/remove",
                        "=.id=" + sch.get(".id"));
        }
        // Never trust a cached .id: RouterOS reuses ids after
        // deletions, so a stale list could delete another customer.
        List<Map<String, String>> rows = query(client,
                "/ip/hotspot/user/print", "?name=" + name);
        if (rows.isEmpty())
            throw new Exception(tr("Router မှာ ဒီ code မတွေ့ပါ: ") + name);
        String id = rows.get(0).get(".id");
        client.command("/ip/hotspot/user/remove", "=.id=" + id);
        // Verify: never report deleted while the code still exists.
        if (!query(client, "/ip/hotspot/user/print",
                "?name=" + name).isEmpty())
            throw new Exception(tr("ဖျက်မရပါ၊ code ကျန်နေသေးတယ်: ")
                    + name);
        // Deleted codes must not stay printable/shareable, and
        // resync must never resurrect a code the owner deleted.
        lastCodes.remove(name);
        lastCreated.removeIf(pair -> pair[0].equals(name));
        forgetPrinted(name);
        forgetVoucherMeta(name);
    }

    /** Bulk clean: expired / used vouchers only, count + confirm first. */
    private void bulkDeleteDialog() {
        int expired = 0;
        synchronized (allVouchers) {
            for (Map<String, String> r : allVouchers)
                if (voucherStatus(r) == VoucherLogic.EXPIRED) expired++;
        }
        if (allVouchers.isEmpty()) {
            dlg().setTitle(tr("ဘောက်ချာ ရှင်းမယ်"))
                    .setMessage(tr("ဘောက်ချာစာရင်း မကြည့်ရသေးပါ။ ")
                            + tr("အရင် Router ကနေ စာရင်း ကြည့်ပါမယ်။"))
                    .setPositiveButton(tr("စာရင်း ကြည့်မယ်"), (d, w) -> fetchVouchers())
                    .setNegativeButton(tr("မလုပ်တော့ပါ"), null).show();
            return;
        }
        final int fExpired = expired;
        dlg().setTitle(tr("🗑 ဘောက်ချာများ ရှင်းမယ်"))
                .setMessage(tr("သက်တမ်းကုန်ပြီးသား ဘောက်ချာ ") + expired
                        + tr(" ခုကိုပဲ ဖျက်ပါမယ်။\n\n")
                        + tr("အခု သုံးနေသူ / သက်တမ်းကျန်သူကို မဖျက်ပါ။"))
                .setPositiveButton(tr("သက်တမ်းကုန်တာ ဖျက်မယ်"),
                        (d, w) -> confirmBulkDelete(true, fExpired))
                .setNegativeButton(tr("မလုပ်တော့ပါ"), null).show();
    }

    private void confirmBulkDelete(final boolean expiredKind, final int count) {
        String label = expiredKind ? tr("သက်တမ်းကုန်") : tr("သုံးပြီး");
        if (count <= 0) {
            infoDialog(tr("ရှင်းစရာ မရှိပါ"), label + tr(" ဘောက်ချာ မရှိပါ။"));
            return;
        }
        dlg().setTitle(tr("🗑 သေချာလား?"))
                .setMessage(label + tr(" ဘောက်ချာ ") + count + tr(" ခုလုံးကို ")
                        + tr("Router ကနေ ဖျက်ပါမယ်။\n")
                        + tr("မသုံးရသေး / ထုတ်ပြီး ဘောက်ချာတွေကို မထိပါ။"))
                .setPositiveButton(tr("ဖျက်မယ်"), (d, w) ->
                        withClient(label + tr(" ဘောက်ချာ ") + count
                                + tr(" ခု ဖျက်နေပါတယ်"), client -> {
                            List<Map<String, String>> rows = query(client,
                                    "/ip/hotspot/user/print",
                                    "=.proplist=.id,name,profile,uptime,"
                                            + "limit-uptime,bytes-in,bytes-out,"
                                            + "limit-bytes-total,disabled,comment");
                            // Fresh rows lack the local creation meta the
                            // list status used, so calendar-expired old
                            // codes re-checked as not expired and 0 were
                            // deleted. Attach meta + online flag first.
                            Map<String, String[]> meta = voucherMeta();
                            java.util.Set<String> onlineNow = new HashSet<>();
                            try {
                                for (Map<String, String> a : query(client,
                                        "/ip/hotspot/active/print",
                                        "=.proplist=user")) {
                                    String u = a.getOrDefault("user", "")
                                            .trim();
                                    if (!u.isEmpty()) onlineNow.add(u);
                                }
                            } catch (Exception e) {
                                // Without the online list we cannot
                                // keep the "never delete online" promise.
                                throw new Exception(tr(
                                        "Online စာရင်း ဖတ်မရလို့ မဖျက်ပါ"));
                            }
                            int done = 0, failed = 0;
                            for (Map<String, String> r : rows) {
                                String name = r.getOrDefault("name", "");
                                if (name.isEmpty() || name.equals("default-trial"))
                                    continue;
                                if (onlineNow.contains(name)) continue;
                                String[] m = meta.get(name);
                                if (m != null) {
                                    r.put("_created", m[0]);
                                    r.put("_batch", m[1]);
                                }
                                // Re-check at delete time: only truly
                                // expired, never online/in-use.
                                if (voucherStatus(r)
                                        != VoucherLogic.EXPIRED) continue;
                                try {
                                    removeVoucherOnRouter(client, r);
                                    forgetPrinted(name);
                                    done++;
                                } catch (Exception e) { failed++; }
                            }
                            fetchVouchersQuiet(client);
                            final int fDone = done, fFailed = failed;
                            ui.post(() -> infoDialog(tr("✅ ရှင်းပြီးပါပြီ"),
                                    label + tr(" ဘောက်ချာ ") + fDone + tr(" ခု ")
                                            + tr("ဖျက်ပြီးပါပြီ။")
                                            + (fFailed > 0 ? "\n" + fFailed
                                                + tr(" ခု ဖျက်မရပါ။") : "")));
                        }))
                .setNegativeButton(tr("မဖျက်တော့ပါ"), null).show();
    }

    // ------------------------------------------------------ customers

    private LinearLayout quickAction(String icon, String label,
                                     View.OnClickListener action) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.setClickable(true);
        col.setOnClickListener(action);
        TextView iconView = text(icon, 17, BLUE, true);
        iconView.setGravity(Gravity.CENTER);
        iconView.setBackground(surface(SKY, 14, 0));
        iconView.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        col.addView(iconView);
        TextView lab = text(label, 12, TEXT, false);
        lab.setGravity(Gravity.CENTER);
        lab.setPadding(dp(2), dp(4), dp(2), 0);
        col.addView(lab);
        return col;
    }

    private final List<String> customerQueryErrors =
            java.util.Collections.synchronizedList(new ArrayList<>());

    private List<Map<String, String>> querySafe(MikroTikClient client,
                                                String cmd, String... queries) {
        try { return query(client, cmd, queries); }
        catch (Exception e) {
            customerQueryErrors.add(cmd);
            return new ArrayList<>();
        }
    }

    private void warnCustomerPartial() {
        if (!customerQueryErrors.isEmpty()) {
            toast(tr("⚠ အချက်အလက် တချို့ မရပါ (")
                    + customerQueryErrors.size()
                    + tr(" ခု) — စာရင်း မပြည့်စုံနိုင်ပါ"));
            customerQueryErrors.clear();
        }
    }

    private void fetchCustomers() {
        customerQueryErrors.clear();
        withClient(tr("ဖောက်သည်စာရင်း ကြည့်နေပါတယ်"), client -> {
            List<Map<String, String>> active =
                    querySafe(client, "/ip/hotspot/active/print",
                            "=.proplist=.id,user,address,mac-address,server,uptime,bytes-in,bytes-out");
            List<Map<String, String>> host =
                    querySafe(client, "/ip/hotspot/host/print");
            List<Map<String, String>> lease =
                    querySafe(client, "/ip/dhcp-server/lease/print");
            List<Map<String, String>> binding =
                    querySafe(client, "/ip/hotspot/ip-binding/print");
            List<Map<String, String>> queue =
                    querySafe(client, "/queue/simple/print");
            List<VoucherLogic.Client> merged = VoucherLogic.mergeCustomers(
                    active, host, lease, binding, queue);
            boolean totalFailure = customerQueryErrors.contains(
                    "/ip/hotspot/active/print")
                    && customerQueryErrors.contains(
                            "/ip/hotspot/host/print");
            if (!totalFailure) {
                synchronized (allCustomers) {
                    allCustomers.clear();
                    allCustomers.addAll(merged);
                }
                // Count the authoritative active table, not only
                // successfully merged MAC/IP rows.
                activeCount = active.size();
            }
            ui.post(this::renderCustomers);
            ui.post(this::updateCounts);
            ui.post(this::warnCustomerPartial);
        });
    }

    private void renderCustomers() {
        if (customerList == null) return;
        int present = 0;
        synchronized (allCustomers) {
            for (VoucherLogic.Client c : allCustomers)
                if (c.present) present++;
        }
        if (customerCountText != null)
            customerCountText.setText(tr("အခု ") + present
                    + tr(" ယောက် ချိတ်ထားပါတယ်"));
        if (customerChips != null) {
            for (int i = 0; i < customerChips.length; i++) {
                customerChips[i].setBackground(i == customerFilter
                        ? surface(BLUE, 999, 0)
                        : surface(CARD, 999, LINE));
                customerChips[i].setTextColor(
                        i == customerFilter ? Color.WHITE : MUTED);
            }
        }
        customerList.removeAllViews();
        int shown = 0;
        int matched = 0;
        synchronized (allCustomers) {
            for (VoucherLogic.Client c : allCustomers) {
                if (!c.present) continue;
                if (customerFilter == 1 && (c.hasVoucher() || c.isBypassed()))
                    continue;
                matched++;
                if (shown >= 120) continue; // keep rendering fast
                customerList.addView(customerCard(c));
                shown++;
            }
        }
        if (matched > shown) {
            TextView more = note(tr("နောက်ထပ် ") + (matched - shown)
                    + tr(" ယောက် ရှိသေးပါတယ်။"));
            more.setGravity(Gravity.CENTER);
            more.setPadding(dp(12), dp(14), dp(12), dp(14));
            customerList.addView(more);
        }
        if (shown == 0) {
            TextView empty = note(allCustomers.isEmpty()
                    ? tr("ဖောက်သည်စာရင်း မကြည့်ရသေးပါ။ ⟳ နှိပ်ပါ။")
                    : tr("ဒီအမျိုးအစားထဲမှာ ဖောက်သည် မရှိပါ။"));
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(16), dp(24), dp(16), dp(24));
            empty.setBackground(surface(CARD, 18, LINE));
            customerList.addView(empty);
        }
    }

    private Map<String, String> voucherRowForCustomer(String user) {
        if (user == null || user.trim().isEmpty()) return null;
        synchronized (allVouchers) {
            for (Map<String, String> r : allVouchers)
                if (user.equals(r.getOrDefault("name", ""))) return r;
        }
        return null;
    }

    private String usageLine(VoucherLogic.Client c) {
        // A host entry with no active session and no bypass is not
        // using the internet now (verified on RouterOS 6.49: no A/P
        // flag, no active row); its byte counter is leftover traffic
        // from an earlier session, so showing it as "Data used" made
        // it look like free use. Show the state instead.
        if (!c.hasVoucher() && !c.isBypassed() && !c.online
                && !c.authorized)
            return tr("မဝင်ရသေး");
        Map<String, String> voucher = voucherRowForCustomer(c.user);
        // Total voucher use = finished-session user counter + live
        // session bytes. c.bytes is max(host, active) and the host
        // counter can include pre-login traffic, so it must not be
        // subtracted from the cap directly.
        long session = c.sessionBytes;
        long totalUsed = c.bytes;
        if (voucher != null) {
            long voucherSession = VoucherLogic.parseLong(
                    voucher.getOrDefault("_session-bytes", "0"));
            // Same live session seen via two queries: take the larger
            // reading, never sum them (that would double count).
            session = Math.max(session, voucherSession);
            totalUsed = VoucherLogic.parseLong(voucher.get("bytes-in"))
                    + VoucherLogic.parseLong(voucher.get("bytes-out"))
                    + session;
        }
        StringBuilder out = new StringBuilder();
        out.append(tr("Data သုံးပြီး ")).append(VoucherLogic.fmtBytes(totalUsed));
        if (voucher != null) {
            long limit = VoucherLogic.parseLong(
                    voucher.getOrDefault("limit-bytes-total", "0"));
            if (limit > 0) out.append(" / ").append(VoucherLogic.fmtBytes(limit))
                    .append(tr("  •  ကျန် "))
                    .append(VoucherLogic.fmtBytes(
                            Math.max(0, limit - totalUsed)));
            String vComment = voucher.getOrDefault("comment", "");
            if (ValidityLogic.isValidityMarked(vComment)) {
                // Calendar validity: show expiry, not cumulative
                // online-time remaining.
                String expiry = ValidityLogic.expiryWallText(vComment);
                out.append("\n").append(expiry.isEmpty()
                        ? tr("သက်တမ်း ") + formatDuration(
                                ValidityLogic.validityFromComment(
                                        vComment))
                                + tr(" (ပထမဝင်ချိန်မှ)")
                        : tr("သက်တမ်းကုန်မယ်: ") + expiry);
            }
            String limitUptime = voucher.getOrDefault("limit-uptime", "");
            if (!ValidityLogic.isValidityMarked(vComment)
                    && !limitUptime.isEmpty()
                    && VoucherLogic.durationSeconds(limitUptime) > 0) {
                long maxSeconds = VoucherLogic.durationSeconds(limitUptime);
                long usedSeconds = VoucherLogic.durationSeconds(
                        voucher.getOrDefault("uptime", ""))
                        + (c.online
                                ? VoucherLogic.durationSeconds(c.uptime) : 0);
                out.append("\n").append(tr("အချိန် "))
                        .append(formatDuration(usedSeconds))
                        .append(" / ").append(limitUptime)
                        .append(tr("  •  ကျန် "))
                        .append(formatDuration(
                                Math.max(0, maxSeconds - usedSeconds)));
            }
        }
        return out.toString();
    }

    private String formatDuration(long seconds) {
        if (seconds <= 0) return "0s";
        long days = seconds / 86400; seconds %= 86400;
        long hours = seconds / 3600; seconds %= 3600;
        long minutes = seconds / 60;
        if (days > 0) return days + "d " + hours + "h";
        if (hours > 0) return hours + "h " + minutes + "m";
        return minutes + "m";
    }

    private LinearLayout customerCard(VoucherLogic.Client c) {
        LinearLayout cardLayout = new LinearLayout(this);
        cardLayout.setOrientation(LinearLayout.HORIZONTAL);
        cardLayout.setGravity(Gravity.CENTER_VERTICAL);
        cardLayout.setPadding(dp(14), dp(12), dp(14), dp(12));
        cardLayout.setBackground(surface(CARD, 18, LINE));
        cardLayout.setElevation(dp(1));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.setMargins(0, 0, 0, dp(8));
        cardLayout.setLayoutParams(cardLp);
        TextView icon = text("◉", 16, BLUE, true);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(surface(SKY, 13, 0));
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
        cardLayout.addView(icon);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(10), 0, 0, 0);
        col.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout nameRow = new LinearLayout(this);
        nameRow.setOrientation(LinearLayout.HORIZONTAL);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView nameView = text(c.name.equalsIgnoreCase(c.mac)
                ? tr("အမည်မသိ device") : c.name, 14, NAVY, true);
        nameView.setSingleLine(true);
        nameView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        nameView.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        nameRow.addView(nameView);
        int kind = c.badgeKind();
        String badgeText = kind == 0 ? c.user
                : kind == 2 ? "Bypass"
                : kind == 3 ? tr("ပိတ်ထား") : tr("ဘောက်ချာ မရှိ");
        int badgeColor = kind == 0 ? TEAL
                : kind == 2 ? BLUE : kind == 3 ? RED : AMBER;
        nameRow.addView(chip(badgeText, badgeColor));
        col.addView(nameRow);
        String network = c.server == null || c.server.isEmpty()
                ? wifiName() : c.server;
        TextView ipView = text(c.ip + "  •  " + network, 12, BLUE, false);
        ipView.setPadding(0, dp(3), 0, 0);
        col.addView(ipView);
        StringBuilder meta = new StringBuilder();
        if (!c.mac.isEmpty()) meta.append(c.mac.toLowerCase(Locale.US));
        meta.append("  •  ").append(usageLine(c));
        if (!c.uptime.isEmpty()) meta.append("  •  ").append(c.uptime);
        else if (!c.since.isEmpty()) meta.append("  •  ").append(c.since);
        if (!c.queueRate.isEmpty())
            meta.append("  •  Speed ").append(shortRate(c.queueRate));
        TextView metaView = text(meta.toString(), 12, MUTED, false);
        metaView.setPadding(0, dp(2), 0, 0);
        col.addView(metaView);
        cardLayout.addView(col);
        cardLayout.setClickable(true);
        cardLayout.setOnClickListener(v -> customerActions(c));
        cardLayout.setOnLongClickListener(v -> { renameDialog(c.mac); return true; });
        String saved = getSharedPreferences("names", MODE_PRIVATE)
                .getString(c.mac, "");
        if (!saved.isEmpty()) nameView.setText(saved);
        return cardLayout;
    }

    private boolean isOwnClient(VoucherLogic.Client c) {
        return VoucherLogic.isOwnDevice(c,
                new HashSet<>(wifiIpv4Addresses()));
    }

    private void customerActions(VoucherLogic.Client c) {
        List<String> items = new ArrayList<>();
        items.add(tr("ချိတ်ဆက်မှု ဖြတ်မယ်"));
        items.add(c.isBlocked() ? tr("ပြန်ဖွင့်မယ် (Unblock)") : tr("ပိတ်မယ် (Block)"));
        items.add(c.isBypassed()
                ? tr("ဘောက်ချာမလိုဘဲ ခွင့်ပြုတာ ဖယ်မယ်")
                : tr("ဘောက်ချာမလိုဘဲ ခွင့်ပြုမယ် (Bypass)"));
        items.add(tr("Speed ကန့်သတ်မယ်"));
        String title = c.name + "\n" + c.ip
                + (c.mac.isEmpty() ? "" : "  •  " + c.mac);
        dlg().setTitle(title)
                .setItems(items.toArray(new String[0]), (d, which) -> {
                    if (which == 0) confirmCustomerAction(c, "kick");
                    else if (which == 1)
                        confirmCustomerAction(c, c.isBlocked() ? "unblock" : "block");
                    else if (which == 2)
                        confirmCustomerAction(c, c.isBypassed() ? "unbypass" : "bypass");
                    else speedLimitDialog(c);
                })
                .setNegativeButton(tr("မလုပ်တော့ပါ"), null).show();
    }

    private void confirmCustomerAction(VoucherLogic.Client c, String action) {
        String label;
        switch (action) {
            case "kick": label = tr("ချိတ်ဆက်မှု ဖြတ်မယ်"); break;
            case "block": label = tr("ပိတ်မယ် (Block)"); break;
            case "unblock": label = tr("ပြန်ဖွင့်မယ် (Unblock)"); break;
            case "bypass": label = tr("ဘောက်ချာမလိုဘဲ ခွင့်ပြုမယ် (Bypass)"); break;
            default: label = tr("ဘောက်ချာမလိုဘဲ ခွင့်ပြုတာ ဖယ်မယ်"); break;
        }
        String warn = isOwnClient(c)
                ? tr("\n\n⚠ ဒါက ကိုယ့်ဖုန်း ဖြစ်နေပါတယ်။ လုပ်လိုက်ရင် ")
                        + tr("ကိုယ့်ဖုန်း WiFi / App ချိတ်ဆက်မှု ပြတ်သွားနိုင်ပါတယ်။")
                : "";
        dlg().setTitle(label + tr(" — သေချာလား?"))
                .setMessage(c.name + "\n" + c.ip
                        + (c.mac.isEmpty() ? "" : "\n" + c.mac) + warn)
                .setPositiveButton(label, (d, w) ->
                        doCustomerAction(c, action))
                .setNegativeButton(tr("မလုပ်တော့ပါ"), null).show();
    }

    private void doCustomerAction(VoucherLogic.Client c, String action) {
        withClient(tr("ဖောက်သည် ဆက်တင် လုပ်နေပါတယ်"), client -> {
            switch (action) {
                case "kick":
                    kickClient(client, c);
                    break;
                case "block":
                    setBinding(client, c, "blocked");
                    kickClient(client, c);
                    break;
                case "bypass":
                    setBinding(client, c, "bypassed");
                    break;
                case "unblock":
                case "unbypass":
                    removeBinding(client, c);
                    break;
                default: break;
            }
            log("✅ " + c.name + " — " + action + tr(" လုပ်ပြီးပါပြီ"));
            // Refresh customers inside the same connection.
            List<VoucherLogic.Client> merged = VoucherLogic.mergeCustomers(
                    querySafe(client, "/ip/hotspot/active/print"),
                    querySafe(client, "/ip/hotspot/host/print"),
                    querySafe(client, "/ip/dhcp-server/lease/print"),
                    querySafe(client, "/ip/hotspot/ip-binding/print"),
                    querySafe(client, "/queue/simple/print"));
            synchronized (allCustomers) {
                allCustomers.clear();
                allCustomers.addAll(merged);
            }
            ui.post(this::renderCustomers);
        });
    }

    /** RouterOS reuses .id values after deletions, so a cached id
     *  from a stale list can point at a different customer. Always
     *  re-query by MAC immediately before acting. */
    private String freshIdByMac(MikroTikClient client, String cmd,
            String mac) throws Exception {
        if (mac == null || mac.isEmpty()) return "";
        for (Map<String, String> r : query(client, cmd,
                "?mac-address=" + mac)) {
            if (mac.equalsIgnoreCase(
                    r.getOrDefault("mac-address", "")))
                return r.getOrDefault(".id", "");
        }
        return "";
    }

    private void kickClient(MikroTikClient client, VoucherLogic.Client c)
            throws Exception {
        if (!c.mac.isEmpty()) {
            for (Map<String, String> r : query(client,
                    "/ip/hotspot/active/print", "?mac-address=" + c.mac))
                if (c.mac.equalsIgnoreCase(
                        r.getOrDefault("mac-address", "")))
                    client.command("/ip/hotspot/active/remove",
                            "=.id=" + r.get(".id"));
        } else if (!c.user.isEmpty()) {
            removeSessionsForUser(client, c.user);
        }
        String hostId = freshIdByMac(client,
                "/ip/hotspot/host/print", c.mac);
        if (!hostId.isEmpty()) {
            try {
                client.command("/ip/hotspot/host/remove", "=.id=" + hostId);
            } catch (Exception ignored) { }
        }
        // Remove MAC/user cookie so kick cannot auto-login again.
        if (!c.mac.isEmpty()) {
            for (Map<String, String> r : query(client,
                    "/ip/hotspot/cookie/print", "?mac-address=" + c.mac))
                client.command("/ip/hotspot/cookie/remove",
                        "=.id=" + r.get(".id"));
        }
        if (!c.user.isEmpty()) removeSessionsForUser(client, c.user);
    }

    private void requireOwnBinding(MikroTikClient client, String id,
            String mac) throws Exception {
        for (Map<String, String> r : query(client,
                "/ip/hotspot/ip-binding/print")) {
            if (id.equals(r.get(".id"))) {
                if (mac != null && !mac.isEmpty()
                        && !mac.equalsIgnoreCase(
                                r.getOrDefault("mac-address", "")))
                    throw new Exception(tr("ဒီ device က စာရင်းထဲကနဲ့ "
                            + "မတူတော့ပါ။ ⟳ နှိပ်ပြီး ပြန်ကြည့်ပါ။"));
                if (!"MobileMaster".equals(r.getOrDefault("comment", "")))
                    throw new Exception(tr("ဒါက PtP/CPE စတဲ့ အခြေခံစနစ် ")
                            + tr("binding ဖြစ်လို့ app က မပြင်/မဖျက်ပါ။"));
                return;
            }
        }
        throw new Exception(tr("ဒီ device ကို Router မှာ မတွေ့ပါ။ "
                + "⟳ နှိပ်ပြီး ပြန်ကြည့်ပါ။"));
    }

    private void setBinding(MikroTikClient client, VoucherLogic.Client c,
                            String type) throws Exception {
        if (c.mac.isEmpty())
            throw new Exception(tr("MAC address မသိလို့ လုပ်မရပါ"));
        String freshBinding = freshIdByMac(client,
                "/ip/hotspot/ip-binding/print", c.mac);
        if (!freshBinding.isEmpty()) {
            requireOwnBinding(client, freshBinding, c.mac);
            client.command("/ip/hotspot/ip-binding/set",
                    "=.id=" + freshBinding, "=type=" + type,
                    "=disabled=no", "=comment=MobileMaster");
        } else {
            client.command(VoucherLogic.bindingAddArgs(c.mac, type,
                    c.server));
        }
    }

    private void removeBinding(MikroTikClient client, VoucherLogic.Client c)
            throws Exception {
        String id = freshIdByMac(client,
                "/ip/hotspot/ip-binding/print", c.mac);
        if (!id.isEmpty()) {
            requireOwnBinding(client, id, c.mac);
            client.command("/ip/hotspot/ip-binding/remove", "=.id=" + id);
        }
    }

    private void speedLimitDialog(VoucherLogic.Client c) {
        double down = PlanLogic.downloadFromRate(c.queueRate);
        double up = PlanLogic.uploadFromRate(c.queueRate);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(6), dp(18), 0);
        box.addView(note(c.name + " (" + c.ip + tr(") အတွက် Speed ")
                + tr("ကန့်သတ်ချက်။ 0 ထည့်ရင် ကန့်သတ်ချက် ဖယ်ပါမယ်။")));
        box.addView(label("Download (Mbps)"));
        EditText downField = field(down > 0 ? PlanLogic.formatSpeed(down) : "5",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        box.addView(downField);
        box.addView(label("Upload (Mbps)"));
        EditText upField = field(up > 0 ? PlanLogic.formatSpeed(up) : "2",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        box.addView(upField);
        dlg().setTitle(tr("Speed ကန့်သတ်မယ်")).setView(box)
                .setPositiveButton(tr("သိမ်းမယ်"), (d, w) -> {
                    Double dn = PlanLogic.parseDoubleOrNull(
                            downField.getText().toString());
                    Double upv = PlanLogic.parseDoubleOrNull(
                            upField.getText().toString());
                    if (dn == null || upv == null || dn < 0 || upv < 0
                            || dn > 1000 || upv > 1000) {
                        toast(tr("Speed ဂဏန်း မှန်အောင် ထည့်ပါ (0–1000 Mbps)"));
                        return;
                    }
                    if ((dn > 0 || upv > 0) && c.queueId.isEmpty()
                            && c.ip.trim().isEmpty()) {
                        toast(tr("IP မသိလို့ Speed ကန့်သတ်လို့ မရပါ"));
                        return;
                    }
                    withClient(tr("Speed ကန့်သတ်နေပါတယ်"), client -> {
                        // Fresh queue id by our MM-<ip> name; a cached
                        // .id may have been reused by another queue.
                        String freshQueue = "";
                        if (!c.ip.trim().isEmpty()) {
                            for (Map<String, String> r : query(client,
                                    "/queue/simple/print",
                                    "?name=MM-" + c.ip.trim()))
                                if (("MM-" + c.ip.trim()).equals(
                                        r.getOrDefault("name", "")))
                                    freshQueue = r.getOrDefault(".id", "");
                        }
                        if (dn == 0 && upv == 0) {
                            if (!freshQueue.isEmpty())
                                client.command("/queue/simple/remove",
                                        "=.id=" + freshQueue);
                        } else if (!freshQueue.isEmpty()) {
                            client.command(VoucherLogic.speedQueueSetArgs(
                                    freshQueue, dn, upv));
                        } else {
                            makeLeaseStatic(client, c);
                            client.command(VoucherLogic.speedQueueAddArgs(
                                    c.ip, dn, upv));
                        }
                        log("✅ " + c.name + tr(" Speed ကန့်သတ်ပြီးပါပြီ"));
                        List<VoucherLogic.Client> merged =
                                VoucherLogic.mergeCustomers(
                                        querySafe(client, "/ip/hotspot/active/print"),
                                        querySafe(client, "/ip/hotspot/host/print"),
                                        querySafe(client, "/ip/dhcp-server/lease/print"),
                                        querySafe(client, "/ip/hotspot/ip-binding/print"),
                                        querySafe(client, "/queue/simple/print"));
                        synchronized (allCustomers) {
                            allCustomers.clear();
                            allCustomers.addAll(merged);
                        }
                        ui.post(this::renderCustomers);
                    });
                })
                .setNegativeButton(tr("မလုပ်တော့ပါ"), null).show();
    }

    private void makeLeaseStatic(MikroTikClient client,
                                 VoucherLogic.Client c) {
        try {
            if (c.mac.isEmpty()) return;
            for (Map<String, String> r : query(client,
                    "/ip/dhcp-server/lease/print",
                    "?mac-address=" + c.mac)) {
                // Multi-hotspot: prefer the lease for this client's IP.
                if (!c.ip.trim().isEmpty()
                        && !c.ip.trim().equals(r.getOrDefault("address", "")))
                    continue;
                if (!"yes".equals(r.getOrDefault("dynamic", "yes")))
                    return;
                client.command("/ip/dhcp-server/lease/make-static",
                        "=.id=" + r.get(".id"));
                return;
            }
            toast(tr("⚠ DHCP lease မတွေ့လို့ Speed limit က IP အပေါ် ")
                    + tr("မူတည်နေပါတယ်"));
        } catch (Exception e) {
            toast(tr("⚠ IP အသေ လုပ်မရလို့ Speed limit ရွေ့နိုင်ပါတယ်"));
        }
    }

    /** Quick-action lists: 0 online, 1 blocked, 2 bypassed, 3 speed. */
    private void quickCustomers(int kind) {
        String[] titles = {tr("Online သုံးသူများ"), tr("ပိတ်ထားသော device"),
                tr("ဘောက်ချာမလိုဘဲ ခွင့်ပြုထားသူ"), tr("Speed ကန့်သတ်ချက်")};
        List<VoucherLogic.Client> rows = new ArrayList<>();
        synchronized (allCustomers) {
            for (VoucherLogic.Client c : allCustomers) {
                boolean match;
                switch (kind) {
                    case 0: match = c.online; break;
                    case 1: match = c.isBlocked(); break;
                    case 2: match = c.isBypassed(); break;
                    default: match = !c.queueId.isEmpty(); break;
                }
                if (match) rows.add(c);
            }
        }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(10), dp(18), dp(6));
        if (rows.isEmpty())
            box.addView(note(allCustomers.isEmpty()
                    ? tr("စာရင်း မကြည့်ရသေးပါ။ ⟳ နှိပ်ပြီး အရင် ကြည့်ပါ။")
                    : tr("ဒီစာရင်းထဲမှာ မရှိပါ။")));
        final AlertDialog[] holder = new AlertDialog[1];
        for (VoucherLogic.Client c : rows) {
            LinearLayout cardLayout = customerCard(c);
            cardLayout.setOnClickListener(v -> {
                if (holder[0] != null) holder[0].dismiss();
                customerActions(c);
            });
            box.addView(cardLayout);
        }
        if (kind == 2) {
            Button addBtn = bigButton(tr("+ MAC ထည့်ပြီး ခွင့်ပြုမယ်"), BLUE);
            addBtn.setOnClickListener(v -> {
                if (holder[0] != null) holder[0].dismiss();
                bypassDialog();
            });
            box.addView(addBtn);
            box.addView(spacer(6));
        }
        if (kind == 3) {
            box.addView(note(tr("Speed ကန့်သတ်ချင်တဲ့ ဖောက်သည်ကို ")
                    + tr("စာရင်းထဲက နှိပ်ပြီး \"Speed ကန့်သတ်မယ်\" ရွေးပါ။")));
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        holder[0] = dlg().setTitle(titles[kind] + " (" + rows.size() + ")")
                .setView(scroll)
                .setNegativeButton(tr("ပိတ်မယ်"), null).show();
    }

    private void darkModeDialog() {
        dlg().setTitle(tr("အမှောင် / အလင်း ပုံစံ"))
                .setMessage(tr("အခု ပုံစံ: ") + (darkMode ? tr("အမှောင် 🌙") : tr("အလင်း ☀"))
                        + tr("\n\nပြောင်းလိုက်ရင် App ပြန်ပွင့်ပါမယ်။ ")
                        + tr("Data မပျက်ပါ။"))
                .setPositiveButton(darkMode ? tr("အလင်း ပြောင်းမယ်") : tr("အမှောင် ပြောင်းမယ်"),
                        (d, w) -> {
                            prefs().edit().putBoolean("dark_mode", !darkMode)
                                    .putInt("return_page", 4)
                                    .apply();
                            recreate();
                        })
                .setNegativeButton(tr("မပြောင်းတော့ပါ"), null).show();
    }

    private TextView sectionLabel(String s) {
        TextView t = text(s, 12, BLUE, true);
        t.setPadding(0, dp(14), 0, dp(2));
        t.setLetterSpacing(0.04f);
        return t;
    }

    private TextView countCard(LinearLayout parent, String label, int color) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        c.setPadding(dp(6), dp(6), dp(6), dp(6));
        c.setBackground(surface(CARD, 16, LINE));
        c.setElevation(dp(1));
        c.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView num = text("0", 17, NAVY, true);
        num.setGravity(Gravity.CENTER);
        c.addView(num);
        TextView lab = text(label, 11, MUTED, true);
        lab.setGravity(Gravity.CENTER);
        c.addView(lab);
        parent.addView(c);
        return num;
    }

    /** Stable-enough local scope for the currently selected router. */
    private String salesRouterId() {
        String ip = ipField == null ? prefs().getString("ip", "")
                : ipField.getText().toString().trim();
        return "router:" + (ip.isEmpty() ? "unknown" : ip);
    }

    /** Load the new ledger and migrate the pre-v6.7 SharedPreferences ledger once. */
    private SalesLedger salesLedger() {
        String saved = prefs().getString("sales_ledger", "");
        SalesLedger ledger = SalesLedger.deserialize(saved);
        if (saved.isEmpty()) {
            SharedPreferences old = getSharedPreferences("sales", MODE_PRIVATE);
            for (Map.Entry<String, ?> e : old.getAll().entrySet()) {
                try {
                    String[] parts = e.getValue().toString().split(";", -1);
                    if (parts.length < 2) continue;
                    String[] key = e.getKey().split("\\|", 2);
                    String code = key.length == 0 ? "" : key[0].trim();
                    if (code.isEmpty()) continue;
                    long at = VoucherLogic.parseLong(parts[0]);
                    long price = VoucherLogic.parseLong(parts[1]);
                    ledger.upsert(SalesLedger.Sale.create(salesRouterId(), code,
                            "", "", price, at, SalesLedger.PAID, "migrated"));
                } catch (Exception ignored) { }
            }
            saveSalesLedger(ledger);
        }
        return ledger;
    }

    private void saveSalesLedger(SalesLedger ledger) {
        prefs().edit().putString("sales_ledger", ledger.serialize()).commit();
    }

    private long lastSalesFingerprint = Long.MIN_VALUE;

    /** Value of vouchers this router sold today / this month. */
    private void updateSales() {
        if (salesToday == null) return;
        // Render/search keystrokes call this via updateCounts();
        // skip the ledger deserialize/commit when nothing changed.
        long fingerprint = printedCodes().size() * 31L
                + java.util.Calendar.getInstance()
                        .get(java.util.Calendar.DAY_OF_YEAR);
        synchronized (allVouchers) {
            fingerprint = fingerprint * 31 + allVouchers.size();
            for (Map<String, String> r : allVouchers) {
                fingerprint = fingerprint * 31
                        + r.getOrDefault("name", "").hashCode();
                fingerprint += VoucherLogic.parseLong(
                        r.getOrDefault("bytes-in", "0"));
                fingerprint += VoucherLogic.durationSeconds(
                        r.getOrDefault("uptime", ""));
            }
        }
        if (fingerprint == lastSalesFingerprint) return;
        lastSalesFingerprint = fingerprint;
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.set(java.util.Calendar.HOUR_OF_DAY, 0);
        c.set(java.util.Calendar.MINUTE, 0);
        c.set(java.util.Calendar.SECOND, 0);
        c.set(java.util.Calendar.MILLISECOND, 0);
        long day = c.getTimeInMillis();
        c.set(java.util.Calendar.DAY_OF_MONTH, 1);
        long month = c.getTimeInMillis();
        final String routerId = salesRouterId();
        SalesLedger ledger = salesLedger();
        int ledgerBefore = ledger.size();
        java.util.Set<String> printed = printedCodes();
        synchronized (allVouchers) {
            for (Map<String, String> r : allVouchers) {
                String code = r.getOrDefault("name", "");
                if (code.isEmpty()) continue;
                boolean sold = printed.contains(code)
                        || VoucherLogic.parseLong(r.getOrDefault("bytes-in", "0"))
                                + VoucherLogic.parseLong(r.getOrDefault("bytes-out", "0"))
                                + VoucherLogic.parseLong(
                                        r.getOrDefault("_session-bytes", "0")) > 0
                        || VoucherLogic.durationSeconds(
                                r.getOrDefault("uptime", "")) > 0;
                if (!sold) continue;
                // One sale per code per router, forever: identity must
                // not depend on "now" or every refresh re-counts it.
                if (ledger.findByCode(routerId, code) != null) continue;
                long at = VoucherLogic.parseLong(r.getOrDefault("_created", ""));
                if (at <= 0) {
                    // Legacy code: use its comment batch date, else 0
                    // (counted in neither today nor month, never dup).
                    long exp = ValidityLogic.legacyExpiryWallEpoch(
                            r.getOrDefault("comment", ""), 0, 1, 0);
                    at = exp > 0 ? (exp - 1) * 1000L : 0;
                }
                long price = VoucherLogic.priceFromComment(
                        r.getOrDefault("comment", ""));
                if (price <= 0) {
                    Pkg pkg = planForProfile(r.getOrDefault("profile", ""));
                    price = pkg != null ? pkg.price : 0;
                }
                String id = SalesLedger.idFor(routerId, code, at);
                if (ledger.find(id) == null) {
                    ledger.upsert(new SalesLedger.Sale(id, routerId, code,
                            r.getOrDefault("profile", ""), "", price, at,
                            SalesLedger.PAID, printed.contains(code)
                                    ? "printed" : "used"));
                }
            }
        }
        if (ledger.size() != ledgerBefore) saveSalesLedger(ledger);
        long todaySum = 0, monthSum = 0, voucherBytes = 0;
        int todayCount = 0, monthCount = 0;
        synchronized (allVouchers) {
            for (Map<String, String> r : allVouchers) {
                voucherBytes += VoucherLogic.parseLong(r.getOrDefault("bytes-in", "0"))
                        + VoucherLogic.parseLong(r.getOrDefault("bytes-out", "0"));
            }
        }
        for (SalesLedger.Sale sale : ledger.list()) {
            if (!routerId.equals(sale.routerId) || SalesLedger.VOID.equals(sale.status)
                    || SalesLedger.UNPAID.equals(sale.status)) continue;
            if (sale.createdAt >= month) { monthSum += sale.price; monthCount++; }
            if (sale.createdAt >= day) { todaySum += sale.price; todayCount++; }
        }
        salesNote.setText(tr("ဒီနေ့ ") + todayCount + tr(" စောင်  •  ဒီလ ") + monthCount
                + tr(" စောင်  •  Data ") + gbText(voucherBytes));
        salesToday.setText(String.format(Locale.US, "%,d", todaySum));
        salesMonth.setText(String.format(Locale.US, "%,d", monthSum));
    }

    // ---- Point data: rx+tx of the router port each Point is plugged into ----
    private List<String[]> loadPoints() {
        List<String[]> out = new ArrayList<>();
        String raw = prefs().getString("points", "");
        for (String p : raw.split(";")) {
            String[] a = p.split("\\|", 2);
            if (a.length == 2 && !a[0].isEmpty()) out.add(a);
        }
        return out;
    }

    private void savePoints(List<String[]> list) {
        StringBuilder sb = new StringBuilder();
        for (String[] a : list) sb.append(a[0]).append('|').append(a[1]).append(';');
        prefs().edit().putString("points", sb.toString()).apply();
    }

    private void trackPoints(MikroTikClient client) throws Exception {
        for (String[] pt : loadPoints()) {
            List<Map<String, String>> rows =
                    query(client, "/interface/print", "?name=" + pt[0]);
            if (rows.isEmpty()) continue;
            trackPoint(pt[0], parseLong(rows.get(0).get("rx-byte"))
                    + parseLong(rows.get(0).get("tx-byte")));
        }
        runOnUiThread(this::updatePointCard);
    }

    /** Start date of the current bill cycle (same billing day as Starlink). */
    private String billCycleKey() {
        int day = getSharedPreferences("starlink", MODE_PRIVATE).getInt("day", 1);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US)
                .format(cycleStart(day).getTime());
    }

    private synchronized void trackPoint(String iface, long current) {
        SharedPreferences sp = getSharedPreferences("pointdata", MODE_PRIVATE);
        String month = billCycleKey();
        long last = sp.getLong(iface + ".last", -1);
        long delta = last < 0 ? 0 : (current >= last ? current - last : current);
        long m = month.equals(sp.getString(iface + ".m", "")) ? sp.getLong(iface + ".month", 0) : 0;
        sp.edit().putString(iface + ".m", month).putLong(iface + ".last", current)
                .putLong(iface + ".month", m + delta)
                .putLong(iface + ".all", sp.getLong(iface + ".all", 0) + delta).apply();
    }

    private void updatePointCard() {
        if (pointText == null) return;
        List<String[]> pts = loadPoints();
        if (pts.isEmpty()) {
            pointText.setText(tr("Point မထည့်ရသေးပါ  •  နှိပ်ပြီး ထည့်ပါ"));
            return;
        }
        SharedPreferences sp = getSharedPreferences("pointdata", MODE_PRIVATE);
        String month = billCycleKey();
        StringBuilder sb = new StringBuilder();
        for (String[] pt : pts) {
            long m = month.equals(sp.getString(pt[0] + ".m", ""))
                    ? sp.getLong(pt[0] + ".month", 0) : 0;
            long all = sp.getLong(pt[0] + ".all", 0);
            if (sb.length() > 0) sb.append("   •   ");
            sb.append(pt[1]).append(" ").append(gbText(m));
            // Month == all-time while tracking is new: showing both
            // printed the same GB twice (v7.0 screenshot).
            if (all != m) sb.append(" (").append(tr("စုစုပေါင်း "))
                    .append(gbText(all)).append(")");
        }
        pointText.setText(sb.toString());
    }

    private void pointsDialog() {
        List<String[]> pts = loadPoints();
        List<String> items = new ArrayList<>();
        items.add(tr("➕ Point အသစ် ထည့်မယ်"));
        for (String[] a : pts) items.add("❌ " + a[1] + " (" + a[0] + ")");
        dlg().setTitle(tr("Point စာရင်း"))
                .setItems(items.toArray(new String[0]), (d, i) -> {
                    if (i == 0) {
                        addPoint();
                    } else {
                        pts.remove(i - 1);
                        savePoints(pts);
                        updatePointCard();
                    }
                }).show();
    }

    private void addPoint() {
        withClient(tr("Port စာရင်း ယူနေပါတယ်"), client -> {
            List<String> names = new ArrayList<>();
            for (Map<String, String> r : query(client, "/interface/print"))
                if (r.getOrDefault("type", "").equals("ether"))
                    names.add(r.getOrDefault("name", ""));
            runOnUiThread(() -> dlg().setTitle(tr("Point ကြိုးတပ်ထားတဲ့ port"))
                    .setItems(names.toArray(new String[0]), (d, i) -> {
                        EditText nameF = field("Point " + (loadPoints().size() + 1),
                                InputType.TYPE_CLASS_TEXT);
                        dlg().setTitle(tr("နာမည်")).setView(nameF)
                                .setPositiveButton(tr("သိမ်းမယ်"), (d2, w) -> {
                                    List<String[]> l = loadPoints();
                                    l.add(new String[]{names.get(i),
                                            nameF.getText().toString()
                                                    .replace(";", "").replace("|", "")});
                                    savePoints(l);
                                    updatePointCard();
                                }).setNegativeButton(tr("မလုပ်တော့"), null).show();
                    }).show());
        });
    }

    // ---- Starlink monthly data meter (counts ether1 rx+tx while app polls) ----
    private java.util.Calendar cycleStart(int day) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.set(java.util.Calendar.HOUR_OF_DAY, 0);
        c.set(java.util.Calendar.MINUTE, 0);
        c.set(java.util.Calendar.SECOND, 0);
        if (c.get(java.util.Calendar.DAY_OF_MONTH) < day)
            c.add(java.util.Calendar.MONTH, -1);
        c.set(java.util.Calendar.DAY_OF_MONTH, day);
        return c;
    }

    private synchronized void trackStarlink(long current) {
        SharedPreferences sp = getSharedPreferences("starlink", MODE_PRIVATE);
        int day = sp.getInt("day", 1);
        String cycle = new SimpleDateFormat("yyyy-MM-dd", Locale.US)
                .format(cycleStart(day).getTime());
        SharedPreferences.Editor e = sp.edit();
        long total = sp.getLong("total", 0);
        long last = sp.getLong("last", -1);
        if (!cycle.equals(sp.getString("cycle", ""))) {
            total = 0;
            e.putString("cycle", cycle).putInt("warned", 0);
        }
        total += last < 0 ? 0 : (current >= last ? current - last : current);
        e.putLong("total", total).putLong("last", current).apply();
        double pct = total / (sp.getFloat("capTb", 5f) * 1e12);
        int warned = sp.getInt("warned", 0);
        if (pct >= 0.9 && warned < 2) {
            sp.edit().putInt("warned", 2).apply();
            runOnUiThread(() -> toast(tr("⚠ Starlink data 90% ကျော်ပါပြီ")));
        } else if (pct >= 0.8 && warned < 1) {
            sp.edit().putInt("warned", 1).apply();
            runOnUiThread(() -> toast(tr("⚠ Starlink data 80% ကျော်ပါပြီ")));
        }
        runOnUiThread(this::updateStarlinkCard);
    }

    /** Starlink dish status via local gRPC (192.168.100.1:9200). */
    private void dishStatusDialog() {
        toast(tr("🛰 Dish status ဖတ်နေပါတယ်..."));
        new Thread(() -> {
            try {
                DishClient.Status st;
                try {
                    st = DishClient.fetch(wifiFactory());
                } catch (Exception first) {
                    // Phone is behind MikroTik NAT: dish needs a
                    // route via ether1 gateway, add it then retry.
                    ensureDishRoute();
                    st = DishClient.fetch(wifiFactory());
                }
                String state = st.state == 1 ? tr("✅ ချိတ်ဆက်ပြီး")
                        : st.state == 2 ? tr("🔍 Satellite ရှာနေတယ်")
                        : st.state == 3 ? tr("⏳ စတင်နေတယ်")
                        : tr("✅ ချိတ်ဆက်ထားတယ်");
                String msg = state
                        + String.format(Locale.US,
                            "\n\n⬇ Download: %.1f Mbps\n⬆ Upload: %.1f Mbps"
                            + "\n📶 Ping: %.0f ms (drop %.1f%%)"
                            + "\n🌳 အတားအဆီး: %.1f%%%s"
                            + "\n⏱ Dish uptime: %d နာရီ",
                            st.downBps / 1e6, st.upBps / 1e6,
                            st.latencyMs, st.dropRate * 100,
                            st.obstructed * 100,
                            st.currentlyObstructed
                                    ? tr(" (အခုပိတ်နေတယ်)") : "",
                            st.uptimeS / 3600);
                ui.post(() -> infoDialog("🛰 Starlink Dish", msg));
            } catch (Exception e) {
                ui.post(() -> infoDialog("🛰 Starlink Dish",
                        tr("Dish ကို မရောက်ပါ။ Starlink WiFi/router ပေါ်မှာ "
                        + "ရှိနေမှ ရပါမယ်။\n\n") + e.getMessage()));
            }
        }).start();
    }

    private void ensureDishRoute() throws Exception {
        String ip = ipField.getText().toString().trim();
        String user = userField.getText().toString().trim();
        String pass = passField.getText().toString();
        if (ip.isEmpty() || user.isEmpty() || pass.isEmpty())
            throw new Exception("router login မရှိပါ");
        MikroTikClient client = connectRouter(ip, user, pass);
        try {
            for (Map<String, String> r : query(client, "/ip/route/print",
                    "?dst-address=192.168.100.1/32"))
                if ("yes".equals(r.get("active"))) return;
            String gw = "";
            for (Map<String, String> d : query(client,
                    "/ip/dhcp-client/print", "?interface=ether1"))
                gw = d.getOrDefault("gateway", "");
            client.command("/ip/route/add",
                    "=dst-address=192.168.100.1/32",
                    gw.isEmpty() ? "=gateway=ether1" : "=gateway=" + gw,
                    "=comment=MobileMaster dish status");
        } finally {
            client.close();
        }
    }

    private void apiSslDialog() {
        boolean on = prefs().getBoolean("api_ssl", false);
        dlg().setTitle("🔐 API-SSL (8729)")
                .setMessage(tr("Router password ကို encrypted ဖြင့် ပို့ရန် "
                        + "api-ssl သုံးမယ်။ Router မှာ certificate နဲ့ "
                        + "api-ssl service အရင် ဖွင့်ထားရပါမယ်။\n\n")
                        + tr("အခု အခြေအနေ: ") + (on ? "ON" : "OFF"))
                .setPositiveButton(on ? tr("ပိတ်မယ်") : tr("ဖွင့်မယ်"),
                        (d, w) -> {
                            prefs().edit().putBoolean("api_ssl", !on)
                                    .apply();
                            toast("API-SSL " + (!on ? "ON" : "OFF"));
                        })
                .setNeutralButton(tr("Certificate အသစ် မှတ်မယ်"),
                        (d, w) -> {
                            prefs().edit().remove("cert_pin").apply();
                            toast(tr("နောက်တစ်ခါ ချိတ်ရင် certificate "
                                    + "အသစ် မှတ်ပါမယ်"));
                        })
                .setNegativeButton(tr("မလုပ်တော့"), null).show();
    }

    private void updateStarlinkCard() {
        if (starText == null) return;
        SharedPreferences sp = getSharedPreferences("starlink", MODE_PRIVATE);
        float capRaw = sp.getFloat("capTb", 5f);
        float cap = (capRaw > 0 && !Float.isNaN(capRaw)) ? capRaw : 5f;
        double used = sp.getLong("total", 0) / 1e12;
        java.util.Calendar next = cycleStart(sp.getInt("day", 1));
        next.add(java.util.Calendar.MONTH, 1);
        long left = Math.max(1, (next.getTimeInMillis() - System.currentTimeMillis())
                / 86400000L);
        double perDay = Math.max(0, cap - used) * 1000 / left;
        java.util.Calendar cycStart = cycleStart(sp.getInt("day", 1));
        double elapsed = (double) (System.currentTimeMillis()
                - cycStart.getTimeInMillis())
                / Math.max(1L, next.getTimeInMillis()
                        - cycStart.getTimeInMillis());
        int factor = sp.getBoolean("saver", true)
                ? StarlinkLogic.factorPct(cap > 0 ? used / cap : 0, elapsed)
                : 100;
        starText.setText(String.format(Locale.US,
                tr("Starlink %.2f/%.1f TB"), used, cap));
        if (starSub != null) starSub.setText(String.format(Locale.US,
                tr("%.0f%% သုံးပြီး  •  %.0f GB/နေ့  •  %d ရက်ကျန်"),
                cap > 0 ? used * 100 / cap : 0, perDay, left)
                + (factor < 100
                    ? tr("  •  Saver ") + factor + "%" : ""));
        starBar.setProgress((int) Math.min(1000, used * 1000 / cap));
    }

    private void starlinkSettings() {
        SharedPreferences sp = getSharedPreferences("starlink", MODE_PRIVATE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        EditText dayF = field(String.valueOf(sp.getInt("day", 1)),
                InputType.TYPE_CLASS_NUMBER);
        EditText capF = field(String.valueOf(sp.getFloat("capTb", 5f)),
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        box.addView(label(tr("Billing စတဲ့ ရက် (1-28)")));
        box.addView(dayF);
        box.addView(label("Cap (TB)"));
        box.addView(capF);
        // The meter only counts while the app polls the router, so
        // app-closed days and router restarts lose traffic (seen:
        // app 0.37 TB vs Starlink 1.9 TB). Let the owner sync the
        // total to the Starlink app figure; counting continues from
        // there on the next poll.
        EditText usedF = field(String.valueOf(
                Math.round(sp.getLong("total", 0) / 1e9)),
                InputType.TYPE_CLASS_NUMBER
                        | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        box.addView(label(tr("အခု သုံးပြီး (GB) — Starlink app နဲ့ တိုက်ထည့်ပါ")));
        box.addView(usedF);
        CheckBox saverCheck = new CheckBox(this);
        saverCheck.setText(tr("Data Saver — လမကုန်ခင် cap မကျော်အောင် speed auto ချိန်မယ်"));
        saverCheck.setTextColor(TEXT);
        saverCheck.setChecked(sp.getBoolean("saver", true));
        box.addView(saverCheck);
        dlg().setTitle("Starlink").setView(box)
                .setPositiveButton(tr("သိမ်းမယ်"), (d, w) -> {
                    int day = (int) Math.max(1, Math.min(28,
                            VoucherLogic.parseLong(dayF.getText().toString())));
                    float cap = 5f;
                    try { cap = Float.parseFloat(capF.getText().toString()); }
                    catch (Exception ignored) { }
                    String cycle = new SimpleDateFormat("yyyy-MM-dd",
                            Locale.US).format(cycleStart(day).getTime());
                    long usedGb = -1;
                    try {
                        usedGb = Math.round(Double.parseDouble(
                                usedF.getText().toString()) * 1e9);
                    } catch (Exception ignored) { }
                    SharedPreferences.Editor ed = sp.edit()
                            .putInt("day", day).putFloat("capTb", cap)
                            .putString("cycle", cycle);
                    if (usedGb >= 0) ed.putLong("total", usedGb);
                    ed.putBoolean("saver", saverCheck.isChecked());
                    ed.apply();
                    updateStarlinkCard();
                    // Reinstall on router with the new settings;
                    // remove first so a calibrated total wins.
                    withClient(tr("Starlink Data Saver တင်နေပါတယ်"), client -> {
                        for (Map<String, String> sch : query(client,
                                "/system/scheduler/print",
                                "?name=" + StarlinkLogic.SCHEDULER))
                            client.command("/system/scheduler/remove",
                                    "=.id=" + sch.get(".id"));
                        if (saverCheck.isChecked())
                            ensureStarlinkSystem(client);
                        ui.post(() -> toast(tr(
                                "✅ Starlink Data Saver အဆင်သင့်ပါ")));
                    });
                })
                .setNegativeButton(tr("မလုပ်တော့"), null).show();
    }


    /**
     * Install/refresh the router-side Starlink counter + data saver.
     * The scheduler counts ether1 every minute on the router and
     * scales plan profile speeds by pace vs the monthly cap.
     */
    private void ensureStarlinkSystem(MikroTikClient client) throws Exception {
        SharedPreferences sp = getSharedPreferences("starlink", MODE_PRIVATE);
        if (!sp.getBoolean("saver", true)) return;
        int day = sp.getInt("day", 13);
        java.util.Calendar start = cycleStart(day);
        java.util.Calendar end = (java.util.Calendar) start.clone();
        end.add(java.util.Calendar.MONTH, 1);
        long tz = java.util.TimeZone.getDefault()
                .getOffset(System.currentTimeMillis()) / 1000L;
        long startWall = start.getTimeInMillis() / 1000L + tz;
        long endWall = end.getTimeInMillis() / 1000L + tz;
        long capBytes = (long) (sp.getFloat("capTb", 5f) * 1e12);
        List<String[]> profiles = new ArrayList<>();
        java.util.Set<String> seen = new HashSet<>();
        for (Pkg pkg : packages) {
            double mbps = PlanLogic.downloadFromRate(pkg.rate);
            if (mbps <= 0 || !seen.add(pkg.profile)) continue;
            profiles.add(new String[]{pkg.profile,
                    String.valueOf(Math.round(mbps * 1000))});
        }
        String script = StarlinkLogic.script(capBytes, startWall, endWall,
                profiles);
        List<Map<String, String>> rows = query(client,
                "/system/scheduler/print",
                "?name=" + StarlinkLogic.SCHEDULER);
        long total = sp.getLong("total", 0);
        long last = sp.getLong("last", -1);
        if (!rows.isEmpty()) {
            String comment = rows.get(0).getOrDefault("comment", "");
            long routerTotal = StarlinkLogic.totalFromComment(comment);
            long routerCycle = StarlinkLogic.valueFromComment(comment,
                    "cycle=");
            if (routerTotal >= 0 && routerCycle == startWall) {
                // Router counted while app was closed: trust the
                // larger total, sync it back into the app meter.
                boolean appWins = total > routerTotal;
                total = Math.max(total, routerTotal);
                long routerLast = StarlinkLogic.valueFromComment(comment,
                        "last=");
                if (routerLast >= 0) last = routerLast;
                if (appWins) {
                    // Calibrated app total already includes traffic
                    // up to now; pin last to current counter or the
                    // script re-counts it next minute.
                    for (Map<String, String> iface : query(client,
                            "/interface/print", "?name=ether1")) {
                        long cur = VoucherLogic.parseLong(
                                iface.get("rx-byte"))
                                + VoucherLogic.parseLong(
                                        iface.get("tx-byte"));
                        if (cur > 0) last = cur;
                    }
                }
                sp.edit().putLong("total", total).putLong("last", last)
                        .apply();
            }
            client.command("/system/scheduler/set",
                    "=.id=" + rows.get(0).get(".id"),
                    "=interval=1m",
                    "=on-event=" + script,
                    "=comment=" + StarlinkLogic.comment(total, last,
                            startWall),
                    "=disabled=no");
        } else {
            client.command("/system/scheduler/add",
                    "=name=" + StarlinkLogic.SCHEDULER,
                    "=interval=1m",
                    "=on-event=" + script,
                    "=comment=" + StarlinkLogic.comment(total, last,
                            startWall),
                    "=disabled=no");
        }
        runOnUiThread(this::updateStarlinkCard);
    }

    // ---- MMV2: 1 code = 1 device + validity from first login ----
    /** Install/verify MMV2 on every hotspot user profile + checker.
     *  Preserves any existing on-login script; old unmarked codes are
     *  ignored by the scripts. Throws on failure (never silent). */
    private void ensureValiditySystem(MikroTikClient client) throws Exception {
      runStage(tr("Code ၁ခု·Device ၁လုံး စနစ် တင်/စစ် (MMV2)"), () -> {
        List<Map<String, String>> clock =
                query(client, "/system/clock/print");
        String date = clock.isEmpty() ? ""
                : clock.get(0).getOrDefault("date", "");
        int year = ValidityLogic.clockYear(date);
        if (year < 2024 || year > 2100)
            throw new Exception(tr("Router ရက်စွဲ မှားနေပါတယ် (") + date
                    + tr(")။ Router clock / NTP ကို အရင် မှန်အောင် ")
                    + tr("လုပ်ပါ။ မဟုတ်ရင် သက်တမ်း မှားတွက်ပါမယ်။"));
        if (!prefs().getBoolean("mmv2_backup_done", false)) {
            runStage(tr("Router backup သိမ်း"), () -> backupRouter(client));
            prefs().edit().putBoolean("mmv2_backup_done", true).commit();
        }
        for (Map<String, String> prof :
                query(client, "/ip/hotspot/user/profile/print")) {
            String cur = prof.getOrDefault("on-login", "");
            String merged = ValidityLogic.mergeScript(cur);
            // Auto re-login until expiry (owner 2026-12-22): MAC
            // cookie for 30 days so WiFi drops/reconnects never ask
            // for the code again; EXP/data cap still cut on time.
            Pkg planPkg = planForProfile(
                    prof.getOrDefault("name", ""));
            String wantTimeout = PlanLogic.cookieTimeout(
                    planPkg == null ? null : planPkg.limit);
            boolean cookieFix = !"yes".equals(
                    prof.getOrDefault("add-mac-cookie", ""))
                    || (planPkg != null && !wantTimeout.equals(
                            prof.getOrDefault("mac-cookie-timeout", "")));
            if (!merged.equals(cur) || cookieFix)
                runStage(tr("profile on-login script တင် (")
                        + prof.getOrDefault("name", "?") + ")",
                        () -> client.command(
                                "/ip/hotspot/user/profile/set",
                                "=.id=" + prof.get(".id"),
                                "=on-login=" + merged,
                                "=add-mac-cookie=yes",
                                "=mac-cookie-timeout=" + wantTimeout));
        }
        // Every hotspot server profile must accept cookie login,
        // or the MAC cookie above can never auto-login.
        for (Map<String, String> sp2 :
                query(client, "/ip/hotspot/profile/print")) {
            String loginBy = sp2.getOrDefault("login-by", "");
            if (!loginBy.contains("cookie")) {
                String merged = loginBy.isEmpty()
                        ? "cookie,http-chap,http-pap"
                        : "cookie," + loginBy;
                runStage(tr("cookie login ဖွင့် (")
                        + sp2.getOrDefault("name", "?") + ")",
                        () -> client.command("/ip/hotspot/profile/set",
                                "=.id=" + sp2.get(".id"),
                                "=login-by=" + merged));
            }
        }
        // Remove + re-add (v6.4): a pre-existing mmv2-check with a
        // future start-date or restricted policy would otherwise
        // silently never run, leaving expiry unenforced.
        List<Map<String, String>> checkerRows = query(client,
                "/system/scheduler/print",
                "?name=" + ValidityLogic.CHECKER_NAME);
        if (!checkerRows.isEmpty()) {
            // Set in place: remove+add left a window with no
            // checker if the add trapped or the app died between.
            client.command("/system/scheduler/set",
                    "=.id=" + checkerRows.get(0).get(".id"),
                    "=interval=30s",
                    "=on-event=" + ValidityLogic.CHECKER_SCRIPT,
                    "=comment=MobileMaster MMV2 validity checker",
                    "=disabled=no");
            for (int i = 1; i < checkerRows.size(); i++)
                client.command("/system/scheduler/remove",
                        "=.id=" + checkerRows.get(i).get(".id"));
        } else {
            client.command("/system/scheduler/add",
                    "=name=" + ValidityLogic.CHECKER_NAME,
                    "=interval=30s",
                    "=on-event=" + ValidityLogic.CHECKER_SCRIPT,
                    "=comment=MobileMaster MMV2 validity checker",
                    "=disabled=no");
        }
        prefs().edit().putBoolean("expiry_on", true).apply();
      });
    }

    private void disableValiditySystem(MikroTikClient client) throws Exception {
        for (Map<String, String> prof :
                query(client, "/ip/hotspot/user/profile/print")) {
            String cur = prof.getOrDefault("on-login", "");
            String stripped = ValidityLogic.stripScript(cur);
            if (!stripped.equals(cur))
                client.command("/ip/hotspot/user/profile/set",
                        "=.id=" + prof.get(".id"),
                        "=on-login=" + stripped);
        }
        for (Map<String, String> sch : query(client,
                "/system/scheduler/print",
                "?name=" + ValidityLogic.CHECKER_NAME))
            client.command("/system/scheduler/remove",
                    "=.id=" + sch.get(".id"));
        // Verify removal really happened.
        for (Map<String, String> prof :
                query(client, "/ip/hotspot/user/profile/print"))
            if (prof.getOrDefault("on-login", "")
                    .contains(ValidityLogic.SCRIPT_BEGIN))
                throw new Exception(tr("Script ဖြုတ်တာ မပြည့်စုံပါ"));
        prefs().edit().putBoolean("expiry_on", false).apply();
    }

    private void createTestCode() {
        withClient(tr("၃ မိနစ် စမ်းသပ် Code ထုတ်နေပါတယ်"), client -> {
            Pkg test = new Pkg("TEST 3min", "MM-TEST", "3m", 0,
                    "5M/5M", "MM-TEST", 0);
            test.sharedUsers = 1; test.macBind = true; test.expiryMode = 0;
            ensureProfile(client, test);
            ensureValiditySystem(client);
            String code;
            for (int i = 0; i < 50; i++) {
                code = VoucherLogic.generateCode(random, 0, 6);
                if (!query(client, "/ip/hotspot/user/print",
                        "?name=" + code).isEmpty()) continue;
                String comment = ValidityLogic.voucherComment(0,
                        "TEST", "3m", true);
                client.command("/ip/hotspot/user/add",
                        "=name=" + code, "=password=" + code,
                        "=profile=MM-TEST", "=limit-uptime=0s",
                        "=comment=" + comment);
                String mismatch = verifyCreatedVoucher(client, code,
                        "MM-TEST", "0s", 0, 0, comment);
                if (mismatch != null)
                    throw new Exception(tr("Test code စစ်ဆေးမှု: ")
                            + mismatch);
                final String fCode = code;
                ui.post(() -> infoDialog(tr("🧪 ၃ မိနစ် စမ်းသပ် Code"),
                        "Code: " + fCode + "\n\n"
                        + tr("၁။ ဖုန်း A နဲ့ ဝင်ပါ — ရရပါမယ်။\n")
                        + tr("၂။ ဖုန်း B နဲ့ တူညီတဲ့ Code ဝင်ပါ — ")
                        + tr("မရရပါ (A logout လုပ်ပြီးလည်း မရရပါ)။\n")
                        + tr("၃။ A ပထမဝင်ချိန်ကနေ ၃ မိနစ် စောင့်ပါ — ")
                        + tr("A ပြတ်ပြီး Code အသစ် တောင်းရပါမယ်။")));
                return;
            }
            throw new Exception(tr("Test code ထုတ်မရပါ"));
        });
    }

    private void expiryDialog() {
        boolean on = prefs().getBoolean("expiry_on", true);
        dlg().setTitle(tr("Code ၁ခု · Device ၁လုံး + သက်တမ်း"))
                .setMessage(tr("လက်ရှိ: ") + (on ? tr("ဖွင့်ထားပါတယ်") : tr("ပိတ်ထားပါတယ်"))
                        + tr("\n\nCode အသစ်တွေကိုပဲ သက်ရောက်ပါမယ်။ ")
                        + tr("Code တခုကို ပထမဆုံး ဝင်တဲ့ device တလုံးတည်းနဲ့ ")
                        + tr("တွဲပါမယ်။ သက်တမ်းပလန်က ပထမဝင်ချိန်ကနေ ")
                        + tr("ရက်စွဲအတိုင်း (offline အချိန်ပါ) ကုန်ပါမယ်။ ")
                        + tr("အရင် Code အဟောင်းတွေကို မထိပါ။"))
                .setPositiveButton(tr("ဖွင့် / စစ်မယ်"), (d, w) ->
                        withClient(tr("MMV2 စစ်နေပါတယ်"), client -> {
                            ensureValiditySystem(client);
                            ui.post(() -> infoDialog(tr("✅ ဖွင့်ပြီး စစ်ပြီး"),
                                    tr("Device တွဲစနစ်နဲ့ သက်တမ်းစနစ် ")
                                    + tr("အလုပ်လုပ်နေပါတယ်။")));
                        }))
                .setNeutralButton(tr("🧪 ၃ မိနစ် Test Code"), (d, w) -> createTestCode())
                .setNegativeButton(tr("ပိတ်မယ်"), (d, w) ->
                        dlg().setTitle(tr("သေချာလား? ⚠"))
                                .setMessage(tr("ပိတ်လိုက်ရင် Code အသစ်တွေ ")
                                        + tr("device မတွဲတော့ဘဲ သက်တမ်းလည်း ")
                                        + tr("မကုန်တော့ပါ။"))
                                .setPositiveButton(tr("ပိတ်မယ်"), (d2, w2) ->
                                        withClient(tr("MMV2 ဖြုတ်နေပါတယ်"),
                                                client -> {
                                                    disableValiditySystem(client);
                                                    toast(tr("ပိတ်ပြီး စစ်ပြီးပါပြီ"));
                                                }))
                                .setNegativeButton(tr("မပိတ်တော့ပါ"), null).show())
                .show();
    }

    // ---- Daily usage per voucher (delta between refreshes, kept 60 days) ----
    private static Map<String, Long> parseDay(String raw) {
        Map<String, Long> m = new java.util.LinkedHashMap<>();
        for (String p : raw.split(";")) {
            int i = p.indexOf('=');
            if (i > 0) m.put(p.substring(0, i), VoucherLogic.parseLong(p.substring(i + 1)));
        }
        return m;
    }

    private synchronized void recordDaily() {
        SharedPreferences sp = getSharedPreferences("daily", MODE_PRIVATE);
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        String key = "d:" + f.format(new Date());
        Map<String, Long> today = parseDay(sp.getString(key, ""));
        SharedPreferences.Editor e = sp.edit();
        synchronized (allVouchers) {
            for (Map<String, String> r : allVouchers) {
                String code = r.getOrDefault("name", "");
                if (code.isEmpty()) continue;
                long total = VoucherLogic.parseLong(r.getOrDefault("bytes-in", "0"))
                        + VoucherLogic.parseLong(r.getOrDefault("bytes-out", "0"));
                String last = sp.getString("l:" + code, null);
                if (last != null) {
                    long lv = VoucherLogic.parseLong(last);
                    long delta = total >= lv ? total - lv : total;
                    if (delta > 0) today.put(code, today.getOrDefault(code, 0L) + delta);
                }
                e.putString("l:" + code, String.valueOf(total));
            }
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Long> en : today.entrySet())
            sb.append(en.getKey()).append('=').append(en.getValue()).append(';');
        e.putString(key, sb.toString());
        long cutoff = System.currentTimeMillis() - 60L * 86400000L;
        for (String k : sp.getAll().keySet()) {
            if (!k.startsWith("d:")) continue;
            try {
                if (f.parse(k.substring(2)).getTime() < cutoff) e.remove(k);
            } catch (Exception ignored) { }
        }
        e.commit();
    }

    private void dailyDialog() {
        recordDaily();
        SharedPreferences sp = getSharedPreferences("daily", MODE_PRIVATE);
        List<String> days = new ArrayList<>();
        for (String k : sp.getAll().keySet()) if (k.startsWith("d:")) days.add(k.substring(2));
        java.util.Collections.sort(days, java.util.Collections.reverseOrder());
        if (days.isEmpty()) {
            toast(tr("မှတ်တမ်း မရှိသေးပါ"));
            return;
        }
        String[] labels = new String[days.size()];
        for (int i = 0; i < labels.length; i++) {
            Map<String, Long> m = parseDay(sp.getString("d:" + days.get(i), ""));
            long sum = 0;
            for (long v : m.values()) sum += v;
            labels[i] = days.get(i) + "  •  " + m.size() + tr(" ကုဒ်  •  ") + gbText(sum);
        }
        dlg().setTitle(tr("ရက်စွဲအလိုက် သုံးစွဲမှု"))
                .setItems(labels, (d, i) -> dayDetail(days.get(i)))
                .setNegativeButton(tr("ပိတ်မယ်"), null).show();
    }

    private void dayDetail(String day) {
        Map<String, Long> m = parseDay(getSharedPreferences("daily", MODE_PRIVATE)
                .getString("d:" + day, ""));
        List<Map.Entry<String, Long>> list = new ArrayList<>(m.entrySet());
        java.util.Collections.sort(list, (a, b) -> Long.compare(b.getValue(), a.getValue()));
        long sum = 0;
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Long> en : list) {
            sum += en.getValue();
            sb.append(en.getKey()).append("   ").append(gbText(en.getValue())).append('\n');
        }
        dlg().setTitle(day + "  •  " + list.size() + tr(" ကုဒ်  •  ") + gbText(sum))
                .setMessage(sb.length() == 0 ? tr("မရှိပါ") : sb.toString())
                .setPositiveButton(tr("ပိတ်မယ်"), null).show();
    }

    /**
     * Share the missing-code list as a real .csv FILE (v7.6).
     * Text body was 21745 chars — over the Manus 3000 limit.
     * Falls back to numbered text parts if file share fails.
     */
    private void shareMissingCsvFile(String csv, int count) {
        try {
            java.io.File dir = new java.io.File(getCacheDir(),
                    "shared");
            if (!dir.exists() && !dir.mkdirs())
                throw new java.io.IOException("no shared dir");
            java.io.File f = new java.io.File(dir,
                    CsvFileProvider.FILE_NAME);
            try (java.io.FileOutputStream out =
                         new java.io.FileOutputStream(f)) {
                out.write(csv.getBytes(
                        java.nio.charset.StandardCharsets.UTF_8));
            }
            Uri uri = Uri.parse("content://"
                    + CsvFileProvider.AUTHORITY + "/"
                    + CsvFileProvider.FILE_NAME);
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/csv");
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.putExtra(Intent.EXTRA_SUBJECT,
                    tr("Router မှာ မရှိတဲ့ code စာရင်း")
                            + " (" + count + ")");
            send.putExtra(Intent.EXTRA_TEXT,
                    tr("Router မှာ မရှိတဲ့ code စာရင်း")
                            + " (" + myNum(count) + tr(" ခု)")
                            + tr(" — file တွဲထားပါတယ်"));
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            send.setClipData(ClipData.newRawUri(
                    CsvFileProvider.FILE_NAME, uri));
            startActivity(Intent.createChooser(send,
                    tr("📤 စာရင်း ပို့မယ်")));
        } catch (Exception e) {
            shareMissingCsvParts(csv, 0);
        }
    }

    /** Fallback: one numbered part (<2500 chars) at a time. */
    private void shareMissingCsvParts(String csv, int index) {
        java.util.List<String> parts =
                ResyncLogic.chunkText(csv, 2500);
        if (parts.isEmpty() || index >= parts.size()) return;
        String title = tr("အပိုင်း") + " " + myNum(index + 1)
                + "/" + myNum(parts.size());
        dlg().setTitle(title)
                .setMessage(tr("ဒီအပိုင်းကို ပို့ပြီးရင် "
                        + "နောက်အပိုင်း ပေါ်လာပါမယ်။"))
                .setPositiveButton(tr("ဒီအပိုင်း ပို့မယ်"),
                        (d, w) -> {
                    Intent send = new Intent(Intent.ACTION_SEND);
                    send.setType("text/plain");
                    send.putExtra(Intent.EXTRA_SUBJECT, title);
                    send.putExtra(Intent.EXTRA_TEXT,
                            parts.get(index));
                    try {
                        startActivity(Intent.createChooser(send,
                                title));
                    } catch (Exception ignored) {
                    }
                    if (index + 1 < parts.size())
                        shareMissingCsvParts(csv, index + 1);
                })
                .setNegativeButton(tr("မလုပ်တော့ပါ"), null)
                .show();
    }

    private void shareSalesCsv() {
        String sb = salesLedger().toCsv();
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/csv");
        i.putExtra(Intent.EXTRA_TEXT, sb);
        startActivity(Intent.createChooser(i, tr("CSV ပို့မယ်")));
    }

    private void renameDialog(String mac) {
        if (mac.isEmpty()) return;
        SharedPreferences names = getSharedPreferences("names", MODE_PRIVATE);
        EditText e = field(names.getString(mac, ""), 1);
        dlg().setTitle(tr("ဖောက်သည် နာမည်")).setView(e)
                .setPositiveButton(tr("သိမ်းမယ်"), (d, w) -> {
                    names.edit().putString(mac, e.getText().toString().trim()).apply();
                    fetchCustomers();
                })
                .setNegativeButton(tr("မလုပ်တော့"), null).show();
    }

    private void warnProblems(MikroTikClient client) {
        try {
            for (Map<String, String> r : client.command("/system/resource/print").rows)
                if (VoucherLogic.parseLong(r.getOrDefault("cpu-load", "0")) >= 85)
                    toast(tr("⚠ Router CPU များနေပါတယ်"));
            boolean online = false;
            for (Map<String, String> r : client.command(
                    "/ping", "=address=8.8.8.8", "=count=2").rows)
                if (VoucherLogic.parseLong(r.getOrDefault("received", "0")) > 0)
                    online = true;
            if (!online) toast(tr("⚠ Router မှာ Internet မရပါ"));
        } catch (Exception ignored) { }
    }

    private long leftAt;
    private boolean pinShowing;

    @Override
    protected void onStop() {
        super.onStop();
        if (!pinShowing) leftAt = System.currentTimeMillis();
    }

    @Override
    protected void onStart() {
        super.onStart();
        String pin = prefs().getString("pin_enc", "");
        if (pin.isEmpty() || pinShowing
                || System.currentTimeMillis() - leftAt < 60000) return;
        pinShowing = true;
        View content = findViewById(android.R.id.content);
        content.setVisibility(View.INVISIBLE);
        EditText e = field("", InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        AlertDialog d = dlg().setTitle(tr("PIN ထည့်ပါ")).setView(e)
                .setCancelable(false).setPositiveButton(tr("ဖွင့်မယ်"), null).show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            long lockUntil = prefs().getLong("pin_lock_until", 0);
            if (System.currentTimeMillis() < lockUntil) {
                e.setError(tr("ခဏစောင့်ပါ"));
                return;
            }
            try {
                if (SecretStore.decrypt(pin).equals(e.getText().toString())) {
                    prefs().edit().putInt("pin_fails", 0)
                            .putLong("pin_lock_until", 0).apply();
                    pinShowing = false;
                    content.setVisibility(View.VISIBLE);
                    d.dismiss();
                } else {
                    int fails = prefs().getInt("pin_fails", 0) + 1;
                    long wait = fails >= 5
                            ? Math.min(300000L,
                                    30000L << Math.min(4, fails - 5)) : 0;
                    prefs().edit().putInt("pin_fails", fails)
                            .putLong("pin_lock_until",
                                    System.currentTimeMillis() + wait)
                            .apply();
                    e.setError(tr("PIN မှားနေပါတယ်"));
                }
            } catch (Exception ex) {
                // Keystore key invalidated: never lock the owner out
                // forever; clear the PIN and let them set a new one.
                prefs().edit().remove("pin_enc").apply();
                pinShowing = false;
                content.setVisibility(View.VISIBLE);
                d.dismiss();
                toast(tr("PIN ပြန်သတ်မှတ်ပါ"));
            }
        });
    }

    private void setPinDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(6), dp(18), 0);
        final String existingPin = prefs().getString("pin_enc", "");
        box.addView(note(tr("PIN အသစ် နှစ်ခါ ထည့်ပါ (အနည်းဆုံး ၄ လုံး)။ ")
                + tr("နှစ်ကွက်လုံး ဗလာထားရင် PIN ပိတ်ပါမယ်။")));
        EditText e0 = field("", InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        if (!existingPin.isEmpty()) {
            box.addView(label(tr("PIN အဟောင်း")));
            box.addView(e0);
        }
        EditText e1 = field("", InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        EditText e2 = field("", InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        box.addView(label(tr("PIN အသစ်"))); box.addView(e1);
        box.addView(label(tr("PIN ထပ်ထည့်ပါ"))); box.addView(e2);
        dlg().setTitle(tr("PIN သတ်မှတ်မယ်")).setView(box)
                .setPositiveButton(tr("သိမ်းမယ်"), (d, w) -> {
                    String p1 = e1.getText().toString();
                    String p2 = e2.getText().toString();
                    if (!p1.equals(p2)) {
                        toast(tr("PIN နှစ်ခု မတူပါ။ ပြန်ထည့်ပါ။"));
                        return;
                    }
                    if (!p1.isEmpty() && (p1.length() < 4
                            || p1.length() > 12)) {
                        toast(tr("PIN ၄ လုံးမှ ၁၂ လုံးအတွင်း ထည့်ပါ။"));
                        return;
                    }
                    if (!existingPin.isEmpty()) {
                        try {
                            if (!SecretStore.decrypt(existingPin)
                                    .equals(e0.getText().toString())) {
                                toast(tr("PIN အဟောင်း မှားနေပါတယ်။"));
                                return;
                            }
                        } catch (Exception ex) {
                            toast(tr("PIN စစ်မရပါ"));
                            return;
                        }
                    }
                    try {
                        prefs().edit().putString("pin_enc",
                                p1.isEmpty() ? "" : SecretStore.encrypt(p1))
                                .commit();
                        toast(p1.isEmpty() ? tr("PIN ပိတ်ပြီးပါပြီ")
                                : tr("PIN သိမ်းပြီးပါပြီ"));
                    } catch (Exception ex) {
                        toast(tr("PIN သိမ်းမရပါ"));
                    }
                })
                .setNegativeButton(tr("မလုပ်တော့"), null).show();
    }

    private static String gbText(long bytes) {
        return bytes >= (1L << 30)
                ? String.format(Locale.US, "%.2f GB", bytes / (double) (1L << 30))
                : String.format(Locale.US, "%.1f MB", bytes / (double) (1L << 20));
    }

    /** Tap a plan field to choose a preset; "Custom" lets the person type. */
    private void picker(EditText f, String title, String[] labels, String[] values) {
        int typed = f.getInputType();
        View.OnClickListener open = v -> {
            int now = -1;
            String cur = f.getText().toString();
            if (f == durField)
                cur += unitSpinner.getSelectedItemPosition() == 1 ? "h" : "";
            for (int i = 0; i < values.length; i++)
                if (values[i].equals(cur)) now = i;
            dlg().setTitle(title)
                    .setSingleChoiceItems(labels, now, (d, i) -> {
                        String val = values[i];
                        if (f == durField) {
                            unitSpinner.setSelection(val.endsWith("h") ? 1 : 0);
                            val = val.replace("h", "");
                        }
                        if (f == dataField)
                            planTypeSpinner.setSelection("0".equals(val) ? 1 : 0);
                        f.setText(val);
                        f.setError(null);
                        d.dismiss();
                    })
                    .setNeutralButton("✏ Custom", (d, w) -> {
                        f.setFocusableInTouchMode(true);
                        f.setInputType(typed);
                        f.setOnClickListener(null);
                        f.requestFocus();
                        f.selectAll();
                        ((android.view.inputmethod.InputMethodManager)
                                getSystemService(INPUT_METHOD_SERVICE))
                                .showSoftInput(f, 0);
                    })
                    .show();
        };
        f.setFocusable(false);
        f.setCompoundDrawablesWithIntrinsicBounds(
                0, 0, android.R.drawable.arrow_down_float, 0);
        f.setOnClickListener(open);
    }

    private void updateCounts() {
        recordDaily();
        updateSales();
        if (countPlan != null) countPlan.setText(String.valueOf(packages.size()));
        if (countVoucher != null) {
            synchronized (allVouchers) {
                countVoucher.setText(vouchersLoaded
                        ? String.valueOf(allVouchers.size()) : "--");
            }
        }
        if (countActive != null)
            countActive.setText(activeCount >= 0 ? String.valueOf(activeCount) : "--");
    }

    /** Connect sheet like the reference video, honest about Local-only. */
    private void routerConnectSheet() {
        String curIp = ipField == null ? "10.10.10.1"
                : ipField.getText().toString().trim();
        dlg()
                .setTitle(tr("Router ချိတ်ဆက်ရန်"))
                .setMessage(tr("Mobile Master app က ဆိုင် WiFi ထဲကနေ Local ")
                        + tr("ချိတ်တာပါ — အခမဲ့၊ account / သက်တမ်း မလိုပါ။\n\n")
                        + tr("အခု IP: ") + curIp + "\n"
                        + tr("• ဆိုင် Hotspot router: 10.10.10.1\n")
                        + tr("• အဓိက LAN: 192.168.88.1\n")
                        + tr("• hAP Hotspot: 192.168.100.1 (Local WiFi ထဲမှာ ")
                        + tr("ရောက်နိုင်ရင်)\n\n")
                        + tr("Cloud / Remote Server နဲ့ အဝေးက ချိတ်တာက ")
                        + tr("သီးသန့် server / VPN ဆောက်မှ ရပါမယ်။ ")
                        + tr("ဒီ app မှာ အတု Remote မပြပါ။"))
                .setPositiveButton(tr("Local ချိတ်ဆက်ရန်"), (d, w) -> fetchRouterInfo())
                .setNeutralButton(tr("IP ရွေးမယ်"), (d, w) -> routerPresetDialog())
                .setNegativeButton(tr("မလုပ်တော့ပါ"), null).show();
    }

    private void routerPresetDialog() {
        final String[] ips = {"10.10.10.1", "192.168.88.1", "192.168.100.1"};
        final String[] labels = {
                tr("10.10.10.1 — ဆိုင် Hotspot router"),
                tr("192.168.88.1 — အဓိက LAN"),
                "192.168.100.1 — hAP Hotspot (Local)"};
        dlg().setTitle(tr("Router IP ရွေးပါ"))
                .setItems(labels, (d, which) -> {
                    ipField.setText(ips[which]);
                    saveRouterPrefs();
                    toast("Router IP: " + ips[which]);
                    if (savedRouterMeta != null)
                        savedRouterMeta.setText("Local IP: " + ips[which]);
                })
                .setNegativeButton(tr("မလုပ်တော့ပါ"), null).show();
    }

    private void accountDialog() {
        infoDialog(tr("အကောင့်အချက်အလက်"),
                "Mobile Master Voucher\nVersion " + appVersion() + "\n\n"
                + tr("ဒီ app က Local app ပါ — account ဖွင့်ရန် မလိုပါ၊ ")
                + tr("လစဉ်ကြေး / သက်တမ်းကုန်တာ မရှိပါ။\n\n")
                + "Router IP: " + ipField.getText().toString().trim() + "\n"
                + "Username: " + userField.getText().toString().trim() + "\n"
                + tr("ပလန်: ") + packages.size() + tr(" ခု\n")
                + tr("ဆိုင်: ") + shopName());
    }

    private void identityDialog() {
        EditText name = dialogField(tr("Router Identity ဥပမာ MobileMaster"),
                infoName == null ? "" : infoName.getText().toString());
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(6), dp(18), 0);
        box.addView(note(tr("Router နာမည် (Identity) ကို ကြည့်ရန် / ပြောင်းရန်။")));
        box.addView(name);
        dlg().setTitle("Router Identity")
                .setView(box)
                .setPositiveButton(tr("သိမ်းမယ်"), (d, w) -> {
                    String n = name.getText().toString().trim();
                    if (n.isEmpty()) { toast(tr("နာမည် ထည့်ပါ")); return; }
                    withClient(tr("Router Identity သိမ်းနေပါတယ်"), client -> {
                        client.command("/system/identity/set", "=name=" + n);
                        log("✅ Router Identity: " + n);
                        ui.post(() -> {
                            infoName.setText(n);
                            if (savedRouterName != null) savedRouterName.setText(n);
                        });
                    });
                })
                .setNeutralButton(tr("အခု နာမည်ကြည့်မယ်"), (d, w) -> fetchRouterInfo())
                .setNegativeButton(tr("မလုပ်တော့ပါ"), null).show();
    }

    private void salesDialog() {
        long[] sum;
        int used = 0, totalCodes;
        synchronized (allVouchers) {
            sum = VoucherLogic.salesSummary(
                    new ArrayList<>(allVouchers), printedCodes());
            totalCodes = allVouchers.size();
            for (Map<String, String> r : allVouchers) {
                int vst = voucherStatus(r);
                if (vst == VoucherLogic.IN_USE
                        || vst == VoucherLogic.ONLINE) used++;
            }
        }
        infoDialog(tr("ငွေစာရင်း"),
                tr("ရောင်းပြီး (print/ပို့ပြီး သို့မဟုတ် သုံးပြီး) ")
                + tr("ဘောက်ချာကိုပဲ တွက်ပါတယ်။ မရောင်းရသေးတဲ့ ")
                + tr("stock ကို မတွက်ပါ။\n\n")
                + tr("ဘောက်ချာ စုစုပေါင်း: ") + totalCodes + tr(" ခု\n")
                + tr("ရောင်းပြီး: ") + sum[0] + tr(" ခု\n")
                + tr("သုံးနေပြီး/သုံးပြီး: ") + used + tr(" ခု\n")
                + tr("ရောင်းရငွေ: ") + myNum(sum[1]) + tr(" ကျပ်\n\n")
                + tr("စာရင်း အသစ်ကြည့်ချင်ရင် ဘောက်ချာစာမျက်နှာမှာ ")
                + tr("\"ပြန်ကြည့်မယ်\" အရင် နှိပ်ပါ။"));
    }

    private void languageDialog() {
        dlg().setTitle(tr("ဘာသာစကား / Language"))
                .setMessage(tr("အခု ဘာသာစကား: ")
                        + (english ? "English" : tr("မြန်မာ"))
                        + tr("\n\nပြောင်းလိုက်ရင် App ပြန်ပွင့်ပါမယ်။ ")
                        + tr("Data မပျက်ပါ။\n")
                        + tr("Portal login page နဲ့ Print ဘောက်ချာကတော့ ")
                        + tr("မြန်မာလိုပဲ ဆက်ပေါ်ပါမယ်။"))
                .setPositiveButton(english ? tr("မြန်မာ") : "English",
                        (d, w) -> {
                            prefs().edit()
                                    .putString("language",
                                            english ? "my" : "en")
                                    .putInt("return_page", 4)
                                    .apply();
                            recreate();
                        })
                .setNegativeButton(tr("မပြောင်းတော့ပါ"), null).show();
    }

    private void routerSettingsDialog() {
        dlg().setTitle(tr("Router ဆက်တင်များ"))
                .setMessage("Router IP: " + ipField.getText().toString().trim()
                        + "\nUsername: " + userField.getText().toString().trim()
                        + tr("\n\nIP / Password ပြင်ချင်ရင် အောက်က ")
                        + tr("\"Router ချိတ်ရန်\" အပိုင်းမှာ ပြင်ပါ။"))
                .setPositiveButton(tr("IP ရွေးမယ်"), (d, w) -> routerPresetDialog())
                .setNeutralButton(tr("Auto ရှာမယ်"), (d, w) -> { routerConnectDialog(); discoverRouters(true); })
                .setNegativeButton(tr("ပိတ်မယ်"), null).show();
    }

    private void loadBalanceDialog() {
        withClient(tr("Load Balance ကြည့်နေပါတယ်"), client -> {
            List<Map<String, String>> rows = query(client, "/ip/route/print");
            int defaults = 0;
            StringBuilder sb = new StringBuilder();
            for (Map<String, String> r : rows) {
                if ("0.0.0.0/0".equals(r.getOrDefault("dst-address", ""))) {
                    defaults++;
                    sb.append("• gateway ").append(r.getOrDefault("gateway", "-"))
                            .append("  distance ")
                            .append(r.getOrDefault("distance", "-")).append("\n");
                }
            }
            String body = defaults <= 1
                    ? tr("အင်တာနက် လိုင်း ၁ လိုင်းပဲ တွေ့ပါတယ်။ Load Balance ")
                      + tr("လုပ်ဖို့ အင်တာနက် ၂ လိုင်း လိုပါတယ်။\n\n") + sb
                    : "Default route " + defaults + tr(" ခု တွေ့ပါတယ်:\n\n") + sb
                      + tr("\nLoad Balance အသေးစိတ် ပြင်တာက WinBox မှာ ")
                      + tr("လုပ်တာ အန္တရာယ် နည်းပါတယ်။");
            ui.post(() -> infoDialog("Load Balance", body));
        });
    }

    private void shareProtectionDialog() {
        dlg().setTitle("Hotspot Share Protection")
                .setMessage(tr("Code တခုကို ဖုန်းများများ မျှသုံးတာ ကာကွယ်ရန် ")
                        + tr("ပလန်တိုင်းမှာ အသုံးပြုသူ ၁ ယောက် + MAC Bind ")
                        + tr("သတ်မှတ်ပေးပါမယ်။ ဖုန်းက hotspot ပြန်လွှင့်တာကိုပါ ")
                        + tr("TTL rule နဲ့ ပိတ်ပါမယ်။\n\n")
                        + tr("⚠ PtP/far-end interface တွေကို ကျော်ပါမယ်။"))
                .setPositiveButton(tr("ကာကွယ်မှု ဖွင့်မယ်"), (d, w) ->
                        withClient(tr("Share Protection ဖွင့်နေပါတယ်"), client -> {
                            for (Pkg pkg : packages) {
                                pkg.sharedUsers = 1;
                                pkg.macBind = true;
                                ensureProfile(client, pkg);
                            }
                            ensureValiditySystem(client);
                            ui.post(() -> { savePackages(); renderPlans(); });
                            warnHotspotBypasses(client);
                            blockVpnProtocols(client, true);
                            blockTether(client, true);
                            log(tr("✅ Hotspot Share + VPN bypass Protection ဖွင့်ပြီးပါပြီ"));
                        }))
                .setNeutralButton(tr("Tether ပိတ်တာ ဖြုတ်မယ်"), (d, w) ->
                        withClient(tr("TTL rule ဖြုတ်နေပါတယ်"),
                                client -> blockTether(client, false)))
                .setNegativeButton(tr("မလုပ်တော့ပါ"), null).show();
    }

    /** TTL=1 toward every HotSpot server interface, including bridge.
     *  The old implementation skipped bridge interfaces, which made the
     *  common hAP ax3 bridge hotspot completely ineffective. */
    private void blockTether(MikroTikClient client, boolean on) throws Exception {
        String comment = "MMV-NoTether";
        for (Map<String, String> r : client.command(
                "/ip/firewall/mangle/print", "?comment=" + comment).rows)
            client.command("/ip/firewall/mangle/remove", "=.id=" + r.get(".id"));
        if (!on) { toast(tr("Tether ပိတ်တာ ဖြုတ်ပြီးပါပြီ")); return; }
        java.util.Set<String> bridgePorts = new java.util.HashSet<>();
        try {
            for (Map<String, String> r : query(client,
                    "/interface/bridge/port/print"))
                bridgePorts.add(r.getOrDefault("interface", ""));
        } catch (Exception ignored) { }
        int added = 0; StringBuilder skipped = new StringBuilder();
        for (Map<String, String> h : client.command("/ip/hotspot/print").rows) {
            String iface = h.getOrDefault("interface", "");
            if (iface.isEmpty()) {
                if (skipped.length() > 0) skipped.append(", ");
                skipped.append(iface);
                continue;
            }
            client.command("/ip/firewall/mangle/add", "=chain=postrouting",
                    "=out-interface=" + iface,
                    "=action=change-ttl", "=new-ttl=set:1",
                    "=passthrough=yes", "=comment=" + comment);
            added++;
        }
        boolean fast = false;
        for (Map<String, String> r : client.command("/ip/firewall/filter/print",
                "?action=fasttrack-connection").rows)
            if (!"yes".equals(r.getOrDefault("disabled", "no"))) fast = true;
        final String fSkip = skipped.toString();
        final int fAdded = added; final boolean fFast = fast;
        ui.post(() -> infoDialog(tr("Tether ပိတ်ခြင်း"),
                (fAdded == 0 ? tr("⚠ လုံခြုံတဲ့ local hotspot interface ")
                        + tr("မတွေ့လို့ TTL rule မထည့်ပါ။")
                        : "✓ Interface " + fAdded + tr(" ခုမှာ TTL rule ထည့်ပြီး။"))
                + (fSkip.isEmpty() ? "" : tr("\nကျော်လိုက်တာ (PtP/bridge): ")
                        + fSkip)
                + (fFast ? tr("\n⚠ FastTrack ဖွင့်ထားလို့ Tether ပိတ်တာ ")
                        + tr("မထိရောက်နိုင်ပါ။") : "")));
    }

    /**
     * Count bypassed HotSpot IP bindings and warn only — never delete
     * them automatically. The owner's phone (management), AirMetro
     * CPEs and APs are bypassed on purpose; deleting them here would
     * lock the app out of the router and break the point-to-point
     * link. Removing a bypass stays a deliberate per-device action
     * (Customer tab / WinBox) after checking what the device is.
     */
    private void warnHotspotBypasses(MikroTikClient client) throws Exception {
        int bypassed = 0;
        for (Map<String, String> r : query(client,
                "/ip/hotspot/ip-binding/print")) {
            if ("bypassed".equalsIgnoreCase(r.getOrDefault("type", ""))
                    && !"yes".equalsIgnoreCase(
                            r.getOrDefault("disabled", "no")))
                bypassed++;
        }
        if (bypassed > 0) log(tr("⚠ Voucher မလိုဘဲ ဝင်ခွင့်ပြုထားတဲ့ device ")
                + bypassed
                + tr(" ခု ရှိပါတယ် — ကိုယ့်ဖုန်း/AP တွေ ပါနိုင်လို့ "
                        + "အလိုအလျောက် မဖျက်ပါ။ မလိုတာကို Customer "
                        + "tab ကနေ တစ်ခုချင်း စစ်ပြီး ဖျက်ပါ။"));
    }

    /** Find IPv4 networks attached to HotSpot server interfaces. */
    private List<String> hotspotNetworks(MikroTikClient client) throws Exception {
        java.util.Set<String> interfaces = new java.util.HashSet<>();
        for (Map<String, String> h : query(client, "/ip/hotspot/print")) {
            String iface = h.getOrDefault("interface", "").trim();
            if (!iface.isEmpty()) interfaces.add(iface);
        }
        List<String> out = new ArrayList<>();
        for (Map<String, String> a : query(client, "/ip/address/print")) {
            String iface = a.getOrDefault("interface",
                    a.getOrDefault("actual-interface", ""));
            String address = a.getOrDefault("address", "");
            int slash = address.indexOf('/');
            String network = a.getOrDefault("network", "");
            if (interfaces.contains(iface) && slash > 0 && !network.isEmpty())
                out.add(network + address.substring(slash));
        }
        return out;
    }

    /** Block common VPN transports from HotSpot networks so tunnels cannot
     * escape per-user HotSpot accounting. HTTPS is intentionally not blocked. */
    private void blockVpnProtocols(MikroTikClient client, boolean on) throws Exception {
        String[] comments = {"MMV-BlockVPN-TCP", "MMV-BlockVPN-UDP",
                "MMV-BlockVPN-GRE", "MMV-BlockVPN-ESP", "MMV-BlockVPN-AH"};
        for (String comment : comments) {
            for (Map<String, String> r : query(client,
                    "/ip/firewall/filter/print", "?comment=" + comment))
                client.command("/ip/firewall/filter/remove", "=.id=" + r.get(".id"));
        }
        if (!on) return;
        List<String> networks = hotspotNetworks(client);
        for (String net : networks) {
            addHotspotDrop(client, net, "tcp", "1723", "MMV-BlockVPN-TCP");
            addHotspotDrop(client, net, "udp", "1701,500,4500,1194,51820",
                    "MMV-BlockVPN-UDP");
            addHotspotDrop(client, net, "gre", "", "MMV-BlockVPN-GRE");
            addHotspotDrop(client, net, "esp", "", "MMV-BlockVPN-ESP");
            addHotspotDrop(client, net, "ah", "", "MMV-BlockVPN-AH");
        }
        if (networks.isEmpty())
            log(tr("⚠ HotSpot network မတွေ့လို့ VPN rule မထည့်နိုင်ပါ"));
        else
            log(tr("✓ HotSpot VPN tunnel ports/protocols ပိတ်ပြီးပါပြီ (HTTPS မပိတ်ပါ)"));
    }

    private void addHotspotDrop(MikroTikClient client, String network,
                                String protocol, String ports,
                                String comment) throws Exception {
        List<String> args = new ArrayList<>(java.util.Arrays.asList(
                "/ip/firewall/filter/add", "=chain=forward",
                "=src-address=" + network, "=protocol=" + protocol,
                "=action=drop", "=comment=" + comment));
        if (!ports.isEmpty()) args.add("=dst-port=" + ports);
        for (Map<String, String> r : client.command(
                "/ip/firewall/filter/print").rows) {
            if (!"yes".equals(r.getOrDefault("dynamic", "no"))) {
                args.add("=place-before=" + r.get(".id"));
                break;
            }
        }
        client.command(args.toArray(new String[0]));
    }

    // ----------------------------------------------------- settings menu

    /** Small group header above a settings card (v4.0 grouping). */
    private TextView groupHeader(String title) {
        TextView t = text(title, 12, BLUE, true);
        t.setPadding(dp(2), dp(16), 0, dp(6));
        t.setLetterSpacing(0.05f);
        return t;
    }

    private void menuRow(LinearLayout parent, String iconText, int color,
            String title, View.OnClickListener action) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(8), 0, dp(8));
        r.setMinimumHeight(dp(56));
        r.setClickable(true);
        // Crash guard: no Settings tap may exit the app (v3.5).
        r.setOnClickListener(v -> {
            try {
                action.onClick(v);
            } catch (Throwable e) {
                settingsError(title, e);
            }
        });
        boolean danger = title.equals("Shutdown");
        TextView icon = text(iconText, 15, danger ? RED : BLUE, true);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(surface(danger ? tint(RED, 26) : SKY, 11, 0));
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(38)));
        r.addView(icon);
        TextView t = text(title, 14,
                title.equals("Shutdown") ? RED : TEXT, false);
        t.setPadding(dp(12), 0, 0, 0);
        t.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(t);
        r.addView(text("›", 16, MUTED, false));
        parent.addView(r);
        View divider = new View(this);
        divider.setBackgroundColor(LINE);
        divider.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        parent.addView(divider);
    }

    private void infoDialog(String title, String body) {
        if (isFinishing() || isDestroyed()) return;
        ScrollView sv = new ScrollView(this);
        TextView tv = text(body, 14, TEXT, false);
        tv.setPadding(dp(18), dp(10), dp(18), dp(10));
        sv.addView(tv);
        dlg().setTitle(title).setView(sv)
                .setPositiveButton(tr("ပိတ်မယ်"), null).show();
    }

    private EditText dialogField(String hint, String value) {
        EditText e = field(value, InputType.TYPE_CLASS_TEXT);
        e.setHint(tr(hint));
        return e;
    }

    private String shopName() {
        return prefs().getString("shop_name", "Mobile Master");
    }

    private String wifiName() {
        return prefs().getString("wifi_name", WIFI_SSID);
    }

    private void bypassDialog() {
        EditText mac = dialogField(tr("MAC address ဥပမာ AA:BB:CC:DD:EE:FF"), "");
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(6), dp(18), 0);
        box.addView(note(tr("ဒီ MAC ရှိတဲ့ device က voucher မလိုဘဲ internet သုံးလို့ရပါမယ်။ ")
                + tr("ကိုယ့်ဖုန်း / ဆိုင်သုံး device အတွက်ပဲ သုံးပါ။")));
        box.addView(mac);
        dlg().setTitle("Bypass Protection")
                .setView(box)
                .setPositiveButton(tr("Bypass ထည့်မယ်"), (d, w) -> {
                    String m = mac.getText().toString().trim().toUpperCase(Locale.US);
                    if (!m.matches("([0-9A-F]{2}:){5}[0-9A-F]{2}")) {
                        toast(tr("MAC address မှန်အောင် ထည့်ပါ"));
                        return;
                    }
                    withClient(tr("Bypass ထည့်နေပါတယ်"), client -> {
                        List<Map<String, String>> servers =
                                query(client, "/ip/hotspot/print");
                        if (servers.size() == 1) {
                            client.command(VoucherLogic.bindingAddArgs(
                                    m, "bypassed",
                                    servers.get(0).getOrDefault("name", "")));
                            log(tr("✅ Bypass ထည့်ပြီးပါပြီ: ") + m);
                        } else {
                            String[] names = new String[servers.size()];
                            for (int i = 0; i < servers.size(); i++)
                                names[i] = servers.get(i)
                                        .getOrDefault("name", "");
                            ui.post(() -> dlg().setTitle(tr("Hotspot ရွေးပါ"))
                                    .setMessage(tr("Bypass ကို hotspot ")
                                            + tr("တခုတည်းမှာပဲ ထည့်ပါမယ်။"))
                                    .setItems(names, (d2, which) ->
                                            withClient(tr("Bypass ထည့်နေပါတယ်"),
                                                    c2 -> {
                                                c2.command(VoucherLogic
                                                        .bindingAddArgs(m,
                                                        "bypassed",
                                                        names[which]));
                                                log(tr("✅ Bypass ထည့်ပြီးပါပြီ: ")
                                                        + m);
                                            }))
                                    .setNegativeButton(tr("မလုပ်တော့ပါ"), null)
                                    .show());
                        }
                    });
                })
                .setNeutralButton(tr("စာရင်းကြည့်မယ်"), (d, w) ->
                        withClient(tr("Bypass စာရင်း ကြည့်နေပါတယ်"), client -> {
                            List<Map<String, String>> rows =
                                    query(client, "/ip/hotspot/ip-binding/print");
                            StringBuilder sb = new StringBuilder();
                            if (rows.isEmpty()) sb.append(tr("Bypass device မရှိသေးပါ။"));
                            for (Map<String, String> r : rows) {
                                sb.append("• ").append(r.getOrDefault("mac-address", "-"))
                                        .append("  ").append(r.getOrDefault("type", ""))
                                        .append("  ").append(r.getOrDefault("comment", ""))
                                        .append("\n");
                            }
                            ui.post(() -> infoDialog("Bypass Protection", sb.toString()));
                        }))
                .setNegativeButton(tr("မလုပ်တော့ပါ"), null).show();
    }

    private void clientIsolationDialog() {
        dlg().setTitle("Client Isolation")
                .setMessage(tr("ဖွင့်ထားရင် customer ဖုန်းအချင်းချင်း ချိတ်ဆက်လို့ မရတော့ပါဘူး။ ")
                        + tr("လုံခြုံရေးအတွက် ဖွင့်ထားသင့်ပါတယ်။"))
                .setPositiveButton(tr("ဖွင့်မယ်"), (d, w) -> setClientIsolation(true))
                .setNegativeButton(tr("ပိတ်မယ်"), (d, w) -> setClientIsolation(false))
                .setNeutralButton(tr("မလုပ်တော့ပါ"), null).show();
    }

    private void setClientIsolation(boolean on) {
        withClient("Client Isolation " + (on ? tr("ဖွင့်") : tr("ပိတ်")) + tr("နေပါတယ်"), client -> {
            int done = 0, skipped = 0;
            SharedPreferences sp = prefs();
            try {
                for (Map<String, String> r : query(client, "/interface/wireless/print")) {
                    String mode = r.getOrDefault("mode", "");
                    if (!mode.contains("ap")) { skipped++; continue; }
                    String key = "iso_orig_" + r.getOrDefault("name", "");
                    if (on && !sp.contains(key))
                        sp.edit().putString(key,
                                r.getOrDefault("default-forwarding", "yes")).apply();
                    String val = on ? "no" : sp.getString(key, "yes");
                    client.command("/interface/wireless/set",
                            "=.id=" + r.get(".id"),
                            "=default-forwarding=" + val);
                    done++;
                }
            } catch (Exception ignored) { }
            try {
                for (Map<String, String> r : query(client, "/interface/wifi/print")) {
                    String mode = r.getOrDefault("configuration.mode",
                            r.getOrDefault("mode", ""));
                    if (!mode.isEmpty() && !mode.contains("ap")) {
                        skipped++; continue;
                    }
                    String dpName = r.getOrDefault("datapath", "");
                    if (!dpName.isEmpty()) {
                        List<Map<String, String>> dps = query(client,
                                "/interface/wifi/datapath/print", "?name=" + dpName);
                        if (!dps.isEmpty()) {
                            String key = "iso_orig_dp_" + dpName;
                            if (on && !sp.contains(key))
                                sp.edit().putString(key, dps.get(0)
                                        .getOrDefault("client-isolation", "no")).apply();
                            String val = on ? "yes" : sp.getString(key, "no");
                            client.command("/interface/wifi/datapath/set",
                                    "=.id=" + dps.get(0).get(".id"),
                                    "=client-isolation=" + val);
                            done++;
                        }
                    }
                }
            } catch (Exception ignored) { }
            if (done == 0) throw new Exception(
                    tr("AP-mode wireless interface မတွေ့လို့ Client Isolation ")
                    + tr("မပြောင်းပါ (PtP/station ကို မထိပါ)။"));
            final int fDone = done, fSkip = skipped;
            ui.post(() -> infoDialog("Client Isolation",
                    "✓ AP interface " + fDone + tr(" ခု ")
                    + (on ? tr("ဖွင့်ပြီး") : tr("မူရင်းအတိုင်း ပြန်ထားပြီး"))
                    + (fSkip > 0 ? tr("\nကျော်လိုက်တာ (PtP/station): ")
                            + fSkip + tr(" ခု") : "")));
        });
    }

    private void remoteAccessDialog() {
        withClient(tr("Remote Access ကြည့်နေပါတယ်"), client -> {
            List<Map<String, String>> rows = query(client, "/ip/service/print");
            StringBuilder sb = new StringBuilder();
            for (Map<String, String> r : rows) {
                sb.append("• ").append(r.getOrDefault("name", "-"))
                        .append("  port ").append(r.getOrDefault("port", "-"))
                        .append("  ").append("yes".equals(r.getOrDefault("disabled", "no"))
                                ? tr("ပိတ်ထားသည်") : tr("ဖွင့်ထားသည်"))
                        .append("\n");
            }
            sb.append(tr("\n⚠ API / WinBox port ကို internet ဘက် မဖွင့်ပါနဲ့။ ")
                    + tr("ဆိုင်ထဲကနေပဲ သုံးတာ အလုံခြုံဆုံးပါ။"));
            ui.post(() -> infoDialog("Remote Access", sb.toString()));
        });
    }

    private void cloudDialog() {
        withClient(tr("Cloud ကြည့်နေပါတယ်"), client -> {
            MikroTikClient.Reply r = client.command("/ip/cloud/print");
            String body = tr("Cloud အချက်အလက် မရပါ။");
            if (!r.rows.isEmpty()) {
                Map<String, String> m = r.rows.get(0);
                body = "DDNS: " + m.getOrDefault("ddns-enabled", "-")
                        + tr("\nDNS နာမည်: ") + m.getOrDefault("dns-name", "-")
                        + "\nPublic IP: " + m.getOrDefault("public-address", "-")
                        + tr("\nအခြေအနေ: ") + m.getOrDefault("status", "-");
            }
            final String fBody = body;
            ui.post(() -> dlg().setTitle("Cloud Setup")
                    .setMessage(fBody)
                    .setPositiveButton(tr("DDNS ဖွင့်မယ်"), (d, w) ->
                            withClient(tr("DDNS ဖွင့်နေပါတယ်"), c -> {
                                // ddns-enabled is yes/no on 6.49
                                // ("ipv4" is valid in no version).
                                c.command("/ip/cloud/set", "=ddns-enabled=yes");
                                log(tr("✅ Cloud DDNS ဖွင့်ပြီးပါပြီ"));
                            }))
                    .setNegativeButton(tr("ပိတ်မယ်"), null).show());
        });
    }

    private void printSettingsDialog() {
        EditText shop = dialogField(tr("ဆိုင်နာမည်"), shopName());
        EditText wifi = dialogField(tr("WiFi နာမည်"), wifiName());
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(6), dp(18), 0);
        box.addView(label(tr("ဆိုင်နာမည်")));
        box.addView(shop);
        box.addView(label(tr("WiFi နာမည်")));
        box.addView(wifi);
        box.addView(label(tr("Printer စက္ကူ အရွယ်အစား")));
        LinearLayout paperRow = new LinearLayout(this);
        paperRow.setOrientation(LinearLayout.HORIZONTAL);
        int paperNow = printerPaperMm();
        Button pp58 = paperNow == 58 ? bigButton("58mm ✓", TEAL)
                : outlineButton("58mm", BLUE);
        Button pp80 = paperNow == 80 ? bigButton("80mm ✓", TEAL)
                : outlineButton("80mm", BLUE);
        pp58.setLayoutParams(new LinearLayout.LayoutParams(0, dp(50), 1f));
        pp80.setLayoutParams(new LinearLayout.LayoutParams(0, dp(50), 1f));
        pp58.setOnClickListener(v -> {
            prefs().edit().putInt("printer_paper_mm", 58).apply();
            toast(tr("58mm ရွေးပြီးပါပြီ"));
        });
        pp80.setOnClickListener(v -> {
            prefs().edit().putInt("printer_paper_mm", 80).apply();
            toast(tr("80mm ရွေးပြီးပါပြီ"));
        });
        paperRow.addView(pp58);
        View pgap = new View(this);
        pgap.setLayoutParams(new LinearLayout.LayoutParams(dp(10), dp(1)));
        paperRow.addView(pgap);
        paperRow.addView(pp80);
        box.addView(paperRow);
        box.addView(label(tr("ဘောက်ချာ ဒီဇိုင်း")));
        Button designBtn = outlineButton(
                "🎨 " + EscPosLogic.designName(selectedDesign())
                        + tr(" — ဒီဇိုင်း ရွေးမယ်"), TEAL);
        designBtn.setOnClickListener(v -> {
            prefs().edit()
                    .putString("shop_name", shop.getText().toString().trim())
                    .putString("wifi_name", wifi.getText().toString().trim())
                    .apply();
            designDialog();
        });
        box.addView(designBtn);
        dlg().setTitle(tr("ထုတ်မည့် ဆက်တင်များ"))
                .setView(box)
                .setPositiveButton(tr("သိမ်းမယ်"), (d, w) -> {
                    prefs().edit()
                            .putString("shop_name", shop.getText().toString().trim())
                            .putString("wifi_name", wifi.getText().toString().trim())
                            .apply();
                    toast(tr("သိမ်းပြီးပါပြီ"));
                })
                .setNegativeButton(tr("မလုပ်တော့ပါ"), null).show();
    }

    private static String htmlEscape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;");
    }

    // ------------------------------------------------- Bluetooth printer
    // v3.8: real ESC/POS printing for 58mm (default) / 80mm Bluetooth
    // thermal printers. Before this, printVouchers() only used Android
    // PrintManager, so a typical 58mm Bluetooth printer never appeared.

    private static final int REQ_BLUETOOTH = 77;
    private static final UUID SPP_UUID = UUID.fromString(
            "00001101-0000-1000-8000-00805F9B34FB");
    private Runnable pendingPrinterAction = null;
    private boolean pendingPrintAfterChooser = false;
    private AlertDialog printerDialogHolder = null;
    private volatile BluetoothSocket activePrinterSocket = null;
    private volatile boolean printerCancelled = false;

    private int printerPaperMm() {
        return EscPosLogic.clampPaper(prefs().getInt("printer_paper_mm", 58));
    }

    private String savedPrinterMac() {
        String mac = prefs().getString("printer_mac", "");
        return mac == null ? "" : mac.trim();
    }

    private String savedPrinterName() {
        String name = prefs().getString("printer_name", "");
        return name == null ? "" : name.trim();
    }

    private boolean bluetoothPermissionGranted() {
        if (Build.VERSION.SDK_INT < 31) return true;
        return checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Run action now if Bluetooth permission is granted, else request it
     *  and run the action from onRequestPermissionsResult. */
    private void withBluetoothPermission(Runnable action) {
        if (bluetoothPermissionGranted()) { action.run(); return; }
        pendingPrinterAction = action;
        try {
            requestPermissions(
                    new String[]{Manifest.permission.BLUETOOTH_CONNECT},
                    REQ_BLUETOOTH);
        } catch (Exception e) {
            pendingPrinterAction = null;
            infoDialog(tr("Printer ခွင့်ပြုချက် လိုပါတယ်"),
                    tr("Bluetooth ခွင့်ပြုချက် တောင်းလို့ မရပါ။\n\n")
                    + tr("ဖုန်း Settings > Apps > Mobile Master Voucher > ")
                    + tr("Permissions မှာ Nearby devices ကို ခွင့်ပြုပေးပါ။"));
        }
    }

    private BluetoothAdapter bluetoothAdapter() {
        try {
            BluetoothManager bm = (BluetoothManager)
                    getSystemService(Context.BLUETOOTH_SERVICE);
            if (bm != null) return bm.getAdapter();
        } catch (Exception ignored) { }
        try { return BluetoothAdapter.getDefaultAdapter(); }
        catch (Exception ignored) { return null; }
    }

    private String deviceNameSafe(BluetoothDevice d) {
        try {
            String n = d.getName();
            if (n != null && !n.trim().isEmpty()) return n.trim();
        } catch (SecurityException ignored) { }
        return "Bluetooth Printer";
    }

    /** Clean Burmese printer chooser (Settings > Printer ချိတ်ဆက်ရန်). */
    private void printerDialog() {
        withBluetoothPermission(this::showPrinterDialog);
    }

    private void showPrinterDialog() {
        if (printerDialogHolder != null && printerDialogHolder.isShowing())
            printerDialogHolder.dismiss();
        BluetoothAdapter adapter = bluetoothAdapter();
        if (adapter == null) {
            infoDialog(tr("Printer ချိတ်ဆက်ရန်"),
                    tr("ဒီဖုန်းမှာ Bluetooth မပါပါ။\n\n")
                    + tr("Android Print နဲ့ပဲ ထုတ်လို့ရပါမယ်။"));
            return;
        }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(6), dp(18), dp(4));
        ScrollView sv = new ScrollView(this);
        sv.addView(box);

        String savedMac = savedPrinterMac();
        String savedName = savedPrinterName();
        box.addView(text(savedMac.isEmpty()
                ? tr("ရွေးထားတဲ့ Printer: မရှိသေးပါ")
                : tr("ရွေးထားတဲ့ Printer: ")
                        + (savedName.isEmpty() ? savedMac : savedName),
                16, NAVY, true));
        box.addView(spacer(4));

        // Paper size 58mm (default) / 80mm, persisted.
        box.addView(label(tr("စက္ကူ အရွယ်အစား")));
        LinearLayout paperRow = new LinearLayout(this);
        paperRow.setOrientation(LinearLayout.HORIZONTAL);
        final int paper = printerPaperMm();
        Button p58 = paper == 58
                ? bigButton("58mm ✓", TEAL) : outlineButton("58mm", BLUE);
        Button p80 = paper == 80
                ? bigButton("80mm ✓", TEAL) : outlineButton("80mm", BLUE);
        p58.setLayoutParams(new LinearLayout.LayoutParams(
                0, dp(50), 1f));
        p80.setLayoutParams(new LinearLayout.LayoutParams(
                0, dp(50), 1f));
        p58.setOnClickListener(v -> {
            prefs().edit().putInt("printer_paper_mm", 58).apply();
            toast(tr("58mm ရွေးပြီးပါပြီ"));
            showPrinterDialog();
        });
        p80.setOnClickListener(v -> {
            prefs().edit().putInt("printer_paper_mm", 80).apply();
            toast(tr("80mm ရွေးပြီးပါပြီ"));
            showPrinterDialog();
        });
        paperRow.addView(p58);
        View gap = new View(this);
        gap.setLayoutParams(new LinearLayout.LayoutParams(dp(10), dp(1)));
        paperRow.addView(gap);
        paperRow.addView(p80);
        box.addView(paperRow);
        box.addView(spacer(6));
        Button designBtn2 = outlineButton(
                tr("🎨 ဘောက်ချာ ဒီဇိုင်း: ")
                        + EscPosLogic.designName(selectedDesign()), TEAL);
        designBtn2.setOnClickListener(v -> designDialog());
        box.addView(designBtn2);
        box.addView(spacer(6));

        boolean btOn = false;
        try { btOn = adapter.isEnabled(); } catch (Exception ignored) { }
        if (!btOn) {
            box.addView(note(tr("⚠ Bluetooth ပိတ်ထားပါတယ်။ ")
                    + tr("Printer power ဖွင့်ပြီး ဖုန်း Bluetooth ဖွင့်ပါ။")));
            box.addView(spacer(6));
            Button openBt = bigButton(tr("Bluetooth Settings ဖွင့်မယ်"), BLUE);
            openBt.setOnClickListener(v -> {
                try {
                    startActivity(new Intent(
                            Settings.ACTION_BLUETOOTH_SETTINGS));
                } catch (Exception e) {
                    toast(tr("Bluetooth Settings ဖွင့်လို့ မရပါ"));
                }
            });
            box.addView(openBt);
        } else {
            box.addView(label(tr("Pair လုပ်ထားတဲ့ Printer ရွေးပါ")));
            List<BluetoothDevice> bonded = new ArrayList<>();
            try {
                Set<BluetoothDevice> set = adapter.getBondedDevices();
                if (set != null) bonded.addAll(set);
            } catch (SecurityException e) {
                box.addView(note(tr("Bluetooth ခွင့်ပြုချက် မရသေးပါ။")));
            }
            if (bonded.isEmpty()) {
                box.addView(note(tr("Pair လုပ်ထားတာ မတွေ့ပါ။\n")
                        + tr("၁။ Printer power ဖွင့်ပါ၊ စက္ကူ ထည့်ပါ။\n")
                        + tr("၂။ ဖုန်း Settings > Bluetooth မှာ printer ကို ")
                        + tr("အရင် pair လုပ်ပါ။\n")
                        + tr("၃။ ပြီးရင် ဒီနေရာ ပြန်လာပြီး ရွေးပါ။")));
                box.addView(spacer(6));
                Button openBt = bigButton(tr("Bluetooth Settings ဖွင့်မယ်"), BLUE);
                openBt.setOnClickListener(v -> {
                    try {
                        startActivity(new Intent(
                                Settings.ACTION_BLUETOOTH_SETTINGS));
                    } catch (Exception e) {
                        toast(tr("Bluetooth Settings ဖွင့်လို့ မရပါ"));
                    }
                });
                box.addView(openBt);
            } else {
                for (BluetoothDevice d : bonded) {
                    final String mac = d.getAddress();
                    final String name = deviceNameSafe(d);
                    boolean selected = mac != null
                            && mac.equalsIgnoreCase(savedMac);
                    Button row = selected
                            ? bigButton("✓ " + name + "\n" + mac, TEAL)
                            : outlineButton(name + "\n" + mac, BLUE);
                    row.setLayoutParams(new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, dp(62)));
                    row.setOnClickListener(v -> {
                        prefs().edit()
                                .putString("printer_mac", mac)
                                .putString("printer_name", name)
                                .apply();
                        toast(tr("Printer ရွေးပြီးပါပြီ: ") + name);
                        showPrinterDialog();
                    });
                    box.addView(row);
                    box.addView(spacer(4));
                }
            }
        }

        box.addView(spacer(4));
        if (pendingPrintAfterChooser && !savedPrinterMac().isEmpty()) {
            Button printNow = bigButton(tr("ရွေးထားတဲ့ Printer နဲ့ Print ထုတ်မယ်"),
                    TEAL);
            printNow.setOnClickListener(v -> {
                pendingPrintAfterChooser = false;
                printVouchersBluetooth();
            });
            box.addView(printNow);
            box.addView(spacer(6));
        }
        Button testBtn = bigButton(tr("Test Print ထုတ်မယ်"), BLUE);
        testBtn.setOnClickListener(v -> printTestReceipt());
        box.addView(testBtn);
        box.addView(spacer(6));
        Button androidBtn = outlineButton(tr("Android Print နဲ့ ထုတ်မယ်"), SLATE);
        androidBtn.setOnClickListener(v -> {
            pendingPrintAfterChooser = false;
            printVouchersAndroid();
        });
        box.addView(androidBtn);
        box.addView(spacer(4));
        box.addView(note(tr("58mm printer ဆိုရင် 58mm ရွေးထားပါ။ ")
                + tr("Test Print အရင် ထုတ်ကြည့်ပါ။")));

        printerDialogHolder = dlg().setTitle(tr("Printer ချိတ်ဆက်ရန်"))
                .setView(sv)
                .setPositiveButton(tr("ပိတ်မယ်"), (d, w) ->
                        pendingPrintAfterChooser = false)
                .show();
        printerDialogHolder.setOnDismissListener(d -> {
            pendingPrintAfterChooser = false;
            printerDialogHolder = null;
        });
    }

    /** v3.9: never silently fill with random unused vouchers.
     *  The Voucher-page Print button confirms the count first. */
    private boolean ensurePrintableCodes() {
        synchronized (allVouchers) {
            if (!allVouchers.isEmpty()) {
                java.util.Set<String> alive = new java.util.HashSet<>();
                for (Map<String, String> r : allVouchers)
                    alive.add(r.getOrDefault("name", ""));
                lastCodes.removeIf(c -> !alive.contains(c));
                lastCreated.removeIf(pair -> !alive.contains(pair[0]));
            }
        }
        return !lastCodes.isEmpty();
    }

    private int selectedDesign() {
        return EscPosLogic.clampDesign(
                prefs().getInt("voucher_design", 0));
    }

    /** Print button on the Voucher page: selected -> last created ->
     *  confirm unused count -> guidance. Never prints silently. */
    private void printFromVoucherPage() {
        if (!selectedCodes.isEmpty()) { printSelected(); return; }
        if (!lastCodes.isEmpty()) { printVouchers(); return; }
        final List<String> unused = new ArrayList<>();
        synchronized (allVouchers) {
            for (Map<String, String> r : allVouchers) {
                if (voucherStatus(r) == 0) {
                    String name = r.getOrDefault("name", "");
                    if (!name.isEmpty()) unused.add(name);
                }
                if (unused.size() >= 20) break;
            }
        }
        if (unused.isEmpty()) {
            dlg().setTitle("🖨 Print")
                    .setMessage(tr("Print ထုတ်စရာ ဘောက်ချာ မရှိသေးပါ။\n\n")
                            + tr("အရင် ဘောက်ချာ ထုတ်ပါ၊ ဒါမှမဟုတ် ")
                            + tr("စာရင်းထဲက ရွေးပြီး Print နှိပ်ပါ။"))
                    .setPositiveButton(tr("+ ထုတ်မယ်"),
                            (d, w) -> openCreateVouchers())
                    .setNeutralButton(tr("Printer ရွေးမယ်"),
                            (d, w) -> printerDialog())
                    .setNegativeButton(tr("ပိတ်မယ်"), null)
                    .show();
            return;
        }
        dlg().setTitle(tr("🖨 Print ထုတ်မလား?"))
                .setMessage(tr("မသုံးရသေး ဘောက်ချာ ") + unused.size()
                        + tr(" ခု print ထုတ်ပါမယ်။\n")
                        + tr("ဒီဇိုင်း: ")
                        + EscPosLogic.designName(selectedDesign())
                        + " • " + printerPaperMm() + "mm")
                .setPositiveButton(tr("Print ထုတ်မယ်"), (d, w) -> {
                    lastCodes = new ArrayList<>(unused);
                    lastCreated.clear();
                    lastCreatedPkg = null;
                    printVouchers();
                })
                .setNeutralButton(tr("🎨 ဒီဇိုင်း"), (d, w) -> designDialog())
                .setNegativeButton(tr("မထုတ်တော့ပါ"), null)
                .show();
    }

    /** Sample preview bitmap for one design (ABC123). */
    private Bitmap designPreviewBitmap(int design) {
        String plan = packages.isEmpty()
                ? "1day • 3,000 Ks • 5GB" : planSummary(packages.get(0));
        List<String[]> lines = EscPosLogic.receiptLines(design,
                shopName() + " WiFi", plan, "ABC123", null, wifiName());
        return receiptBitmap(lines.toArray(new String[0][]), design);
    }

    /** v3.9 design picker: 4 designs with previews, tap to select. */
    private void designDialog() {
        final int selected = selectedDesign();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(10), dp(18), dp(6));
        box.addView(note(tr("ကြိုက်တဲ့ ဒီဇိုင်းကို နှိပ်ပြီး ရွေးပါ။ ")
                + printerPaperMm() + tr("mm စက္ကူမှာ ဒီပုံစံအတိုင်း ")
                + tr("ထွက်ပါမယ်။")));
        box.addView(spacer(8));
        final AlertDialog[] holder = new AlertDialog[1];
        for (int i = 0; i < EscPosLogic.DESIGN_NAMES.length; i++) {
            final int idx = i;
            LinearLayout cardLayout = new LinearLayout(this);
            cardLayout.setOrientation(LinearLayout.VERTICAL);
            cardLayout.setGravity(Gravity.CENTER_HORIZONTAL);
            cardLayout.setPadding(dp(12), dp(10), dp(12), dp(10));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(CARD);
            bg.setCornerRadius(dp(16));
            bg.setStroke(dp(i == selected ? 3 : 1),
                    i == selected ? TEAL : LINE);
            cardLayout.setBackground(bg);
            cardLayout.setElevation(dp(2));
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            cardLp.setMargins(0, 0, 0, dp(10));
            cardLayout.setLayoutParams(cardLp);
            cardLayout.addView(text((i + 1) + ". "
                    + EscPosLogic.DESIGN_NAMES[i]
                    + (i == selected ? tr("  ✓ ရွေးထားတယ်") : ""),
                    17, NAVY, true));
            TextView sub = text(EscPosLogic.DESIGN_DESCS[i], 12, MUTED, false);
            sub.setPadding(0, dp(2), 0, dp(8));
            cardLayout.addView(sub);
            ImageView preview = new ImageView(this);
            preview.setImageBitmap(designPreviewBitmap(idx));
            preview.setAdjustViewBounds(true);
            preview.setBackgroundColor(Color.WHITE);
            preview.setLayoutParams(new LinearLayout.LayoutParams(
                    dp(180), ViewGroup.LayoutParams.WRAP_CONTENT));
            cardLayout.addView(preview);
            cardLayout.setOnClickListener(v -> {
                prefs().edit().putInt("voucher_design", idx).apply();
                toast(tr("ဒီဇိုင်း ရွေးပြီးပါပြီ: ")
                        + EscPosLogic.designName(idx));
                if (holder[0] != null) holder[0].dismiss();
                designDialog();
            });
            box.addView(cardLayout);
        }
        Button testBtn = bigButton(tr("🖨 Test Print ထုတ်မယ်"), BLUE);
        testBtn.setOnClickListener(v -> {
            if (holder[0] != null) holder[0].dismiss();
            if (savedPrinterMac().isEmpty()) printerDialog();
            else printTestReceipt();
        });
        box.addView(testBtn);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        holder[0] = dlg().setTitle(tr("🎨 ဘောက်ချာ ဒီဇိုင်း"))
                .setView(scroll)
                .setNegativeButton(tr("ပိတ်မယ်"), null).show();
    }

    private void printVouchers() {
        if (!ensurePrintableCodes()) {
            dlg().setTitle("🖨 Print")
                    .setMessage(tr("Print ထုတ်စရာ ဘောက်ချာ မရှိသေးပါ။\n\n")
                            + tr("အရင် ဘောက်ချာ ထုတ်ပါ၊ ဒါမှမဟုတ် ")
                            + tr("Printer ကို အရင် ရွေးထားပါ။"))
                    .setPositiveButton(tr("+ ထုတ်မယ်"),
                            (d, w) -> openCreateVouchers())
                    .setNeutralButton(tr("Printer ရွေးမယ်"),
                            (d, w) -> printerDialog())
                    .setNegativeButton(tr("ပိတ်မယ်"), null)
                    .show();
            return;
        }
        if (savedPrinterMac().isEmpty()) {
            pendingPrintAfterChooser = true;
            printerDialog();
            return;
        }
        printVouchersBluetooth();
    }

    private void printTestReceipt() {
        if (savedPrinterMac().isEmpty()) {
            infoDialog(tr("Printer အရင် ရွေးပါ"),
                    tr("အပေါ်က စာရင်းထဲက printer ကို အရင် နှိပ်ပြီး ရွေးပါ။\n\n")
                    + tr("စာရင်းမှာ မပေါ်ရင် ဖုန်း Settings > Bluetooth မှာ ")
                    + tr("အရင် pair လုပ်ပါ။"));
            return;
        }
        int paper = printerPaperMm();
        int design = selectedDesign();
        String when = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
                .format(new Date());
        List<String[]> lines = EscPosLogic.receiptLines(design,
                shopName() + " WiFi",
                "Test Print • " + EscPosLogic.designName(design)
                        + " • " + paper + "mm",
                "ABC123", null, wifiName());
        lines.add(new String[]{when, "22", "0"});
        List<Bitmap> pages = new ArrayList<>();
        pages.add(receiptBitmap(lines.toArray(new String[0][]), design));
        sendBitmapsToPrinter(pages, null, true);
    }

    private String planSummaryForCode(String code) {
        String profile = "";
        synchronized (allVouchers) {
            for (Map<String, String> r : allVouchers) {
                if (code.equals(r.getOrDefault("name", ""))) {
                    profile = r.getOrDefault("profile", "");
                    break;
                }
            }
        }
        if (!profile.isEmpty()) {
            for (Pkg p : packages) {
                if (profile.equals(p.profile)) return planSummaryEn(p);
            }
            return profile;
        }
        return "";
    }

    private List<Bitmap> voucherReceiptBitmaps() {
        int design = selectedDesign();
        List<Bitmap> pages = new ArrayList<>();
        if (!lastCreated.isEmpty() && lastCreatedPkg != null) {
            for (String[] pair : lastCreated) {
                List<String[]> lines = EscPosLogic.receiptLines(design,
                        shopName() + " WiFi", planSummaryEn(lastCreatedPkg),
                        pair[0], null, wifiName());
                pages.add(receiptBitmap(
                        lines.toArray(new String[0][]), design));
            }
        } else {
            for (String code : lastCodes) {
                List<String[]> lines = EscPosLogic.receiptLines(design,
                        shopName() + " WiFi", planSummaryForCode(code),
                        code, null, wifiName());
                pages.add(receiptBitmap(
                        lines.toArray(new String[0][]), design));
            }
        }
        return pages;
    }

    /** Render one receipt as a bitmap at printer dot width so Burmese
     *  text prints correctly (thermal printers have no Burmese font). */
    private Bitmap receiptBitmap(String[][] lines, int design) {
        int width = EscPosLogic.dotsForPaper(printerPaperMm());
        float scale = width / 384f;
        int pad = Math.round((design == EscPosLogic.DESIGN_COMPACT
                ? 4 : 8) * scale);
        int lineGap = Math.round(2 * scale);
        int textWidth = width - pad * 2;
        List<StaticLayout> layouts = new ArrayList<>();
        int height = pad;
        for (String[] line : lines) {
            TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            paint.setColor(Color.BLACK);
            paint.setTextSize(Float.parseFloat(line[1]) * scale);
            if ("1".equals(line[2]))
                paint.setTypeface(Typeface.DEFAULT_BOLD);
            StaticLayout layout = StaticLayout.Builder
                    .obtain(line[0], 0, line[0].length(), paint, textWidth)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(0, 1.05f)
                    .build();
            layouts.add(layout);
            height += layout.getHeight() + lineGap;
        }
        height += pad;
        // Black-on-white receipt: RGB_565 halves bitmap memory for
        // large print batches (500 pages) vs ARGB_8888.
        Bitmap bmp = Bitmap.createBitmap(width, height,
                Bitmap.Config.RGB_565);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(Color.WHITE);
        Paint dash = new Paint();
        dash.setColor(Color.BLACK);
        dash.setStrokeWidth(Math.max(2f, 2f * scale));
        if (design == EscPosLogic.DESIGN_BORDER) {
            // Solid boxed card frame.
            Paint frame = new Paint();
            frame.setColor(Color.BLACK);
            frame.setStyle(Paint.Style.STROKE);
            frame.setStrokeWidth(Math.max(3f, 4f * scale));
            float inset = 4f * scale;
            canvas.drawRect(inset, inset, width - inset,
                    height - inset, frame);
            float inset2 = 10f * scale;
            frame.setStrokeWidth(Math.max(1.5f, 1.5f * scale));
            canvas.drawRect(inset2, inset2, width - inset2,
                    height - inset2, frame);
        } else if (design == EscPosLogic.DESIGN_COMPACT) {
            canvas.drawLine(pad, pad / 2f, width - pad, pad / 2f, dash);
            canvas.drawLine(pad, height - pad / 2f, width - pad,
                    height - pad / 2f, dash);
        } else {
            float dashLen = 10f * scale, gapLen = 7f * scale;
            for (float x = pad; x < width - pad; x += dashLen + gapLen) {
                canvas.drawLine(x, pad / 2f,
                        Math.min(x + dashLen, width - pad), pad / 2f, dash);
                canvas.drawLine(x, height - pad / 2f,
                        Math.min(x + dashLen, width - pad),
                        height - pad / 2f, dash);
            }
        }
        int y = pad;
        for (StaticLayout layout : layouts) {
            canvas.save();
            canvas.translate(pad, y);
            layout.draw(canvas);
            canvas.restore();
            y += layout.getHeight() + lineGap;
        }
        return bmp;
    }

    private void printVouchersBluetooth() {
        if (!ensurePrintableCodes()) { printVouchers(); return; }
        final List<String> codes = new ArrayList<>(lastCodes);
        List<Bitmap> pages = voucherReceiptBitmaps();
        sendBitmapsToPrinter(pages, codes, false);
    }

    /**
     * Send receipt bitmaps to the saved Bluetooth printer (ESC/POS).
     * codesToMark is marked printed ONLY after a successful send;
     * pass null for a test print.
     */
    private void sendBitmapsToPrinter(final List<Bitmap> pages,
            final List<String> codesToMark, final boolean isTest) {
        withBluetoothPermission(() -> {
            BluetoothAdapter adapter = bluetoothAdapter();
            if (adapter == null) {
                printerErrorDialog(tr("ဒီဖုန်းမှာ Bluetooth မပါပါ။"),
                        pages, codesToMark, isTest);
                return;
            }
            boolean btOn = false;
            try { btOn = adapter.isEnabled(); } catch (Exception ignored) { }
            if (!btOn) {
                dlg().setTitle(tr("Bluetooth ပိတ်ထားပါတယ်"))
                        .setMessage(tr("Printer power ဖွင့်ပြီး ဖုန်း Bluetooth ")
                                + tr("ဖွင့်ပါ။ ပြီးရင် ထပ်ကြိုးစားပါ။"))
                        .setPositiveButton(tr("Bluetooth Settings ဖွင့်မယ်"),
                                (d, w) -> {
                                    try {
                                        startActivity(new Intent(Settings
                                                .ACTION_BLUETOOTH_SETTINGS));
                                    } catch (Exception ignored) { }
                                })
                        .setNeutralButton("Android Print",
                                (d, w) -> printVouchersAndroid())
                        .setNegativeButton(tr("ပိတ်မယ်"), null)
                        .show();
                return;
            }
            final String mac = savedPrinterMac();
            if (mac.isEmpty()) { printerDialog(); return; }
            final BluetoothDevice device;
            try {
                device = adapter.getRemoteDevice(mac);
            } catch (Exception e) {
                printerErrorDialog(tr("Printer လိပ်စာ မမှန်ပါ။ ")
                        + tr("Printer အသစ် ပြန်ရွေးပါ။"),
                        pages, codesToMark, isTest);
                return;
            }
            printerCancelled = false;
            LinearLayout progBox = new LinearLayout(this);
            progBox.setOrientation(LinearLayout.VERTICAL);
            progBox.setPadding(dp(22), dp(14), dp(22), dp(6));
            ProgressBar bar = new ProgressBar(this);
            bar.setIndeterminate(true);
            progBox.addView(bar);
            progBox.addView(spacer(6));
            progBox.addView(note(tr("Printer ချိတ်ပြီး print ထုတ်နေပါတယ်…\n")
                    + (savedPrinterName().isEmpty()
                            ? mac : savedPrinterName())
                    + " • " + printerPaperMm() + "mm"));
            final AlertDialog progress = dlg()
                    .setTitle(tr("Print ထုတ်နေပါတယ်"))
                    .setView(progBox)
                    .setCancelable(false)
                    .setNegativeButton(tr("ရပ်မယ်"), (d, w) -> {
                        printerCancelled = true;
                        BluetoothSocket s = activePrinterSocket;
                        if (s != null) {
                            try { s.close(); } catch (Exception ignored) { }
                        }
                    })
                    .show();

            final int[] pagesSent = {0};
            new Thread(() -> {
                String error = null;
                BluetoothSocket socket = null;
                try {
                    try { adapter.cancelDiscovery(); }
                    catch (Exception ignored) { }
                    socket = device.createRfcommSocketToServiceRecord(
                            SPP_UUID);
                    activePrinterSocket = socket;
                    // Connect with a timeout: BluetoothSocket.connect()
                    // can block for a long time on a switched-off printer.
                    final BluetoothSocket connectSocket = socket;
                    final Exception[] connectError = new Exception[1];
                    Thread connector = new Thread(() -> {
                        try { connectSocket.connect(); }
                        catch (Exception e) { connectError[0] = e; }
                    });
                    connector.start();
                    connector.join(12000);
                    if (connector.isAlive()) {
                        try { socket.close(); } catch (Exception ignored) { }
                        throw new IOException("connect timeout");
                    }
                    if (connectError[0] != null) throw connectError[0];
                    if (printerCancelled) throw new IOException("cancelled");

                    OutputStream out = socket.getOutputStream();
                    out.write(EscPosLogic.init());
                    out.flush();
                    for (int i = 0; i < pages.size(); i++) {
                        if (printerCancelled)
                            throw new IOException("cancelled");
                        Bitmap bmp = pages.get(i);
                        int w = bmp.getWidth(), h = bmp.getHeight();
                        int[] pixels = new int[w * h];
                        bmp.getPixels(pixels, 0, w, 0, 0, w, h);
                        for (byte[] chunk : EscPosLogic.rasterChunks(
                                pixels, w, h)) {
                            if (printerCancelled)
                                throw new IOException("cancelled");
                            out.write(chunk);
                            out.flush();
                            Thread.sleep(40);
                        }
                        out.write(EscPosLogic.feed(2));
                        out.flush();
                        pagesSent[0] = i + 1;
                        if (i < pages.size() - 1) Thread.sleep(120);
                    }
                    out.write(EscPosLogic.feed(3));
                    try { out.write(EscPosLogic.cut()); }
                    catch (Exception ignored) { }
                    out.flush();
                    Thread.sleep(300);
                } catch (SecurityException e) {
                    error = tr("Bluetooth ခွင့်ပြုချက် မရပါ။ ဖုန်း Settings > ")
                            + "Apps > Mobile Master Voucher > Permissions "
                            + tr("မှာ Nearby devices ခွင့်ပြုပါ။");
                } catch (Exception e) {
                    if (printerCancelled) {
                        error = tr("Print ရပ်လိုက်ပါတယ်။");
                    } else {
                        String detail = e.getMessage() == null
                                ? e.getClass().getSimpleName()
                                : e.getMessage();
                        error = tr("Printer ချိတ်လို့ / print ထုတ်လို့ မရပါ။\n\n")
                                + tr("စစ်ပါ — printer power ဖွင့်ထားလား၊ ")
                                + tr("စက္ကူ ရှိလား၊ ဖုန်းနဲ့ နီးနီး ရှိလား၊ ")
                                + tr("တခြားဖုန်းနဲ့ ချိတ်ထားလား။\n\n")
                                + tr("အသေးစိတ်: ") + detail;
                    }
                } finally {
                    activePrinterSocket = null;
                    if (socket != null) {
                        try { socket.close(); } catch (Exception ignored) { }
                    }
                }
                final String fError = error;
                ui.post(() -> {
                    try { progress.dismiss(); } catch (Exception ignored) { }
                    if (isFinishing() || isDestroyed()) return;
                    if (fError == null) {
                        // Socket success != paper printed. Confirm first.
                        dlg().setTitle(tr("စက္ကူ ထွက်လာပြီလား?"))
                                .setMessage((isTest ? "Test Print"
                                        : tr("ဘောက်ချာ ") + pages.size() + tr(" ခု"))
                                        + tr(" စက္ကူ တကယ် ထွက်လာရင် ")
                                        + tr("\"ထွက်ပြီး မှတ်မယ်\" နှိပ်ပါ။"))
                                .setPositiveButton(tr("ထွက်ပြီး မှတ်မယ်"),
                                        (d, w) -> {
                                            if (codesToMark != null)
                                                markPrinted(codesToMark);
                                            toast(tr("✅ Print မှတ်ပြီးပါပြီ"));
                                        })
                                .setNegativeButton(tr("မထွက်သေးပါ"), (d, w) ->
                                        infoDialog(tr("မမှတ်ထားပါ"),
                                                tr("စက္ကူ/Printer စစ်ပြီး ")
                                                + tr("ပြန် Print ထုတ်ပါ။ ")
                                                + tr("ရောင်းပြီးအဖြစ် ")
                                                + tr("မမှတ်ထားပါ။")))
                                .show();
                    } else {
                        int sent = pagesSent[0];
                        List<Bitmap> remaining = sent < pages.size()
                                ? new ArrayList<>(pages.subList(sent,
                                        pages.size())) : pages;
                        List<String> remCodes = codesToMark == null ? null
                                : sent < codesToMark.size()
                                        ? new ArrayList<>(codesToMark.subList(
                                                sent, codesToMark.size()))
                                        : codesToMark;
                        printerErrorDialog(fError
                                + (sent > 0 ? tr("\n\n⚠ စာမျက်နှာ ") + sent
                                        + tr(" ခု ထွက်ပြီးသား ဖြစ်နိုင်ပါတယ်။ ")
                                        + tr("ထပ်ကြိုးစားရင် ကျန်တာပဲ ")
                                        + tr("ထုတ်ပါမယ်။") : ""),
                                remaining, remCodes, isTest);
                    }
                });
            }, "printer").start();
        });
    }

    private void printerErrorDialog(String message, List<Bitmap> pages,
            List<String> codesToMark, boolean isTest) {
        if (isFinishing() || isDestroyed()) return;
        dlg().setTitle(tr("Print မရပါ"))
                .setMessage(message)
                .setPositiveButton(tr("ထပ်ကြိုးစားမယ်"),
                        (d, w) -> sendBitmapsToPrinter(pages, codesToMark,
                                isTest))
                .setNeutralButton(tr("Printer ရွေးမယ်"),
                        (d, w) -> printerDialog())
                .setNegativeButton("Android Print",
                        (d, w) -> printVouchersAndroid())
                .show();
    }

    /** Android PrintManager fallback (old v3.7 path). */
    private void printVouchersAndroid() {
        if (lastCodes.isEmpty()) {
            infoDialog(tr("Printer ချိတ်ဆက်ရန်"),
                    tr("အရင် ဘောက်ချာ စာမျက်နှာမှာ voucher ထုတ်ပါ။ ")
                            + tr("ပြီးရင် ဒီကနေ print ထုတ်လို့ရပါမယ်။\n\n")
                            + tr("Bluetooth thermal printer ဆိုရင် ဖုန်း Settings > Bluetooth ")
                            + tr("မှာ အရင် pair လုပ်ထားပါ။ Print နှိပ်ရင် printer ရွေးလို့ရပါမယ်။"));
            return;
        }
        int design = selectedDesign();
        String cardCss, codeCss, credCss, shopCss;
        if (design == EscPosLogic.DESIGN_COMPACT) {
            cardCss = ".v{border-top:2px solid #333;border-bottom:2px solid #333;"
                    + "padding:6px;margin:6px auto;width:280px}";
            codeCss = ".code{font-size:28px;font-weight:bold;letter-spacing:2px}";
            credCss = ".cred{font-size:20px;font-weight:bold}";
            shopCss = ".shop{font-size:17px;font-weight:bold}";
        } else if (design == EscPosLogic.DESIGN_BIG_CODE) {
            cardCss = ".v{border:2px dashed #333;border-radius:12px;"
                    + "padding:14px;margin:10px auto;width:280px}";
            codeCss = ".code{font-size:48px;font-weight:bold;letter-spacing:3px}";
            credCss = ".cred{font-size:32px;font-weight:bold;letter-spacing:2px}";
            shopCss = ".shop{font-size:19px;font-weight:bold}";
        } else if (design == EscPosLogic.DESIGN_BORDER) {
            cardCss = ".v{border:4px solid #000;outline:1px solid #000;"
                    + "outline-offset:-9px;border-radius:4px;"
                    + "padding:16px;margin:10px auto;width:280px}";
            codeCss = ".code{font-size:34px;font-weight:bold;letter-spacing:3px}";
            credCss = ".cred{font-size:22px;font-weight:bold;letter-spacing:2px}";
            shopCss = ".shop{font-size:20px;font-weight:bold}";
        } else {
            cardCss = ".v{border:2px dashed #333;border-radius:12px;"
                    + "padding:14px;margin:10px auto;width:280px}";
            codeCss = ".code{font-size:34px;font-weight:bold;letter-spacing:3px}";
            credCss = ".cred{font-size:22px;font-weight:bold;letter-spacing:2px}";
            shopCss = ".shop{font-size:20px;font-weight:bold}";
        }
        StringBuilder html = new StringBuilder();
        html.append("<html><head><meta charset='utf-8'><style>")
                .append("body{font-family:sans-serif;text-align:center;margin:4px}")
                .append(".top{font-size:20px;font-weight:bold;margin:4px 0 8px}")
                .append(".v{zoom:.55;display:inline-block;vertical-align:top;"
                        + "margin:6px !important}")
                .append(cardCss).append(shopCss)
                .append(".plan{color:#444;margin:4px 0}")
                .append(codeCss).append(credCss)
                .append("</style></head><body><div class='top'>")
                .append(htmlEscape(shopName())).append(" WiFi</div>");
        if (!lastCreated.isEmpty() && lastCreatedPkg != null) {
            // v3.7 batch cards: shop, plan/price/duration/data, credentials.
            for (String[] pair : lastCreated) {
                html.append("<div class='v'>")
                        .append("<div class='plan'>")
                        .append(htmlEscape(planSummaryEn(lastCreatedPkg)))
                        .append("</div>");
                html.append("<div class='code'>")
                        .append(htmlEscape(pair[0])).append("</div>");
                html.append("<div>WiFi: ").append(htmlEscape(wifiName()))
                        .append(tr("</div><div>Code တခုကို ဖုန်းတလုံးပဲ</div></div>"));
            }
        } else {
            for (String code : lastCodes) {
                html.append("<div class='v'>");
                String plan = planSummaryForCode(code);
                if (!plan.isEmpty())
                    html.append("<div class='plan'>")
                            .append(htmlEscape(plan)).append("</div>");
                html.append("<div class='code'>")
                        .append(htmlEscape(code))
                        .append("</div><div>WiFi: ")
                        .append(htmlEscape(wifiName()))
                        .append(tr("</div><div>Code တခုကို ဖုန်းတလုံးပဲ</div></div>"));
            }
        }
        html.append("</body></html>");
        WebView web = new WebView(this);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                PrintManager pm = (PrintManager) getSystemService(PRINT_SERVICE);
                final List<String> codes = new ArrayList<>(lastCodes);
                if (pm != null) {
                    android.print.PrintJob job = pm.print(
                            "Mobile Master Voucher",
                            view.createPrintDocumentAdapter(
                                    "Mobile Master Voucher"),
                            new PrintAttributes.Builder().build());
                    pollPrintJob(job, codes, 0);
                }
            }
        });
        web.loadDataWithBaseURL(null, html.toString(), "text/html", "utf-8", null);
    }

    private void pollPrintJob(android.print.PrintJob job,
                              List<String> codes, int tries) {
        if (job == null || isFinishing() || isDestroyed()) return;
        if (job.isCompleted()) { markPrinted(codes); toast(tr("✅ Print ပြီးပါပြီ")); return; }
        if (job.isCancelled() || job.isFailed()) {
            toast(tr("Print မပြီးပါ — ရောင်းပြီးအဖြစ် မမှတ်ထားပါ"));
            return;
        }
        if (tries > 120) { confirmShared(codes); return; }
        ui.postDelayed(() -> pollPrintJob(job, codes, tries + 1), 1000);
    }

    private int selectedPortalTheme() {
        return PortalThemes.clampTheme(prefs().getInt("portal_theme", 0));
    }

    /** Clean 4-theme picker: tap a card to preview, then upload. */
    private void portalDialog() {
        final int selected = selectedPortalTheme();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(10), dp(18), dp(6));
        long installedAt = prefs().getLong("portal_installed_at", 0);
        String statusLine = installedAt > 0
                ? tr("နောက်ဆုံး တင်ထားတာ: ")
                        + prefs().getString("portal_installed_theme", "-")
                        + " • " + new SimpleDateFormat("yyyy-MM-dd HH:mm",
                                Locale.US).format(new Date(installedAt))
                        + "\nFolder: "
                        + prefs().getString("portal_installed_dirs", "-")
                        + " • " + prefs().getString("portal_verified", "")
                : tr("နောက်ဆုံး တင်ထားတာ: မတင်ရသေးပါ");
        TextView status = text(statusLine, 13, NAVY, true);
        box.addView(status);
        box.addView(spacer(6));
        TextView note = note(tr("Login စာမျက်နှာမှာ Plan / ဈေးနှုန်း မပါပါ။ ")
                + tr("Code ထည့်ပြီးမှ Code အချက်အလက် ပေါ်ပါမယ်။\n")
                + tr("၁။ Theme ရွေးပါ  ၂။ Router မှာ တင်မယ် နှိပ်ပါ  ")
                + tr("၃။ WiFi ပိတ်ပြီး ပြန်ချိတ်ပါ\n")
                + tr("⚠ Theme တင်တဲ့ Router ရဲ့ WiFi မှာပဲ ပေါ်ပါမယ်။ ")
                + tr("တခြား Router / WiFi နာမည်နဲ့ ချိတ်ရင် ")
                + tr("MikroTik မူရင်း စာမျက်နှာပဲ ပေါ်ပါမယ်။"));
        box.addView(note);
        box.addView(spacer(8));
        final AlertDialog[] holder = new AlertDialog[1];
        for (int i = 0; i < PortalThemes.THEMES.length; i++) {
            final int idx = i;
            PortalThemes.Theme t = PortalThemes.THEMES[i];
            LinearLayout cardLayout = new LinearLayout(this);
            cardLayout.setOrientation(LinearLayout.HORIZONTAL);
            cardLayout.setGravity(Gravity.CENTER_VERTICAL);
            cardLayout.setPadding(dp(12), dp(12), dp(12), dp(12));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(CARD);
            bg.setCornerRadius(dp(16));
            bg.setStroke(dp(i == selected ? 2 : 1),
                    i == selected ? BLUE : LINE);
            cardLayout.setBackground(bg);
            cardLayout.setElevation(dp(2));
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            cardLp.setMargins(0, 0, 0, dp(8));
            cardLayout.setLayoutParams(cardLp);
            TextView swatch = text("📱", 19, Color.WHITE, true);
            swatch.setGravity(Gravity.CENTER);
            GradientDrawable sw = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[]{t.swatchStart, t.swatchEnd});
            sw.setCornerRadius(dp(16));
            swatch.setBackground(sw);
            swatch.setLayoutParams(new LinearLayout.LayoutParams(dp(64), dp(64)));
            cardLayout.addView(swatch);
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(dp(10), 0, 0, 0);
            col.setLayoutParams(new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            col.addView(text((i + 1) + ". " + t.name, 17, NAVY, true));
            TextView sub = text(t.sub, 13, MUTED, false);
            sub.setPadding(0, dp(4), 0, 0);
            col.addView(sub);
            cardLayout.addView(col);
            if (i == selected)
                cardLayout.addView(text("✓", 19, BLUE, true));
            cardLayout.setOnClickListener(v -> previewPortal(idx));
            box.addView(cardLayout);
        }
        Button uploadBtn = bigButton(tr("⬆  ရွေးထားတဲ့ Theme Router မှာ တင်မယ်"), BLUE);
        uploadBtn.setOnClickListener(v -> {
            if (holder[0] != null) holder[0].dismiss();
            installPortal(selectedPortalTheme());
        });
        box.addView(uploadBtn);
        box.addView(spacer(8));
        Button testBtn = outlineButton(tr("👀  Login စာမျက်နှာ စစ်ကြည့်မယ်"), BLUE);
        testBtn.setOnClickListener(v -> {
            String ip = ipField.getText().toString().trim();
            if (ip.isEmpty()) ip = "10.10.10.1";
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("http://" + ip + "/login")));
            } catch (Exception e) {
                toast(tr("Browser ဖွင့်မရပါ: ") + e.getMessage());
            }
        });
        box.addView(testBtn);
        box.addView(spacer(8));
        Button dnsBtn = outlineButton(tr("🔗  Login လိပ်စာ သတ်မှတ်မယ်"), BLUE);
        dnsBtn.setOnClickListener(v -> portalDnsDialog());
        box.addView(dnsBtn);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        holder[0] = dlg()
                .setTitle(tr("Portal Theme — ပုံစံ ၄ ခု"))
                .setView(scroll)
                .setNegativeButton(tr("ပိတ်မယ်"), null).show();
    }

    private void portalDnsDialog() {
        EditText dns = dialogField(tr("ဥပမာ login.wifi"), "login.wifi");
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(6), dp(18), 0);
        box.addView(note(tr("Customer login စာမျက်နှာ လိပ်စာ (DNS နာမည်)။ ")
                + tr("Hotspot server သုံးနေတဲ့ profile တွေကိုပဲ ")
                + tr("ပြောင်းပါမယ်။ မူရင်းတန်ဖိုး သိမ်းထားပါမယ်။")));
        box.addView(dns);
        dlg().setTitle(tr("Login လိပ်စာ")).setView(box)
                .setPositiveButton(tr("စစ်ပြီး သတ်မှတ်မယ်"), (d, w) -> {
                    String name = dns.getText().toString().trim()
                            .toLowerCase(Locale.US);
                    if (!name.matches("[a-z0-9]([a-z0-9-]*[a-z0-9])?"
                            + "(\\.[a-z0-9]([a-z0-9-]*[a-z0-9])?)+")) {
                        toast(tr("DNS နာမည် မှန်အောင် ထည့်ပါ (ဥပမာ login.wifi)"));
                        return;
                    }
                    withClient(tr("Login လိပ်စာ စစ်နေပါတယ်"), client -> {
                        java.util.Set<String> used = new java.util.HashSet<>();
                        for (Map<String, String> srv :
                                query(client, "/ip/hotspot/print"))
                            used.add(srv.getOrDefault("profile", ""));
                        List<Map<String, String>> targets = new ArrayList<>();
                        StringBuilder sb = new StringBuilder();
                        for (Map<String, String> r :
                                query(client, "/ip/hotspot/profile/print")) {
                            if (!used.contains(r.getOrDefault("name", "")))
                                continue;
                            targets.add(r);
                            sb.append("• ").append(r.getOrDefault("name", ""))
                                    .append(": ")
                                    .append(r.getOrDefault("dns-name", tr("(မရှိ)")))
                                    .append(" → ").append(name).append("\n");
                        }
                        if (targets.isEmpty())
                            throw new Exception(tr("Hotspot profile မတွေ့ပါ"));
                        ui.post(() -> dlg().setTitle(tr("သေချာလား?"))
                                .setMessage(sb.toString())
                                .setPositiveButton(tr("သတ်မှတ်မယ်"), (d2, w2) ->
                                        withClient(tr("Portal သတ်မှတ်နေပါတယ်"),
                                                c2 -> {
                                            StringBuilder old =
                                                    new StringBuilder();
                                            for (Map<String, String> r : targets) {
                                                old.append(r.getOrDefault("name", ""))
                                                        .append("=")
                                                        .append(r.getOrDefault("dns-name", ""))
                                                        .append(";");
                                                c2.command("/ip/hotspot/profile/set",
                                                        "=.id=" + r.get(".id"),
                                                        "=dns-name=" + name);
                                            }
                                            prefs().edit().putString(
                                                    "portal_dns_backup",
                                                    old.toString()).apply();
                                            log(tr("✅ Login လိပ်စာ: ") + name);
                                        }))
                                .setNegativeButton(tr("မလုပ်တော့ပါ"), null).show());
                    });
                })
                .setNegativeButton(tr("မလုပ်တော့ပါ"), null).show();
    }

    private void previewPortal(final int themeIdx) {
        final WebView web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(500)));
        final String loginPreview = PortalThemes.previewHtml(themeIdx,
                shopName(), wifiName(), null);
        final String statusPreview = PortalThemes.previewStatusHtml(themeIdx,
                shopName(), wifiName());
        web.loadDataWithBaseURL(null, loginPreview, "text/html", "utf-8", null);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout toggle = new LinearLayout(this);
        toggle.setOrientation(LinearLayout.HORIZONTAL);
        toggle.setPadding(dp(14), dp(10), dp(14), dp(4));
        Button loginBtn = outlineButton(tr("Code ထည့်ရန်"), BLUE);
        Button statusBtn = outlineButton(tr("Code အချက်အလက် (နမူနာ)"), BLUE);
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        half.setMargins(0, 0, dp(6), 0);
        loginBtn.setLayoutParams(half);
        LinearLayout.LayoutParams half2 = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        half2.setMargins(dp(6), 0, 0, 0);
        statusBtn.setLayoutParams(half2);
        loginBtn.setOnClickListener(v -> web.loadDataWithBaseURL(null,
                loginPreview, "text/html", "utf-8", null));
        statusBtn.setOnClickListener(v -> web.loadDataWithBaseURL(null,
                statusPreview, "text/html", "utf-8", null));
        toggle.addView(loginBtn);
        toggle.addView(statusBtn);
        box.addView(toggle);
        box.addView(web);
        dlg()
                .setTitle(PortalThemes.THEMES[themeIdx].name)
                .setView(box)
                .setPositiveButton(tr("Router မှာ တင်မယ်"), (d, w) -> {
                    prefs().edit().putInt("portal_theme", themeIdx).apply();
                    installPortal(themeIdx);
                })
                .setNeutralButton(tr("ရွေးထားမယ်"), (d, w) -> {
                    prefs().edit().putInt("portal_theme", themeIdx).apply();
                    toast(tr("Theme ရွေးပြီးပါပြီ: ")
                            + PortalThemes.THEMES[themeIdx].name);
                })
                .setNegativeButton(tr("ပိတ်မယ်"), null).show();
    }

    /**
     * Upload the chosen portal theme to EVERY html-directory the live
     * hotspot servers actually serve (v3.2 used only the first server
     * profile, so customers could still see the default MikroTik
     * Username/Password page). Resolves flash/hotspot vs hotspot from
     * existing login.html locations, backs up the default login page
     * once, then verifies file list + sizes and, if reachable, the
     * served http://<router>/login page marker before claiming success.
     */
    private void installPortal(final int themeIdx) {
        prefs().edit().putInt("portal_theme", themeIdx).apply();
        final String themeName = PortalThemes.THEMES[themeIdx].name;
        final String routerIp = ipField.getText().toString().trim().isEmpty()
                ? "10.10.10.1" : ipField.getText().toString().trim();
        withClient("Portal Theme (" + themeName + tr(") တင်နေပါတယ်"), client -> {
            List<Map<String, String>> servers =
                    query(client, "/ip/hotspot/print");
            List<Map<String, String>> profiles =
                    query(client, "/ip/hotspot/profile/print");
            List<String> htmlDirs =
                    PortalThemes.htmlDirectories(servers, profiles);
            List<String> existingNames = new ArrayList<>();
            Map<String, Map<String, String>> existingByName =
                    new LinkedHashMap<>();
            try {
                for (Map<String, String> r : query(client, "/file/print")) {
                    String name = r.getOrDefault("name", "");
                    if (!name.isEmpty()) {
                        existingNames.add(name);
                        existingByName.put(name, r);
                    }
                }
            } catch (Exception ignored) { }
            List<String> dirs =
                    PortalThemes.actualDirs(htmlDirs, existingNames);
            Map<String, String> files = PortalThemes.files(themeIdx,
                    shopName(), wifiName(), null);

            // Backup router + every file we may overwrite.
            backupRouter(client);
            Map<String, String> originals = new LinkedHashMap<>();
            String backupNote = "";
            for (String dir : dirs) {
                for (String fname : files.keySet()) {
                    String path = PortalThemes.uploadPath(dir, fname);
                    Map<String, String> cur = existingByName.get(path);
                    originals.put(path, cur == null ? null
                            : cur.getOrDefault("contents", ""));
                    if (cur == null) continue;
                    String contents = cur.getOrDefault("contents", "");
                    if (contents.isEmpty()
                            || PortalThemes.hasMarker(contents)) continue;
                    String backupPath = PortalThemes.uploadPath(dir,
                            fname.replace(".html", "-default-backup.html"));
                    if (existingByName.containsKey(backupPath)) continue;
                    try {
                        client.command("/file/add", "=name=" + backupPath,
                                "=contents=" + contents);
                        backupNote = tr("မူရင်း portal file တွေ backup ")
                                + tr("သိမ်းထားပါတယ်။\n");
                    } catch (Exception ignored) { }
                }
            }

            int done = 0, total = 0;
            Map<String, String> failed = new LinkedHashMap<>();
            for (String dir : dirs) {
                for (Map.Entry<String, String> f : files.entrySet()) {
                    total++;
                    String path = PortalThemes.uploadPath(dir, f.getKey());
                    try {
                        List<Map<String, String>> existing =
                                query(client, "/file/print", "?name=" + path);
                        if (!existing.isEmpty()) {
                            client.command("/file/set",
                                    "=.id=" + existing.get(0).get(".id"),
                                    "=contents=" + f.getValue());
                        } else {
                            client.command("/file/add",
                                    "=name=" + path,
                                    "=contents=" + f.getValue());
                        }
                        done++;
                    } catch (Exception e) {
                        failed.put(path, f.getValue());
                    }
                }
            }
            // No FTP fallback: it would send the router admin password
            // in plaintext. API upload failure is reported + rolled back.
            String ftpError = failed.isEmpty() ? ""
                    : "File " + failed.size() + tr(" ခု တင်မရပါ");

            // Verify: every file present with size > 0 in every dir.
            int verified = 0;
            boolean loginContentOk = false;
            for (String dir : dirs) {
                for (String name : files.keySet()) {
                    String path = PortalThemes.uploadPath(dir, name);
                    try {
                        List<Map<String, String>> rows =
                                query(client, "/file/print", "?name=" + path);
                        if (!rows.isEmpty()) {
                            String expected = files.get(name);
                            long size = PortalThemes.parseFileSize(
                                    rows.get(0).get("size"));
                            String contents =
                                    rows.get(0).getOrDefault("contents", "");
                            boolean ok = size == PortalThemes
                                    .utf8ByteLength(expected)
                                    && (contents.isEmpty()
                                            || PortalThemes.contentMatches(
                                                    expected, contents));
                            if (ok) {
                                verified++;
                                if (name.equals("login.html")
                                        && PortalThemes.hasMarker(contents))
                                    loginContentOk = true;
                            }
                        }
                    } catch (Exception ignored) { }
                }
            }
            boolean filesOk = verified == total && total > 0
                    && failed.isEmpty();
            if (!filesOk) {
                // Roll back to original contents / remove new files.
                for (Map.Entry<String, String> e : originals.entrySet()) {
                    try {
                        List<Map<String, String>> rows = query(client,
                                "/file/print", "?name=" + e.getKey());
                        if (rows.isEmpty()) continue;
                        if (e.getValue() == null)
                            client.command("/file/remove",
                                    "=.id=" + rows.get(0).get(".id"));
                        else if (!e.getValue().isEmpty())
                            client.command("/file/set",
                                    "=.id=" + rows.get(0).get(".id"),
                                    "=contents=" + e.getValue());
                    } catch (Exception ignored) { }
                }
            }
            String httpBody = fetchPortalLogin(routerIp);
            boolean httpOk = PortalThemes.hasMarker(httpBody);

            String dirsText = dirs.toString();
            String verifiedText = httpOk ? tr("Login စာမျက်နှာ စစ်ပြီး ✓")
                    : filesOk ? tr("File စစ်တွေ့ပြီး ✓") : tr("မပြည့်စုံပါ");
            if (filesOk) {
                prefs().edit()
                        .putString("portal_installed_theme", themeName)
                        .putLong("portal_installed_at",
                                System.currentTimeMillis())
                        .putString("portal_installed_dirs", dirsText)
                        .putString("portal_verified", verifiedText)
                        .apply();
            }
            final String fBackup = backupNote, fFtpError = ftpError;
            final boolean fLoginContentOk = loginContentOk;
            final int fDone = done, fTotal = total, fVerified = verified;
            if (filesOk && httpOk) {
                log(tr("✅ Portal တင်ပြီး၊ စစ်ပြီး: ") + themeName + " " + dirsText);
                ui.post(() -> infoDialog(tr("✅ Portal တင်ပြီး၊ စစ်ပြီး"),
                        tr("ပုံစံ: ") + themeName + "\n"
                                + "Folder: " + dirsText + "\n"
                                + tr("စာမျက်နှာ ") + fVerified + "/" + fTotal
                                + tr(" ခု စစ်တွေ့ပြီး၊ http://") + routerIp
                                + tr("/login မှာ Mobile Master Code ကွက် ")
                                + tr("ပေါ်တာ စစ်ပြီးပါပြီ။\n")
                                + fBackup + "\n"
                                + tr("အခု WiFi ပိတ်ပြီး ပြန်ချိတ်ပါ။ ")
                                + tr("ဘောက်ချာ Code ကွက် တကွက်တည်း ")
                                + tr("ပေါ်လာပါမယ်။")));
            } else if (filesOk) {
                log(tr("✅ Portal file တင်ပြီး စစ်တွေ့: ") + themeName
                        + " " + dirsText);
                ui.post(() -> infoDialog(tr("✅ Portal တင်ပြီးပါပြီ"),
                        tr("ပုံစံ: ") + themeName + "\n"
                                + "Folder: " + dirsText + "\n"
                                + tr("စာမျက်နှာ ") + fVerified + "/" + fTotal
                                + tr(" ခု Router မှာ စစ်တွေ့ပါတယ်")
                                + (fLoginContentOk ? tr(" (Code ကွက် ပါတာ စစ်ပြီး)") : "")
                                + tr("။\n") + fBackup + "\n"
                                + tr("အခု WiFi ပိတ်ပြီး ပြန်ချိတ်ပါ။ ")
                                + tr("ဘောက်ချာ Code ကွက် တကွက်တည်း ")
                                + tr("ပေါ်လာရပါမယ်။ မပေါ်ရင် ဒီ Router ရဲ့ ")
                                + tr("WiFi ဟုတ်မဟုတ် စစ်ပါ။")));
            } else {
                log(tr("❌ Portal တင် မပြည့်စုံပါ: ") + fVerified + "/"
                        + fTotal + " " + dirsText);
                ui.post(() -> infoDialog(tr("❌ Portal တင် မပြည့်စုံပါ"),
                        tr("ပုံစံ: ") + themeName + "\n"
                                + "Folder: " + dirsText + "\n"
                                + tr("တင်ပြီး ") + fDone + "/" + fTotal
                                + tr("၊ စစ်တွေ့ ") + fVerified + "/" + fTotal
                                + tr("။\n")
                                + (fFtpError.isEmpty() ? ""
                                        : fFtpError + "\n")
                                + tr("မူရင်းအတိုင်း ပြန်ထားဖို့ ကြိုးစားပြီးပါပြီ။\n")
                                + tr("\nဆိုင် WiFi ချိတ်၊ mobile data ပိတ်၊ ")
                                + tr("Local ချိတ်ဆက်ပြီး ပြန်တင်ပါ။ ")
                                + tr("မရသေးရင် ဒီ dialog ကို screenshot ")
                                + tr("ပို့ပေးပါ။")));
            }
        });
    }

    /** GET http://<router>/login over WiFi; body or "" if unreachable. */
    private String fetchPortalLogin(String routerIp) {
        Socket sock = null;
        try {
            sock = newSocket();
            sock.connect(new InetSocketAddress(routerIp, 80), 4000);
            sock.setSoTimeout(4000);
            String req = "GET /login HTTP/1.0\r\nHost: " + routerIp
                    + "\r\nConnection: close\r\n\r\n";
            sock.getOutputStream().write(
                    req.getBytes(StandardCharsets.UTF_8));
            sock.getOutputStream().flush();
            java.io.ByteArrayOutputStream buf =
                    new java.io.ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int n;
            while ((n = sock.getInputStream().read(chunk)) > 0) {
                buf.write(chunk, 0, n);
                if (buf.size() > 131072) break;
            }
            return new String(buf.toByteArray(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        } finally {
            if (sock != null) {
                try { sock.close(); } catch (Exception ignored) { }
            }
        }
    }


    private void dataUsageDialog() {
        withClient(tr("ဒေတာအသုံးပြုမှု ကြည့်နေပါတယ်"), client -> {
            List<Map<String, String>> users = query(client, "/ip/hotspot/user/print");
            Map<String, Long> byPlan = new java.util.TreeMap<>();
            Map<String, Integer> countByPlan = new java.util.TreeMap<>();
            long total = 0;
            for (Map<String, String> r : users) {
                long bytes = parseLong(r.get("bytes-in")) + parseLong(r.get("bytes-out"));
                total += bytes;
                String plan = r.getOrDefault("profile", "-");
                byPlan.put(plan, byPlan.getOrDefault(plan, 0L) + bytes);
                countByPlan.put(plan, countByPlan.getOrDefault(plan, 0) + 1);
            }
            StringBuilder sb = new StringBuilder();
            sb.append(tr("စုစုပေါင်း သုံးထားတာ: ")).append(fmtBytes(total)).append("\n\n");
            for (Map.Entry<String, Long> e : byPlan.entrySet()) {
                sb.append("• ").append(e.getKey())
                        .append("  —  ").append(fmtBytes(e.getValue()))
                        .append(tr("  (ဘောက်ချာ ")).append(countByPlan.get(e.getKey()))
                        .append(tr(" ခု)\n"));
            }
            ui.post(() -> infoDialog(tr("ဒေတာအသုံးပြုမှု"), sb.toString()));
        });
    }

    private void topologyDialog() {
        withClient(tr("Network ကြည့်နေပါတယ်"), client -> {
            StringBuilder sb = new StringBuilder(tr("Interface များ\n"));
            for (Map<String, String> r : query(client, "/interface/print")) {
                sb.append("• ").append(r.getOrDefault("name", "-"))
                        .append("  ").append(r.getOrDefault("type", ""))
                        .append("  ").append("yes".equals(r.getOrDefault("disabled", "no"))
                                ? tr("(ပိတ်)") : tr("(ဖွင့်)"))
                        .append("\n");
            }
            sb.append(tr("\nIP လိပ်စာများ\n"));
            for (Map<String, String> r : query(client, "/ip/address/print")) {
                sb.append("• ").append(r.getOrDefault("address", "-"))
                        .append("  →  ").append(r.getOrDefault("interface", "-"))
                        .append("\n");
            }
            ui.post(() -> infoDialog("Network Topology", sb.toString()));
        });
    }

    private void clientsDialog() {
        showPage(3);
        if (true) return;
        withClient(tr("Clients ကြည့်နေပါတယ်"), client -> {
            StringBuilder sb = new StringBuilder();
            List<Map<String, String>> active =
                    query(client, "/ip/hotspot/active/print");
            sb.append(tr("အခု သုံးနေသူ ")).append(active.size()).append(tr(" ယောက်\n"));
            for (Map<String, String> r : active) {
                sb.append("• ").append(r.getOrDefault("user", "-"))
                        .append("  ").append(r.getOrDefault("address", "-"))
                        .append("  ").append(r.getOrDefault("mac-address", ""))
                        .append(tr("  သုံးချိန် ")).append(r.getOrDefault("uptime", "-"))
                        .append("\n");
            }
            List<Map<String, String>> leases =
                    query(client, "/ip/dhcp-server/lease/print");
            sb.append(tr("\nDHCP ချိတ်ထားတဲ့ device ")).append(leases.size()).append(tr(" လုံး\n"));
            for (Map<String, String> r : leases) {
                sb.append("• ").append(r.getOrDefault("address", "-"))
                        .append("  ").append(r.getOrDefault("host-name", ""))
                        .append("  ").append(r.getOrDefault("status", ""))
                        .append("\n");
            }
            ui.post(() -> infoDialog("Clients", sb.toString()));
        });
    }

    private void aboutDialog() {
        infoDialog(tr("App အကြောင်း"),
                "Mobile Master Voucher\nVersion " + appVersion() + "\n\n"
                        + tr("Mobile Master ဆိုင်အတွက် ကိုယ်ပိုင် voucher app။\n")
                        + tr("အခမဲ့၊ ကြော်ငြာမပါ၊ account မလို။\n\n")
                        + tr("Router auto ရှာတာ၊ ပလန်ဆောက်တာ၊ ဘောက်ချာထုတ်တာ၊ ")
                        + tr("print ထုတ်တာ အားလုံး ဖုန်းထဲကပဲ လုပ်လို့ရပါတယ်။"));
    }

    private void shutdownDialog() {
        dlg().setTitle("Shutdown")
                .setMessage(tr("Router ကို ပိတ်ရင် ဆိုင် WiFi အားလုံး ပြတ်သွားပါမယ်။ ")
                        + tr("သေချာမှ လုပ်ပါ။"))
                .setPositiveButton(tr("Restart လုပ်မယ်"), (d, w) ->
                        withClient(tr("Router restart လုပ်နေပါတယ်"), client -> {
                            client.command("/system/reboot");
                            log(tr("Router restart လုပ်လိုက်ပါပြီ။ ခဏစောင့်ပါ။"));
                        }))
                .setNegativeButton(tr("Shutdown လုပ်မယ်"), (d, w) ->
                        dlg().setTitle(tr("သေချာလား?"))
                                .setMessage(tr("Shutdown လုပ်ရင် router ကို လက်နဲ့ ")
                                        + tr("ပြန်ဖွင့်မှ ရပါမယ်။"))
                                .setPositiveButton(tr("သေချာတယ်၊ ပိတ်မယ်"), (d2, w2) ->
                                        withClient(tr("Router ပိတ်နေပါတယ်"), client -> {
                                            client.command("/system/shutdown");
                                            log(tr("Router ပိတ်လိုက်ပါပြီ။"));
                                        }))
                                .setNegativeButton(tr("မပိတ်တော့ပါ"), null).show())
                .setNeutralButton(tr("မလုပ်တော့ပါ"), null).show();
    }

    // ---------------------------------------------------------- active users

    private void showActiveUsers() {
        withClient(tr("သုံးနေသူများ ကြည့်နေပါတယ်"), client -> {
            MikroTikClient.Reply reply = client.command("/ip/hotspot/active/print");
            if (reply.rows.isEmpty()) {
                log(tr("အခု သုံးနေသူ မရှိသေးပါ။"));
                return;
            }
            StringBuilder sb = new StringBuilder();
            sb.append(tr("အခု သုံးနေသူ ")).append(reply.rows.size()).append(tr(" ယောက်\n\n"));
            for (Map<String, String> r : reply.rows) {
                sb.append("• ").append(r.getOrDefault("user", "-"))
                        .append("  ").append(r.getOrDefault("address", "-"))
                        .append(tr("  သုံးချိန် ")).append(r.getOrDefault("uptime", "-"))
                        .append("\n");
            }
            log(sb.toString());
        });
    }
}
