# Freehand: making any sound, not just picking presets

**The presets are a starting point, not a cage.** The engine renders _SuperCollider_ —
the same language synthesis researchers use. A preset name is one line of code away
from being rebuilt, bent, or replaced entirely. This page is the proof, with
runnable examples.

```bash
node <skill>/scripts/hf-sc.mjs freehand 'CODE' --out file.wav
# or from a file:
node <skill>/scripts/hf-sc.mjs render my-patch.scd --out file.wav
```

Whatever the code produces goes through the same pipeline as every preset:
rendered offline, gated (duration, true peak, DC, silence, NaN), loudness-mastered
to target, re-verified.

## The three levels of freedom

### Level 1 — bend a preset

Every preset takes parameters inline. No new code needed:

```js
HFScore.open(6);
HFSfxSci.event(HFScore.current, 0, \whoosh, (dur: 2.4, pitch: 0.6, intensity: 1, rev: 0.6));
HFScore.current.save;
```

Parameter names and ranges: see `references/sfx.md` and the preset source in
`scripts/sc/HFSfx*.sc` — every preset is 10-40 readable lines.

### Level 2 — schedule the bank by hand

230+ instruments, drums and engines (`presets --kind instruments` lists them).
Compose with them directly — any notes, any timing, any routing:

```js
HFScore.open(12, (reverb: 0.45, delay: 0.2));
// a motif on the formant lead over a gamelan ostinato
[0, 1.5, 2, 3.5].do { |i, t |
        HFScore.current.instr(\hf_formant_lead, t, (freq: [392, 523, 587, 784][i], amp: 0.25, dur: 1.2));
        HFScore.current.instr(\hf_gamelan, t, (freq: [196, 262, 196, 294][i], amp: 0.2, dur: 1));
};
HFScore.current.instr(\hf_kick_trap, 0, (amp: 0.9, freq: 41, decay: 1.4, glide: 2.2));
HFScore.current.save;
```

### Level 3 — define brand-new instruments inline (total freedom)

`HFScore.current.def_` registers a SynthDef you just wrote. This is full
SuperCollider: any UGen, any math, any structure — the score plays it like a
native. This is the answer to "can the agent only pick from a menu?": **no, it
can build the instrument itself.**

```js
HFScore.open(8, (reverb: 0.5, delay: 0.25));
HFScore.current.def_(
        SynthDef(\crystal_bell, { |freq = 660, amp = 0.3, dur = 2, out = 2, revBus = 4,
                        dlyBus = 6, rev = 0.45, dly = 0, gainDb = 0|
                var env = EnvGen.ar(Env.perc(0.004, dur, 1, -3), doneAction: 2);
                var tone = SinOsc.ar(freq) + (SinOsc.ar(freq * 2.756) * 0.4);
                var shimmer = Ringz.ar(Impulse.ar(0), freq * 3.1, dur * 0.9) * 0.3;
                var sig = Pan2.ar((tone + shimmer) * env * 0.5, SinOsc.kr(0.3).range(-0.6, 0.6));
                HFOut.mix(sig, out, revBus, dlyBus, amp, rev, dly, gainDb);
        })
);
[660, 880, 990, 1320].do { |f, i |
        HFScore.current.instr(\crystal_bell, 0.4 + (i * 0.5), (freq: f, dur: 2.5));
};
HFScore.current.save;
```

**Voice contract** for instruments you define: accept `freq, amp, pan, dur, out,
revBus, dlyBus, rev, dly, gainDb` and end with `HFOut.mix(Pan2.ar(sig, pan),
out, revBus, dlyBus, amp, rev, dly, gainDb)` — that routes you into the reverb,
delay and master chain (the studio polish: bass-mono, air exciter, glue,
limiter). See `HFFX.sc` for the exact master chain.

## Beyond instruments: other SuperCollider paradigms

Because `render`/`freehand` is plain SuperCollider, the whole language is in
reach, not just the HFScore API:

**Patterns** (the classic SC sequencer) — build a score with `Pbind` and write it:

```js
var p = Pbind(\instrument, \default, \degree, Pseq([0, 2, 4, 7], inf), \dur, 0.25);
var score = p.asScore(4);
score.writeOSCFile(getenv("HF_OSC_PATH") ? "score.osc", 0, 6);
```

Note: pattern-built scores bypass the HFScore master chain — add your own
outboard polish or keep it raw.

**Quark classes** (installed via `install-quarks.sh`) — Vowel formants,
Fb feedback networks, ATK ambisonics:

```js
// Vowel: sing formants through any source (pure class quark)
HFScore.open(6);
HFScore.current.def_(SynthDef(\vowel_choir, { |freq = 220, amp = 0.3, dur = 4|
        var src = Saw.ar(freq) + Pulse.ar(freq * 0.5, 0.5, 0.3);
        var sig = Formant.ar(src, Vowel(\a, \bass).freqs, Vowel(\a, \bass).bws, Vowel(\a, \bass).amps);
        Out.ar(0, sig * amp * EnvGen.ar(Env.linen(0.5, dur, 1), doneAction: 2));
}));
HFScore.current.instr(\vowel_choir, 0, (freq: 110, dur: 5));
HFScore.current.save;
```

**Buffers and generated audio** — `HFScore.current.allocSamples` fills server
buffers from language-computed arrays (the convolution IRs are built exactly
this way). Anything you can compute in sclang — additive tables, KS strings,
recorded formulas — can become a buffer and be played, granulated or convolved.

**Custom UGen plugins** — sc3-plugins and mi-UGens ship with the engine; when
present, their UGens are usable directly in `def_` definitions (MdaPiano,
Greyhole, DWG\*, MiBraids, ...).

## Guardrails (what still protects you)

- NaN, DC, true-peak, silence-gap and duration gates run on every render —
  a runaway feedback loop fails the build instead of shipping a broken file.
- The EBU R128 master lands every file inside the loudness rules, whatever the
  patch does.
- `--seed` keeps the scheduling (arrangement) reproducible. Stochastic noise
  sources are re-drawn per render — like separate takes of the same performance.

## When to write freehand vs. use presets

- **Presets** cover ~95% of video sound: whooshes, impacts, cities, crowds,
  weather, machines, story beats, and 50 scored music styles.
- **Freehand** is for the sound that doesn't exist yet — a signature motif,
  a hero sound with a specific texture, a toy instrument that carries the
  video's identity. When a video needs to sound like _itself_, build it here.

Start from `examples/` (every file runs as-is), and read
`references/synthesis.md` for the full HFScore API.
