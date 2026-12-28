#!/usr/bin/env python3
"""카스미 개틀링의 회전음·발사음과 메카 파괴음을 수식만으로 합성한다. 외부 음원이나 샘플은 쓰지 않는다.

  pip install numpy soundfile
  python3 scripts/generate-gatling-sounds.py [출력 폴더]

개틀링 두 파일은 끊김 없이 반복되는 모노 루프다(모든 성분이 루프 길이에 맞춰 순환한다).
  se_gatling_spin.ogg  모터 회전음. 게임에서 피치를 0.5 -> 1.5로 올리며 재생한다.
  se_gatling_fire.ogg  초당 15발 연사음. 카스미의 연사 속도(4틱에 3발)와 같다.
  se_mech_destroy.ogg  메카가 부서지는 금속음(한 번 재생).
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
    whine = sum(a * np.sin(2 * np.pi * 210 * k * T + k * wobble)
                for k, a in ((1, 1.0), (2, 0.45), (3, 0.22), (4, 0.10)))
    gear = 0.22 * np.sin(2 * np.pi * 590 * T + 2 * wobble)
    rumble = 0.6 * np.sin(2 * np.pi * 55 * T) + 0.45 * np.sin(2 * np.pi * 110 * T)
    barrels = 0.65 + 0.35 * np.sin(2 * np.pi * 30 * T)
    air = 0.20 * band_noise(250, 1800)
    return np.tanh(0.7 * (barrels * (whine + gear + air) + rumble))


def fire():
    out = np.zeros(N)
    length = int(0.34 * RATE)
    t = np.arange(length) / RATE
    attack = np.minimum(1, t / 0.0012)
    for i in range(SHOTS_PER_SECOND * SECONDS):
        tune = rng.uniform(0.95, 1.05)
        # 포신이 울리는 저음: 150 Hz에서 42 Hz로 떨어진다
        phase = 2 * np.pi * tune * (42 * t + 108 * 0.022 * (1 - np.exp(-t / 0.022)))
        thump = 2.4 * np.sin(phase) * np.exp(-t / 0.075)
        crack = 0.50 * band_noise(500, 3200, length) * np.exp(-t / 0.012)
        blast = 1.20 * band_noise(80, 800, length) * np.exp(-t / 0.050)
        clank = 0.22 * sum(np.sin(2 * np.pi * f * tune * t) for f in (310, 487, 742)) * np.exp(-t / 0.035)
        shot = attack * (thump + crack + blast + clank) * rng.uniform(0.88, 1.0)
        shot *= np.minimum(1, (length - np.arange(length)) / 400)
        start = i * RATE // SHOTS_PER_SECOND
        out[(start + np.arange(length)) % N] += shot  # 끝을 넘는 잔향은 루프 처음으로 감긴다
    return np.tanh(0.9 * out)


def clang(length, base, decay, bright):
    """두꺼운 철판 하나가 맞는 소리. 비화성 배음이 제각각 잦아든다."""
    t = np.arange(length) / RATE
    ratios = np.array([1, 1.58, 2.24, 2.92, 3.87, 5.13, 6.41, 8.05]) * rng.uniform(0.97, 1.03, 8)
    x = sum(bright ** k * np.sin(2 * np.pi * base * r * t + rng.uniform(0, 6)) * np.exp(-t / (decay / (1 + 0.45 * k)))
            for k, r in enumerate(ratios))
    return x * np.minimum(1, t / 0.0008) + 1.2 * band_noise(1200, 6000, length) * np.exp(-t / 0.006)


def destroy():
    """메카 파괴음: 강판이 터지고, 찢기고, 조각이 떨어져 튕긴다."""
    n = int(3.2 * RATE)
    t = np.arange(n) / RATE
    out = np.zeros(n)

    def add(at, wave, gain):
        i = int(at * RATE)
        m = min(len(wave), n - i)
        out[i:i + m] += gain * wave[:m]

    add(0, np.sin(2 * np.pi * (38 * t + 80 * 0.05 * (1 - np.exp(-t / 0.05)))) * np.exp(-t / 0.28), 1.3)
    add(0, band_noise(80, 1500, n) * np.exp(-t / 0.10), 1.0)
    for at, base, gain in ((0, 118, 1.3), (0.03, 187, 1.0), (0.16, 143, 1.0), (0.34, 231, 0.7)):
        add(at, clang(int(1.6 * RATE), base, 0.55, 0.78), gain * 0.9)
    # 찢기는 철판: 빠르게 걸렸다 풀리는 진동이 공명을 때린다
    m = int(0.95 * RATE)
    u = np.arange(m) / RATE
    rate = 70 + 55 * np.sin(2 * np.pi * 1.3 * u) + 30 * u
    stick = np.abs(np.sin(np.pi * np.cumsum(rate) / RATE)) ** 8
    groan = np.sin(2 * np.pi * np.cumsum(330 - 150 * u + 25 * np.sin(2 * np.pi * 5 * u)) / RATE)
    tear = stick * (0.8 * band_noise(600, 3800, m) + 0.7 * groan)
    add(0.10, tear * np.sin(np.pi * u / u[-1]) ** 0.6, 1.0)
    # 떨어져 튕기는 조각
    for _ in range(13):
        at, base, gain = rng.uniform(0.55, 1.5), rng.uniform(260, 900), rng.uniform(0.12, 0.34)
        gap = rng.uniform(0.10, 0.24)
        while at < 2.9 and gain > 0.03:
            add(at, clang(int(0.45 * RATE), base, 0.13, 0.74), gain)
            at, gap, gain = at + gap, gap * 0.68, gain * 0.58
    return np.tanh(1.2 * out) * np.minimum(1, (n - np.arange(n)) / 6000)


def main():
    root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    dest = sys.argv[1] if len(sys.argv) > 1 else os.path.join(
        root, "src/main/resources/assets/pomkotsmechs/sounds")
    for name, wave, peak in (("se_gatling_spin", spin(), 0.55), ("se_gatling_fire", fire(), 0.85),
                             ("se_mech_destroy", destroy(), 0.92)):
        wave = wave - wave.mean()
        path = os.path.join(dest, name + ".ogg")
        sf.write(path, wave / np.abs(wave).max() * peak, RATE, format="OGG", subtype="VORBIS")
        print(path, os.path.getsize(path), "bytes")


if __name__ == "__main__":
    main()
