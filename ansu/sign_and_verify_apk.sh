#!/usr/bin/env sh
# Jamiah Muhammadia Badaria — Clean APK Strip, Align, Sign & Integrity Verification Helper
# Works with Android SDK build-tools (preferred) or portable ansu/tools/apksigner.jar (Java required).
# Produces clean v2+v3 signed APKs for minSdk >= 24 with ZERO stale META-INF JAR signature entries.
set -eu

if [ "$#" -lt 2 ]; then
  echo "Usage: $0 <input-apk> <output-apk>"
  echo "Optional env vars: KEYSTORE_PATH, KEY_ALIAS, STORE_PASSWORD, KEY_PASSWORD"
  exit 1
fi

INPUT_APK="$1"
OUTPUT_APK="$2"
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"

if [ ! -f "$INPUT_APK" ]; then
  echo "ERROR: Input APK not found: $INPUT_APK" >&2
  exit 1
fi

KS="${KEYSTORE_PATH:-$ROOT_DIR/debug.keystore}"
ALIAS="${KEY_ALIAS:-androiddebugkey}"
STORE_PASS="${STORE_PASSWORD:-android}"
KEY_PASS="${KEY_PASSWORD:-android}"

if [ ! -f "$KS" ]; then
  echo "ERROR: Keystore not found: $KS" >&2
  exit 1
fi

SDK_BT=""
if [ -n "${ANDROID_SDK_ROOT:-}" ] && [ -d "$ANDROID_SDK_ROOT/build-tools" ]; then
  SDK_BT="$(find "$ANDROID_SDK_ROOT/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n 1)"
fi

CLEAN_TMP="$(mktemp -u /tmp/jmb_clean_XXXXXX.apk)"
ALIGNED_TMP="$(mktemp -u /tmp/jmb_aligned_XXXXXX.apk)"
trap 'rm -f "$CLEAN_TMP" "$ALIGNED_TMP" "$OUTPUT_APK.idsig"' EXIT

echo "[1/6] Stripping any previous META-INF signature entries..."
if command -v python3 >/dev/null 2>&1; then
  python3 - "$INPUT_APK" "$CLEAN_TMP" <<'PY'
import sys, zipfile

src, dst = sys.argv[1], sys.argv[2]
sig_exts = (".sf", ".rsa", ".dsa", ".ec")
removed = []
seen = set()

with zipfile.ZipFile(src, "r") as zin, zipfile.ZipFile(dst, "w", allowZip64=True) as zout:
    for info in zin.infolist():
        name_lower = info.filename.lower()
        is_old_sig = name_lower.startswith("meta-inf/") and (
            name_lower == "meta-inf/manifest.mf"
            or (name_lower.count("/") == 1 and name_lower.endswith(sig_exts))
        )
        if is_old_sig:
            removed.append(info.filename)
            continue
        if info.filename in seen:
            raise SystemExit(f"ERROR: Duplicate ZIP entry detected: {info.filename}")
        seen.add(info.filename)
        out_info = zipfile.ZipInfo(info.filename, date_time=info.date_time)
        out_info.compress_type = info.compress_type
        out_info.external_attr = info.external_attr
        out_info.internal_attr = info.internal_attr
        out_info.create_system = info.create_system
        out_info.flag_bits = info.flag_bits & ~0x08  # clear data descriptor flag for clean alignment
        zout.writestr(out_info, zin.read(info.filename), compress_type=info.compress_type)

print(f"Removed old signature entries: {removed}")
PY
else
  cp "$INPUT_APK" "$CLEAN_TMP"
  echo "WARN: python3 not found; copying APK directly without stripping old META-INF signatures."
fi

if [ -n "$SDK_BT" ] && [ -x "$SDK_BT/zipalign" ]; then
  echo "[2/6] Aligning APK (4-byte & 16 KB page alignment)..."
  "$SDK_BT/zipalign" -f -P 16 4 "$CLEAN_TMP" "$ALIGNED_TMP"
else
  echo "[2/6] WARN: zipalign not found on this machine; copying APK without re-alignment."
  cp "$CLEAN_TMP" "$ALIGNED_TMP"
fi

echo "[3/6] Signing APK cleanly (v2 + v3 for minSdk 24+) with $KS (alias: $ALIAS)..."
if [ -n "$SDK_BT" ] && [ -x "$SDK_BT/apksigner" ]; then
  "$SDK_BT/apksigner" sign \
    --min-sdk-version 24 \
    --ks "$KS" --ks-key-alias "$ALIAS" \
    --ks-pass "pass:$STORE_PASS" --key-pass "pass:$KEY_PASS" \
    --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled true \
    --out "$OUTPUT_APK" "$ALIGNED_TMP"
else
  java -jar "$SCRIPT_DIR/tools/apksigner.jar" sign \
    --min-sdk-version 24 \
    --ks "$KS" --ks-key-alias "$ALIAS" \
    --ks-pass "pass:$STORE_PASS" --key-pass "pass:$KEY_PASS" \
    --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled true \
    --out "$OUTPUT_APK" "$ALIGNED_TMP"
fi

echo "[4/6] Verifying ZIP integrity..."
unzip -tq "$OUTPUT_APK"

echo "[5/6] Verifying APK signature..."
if [ -n "$SDK_BT" ] && [ -x "$SDK_BT/apksigner" ]; then
  "$SDK_BT/apksigner" verify --verbose --print-certs "$OUTPUT_APK"
else
  java -jar "$SCRIPT_DIR/tools/apksigner.jar" verify --verbose --print-certs "$OUTPUT_APK"
fi

echo "[6/6] Verifying alignment and manifest metadata..."
if [ -n "$SDK_BT" ] && [ -x "$SDK_BT/zipalign" ]; then
  "$SDK_BT/zipalign" -c 4 "$OUTPUT_APK"
  "$SDK_BT/zipalign" -c -P 16 4 "$OUTPUT_APK"
fi
if [ -n "$SDK_BT" ] && [ -x "$SDK_BT/aapt2" ]; then
  "$SDK_BT/aapt2" dump badging "$OUTPUT_APK" | grep -E "package:|minSdkVersion|targetSdkVersion|uses-feature|native-code|launchable-activity|application-label:"
fi

sha256sum "$OUTPUT_APK" 2>/dev/null || shasum -a 256 "$OUTPUT_APK"
echo "SUCCESS: Verified installable APK written to $OUTPUT_APK"
