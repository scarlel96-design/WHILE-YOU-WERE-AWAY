"""Original woodland pursuer cues. Synthesize and decode without playback."""
import argparse, hashlib, io, json
from pathlib import Path
import numpy as np
import soundfile as sf

RATE=44100
DURATIONS={'thicket_warning':1.62,'thicket_windup':.96,'thicket_withdraw':1.18}
SEEDS={'thicket_warning':6301,'thicket_windup':6302,'thicket_withdraw':6303}

def synth(name):
    d=DURATIONS[name]
    t=np.arange(round(RATE*d))/RATE
    rng=np.random.default_rng(SEEDS[name])
    n=rng.normal(size=t.size)
    low=np.convolve(n,np.ones(73)/73,mode='same')
    mid=np.convolve(n,np.ones(13)/13,mode='same')-low
    grain=n-np.convolve(n,np.ones(7)/7,mode='same')
    y=np.zeros_like(t)
    def snap(at,gain,f):
        u=np.maximum(t-at,0)
        env=(t>=at)*np.minimum(1,u/.004)*np.exp(-17*u)
        return gain*env*(.15*np.sin(2*np.pi*(f*u-12*u*u))+.08*np.sin(2*np.pi*2.6*f*u)+.19*mid+.018*grain)
    if name=='thicket_warning':
        env=np.sin(np.pi*t/d)**2
        y+=env*(.09*np.sin(2*np.pi*(62*t+8*t*t))+.055*np.sin(2*np.pi*(127*t-11*t*t))+.18*low+.05*mid)
        y+=snap(.18,.85,123)+snap(.63,.46,157)+snap(1.13,.38,104)
    elif name=='thicket_windup':
        env=np.sin(np.pi*t/d)**2*(.4+.6*t/d)
        y+=env*(.11*np.sin(2*np.pi*(78*t+37*t*t))+.055*np.sin(2*np.pi*(181*t-24*t*t))+.22*low+.07*mid)
        y+=snap(.08,.50,168)+snap(.48,.82,136)+snap(.76,.40,201)
    else:
        for at,gain,f in ((.07,1,111),(.29,.71,94),(.57,.42,86),(.88,.19,74)):
            y+=snap(at,gain,f)
        y+=np.sin(np.pi*t/d)**2*np.exp(-2*t)*(.15*low+.07*mid)
    dry=y.copy()
    for delay,gain in ((.023,.12),(.059,.08),(.137,.035)):
        k=round(delay*RATE)
        y[k:]+=gain*dry[:-k]
    y*=np.minimum(1,t/.018)*np.minimum(1,(d-t)/.12)
    y*=.43/max(float(np.max(np.abs(y))),1e-9)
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
