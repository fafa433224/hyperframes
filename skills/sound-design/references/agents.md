# Agents: using this skill from any CLI tool (Claude Code, Codex, Antigravity, Cursor, Gemini CLI, ...)

The sound-design skill is a plain CLI + plain files. **Any** coding agent that
can run shell commands can use the whole thing — no plugin, no MCP server, no
IDE integration required. This page is the 3-minute on-ramp from any agent's
point of view.

## One-time setup (per machine)

```bash
cd <your-repo>     # the hyperframes checkout
node <SKILL_DIR>/scripts/hf-sc.mjs install        # SuperCollider (headless)
node <SKILL_DIR>/scripts/hf-sc.mjs selftest      # end-to-end check (~30 s)
bash <SKILL_DIR>/scripts/install-quarks.sh      # optional: ATK, Vowel,
                                                          # Feedback, BatLib, MathLib
bash <SKILL_DIR>/scripts/install-tts.sh          # optional: Kokoro voice
```

`doctor` reports what's missing; `selftest` proves the engine end to end.

## The whole engine in five commands

```bash
SK=<SKILL_DIR>/scripts

node $SK/hf-sc.mjs sfx whoosh --out sfx.wav                 # one effect (230+ names)
node $SK/hf-sc.mjs bgm trap --out bgm.wav --duration 90     # scored music bed (50 styles)
node $SK/hf-sc.mjs show --out mix.wav --duration 90 \
     --cues cues.json --bgm bgm.json                        # full soundtrack in one file
node $SK/hf-sc.mjs freehand 'HFScore.open(4); ...' --out x.wav   # ANY SuperCollider
node $SK/hf-sc.mjs mix --voice v.wav --bed mix.wav --out final.wav  # voice-over master
```

Every command: offline render -> quality gates -> EBU R128 mastering -> verify.
Add `--json` for machine-readable output. Identical requests are cached.

**Listing what exists**: `presets` (JSON) — SFX names, BGM styles, instruments.
**Not just presets**: `freehand` runs arbitrary SuperCollider — the agent can
invent instruments (`references/freehand.md`). **Voice**: `scripts/tts/hf-tts.py`
(`references/tts.md`).

## Language bindings

- **Python**: `bindings/python/hf_sc.py` — `SoundDesign().sfx(...)`, `.bgm(...)`,
  `.show(...)`, `.freehand(...)`, `.mix(...)`, `.say(...)`, `.presets()`.
- **Anything else** (Rust, Go, Ruby, ...): `subprocess` the CLI with `--json`.

## The audio contract (what you can rely on)

- SFX -18 LUFS / BGM -16 / full mix & voice-over mix -14, true peak <= -1.5 dBTP
  (`--lufs`/`--tp` override). These land inside the HyperFrames audio rules,
  so exports never get flagged.
- Gates: duration, true peak, DC, silence gaps, NaN — a broken render fails
  loudly instead of shipping.
- `--seed N` reproduces an arrangement; stochastic noise takes differ per
  render (two takes of the same performance).

## Placement rules (from the HyperFrames audio guides)

- One-shots start their attack at 0:00 of the file — place a cue one frame
  after its picture action, not before.
- SFX sit ~4 dB over the bed (`cueGain` in the engine computes it).
- Keep `show` as the default for film scoring: one soundtrack file that
  follows the story's energy instead of N unrelated stems.

## Where the knowledge lives

| Want                           | Read                                                 |
| ------------------------------ | ---------------------------------------------------- |
| Effects catalog + placement    | `references/sfx.md`                                  |
| Music styles + arrangement     | `references/music.md`                                |
| Custom patches / total freedom | `references/freehand.md` + `references/synthesis.md` |
| Voice (Kokoro)                 | `references/tts.md`                                  |
| Install / troubleshooting      | `references/install.md` + `references/quality.md`    |
| Full agent workflow for video  | `hyperframes/references/sound.md`                    |
