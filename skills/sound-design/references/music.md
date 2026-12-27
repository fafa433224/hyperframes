# Music: styles, story beats and the whole soundtrack

## One bed for a film

```bash
node <SKILLS_DIR>/sound-design/scripts/hf-sc.mjs bgm cinematic --out assets/bgm/track.wav --duration 96 --seed 11
```

Each style arranges itself over the requested duration — intro, build, peak, outro — with chords, bass, arpeggio, melody and drums entering per section, mastered to -16 LUFS. `--fade-out` (default 2.5 s) ends on a bar-ish decay; the file covers the film with a little ring to spare.

## Styles

| Style             | Feel                                     | Drums                 | Palette                                     |
| ----------------- | ---------------------------------------- | --------------------- | ------------------------------------------- |
| cinematic         | wide, patient, hopeful-melancholic       | none                  | cinematic pads, strings, music box, sub     |
| epic_trailer      | braams, taiko, supersaw at the peak      | taiko                 | + supersaw lead                             |
| orchestral_hybrid | strings + harp + piano, big hits         | taiko (half-time)     |                                             |
| triumphant        | major-key brass theme                    | rock-taiko            | brass lead                                  |
| uplifting         | bright modern pulse, corporate-explainer | four-on-floor         | plucks, saw lead                            |
| synthwave         | neon, wobble bass, wide leads            | four-on-floor         |                                             |
| techno            | dark drive                               | four-on-floor         | neon lead, wobble bass                      |
| minimal_pulse     | restrained tension bed                   | four-on-floor         | shimmer pad, FM lead                        |
| lofi              | warm swing, tape-ish, study-calm         | boom-bap              | e-piano, vibes                              |
| ambient           | slow shimmer, no pulse                   | none                  | shimmer pads, voice pad                     |
| jazz_lounge       | walking bass, brushed ride               | swing kit             | e-piano, vibes                              |
| playful           | marimba bounce, glockenspiel             | backbeat              |                                             |
| fantasy           | harp arpeggios, choir, wonder            | none                  | harp, glockenspiel, choir                   |
| chiptune          | 8-bit bounce                             | backbeat              | pulse/chip voices                           |
| tension           | pulse, dread, short releases             | half-time             |                                             |
| horror            | dissonant cluster, no pulse              | none                  | hungarian-minor pads, bells                 |
| waltz             | 3/4 music-box dance                      | none                  | music box, harp                             |
| gamelan_dreams    | slendro-tuned ombak metallophones        | hand drums            | gamelan pairs, kalimba (microtuned)         |
| maqam_lament      | hijaz-tuned ney-ish lament, drone bass   | none                  | flute lead, sitar, choir (microtuned)       |
| celtic_myth       | bowed drones, tin-whistle flight         | djembe/woodblock      | bowed strings, flute                        |
| post_rock         | wordless crescendo worship               | half-time + swells    | bowed swells into supersaw                  |
| neon_city         | tape-warped vaporwave                    | slow boom-bap         | e-piano, vibes, FM lead                     |
| industrial        | metal hits, formant aggression           | breakbeat             | grain stutter, dub bass                     |
| cosmic_drift      | just-intonation cathedral granular       | none                  | grain shimmer, spectral shimmer, vocode pad |
| tribal_epic       | taiko + djembe procession                | hand drums            | gamelan, choir, brass                       |
| bossa_nova        | nylon strings on a warm evening          | bossa rim/shaker/ride | KS-string chords, flute                     |
| crystal_cave      | glass-harp light, water drops            | none                  | glass harp, water drops, celesta            |
| deep_ocean        | sub drone, whale-song sweeps             | none                  | grain pad, formant whale, spectral shimmer  |
| retro_horror      | analog dread, theremin scream            | half-time             | theremin lead, bells                        |
| trap              | 808 glide subs, hat rolls, dark shimmer  | trap (16th hats)      | 808 bass, FM lead, bells                    |
| drill             | sliding 808s, sliding synths             | drill                 | grain stutter, FM lead                      |
| afrobeats         | rolling marimba optimism                 | afrobeat rim/shaker   | marimba, flute                              |
| amapiano          | log-drum bounce, organ chords            | amapiano              | log drum, e-piano, FM lead                  |
| dancehall         | skanking digital roots                   | dembow                | plucks, FM lead                             |
| reggaeton         | dembow heat                              | dembow                | marimba, FM lead                            |
| moombahton        | slow-burn dembob synth storm             | dembow                | dub bass, supersaw                          |
| disco_funk        | wah bass, open hats, strings             | disco                 | pluck bass, vibes, saw lead                 |
| kpop              | punch-pop, strings under supersaw        | kpop                  | brass-tinged pop stack                      |
| gospel            | organ + choir hymn swell                 | gospel + tambourine   | organ, choir, voice pad                     |
| baroque           | meantone plucks and counterpoint         | none                  | pluck ensemble, flute                       |
| ragtime           | swung piano rag                          | backbeat + swing      | piano, pluck bass                           |
| western           | KS-string dust, whistle flute            | none                  | bowed strings, flute                        |
| koto_japan        | slendro koto plucks, temple blocks       | hand drums            | plucks, taiko, woodblocks                   |
| guzheng_china     | pentatonic harp glissandi                | none                  | harp arps, flute                            |
| bollywood         | sitar/sitar over dhol tabla              | bhangra               | sitar, strings, dhol, tabla                 |
| balkan_brass      | hungarian-minor brass circus             | balkan + tambourine   | brass leads                                 |
| klezmer           | accordion + clarinet-style lament        | balkan                | organ, flute                                |
| tango             | piano + bandoneon-style formant          | none                  | formant lead, piano, strings                |
| cumbia            | guira shimmer, surf organ                | cumbia                | organ, flute, congas                        |
| salsa             | montuno e-piano, tumbao                  | salsa clave           | e-piano, flute                              |
| — new or hybrid   | copy `examples/bgm-custom.scd`           |                       |                                             |

### Microtuning and the reverb engine

Some styles bend the pitch grid itself. `--params '{"tuning":"slendro"}'` retunes any
style onto gamelan slendro/pelog, maqam sets (hijaz, bayati, kurd, nahawand), just
intonation, or N-tone equal temperaments (edo17/19/24). The microtuned styles use
their tuning by default.

`--params '{"reverbEngine":"conv"}'` (or `"engine":"conv"`) swaps the comb reverb for
the **generated-IR convolution engine**: hall/chamber/plate/cave/cathedral impulse
responses synthesized in the language from seeded noise (no IR files), prepared for
PartConv entirely inside the offline score. Pick the room with `--params '{"ir":"cave"}'`.
Convolution styles (crystal_cave, deep_ocean, cosmic_drift) ask for it by default.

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
