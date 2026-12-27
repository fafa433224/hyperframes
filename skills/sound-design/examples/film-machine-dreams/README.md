# Film example: THE MACHINE THAT DREAMS IN SOUND

A complete 3-minute vertical (1080x1920, 30 fps) social-media film — story,
narration, music, sound design and visuals — produced end to end with this
skill on a low-end CPU, fully offline. It is the reference build for
"score a whole video with the engine":

| Layer                                                               | How                                                                                                                                                                                                                                                            |
| ------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Narration (30 lines, 5 voices incl. robot/giant/whisper characters) | `build-narration.py` → Kokoro TTS (`hf-tts.py say`), placed on the timeline                                                                                                                                                                                    |
| Soundtrack                                                          | `bgm.json` (12 story beats across 10 styles — ambient, minimal_pulse, neon_city, trap, amapiano, tango, balkan_brass, lofi, cinematic, epic_trailer, triumphant) + `cues.json` (37 timed SFX) → `hf-sc.mjs show` → `hf-sc.mjs mix` over the voice with ducking |
| Audio-reactive visuals                                              | `analyze-audio.py` (per-frame RMS/bass/mid/treble + beat onsets) → `template.html` (canvas: skyline, waveform lines, beat grid, rain, confetti, glitch bars — all pure functions of time)                                                                      |
| Render                                                              | `capture.py` (Playwright, `window.seek(t)` per frame, 5400 frames in ~5 min) → `encode-final.sh` (x264 CRF 17 + AAC 192k)                                                                                                                                      |

## Reproduce it

```bash
SK=<SKILL_DIR>/scripts
python3 <SKILL_DIR>/examples/film-machine-dreams/build-narration.py                     # 30 TTS lines -> voice-track.wav (needs install-tts.sh)
node $SK/hf-sc.mjs show --out bed.wav --duration 180 --bgm bgm.json --cues cues.json --seed 7 --raw
node $SK/hf-sc.mjs mix --voice narration/voice-track.wav --bed bed.wav --out final-audio.wav --duck 7
python3 <SKILL_DIR>/examples/film-machine-dreams/analyze-audio.py
python3 <SKILL_DIR>/examples/film-machine-dreams/build-page.py
python3 <SKILL_DIR>/examples/film-machine-dreams/capture.py                              # frames/ (5400 jpg)
bash <SKILL_DIR>/examples/film-machine-dreams/encode-final.sh                            # MACHINE.mp4
```

Change one word in the narration, one cue time, one style in `bgm.json` — and
re-run: the whole film re-renders. That is the point.

## The story (180 s)

THE VOID — a machine wakes in silence → FIRST SOUND — a tone, a chord, water;
"someone had written a line of code, and the code sang" → THE WORLD — rain,
streets, footsteps, a city, crowds → RHYTHM — a genre flight: Atlanta trap,
Johannesburg amapiano, Buenos Aires tango, Belgrade balkan brass → THE VOICE —
the machine speaks (robot / giant / whisper characters) → THE DREAM —
everything at once → MAKE SOMETHING LOUD.
