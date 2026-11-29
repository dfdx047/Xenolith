# Changelog (English)

<p align="center">
  <b>🇺🇸 English</b> · <a href="CHANGELOG.pt-BR.md">🇧🇷 Português (Brasil)</a> · <a href="CHANGELOG.es.md">🇪🇸 Español</a>
</p>

All notable changes to **Xenolith** are documented in this file.

---

## `v0.1-beta` — 2026-11-29 (First Public Beta Release)

**Package ID:** `dev.dfd.xenolith` · **Version Code:** `100` · **ABI:** `arm64-v8a` (`ARMv8.0+`) · **Min SDK:** Android 10 (API 29)  
**Upgrade Guarantee:** Permanently signed with Xenolith's release keystore (`dev.dfd.xenolith`, `versionCode 100`). All future versions (`v0.2`, `v0.3`, `v1.0`...) will install cleanly directly over `v0.1-beta` without losing saves, profiles, drivers, or settings.

### GPU, Rendering & Performance
- **Adreno 8xx / 6xx Rendering & Performance Overhaul:**
  - Fixed massive yellow/green corruption blocks in **Halo: Reach** while jumping from **13.3 fps → 30.0 fps locked** on Odin 3 (-18 pp GPU, -18% CPU, -198 MB RAM).
  - Fixed flat olive-green screen in **Rise of the Tomb Raider**, restoring full 3D HDR snowy mountain rendering (**24.2 fps Vendor / 28.6 fps Turnip v32**, -33% CPU, -20 pp GPU, -355 MB RAM, -8 °C SoC).
  - Fixed garbled `"PPPP PPP"` text rendering in **Left 4 Dead GOTY** while delivering **29.8–30.0 fps locked** and instant boot.
  - Built-in **Turnip v32** profile for **Warhammer 40,000: Space Marine**, raising performance from **13.7 fps → 30.0 fps locked (+119%)**.
  - Achieved **+114% average FPS gain** on **Retroid Pocket 5 (Adreno 650)** with **24 °C–42 °C lower GPU temperatures** and **40%–64% lower power draw** (*Gears of War* +152%, *Skate 3* +132% at -64% W, *Forza Horizon* +131% at -40% W, *Fallout: New Vegas* +100% at -42 °C GPU).
- **Arm Mali GPU Optimization (POCO X6 Pro / Mali-G615):**
  - Added **native hardware 4× MSAA** path on Mali for **Forza Horizon 1 & 2** (**+28% to +39% FPS**, 11–12 → 15.3–16.1 fps) with identical visual quality and 0 faults.
  - Added A/B-verified per-game shader/shadow quirks for **Assassin's Creed: Brotherhood** (+10.8% → 20.5 fps), **Gears of War: Judgment** (+42.6% vs baseline → 13.4 fps), and **Batman: Arkham Asylum** (+8.8% → 18.6 fps).
- **ARMv8.0 Compatibility + Outlined Atomics:**
  - Compiled core with ARMv8.0 baseline and outlined atomics so older 64-bit devices like **Xiaomi Mi A3 (Snapdragon 665 / Adreno 610)** boot cleanly and run **77+ games with 0 faults** (where ARMv8.2 builds crash immediately on startup in `libe.so`).

### Kernel, VFS & Storage
- Fixed `cache0`/`cache1` utility-drive mounting (`XMountUtilityDrive`) and switched utility-drive cache header writes to atomic commits to prevent corruption on abrupt shutdowns.
- Fixed contextless I/O completion routine queuing to eliminate loading stalls.
- Fixed guest `security_info` pointer in `XexLoadImageHeaders`.
- Added **4 GiB automatic LRU shader cache cap** (`ShaderCaches.trimToBudget()`) executed on app startup — prevents runaway storage growth without ever touching saves or `cache0`/`cache1`.
- Fixed AAudio legal-screen hang and improved audio stability across AAudio / OpenSL ES.

### Interface, UX & Release Infrastructure
- **Redesigned Main Showcase (Landscape & Portrait):** Moved the **Play** button next to the title on the opposite side and compacted game metadata (studio, year, format, driver, play time) into a clean, zero-clipping layout across both handhelds and smartphones.
- **Compact GPU Drivers Screen:** Cleaned up portrait and landscape spacing and collapsed long descriptions into `?` help buttons.
- **Automatic First-Run Xbox Profile:** Automatically creates and signs in a default gamer profile on first launch, eliminating `"NOT SIGNED IN"` blocks out of the box.
- **Compose Overhead Reduction:** Lowered per-frame UI overhead in Jetpack Compose.
- **Upgrade-Safe Release Pipeline & In-App Updater:** Permanent `dev.dfd.xenolith` signing setup + SemVer tag support (`v0.1-beta` → `v0.2`+) in the built-in updater.
- **Quality Verification:** 681+ unit tests passing (`:app:testDebugUnitTest`) and 555+ visually audited hardware runs across 4 mobile GPUs.
