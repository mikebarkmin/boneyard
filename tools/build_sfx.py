#!/usr/bin/env python3
"""Synthesizes Boneyard's scoring sounds into domino-game/src/main/resources/assets/sfx/.

Every sound is made from sine partials, noise and a little crypt reverb, so they are our own
(no licence questions) and tuned to one scale: a combo climbs the A minor pentatonic, step by
step, which is what makes a long chain feel like it is building up.

    python3 tools/build_sfx.py            # writes the .ogg files (needs numpy, scipy, ffmpeg)

Sounds (the game addresses them in Sfx.java):
  bone_0 .. bone_13   points: a hollow bone xylophone, one note per step, rising
  mult_0 .. mult_13   + Mult: a ghostly glass bell on the same notes
  xmult_0 .. xmult_5  x Mult: a deep bell that bends upwards, with a thump
  tick_0 .. tick_7    the score counting up
  total, total_big    the result of a play lands (big: it beat the line on its own)
  fire                soul fire catches
  crossed             the score line is crossed
  crumble             a rotten stone crumbles to dust
"""
import os
import subprocess
import tempfile
import wave

import numpy as np
from scipy.signal import fftconvolve

RATE = 44100
OUT = os.path.join(os.path.dirname(__file__), "..", "domino-game", "src", "main", "resources", "assets", "sfx")
RNG = np.random.default_rng(7)

# A minor pentatonic from A3 upwards
SEMIS = [0, 3, 5, 7, 10]
SCALE = [220.0 * 2 ** ((12 * (i // 5) + SEMIS[i % 5]) / 12) for i in range(16)]


def t_of(seconds):
    return np.arange(int(RATE * seconds)) / RATE


def env(t, attack, decay):
    a = np.clip(t / max(attack, 1e-4), 0, 1)
    return a * np.exp(-t / decay)


def reverb(x, size=0.9, mix=0.22):
    """A small stone room: convolution with decaying noise."""
    x = np.array(x, dtype=np.float64)
    taper = min(len(x), int(RATE * 0.06))   # no click where the dry sound ends
    x[-taper:] *= np.linspace(1, 0, taper) ** 2
    n = int(RATE * size)
    tt = np.arange(n) / RATE
    ir = RNG.standard_normal(n) * np.exp(-tt / (size / 5))
    ir[: int(RATE * 0.012)] = 0  # first reflections arrive a little late
    ir /= np.sqrt(np.sum(ir ** 2))
    dry = np.concatenate([x, np.zeros(n)])
    wet = fftconvolve(x, ir)[: len(dry)]
    wet = np.pad(wet, (0, len(dry) - len(wet)))
    return dry * (1 - mix) + wet * mix


def bone(freq):
    """A hollow bone xylophone: a woody fundamental, a high overtone, a click."""
    t = t_of(0.5)
    y = np.sin(2 * np.pi * freq * t) * env(t, 0.002, 0.16)
    y += 0.35 * np.sin(2 * np.pi * freq * 3.98 * t) * env(t, 0.001, 0.04)
    y += 0.12 * np.sin(2 * np.pi * freq * 9.1 * t) * env(t, 0.001, 0.015)
    click = RNG.standard_normal(len(t)) * env(t, 0.0005, 0.004) * 0.3
    return reverb(y + click, 0.6, 0.18)


def glass(freq):
    """A ghostly glass bell: inharmonic partials, two voices a little apart."""
    t = t_of(0.9)
    y = np.zeros_like(t)
    for detune in (0.997, 1.003):
        f = freq * detune
        y += np.sin(2 * np.pi * f * t) * env(t, 0.003, 0.35)
        y += 0.5 * np.sin(2 * np.pi * f * 2.76 * t) * env(t, 0.002, 0.18)
        y += 0.25 * np.sin(2 * np.pi * f * 5.4 * t) * env(t, 0.001, 0.07)
    return reverb(y * 0.5, 1.0, 0.28)


def deep_bell(freq, bend=1.25):
    """x Mult: a heavy bell whose pitch rises, a thump below it, a breath of noise."""
    t = t_of(1.3)
    glide = freq * (1 + (bend - 1) * (1 - np.exp(-t / 0.08)))
    phase = 2 * np.pi * np.cumsum(glide) / RATE
    y = np.sin(phase) * env(t, 0.003, 0.5)
    y += 0.45 * np.sin(phase * 2.0) * env(t, 0.002, 0.3)
    y += 0.3 * np.sin(phase * 3.01) * env(t, 0.002, 0.15)
    thump = np.sin(2 * np.pi * 55 * t * (1 + 2 * np.exp(-t / 0.03))) * env(t, 0.001, 0.09)
    noise = RNG.standard_normal(len(t)) * env(t, 0.005, 0.05) * 0.15
    return reverb(y * 0.8 + thump * 0.9 + noise, 1.2, 0.3)


def tick(freq):
    t = t_of(0.07)
    y = np.sin(2 * np.pi * freq * t) * env(t, 0.0005, 0.012)
    return y * 0.6


def chord(freqs, length, spread=0.0, decay=0.8):
    """Bell tones, started one after another (an arpeggio) when spread > 0."""
    t = t_of(length)
    y = np.zeros_like(t)
    for k, f in enumerate(freqs):
        start = int(RATE * spread * k)
        tt = t[: len(t) - start]
        tone = np.sin(2 * np.pi * f * tt) * env(tt, 0.004, decay)
        tone += 0.4 * np.sin(2 * np.pi * f * 2.0 * tt) * env(tt, 0.003, decay / 2)
        tone += 0.2 * np.sin(2 * np.pi * f * 3.0 * tt) * env(tt, 0.002, decay / 4)
        y[start:] += tone
    return y / max(1, len(freqs) ** 0.7)


def whoosh(length, low, high):
    """Filtered noise whose band sweeps from low to high: fire catching."""
    t = t_of(length)
    noise = RNG.standard_normal(len(t))
    spec = np.fft.rfft(noise)
    freqs = np.fft.rfftfreq(len(t), 1 / RATE)
    centre = np.sqrt(low * high)
    spec *= np.exp(-((np.log(freqs + 1) - np.log(centre)) ** 2) / 0.8)
    band = np.fft.irfft(spec, len(t))
    band /= np.max(np.abs(band)) + 1e-9
    shape = np.sin(np.pi * np.clip(t / length, 0, 1)) ** 1.5
    # a slow flutter, like flames
    flutter = 0.75 + 0.25 * np.sin(2 * np.pi * 9 * t + 3 * np.sin(2 * np.pi * 2 * t))
    return band * shape * flutter * 0.7


def boom(length=0.8):
    t = t_of(length)
    f = 70 * (1 + 1.5 * np.exp(-t / 0.05))
    return np.sin(2 * np.pi * np.cumsum(f) / RATE) * env(t, 0.002, 0.25)


def crumble(length=0.7):
    """Dry grains of rotten bone falling apart: a crack, many tiny clicks thinning out, a dull thud."""
    t = t_of(length)
    y = np.zeros_like(t)
    for _ in range(90):
        start = int(RATE * length * 0.8 * RNG.random() ** 1.8)   # dense at first, then sparse
        n = int(RATE * 0.006)
        if start + n >= len(t):
            continue
        tt = np.arange(n) / RATE
        grain = RNG.standard_normal(n) * np.exp(-tt / 0.0015)
        y[start:start + n] += grain * (0.4 + 0.6 * RNG.random()) * (1 - start / len(t))
    # muffle the grains: earth, not glass
    spec = np.fft.rfft(y)
    freqs = np.fft.rfftfreq(len(y), 1 / RATE)
    spec *= 1 / (1 + (freqs / 2500) ** 2)
    y = np.fft.irfft(spec, len(y))
    y /= np.max(np.abs(y)) + 1e-9
    crack = RNG.standard_normal(len(t)) * env(t, 0.0005, 0.012) * 0.9
    thud = np.sin(2 * np.pi * 90 * t * (1 + 0.8 * np.exp(-t / 0.02))) * env(t, 0.002, 0.07) * 0.8
    return reverb(y * 0.8 + crack + thud, 0.7, 0.2)


def save(name, y, peak=0.85):
    y = np.asarray(y, dtype=np.float64)
    # fade out the tail, normalise, write a WAV, encode it as Ogg Vorbis
    fade = min(len(y), int(RATE * 0.05))
    y[-fade:] *= np.linspace(1, 0, fade)
    y = y / (np.max(np.abs(y)) + 1e-9) * peak
    pcm = (y * 32767).astype(np.int16)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as f:
        tmp = f.name
    with wave.open(tmp, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(pcm.tobytes())
    out = os.path.join(OUT, name + ".ogg")
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", tmp, "-c:a", "libvorbis", "-q:a", "4", out],
                   check=True)
    os.remove(tmp)


def main():
    os.makedirs(OUT, exist_ok=True)
    for i in range(14):
        # quieter low notes, brighter high ones: the climb is heard, not just the pitch
        save(f"bone_{i}", bone(SCALE[i + 2]), 0.6 + 0.02 * i)
        save(f"mult_{i}", glass(SCALE[i + 2] * 2), 0.5 + 0.02 * i)
    for i in range(6):
        save(f"xmult_{i}", deep_bell(SCALE[i], 1.2 + 0.05 * i), 0.8 + 0.03 * i)
    for i in range(8):
        save(f"tick_{i}", tick(SCALE[i + 5] * 4), 0.35)
    a, c, _, e, _ = SCALE[5:10]
    save("total", reverb(chord([a / 2, c / 2, e / 2, a], 1.4, 0.03, 0.6) + 0.5 * boom(1.4)[: int(RATE * 1.4)],
                         1.2, 0.3), 0.85)
    big = chord([a / 2, e / 2, a, c * 2, e * 2, a * 2], 2.0, 0.045, 0.9)
    big[: int(RATE * 0.8)] += 0.6 * boom(0.8)
    whoo = whoosh(2.0, 300, 3000) * 0.35
    save("total_big", reverb(big + whoo, 1.6, 0.35), 0.95)
    save("fire", reverb(whoosh(0.9, 200, 2400), 0.8, 0.2), 0.7)
    arp = chord([a, c * 2, e * 2, a * 2, c * 4, e * 4, a * 4], 2.4, 0.07, 0.9)
    arp[: int(RATE * 0.8)] += 0.8 * boom(0.8)
    save("crossed", reverb(arp, 1.8, 0.35), 0.95)
    save("crumble", crumble(), 0.8)
    print("wrote", len(os.listdir(OUT)), "sounds to", os.path.normpath(OUT))


if __name__ == "__main__":
    main()
