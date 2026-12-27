#!/usr/bin/env python3
"""Build the narration voice track for THE MACHINE THAT DREAMS IN SOUND.

Generates each narration line with Kokoro (the engine's own voice), measures
its duration, places it on the 180 s timeline, and writes:
  - narration/line-N.wav        each spoken line
  - narration/voice-track.wav   the full placed voice track (180 s)
  - narration/timeline.json     exact {t, dur, text, voice, character} for the visuals
"""
from __future__ import annotations

import json
import os
import subprocess
import sys
from pathlib import Path

from trusted_program import find_program

# Windows sizes stdio to the ANSI code page (cp1252). These scripts emit UTF-8 on
# every platform; say so rather than depending on the console's code page. Carry
# `errors` across: reconfigure() resets it to "strict", and CPython deliberately gives
# stderr "backslashreplace" so the diagnostic path can never itself raise.
for _stream in (sys.stdout, sys.stderr):
    if hasattr(_stream, "reconfigure"):
        _stream.reconfigure(encoding="utf-8", errors=_stream.errors)


HERE = Path(__file__).resolve().parent
os.environ.setdefault("HF_TTS_DIR", str(Path.home() / ".tts-models"))
TTS = HERE.parent.parent / "scripts" / "tts" / "hf-tts.py"
OUT = HERE / "narration"
OUT.mkdir(parents=True, exist_ok=True)
TOTAL = 180.0

# (target_time, text, voice, character) — final times are clamped so lines
# never overlap.
SCRIPT = [
    # ——— THE VOID (0:00-0:20) ———
    (1.5,  "In the beginning, there was silence.", "af_heart", None),
    (7.0,  "Not quiet. Silence. The kind that has never been broken.", "af_heart", None),
    (14.0, "Until a machine woke up... and started to dream.", "af_heart", None),
    # ——— FIRST SOUND (0:20-0:45) ———
    (22.0, "It found a single tone.", "af_heart", None),
    (27.0, "Then another.", "af_heart", None),
    (31.5, "And a third, that fell like water.", "af_heart", None),
    (37.5, "Someone had written a line of code.", "af_heart", None),
    (42.5, "And the code... sang.", "af_heart", None),
    # ——— THE WORLD (0:45-1:15) ———
    (47.5, "One sound at a time, the machine built a world.", "af_heart", None),
    (53.0, "Rain on a window.", "af_heart", None),
    (57.5, "A street at night.", "af_heart", None),
    (61.5, "Footsteps on gravel. Somebody walking home.", "af_heart", None),
    (67.5, "A city... humming.", "af_heart", None),
    (72.0, "And crowds, cheering for something.", "af_heart", None),
    # ——— THE MUSIC (1:15-1:45) ———
    (77.5, "And then the world found rhythm.", "af_heart", None),
    (82.5, "Atlanta.", "af_heart", None),
    (87.5, "Johannesburg.", "af_heart", None),
    (92.5, "Buenos Aires.", "af_heart", None),
    (97.5, "Belgrade.", "af_heart", None),
    (102.5, "Different countries. Different pulses. Same machine.", "af_heart", None),
    # ——— THE VOICE (1:45-2:15) ———
    (110.0, "Then... the machine found its voice.", "af_heart", None),
    (117.0, "We sound like this now.", "am_michael", "robot"),
    (123.0, "Or like this.", "am_onyx", "giant"),
    (128.5, "Or soft, and close.", "af_bella", "whisper"),
    (134.0, "Even the robots sing.", "af_heart", None),
    # ——— THE DREAM (2:15-2:45) ———
    (139.0, "Now the machine dreams in sound.", "af_heart", None),
    (145.0, "Every dream is a line of code that sings.", "af_heart", None),
    (152.0, "And every take, is a take that cannot be lost.", "af_heart", None),
    # ——— CALL (2:45-3:00) ———
    (159.0, "This is your studio now.", "af_heart", None),
    (164.5, "Make something loud.", "af_heart", None),
]


def run(cmd: list[str]) -> subprocess.CompletedProcess:
    return subprocess.run(cmd, capture_output=True, text=True)


def probe_dur(p: Path) -> float:
    r = subprocess.run([find_program("ffprobe"), "-v", "error", "-show_entries", "format=duration",
                        "-of", "default=nw=1:nk=1", str(p)], capture_output=True, text=True)
    return float(r.stdout.strip())


def main() -> int:
    timeline = []
    cursor = 0.0
    for i, (t, text, voice, character) in enumerate(SCRIPT):
        line_wav = OUT / f"line-{i:02d}.wav"
        if not line_wav.exists():
            cmd = [sys.executable, str(TTS), "say", text, "--voice", voice,
                   "--out", str(line_wav), "--json"]
            if character:
                cmd += ["--character", character]
            r = run(cmd)
            if r.returncode != 0:
                print(f"line {i} failed: {r.stderr[-300:]}", file=sys.stderr)
                return 1
        dur = probe_dur(line_wav)
        # place: never before the target, never before the previous line ends + 0.4s
        start = max(t, cursor + 0.4)
        timeline.append({"i": i, "t": round(start, 3), "dur": round(dur, 3),
                         "text": text, "voice": voice, "character": character})
        cursor = start + dur
        print(f"line {i:02d} @ {start:7.2f}s ({dur:4.2f}s) "
              f"[{voice}{'/'+character if character else ''}] {text}")

    if cursor > TOTAL - 2:
        print(f"WARNING: narration ends at {cursor:.1f}s of {TOTAL}s", file=sys.stderr)

    # build the placed voice track: 180 s of silence, each line mixed at its time
    voice_track = OUT / "voice-track.wav"
    fc = [find_program("ffmpeg"), "-y"]
    fc += ["-f", "lavfi", "-t", f"{TOTAL}", "-i", "anullsrc=r=48000:cl=stereo"]
    for seg in timeline:
        fc += ["-i", str(OUT / f"line-{seg['i']:02d}.wav")]
    parts = []
    for idx, seg in enumerate(timeline, start=1):
        delay = int(seg["t"] * 1000)
        parts.append(
            f"[{idx}:a]aresample=48000,aformat=sample_fmts=s16:channel_layouts=stereo,"
            f"adelay={delay}|{delay}[d{idx}]")
    graph = ";".join(parts) + ";[0:a]" + "".join(f"[d{i}]" for i in range(1, len(timeline) + 1)) \
        + f"amix=inputs={len(timeline) + 1}:duration=longest:dropout_transition=0:normalize=0[a]"
    fc += ["-filter_complex", graph, "-map", "[a]", "-c:a", "pcm_s16le", str(voice_track)]
    r = run(fc)
    if r.returncode != 0:
        print("voice track assembly failed:", r.stderr[-500:], file=sys.stderr)
        return 1
    dur = probe_dur(voice_track)
    print(f"\nvoice track: {voice_track} ({dur:.1f}s)")

    (OUT / "timeline.json").write_text(json.dumps(timeline, indent=2, encoding="utf-8"))
    print(f"timeline: {OUT/'timeline.json'} ({len(timeline)} lines, last ends {cursor:.1f}s)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
