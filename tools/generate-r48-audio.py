"""Original Afterimage cues. Synthesize and decode only; never play audio."""
import argparse, hashlib, io, json
from pathlib import Path
import numpy as np
import soundfile as sf

RATE=44100
DURATIONS={'afterimage_warning':1.65,'afterimage_windup':.88,'afterimage_withdraw':.72}
SEEDS={'afterimage_warning':4801,'afterimage_windup':4802,'afterimage_withdraw':4803}

def synth(name):
    d=DURATIONS[name]
    t=np.arange(round(RATE*d))/RATE
    rng=np.random.default_rng(SEEDS[name])
    n=rng.normal(size=t.size)
    low=np.convolve(n,np.ones(67)/67,mode='same')
    mid=np.convolve(n,np.ones(9)/9,mode='same')-low
    y=np.zeros_like(t)
    if name=='afterimage_warning':
        # Two slow, dissonant bowed-metal breaths, with a restrained low resonance.
        env=np.sin(np.pi*t/d)**2
        y+=env*(.062*np.sin(2*np.pi*(79*t-5*t*t))+.048*np.sin(2*np.pi*(83*t+2*t*t)))
        for at in (.13,.72):
            u=np.maximum(t-at,0)
            e=(t>=at)*np.minimum(1,u/.12)*np.exp(-3.8*u)
            y+=e*(.042*np.sin(2*np.pi*(433*u-32*u*u))+
                  .032*np.sin(2*np.pi*(617*u-45*u*u))+.16*mid+.10*low)
    elif name=='afterimage_windup':
        # Accelerating dry joint clacks and a short rising scrape.
        for i,at in enumerate((.04,.24,.39,.50)):
            u=np.maximum(t-at,0)
            e=(t>=at)*np.minimum(1,u/.005)*np.exp(-(18+i*3)*u)
            y+=e*(.085*np.sin(2*np.pi*197*u)+.055*np.sin(2*np.pi*541*u)+.15*mid)
        env=np.sin(np.pi*t/d)**3
        y+=env*(.057*np.sin(2*np.pi*(111*t+56*t*t))+
                .041*np.sin(2*np.pi*(286*t+102*t*t))+.095*mid)
    else:
        # Descending hollow resonance, not an impact.
        env=np.minimum(1,t/.045)*np.exp(-5*t)
        y+=env*(.078*np.sin(2*np.pi*(208*t-64*t*t))+
                .050*np.sin(2*np.pi*(319*t-97*t*t))+.13*low+.065*mid)
    dry=y.copy()
    for delay,gain in ((.023,.16),(.061,.10),(.113,.055)):
        k=round(delay*RATE)
        y[k:]+=gain*dry[:-k]
    y*=np.minimum(1,t/.025)*np.minimum(1,(d-t)/.13)
    y*=.48/max(float(np.max(np.abs(y))),1e-9)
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
