"""Quick Kokoro TTS generation test."""
import sys
from pathlib import Path

sys.path.insert(0, __import__("site").getusersitepackages())

MODELS = Path.home() / ".local/share/hyperframes/tts"
OUT = Path("/tmp/tts-test")
OUT.mkdir(exist_ok=True)

from kokoro_onnx import Kokoro

kokoro = Kokoro(MODELS / "kokoro-v1.0.int8.onnx", MODELS / "voices-v1.0.bin")

print("voices:", sorted(kokoro.get_voices())[:30])

# 1) plain English narration
audio, sr = kokoro.create(
    "Every sound you are about to hear was written as code. Not sampled, not recorded. Synthesized.",
    voice="af_heart",
    speed=1.0,
    lang="en-us",
)
print("plain:", len(audio) / sr, "sec @", sr)
import soundfile as sf
sf.write(OUT / "plain.wav", audio, sr)

# 2) different voice, faster
audio2, sr2 = kokoro.create(
    "Faster speech with a different voice, for hype moments.",
    voice="af_bella", speed=1.15, lang="en-us",
)
sf.write(OUT / "fast.wav", audio2, sr2)
print("fast:", len(audio2) / sr2, "sec")
print("TTS OK")
