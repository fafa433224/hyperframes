#!/usr/bin/env bash
# Batch-validate every SFX preset and BGM style through the real CLI.
# Usage: [HF_SC_PREFIX=...] bash scripts/test/batch-render.sh [fast]
#   fast: skip BGM beds, one-shots only
set -u
cd "$(dirname "$0")/.."
OUT=$(mktemp -d)
PASS=0; FAIL=0; FAILED=""

# dynamic catalogs from the engine itself (no hardcoded lists to go stale)
PRESETS=$(node hf-sc.mjs presets --json 2>/dev/null) || {
  echo "presets command failed — SuperCollider not installed?"; exit 1; }
SFX=$(printf '%s' "$PRESETS" | python3 -c "import json,sys; print(' '.join(json.load(sys.stdin)['sfx']))")
BGM=$(printf '%s' "$PRESETS" | python3 -c "import json,sys; print(' '.join(json.load(sys.stdin)['bgm']))")

for n in $BGM; do
  [ "${1:-}" = "fast" ] && continue
  if node hf-sc.mjs bgm "$n" --out "$OUT/bgm-$n.wav" --duration 20 --seed 5 --json >/dev/null 2>&1; then
    PASS=$((PASS+1))
  else
    FAIL=$((FAIL+1)); FAILED="$FAILED bgm:$n"
  fi
done

for n in $SFX; do
  if node hf-sc.mjs sfx "$n" --out "$OUT/sfx-$n.wav" --raw --json >/dev/null 2>&1; then
    d=$(ffprobe -v error -show_entries format=duration -of default=nw=1:nk=1 "$OUT/sfx-$n.wav" 2>/dev/null || echo 0)
    ok=$(python3 -c "print(1 if 0.02 < float('${d:-0}') < 60 else 0)" 2>/dev/null || echo 0)
    if [ "$ok" = "1" ]; then PASS=$((PASS+1)); else FAIL=$((FAIL+1)); FAILED="$FAILED sfx:$n(${d}s)"; fi
  else
    FAIL=$((FAIL+1)); FAILED="$FAILED sfx:$n"
  fi
done

echo "PASS: $PASS  FAIL: $FAIL"
[ -n "$FAILED" ] && { echo "failed:$FAILED"; rm -rf "$OUT"; exit 1; }
echo "all presets render"
rm -rf "$OUT"
