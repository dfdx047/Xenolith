#!/usr/bin/env python3
# SPDX-License-Identifier: AGPL-3.0-or-later
# Copyright (c) 2026 DFD (dfdx047)
# Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

"""Xenolith procedural audio generator.

Synthesises every music loop, intro stinger and UI sound effect used by the
frontend from scratch (numpy/scipy only: additive, FM and subtractive voices,
ADSR envelopes, an 8-line feedback-delay-network reverb, chorus, ping-pong
delay and a memoryless soft limiter), renders 48 kHz stereo float WAVs into
build/tmp/audio and encodes them to Ogg Vorbis with ffmpeg.

Loops are rendered *circularly*: every note, delay tap, chorus LFO and reverb
tail that runs past the loop end is wrapped onto the beginning, so the file is
an exactly periodic signal cut on a bar boundary (no click, no gap).

Usage:
    python3 tools/audio/generate_audio.py            # render + encode + check all
    python3 tools/audio/generate_audio.py --only nexus,confirm
    python3 tools/audio/generate_audio.py --keep-wav # keep build/tmp/audio

Output is deterministic (fixed seeds, bit-exact Ogg muxing).
"""
from __future__ import annotations

import argparse
import os
import re
import shutil
import subprocess
import sys
from functools import lru_cache
from pathlib import Path

import numpy as np
from scipy import signal
from scipy.io import wavfile
from scipy.linalg import hadamard

SR = 48000
TWO_PI = 2.0 * np.pi
ROOT = Path(__file__).resolve().parents[2]
TMPDIR = ROOT / "build" / "tmp"
WORK = TMPDIR / "audio"
MUSIC_DIR = ROOT / "app" / "src" / "main" / "assets" / "sounds" / "music"
SFX_DIR = ROOT / "app" / "src" / "main" / "assets" / "sounds" / "sfx"

TARGET_LUFS = -18.0
INTRO_LUFS_MAX = -18.0
INTRO_PEAK_MAX = -3.0


# --------------------------------------------------------------------------
# basic helpers
# --------------------------------------------------------------------------

def mtof(m: float) -> float:
    return 440.0 * 2.0 ** ((m - 69.0) / 12.0)


def db(x: float) -> float:
    return 10.0 ** (x / 20.0)


def todb(x: float) -> float:
    return 20.0 * np.log10(max(float(x), 1e-12))


NR = np.random.default_rng(0)  # noise / phase generator, re-seeded per item


def reseed(seed: int) -> None:
    global NR
    NR = np.random.default_rng(seed)


def noise(n: int) -> np.ndarray:
    return NR.standard_normal(n)


@lru_cache(maxsize=None)
def _sos(kind: str, f1: float, f2: float, order: int):
    nyq = SR / 2.0
    if kind == "bp":
        lo = max(10.0, f1) / nyq
        hi = min(f2, nyq * 0.97) / nyq
        return signal.butter(order, [lo, hi], "bandpass", output="sos")
    f1 = min(max(f1, 5.0), nyq * 0.97) / nyq
    return signal.butter(order, f1, "lowpass" if kind == "lp" else "highpass", output="sos")


def lp(x, f, order=2):
    return signal.sosfilt(_sos("lp", float(f), 0.0, order), x, axis=-1)


def hp(x, f, order=2):
    return signal.sosfilt(_sos("hp", float(f), 0.0, order), x, axis=-1)


def bp(x, lo, hi, order=2):
    return signal.sosfilt(_sos("bp", float(lo), float(hi), order), x, axis=-1)


def cfilt(fn, x, circular, pre=2 * SR):
    """Apply a causal filter; for periodic (loop) signals pre-roll with the
    signal's own end so the result is periodic too."""
    if not circular:
        return fn(x)
    n = x.shape[-1]
    pre = min(n, pre)
    xx = np.concatenate([x[..., -pre:], x], axis=-1)
    return fn(xx)[..., pre:]


def shift(x, k, circular):
    if circular:
        return np.roll(x, k, axis=-1)
    y = np.zeros_like(x)
    n = x.shape[-1]
    if k < n:
        y[..., k:] = x[..., : n - k]
    return y


def attack_curve(n, a_s):
    a = max(1, int(a_s * SR))
    e = np.ones(n)
    k = min(a, n)
    e[:k] = 0.5 - 0.5 * np.cos(np.pi * np.arange(k) / a)
    return e


def release_gate(n_on, rel_s):
    r = max(1, int(rel_s * SR))
    e = np.ones(n_on + r)
    e[n_on:] = np.cos(0.5 * np.pi * np.arange(r) / r) ** 2
    return e


def adsr(dur, a, d, s, r):
    n_on = max(1, int(dur * SR))
    rel = max(1, int(r * SR))
    n = n_on + rel
    t = np.arange(n) / SR
    e = attack_curve(n, a) * (s + (1.0 - s) * np.exp(-np.maximum(t - a, 0.0) / max(d, 1e-4)))
    return e * release_gate(n_on, r)


def fade_out(y, s):
    n = y.shape[-1]
    k = min(n, max(1, int(s * SR)))
    y = y.copy()
    y[..., n - k:] *= np.cos(0.5 * np.pi * np.arange(1, k + 1) / k) ** 2
    return y


def fade_in(y, s):
    n = y.shape[-1]
    k = min(n, max(1, int(s * SR)))
    y = y.copy()
    y[..., :k] *= np.sin(0.5 * np.pi * np.arange(k) / k) ** 2
    return y


def pan2(sig, pan):
    th = (pan + 1.0) * np.pi / 4.0
    return np.stack([sig * np.cos(th), sig * np.sin(th)])


def phase_cycles(freq, n):
    if np.isscalar(freq):
        return freq / SR * np.arange(n)
    return (np.cumsum(freq) - freq[0]) / SR


def saw_blep(freq, n, ph0=0.0):
    ph = (phase_cycles(freq, n) + ph0) % 1.0
    dt = np.full(n, freq / SR) if np.isscalar(freq) else freq / SR
    y = 2.0 * ph - 1.0
    m = ph < dt
    t = ph[m] / dt[m]
    y[m] -= t + t - t * t - 1.0
    m = ph > 1.0 - dt
    t = (ph[m] - 1.0) / dt[m]
    y[m] -= t * t + t + t + 1.0
    return y


def soft_limit(x, thr_db=-5.0, ceil_db=-2.0):
    thr, ceil = db(thr_db), db(ceil_db)
    a = np.abs(x)
    over = a > thr
    span = ceil - thr
    y = x.copy()
    y[over] = np.sign(x[over]) * (thr + span * np.tanh((a[over] - thr) / span))
    return y


# --------------------------------------------------------------------------
# loudness (ITU-R BS.1770-4, 48 kHz K-weighting, gated)
# --------------------------------------------------------------------------

KB1 = [1.53512485958697, -2.69169618940638, 1.19839281085285]
KA1 = [1.0, -1.69065929318241, 0.73248077421585]
KB2 = [1.0, -2.0, 1.0]
KA2 = [1.0, -1.99004745483398, 0.99007225036621]


def lufs(x):
    x = np.atleast_2d(x)
    y = signal.lfilter(KB2, KA2, signal.lfilter(KB1, KA1, x, axis=-1), axis=-1)
    blk, hop = int(0.4 * SR), int(0.1 * SR)
    n = y.shape[-1]
    if n < blk:
        p = float(np.mean(y ** 2, axis=-1).sum())
        return -0.691 + 10 * np.log10(p + 1e-20)
    cs = np.concatenate([np.zeros((y.shape[0], 1)), np.cumsum(y ** 2, axis=-1)], axis=-1)
    st = np.arange(0, n - blk + 1, hop)
    p = ((cs[:, st + blk] - cs[:, st]) / blk).sum(0)
    lv = -0.691 + 10 * np.log10(p + 1e-20)
    g1 = p[lv > -70]
    if g1.size == 0:
        return -np.inf
    rel = -0.691 + 10 * np.log10(g1.mean()) - 10.0
    g2 = p[(lv > -70) & (lv > rel)]
    return -0.691 + 10 * np.log10(g2.mean())


# --------------------------------------------------------------------------
# effects
# --------------------------------------------------------------------------

def fdn_ir(rt60, seconds=None, damp_hz=5000.0, size=1.0, seed=7, predelay_ms=12.0, hp_hz=110.0):
    """Stereo impulse response of an 8-line Hadamard feedback delay network
    with per-line one-pole damping (block-processed, vectorised)."""
    rng = np.random.default_rng(seed)
    seconds = seconds or min(rt60 * 1.3, 12.0)
    n = int(seconds * SR)
    base = np.array([1123, 1361, 1597, 1867, 2131, 2399, 2707, 3049], float)
    d = np.maximum(64, (base * size).astype(int))
    nl = len(d)
    mat = hadamard(nl) / np.sqrt(nl)
    g = 10.0 ** (-3.0 * d / (rt60 * SR))
    a = np.exp(-TWO_PI * damp_hz / SR)
    bn = int(0.03 * SR)
    inp = np.zeros((nl, n))
    tb = np.arange(bn) / SR
    inp[:, :bn] = rng.standard_normal((nl, bn)) * np.exp(-tb / 0.007)
    y = np.zeros((nl, n))
    outs = np.zeros((nl, n))
    zi = np.zeros((nl, 1))
    blk = int(d.min())
    for t0 in range(0, n, blk):
        t1 = min(n, t0 + blk)
        dl = np.zeros((nl, t1 - t0))
        for j in range(nl):
            s0, s1 = t0 - d[j], t1 - d[j]
            if s1 <= 0:
                continue
            src0 = max(s0, 0)
            dl[j, src0 - s0:] = y[j, src0:s1]
        dl, zi = signal.lfilter([1.0 - a], [1.0, -a], dl, axis=1, zi=zi)
        outs[:, t0:t1] = dl
        y[:, t0:t1] = mat @ (dl * g[:, None]) + inp[:, t0:t1]
    c_l = np.array([1, -1, 1, -1, 1, -1, 1, -1], float)
    c_r = np.array([1, 1, -1, -1, 1, 1, -1, -1], float)
    ir = np.stack([c_l @ outs, c_r @ outs])
    ir = hp(ir, hp_hz, 2)
    ir = fade_out(ir, seconds * 0.2)
    pre = int(predelay_ms * SR / 1000)
    ir = np.concatenate([np.zeros((2, pre)), ir], axis=1)
    ir /= np.sqrt(np.sum(ir ** 2, axis=1, keepdims=True))
    return ir


def fx_reverb(x, ir, circular):
    n = x.shape[1]
    wet = np.stack([signal.oaconvolve(x[0], ir[0]), signal.oaconvolve(x[1], ir[1])])
    if not circular:
        return wet[:, :n]
    out = wet[:, :n].copy()
    tail = wet[:, n:]
    while tail.shape[1] > 0:
        k = min(n, tail.shape[1])
        out[:, :k] += tail[:, :k]
        tail = tail[:, k:]
    return out


def fx_chorus(x, circular, base_ms=12.0, depth_ms=2.5, rate_hz=0.3, mix=0.5, wet_only=False):
    n = x.shape[1]
    idx = np.arange(n)
    if circular:
        cycles = max(1, int(round(rate_hz * n / SR)))
        w = TWO_PI * cycles / n
    else:
        w = TWO_PI * rate_hz / SR
    out = np.empty_like(x)
    for ch, ph in ((0, 0.0), (1, np.pi / 2)):
        dly = (base_ms + depth_ms * np.sin(w * idx + ph)) * SR / 1000.0
        pos = idx - dly
        if circular:
            pos = np.mod(pos, n)
        else:
            pos = np.clip(pos, 0, n - 1)
        i0 = np.floor(pos).astype(np.int64)
        fr = pos - i0
        i1 = (i0 + 1) % n if circular else np.minimum(i0 + 1, n - 1)
        wet = x[ch, i0] * (1 - fr) + x[ch, i1] * fr
        out[ch] = wet if wet_only else (1 - 0.5 * mix) * x[ch] + mix * wet
    return out


def fx_pingpong(x, delay_s, fb, taps, lp_hz, circular):
    n = x.shape[1]
    d = int(round(delay_s * SR))
    cur = x.mean(0)
    wet = np.zeros_like(x)
    for k in range(1, taps + 1):
        cur = cfilt(lambda s: lp(s, lp_hz, 1), cur, circular)
        if k * d >= n and not circular:
            break
        wet[(k - 1) % 2] += fb ** (k - 1) * shift(cur, k * d, circular)
    return wet


def svf(x, fc, q, mode="bp"):
    """Per-sample TPT state-variable filter (for short swept SFX only)."""
    fc = np.broadcast_to(np.asarray(fc, float), x.shape)
    g = np.tan(np.pi * np.clip(fc, 20, SR * 0.45) / SR)
    k = 1.0 / q
    out = np.empty_like(x)
    ic1 = ic2 = 0.0
    for i in range(len(x)):
        gi = g[i]
        a1 = 1.0 / (1.0 + gi * (gi + k))
        a2 = gi * a1
        a3 = gi * a2
        v3 = x[i] - ic2
        v1 = a1 * ic1 + a2 * v3
        v2 = ic2 + a2 * ic1 + a3 * v3
        ic1 = 2 * v1 - ic1
        ic2 = 2 * v2 - ic2
        out[i] = v1 if mode == "bp" else v2
    return out


# --------------------------------------------------------------------------
# instruments (all return mono arrays unless noted)
# --------------------------------------------------------------------------

def inst_bell(f, dur=0.0, vel=0.7, decay=1.3, ratio=3.5, index=1.2, sparkle=0.22, length=None):
    length = length or min(7.0, 4.5 * decay)
    n = int(length * SR)
    t = np.arange(n) / SR
    i_env = index * (0.4 + 0.6 * vel) * np.exp(-t / 0.22)
    y = np.sin(TWO_PI * f * t + i_env * np.sin(TWO_PI * f * ratio * t))
    if sparkle and 2 * f < 15000:
        y = y + sparkle * np.sin(TWO_PI * 2.0 * f * t) * np.exp(-t / (0.35 * decay))
    y *= np.exp(-t / decay) * attack_curve(n, 0.002)
    return fade_out(vel * y, 0.05)


def inst_fmlead(f, dur, vel=0.7, ratio=2.0, index=0.8, rel=0.6):
    env = adsr(dur, 0.008, 0.7, 0.5, rel)
    n = len(env)
    t = np.arange(n) / SR
    i_env = index * (0.35 + 0.65 * np.exp(-t / 0.3))
    vib = 1.0 + 0.0025 * np.clip((t - 0.35) / 0.4, 0, 1) * np.sin(TWO_PI * 5.0 * t)
    ph = phase_cycles(f * vib, n)
    y = np.sin(TWO_PI * ph + i_env * np.sin(TWO_PI * ratio * ph)) + 0.12 * np.sin(TWO_PI * 2 * ph)
    return vel * y * env


def inst_pluck(f, dur=0.0, vel=0.7, decay=0.8, bright=0.6, pick=0.0, length=None, nh=18):
    length = length or min(5.0, 4.0 * decay)
    n = int(length * SR)
    t = np.arange(n) / SR
    y = np.zeros(n)
    for k in range(1, nh + 1):
        fk = f * k
        if fk > 0.42 * SR:
            break
        amp = k ** -(2.0 - 1.2 * bright)
        if pick:
            amp *= abs(np.sin(np.pi * k * pick)) + 0.05
        tau = decay / (1.0 + (k - 1) * (1.3 - bright) * 0.6)
        y += amp * np.sin(TWO_PI * fk * t) * np.exp(-t / tau)
    y *= attack_curve(n, 0.0015)
    return fade_out(0.6 * vel * y, 0.04)


def inst_epiano(f, dur, vel=0.7, rel=0.35):
    n_on = max(1, int(dur * SR))
    gate = release_gate(n_on, rel)
    n = len(gate)
    t = np.arange(n) / SR
    dec = 2.2 * (261.6 / f) ** 0.4
    i1 = (0.25 + 1.4 * vel ** 1.5) * np.exp(-t / 0.5) + 0.06
    body = np.sin(TWO_PI * f * t + i1 * np.sin(TWO_PI * f * t))
    tine_i = (0.9 * vel if f * 15 < 17000 else 0.0) * np.exp(-t / 0.035)
    tine = np.sin(TWO_PI * f * t + tine_i * np.sin(TWO_PI * 14.0 * f * t))
    y = 0.7 * body + 0.3 * tine
    y *= np.exp(-t / dec) * attack_curve(n, 0.002) * gate
    return vel * y


def inst_marimba(f, dur=0.0, vel=0.7):
    base = float(np.clip(0.55 * (262.0 / f) ** 0.6, 0.15, 1.2))
    n = int(min(3.0, base * 6) * SR)
    t = np.arange(n) / SR
    y = np.zeros(n)
    for r, a, tau in ((1.0, 1.0, base), (3.93, 0.28 * vel, base / 3.5), (9.2, 0.07 * vel, base / 8)):
        if f * r < 0.42 * SR:
            y += a * np.sin(TWO_PI * f * r * t) * np.exp(-t / tau)
    click = lp(noise(n) * np.exp(-t / 0.002), min(4000.0, 6 * f), 2) * 0.12 * vel
    y = (y + click) * attack_curve(n, 0.001)
    return fade_out(vel * y, 0.05)


def inst_glass(f, dur=0.0, vel=0.6, decay=2.6, beat=0.0015):
    n = int(min(9.0, decay * 4.5) * SR)
    t = np.arange(n) / SR
    y = np.sin(TWO_PI * f * t) + 0.55 * np.sin(TWO_PI * f * (1.0 + beat) * t)
    y += 0.22 * np.sin(TWO_PI * 2.32 * f * t) * np.exp(-t / (decay * 0.3))
    if 4.25 * f < 0.42 * SR:
        y += 0.08 * np.sin(TWO_PI * 4.25 * f * t) * np.exp(-t / (decay * 0.12))
    y *= np.exp(-t / decay) * attack_curve(n, 0.004)
    return fade_out(0.65 * vel * y, 0.1)


def inst_sub(f, dur, vel=0.7, rel=0.18):
    env = adsr(dur, 0.012, 0.5, 0.75, rel)
    n = len(env)
    ph = phase_cycles(f, n)
    y = np.sin(TWO_PI * ph) + 0.22 * np.sin(2 * TWO_PI * ph) + 0.07 * np.sin(3 * TWO_PI * ph)
    return vel * np.tanh(1.3 * y) * env


def inst_bass_pluck(f, dur, vel=0.7, bright=0.4):
    env = adsr(dur, 0.004, 0.22, 0.55, 0.07)
    n = len(env)
    t = np.arange(n) / SR
    raw = 0.55 * saw_blep(f, n, NR.random()) + 0.7 * np.sin(TWO_PI * f * t)
    dark = lp(raw, 2.2 * f + 120, 2)
    brt = lp(raw, 300 + 2200 * bright, 2)
    fenv = np.exp(-t / 0.075)
    return vel * (dark + (brt - dark) * fenv) * env


def inst_kick(vel=0.7, tone=48.0, punch=1.0, decay=0.26):
    n = int(0.5 * SR)
    t = np.arange(n) / SR
    fr = tone + 85.0 * punch * np.exp(-t / 0.03)
    y = np.sin(TWO_PI * np.cumsum(fr) / SR) * np.exp(-t / decay)
    y += lp(noise(n) * np.exp(-t / 0.0015), 3000, 2) * 0.08
    y = lp(y, 2500, 2) * attack_curve(n, 0.001)
    return fade_out(vel * y, 0.05)


def inst_shaker(vel=0.5):
    n = int(0.13 * SR)
    t = np.arange(n) / SR
    env = np.minimum(t / 0.007, 1.0) * np.exp(-np.maximum(t - 0.007, 0) / 0.032)
    y = bp(noise(n), 4500, 11000, 2) * env
    return fade_out(vel * y, 0.02)


def inst_hat(vel=0.5, decay=0.03):
    n = int(min(0.4, decay * 6 + 0.02) * SR)
    t = np.arange(n) / SR
    y = bp(noise(n), 7000, 15000, 2) * np.exp(-t / decay) * attack_curve(n, 0.0008)
    return fade_out(vel * y, 0.02)


def inst_rim(vel=0.5):
    n = int(0.25 * SR)
    t = np.arange(n) / SR
    y = bp(noise(n), 900, 5000, 2) * np.exp(-t / 0.055) * 0.6
    y += np.sin(TWO_PI * 190 * t) * np.exp(-t / 0.03) * 0.7
    y = lp(y, 6000, 2) * attack_curve(n, 0.001)
    return fade_out(vel * y, 0.03)


VOWELS = {
    "ah": [(800, 80, 1.0), (1150, 90, 0.5), (2900, 180, 0.32), (3900, 200, 0.14)],
    "oh": [(450, 70, 1.0), (800, 80, 0.4), (2830, 160, 0.2), (3500, 200, 0.08)],
    "oo": [(325, 50, 1.0), (700, 60, 0.25), (2530, 160, 0.12), (3300, 200, 0.05)],
}


def inst_choir(f, dur, vel=0.7, vowel="oo", voices=3, att=0.45, rel=1.0, spread=8.0):
    env = adsr(dur, att, 1.0, 1.0, rel)
    n = len(env)
    t = np.arange(n) / SR
    src = np.zeros(n)
    for _ in range(voices):
        c = NR.uniform(-spread, spread)
        rate = NR.uniform(4.4, 5.6)
        ph = NR.random() * TWO_PI
        vib = 0.0045 * np.clip((t - 0.25) / 0.6, 0, 1)
        drift = 0.0015 * np.sin(TWO_PI * NR.uniform(0.15, 0.35) * t + NR.random() * TWO_PI)
        fr = f * 2 ** (c / 1200.0) * (1.0 + vib * np.sin(TWO_PI * rate * t + ph) + drift)
        src += saw_blep(fr, n, NR.random())
    src /= voices
    y = np.zeros(n)
    for F, bw, g in VOWELS[vowel]:
        y += g * bp(src, F - bw, F + bw, 2)
    y += 0.3 * lp(src, 1.5 * f, 2)
    f2 = VOWELS[vowel][1][0]
    y += 0.03 * bp(noise(n), f2 - 200, f2 + 400, 2)
    return vel * y * env


def inst_pad(f, dur, vel=0.6, cutoff=1800.0, att=0.8, rel=1.6, detune=(-11, -4, 0, 5, 12)):
    env = adsr(dur, att, 1.5, 0.85, rel)
    n = len(env)
    left = np.zeros(n)
    right = np.zeros(n)
    k = len(detune)
    for i, c in enumerate(detune):
        v = saw_blep(f * 2 ** (c / 1200.0), n, NR.random())
        p = -0.7 + 1.4 * i / (k - 1)
        th = (p + 1) * np.pi / 4
        left += v * np.cos(th)
        right += v * np.sin(th)
    st = lp(np.stack([left, right]) / k, cutoff, 4)
    return vel * st * env


def inst_soft_lead(f, dur, vel=0.7, vib_depth=0.004, breath=0.06, rel=0.3):
    env = adsr(dur, 0.04, 0.3, 0.78, rel)
    n = len(env)
    t = np.arange(n) / SR
    vib = 1.0 + vib_depth * np.clip((t - 0.25) / 0.4, 0, 1) * np.sin(TWO_PI * 5.1 * t)
    ph = phase_cycles(f * vib, n)
    y = np.sin(TWO_PI * ph) + 0.16 * np.sin(2 * TWO_PI * ph) + 0.05 * np.sin(3 * TWO_PI * ph)
    ch = bp(noise(n), 1.5 * f, min(4.0 * f, 12000), 2)
    y += breath * ch * (np.exp(-t / 0.06) * 3.0 + 0.4)
    return vel * y * env


def inst_metal(f, dur=0.0, vel=0.7, decay=5.0, bright=0.5):
    ratios = [1.0, 1.47, 2.09, 2.56, 2.98, 3.62, 4.17, 5.03, 6.12, 7.3]
    n = int(min(14.0, decay * 3.5) * SR)
    t = np.arange(n) / SR
    y = np.zeros(n)
    for i, r in enumerate(ratios):
        fr = f * r * (1 + NR.uniform(-0.008, 0.008))
        if fr > 0.4 * SR:
            break
        a = (1.0 / (1 + 0.5 * i)) * (1.0 if i < 3 else bright)
        tau = decay / (1 + 0.45 * i)
        y += a * np.sin(TWO_PI * fr * t + NR.random() * TWO_PI) * np.exp(-t / tau)
    y += lp(noise(n) * np.exp(-t / 0.008), 2500, 2) * 0.3
    y *= attack_curve(n, 0.003)
    return fade_out(vel * y, 0.5)


def inst_church_bell(f, dur=0.0, vel=0.6):
    parts = [(0.5, 0.55, 9.0), (1.0, 0.6, 6.0), (1.19, 0.45, 4.0), (1.5, 0.22, 3.5),
             (2.0, 0.6, 3.0), (2.51, 0.2, 2.0), (3.0, 0.22, 1.6), (4.07, 0.12, 1.0)]
    n = int(10.0 * SR)
    t = np.arange(n) / SR
    y = np.zeros(n)
    for r, a, tau in parts:
        y += a * np.sin(TWO_PI * f * r * t + NR.random() * TWO_PI) * np.exp(-t / tau)
    y += lp(noise(n) * np.exp(-t / 0.006), 3000, 2) * 0.15
    y *= attack_curve(n, 0.003)
    return fade_out(vel * y, 1.0)


def inst_shimmer(f, dur, vel=0.5, att=5.0, rel=6.0, beat_hz=0.25):
    env = adsr(dur, att, 1.0, 1.0, rel)
    n = len(env)
    t = np.arange(n) / SR
    y = np.sin(TWO_PI * f * t + NR.random() * TWO_PI) + np.sin(TWO_PI * (f + beat_hz) * t + NR.random() * TWO_PI)
    return 0.5 * vel * y * env


# --------------------------------------------------------------------------
# song container
# --------------------------------------------------------------------------

class Song:
    def __init__(self, bpm, beats, circular=True, seed=0):
        self.spb = 4 * int(round(SR * 60.0 / bpm / 4))  # integer samples per beat
        self.beats = beats
        self.L = beats * self.spb
        self.circular = circular
        self.buses: dict[str, np.ndarray] = {}
        self.rng = np.random.default_rng(seed)
        self.ir = None

    def sec(self, beats):
        return beats * self.spb / SR

    def bus(self, name):
        if name not in self.buses:
            self.buses[name] = np.zeros((2, self.L))
        return self.buses[name]

    def place(self, name, beat, sig, pan=0.0, gain=1.0, jitter_ms=0.0):
        buf = self.bus(name)
        if sig.ndim == 1:
            sig = pan2(sig, pan)
        start = int(round(beat * self.spb))
        if jitter_ms:
            start += int(round(self.rng.normal(0, jitter_ms) * SR / 1000))
        n = sig.shape[1]
        if self.circular:
            start %= self.L
            pos = 0
            while pos < n:
                s = (start + pos) % self.L
                k = min(n - pos, self.L - s)
                buf[:, s:s + k] += gain * sig[:, pos:pos + k]
                pos += k
        else:
            if start >= self.L:
                return
            if start < 0:
                sig = sig[:, -start:]
                start = 0
            k = min(sig.shape[1], self.L - start)
            buf[:, start:start + k] += gain * sig[:, :k]

    def melody(self, bus, notes, inst, pan=0.0, vel=0.7, jitter_ms=0.0, **kw):
        for nt in notes:
            bar, beat, dur, m = nt[:4]
            v = nt[4] if len(nt) > 4 else vel
            sig = inst(mtof(m), self.sec(dur), v, **kw)
            self.place(bus, (bar - 1) * 4 + beat, sig, pan, jitter_ms=jitter_ms)

    def reverse_swell(self, bus, end_beat, notes, length_beats, inst, vel=0.6, **kw):
        """Reverse-reverb swell of a chord that peaks exactly at end_beat."""
        n = int(self.sec(length_beats) * SR)
        sig = np.zeros(n * 2)
        for m in notes:
            s = inst(mtof(m), 1.0, vel, **kw)[: 2 * n]
            sig[: len(s)] += s
        st = np.stack([sig, sig]) * 0.12 + fx_reverb(np.stack([sig, sig]), self.ir, False)
        st = st[:, :n][:, ::-1]
        st = fade_in(st, self.sec(length_beats) * 0.35)
        self.place(bus, end_beat - length_beats, st)


# --------------------------------------------------------------------------
# 1. nexus — NXE-era dashboard spirit, D major, 96 BPM, 32 bars (80 s)
# --------------------------------------------------------------------------

NEXUS_A = [(38, [57, 61, 64, 66]), (35, [57, 62, 64, 66]), (43, [57, 59, 62, 66]), (45, [55, 59, 62, 64]),
           (42, [61, 64, 66, 69]), (43, [59, 61, 66, 69]), (40, [55, 59, 62, 66]), (45, [55, 59, 61, 66])]
NEXUS_C = [(43, [54, 57, 59, 62]), (42, [52, 57, 61, 64]), (40, [55, 59, 62, 66]), (35, [57, 61, 62, 66]),
           (43, [57, 59, 62, 66]), (36, [55, 59, 62, 64]), (45, [55, 59, 62, 64]), (45, [55, 59, 61, 66])]
NEXUS_MEL_B = [
    (9, 0, 1.5, 78), (9, 1.5, .5, 76), (9, 2, 1, 73), (9, 3, 1, 69),
    (10, 0, 1.5, 71), (10, 1.5, .5, 74), (10, 2, 2, 76),
    (11, 0, 1, 78), (11, 1, 1, 81), (11, 2, .5, 78), (11, 2.5, .5, 76), (11, 3, 1, 74),
    (12, 0, 3, 76), (12, 3, .5, 71), (12, 3.5, .5, 74),
    (13, 0, 1.5, 73), (13, 1.5, .5, 69), (13, 2, 1.5, 76), (13, 3.5, .5, 78),
    (14, 0, 1.5, 81), (14, 1.5, .5, 78), (14, 2, 1, 73), (14, 3, 1, 74),
    (15, 0, 1, 71), (15, 1, 1, 74), (15, 2, 1.5, 78), (15, 3.5, .5, 76),
    (16, 0, 1.5, 76), (16, 1.5, .5, 78), (16, 2, 1, 76), (16, 3, 1, 73)]
NEXUS_MEL_C = [
    (17, 0, .5, 71), (17, .5, .5, 74), (17, 1, 2, 78), (17, 3, 1, 81),
    (18, 0, 1.5, 81), (18, 1.5, .5, 76), (18, 2, 2, 73),
    (19, 0, 1, 71), (19, 1, .5, 74), (19, 1.5, 1.5, 78), (19, 3, .5, 79), (19, 3.5, .5, 78),
    (20, 0, 1, 78), (20, 1, 1, 76), (20, 2, 1, 74), (20, 3, 1, 73),
    (21, 0, 1.5, 74), (21, 1.5, .5, 78), (21, 2, 1.5, 81), (21, 3.5, .5, 83),
    (22, 0, 1, 79), (22, 1, .5, 76), (22, 1.5, .5, 72), (22, 2, 1, 74), (22, 3, 1, 76),
    (23, 0, 2, 74), (23, 2, 1, 76), (23, 3, 1, 71),
    (24, 0, 3, 73), (24, 3, 1, 69)]
NEXUS_MEL_D = [
    (25, 0, 1.5, 78), (25, 1.5, .5, 76), (25, 2, 2, 73),
    (26, 2, 2, 71), (27, 0, 3, 74), (28, 2, 2, 76),
    (29, 0, 2, 73), (29, 2, 1, 76), (29, 3, 1, 78), (30, 0, 3, 81),
    (31, 0, 2, 71), (31, 2, 2, 74), (32, 0, 2, 76)]
NEXUS_GLASS = [(2, 2, 2, 81), (4, 2.5, .5, 76), (4, 3, 1, 74), (6, 2, 2, 85), (8, 2, 2, 83)]


def compose_nexus(S: Song, part: str):
    r = S.rng
    if part == "intro":  # 6 beats: IV bloom -> V13 rising arpeggio -> reverse swell into the loop's I
        for i, m in enumerate([55, 62, 66, 69, 71, 74, 78]):
            S.place("bell", i * 0.1, inst_bell(mtof(m), vel=0.42, decay=1.6), pan=-0.5 + i / 6)
        for m in [54, 57, 59, 62]:
            S.place("pad", 0, inst_pad(mtof(m), S.sec(2.5), 0.45, cutoff=1800, att=0.25, rel=1.2))
        for m in [55, 59, 61, 66]:
            S.place("pad", 2.5, inst_pad(mtof(m), S.sec(3.5), 0.5, cutoff=2400, att=0.9, rel=1.0))
        S.place("sub", 0, inst_sub(mtof(43), S.sec(2.4), 0.5))
        S.place("sub", 2.5, inst_sub(mtof(45), S.sec(3.5), 0.55))
        pool = [57, 59, 62, 64, 67, 69, 71, 74, 76, 79, 81, 83]
        for k, m in enumerate(pool):
            S.place("bell", 1.5 + 0.25 * k, inst_bell(mtof(m), vel=0.28 + 0.02 * k, decay=1.0),
                    pan=0.4 if k % 2 else -0.4)
        S.melody("lead", [(1, 4.5, 1.5, 73, 0.4)], inst_fmlead)
        S.reverse_swell("swell", 6, [69, 73, 76, 78, 81], 2.5, inst_glass, vel=0.5)
        return

    prog = NEXUS_A + NEXUS_A + NEXUS_C + NEXUS_A
    for bar in range(32):
        bass, vo = prog[bar]
        b0 = bar * 4
        sec = bar // 8
        cutoff = (1400, 2000, 2500, 1700)[sec]
        pv = (0.42, 0.5, 0.55, 0.45)[sec]
        for m in vo:
            S.place("pad", b0, inst_pad(mtof(m), S.sec(4) + 0.02, pv, cutoff=cutoff, att=0.5, rel=1.8))
        pool = sorted(set([m + 12 for m in vo] + [vo[0] + 24]))
        if sec == 0:
            pat, vels = [0, 1, 2, 3, 4, 3, 2, 1], [.55, .38, .48, .38, .52, .36, .44, .34]
        elif sec == 1:
            pat, vels = [0, 2, 1, 3, 2, 4, 3, 1], [.45, .32, .4, .32, .45, .32, .4, .3]
        elif sec == 2:
            pat, vels = [4, -1, 2, -1, 3, -1, 1, -1], [.42, 0, .36, 0, .4, 0, .34, 0]
        else:
            pat = [0, 1, 2, 3, 4, -1, 2, -1] if bar < 31 else [4, 3, 2, 1, 0, -1, -1, -1]
            vels = [.5, .36, .44, .36, .48, 0, .4, 0]
        for k, idx in enumerate(pat):
            if idx < 0:
                continue
            idx = min(idx, len(pool) - 1)
            vel = vels[k] * (1 + 0.08 * r.standard_normal())
            S.place("bell", b0 + 0.5 * k, inst_bell(mtof(pool[idx]), vel=vel, decay=1.1,
                                                     index=(1.0, 1.2, 1.4, 1.1)[sec]),
                    pan=0.35 if k % 2 else -0.35, jitter_ms=3)
        if sec == 2:  # 16th pluck counter-arpeggio
            p2 = sorted(set(m + 12 for m in vo))
            for beat in range(4):
                for s in range(4):
                    m = p2[(beat + s) % len(p2)]
                    v = (.5, .3, .4, .3)[s] * (1 + 0.1 * r.standard_normal())
                    S.place("pluck", b0 + beat + s * 0.25, inst_pluck(mtof(m), vel=v, decay=0.32, bright=0.55),
                            pan=(-0.55, 0.55)[s % 2], jitter_ms=2)
        # bass
        if sec in (1, 2) or (sec == 3 and bar < 28):
            for st, du, iv, v in ((0, 1.5, 0, .7), (2.5, .5, 0, .5), (3, .75, 12, .45)):
                S.place("sub", b0 + st, inst_sub(mtof(bass + iv), S.sec(du), v))
        else:
            S.place("sub", b0, inst_sub(mtof(bass), S.sec(3.8), 0.5, rel=0.4))
        # percussion
        if 4 <= bar < 8:
            for k in range(8):
                S.place("shaker", b0 + 0.5 * k, inst_shaker((.3, .45)[k % 2] * (0.6 + 0.1 * (bar - 4))),
                        pan=0.35, jitter_ms=4)
        elif 8 <= bar < 28:
            for k in range(16):
                S.place("shaker", b0 + 0.25 * k, inst_shaker((.3, .18, .5, .22)[k % 4]), pan=0.35, jitter_ms=4)
        elif bar >= 28:
            for k in range(8):
                v = (.25, .42)[k % 2] * (1.0 - 0.18 * (bar - 28))
                S.place("shaker", b0 + 0.5 * k, inst_shaker(v), pan=0.35, jitter_ms=4)
        if 8 <= bar < 28:
            S.place("kick", b0, inst_kick(0.7))
            S.place("kick", b0 + 2.5, inst_kick(0.5))
        if 8 <= bar < 24:
            for k in range(4):
                S.place("hat", b0 + k + 0.5, inst_hat(0.35, decay=0.07), pan=-0.25, jitter_ms=3)
    S.melody("lead", NEXUS_MEL_B, inst_fmlead, vel=0.65)
    S.melody("lead", NEXUS_MEL_C, inst_fmlead, vel=0.65)
    S.melody("lead", NEXUS_MEL_D, inst_fmlead, vel=0.48)
    S.melody("glass", NEXUS_GLASS, inst_glass, vel=0.5, pan=0.3)


# --------------------------------------------------------------------------
# 2. dynamic — Material You lo-fi, F major, 82 BPM, 24 bars (~70 s)
# --------------------------------------------------------------------------

DYN = [(43, [53, 57, 58, 62]), (36, [52, 57, 58, 62]), (41, [52, 55, 57, 60]), (38, [53, 57, 60, 64]),
       (34, [57, 60, 62, 65]), (33, [55, 58, 61, 65]), (38, [53, 57, 60, 64]), (36, [53, 58, 62, 67])]
DYN_MEL_B = [
    (9, 0, .5, 69), (9, .5, .5, 70), (9, 1, 1.5, 74), (9, 2.5, 1.5, 77),
    (10, 0, 1.5, 76), (10, 1.5, .5, 74), (10, 2, 2, 69),
    (11, 0, .5, 67), (11, .5, .5, 69), (11, 1, 1, 72), (11, 2, 1, 76), (11, 3, 1, 79),
    (12, 0, 2.5, 77), (12, 2.5, .5, 76), (12, 3, 1, 74),
    (13, 0, 1, 72), (13, 1, .5, 74), (13, 1.5, 1.5, 77), (13, 3, 1, 81),
    (14, 0, 1.5, 79), (14, 1.5, .5, 77), (14, 2, 1.5, 73), (14, 3.5, .5, 76),
    (15, 0, 2, 74), (15, 2, 1, 69), (15, 3, 1, 72),
    (16, 0, 1.5, 70), (16, 1.5, .5, 72), (16, 2, 2, 67)]
DYN_SOLO = [
    (17, 0, 1, 77), (17, 1, .5, 74), (17, 1.5, .5, 72), (17, 2, 2, 70),
    (18, 0, 1, 69), (18, 1, 1, 72), (18, 2, 1.5, 76), (18, 3.5, .5, 74),
    (19, 0, 3, 72), (19, 3, .5, 69), (19, 3.5, .5, 72),
    (20, 0, 2, 76), (20, 2, 1, 74), (20, 3, 1, 76),
    (21, 0, 1.5, 77), (21, 1.5, .5, 81), (21, 2, 1, 79), (21, 3, 1, 77),
    (22, 0, 2, 77), (22, 2, 2, 73), (23, 0, 3, 74), (24, 1, 1, 72), (24, 2, 2, 70)]
DYN_GLASS = [(2, 2.5, .5, 79), (2, 3, 1, 76), (4, 2.5, .5, 81), (4, 3, 1, 76),
             (6, 2.5, .5, 77), (6, 3, 1, 73), (8, 2.5, .5, 79), (8, 3, 1, 74)]


def _ep_chord(S, bus, beat, notes, dur_beats, vel, strum=0.012):
    for i, m in enumerate(notes):
        v = vel * (1 + 0.07 * S.rng.standard_normal())
        S.place(bus, beat + i * strum / S.sec(1), inst_epiano(mtof(m), S.sec(dur_beats), v),
                pan=-0.3 + 0.6 * i / max(1, len(notes) - 1), jitter_ms=6)


def compose_dynamic(S: Song, part: str):
    r = S.rng
    if part == "intro":  # 5 beats: rolled Fmaj9 -> C9sus4 with a lead pickup into Gm9
        _ep_chord(S, "ep", 0, [52, 55, 57, 60, 64], 2.2, 0.6, strum=0.035)
        S.place("bass", 0, inst_sub(mtof(41), S.sec(2.4), 0.6))
        _ep_chord(S, "ep", 2.5, [53, 58, 62, 67], 2.4, 0.5, strum=0.02)
        S.place("bass", 2.5, inst_sub(mtof(36), S.sec(2.5), 0.55))
        S.melody("lead", [(1, .5, 1, 72, .55), (1, 1.5, 1, 76, .6), (1, 2.5, 1.5, 74, .6),
                          (1, 4, .5, 70, .5), (1, 4.5, .5, 69, .5)], inst_soft_lead)
        S.reverse_swell("swell", 5, [67, 74, 79], 2.0, inst_glass, vel=0.45)
        return
    sw = 0.07  # swing (beats) on off-beat 8ths
    for bar in range(24):
        bass, vo = DYN[bar % 8]
        b0 = bar * 4
        sec = bar // 8
        if sec == 1:
            for st, du, v in ((0, 1.4, .62), (1.5, .4, .38), (2.5, 1.0, .5), (3.5, .45, .4)):
                _ep_chord(S, "ep", b0 + st, vo, du, v)
            for st, du, iv, v in ((0, 1.5, 0, .7), (2.5, .75, 0, .55), (3.5, .4, 7, .45)):
                S.place("bass", b0 + st, inst_sub(mtof(bass + iv), S.sec(du), v))
        else:
            for st, du, v in ((0, 2.45, .6), (2.5, 1.45, .48)):
                _ep_chord(S, "ep", b0 + st, vo, du, v * (0.9 if sec == 2 else 1.0))
            for st, du, v in ((0, 2.4, .7), (2.5, 1.4, .55)):
                S.place("bass", b0 + st, inst_sub(mtof(bass), S.sec(du), v))
        if 4 <= bar < 22:
            hv = 0.7 if bar < 8 else 1.0
            for k in range(8):
                pos = k * 0.5 + (sw if k % 2 else 0)
                S.place("hat", b0 + pos, inst_hat((.42, .28)[k % 2] * hv, decay=0.035), pan=0.3, jitter_ms=4)
        if 8 <= bar < 22:
            S.place("kick", b0, inst_kick(0.7, tone=50, decay=0.22))
            S.place("kick", b0 + 2.5, inst_kick(0.55, tone=50, decay=0.22))
            if bar % 2:
                S.place("kick", b0 + 3.5 + sw, inst_kick(0.3, tone=50, decay=0.2))
            for k in (1, 3):
                S.place("rim", b0 + k, inst_rim(0.5), pan=-0.1, jitter_ms=5)
    S.melody("lead", DYN_MEL_B, inst_soft_lead, vel=0.6, pan=0.1, jitter_ms=5)
    S.melody("eps", DYN_SOLO, inst_epiano, vel=0.6, pan=0.15, jitter_ms=6)
    S.melody("glass", DYN_GLASS, inst_glass, vel=0.4, pan=-0.35)


# --------------------------------------------------------------------------
# 3. solid — minimal / architectural, D dorian, 108 BPM, 32 bars (~71 s)
# --------------------------------------------------------------------------

_DM9 = (38, [53, 57, 60, 64], (0, 7, 14))
_GD = (38, [55, 59, 62, 64], (0, 5, 9))
_F711 = (41, [57, 60, 64, 71], (0, 7, 11))
_EM7 = (40, [55, 59, 62, 67], (0, 7, 10))
_A7S = (45, [55, 59, 62, 64], (0, 5, 10))
_BB9 = (34, [53, 57, 60, 62], (0, 7, 14))
_C69 = (36, [52, 55, 57, 62], (0, 7, 9))
SOL_P1 = [_DM9, _DM9, _GD, _GD, _F711, _F711, _EM7, _A7S]
SOL_P2 = [_BB9, _BB9, _C69, _C69, _DM9, _DM9, _EM7, _A7S]
SOL_RHY = [(0, .75), (.75, .75), (1.5, 1.0), (2.5, .5), (3.0, 1.5), (4.5, 1.0), (5.5, .5)]
SOL_MOT_P1 = [[69, 74, 76, 77, 76, 72, 74], [71, 74, 76, 79, 76, 74, 71],
              [69, 72, 76, 79, 76, 72, 71], [67, 71, 74, 76, 74, 69, 67]]
SOL_MOT_P2 = [[65, 69, 72, 74, 72, 69, 65], [67, 69, 74, 76, 74, 69, 67],
              [69, 74, 76, 77, 76, 72, 74], [67, 71, 74, 76, 74, 69, 67]]
SOL_GLASS = [(17, 0, 6, 81), (18, 2, 2, 79), (19, 0, 6, 79), (20, 2, 2, 76), (21, 0, 6, 81),
             (22, 2, 2, 77), (23, 0, 4, 74), (24, 0, 4, 76),
             (25, 0, 6, 81), (27, 0, 6, 83), (29, 0, 6, 79), (31, 0, 3, 79), (32, 0, 4, 76)]


def _bass_arp(S, b0, n8, root, cell, vel, bright, crescendo=None):
    for k in range(n8):
        m = root + cell[k % 3]
        acc = 1.0 if k % 2 == 0 else 0.72
        if k % 8 == 0:
            acc = 1.15
        v = vel * acc * (1 + 0.05 * S.rng.standard_normal())
        if crescendo is not None:
            v *= crescendo[0] + (crescendo[1] - crescendo[0]) * k / max(1, n8 - 1)
        S.place("bassarp", b0 + 0.5 * k, inst_bass_pluck(mtof(m), S.sec(0.42), v, bright=bright), jitter_ms=1.5)


def compose_solid(S: Song, part: str):
    r = S.rng
    if part == "intro":  # 8 beats: low boom, bass arp fading in on Em7 -> A7sus4, motif tail, swell into Dm9
        S.place("thump", 0, inst_kick(0.9, tone=40, punch=0.6, decay=0.5))
        S.place("glass", 0, inst_metal(mtof(33), vel=0.35, decay=4.0, bright=0.3))
        for m in _EM7[1]:
            S.place("pad", 0, inst_pad(mtof(m), S.sec(4), 0.45, cutoff=700, att=1.2, rel=1.5))
        for m in _A7S[1]:
            S.place("pad", 4, inst_pad(mtof(m), S.sec(4), 0.5, cutoff=1000, att=1.0, rel=1.0))
        _bass_arp(S, 0, 8, 40, _EM7[2], 0.6, 0.2, crescendo=(0.25, 0.7))
        _bass_arp(S, 4, 8, 45, _A7S[2], 0.6, 0.35, crescendo=(0.75, 0.95))
        S.melody("marimba", [(1, 2.5, .5, 76, .45), (1, 3, 1.5, 74, .5), (1, 4.5, 1, 69, .55),
                             (1, 5.5, .5, 67, .5)], inst_marimba, pan=0.2)
        S.reverse_swell("swell", 8, [76, 81], 3.0, inst_glass, vel=0.5)
        return
    for chunk in range(16):
        b0 = chunk * 8
        sec = chunk // 4
        prog = SOL_P2 if sec == 2 else SOL_P1
        c1, c2 = prog[(chunk % 4) * 2], prog[(chunk % 4) * 2 + 1]
        cutoff = (800, 1100, 1500, 900)[sec]
        bright = (0.25, 0.4, 0.55, 0.3)[sec]
        bvel = (0.55, 0.65, 0.7, 0.6)[sec]
        if c1 is c2:
            for m in c1[1]:
                S.place("pad", b0, inst_pad(mtof(m), S.sec(8), 0.45, cutoff=cutoff, att=1.2, rel=2.0))
            _bass_arp(S, b0, 16, c1[0], c1[2], bvel, bright)
        else:
            for i, c in enumerate((c1, c2)):
                for m in c[1]:
                    S.place("pad", b0 + 4 * i, inst_pad(mtof(m), S.sec(4), 0.45, cutoff=cutoff, att=0.8, rel=1.6))
                _bass_arp(S, b0 + 4 * i, 8, c[0], c[2], bvel, bright)
        mot = (SOL_MOT_P2 if sec == 2 else SOL_MOT_P1)[chunk % 4]
        if sec in (1, 2):
            for (st, du), m in zip(SOL_RHY, mot):
                v = 0.55 * (1 + 0.08 * r.standard_normal())
                S.place("marimba", b0 + st, inst_marimba(mtof(m), vel=v), pan=0.25 if st % 1 else -0.2,
                        jitter_ms=2)
        elif sec == 3 and chunk % 2 == 0:
            for (st, du), m in list(zip(SOL_RHY, mot))[:3]:
                S.place("marimba", b0 + st, inst_marimba(mtof(m), vel=0.45), pan=0.2)
        for bar in (0, 1):
            gb = chunk * 2 + bar
            if 8 <= gb < 24:
                S.place("thump", b0 + 4 * bar, inst_kick(0.6, tone=40, punch=0.6, decay=0.35))
                if gb >= 16:
                    S.place("thump", b0 + 4 * bar + 2.5, inst_kick(0.4, tone=40, punch=0.6, decay=0.3))
            if 12 <= gb < 28:
                for k in range(4):
                    S.place("tick", b0 + 4 * bar + k + 0.75, inst_hat(0.3, decay=0.018),
                            pan=(-0.4, 0.4)[k % 2], jitter_ms=1)
    S.melody("glass", SOL_GLASS, inst_glass, vel=0.5, pan=0.15, decay=3.2)


# --------------------------------------------------------------------------
# 4. cathedral — Renaissance-style 4-part modal choir, D dorian/mixolydian,
#    60 BPM, 20 bars (80 s)
# --------------------------------------------------------------------------

CAT_T = [(62, 4), (64, 2), (65, 2), (62, 4), (64, 4),
         (62, 2), (60, 6), (62, 4), (60, 2), (64, 2),
         (66, 2), (67, 6), (64, 2), (66, 2), (67, 2), (66, 2),
         (65, 2), (64, 2), (65, 2), (62, 2), (64, 4), (62, 2), (64, 2),
         (65, 4), (64, 4), (65, 2), (62, 2), (64, 4)]
CAT_A = [(65, 4), (67, 2), (69, 2), (67, 2), (65, 2), (69, 4),
         (65, 2), (69, 4), (67, 2), (65, 2), (67, 6),
         (69, 2), (71, 2), (72, 2), (71, 2), (69, 4), (71, 2), (69, 2),
         (69, 6), (71, 2), (67, 2), (69, 2), (71, 2), (69, 2),
         (69, 4), (67, 4), (69, 2), (71, 2), (69, 4)]
CAT_S = [(69, 3), (67, 1), (72, 4), (71, 2), (69, 2), (74, 2), (73, 2),
         (74, 2), (76, 2), (77, 2), (76, 2), (74, 2), (71, 2), (72, 2), (74, 1), (76, 1),
         (74, 4), (76, 2), (74, 2), (72, 2), (74, 6),
         (74, 2), (72, 4), (74, 2), (72, 4), (74, 3), (73, 1),
         (74, 4), (72, 6), (74, 4), (73, 2)]
CAT_B = [(50, 4), (48, 2), (41, 2), (43, 2), (50, 2), (45, 4),
         (50, 2), (45, 2), (41, 2), (48, 2), (50, 2), (43, 2), (48, 4),
         (50, 2), (43, 2), (48, 2), (43, 2), (45, 2), (50, 2), (43, 2), (50, 2),
         (50, 2), (45, 2), (41, 2), (43, 2), (48, 2), (45, 2), (43, 2), (45, 2),
         (50, 4), (48, 4), (41, 2), (43, 2), (45, 4)]
# half-bar harmony for the lute: (root midi in lute register, third interval: 3 minor, 4 major, 5 sus)
_R = {"D": 50, "C": 48, "F": 53, "G": 55, "A": 45}
CAT_CH = ("Dm Dm C F G Dm As A Dm Am F C Dm G C C D G C G Am D G D "
          "Dm Am F G C Am G A Dm Dm C C F G As A").split()
CAT_DESCANT = [(9, 0, 1, 78), (9, 1, 1, 81), (9, 2, 1, 83), (9, 3, 1, 79), (10, 0, 2, 76), (10, 2, 1, 79),
               (10, 3, 1, 81), (11, 0, 2, 81), (11, 2, 2, 78), (12, 0, 1, 79), (12, 1, 1, 83), (12, 2, 2, 81)]


def _chord_tones(ch):
    root = _R[ch[0]]
    q = ch[1:] or "M"
    third = {"m": 3, "M": 4, "s": 5}[q]
    return root, third


def compose_cathedral(S: Song, part: str):
    phrase_vowel = ["oo", "oh", "ah", "ah", "oo"]
    phrase_vel = [0.55, 0.65, 0.8, 0.75, 0.55]
    parts = [("chS", CAT_S, 0.25, 3), ("chA", CAT_A, -0.3, 3), ("chT", CAT_T, 0.05, 3), ("chB", CAT_B, 0.0, 4)]
    for bus, line, pan, nv in parts:
        beat = 0.0
        for m, du in line:
            ph = int(beat // 16)
            vowel = phrase_vowel[ph] if bus != "chB" else ("oo" if ph in (0, 4) else "oh")
            sig = inst_choir(mtof(m), S.sec(du) + 0.15, phrase_vel[ph], vowel=vowel, voices=nv,
                             att=0.5 if du >= 2 else 0.25, rel=0.9)
            S.place(bus, beat, sig, pan)
            beat += du
        assert abs(beat - 80) < 1e-9, (bus, beat)
    # soft organ pedal an octave under the bass voice (phrases 2-5)
    beat = 0.0
    for m, du in CAT_B:
        if beat >= 16:
            S.place("organ", beat, inst_sub(mtof(m - 12), S.sec(du) + 0.1, 0.5, rel=0.8))
        beat += du
    # lute broken chords in 8ths, phrases 2-4
    for h, ch in enumerate(CAT_CH):
        if not 8 <= h < 32:
            continue
        root, third = _chord_tones(ch)
        pat = [root, root + 7, root + 12, root + third + 12] if h < 24 else \
              [root, root + third + 12, root + 7, root + 12]
        for k, m in enumerate(pat):
            v = (0.6, 0.42, 0.5, 0.45)[k] * (1 + 0.06 * S.rng.standard_normal())
            S.place("lute", h * 2 + 0.5 * k, inst_pluck(mtof(m), vel=v, decay=1.1, bright=0.35, pick=0.18),
                    pan=-0.35 + 0.2 * k, jitter_ms=8)
    S.melody("descant", CAT_DESCANT, inst_soft_lead, vel=0.55, pan=0.3, vib_depth=0.003, breath=0.08)
    for beat, m, v in ((0, 50, 0.6), (32, 50, 0.55), (64, 57, 0.4)):
        S.place("bell", beat, inst_church_bell(mtof(m), vel=v), pan=-0.4)


# --------------------------------------------------------------------------
# 5. monolith — megastructure ambience, C pedal, 60 BPM, 20 bars (80 s)
# --------------------------------------------------------------------------

MONO_CH = [[55, 60, 62, 63], [56, 60, 62, 67], [53, 56, 63, 67], [53, 55, 60, 62]]
MONO_MOTIF = [(3, 0, 2, 67), (3, 2, 2, 75), (4, 0, 1.5, 74), (4, 1.5, 2.5, 72),
              (8, 0, 2, 72), (8, 2, 2, 79), (9, 0, 1.5, 77), (9, 1.5, 1.5, 74), (9, 3, 1, 75),
              (13, 0, 2, 68), (13, 2, 2, 75), (14, 0, 1.5, 74), (14, 1.5, 2.5, 72), (15, 0, 2, 70),
              (18, 0, 2, 67), (18, 2, 2, 74), (19, 0, 1.5, 72), (19, 1.5, 2.5, 65), (20, 0, 3, 67)]
MONO_HITS = [(3.0, 48, 6.0, 0.7), (15.5, 43, 7.0, 0.6), (27.0, 51, 5.5, 0.55), (38.5, 44, 7.0, 0.65),
             (51.0, 48, 6.0, 0.6), (62.5, 55, 5.0, 0.5), (73.0, 43, 7.0, 0.55)]
MONO_CHIMES = [(9.5, 79), (33.5, 84), (57.5, 82)]


def _periodic_freq(f, n):
    return round(f * n / SR) * SR / n


def compose_monolith(S: Song, part: str):
    n = S.L
    t = np.arange(n) / SR
    # continuous drone (integer cycles per loop so it wraps seamlessly)
    f1 = _periodic_freq(mtof(36), n)
    f2 = _periodic_freq(mtof(43), n)
    f3 = _periodic_freq(mtof(48), n)
    breath = 0.75 + 0.25 * np.sin(TWO_PI * 4 * np.arange(n) / n)
    drone = (np.sin(TWO_PI * f1 * t) + 0.35 * np.sin(TWO_PI * f2 * t)) * breath
    buzz = saw_blep(f3, n) * 0.5
    dark = cfilt(lambda x: lp(x, 260, 2), buzz, True)
    bright = cfilt(lambda x: lp(x, 900, 2), buzz, True)
    w = 0.5 - 0.5 * np.cos(TWO_PI * 2 * np.arange(n) / n)
    drone = drone + dark * (1 - w) + bright * w * 0.7
    S.bus("drone")[:] += np.stack([drone, drone])
    # air: filtered noise with a slow circular swell (independent per channel)
    air = np.stack([noise(n), noise(n)])
    air = cfilt(lambda x: bp(x, 300, 1300, 2), air, True)
    air *= 0.6 + 0.4 * np.sin(TWO_PI * 3 * np.arange(n) / n + 1.0)
    S.bus("air")[:] += air
    # pads (dark + bright layer), shimmer
    for i, ch in enumerate(MONO_CH):
        b0 = i * 20
        for m in ch:
            S.place("pad", b0, inst_pad(mtof(m), S.sec(20) + 1.0, 0.5, cutoff=650, att=5.0, rel=6.0))
            S.place("padb", b0, inst_pad(mtof(m), S.sec(20) + 1.0, 0.5, cutoff=2200, att=5.0, rel=6.0))
        for j, m in enumerate(ch[1:]):
            S.place("shimmer", b0 + 2 + 3 * j, inst_shimmer(mtof(m + 24), S.sec(14), 0.4 + 0.15 * S.rng.random()),
                    pan=(-0.6, 0.0, 0.6)[j])
    for beat, m, dec, v in MONO_HITS:
        S.place("metal", beat, inst_metal(mtof(m), vel=v, decay=dec, bright=0.45), pan=float(S.rng.uniform(-0.6, 0.6)))
    for beat, m in MONO_CHIMES:
        S.place("metal", beat, inst_metal(mtof(m), vel=0.18, decay=2.5, bright=0.6), pan=float(S.rng.uniform(-0.7, 0.7)))
    S.melody("motif", MONO_MOTIF, inst_glass, vel=0.55, pan=-0.1, decay=3.5)
    S.melody("motif", [(b, bt, d, m + 12, 0.12) for b, bt, d, m in MONO_MOTIF], inst_bell, pan=0.2, decay=2.0)


def busfx_monolith(S: Song):
    n = S.L
    w = 0.5 - 0.5 * np.cos(TWO_PI * 2 * np.arange(n) / n + 0.8)
    S.buses["padb"] *= w


def busfx_dynamic(S: Song):
    for b in ("ep", "eps"):
        if b in S.buses:
            S.buses[b] = cfilt(lambda x: lp(x, 7000, 2), fx_chorus(S.buses[b], S.circular, base_ms=6.0, depth_ms=0.9,
                                                                     rate_hz=0.55, wet_only=True), S.circular)
    for b in ("kick", "rim", "hat"):
        if b in S.buses:
            S.buses[b] = np.tanh(1.5 * cfilt(lambda x: lp(x, 6500, 2), S.buses[b], S.circular)) / 1.5


def busfx_pads(S: Song):
    if "pad" in S.buses:
        S.buses["pad"] = fx_chorus(S.buses["pad"], S.circular, base_ms=14, depth_ms=3.0, rate_hz=0.25, mix=0.6)


# --------------------------------------------------------------------------
# track table: bus -> (target loudness LUFS, reverb send, delay send)
# --------------------------------------------------------------------------

TRACKS = {
    "nexus": dict(bpm=96, beats=128, intro_beats=6, seed=1101, compose=compose_nexus, busfx=busfx_pads,
                  rev=dict(rt60=2.8, damp_hz=6500, size=1.0, predelay_ms=18), rev_gain=1.0,
                  delay=dict(beats=0.75, fb=0.38, taps=4, lp_hz=4500),
                  mix={"pad": (-25, .35, 0), "bell": (-26.5, .45, .2), "pluck": (-30, .3, .2), "lead": (-23.5, .4, .3),
                       "glass": (-29, .6, .3), "sub": (-26, 0, 0), "kick": (-30, .05, 0), "shaker": (-33, .15, 0),
                       "hat": (-35, .15, 0)},
                  intro_mix={"bell": (-24.5, .5, .2), "pad": (-26, .35, 0), "sub": (-27, 0, 0), "lead": (-26, .4, .3),
                             "swell": (-28, 0, 0)}),
    "dynamic": dict(bpm=82, beats=96, intro_beats=5, seed=2202, compose=compose_dynamic, busfx=busfx_dynamic,
                    rev=dict(rt60=1.7, damp_hz=4200, size=0.8, predelay_ms=12), rev_gain=1.0,
                    delay=dict(beats=0.75, fb=0.32, taps=4, lp_hz=3500),
                    mix={"ep": (-23, .25, 0), "eps": (-24.5, .3, .2), "bass": (-27, 0, 0), "lead": (-24, .3, .25),
                         "glass": (-30, .45, .3), "kick": (-29, .04, 0), "rim": (-32, .2, 0), "hat": (-34.5, .1, 0)},
                    intro_mix={"ep": (-23, .25, 0), "bass": (-27, 0, 0), "lead": (-24.5, .3, .25), "swell": (-28, 0, 0)}),
    "solid": dict(bpm=108, beats=128, intro_beats=8, seed=3303, compose=compose_solid, busfx=busfx_pads,
                  rev=dict(rt60=3.6, damp_hz=5000, size=1.2, predelay_ms=20), rev_gain=1.0,
                  delay=dict(beats=0.75, fb=0.4, taps=5, lp_hz=4000),
                  mix={"bassarp": (-23, .15, 0), "pad": (-27, .4, 0), "marimba": (-26, .35, .22),
                       "glass": (-28, .55, .3), "thump": (-30, .05, 0), "tick": (-36, .2, 0)},
                  intro_mix={"thump": (-28, .05, 0), "glass": (-30, .7, 0), "pad": (-27, .4, 0), "bassarp": (-24, .15, 0),
                             "marimba": (-26, .35, .22), "swell": (-28, 0, 0)}),
    "cathedral": dict(bpm=60, beats=80, intro_beats=None, seed=4404, compose=compose_cathedral, busfx=None,
                      rev=dict(rt60=7.5, damp_hz=4800, size=1.5, predelay_ms=45), rev_gain=1.15,
                      delay=None,
                      mix={"chS": (-24, .85, 0), "chA": (-25.5, .85, 0), "chT": (-25.5, .85, 0), "chB": (-26, .7, 0),
                           "organ": (-31, .4, 0), "lute": (-27.5, .5, 0), "descant": (-26.5, .75, 0),
                           "bell": (-31, .95, 0)}),
    "monolith": dict(bpm=60, beats=80, intro_beats=None, seed=5505, compose=compose_monolith, busfx=busfx_monolith,
                     rev=dict(rt60=9.0, damp_hz=3000, size=1.6, predelay_ms=60), rev_gain=1.0,
                     delay=dict(beats=1.5, fb=0.45, taps=5, lp_hz=3000),
                     mix={"drone": (-24, .3, 0), "pad": (-25, .6, 0), "padb": (-30, .6, 0), "shimmer": (-32, .8, 0),
                          "air": (-37, .5, 0), "metal": (-34, 1.4, 0), "motif": (-26, .8, .35)}),
}


def render_music(name, cfg, part, state):
    circular = part == "loop"
    reseed(cfg["seed"] + (0 if circular else 777))
    beats = cfg["beats"] if circular else cfg["intro_beats"]
    S = Song(cfg["bpm"], beats, circular=circular, seed=cfg["seed"] + (0 if circular else 777))
    if "ir" not in state:
        state["ir"] = fdn_ir(seed=cfg["seed"], **cfg["rev"])
    S.ir = state["ir"]
    cfg["compose"](S, part)
    if cfg.get("busfx"):
        cfg["busfx"](S)
    mixcfg = cfg["mix"] if circular else cfg["intro_mix"]
    gains = {}
    dry = np.zeros((2, S.L))
    rin = np.zeros((2, S.L))
    din = np.zeros((2, S.L))
    levels = {}
    for b, x in S.buses.items():
        tgt, rs, ds = mixcfg[b]
        if b not in gains:
            lv = lufs(x)
            gains[b] = db(tgt - lv) if np.isfinite(lv) else 0.0
        x = x * gains[b]
        levels[b] = lufs(x)
        dry += x
        rin += rs * x
        din += ds * x
    if cfg.get("delay") and np.any(din):
        dcfg = cfg["delay"]
        d = fx_pingpong(din, S.sec(dcfg["beats"]), dcfg["fb"], dcfg["taps"], dcfg["lp_hz"], circular)
        dry += d
        rin += 0.5 * d
    mix = dry + cfg["rev_gain"] * fx_reverb(rin, S.ir, circular)
    mix = cfilt(lambda x: hp(x, 28, 2), mix, circular)
    if circular:
        g = db(TARGET_LUFS - lufs(mix))
        for _ in range(3):
            g *= db(TARGET_LUFS - lufs(soft_limit(mix * g)))
        state["master_gain"] = g
    else:
        # same gain as the loop, but never louder than the loop and never
        # leaning on the limiter (keeps the stinger's final swell clean)
        g = state["master_gain"]
        lv = lufs(mix * g)
        if lv > INTRO_LUFS_MAX:
            g *= db(INTRO_LUFS_MAX - lv)
        pk = todb(np.abs(mix * g).max())
        if pk > INTRO_PEAK_MAX:
            g *= db(INTRO_PEAK_MAX - pk)
    pre_peak = todb(np.abs(mix * g).max())
    y = soft_limit(mix * g)
    if not circular:
        print(f"    intro: {S.L / SR:.3f}s  LUFS {lufs(y):.2f}  peak before limiter {pre_peak:.2f} dBFS")
        y = fade_in(y, 0.003)
        y = fade_out(y, 0.09)
    assert np.all(np.isfinite(y))
    return y, levels


# --------------------------------------------------------------------------
# SFX
# --------------------------------------------------------------------------

def _sfx_space(y, rt=0.6, mix=0.18, seed=9):
    ir = fdn_ir(rt60=rt, seconds=rt, damp_hz=7000, size=0.5, seed=seed, predelay_ms=4, hp_hz=300)
    st = np.stack([y, y]) if y.ndim == 1 else y
    return st + mix * fx_reverb(st, ir, False)


def sfx_navigate():
    n = int(0.055 * SR)
    t = np.arange(n) / SR
    y = np.sin(TWO_PI * 1400 * t) * np.exp(-t / 0.010) + 0.35 * np.sin(TWO_PI * 2110 * t) * np.exp(-t / 0.006)
    y += lp(noise(n) * np.exp(-t / 0.0015), 5000, 2) * 0.15
    y = lp(y, 6000, 2) * attack_curve(n, 0.0008)
    return np.stack([y, y])


def sfx_cover():
    n = int(0.15 * SR)
    t = np.arange(n) / SR
    fc = 1200 * (5500 / 1200) ** (t / t[-1])
    y = svf(noise(n), fc, 1.4)
    env = np.sin(np.pi * np.clip(t / 0.15, 0, 1)) ** 1.5
    y = y * env
    glint = inst_glass(3520.0, vel=1.0, decay=0.08)[: n - int(0.06 * SR)]
    y[int(0.06 * SR):int(0.06 * SR) + len(glint)] += 0.25 * glint / max(1e-9, np.abs(glint).max()) * np.abs(y).max()
    pan = np.linspace(-0.3, 0.3, n)
    th = (pan + 1) * np.pi / 4
    return np.stack([y * np.cos(th), y * np.sin(th)]) * np.sqrt(2)


def _chime(f, n, vel=1.0, decay=0.12, ratio=2.0, index=0.9):
    t = np.arange(n) / SR
    y = np.sin(TWO_PI * f * t + index * np.exp(-t / 0.05) * np.sin(TWO_PI * ratio * f * t))
    y += 0.25 * np.sin(TWO_PI * 2 * f * t) * np.exp(-t / (decay * 0.5))
    return vel * y * np.exp(-t / decay) * attack_curve(n, 0.0015)


def sfx_confirm():
    n = int(0.25 * SR)
    y = np.zeros(n)
    y += _chime(880.0, n, 0.8)
    k = int(0.07 * SR)
    y[k:] += _chime(1318.5, n - k, 1.0, decay=0.1)
    return _sfx_space(y, 0.5, 0.15)


def sfx_back():
    n = int(0.2 * SR)
    y = np.zeros(n)
    y += _chime(659.3, n, 0.9, decay=0.08, index=0.6)
    k = int(0.06 * SR)
    y[k:] += _chime(440.0, n - k, 0.85, decay=0.07, index=0.5)
    return _sfx_space(lp(y, 5000, 2), 0.4, 0.12)


def sfx_swap():
    n = int(0.4 * SR)
    y = np.zeros(n)
    for i, m in enumerate([86, 90, 93, 97, 100]):
        k = int(i * 0.035 * SR)
        s = inst_glass(mtof(m), vel=1.0 - 0.1 * i, decay=0.12, beat=0.003)[: n - k]
        y[k:k + len(s)] += s
    t = np.arange(n) / SR
    sp = hp(noise(n), 8000, 2) * (np.abs(np.sin(TWO_PI * 22 * t)) ** 8) * np.exp(-t / 0.1) * 0.25
    return _sfx_space(y + sp, 0.6, 0.22)


def sfx_open():
    n = int(0.3 * SR)
    t = np.arange(n) / SR
    fc = 600 * (3000 / 600) ** (t / t[-1])
    air = svf(noise(n), fc, 1.2)
    env = np.clip(t / 0.18, 0, 1) ** 1.5 * np.where(t < 0.18, 1.0, np.exp(-(t - 0.18) / 0.05))
    fr = 523.25 * (784.0 / 523.25) ** np.clip(t / 0.2, 0, 1)
    ph = phase_cycles(fr, n)
    tone = (np.sin(TWO_PI * ph) + 0.3 * np.sin(2 * TWO_PI * ph)) * env
    y = air * env * 0.8 + 0.12 * tone / 1.3
    return _sfx_space(y, 0.5, 0.2)


def sfx_error():
    n = int(0.25 * SR)
    y = np.zeros(n)
    for start, f in ((0.0, 220.0), (0.115, 185.0)):
        k = int(start * SR)
        m = int(0.085 * SR)
        t = np.arange(m) / SR
        b = np.sin(TWO_PI * f * t) + 0.18 * np.sin(TWO_PI * 3 * f * t) + 0.25 * np.sin(TWO_PI * 2 * f * t)
        b *= attack_curve(m, 0.003) * np.exp(-t / 0.045)
        y[k:k + m] += fade_out(b, 0.015)
    return _sfx_space(lp(y, 2500, 2), 0.3, 0.1)


def sfx_launch():
    n = int(1.2 * SR)
    t = np.arange(n) / SR
    src = np.zeros(n)
    for c, m in enumerate([62, 66, 69, 73, 76]):
        for dt in (-7, 7):
            src += saw_blep(mtof(m) * 2 ** (dt / 1200), n, NR.random())
    fc = 400 * (6000 / 400) ** np.clip(t / 0.8, 0, 1)
    pad = svf(src / 10, fc, 0.8, mode="lp")
    env = np.clip(t / 0.75, 0, 1) ** 2 * np.where(t < 0.75, 1.0, np.exp(-(t - 0.75) / 0.14))
    y = pad * env
    fr = 587.33 * 2 ** (np.clip(t / 0.75, 0, 1))
    y += 0.15 * np.sin(TWO_PI * phase_cycles(fr, n)) * env
    k = int(0.75 * SR)
    for m, v in ((86, 0.5), (93, 0.35), (98, 0.2)):
        s = _chime(mtof(m), n - k, v, decay=0.15)
        y[k:] += s
    return _sfx_space(y, 0.8, 0.25)


SFX = {"navigate": sfx_navigate, "cover": sfx_cover, "confirm": sfx_confirm, "back": sfx_back,
       "swap": sfx_swap, "open": sfx_open, "error": sfx_error, "launch": sfx_launch}


def finish_sfx(y):
    y = y - y.mean(axis=1, keepdims=True)
    y = fade_in(y, 0.002)
    y = fade_out(y, min(0.03, y.shape[1] / SR * 0.3))
    y = y * (db(-6.0) / np.abs(y).max())
    # 4 ms lead-in / 20 ms tail of silence: keeps Vorbis pre-echo and the
    # encoder's end trim away from the actual sound (clean first/last samples)
    return np.concatenate([np.zeros((2, int(0.004 * SR))), y, np.zeros((2, int(0.02 * SR)))], axis=1)


# --------------------------------------------------------------------------
# encoding + checks
# --------------------------------------------------------------------------

def ffenv():
    env = dict(os.environ)
    env["TMPDIR"] = str(TMPDIR)
    return env


def encode(wav, ogg, q):
    ogg.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(["ffmpeg", "-y", "-v", "error", "-i", str(wav), "-map_metadata", "-1",
                    "-c:a", "libvorbis", "-q:a", str(q), "-fflags", "+bitexact", "-flags:a", "+bitexact",
                    str(ogg)], check=True, env=ffenv())


def decode(ogg):
    out = subprocess.run(["ffmpeg", "-v", "error", "-i", str(ogg), "-f", "f32le", "-ac", "2", "-ar", str(SR), "-"],
                         check=True, capture_output=True, env=ffenv()).stdout
    return np.frombuffer(out, dtype=np.float32).reshape(-1, 2).T.astype(np.float64)


def ebur128(ogg):
    err = subprocess.run(["ffmpeg", "-nostats", "-hide_banner", "-i", str(ogg), "-af", "ebur128=peak=true",
                          "-f", "null", "-"], capture_output=True, text=True, env=ffenv()).stderr
    summ = err[err.rfind("Summary:"):]
    i = re.search(r"I:\s+(-?[\d.]+|-inf|nan) LUFS", summ)
    p = re.search(r"Peak:\s+(-?[\d.]+|-inf) dBFS", summ)
    return (float(i.group(1)) if i else float("nan")), (float(p.group(1)) if p else float("nan"))


def loop_report(x, label):
    d = np.abs(np.diff(x, axis=1))
    typical = float(np.percentile(d, 99.9))
    jump = float(np.max(np.abs(x[:, 0] - x[:, -1])))
    k = int(0.05 * SR)
    rms_a = todb(np.sqrt(np.mean(x[:, :k] ** 2)))
    rms_b = todb(np.sqrt(np.mean(x[:, -k:] ** 2)))
    # high-frequency energy right across the wrap point vs. the whole file
    w = int(0.01 * SR)
    seam = np.concatenate([x[:, -w:], x[:, :w]], axis=1)
    hf_seam = np.sqrt(np.mean(hp(seam, 8000, 4)[:, w // 2:] ** 2))
    hf_all = np.sqrt(np.mean(hp(x, 8000, 4) ** 2))
    print(f"    seam[{label}]: |last-first|={jump:.5f} (p99.9 step {typical:.5f}), "
          f"RMS first/last 50ms {rms_a:.1f}/{rms_b:.1f} dBFS, HF at seam {todb(hf_seam / max(hf_all, 1e-12)):+.1f} dB vs avg")
    return jump <= max(typical, 1e-4)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--only", default="", help="comma separated names (tracks and/or sfx)")
    ap.add_argument("--keep-wav", action="store_true")
    ap.add_argument("--q-music", type=float, default=4.0, help="Vorbis quality for loops")
    ap.add_argument("--q-short", type=float, default=4.0, help="Vorbis quality for intros and sfx")
    args = ap.parse_args()
    only = set(filter(None, args.only.split(",")))
    TMPDIR.mkdir(parents=True, exist_ok=True)
    os.environ["TMPDIR"] = str(TMPDIR)
    WORK.mkdir(parents=True, exist_ok=True)
    produced = []
    ok = True

    for name, cfg in TRACKS.items():
        if only and name not in only:
            continue
        state = {}
        print(f"[music] {name}")
        y, levels = render_music(name, cfg, "loop", state)
        print("    buses: " + ", ".join(f"{b} {v:.1f}" for b, v in levels.items()))
        print(f"    float: {y.shape[1] / SR:.3f}s  LUFS {lufs(y):.2f}  peak {todb(np.abs(y).max()):.2f} dBFS")
        ok &= loop_report(y, "float")
        wav = WORK / f"{name}.wav"
        wavfile.write(wav, SR, y.T.astype(np.float32))
        ogg = MUSIC_DIR / f"{name}.ogg"
        encode(wav, ogg, args.q_music)
        dec = decode(ogg)
        if dec.shape[1] != y.shape[1]:
            print(f"    !! decoded length {dec.shape[1]} != {y.shape[1]}")
            ok = False
        ok &= loop_report(dec, "ogg")
        produced.append((ogg, True))
        if cfg["intro_beats"]:
            yi, _ = render_music(name, cfg, "intro", state)
            wav = WORK / f"{name}_intro.wav"
            wavfile.write(wav, SR, yi.T.astype(np.float32))
            ogg = MUSIC_DIR / f"{name}_intro.ogg"
            encode(wav, ogg, args.q_short)
            produced.append((ogg, False))

    for name, fn in SFX.items():
        if only and name not in only:
            continue
        reseed(9000 + sum(map(ord, name)))
        y = finish_sfx(fn())
        assert np.all(np.isfinite(y))
        wav = WORK / f"{name}.wav"
        wavfile.write(wav, SR, y.T.astype(np.float32))
        ogg = SFX_DIR / f"{name}.ogg"
        encode(wav, ogg, args.q_short)
        produced.append((ogg, False))

    print("\n== report ==")
    total = 0
    for ogg, is_loop in produced:
        x = decode(ogg)
        size = ogg.stat().st_size
        total += size
        il, tp = ebur128(ogg)
        peak = todb(np.abs(x).max())
        clip = int(np.sum(np.abs(x) >= 0.999))
        edge = max(np.abs(x[:, 0]).max(), np.abs(x[:, -1]).max())
        extra = "" if is_loop else f"  edge samples {edge:.4f}"
        print(f"  {ogg.relative_to(ROOT)}: {x.shape[1] / SR:7.3f}s {size / 1024:7.1f} KiB  "
              f"I {il:6.1f} LUFS  peak {peak:6.2f} dBFS (ebur128 {tp:6.2f})  clipped {clip}{extra}")
        if clip or peak > -1.0:
            ok = False
    print(f"  total {total / 1024 / 1024:.2f} MiB")
    if not args.keep_wav:
        shutil.rmtree(WORK, ignore_errors=True)
    if not ok:
        print("!! some checks failed")
        sys.exit(1)


if __name__ == "__main__":
    main()
