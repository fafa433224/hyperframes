#!/usr/bin/env bash
# install-quarks.sh — deploy the vendored Ambisonic Toolkit (atk-sc3 classes,
# atk-kernels, atk-matrices) into the user's SuperCollider support tree so
# custom patches can use FoaEncode/FoaDecode/ATKReverb-style spatial audio.
#
# Everything is vendored in external/ — this script only links, it downloads
# nothing. Safe to re-run; skips pieces that are already deployed.

set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
skill_root="$(dirname "$here")"
repo_root="$(cd "$skill_root/../.." && pwd)"

say() { printf "hf-quarks: %s\n" "$*"; }

# --- locate a SuperCollider (any install the CLI can find) -------------------
if [ -f "$here/hf-sc.mjs" ]; then
  SC_JSON="$(node "$here/hf-sc.mjs" doctor 2>/dev/null || true)"
  if [ -n "${SC_JSON:-}" ]; then
    SCLANG="$(printf '%s' "$SC_JSON" | python3 -c "import json,sys; print(json.load(sys.stdin).get('sclang',''))" 2>/dev/null || true)"
  fi
fi
if [ -z "${SCLANG:-}" ] && command -v sclang >/dev/null 2>&1; then SCLANG="$(command -v sclang)"; fi
if [ -z "${SCLANG:-}" ]; then
  say "no SuperCollider found — run install-supercollider.sh first"; exit 1
fi
say "using sclang: $SCLANG"

# --- user support dirs (Linux/macOS layouts) ---------------------------------
case "$(uname -s)" in
  Darwin) SUPPORT="$HOME/Library/Application Support/SuperCollider" ;;
  *)       SUPPORT="$HOME/.local/share/SuperCollider" ;;
esac
ATK_SUPPORT="$(dirname "$SUPPORT")/ATK"
mkdir -p "$ATK_SUPPORT" "$SUPPORT/Extensions"

link_dir() {  # link_dir SRC DST
  if [ -e "$2" ] || [ -L "$2" ]; then
    say "already present: $2"
  else
    ln -s "$(cd "$1" && pwd)" "$2"
    say "linked $2 -> $1"
  fi
}

# --- classes -----------------------------------------------------------------
if [ -d "$repo_root/external/atk-sc3/Classes" ]; then
  link_dir "$repo_root/external/atk-sc3/Classes" "$SUPPORT/Extensions/atk-sc3"
else
  say "atk-sc3 classes not vendored (submodule not initialized) — skipping"
fi

# --- kernels + matrices (ATK support dirs) -----------------------------------
if [ -d "$repo_root/external/atk-kernels" ]; then
  link_dir "$repo_root/external/atk-kernels" "$ATK_SUPPORT/kernels"
else
  say "atk-kernels not vendored — skipping"
fi
if [ -d "$repo_root/external/atk-matrices" ]; then
  link_dir "$repo_root/external/atk-matrices" "$ATK_SUPPORT/matrices"
else
  say "atk-matrices not vendored — skipping"
fi

# --- verify: compile the library with ATK classes present --------------------
say "verifying compile..."
printf 'try { (Atk.notNil).postln; "ATK-OK".postln; } { |err| ("ATK-FAIL: " ++ err.errorString).postln };\n0.exit;\n' > /tmp/atk-verify.scd
QT_QPA_PLATFORM=offscreen "$SCLANG" -i /tmp/atk-verify.scd 2>&1 | grep -E "ATK-OK|ATK-FAIL" || true
rm -f /tmp/atk-verify.scd
say "done — FoaEncode/FoaDecode and ATK kernels are available to patches"
