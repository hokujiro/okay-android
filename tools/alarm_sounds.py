# Five original alarm tones, synthesised from scratch (no samples), to replace macOS system sounds.
import sys, wave, numpy as np
SR = 48000
out, ref = sys.argv[1], sys.argv[2]  

def t(d): return np.arange(int(SR * d)) / SR
def env(x, attack, decay):
    a = np.minimum(1, x / attack)
    return a * np.exp(-x / decay)
def bell(f, d, partials, decay):
    x = t(d)
    return sum(amp * np.sin(2*np.pi*f*r*x) * env(x, 0.002, decay/(1+i*0.8)) for i,(r,amp) in enumerate(partials))
def place(total, parts):
    y = np.zeros(int(SR*total))
    for start, s in parts:
        i = int(SR*start); y[i:i+len(s)] += s[:len(y)-i]
    return y

def glass():   # a struck glass: inharmonic partials, a second lighter strike
    p = [(1,1),(2.76,.45),(5.4,.2),(8.9,.08)]
    return place(1.65, [(0, bell(1568,1.65,p,.45)), (.18, .55*bell(1568,1.4,p,.4))])
def hero():    # a short rising fanfare, soft-square notes
    def note(f, d):
        x = t(d); s = np.tanh(2.2*np.sin(2*np.pi*f*x)) * env(x, .005, d*.6); return s
    fs = [523.25, 659.25, 783.99, 1046.5]
    return place(1.05, [(i*.11, note(f, .16 if i<3 else .7)) for i,f in enumerate(fs)])
def ping():    # one clean ping, long tail
    p = [(1,1),(2,.18),(3,.05)]
    return bell(1318.5, 1.5, p, .42)
def sosumi():  # two-note chime, wooden-ish
    p = [(1,1),(3.9,.25),(9.2,.06)]
    return place(1.54, [(0, bell(1318.5,.9,p,.22)), (.22, bell(1046.5,1.3,p,.3))])
def purr():    # a soft low purr: a warm tone pulsing ~22 times a second
    x = t(.76); car = np.sin(2*np.pi*196*x) + .35*np.sin(2*np.pi*392*x)
    am = .55 + .45*np.sin(2*np.pi*22*x)
    return car * am * np.minimum(1, x/.03) * np.minimum(1, (.76-x)/.12)

def rms_of(path):
    with wave.open(path) as w:
        a = np.frombuffer(w.readframes(w.getnframes()), np.int16).astype(float) / 32768
    return np.sqrt(np.mean(a**2)), np.max(np.abs(a))

for name, fn in [('glass',glass),('hero',hero),('ping',ping),('sosumi',sosumi),('purr',purr)]:
    y = fn()
    r, pk = rms_of(f'{ref}/alarm_{name}.wav')
    y = y / np.sqrt(np.mean(y**2)) * r            # same loudness as the sound it replaces
    y = y / max(1, np.max(np.abs(y)) / 0.89)       # but never above -1 dBFS
    fade = int(SR*.01); y[-fade:] *= np.linspace(1,0,fade)
    data = (np.repeat(y[:,None], 2, axis=1) * 32767).astype(np.int16)
    with wave.open(f'{out}/alarm_{name}.wav','wb') as w:
        w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR); w.writeframes(data.tobytes())
    print(name, round(len(y)/SR,2), 's')
