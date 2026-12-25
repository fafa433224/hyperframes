# Writing custom patches: the HFScore API

A patch is a SuperCollider file the CLI renders offline. The contract is small: open a score, schedule voices, save. Everything a preset can do, the API can.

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

// one effect, landing at 12.0
HFSfx.event(HFScore.current, 12.0, \sparkle, (pitch: 1.2));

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

Keys: piano (MdaPiano when sc3-plugins is installed), epiano, organ, music_box, bell, marimba, vibraphone, glockenspiel, pluck, harp. Strings/pads: strings, pad_warm, pad_cinematic, pad_shimmer, choir, voice_oo. Bass: bass_sub, bass_synth, bass_pluck, bass_808, wobble_bass. Leads: lead_saw, lead_supersaw, lead_fm, lead_square, neon, brass, chip. Percussion: kick, kick_punch, kick_808, snare, snare_rock, snare_808, clap, hat_closed, hat_open, ride, crash, tom, rim, cowbell, shaker, taiko, sidestick (all names as `hf_*`).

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
- The catalog is the source of truth: `node scripts/hf-sc.mjs presets`.
