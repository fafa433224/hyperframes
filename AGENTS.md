# AGENTS.md

Guidance for **every** AI coding agent working in this repository — Claude Code
(CLAUDE.md), OpenAI Codex, Google Antigravity, Gemini CLI, Cursor, Windsurf,
Zed, Aider, and anything else that reads instructions and runs commands.

## What this repository is

HyperFrames: an open-source AI video editor — write HTML, render MP4. You edit
footage, create and remake videos as code. The `skills/` tree teaches agents
how to work inside it; the packages contain the Studio app, the CLI and the
render engine.

This fork adds a complete, offline **sound layer**: `skills/sound-design`
— pure-code SFX/BGM (SuperCollider rendered headless), the world layer
(cities, crowds, weather, foley), 50 scored music styles, freehand synthesis
(any patch, any UGen, custom instruments defined inline), studio mastering,
and a CPU voice (Kokoro TTS). Everything a social-media video's audio needs,
with zero downloads at render time and zero licences.

## First commands to run when touching audio

```bash
node skills/sound-design/scripts/hf-sc.mjs doctor      # is the engine installed?
node skills/sound-design/scripts/hf-sc.mjs selftest    # end-to-end proof (~30 s)
node skills/sound-design/scripts/hf-sc.mjs presets     # the whole catalog (JSON)
```

If `doctor` says missing: `node skills/sound-design/scripts/hf-sc.mjs install`
(headless, no audio device needed; `--user` for no-root machines).
Optional extras: `scripts/install-quarks.sh` (ATK/Vowel/Feedback/BatLib/MathLib
class libraries) and `scripts/install-tts.sh` (the Kokoro voice).

## The sound layer at a glance

| Task                                          | Command (run from repo root)                                                               |
| --------------------------------------------- | ------------------------------------------------------------------------------------------ |
| One effect on an action                       | `node skills/sound-design/scripts/hf-sc.mjs sfx NAME --out f.wav`                          |
| A music bed                                   | `... bgm STYLE --out f.wav --duration S` (trap, amapiano, lofi, tango, ... 50 styles)      |
| Whole soundtrack (bed + timed cues, one file) | `... show --out f.wav --duration S --cues cues.json --bgm bgm.json`                        |
| Any SuperCollider the story needs             | `... freehand 'CODE' --out f.wav`                                                          |
| Voice-over (Kokoro TTS)                       | `python3 skills/sound-design/scripts/tts/hf-tts.py say "..." --voice af_heart --out v.wav` |
| Voice over music, ducked + mastered           | `... mix --voice v.wav --bed bed.wav --out final.wav`                                      |
| Parallel batch                                | `... batch jobs.json --jobs 2`                                                             |

Catalogs, params, placement rules, custom-patch API and the voice guide:
`skills/sound-design/references/` (`sfx.md`, `music.md`, `freehand.md`,
`synthesis.md`, `tts.md`, `agents.md`, `install.md`, `quality.md`).
Start from `skills/sound-design/examples/` — every file runs as-is.

Guarantees: every render is gated (duration / true peak / DC / silence / NaN)
and EBU R128-mastered (SFX -18, BGM -16, mixes -14 LUFS, <= -1.5 dBTP).

## Working in this repo (the non-audio parts)

- Rendering video and the full agent workflow: start from `CLAUDE.md`, then
  `skills/hyperframes/references/` and the docs for the part you're touching
  (`packages/`).
- Tests: `npm test` at the root; skills are also smoke-tested by
  `scripts/test-skills-fresh.sh`.
- Conventional commits; small, described changes.

## Python access

`bindings/python/hf_sc.py` — `SoundDesign()` with typed methods for every
command above (`sfx`, `bgm`, `show`, `freehand`, `mix`, `say`, `presets`).
Any language can also subprocess the CLI with `--json`.
