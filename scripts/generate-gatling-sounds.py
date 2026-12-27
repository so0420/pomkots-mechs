#!/usr/bin/env python3
"""카스미 개틀링의 회전음·발사음을 수식만으로 합성한다. 외부 음원이나 샘플은 쓰지 않는다.

  pip install numpy soundfile
  python3 scripts/generate-gatling-sounds.py [출력 폴더]

두 파일 모두 끊김 없이 반복되는 모노 루프다(모든 성분이 루프 길이에 맞춰 순환한다).
  se_gatling_spin.ogg  모터 회전음. 게임에서 피치를 0.5 -> 1.5로 올리며 재생한다.
  se_gatling_fire.ogg  초당 15발 연사음. 카스미의 연사 속도(4틱에 3발)와 같다.
"""
import os
import sys

import numpy as np
import soundfile as sf

RATE = 44100
SECONDS = 2
N = RATE * SECONDS
SHOTS_PER_SECOND = 15
T = np.arange(N) / RATE
rng = np.random.default_rng(26_3)


def band_noise(low, high, n=N):
    """low~high Hz 대역의 잡음. 주파수 영역에서 만들어 길이 n으로 순환한다."""
    freq = np.fft.rfftfreq(n, 1 / RATE)
    gain = 1 / (1 + (low / np.maximum(freq, 1)) ** 4) / (1 + (freq / high) ** 4)
    x = np.fft.irfft(np.fft.rfft(rng.standard_normal(n)) * gain, n)
    return x / np.sqrt(np.mean(x ** 2))


def spin():
    # 모든 주파수가 0.5 Hz의 배수라 2초 루프에서 위상이 이어진다.
    wobble = 0.6 * np.sin(2 * np.pi * 7 * T)
    whine = sum(a * np.sin(2 * np.pi * 400 * k * T + k * wobble)
                for k, a in ((1, 1.0), (2, 0.55), (3, 0.35), (4, 0.18), (6, 0.10)))
    gear = 0.35 * np.sin(2 * np.pi * 1130 * T + 2 * wobble)
    rumble = 0.5 * np.sin(2 * np.pi * 80 * T) + 0.3 * np.sin(2 * np.pi * 160 * T)
    barrels = 0.75 + 0.25 * np.sin(2 * np.pi * 40 * T)
    air = 0.22 * band_noise(700, 4000)
    return np.tanh(0.7 * (barrels * (whine + gear + air) + rumble))


def fire():
    out = np.zeros(N)
    length = int(0.22 * RATE)
    t = np.arange(length) / RATE
    attack = np.minimum(1, t / 0.0008)
    for i in range(SHOTS_PER_SECOND * SECONDS):
        tune = rng.uniform(0.94, 1.06)
        phase = 2 * np.pi * tune * (58 * t + 110 * 0.018 * (1 - np.exp(-t / 0.018)))
        thump = 1.5 * np.sin(phase) * np.exp(-t / 0.045)
        crack = 0.55 * band_noise(900, 7000, length) * np.exp(-t / 0.010)
        blast = 0.60 * band_noise(120, 1300, length) * np.exp(-t / 0.032)
        shot = attack * (thump + crack + blast) * rng.uniform(0.88, 1.0)
        shot *= np.minimum(1, (length - np.arange(length)) / 400)
        start = i * RATE // SHOTS_PER_SECOND
        out[(start + np.arange(length)) % N] += shot  # 끝을 넘는 잔향은 루프 처음으로 감긴다
    return np.tanh(1.1 * out)


def main():
    root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    dest = sys.argv[1] if len(sys.argv) > 1 else os.path.join(
        root, "src/main/resources/assets/pomkotsmechs/sounds")
    for name, wave, peak in (("se_gatling_spin", spin(), 0.55), ("se_gatling_fire", fire(), 0.78)):
        wave = wave - wave.mean()
        path = os.path.join(dest, name + ".ogg")
        sf.write(path, wave / np.abs(wave).max() * peak, RATE, format="OGG", subtype="VORBIS")
        print(path, os.path.getsize(path), "bytes")


if __name__ == "__main__":
    main()
