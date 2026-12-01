<p align="center">
  <img src="docs/assets/xenolith-banner.png" alt="Xenolith — Xbox 360 Emulation for Android" width="100%">
</p>

<p align="center">
  <strong>High-performance Xbox 360 emulator for Android — engineered across Adreno, Turnip, Mali, and ARMv8.0 devices.</strong>
</p>

<p align="center">
  <a href="https://github.com/dfdx047/Xenolith/releases/latest"><img alt="Download Latest Release" src="https://img.shields.io/github/v/release/dfdx047/Xenolith?include_prereleases&label=Download&color=3DBB2E&style=for-the-badge"></a>
  <a href="https://github.com/dfdx047/Xenolith/releases"><img alt="Total Downloads" src="https://img.shields.io/github/downloads/dfdx047/Xenolith/total?label=Downloads&color=1E8E3E&style=for-the-badge"></a>
  <img alt="Android 10+" src="https://img.shields.io/badge/Android-10%2B%20(API%2029%2B)-3DDC84?logo=android&logoColor=white&style=for-the-badge">
  <img alt="arm64-v8a" src="https://img.shields.io/badge/ABI-arm64--v8a%20(ARMv8.0%2B)-2B2D31?style=for-the-badge">
  <img alt="Vulkan" src="https://img.shields.io/badge/Vulkan-Adreno%20%7C%20Turnip%20%7C%20Mali-AC162C?logo=vulkan&logoColor=white&style=for-the-badge">
  <a href="LICENSE"><img alt="License AGPL-3.0" src="https://img.shields.io/badge/License-AGPL--3.0-2E7D32?style=for-the-badge"></a>
</p>

<p align="center">
  <b>🇺🇸 English</b> · <a href="README.pt-BR.md">🇧🇷 Português (Brasil)</a> · <a href="README.es.md">🇪🇸 Español</a>
  <br>
  <a href="CHANGELOG.md">📋 Changelog (EN)</a> · <a href="CHANGELOG.pt-BR.md">📋 Changelog (PT-BR)</a> · <a href="CHANGELOG.es.md">📋 Changelog (ES)</a>
</p>

---

**Xenolith** is an open-source Xbox 360 emulator for Android maintained by **[dfdx047](https://github.com/dfdx047)**, forked from **[Xendroid+](https://github.com/phforner0/Xendroid-Plus)** / **[XenDroid](https://github.com/rfandango/XenDroid)** and powered by **[Xenia](https://github.com/xenia-project/xenia)** / **Xenia Canary**.

With **65+ commits of dedicated GPU, kernel, VFS, ARMv8.0, and UI engineering** verified across **555+ real-hardware test runs** on four distinct mobile GPUs (**Adreno 830**, **Adreno 650**, **Mali-G615**, and **Adreno 610**), Xenolith delivers major frame-rate gains, dramatically lower power draw and temperatures, visual rendering fixes, broad ARMv8.0 compatibility, and a redesigned console-grade interface for both landscape handhelds and portrait phones.

> [!NOTE]
> **Current version: `v0.1-beta`.** Xenolith is under active development. Official releases share the permanent package ID `dev.dfd.xenolith` and signing key, so future updates (`v0.2`, `v0.3`, `v1.0`...) install cleanly **right on top** of `v0.1-beta` without uninstalling or losing saves, profiles, drivers, or settings.

---

## Interface & Gameplay Showcase

### Landscape Interface (Handhelds & Tablets)

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-library.png" alt="Xenolith Landscape Library" width="90%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-drivers.png" alt="Xenolith GPU Drivers Manager" width="48%">
  <img src="docs/assets/screenshots/ui-landscape-settings.png" alt="Xenolith Console Settings" width="48%">
</p>

### Portrait Interface (Smartphones)

<p align="center">
  <img src="docs/assets/screenshots/ui-portrait-library.png" alt="Xenolith Portrait Library" width="36%">
  &nbsp;&nbsp;&nbsp;
  <img src="docs/assets/screenshots/ui-portrait-drivers.png" alt="Xenolith Portrait Drivers" width="36%">
</p>

### Visual & Performance Fixes — Before (Xendroid+) vs After (Xenolith)

<p align="center">
  <img src="docs/assets/screenshots/compare-halo-reach.png" alt="Halo Reach Before vs After" width="95%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/compare-rottr.png" alt="Rise of the Tomb Raider Before vs After" width="95%">
</p>

### In-Game Captures

<p align="center">
  <img src="docs/assets/screenshots/game-forza-horizon.png" alt="Forza Horizon" width="32%">
  <img src="docs/assets/screenshots/game-space-marine.png" alt="Warhammer 40,000: Space Marine" width="32%">
  <img src="docs/assets/screenshots/game-dmc4.png" alt="Devil May Cry 4" width="32%">
</p>

---

## Key Highlights in `v0.1-beta`

- **Redesigned Landscape & Portrait UI:** Play button positioned cleanly next to the title, zero-clipping compact game metadata row (studio, format, driver, play time), compact GPU Drivers screen with collapsible `?` help tooltips, controller-friendly navigation, and full auto-pause in-game overlay.
- **Zero-Friction Out-of-the-Box Setup:** Automatic default Xbox profile creation and sign-in on first launch (eliminates `"NOT SIGNED IN"` lockouts in *Forza Horizon*, *Gears of War*, *Halo: Reach*, *Fallout: New Vegas*, and more).
- **4 GiB Automatic LRU Shader Cache Cap:** Automatically trims stale shader caches on startup without ever touching `cache0`/`cache1` utility drives or game saves.
- **ARMv8.0 Baseline + Outlined Atomics:** Restores compatibility on older 64-bit SoCs like **Snapdragon 665 (Xiaomi Mi A3)** where upstream ARMv8.2 builds crash immediately on startup (`libe.so`).
- **Real Mali GPU Optimization:** Native hardware 4× MSAA path on Mali GPUs for *Forza Horizon 1 & 2* (**+24% to +39% FPS** with identical image quality), plus verified per-title shader/shadow quirks for *Assassin's Creed: Brotherhood* (+10.8%), *Gears of War: Judgment* (+42.6% vs baseline), and *Batman: Arkham Asylum* (+8.8%).
- **Kernel & VFS Stability:** Atomic utility-drive cache header writes, proper `cache0`/`cache1` mounting, contextless I/O completion queuing, and guest `security_info` pointer fix in `XexLoadImageHeaders`.
- **Built-In GPU Driver Manager & Per-Game Profiles:** Switch globally or per title between Qualcomm System, Mesa Turnip (v32, T30, K11 R8), and custom Vulkan drivers with SHA-256 verification and curated game profiles (`recommended.json`).
- **Seamless In-Place Upgrades:** Permanent `dev.dfd.xenolith` package ID, release signing key, and SemVer-aware in-app updater.

---

## Real-Hardware Benchmarks & Direct Comparisons (Xenolith vs Xendroid+)

All head-to-head tests below were captured **side by side on the exact same device**, using the **same `.zar` file**, **same save**, **same input script**, and **visual screenshot verification** to ensure true apples-to-apples gameplay comparisons.

### 1. AYN Odin 3 (Snapdragon 8 Elite · Adreno 830)

| Game (Identical Gameplay Scene) | Xendroid+ (Previous Baseline) | Xenolith `v0.1-beta` | Verified Gain (FPS · Visual · Hardware) |
|---|---|---|---|
| **Halo: Reach** (*Winter Contingency*) | **13.3–13.7 fps**, GPU **99%**, CPU 338%, RAM 1934 MB — giant yellow/green corruption blocks | **30.0 fps locked**, GPU **81%**, CPU 276%, RAM 1736 MB — **100% clean console image** | **+126% FPS**, **-18 pp GPU**, **-18% CPU**, **-198 MB RAM**, corruption eliminated |
| **Rise of the Tomb Raider** (*Ascension*) | **Flat olive-green screen** (3D world & Lara missing), CPU 253%, GPU 94%, SoC 73 °C, RAM 1766 MB | **Clean snowy mountain + HDR**, **24.2 fps** (Vendor) / **28.6 fps** (Turnip v32), CPU 157–180%, GPU 72–75%, SoC 64 °C, RAM 1411 MB | **Unplayable → clean playable**, **-33% CPU**, **-20 pp GPU**, **-355 MB RAM**, **-8 °C SoC** |
| **Warhammer 40K: Space Marine** | ~13.7 fps (Qualcomm Vendor) | **30.0 fps locked** with built-in **Turnip v32** profile in Ork horde combat | **+119% FPS** out of the box |
| **Forza Horizon** (Colorado highway) | 30.0 fps, CPU 207%, GPU 80%, SoC 62 °C, RAM 1904 MB | **30.0 fps locked**, CPU 169%, GPU 79%, SoC 59 °C, RAM 1661 MB | **-18% CPU**, **-243 MB RAM**, **-3 °C SoC** |
| **Crysis 3** (rain deck) | Still stuck at `WELCOME` menu at same timestamp | **30.6–31.2 fps locked** in 3D gameplay | Much faster boot/shader load + stable 31 fps |
| **Devil May Cry 4** | — | **60.1 fps locked** (Vendor, 0 faults) | Full 60 fps console speed |
| **Mortal Kombat: Komplete Edition** | — | **59.9 fps locked** (Vendor, 0 faults) | Full 60 fps console speed |
| **Halo 3 / Forza Horizon 2 / Mafia II / Batman AC** | Prior FPS drops & AAudio legal-screen hang | **30.0 fps locked** across all 4 titles (0 faults) | Console-grade stability |

### 2. Retroid Pocket 5 (Snapdragon 865 · Adreno 650) — FPS + Watts & Thermal Efficiency

*(Measured apples-to-apples with the same profile signed in; Xenolith achieved **+114% average FPS** while running **24 °C–42 °C cooler** and using **40%–64% less power** even in Standard/630 MHz mode!)*

| Game (Identical Gameplay Scene) | Xendroid+ (GPU 905 MHz) | Xenolith `v0.1-beta` (Standard 630 MHz) | FPS Gain | Power & Thermal Gain |
|---|---:|---:|---:|---|
| **Gears of War** (Marcus's cell) | **6.1 fps** (101 °C GPU, 95 °C CPU) | **15.4 fps** (66 °C GPU, 82 °C CPU, 7.4 W) *(18+ fps Turnip K11 R8)* | **+152% (2.52×)** | **-35 °C GPU**, -13 °C CPU |
| **Skate 3** (PCU plaza) | **8.8 fps** (**22.2 W**, 87 °C GPU, 95 °C CPU) | **20.4 fps** (**8.1 W**, 64 °C GPU, 77 °C CPU) *(22.9 fps Turnip T30)* | **+132% (2.32×)** | **-64% Watts**, -23 °C GPU, 1% low **7 → 20 fps** |
| **Forza Horizon** (Colorado highway) | **5.2 fps** (**8.5 W**, 76 °C GPU, 81 °C CPU) | **12.0 fps** (**5.1 W**, 52 °C GPU, 60 °C CPU) *(20–21 fps Turnip T30)* | **+131% (2.31×)** | **-40% Watts**, -24 °C GPU, -21 °C CPU |
| **Fallout: New Vegas** (Doc Mitchell) | **4.8 fps** (**7.9 W**, 102 °C GPU, 94 °C CPU) | **9.6 fps** (**4.5 W**, 60 °C GPU, 72 °C CPU) *(15.4 fps + light fix Turnip T30)* | **+100% (2.00×)** | **-43% Watts**, **-42 °C GPU** |
| **Halo: Reach** (*Winter Contingency*) | **4.2 fps** (8.0 W, 99 °C GPU, 95 °C CPU) | **8.0 fps** (67 °C GPU, 91 °C CPU) | **+90% (1.90×)** | **-32 °C GPU** |
| **Red Dead Redemption** (Marston) | **5.5 fps** (7.9 W, 98 °C GPU, 95 °C CPU) | **10.0 fps** (7.0 W, 66 °C GPU, 87 °C CPU) *(14.3 fps Turnip T30)* | **+82% (1.82×)** | **-32 °C GPU** |
| **Left 4 Dead GOTY** (No Mercy roof) | Stuck at *Press Start* + garbled `"PPPP PPP"` font (88 °C GPU) | **29.8 fps locked** in gameplay, crisp text (7.1 W, 60 °C GPU) | **Instant gameplay** | **Font bug fixed** + -28 °C GPU |
| **Soulcalibur IV / GoldenEye 007** | — | **60.0 fps** (3.9 W) / **46.3 fps** (5.2 W) | Ultra-efficient 3D | Cool & fluid portable play |

### 3. POCO X6 Pro (Dimensity 8300-Ultra · Mali-G615 MC6)

| Game (Real Gameplay on Mali r44p1) | Earlier Baseline (`integ12`) | Xenolith `v0.1-beta` | Verified Gain |
|---|---:|---:|---|
| **Forza Horizon** (Colorado highway) | 11.0–12.0 fps | **15.3–16.1 fps** | **+28% to +39% FPS** (native Mali 4× MSAA `3a872c930`) |
| **Gears of War: Judgment** (campaign) | 9.4 fps | **13.4 fps** (peak 14 fps) | **+42.6% FPS** (UE3 shader/shadow quirks) |
| **Assassin's Creed: Brotherhood** (Vault) | 18.5 fps | **20.5 fps** | **+10.8% FPS** — breaks the 20 fps barrier |
| **Batman: Arkham Asylum** | 17.1 fps | **18.6 fps** (peak 19 fps) | **+8.8% FPS** |
| **Mortal Kombat: Komplete Edition** | 43.3 fps | **46.6–47.0 fps** | **+7.6% FPS**, 0 faults |
| **Call of Duty: MW2 / GoldenEye 007 / Max Payne 3 / Dead Space 2** | — | **60.0 / 41.4 / 33.1 / 29.9 fps** | All visually audited with **0 faults** on Mali |

### 4. Xiaomi Mi A3 (Snapdragon 665 · Adreno 610 · 2019 Entry-Level Phone)

- **Xendroid+ `0.3.1` (ARMv8.2):** **Crashes immediately on launch** when loading `libe.so` due to unsupported ARMv8.2 instructions on Cortex-A73/A53.
- **Xenolith `v0.1-beta` (ARMv8.0 + outlined atomics):** Launches cleanly and runs **77+ titles with 0 faults**:

| Game | Driver | Frame Rate | Notes |
|---|---|---:|---|
| **Dreamcast Collection** | System Vendor | **54.7 fps** | 0 faults |
| **Midway Arcade Origins** | Turnip K11 R8 | **53.9 fps** | 39.1 fps Vendor, 0 faults |
| **Watchmen: The End Is Nigh** | System Vendor | **40.0 fps** | Smooth 3D beat-'em-up, 0 faults |
| **Rayman Origins** | Turnip K11 R8 | **35.8 fps** | 32.9 fps Vendor, crisp HD 2D, 0 faults |
| **Tenchu Z** | System Vendor | **30.0 fps** | Locked 30 fps 3D stealth, 0 faults |
| **Nickelodeon TMNT** | Turnip K11 R8 | **23.8 fps** | 19.4 fps Vendor, 3D action, 0 faults |
| **GTA: San Andreas (Xbox 360)** | System Vendor | **23.1 fps** | Open-world 3D on a 2019 SD665! |

---

## Recommended GPU Drivers by Device

| Device / GPU | Recommended Default | When to Switch Drivers |
|---|---|---|
| **Adreno 8xx (Odin 3)** | **Qualcomm System (Vendor)** | **Turnip mainline v32 (`TU_DEBUG=sysmem`)** for *Space Marine* (+119%), *Rise of the Tomb Raider* (+18%), *Skyrim* (+9.5%). |
| **Adreno 650 (RP5)** | **Qualcomm System (Vendor)** | **MrPurple666 Turnip T30** for *Fallout: NV* (+59% + lighting fix), *Forza Horizon* (20–21 fps), *RDR* (14.3 fps); **Turnip K11 R8** for *CoD 4* (34.9 fps) and *Gears 1* (18 fps). |
| **Mali-G615 (POCO X6 Pro)** | **Arm Mali System (r44p1)** | Keep System Mali — **avoid PanVK** (unstable on Valhall/5th Gen). |
| **Adreno 610 (Mi A3 / SD665)** | **Turnip K11 R8** | Better FPS and avoids `DEVICE_LOST`; use System Vendor for *Batman: The Telltale Series*. |

---

## Requirements & Installation

- **OS:** Android 10 or newer (API 29+)
- **CPU:** 64-bit ARM (`arm64-v8a`, **ARMv8.0+ supported**)
- **GPU:** Vulkan-capable GPU (Adreno 6xx/7xx/8xx, Turnip, or Arm Mali)
- **Games:** Your own legally dumped Xbox 360 titles (`.iso`, `.zar`, or GOD packages)

### Installing & Upgrading
1. Download `Xenolith-v0.1-beta.apk` from the **[Releases](https://github.com/dfdx047/Xenolith/releases)** page.
2. Install the APK on your Android device (coexists cleanly alongside Xendroid+ — different package ID `dev.dfd.xenolith`).
3. Open Xenolith, grant storage access, and select your Xbox 360 games folder.
4. **Upgrading to future versions (`v0.2`, `v0.3`, ...):** Simply install the newer Xenolith APK directly over your existing installation — all saves, profiles, drivers, and settings are preserved automatically.

### External Frontend Launch Intent
External frontends (such as ES-DE, Daijishō, or Beacon) can launch a game directly in `dev.dfd.xenolith` using:
- Action: `dev.dfd.xenolith.action.LAUNCH_GAME` (legacy alias `xendroid.intent.action.xendroid` remains supported)
- Activity: `dev.dfd.xenolith/dev.dfd.xenolith.EmulatorHostActivity`
- Extra or Data URI: `game_uri` (string URI) or `Intent.data` pointing to the game file/document.

---

## Building from Source

Requires JDK 21, Android SDK (API 35), NDK `29.0.14206865`, and the SPIR-V shader toolchain (see [BUILD.md](BUILD.md)):

```sh
./gradlew :app:assembleRelease
```

To sign a release build with your own keystore, place `keystore/signing.properties` (gitignored) or export `XENOLITH_KEYSTORE_PATH`, `XENOLITH_KEYSTORE_PASSWORD`, `XENOLITH_KEY_ALIAS`, and `XENOLITH_KEY_PASSWORD`.

---

## Credits & Acknowledgments

Xenolith stands on the shoulders of extraordinary open-source projects and developers:

- **[Xenia](https://github.com/xenia-project/xenia)** & **[Xenia Canary](https://github.com/xenia-canary/xenia-canary)** — the core Xbox 360 research emulator.
- **[XenDroid](https://github.com/rfandango/XenDroid)** by **[rfandango](https://github.com/rfandango)** — the original Android port of Xenia.
- **[Xendroid+](https://github.com/phforner0/Xendroid-Plus)** by **[phforner0](https://github.com/phforner0)** — the upstream Android fork and Compose frontend on which Xenolith is built.
- **Mesa / Turnip / Freedreno & Community Driver Maintainers** — K11MCH1, MrPurple666, AdrenoTools, and Mesa developers.
- **Metadata & Third-Party Components** — [x360db](https://github.com/xenia-manager/x360db), Snapdragon GSR (SGSR1), ZeroFG, Win-FG, LSFG, and all libraries listed in [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).
- **Xenolith Fork, GPU Quirks, ARMv8.0 Port, UI Polish & Benchmarks** — **[dfdx047](https://github.com/dfdx047)**.

---

## License & Legal

Xenolith's own code is licensed under the **[GNU Affero General Public License v3.0 or later](LICENSE)**, preserving full AGPL-3.0 compliance with upstream Xendroid+. Code originating from Xenia, XenDroid, and third-party components retains its respective licenses (see [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)).

Xenolith is a non-commercial open-source project for research, preservation, and performance engineering. It is not affiliated with or endorsed by Microsoft Corporation; Xbox and Xbox 360 are registered trademarks of Microsoft Corporation. **No games, ROMs, firmware, keys, or copyrighted assets are included or distributed.**
