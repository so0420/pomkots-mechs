#!/usr/bin/env python3
"""카스미 개틀링, 메카 파괴, 메카 작업대(수리·보급·파츠 교체) 효과음을 수식만으로 합성한다. 외부 음원이나 샘플은 쓰지 않는다.

  pip install numpy soundfile
  python3 scripts/generate-gatling-sounds.py [출력 폴더]

개틀링 두 파일은 끊김 없이 반복되는 모노 루프다(모든 성분이 루프 길이에 맞춰 순환한다).
  se_gatling_spin.ogg  모터 회전음. 게임에서 피치를 0.5 -> 1.5로 올리며 재생한다.
  se_gatling_fire.ogg  초당 15발 연사음. 카스미의 연사 속도(4틱에 3발)와 같다.
  se_mech_destroy.ogg  메카가 부서지는 금속음(한 번 재생).
  se_repair_weld.ogg   나노봇 용접음(루프). 아크가 지직거리다 끊기기를 되풀이한다.
  se_supply_hover.ogg  보급 로봇의 추진음(루프).
  se_supply_load.ogg   보급 상자 장전음: 0.3초에 "철컥" 하고 들어간다.
  se_part_detach.ogg   파츠 분리음: 잠금이 풀리고 증기가 빠진다.
  se_part_attach.ogg   파츠 장착음: 쿵 하고 맞물린 뒤 볼트를 조인다.

  두 번째 인자부터 이름을 주면 그 파일만 만든다.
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


def hit_at(out, at, wave, gain):
    i = int(at * RATE)
    m = min(len(wave), len(out) - i)
    out[i:i + m] += gain * wave[:m]


def repair_weld():
    n = 4 * RATE
    t = np.arange(n) / RATE
    out = np.zeros(n)
    # 아크: 120 Hz로 떨리는 잡음. 짧은 용접 구간이 겹치지 않게 이어진다
    at = 0.05
    while at < 3.7:
        length = min(rng.uniform(0.16, 0.55), 3.9 - at)
        m = int(length * RATE)
        u = np.arange(m) / RATE
        flutter = 0.55 + 0.45 * np.sign(np.sin(2 * np.pi * 120 * u + rng.uniform(0, 6)))
        sputter = np.repeat(rng.uniform(0.25, 1, m // 400 + 1), 400)[:m]
        arc = flutter * sputter * (band_noise(1800, 7500, m) + 0.5 * np.sin(2 * np.pi * rng.uniform(900, 1300) * u))
        buzz = 0.7 * np.sign(np.sin(2 * np.pi * 120 * u)) * band_noise(200, 900, m)
        edge = np.minimum(1, np.minimum(u / 0.004, (length - u) / 0.03).clip(0))
        hit_at(out, at, (arc + buzz) * edge, rng.uniform(0.45, 0.75))
        hit_at(out, at, band_noise(1500, 9000, int(0.05 * RATE)) * np.exp(-np.arange(int(0.05 * RATE)) / RATE / 0.01), 0.9)
        if rng.random() < 0.6:  # 공구가 철판을 두드린다
            hit_at(out, min(3.6, at + length), clang(int(0.3 * RATE), rng.uniform(700, 1500), 0.07, 0.7), 0.35)
        at += length + rng.uniform(0.05, 0.28)
    servo = 0.10 * np.sin(2 * np.pi * 440 * t + 3 * np.sin(2 * np.pi * 1.5 * t)) * (0.5 + 0.5 * np.sin(2 * np.pi * 0.5 * t))
    return np.tanh(0.8 * out + servo)


def supply_hover():
    hum = sum(a * np.sin(2 * np.pi * f * T + 0.5 * np.sin(2 * np.pi * 3 * T)) for f, a in ((70, 1), (140, 0.5), (211, 0.3), (423, 0.12)))
    return np.tanh(0.6 * hum * (0.85 + 0.15 * np.sin(2 * np.pi * 8 * T)) + 0.35 * band_noise(300, 1500))


def servo(length, low, high):
    u = np.arange(int(length * RATE)) / RATE
    sweep = low + (high - low) * np.sin(np.pi * u / length) ** 0.5
    tone = np.sin(2 * np.pi * np.cumsum(sweep) / RATE)
    return (tone + 0.4 * np.sign(tone) + 0.3 * band_noise(800, 3000, len(u))) * np.sin(np.pi * u / length) ** 0.4


def thud(length, low):
    u = np.arange(int(length * RATE)) / RATE
    return np.sin(2 * np.pi * (low * u + 90 * 0.03 * (1 - np.exp(-u / 0.03)))) * np.exp(-u / 0.09)


def hiss(length):
    n = int(length * RATE)
    u = np.arange(n) / RATE
    return band_noise(2200, 8000, n) * np.minimum(1, u / 0.01) * np.exp(-u / (length / 4))


def supply_load():
    out = np.zeros(int(1.1 * RATE))
    hit_at(out, 0.0, servo(0.28, 260, 420), 0.35)
    hit_at(out, 0.30, thud(0.4, 60), 1.5)
    hit_at(out, 0.30, clang(int(0.5 * RATE), 210, 0.16, 0.75), 0.9)
    hit_at(out, 0.42, clang(int(0.3 * RATE), 520, 0.06, 0.7), 0.7)
    hit_at(out, 0.52, clang(int(0.4 * RATE), 390, 0.10, 0.7), 0.8)
    hit_at(out, 0.56, hiss(0.4), 0.25)
    return np.tanh(out) * fade_out(len(out))


def part_detach():
    out = np.zeros(int(1.3 * RATE))
    for at in (0.0, 0.09, 0.18):
        hit_at(out, at, clang(int(0.25 * RATE), rng.uniform(480, 640), 0.05, 0.7), 0.7)
    hit_at(out, 0.24, hiss(0.7), 0.7)
    hit_at(out, 0.26, clang(int(0.6 * RATE), 170, 0.2, 0.76), 0.8)
    hit_at(out, 0.35, servo(0.7, 180, 330), 0.35)
    return np.tanh(out) * fade_out(len(out))


def part_attach():
    out = np.zeros(int(1.5 * RATE))
    hit_at(out, 0.0, thud(0.6, 45), 1.8)
    hit_at(out, 0.0, clang(int(1.0 * RATE), 130, 0.32, 0.78), 1.1)
    hit_at(out, 0.02, hiss(0.4), 0.35)
    # 임팩트 렌치
    for i in range(14):
        hit_at(out, 0.34 + i * 0.035, clang(int(0.12 * RATE), 620 + 12 * i, 0.03, 0.7), 0.45)
    hit_at(out, 0.86, clang(int(0.5 * RATE), 300, 0.12, 0.72), 0.8)
    return np.tanh(out) * fade_out(len(out))


def fade_out(n):
    return np.minimum(1, (n - np.arange(n)) / 3000)


def main():
    root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    dest = sys.argv[1] if len(sys.argv) > 1 else os.path.join(
        root, "src/main/resources/assets/pomkotsmechs/sounds")
    wanted = sys.argv[2:]
    for name, make, peak in (("se_gatling_spin", spin, 0.55), ("se_gatling_fire", fire, 0.85),
                             ("se_mech_destroy", destroy, 0.92), ("se_repair_weld", repair_weld, 0.6),
                             ("se_supply_hover", supply_hover, 0.45), ("se_supply_load", supply_load, 0.85),
                             ("se_part_detach", part_detach, 0.8), ("se_part_attach", part_attach, 0.9)):
        wave = make()  # 난수 순서가 바뀌지 않도록 만들지 않을 것도 계산한다
        if wanted and name not in wanted:
            continue
        wave = wave - wave.mean()
        path = os.path.join(dest, name + ".ogg")
        sf.write(path, wave / np.abs(wave).max() * peak, RATE, format="OGG", subtype="VORBIS")
        print(path, os.path.getsize(path), "bytes")


if __name__ == "__main__":
    main()
