# Game-specific settings (per-game configs)

Some titles need configuration overrides to run correctly. Keep these out of the
global config — most of them cost performance or change behavior that other
titles don't want — and use the emulator's per-game config mechanism instead.

## How per-game configs work

- Path: `<storage_root>/config/<TITLEID>.config.toml`
  (on Android: `/sdcard/Android/data/<package>/files/xendroid/config/`)
- Loaded automatically when a title launches, *after* the global
  `xenia-canary.config.toml`, so its values override the global ones
  (`src/xenia/emulator.cc` → `config::LoadGameConfig`,
  `src/xenia/config.cc` → `ReadGameConfig`).
- Keys are looked up as `category.name`, so the section header is **required**.
  A bare `clear_memory_page_state = true` without `[GPU]` is silently ignored.
- The title ID is the 8-hex-digit uppercase ID shown in `xe.log` at launch
  (`Title ID: XXXXXXXX`); it is also the title's folder name under `content/`.

Example (adb):

```sh
adb shell 'mkdir -p /sdcard/Android/data/composee.free/files/compose/config'
adb push 544307D5.config.toml /sdcard/Android/data/composee.free/files/compose/config/
```

## Known title requirements

### Ninja Gaiden 2 — `544307D5`

`config/544307D5.config.toml`:

```toml
[GPU]
clear_memory_page_state = true
depth_float24_convert_in_pixel_shader = true
```

- `clear_memory_page_state = true` — fixes missing/broken **character models**.
  This is the documented workaround for Team Ninja titles (the engine reads
  back GPU-written memory; the page-state refresh makes those writes visible).
  Costs a per-frame page-state pass, so don't enable it globally.
- `depth_float24_convert_in_pixel_shader = true` — prevents **GPU hangs →
  device-loss crashes** on Adreno/kgsl (observed on Adreno 830 + Turnip:
  `kgsl ... Fault id:2`, "gpu fault threshold exceeded" in dmesg, then
  `VK_ERROR_DEVICE_LOST` at the swap submission). The default float24↔float32
  host-depth transfer machinery faults the GPU; converting depth in the draw
  pixel shaders bypasses it. Verified 2026-06-12: with both flags NG2 is fully
  playable (the separate job-system freeze was a code fix — FIFO semaphore,
  commit 5b4113562).

### Fable II — `4D5307F1`

No special configuration needed (as of 2026-06-13). The title previously
black-screened at boot and then crashed at several later stages — all of it
was emulator bugs, fixed in the six-commit series ending at the
`movi(VReg2D)` JIT fix: lost `NtReadFile` completion APCs on POSIX hosts
(VFS manifest read never finished), a pause-path deadlock that swallowed
guest crash dumps, a physical-allocator alignment check testing the wrong
address space (every 32KB-aligned E0 allocation failed), a thread-exit
lifetime race (FORTIFY abort on the game's short-lived bank loader threads),
and an a64 JIT vector-constant encoding bug (uncaught Xbyak error on select
masks). Each was general — no Fable-specific hacks shipped.

**Recommended global setting**: `mount_cache = true` (the game can use the
cache partition for its streaming installer; upstream desktop default since
2024-08, Android fork defaults `false`). Also keep `gpu_allow_invalid_fetch_constants = true`.

**Per-game** `config/4D5307F1.config.toml` (best-known as of 2026-06-13):

```toml
[Vulkan]
vulkan_depth_unorm24 = false
```

> **Section header must match the cvar's CATEGORY, not always `[GPU]`.** Per-game
> keys are looked up as `category.name` (`config.cc` `ReadGameConfig`).
> `vulkan_depth_unorm24` is category `Vulkan` → `[Vulkan]`; `clear_memory_page_state`
> etc. are `GPU` → `[GPU]`. A wrong section silently no-ops (the symptom: the
> per-game value is ignored and the global default stands).

- `vulkan_depth_unorm24 = false` forces the float32 depth-emulation path
  instead of native `D24_UNORM_S8_UINT`. This gives the best overall result so
  far on Adreno 830 + Turnip (other geometry/stability improved). It's kept
  per-game on purpose — forcing it globally risks the known float32-depth fault
  on other titles. (This cvar is read at GPU init; it was made per-game-applicable
  by reading it live in `VulkanRenderTargetCache::depth_unorm24_vulkan_format_supported()`
  — the per-game config loads before any guest depth render target is created.)

**Required title patch** `patches/4D5307F1.patch.toml` (ships in the repo;
deploy to `<storage_root>/patches/`):

- Fixes an **intermittent crash during disc streaming** (loading screens). A
  lock-free streaming-deserializer pool checks emptiness via its `count` word
  (`obj+0x138`) instead of the list `head` (`obj+0x16C`); under the fork's true
  8-core concurrency the two desync (`count!=0`, `head==NULL`), the guard
  passes, and `0x82C9F12C` dereferences a null head. The patch changes that one
  guard load to read `head` so the engine's already-handled "pool empty / retry"
  path runs instead. (Reverse-engineered from the guest dump; root cause is the
  360's coarser scheduling + stronger store ordering masking the race.)
- **Patch-system requirements** (so it actually loads): filename must match
  `^[A-Fa-f0-9]{8}.*\.patch\.toml$` — i.e. `4D5307F1.patch.toml` (a bare
  `.patch` extension is silently rejected, "incorrect filename", 0 titles
  loaded). It also needs the module hash (`4145F96D2DEE2AB5`) to match the one
  in the `.toml`. `apply_patches` defaults to `true`. Confirm via the log:
  `PatchDB: Loaded patches for 1 titles` + `Patcher: Applying patch for: Fable II(4D5307F1)`.

**Known remaining issues** (as of 2026-06-13):
- **Missing ground/floor geometry** (UNRESOLVED): the terrain renders see-through
  on the Vulkan backend. Confirmed *not* occlusion/readback (draws are issued,
  ~3.4M, but the ground writes nothing). The `nolrz` experiment proved the
  **precise per-fragment depth test** is the culprit (disabling Turnip LRZ made
  *more* geometry vanish, i.e. LRZ was masking part of the bug) — a reversed-Z +
  float24-precision issue. No documented Vulkan ground fix exists anywhere (even
  the dedicated just-harry femtofork: "ground transparent on Vulkan regardless").
  Do NOT bother with: `readback_resolve`, `readback_memexport`, `occlusion_query`,
  `depth_float24_round`, `render_target_path_vulkan=fsi` (Turnip lacks the feature
  → silent fallback), or `turnip_debug=nolrz` (makes it worse). The remaining
  lead is a code fix: quantize the color-pass shader depth to guest 20e4 float24.
- **Intermittent loading-screen crash** during heavy disc streaming
  (`XFileSectorInformation` flood): guest null-object derefs (atomic spinlock /
  type-dispatch on a near-null object) across engine threads. Pre-existing,
  not driver-related. A guest call-stack was added to the crash dump
  (`emulator.cc`) to identify the null source on the next occurrence.
- Dialogue audio cutoffs (matches upstream compat #74).

> **Caveat: `mount_*` cvars cannot be set per-game.** Cache/scratch/MU devices
> are registered during emulator setup (`xendroid_emu.cpp`, right after
> `Emulator::Setup`), which happens *before* the title launch loads
> `config/<TITLEID>.config.toml` — a per-game override is read too late.

## Device/driver-level notes (global config, not per-game)

These belong in the device's global config because they are properties of the
GPU/driver, not of a title:

- `vulkan_mid_frame_submission_draws` — split long frames into multiple queue
  submissions every N draws. On kgsl-based Adreno devices this prevents
  GPU-idle bubbles on heavy frames (e.g. `1300` on AYN Odin3 / Adreno 830
  locks Forza titles from 20 to 30 fps). `0` (default) disables splitting.
- `depth_float24_convert_in_pixel_shader = true` can also be set globally on
  devices whose driver faults in the float32-depth transfer path regardless of
  title (seen on Retroid Pocket 5 / Adreno 650).
- `vulkan_dynamic_constant_buffers` must stay `false` (the default) on
  Qualcomm proprietary drivers — pixel shaders read zeros through
  dynamic-offset uniform descriptors (a650/a740/a830 blobs). Turnip handles it
  and may opt in for the small binding-update win.

## Sprint-verified built-in quirks & driver findings (Xenolith `e944cb8d4`, 2026-11-27)

The following title quirks are now **built into `game_quirks.cc`** (applied automatically at per-game-config priority — no manual `.config.toml` needed) and paired with curated entries in `app/src/main/assets/settings-profiles/recommended.json`:

- **Forza Horizon (`4D5309C9`) & Forza Horizon 2 (`4D530AA4`) on Arm Mali**:
  `vulkan_msaa_4x_as_2x2 = false` (scoped to `IsMali` only). Native hardware 4x MSAA avoids the 2560×1024 4× fragment cost on Mali-G615, lifting Forza Horizon gameplay from **13.0 → 16.1 fps (+23.8%)** with 0 faults and identical image. Do **not** set globally on Mali (tested A/B across 7 titles: regresses Mortal Kombat by -13% and crashes Halo: Reach).
- **Forza Horizon (`4D5309C9`) on Adreno 6xx and older**:
  `msaa_4x_as_2x = true` (`IsAdrenoBelow700`). Lifts Retroid Pocket 5 (Adreno 650, capped) gameplay from **8.7 → 11.0–12.0 fps** with no visible degradation at 1080p.
- **Assassin's Creed: Brotherhood (`5553085D`), Batman: Arkham Asylum (`534307F6`), Gears of War: Judgment (`4D530A26`)**:
  `alu_round_toward_zero = false`, `spirv_vs_relaxed_math = 1`, `spirv_ps_relaxed_math = 1`, `spirv_texture_implicit_lod = true`, `vulkan_depth_4x_as_1x = true`, `vulkan_samples_as_pixels_simple_ps = true`. Verified A/B on POCO X6 Pro (Mali-G615):
  - AC: Brotherhood: **18.3 → 20.5 fps (+12.0%)**, 0 faults, clean image.
  - Batman: Arkham Asylum: **17.4 → 18.6 fps (+6.9%, 19 fps peak)**, 0 faults.
  - Gears of War: Judgment: **12.5 → 13.4 fps (+7.2%, 14 fps peak; +43% vs 22/11 baseline)**, 0 faults.
- **Left 4 Dead (`45410830`)**:
  `readback_resolve = "fast"` + automatic default-on install-to-cache patch (`ec0965f95` / `0fb053a89`). Fixes the `"PPPP PPP"` garbled VGUI glyph bug on Qualcomm vendor drivers while maintaining locked **30.0 fps** on RP5.

### Verified driver wins (Turnip vs Qualcomm Vendor)
- **Odin 3 (Adreno 830) — Turnip mainline v32 (`TU_DEBUG=sysmem`)**:
  - **Warhammer 40,000: Space Marine (`5451082C`)**: **13.7 → 30.0 fps (+119%)** in full Ork combat, 0 faults.
  - **Saints Row: The Third (`5451086D`)**: **28.3 → 41.5 fps (+47%)** + brighter interior lighting.
  - **Rise of the Tomb Raider (`53510823`)**: **24.2 → 28.6 fps (+18%)** with clean HDR.
  - **The Elder Scrolls V: Skyrim (`425307E6`)**: **27.4 → 30.0 fps (+9.5%)**.
  - *Caveat:* **Split/Second (`425607E7`)** requires Qualcomm vendor zero-copy (`shared_memory_zero_copy_qualcomm = true`); Turnip and Mali both show black sky/white bands.
- **Retroid Pocket 5 (Adreno 650, capped) — purple-turnip T30 / Turnip K11 R8**:
  - **Fallout: New Vegas (`425307E0`)**: fixes dark interiors on Qualcomm vendor and lifts gameplay **9.7 → 15.4 fps (+59%)**.
  - **Forza Horizon**: **11–12 → 20–21 fps** on purple-turnip T30 (note ~1-in-3 launch crash instability).
  - **Call of Duty 4**: **24.4 → 34.9 fps** on Turnip K11 R8.

### Known cross-GPU / driver-specific issues documented during sprint
- **Arm Mali r44p1 shader compiler `SIGSEGV` in `libGLES_mali.so`**: confirmed in **Fracture**, **Midnight Club: Los Angeles**, and **Tekken Tag Tournament 2** (all three run cleanly on Adreno 650/830).
- **Splinter Cell: Conviction (`5553080B`)**: HUD renders crisply over a pure black 3D world across all three GPUs (Adreno 830, Adreno 650, Mali-G615) — cross-GPU emulator issue, not driver-specific.
- **Tomb Raider: Legend**: bright white overexposure wash on both Mali-G615 and Adreno 650.
- **Skyrim (`425307E6`) & Mass Effect 2 (`454108CE`)**: Skyrim's grey floating polygon plane and Mass Effect 2's dark facial triangles reproduce identically on both Qualcomm vendor and Turnip v32 (emulator/engine bugs, not driver bugs).
- **Halo: Combat Evolved Anniversary (`4D5308CE`)**: boots to Settings menu on POCO, hits guest data fault (`00000004` at `82927BE8`) around frame 2999.
- **Non-playable / installer discs identified during audit**: *Watch Dogs (Disc 1)* (mandatory HDD installer), *Dark Souls II: SotFS (Disc 1)* (requires Compatibility Pack from Disc 2), *Splinter Cell: Blacklist (Disc 1)* (prompts Disc 2), *Mass Effect (USA)* Bonus/DLC Disc, *Gears of War 2 (USA)* Making-Of Bonus Disc.

---

## `v0.2-beta` Built-In Quirks & Systemic Fixes (`2026-12-13`)

- **The Elder Scrolls V: Skyrim (`425307E6`, `5c211290f`)**: Automatic `guest_scheduler = false` in `game_quirks.cc` eliminates the post-title `0/s` stall on RP5 (**30.0 fps**), POCO X6 Pro (**30.0–30.1 fps**), and Odin 3 (**29.9 fps** in Helgen) while preserving `guest_scheduler = true` globally.
- **Rise of the Tomb Raider (`53510823`, `7a4215c1c`)**: Built-in `force_depth_clamp = true` quirk keeps Turnip v32 rendering clean at **29.9 fps** (Arm Mali still exhibits dark tiles in `ASCENSION` due to proprietary driver behavior).
- **EA Sports FIFA (`454109D4` FIFA 14 / `454109F4` FIFA 17 / `454109F8` FIFA 18 / `454109F9` FIFA 19) & Konami PES (`4A3007D1` / `4B4E0861` PES 2017, `4A3007D3` PES 2018) on Arm Mali (`d2278f627`, `a1209481d`)**:
  - Uses `vulkan_shared_memory_host_visible_uncached = true` (when Arm Mali lacks `HOST_CACHED`) combined with `readback_resolve_uma_read_watch = false` (and `readback_resolve_uma_exact_max_kb = 65536` for FIFA 14). Restores grass/stands in FIFA and eliminates 100% of black player silhouettes in *PES 2017* (**43.2 fps**) and *PES 2018* (**39.4 fps**) on POCO X6 Pro.
- **Far Cry 3 (`5553088C`, `eb2d138cd`)**: Systemic `VdSwap` fix (`Memory::GetPhysicalAddress` instead of `0x1FFFFFFF` mask for `VdSetSystemCommandBufferGpuIdentifierAddress`) unblocks frame-2 lockups across all devices (**30.0 fps** clean on Odin 3 & RP5; menus unblocked on Mi A3; also resolves data faults in *2014 FIFA World Cup* and *Midnight Club: LA*).
- **Smart Frame Pacer v3 (`77bede154` → `c251101aa` → `be0c85524`)**: 22 validated `smart_30fps_lock = true` profiles shipped in `app/src/main/assets/settings-profiles/recommended.json` (46 total profiles).
