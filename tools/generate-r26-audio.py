"""Original positional horror cues. No playback or automatic shipped-asset writes."""
import argparse, io, subprocess
from pathlib import Path
import numpy as np
import soundfile as sf
RATE=44100
DURATIONS={'umbra_warning':2.2,'umbra_windup':1.05,'excavation_cart':2.4}
def synth(name):
    d=DURATIONS[name]; t=np.arange(round(RATE*d))/RATE
    rng=np.random.default_rng({'umbra_warning':2601,'umbra_windup':2602,'excavation_cart':2603}[name])
    noise=rng.normal(size=len(t)); smooth=np.convolve(noise,np.ones(25)/25,mode='same'); grit=noise-smooth
    if name=='umbra_warning':
        y=(.19*np.sin(2*np.pi*(61*t+5*t*t))+.12*np.sin(2*np.pi*(93*t-3*t*t))+.07*np.sin(2*np.pi*(211*t+17*t*t)))*(.36+.64*np.sin(np.pi*t/d)**2)
        y+=.19*smooth*(.35+.65*np.sin(2*np.pi*2.7*t)**2)
        for at in (.38,1.19,1.71):
            u=np.maximum(t-at,0); y+=.085*np.sin(2*np.pi*(382*u+41*u*u))*np.exp(-15*u)*(t>=at)
    elif name=='umbra_windup':
        y=(.18*np.sin(2*np.pi*(78*t+38*t*t))+.12*np.sin(2*np.pi*(163*t+53*t*t))+.06*np.sin(2*np.pi*(419*t-44*t*t)))*np.minimum(1,t/.6)
        y+=.12*grit*np.sin(np.pi*t/d)**2
    else:
        y=.10*np.sin(2*np.pi*(49*t+4*t*t))+.11*smooth*(.5+.5*np.sin(2*np.pi*7*t)**2)
        for at in (.13,.49,.88,1.12,1.67,2.03):
            u=np.maximum(t-at,0); hit=(.09*np.sin(2*np.pi*337*u)+.065*np.sin(2*np.pi*551*u)+.04*np.sin(2*np.pi*811*u))*np.exp(-13*u)*(t>=at); y+=hit
        y+=.085*np.sin(2*np.pi*(513*t+35*t*t))*np.sin(np.pi*t/d)**4
    # Short synthetic reflections. Keep the source mono for positional attenuation.
    dry=y.copy()
    for delay,gain in ((.043,.19),(.091,.12),(.157,.08)):
        n=round(delay*RATE); y[n:]+=gain*dry[:-n]
    y*=np.minimum(1,t/.035)*np.minimum(1,(d-t)/.16)
    y*=.66/max(np.max(np.abs(y)),1e-9)
    wav=io.BytesIO(); sf.write(wav,y,RATE,format='WAV',subtype='PCM_16')
    return subprocess.run(['ffmpeg','-hide_banner','-loglevel','error','-i','pipe:0','-c:a','libvorbis','-q:a','1','-f','ogg','pipe:1'],input=wav.getvalue(),capture_output=True,check=True).stdout
if __name__=='__main__':
    p=argparse.ArgumentParser(); p.add_argument('output',type=Path); a=p.parse_args(); a.output.mkdir(parents=True,exist_ok=True)
    for name in DURATIONS:
        with (a.output/(name+'.ogg')).open('xb') as f: f.write(synth(name))
