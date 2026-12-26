"""hf_sc.py — Python bindings for the HyperFrames sound-design engine.

The engine is a Node CLI; this module wraps it so Python agents (and any tool
that speaks Python) get typed, JSON-native access to the same gated, mastered
renders — SFX, BGM, full soundtracks, freehand SuperCollider, the mix bus,
presets, and the Kokoro voice.

    from hf_sc import SoundDesign

    sd = SoundDesign()                     # auto-locates the skill folder
    sd.sfx("whoosh", "assets/sfx/whoosh.wav")
    sd.bgm("trap", "assets/bgm/track.wav", duration=120)
    sd.freehand("HFScore.open(4); ...", "assets/sfx/odd.wav")
    sd.mix("voice.wav", "bed.wav", "final_mix.wav")
    print(sd.presets()["sfx"][:5])

Every call raises SoundDesignError on failure and otherwise returns the CLI's
JSON report dict (duration, lufs, truePeakDb, ...).
"""
from __future__ import annotations

import json
import os
import subprocess
from pathlib import Path
from typing import Any, Optional


class SoundDesignError(RuntimeError):
    """A render or command failed (message carries the CLI's reason)."""


def _default_skill_dir() -> Path:
    """Locate the sound-design skill folder from common layouts."""
    env = os.environ.get("HF_SOUND_DESIGN_DIR")
    if env:
        return Path(env)
    here = Path(__file__).resolve()
    # this file lives at <repo>/bindings/python/hf_sc.py
    cand = here.parents[2] / "skills" / "sound-design"
    if (cand / "scripts" / "hf-sc.mjs").exists():
        return cand
    for base in (Path.cwd(), Path.home(), Path.home() / "hyperframes"):
        cand = base / "skills" / "sound-design"
        if (cand / "scripts" / "hf-sc.mjs").exists():
            return cand
    raise SoundDesignError(
        "sound-design skill not found — set HF_SOUND_DESIGN_DIR to the skill folder")


class SoundDesign:
    """Typed access to hf-sc.mjs (and hf-tts.py) from Python."""

    def __init__(self, skill_dir: Optional[Path] = None, node: str = "node"):
        self.skill_dir = Path(skill_dir) if skill_dir else _default_skill_dir()
        self.cli = self.skill_dir / "scripts" / "hf-sc.mjs"
        self.tts = self.skill_dir / "scripts" / "tts" / "hf-tts.py"
        self.node = node
        if not self.cli.exists():
            raise SoundDesignError(f"no engine at {self.cli}")

    # ---------------------------------------------------------------- core ----
    def _run(self, *args: Any, timeout: int = 900) -> dict:
        cmd = [self.node, str(self.cli), *[str(a) for a in args]]
        r = subprocess.run(cmd, capture_output=True, text=True, timeout=timeout)
        if r.returncode != 0:
            raise SoundDesignError((r.stderr or r.stdout or "unknown failure").strip()[-800:])
        lines = (r.stdout or "").strip().splitlines()
        if lines:
            try:
                return json.loads(lines[-1])
            except json.JSONDecodeError:
                return {"ok": True, "raw": lines[-1]}
        return {"ok": True}

    def doctor(self) -> dict:
        """SuperCollider / plugins / ffmpeg status (plus install hints)."""
        return self._run("doctor")

    def selftest(self) -> dict:
        """Run the end-to-end engine confidence check."""
        return self._run("selftest")

    def presets(self, kind: Optional[str] = None) -> dict:
        """All SFX preset names, BGM styles and instruments."""
        return self._run("presets", *(["--kind", kind] if kind else []))

    # -------------------------------------------------------------- renders ----
    def sfx(self, name: str, out: str, *, duration: Optional[float] = None,
            seed: Optional[int] = None, params: Optional[dict] = None,
            lufs: Optional[float] = None) -> dict:
        """Render one sound effect (230+ presets — see presets())."""
        args = ["sfx", name, "--out", out, "--json"]
        if duration is not None:
            args += ["--duration", duration]
        if seed is not None:
            args += ["--seed", seed]
        if lufs is not None:
            args += ["--lufs", lufs]
        if params:
            args += ["--params", json.dumps(params)]
        return self._run(*args)

    def bgm(self, style: str, out: str, *, duration: float, seed: Optional[int] = None,
            params: Optional[dict] = None, lufs: Optional[float] = None) -> dict:
        """Render a scored music bed (50 styles, intro/build/peak/outro)."""
        args = ["bgm", style, "--out", out, "--duration", duration, "--json"]
        if seed is not None:
            args += ["--seed", seed]
        if lufs is not None:
            args += ["--lufs", lufs]
        if params:
            args += ["--params", json.dumps(params)]
        return self._run(*args)

    def show(self, out: str, *, duration: float, bgm: Optional[dict] = None,
             cues: Optional[list] = None, seed: Optional[int] = None) -> dict:
        """One full soundtrack: story-following bed + timed cues, single render."""
        args = ["show", "--out", out, "--duration", duration, "--json"]
        if bgm:
            args += ["--bgm", json.dumps(bgm)]
        if cues:
            args += ["--cues", json.dumps(cues)]
        if seed is not None:
            args += ["--seed", seed]
        return self._run(*args)

    def render(self, patch: str, out: str, *, duration: Optional[float] = None) -> dict:
        """Run a custom SuperCollider patch file through the gated pipeline."""
        args = ["render", patch, "--out", out, "--json"]
        if duration is not None:
            args += ["--duration", duration]
        return self._run(*args)

    def freehand(self, code: str, out: str, *, duration: Optional[float] = None,
                 lufs: Optional[float] = None) -> dict:
        """Any SuperCollider code, inline, no file — total creative freedom."""
        args = ["freehand", code, "--out", out, "--json"]
        if duration is not None:
            args += ["--duration", duration]
        if lufs is not None:
            args += ["--lufs", lufs]
        return self._run(*args)

    def mix(self, voice: str, bed: str, out: str, *, duck: float = 6,
            lufs: float = -14) -> dict:
        """Narration over a music bed: voice polish + sidechain ducking + master."""
        return self._run("mix", "--voice", voice, "--bed", bed, "--out", out,
                         "--duck", duck, "--lufs", lufs, "--json")

    def normalize(self, infile: str, out: str, *, lufs: float = -14,
                  tp: float = -1.5) -> dict:
        """Loudness-master any audio file to spec."""
        return self._run("normalize", infile, "--out", out, "--lufs", lufs,
                         "--tp", tp, "--json")

    def batch(self, jobs: list[dict], *, jobs_n: int = 2) -> dict:
        """Render a job list in parallel (each job mirrors one CLI command)."""
        import tempfile
        with tempfile.NamedTemporaryFile("w", suffix=".json", delete=False) as f:
            json.dump(jobs, f)
            path = f.name
        try:
            return self._run("batch", path, "--jobs", jobs_n, "--json")
        finally:
            os.unlink(path)

    # ---------------------------------------------------------------- voice ----
    def say(self, text: str, out: str, *, voice: str = "af_heart",
            speed: float = 1.0, character: Optional[str] = None,
            script: Optional[str] = None, pause: float = 0.35) -> dict:
        """Kokoro TTS: text (or a segments script) to a mastered 48 kHz wav.

        character: deep | giant | chipmunk | radio | phone | robot | whisper | alien
        script: a JSON list of {text, voice, speed, pause, character, gain_db}
        """
        if not self.tts.exists():
            raise SoundDesignError(f"no TTS at {self.tts} (run install-tts.sh)")
        cmd = ["python3", str(self.tts), "say", "--out", out,
               "--voice", voice, "--speed", speed, "--pause", pause, "--json"]
        if script:
            cmd += ["--script", script]
        else:
            cmd.append(text)
        if character:
            cmd += ["--character", character]
        r = subprocess.run(cmd, capture_output=True, text=True, timeout=1800)
        if r.returncode != 0:
            raise SoundDesignError((r.stderr or r.stdout).strip()[-800:])
        try:
            return json.loads((r.stdout or "").strip().splitlines()[-1])
        except (json.JSONDecodeError, IndexError):
            return {"ok": True, "out": out}

    def voices(self) -> list[str]:
        """The available Kokoro voice ids."""
        r = subprocess.run(["python3", str(self.tts), "voices", "--json"],
                           capture_output=True, text=True, timeout=600)
        if r.returncode != 0:
            raise SoundDesignError((r.stderr or "TTS unavailable").strip()[-400:])
        return json.loads(r.stdout)["voices"]


if __name__ == "__main__":
    import argparse
    ap = argparse.ArgumentParser(description="hf-sc from Python — see SoundDesign()")
    ap.add_argument("command", help="doctor | selftest | presets | sfx | bgm | ...")
    args, rest = ap.parse_known_args()
    sd = SoundDesign()
    out = sd._run(args.command, *rest)
    print(json.dumps(out, indent=2))
