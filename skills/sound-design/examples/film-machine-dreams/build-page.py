#!/usr/bin/env python3
"""Build index.html from template + data (analysis + narration captions)."""
from __future__ import annotations

import sys
import json
from pathlib import Path

# Windows sizes stdio to the ANSI code page (cp1252). These scripts emit UTF-8 on
# every platform; say so rather than depending on the console's code page. Carry
# `errors` across: reconfigure() resets it to "strict", and CPython deliberately gives
# stderr "backslashreplace" so the diagnostic path can never itself raise.
for _stream in (sys.stdout, sys.stderr):
    if hasattr(_stream, "reconfigure"):
        _stream.reconfigure(encoding="utf-8", errors=_stream.errors)


ROOT = Path(__file__).resolve().parent
template = (ROOT / "template.html").read_text(encoding="utf-8")
analysis = json.loads((ROOT / "analysis.json").read_text(encoding="utf-8"))
timeline = json.loads((ROOT / "narration" / "timeline.json").read_text(encoding="utf-8"))

captions = [
    {"t": seg["t"], "dur": seg["dur"], "text": seg["text"],
     "voice": seg["voice"], "character": seg["character"]}
    for seg in timeline
]

payload = json.dumps({"analysis": analysis, "captions": captions}, separators=(",", ":"))
html = template.replace("window.__DATA__", "window.__DATA__ = " + payload)
(ROOT / "index.html").write_text(html, encoding="utf-8")
print(f"index.html written: {len(html) / 1024:.0f} KB payload, {len(captions)} captions")
