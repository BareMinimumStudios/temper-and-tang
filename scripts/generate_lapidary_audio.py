"""Produce the lapidary wheel sound from a fixed seed."""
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


def render():
    seconds = 1.12
    rng = random.Random(5831)
    slow = mid = 0.0
    samples = []
    for i in range(round(seconds * RATE)):
        t = i / RATE
        white = rng.uniform(-1, 1)
        slow += .021 * (white - slow)
        mid += .134 * (white - mid)
        phase = TAU * (83 * t + .086 * math.sin(TAU * 1.94 * t))
        value = (.16 * math.sin(phase) + .055 * math.sin(2 * phase) + .9 * slow +
                 .16 * (mid - slow)) * (.79 + .21 * math.cos(TAU * 1.94 * t))
        fade = min(1, t / .055, (seconds - t) / .095)
        samples.append(value * math.sin(fade * math.pi / 2))
    peak = max(map(abs, samples))
    return b''.join(struct.pack('<h', round(x * 19800 / peak)) for x in samples)


def generate(output, ffmpeg):
    output.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as temp:
        path = Path(temp) / 'wheel.wav'
        with wave.open(str(path), 'wb') as sound:
            sound.setparams((1, 2, RATE, 0, 'NONE', ''))
            sound.writeframes(render())
        subprocess.run([ffmpeg, '-y', '-v', 'error', '-i', str(path), '-c:a', 'libvorbis',
                        '-q:a', '6', str(output / 'wheel.ogg')], check=True)


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--ffmpeg', required=True)
    generate(Path(__file__).resolve().parents[1] / 'src/main/resources/assets/temperandtang/sounds/lapidary',
             parser.parse_args().ffmpeg)
