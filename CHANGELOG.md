# Changelog (English)

<p align="center">
  <b>🇺🇸 English</b> · <a href="CHANGELOG.pt-BR.md">🇧🇷 Português (Brasil)</a> · <a href="CHANGELOG.es.md">🇪🇸 Español</a>
</p>

All notable changes to **Xenolith** are documented in this file.

---

## `v0.2-beta` — 2026-12-13 (UI Overhaul, Smart Frame Pacer v3 & AAA Compatibility)

**Package ID:** `dev.dfd.xenolith` · **Version Code:** `200` · **ABI:** `arm64-v8a` (`ARMv8.0+`) · **Min SDK:** Android 10 (API 29)  
**Release APK:** ~25 MB signed R8-minified Release APK (`Xenolith-v0.2-beta.apk`) — installs cleanly directly over `v0.1-beta` without losing saves, profiles, drivers, or settings.  
**Scope:** **63 commits** on top of `v0.1-beta` (**128 commits** total over upstream), verified across **50/50 Top 50 titles** + **121 extra titles** (**733 visually audited runs**) on **4 mobile GPUs** and **46 built-in curated profiles** (`recommended.json`).

### Performance & Frame Generation
- **Smart Frame Pacer v3 (`77bede154`, `c251101aa`, `be0c85524`):**
  - Added smart **30 FPS presentation lock without guest slowdown** (`GPU|smart_30fps_lock` and in-game menu `FPS_LIMIT` / *30 FPS stable* toggle): keeps guest simulation at 100% speed (60 Hz logic) while EWMA fractional nearest-deadline pacing with phase preservation across bursty `16.7 / 33.3 ms` swaps delivers locked **30.0 FPS** output.
  - Reduces Vulkan submissions by **-37% to -75%**, cuts power draw by up to **-55% W** (*Max Payne 3*, *Devil May Cry 4* `-75%` on Odin 3), and lowers SoC temperatures by up to **-12 °C** (*Call of Duty: Black Ops*), with zero regression on sub-30 FPS titles.
- **ZeroFG v1.3.0 & Turnip Adreno 8xx Preemption Guard (`beceeca6f`):**
  - Updated vendored **ZeroFG** frame generation engine to **v1.3.0** (`2d15f6e9`, including Mali already-signaled `sync_fd == -1` fix) and added a KGSL preemption GPU hang guard for Turnip on Adreno 8xx.

### GPU, Kernel, CPU/PPC & VFS Fixes
- **`VdSwap` Physical Address Fix Unlocks *Far Cry 3* (`eb2d138cd`):**
  - Fixed `VdSwap` masking `VdSetSystemCommandBufferGpuIdentifierAddress` with `0x1FFFFFFF` instead of translating via `Memory::GetPhysicalAddress` (which corrupted lock-free job queues at `0xE0000000`). Unlocks ***Far Cry 3*** from a frame-2 black screen deadlock to **30.0 FPS locked** on Odin 3 and Retroid Pocket 5 (and unblocks Mi A3 menus), while also resolving data faults in *2014 FIFA World Cup* and *Midnight Club: LA*.
- **Arm Mali Uncached Shared Memory Readback + EA Sports & Konami PES Quirks (`d2278f627`, `a1209481d`):**
  - Added `vulkan_shared_memory_host_visible_uncached` for proprietary Arm Mali drivers that do not expose `HOST_CACHED`, paired with per-title quirks (`readback_resolve_uma_read_watch = false`) for ***2014 FIFA World Cup***, ***FIFA 17***, ***FIFA 18***, ***FIFA 19***, ***PES 2017***, and ***PES 2018***.
  - Restores green pitches and stadium stands in FIFA on Mali and eliminates **100% of black player silhouettes** in *PES 2017* (**43.2 FPS**) and *PES 2018* (**39.4 FPS**) on POCO X6 Pro.
- ***The Elder Scrolls V: Skyrim* Post-Title Stall Fix (`5c211290f`):**
  - Automatic `guest_scheduler = false` quirk for `425307E6`, eliminating the `0/s` post-title freeze (**30.0 FPS** on RP5 and POCO; **29.9 FPS** in Helgen on Odin 3).
- **Systemic Stability Package (`day2-sysfix`, 10 commits):**
  - **Kernel:** LDI LZX decompression exports from Xenia Canary (`00dc5c8b7`), `NtAllocateEncryptedMemory` / `NtFreeEncryptedMemory` fixes (`6c6d874e6`), cooperative wait-queue & alertable APC fixes (`8dcbbbe3c`), ANSI string conversion & `MmQueryStatistics` fixes (`875166d9f`), and clean `XamCacheOpenFile` / `XamCacheCloseFile` stubs (`473e5a59d`).
  - **GPU:** `PM4_EVENT_WRITE_CFL` handled as `EVENT_WRITE_SHD` fence write (`00dc1d765`), `rt_cache_scissor_offset_claims` (`0ce194f65`), and `force_depth_clamp` quirk for *Rise of the Tomb Raider* (`7a4215c1c`).
  - **CPU/PPC & VFS:** FPSCR summary bits & `mffs` upper word (`5e765aef8`), low thread priority pause hint `or r1,r1,r1` (`8a4b48dbf`), and updated `HostPathEntry` file size after `WriteSync` (`2770e4441`).
- **46 Validated Built-In Profiles (`recommended.json`):** Expanded to **46 real-hardware validated profiles** (including 22 Smart 30 v3 profiles plus Turnip v32, Mali, and compatibility profiles).

### Complete UI Overhaul, In-Game Menu & Lean Performance HUD
- **Full Xenolith UI Rebrand & Cleanup (`4fd62aa84`, `480d2344e`, `28482eeff`, `92d761a7a`):**
  - Renamed internal symbols (`xendroid` → `xenolith`) with seamless automatic data migration, removed the redundant "All Options" screen and global Player/Developer switch in favor of collapsible **Advanced Options** (`b689d3236`), and pruned 939 lines of dead legacy code plus desktop-only options.
- **Custom Theme Color Picker with WCAG AA Contrast (`788310a9c`):**
  - Added manual hue/saturation custom solid theme picker with live WCAG AA contrast ratio badge.
- **Adaptive Tablet, Portrait & Fullscreen Insets (`6286048aa`, `68b497227`, `61852b453`, `0083dd835`):**
  - Added adaptive 7:5 / 16:10 tablet list-detail and rail layouts, tablet Xbox Live game showcase, adaptive option rows, and proper status-bar / display-cutout insets while keeping gameplay fullscreen.
- **Redesigned Per-Game Details, About Screen, Onboarding & Help (`1e02e8a43`, `add720184`, `a1614b83b`, `d1ad8d79d`):**
  - Redesigned Per-Game Settings and About screens, added storage permission rationale with auto-opening folder picker, and localized all option summaries and detailed help sheets across English, Portuguese (BR), and Spanish.
- **Expanded LRU Cache Cap & One-Tap Sanitized Log Export (`9febe82ec`, `5e690add2`, `1f9bfe138`):**
  - Expanded configurable LRU cache budget across all of `compose/cache` (utility drive, shaders, and modules) without ever touching saves/profiles/DLCs, added one-tap sanitized diagnostic log sharing with debug-only dev flags, and virtualized `MissingGamesScreen` with `LazyColumn` + border bitmap crash guard.
- **In-Game Menu Overhaul (`0998518dd`, `684fac74b`):**
  - Live theme *Look* and *Liquid Glass* sync in `:emu`, dropped redundant/non-persistent rows, and dynamically hides unavailable actions (external display, sustained performance, unimported LSFG controls).
- **Lean Performance HUD & Fixed Hardware Telemetry (`abd5858d9`..`7d0d24ea4`):**
  - Streamlined default HUD (FPS, frame time, CPU, GPU, SoC temperature — graph disabled by default) with individual toggle chips per metric, plus accurate SoC thermal zone selection (never battery-charge zone), KGSL GPU load window share, full/plugged-in battery state, and 1-second Vulkan submission rate.

### Known Limitations (Tracked for `v0.3-beta`)
- Black stripe artifacts in Ubisoft titles (*Assassin's Creed* series) on Snapdragon 8 Elite (Adreno 830 / Turnip v32).
- Issue #4 (*Resident Evil Revelations 2*): increasing *Audio buffer depth* while *Adaptive audio buffer* is enabled can yield a smaller low-latency Android buffer on some devices (workaround: set depth = `4`, disable *Adaptive audio buffer*, or use `opensles`).
- Residual black background blocks on Arm Mali in *Far Cry 3* and dark tiles on Mali in *Rise of the Tomb Raider* (clean on Turnip/Adreno).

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
