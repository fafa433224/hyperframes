# Sound effects: the catalog

Render one with:

```bash
node <SKILLS_DIR>/sound-design/scripts/hf-sc.mjs sfx whoosh --out assets/sfx/whoosh.wav
node <SKILLS_DIR>/sound-design/scripts/hf-sc.mjs sfx riser_impact --out assets/sfx/riser.wav --seed 4
node <SKILLS_DIR>/sound-design/scripts/hf-sc.mjs sfx rain --out assets/sfx/rain.wav --duration 12
```

Output is always 48 kHz stereo WAV, mastered to -18 LUFS by default (`--lufs` to change; `-16..-12` for sounds that must punch). Textures (`rain`, `fire`, `ocean`…) take `--duration` and fill it; one-shots are trimmed tight so the attack lands at 0:00 of the file.

##

## The creative expansion (new presets)

Beyond the classic catalog, these were added for cinematic and story work:

| Group           | Presets                                                                                                                                                                           |
| --------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Trailer         | `braam_dark`, `swoosh_bass`, `downlifter`, `tape_stop`, `vinyl_spinback`, `riser_tape`, `riser_orchestral`, `sub_drop_long`, `shockwave`                                          |
| Impacts         | `impact_metal`, `impact_wood`, `impact_glass` (glass = shards + glass-harp ring)                                                                                                  |
| Sci-fi hardware | `lightsaber_hum`, `lightsaber_clash`, `warp_jump`, `tractor_beam`, `plasma_field`, `cloaking`, `hover_bike`, `force_push`, `energy_shield`, `power_core`                          |
| Emotional       | `magic_reveal`, `sparkle_cascade`, `memory_glitch`, `heartbeat_soft`, `heartbeat_fast`, `time_freeze`, `dream_entry`, `whisper_shimmer`, `sad_fall`, `hero_land`, `soul_choir_sw` |

These use the new engines — spectral freeze for `time_freeze`, grain shimmer for
`whisper_shimmer`, the vocoder choir for `soul_choir_sw` — so they sound designed,
not beeped. All take the common params (`dur`, `amp`, `pan`, `seed`, `gain_db`).

## Common params

| Param       | Meaning                                                | Typical   |
| ----------- | ------------------------------------------------------ | --------- |
| `amp`       | character of the preset, 0..1                          | 0.3-0.8   |
| `dur`       | length for timed sounds (risers, textures)             | 0.3-8     |
| `pitch`     | tonal center multiply (0.5 lower, 2 higher)            | 0.5-2     |
| `intensity` | density / grit                                         | 0.4-1     |
| `freq`      | base frequency for tonal presets (blips, drops, bells) | 200-4000  |
| `pan`       | stereo position -1..1                                  | -0.5..0.5 |

Pass with `--params`: `--params '{"pitch":0.7,"amp":0.8}'`. Every preset also answers `--seed N` (deterministic variation — different seed, different take of the same sound).

## Catalog

Names resolve the same as the bundled library (a `whoosh` cue works from either source). Check `node <SKILL_DIR>/scripts/hf-sc.mjs presets` for the live list; the groups:

| Group                 | Presets                                                                                                                                                                                                                                                                                                            |
| --------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Transitions & impacts | whoosh, whoosh_short, whoosh_cinematic, whoosh_reverse, riser, riser_impact, impact, impact_bass_1, impact_bass_2, hit_sparkle, boom, sub_drop, braam, slam, sweep_down                                                                                                                                            |
| UI & tech             | click, click_soft, tap, tick, pop, blip, beep_soft, boop, ping, chime, notification, success, error, confirm, cancel, toggle, keystroke, key_press, typing                                                                                                                                                         |
| Sci-fi                | laser, laser_soft, zap, teleport, portal, scanner, sonar, radio_static, radio_blip, geiger, hyperspace, forcefield, power_up, power_down, energy_charge, emp, alarm, alarm_soft, thruster, engine, servo, robot_beep, droid_chatter, computer_boot, data_stream                                                    |
| Nature & ambience     | wind, wind_gust, rain, thunder_distant, thunder_crack, water_drop, splash, stream, ocean, fire, crickets, birds, leaves, space_ambience, cave_drip                                                                                                                                                                 |
| Musical & story       | musicbox_gliss, harp_gliss, bell_temple, bell_church, gong, sword_swing, sword_clash, magic, magic_cast, sparkle, twinkle, heartbeat, clock_tick, suspense, dream, glitch_1, glitch_2, glitch_3, pop_bubble, balloon, punch, slide_whistle, boing, ricochet, splat, camera, step_sand, footstep, whale, alien_call |

## The world layer (places, people, foley)

The layer a story video actually lives in — inhabited places, weather on
surfaces, handled objects, people in a room. Textures take `--duration`;
composites take `steps`/`dur` params.

| Group             | Presets                                                                                                                                                                                                                                                                                                                                                                          |
| ----------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Cities & places   | `city_day`, `city_night`, `traffic_pass`, `subway_pass`, `train_pass`, `market_crowd`, `office_amb`, `swamp_night`                                                                                                                                                                                                                                                               |
| Disasters         | `avalanche`, `earthquake`, `volcano_rumble`, `tornado`, `landslide`                                                                                                                                                                                                                                                                                                              |
| Weather surfaces  | `rain_window`, `rain_metal_roof`, `rain_forest` (vs classic `rain`)                                                                                                                                                                                                                                                                                                              |
| Fire              | `torch`, `campfire`, `bonfire` (vs classic `fire`)                                                                                                                                                                                                                                                                                                                               |
| Footsteps & foley | `footsteps_gravel`, `footsteps_wood`, `footsteps_metal`, `footsteps_snow`, `horse_gallop`, `door_creak`, `door_slam`, `door_metal`, `door_elevator`, `airlock`, `match_strike`, `spray_can`, `camera_shutter`, `page_flip`, `coin_drop`, `cash_register`, `phone_ring`, `doorbell`, `clock_chime` (`strikes` param), `wind_chime`, `ice_crack`, `glass_clink`, `sword_unsheathe` |
| Crowds            | `crowd_applause`, `crowd_gasp`, `crowd_murmur`, `crowd_cheer` (`energy` param)                                                                                                                                                                                                                                                                                                   |
| Machines          | `jackhammer`, `power_drill`, `helicopter` (`near` param), `bubbles` (`rate` param)                                                                                                                                                                                                                                                                                               |

Example — a city day under a rainy window:

```bash
node <SKILL_DIR>/scripts/hf-sc.mjs sfx city_day --out sfx/city.wav --duration 10
node <SKILL_DIR>/scripts/hf-sc.mjs sfx footsteps_gravel --out sfx/steps.wav --params '{"steps": 7}'
```

And when the story needs a sound none of these cover — invent it in code:
`references/freehand.md`.

## Placement (the part that sells it)

- One frame after its picture, never before (`sound.md` rules the details). One-shots attack at file 0:00, so `data-start` IS the hit.
- Rotate takes: same cue, `--seed 1/2/3` — the same whoosh every cut reads as a template.
- Hits sit 3-6 dB over the bed: rendered files are loudness-normalized, so mix by volume 0.5-0.7 for hits, 0.25-0.35 for soft ones.
- Under narration, prefer soft palettes (`click_soft`, `tick`, `wind` at low volume) and let the bed duck (`/media-use` mixing).
- For a film, prefer one `show` render over many small files — see `music.md`.

## When a preset is close but not right

- Too bright/dark: `pitch` (0.6 mellow, 1.4 tight).
- Too big: `amp` down, or a softer neighbor (impact -> `boom` -> `sub_drop`).
- Not it at all: copy the nearest example from `examples/sfx-tour.scd` into the project, edit the graph, `render` it — `synthesis.md` covers the API.
