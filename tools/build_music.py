#!/usr/bin/env python3
"""Composes and synthesizes Boneyard's music into domino-game/src/main/resources/assets/music/.

Like the sounds (tools/build_sfx.py) the music is our own: notes written here, instruments made of
sine partials, plucked strings and noise, a stone-room reverb. Every track is in A minor, the key
of the scoring sounds, so a combo's rising notes always fit the music under it. Synthesized wind
and wildlife sit under the outdoor music, with a quiet hearth in the studio. Every track is a
seamless loop: the reverb tail is wrapped round to the start.

    python3 tools/build_music.py            # writes the .ogg files (needs numpy, scipy, ffmpeg)
    python3 tools/build_music.py --bosses-only # individual boss themes, rage tracks and the King's final form
    python3 tools/build_music.py --rage-only   # compose only the eleven rage tracks
    python3 tools/build_music.py --final-only  # compose only boss_king_final.ogg

Tracks (the game picks one per screen, see Music.java):
  title    the Boneyard theme: bone xylophone over an organ, a bell and a choir
  crypt    the plots: calm and sparse, room for the scoring sounds
  studio   Ossa's studio: a waltz on harp and music box
  boss     fallback for a boss without a theme
  boss_*   a theme for each boss, keyed by its game ID
  *_rage   second-phase arrangements in the original key, 18 % faster with drums and pulsing bass
  boss_king_final   the King's third phase, with choir, organ and double-time percussion
"""
import argparse
from contextvars import ContextVar
from dataclasses import dataclass
import os
import subprocess
import tempfile
from typing import Callable
import wave

import numpy as np
from scipy.signal import butter, fftconvolve, sosfilt

RATE = 44100
OUT = os.path.join(os.path.dirname(__file__), "..", "domino-game", "src", "main", "resources", "assets", "music")
RNG = np.random.default_rng(11)
INSTRUMENT_RNG = ContextVar("instrument_rng", default=RNG)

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
    "Em": ["E2", "B2", "E3", "G3", "B3"], "Bb": ["A#2", "F3", "A#3", "D4", "F4"],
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
    rng = INSTRUMENT_RNG.get()
    t = t_of(seconds)
    y = np.zeros_like(t)
    vib = 1 + 0.003 * np.sin(2 * np.pi * 4.5 * t)
    for cents, drift in ((-8, 0.32), (0, 0), (8, 0.41)):
        # Let the outer voices drift independently so their beating does not lock to the vibrato.
        motion = vib + 0.002 * np.sin(2 * np.pi * drift * t)
        time = np.cumsum(motion) / RATE
        for f in freqs:
            ff = f * 2 ** (cents / 1200)
            phase = 2 * np.pi * ff * time + rng.random() * 6.28
            for n in range(1, 9):
                y += np.sin(phase * n) * np.exp(-n / bright) / n
    return y * adsr(len(t), attack, min(1.5, seconds / 2)) / (len(freqs) * 3)


def organ(freqs, seconds):
    """A church organ: drawbar partials and a slow tremolo."""
    rng = INSTRUMENT_RNG.get()
    t = t_of(seconds)
    y = np.zeros_like(t)
    trem = 1 + 0.08 * np.sin(2 * np.pi * 5.5 * t)
    for f in freqs:
        for n, a in ((0.5, 0.5), (1, 1.0), (2, 0.6), (3, 0.35), (4, 0.25), (6, 0.12)):
            y += a * np.sin(2 * np.pi * f * n * t + rng.random() * 6.28)
    return y * trem * adsr(len(t), 0.08, 0.4) / len(freqs)


def choir(freqs, seconds, *, attack=0.9, release=1.2):
    """'Ooh': partials shaped by two vowel formants, a gentle vibrato."""
    rng = INSTRUMENT_RNG.get()
    t = t_of(seconds)
    y = np.zeros_like(t)
    for f in freqs:
        vib = 1 + 0.006 * np.sin(2 * np.pi * (5 + rng.random()) * t + rng.random() * 6)
        phase = 2 * np.pi * f * np.cumsum(vib) / RATE
        for n in range(1, 14):
            fn = f * n
            formant = np.exp(-((fn - 380) / 160) ** 2) + 0.5 * np.exp(-((fn - 800) / 220) ** 2) + 0.05
            y += np.sin(phase * n) * formant
    return y * adsr(len(t), attack, min(release, seconds / 2)) / len(freqs)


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
    rng = INSTRUMENT_RNG.get()
    n = int(RATE * seconds)
    period = max(2, int(RATE / freq))
    y = np.zeros(n + period)
    noise = rng.uniform(-1, 1, period)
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
    return y[period:] * adsr(n, 0.002, 0.08) * rng.uniform(0.9, 1.1)


def bass(freq, seconds, sustain=False):
    t = t_of(seconds)
    env = adsr(len(t), 0.01, 0.2) if sustain else adsr(len(t), 0.005, 0.15, 0.6)
    return (np.sin(2 * np.pi * freq * t) + 0.35 * np.sin(4 * np.pi * freq * t)
            + 0.1 * np.sin(6 * np.pi * freq * t)) * env * INSTRUMENT_RNG.get().uniform(0.9, 1.1)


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
    y += INSTRUMENT_RNG.get().standard_normal(len(t)) * np.exp(-t / 0.01) * 0.15
    return y


def tick(seconds=0.12):
    """A bone knocked on wood."""
    t = t_of(seconds)
    return (np.sin(2 * np.pi * 1800 * t) * np.exp(-t / 0.008) + INSTRUMENT_RNG.get().standard_normal(len(t))
            * np.exp(-t / 0.004) * 0.3)


# ---- a track -----------------------------------------------------------------------------------

def room_ir(room, seed):
    rng = np.random.default_rng(seed)
    t = t_of(room)
    ir = rng.standard_normal(len(t)) * np.exp(-t / (room / 5))
    ir[: int(RATE * 0.02)] = 0
    return ir / np.sqrt(np.sum(ir ** 2))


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
            mixed = ch * (1 - wet) + fftconvolve(ch, room_ir(room, seed))[: len(ch)] * wet * 1.6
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
    # Taper the boundary briefly so independent Vorbis frames do not click on restart.
    taper = np.linspace(0, 1, int(RATE * 0.005))[:, None]
    y[:len(taper)] *= taper
    y[-len(taper):] *= taper[::-1]
    pcm = (y * peak * 32767).astype(np.int16)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as f:
        tmp = f.name
    with wave.open(tmp, "wb") as w:
        w.setnchannels(2)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(pcm.tobytes())
    out = os.path.join(OUT, name + ".ogg")
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", tmp, "-c:a", "libvorbis", "-q:a", "4",
                    "-fflags", "+bitexact", out], check=True)
    os.remove(tmp)
    print(f"{name}: {len(y) / RATE:.1f} s")


# ---- ambience ----------------------------------------------------------------------------------

def band_noise(noise, low, high, loop=False):
    sos = butter(2, (low, high), btype="bandpass", fs=RATE, output="sos")
    if loop:
        # Start with the previous second so the filter is already settled at the seam.
        return sosfilt(sos, np.r_[noise[-RATE:], noise])[RATE:]
    return sosfilt(sos, noise)


def add_wind(track, rng, dark=False):
    """Stereo gusts with a brighter edge as they swell."""
    t = np.arange(track.length) * (2 * np.pi / track.length)
    seconds = track.length / RATE
    # Whole numbers of gust cycles keep the modulation continuous at the loop point.
    for pan in (-0.8, 0.8):
        gust = 0.55 + 0.27 * np.sin(round(seconds / 5) * t + rng.uniform(0, 2 * np.pi))
        gust += 0.18 * np.sin(round(seconds / 8) * t + rng.uniform(0, 2 * np.pi))
        noise = rng.standard_normal(track.length)
        wind = band_noise(noise, 45, 230 if dark else 400, loop=True)
        wind += gust * band_noise(noise, 220 if dark else 360, 470 if dark else 1400, loop=True) * 0.45
        track.add(wind * gust, 0, 0.035 if dark else 0.09, pan)


def cricket(rng):
    """A short train of rising chirps."""
    duration = rng.uniform(0.03, 0.05)
    t = t_of(duration)
    pitch = rng.uniform(3400, 4600)
    phase = 2 * np.pi * (pitch * t + 170 * t ** 2 / duration)
    chirp = (np.sin(phase) + 0.18 * np.sin(phase * 2)) * np.sin(np.pi * t / duration) ** 2
    gap = np.zeros(int(RATE * rng.uniform(0.04, 0.08)))
    pulses = [np.r_[chirp * rng.uniform(0.65, 1), gap] for _ in range(rng.integers(3, 6))]
    return np.concatenate(pulses)


def owl():
    """Two falling, rounded hoots with a breath between them."""
    notes = []
    for note, duration in (("A4", 0.28), ("G4", 0.55)):
        t = t_of(duration)
        phase = 2 * np.pi * hz(note) * (t - 0.025 * t ** 2 / duration)
        notes.append((np.sin(phase) + 0.22 * np.sin(phase * 2)) * np.sin(np.pi * t / duration) ** 2)
    return np.concatenate((notes[0] * 0.7, np.zeros(int(RATE * 0.14)), notes[1]))


def add_graveyard(track, seed, hoot_positions):
    rng = np.random.default_rng(seed)
    add_wind(track, rng)
    seconds = track.length / RATE
    beats = seconds / track.beat
    count = round(seconds / 15)
    for i in range(count):
        at = (i + rng.uniform(0.1, 0.9)) * beats / count
        track.add(cricket(rng), at, rng.uniform(0.012, 0.02), (-1) ** i * rng.uniform(0.55, 0.95))
    hoot = owl()
    # Give the owl its own distant reflections without washing out the music.
    for position in hoot_positions:
        at = position * beats
        track.add(hoot, at, 0.006, -0.25)
        for pan, reflection_seed in ((-0.8, 3), (0.8, 4)):
            track.add(fftconvolve(hoot, room_ir(3.2, reflection_seed)), at, 0.034, pan)


def add_hearth(track):
    rng = np.random.default_rng(42)
    tone = band_noise(rng.standard_normal(track.length), 38, 105, loop=True)
    track.add(tone, 0, 0.08, -0.15)
    t = t_of(0.055)
    env = adsr(len(t), 0.001, 0.012, 0.007)
    for seconds in np.arange(0, track.length / RATE, 4):
        at = (seconds + rng.uniform(0.1, 3.9)) / track.beat
        if at < track.length / (RATE * track.beat):
            click = band_noise(rng.standard_normal(len(t)), 450, rng.uniform(1300, 3200))
            track.add(click * env, at, rng.uniform(0.025, 0.055), rng.uniform(-0.45, 0.1))


# ---- the tracks --------------------------------------------------------------------------------

def title():
    """The Boneyard theme: 16 bars of 4/4 at 72 bpm, Am F Dm E."""
    prog = ["Am", "F", "Dm", "E"] * 4
    tr = Track(72, 16 * 4)
    for i, c in enumerate(prog):
        notes = [hz(n) for n in CHORDS[c][1:]]
        tr.add(organ(notes, tr.seconds(4) + 0.3), i * 4, 0.22 if i < 8 else 0.17, -0.2)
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
    answer = ["-:2 E4:1 C4:1", "-:1 C4:1 F4:1 A4:1", "-:2 A3:1 D4:1", "B3:1 E4:1 -:1 G#3:1",
              "-:2 A3:1 C4:1", "F4:1 -:1 A3:1 C4:1", "-:1 F4:1 E4:1 D4:1", "B3:1 G#3:1 E4:2"]
    melody(tr, answer, 8, 4, lambda f: pluck(f, 1.6, 0.55), 0.2, 0.45)
    add_graveyard(tr, 21, (0.46,))
    return tr.render(2.6, 0.32)


def crypt():
    """The plots: 48 bars of 4/4 at 80 bpm, with room for the scoring sounds."""
    home = ["Am", "C", "G", "Am", "F", "C", "Dm", "E"] * 2
    middle = ["F", "G", "Em", "Am", "Dm", "Am", "E", "E"] * 2
    prog = home + middle + home
    tr = Track(80, len(prog) * 4)
    for i, c in enumerate(prog):
        notes = CHORDS[c]
        pan = 0.25 if i % 2 else -0.25
        if 16 <= i < 32:
            # The plucked bass rests here, leaving the chord changes to the airier voices.
            tr.add(pad([hz(n) for n in notes[2:]], tr.seconds(4) + 1.4, bright=2.3, attack=2.0),
                   i * 4, 0.33, pan)
            if i % 2 == 0:
                tr.add(choir([hz(n) for n in notes[2:4]], tr.seconds(4) + 0.8), i * 4 + 0.5, 0.13, -pan)
        else:
            tr.add(pad([hz(n) for n in notes[1:4]], tr.seconds(4) + 1.2, bright=3.0, attack=1.6),
                   i * 4, 0.32, pan)
            tr.add(pluck(hz(notes[0]), 2.0, 0.3), i * 4, 0.45)
            if i < 32 or i % 2 == 0:
                tr.add(pluck(hz(notes[0]) * 1.5, 1.5, 0.3), i * 4 + 2.5, 0.25)
        if i in (0, 8, 32, 40):
            tr.add(bell(hz("A2"), 5.0), i * 4, 0.16)
    motif = ["E5:1 C5:1 A4:2", "-:4", "D5:1 B4:1 G4:2", "-:4", "A4:1 C5:1 F5:2", "-:4", "D5:1 A4:3", "-:4"]
    echo = ["-:1 E5:1 C5:2", "G4:1 -:3", "-:4", "C5:1 A4:3"]
    drift = ["A4:3 -:1", "-:4", "G4:2 E4:2", "-:4", "F4:3 -:1", "-:4", "E4:3 -:1", "-:4"]
    answer = ["-:2 D5:1 B4:1", "-:4", "-:2 C5:2", "-:4",
              "-:2 A4:1 E5:1", "-:4", "-:2 B4:2"]
    reprise = ["A4:1 C5:1 E5:2", "-:4", "-:1 D5:1 G4:2", "A4:2 -:2",
               "-:2 C5:1 A4:1", "-:4", "D5:1 F5:1 A4:2", "G#4:1 E4:2 -:1"]
    melody(tr, motif, 0, 4, bone, 0.18, -0.2)
    melody(tr, echo, 8, 4, music_box, 0.09, 0.3)
    melody(tr, drift, 16, 4, lambda f: choir([f], 2.8), 0.10, 0.1)
    melody(tr, answer, 25, 4, music_box, 0.08, -0.35)
    melody(tr, reprise, 32, 4, bone, 0.18, 0.2)
    melody(tr, echo[:2], 44, 4, music_box, 0.09, -0.3)
    add_graveyard(tr, 22, (0.18, 0.78))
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
    add_hearth(tr)
    return tr.render(1.8, 0.25)


BOSS_PROGRESSION = ("Am", "Am", "Bb", "Am", "Am", "F", "E", "E")
BOSS_OSTINATO = ("A2", "A2", "A3", "A2", "A#2", "A2", "E3", "A2")
BOSS_LAMENT = ("E5:4", "F5:2 E5:2", "F5:4", "E5:3 D5:1", "C5:2 B4:2", "C5:4", "B4:2 G#4:2", "B4:4")
BOSS_BONE_MOTIF = ("A5:4", "-:4", "A#5:4", "-:4", "-:4", "A5:4", "G#5:4", "-:4")


def boss():
    """A boss plot: 16 bars of 4/4 at 96 bpm, a heartbeat, a creeping bass, the choir."""
    tr = Track(96, 16 * 4)
    for i, c in enumerate(BOSS_PROGRESSION * 2):
        shift = {"Bb": 1, "F": -4, "E": -5}.get(c, 0)
        for k, n in enumerate(BOSS_OSTINATO):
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
    melody(tr, BOSS_LAMENT, 8, 4, lambda f: choir([f], 2.6), 0.35, 0.3)
    melody(tr, BOSS_BONE_MOTIF, 0, 4, bone, 0.18, -0.4)
    add_wind(tr, np.random.default_rng(23), dark=True)
    return tr.render(2.4, 0.3)


@dataclass(frozen=True)
class BossTheme:
    bpm: int
    meter: int
    chords: tuple[str, ...]
    motif: tuple[str, ...]
    ending: str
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
        "B4:1 G#4:.5 B4:.5 E5:1 -:1",
        bone, organ, (0, 2.5), (1, 2, 3.5), tick,
    ),
    # A ticking ledger clock and a hurried music-box figure in five.
    "accountant": BossTheme(
        112, 5, ("Am", "C", "Dm", "E"),
        ("A4:.5 E5:.5 C5:.5 E5:.5 A5:1 E5:1 C5:1",
         "G4:.5 C5:.5 E5:.5 G5:.5 E5:1 D5:1 C5:1",
         "A4:.5 D5:.5 F5:.5 A5:.5 F5:1 E5:1 D5:1",
         "B4:.5 E5:.5 G#5:.5 E5:.5 B4:1 G#4:1 E4:1"),
        "B4:.5 E5:.5 G#5:.5 B5:.5 E6:1 B5:.5 G#5:.5 E5:1",
        music_box, pad, (0, 2, 4), (0.5, 1.5, 2.5, 3.5, 4.5), tick,
    ),
    # A fast, plucked 3+3 figure with a low heel-stomp.
    "matador": BossTheme(
        124, 6, ("Am", "G", "F", "E"),
        ("A4:1 C5:1 E5:1 A5:1 E5:1 C5:1", "B4:1 D5:1 G5:2 D5:1 B4:1",
         "A4:1 C5:1 F5:1 C6:1 F5:1 A4:1", "G#4:1 B4:1 E5:2 B4:1 G#4:1"),
        "G#4:1 B4:1 E5:1 B5:1 E5:.5 B4:.5 G#4:1",
        lambda f: pluck(f, 1.1, 0.85), organ, (0, 3), (0, 2, 3, 5), lambda: drum(0.35, 83),
    ),
    # Plainchant with measured, isolated bells.
    "purist": BossTheme(
        68, 3, ("Am", "Am", "Dm", "E"),
        ("E4:3", "A4:2 C5:1", "A4:1 F4:2", "G#4:1 E4:2"),
        "B4:2 G#4:1",
        lambda f: choir([f], 2.3), organ, (0,), (0,), lambda: bell(hz("A2"), 2.0),
    ),
    # High frozen chimes with long gaps and a soft, wide pad.
    "frost": BossTheme(
        76, 4, ("Am", "F", "C", "G"),
        ("E6:1 A5:1 -:2", "-:1 C6:.5 A5:.5 F5:2",
         "G5:1 E6:1 C6:2", "D6:1 B5:1 -:2"),
        "-:1 B5:.5 D6:.5 G6:1 -:1",
        music_box, pad, (0,), (), tick,
    ),
    # A greedy little low-register waltz with loose metallic rattling.
    "hoarder": BossTheme(
        107, 3, ("Am", "F", "Dm", "E"),
        ("A3:.5 C4:.5 E4:1 G4:1", "F3:1 A3:.5 C4:.5 F4:1",
         "D4:.5 F4:.5 A4:1 F4:1", "E4:1 G#3:.5 B3:.5 E4:1"),
        "E4:.5 B4:.5 G#4:.5 E4:.5 B3:1",
        lambda f: pluck(f, 1.0, 0.45), pad, (0, 1.5), (1, 1.25, 2.5), lambda: bell(hz("E5"), 0.25),
    ),
    # Four notes in a mirror, with an off-center pulse.
    "mirror": BossTheme(
        90, 4, ("Am", "C", "C", "Am"),
        ("A4:1 C5:1 E5:1 G5:1", "C5:1 E5:1 G5:1 B5:1",
         "B5:1 G5:1 E5:1 C5:1", "G5:1 E5:1 C5:1 A4:1"),
        "G5:1 E5:.5 C5:.5 A4:1 A5:1",
        lambda f: bell(f, 1.5), choir, (0.5, 2.5), (3.5,), lambda: drum(0.4, 52),
    ),
    # A swung bone-xylophone hustle with walking bass.
    "gambler": BossTheme(
        119, 4, ("Am", "Dm", "F", "E"),
        ("-:.67 A4:.33 C5:.67 E5:.33 G5:1 E5:1", "F5:.67 A5:.33 F5:1 D5:.67 C5:.33 A4:1",
         "C5:1 -:.67 A4:.33 F4:.67 A4:.33 C5:1", "B4:.67 G#4:.33 E4:1 -:.67 G#4:.33 B4:1"),
        "B4:.67 E5:.33 G#5:.67 B5:.33 E5:1 -:.67 G#4:.33",
        bone, pad, (0, 1, 2, 3), (1, 2.67, 3), tick,
    ),
    # An unsteady seven-beat floor, falling notes and subsiding stone.
    "collapse": BossTheme(
        115, 7, ("Am", "Dm", "Am", "E"),
        ("E4:1 C4:1 A3:1 -:2 E3:2", "F4:1 D4:1 A3:1 -:2 D3:2",
         "C4:1 B3:1 A3:1 -:2 E3:2", "B3:1 G#3:1 E3:1 -:2 E3:2"),
        "B3:1 G#3:1 E3:1 -:1 B2:1 E2:2",
        lambda f: bell(f, 1.2), pad, (0, 3, 5), (0, 3, 3.25, 5), lambda: drum(0.7, 42),
    ),
    # A processional organ quotes the game's title theme over a funeral bell.
    "king": BossTheme(
        84, 4, ("Am", "F", "Dm", "E"),
        ("A4:1 C5:.5 E5:.5 A5:1.5 G5:.5", "F5:1 E5:.5 C5:.5 A4:2",
         "D5:1 F5:.5 A5:.5 G5:1 F5:1", "E5:1.5 D5:.5 B4:1 G#4:1"),
        "E5:1 G#5:.5 B5:.5 G#5:1 E5:1",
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
    melody(track, theme.motif[:-1] + (theme.ending,), 8, theme.meter, theme.lead, 0.40, 0.12)
    for bar in (8, 10):
        root = hz(CHORDS[theme.chords[bar % 4]][0])
        track.add(bell(root, 2.0), bar * theme.meter, 0.12, -0.18)
    add_wind(track, np.random.default_rng(theme.bpm), dark=True)
    return track.render(2.4, 0.27)


RAGE_TEMPO = 1.18


@dataclass(frozen=True)
class RageRhythm:
    tom_pitch: int
    accents: tuple[int, ...]
    offbeat: float = 0.5
    lead_octave: int = 1


RAGE_RHYTHMS = {
    "mason": RageRhythm(62, (0, 2)),
    "accountant": RageRhythm(66, (0, 3)),
    "matador": RageRhythm(73, (0, 3)),
    "purist": RageRhythm(53, (0,)),
    "frost": RageRhythm(59, (0, 2), lead_octave=-1),
    "hoarder": RageRhythm(65, (0,)),
    "mirror": RageRhythm(55, (1, 3)),
    "gambler": RageRhythm(68, (0, 2), offbeat=2 / 3),
    "collapse": RageRhythm(46, (0, 3, 5)),
    "king": RageRhythm(50, (0, 2)),
}


def rage_tom(pitch, seconds):
    hit = drum(seconds, pitch)
    return hit * adsr(len(hit), 0.004, 0.065)


def rage_rim():
    hit = tick()
    t = np.arange(len(hit)) / RATE
    noise = INSTRUMENT_RNG.get().standard_normal(len(hit))
    crack = band_noise(noise, 950, 4400) * np.exp(-t / 0.023)
    return (hit + 0.65 * crack) * adsr(len(hit), 0.001, 0.020)


def add_rage_rhythm(track, chords, meter, rhythm, ostinato=None):
    for bar, chord in enumerate(chords):
        start = bar * meter
        root, fifth, *upper = [hz(note) for note in CHORDS[chord]]
        if ostinato is None:
            pitches = (root, root, fifth / 2, root, root, root, 2 * root, fifth / 2)
        else:
            pitches = tuple(root * ratio for ratio in ostinato)

        for beat in range(meter):
            accent = beat in rhythm.accents
            pitch = rhythm.tom_pitch if accent else rhythm.tom_pitch * 1.18
            pan = 0.16 * (-1) ** beat
            track.add(rage_tom(pitch, track.seconds(0.75)), start + beat, 0.56 if accent else 0.37, pan)
            track.add(rage_rim(), start + beat + rhythm.offbeat, 0.18 if accent else 0.14, -pan * 2)
            eighths = ((0, rhythm.offbeat), (rhythm.offbeat, 1 - rhythm.offbeat))
            for step, (offset, duration) in enumerate(eighths):
                pulse = bass(pitches[(2 * beat + step) % len(pitches)], track.seconds(duration * 0.92))
                track.add(np.tanh(1.7 * pulse), start + beat + offset, (0.32 if accent else 0.26) - 0.05 * step)

        if bar % 4 == 3:
            for offset, pitch, pan in ((0.25, 1.55, -0.5), (0.5, 1.3, 0.4), (0.75, 0.92, 0)):
                track.add(rage_tom(rhythm.tom_pitch * pitch, track.seconds(0.55)),
                          start + meter - 1 + offset, 0.34, pan)

        cadence = bar - (len(chords) - 4)
        if cadence >= 0:
            # Raise one more chord tone an octave each bar and close up the final stabs.
            voicing = upper[cadence:] + [2 * note for note in upper[:cadence]]
            stab = np.tanh(1.4 * organ(voicing, track.seconds(0.8)))
            stab_beats = (0.5, meter - 1.0)
            if cadence >= 2:
                stab_beats += (meter - 0.5,)
            for beat in stab_beats:
                track.add(stab, start + beat, 0.15 + 0.03 * cadence, 0.46)


def rage_lead(voice):
    def play(freq):
        return np.tanh(2.2 * voice(freq))
    return play


def rage_boss_theme(theme, rhythm):
    bpm = theme.bpm * RAGE_TEMPO
    phrase = len(theme.chords)
    # Keep whole phrases and give the fast or short-meter themes time to develop.
    passes = max(3, int(np.ceil(29 * bpm / (60 * phrase * theme.meter))))
    chords = theme.chords * passes
    track = Track(bpm, len(chords) * theme.meter)
    for bar, chord in enumerate(chords):
        start = bar * theme.meter
        root, _, *upper = [hz(note) for note in CHORDS[chord]]
        track.add(theme.backing(upper, track.seconds(theme.meter) + 0.65), start, 0.32, -0.24)
        for i, beat in enumerate(theme.accents):
            hit = theme.percussion()
            attack = int(RATE * 0.004)
            hit[:attack] *= np.linspace(0, 1, attack)
            track.add(hit, start + beat, 0.20 if i == 0 else 0.12, (-1) ** i * 0.36)
        if bar >= len(chords) - phrase and bar % 2 == 0:
            track.add(bell(root, 2.0), start, 0.13, -0.18)

    for i in range(passes):
        final = i == passes - 1
        notes = theme.motif[:-1] + (theme.ending,) if final else theme.motif
        octave = -1 if i == 1 else 0
        # Keep the low answer and put the saturated double on the other side of the stereo field.
        double = 0 if i == 1 else rhythm.lead_octave
        melody(track, notes, i * phrase, theme.meter, theme.lead, 0.47, 0.16, octave=octave)
        melody(track, notes, i * phrase, theme.meter, rage_lead(theme.lead), 0.30 if final else 0.21,
               -0.32, octave=double)
    add_rage_rhythm(track, chords, theme.meter, rhythm)
    return track.render(1.9, 0.21)


def rage_fallback():
    track = Track(96 * RAGE_TEMPO, 64)
    chords = BOSS_PROGRESSION * 2
    for bar, chord in enumerate(chords):
        root, _, *upper = [hz(note) for note in CHORDS[chord]]
        track.add(choir(upper, track.seconds(4) + 0.6), bar * 4, 0.34, -0.25)
        if bar % 4 == 0:
            track.add(bell(root, 4.0), bar * 4, 0.25, 0.2)
    def chant(freq):
        return choir([freq], 2.4)

    melody(track, BOSS_BONE_MOTIF, 0, 4, bone, 0.34, -0.4)
    melody(track, BOSS_BONE_MOTIF, 0, 4, rage_lead(bone), 0.18, 0.32, octave=-1)
    melody(track, BOSS_LAMENT, 8, 4, chant, 0.45, 0.30)
    melody(track, BOSS_LAMENT, 8, 4, rage_lead(chant), 0.30, -0.32, octave=-1)
    ostinato = tuple(hz(note) / hz("A2") for note in BOSS_OSTINATO)
    add_rage_rhythm(track, chords, 4, RageRhythm(54, (0, 2)), ostinato)
    add_wind(track, INSTRUMENT_RNG.get(), dark=True)
    return track.render(2.1, 0.23)


def rage_variants():
    # Scope the per-track generator to all the instruments, including the shared theme voices.
    for name in ("boss", *BOSS_THEMES):
        rng = np.random.default_rng([11, *name.encode("ascii")])
        token = INSTRUMENT_RNG.set(rng)
        try:
            if name == "boss":
                save("boss_rage", rage_fallback())  # Match the shared theme's 0.8 peak.
            else:
                save(f"boss_{name}_rage", rage_boss_theme(BOSS_THEMES[name], RAGE_RHYTHMS[name]), peak=0.56)
        finally:
            INSTRUMENT_RNG.reset(token)


def king_timpani(freq, seconds):
    t = t_of(seconds)
    phase = 2 * np.pi * freq * (t + 0.006 * (1 - np.exp(-t / 0.025)))
    body = np.sin(phase) * np.exp(-t / 0.32)
    body += 0.42 * np.sin(phase * 1.51) * np.exp(-t / 0.18)
    body += 0.22 * np.sin(phase * 2.14) * np.exp(-t / 0.10)
    return body * adsr(len(t), 0.005, 0.14)


def king_final():
    theme = BOSS_THEMES["king"]
    phrase = len(theme.chords)
    chords = theme.chords * 4
    track = Track(theme.bpm * RAGE_TEMPO * 1.09, len(chords) * theme.meter)

    def lead_organ(freq, seconds):
        return organ([freq, 2 * freq], seconds)

    def lead_choir(freq, seconds):
        return choir([freq / 2, freq], seconds, attack=0.055, release=0.18)

    for pass_index in range(4):
        last = pass_index == 3
        notes = theme.motif[:-1] + (theme.ending,) if last else theme.motif
        start = pass_index * phrase
        melody(track, notes, start, theme.meter, lead_organ, 0.52, -0.15, length=0.28)
        melody(track, notes, start, theme.meter, lead_choir, 0.66 if last else 0.55, 0.20, length=0.16)

    for bar, chord in enumerate(chords):
        start = bar * theme.meter
        cadence = bar - (len(chords) - phrase)
        swell = max(0, cadence)
        root, fifth, *upper = [hz(note) for note in CHORDS[chord]]
        span = track.seconds(theme.meter)
        # Split the choir into low and high voices, moving the upper voices up in the cadence.
        alto, tenor = upper[2], upper[1]
        high_voices = [tenor * (2 if swell >= 2 else 1), alto, 2 * alto]
        track.add(choir([fifth, *upper[:2]], span + 0.48, attack=0.29, release=0.50),
                  start, 0.31, -0.58)
        track.add(choir(high_voices, span + 0.50, attack=0.36, release=0.55),
                  start, 0.35 + 0.05 * swell, 0.56)
        track.add(bell(root * 2, 2.8), start, 0.24 if bar % phrase == 0 else 0.15, -0.24)

        # A sustained pedal leads into rising chord tones. The last phrase ascends A-C-D-E.
        pedal = hz(("A1", "C2", "D2", "E2")[cadence]) if cadence >= 0 else root / 2
        track.add(bass(pedal, track.seconds(3.55), sustain=True), start, 0.46)
        pickup = hz("G#2") if chord == "E" else max(root, fifth)
        track.add(bass(pickup, track.seconds(0.58)), start + 3.5, 0.30)

        for beat in (0, 2):
            track.add(king_timpani(max(48, root), track.seconds(1.5)), start + beat,
                      (0.56 if beat == 0 else 0.37) + 0.04 * swell)

        for step in range(8):
            beat = step / 2
            accented = step % 4 == 0
            pan = -0.25 if step % 2 == 0 else 0.25
            track.add(rage_tom(47 if accented else 58 + 3 * (step % 4), track.seconds(0.53)),
                      start + beat, (0.43 if accented else 0.26) + 0.03 * swell, pan)
            backbeat = step % 4 == 2
            rattle_at = start + beat + (0 if backbeat else 0.25)
            track.add(rage_rim(), rattle_at, 0.42 if backbeat else 0.17, -pan)
            if backbeat:
                track.add(rage_rim(), rattle_at + 0.024, 0.24, 0.35)

        if cadence >= 0:
            # Start the rising drum roll earlier each bar and leave its resolution on beat one.
            for step in range(7 - swell, 8):
                beat = step / 2 + 0.25
                track.add(rage_tom(51 + 4 * step, track.seconds(0.48)), start + beat,
                          0.22 + 0.035 * step, (-1) ** step * 0.45)
        if cadence == phrase - 1:
            track.add(organ([hz("B4"), hz("G#5"), hz("E6")], track.seconds(2.15)),
                      start + 2, 0.38, 0.33)

    return track.render(2.1, 0.24)


def save_king_final():
    token = INSTRUMENT_RNG.set(np.random.default_rng([11, *b"king_final"]))
    try:
        save("boss_king_final", king_final(), peak=0.60)
    finally:
        INSTRUMENT_RNG.reset(token)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--bosses-only", action="store_true",
                        help="regenerate the individual boss themes, rage tracks and the King's final form")
    single_stage = parser.add_mutually_exclusive_group()
    single_stage.add_argument("--rage-only", action="store_true", help="compose only the eleven rage tracks")
    single_stage.add_argument("--final-only", action="store_true", help="compose only boss_king_final.ogg")
    args = parser.parse_args()
    os.makedirs(OUT, exist_ok=True)
    if args.final_only:
        save_king_final()
        return
    if args.rage_only:
        rage_variants()
        return
    # Compose the boss themes before any other track so selective regeneration uses the same RNG.
    # Keep the other tracks independent of the number and order of boss themes.
    original_state = RNG.bit_generator.state
    for name, theme in BOSS_THEMES.items():
        save("boss_" + name, boss_theme(theme), peak=0.56)
    RNG.bit_generator.state = original_state
    if not args.bosses_only:
        for name, make in (("title", title), ("crypt", crypt), ("studio", studio), ("boss", boss)):
            save(name, make())
    rage_variants()
    save_king_final()


if __name__ == "__main__":
    main()
