#!/usr/bin/env python3
"""Capture THE MACHINE THAT DREAMS IN SOUND, frame by frame.

Loads index.html (file://), drives window.seek(t) per frame, screenshots to
frames/frame-%05d.jpg. Deterministic: every visual is a pure function of t.
"""
from __future__ import annotations

import sys
import time
from pathlib import Path

from playwright.sync_api import sync_playwright

# Windows sizes stdio to the ANSI code page (cp1252). These scripts emit UTF-8 on
# every platform; say so rather than depending on the console's code page. Carry
# `errors` across: reconfigure() resets it to "strict", and CPython deliberately gives
# stderr "backslashreplace" so the diagnostic path can never itself raise.
for _stream in (sys.stdout, sys.stderr):
    if hasattr(_stream, "reconfigure"):
        _stream.reconfigure(encoding="utf-8", errors=_stream.errors)


ROOT = Path(__file__).resolve().parent
FRAMES = ROOT / "frames"
FPS = 30
TOTAL = 180.0

start = int(sys.argv[1]) if len(sys.argv) > 1 else 0
end_frame = int(sys.argv[2]) if len(sys.argv) > 2 else int(TOTAL * FPS)

def main() -> int:
    FRAMES.mkdir(exist_ok=True)
    t0 = time.time()
    with sync_playwright() as p:
        browser = p.chromium.launch(args=[
            "--force-device-scale-factor=1", "--disable-lcd-text",
            "--hide-scrollbars", "--mute-audio",
        ])
        page = browser.new_page(viewport={"width": 1080, "height": 1920})
        page.goto(f"file://{ROOT / 'index.html'}")
        page.wait_for_function("typeof window.seek === 'function'")
        # warm the fonts
        page.wait_for_timeout(300)

        for f in range(start, end_frame):
            t = f / FPS
            page.evaluate(f"window.seek({t})")
            out = FRAMES / f"frame-{f:05d}.jpg"
            page.screenshot(path=str(out), type="jpeg", quality=92)
            if f % 150 == 0:
                done = f - start + 1
                rate = done / (time.time() - t0 + 0.001)
                eta = (end_frame - f) / max(rate, 0.01) / 60
                print(f"frame {f}/{end_frame} ({rate:.1f} f/s, eta {eta:.1f} min)", flush=True)
        browser.close()
    print(f"done: frames {start}..{end_frame} in {(time.time() - t0) / 60:.1f} min")
    return 0


if __name__ == "__main__":
    sys.exit(main())
