"""Original archive signal cues. Write only to a new output directory; never play audio."""
import argparse, hashlib, io, json
from pathlib import Path
import numpy as np
import soundfile as sf

RATE=44100
DURATIONS={'dispatch_departure':1.25,'dispatch_reply':1.45,'dispatch_absent':1.10}

def synth(name):
    d=DURATIONS[name]
    t=np.arange(round(RATE*d))/RATE
    rng=np.random.default_rng({'dispatch_departure':3701,'dispatch_reply':3702,'dispatch_absent':3703}[name])
    n=rng.normal(size=t.size)
    low=np.convolve(n,np.ones(39)/39,mode='same')
    grit=n-low
    y=np.zeros_like(t)
    if name=='dispatch_departure':
        hits=(.06,.19,.61)
        modes=(137,313,587,911)
        bed=.035*np.sin(2*np.pi*(62*t+3*t*t))*np.sin(np.pi*t/d)**2
    elif name=='dispatch_reply':
        hits=(.12,.27,.73)
        modes=(131,298,553,877)
        bed=.07*np.sin(2*np.pi*(55*t-4*t*t))*np.sin(np.pi*t/d)**2
    else:
        hits=(.07,.39)
        modes=(97,231,469,713)
        bed=.045*np.sin(2*np.pi*(83*t-18*t*t))*np.sin(np.pi*t/d)**2
    y+=bed
    for i,at in enumerate(hits):
        u=np.maximum(t-at,0)
        env=np.exp(-(10+i*1.8)*u)*np.minimum(1,u/.004)*(t>=at)
        for j,f in enumerate(modes):
            y+=.11/(j+1)*np.sin(2*np.pi*(f*u+(j+1)*8*u*u))*env
        y+=(.065*grit+.13*low)*np.exp(-24*u)*np.minimum(1,u/.003)*(t>=at)
    if name=='dispatch_reply':
        y+=.045*np.sin(2*np.pi*(187*t-19*t*t))*np.sin(np.pi*t/d)**4
    if name=='dispatch_absent':
        y+=.095*low*np.sin(np.pi*t/d)**2
    dry=y.copy()
    for delay,gain in ((.029,.20),(.071,.12),(.143,.065)):
        k=round(delay*RATE)
        y[k:]+=gain*dry[:-k]
    y*=np.minimum(1,t/.025)*np.minimum(1,(d-t)/.18)
    y*=.58/max(float(np.max(np.abs(y))),1e-9)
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
        assert rate==RATE and decoded.shape==(round(RATE*d),1)
        assert np.isfinite(decoded).all() and 0<peak<.95
        (a.output/(name+'.ogg')).write_bytes(raw)
        manifest[name]={'seconds':d,'channels':1,'rate':rate,'peak':peak,'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest()}
    (a.output/'manifest.json').write_text(json.dumps(manifest,indent=2)+'\n',encoding='utf-8')
