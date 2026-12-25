# Music: styles, story beats and the whole soundtrack

## One bed for a film

```bash
node <SKILLS_DIR>/sound-design/scripts/hf-sc.mjs bgm cinematic --out assets/bgm/track.wav --duration 96 --seed 11
```

Each style arranges itself over the requested duration — intro, build, peak, outro — with chords, bass, arpeggio, melody and drums entering per section, mastered to -16 LUFS. `--fade-out` (default 2.5 s) ends on a bar-ish decay; the file covers the film with a little ring to spare.

## Styles

| Style | Feel | Drums | Palette |
| --- | --- | --- | --- |
| cinematic | wide, patient, hopeful-melancholic | none | cinematic pads, strings, music box, sub |
| epic_trailer | braams, taiko, supersaw at the peak | taiko | + supersaw lead |
| orchestral_hybrid | strings + harp + piano, big hits | taiko (half-time) | |
| triumphant | major-key brass theme | rock-taiko | brass lead |
| uplifting | bright modern pulse, corporate-explainer | four-on-floor | plucks, saw lead |
| synthwave | neon, wobble bass, wide leads | four-on-floor | |
| techno | dark drive | four-on-floor | neon lead, wobble bass |
| minimal_pulse | restrained tension bed | four-on-floor | shimmer pad, FM lead |
| lofi | warm swing, tape-ish, study-calm | boom-bap | e-piano, vibes |
| ambient | slow shimmer, no pulse | none | shimmer pads, voice pad |
| jazz_lounge | walking bass, brushed ride | swing kit | e-piano, vibes |
| playful | marimba bounce, glockenspiel | backbeat | |
| fantasy | harp arpeggios, choir, wonder | none | harp, glockenspiel, choir |
| chiptune | 8-bit bounce | backbeat | pulse/chip voices |
| tension | pulse, dread, short releases | half-time | |
| horror | dissonant cluster, no pulse | none | hungarian-minor pads, bells |
| waltz | 3/4 music-box dance | none | music box, harp |
| — new or hybrid | copy `examples/bgm-custom.scd` | | |

Pass style overrides with `--params`: `{"bpm":104,"root":196,"scale":"dorian","progression":"lofi","energy":0.8}` (energy 0..1 fixes the arrangement at one level; omit it for the full arc). `root` is a frequency — 110 A2, 220 A3, 261.6 C4 (multiply for other keys).

## Score the story, not just the length

`show` renders the whole soundtrack — bed sections aligned to the story, effects on their frames — into ONE file:

```bash
# cues.json — [{t, name, params?, gain_db?}]
[{"t": 0.4,  "name": "whoosh"},
 {"t": 14.9, "name": "impact_bass_1", "gain_db": -2},
 {"t": 31.0, "name": "riser_impact", "params": {"dur": 2.5}}]

# bgm.json — beats the bed follows: [{start, dur, energy, style?}]
{"beats": [
  {"start": 0,  "dur": 30, "energy": 0.25, "style": "ambient"},
  {"start": 30, "dur": 30, "energy": 0.6,  "style": "cinematic"},
  {"start": 60, "dur": 34, "energy": 1.0,  "style": "epic_trailer"},
  {"start": 94, "dur": 22, "energy": 0.3,  "style": "ambient"}
]}

node <SKILLS_DIR>/sound-design/scripts/hf-sc.mjs show \
  --out assets/soundtrack.wav --duration 116 \
  --cues cues.json --bgm bgm.json --seed 8
```

The bed joins at section boundaries with its own reverb ring; effects land exactly at `t`. Mastered to -14 LUFS (a full mix, no voice). With narration: prefer separate `bgm` at -16 and place voice over it, or run `show --lufs -16` and let the mix duck.

## Levels and sync

- Music under a voice sits around 0.14 volume; silent films run -14 LUFS (`--lufs -14`).
- Cut TO the music: strong section starts are the beats — find them with `npx hyperframes beats`, per `sound.md` "On music".
- `--seed` changes the performance, not the arrangement. Keep a seed per film and every re-render matches the picture.
- For anything the styles can't say, write the arrangement directly — `synthesis.md` (HFBgm.show takes the same beats in code, HFSeq drives each lane by hand).
