# Kokoro TTS: the voice layer (Kokoro-82M, CPU, low-end friendly)

One TTS option, chosen deliberately: **Kokoro-82M in ONNX int8 form** — 82M
parameters, ~1x realtime on a single CPU core, 142 MB of downloads, no GPU, no
torch, no services. It is the quality-per-watt champion for low-end machines,
and it is Apache-2.0. Nothing else is bundled, nothing else is needed.

```bash
bash <SKILL_DIR>/scripts/install-tts.sh                 # once: pip package + 142 MB models
python3 <SKILL_DIR>/scripts/tts/hf-tts.py doctor        # verify
python3 <SKILL_DIR>/scripts/tts/hf-tts.py say "Hello from your video engine." --voice af_heart --out hello.wav
python3 <SKILL_DIR>/scripts/tts/hf-tts.py voices        # all voices
```

## Voices

Kokoro v1.0 ships 20+ English voices (US/UK, male/female) plus Spanish, French,
Hindi, Italian, Japanese, Portuguese, Chinese — `voices` lists them with
accent labels. Good starting points:

| voice        | character                          |
| ------------ | ---------------------------------- |
| `af_heart`   | warm female narrator (the default) |
| `af_bella`   | bright, energetic female           |
| `am_michael` | grounded male narrator             |
| `am_onyx`    | deep male                          |
| `bm_george`  | UK male, documentary feel          |
| `bf_emma`    | UK female, crisp                   |

## Scripts: narration and dialogue

A script is a JSON list of segments; each segment can use its own voice, speed,
pause, character and gain — this is how you cut dialogue:

```json
[
  { "text": "In the beginning, there was silence.", "voice": "af_heart" },
  { "text": "Or was there?", "voice": "am_onyx", "pause": 0.6 },
  { "text": "Nobody knew. Not even the machines.", "voice": "af_heart", "speed": 0.95 }
]
```

```bash
python3 <SKILL_DIR>/scripts/tts/hf-tts.py say --script story.json --out narration.wav
```

Long texts are split at sentence boundaries automatically, with natural pauses
between chunks (tune with `--pause`).

## Character voices

Post-FX chains (pure ffmpeg — no extra deps) that recolor any voice:

```bash
python3 <SKILL_DIR>/scripts/tts/hf-tts.py say "You dare enter my domain." --voice am_onyx \
  --character giant --out giant.wav
```

| character  | effect                                      |
| ---------- | ------------------------------------------- |
| `deep`     | darker, bigger voice                        |
| `giant`    | enormous and distant, with a room behind it |
| `chipmunk` | small and fast                              |
| `radio`    | AM radio band                               |
| `phone`    | telephone band                              |
| `robot`    | ring-modulated machine voice                |
| `whisper`  | airy and close                              |
| `alien`    | metallic, otherworldly                      |

Characters work per-segment too (`{"text": ..., "character": "robot"}`), so a
cast can mix normal and processed voices.

## Mixing the voice over music (the listening-quality move)

Narration never sits on top of a music bed by accident — `hf-sc mix` polishes
the voice (rumble cut, de-ess, presence lift), sidechain-ducks the bed under
every phrase, and masters the result:

```bash
node <SKILL_DIR>/scripts/hf-sc.mjs show --out bed.wav --duration 60 --bgm bgm.json --cues cues.json
python3 <SKILL_DIR>/scripts/tts/hf-tts.py say --script story.json --out voice.wav
node <SKILL_DIR>/scripts/hf-sc.mjs mix --voice voice.wav --bed bed.wav --out final-audio.wav --duck 6
```

From Python: `sd.say(...)`, `sd.voices()` and `sd.mix(...)` in
`bindings/python/hf_sc.py`.

## Where the models live, and how it works

- Models: `~/.local/share/hyperframes/tts/` (override with `HF_TTS_DIR`)
  — `kokoro-v1.0.int8.onnx` (114 MB) + `voices-v1.0.bin` (28 MB)
- Runtime: onnxruntime CPU via the `kokoro-onnx` pip package
- Output: mastered 48 kHz WAV, two-pass EBU R128 (`--lufs`, default -16 for
  standalone voice), true-peak ceiling `--tp`
- G2P: `phonemizer` + espeak-ng data (install script handles it)

## Quality notes

- Speed (`--speed 1.0..1.3`) changes pacing without pitch artifacts.
- For a warmer read, prefer `--speed 0.95` on the narrator voice.
- Digits and abbreviations read better expanded ("twenty twenty-six", not
  "2026") in the current G2P.
