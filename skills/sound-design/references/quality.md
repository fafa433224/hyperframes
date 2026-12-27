# Loudness, gates and the delivery checklist

## What every file carries

| Render      | Default target | True peak | Notes                                               |
| ----------- | -------------- | --------- | --------------------------------------------------- |
| `sfx`       | -18 LUFS       | -1.5 dBTP | one-shots trimmed tight; textures fill `--duration` |
| `bgm`       | -16 LUFS       | -1.5 dBTP | bed level; under voice at ~0.14 volume              |
| `show`      | -14 LUFS       | -1.5 dBTP | full mix for a silent film                          |
| `normalize` | -14 LUFS       | -1.5 dBTP | any file, any source                                |

`--lufs` and `--tp` override; the master is two-pass EBU R128 (linear mode — the sound does not change character, only level).

## The gates (why renders never arrive broken)

Before a file lands it must pass: duration sane; true peak present; no silence gaps (one-shots) or none longer than the texture window; no DC offset; no NaN. Then the master runs, and the MASTERED file is measured again — the reported numbers describe the delivered file, not an intermediate.

## Placing files in a composition

- `<audio data-start=... src="assets/sfx/whoosh.wav">` — one-shots attack at 0:00 of the file, so `data-start` is the hit; one frame after its picture.
- Hits 3-6 dB over the bed: rendered files are loudness-matched, so hit volume 0.5-0.7, soft cues 0.25-0.35.
- Rotate 2-3 seeds of a repeated sound.
- End the music on a bar line with `--fade-out`; the `show` fade ends the film cleanly.
- Check the final render with `npx hyperframes audio <video> --json`: hits where the picture hits, loudness in range. Measured, not heard — say so in the delivery note.
