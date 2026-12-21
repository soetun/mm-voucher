from pathlib import Path
import os
import re
import shutil
import subprocess
import sys
import time

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "src" / "com" / "mobilemaster" / "voucher"
TEST = ROOT / "test"


def read(path):
    return path.read_text(encoding="utf-8")


src = read(SRC / "MainActivity.java")
plan_src = read(SRC / "PlanLogic.java")
voucher_src = read(SRC / "VoucherLogic.java")
validity_src = read(SRC / "ValidityLogic.java")
readme = read(ROOT / "README.md")
manifest = read(ROOT / "AndroidManifest.xml")
logic_src = src + plan_src + voucher_src + validity_src + readme

# Regression audit: settings dialog must be non-recursive in both themes.
m = re.search(r"private AlertDialog\.Builder dlg\(\) \{(.*?)\n    \}", src, re.S)
assert m, "dlg() not found"
assert "dlg()" not in m.group(1), "dlg() must not call itself"
assert "Theme_Material_Light_Dialog_Alert" in m.group(1)
assert "Theme_Material_Dialog_Alert" in m.group(1)
assert "settingsError(title, e)" in src
assert "installCrashHandler()" in src

# Regression audit: plan/voucher semantics.
for marker in [
    "MMV2 VAL=",
    "MMV2 DEV=1",
    "limit-uptime",
    "limit-bytes-total",
    "shared-users=1",
    'mac-address',
    "expiry_on",
    "ensureValiditySystem",
]:
    assert marker in logic_src, f"missing voucher safety marker: {marker}"
assert "first-login" in logic_src.lower() or "first login" in logic_src.lower()
assert "ON_LOGIN_SCRIPT" in validity_src
assert "CHECKER_SCRIPT" in validity_src

# Calendar scheduler must be gated by the marker, so uptime-only plans are not
# accidentally wall-clock expired.
assert "EXP=" in validity_src
assert "comment" in validity_src

# UI quality guardrails: readable scale, touch targets, and no emoji-only nav.
sizes = [int(n) for n in re.findall(r"\btext\([^()\n]*?,\s*(\d+)\s*,", src)]
sizes += [int(n) for n in re.findall(r"\.setTextSize\((\d+)\)", src)]
assert sizes and max(sizes) <= 20, f"text too big: {max(sizes)}"
assert "dp(44)" in src
nav_match = re.search(r'String\[\] navIcons = \{(.*?)\};', src, re.S)
assert nav_match, "navigation icons not found"
assert not re.search(r'[\U0001F300-\U0001FAFF]', nav_match.group(1)), "emoji navigation remains"
assert 'String[] navLabels' in src
assert '"ပင်မ"' in src and '"ဘောက်ချာ"' in src

# Existing settings surface must remain available.
for handler in [
    "accountDialog", "identityDialog", "salesDialog", "languageDialog",
    "routerSettingsDialog", "loadBalanceDialog", "shareProtectionDialog",
    "bypassDialog", "clientIsolationDialog", "remoteAccessDialog",
    "cloudDialog", "printVouchers", "printSettingsDialog", "portalDialog",
    "dataUsageDialog", "topologyDialog", "darkModeDialog", "routerConnectDialog",
    "hotspotSetupDialog", "logDialog", "aboutDialog", "shutdownDialog",
]:
    assert f"void {handler}(" in src, f"missing handler {handler}"

print("STATIC AUDIT PASS: expiry, data cap, MAC binding, UI guardrails")

# Desktop JVM tests are optional on a source-only checkout. Prefer repository
# tools, then PATH; skip only when neither JDK is present.
jdk = ROOT / "tools" / "jdk17" / "bin"
javac = jdk / ("javac.exe" if os.name == "nt" else "javac")
java = jdk / ("java.exe" if os.name == "nt" else "java")
if not javac.exists():
    found = shutil.which("javac")
    javac = Path(found) if found else None
if not java.exists():
    found = shutil.which("java")
    java = Path(found) if found else None

if javac is None or not javac.exists() or java is None or not java.exists():
    print("JVM TESTS SKIPPED: JDK 17 not installed; CI will run them.")
    sys.exit(0)

classes = TEST / "classes"
classes.mkdir(parents=True, exist_ok=True)
java_sources = [
    SRC / "MikroTikClient.java", SRC / "DiscoveryLogic.java",
    SRC / "PlanLogic.java", SRC / "PortalThemes.java",
    SRC / "VoucherLogic.java", SRC / "ValidityLogic.java",
    SRC / "SalesLedger.java",
    SRC / "EscPosLogic.java",
    TEST / "com" / "mobilemaster" / "voucher" / "UnitTest.java",
    TEST / "TestClient.java",
]
r = subprocess.run(
    [str(javac), "-encoding", "UTF-8", "-d", str(classes)]
    + [str(p) for p in java_sources], capture_output=True, text=True
)
print(r.stdout, r.stderr)
assert r.returncode == 0, "test compile failed"
r = subprocess.run(
    [str(java), "-cp", str(classes), "com.mobilemaster.voucher.UnitTest"],
    capture_output=True, text=True
)
print(r.stdout, r.stderr)
assert r.returncode == 0 and "UNIT TESTS PASS" in r.stdout, "unit tests failed"

for mode, port in [("modern", 18731), ("legacy", 18732)]:
    mock = subprocess.Popen(
        [sys.executable, str(TEST / "mock_router.py"), mode, str(port)],
        stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True,
    )
    time.sleep(1)
    r = subprocess.run(
        [str(java), "-cp", str(classes), "TestClient", str(port)],
        capture_output=True, text=True, timeout=30,
    )
    print(f"--- {mode} java stdout ---\n{r.stdout}")
    print(f"--- {mode} java stderr ---\n{r.stderr}")
    try:
        out, _ = mock.communicate(timeout=5)
    except subprocess.TimeoutExpired:
        mock.kill()
        out, _ = mock.communicate()
    print(f"--- {mode} mock ---\n{out}")
    assert r.returncode == 0 and "TEST PASS" in r.stdout, mode

print("ALL MOCK TESTS PASS")
