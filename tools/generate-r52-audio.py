"""Original weather station cues. Synthesize and decode only; never play audio."""
import argparse, hashlib, io, json
from pathlib import Path
import numpy as np
import soundfile as sf

RATE=44100
DURATIONS={'weather_instrument':1.70,'weather_reverse':2.65,'weather_hush':.72}
SEEDS={'weather_instrument':5201,'weather_reverse':5202,'weather_hush':5203}

def synth(name):
    d=DURATIONS[name]
    t=np.arange(round(RATE*d))/RATE
    rng=np.random.default_rng(SEEDS[name])
    n=rng.normal(size=t.size)
    low=np.convolve(n,np.ones(83)/83,mode='same')
    mid=np.convolve(n,np.ones(11)/11,mode='same')-low
    y=np.zeros_like(t)
    if name=='weather_instrument':
        env=np.sin(np.pi*t/d)**2
        y+=env*(.06*np.sin(2*np.pi*73*t)+.035*np.sin(2*np.pi*76*t)+.09*low)
        for at in (.15,.49,1.08):
            u=np.maximum(t-at,0)
            e=(t>=at)*np.minimum(1,u/.006)*np.exp(-13*u)
            y+=e*(.055*np.sin(2*np.pi*317*u)+.028*np.sin(2*np.pi*719*u)+.1*mid)
    elif name=='weather_reverse':
        # Reverse-envelope grains and rising inharmonic resonance.
        for at in (.0,.32,.74,1.17,1.63):
            u=t-at
            active=(u>=0)&(u<.8)
            e=active*np.clip(u/.8,0,1)**2*np.minimum(1,np.maximum(0,.8-u)/.075)
            y+=e*(.07*mid+.04*np.sin(2*np.pi*(191*u+49*u*u)))
        env=np.sin(np.pi*t/d)**2
        y+=env*(.05*np.sin(2*np.pi*(91*t+19*t*t))+.035*np.sin(2*np.pi*(227*t+31*t*t)))
    else:
        env=np.minimum(1,t/.025)*np.exp(-7*t)
        y+=env*(.07*np.sin(2*np.pi*(171*t-43*t*t))+.035*np.sin(2*np.pi*263*t)+.11*low)
    dry=y.copy()
    for delay,gain in ((.031,.14),(.079,.095),(.137,.05)):
        k=round(delay*RATE)
        y[k:]+=gain*dry[:-k]
    y*=np.minimum(1,t/.025)*np.minimum(1,(d-t)/.12)
    y*=.46/max(float(np.max(np.abs(y))),1e-9)
    out=io.BytesIO()
    sf.write(out,y,RATE,format='OGG',subtype='VORBIS')
    return out.getvalue()

if __name__=='__main__':
    p=argparse.ArgumentParser()
    p.add_argument('output',type=Path)
    a=p.parse_args()
    a.output.mkdir(parents=True,exist_ok=False)
    manifest={}
    for name,d in DURATIONS.items():
        raw=synth(name)
        decoded,rate=sf.read(io.BytesIO(raw),always_2d=True)
        peak=float(np.max(np.abs(decoded)))
        rms=float(np.sqrt(np.mean(decoded**2)))
        assert rate==RATE and decoded.shape==(round(RATE*d),1)
        assert np.isfinite(decoded).all() and 0<peak<.80 and 0<rms<.20
        (a.output/(name+'.ogg')).write_bytes(raw)
        manifest[name]={'seconds':d,'channels':1,'rate':rate,'peak':peak,'rms':rms,'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest()}
    (a.output/'manifest.json').write_text(json.dumps(manifest,indent=2)+'\n',encoding='utf-8')
