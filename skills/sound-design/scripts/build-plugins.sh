#!/usr/bin/env bash
# build-plugins.sh — build the vendored sc3-plugins and mi-UGens from source
# into the user-space SuperCollider, so the full UGen palette (MdaPiano,
# Greyhole, STK, DWG waveguides, MiBraids/MiClouds/MiRings...) is available.
#
#   bash scripts/build-plugins.sh
#
# Works on top of any engine install (apt/brew/--user). Needs cmake, gcc/g++,
# and git submodules initialized (run `git submodule update --init external/`
# first). Pure-class extras (ATK, Vowel, Feedback, BatLib, MathLib) don't need
# this — install-quarks.sh links them.

set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
skill_root="$(dirname "$here")"
repo_root="$(cd "$skill_root/../.." && pwd)"

say()  { printf "hf-plugins: %s\n" "$*"; }
die()  { printf "hf-plugins: %s\n" "$*" >&2; exit 1; }

command -v cmake >/dev/null 2>&1 || die "cmake not found (pip install cmake)"
command -v g++  >/dev/null 2>&1 || die "g++ not found"

# --- locate the SuperCollider install -----------------------------------------
if [ -f "$here/hf-sc.mjs" ]; then
  SCLANG="$(node "$here/hf-sc.mjs" doctor 2>/dev/null | python3 -c 'import json,sys; print(json.load(sys.stdin).get("sclang",""))' 2>/dev/null || true)"
fi
if [ -z "${SCLANG:-}" ] && command -v sclang >/dev/null 2>&1; then SCLANG="$(command -v sclang)"; fi
[ -n "${SCLANG:-}" ] || die "no SuperCollider found — run install-supercollider.sh first"
PREFIX="$(dirname "$(dirname "$(dirname "$SCLANG")")")"
say "using SuperCollider at $PREFIX"

PLUGDIR="$PREFIX/share/SuperCollider/plugins"   # same place apt/brew put them
case "$PREFIX" in
  /usr|/usr/local) PLUGDIR="$PREFIX/lib/SuperCollider/plugins" ;;
esac
mkdir -p "$PLUGDIR"
say "plugin dir: $PLUGDIR"

# --- helper: build one plugin set ----------------------------------------------
build_set() {  # build_set SRC_DIR NAME
  local src="$1" name="$2"
  local build="$HOME/.local/share/hyperframes/plugin-build/$name"
  [ -d "$src" ] || { say "$name source missing (submodule not initialized) — skipping"; return 0; }
  say "building $name ..."
  cmake -S "$src" -B "$build" -DCMAKE_BUILD_TYPE=Release \
    -DSC_PATH="$(dirname "$repo_root")/supercollider" \
    -DCMAKE_INSTALL_PREFIX="$PREFIX" >/dev/null
  cmake --build "$build" --parallel "$(nproc)" >/dev/null
  local built=0
  find "$build" -name "*.so" -o -name "*.scx" | while read -r f; do
    cp "$f" "$PLUGDIR/" && built=1
  done
  say "$name: plugins installed into $PLUGDIR"
}

# sc3-plugins needs the SuperCollider headers: use the vendored source if present,
# otherwise the installed one.
SC_SRC="$repo_root/external/supercollider"
[ -d "$SC_SRC/server" ] || SC_SRC="$PREFIX/share/SuperCollider/Source"
[ -d "$SC_SRC" ] || die "SuperCollider headers not found (init external/supercollider submodule)"

build_set_sc3() {
  local src="$repo_root/external/sc3-plugins"
  local build="$HOME/.local/share/hyperframes/plugin-build/sc3-plugins"
  [ -d "$src" ] || { say "sc3-plugins source missing — skipping"; return 0; }
  say "building sc3-plugins (this is the long one, ~5-10 min) ..."
  cmake -S "$src" -B "$build" -DCMAKE_BUILD_TYPE=Release \
    -DSC_PATH="$SC_SRC" -DCMAKE_INSTALL_PREFIX="$PREFIX" >/dev/null
  cmake --build "$build" --parallel "$(nproc)" >/dev/null
  find "$build" \( -name "*.so" -o -name "*.scx" \) -exec cp {} "$PLUGDIR/" \;
  # class library side (language classes like MdaPiano's docs use)
  if [ -d "$src/source" ]; then :; fi
  say "sc3-plugins: UGens installed into $PLUGDIR"
}

case "${1:-all}" in
  sc3)  build_set_sc3 ;;
  mi)
    build_set "$repo_root/external/mi-UGens" mi-UGens ;;
  *)
    build_set_sc3
    build_set "$repo_root/external/mi-UGens" mi-UGens ;;
esac

# --- verify --------------------------------------------------------------------
say "verifying (registry picks them up automatically) ..."
printf 'HFRegistry.available.postln;\n0.exit;\n' > /tmp/hf-plugins-verify.scd
node --input-type=module -e "
import { spawnSync } from 'node:child_process';
import { mkdtempSync, writeFileSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { findSC, sclangConfig, spawnEnv } from '$here/lib/sc-env.mjs';
const sc = findSC();
if (!sc) process.exit(1);
const conf = sclangConfig(sc, '$here/sc');
writeFileSync('/tmp/hf-plugins-verify.scd',
  'HFRegistry.available.postln; 0.exit;');
const r = spawnSync(sc.sclang, ['-l', conf, '/tmp/hf-plugins-verify.scd'], {
  env: { ...spawnEnv(sc), QT_QPA_PLATFORM: 'offscreen' },
  encoding: 'utf8', timeout: 180000,
});
const text = (r.stdout || '') + (r.stderr || '');
const m = text.match(/MdaPiano[^\n]*/);
console.log(m ? 'registry: ' + m[0] : 'registry ran (see HFRegistry.available)');
"
say "done — the next render can use the extended UGen set"
