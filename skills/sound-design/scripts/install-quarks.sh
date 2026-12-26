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

# --- pure-class quarks (no compilation, link the whole repo) ------------------
# Vowel: formant synthesis on any source (Vowel(\a, \bass) + Formant)
# Feedback: Nathan Ho's feedback-defer UGens (Fb, Fb1_O, ...) — build feedback
#           networks that the synth graph normally forbids
# BatLib:  stage utilities (StageLimiter, Executor, ...) live coders lean on
# MathLib: math extensions (Sum3/Sum4, interpolation, distributions)
for quark in Vowel Feedback BatLib MathLib; do
  if [ -d "$repo_root/external/$quark" ] && ls "$repo_root/external/$quark"/*.quark >/dev/null 2>&1; then
    link_dir "$repo_root/external/$quark" "$SUPPORT/Extensions/$quark"
  else
    say "$quark not vendored (submodule not initialized) — skipping"
  fi
done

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

# --- verify: compile the library with the quarks present ---------------------
say "verifying compile (ATK + Vowel + Feedback + BatLib + MathLib)..."
quark_scd="$(mktemp /tmp/quarks-verify-XXXX.scd)"
cat > "$quark_scd" <<'SCD'
try {
  var missing = List.new;
  [\Atk, \Vowel, \Fb, \StageLimiter, \Sum3].do { |sym|
    sym.asClass.isNil.if { missing.add(sym) } };
  missing.isEmpty.if { "QUARKS-OK".postln } { ("QUARKS-MISSING: " ++ missing).postln };
} { |err| ("QUARKS-FAIL: " ++ err.errorString).postln };
0.exit;
SCD
# run the check through the same environment discovery the render CLI uses
node --input-type=module -e "
import { spawnSync } from 'node:child_process';
import { findSC, sclangConfig, spawnEnv } from '$here/lib/sc-env.mjs';
const scdFile = process.argv[1];
const sc = findSC();
if (!sc) { console.log('QUARKS-FAIL: no SuperCollider found'); process.exit(1); }
const conf = sclangConfig(sc, '$here/sc');
const r = spawnSync(sc.sclang, ['-l', conf, scdFile], {
  env: { ...spawnEnv(sc), QT_QPA_PLATFORM: 'offscreen' },
  encoding: 'utf8', timeout: 180000,
});
const text = (r.stdout || '') + (r.stderr || '');
const line = text.split(String.fromCharCode(10)).find((l) => l.includes('QUARKS'));
console.log(line || 'QUARKS-FAIL: no verdict (sclang error)');
" "$quark_scd"
rm -f "$quark_scd"
say "done — ATK spatial audio, Vowel formants, Fb feedback nets, BatLib and MathLib are available to patches"
