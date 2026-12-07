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
# Afterimage: nominal 20 TPS; warning before movement, windup before damage
# and before the next possible audio replay. Measure signal bounds without playback.
for name, max_seconds in {'afterimage_warning':1.9,'afterimage_windup':1.0,'afterimage_withdraw':1.0}.items():
    expected=metadata[name]
    assert expected['seconds'] < max_seconds, name
    samples,rate=sf.read(root / f'src/main/resources/assets/whileaway/sounds/{name}.ogg',always_2d=True)
    peak=float(np.max(np.abs(samples)))
    rms=float(np.sqrt(np.mean(samples**2)))
    assert 0<peak<.80 and 0<rms<.20, name
    assert abs(peak-expected['peak'])<.0001 and abs(rms-expected['rms'])<.0001, name
# Nominal 20 TPS phase intervals: 2s / 3s / 1s.
for name, max_seconds in {'weather_instrument':2.0,'weather_reverse':3.0,'weather_hush':1.0}.items():
    expected=metadata[name]
    assert expected['seconds'] < max_seconds, name
    samples,rate=sf.read(root / f'src/main/resources/assets/whileaway/sounds/{name}.ogg',always_2d=True)
    peak=float(np.max(np.abs(samples)))
    rms=float(np.sqrt(np.mean(samples**2)))
    assert 0<peak<.80 and 0<rms<.20, name
    assert abs(peak-expected['peak'])<.0001 and abs(rms-expected['rms'])<.0001, name
# Postal cue intervals at nominal 20 TPS: 2.0 / 1.75 / 1.75 seconds.
for name, max_seconds in {'post_wood_knock':2.0,'post_shelf_reply':1.75,'post_aisle_step':1.75}.items():
    expected=metadata[name]
    assert expected['seconds'] < max_seconds, name
    samples,rate=sf.read(root / f'src/main/resources/assets/whileaway/sounds/{name}.ogg',always_2d=True)
    peak=float(np.max(np.abs(samples)))
    rms=float(np.sqrt(np.mean(samples**2)))
    assert 0<peak<.80 and 0<rms<.20, name
    assert abs(peak-expected['peak'])<.0001 and abs(rms-expected['rms'])<.0001, name
# Thicket cue duration fits warning and windup windows at 20 TPS.
for name, bound in {'thicket_warning':2.0,'thicket_windup':1.2,'thicket_withdraw':1.5}.items():
    expected=metadata[name]
    assert expected['seconds'] < bound, name
    samples,rate=sf.read(root / f'src/main/resources/assets/whileaway/sounds/{name}.ogg',always_2d=True)
    peak=float(np.max(np.abs(samples)))
    rms=float(np.sqrt(np.mean(samples**2)))
    assert 0<peak<.80 and 0<rms<.20, name
    assert abs(peak-expected['peak'])<.0001 and abs(rms-expected['rms'])<.0001, name
print(f'PASS audio files={len(metadata)}; decoded/finite/duration/mono/44100Hz/peak<0.95; playback=NONE')
