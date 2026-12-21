"""Produce the short overlapping lapidary sounds from a fixed seed."""
import argparse
import math
import random
import struct
import subprocess
import tempfile
import wave
from pathlib import Path

RATE = 48000
TAU = math.tau


def render(kind, seconds, seed):
    rng = random.Random(seed)
    slow = mid = fast = 0.0
    samples = []
    for i in range(round(seconds * RATE)):
        t = i / RATE
        x = t / seconds
        white = rng.uniform(-1, 1)
        slow += .021 * (white - slow)
        mid += .134 * (white - mid)
        fast += .49 * (white - fast)
        grit = fast - mid
        if kind == 'wheel':
            # Weighted spindle turning just under two times per second.
            phase = TAU * (83 * t + .086 * math.sin(TAU * 1.94 * t))
            value = (.16 * math.sin(phase) + .055 * math.sin(2 * phase) + .9 * slow +
                     .16 * (mid - slow)) * (.79 + .21 * math.cos(TAU * 1.94 * t))
        elif kind == 'polish':
            value = (.78 * (mid - slow) + .20 * grit) * (.57 + .43 * math.sin(TAU * 2.2 * t))
        else:
            pressure = .74 + .11 * math.sin(66 * t) + .12 * math.sin(121 * t)
            value = pressure * (grit + .53 * (mid - slow) + .038 * math.sin(7154 * t + .62 * mid))
        fade = min(1, t / .055, (seconds - t) / .095)
        samples.append(value * math.sin(fade * math.pi / 2))
    peak = max(map(abs, samples))
    return b''.join(struct.pack('<h', round(x * 19800 / peak)) for x in samples)


def generate(output, ffmpeg):
    output.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as temp:
        for seed, (name, length) in enumerate([('wheel', 1.12), ('grind', .46), ('polish', .46)]):
            path = Path(temp) / (name + '.wav')
            with wave.open(str(path), 'wb') as sound:
                sound.setparams((1, 2, RATE, 0, 'NONE', ''))
                sound.writeframes(render(name, length, 5831 + seed))
            subprocess.run([ffmpeg, '-y', '-v', 'error', '-i', str(path), '-c:a', 'libvorbis',
                            '-q:a', '6', str(output / (name + '.ogg'))], check=True)


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--ffmpeg', required=True)
    generate(Path(__file__).resolve().parents[1] / 'src/main/resources/assets/temperandtang/sounds/lapidary',
             parser.parse_args().ffmpeg)
