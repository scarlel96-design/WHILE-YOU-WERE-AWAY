"""Decode without playback. Requires numpy and soundfile; never opens an audio device."""
import json
import hashlib
from pathlib import Path
import numpy as np
import soundfile as sf

root = Path(__file__).resolve().parents[1]
metadata = json.loads((root / 'evidence/audio-assets.json').read_text(encoding='utf-8'))
for name, expected in metadata.items():
    path = root / f'src/main/resources/assets/whileaway/sounds/{name}.ogg'
    if 'sha256' in expected:
        assert hashlib.sha256(path.read_bytes()).hexdigest() == expected['sha256'], name
    if 'bytes' in expected:
        assert path.stat().st_size == expected['bytes'], name
    samples, rate = sf.read(path, always_2d=True)
    assert rate == 44100, name
    assert samples.shape[1] == expected['channels'], name
    assert abs(len(samples) / rate - expected['seconds']) < 0.002, name
    assert np.isfinite(samples).all(), name
    assert 0 < np.max(np.abs(samples)) < 0.95, name
# At nominal 20 TPS, each dispatch cue must finish before the next cue or recovery.
for name, max_seconds in {'dispatch_departure':2.0,'dispatch_reply':1.8,'dispatch_absent':1.7}.items():
    assert metadata[name]['seconds'] < max_seconds, name
print(f'PASS audio files={len(metadata)}; decoded/finite/duration/mono/44100Hz/peak<0.95; playback=NONE')
