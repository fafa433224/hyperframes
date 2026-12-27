# Install, headless details and troubleshooting

## What gets installed

sclang + scsynth + the SCClassLibrary + the sc3-plugins UGen set (Debian/Ubuntu; brew and source builds land core + whatever plugins the platform ships). The skill adds no binaries to the repo — `install` puts SuperCollider on the machine, everything else lives in this folder:

```
scripts/hf-sc.mjs            the CLI (doctor/sfx/bgm/show/render/presets/normalize/install)
scripts/lib/sc-env.mjs       finds any install (PATH, brew, app bundle, extracted prefix)
scripts/lib/quality.mjs      FFmpeg probes + EBU R128 mastering (the gates)
scripts/sc/*.sc              the HFSound class library (instruments, drums, FX, theory, SFX, BGM)
scripts/install-supercollider.sh   apt / brew / no-root / source
scripts/fetch-debs.py        the no-root path: extracts distro packages into a user prefix
```

## Install paths

```bash
node <SKILLS_DIR>/sound-design/scripts/hf-sc.mjs install          # apt (needs sudo) or brew
node <SKILLS_DIR>/sound-design/scripts/hf-sc.mjs install --user   # NO ROOT: user-space extract
```

- **apt (Debian/Ubuntu)**: `supercollider sc3-plugins` from the distro repo — the exact path this skill is tested on.

## Vendored optional libraries (external/)

The repo vendors full upstreams as submodules — nothing to download at render
time, everything available offline:

```
external/supercollider    SuperCollider 3.13.0 source (the --source build path)
external/sc3-plugins      the plugin UGen set (Mda, DWG, Josh, MCLD, STK...)
external/mi-UGens         Mutable Instruments ports (Clouds, Rings, Braids...)
external/atk-sc3          Ambisonic Toolkit classes (first-order spatial audio)
external/atk-kernels       ATK reverb/encoder kernels (FOA)
external/atk-matrices      ATK decoder matrices (FOA)
external/Vowel             formant synthesis quark (Vowel(\a, \bass) on any source)
external/Feedback          feedback-network quark (Fb, Fb1_O... — loops the graph forbids)
external/BatLib            live-coding utilities (StageLimiter, Executor...)
external/MathLib           math extensions (Sum3, interpolation, distributions)
```

The HFSound engines run on core UGens alone; plugins only add flavors, and the
registry (`HFRegistry.available`) gates every optional voice so nothing ever
fails on a stock install. The ATK, Vowel, Feedback, BatLib and MathLib are
available for custom patches (see `references/freehand.md`); the pure-class
quarks compile on SC 3.13 and deploy with `install-quarks` (below).

```bash
bash <SKILL_DIR>/scripts/install-quarks.sh   # ATK classes + kernels + Vowel/Feedback/BatLib/MathLib
bash <SKILL_DIR>/scripts/build-plugins.sh    # optional: compile sc3-plugins + mi-UGens from source
bash <SKILL_DIR>/scripts/install-tts.sh      # optional: the Kokoro voice (Kokoro-82M ONNX int8)
```

- **Kokoro TTS**: `pip install --user kokoro-onnx` + 142 MB of models into
  `~/.local/share/hyperframes/tts/`. Pure CPU, ~1x realtime on one core,
  no GPU, Apache-2.0 — deliberately the only TTS, for low-end machines.
  Full guide: `references/tts.md`.
- **--user**: no sudo needed. Downloads the same packages, extracts them into `~/.local/share/hyperframes/sc`, fixes the prefix (qt.conf, webengine resources, LD_LIBRARY_PATH) and writes a marker the CLI reads. Ideal for containers and CI.
- **macOS**: `brew install supercollider` (core UGens; plugins via source if needed). The official app works too — set `HF_SC_PREFIX=/Applications/SuperCollider.app`.
- **Windows**: run the official installer, then `HF_SC_PREFIX=C:/Program Files/SuperCollider-3.13.0`.
- **--source**: builds the vendored `external/supercollider` submodule with the IDE off — `cmake`, `g++` and ~20 minutes. `git submodule update --init --recursive` first.
- Any existing install is found via PATH or `HF_SC_PREFIX`; no install is touched.

## Why it is headless

The renderer never opens an audio device: sclang compiles the patch into an OSC score, scsynth renders it non-real-time (`scsynth -N`) to 48 kHz float, FFmpeg masters it. No JACK, no PulseAudio, no display — safe in Docker, CI and on shared machines.

Determinism: scheduling is fixed-time and the language PRNG is seeded, so the
arrangement (notes, hits, variation choices) is reproducible for a given seed.
Stochastic server UGens (WhiteNoise and friends) draw fresh numbers per
render — two renders of the same score are two takes of the same performance,
never two different arrangements.

## Troubleshooting

| Symptom                                   | Fix                                                                                                            |
| ----------------------------------------- | -------------------------------------------------------------------------------------------------------------- |
| `SuperCollider not found`                 | `install`, or set `HF_SC_PREFIX`, or put sclang on PATH; `doctor` prints what it sees                          |
| `sclang produced no score`                | a patch error — the quoted ERROR lines name it; most are the sclang precedence rule (`(x < y) and: { }`)       |
| `render failed quality gate: silence gap` | a texture asked for gaps (intended?) — see TEXTURE_PRESETS in the CLI; or events never crossed the -45 dB gate |
| `UGen ... not installed`                  | scsynth ran without the plugins dir — set `-U` is automatic; check `doctor`'s `plugins` field                  |
| `ffmpeg` missing                          | install FFmpeg — only render and normalize need it                                                             |
| Slow first render                         | the class library compiles once per process (~5 s); every later render is fast                                 |
| Wrong pitch for a key                     | `root` is a frequency: A2 110, C3 130.8, C4 261.6, F#3 185                                                     |
