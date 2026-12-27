# Writing custom patches: the HFScore API

A patch is a SuperCollider file the CLI renders offline. The contract is small: open a score, schedule voices, save. Everything a preset can do, the API can.

## The creative engines (new)

Beyond the classic instrument bank, five engines unlock sounds the old library could not make:

| Engine       | Voices                                                                                                                                                                    | What it is                                                                                                                                                                                             |
| ------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `HFGrain`    | `\hf_grain_cloud`, `\hf_grain_shimmer`, `\hf_grain_pad`, `\hf_grain_stutter`, `\hf_grain_buf`                                                                             | granular clouds, octave shimmer, FM-grain pads, glitch stutters; `HFGrain.attachSource(score, \pad)` synthesizes a GrainBuf source buffer in the language                                              |
| `HFSpectral` | `\hf_spec_shimmer`, `\hf_spec_warp`, `\hf_spec_freeze`, `\hf_spec_vocode`, `\hf_spec_scatter`                                                                             | FFT-domain voices: bin-shifting shimmer, morphing combs, frozen spectra, a vowel-morphing vocoder choir (all core PV UGens)                                                                            |
| `HFPhysical` | `\hf_ks_string`, `\hf_kalimba`, `\hf_glass_harp`, `\hf_steelpan`, `\hf_water_drop`, `\hf_tube_drone`, `\hf_bowed_bar`, `\hf_waterphone`, `\hf_dwg_pluck`, `\hf_dwg_bowed` | Karplus-Strong strings, physical bodies, bowed metal; the DWG voices appear automatically when sc3-plugins waveguides are built in                                                                     |
| `HFSpaces`   | convolution reverb                                                                                                                                                        | `HFScore.open(d, (reverbEngine: \conv, ir: \cave))` — impulse responses generated from seeded noise (hall/chamber/plate/cave/underwater/bright_room/cathedral), prepared for PartConv inside the score |
| `HFTuning`   | any style, any voice                                                                                                                                                      | microtuning: `(tuning: \just)` / `\slendro` / `\pelog` / `\hijaz` / `\bayati` / `\edo17`... retunes chords, arps, bass and melody                                                                      |

The extended bank (orchestral hybrids, world instruments, modern electronic) lives
in the `presets` list: cello, bowed-string section, flute, timpani, tubular bells,
celesta, sitar, gamelan (ombak beating), theremin, 7-voice supersaw, formant lead,
dub bass — plus new percussion: conga, bongo, djembe, woodblock, tambourine, cabasa,
agogo, snare roll.

```bash
node <SKILLS_DIR>/sound-design/scripts/hf-sc.mjs render my-patch.scd --out assets/bgm/cue.wav --duration 32 --json
```

## The shape of a patch

```supercollider
// cue: a lonely robot finds a friend — one custom cue, rendered offline
HFScore.open(24, (reverb: 0.45, delay: 0.2));          // duration, master mix

// a chord of pads, one note per voice
[110, 130.8, 164.8, 220].do { |f, i|
    HFScore.current.instr(\hf_pad_warm, 0.2 + (i * 0.04),
        (freq: f, amp: 0.14, dur: 20, pan: (i - 1.5) * 0.3, rev: 0.5));
};

// a little melody on the e-piano (instrument names from `presets`)
HFBgm.style(HFScore.current, \jazz_lounge, (start: 8, duration: 14, seed: 5));

// one effect, landing at 12.0 (HFSfxSci.event knows the full catalog)
HFSfxSci.event(HFScore.current, 12.0, \sparkle, (pitch: 1.2));

HFScore.current.save;
```

## The pieces

- `HFScore.open(dur, opts)` — opts: `reverb`, `delay` (bus levels 0..1), `drive` (master warmth), `tail` (ring seconds after the last event, default 4).
- `score.instr(name, time, args, gainDb)` — one voice on any instrument. Args per instrument below; routing args (`out`, `rev`, `dly`, `gainDb`, `pan`, `amp`, `dur`) are universal.
- `HFSfx.event(score, time, name, args)` — any preset from the catalog, at sample-accurate times; composite presets schedule themselves.
- `HFSeq.chords / arp / bass / melody / drums` — the sequencer lanes, driven by the same opts the styles use (`bpm`, `root`, `scale`, `progression`, `drums`, `swing`, `density`...).
- `HFBgm.style(score, style, opts)` — a full bed at `start` for `duration`.
- `HFBgm.show(score, beats, opts)` — a bed from `[(start, dur, energy, style), ...]`.
- `HFShow.open(dur)` — wraps a score with `.bgm`, `.cue`, `.cuesJson` (used by the `show` command).

## Instruments (also in `presets`)

Keys: piano (MdaPiano when sc3-plugins is installed), epiano, organ, music*box, bell, marimba, vibraphone, glockenspiel, pluck, harp. Strings/pads: strings, pad_warm, pad_cinematic, pad_shimmer, choir, voice_oo. Bass: bass_sub, bass_synth, bass_pluck, bass_808, wobble_bass. Leads: lead_saw, lead_supersaw, lead_fm, lead_square, neon, brass, chip. Percussion: kick, kick_punch, kick_808, snare, snare_rock, snare_808, clap, hat_closed, hat_open, ride, crash, tom, rim, cowbell, shaker, taiko, sidestick (all names as `hf*\*`).

Common instrument args: `bright` (0..1), `cutoff`/`res` (filter), `detune`, `atk`/`rel` on pads, `ratio`/`index` on FM. Send amounts `rev`/`dly` (0..1) route to the score's buses.

## Graphs: the anti-buzz rules

These are the rules every built-in voice follows — follow them and the sound is clean by construction:

1. **Every voice has an envelope that frees itself** (`doneAction: 2`) — nothing dangles or clicks.
2. **No raw saw/square at full level**: detune a pair, low-pass it, or shape it with an envelope. `lead_supersaw` is the loud-and-clean reference.
3. **Low end is mono-ish**: sub and bass voices stay near center; widen with pads and leads.
4. **Level the chain**: voices peak around 0.3-0.6 pre-master; the master bus (HPF 22 Hz, tilt, soft sat, glue comp, -0.5 dB limiter) does the rest.
5. **Sustained notes need a release**: `dur` drives the envelope; end phrases with `dur` slightly shorter than the next chord.

`HFSeq` and `HFBgm` already humanize timing (±8 ms), velocity and accents, and `HFScore` always prints through the master chain — write musical decisions, not plumbing.

## Debugging

- Render `--raw` to hear the pre-master mix.
- `ERROR` lines from sclang name the missing piece; the most common are un-parenthesized comparisons (`(x < y) and: { ... }` — binary operators all bind left-to-right in sclang) and `var` declarations after statements.
- The catalog is the source of truth: `node <SKILL_DIR>/scripts/hf-sc.mjs presets`.
