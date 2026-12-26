#!/usr/bin/env python3
"""Build index.html from template + data (analysis + narration captions)."""
from __future__ import annotations

import json
from pathlib import Path

ROOT = Path("/home/z/my-project/video-dream")
template = (ROOT / "template.html").read_text()
analysis = json.loads((ROOT / "analysis.json").read_text())
timeline = json.loads((ROOT / "narration" / "timeline.json").read_text())

captions = [
    {"t": seg["t"], "dur": seg["dur"], "text": seg["text"],
     "voice": seg["voice"], "character": seg["character"]}
    for seg in timeline
]

payload = json.dumps({"analysis": analysis, "captions": captions}, separators=(",", ":"))
html = template.replace("window.__DATA__", "window.__DATA__ = " + payload)
(ROOT / "index.html").write_text(html)
print(f"index.html written: {len(html) / 1024:.0f} KB payload, {len(captions)} captions")
