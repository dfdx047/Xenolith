#!/usr/bin/env python3
# SPDX-License-Identifier: AGPL-3.0-or-later
# Copyright (c) 2026 DFD (dfdx047)
# Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

"""Procedural wallpapers for the Xenolith frontend.

Five original, deterministic scenes (atrium, vitruvian, monolith, duomo,
lattice), each rendered in a landscape and a portrait composition plus a
picker thumbnail.  Everything is generated from code: a small perspective
rasteriser with a z-buffer (planar polygons whose per-pixel depth comes from
an exact ray/plane intersection), analytic ray tracing for curved interiors,
signed-distance line work for the drawing, then fog, bloom, filmic tone
mapping, LANCZOS downscaling from a 2x supersampled frame and a light grain.

Usage:
    python3 tools/wallpapers/render_wallpapers.py              # all scenes
    python3 tools/wallpapers/render_wallpapers.py atrium duomo # some scenes
    python3 tools/wallpapers/render_wallpapers.py --preview 0.5 --png DIR

Only numpy, scipy and Pillow are required.
"""

import argparse
import io
import math
import os
import time

import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage

F32 = np.float32
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT_DIR = os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi")

LAND = (2400, 1080)
PORT = (1080, 2400)
THUMB = (480, 270)
SS = 2  # supersampling factor
MAX_BYTES = 350 * 1024


# ----------------------------------------------------------------------------
# small math helpers
# ----------------------------------------------------------------------------

def v3(x, y, z):
    return np.array([x, y, z], dtype=F32)


def norm(v):
    return v / np.maximum(np.linalg.norm(v, axis=-1, keepdims=True), 1e-12)


def dot(a, b):
    return np.sum(a * b, axis=-1)


def smoothstep(e0, e1, x):
    t = np.clip((x - e0) / (e1 - e0), 0.0, 1.0)
    return t * t * (3.0 - 2.0 * t)


def mix(a, b, t):
    return a + (b - a) * t


def srgb_to_lin(hexstr):
    h = hexstr.lstrip("#")
    c = np.array([int(h[i:i + 2], 16) / 255.0 for i in (0, 2, 4)], dtype=F32)
    return np.where(c <= 0.04045, c / 12.92, ((c + 0.055) / 1.055) ** 2.4).astype(F32)


def reflect(d, n):
    return d - 2.0 * dot(d, n)[..., None] * n


def fresnel(n, d, f0):
    c = np.clip(-dot(n, d), 0.0, 1.0)
    return f0 + (1.0 - f0) * (1.0 - c) ** 5


def hash2(ix, iy, seed=0):
    """Deterministic integer hash -> [0,1) for lattice cells."""
    h = (ix.astype(np.int64) * 374761393 + iy.astype(np.int64) * 668265263
         + seed * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    h = h ^ (h >> 16)
    return (h & 0xFFFFFF).astype(F32) / F32(16777216.0)


def line_cov(x, period, width, fw, offset=0.0):
    """Anti-aliased periodic line coverage with footprint fw (world units).

    Lines thinner than the pixel footprint fade towards their average so far
    grids turn into a calm tone instead of moire."""
    q = (x - offset) / period
    d = np.abs(q - np.floor(q + 0.5)) * period
    fw = np.maximum(fw, 1e-6)
    half = width * 0.5
    cov = np.clip((half + fw * 0.5 - d) / fw, 0.0, 1.0)
    avg = np.clip(width / period, 0.0, 1.0)
    fade = np.clip(fw / (period * 0.6), 0.0, 1.0)
    return mix(cov, avg, fade)


def box_cov(x, lo, hi, fw):
    fw = np.maximum(fw, 1e-6)
    return np.clip((x - lo) / fw + 0.5, 0, 1) * np.clip((hi - x) / fw + 0.5, 0, 1)


def vnoise(x, y, seed=0):
    """Smooth value noise at arbitrary world coordinates, in [0,1)."""
    ix, iy = np.floor(x), np.floor(y)
    fx, fy = x - ix, y - iy
    ux, uy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    a = hash2(ix, iy, seed)
    b = hash2(ix + 1, iy, seed)
    c = hash2(ix, iy + 1, seed)
    d = hash2(ix + 1, iy + 1, seed)
    return (a + (b - a) * ux + (c - a) * uy + (a - b - c + d) * ux * uy).astype(F32)


def fbm(x, y, seed=0, octaves=4, lac=2.03, gain=0.5):
    out = np.zeros(np.shape(x), F32)
    amp, tot, f = 1.0, 0.0, 1.0
    for o in range(octaves):
        out += amp * vnoise(x * f, y * f, seed + o * 17)
        tot += amp
        amp *= gain
        f *= lac
    return out / tot


# ----------------------------------------------------------------------------
# camera + rasteriser
# ----------------------------------------------------------------------------

class Camera:
    """Pinhole camera.  yaw around +y, pitch around the camera's right axis.

    `shift` moves the principal point (a shift lens), which keeps verticals
    vertical while placing the horizon where the composition wants it."""

    def __init__(self, W, H, pos, yaw=0.0, pitch=0.0, hfov=80.0, shift=(0.0, 0.0), roll=0.0):
        self.W, self.H = W, H
        self.pos = np.asarray(pos, F32)
        cy_, sy_ = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
        cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))
        fwd = v3(sy_ * cp, sp, cy_ * cp)
        right = v3(cy_, 0.0, -sy_)
        up = np.cross(fwd, right).astype(F32)
        if roll:
            cr, sr = math.cos(math.radians(roll)), math.sin(math.radians(roll))
            right, up = (right * cr + up * sr).astype(F32), (up * cr - right * sr).astype(F32)
        self.fwd, self.right, self.up = fwd, right, up
        self.f = (W * 0.5) / math.tan(math.radians(hfov) * 0.5)
        self.cx = W * 0.5 + shift[0] * W
        self.cy = H * 0.5 + shift[1] * H
        self.basis = np.stack([right, up, fwd]).astype(F32)

    def rays(self, xs, ys):
        """Unnormalised ray directions with camera-depth component 1."""
        a = ((xs - self.cx) / self.f).astype(F32)
        b = (-(ys - self.cy) / self.f).astype(F32)
        return (self.fwd + a[..., None] * self.right + b[..., None] * self.up).astype(F32)

    def row_rays(self, y0, y1):
        ys, xs = np.mgrid[y0:y1, 0:self.W].astype(F32)
        return self.rays(xs + 0.5, ys + 0.5)

    def to_cam(self, pts):
        return (pts - self.pos) @ self.basis.T

    def project(self, p):
        c = self.to_cam(np.atleast_2d(np.asarray(p, F32)))
        return np.stack([self.cx + self.f * c[:, 0] / c[:, 2],
                         self.cy - self.f * c[:, 1] / c[:, 2]], -1), c[:, 2]


def clip_near(c, near):
    out = []
    n = len(c)
    for i in range(n):
        a, b = c[i], c[(i + 1) % n]
        ina, inb = a[2] >= near, b[2] >= near
        if ina:
            out.append(a)
        if ina != inb:
            t = (near - a[2]) / (b[2] - a[2])
            out.append(a + (b - a) * t)
    return np.array(out, F32) if out else np.zeros((0, 3), F32)


class Raster:
    """Colour buffer + z-buffer (camera depth) + material id buffer."""

    def __init__(self, cam, mirror_y=None):
        self.cam = cam
        H, W = cam.H, cam.W
        self.col = np.zeros((H, W, 3), F32)
        self.z = np.full((H, W), np.inf, F32)
        self.mat = np.zeros((H, W), np.uint8)
        self.mirror_y = mirror_y  # reflect geometry about the plane y = mirror_y
        self.near = 0.05
        self.count = 0

    def _m(self, p):
        if self.mirror_y is None:
            return p
        q = np.array(p, F32, copy=True)
        q[..., 1] = 2 * self.mirror_y - q[..., 1]
        return q

    def poly(self, pts, shade, mat=1, n_out=None):
        """Rasterise a planar convex polygon given in world space.

        shade(P, N, D) -> rgb, with P world positions (k,3), N unit normal
        facing the viewer (k,3) and D unit view rays (k,3)."""
        cam = self.cam
        pts = self._m(np.asarray(pts, F32))
        if n_out is not None:
            no = np.asarray(n_out, F32).copy()
            if self.mirror_y is not None:
                no[1] = -no[1]
            if np.dot(no, pts.mean(0) - cam.pos) > 0:
                return
        c = clip_near(cam.to_cam(pts), self.near)
        if len(c) < 3:
            return
        u = cam.cx + cam.f * c[:, 0] / c[:, 2]
        v = cam.cy - cam.f * c[:, 1] / c[:, 2]
        x0, x1 = max(int(math.floor(u.min())) - 1, 0), min(int(math.ceil(u.max())) + 1, cam.W)
        y0, y1 = max(int(math.floor(v.min())) - 1, 0), min(int(math.ceil(v.max())) + 1, cam.H)
        if x0 >= x1 or y0 >= y1:
            return
        img = Image.new("L", (x1 - x0, y1 - y0), 0)
        ImageDraw.Draw(img).polygon([(float(a - x0 - 0.5), float(b - y0 - 0.5)) for a, b in zip(u, v)], fill=255)
        ys, xs = np.nonzero(np.asarray(img))
        if len(xs) == 0:
            return
        gx, gy = xs + x0, ys + y0
        d = cam.rays(gx.astype(F32) + 0.5, gy.astype(F32) + 0.5)
        # plane through the polygon (Newell normal)
        nrm = np.zeros(3, F32)
        for i in range(len(pts)):
            a, b = pts[i], pts[(i + 1) % len(pts)]
            nrm += v3((a[1] - b[1]) * (a[2] + b[2]), (a[2] - b[2]) * (a[0] + b[0]), (a[0] - b[0]) * (a[1] + b[1]))
        ln = np.linalg.norm(nrm)
        if ln < 1e-9:
            return
        nrm /= ln
        c0 = np.dot(nrm, pts.mean(0) - cam.pos)
        den = d @ nrm
        with np.errstate(divide="ignore", invalid="ignore"):
            t = c0 / den
        ok = np.isfinite(t) & (t > self.near)
        # guard grazing edge pixels from shooting off to infinity
        tmax = c[:, 2].max() * 1.02 + 0.01
        tmin = c[:, 2].min() * 0.98
        t = np.clip(t, tmin, tmax)
        ok &= t < self.z[gy, gx]
        if not ok.any():
            return
        gx, gy, d, t = gx[ok], gy[ok], d[ok], t[ok]
        P = cam.pos + d * t[:, None]
        D = norm(d)
        N = np.broadcast_to(nrm if c0 < 0 else -nrm, P.shape)
        if self.mirror_y is not None:
            P = self._m(P)
            D = D * v3(1, -1, 1)
            N = N * v3(1, -1, 1)
        col = shade(P, N, D)
        self.col[gy, gx] = col
        self.z[gy, gx] = t
        self.mat[gy, gx] = mat
        self.count += 1

    def box(self, lo, hi, shade, mat=1, faces="xXyYzZ"):
        """Axis aligned box, back faces culled."""
        x0, y0, z0 = lo
        x1, y1, z1 = hi
        F = {
            "x": ([(x0, y0, z0), (x0, y1, z0), (x0, y1, z1), (x0, y0, z1)], (-1, 0, 0)),
            "X": ([(x1, y0, z0), (x1, y0, z1), (x1, y1, z1), (x1, y1, z0)], (1, 0, 0)),
            "y": ([(x0, y0, z0), (x0, y0, z1), (x1, y0, z1), (x1, y0, z0)], (0, -1, 0)),
            "Y": ([(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], (0, 1, 0)),
            "z": ([(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)], (0, 0, -1)),
            "Z": ([(x0, y0, z1), (x0, y1, z1), (x1, y1, z1), (x1, y0, z1)], (0, 0, 1)),
        }
        for k in faces:
            p, n = F[k]
            self.poly(p, shade, mat, n_out=n)

    def obox(self, center, axes, half, shade, mat=1):
        """Oriented box: axes = 3 unit vectors, half = half extents."""
        c = np.asarray(center, F32)
        A = [np.asarray(a, F32) * h for a, h in zip(axes, half)]
        for i in range(3):
            j, k = (i + 1) % 3, (i + 2) % 3
            for s in (-1, 1):
                fc = c + s * A[i]
                q = [fc - A[j] - A[k], fc + A[j] - A[k], fc + A[j] + A[k], fc - A[j] + A[k]]
                self.poly(q, shade, mat, n_out=s * np.asarray(axes[i], F32))

    def plane(self, n, p0, shade2d, mat=1, rows=None):
        """Infinite plane, shaded with full 2D arrays so screen-space
        derivatives (np.gradient) are available for filtering."""
        cam = self.cam
        n = np.asarray(n, F32)
        p0 = self._m(np.asarray(p0, F32))
        if self.mirror_y is not None:
            n = n * v3(1, -1, 1)
        y0, y1 = rows if rows else (0, cam.H)
        step = 256
        for r in range(y0, y1, step):
            r1 = min(r + step, y1)
            d = cam.row_rays(r, r1)
            c0 = np.dot(n, p0 - cam.pos)
            with np.errstate(divide="ignore", invalid="ignore"):
                t = c0 / (d @ n)
            ok = np.isfinite(t) & (t > self.near) & (t < self.z[r:r1])
            if not ok.any():
                continue
            tt = np.where(ok, t, 1.0).astype(F32)
            P = cam.pos + d * tt[..., None]
            D = norm(d)
            nn = n if c0 < 0 else -n
            if self.mirror_y is not None:
                P = self._m(P)
                D = D * v3(1, -1, 1)
                nn = nn * v3(1, -1, 1)
            col = shade2d(P, np.broadcast_to(nn, P.shape), D, tt)
            self.col[r:r1][ok] = col[ok]
            self.z[r:r1][ok] = t[ok]
            self.mat[r:r1][ok] = mat


def footprint(a, period=None):
    """Screen-space footprint of a 2D world-coordinate array.  With `period`
    the coordinate is treated as wrapping (angles, cell coordinates), so the
    wrap does not register as a huge derivative."""
    gx = np.diff(a, axis=1, append=a[:, -1:])
    gy = np.diff(a, axis=0, append=a[-1:, :])
    if period is not None:
        gy = (gy + period / 2) % period - period / 2
        gx = (gx + period / 2) % period - period / 2
    gx[:, -1] = gx[:, -2]
    gy[-1, :] = gy[-2, :]
    return np.abs(gx) + np.abs(gy)


# ----------------------------------------------------------------------------
# fog + finishing
# ----------------------------------------------------------------------------

def height_fog_depth(y0, dy, dist, dens, falloff, base_y=0.0):
    """Optical depth of exponential height fog along a ray (analytic)."""
    k = falloff
    a = dens * np.exp(-k * (y0 - base_y))
    kd = k * dy
    with np.errstate(over="ignore", invalid="ignore", divide="ignore"):
        small = np.abs(kd) < 1e-4
        integ = np.where(small, dist * (1 - 0.5 * kd * dist),
                         (1.0 - np.exp(-np.clip(kd * dist, -60, 60))) / np.where(small, 1.0, kd))
    return np.maximum(a * integ, 0.0)


def apply_fog(r, fog_fn, sky_fn, mirror=False):
    """Composite fog over a raster in place.  fog_fn(D, dist, y0) -> (T, inscatter)."""
    cam = r.cam
    for y in range(0, cam.H, 256):
        y1 = min(y + 256, cam.H)
        d = cam.row_rays(y, y1)
        ln = np.linalg.norm(d, axis=-1)
        D = d / ln[..., None]
        z = r.z[y:y1]
        sky = ~np.isfinite(z)
        dist = np.where(sky, 1e6, z * ln).astype(F32)
        Df = D * v3(1, -1, 1) if mirror else D
        T, ins = fog_fn(Df, dist)
        base = r.col[y:y1]
        if sky.any():
            base[sky] = sky_fn(Df[sky])
        r.col[y:y1] = base * T[..., None] + ins


def downsample_mean(a, k):
    H, W = a.shape[:2]
    h, w = H // k, W // k
    a = a[:h * k, :w * k]
    return a.reshape(h, k, w, k, *a.shape[2:]).mean(axis=(1, 3))


def resize_f(a, size, resample=Image.BILINEAR):
    """Resize float image (H,W) or (H,W,C) with PIL per channel."""
    if a.ndim == 2:
        return np.asarray(Image.fromarray(a.astype(F32), "F").resize(size, resample), F32)
    return np.stack([resize_f(a[..., i], size, resample) for i in range(a.shape[2])], -1)


def bloom(img, levels=((4, 0.6), (12, 0.35), (36, 0.25)), threshold=0.6, strength=0.25):
    H, W = img.shape[:2]
    k = 4
    small = downsample_mean(img, k)
    lum = small.max(axis=-1, keepdims=True)
    bright = small * np.clip((lum - threshold) / (lum + 1e-6), 0, None)
    acc = np.zeros_like(small)
    for s, w in levels:
        acc += w * ndimage.gaussian_filter(bright, (s / k * 2, s / k * 2, 0))
    return img + strength * resize_f(acc, (W, H))


def godrays(src, center, length=0.6, samples=48, k=4, decay=0.96):
    """Radial light scattering: smear `src` (H,W,3) outward from `center`
    (pixel coords), computed at 1/k resolution."""
    H, W = src.shape[:2]
    small = downsample_mean(src, k)
    h, w = small.shape[:2]
    cy, cx = center[1] / k, center[0] / k
    ys, xs = np.mgrid[0:h, 0:w].astype(F32)
    acc = np.zeros_like(small)
    wsum = 0.0
    wt = 1.0
    for i in range(samples):
        sc = 1.0 - length * i / samples
        yy = cy + (ys - cy) * sc
        xx = cx + (xs - cx) * sc
        for c in range(3):
            acc[..., c] += wt * ndimage.map_coordinates(small[..., c], [yy, xx], order=1, mode="nearest")
        wsum += wt
        wt *= decay
    return resize_f(acc / wsum, (W, H))


def tonemap(x):
    # Narkowicz ACES fit, then sRGB gamma
    x = np.maximum(x, 0)
    y = (x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14)
    y = np.clip(y, 0, 1)
    return np.where(y <= 0.0031308, 12.92 * y, 1.055 * np.power(y, 1 / 2.4) - 0.055).astype(F32)


def finish(hdr, out_size, exposure=1.0, bloom_kw=None, vignette=0.35, center_soft=0.0,
           center_dim=0.0, grain=1.4, seed=0, portrait=False, sat=1.0):
    """HDR supersampled frame -> 8-bit PIL image at out_size."""
    if bloom_kw is not None:
        hdr = bloom(hdr, **bloom_kw)
    img = tonemap(hdr * exposure)
    if sat != 1.0:
        l = img.mean(-1, keepdims=True)
        img = np.clip(l + (img - l) * sat, 0, 1)
    W, H = out_size
    img = np.clip(resize_f(img, (W, H), Image.LANCZOS), 0, 1)
    ys, xs = np.mgrid[0:H, 0:W].astype(F32)
    u = (xs + 0.5) / W * 2 - 1
    v = (ys + 0.5) / H * 2 - 1
    ar = W / H
    if vignette:
        rr = (u * min(ar, 1.0) / max(min(ar, 1.0), 1e-3)) ** 2 * 0.55 + v ** 2 * 0.55 if ar > 1 else u ** 2 * 0.55 + v ** 2 * 0.55
        img *= (1 - vignette * smoothstep(0.15, 1.25, rr))[..., None]
    # central band where the UI sits: soften contrast and dim a touch
    band = (1 - smoothstep(0.25, 0.85, np.abs(v))) if not portrait else (1 - smoothstep(0.3, 0.9, np.abs(v)))
    band *= (1 - smoothstep(0.55, 1.0, np.abs(u))) * 0.5 + 0.5
    if center_soft:
        blur = ndimage.gaussian_filter(img, (H * 0.01, H * 0.01, 0))
        img = mix(img, blur, (center_soft * band)[..., None])
    if center_dim:
        img *= (1 - center_dim * band)[..., None]
    # Film grain.  Slightly soft (sigma ~0.85 px) so that it survives lossy
    # WebP: per-pixel white noise is quantised away by the encoder and the
    # dark gradients band again, while this grain keeps them smooth.
    rng = np.random.default_rng(seed)
    g = ndimage.gaussian_filter(rng.normal(0, 1, (H, W)).astype(F32), 0.85)
    g /= g.std()
    gc = ndimage.gaussian_filter(rng.normal(0, 1, (H, W, 3)).astype(F32), (0.85, 0.85, 0))
    gc *= 0.25 / gc.std()
    lum = img.mean(-1, keepdims=True)
    amp = grain * 1.6 / 255.0 * (0.7 + 0.3 * smoothstep(0.0, 0.25, lum))
    img = img + (g[..., None] + gc) * amp
    out = np.clip(np.round(img * 255.0), 0, 255).astype(np.uint8)
    return Image.fromarray(out, "RGB")


# ----------------------------------------------------------------------------
# 1. atrium
# ----------------------------------------------------------------------------

def scene_atrium(W, H, portrait):
    G_CORE = srgb_to_lin("#eafff0")
    G_MID = srgb_to_lin("#9be37f")
    G_EDGE = srgb_to_lin("#4cc24a")
    BASE = v3(0.0065, 0.0085, 0.0100)
    if portrait:
        cam = Camera(W, H, (0, 2.6, 0), hfov=62, shift=(0, 0.02))
    else:
        cam = Camera(W, H, (0, 2.2, 0), hfov=86, shift=(0, 0.035))
    LDIR = norm(v3(0, 0.024, 1))
    KEY = norm(v3(-0.35, 0.55, -0.75))      # dim cool light from an unseen clerestory behind
    KEY_C = v3(0.085, 0.095, 0.105)

    def glow(D, scale=1.0):
        c = np.clip(dot(D, LDIR), -1, 1)
        th = np.arccos(c)
        g = (G_CORE * (0.9 * np.exp(-(th / 0.018) ** 2))[..., None]
             + G_MID * (0.16 * np.exp(-(th / 0.07) ** 2))[..., None]
             + G_EDGE * (0.030 * np.exp(-(th / 0.20) ** 2))[..., None]
             + v3(0.010, 0.014, 0.016) * np.exp(-(th / 0.6) ** 2)[..., None])
        return BASE + g * scale

    def sky(D):
        th = np.arccos(np.clip(dot(D, LDIR), -1, 1))
        field = (G_CORE * 1.6 * np.exp(-(th / 0.035) ** 2)[..., None]
                 + G_MID * 0.6 * np.exp(-(th / 0.10) ** 2)[..., None])
        return glow(D, 0.8) + field

    def fog(D, dist):
        tau = height_fog_depth(cam.pos[1], D[..., 1], dist, 0.011, 0.08)
        T = np.exp(-tau).astype(F32)
        return T, glow(D, 0.75) * (1 - T)[..., None]

    X = 5.6        # column axis
    TH = 0.9       # arcade wall thickness
    XI = X - TH / 2
    XO = X + TH / 2
    S = 5.0        # bay length
    Z0 = 6.0
    NB = 30
    YS = 7.6       # arch springing
    YT = 12.4      # top of arcade wall
    YV = 14.2      # vault springing
    RV = XI        # vault radius
    XA = 12.0      # aisle wall
    YA = 10.6      # aisle ceiling
    ZEND = Z0 + NB * S

    stone = srgb_to_lin("#77736a") * 0.6
    stone_dark = srgb_to_lin("#45443f") * 0.55

    def light(P, N, D, alb, gloss=0.35, f0=0.03):
        # green-white fill bleeding in from the far end of the hall
        near_end = np.exp(-(ZEND - P[..., 2]) / 120.0)[..., None]
        L = norm(v3(0, 5, ZEND + 30) - P)
        ndl = np.clip(dot(N, L), 0, 1)[..., None]
        fill = (G_MID * 0.10 + 0.05) * near_end * (0.25 + 0.75 * ndl)
        key = KEY_C * np.clip(dot(N, KEY), 0, 1)[..., None]
        hemi = (0.55 + 0.45 * N[..., 1:2]) * v3(0.010, 0.012, 0.014) + 0.004
        spec = glow(reflect(D, N)) * (fresnel(N, D, f0) * gloss)[..., None]
        return alb * (fill + hemi + key) + spec

    def col_shader(cx, cz, alb=stone, fl=False):
        def sh(P, N, D):
            n = P.copy()
            n[..., 0] -= cx
            n[..., 2] -= cz
            n[..., 1] = 0
            n = norm(n)
            a = np.arctan2(n[..., 2], n[..., 0])
            if fl:  # fluting: 24 shallow channels perturb the normal
                ph = np.sin(a * 24)
                t = np.stack([-n[..., 2], np.zeros_like(a), n[..., 0]], -1)
                n = norm(n + t * (0.30 * ph)[..., None])
            ao = (0.55 + 0.45 * smoothstep(0.5, 2.5, P[..., 1]))[..., None]
            return light(P, n, D, alb, gloss=0.6) * ao
        return sh

    def flat(alb, gloss=0.35):
        return lambda P, N, D: light(P, N, D, alb, gloss)

    def floor_shader(P, N, D, t):
        x, z = P[..., 0], P[..., 2]
        fx, fz = footprint(x), footprint(z)
        fxz = np.maximum(fx, fz)
        light_m = srgb_to_lin("#9c978b") * 0.55
        dark_m = srgb_to_lin("#30302d") * 0.55
        q = 2.5
        ix, iz = np.floor(x / q), np.floor((z - Z0) / q)
        chk = ((ix + iz) % 2).astype(F32)
        chk = mix(chk, 0.5, np.clip(fxz / q * 1.5, 0, 1))
        alb = mix(dark_m, light_m, (0.15 + 0.45 * chk)[..., None])
        wv = fbm(x * 0.45, z * 0.45, 3, octaves=5)
        vein = np.abs(np.sin((x * 0.7 + z * 0.35 + wv * 6.0) * 2.0))
        vein = 1 - smoothstep(0.0, 0.10 + fxz * 2, vein)
        vein *= np.clip(1 - fxz * 4, 0, 1)
        alb = alb * (0.85 + 0.3 * wv)[..., None] + light_m * (0.18 * vein)[..., None]
        inlay = np.maximum(line_cov(z, S, 0.10, fz, Z0), line_cov(x, 2.5, 0.08, fx) * (np.abs(x) < X + 0.1))
        band = box_cov(np.abs(x), X - 1.2, X + 1.2, fx)
        alb = mix(alb, dark_m * 0.6, band[..., None] * 0.85)
        cz = (np.floor((z - Z0) / S) + 0.5) * S + Z0
        r = np.sqrt(x ** 2 + (z - cz) ** 2)
        ring = (line_cov(r, 1e9, 0.07, fxz, 1.85) + line_cov(r, 1e9, 0.05, fxz, 1.55)) * (np.abs(x) < 2.5)
        alb = mix(alb, light_m * 1.2, np.clip(inlay + ring, 0, 1)[..., None] * 0.8)
        # contact shadow around column bases and along the aisle walls
        zc = np.round((z - Z0) / S) * S + Z0
        dc = np.sqrt((np.abs(x) - X) ** 2 + (z - zc) ** 2)
        ao = (0.35 + 0.65 * smoothstep(0.7, 2.2, dc)) * (0.5 + 0.5 * smoothstep(0, 3.5, XA - np.abs(x)))
        c = light(P, N, D, alb, gloss=0.0) * ao[..., None]
        # beyond the portal the ground dissolves into the light
        out = smoothstep(ZEND - 1, ZEND + 6, z)[..., None]
        return mix(c, sky(D), out)

    def vault_shader(P, N, D):
        x, y, z = P[..., 0], P[..., 1] - YV, P[..., 2]
        n = norm(np.stack([-x, -y, np.zeros_like(x)], -1))
        a = np.arctan2(y, x)  # 0..pi
        u = a * RV
        cw = math.pi * RV / 9.0
        cu = (u / cw) - np.floor(u / cw) - 0.5
        cv = ((z - Z0) / (S / 2)) - np.floor((z - Z0) / (S / 2)) - 0.5
        e = np.maximum(np.abs(cu), np.abs(cv))
        bevel = smoothstep(0.28, 0.32, e) * (1 - smoothstep(0.40, 0.43, e))
        panel = 1 - smoothstep(0.28, 0.31, e)
        tang_u = np.stack([np.sin(a), -np.cos(a), np.zeros_like(a)], -1)
        tang_v = v3(0, 0, 1)
        sgnu = np.sign(cu) * (np.abs(cu) >= np.abs(cv))
        sgnv = np.sign(cv) * (np.abs(cv) > np.abs(cu))
        nb = norm(n + (tang_u * sgnu[..., None] + tang_v * sgnv[..., None]) * (1.2 * bevel)[..., None])
        alb = mix(stone, stone_dark * 0.5, panel[..., None] * 0.75)
        c = light(P, nb, D, alb, gloss=0.25)
        ro = np.sqrt(cu ** 2 + cv ** 2)
        c += (G_MID * 0.03 + 0.012) * (1 - smoothstep(0.05, 0.085, ro))[..., None] * \
            (0.15 + np.exp(-(ZEND - z) / 140))[..., None]
        return c

    def build(r):
        r.plane((0, 1, 0), (0, 0, 0), floor_shader, mat=2)
        for side in (-1, 1):
            # columns, bases, capitals
            for k in range(NB + 1):
                cz = Z0 + k * S
                cx = side * X
                seg = 28
                for i in range(seg):
                    a0, a1 = 2 * math.pi * i / seg, 2 * math.pi * (i + 1) / seg
                    am = (a0 + a1) / 2
                    rr = 0.52
                    p = [(cx + rr * math.cos(a0), 0.55, cz + rr * math.sin(a0)),
                         (cx + rr * math.cos(a1), 0.55, cz + rr * math.sin(a1)),
                         (cx + rr * math.cos(a1), YS - 0.75, cz + rr * math.sin(a1)),
                         (cx + rr * math.cos(a0), YS - 0.75, cz + rr * math.sin(a0))]
                    r.poly(p, col_shader(cx, cz, fl=True), n_out=(math.cos(am), 0, math.sin(am)))
                sh = flat(stone, 0.4)
                r.box((cx - 0.78, 0, cz - 0.78), (cx + 0.78, 0.38, cz + 0.78), sh)
                r.box((cx - 0.66, 0.38, cz - 0.66), (cx + 0.66, 0.55, cz + 0.66), sh)
                r.box((cx - 0.62, YS - 0.75, cz - 0.62), (cx + 0.62, YS - 0.45, cz + 0.62), sh)
                r.box((cx - 0.85, YS - 0.45, cz - 0.85), (cx + 0.85, YS, cz + 0.85), sh)
            # arcade wall: piers above capitals, spandrels and arch soffits
            xi, xo = side * XI, side * XO
            sh = flat(stone, 0.3)
            nf = (-side, 0, 0)
            ra = (S - 1.5) / 2
            seg = 16
            for k in range(NB):
                za = Z0 + k * S
                zc = za + S / 2
                r.poly([(xi, YS, za - 0.75), (xi, YS, za + 0.75), (xi, YT, za + 0.75), (xi, YT, za - 0.75)], sh, n_out=nf)
                for j in range(seg):
                    t0, t1 = math.pi * (1 - j / seg), math.pi * (1 - (j + 1) / seg)
                    z0_, z1_ = zc + ra * math.cos(t0), zc + ra * math.cos(t1)
                    y0_, y1_ = YS + ra * math.sin(t0), YS + ra * math.sin(t1)
                    r.poly([(xi, y0_, z0_), (xi, y1_, z1_), (xi, YT, z1_), (xi, YT, z0_)], sh, n_out=nf)
                    tm = (t0 + t1) / 2
                    r.poly([(xi, y0_, z0_), (xo, y0_, z0_), (xo, y1_, z1_), (xi, y1_, z1_)], sh,
                           n_out=(0, -math.sin(tm), -math.cos(tm)))
            # aisle ceiling + outer wall with tall windows
            r.poly([(xo, YA, Z0 - 6), (side * XA, YA, Z0 - 6), (side * XA, YA, ZEND), (xo, YA, ZEND)],
                   flat(stone_dark, 0.1), n_out=(0, -1, 0))
            wall_alb = stone_dark

            def aisle_wall(P, N, D, side=side):
                z, y = P[..., 2], P[..., 1]
                cz = (z - Z0) / S - np.floor((z - Z0) / S) - 0.5
                win = (np.abs(cz) < 0.16) & (y > 2.2) & (y < 8.2 + 1.0 * np.sqrt(np.clip(1 - (cz / 0.16) ** 2, 0, 1)))
                c = light(P, N, D, wall_alb, 0.1)
                wl = (v3(0.020, 0.032, 0.034) + G_MID * 0.006) * (0.35 + 0.65 * smoothstep(2.2, 9.0, y))[..., None] \
                    * (0.5 + 0.5 * np.exp(-(ZEND - z) / 150))[..., None]
                return np.where(win[..., None], wl, c)
            r.poly([(side * XA, 0, Z0 - 6), (side * XA, 0, ZEND), (side * XA, YA, ZEND), (side * XA, YA, Z0 - 6)],
                   aisle_wall, n_out=(-side, 0, 0))
            # cornice and attic
            r.poly([(xi, YT, Z0 - 6), (xi, YT, ZEND), (xi - side * 0.55, YT + 0.25, ZEND), (xi - side * 0.55, YT + 0.25, Z0 - 6)],
                   flat(stone, 0.5), n_out=(-side, -1, 0))
            r.poly([(xi - side * 0.55, YT + 0.25, Z0 - 6), (xi - side * 0.55, YT + 0.25, ZEND),
                    (xi - side * 0.55, YT + 0.75, ZEND), (xi - side * 0.55, YT + 0.75, Z0 - 6)],
                   flat(stone, 0.5), n_out=(-side, 0, 0))
            r.poly([(xi - side * 0.55, YT + 0.75, Z0 - 6), (xi - side * 0.55, YT + 0.75, ZEND),
                    (xi, YT + 0.95, ZEND), (xi, YT + 0.95, Z0 - 6)],
                   flat(stone, 0.5), n_out=(-side, 1, 0))
            r.poly([(xi, YT + 0.95, Z0 - 6), (xi, YT + 0.95, ZEND), (xi, YV, ZEND), (xi, YV, Z0 - 6)],
                   flat(stone_dark, 0.2), n_out=(-side, 0, 0))
        # barrel vault
        seg = 72
        for i in range(seg):
            a0, a1 = math.pi * i / seg, math.pi * (i + 1) / seg
            am = (a0 + a1) / 2
            p = [(RV * math.cos(a0), YV + RV * math.sin(a0), Z0 - 6), (RV * math.cos(a1), YV + RV * math.sin(a1), Z0 - 6),
                 (RV * math.cos(a1), YV + RV * math.sin(a1), ZEND), (RV * math.cos(a0), YV + RV * math.sin(a0), ZEND)]
            r.poly(p, vault_shader, n_out=(math.cos(am), math.sin(am), 0))
        # transverse ribs every two bays
        ri = RV - 0.5
        for k in range(0, NB + 1, 2):
            zr = Z0 + k * S
            sh = flat(stone, 0.45)
            for i in range(48):
                a0, a1 = math.pi * i / 48, math.pi * (i + 1) / 48
                am = (a0 + a1) / 2
                c0, s0, c1, s1 = math.cos(a0), math.sin(a0), math.cos(a1), math.sin(a1)
                r.poly([(ri * c0, YV + ri * s0, zr - 0.45), (RV * c0, YV + RV * s0, zr - 0.45),
                        (RV * c1, YV + RV * s1, zr - 0.45), (ri * c1, YV + ri * s1, zr - 0.45)], sh, n_out=(0, 0, -1))
                r.poly([(ri * c0, YV + ri * s0, zr - 0.45), (ri * c1, YV + ri * s1, zr - 0.45),
                        (ri * c1, YV + ri * s1, zr + 0.45), (ri * c0, YV + ri * s0, zr + 0.45)], sh,
                       n_out=(-math.cos(am), -math.sin(am), 0))
            # pilaster under each rib on the attic/cornice zone
            for side in (-1, 1):
                xi = side * XI
                r.box((min(xi, xi - side * 0.5), YT, zr - 0.45), (max(xi, xi - side * 0.5), YV, zr + 0.45), sh)
    def portal(r):
        zf = ZEND
        sh = flat(stone, 0.3)
        pw, py = 3.6, 8.0  # half width, springing height of the opening
        n = (0, 0, -1)
        r.poly([(-XA, 0, zf), (-pw, 0, zf), (-pw, py, zf), (-XA, py, zf)], sh, n_out=n)
        r.poly([(pw, 0, zf), (XA, 0, zf), (XA, py, zf), (pw, py, zf)], sh, n_out=n)
        seg = 24
        top = 30.0
        for j in range(seg):
            t0, t1 = math.pi * (1 - j / seg), math.pi * (1 - (j + 1) / seg)
            x0_, x1_ = pw * math.cos(t0), pw * math.cos(t1)
            y0_, y1_ = py + pw * math.sin(t0), py + pw * math.sin(t1)
            r.poly([(x0_, y0_, zf), (x1_, y1_, zf), (x1_, top, zf), (x0_, top, zf)], sh, n_out=n)
        r.poly([(-XA, py, zf), (-pw, py, zf), (-pw, top, zf), (-XA, top, zf)], sh, n_out=n)
        r.poly([(pw, py, zf), (XA, py, zf), (XA, top, zf), (pw, top, zf)], sh, n_out=n)

    _build = build

    def build(r):
        _build(r)
        portal(r)

    main = Raster(cam)
    build(main)
    mir = Raster(cam, mirror_y=0.0)
    build_m = build

    def build_mirror(r):
        # same scene minus the floor
        orig = r.plane
        r.plane = lambda *a, **k: None
        build_m(r)
        r.plane = orig
    build_mirror(mir)
    apply_fog(main, fog, sky)
    apply_fog(mir, fog, sky, mirror=True)
    # glossy floor: streaky blurred reflection, fresnel weighted
    refl = ndimage.gaussian_filter(mir.col, (H * 0.010, H * 0.0025, 0))
    ys, xs = np.mgrid[0:H, 0:W]
    d = cam.rays(xs + 0.5, ys + 0.5)
    D = norm(d)
    fr = fresnel(np.broadcast_to(v3(0, 1, 0), D.shape), D, 0.06)
    w = (main.mat == 2) * np.clip(fr * 0.85, 0, 1)
    out = main.col + refl * w[..., None]
    del refl, mir, d, D
    # light scattering from the far opening: only the open, distant haze emits
    far = (~np.isfinite(main.z)) | (main.z > 120)
    src = np.where(far[..., None], np.maximum(out - 0.02, 0), 0)
    vp, _ = cam.project(cam.pos + LDIR * 1000)
    out += godrays(src, vp[0], length=0.7, samples=40) * 0.6
    return out, dict(exposure=1.3, bloom_kw=dict(threshold=0.7, strength=0.16), vignette=0.40,
                     center_soft=0.20, center_dim=0.05, grain=1.3)

# ----------------------------------------------------------------------------
# 2. vitruvian -- glowing construction drawing
# ----------------------------------------------------------------------------

PHI = (1 + 5 ** 0.5) / 2


class Ink:
    """Anti-aliased line work in drawing units (1 unit = frame height,
    y pointing down).  Widths are in output pixels."""

    def __init__(self, W, H, layers=("ivory", "cyan", "green")):
        self.W, self.H = W, H
        self.u = H  # pixels per unit
        self.L = {k: np.zeros((H, W), F32) for k in layers}
        self.mod = None  # optional intensity modulation (H,W)

    def _bbox(self, x0, y0, x1, y1, pad):
        X0 = max(int(math.floor(x0 * self.u - pad)), 0)
        X1 = min(int(math.ceil(x1 * self.u + pad)) + 1, self.W)
        Y0 = max(int(math.floor(y0 * self.u - pad)), 0)
        Y1 = min(int(math.ceil(y1 * self.u + pad)) + 1, self.H)
        if X0 >= X1 or Y0 >= Y1:
            return None
        ys, xs = np.mgrid[Y0:Y1, X0:X1].astype(F32)
        return (slice(Y0, Y1), slice(X0, X1)), (xs + 0.5) / self.u, (ys + 0.5) / self.u

    def _put(self, sl, d, s, w, a, layer, dash):
        wp = w * SS
        dp = d * self.u
        cov = np.clip(wp * 0.5 - dp + 0.5, 0, 1)
        if dash is not None:
            on, off = dash
            ph = np.mod(s, on + off)
            cov = cov * np.clip((on - ph) * self.u / SS + 0.5, 0, 1)
        if self.mod is not None:
            cov = cov * self.mod[sl]
        tgt = self.L[layer][sl]
        np.maximum(tgt, cov * a, out=tgt)

    def seg(self, p, q, w=1.0, a=1.0, layer="ivory", dash=None, fade=None):
        (x0, y0), (x1, y1) = p, q
        pad = w * SS + 2
        r = self._bbox(min(x0, x1), min(y0, y1), max(x0, x1), max(y0, y1), pad)
        if r is None:
            return
        sl, X, Y = r
        dx, dy = x1 - x0, y1 - y0
        ll = max(dx * dx + dy * dy, 1e-12)
        t = np.clip(((X - x0) * dx + (Y - y0) * dy) / ll, 0, 1)
        d = np.hypot(X - x0 - t * dx, Y - y0 - t * dy)
        aa = a if fade is None else a * mix(fade[0], fade[1], t)
        self._put(sl, d, t * math.sqrt(ll), w, aa, layer, dash)

    def arc(self, c, r, a0=0.0, a1=2 * math.pi, w=1.0, a=1.0, layer="ivory", dash=None):
        cx, cy = c
        pad = w * SS + 2
        bb = self._bbox(cx - r, cy - r, cx + r, cy + r, pad)
        if bb is None:
            return
        sl, X, Y = bb
        ang = np.mod(np.arctan2(Y - cy, X - cx) - a0, 2 * math.pi)
        span = a1 - a0
        rr = np.hypot(X - cx, Y - cy)
        d = np.abs(rr - r)
        if span < 2 * math.pi - 1e-6:
            e0 = (cx + r * math.cos(a0), cy + r * math.sin(a0))
            e1 = (cx + r * math.cos(a1), cy + r * math.sin(a1))
            de = np.minimum(np.hypot(X - e0[0], Y - e0[1]), np.hypot(X - e1[0], Y - e1[1]))
            d = np.where(ang <= span, d, de)
        self._put(sl, d, ang * r, w, a, layer, dash)

    def dot(self, c, rad=2.0, a=1.0, layer="ivory"):
        cx, cy = c
        rp = rad * SS / self.u
        bb = self._bbox(cx - rp, cy - rp, cx + rp, cy + rp, 3)
        if bb is None:
            return
        sl, X, Y = bb
        d = np.maximum(np.hypot(X - cx, Y - cy) - rp, 0)
        self._put(sl, d, d, 0.0, a, layer, None)

    def ring_dot(self, c, rad=4.0, a=1.0, layer="ivory"):
        self.arc(c, rad * SS / self.u, w=0.9, a=a, layer=layer)
        self.dot(c, rad * 0.35, a, layer)

    def ticks(self, p, q, step, small, big_every=5, big=None, w=0.8, a=0.6, layer="cyan", side=1):
        (x0, y0), (x1, y1) = p, q
        L = math.hypot(x1 - x0, y1 - y0)
        ux, uy = (x1 - x0) / L, (y1 - y0) / L
        nx, ny = -uy * side, ux * side
        big = big or small * 2.2
        n = int(L / step + 1e-6)
        for i in range(n + 1):
            t = i * step
            ln = big if i % big_every == 0 else small
            bx, by = x0 + ux * t, y0 + uy * t
            self.seg((bx, by), (bx + nx * ln, by + ny * ln), w, a, layer)

    def golden(self, x, y, w, h, n=10, wa=1.4, aa=1.0, wb=0.8, ab=0.35, start=None):
        """Golden rectangle subdivision with its quarter-arc spiral."""
        d = start if start is not None else (0 if w >= h else 1)
        pts = []
        for i in range(n):
            if d == 0:
                sq = (x, y, h, h); c = (x + h, y + h); a0 = math.pi; r = h
                x, w = x + h, w - h
            elif d == 1:
                sq = (x, y, w, w); c = (x, y + w); a0 = 1.5 * math.pi; r = w
                y, h = y + w, h - w
            elif d == 2:
                sq = (x + w - h, y, h, h); c = (x + w - h, y); a0 = 0.0; r = h
                w = w - h
            else:
                sq = (x, y + h - w, w, w); c = (x + w, y + h - w); a0 = 0.5 * math.pi; r = w
                h = h - w
            fade = 1.0 - 0.06 * i
            self.arc(c, r, a0, a0 + 0.5 * math.pi, wa, aa * fade, "ivory")
            sx, sy, sw, sh = sq
            if i > 0:
                # the dividing line of each square
                if d == 0:
                    self.seg((sx + sw, sy), (sx + sw, sy + sh), wb, ab, "cyan")
                elif d == 1:
                    self.seg((sx, sy + sh), (sx + sw, sy + sh), wb, ab, "cyan")
                elif d == 2:
                    self.seg((sx, sy), (sx, sy + sh), wb, ab, "cyan")
                else:
                    self.seg((sx, sy), (sx + sw, sy), wb, ab, "cyan")
            else:
                if d in (0, 2):
                    xx = sx + sw if d == 0 else sx
                    self.seg((xx, sy), (xx, sy + sh), wb, ab, "cyan")
                else:
                    yy = sy + sh if d == 1 else sy
                    self.seg((sx, yy), (sx + sw, yy), wb, ab, "cyan")
            self.arc(c, r, a0 + 0.5 * math.pi, a0 + 2 * math.pi, wb * 0.8, ab * 0.35 * fade, "cyan",
                     dash=(0.004, 0.006)) if i < 3 else None
            pts.append(c)
            d = (d + 1) % 4
        return pts


def scene_vitruvian(W, H, portrait):
    ink = Ink(W, H)
    A = W / H  # width in units
    ys, xs = np.mgrid[0:H, 0:W].astype(F32)
    X, Y = (xs + 0.5) / H, (ys + 0.5) / H
    # ink density varies slowly like pigment on paper
    ink.mod = (0.72 + 0.45 * fbm(X * 4.0, Y * 4.0, 11, octaves=3)).astype(F32)
    if portrait:
        band = 1 - smoothstep(0.10, 0.24, np.abs(Y - 0.50))
    else:
        band = (1 - smoothstep(0.16, 0.36, np.abs(Y - 0.52))) * (1 - smoothstep(0.55, 0.95, np.abs(X - A / 2)))
    ink.mod *= (1 - 0.62 * band).astype(F32)

    if not portrait:
        # golden rectangle + spiral, right
        gh = 0.70
        gw = gh * PHI
        gx, gy = A - gw - 0.13, 0.15
        ink.seg((gx, gy), (gx + gw, gy), 1.0, 0.45, "cyan")
        ink.seg((gx, gy + gh), (gx + gw, gy + gh), 1.0, 0.45, "cyan")
        ink.seg((gx, gy), (gx, gy + gh), 1.0, 0.45, "cyan")
        ink.seg((gx + gw, gy), (gx + gw, gy + gh), 1.0, 0.45, "cyan")
        ink.golden(gx, gy, gw, gh, n=11)
        ink.seg((gx, gy + gh), (gx + gw, gy), 0.7, 0.22, "cyan", dash=(0.010, 0.008))
        ink.seg((gx + gh, gy), (gx + gw, gy + gh), 0.7, 0.22, "cyan", dash=(0.010, 0.008))
        eye = (gx + gw * 0.7236, gy + gh * 0.7236)  # approx. pole of the spiral
        # vitruvian square + circle, left
        sq = 0.56
        sx, sy = 0.24, 0.29
        cxv = sx + sq / 2
        R = sq * 0.607
        ccy = sy + sq - R
        vit = dict(sx=sx, sy=sy, sq=sq, R=R, c=(cxv, ccy))
        rul_y0, rul_y1 = 0.045, 0.955
    else:
        gw = 0.78 * A
        gh = gw * PHI
        gx, gy = (A - gw) / 2, 1.0 - gh - 0.055
        ink.seg((gx, gy), (gx + gw, gy), 1.0, 0.45, "cyan")
        ink.seg((gx, gy + gh), (gx + gw, gy + gh), 1.0, 0.45, "cyan")
        ink.seg((gx, gy), (gx, gy + gh), 1.0, 0.45, "cyan")
        ink.seg((gx + gw, gy), (gx + gw, gy + gh), 1.0, 0.45, "cyan")
        ink.golden(gx, gy, gw, gh, n=11, start=3)
        ink.seg((gx, gy), (gx + gw, gy + gh), 0.7, 0.22, "cyan", dash=(0.010, 0.008))
        ink.seg((gx + gw, gy + gh - gw), (gx, gy + gh), 0.7, 0.22, "cyan", dash=(0.010, 0.008))
        eye = None
        sq = 0.50 * A
        sx, sy = (A - sq) / 2, 0.105
        cxv = sx + sq / 2
        R = sq * 0.607
        ccy = sy + sq - R
        vit = dict(sx=sx, sy=sy, sq=sq, R=R, c=(cxv, ccy))
        rul_y0, rul_y1 = 0.028, 0.975

    # --- vitruvian construction
    sx, sy, sq, R, (cxv, ccy) = vit["sx"], vit["sy"], vit["sq"], vit["R"], vit["c"]
    ink.seg((sx, sy), (sx + sq, sy), 1.3, 0.85)
    ink.seg((sx, sy + sq), (sx + sq, sy + sq), 1.3, 0.85)
    ink.seg((sx, sy), (sx, sy + sq), 1.3, 0.85)
    ink.seg((sx + sq, sy), (sx + sq, sy + sq), 1.3, 0.85)
    ink.arc((cxv, ccy), R, w=1.4, a=1.0)
    ink.arc((cxv, sy + sq / 2), sq / 2, w=0.9, a=0.45, layer="cyan")
    ink.seg((sx, sy), (sx + sq, sy + sq), 0.7, 0.30, "cyan")
    ink.seg((sx + sq, sy), (sx, sy + sq), 0.7, 0.30, "cyan")
    ink.seg((cxv, sy - 0.05), (cxv, sy + sq + 0.05), 0.7, 0.35, "cyan", dash=(0.012, 0.007))
    ink.seg((sx - 0.05, sy + sq / 2), (sx + sq + 0.05, sy + sq / 2), 0.7, 0.35, "cyan", dash=(0.012, 0.007))
    ink.seg((sx - 0.04, ccy), (sx + sq + 0.04, ccy), 0.6, 0.25, "cyan")
    # rotated square inscribed in the circle
    for k in range(4):
        a0, a1 = math.pi / 4 + k * math.pi / 2, math.pi / 4 + (k + 1) * math.pi / 2
        ink.seg((cxv + R * math.cos(a0), ccy + R * math.sin(a0)), (cxv + R * math.cos(a1), ccy + R * math.sin(a1)),
                0.8, 0.35, "cyan")
    # protractor ticks around the circle
    for k in range(72):
        a = 2 * math.pi * k / 72
        l0 = R + 0.006
        l1 = R + (0.026 if k % 6 == 0 else 0.013)
        ink.seg((cxv + l0 * math.cos(a), ccy + l0 * math.sin(a)), (cxv + l1 * math.cos(a), ccy + l1 * math.sin(a)),
                0.8, 0.5 if k % 6 == 0 else 0.3, "ivory")
    ink.arc((cxv, ccy), R + 0.040, w=0.7, a=0.22, layer="cyan", dash=(0.006, 0.006))
    # compass arcs: vesica construction on the square's base
    ink.arc((sx, sy + sq), sq, -math.pi * 0.5 + 0.05, -0.02, 0.8, 0.28, "cyan")
    ink.arc((sx + sq, sy + sq), sq, math.pi + 0.02, 1.5 * math.pi - 0.05, 0.8, 0.28, "cyan")
    for pnt in [(cxv, ccy), (cxv, sy + sq / 2), (sx, sy), (sx + sq, sy), (sx, sy + sq), (sx + sq, sy + sq),
                (cxv, ccy - R), (cxv, sy + sq)]:
        ink.ring_dot(pnt, 3.2, 0.9)
    ink.ring_dot((cxv, ccy), 6.0, 0.9, "green")

    # --- measured rulers along the margins
    ink.seg((0.06, rul_y0), (A - 0.06, rul_y0), 0.9, 0.42, "cyan")
    ink.ticks((0.06, rul_y0), (A - 0.06, rul_y0), 0.0125, 0.008, 8, 0.02, a=0.38, side=-1)
    ink.seg((0.06, rul_y1), (A - 0.06, rul_y1), 0.9, 0.42, "cyan")
    ink.ticks((0.06, rul_y1), (A - 0.06, rul_y1), 0.0125, 0.008, 8, 0.02, a=0.38, side=1)
    if not portrait:
        ink.seg((0.06, rul_y0), (0.06, rul_y1), 0.9, 0.35, "cyan")
        ink.ticks((0.06, rul_y0), (0.06, rul_y1), 0.0125, 0.008, 8, 0.02, a=0.32, side=-1)
        # golden section divisions of the full sheet
        for gxs in (A / PHI, A - A / PHI):
            ink.seg((gxs, rul_y0 - 0.02), (gxs, rul_y1 + 0.02), 0.7, 0.16, "cyan", dash=(0.004, 0.010))
        # spiral pole
        ink.ring_dot(eye, 5.0, 0.8, "green")
        ink.arc(eye, 0.03, w=0.7, a=0.4, layer="cyan")
        ink.seg((eye[0] - 0.05, eye[1]), (eye[0] + 0.05, eye[1]), 0.6, 0.35, "cyan")
        ink.seg((eye[0], eye[1] - 0.05), (eye[0], eye[1] + 0.05), 0.6, 0.35, "cyan")
    else:
        for gys in (1 / PHI, 1 - 1 / PHI):
            ink.seg((0.03, gys), (A - 0.03, gys), 0.7, 0.16, "cyan", dash=(0.004, 0.010))

    # --- dimension lines with end ticks
    def dim(p, q, off, a=0.35):
        (x0, y0), (x1, y1) = p, q
        L = math.hypot(x1 - x0, y1 - y0)
        nx, ny = -(y1 - y0) / L * off, (x1 - x0) / L * off
        ink.seg((x0 + nx, y0 + ny), (x1 + nx, y1 + ny), 0.7, a, "cyan")
        for (bx, by) in ((x0, y0), (x1, y1)):
            ink.seg((bx + nx * 0.4, by + ny * 0.4), (bx + nx * 1.4, by + ny * 1.4), 0.7, a, "cyan")
            ink.dot((bx + nx, by + ny), 1.6, a * 1.6, "cyan")
    dim((sx, sy + sq), (sx + sq, sy + sq), 0.045)
    dim((sx, sy + sq), (sx, sy), -0.045)
    dim((gx, gy + gh), (gx + gw, gy + gh), 0.045)
    # golden-ratio marks along the long side
    if gw >= gh:  # marks of successive powers of 1/phi along the bottom dimension line
        for k in range(1, 7):
            mx = gx + gw * (1 - 1 / PHI ** k)
            ink.seg((mx, gy + gh + 0.030), (mx, gy + gh + 0.060), 0.7, 0.32, "cyan")
    # dome elevation: hemisphere with meridians and parallels, faint
    if not portrait:
        dcx, dcy, dr = gx + gh * 0.50, gy + gh, gh * 0.36
    else:
        dcx, dcy, dr = gx + gw * 0.5, gy + gh, gw * 0.32
    ink.arc((dcx, dcy), dr, math.pi, 2 * math.pi, 0.9, 0.42, "ivory")
    ink.arc((dcx, dcy), dr * 1.08, math.pi, 2 * math.pi, 0.7, 0.20, "cyan")
    for k in range(1, 6):
        e = math.cos(k * math.pi / 12)  # meridian at longitude k*15 deg -> ellipse semi-axis
        ex = dr * e
        n = 40
        pts = [(dcx + ex * math.cos(math.pi + math.pi * i / n), dcy + dr * math.sin(math.pi + math.pi * i / n))
               for i in range(n + 1)]
        for (p0, p1) in zip(pts[:-1], pts[1:]):
            ink.seg(p0, p1, 0.7, 0.20, "cyan")
    ink.seg((dcx, dcy - dr), (dcx, dcy), 0.7, 0.22, "cyan")
    for k in range(1, 5):
        yy = dcy - dr * math.sin(k * math.pi / 10)
        hw = dr * math.cos(k * math.pi / 10)
        ink.seg((dcx - hw, yy), (dcx + hw, yy), 0.7, 0.18, "cyan")
    # slender lantern: drum, small cone and finial
    lw, lh = dr * 0.07, dr * 0.16
    ink.seg((dcx - lw, dcy - dr * 0.995), (dcx - lw, dcy - dr - lh), 0.8, 0.30, "ivory")
    ink.seg((dcx + lw, dcy - dr * 0.995), (dcx + lw, dcy - dr - lh), 0.8, 0.30, "ivory")
    ink.seg((dcx - lw * 1.4, dcy - dr - lh), (dcx + lw * 1.4, dcy - dr - lh), 0.8, 0.30, "ivory")
    ink.seg((dcx - lw * 1.4, dcy - dr - lh), (dcx, dcy - dr - lh * 2.0), 0.8, 0.30, "ivory")
    ink.seg((dcx + lw * 1.4, dcy - dr - lh), (dcx, dcy - dr - lh * 2.0), 0.8, 0.30, "ivory")
    ink.dot((dcx, dcy - dr - lh * 2.15), 1.8, 0.6, "ivory")

    # --- Alberti pavement: orthogonals converging to a central vanishing point
    vpx, vpy = A / 2, (0.50 if portrait else 0.52)
    base_y = 1.0 if not portrait else 1.0
    n = 14 if not portrait else 9
    span = A * 1.4
    for i in range(-n, n + 1):
        bx = vpx + span * i / (2 * n)
        ink.seg((bx, base_y), (vpx, vpy), 0.6, 0.12 if not portrait else 0.08, "cyan", fade=(1.0, 0.0))
    dist = 0.9
    for k in range(1, 14):
        # distance-point construction for the transversals
        yk = vpy + (base_y - vpy) * dist / (dist + k * 0.35 - 0.35)
        if yk <= vpy + 0.02:
            break
        hw = (yk - vpy) / (base_y - vpy) * span / 2
        ink.seg((vpx - hw, yk), (vpx + hw, yk), 0.6, (0.10 if not portrait else 0.07) * (yk - vpy) / (base_y - vpy), "cyan")

    # --- assemble: ink glows on deep navy paper
    bg_top = srgb_to_lin("#0b1527")
    bg_bot = srgb_to_lin("#050912")
    paper = fbm(X * 6, Y * 6, 5, octaves=4)
    grad = smoothstep(0.0, 1.0, Y)[..., None]
    img = mix(bg_top, bg_bot, grad) * (0.85 + 0.3 * paper)[..., None]
    # a soft cool light pool behind the main figures
    cx0 = A * (0.66 if not portrait else 0.5)
    pool = np.exp(-(((X - cx0) / (A * 0.6)) ** 2 + ((Y - 0.45) / 0.7) ** 2))
    img += (srgb_to_lin("#0f2c3a") * 0.35)[None, None] * pool[..., None]
    IV = srgb_to_lin("#f2e7cc")
    CY = srgb_to_lin("#7fd8e8")
    GR = srgb_to_lin("#9be37f")
    for name, colr, k in (("ivory", IV, 0.42), ("cyan", CY, 0.30), ("green", GR, 0.5)):
        L = ink.L[name]
        glow1 = ndimage.gaussian_filter(L, SS * 2.0)
        glow2 = ndimage.gaussian_filter(L, SS * 10)
        img += colr * (k * L + 0.35 * k * glow1 + 0.9 * k * glow2)[..., None]
    return img, dict(exposure=1.25, bloom_kw=None, vignette=0.40, center_soft=0.0, center_dim=0.0, grain=1.2)


# ----------------------------------------------------------------------------
# shared: oriented boxes with analytic shadow rays
# ----------------------------------------------------------------------------

def rot_axes(yaw=0.0, pitch=0.0, roll=0.0):
    """Rows = box axes after yaw (y), pitch (x) and roll (z), degrees."""
    cy, sy = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))
    cr, sr = math.cos(math.radians(roll)), math.sin(math.radians(roll))
    Ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]], F32)
    Rx = np.array([[1, 0, 0], [0, cp, -sp], [0, sp, cp]], F32)
    Rz = np.array([[cr, -sr, 0], [sr, cr, 0], [0, 0, 1]], F32)
    M = Ry @ Rx @ Rz
    return M.T.astype(F32)  # rows are the rotated x, y, z axes


class Solid:
    def __init__(self, center, half, axes=None, kind="stone", **kw):
        self.c = np.asarray(center, F32)
        self.h = np.asarray(half, F32)
        self.R = np.eye(3, dtype=F32) if axes is None else np.asarray(axes, F32)
        self.kind = kind
        self.kw = kw

    def shadow(self, P, L):
        """True where the ray P + t L (t>0) hits this box."""
        o = (P - self.c) @ self.R.T
        d = self.R @ L
        tmin = np.full(P.shape[:-1], -np.inf, F32)
        tmax = np.full(P.shape[:-1], np.inf, F32)
        inside = np.ones(P.shape[:-1], bool)
        for i in range(3):
            if abs(d[i]) < 1e-9:
                inside &= np.abs(o[..., i]) <= self.h[i]
                continue
            t1 = (-self.h[i] - o[..., i]) / d[i]
            t2 = (self.h[i] - o[..., i]) / d[i]
            np.maximum(tmin, np.minimum(t1, t2), out=tmin)
            np.minimum(tmax, np.maximum(t1, t2), out=tmax)
        return inside & (tmax >= np.maximum(tmin, 1e-3))

    def local(self, P):
        return (P - self.c) @ self.R.T


def in_shadow(solids, P, L, skip=None):
    sh = np.zeros(P.shape[:-1], bool)
    for s_ in solids:
        if s_ is skip:
            continue
        sh |= s_.shadow(P, L)
    return sh


def edge_bevel(loc, half, width):
    """Mask near the edges of a box face + the outward bend direction (local)."""
    face = np.argmax(np.abs(loc) / half, axis=-1)
    dist = np.full(loc.shape[:-1], np.inf, F32)
    axis = np.zeros(loc.shape[:-1], np.int64)
    for i in range(3):
        di = np.where(face != i, half[i] - np.abs(loc[..., i]), np.inf)
        closer = di < dist
        dist = np.where(closer, di, dist)
        axis = np.where(closer, i, axis)
    bend = np.zeros_like(loc)
    for i in range(3):
        bend[..., i] = np.where(axis == i, np.sign(loc[..., i]), 0)
    return 1 - smoothstep(0.0, width, dist), bend


# ----------------------------------------------------------------------------
# 3. monolith -- surreal plain at dusk
# ----------------------------------------------------------------------------

def scene_monolith(W, H, portrait):
    if portrait:
        cam = Camera(W, H, (0, 1.8, 0), yaw=4, hfov=58, shift=(0, 0.14))
        sun_az, sun_el = -35.0, 10.0
    else:
        cam = Camera(W, H, (0, 1.8, 0), yaw=0, hfov=76, shift=(0, 0.10))
        sun_az, sun_el = -42.0, 10.0
    SUN = norm(v3(math.sin(math.radians(sun_az)) * math.cos(math.radians(sun_el)), math.sin(math.radians(sun_el)),
                  math.cos(math.radians(sun_az)) * math.cos(math.radians(sun_el))))
    SUN_C = srgb_to_lin("#ffb46e") * 2.0
    TOP = srgb_to_lin("#0c0720")
    MID = srgb_to_lin("#3c2160")
    LOW = srgb_to_lin("#b45a78")
    HOR = srgb_to_lin("#f2a45a")
    AMB = srgb_to_lin("#4a3870") * 0.55
    SUN_H = norm(SUN * v3(1, 0, 1))

    def sky_base(D):
        e = np.clip(D[..., 1], 0.0, 1)
        az = np.clip(dot(norm(D * v3(1, 0, 1)), SUN_H), -1, 1)  # 1 towards the sun azimuth
        warm = (0.5 + 0.5 * az) ** 3
        hor = mix(LOW * 0.55, HOR * 0.75, warm[..., None])
        c = mix(hor, MID * 0.38, smoothstep(0.0, 0.22, e)[..., None])
        c = mix(c, TOP * 0.55, smoothstep(0.18, 0.75, e)[..., None])
        return c

    def sky_soft(D):
        D = D.copy()
        D[..., 1] = np.maximum(D[..., 1], 0.0)
        c = sky_base(D)
        ang = np.arccos(np.clip(dot(D, SUN), -1, 1))
        c = c + HOR * (0.42 * np.exp(-(ang / 0.24) ** 2) + 0.05 * np.exp(-(ang / 0.8) ** 2))[..., None] \
            * (1 - 0.6 * smoothstep(0.05, 0.5, D[..., 1]))[..., None]
        return c

    def sky(D):
        ang = np.arccos(np.clip(dot(D, SUN), -1, 1))
        return sky_soft(D) + SUN_C * (1.5 * smoothstep(0.011, 0.009, ang) + 0.2 * np.exp(-(ang / 0.05) ** 2))[..., None]

    def fogcol(D):
        return sky_soft(D) * 0.85

    def fog(D, dist):
        tau = height_fog_depth(cam.pos[1], D[..., 1], dist, 0.0060, 0.045)
        T = np.exp(-tau).astype(F32)
        return T, fogcol(D) * (1 - T)[..., None]

    solids = []
    # floating monoliths (black, glossy): centre, half extents, (yaw, pitch, roll)
    if not portrait:
        mono = [((17, 24, 96), (2.3, 11.0, 0.7), (-16, 2, -3)),
                ((13.5, 5.6, 23), (0.8, 3.2, 0.28), (28, -4, 8)),
                ((120, 112, 340), (5.0, 22, 1.6), (-8, 0, 3)),
                ((-160, 80, 600), (13, 46, 4), (30, 0, 4)),
                ((-4, 34, 160), (2.2, 2.2, 2.2), (35, 30, 20))]
    else:
        mono = [((8, 30, 92), (2.4, 13.5, 0.7), (-14, 3, 3)),
                ((-4.0, 6.0, 26), (0.75, 3.1, 0.28), (24, -5, -10)),
                ((-40, 52, 260), (4.5, 20, 1.5), (12, 0, -2)),
                ((50, 90, 480), (9, 33, 3), (-20, 0, 5)),
                ((-10, 64, 170), (2.2, 2.2, 2.2), (35, 30, 20))]
    for c, h, (yw, pt, rl) in mono:
        solids.append(Solid(c, h, rot_axes(yw, pt, rl), "mono"))
    # stepped ziggurats: (x, z), half base, tiers, tier height
    if not portrait:
        zigs = [((120, 340), 48, 8, 8.5), ((-260, 700), 95, 10, 13.0), ((-56, 210), 16, 5, 4.6)]
    else:
        zigs = [((40, 300), 42, 8, 7.5), ((-120, 620), 85, 10, 12.0)]
    for (zx, zz), base, tiers, th in zigs:
        for k in range(tiers):
            hw = base * (1 - k / (tiers + 1.5))
            solids.append(Solid((zx, th * (k + 0.5), zz), (hw, th / 2, hw), None, "zig"))
        solids.append(Solid((zx, th * (tiers + 0.6), zz), (base * 0.12, th * 0.6, base * 0.12), None, "zig"))
    # a receding row of gateways on the left; their shadows stripe the plain
    if not portrait:
        gx0, gz0, n, step, dxs = -16.0, 44.0, 6, 17.0, -2.6
    else:
        gx0, gz0, n, step, dxs = -11.0, 52.0, 6, 17.0, -1.8
    for k in range(n):
        z = gz0 + k * step
        x = gx0 + k * dxs
        for dx in (-4.0, 4.0):
            solids.append(Solid((x + dx, 6.5, z), (0.85, 6.5, 0.85), None, "gate"))
        solids.append(Solid((x, 13.75, z), (5.2, 0.75, 1.05), None, "gate"))

    STONE = srgb_to_lin("#b8a48e") * 0.55
    ZIG = srgb_to_lin("#a08672") * 0.5

    def shade_solid(sol):
        def sh(P, N, D):
            loc = sol.local(P)
            # normal from the local face we are on
            q = np.abs(loc) / sol.h
            ax = np.argmax(q, axis=-1)
            nl = np.zeros_like(loc)
            for i in range(3):
                nl[..., i] = np.where(ax == i, np.sign(loc[..., i]), 0)
            if sol.kind == "mono":
                bev, bend = edge_bevel(loc, sol.h, 0.12)
                nl = norm(nl + bend * (0.9 * bev)[..., None])
            n = nl @ sol.R
            Pn = P + n * 0.02
            lit = ~in_shadow(solids, Pn, SUN, skip=sol)
            ndl = np.clip(dot(n, SUN), 0, 1) * lit
            hemi = (0.55 + 0.45 * n[..., 1])[..., None]
            if sol.kind == "mono":
                alb = v3(0.010, 0.009, 0.012)
                spec = sky(reflect(D, n)) * (fresnel(n, D, 0.04) * 0.85)[..., None]
                return alb * (SUN_C * ndl[..., None] + AMB * hemi) + spec
            alb = ZIG if sol.kind == "zig" else STONE
            # faint horizontal coursing on the stone
            yb = P[..., 1]
            course = 0.88 + 0.12 * (np.mod(yb, 1.1) > 0.08)
            c = alb * (SUN_C * 0.8 * ndl[..., None] + AMB * hemi) * course[..., None]
            return c
        return sh

    GROUND = srgb_to_lin("#a08c88") * 0.28

    def ground(P, N, D, t):
        x, z = P[..., 0], P[..., 2]
        fx, fz = footprint(x), footprint(z)
        nz = fbm(x * 0.05, z * 0.05, 4, octaves=4)
        alb = GROUND * (0.75 + 0.5 * nz)[..., None]
        grid = np.maximum(line_cov(x, 12.0, 0.12, fx, 6.0), line_cov(z, 12.0, 0.12, fz))
        alb = alb * (1 - 0.35 * grid)[..., None]
        lit = ~in_shadow(solids, P + v3(0, 0.01, 0), SUN)
        ndl = SUN[1] * lit
        c = alb * (SUN_C * ndl[..., None] + AMB * 1.0)
        # polished sheen towards the low sun
        R = reflect(D, N)
        ang = np.arccos(np.clip(dot(R, SUN), -1, 1))
        sheen = HOR * (0.55 * np.exp(-(ang / 0.10) ** 2) + 0.20 * np.exp(-(ang / 0.35) ** 2))[..., None]
        c = c + sheen * (fresnel(N, D, 0.04) * lit * np.exp(-t / 250.0))[..., None] * 1.2
        return c

    r = Raster(cam)
    r.plane((0, 1, 0), (0, 0, 0), ground, mat=2)
    for sol in solids:
        r.obox(sol.c, sol.R, sol.h, shade_solid(sol))
    apply_fog(r, fog, sky)
    out = r.col
    return out, dict(exposure=0.85, bloom_kw=dict(threshold=0.8, strength=0.22), vignette=0.42,
                     center_soft=0.12, center_dim=0.06, grain=1.4, sat=0.95)


# ----------------------------------------------------------------------------
# 4. duomo -- ray traced rotunda, coffered dome, oculus light
# ----------------------------------------------------------------------------

def scene_duomo(W, H, portrait):
    R = 16.0          # rotunda radius
    Y1 = 21.0         # top of the lower wall / underside of the cornice
    LED = 1.0         # cornice projection
    Y2 = 22.6         # top of cornice
    Y3 = 29.5         # dome springing (top of the drum)
    OC = math.radians(12.0)     # oculus half angle from the zenith
    Y_OC = Y3 + R * math.cos(OC)
    R_OC = R * math.sin(OC)
    if portrait:
        cam = Camera(W, H, (0, 1.7, -5.0), pitch=64, hfov=74, shift=(0, -0.14))
    else:
        cam = Camera(W, H, (0, 1.7, -9.0), pitch=60, hfov=100, shift=(0, 0.0))
    L = norm(v3(-0.36, 1.0, 0.10)) if not portrait else norm(v3(-0.40, 1.0, 0.30))
    SUN_C = srgb_to_lin("#ffd29a") * 5.5
    SKY_C = srgb_to_lin("#ffe9cc") * 2.6
    WIN_C = srgb_to_lin("#ffc27a") * 1.6
    AMB_C = srgb_to_lin("#5a3a26") * 0.10

    MARBLE = srgb_to_lin("#cdb89b") * 0.70
    TERRA = srgb_to_lin("#a8664a") * 0.62
    IVORY = srgb_to_lin("#e6d8bb") * 0.75
    PIL = srgb_to_lin("#8e735a") * 0.6
    GOLD = srgb_to_lin("#d6a45a")

    NW = 16
    win_pos = np.array([((R - 0.6) * math.cos(2 * math.pi * (k + 0.5) / NW), 26.0,
                         (R - 0.6) * math.sin(2 * math.pi * (k + 0.5) / NW)) for k in range(NW)], F32)

    def lighting(P, n, alb, gloss=0.0, D=None, sun_mul=1.0):
        # direct sun through the oculus: project along L onto the oculus plane
        s_ = (Y_OC - P[..., 1]) / L[1]
        Q = P + L * s_[..., None]
        rq = np.hypot(Q[..., 0], Q[..., 2])
        sun = smoothstep(R_OC + 0.25, R_OC - 0.25, rq) * np.clip(dot(n, L), 0, 1) * (s_ > 0)
        # oculus as a small area light
        V = v3(0, Y_OC, 0) - P
        dl = np.linalg.norm(V, axis=-1)
        Vn = V / dl[..., None]
        sky = np.clip(dot(n, Vn), 0, 1) * np.clip(Vn[..., 1], 0, 1) * (math.pi * R_OC ** 2) / np.maximum(dl ** 2, 1)
        # warm light from the ring of drum windows
        win = np.zeros(P.shape[:-1], F32)
        for wp in win_pos:
            Vw = wp - P
            d2 = np.maximum(np.sum(Vw * Vw, -1), 4.0)
            Vw = Vw / np.sqrt(d2)[..., None]
            nw = -wp * v3(1, 0, 1) / np.linalg.norm(wp * v3(1, 0, 1))
            win += np.clip(dot(n, Vw), 0, 1) * np.clip(-dot(Vw, nw), 0, 1) * 7.0 / d2
        c = alb * (SUN_C * sun[..., None] * sun_mul + SKY_C * sky[..., None] + WIN_C * win[..., None] + AMB_C)
        if D is not None and np.any(gloss):
            # gilded sheen: reflection of the oculus/sun
            Rf = reflect(D, n)
            g = np.exp(-((1 - np.clip(dot(Rf, Vn), -1, 1)) / 0.02)) * 0.6 + np.exp(-((1 - np.clip(dot(Rf, L), -1, 1)) / 0.004)) * 2.0
            c = c + GOLD * (gloss * g)[..., None] * (0.3 + 0.7 * smoothstep(0.0, 0.2, sky))[..., None]
        return c

    def shade_wall(P, D):
        x, y, z = P[..., 0], P[..., 1], P[..., 2]
        th = np.arctan2(z, x)
        n = norm(-P * v3(1, 0, 1))
        ta = np.stack([-np.sin(th), np.zeros_like(th), np.cos(th)], -1)
        u = th / (2 * math.pi) * 8.0           # 8 bays
        cu = u - np.floor(u) - 0.5             # -0.5..0.5 within a bay
        uw = cu * (2 * math.pi * R / 8.0)      # metres along the wall
        fw = footprint(th, 2 * math.pi) * R + 1e-4
        alb = MARBLE * (0.85 + 0.3 * fbm(th * 18, y * 0.35, 21, octaves=4))[..., None]
        # big arched niche in the middle of each bay (darkened recess with soft AO)
        nw_, ns = 3.2, 10.5
        arch = ns + np.sqrt(np.clip(nw_ ** 2 - uw ** 2, 0, None))
        niche = box_cov(uw, -nw_, nw_, fw) * np.clip((arch - y) / 0.1 + 0.5, 0, 1)
        nao = smoothstep(0.0, 1.2, np.minimum(nw_ - np.abs(uw), arch - y))
        # pilasters at the bay boundaries with fluting
        du = (0.5 - np.abs(cu)) * (2 * math.pi * R / 8.0)
        pil = np.clip((1.3 - du) / fw + 0.5, 0, 1) * (y < 19.4)
        flute = np.sin(du * math.pi / 0.26) * pil * (du < 1.15)
        n = norm(n + ta * (np.sign(cu) * 0.35 * flute)[..., None])
        alb = mix(alb, PIL, (pil * 0.6)[..., None])
        # entablature: horizontal mouldings
        mould = (line_cov(y, 1e9, 0.12, 0.02, 19.5) + line_cov(y, 1e9, 0.08, 0.02, 20.3)) * 0.6
        alb = alb * (1 + 0.5 * mould)[..., None]
        c = lighting(P, n, alb)
        # the niche: a concave recess (normal turns across its width and tips
        # down under the conch), occluded towards the back, with an archivolt
        n0 = norm(-P * v3(1, 0, 1))
        a_ = -np.clip(uw / nw_, -1, 1) * 1.0
        nn = n0 * np.cos(a_)[..., None] + ta * np.sin(a_)[..., None]
        conch = smoothstep(ns - 0.5, ns + nw_, y)
        nn = norm(nn + v3(0, -1, 0) * (0.9 * conch)[..., None])
        dark = lighting(P, nn, alb * 0.75) * (0.40 + 0.60 * nao)[..., None]
        c = mix(c, dark, niche[..., None])
        rr = np.sqrt(uw ** 2 + np.maximum(y - ns, 0) ** 2)
        av = np.where(y > ns, box_cov(rr, nw_, nw_ + 0.45, fw), box_cov(np.abs(uw), nw_, nw_ + 0.45, fw))
        return c * (1 + 0.45 * av)[..., None]

    def shade_drum(P, D):
        x, y, z = P[..., 0], P[..., 1], P[..., 2]
        th = np.arctan2(z, x)
        n = norm(-P * v3(1, 0, 1))
        u = th / (2 * math.pi) * NW
        cu = u - np.floor(u) - 0.5
        uw = cu * (2 * math.pi * R / NW)
        fw = footprint(th, 2 * math.pi) * R + 1e-4
        ww, wy0, wy1 = 1.25, 23.8, 27.2
        top = wy1 + np.sqrt(np.clip(ww ** 2 - uw ** 2, 0, None))
        win = box_cov(uw, -ww, ww, fw) * np.clip((top - y) / 0.06 + 0.5, 0, 1) * np.clip((y - wy0) / 0.06 + 0.5, 0, 1)
        frame = box_cov(uw, -ww - 0.25, ww + 0.25, fw) * np.clip((top + 0.25 - y) / 0.06 + 0.5, 0, 1) * \
            np.clip((y - wy0 + 0.25) / 0.06 + 0.5, 0, 1) * (1 - win)
        alb = mix(MARBLE * 0.9, IVORY, frame[..., None])
        c = lighting(P, n, alb)
        glow = WIN_C * 1.5 * (0.7 + 0.3 * smoothstep(wy0, top, y))[..., None]
        return mix(c, glow, win[..., None])

    def shade_ledge(P, D, under):
        n = np.broadcast_to(v3(0, -1, 0), P.shape) if under else norm(-P * v3(1, 0, 1))
        y = P[..., 1]
        dent = np.zeros_like(y) if under else line_cov(y, 0.4, 0.08, 0.02, Y1 + 0.2)
        alb = IVORY * (1 - 0.35 * dent)[..., None]
        return lighting(P, n, alb, gloss=0.0 if under else 0.6, D=D)

    def shade_dome(P, D):
        C = v3(0, Y3, 0)
        q = P - C
        n = norm(-q)
        th = np.arctan2(q[..., 2], q[..., 0])
        ph = np.arcsin(np.clip(q[..., 1] / R, -1, 1))  # elevation 0..pi/2
        t_az = np.stack([-np.sin(th), np.zeros_like(th), np.cos(th)], -1)
        t_el = np.stack([-np.sin(ph) * np.cos(th), np.cos(ph), -np.sin(ph) * np.sin(th)], -1)
        NC = 32
        u = th / (2 * math.pi) * NC
        cu = u - np.floor(u) - 0.5
        # rings: square-ish coffers; ring k spans a geometric elevation sequence
        p0, p1 = math.radians(5.0), math.radians(64.0)
        nr = 5
        # map elevation so each ring's height ~ its width (width shrinks with cos(ph))
        g = np.log(np.tan(np.clip(ph, 1e-3, 1.5) / 2 + math.pi / 4))  # Mercator: conformal -> squares
        g0 = math.log(math.tan(p0 / 2 + math.pi / 4))
        g1 = math.log(math.tan(p1 / 2 + math.pi / 4))
        v = (g - g0) / (g1 - g0) * nr
        cv = v - np.floor(v) - 0.5
        inband = (v >= 0) & (v < nr)
        fu = footprint(th, 2 * math.pi) * NC / (2 * math.pi) + 1e-4
        fv = footprint(v) + 1e-4
        ff = np.maximum(fu, fv)
        e = np.maximum(np.abs(cu), np.abs(cv))
        # stepped recess: rib(>.42) bevel(.42-.36) step(.36-.30) bevel(.30-.25) panel
        s1 = smoothstep(0.42 + ff, 0.42 - ff, e)
        s2 = smoothstep(0.36 + ff, 0.36 - ff, e)
        s3 = smoothstep(0.30 + ff, 0.30 - ff, e)
        s4 = smoothstep(0.25 + ff, 0.25 - ff, e)
        bev = (s1 - s2) + (s3 - s4)
        ru = (np.abs(cu) >= np.abs(cv))
        dirv = (t_az * (np.sign(cu) * ru)[..., None] + t_el * (np.sign(cv) * ~ru)[..., None])
        fade = np.clip(1 - ff * 3, 0, 1) * inband
        nb = norm(n + dirv * (0.85 * bev * fade)[..., None])
        depth = (s1 + s3) * 0.5 * fade  # deeper -> darker (ambient occlusion) and warmer
        alb = mix(IVORY * 0.95, TERRA, (s2 * 0.55 + s4 * 0.45 * fade)[..., None] * inband[..., None])
        ro = np.hypot(cu, cv)
        ros = smoothstep(0.075, 0.055, ro) * fade
        alb = mix(alb, GOLD * 0.8, ros[..., None])
        # major ribs every 4 columns, running up to the oculus
        cu4 = u / 4 - np.floor(u / 4) - 0.5
        rib = smoothstep(0.035 + fu / 4, 0.035 - fu / 4, np.abs(np.abs(cu4) - 0.5)) * (ph > p1 - 0.02)
        alb = mix(alb, IVORY, rib[..., None])
        # oculus ring (bronze)
        ring = smoothstep(math.pi / 2 - OC - 0.05, math.pi / 2 - OC - 0.035, ph)
        alb = mix(alb, GOLD * 0.5, ring[..., None])
        ao = (1 - 0.45 * depth)
        c = lighting(P, nb, alb, gloss=0.5 * (ros + ring), D=D) * ao[..., None]
        return c

    def trace_rows(y0, y1):
        d = cam.row_rays(y0, y1)
        D = norm(d)
        o = cam.pos
        dx, dy, dz = D[..., 0], D[..., 1], D[..., 2]

        def cyl_far(r):
            a = dx * dx + dz * dz
            b = 2 * (o[0] * dx + o[2] * dz)
            c = o[0] ** 2 + o[2] ** 2 - r * r
            disc = np.maximum(b * b - 4 * a * c, 0)
            return (-b + np.sqrt(disc)) / np.maximum(2 * a, 1e-9)

        t_c = cyl_far(R)
        y_c = o[1] + t_c * dy
        oc_ = o - v3(0, Y3, 0)
        B = D @ oc_
        Cc = np.dot(oc_, oc_) - R * R
        t_s = -B + np.sqrt(np.maximum(B * B - Cc, 0))
        with np.errstate(divide="ignore", invalid="ignore"):
            t_p = np.where(dy > 1e-6, (Y1 - o[1]) / dy, np.inf)
        Pp = o + D * np.where(np.isfinite(t_p), t_p, 0)[..., None]
        r_p = np.hypot(Pp[..., 0], Pp[..., 2])
        t_l = cyl_far(R - LED)
        y_l = o[1] + t_l * dy
        kind = np.zeros(dy.shape, np.int8)    # 0 wall, 1 underside, 2 ledge face, 3 drum, 4 dome, 5 sky
        kind[:] = 0
        above = y_c > Y1
        under = above & (r_p > R - LED) & np.isfinite(t_p)
        face = above & ~under & (y_l <= Y2)
        drum = above & ~under & ~face & (y_c <= Y3)
        dome = above & ~under & ~face & (y_c > Y3)
        kind[under] = 1
        kind[face] = 2
        kind[drum] = 3
        kind[dome] = 4
        t = np.where(kind == 0, t_c, 0)
        t = np.where(kind == 1, t_p, t)
        t = np.where(kind == 2, t_l, t)
        t = np.where(kind == 3, t_c, t)
        t = np.where(kind == 4, t_s, t)
        P = o + D * t[..., None]
        sky = (kind == 4) & (P[..., 1] > Y_OC - 0.02)
        kind[sky] = 5
        col = np.zeros(D.shape, F32)
        # shade every class on the full block (keeps footprints valid), then select
        col = np.where((kind == 0)[..., None], shade_wall(P, D), col)
        if under.any():
            col = np.where((kind == 1)[..., None], shade_ledge(P, D, True), col)
        if face.any():
            col = np.where((kind == 2)[..., None], shade_ledge(P, D, False), col)
        if drum.any():
            col = np.where((kind == 3)[..., None], shade_drum(P, D), col)
        if dome.any():
            col = np.where((kind == 4)[..., None], shade_dome(P, D), col)
            skyc = SKY_C * 1.2 + SUN_C * 0.4 * np.exp(-((1 - np.clip(dot(D, L), -1, 1)) / 0.003))[..., None]
            col = np.where((kind == 5)[..., None], skyc, col)
        dist = np.where(kind == 5, 60.0, t)
        return col, dist, D

    out = np.zeros((H, W, 3), F32)
    distb = np.zeros((H, W), F32)
    for y in range(0, H, 192):
        y1 = min(y + 192, H)
        c, dd, D = trace_rows(y, y1)
        # warm incense haze, thin
        T = np.exp(-dd * 0.010)[..., None]
        haze = srgb_to_lin("#6b4a30") * 0.10
        out[y:y1] = c * T + haze * (1 - T)
        distb[y:y1] = dd
    # volumetric sun shaft from the oculus (1/4 resolution ray march)
    k = 4
    h4, w4 = H // k, W // k
    ys, xs = np.mgrid[0:h4, 0:w4].astype(F32)
    d4 = norm(cam.rays(xs * k + k / 2, ys * k + k / 2))
    t4 = downsample_mean(distb[:h4 * k, :w4 * k], k)
    acc = np.zeros((h4, w4), F32)
    NS = 56
    for i in range(NS):
        tt = t4 * (i + 0.5) / NS
        X = cam.pos + d4 * tt[..., None]
        s_ = (Y_OC - X[..., 1]) / L[1]
        Q = X + L * s_[..., None]
        rq = np.hypot(Q[..., 0], Q[..., 2])
        inb = smoothstep(R_OC + 0.6, R_OC - 0.6, rq) * (s_ > 0)
        dust = 0.6 + 0.8 * vnoise(X[..., 0] * 0.25 + X[..., 1] * 0.1, X[..., 2] * 0.25 - X[..., 1] * 0.12, 77)
        acc += inb * dust * (t4 / NS)
    shaft = resize_f(acc, (W, H))
    out += (SUN_C * 0.0055)[None, None] * shaft[..., None]
    return out, dict(exposure=0.85, bloom_kw=dict(threshold=0.9, strength=0.28), vignette=0.42,
                     center_soft=0.10, center_dim=0.14, grain=1.3)


# ----------------------------------------------------------------------------
# 5. lattice -- infinite brutalist megastructure in cold fog
# ----------------------------------------------------------------------------

def scene_lattice(W, H, portrait):
    if portrait:
        cam = Camera(W, H, (2, 9, -66), yaw=10, pitch=-4, hfov=58, shift=(0, 0.0))
    else:
        cam = Camera(W, H, (2, 9, -66), yaw=12, pitch=-4, hfov=80, shift=(0, 0.0))
    G = 46.0
    KEY = norm(v3(0.80, 0.50, -0.20))
    KEY_C = srgb_to_lin("#a9c4cc") * 0.85
    ABYSS = srgb_to_lin("#3fb3a8") * 0.55
    SKYF = srgb_to_lin("#7fa3b0") * 0.10
    CONC = srgb_to_lin("#8e9a9b") * 0.40
    DENS = 1 / 260.0

    def fogcol(D):
        e = D[..., 1]
        up = mix(srgb_to_lin("#0f252c"), srgb_to_lin("#050b10"), smoothstep(0.0, 0.8, e)[..., None])
        down = mix(srgb_to_lin("#0f252c"), srgb_to_lin("#1d6a61") * 0.9, smoothstep(0.0, -0.7, e)[..., None])
        c = mix(down, up, smoothstep(-0.02, 0.02, e)[..., None])
        c = c + srgb_to_lin("#4cc2a0") * (0.04 * np.exp(-(e / 0.12) ** 2))[..., None]
        return c

    def fog(D, dist):
        T = np.exp(-dist * DENS).astype(F32)
        return T, fogcol(D) * (1 - T)[..., None]

    def sky(D):
        return fogcol(D)

    def conc(P, N, D, alb=CONC, windows=True, seams=True):
        dist = np.linalg.norm(P - cam.pos, axis=-1)
        fp = dist / cam.f / np.maximum(np.abs(dot(N, D)), 0.2)
        sx = np.where(np.abs(N[..., 0]) > 0.5, P[..., 2], P[..., 0])
        sy = P[..., 1]
        nz = fbm(sx * 0.06, sy * 0.06, 31, octaves=3)
        a = alb * (0.78 + 0.44 * nz)[..., None]
        if seams:
            sm = np.maximum(line_cov(sx, 6.0, 0.10, fp, 0.3), line_cov(sy, 4.5, 0.10, fp)) * 0.6
            band = line_cov(sy, 18.0, 1.2, fp, 3.0)  # deep horizontal reveal every few floors
            a = a * (1 - 0.25 * sm - 0.35 * band)[..., None]
        ndl = np.clip(dot(N, KEY), 0, 1)[..., None]
        below = np.clip(-N[..., 1], 0, 1)[..., None]
        side = 1 - np.abs(N[..., 1:2])
        c = a * (KEY_C * ndl + ABYSS * (0.30 * below + 0.05 * side) + SKYF)
        c = c * (0.5 + 0.5 * smoothstep(-200, 40, sy))[..., None]
        if windows:
            cw, ch = 3.0, 4.5
            ix, iy = np.floor(sx / cw), np.floor(sy / ch)
            fx, fy = sx / cw - ix - 0.5, sy / ch - iy - 0.5
            lit = hash2(ix, iy, 3) > 0.972
            warm = hash2(ix, iy, 4) > 0.6
            cov = box_cov(fx * cw, -0.22, 0.22, fp) * box_cov(fy * ch, -0.55, 0.55, fp) * lit
            wc = np.where(warm[..., None], srgb_to_lin("#ffd9a8"), srgb_to_lin("#bdf6ff"))
            c = c + wc * (cov * 2.0)[..., None]
        return c

    r = Raster(cam)

    def th(i, j, s_=0):
        return float(hash2(np.array([i]), np.array([j]), s_)[0])

    NI, NJ = 9, 15
    towers = {}
    for j in range(0, NJ):
        for i in range(-NI, NI):
            near_axis = j < 3 and i in (-1, 0)
            if th(i, j, 1) < 0.10 and not near_axis:
                continue
            w = 6.5 + 5.5 * th(i, j, 2)
            x = (i + 0.5) * G + (th(i, j, 5) - 0.5) * 5
            z = j * G + 24
            towers[(i, j)] = (x, z, w)

    def visible(x, z, w):
        c = cam.to_cam(np.array([[x, cam.pos[1], z]], F32))[0]
        if c[2] < -w:
            return False
        return abs(c[0]) < c[2] * (cam.W / 2 / cam.f) + w * 1.5 + 6

    YB, YT = -900.0, 900.0
    wall = lambda P, N, D: conc(P, N, D)
    collar = lambda P, N, D: conc(P, N, D, CONC * 1.1, windows=False)
    beam = lambda P, N, D: conc(P, N, D, CONC * 0.95, windows=False)
    for (i, j), (x, z, w) in towers.items():
        if not visible(x, z, w):
            continue
        hw = w / 2
        r.box((x - hw, YB, z - hw), (x + hw, YT, z + hw), wall, faces="xXzZ")
        d = math.hypot(x - cam.pos[0], z - cam.pos[2])
        if d < 300:
            for k in range(-6, 7):
                if th(i * 31 + k, j, 7) < 0.35:
                    yc = k * 36 - 14 - 4.0
                    e = 1.0 + 1.2 * th(i, k, 9)
                    r.box((x - hw - e, yc, z - hw - e), (x + hw + e, yc + 1.4, z + hw + e), collar)
    STRIP = srgb_to_lin("#b8fff0") * 1.8

    def strip_shader(along_x, cx, cz):
        """Bridge with a thin light line along its underside and top."""
        def sh(P, N, D):
            c = conc(P, N, D, CONC * 0.95, windows=False)
            dist = np.linalg.norm(P - cam.pos, axis=-1)
            fp = dist / cam.f / np.maximum(np.abs(dot(N, D)), 0.2)
            q = (P[..., 2] - cz) if along_x else (P[..., 0] - cx)
            flat = np.abs(N[..., 1]) > 0.5
            line = box_cov(q, -0.12, 0.12, fp) * flat
            return c + STRIP * line[..., None]
        return sh

    # bridges on shared levels -> the lattice planes read in perspective
    LEVELS = [36 * k - 14 for k in range(-5, 6)]
    forced = {((-1, 2), (1, 0), 22.0), ((-1, 3), (1, 0), -14.0), ((-1, 3), (1, 0), -50.0), ((0, 1), (0, 1), 58.0),
              ((-1, 1), (0, 1), -50.0)}
    for (i, j), (x, z, w) in towers.items():
        for (di, dj) in ((1, 0), (0, 1)):
            nb = towers.get((i + di, j + dj))
            if nb is None:
                continue
            x2, z2, w2 = nb
            mx, mz = (x + x2) / 2, (z + z2) / 2
            if not visible(mx, mz, G):
                continue
            for li, yb in enumerate(LEVELS):
                want = th(i * 13 + li, j * 7 + di, 21) < 0.34 or ((i, j), (di, dj), float(yb)) in forced
                if not want:
                    continue
                bw, bh = 4.0, 2.6
                if di:
                    lo = (x + w / 2, yb, (z + z2) / 2 - bw / 2)
                    hi = (x2 - w2 / 2, yb + bh, (z + z2) / 2 + bw / 2)
                else:
                    lo = ((x + x2) / 2 - bw / 2, yb, z + w / 2)
                    hi = ((x + x2) / 2 + bw / 2, yb + bh, z2 - w2 / 2)
                if th(i * 5 + li, j * 11 + di, 24) < 0.45:
                    r.box(lo, hi, strip_shader(di, (lo[0] + hi[0]) / 2, (lo[2] + hi[2]) / 2))
                else:
                    r.box(lo, hi, beam)

    step_sh = lambda P, N, D: conc(P, N, D, CONC * 1.25, windows=False, seams=False)

    def stairs(origin, run_dir, up_dir, n, run, rise, width):
        """Open stair: tread slabs carried by two inclined stringers."""
        o = np.asarray(origin, F32)
        f = norm(np.asarray(run_dir, F32))
        u = norm(np.asarray(up_dir, F32))
        sdir = norm(np.cross(u, f))
        th_ = min(0.35, rise * 0.4)
        for k in range(n):
            c = o + f * (run * (k + 0.5)) + u * (rise * (k + 1) - th_ / 2)
            r.obox(c, [f, u, sdir], [run / 2 + 0.05, th_ / 2, width / 2], step_sh)
        L_ = math.hypot(run * n, rise * n)
        ax = norm(f * (run * n) + u * (rise * n))
        nrm = norm(np.cross(sdir, ax))
        for sd in (-1, 1):
            c = o + f * (run * n / 2) + u * (rise * n / 2 - 0.45) + sdir * (sd * (width / 2 + 0.15))
            r.obox(c, [ax, nrm, sdir], [L_ / 2, 0.45, 0.15], step_sh)

    def tw(i, j):
        return towers.get((i, j))
    t = tw(0, 1)
    if t:   # a flight climbing straight up the wall of a tower, treads facing the avenue
        x, z, w = t
        stairs((x - w / 2, -30, z - w / 2 + 2.5), (0, 1, 0), (-1, 0, 0), 22, 1.5, 1.0, 3.2)
    a_, b_ = tw(-1, 2), tw(0, 2)
    if a_ and b_:   # upside down under the bridge that crosses the avenue at y = 22
        zz = (a_[1] + b_[1]) / 2
        x0 = a_[0] + a_[2] / 2
        stairs((x0, 22.0, zz), (1, 0, 0), (0, -1, 0), 18, 1.4, 0.9, 4.0)
    a_, b_ = tw(-1, 3), tw(0, 3)
    if a_ and b_:   # an ordinary flight rising from one lattice level to the next
        zz = (a_[1] + b_[1]) / 2 + 4.5
        x0 = a_[0] + a_[2] / 2
        stairs((x0, -50.0, zz), (1, 0, 0), (0, 1, 0), 24, (b_[0] - b_[2] / 2 - x0) / 24, 36.0 / 24, 4.0)
    t = tw(-1, 1)
    if t:   # a square stair loop around a tower; the closing flight hides behind a corner
        x, z, w = t
        y = 22.0 + 3.0
        hw = w / 2 + 2.0
        corners = [(-hw, -hw), (hw, -hw), (hw, hw), (-hw, hw)]
        for k in range(4):
            (ax, az), (bx, bz) = corners[k], corners[(k + 1) % 4]
            stairs((x + ax, y + k * 3.6, z + az), (bx - ax, 0, bz - az), (0, 1, 0), 9, 2 * hw / 9, 0.4, 2.4)
    apply_fog(r, fog, sky)
    out = r.col
    return out, dict(exposure=1.3, bloom_kw=dict(threshold=0.25, strength=0.35, levels=((3, 0.7), (10, 0.3), (30, 0.2))),
                     vignette=0.40, center_soft=0.15, center_dim=0.05, grain=1.3, sat=0.95)


SCENES = {
    "atrium": scene_atrium,
    "vitruvian": scene_vitruvian,
    "monolith": scene_monolith,
    "duomo": scene_duomo,
    "lattice": scene_lattice,
}


def render(name, size, portrait, preview=1.0):
    W, H = int(size[0] * preview), int(size[1] * preview)
    fn = SCENES[name]
    hdr, post = fn(W * SS, H * SS, portrait)
    post = dict(post)
    seed = sum(map(ord, name)) * 7 + (1 if portrait else 0)
    return finish(hdr, (W, H), seed=seed, portrait=portrait, **post)


def save_webp(img, path, quality=82):
    q = quality
    while True:
        buf = io.BytesIO()
        img.save(buf, "WEBP", quality=q, method=6)
        if buf.tell() <= MAX_BYTES or q <= 50:
            break
        q -= 4
    with open(path, "wb") as f:
        f.write(buf.getvalue())
    return buf.tell(), q


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("scenes", nargs="*", default=list(SCENES))
    ap.add_argument("--preview", type=float, default=1.0, help="scale factor for quick previews")
    ap.add_argument("--png", default=None, help="also write PNG previews into this directory")
    ap.add_argument("--only", choices=["land", "port"], default=None)
    a = ap.parse_args()
    out_dir = OUT_DIR if a.preview == 1.0 else None
    for name in a.scenes:
        for orient, size, portrait in (("land", LAND, False), ("port", PORT, True)):
            if a.only and a.only != orient:
                continue
            t0 = time.time()
            img = render(name, size, portrait, a.preview)
            msg = f"{name}_{orient}: {img.size} {time.time() - t0:.1f}s"
            if a.png:
                os.makedirs(a.png, exist_ok=True)
                img.save(os.path.join(a.png, f"wp_{name}_{orient}.png"))
            if out_dir:
                n, q = save_webp(img, os.path.join(out_dir, f"wp_{name}_{orient}.webp"))
                msg += f" -> {n / 1024:.0f} KB (q{q})"
                if not portrait:
                    th = img.resize(THUMB, Image.LANCZOS)
                    save_webp(th, os.path.join(out_dir, f"wp_{name}_thumb.webp"))
            print(msg, flush=True)


if __name__ == "__main__":
    main()
