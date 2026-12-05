"""Original folded figure metallic chirp. Generate silently using NumPy and ffmpeg."""
import io
import subprocess
from pathlib import Path
import numpy as np
import soundfile as sf

RATE = 44100
t = np.arange(RATE // 2) / RATE
signal = (
    .5 * np.sin(2 * np.pi * (173*t + 70*t*t))
    + .23 * np.sin(2 * np.pi * (418*t + 92*t*t))
    + .12 * np.sin(2 * np.pi * (677*t + 127*t*t))
) * (1 - np.exp(-100*t)) * np.exp(-6*t) * np.minimum(1, (.5-t)/.03)
wav = io.BytesIO()
sf.write(wav, signal, RATE, format="WAV", subtype="PCM_16")
encoded = subprocess.run(
    ["ffmpeg", "-hide_banner", "-loglevel", "error", "-i", "pipe:0",
     "-c:a", "libvorbis", "-q:a", "1", "-f", "ogg", "pipe:1"],
    input=wav.getvalue(), capture_output=True, check=True
).stdout
target = Path(__file__).resolve().parents[1] / "src/main/resources/assets/whileaway/sounds/figure_unfold.ogg"
target.write_bytes(encoded)
# Ogg stream serial and encoder version can differ; decode verification is separate.
