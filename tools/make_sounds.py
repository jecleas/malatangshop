"""Tiny chiptune synthesizer: pulse-wave melody, triangle bass, bell 'jingles'. Writes 16-bit mono WAVs."""
import math, random, struct, sys, wave, os
SR = 22050
OUT = sys.argv[1]
NOTE = {'C':0,'C#':1,'D':2,'D#':3,'E':4,'F':5,'F#':6,'G':7,'G#':8,'A':9,'A#':10,'B':11}
def freq(n):
    if n == 'R': return 0
    name, octv = n[:-1], int(n[-1])
    return 440 * 2 ** ((NOTE[name] + 12 * (octv + 1) - 69) / 12)

def env(i, n, a=0.006, r=0.04, sus=0.65):
    t, dur = i / SR, n / SR
    if t < a: return t / a
    level = sus + (1 - sus) * math.exp(-(t - a) * 18)
    if t > dur - r: level *= max(0, (dur - t) / r)
    return level

def pulse(f, n, duty=0.25, vol=0.25):
    if f == 0: return [0.0] * n
    return [vol * env(i, n) * (1 if (i * f / SR) % 1 < duty else -1) for i in range(n)]

def tri(f, n, vol=0.35):
    if f == 0: return [0.0] * n
    return [vol * env(i, n, sus=0.8) * (4 * abs((i * f / SR) % 1 - 0.5) - 1) for i in range(n)]

def bell(n, vol=0.22, base=2600):
    """Sleigh-bell jingle: a few high metallic partials + a little noise, quick decay."""
    out = []
    for i in range(n):
        t = i / SR; d = math.exp(-t * 28)
        s = sum(math.sin(2 * math.pi * base * k * t) for k in (1, 1.47, 2.09))
        out.append(vol * d * (s / 3 * 0.7 + random.uniform(-1, 1) * 0.3))
    return out

def mix(track, sig, start):
    need = start + len(sig)
    if need > len(track): track.extend([0.0] * (need - len(track)))
    for i, v in enumerate(sig): track[start + i] += v

def save(name, data):
    peak = max(1e-6, max(abs(x) for x in data))
    with wave.open(os.path.join(OUT, name), 'w') as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes(b''.join(struct.pack('<h', int(max(-1, min(1, x / peak * 0.85)) * 32767)) for x in data))

def song2(melody, chords, bpm, bar_beats, bells=False, duty=0.25, bell_every=2):
    """Like song(), but any time signature: one chord per bar, bass on the bar's first beat and halfway."""
    beat = 60 / bpm; track = []; t = 0.0
    for note, beats in melody:
        n = int(beats * beat * SR)
        mix(track, pulse(freq(note), int(n * 0.92), duty), int(t * SR)); t += beats * beat
    total = t
    for bar, (root, fifth) in enumerate(chords):
        for k, note in ((0, root), (bar_beats / 2, fifth)):
            start = (bar * bar_beats + k) * beat
            if start >= total: break
            mix(track, tri(freq(note), int(beat * SR * bar_beats / 2 * 0.8)), int(start * SR))
        if bells:
            for q in range(1, int(bar_beats), bell_every):
                start = (bar * bar_beats + q) * beat
                if start < total: mix(track, bell(int(beat * SR * 0.5)), int(start * SR))
    return track

C, F, G, Am = ('C3','G3'), ('F2','C3'), ('G2','D3'), ('A2','E3')

# Jasmine Flower (Mo Li Hua), a traditional Chinese folk song: public domain
ml = [('E5',1),('E5',.5),('G5',.5),('A5',.5),('C6',.5),('C6',.5),('A5',.5), ('G5',1),('G5',.5),('A5',.5),('G5',2),
      ('E5',1),('E5',.5),('G5',.5),('A5',.5),('C6',.5),('C6',.5),('A5',.5), ('G5',1),('G5',.5),('A5',.5),('G5',2),
      ('G5',1),('G5',1),('G5',1),('E5',.5),('G5',.5), ('A5',1),('A5',1),('G5',2),
      ('E5',1),('D5',.5),('E5',.5),('G5',1),('E5',.5),('D5',.5), ('C5',1),('C5',.5),('D5',.5),('C5',2),
      ('E5',.5),('D5',.5),('C5',.5),('E5',.5),('D5',1.5),('E5',.5), ('G5',1),('A5',.5),('C6',.5),('G5',2),
      ('D5',1),('E5',.5),('G5',.5),('D5',.5),('E5',.5),('C5',.5),('A4',.5), ('G4',2),('A4',1),('C5',1),
      ('D5',1.5),('E5',.5),('C5',.5),('D5',.5),('C5',.5),('A4',.5), ('G4',4)]
chords = [C, C, C, C, C, F, C, C, G, C, G, G, G, C]
save('music_jasmine.wav', song2(ml, chords, 116, 4, bells=False, duty=0.25))
save('music_jasmine_slow.wav', song2(ml, chords, 84, 4, bells=False, duty=0.5))
