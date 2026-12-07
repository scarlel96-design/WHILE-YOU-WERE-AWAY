"""Original postal sorting room cues. Synthesize and decode without playback."""
import argparse, hashlib, io, json
from pathlib import Path
import numpy as np
import soundfile as sf

RATE=44100
DURATIONS={'post_wood_knock':1.28,'post_shelf_reply':1.48,'post_aisle_step':1.42}
SEEDS={'post_wood_knock':5501,'post_shelf_reply':5502,'post_aisle_step':5503}

def synth(name):
    d=DURATIONS[name]
    t=np.arange(round(RATE*d))/RATE
    rng=np.random.default_rng(SEEDS[name])
    noise=rng.normal(size=t.size)
    low=np.convolve(noise,np.ones(61)/61,mode='same')
    mid=np.convolve(noise,np.ones(9)/9,mode='same')-low
    high=noise-np.convolve(noise,np.ones(9)/9,mode='same')
    y=np.zeros_like(t)
    def strike(at, gain, f, decay):
        u=np.maximum(t-at,0)
        e=(t>=at)*np.minimum(1,u/.004)*np.exp(-decay*u)
        return gain*e*(.14*np.sin(2*np.pi*f*u)+.085*np.sin(2*np.pi*2.37*f*u)+.12*mid+.016*high)
    if name=='post_wood_knock':
        y+=strike(.08,1,116,15)+strike(.30,.45,131,19)
        y+=.05*np.sin(2*np.pi*73*t)*np.sin(np.pi*t/d)**2*np.exp(-2*t)
    elif name=='post_shelf_reply':
        y+=strike(.12,1,143,9)+strike(.38,.57,173,13)+strike(.83,.23,211,17)
        y+=.045*np.sin(2*np.pi*(86*t-9*t*t))*np.sin(np.pi*t/d)**2
    else:
        for at,gain in ((.17,1),(.63,.55)):
            u=np.maximum(t-at,0)
            env=(t>=at)*np.minimum(1,u/.013)*np.exp(-11*u)
            y+=gain*env*(.19*low+.08*mid+.075*np.sin(2*np.pi*(82*u-12*u*u)))
        env=np.sin(np.pi*t/d)**4
        y+=env*(.025*np.sin(2*np.pi*(194*t-31*t*t))+.05*mid)
    dry=y.copy()
    for delay,gain in ((.027,.19),(.063,.12),(.119,.07),(.211,.035)):
        k=round(delay*RATE)
        y[k:]+=gain*dry[:-k]
    y*=np.minimum(1,t/.018)*np.minimum(1,(d-t)/.15)
    y*=.44/max(float(np.max(np.abs(y))),1e-9)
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
