#!/usr/bin/env bash
# Batch-validate every SFX preset and BGM style through the real CLI.
# Usage: HF_SC_PREFIX=... bash test/batch-render.sh [fast]
set -u
cd "$(dirname "$0")/.."
OUT=$(mktemp -d)
PASS=0; FAIL=0; FAILED=""

BGM_STYLES='cinematic|epic_trailer|orchestral_hybrid|triumphant|uplifting|synthwave|techno|minimal_pulse|lofi|ambient|jazz_lounge|playful|fantasy|chiptune|tension|horror|waltz'

names=$(node hf-sc.mjs presets 2>/dev/null | python3 -c "
import json,sys
d = json.load(sys.stdin)
print(' '.join(d['sfx']))
print(' '.join(d['bgm']))
")

for n in $names; do
  if ! echo "$n" | rg -q '^[a-z0-9_]+$'; then continue; fi
  if echo "$n" | rg -q "^($BGM_STYLES)$"; then
    [ "${1:-}" = "fast" ] && continue
    if node hf-sc.mjs bgm "$n" --out "$OUT/bgm-$n.wav" --duration 20 --seed 5 --json >/dev/null 2>&1; then
      PASS=$((PASS+1))
    else
      FAIL=$((FAIL+1)); FAILED="$FAILED bgm:$n"
    fi
    continue
  fi
  if node hf-sc.mjs sfx "$n" --out "$OUT/sfx-$n.wav" --raw --json >/dev/null 2>&1; then
    d=$(ffprobe -v error -show_entries format=duration -of default=nw=1:nk=1 "$OUT/sfx-$n.wav" 2>/dev/null || echo 0)
    ok=$(python3 -c "print(1 if float('${d:-0}' or 0) > 0.1 else 0)" 2>/dev/null || echo 0)
    if [ "$ok" = "1" ]; then PASS=$((PASS+1)); else FAIL=$((FAIL+1)); FAILED="$FAILED sfx:$n(silent)"; fi
  else
    FAIL=$((FAIL+1)); FAILED="$FAILED sfx:$n"
  fi
done

echo "PASS: $PASS  FAIL: $FAIL"
[ -n "$FAILED" ] && echo "failed:$FAILED"
rm -rf "$OUT"
[ "$FAIL" = "0" ]
