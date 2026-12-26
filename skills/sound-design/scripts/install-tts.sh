#!/usr/bin/env bash
# install-tts.sh — the Kokoro voice for HyperFrames sound design.
#
# Kokoro-82M (ONNX int8) is the whole TTS stack: 82M parameters, pure CPU,
# ~1x realtime on one core, 142 MB of downloads, Apache-2.0. Chosen
# deliberately for low-end machines — no GPU, no torch, no 2 GB of weights.
#
#   bash scripts/install-tts.sh          install into the user's python + model dir
#   bash scripts/install-tts.sh --check   just verify (same as hf-tts.py doctor)

set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"

say() { printf "hf-tts install: %s\n" "$*"; }
die() { printf "hf-tts install: %s\n" "$*" >&2; exit 1; }

if [ "${1:-}" = "--check" ]; then
  exec python3 "$here/tts/hf-tts.py" doctor
fi

command -v python3 >/dev/null 2>&1 || die "python3 not found"
PYV=$(python3 -c 'import sys; print(f"{sys.version_info.major}.{sys.version_info.minor}")')
say "python $PYV found"

# --- python package (user install, no venv required) --------------------------
if python3 -c "import kokoro_onnx" 2>/dev/null; then
  say "kokoro-onnx already installed"
else
  say "installing kokoro-onnx (pip --user; uses onnxruntime CPU)"
  python3 -m pip install --user --quiet kokoro-onnx \
    || die "pip install failed — try: python3 -m pip install --user kokoro-onnx"
fi

# --- espeak-ng data ------------------------------------------------------------
# kokoro-onnx phonemizes English via phonemizer, which needs espeak-ng.
if command -v espeak-ng >/dev/null 2>&1; then
  say "espeak-ng found"
else
  say "espeak-ng not on PATH — trying package managers (optional on some platforms)"
  (apt-get install -y espeak-ng || sudo apt-get install -y espeak-ng \
    || brew install espeak-ng) 2>/dev/null || say "could not install espeak-ng automatically; G2P may need it"
fi

# --- models (idempotent download, 142 MB total) -------------------------------
say "checking voice models (download only if missing) ..."
python3 -c "
import importlib.util, sys
spec = importlib.util.spec_from_file_location('hftts', '$here/tts/hf-tts.py')
m = importlib.util.module_from_spec(spec); spec.loader.exec_module(m)
m.ensure_models(verbose=True)
print('models ready in', m.tts_dir())
"

# --- verify ---------------------------------------------------------------------
say "verification:"
python3 "$here/tts/hf-tts.py" doctor
say "done — try: python3 $here/tts/hf-tts.py say \"Hello from your video engine.\" --voice af_heart --out test.wav"
