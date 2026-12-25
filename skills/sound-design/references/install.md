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
```

The HFSound engines run on core UGens alone; plugins only add flavors, and the
registry (`HFRegistry.available`) gates every optional voice so nothing ever
fails on a stock install. The ATK is available for agents that want ambisonic
spatialization in custom patches; the vendored classes compile on SC 3.13 and
find their kernels/matrices when deployed with `install-quarks` (below).

```bash
bash scripts/install-quarks.sh   # deploys ATK classes + kernels into the user tree
```
- **--user**: no sudo needed. Downloads the same packages, extracts them into `~/.local/share/hyperframes/sc`, fixes the prefix (qt.conf, webengine resources, LD_LIBRARY_PATH) and writes a marker the CLI reads. Ideal for containers and CI.
- **macOS**: `brew install supercollider` (core UGens; plugins via source if needed). The official app works too — set `HF_SC_PREFIX=/Applications/SuperCollider.app`.
- **Windows**: run the official installer, then `HF_SC_PREFIX=C:/Program Files/SuperCollider-3.13.0`.
- **--source**: builds the vendored `external/supercollider` submodule with the IDE off — `cmake`, `g++` and ~20 minutes. `git submodule update --init --recursive` first.
- Any existing install is found via PATH or `HF_SC_PREFIX`; no install is touched.

## Why it is headless

The renderer never opens an audio device: sclang compiles the patch into an OSC score, scsynth renders it non-real-time (`scsynth -N`) to 48 kHz float, FFmpeg masters it. No JACK, no PulseAudio, no display — safe in Docker, CI and on shared machines.

Determinism: scheduling is fixed-time, the PRNG is seeded, and scsynth's random UGens start from a fixed state — same seed and code, byte-identical render.

## Troubleshooting

| Symptom | Fix |
| --- | --- |
| `SuperCollider not found` | `install`, or set `HF_SC_PREFIX`, or put sclang on PATH; `doctor` prints what it sees |
| `sclang produced no score` | a patch error — the quoted ERROR lines name it; most are the sclang precedence rule (`(x < y) and: { }`) |
| `render failed quality gate: silence gap` | a texture asked for gaps (intended?) — see TEXTURE_PRESETS in the CLI; or events never crossed the -45 dB gate |
| `UGen ... not installed` | scsynth ran without the plugins dir — set `-U` is automatic; check `doctor`'s `plugins` field |
| `ffmpeg` missing | install FFmpeg — only render and normalize need it |
| Slow first render | the class library compiles once per process (~5 s); every later render is fast |
| Wrong pitch for a key | `root` is a frequency: A2 110, C3 130.8, C4 261.6, F#3 185 |
