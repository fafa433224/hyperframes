#!/usr/bin/env python3
"""Analyze final-audio.wav into per-frame bands for the reactive visuals.

Outputs analysis.json: {
  fps, frames, rms: [0..1]*frames, bass, mid, treb: [0..1]*frames,
  beats: [t, ...]   (beat onsets for the montage)
}
"""
from __future__ import annotations

import json
import subprocess
import sys
from pathlib import Path

import numpy as np
import soundfile as sf

AUDIO = Path("/home/z/my-project/video-dream/final-audio.wav")
OUT = Path("/home/z/my-project/video-dream/analysis.json")
FPS = 30
TOTAL = 180.0


def main() -> int:
    data, sr = sf.read(str(AUDIO), always_2d=True)
    mono = data.mean(axis=1)
    n = int(TOTAL * FPS)
    hop = sr / FPS

    # envelope: RMS per frame, smoothed
    win = int(hop)
    frames = []
    for i in range(n):
        s = int(i * hop)
        chunk = mono[s:s + win]
        frames.append(float(np.sqrt(np.mean(np.square(chunk)))) if len(chunk) else 0.0)
    rms = np.array(frames)
    # normalize to 0..1 with a soft knee on the 99th percentile
    peak = np.percentile(rms, 99.5)
    rms_n = np.clip(rms / (peak if peak > 0 else 1.0), 0, 1)

    # bands via a crude FFT split per frame (bass <180, mid 180-2500, treb >2500)
    bass, mid, treb = [], [], []
    for i in range(n):
        s = int(i * hop)
        chunk = mono[s:s + win]
        if len(chunk) < 32:
            bass.append(0.0); mid.append(0.0); treb.append(0.0)
            continue
        spec = np.abs(np.fft.rfft(chunk * np.hanning(len(chunk))))
        freqs = np.fft.rfftfreq(len(chunk), 1 / sr)
        b = spec[(freqs > 20) & (freqs < 180)].sum()
        m = spec[(freqs >= 180) & (freqs < 2500)].sum()
        t_ = spec[(freqs >= 2500) & (freqs < 16000)].sum()
        tot = b + m + t_ + 1e-9
        bass.append(float(min(1.0, b / tot * (rms_n[i] * 1.6))))
        mid.append(float(min(1.0, m / tot * (rms_n[i] * 1.6))))
        treb.append(float(min(1.0, t_ / tot * (rms_n[i] * 1.8))))

    # beat onsets: envelope flux on the bass band
    ba = np.array(bass)
    flux = np.maximum(0, ba[1:] - ba[:-1])
    thr = np.percentile(flux, 96)
    beats = []
    last = -10
    for i, f in enumerate(flux):
        t = (i + 1) / FPS
        if f > thr and (t - last) > 0.22 and rms_n[i] > 0.12:
            beats.append(round(t, 3))
            last = t

    payload = {
        "fps": FPS,
        "frames": n,
        "rms": [round(float(x), 3) for x in rms_n],
        "bass": [round(x, 3) for x in bass],
        "mid": [round(x, 3) for x in mid],
        "treb": [round(x, 3) for x in treb],
        "beats": beats,
    }
    OUT.write_text(json.dumps(payload, separators=(",", ":")))
    print(f"analysis: {n} frames, {len(beats)} beats, rms peak {peak:.3f}")
    print(f"bands @ t=85s: rms={rms_n[85*FPS]:.2f} bass={bass[85*FPS]:.2f} mid={mid[85*FPS]:.2f}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
