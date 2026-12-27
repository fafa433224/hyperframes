#!/usr/bin/env python3
"""hf-tts.py — Kokoro TTS for HyperFrames videos (voice, narration, characters).

Kokoro-82M in ONNX int8 form: 82M parameters, runs comfortably on a low-end
CPU (~1x realtime on one core), no GPU, no network after install, Apache-2.0.
This CLI turns text into mastered 48 kHz WAVs the same way hf-sc treats sound:
deterministic, gated, loudness-normalized, and usable from any agent or language.

  python3 hf-tts.py say "Hello world" --voice af_heart --out hello.wav
  python3 hf-tts.py say --script story.json --out narration.wav
  python3 hf-tts.py voices
  python3 hf-tts.py doctor

script JSON (segments; the narration/dialogue form):
  [
    {"text": "In the beginning, there was silence.", "voice": "af_heart"},
    {"text": "Or was there?", "voice": "am_michael", "pause": 0.8},
    {"text": "Nobody knew.", "voice": "af_heart", "speed": 0.95, "gain_db": -2}
  ]

character voices (post-FX over the raw Kokoro voice, pure ffmpeg):
  deep | giant | chipmunk | radio | phone | robot | whisper | alien
  e.g. --character giant   makes a voice sound enormous and distant
"""
from __future__ import annotations

import argparse
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
import urllib.request
from pathlib import Path

from trusted_program import find_program

# Windows sizes stdio to the ANSI code page (cp1252). These scripts emit UTF-8 on
# every platform; say so rather than depending on the console's code page. Carry
# `errors` across: reconfigure() resets it to "strict", and CPython deliberately gives
# stderr "backslashreplace" so the diagnostic path can never itself raise.
for _stream in (sys.stdout, sys.stderr):
    if hasattr(_stream, "reconfigure"):
        _stream.reconfigure(encoding="utf-8", errors=_stream.errors)


MODELS = {
    # the int8 ONNX build of Kokoro v1.0 — 114 MB, CPU-friendly, low-end target
    "model": ("kokoro-v1.0.int8.onnx",
              "https://github.com/thewh1teagle/kokoro-onnx/releases/download/model-files-v1.1/kokoro-v1.0.int8.onnx"),
    "voices": ("voices-v1.0.bin",
               "https://github.com/thewh1teagle/kokoro-onnx/releases/download/model-files-v1.1/voices-v1.0.bin"),
}


def tts_dir() -> Path:
    return Path(os.environ.get("HF_TTS_DIR", Path.home() / ".local/share/hyperframes/tts"))


def model_path(kind: str) -> Path:
    name = MODELS[kind][0]
    return tts_dir() / name


# ---------------------------------------------------------------- install ----

def ensure_models(verbose: bool = True) -> None:
    tts_dir().mkdir(parents=True, exist_ok=True)
    for kind, (name, url) in MODELS.items():
        dest = tts_dir() / name
        if dest.exists() and dest.stat().st_size > 1_000_000:
            continue
        if verbose:
            print(f"hf-tts: downloading {name} ({kind}) ...", file=sys.stderr)
        tmp = dest.with_suffix(".part")
        with urllib.request.urlopen(url) as r, open(tmp, "wb") as f:
            shutil.copyfileobj(r, f)
        tmp.rename(dest)
        if verbose:
            print(f"hf-tts: {name} ready ({dest.stat().st_size / 1e6:.0f} MB)", file=sys.stderr)


def kokoro():
    from kokoro_onnx import Kokoro  # lazy: doctor can report without loading
    return Kokoro(str(model_path("model")), str(model_path("voices")))


# ------------------------------------------------------------------ audio ----

def run_ffmpeg(args: list[str]) -> subprocess.CompletedProcess:
    return subprocess.run([find_program("ffmpeg"), "-hide_banner", "-nostdin", *args],
                          capture_output=True, text=True)


def probe(path: Path) -> dict:
    r = subprocess.run(
        [find_program("ffprobe"), "-v", "error", "-show_entries",
         "format=duration", "-of", "default=nw=1:nk=1", str(path)],
        capture_output=True, text=True)
    try:
        dur = float(r.stdout.strip())
    except ValueError:
        dur = 0.0
    return {"duration": dur}


# character post-processing chains (pure ffmpeg, no extra deps)
CHARACTERS: dict[str, str] = {
    # darker, bigger voice
    "deep": "asetrate=44100*0.88,aresample=48000,atempo=1.136,equalizer=f=180:t=q:w=1.2:g=2",
    # a giant far away: deep + long echo
    "giant": ("asetrate=44100*0.82,aresample=48000,atempo=1.22,"
              "equalizer=f=140:t=q:w=1:g=3,aecho=0.7:0.6:120:0.25"),
    "chipmunk": "asetrate=44100*1.18,aresample=48000,atempo=0.847",
    # AM radio band
    "radio": "highpass=f=400,lowpass=f=3400,equalizer=f=1800:t=q:w=2.5:g=6,acompressor=threshold=0.06:ratio=6",
    # telephone band
    "phone": "highpass=f=300,lowpass=f=3200,equalizer=f=1500:t=q:w=2:g=4",
    # ring-modulated machine voice
    "robot": "aeval='val(0)*sin(2*PI*55*t)|val(1)*sin(2*PI*55*t)':c=stereo,equalizer=f=900:t=q:w=1.4:g=-3",
    # airy, close whisper
    "whisper": "highpass=f=500,equalizer=f=4000:t=q:w=1.5:g=5,volume=0.8,acompressor=threshold=0.02:ratio=4",
    # metallic otherworldly
    "alien": "asetrate=44100*1.07,aresample=48000,atempo=0.935,equalizer=f=2500:t=q:w=2:g=6,aecho=0.5:0.4:45:0.18",
}

G2P_LANGS = {"en-us", "en-gb"}


def synthesize_segment(text: str, voice: str, speed: float, lang: str,
                       character: str | None, out: Path, lufs: float, tp: float) -> Path:
    """Render one segment to a mastered wav; returns its path."""
    k = kokoro()
    audio, sr = k.create(text, voice=voice, speed=speed, lang=lang)
    raw = out.with_suffix(".raw.wav")
    import soundfile as sf
    sf.write(str(raw), audio, sr)

    stage = raw
    if character and character in CHARACTERS:
        fx = out.with_suffix(".fx.wav")
        r = run_ffmpeg(["-y", "-i", str(stage), "-af", CHARACTERS[character],
                        "-ar", "48000", str(fx)])
        if r.returncode != 0:
            raise RuntimeError(f"character FX failed: {r.stderr[-400:]}")
        stage.unlink(missing_ok=True)
        stage = fx

    # two-pass EBU R128 to target, same contract as hf-sc
    m = run_ffmpeg(["-i", str(stage), "-af",
                    f"loudnorm=I={lufs}:TP={tp}:LRA=11:print_format=json", "-f", "null", "-"])
    mm = re.search(r"\{[\s\S]*\}", m.stderr or "")
    if mm:
        try:
            meas = json.loads(mm[0])
        except json.JSONDecodeError:
            meas = None
    if meas and meas.get("input_i"):
        chain = (f"loudnorm=I={lufs}:TP={tp}:LRA=11:measured_I={meas['input_i']}:"
                 f"measured_TP={meas['input_tp']}:measured_LRA={meas['input_lra']}:"
                 f"measured_thresh={meas['input_thresh']}:offset={meas['target_offset']}:"
                 f"linear=true:print_format=none")
    else:
        chain = f"loudnorm=I={lufs}:TP={tp}:LRA=11:print_format=none"
    r = run_ffmpeg(["-y", "-i", str(stage), "-af",
                    f"{chain},alimiter=limit={10 ** (tp / 20) * 0.985:.5f}:level=false:attack=1:release=20",
                    "-ar", "48000", "-c:a", "pcm_s16le", str(out)])
    if r.returncode != 0:
        raise RuntimeError(f"mastering failed: {r.stderr[-400:]}")
    stage.unlink(missing_ok=True)
    return out


# ------------------------------------------------------------------ main ----

def split_sentences(text: str, cap: int = 280) -> list[str]:
    """Kokoro is happiest under ~500 chars; split on sentence ends."""
    parts = re.split(r"(?<=[.!?…])\s+", text.strip())
    out: list[str] = []
    for p in parts:
        while len(p) > cap:
            cut = p.rfind(" ", 0, cap)
            out.append(p[: cut if cut > 40 else cap])
            p = p[(cut if cut > 40 else cap):].lstrip()
        if p:
            out.append(p)
    return out or [text]


def cmd_say(args) -> int:
    segments: list[dict] = []
    if args.script:
        src = Path(args.script)
        if not src.exists():
            print(f"hf-tts: no script at {args.script}", file=sys.stderr)
            return 1
        data = json.loads(src.read_text(encoding="utf-8"))
        if isinstance(data, str):
            segments = [{"text": data}]
        else:
            segments = data
    else:
        if not args.text:
            print("hf-tts: say needs TEXT or --script file.json", file=sys.stderr)
            return 1
        segments = [{"text": args.text}]

    out = Path(args.out or "voice.wav").expanduser().resolve()
    out.parent.mkdir(parents=True, exist_ok=True)
    ensure_models()

    try:
        k = kokoro()
    except Exception as e:
        print(f"hf-tts: cannot load Kokoro — {e}\n(hint: bash scripts/install-tts.sh)",
              file=sys.stderr)
        return 1
    known = set(k.get_voices())
    if args.voice not in known:
        print(f"hf-tts: unknown voice {args.voice!r} — see: python3 hf-tts.py voices",
              file=sys.stderr)
        return 1

    with tempfile.TemporaryDirectory(prefix="hf-tts-") as td:
        tmpdir = Path(td)
        parts: list[Path] = []
        total_chars = sum(len(s.get("text", "")) for s in segments)
        done_chars = 0
        for si, seg in enumerate(segments):
            text = seg.get("text", "").strip()
            if not text:
                continue
            voice = seg.get("voice", args.voice)
            if voice not in known:
                print(f"hf-tts: unknown voice {voice!r} in segment {si}, using {args.voice}",
                      file=sys.stderr)
                voice = args.voice
            speed = float(seg.get("speed", args.speed))
            pause = float(seg.get("pause", args.pause))
            character = seg.get("character", args.character)
            gain_db = float(seg.get("gain_db", 0.0))
            lufs = float(seg.get("lufs", args.lufs))
            lang = seg.get("lang", args.lang)

            # long text: split into sentence chunks a narrator can breathe in
            chunks = split_sentences(text)
            for ci, chunk in enumerate(chunks):
                part = tmpdir / f"seg{si:04d}_{ci:04d}.wav"
                try:
                    synthesize_segment(chunk, voice, speed, lang, character, part, lufs, args.tp)
                except Exception as e:
                    print(f"hf-tts: segment {si} failed: {e}", file=sys.stderr)
                    return 1
                if gain_db:
                    boosted = part.with_suffix(".g.wav")
                    r = run_ffmpeg(["-y", "-i", str(part), "-af", f"volume={gain_db}dB",
                                    "-c:a", "pcm_s16le", str(boosted)])
                    if r.returncode == 0:
                        boosted.replace(part)
                parts.append(part)
                done_chars += len(chunk)
                if total_chars > 400:
                    print(f"hf-tts: {done_chars * 100 // total_chars}% "
                          f"({done_chars}/{total_chars} chars)", file=sys.stderr)
                if ci < len(chunks) - 1 and pause > 0:
                    silence = tmpdir / f"sil{si:04d}_{ci:04d}.wav"
                    run_ffmpeg(["-y", "-f", "lavfi", "-i", "anullsrc=r=48000:cl=stereo",
                                "-t", f"{min(pause, 2.5):.2f}", "-c:a", "pcm_s16le", str(silence)])
                    parts.append(silence)
            if si < len(segments) - 1 and pause > 0:
                silence = tmpdir / f"silend{si:04d}.wav"
                run_ffmpeg(["-y", "-f", "lavfi", "-i", "anullsrc=r=48000:cl=stereo",
                            "-t", f"{min(pause, 2.5):.2f}", "-c:a", "pcm_s16le", str(silence)])
                parts.append(silence)

        if not parts:
            print("hf-tts: nothing to say", file=sys.stderr)
            return 1

        if len(parts) == 1:
            shutil.copyfile(parts[0], out)
        else:
            lst = tmpdir / "parts.txt"
            lst.write_text("\n".join(f"file '{p}'" for p in parts), encoding="utf-8")
            r = run_ffmpeg(["-y", "-f", "concat", "-safe", "0", "-i", str(lst),
                            "-c:a", "pcm_s16le", str(out)])
            if r.returncode != 0:
                print(f"hf-tts: concat failed: {r.stderr[-300:]}", file=sys.stderr)
                return 1

    info = probe(out)
    if args.json:
        print(json.dumps({"ok": True, "out": str(out), "duration": round(info["duration"], 2),
                          "voice": args.voice, "segments": len(segments)}, indent=2))
    else:
        print(f"hf-tts: {len(segments)} segment(s) -> {out} "
              f"({info['duration']:.1f}s, {args.voice})")
    return 0


def cmd_voices(args) -> int:
    ensure_models(verbose=False)
    try:
        k = kokoro()
    except Exception as e:
        print(f"hf-tts: cannot load Kokoro: {e}", file=sys.stderr)
        return 1
    voices = sorted(k.get_voices())
    if args.json:
        print(json.dumps({"voices": voices}, indent=2))
    else:
        print("hf-tts: Kokoro voices")
        for v in voices:
            prefix = v[:2]
            accent = {"af": "US female", "am": "US male", "bf": "UK female",
                      "bm": "UK male", "ef": "ES female", "em": "ES male",
                      "ff": "FR female", "fm": "FR male", "hf": "HI female",
                      "if": "IT female", "im": "IT male", "jf": "JP female",
                      "jm": "JP male", "pf": "PT female", "zf": "ZH female",
                      "zm": "ZH male"}.get(prefix, "?")
            print(f"  {v:<14} {accent}")
    return 0


def cmd_doctor(_args) -> int:
    report = {"python": "ok", "kokoro_onnx": "missing", "onnxruntime": "missing",
              "models": "missing", "ffmpeg": "ok", "ready": False}
    try:
        import kokoro_onnx  # noqa: F401
        report["kokoro_onnx"] = "ok"
    except ImportError as e:
        report["kokoro_onnx"] = f"missing ({getattr(e, 'name', e)})"
    try:
        import onnxruntime  # noqa: F401
        report["onnxruntime"] = "ok"
    except ImportError:
        pass
    import shutil as sh
    if not sh.which("ffmpeg"):
        report["ffmpeg"] = "missing"
    have = all(model_path(k).exists() and model_path(k).stat().st_size > 1_000_000
               for k in MODELS)
    report["models"] = "ok" if have else "missing"
    report["model_dir"] = str(tts_dir())
    if not have:
        report["hint"] = "run: bash scripts/install-tts.sh  (from the sound-design skill)"
    report["ready"] = (report["kokoro_onnx"] == "ok" and have and report["ffmpeg"] == "ok")
    print(json.dumps(report, indent=2))
    return 0 if report["ready"] else 1


def main() -> int:
    ap = argparse.ArgumentParser(description="hf-tts — Kokoro voice for HyperFrames")
    sub = ap.add_subparsers(dest="cmd", required=True)

    say = sub.add_parser("say", help="synthesize text or a script JSON to a mastered wav")
    say.add_argument("text", nargs="*", help="the text to speak (or use --script)")
    say.add_argument("--script", help="segments JSON: [{text, voice, speed, pause, character, gain_db}]")
    say.add_argument("--out", default="voice.wav")
    say.add_argument("--voice", default="af_heart")
    say.add_argument("--speed", type=float, default=1.0)
    say.add_argument("--lang", default="en-us")
    say.add_argument("--pause", type=float, default=0.35, help="silence between segments (s)")
    say.add_argument("--character", choices=sorted(CHARACTERS), default=None,
                     help="post-FX character: deep, giant, radio, phone, robot, whisper, alien, ...")
    say.add_argument("--lufs", type=float, default=-16.0)
    say.add_argument("--tp", type=float, default=-1.5)
    say.add_argument("--json", action="store_true")

    voices = sub.add_parser("voices", help="list the Kokoro voices")
    voices.add_argument("--json", action="store_true")

    sub.add_parser("doctor", help="check the TTS installation")

    args = ap.parse_args()
    if args.cmd == "say":
        args.text = " ".join(args.text) if isinstance(args.text, list) else args.text
        return cmd_say(args)
    if args.cmd == "voices":
        return cmd_voices(args)
    if args.cmd == "doctor":
        return cmd_doctor(args)
    return 1


if __name__ == "__main__":
    sys.exit(main())
