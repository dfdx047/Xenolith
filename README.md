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

Built on **128 commits over upstream** (**63 new commits in `v0.2-beta`**) and verified across **50/50 Top 50 titles + 121 extra titles (733+ visually audited hardware runs)** on four distinct mobile GPUs (**Adreno 830**, **Adreno 650**, **Mali-G615**, and **Adreno 610**) with **46 built-in curated profiles**, Xenolith delivers locked frame pacing, major AAA compatibility unlocks (*GTA V*, *Far Cry 3*, *FIFA 17/18*, *PES 2017/2018*, *Watch Dogs*, *Skyrim*, *AC IV*), dramatic power/thermal reductions, broad ARMv8.0 support, and a completely redesigned adaptive UI.

> [!NOTE]
> **Current version: `v0.2-beta` (`versionCode 200`).** Official builds ship as a signed, R8-minified **Release APK (~25 MB)** sharing the permanent package ID `dev.dfd.xenolith` and release key. It installs cleanly **right on top** of `v0.1-beta` without uninstalling or losing saves, profiles, drivers, or settings.

---

## Interface, New Options & Gameplay Showcase

### Landscape Launcher & New Settings Experience (Handhelds & Tablets)

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-library.png" alt="Xenolith v0.2-beta Landscape Library" width="90%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-settings.png" alt="Adaptive List-Detail Settings" width="48%">
  <img src="docs/assets/screenshots/ui-landscape-settings-graphics.png" alt="Graphics Settings with Smart 30 FPS Lock" width="48%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-theme-picker.png" alt="Custom Theme Color Picker with WCAG AA Contrast" width="48%">
  <img src="docs/assets/screenshots/ui-landscape-system-cache.png" alt="Expanded LRU Cache Budget" width="48%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-game-details.png" alt="Redesigned Game Details Hub" width="48%">
  <img src="docs/assets/screenshots/ui-landscape-pergame.png" alt="Per-Game Settings Override Banner" width="48%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-logs.png" alt="One-Tap Sanitized Diagnostic Log Export" width="48%">
  <img src="docs/assets/screenshots/ui-landscape-about.png" alt="Redesigned About Screen (0.2-beta)" width="48%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-drivers.png" alt="Xenolith GPU Drivers Manager" width="60%">
</p>

### In-Game Glass Menu & Lean Performance HUD

<p align="center">
  <img src="docs/assets/screenshots/ui-ingame-menu-glass.png" alt="In-Game Menu with Live Look and Liquid Glass" width="48%">
  <img src="docs/assets/screenshots/ui-ingame-hud-menu.png" alt="Individual HUD Metric Toggles" width="48%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/ui-ingame-hud-lean.png" alt="Lean Performance HUD Live Over PES 2018" width="80%">
</p>

### Portrait Interface (Smartphones)

<p align="center">
  <img src="docs/assets/screenshots/ui-portrait-library.png" alt="Xenolith Portrait Library" width="31%">
  &nbsp;&nbsp;
  <img src="docs/assets/screenshots/ui-portrait-settings.png" alt="Xenolith Portrait Settings" width="31%">
  &nbsp;&nbsp;
  <img src="docs/assets/screenshots/ui-portrait-drivers.png" alt="Xenolith Portrait Drivers" width="31%">
</p>

### Visual & Performance Fixes — Before (Xendroid+) vs After (Xenolith)

<p align="center">
  <img src="docs/assets/screenshots/compare-halo-reach.png" alt="Halo Reach Before vs After" width="95%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/compare-rottr.png" alt="Rise of the Tomb Raider Before vs After" width="95%">
</p>

### In-Game Captures (`v0.2-beta` & `v0.1-beta`)

<p align="center">
  <img src="docs/assets/screenshots/game-gtav.png" alt="Grand Theft Auto V in Los Santos" width="32%">
  <img src="docs/assets/screenshots/game-farcry3.png" alt="Far Cry 3 (VdSwap Fix, 30 FPS)" width="32%">
  <img src="docs/assets/screenshots/game-fifa17.png" alt="FIFA 17" width="32%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/game-pes2018-mali.png" alt="PES 2018 on Arm Mali (Fixed Uniforms)" width="32%">
  <img src="docs/assets/screenshots/game-fifa14.png" alt="2014 FIFA World Cup" width="32%">
  <img src="docs/assets/screenshots/game-ac4.png" alt="Assassin's Creed IV: Black Flag on Mali" width="32%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/game-watchdogs.png" alt="Watch Dogs" width="24%">
  <img src="docs/assets/screenshots/game-forza-horizon.png" alt="Forza Horizon" width="24%">
  <img src="docs/assets/screenshots/game-space-marine.png" alt="Warhammer 40,000: Space Marine" width="24%">
  <img src="docs/assets/screenshots/game-dmc4.png" alt="Devil May Cry 4" width="24%">
</p>

---

## Key Highlights in `v0.2-beta`

- **Smart Frame Pacer v3 (30 FPS Lock Without Slowdown):** Locks host presentation at **30.0 FPS** via EWMA fractional nearest-deadline pacing with phase preservation while keeping guest simulation at 100% (60 Hz logic) — cuts Vulkan submissions by **-37% to -75%**, power draw by up to **-55% W** (*Max Payne 3*, *DMC4* `-75%` on Odin 3), and SoC heat by up to **-12 °C** (*CoD: Black Ops*), with 22 validated Smart 30 profiles built into `recommended.json` (46 total profiles).
- **ZeroFG v1.3.0 & Adreno 8xx KGSL Preemption Guard:** Updated vendored ZeroFG frame generation engine to **v1.3.0** (`2d15f6e9`, including Mali `sync_fd == -1` fix) and added KGSL preemption GPU hang protection for Turnip on Adreno 8xx.
- **`VdSwap` Physical Address Fix Unlocks *Far Cry 3*:** Translating `VdSetSystemCommandBufferGpuIdentifierAddress` via `Memory::GetPhysicalAddress` instead of masking `0x1FFFFFFF` unlocks ***Far Cry 3*** from a frame-2 black screen to **30.0 FPS locked** on Odin 3 and RP5 (and menus on Mi A3), plus unblocks *2014 FIFA World Cup* and *Midnight Club: LA*.
- **Arm Mali Uncached Shared Memory Readback + FIFA / PES Quirks:** Added `vulkan_shared_memory_host_visible_uncached` + per-title quirks for **FIFA 14/17/18/19** and **PES 2017/2018**, restoring green pitches/stands and eliminating **100% of black player silhouettes** in *PES 2017* (**43.2 FPS**) and *PES 2018* (**39.4 FPS**) on Mali-G615.
- ***Skyrim* Post-Title Stall Fix & 10 Systemic Kernel/GPU/PPC/VFS Fixes:** Automatic `guest_scheduler = false` quirk for *Skyrim* (**30.0 FPS** on RP5 & POCO, **29.9 FPS** in Helgen on Odin 3), plus LDI LZX decompression, `NtAllocate/FreeEncryptedMemory`, alertable APC/wait-queue fixes, `PM4_EVENT_WRITE_CFL`, `rt_cache_scissor_offset_claims`, *ROTTR* `force_depth_clamp`, FPSCR/`mffs`, and `HostPathEntry` `WriteSync` size updates.
- **Complete UI Overhaul & Cleanup:** Internal migration (`xendroid` → `xenolith`), adaptive tablet list-detail/rail layouts, **Custom Theme Color Picker** with WCAG AA contrast badge, collapsible **Advanced Options**, redesigned Per-Game Details & About screen, localized 3-language help sheets, expanded **LRU cache cap** across all of `compose/cache` (never touching saves), and **one-tap sanitized log export**.
- **In-Game Glass Menu & Lean Performance HUD:** In-game menu syncs live *Look* and *Liquid Glass* over gameplay and hides unavailable rows; lean default HUD (FPS, frame time, CPU, GPU, SoC temp — graph off by default) with individual toggle chips and corrected SoC thermal zone, KGSL GPU load, battery state, and 1s Vulkan submission telemetry.
- **Signed Release Build (~25 MB):** R8-minified & resource-shrunk Release APK (`dev.dfd.xenolith`, `versionCode 200`), cutting download size nearly in half from ~49 MB and installing seamlessly over `v0.1-beta`.

---

## Real-Hardware Benchmarks & Tested Games Matrix (`v0.2-beta`)

All tests below were audited visually from real-device screenshots across **4 mobile GPUs** (`AYN Odin 3` Turnip v32, `Retroid Pocket 5` `vulkan.purple.so` capped `0/0`, `POCO X6 Pro` Arm Mali Vendor, `Xiaomi Mi A3` Adreno 610 Vendor).

### 1. Consolidated `v0.2-beta` Multi-Device Game Matrix (50/50 Top 50 + 121 Extra Titles Audited)

| Game (Title ID) | AYN Odin 3 (Adreno 830 · Turnip v32) | Retroid Pocket 5 (Adreno 650 · `0/0`) | POCO X6 Pro (Mali-G615 · Arm Vendor) | Xiaomi Mi A3 (Adreno 610) |
|---|---|---|---|---|
| ***Grand Theft Auto V*** (`545408A7`) | **29.5–30.1 FPS** (Los Santos / Prologue) | **14.3 FPS** (Vinewood Hills, `0` `DEVICE_LOST`) | **12.8 FPS** (Vinewood Hills, clean Mali) | — *(insufficient storage for 14.5 GB)* |
| ***Far Cry 3*** (`5553088C`) | **30.0 FPS** (jungle, clean post-`VdSwap`) | **30.0 FPS** (gameplay, `0` faults) | **6.1–10.6 FPS** (3D Vaas scene, residual Mali blocks) | **4.3–4.4 FPS** (clean menus post-`VdSwap`) |
| ***Assassin's Creed IV: Black Flag*** (`555308C2`) | **47.4 FPS** (ship deck; *black stripe bug on 8 Elite*) | **13.6 FPS** (`>350s`, `0` `DEVICE_LOST`) | **14.7–15.1 FPS** (ship deck, clean) | **2.8 FPS** (clean 3D menu) |
| ***2014 FIFA World Cup*** (`454109D4`) | **59.9 FPS** (BRA vs ARG, clean) | **33.2–49.7 FPS** (clean match) | **24.2–24.8 FPS** (pitch restored on Mali) | — |
| ***FIFA 17*** (`454109F4`) | **59.9 FPS** (clean lit match) | Ready in test suite | **18.5 FPS** pre-quirk *(Mali quirk active in final APK)* | — |
| ***FIFA 18*** (`454109F8`) | **60.0 FPS** practice / **29.9 FPS** cutscene | — | — | — |
| ***PES 2017*** (`4A3007D1`) | **58.2 FPS** (clean) | **57.3 FPS** (clean, `0` `DEVICE_LOST`) | **43.2 FPS** (100% fixed kits on Mali) | — |
| ***PES 2018*** (`4A3007D3`) | **59.9 FPS** (clean) | **50.7–60.0 FPS** (clean) | **39.4 FPS** (100% fixed kits on Mali) | — |
| ***Forza Horizon 1*** (`4D5309C9`) | **29.8 FPS** (gameplay) | **12.8–13.8 FPS** | **15.5 FPS** (native Mali 4× MSAA) | **3.8 FPS** (3D intro) |
| ***Watch Dogs*** (`555308B7`, Disc 1+2) | **29.9 FPS** (*Maurice* intro / Disc 1+2) | — *(needs Disc 1 space)* | **22.2 FPS** (clean intro on Mali) | 39% install *(storage limit)* |
| ***The Elder Scrolls V: Skyrim*** (`425307E6`) | **29.9 FPS** (Helgen) | **30.0 FPS** (`guest_scheduler=false` quirk) | **30.0–30.1 FPS** (no `0/s` stall) | **29.0 FPS** (quirk OK) |
| ***Red Dead Redemption*** (`5454082B`) | **29.8 FPS** (*Armadillo Station*) | **17.9–18.5 FPS** | **6.6–6.8 FPS** | **1.6 FPS** (3D title) |
| ***Rise of the Tomb Raider*** (`53510823`) | **29.9 FPS** (clean Turnip v32) | **4.2 FPS** (heavy loading) | **11.9–12.9 FPS** (Mali dark tiles) | **1.8 FPS** (title) |
| ***Dante's Inferno*** (`454108CF`) | **60.0 → 29.9 FPS** (Smart 30 v3) | **60.0 → 30.0 FPS** (Smart 30 v3) | **59.8 → 29.9 FPS** (Smart 30 v3) | **22.0 FPS** (3D opening) |
| ***Devil May Cry 4*** (`434307DF`) | **60.0 → 30.0 FPS** (Smart 30 v3) | **58.6 → 30.0 FPS** (Smart 30 v3) | **59.5 → 30.0 FPS** (Smart 30 v3) | **3.2 FPS** (title) |
| ***Mortal Kombat: Komplete*** (`575207FD`) | **59.5 → 30.0 FPS** (Smart 30 v3) | **30.0 FPS** (Smart 30 v3) | **47.1 → 30.0 FPS** (Smart 30 v3) | **8.6 FPS** |
| ***Metal Gear Rising*** (`4B4E080A`) | **60.0 → 30.0 FPS** (Smart 30 v3) | **60.0 → 30.0 FPS** (Smart 30 v3) | **60.0 → 30.0 FPS** (Smart 30 v3) | **2.8 FPS** (3D title) |
| ***Midway Arcade Origins*** (`5752082F`) | **60.0 → 30.0 FPS** (Smart 30 v3) | **30.0 FPS** (**-53%** Vulkan) | **60.0 → 30.0 FPS** (Smart 30 v3) | **49.5 → 30.0 FPS** (**-45%** Vulkan) |
| ***Watchmen: The End Is Nigh*** (`575287EA`) | **118.5 → 29.9 FPS** (**-72%** Vulkan) | **60.0 → 30.0 FPS** (**-53%** Vulkan) | **119.5 → 30.0 FPS** (**-75%** Vulkan) | **~40 FPS** (baseline) |
| ***Rayman Origins*** (`55530884`) | **60.0 → 30.1 FPS** (Smart 30 v3) | **30.0 FPS** (**-54%** Vulkan) | **59.8 → 30.0 FPS** (Smart 30 v3) | **32.2 → 30.3 FPS** (Smart 30 v3) |
| ***Quake 4*** (`415607D1`) | **60.0 FPS** (cutscene) | **59.5 FPS** (cutscene) | **60.0 FPS** (cutscene) | **17.2 FPS** (1st-person gameplay) |
| ***Nickelodeon TMNT*** (`415608FD`) | — | — | — | **19.2–23.8 FPS** (rooftop 3D gameplay) |

### 2. Smart Frame Pacer v3 Efficiency Highlights (30 FPS Presentation Lock at 100% Guest Speed)

| Title | Odin 3 (Turnip v32) | Retroid Pocket 5 (`0/0`) | POCO X6 Pro (Arm Mali) |
|---|---|---|---|
| ***Watchmen: The End Is Nigh*** | `118.5 → 29.9 FPS` (**-72%** Vulkan, **-17% W**) | `60.0 → 30.0 FPS` (**-53%** Vulkan, **-2 °C** SoC) | `119.5 → 30.0 FPS` (**-75%** Vulkan) |
| ***Sonic & All-Stars Racing*** | `118.6 → 30.1 FPS` (**-71%** Vulkan, **-30% W**) | `36.9 → 30.1 FPS` (**-7 pp** CPU, **-1 °C** SoC) | `15.9 FPS` *(no regression <30)* |
| ***Devil May Cry 4*** | `60.0 → 29.9 FPS` (**-75% W** on cathedral/Odin 3) | `58.6 → 29.4–30.0 FPS` (**-42%** Vulkan, **-8 to -13 °C** SoC) | `59.5 → 30.0 FPS` (**-47%** Vulkan, 100% guest) |
| ***Max Payne 3*** | `32.9 → 29.9 FPS` (**-55% W** power draw) | `33.0 → 29.8 FPS` (**-14%** Vulkan) | `32.9 → 29.9 FPS` (100% guest) |
| ***Darksiders*** | `73.6 → 30.0 FPS` (**-57%** Vulkan, **-25% W**) | `60.0 → 30.0 FPS` (**-49%** Vulkan, **-12 pp** GPU) | `60.0 → 30.0 FPS` (**-56%** Vulkan) |
| ***Virtua Tennis 3*** | `60.0 → 30.0 FPS` (**-47%** Vulkan, **-42% W**, SoC `66→38 °C`) | `48.7 → 30.0 FPS` (**-37%** Vulkan, **-5 pp** GPU) | `60.0 → 30.0 FPS` (**-47%** Vulkan, `-2.0 °C` bat) |
| ***007: Quantum of Solace*** | `60.0 → 30.0 FPS` (**-47%** Vulkan, **-33% W**) | `60.0 → 30.0 FPS` (**-49%** Vulkan, **-13 pp** GPU) | `60.0 → 30.0 FPS` (**-47%** Vulkan) |
| ***Call of Juarez: Bound in Blood*** | `60.0 → 30.1 FPS` (**-53%** Vulkan) | `60.0 → 30.0 FPS` (**-56%** Vulkan, **-13 pp** GPU) | `44.5 → 30.1 FPS` (3D canyon) |

### 3. Direct Comparison vs Previous Baseline (Xendroid+ vs Xenolith)

#### AYN Odin 3 (Snapdragon 8 Elite · Adreno 830)
| Game (Identical Gameplay Scene) | Xendroid+ (Previous Baseline) | Xenolith | Verified Gain (FPS · Visual · Hardware) |
|---|---|---|---|
| **Halo: Reach** (*Winter Contingency*) | **13.3–13.7 fps**, GPU **99%**, CPU 338%, RAM 1934 MB — giant yellow/green corruption blocks | **30.0 fps locked**, GPU **81%**, CPU 276%, RAM 1736 MB — **100% clean console image** | **+126% FPS**, **-18 pp GPU**, **-18% CPU**, **-198 MB RAM**, corruption eliminated |
| **Rise of the Tomb Raider** (*Ascension*) | **Flat olive-green screen** (3D world & Lara missing), CPU 253%, GPU 94%, SoC 73 °C, RAM 1766 MB | **Clean snowy mountain + HDR**, **24.2 fps** (Vendor) / **29.9 fps** (Turnip v32), CPU 157–180%, GPU 72–75%, SoC 64 °C, RAM 1411 MB | **Unplayable → clean playable**, **-33% CPU**, **-20 pp GPU**, **-355 MB RAM**, **-8 °C SoC** |
| **Warhammer 40K: Space Marine** | ~13.7 fps (Qualcomm Vendor) | **30.0 fps locked** with built-in **Turnip v32** profile | **+119% FPS** out of the box |
| **Forza Horizon** (Colorado highway) | 30.0 fps, CPU 207%, GPU 80%, SoC 62 °C, RAM 1904 MB | **29.8–30.0 fps locked**, CPU 169%, GPU 79%, SoC 59 °C, RAM 1661 MB | **-18% CPU**, **-243 MB RAM**, **-3 °C SoC** |
| **Crysis 3** (rain deck) | Still stuck at `WELCOME` menu at same timestamp | **30.6–31.2 fps locked** in 3D gameplay | Much faster boot/shader load + stable 31 fps |

#### Retroid Pocket 5 (Snapdragon 865 · Adreno 650) — FPS + Watts & Thermal Efficiency
| Game (Identical Gameplay Scene) | Xendroid+ (GPU 905 MHz) | Xenolith (Standard 630 MHz) | FPS Gain | Power & Thermal Gain |
|---|---:|---:|---:|---|
| **Gears of War** (Marcus's cell) | **6.1 fps** (101 °C GPU, 95 °C CPU) | **15.4–21.9 fps** (66 °C GPU, 82 °C CPU, 7.4 W) | **+152% (2.52×)** | **-35 °C GPU**, -13 °C CPU |
| **Skate 3** (PCU plaza) | **8.8 fps** (**22.2 W**, 87 °C GPU, 95 °C CPU) | **20.4–25.0 fps** (**8.1 W**, 64 °C GPU, 77 °C CPU) | **+132% (2.32×)** | **-64% Watts**, -23 °C GPU |
| **Forza Horizon** (Colorado highway) | **5.2 fps** (**8.5 W**, 76 °C GPU, 81 °C CPU) | **12.0–13.8 fps** (**5.1 W**, 52 °C GPU) *(20–21 fps T30)* | **+131% (2.31×)** | **-40% Watts**, -24 °C GPU |
| **Fallout: New Vegas** (Doc Mitchell) | **4.8 fps** (**7.9 W**, 102 °C GPU, 94 °C CPU) | **9.6–21.1 fps** (**4.5 W**, 60 °C GPU, 72 °C CPU) | **+100% (2.00×)** | **-43% Watts**, **-42 °C GPU** |
| **Red Dead Redemption** (Marston) | **5.5 fps** (7.9 W, 98 °C GPU, 95 °C CPU) | **10.0–18.5 fps** (7.0 W, 66 °C GPU, 87 °C CPU) | **+82% (1.82×)** | **-32 °C GPU** |
| **Left 4 Dead GOTY** (No Mercy roof) | Stuck at *Press Start* + garbled `"PPPP PPP"` font | **29.8 fps locked** in gameplay, crisp text (7.1 W, 60 °C GPU) | **Instant gameplay** | **Font bug fixed** + -28 °C GPU |

#### POCO X6 Pro (Mali-G615) & Xiaomi Mi A3 (Snapdragon 665 / Adreno 610)
- **POCO X6 Pro (Arm Mali r44p1):** Native hardware 4× MSAA in *Forza Horizon 1 & 2* (**+28% to +39% FPS**, `15.3–16.1 fps`), *Gears of War: Judgment* (**+42.6%**, `13.4 fps`), *AC: Brotherhood* (`20.5 fps`), *PES 2017* (`43.2 fps`) & *PES 2018* (`39.4 fps`) with **100% fixed uniforms**, *GTA V* (`12.8 fps`), *Watch Dogs* (`22.2 fps`), *AC IV* (`15.1 fps`), *CoD MW2* (`60.0 fps`), *Max Payne 3* (`33.1 fps`), *Dead Space 2* (`29.9 fps`).
- **Xiaomi Mi A3 (Adreno 610, ARMv8.0):** Xendroid+ `0.3.1` crashes immediately on launch (`libe.so` ARMv8.2); Xenolith boots cleanly and runs **77+ titles** (*Dreamcast Collection* `54.7 fps`, *Midway Arcade* `53.9 → 30.0 fps`, *Watchmen* `40.0 fps`, *Rayman Origins* `35.8 → 30.3 fps`, *Tenchu Z* `30.0 fps`, *Skyrim* `29.0 fps`, *GTA: San Andreas* `23.1 fps`, *TMNT* `23.8 fps`, *Quake 4* `17.2 fps`, *Far Cry 3* menus unblocked at `4.4 fps`).

---

## Roadmap

### `v0.1-beta` — Foundation & Cross-GPU Baseline *(Completed)*
- [x] ARMv8.0 + outlined atomics baseline (restores Snapdragon 665 / older 64-bit SoCs).
- [x] Real Mali GPU 4× MSAA optimization (*Forza Horizon 1 & 2*) + UE3 shader quirks.
- [x] Adreno 8xx/6xx visual & performance fixes (*Halo: Reach*, *Rise of the Tomb Raider*, *Left 4 Dead GOTY*).
- [x] Automatic first-run Xbox profile creation & sign-in, 4 GiB shader LRU cap, permanent `dev.dfd.xenolith` signing & SemVer updater.

### `v0.2-beta` — UI Overhaul, Smart Pacing & AAA Compatibility *(Completed — Current Release)*
- [x] **Smart Frame Pacer v3** (`smart_30fps_lock` without guest slowdown, `-37%` to `-75%` Vulkan submissions, up to `-55%` to `-75%` power) + **46 validated curated profiles**.
- [x] **ZeroFG v1.3.0** + Turnip Adreno 8xx KGSL preemption hang guard.
- [x] **`VdSwap` physical address fix** unlocking *Far Cry 3* (30.0 FPS), *2014 FIFA World Cup*, and *Midnight Club: LA*.
- [x] **Arm Mali uncached shared-memory readback** + quirks fixing *FIFA 14/17/18/19* and *PES 2017/2018* player silhouettes.
- [x] **Skyrim post-title stall quirk** + 10 systemic kernel/GPU/PPC/VFS stability fixes (`day2-sysfix`).
- [x] **Complete UI overhaul:** adaptive tablet/portrait layouts, Custom Theme Color Picker (WCAG AA), collapsible Advanced Options, Per-Game & About redesign, expanded `compose/cache` LRU cap, one-tap sanitized diagnostic logs, In-Game Glass menu, Lean Performance HUD with individual metric toggles & fixed sensors.
- [x] **Full 4-GPU verification:** 50/50 Top 50 + 121 extra titles audited (733 runs) + signed ~25 MB R8 Release APK.

### `v0.3-beta` — Targeted Graphics, Audio & Catalog Expansion *(Planned)*
- [ ] Fix black stripe rendering artifacts in Ubisoft titles (*Assassin's Creed* series) on Snapdragon 8 Elite (Adreno 830 / Turnip v32).
- [ ] Fix **Issue #4** (*Resident Evil Revelations 2*): low-latency Android audio buffer depth regression when *Adaptive audio buffer* is enabled.
- [ ] Investigate Arm Mali proprietary driver artifacts (*Far Cry 3* residual black background blocks, *Rise of the Tomb Raider* dark tiles).
- [ ] Investigate cross-driver 3D-black rendering (*Saints Row: The Third*, *L.A. Noire*, *Shift 2: Unleashed*, *Test Drive: Ferrari Racing Legends*) and *Halo: CE Anniversary* grey geometry.
- [ ] Investigate guest crashes in *Metro 2033* (`0x8291DF68`) and *Borderlands: GOTY* (`XThread000A`).
- [ ] Validate **Smart Frame Pacer v3 Batch 14** (*Apache: Air Assault*, *Top Gun: Hard Lock*, *Supreme Commander 2*, *ShellShock 2*) and expand testing across the remaining 156 titles in the archive.

### `v1.0` — Stable Milestone *(Future)*
- [ ] Broad AAA stability across Adreno, Turnip, and Arm Mali GPUs.
- [ ] Refined controller & on-screen touch layout customization.
- [ ] Production-ready stable in-app update channel and community profile sharing.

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
1. Download `Xenolith-v0.2-beta.apk` (~25 MB signed Release APK) from the **[Releases](https://github.com/dfdx047/Xenolith/releases)** page.
2. **New install:** Install the APK on your Android device (coexists cleanly alongside Xendroid+ — distinct package ID `dev.dfd.xenolith`), grant storage access, and select your Xbox 360 games folder.
3. **Upgrading from `v0.1-beta`:** Simply install `Xenolith-v0.2-beta.apk` **directly over `v0.1-beta`** — all saves, profiles, drivers, and settings are migrated and preserved automatically.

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
- **Xenolith Fork, GPU Quirks, ARMv8.0 Port, UI Overhaul & Benchmarks** — **[dfdx047](https://github.com/dfdx047)**.

---

## How to Credit

If you fork, redistribute, or reuse code authored by **DFD (dfdx047)** from Xenolith, keep [LICENSE](LICENSE), [NOTICE](NOTICE), [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md), the copyright/SPDX headers in files authored by **DFD (dfdx047)**, and the attribution in the **About** screen (AGPLv3 **Section 7(b)** additional term for DFD (dfdx047)'s contributions only — see [NOTICE](NOTICE)), crediting **DFD (dfdx047)** ([https://github.com/dfdx047/Xenolith](https://github.com/dfdx047/Xenolith)) alongside **Xendroid+** (`phforner0`), **XenDroid**, **Xenia**, and all upstream contributors.

## License & Legal

Xenolith's own code is licensed under the **[GNU Affero General Public License v3.0 or later](LICENSE)**, preserving full AGPL-3.0 compliance with upstream Xendroid+. Code originating from Xenia, XenDroid, and third-party components retains its respective licenses (see [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)).

Xenolith is a non-commercial open-source project for research, preservation, and performance engineering. It is not affiliated with or endorsed by Microsoft Corporation; Xbox and Xbox 360 are registered trademarks of Microsoft Corporation. **No games, ROMs, firmware, keys, or copyrighted assets are included or distributed.**
