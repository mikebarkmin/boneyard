#!/usr/bin/env python3
"""Composes and synthesizes Boneyard's music into domino-game/src/main/resources/assets/music/.

Like the sounds (tools/build_sfx.py) the music is our own: notes written here, instruments made of
sine partials, plucked strings and noise, a stone-room reverb. Every track is in A minor, the key
of the scoring sounds, so a combo's rising notes always fit the music under it. Every track is a
seamless loop: the reverb tail is wrapped round to the start.

    python3 tools/build_music.py            # writes the .ogg files (needs numpy, scipy, ffmpeg)
    python3 tools/build_music.py --bosses-only

Tracks (the game picks one per screen, see Music.java):
  title    the Boneyard theme: bone xylophone over an organ, a bell and a choir
  crypt    the plots: calm and sparse, room for the scoring sounds
  studio   Ossa's studio: a waltz on harp and music box
  boss     fallback for a boss without a theme
  boss_*   a theme for each boss, keyed by its game ID
"""
import argparse
from dataclasses import dataclass
import os
import subprocess
import tempfile
from typing import Callable
import wave

import numpy as np
from scipy.signal import fftconvolve

RATE = 44100
OUT = os.path.join(os.path.dirname(__file__), "..", "domino-game", "src", "main", "resources", "assets", "music")
RNG = np.random.default_rng(11)

NAMES = {"C": 0, "C#": 1, "Db": 1, "D": 2, "D#": 3, "Eb": 3, "E": 4, "F": 5, "F#": 6, "Gb": 6, "G": 7,
         "G#": 8, "Ab": 8, "A": 9, "A#": 10, "Bb": 10, "B": 11}


def hz(note):
    """'A4' -> 440.0"""
    name, octave = note[:-1], int(note[-1])
    return 440.0 * 2 ** ((NAMES[name] + 12 * (octave + 1) - 69) / 12)


CHORDS = {
    "Am": ["A2", "E3", "A3", "C4", "E4"], "F": ["F2", "C3", "F3", "A3", "C4"],
    "Dm": ["D2", "A2", "D3", "F3", "A3"], "E": ["E2", "B2", "E3", "G#3", "B3"],
    "C": ["C3", "G3", "C4", "E4", "G4"], "G": ["G2", "D3", "G3", "B3", "D4"],
    "Bb": ["A#2", "F3", "A#3", "D4", "F4"],
}


def t_of(seconds):
    return np.arange(int(RATE * seconds)) / RATE


def adsr(n, attack, release, decay=None):
    t = np.arange(n) / RATE
    e = np.clip(t / max(attack, 1e-4), 0, 1)
    if decay:
        e = e * np.exp(-t / decay)
    rel = min(n, int(RATE * release))
    if rel > 0:
        e[-rel:] *= np.linspace(1, 0, rel) ** 1.5
    return e


# ---- instruments -------------------------------------------------------------------------------

def pad(freqs, seconds, bright=4.0, attack=1.2):
    """A slow, soft string-and-air pad: detuned saw-like partials, darkened."""
    t = t_of(seconds)
    y = np.zeros_like(t)
    vib = 1 + 0.003 * np.sin(2 * np.pi * 4.5 * t)
    for f in freqs:
        for cents in (-7, 0, 7):
            ff = f * 2 ** (cents / 1200)
            phase = 2 * np.pi * ff * np.cumsum(vib) / RATE + RNG.random() * 6.28
            for n in range(1, 9):
                y += np.sin(phase * n) * np.exp(-n / bright) / n
    return y * adsr(len(t), attack, min(1.5, seconds / 2)) / (len(freqs) * 3)


def organ(freqs, seconds):
    """A church organ: drawbar partials and a slow tremolo."""
    t = t_of(seconds)
    y = np.zeros_like(t)
    trem = 1 + 0.08 * np.sin(2 * np.pi * 5.5 * t)
    for f in freqs:
        for n, a in ((0.5, 0.5), (1, 1.0), (2, 0.6), (3, 0.35), (4, 0.25), (6, 0.12)):
            y += a * np.sin(2 * np.pi * f * n * t + RNG.random() * 6.28)
    return y * trem * adsr(len(t), 0.08, 0.4) / len(freqs)


def choir(freqs, seconds):
    """'Ooh': partials shaped by two vowel formants, a gentle vibrato."""
    t = t_of(seconds)
    y = np.zeros_like(t)
    for f in freqs:
        vib = 1 + 0.006 * np.sin(2 * np.pi * (5 + RNG.random()) * t + RNG.random() * 6)
        phase = 2 * np.pi * f * np.cumsum(vib) / RATE
        for n in range(1, 14):
            fn = f * n
            formant = np.exp(-((fn - 380) / 160) ** 2) + 0.5 * np.exp(-((fn - 800) / 220) ** 2) + 0.05
            y += np.sin(phase * n) * formant
    return y * adsr(len(t), 0.9, min(1.2, seconds / 2)) / len(freqs)


def bone(freq, seconds=0.9):
    """The bone xylophone of the scoring sounds."""
    t = t_of(seconds)
    y = np.sin(2 * np.pi * freq * t) * adsr(len(t), 0.002, 0.05, 0.22)
    y += 0.35 * np.sin(2 * np.pi * freq * 3.98 * t) * adsr(len(t), 0.001, 0.05, 0.05)
    y += 0.1 * np.sin(2 * np.pi * freq * 9.1 * t) * adsr(len(t), 0.001, 0.02, 0.015)
    return y


def music_box(freq, seconds=1.2):
    t = t_of(seconds)
    y = np.sin(2 * np.pi * freq * t) * adsr(len(t), 0.002, 0.1, 0.5)
    y += 0.3 * np.sin(2 * np.pi * freq * 3.01 * t) * adsr(len(t), 0.001, 0.05, 0.12)
    y += 0.12 * np.sin(2 * np.pi * freq * 5.4 * t) * adsr(len(t), 0.001, 0.02, 0.04)
    return y


def pluck(freq, seconds=1.5, bright=0.5):
    """A plucked string (Karplus-Strong), computed a period at a time."""
    n = int(RATE * seconds)
    period = max(2, int(RATE / freq))
    y = np.zeros(n + period)
    noise = RNG.uniform(-1, 1, period)
    # soften the pluck: a darker string
    for _ in range(int(3 * (1 - bright)) + 1):
        noise = 0.5 * (noise + np.roll(noise, 1))
    y[:period] = noise
    decay = 0.996
    for start in range(period, n + period, period):
        prev = y[start - period:start]
        block = 0.5 * (prev + np.roll(prev, 1)) * decay
        end = min(start + period, n + period)
        y[start:end] = block[: end - start]
    return y[period:] * adsr(n, 0.002, 0.08)


def bass(freq, seconds, sustain=False):
    t = t_of(seconds)
    env = adsr(len(t), 0.01, 0.2) if sustain else adsr(len(t), 0.005, 0.15, 0.6)
    return (np.sin(2 * np.pi * freq * t) + 0.35 * np.sin(4 * np.pi * freq * t)
            + 0.1 * np.sin(6 * np.pi * freq * t)) * env


def bell(freq, seconds=4.0):
    """A funeral bell: inharmonic partials, the hum below and the strike above."""
    t = t_of(seconds)
    y = np.zeros_like(t)
    for ratio, amp, dec in ((0.5, 0.5, 3.0), (1, 1.0, 2.2), (1.19, 0.5, 1.5), (1.5, 0.35, 1.2),
                            (2.0, 0.4, 0.9), (2.74, 0.25, 0.5), (3.76, 0.15, 0.3)):
        y += amp * np.sin(2 * np.pi * freq * ratio * t) * np.exp(-t / dec)
    return y * adsr(len(t), 0.002, 0.3)


def drum(seconds=0.6, pitch=60):
    """A low, soft tom: a heartbeat."""
    t = t_of(seconds)
    f = pitch * (1 + 1.2 * np.exp(-t / 0.04))
    y = np.sin(2 * np.pi * np.cumsum(f) / RATE) * np.exp(-t / 0.16)
    y += RNG.standard_normal(len(t)) * np.exp(-t / 0.01) * 0.15
    return y


def tick(seconds=0.12):
    """A bone knocked on wood."""
    t = t_of(seconds)
    return (np.sin(2 * np.pi * 1800 * t) * np.exp(-t / 0.008) + RNG.standard_normal(len(t))
            * np.exp(-t / 0.004) * 0.3)


# ---- a track -----------------------------------------------------------------------------------

class Track:
    """A stereo buffer of a fixed length in beats; notes are added at beats, wrapped round."""

    def __init__(self, bpm, beats):
        self.beat = 60 / bpm
        self.length = int(RATE * self.beat * beats)
        self.left = np.zeros(self.length + RATE * 8)
        self.right = np.zeros(self.length + RATE * 8)

    def add(self, sound, at_beat, gain=1.0, pan=0.0):
        start = int(RATE * self.beat * at_beat)
        end = min(start + len(sound), len(self.left))
        s = sound[: end - start] * gain
        self.left[start:end] += s * np.sqrt(0.5 * (1 - pan))
        self.right[start:end] += s * np.sqrt(0.5 * (1 + pan))

    def seconds(self, beats):
        return self.beat * beats

    def render(self, room=2.2, wet=0.3):
        """Reverb, wrap the tail round (a seamless loop), a gentle limiter."""
        out = []
        for ch, seed in ((self.left, 1), (self.right, 2)):
            rng = np.random.default_rng(seed)
            n = int(RATE * room)
            tt = np.arange(n) / RATE
            ir = rng.standard_normal(n) * np.exp(-tt / (room / 5))
            ir[: int(RATE * 0.02)] = 0
            ir /= np.sqrt(np.sum(ir ** 2))
            mixed = ch * (1 - wet) + fftconvolve(ch, ir)[: len(ch)] * wet * 1.6
            loop = mixed[: self.length].copy()
            tail = mixed[self.length:]
            loop[: len(tail)] += tail[: self.length]
            out.append(loop)
        y = np.stack(out, axis=1)
        y /= np.max(np.abs(y)) + 1e-9
        return np.tanh(y * 1.3) / np.tanh(1.3)


def melody(track, bars, start_bar, beats_per_bar, voice, gain, pan=0.0, octave=0, length=None):
    """bars: one string per bar, 'E5:1 C5:.5 -:.5 ...' (note or '-' rest, length in beats)."""
    for b, bar in enumerate(bars):
        at = (start_bar + b) * beats_per_bar
        for token in bar.split():
            note, dur = token.split(":")
            dur = float(dur)
            if note != "-":
                f = hz(note) * 2 ** octave
                snd = voice(f, track.seconds(dur) + (length or 0.8)) if length is not None else voice(f)
                track.add(snd, at, gain, pan)
            at += dur


def save(name, y, peak=0.8):
    pcm = (y * peak * 32767).astype(np.int16)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as f:
        tmp = f.name
    with wave.open(tmp, "wb") as w:
        w.setnchannels(2)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(pcm.tobytes())
    out = os.path.join(OUT, name + ".ogg")
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", tmp, "-c:a", "libvorbis", "-q:a", "4", out],
                   check=True)
    os.remove(tmp)
    print(f"{name}: {len(y) / RATE:.1f} s")


# ---- the tracks --------------------------------------------------------------------------------

def title():
    """The Boneyard theme: 16 bars of 4/4 at 72 bpm, Am F Dm E."""
    prog = ["Am", "F", "Dm", "E"] * 4
    tr = Track(72, 16 * 4)
    for i, c in enumerate(prog):
        notes = [hz(n) for n in CHORDS[c][1:]]
        tr.add(organ(notes, tr.seconds(4) + 0.3), i * 4, 0.22, -0.2)
        tr.add(pad([hz(n) for n in CHORDS[c][2:]], tr.seconds(4) + 1.0), i * 4, 0.3, 0.3)
        tr.add(bass(hz(CHORDS[c][0]), tr.seconds(4), sustain=True), i * 4, 0.35)
        if i % 4 == 0:
            tr.add(bell(hz("A2")), i * 4, 0.35, 0.1)
        if i >= 8:
            tr.add(choir([hz(n) for n in CHORDS[c][2:4]], tr.seconds(4) + 0.6), i * 4, 0.3, -0.3)
    theme = [
        "A4:1 C5:.5 E5:.5 A5:1.5 G5:.5", "F5:1 E5:.5 C5:.5 A4:2", "D5:1 F5:.5 A5:.5 G5:1 F5:1",
        "E5:1.5 D5:.5 B4:1 G#4:1",
        "A4:1 C5:.5 E5:.5 A5:1.5 B5:.5", "C6:1 A5:.5 F5:.5 E5:2", "D5:.5 E5:.5 F5:1 D5:1 B4:1",
        "E5:2 -:1 E4:1",
    ]
    ending = theme[:4] + ["A4:1 C5:.5 E5:.5 A5:1.5 B5:.5", "C6:1 A5:.5 F5:.5 E5:2",
                          "D5:.5 E5:.5 F5:1 D5:1 B4:1", "B4:1 D5:1 G#4:1 B4:1"]
    melody(tr, theme, 0, 4, bone, 0.5, 0.15)
    melody(tr, ending, 8, 4, bone, 0.5, 0.15)
    melody(tr, ending[4:], 12, 4, music_box, 0.18, -0.4, octave=1)
    return tr.render(2.6, 0.32)


def crypt():
    """The plots: 32 bars of 4/4 at 80 bpm, calm, with room for the scoring sounds above."""
    prog = ["Am", "C", "G", "Am", "F", "C", "Dm", "E"] * 4
    tr = Track(80, 32 * 4)
    for i, c in enumerate(prog):
        tr.add(pad([hz(n) for n in CHORDS[c][1:4]], tr.seconds(4) + 1.2, bright=3.0, attack=1.6), i * 4, 0.32,
               0.25 if i % 2 else -0.25)
        root = hz(CHORDS[c][0])
        tr.add(pluck(root, 2.0, 0.3), i * 4, 0.45)
        tr.add(pluck(root * 1.5, 1.5, 0.3), i * 4 + 2.5, 0.25)
        if 8 <= i < 16 or i >= 24:
            # a music box remembers a tune, softly, over the second and fourth quarter
            arp = CHORDS[c][2:]
            for k in range(4):
                tr.add(music_box(hz(arp[k % len(arp)]) * 2), i * 4 + k + 0.5, 0.06, 0.5 - 0.3 * k)
        if i % 8 == 0:
            tr.add(bell(hz("A2"), 5.0), i * 4, 0.16)
    motif = ["E5:1 C5:1 A4:2", "-:4", "D5:1 B4:1 G4:2", "-:4", "F5:1 E5:1 C5:2", "-:4", "D5:1 E5:1 B4:2", "-:4"]
    melody(tr, motif, 4, 4, bone, 0.22, -0.2)
    melody(tr, motif, 20, 4, bone, 0.22, 0.2)
    return tr.render(2.8, 0.35)


def studio():
    """Ossa's studio: a waltz, 32 bars of 3/4 at 108 bpm, harp and music box."""
    prog = ["Am", "Am", "Dm", "Dm", "G", "G", "C", "C", "F", "F", "Dm", "Dm", "E", "E", "Am", "Am"] * 2
    tr = Track(108, 32 * 3)
    for i, c in enumerate(prog):
        notes = CHORDS[c]
        tr.add(pluck(hz(notes[0]), 1.6, 0.4), i * 3, 0.55)
        for beat in (1, 2):
            for n in notes[2:4]:
                tr.add(pluck(hz(n), 0.9, 0.6), i * 3 + beat, 0.2, 0.35)
        tr.add(pad([hz(n) for n in notes[2:]], tr.seconds(3) + 0.8, bright=2.5, attack=0.6), i * 3, 0.12, -0.3)
    tune = ["E5:2 A5:1", "G5:1 F5:1 E5:1", "F5:2 D5:1", "A5:3", "G5:2 B4:1", "D5:1 G5:1 F5:1", "E5:2 C5:1",
            "G5:3", "A5:2 F5:1", "C6:1 A5:1 F5:1", "D5:2 F5:1", "A5:2 G5:1", "G#5:2 E5:1", "B5:1 G#5:1 E5:1",
            "A5:2 E5:1", "A4:3"]
    melody(tr, tune, 0, 3, music_box, 0.38, -0.15)
    # the second time round the harp takes the tune, the music box answers an octave up
    melody(tr, tune, 16, 3, lambda f: pluck(f, 1.4, 0.7), 0.42, 0.1)
    melody(tr, tune[::2], 17, 6, music_box, 0.12, 0.5, octave=1)
    return tr.render(1.8, 0.25)


def boss():
    """A boss plot: 16 bars of 4/4 at 96 bpm, a heartbeat, a creeping bass, the choir."""
    prog = ["Am", "Am", "Bb", "Am", "Am", "F", "E", "E"] * 2
    tr = Track(96, 16 * 4)
    ostinato = ["A2", "A2", "A3", "A2", "A#2", "A2", "E3", "A2"]
    for i, c in enumerate(prog):
        shift = {"Bb": 1, "F": -4, "E": -5}.get(c, 0)
        for k, n in enumerate(ostinato):
            f = hz(n) * 2 ** (shift / 12)
            tr.add(bass(f, tr.seconds(0.5) + 0.1), i * 4 + k * 0.5, 0.32 if k % 2 == 0 else 0.22)
        # the heartbeat: lub-dub
        tr.add(drum(0.6, 55), i * 4, 0.7)
        tr.add(drum(0.5, 50), i * 4 + 0.5, 0.45)
        tr.add(drum(0.6, 55), i * 4 + 2, 0.6)
        tr.add(drum(0.5, 50), i * 4 + 2.5, 0.4)
        if i >= 4:
            for b in (1, 3):
                tr.add(tick(), i * 4 + b + 0.75, 0.12, 0.6)
        tr.add(choir([hz(n) for n in CHORDS[c][2:5]], tr.seconds(4) + 0.6), i * 4, 0.28, -0.25)
        if i % 4 == 0:
            tr.add(bell(hz("A2"), 4.0), i * 4, 0.3, 0.2)
    lament = ["E5:4", "F5:2 E5:2", "F5:4", "E5:3 D5:1", "C5:2 B4:2", "C5:4", "B4:2 G#4:2", "B4:4"]
    melody(tr, lament, 8, 4, lambda f: choir([f], 2.6), 0.35, 0.3)
    melody(tr, ["A5:4", "-:4", "A#5:4", "-:4", "-:4", "A5:4", "G#5:4", "-:4"], 0, 4, bone, 0.18, -0.4)
    return tr.render(2.4, 0.3)


@dataclass(frozen=True)
class BossTheme:
    bpm: int
    meter: int
    chords: tuple[str, ...]
    motif: tuple[str, ...]
    lead: Callable[[float], np.ndarray]
    backing: Callable[[list[float], float], np.ndarray]
    bass_beats: tuple[float, ...]
    accents: tuple[float, ...]
    percussion: Callable[[], np.ndarray]


BOSS_THEMES = {
    # Squared-off mallet phrases and the scrape of a chisel.
    "mason": BossTheme(
        79, 4, ("Am", "Dm", "F", "E"),
        ("A4:1 A4:.5 C5:.5 E5:1 -:1", "D5:1 -:.5 A4:.5 F4:2",
         "F4:1 A4:1 C5:1 A4:1", "B4:1 G#4:1 E4:2"),
        bone, organ, (0, 2.5), (1, 2, 3.5), tick,
    ),
    # A ticking ledger clock and a hurried music-box figure in five.
    "accountant": BossTheme(
        112, 5, ("Am", "C", "Dm", "E"),
        ("A4:.5 E5:.5 C5:.5 E5:.5 A5:1 E5:1 C5:1",
         "G4:.5 C5:.5 E5:.5 G5:.5 E5:1 D5:1 C5:1",
         "A4:.5 D5:.5 F5:.5 A5:.5 F5:1 E5:1 D5:1",
         "B4:.5 E5:.5 G#5:.5 E5:.5 B4:1 G#4:1 E4:1"),
        music_box, pad, (0, 2, 4), (0.5, 1.5, 2.5, 3.5, 4.5), tick,
    ),
    # A fast, plucked 3+3 figure with a low heel-stomp.
    "matador": BossTheme(
        124, 6, ("Am", "G", "F", "E"),
        ("A4:1 C5:1 E5:1 A5:1 E5:1 C5:1", "B4:1 D5:1 G5:2 D5:1 B4:1",
         "A4:1 C5:1 F5:1 C6:1 F5:1 A4:1", "G#4:1 B4:1 E5:2 B4:1 G#4:1"),
        lambda f: pluck(f, 1.1, 0.85), organ, (0, 3), (0, 2, 3, 5), lambda: drum(0.35, 83),
    ),
    # Plainchant with measured, isolated bells.
    "purist": BossTheme(
        68, 3, ("Am", "Am", "Dm", "E"),
        ("E4:3", "A4:2 C5:1", "A4:1 F4:2", "G#4:1 E4:2"),
        lambda f: choir([f], 2.3), organ, (0,), (0,), lambda: bell(hz("A2"), 2.0),
    ),
    # High frozen chimes with long gaps and a soft, wide pad.
    "frost": BossTheme(
        76, 4, ("Am", "F", "C", "G"),
        ("E6:1 A5:1 -:2", "-:1 C6:.5 A5:.5 F5:2",
         "G5:1 E6:1 C6:2", "D6:1 B5:1 -:2"),
        music_box, pad, (0,), (), tick,
    ),
    # A greedy little low-register waltz with loose metallic rattling.
    "hoarder": BossTheme(
        107, 3, ("Am", "F", "Dm", "E"),
        ("A3:.5 C4:.5 E4:1 G4:1", "F3:1 A3:.5 C4:.5 F4:1",
         "D4:.5 F4:.5 A4:1 F4:1", "E4:1 G#3:.5 B3:.5 E4:1"),
        lambda f: pluck(f, 1.0, 0.45), pad, (0, 1.5), (1, 1.25, 2.5), lambda: bell(hz("E5"), 0.25),
    ),
    # Four notes in a mirror, with an off-center pulse.
    "mirror": BossTheme(
        90, 4, ("Am", "C", "C", "Am"),
        ("A4:1 C5:1 E5:1 G5:1", "C5:1 E5:1 G5:1 B5:1",
         "B5:1 G5:1 E5:1 C5:1", "G5:1 E5:1 C5:1 A4:1"),
        lambda f: bell(f, 1.5), choir, (0.5, 2.5), (3.5,), lambda: drum(0.4, 52),
    ),
    # A swung bone-xylophone hustle with walking bass.
    "gambler": BossTheme(
        119, 4, ("Am", "Dm", "F", "E"),
        ("-:.67 A4:.33 C5:.67 E5:.33 G5:1 E5:1", "F5:.67 A5:.33 F5:1 D5:.67 C5:.33 A4:1",
         "C5:1 -:.67 A4:.33 F4:.67 A4:.33 C5:1", "B4:.67 G#4:.33 E4:1 -:.67 G#4:.33 B4:1"),
        bone, pad, (0, 1, 2, 3), (1, 2.67, 3), tick,
    ),
    # An unsteady seven-beat floor, falling notes and subsiding stone.
    "collapse": BossTheme(
        115, 7, ("Am", "Dm", "Am", "E"),
        ("E4:1 C4:1 A3:1 -:2 E3:2", "F4:1 D4:1 A3:1 -:2 D3:2",
         "C4:1 B3:1 A3:1 -:2 E3:2", "B3:1 G#3:1 E3:1 -:2 E3:2"),
        lambda f: bell(f, 1.2), pad, (0, 3, 5), (0, 3, 3.25, 5), lambda: drum(0.7, 42),
    ),
    # A processional organ quotes the game's title theme over a funeral bell.
    "king": BossTheme(
        84, 4, ("Am", "F", "Dm", "E"),
        ("A4:1 C5:.5 E5:.5 A5:1.5 G5:.5", "F5:1 E5:.5 C5:.5 A4:2",
         "D5:1 F5:.5 A5:.5 G5:1 F5:1", "E5:1.5 D5:.5 B4:1 G#4:1"),
        lambda f: organ([f], 1.3), choir, (0, 1.5, 2, 3.5), (0, 2), lambda: drum(0.7, 48),
    ),
}


def boss_theme(theme):
    """Three passes of a four-bar phrase: statement, low answer, fuller reprise."""
    track = Track(theme.bpm, 12 * theme.meter)
    for bar, chord in enumerate(theme.chords * 3):
        start = bar * theme.meter
        root, fifth, *upper = [hz(note) for note in CHORDS[chord]]
        backing = theme.backing(upper, track.seconds(theme.meter) + 0.8)
        track.add(backing, start, 0.28 if bar < 8 else 0.38, -0.24)
        for i, beat in enumerate(theme.bass_beats):
            pitch = fifth if i % 2 else root
            track.add(bass(pitch, track.seconds(0.8)), start + beat, 0.27 if i == 0 else 0.19)
        for i, beat in enumerate(theme.accents):
            hit = theme.percussion()
            attack = int(RATE * 0.004)
            hit[:attack] *= np.linspace(0, 1, attack)
            track.add(hit, start + beat, 0.26 if i == 0 else 0.13, (-1) ** i * 0.2)

    melody(track, theme.motif, 0, theme.meter, theme.lead, 0.37, 0.12)
    melody(track, theme.motif, 4, theme.meter, theme.lead, 0.25, -0.3, octave=-1)
    melody(track, theme.motif, 8, theme.meter, theme.lead, 0.40, 0.12)
    for bar in (8, 10):
        root = hz(CHORDS[theme.chords[bar % 4]][0])
        track.add(bell(root, 2.0), bar * theme.meter, 0.12, -0.18)
    audio = track.render(2.4, 0.27)
    # Taper the boundary briefly so independent Vorbis frames do not click on restart.
    taper = np.linspace(0, 1, int(RATE * 0.005))[:, None]
    audio[:len(taper)] *= taper
    audio[-len(taper):] *= taper[::-1]
    return audio


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--bosses-only", action="store_true", help="regenerate only the individual boss themes")
    args = parser.parse_args()
    os.makedirs(OUT, exist_ok=True)
    # Compose the boss themes before any other track so selective regeneration uses the same RNG.
    # Save and restore the state so the existing tracks retain their original rendering.
    original_state = RNG.bit_generator.state
    for name, theme in BOSS_THEMES.items():
        save("boss_" + name, boss_theme(theme), peak=0.56)
    RNG.bit_generator.state = original_state
    if not args.bosses_only:
        for name, make in (("title", title), ("crypt", crypt), ("studio", studio), ("boss", boss)):
            save(name, make())


if __name__ == "__main__":
    main()
