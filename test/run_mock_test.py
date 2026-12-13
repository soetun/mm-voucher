import subprocess, sys, time, os, re
base = os.path.expanduser('~/workspace/mobile-master-voucher')
# --- v3.5 settings-crash regression audit ---
# v3.4 dlg() called itself in light mode -> StackOverflowError on
# every Settings tap. Guard against that class of bug returning.
src = open(base + '/src/com/mobilemaster/voucher/MainActivity.java',
           encoding='utf-8').read()
m = re.search(r'private AlertDialog\.Builder dlg\(\) \{(.*?)\n    \}',
              src, re.S)
assert m, 'dlg() not found'
assert 'dlg()' not in m.group(1), 'dlg() must not call itself: ' + m.group(1)
assert 'Theme_Material_Light_Dialog_Alert' in m.group(1), 'light dialog theme'
assert 'Theme_Material_Dialog_Alert' in m.group(1), 'dark dialog theme'
rows = re.findall(r'menuRow\(\w+Card,', src)
assert len(rows) == 24, f'settings rows {len(rows)}'
for handler in ['accountDialog', 'identityDialog', 'salesDialog',
                'languageDialog', 'routerSettingsDialog', 'loadBalanceDialog',
                'shareProtectionDialog', 'bypassDialog',
                'clientIsolationDialog', 'remoteAccessDialog', 'cloudDialog',
                'printVouchers', 'printSettingsDialog', 'portalDialog',
                'dataUsageDialog', 'topologyDialog', 'darkModeDialog',
                'routerConnectDialog', 'hotspotSetupDialog', 'logDialog',
                'aboutDialog', 'shutdownDialog']:
    assert f'void {handler}(' in src, f'missing settings handler {handler}'
assert 'settingsError(title, e)' in src, 'menuRow crash guard'
assert 'installCrashHandler()' in src, 'uncaught crash handler'
assert 'BG = Color.rgb(243, 246, 251)' in src, 'light palette reset'
print(f'SETTINGS AUDIT PASS rows={len(rows)} dlg-nonrecursive light+dark')

# --- v3.7 create vouchers screen audit ---
for need in ['ဘောက်ချာ ထုတ်မယ်','ပလန် (User group)','Login အမျိုးအစား',
             'ဘောက်ချာ Code တခုတည်း','Username + Password သီးခြား',
             'အရေအတွက်','Code အမျိုးအစား','ဂဏန်းပဲ','စာလုံးနဲ့ ဂဏန်း',
             'စာလုံးပဲ','Code အရှည်','4 လုံး','6 လုံး','8 လုံး','10 လုံး',
             'ထုတ်ပြီးရင် Print ထုတ်မယ်','openCreateVouchers',
             'startCreateVouchers','createCancelled','Version 4.0']:
    assert need in src, f'create screen missing {need}'
for q in ['10, 50, 100, 500']:
    assert q in src, 'quick quantity buttons'
assert 'newVoucherDialog' not in src, 'old create dialog should be gone'
print('CREATE VOUCHERS AUDIT PASS')

# --- v3.8 bluetooth printer audit ---
for need in ['printerDialog','Printer ချိတ်ဆက်ရန်','Test Print ထုတ်မယ်',
             'BLUETOOTH_CONNECT','createRfcommSocketToServiceRecord',
             'EscPosLogic.rasterChunks','printer_paper_mm',
             'printVouchersAndroid','pendingPrintAfterChooser']:
    assert need in src, f'printer missing {need}'
assert 'v -> printerDialog()' in src, 'settings printer row opens chooser'
assert src.count('markPrinted(codesToMark)') == 1, 'mark only on BT success'
man = open(base + '/AndroidManifest.xml').read()
for need in ['BLUETOOTH_CONNECT','maxSdkVersion="30"',
             'versionCode="24"','versionName="4.0"']:
    assert need in man, f'manifest missing {need}'
print('PRINTER AUDIT PASS')

# --- v3.9 voucher-page print + selectable designs audit ---
for need in ['printFromVoucherPage', 'designDialog', 'designPreviewBitmap',
             'voucher_design', 'selectedDesign', '🖨 Print', '🎨 ဒီဇိုင်း',
             'ဘောက်ချာ ဒီဇိုင်း', 'ABC123', 'EscPosLogic.receiptLines',
             'DESIGN_COMPACT', 'DESIGN_BIG_CODE', 'DESIGN_BORDER']:
    assert need in src, f'v3.9 missing {need}'
assert 'ဘောက်ချာထုတ်", TEAL' not in src, 'old ambiguous print label gone'
# no silent random-20 fill anywhere
assert 'lastCodes.size() >= 20' not in src, 'silent print fill must be gone'
assert 'မသုံးရသေး ဘောက်ချာ " + unused.size()' in src, 'confirm unused count'
esc = open(base + '/src/com/mobilemaster/voucher/EscPosLogic.java',
           encoding='utf-8').read()
for need in ['ပုံမှန်', 'ကျစ်လစ်', 'Code ကြီး', 'ဘောင်ကတ်',
             'clampDesign', 'receiptLines']:
    assert need in esc, f'escpos design missing {need}'
print('VOUCHER PRINT + DESIGN AUDIT PASS')

# --- v4.0 compact typography + grouping audit ---
# Text scale: titles <=18, body/buttons/fields 14, meta 12; only
# icons/counts may reach 19-20. Nothing above 20sp on main screens.
sizes = [int(n) for n in re.findall(r'\btext\([^()\n]*?,\s*(\d+)\s*,', src)]
sizes += [int(n) for n in re.findall(r'\.setTextSize\((\d+)\)', src)]
assert sizes and max(sizes) <= 20, f'text too big: {max(sizes)}'
for title in ['"Mobile Master", 18', '"ဘောက်ချာများ", 18',
              '"ဖောက်သည်များ", 18', '"ဘောက်ချာ ထုတ်မယ်", 18',
              '"ဆက်တင်များ", 18']:
    assert title in src, f'page title not 18sp: {title}'
assert src.count('b.setTextSize(14);') >= 2, 'buttons 14sp'
assert 'e.setTextSize(14);' in src, 'fields 14sp'
assert 'dp(44)' in src, 'touch targets >=44dp kept'
for grp in ['groupHeader("Router / Hotspot")',
            'groupHeader("ရောင်းချမှု / ဖောက်သည်")',
            'groupHeader("Printer")', 'groupHeader("Portal / Login")',
            'groupHeader("App")', 'groupHeader("Router အချက်အလက်")',
            'groupHeader("အရေအတွက်")', 'အမြန် လုပ်ဆောင်ချက်',
            'sectionLabel("ပလန်နှင့် Login")',
            'sectionLabel("အရေအတွက်နှင့် Code")']:
    assert grp in src, f'v4.0 group missing {grp}'
# printer group stays together: connect/design/print-settings rows
pi = src.index('groupHeader("Printer")')
assert pi < src.index('Printer ချိတ်ဆက်ရန်', pi) \
    < src.index('ဘောက်ချာ ဒီဇိုင်း', pi) \
    < src.index('ထုတ်မည့် ဆက်တင်များ', pi), 'printer group order'
print(f'TYPOGRAPHY + GROUPING AUDIT PASS maxText={max(sizes)}sp rows={len(rows)}')


java = base + '/tools/jdk17/bin/java'
javac = base + '/tools/jdk17/bin/javac'
os.makedirs(base + '/test/classes', exist_ok=True)
r = subprocess.run([javac, '-encoding', 'UTF-8', '-d', base + '/test/classes',
    base + '/src/com/mobilemaster/voucher/MikroTikClient.java',
    base + '/src/com/mobilemaster/voucher/DiscoveryLogic.java',
    base + '/src/com/mobilemaster/voucher/PlanLogic.java',
    base + '/src/com/mobilemaster/voucher/PortalThemes.java',
    base + '/src/com/mobilemaster/voucher/VoucherLogic.java',
    base + '/src/com/mobilemaster/voucher/EscPosLogic.java',
    base + '/test/com/mobilemaster/voucher/UnitTest.java',
    base + '/test/TestClient.java'], capture_output=True, text=True)
print(r.stdout); print(r.stderr)
assert r.returncode == 0, 'test compile failed'
r = subprocess.run([java, '-cp', base + '/test/classes',
    'com.mobilemaster.voucher.UnitTest'], capture_output=True, text=True)
print(r.stdout); print(r.stderr)
assert r.returncode == 0 and 'UNIT TESTS PASS' in r.stdout, 'unit tests failed'
for mode, port in [('modern', 18731), ('legacy', 18732)]:
    mock = subprocess.Popen([sys.executable, base+'/test/mock_router.py', mode, str(port)],
                            stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
    time.sleep(1)
    r = subprocess.run([java, '-cp', base+'/test/classes', 'TestClient', str(port)],
                       capture_output=True, text=True, timeout=30)
    print(f'--- {mode} java stdout ---'); print(r.stdout)
    print(f'--- {mode} java stderr ---'); print(r.stderr)
    print('java exit', r.returncode)
    try:
        out, _ = mock.communicate(timeout=5)
    except subprocess.TimeoutExpired:
        mock.kill(); out, _ = mock.communicate()
    print(f'--- {mode} mock ---'); print(out)
    assert r.returncode == 0 and 'TEST PASS' in r.stdout, mode
print('ALL MOCK TESTS PASS')
