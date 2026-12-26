#!/usr/bin/env bash
# broad batch render across the whole expanded library — every new SFX family,
# every new BGM style, plus the classic presets, all through the quality gates.
set -uo pipefail
cd /home/z/my-project/hyperframes/skills/sound-design || exit 1
OUT=/tmp/hf-batch
mkdir -p "$OUT"
pass=0; fail=0; failed=()
run() {
  local desc="$1"; shift
  if HF_SC_CACHE=0 node scripts/hf-sc.mjs "$@" >/dev/null 2>&1; then
    pass=$((pass+1))
  else
    fail=$((fail+1)); failed+=("$desc")
    echo "FAIL: $desc"
  fi
}
# new world SFX (one per family)
for s in city_day city_night market_crowd office_amb swamp_night traffic_pass subway_pass \
         avalanche earthquake volcano_rumble tornado landslide rain_window rain_metal_roof \
         rain_forest torch campfire bonfire footsteps_gravel footsteps_wood footsteps_metal \
         footsteps_snow horse_gallop door_creak door_slam door_metal door_elevator airlock \
         match_strike spray_can camera_shutter page_flip coin_drop cash_register phone_ring \
         doorbell clock_chime wind_chime ice_crack glass_clink sword_unsheathe crowd_applause \
         crowd_gasp crowd_murmur crowd_cheer jackhammer power_drill helicopter bubbles; do
  run "sfx $s" sfx "$s" --out "$OUT/$s.wav" --duration 4
done
# new BGM styles (all 21)
for st in trap drill afrobeats amapiano dancehall reggaeton moombahton disco_funk kpop \
          gospel baroque ragtime western koto_japan guzheng_china bollywood balkan_brass \
          klezmer tango cumbia salsa; do
  run "bgm $st" bgm "$st" --out "$OUT/bgm-$st.wav" --duration 18
done
# classics (regression)
for s in whoosh impact_bass_1 lightsaber_hum braam_dark rain crowd_gasp magic_reveal; do
  run "sfx $s (classic)" sfx "$s" --out "$OUT/old-$s.wav" --duration 3
done
for st in cinematic lofi synthwave gamelan_dreams deep_ocean bossa_nova; do
  run "bgm $st (classic)" bgm "$st" --out "$OUT/old-bgm-$st.wav" --duration 16
done
echo "== batch done: $pass ok, $fail failed =="
[ ${#failed[@]} -gt 0 ] && printf 'failed: %s\n' "${failed[@]}"
exit $(( fail > 0 ))
