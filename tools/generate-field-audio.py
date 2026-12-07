"""Original field cues. Encode without playback; never write shipped assets automatically."""
import argparse
import io
import subprocess
from pathlib import Path
import numpy as np
import soundfile as sf

RATE = 44100

def synth(name):
    duration = {"listener_call": .7, "horizon_tension": 1.4}[name]
    t = np.arange(round(RATE * duration)) / RATE
    if name == "listener_call":
        y = (.35*np.sin(2*np.pi*(240*t+210*t*t))+.18*np.sin(2*np.pi*(481*t+85*t*t)))*(.65+.35*np.sin(2*np.pi*17*t)**2)*np.exp(-3*t)
    else:
        y = (.3*np.sin(2*np.pi*(72*t+13*t*t))+.14*np.sin(2*np.pi*(149*t+37*t*t))+.07*np.sin(2*np.pi*(303*t+57*t*t)))*(.45+.55*np.sin(np.pi*t/duration)**2)
    y *= np.minimum(1,t/.045)*np.minimum(1,(duration-t)/.08)
    f=io.BytesIO()
    sf.write(f,y,RATE,format="WAV",subtype="PCM_16")
    return subprocess.run(["ffmpeg","-hide_banner","-loglevel","error","-i","pipe:0","-c:a","libvorbis","-q:a","1","-f","ogg","pipe:1"],input=f.getvalue(),capture_output=True,check=True).stdout

if __name__ == "__main__":
    parser=argparse.ArgumentParser()
    parser.add_argument("output",type=Path)
    args=parser.parse_args()
    args.output.mkdir(parents=True,exist_ok=True)
    for name in ("listener_call","horizon_tension"):
        with (args.output/(name+".ogg")).open("xb") as out:
            out.write(synth(name))
# Encoder versions and Ogg serial numbers may differ. Shipped SHA-256 is pinned separately.
