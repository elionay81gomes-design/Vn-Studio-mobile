#!/usr/bin/env python3
"""Generate original, royalty-free VN Studio demo loops for the Android sample browser.

All audio is synthesized here from simple oscillators and deterministic noise.
No third-party samples are downloaded or embedded.
"""
from array import array
import math
import os
import random
import struct
import sys
import wave

SAMPLE_RATE = 44100
BPM = 120
STEPS = 16
BAR_SECONDS = 2.0
FRAMES = int(SAMPLE_RATE * BAR_SECONDS)
OUT_DIR = os.path.join("app", "src", "main", "assets", "samples")

def one_shot(kind, seed, seconds=0.25):
    rng = random.Random(seed)
    count = int(SAMPLE_RATE * seconds)
    data = array("f")
    phase = 0.0
    previous_noise = 0.0
    for i in range(count):
        t = i / SAMPLE_RATE
        if kind == "kick":
            freq = 115.0 - 72.0 * min(1.0, t / 0.20)
            phase += 2.0 * math.pi * freq / SAMPLE_RATE
            env = math.exp(-t * 13.0)
            value = math.sin(phase) * env * 0.95
            value += (1.0 if i < 45 else 0.0) * 0.12 * env
        elif kind == "snare":
            noise = rng.uniform(-1.0, 1.0)
            phase += 2.0 * math.pi * 185.0 / SAMPLE_RATE
            env = math.exp(-t * 20.0)
            value = (noise * 0.72 + math.sin(phase) * 0.28) * env * 0.70
        elif kind == "hat":
            noise = rng.uniform(-1.0, 1.0)
            high = noise - previous_noise * 0.72
            previous_noise = noise
            value = high * math.exp(-t * 58.0) * 0.34
        elif kind == "openhat":
            noise = rng.uniform(-1.0, 1.0)
            high = noise - previous_noise * 0.70
            previous_noise = noise
            value = high * math.exp(-t * 17.0) * 0.25
        elif kind == "cowbell":
            phase += 2.0 * math.pi * 565.0 / SAMPLE_RATE
            phase2 = 2.0 * math.pi * 845.0 * t
            env = math.exp(-t * 10.5)
            value = (math.sin(phase) + 0.55 * math.sin(phase2)) * env * 0.42
        elif kind == "clap":
            noise = rng.uniform(-1.0, 1.0)
            burst = 1.0 if (i % 2100) < 500 else 0.0
            value = noise * burst * math.exp(-t * 22.0) * 0.50
        else:
            value = 0.0
        data.append(max(-1.0, min(1.0, value)))
    return data

def bass_note(freq, seconds=0.48, seed=0):
    count = int(SAMPLE_RATE * seconds)
    data = array("f")
    phase = 0.0
    detune = 1.003 + (seed % 5) * 0.0007
    for i in range(count):
        t = i / SAMPLE_RATE
        phase += 2.0 * math.pi * freq * (1.0 + 0.10 * math.exp(-t * 20.0)) / SAMPLE_RATE
        env = min(1.0, t * 180.0) * math.exp(-t * 4.0)
        fundamental = math.sin(phase)
        harmonic = math.sin(phase * detune * 2.0) * 0.22
        data.append((fundamental + harmonic) * env * 0.52)
    return data

def pad_note(freq, seconds=BAR_SECONDS):
    count = int(SAMPLE_RATE * seconds)
    data = array("f")
    phase = 0.0
    phase2 = 0.0
    for i in range(count):
        t = i / SAMPLE_RATE
        phase += 2.0 * math.pi * freq / SAMPLE_RATE
        phase2 += 2.0 * math.pi * freq * 1.005 / SAMPLE_RATE
        attack = min(1.0, t / 0.22)
        release = min(1.0, (seconds - t) / 0.35)
        env = max(0.0, min(attack, release))
        data.append((math.sin(phase) * 0.65 + math.sin(phase2) * 0.35) * env * 0.12)
    return data

def add_event(left, right, start, source, gain=1.0, pan=0.0):
    left_gain = gain * math.sqrt((1.0 - pan) * 0.5)
    right_gain = gain * math.sqrt((1.0 + pan) * 0.5)
    end = min(len(source), FRAMES - start)
    if end <= 0:
        return
    for i in range(end):
        sample = source[i]
        left[start + i] += sample * left_gain
        right[start + i] += sample * right_gain

def make_bar(category, index):
    left = array("f", [0.0]) * FRAMES
    right = array("f", [0.0]) * FRAMES
    rng = random.Random(9000 + index * 19 + sum(ord(c) for c in category))
    step_frames = FRAMES // STEPS

    kick = one_shot("kick", index + 11)
    snare = one_shot("snare", index + 31)
    hat = one_shot("hat", index + 51, 0.09)
    openhat = one_shot("openhat", index + 71, 0.26)
    bell = one_shot("cowbell", index + 91, 0.28)
    clap = one_shot("clap", index + 111, 0.20)

    if category == "House":
        kick_steps = [0, 4, 8, 12]
        snare_steps = [4, 12]
        hat_steps = list(range(2, 16, 2))
        open_steps = [6, 14]
        bell_steps = []
    elif category == "Techno":
        kick_steps = [0, 4, 8, 12]
        snare_steps = [4, 12]
        hat_steps = list(range(0, 16, 2))
        open_steps = [7, 15]
        bell_steps = [3, 11]
    elif category == "Ambient":
        kick_steps = [0] if index % 3 == 0 else []
        snare_steps = []
        hat_steps = [12] if index % 2 == 0 else []
        open_steps = []
        bell_steps = []
    elif category == "LoFi":
        kick_steps = [0, 10]
        snare_steps = [4, 12]
        hat_steps = [2, 6, 10, 14]
        open_steps = [14]
        bell_steps = []
    elif category == "Breakbeat":
        kick_steps = [0, 7, 10, 14]
        snare_steps = [4, 12]
        hat_steps = [2, 3, 6, 10, 11, 14]
        open_steps = [7, 15]
        bell_steps = []
    elif category == "Trap":
        kick_steps = [0, 7, 10, 14]
        snare_steps = [4, 12]
        hat_steps = [i for i in range(16) if i % 2 == 0 or (i + index) % 7 == 0]
        open_steps = [6, 14]
        bell_steps = [3, 11] if index % 2 == 0 else []
    else:  # Memphis Phonk
        kick_steps = [0, 6, 8, 14]
        snare_steps = [4, 12]
        hat_steps = [0, 2, 4, 6, 8, 10, 12, 14]
        open_steps = [7, 15]
        bell_steps = [0, 3, 6, 10, 13, 15]

    for step in kick_steps:
        add_event(left, right, step * step_frames, kick, 0.95 if category != "LoFi" else 0.62, -0.05)
    for step in snare_steps:
        add_event(left, right, step * step_frames, snare, 0.72 if category != "LoFi" else 0.48, 0.08)
        if category in ("House", "Breakbeat"):
            add_event(left, right, step * step_frames, clap, 0.40, -0.15)
    for step in hat_steps:
        add_event(left, right, step * step_frames, hat, rng.uniform(0.45, 0.78), rng.uniform(-0.45, 0.45))
    for step in open_steps:
        add_event(left, right, step * step_frames, openhat, 0.60, 0.28)
    for step in bell_steps:
        add_event(left, right, step * step_frames, bell, 0.75, 0.15 if step % 2 else -0.15)

    root = [55.0, 58.27, 65.41, 73.42, 49.0, 61.74, 51.91][index % 7]
    if category in ("MemphisPhonk", "Trap", "Techno", "Breakbeat"):
        bass_steps = [0, 6, 8, 14] if category != "Techno" else [0, 4, 8, 12]
        for j, step in enumerate(bass_steps):
            semitone = [0, 0, 3, 5, 7][(index + j) % 5]
            freq = root * (2.0 ** (semitone / 12.0))
            note = bass_note(freq, 0.46, index + j)
            add_event(left, right, step * step_frames, note, 0.88, -0.04 if j % 2 else 0.04)

    if category in ("LoFi", "Ambient", "House"):
        intervals = [0, 3, 7] if index % 2 == 0 else [0, 4, 7]
        for j, semitone in enumerate(intervals):
            pad = pad_note(130.81 * (2.0 ** (semitone / 12.0)) * (1.0 + (index % 3) * 0.02))
            add_event(left, right, 0, pad, 0.85 if category == "Ambient" else 0.45, (j - 1) * 0.35)

    if category == "Ambient":
        texture_rng = random.Random(index * 101)
        for i in range(FRAMES):
            soft_noise = texture_rng.uniform(-1.0, 1.0) * 0.012
            left[i] += soft_noise
            right[i] -= soft_noise * 0.7

    peak = max(max(abs(x) for x in left), max(abs(x) for x in right), 0.001)
    scale = min(0.92 / peak, 1.0)
    interleaved = array("h")
    for lval, rval in zip(left, right):
        interleaved.append(int(max(-1.0, min(1.0, lval * scale)) * 32767))
        interleaved.append(int(max(-1.0, min(1.0, rval * scale)) * 32767))
    if sys.byteorder != "little":
        interleaved.byteswap()
    return interleaved.tobytes()

def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    categories = ["MemphisPhonk", "Trap", "House", "LoFi", "Ambient", "Techno", "Breakbeat"]
    total = 0
    for category in categories:
        for index in range(1, 11):
            filename = f"{category}_{index:02d}_120BPM.wav"
            path = os.path.join(OUT_DIR, filename)
            bar = make_bar(category, index)
            with wave.open(path, "wb") as wav:
                wav.setnchannels(2)
                wav.setsampwidth(2)
                wav.setframerate(SAMPLE_RATE)
                # Four bars: a clean, seamless four-repeat demo loop.
                wav.writeframes(bar * 4)
            total += os.path.getsize(path)
        print(f"Generated {category}: 10 stereo loops")
    print(f"Generated 70 loops; uncompressed WAV assets: {total / 1_000_000:.1f} MB")

if __name__ == "__main__":
    main()
