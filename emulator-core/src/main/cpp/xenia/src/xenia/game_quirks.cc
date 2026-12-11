// SPDX-License-Identifier: WTFPL
#include "xenia/game_quirks.h"

#include <array>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <string>
#include <variant>

#include "xenia/base/cvar.h"
#include "xenia/base/logging.h"
#include "xenia/base/platform.h"

#if XE_PLATFORM_xenolith || XE_PLATFORM_ANDROID
#include <unistd.h>
DECLARE_string(vulkan_lib_path);
#endif

namespace xe {
namespace game_quirks {

namespace {

// The Adreno model number from kgsl ("Adreno650v3" -> 650), 0 when there is
// no Adreno.
int AdrenoModel() {
#if XE_PLATFORM_xenolith || XE_PLATFORM_ANDROID
  if (access("/dev/kgsl-3d0", F_OK) != 0) {
    return 0;
  }
  char gpu_model[64] = {};
  if (FILE* f = std::fopen("/sys/class/kgsl/kgsl-3d0/gpu_model", "r")) {
    if (!std::fgets(gpu_model, sizeof(gpu_model), f)) {
      gpu_model[0] = '\0';
    }
    std::fclose(f);
  }
  const char* digits = std::strpbrk(gpu_model, "0123456789");
  return digits ? std::atoi(digits) : 0;
#else
  return 0;
#endif
}

bool IsTurnipAdreno750OrNewer() {
  return !cvars::vulkan_lib_path.empty() && AdrenoModel() >= 750;
}

// The Qualcomm proprietary Vulkan driver (an Adreno with no custom driver
// loaded).
bool IsQualcommProprietaryDriver() {
  return cvars::vulkan_lib_path.empty() && AdrenoModel() > 0;
}

// Adreno 6xx and older (Snapdragon 865 and below): GPU-bound in the heavy
// titles at a fraction of the newer parts' fill rate.
bool IsAdrenoBelow700() {
  int model = AdrenoModel();
  return model > 0 && model < 700;
}

// Arm Mali GPU (Dimensity / Exynos / Tensor).
bool IsMali() {
#if XE_PLATFORM_xenolith || XE_PLATFORM_ANDROID
  return access("/dev/mali0", F_OK) == 0;
#else
  return false;
#endif
}

}  // namespace

using QuirkValue = std::variant<bool, int64_t, double, const char*>;

struct Quirk {
  uint32_t title_id;
  const char* cvar;
  QuirkValue value;
  const char* note;
  // Only on the hosts where this returns true; every host when null.
  bool (*host_condition)() = nullptr;
};

// Entries apply at per-game-config priority, so a user's own per-game config
// still overrides them.
static const Quirk kQuirks[] = {
    // Ninja Gaiden 2: the opening FMV renders as three time-skewed vertical
    // slices when the restore half of the saverest inline is active. Every
    // emitted expansion verifies correct, so the current reading is a latent
    // guest-side race between the slice decode workers that the faster
    // epilogues expose. Keep the save half inlined, call the restores.
    {0x544307D5, "inline_gprlr_saverest_parts", int64_t(1),
     "FMV slice desync with inlined restores"},
    {0x4D5307D1, "spirv_multiply_zero_test_on_bits", true,
     "ir3 cannot compile fmadz"},
    {0x494707D4, "vulkan_in_pass_resolve", true, "in-pass resolves tuned here"},
    {0x49470804, "vulkan_in_pass_resolve", true, "in-pass resolves tuned here"},
    {0x494707D4, "network_enabled", false, "hangs on a blocking recvfrom"},
    {0x49470804, "network_enabled", false, "hangs on a blocking recvfrom"},
    {0x4E4D083A, "spirv_multiply_zero_test_on_bits", true,
     "ir3 cannot compile fmadz"},
    // NFS Most Wanted (Criterion): the Turnip compiler rejects fmadz in VS
    // 13EE4011483DC17D. The bit test preserves the SM3 zero-multiply result.
    {0x45410961, "spirv_multiply_zero_test_on_bits", true,
     "ir3 cannot compile fmadz in the first 3D scene"},
    // Its CPU consumes memory-exported geometry. Without guest-visible
    // exports the CPU/GPU handshake stalls at PM4_WAIT_REG_MEM after the FMV.
    {0x45410961, "memexport_enable", true,
     "CPU consumes memexport output before continuing the command stream"},
    {0x45410961, "readback_resolve", "uma",
     "host-mapped fallback for memexport when guest RAM import is unavailable"},
    // It moves depth surfaces between 4x and 1x MSAA like Forza Horizon's
    // shadow atlas (1040x2528 at 13 tiles of pitch, among others): ~105
    // transfers and ~13400 tiles a frame. Into the 1x surfaces of their
    // samples, ~6000 tiles: +7% fps cool (11.5 -> 12.3, GPU 67.9 -> 64.8 ms a
    // frame, two pairs of arms switched in one session) and +8% hot, the same
    // image on Connors Bridge Road (2026-10-07).
    {0x45410961, "vulkan_depth_4x_as_1x", true,
     "4x depth-only draws into the 1x surface of their samples"},
    {0x45410961, "vulkan_samples_as_pixels_simple_ps", true,
     "4x draws with simple pixel shaders into the 1x surface"},
    // It samples its reflection cube map between the 36 resolves building its
    // faces and mips every frame, and each reloaded the whole cube: GPU busy
    // 43.5 -> 41.1 ms a frame at the first race's start line, the same image
    // (2026-10-08).
    {0x45410961, "texture_partial_reload", true,
     "only the layers and levels written since the last load reloaded"},
    // Its command stream waits on memory once a frame (~7 ms) for its CPU to
    // finish with the exported data. Re-checked within 200 us instead of
    // after the 1 ms poll interval, the write is seen 0.69 -> 0.29 ms later
    // on average, the wait 7.76 -> 7.23 ms (2026-10-08).
    {0x45410961, "wait_reg_mem_backoff", true,
     "unmet memory waits re-checked early"},
    {0x45410961, "wait_reg_mem_backoff_max_us", int64_t(200),
     "unmet memory waits re-checked within 200 us"},
    // Forza Horizon: exact (the same image for every input); on the POCO F7
    // (Adreno 825), with the cheaper 21-bit rounding that went with the Xenos
    // scalar ops, +3.0% fps, -3.7% GPU time (AB5, 2026-09-29).
    {0x4D5309C9, "spirv_texture_sign_branch", true,
     "exact texture sign decode in a uniform branch"},
    // Exact too: ~10 full-screen textures reloaded per frame skip the copy from
    // a buffer; +4.5% fps, -5.4% GPU time on the POCO F7 (2026-09-29).
    {0x4D5309C9, "vulkan_texture_load_to_image", true,
     "texture loads straight into the image"},
    // Exact: the resolves store into the textures read back from them, whose
    // uploads are then skipped (3.0 -> 0.75 ms per frame, GPU -1.4 ms, +1.4%
    // fps with the POCO F7 cool; 2026-09-30).
    {0x4D5309C9, "vulkan_direct_host_resolve_to_texture", true,
     "resolves store straight into their textures"},
    // Main pass -7% (AB5), measured with 3: also without the 21-bit rounding,
    // gone for every title since 2026-10-30. No visible difference parked,
    // over a 45 s drive and in the pause menu (2026-09-30); night, rain and
    // tunnels unchecked.
    {0x4D5309C9, "spirv_ps_relaxed_math", int64_t(1),
     "no SM3 zero-multiply emulation in pixel shaders"},
    // 55% of the main pass draws use alpha to coverage: main pass -7.5%, the
    // same foliage parked and driving (only the dither pattern differs).
    {0x4D5309C9, "host_alpha_to_coverage", true,
     "alpha to coverage by the host's fixed function"},
    // The shadow atlas is cleared by 4x depth-only quads read back as 1x: no
    // more 1x <-> 4x transfers of it, GPU time -1.1 ms (-3.4%), the same
    // shadows (depth at the double-resolution pixel centers instead of the 4x
    // sample positions; 2026-09-30).
    {0x4D5309C9, "vulkan_depth_4x_as_1x", true,
     "4x depth-only draws into the 1x surface of their samples"},
    // The Direct3D wait for the GPU (only the code with this signature - its
    // first 16 instructions - so another build is left alone) sleeps until
    // the command processor makes progress instead of spinning: Guest CPU 0
    // 97% -> 37% of a core, the same fps (AB3, AB5).
    {0x4D5309C9, "spin_park_guest_functions", "829F04A8:B864F65007F969C0",
     "the Direct3D GPU wait parks instead of spinning"},
    {0x4D5309C9, "spin_park_mode", int64_t(1),
     "the Direct3D GPU wait parks instead of spinning"},
    // Forza Horizon never reads the 7e3 alpha: +3.1% fps, -3.5% GPU time
    // (AB3), the same image in motion (AB5).
    {0x4D5309C9, "render_target_7e3_as_r11g11b10", true,
     "7e3 scene color in 32 bpp"},
    // The clear of a resolve inside the game's own render pass: with the
    // draw barriers moved to the resolve, render passes 205 -> ~133 per frame
    // (AB8), the same GPU time at the 30 fps cap (S18, 2026-10-01). Every
    // visual check since AB7 ran with it.
    {0x4D5309C9, "vulkan_resolve_clear_in_guest_pass", true,
     "resolve clears inside the game's render pass"},
    // Turnip's early preamble costs every draw ~1.6 us of GPU time when the
    // draws are small (one-primitive main pass draws 2.8 -> 1.2 us, S20); off,
    // GPU time -0.8 ms (-2.4%) per frame at the 30 fps cap (S21, 2026-10-01).
    // Only Turnip reads it; the pipeline cache file is separate per flags.
    {0x4D5309C9, "ir3_debug", "noearlypreamble",
     "no early shader preamble in the Turnip compiler"},
    // The EDRAM is reused by targets that start with a clear quad: the
    // transfers it overwrites are skipped - 11 of 49 transfers and 3.7 of 12.5
    // thousand tiles per frame, GPU time -1.1 ms (-3.1%) at the 30 fps cap,
    // the same image parked and over a drive (S24, 2026-10-01).
    {0x4D5309C9, "skip_overwritten_transfers", true,
     "no transfers into what the draw overwrites"},
    // The 1280x720 lighting marks stencil at 640x360 4x (quads with texture-
    // less pixel shaders) between 1x passes: drawn into the 1x surface of
    // their samples, transfers 8071 -> 3703 tiles a frame, GPU time -1.7 ms
    // (-5.2%) at the 30 fps cap, the same image parked (S28, 2026-10-01).
    {0x4D5309C9, "vulkan_samples_as_pixels_simple_ps", true,
     "4x stencil marking with simple pixel shaders into the 1x surface"},
    // Transfers a clear quad covers in part (whole rows of tiles claimed, less
    // drawn) copy only the rest: 9 a frame, GPU time -0.1 to -0.2 ms at the
    // 30 fps cap, the same image parked (S37, 2026-10-01).
    {0x4D5309C9, "skip_overwritten_transfers_cutout", true,
     "transfers skip the part the draw overwrites"},
    // Exact: the texture signs (mostly gamma) as specialization constants of
    // the pixel shader pipelines, no runtime branches around the samples - GPU
    // time -1.9 ms (-7.9%) at the 30 fps cap, both restart A/B pairs within
    // 0.1 ms, the same image parked (S40, 2026-10-01). The first launch after
    // the change compiles the pixel shader pipelines again.
    {0x4D5309C9, "spirv_texture_sign_specialization", true,
     "texture signs known to the host compiler per pipeline"},
    // 2D fetches with the LOD the host computes (implicit LOD plus the bias)
    // instead of 4 coarse derivatives and an explicit-gradient sample: with
    // the signs specialized the texture pipe limits - GPU time -1.6 ms (-7%)
    // at the 30 fps cap, both restart A/B pairs within 0.2 ms, the same image
    // parked (S43, 2026-10-01). Neutral in AB10, when branches still wrapped
    // the samples.
    {0x4D5309C9, "spirv_texture_implicit_lod", true,
     "2D texture fetches with the host's LOD"},
    // Vertex shaders without the Shader Model 3 "0 * x = 0" emulation (a
    // third of the main pass vertex shaders' instructions): the same positions
    // for finite operands, so the passes still match - GPU time -0.7 ms at the
    // 30 fps cap (S43, S45: both restart A/B pairs), no depth fighting on the
    // road markings over a drive (S45, 2026-10-01).
    {0x4D5309C9, "spirv_vs_relaxed_math", int64_t(1),
     "no SM3 zero-multiply emulation in vertex shaders"},
    // The scene is drawn in 3 bands of predicated tiling replaying the same
    // command buffers: every draw executed only in the first band it's
    // predicated into, into render targets as tall as the screen, each band
    // resolved from its rows - 2916 -> ~1980 draws per frame, GPU time -1.0 to
    // -1.1 ms at the 30 fps cap (S49, S51), the same image parked and over
    // drives (2026-10-02). Unchecked: shaders using the pixel position in the
    // ~300 draws only the lower bands have.
    {0x4D5309C9, "merge_tiling_bands", true,
     "the bands of predicated tiling drawn as one"},
    // The JIT with the host's NaN rules for scalar FPU and VMX arithmetic
    // (like the x64 backend: only which NaN an operation with a NaN input
    // returns differs) and leaves up to 32 instructions inlined; loads and
    // stores stay bit exact (lfs/stfs keep signaling NaNs, so data copied
    // through float registers is untouched). With the exact paths cheap
    // (2026-10-02) the gain is small: Guest CPU 5 56.0-56.4 M instructions
    // per frame against 52.7-63.5 without, Guest CPU 1 -2%, at the 30 fps
    // cap (S67, b85); the same image parked.
    {0x4D5309C9, "a64_fpu_nan_fixup", false,
     "scalar FPU NaNs by the host's rules"},
    {0x4D5309C9, "a64_vmx_nan_fixup", false, "VMX NaNs by the host's rules"},
    {0x4D5309C9, "inline_leaf_max_instructions", int64_t(32),
     "leaves up to 32 instructions inlined"},
    // Retroid Pocket 5 (Adreno 650, capped), GPU-bound at 98-99%: 4x render
    // targets stored with 2 samples, 8.7 -> 11.0 fps in gameplay (+26%, A/B
    // in the same scene), no visible difference at 1080p (2026-11-22).
    {0x4D5309C9, "msaa_4x_as_2x", true,
     "4x MSAA stored as 2x on Adreno 6xx and older", IsAdrenoBelow700},
    // POCO X6 Pro (Mali-G615 r44p1): vulkan_msaa_4x_as_2x2 turns the 1280x512
    // 4x MSAA main pass into 2560x1024 1x (30.2 ms/frame in pass breakdown).
    // Native hardware 4x MSAA lifts gameplay 13.0 -> 16.1 fps (+23.8%, 0
    // faults/devlost, clean image, 2026-11-25).
    {0x4D5309C9, "vulkan_msaa_4x_as_2x2", false,
     "native hardware 4x MSAA avoids 2560x1024 4x fragment cost on Mali",
     IsMali},
    // Forza Horizon 2 (the same engine family) takes Forza Horizon's GPU
    // quirks: racing in its first race at full throttle, GPU time 41.1 / 36.4
    // -> 20.2 / 20.2 ms per frame, 24-27 -> 29.95 fps, frames over 37 ms
    // 38-79% -> 0.7% (S70, b89, 2026-10-02); the exact ones alone 29.0 / 26.8
    // ms. The same image at the same spots of the race, no seams at the band
    // boundaries. Without the spin park (Forza Horizon's address). Its band
    // merge relies on merge_tiling_bands_call_sites: 100-200 draws a frame
    // were otherwise taken for an earlier band's (whole blocks of Castelletto
    // missing until close). With the rest of Forza Horizon's quirks too (the
    // 7e3 render target as R11G11B10, the host's NaN rules), against the
    // defaults alone: GPU time 9.37 -> 7.98 ms per frame driving, the same
    // streets (2026-10-05).
    {0x4D530AA4, "spirv_texture_sign_specialization", true,
     "texture signs known to the host compiler per pipeline"},
    {0x4D530AA4, "spirv_texture_sign_branch", true,
     "exact texture sign decode in a uniform branch"},
    {0x4D530AA4, "skip_overwritten_transfers", true,
     "no transfers into what the draw overwrites"},
    {0x4D530AA4, "skip_overwritten_transfers_cutout", true,
     "transfers skip the part the draw overwrites"},
    {0x4D530AA4, "vulkan_texture_load_to_image", true,
     "texture loads straight into the image"},
    {0x4D530AA4, "vulkan_direct_host_resolve_to_texture", true,
     "resolves store straight into their textures"},
    {0x4D530AA4, "vulkan_resolve_clear_in_guest_pass", true,
     "resolve clears inside the game's render pass"},
    {0x4D530AA4, "spirv_texture_implicit_lod", true,
     "2D texture fetches with the host's LOD"},
    {0x4D530AA4, "spirv_ps_relaxed_math", int64_t(1),
     "no SM3 zero-multiply emulation in pixel shaders"},
    {0x4D530AA4, "spirv_vs_relaxed_math", int64_t(1),
     "no SM3 zero-multiply emulation in vertex shaders"},
    {0x4D530AA4, "host_alpha_to_coverage", true,
     "alpha to coverage by the host's fixed function"},
    {0x4D530AA4, "vulkan_depth_4x_as_1x", true,
     "4x depth-only draws into the 1x surface of their samples"},
    {0x4D530AA4, "vulkan_samples_as_pixels_simple_ps", true,
     "4x stencil marking with simple pixel shaders into the 1x surface"},
    {0x4D530AA4, "merge_tiling_bands", true,
     "the bands of predicated tiling drawn as one"},
    {0x4D530AA4, "ir3_debug", "noearlypreamble",
     "no early shader preamble in the Turnip compiler"},
    {0x4D530AA4, "render_target_7e3_as_r11g11b10", true,
     "7e3 scene color in 32 bpp"},
    {0x4D530AA4, "a64_fpu_nan_fixup", false,
     "scalar FPU NaNs by the host's rules"},
    {0x4D530AA4, "a64_vmx_nan_fixup", false,
     "VMX NaNs by the host's rules"},
    {0x4D530AA4, "vulkan_msaa_4x_as_2x2", false,
     "native hardware 4x MSAA avoids 2x2 fragment cost on Mali", IsMali},
    // Gears of War 3 (Unreal Engine 3) draws the depth of each projected
    // shadow at 4x MSAA into EDRAM it then reads as 1x - 20 shadows a frame in
    // its first checkpoint, each a 4x -> 1x and a 1x -> 4x transfer: 96
    // transfers (36700 tiles) and 143 render passes a frame, GPU-bound at 25
    // fps. Into the 1x surfaces of their samples (with the overwritten
    // transfers skipped, on for every title), 6300 tiles and 66 render passes
    // a frame, 30 fps (its cap), the same shadows (fork.opt b105, runtime
    // switches in the same scene, 2026-10-05).
    {0x4D5308AB, "vulkan_depth_4x_as_1x", true,
     "4x depth-only shadow draws into the 1x surface of their samples"},
    {0x4D5308AB, "vulkan_samples_as_pixels_simple_ps", true,
     "4x draws with simple pixel shaders into the 1x surface"},
    // Software round-toward-zero in vertex shaders (after 2026-10-05) pushed
    // that same fountain checkpoint (~2520 draws, 65 passes, 6298 tiles a
    // frame) back to 21.3-21.6 fps, 44.6-45.2 ms of GPU a frame with pass
    // timestamps (1280x2048 scene pass 29.2-29.9 ms, 1120x2352 shadow pass
    // 3.3-3.4 ms). Measured on the POCO F7 (Adreno 825, Turnip V38,
    // 2026-11-18):
    // - Without software RTZ: 31.3 ms (1280x2048 18.8 ms, 1120x2352 1.33 ms),
    //   no exploding or z-fighting geometry in the scene.
    // - Without SM3 zero-multiply emulation in vertex shaders (exact for finite
    //   operands, so positions still match across passes): 40.8 ms (1280x2048
    //   25.5 ms).
    // - 2D fetches with the host's implicit LOD: 43.5 ms.
    // - Texture loads straight into the image (exact, interleaved A/B):
    //   45.2 -> 44.5 ms (misc 5.58 -> 4.65 ms).
    // Together: 28.2 ms of GPU a frame (-37%, 1280x2048 15.3 ms, 1120x2352
    // 1.01 ms), 29.3-30 fps even with pass timestamps on, the same sky,
    // horizon, cobblestone ground and fountain. Memexport barriers by range,
    // structured forward jumps and coarse 4x-as-1x were neutral here.
    {0x4D5308AB, "alu_round_toward_zero", false,
     "vertex math with the host's rounding"},
    {0x4D5308AB, "spirv_vs_relaxed_math", int64_t(1),
     "no SM3 zero-multiply emulation in vertex shaders"},
    {0x4D5308AB, "spirv_texture_implicit_lod", true,
     "2D texture fetches with the host's LOD"},
    {0x4D5308AB, "vulkan_texture_load_to_image", true,
     "texture loads straight into the image"},
    // Crysis 3 (CryENGINE 3) moves one 1350-tile depth surface between 1x and
    // 4x MSAA 47 times each way a frame on the deck of its first checkpoint:
    // 156 transfers (45100 tiles) and 211 render passes a frame, GPU-bound at
    // ~22 fps (39.6 ms of GPU a frame). Into the 1x surfaces of their samples,
    // 46 transfers (8400 tiles) and 109 render passes: GPU time -15%, +10%
    // fps over all arms, -17% and +18% against the neighboring ones, the same
    // image standing in the rain (fork.ui, runtime switches interleaved in one
    // session, 2026-10-06). The depth draws alone save only 1.1 ms.
    {0x4541098E, "vulkan_depth_4x_as_1x", true,
     "4x depth-only draws into the 1x surface of their samples"},
    {0x4541098E, "vulkan_samples_as_pixels_simple_ps", true,
     "4x draws with simple pixel shaders into the 1x surface"},
    // Its lighting and HDR copies go through integers: the light buffers (7e3
    // in the EDRAM) are resolved as k_2_10_10_10 with exponent bias +10, the
    // scene and the bloom 7e3 to k_10_11_11 (+6) and k_16_16_16_16 (+11), all
    // to unsigned integer destinations, and sampled with the integer
    // num_format and the opposite exponent adjustment (-7, -6, -11) - a
    // lossless HDR round trip. Packed as unsigned fractions, the copies
    // saturated (the light buffers 100% white, the scene ~98%, the exposure
    // chain 0) and the lit surfaces went black; with only the fetch side
    // honoured, the screen went white. Both sides: the lighting of the
    // original, with the direct resolves and the resolves into textures still
    // used for them (frame dump and runtime A/B, 2026-10-06).
    {0x4541098E, "accurate_resolve_number_formats", true,
     "resolve shaders that pack integer destinations"},
    {0x4541098E, "resolve_copy_dest_number_packing", true,
     "resolves honour their integer destinations"},
    {0x4541098E, "texture_integer_num_format", true,
     "integer texture fetches return integers"},
    // Half of the textures it draws on the deck (114-128 of ~260 in frame
    // dumps) were placed by the GPU, in pages its loading screen had resolved
    // to: valid only in the GPU's copy, the guest memory still holding the
    // loading screen (its hint text included). Its streaming writes into the
    // same pool - guest stores and file reads straight into it - invalidated
    // whole pages, and their reupload from guest memory put that in place of
    // the neighbouring textures: in one of four launches Psycho was drawn
    // blue. The GPU's data in those pages is kept now; the image and GPU time
    // as before (24.8 ms a frame, 2026-10-07).
    {0x4541098E, "shared_memory_preserve_gpu_writes", true,
     "CPU writes keep the GPU's data in their pages"},
    // Its worker threads spin on NtYieldExecution whenever they have no job:
    // the 6 guest CPU threads took 460-490% of a core standing still at the
    // 30 fps cap, the phone ~10.7 W, and the SoC throttles within minutes (big
    // cores capped from 2.8-3.2 to ~2.07 GHz, the GPU 4 steps down). Sleeping
    // 50 us per empty yield once a spin is under way: 255-296%, the same 30
    // fps and GPU time (runtime switch interleaved in one session; 20 us:
    // 9.8 W against 10.7 W unplugged, 2026-10-06).
    {0x4541098E, "guest_yield_sleep_us", int64_t(50),
     "spinning workers give the host core back"},
    // Exact: it copies the scene into one k_10_11_11 texture 7.5-9.5 times a
    // frame and samples it after each copy, reloading the whole 1152x720 every
    // time; with the resolves storing into it (and into its other resolve
    // destinations), reloads 1.8-2.4 -> 0.02-0.08 ms, GPU time 28.5 -> 26.9
    // ms a frame, the same image (runtime switch interleaved in one session,
    // 2026-10-06).
    {0x4541098E, "vulkan_direct_host_resolve_to_texture", true,
     "resolves store straight into their textures"},
    // 2D fetches with the LOD the host computes instead of 4 coarse
    // derivatives and an explicit-gradient sample: main pass 12.8 -> 11.0 ms,
    // the 640x4096 passes 2.0 -> 1.5 ms, GPU time ~26.4 -> 24.4 ms a frame,
    // the same image standing on the deck (one restart A/B pair at the same
    // temperature, 2026-10-06).
    {0x4541098E, "spirv_texture_implicit_lod", true,
     "2D texture fetches with the host's LOD"},
    // Without the Shader Model 3 "0 * x = 0" emulation and the 21-bit
    // rounding (gone for every title since 2026-10-30) in pixel shaders, and
    // the former in vertex shaders, as for Forza Horizon (measured with 3):
    // main pass 11.4 -> 9.9 ms, the 640x4096 passes 1.57 ->
    // 1.32 ms, GPU time 24.8 -> 23.5 ms a frame with the phone hotter. The
    // same image standing on the deck at night in the rain with the lighting
    // right - no black or white pixels; the colored specks flickering on the
    // pistol's emblem are there with either (restart A/B pair, 2026-10-07).
    {0x4541098E, "spirv_ps_relaxed_math", int64_t(1),
     "no SM3 zero-multiply emulation in pixel shaders"},
    {0x4541098E, "spirv_vs_relaxed_math", int64_t(1),
     "no SM3 zero-multiply emulation in vertex shaders"},
    // It copies memory with the GPU while loading - one vertex shader
    // (D6A6A2ABFA7AF8A1) fetching 32 bytes a vertex and exporting them, about
    // 2000-2500 draws - and its CPU builds index buffers from the copies.
    // Without the export output in guest memory it read what was there
    // before, and the indices of a breakable object's mesh came out off by
    // 435-3036 vertices: read from the tangent data after its positions, its
    // triangles drew blades across the screen when shots hit inside the ship
    // (5 of 6 sessions). Read back right after each exporting draw, no blades
    // in 2 of 2 sessions, but 4.1-5.6% of the frames over 50 ms (1.7-2.1%
    // without); read back as their submissions complete, no blades and 1.4%
    // (frame dumps: the mesh's indices 0-776, positions within 2.03,
    // 2026-10-07).
    {0x4541098E, "memexport_enable", true,
     "its CPU reads what the GPU copies with memory export"},
    {0x4541098E, "memexport_await_fences", true,
     "the copies are in guest memory when the GPU signals"},
    {0x4541098E, "memexport_readback_deferred", true,
     "the copies read back as submissions complete, not per draw"},
    {0x4541098E, "readback_resolve", "uma",
     "host-mapped buffer the copies are read back from"},
    // Presented with the mailbox mode, after minutes of play SurfaceFlinger
    // took its frames at ever longer intervals (216 -> 400 ms), then none for
    // 112 s while it kept presenting ~31 a second: the image froze until the
    // swapchain was recreated (turning frame generation on, which presents
    // with FIFO). With FIFO, no such stall in ~33 minutes and the same frame
    // times (POCO F7, HyperOS, 2026-10-07).
    {0x4541098E, "vulkan_allow_present_mode_mailbox", false,
     "presentation stalls with the mailbox mode after minutes"},
    // Rise of the Tomb Raider resolves its HDR scene (k_16_16_16_16 in the
    // EDRAM) to a signed k_16_16_16_16 with exponent bias -5 and samples it
    // signed with exponent adjustment +5: packed as an unsigned fraction, the
    // menu's room was missing, a flat blue screen. Its half-resolution
    // ambient occlusion reads texel offsets (0...255) from a k_8_8 texture
    // with the integer num_format. It draws its color grading volume
    // (32x32x32) slice by slice with full-screen rectangles at a normalized Z
    // of -9 (no depth test or writes, clipping on), which the Xenos draws and
    // the host clipped away: the 32 resolves copied what the EDRAM held and
    // the screen came out in green and purple. All three: the menu's lamp-lit
    // room (frame dumps and runtime A/B, POCO F7, 2026-10-13).
    {0x53510823, "accurate_resolve_number_formats", true,
     "resolve shaders that pack signed destinations"},
    {0x53510823, "resolve_copy_dest_number_packing", true,
     "resolves honour their signed destinations"},
    {0x53510823, "texture_integer_num_format", true,
     "integer texture fetches return integers"},
    {0x53510823, "vulkan_depth_clamp_without_depth", true,
     "draws without depth outside the depth range are drawn"},
    {0x53510823, "force_depth_clamp", true, "opening scene geometry"},
    // In its first level, without the memory export output in guest memory,
    // saturated cyan patches covered the snow and the rocks of the trail and
    // the ice had magenta specks; with it, none in 4 screenshots over 1.5
    // minutes at the level's start (restart A/B, POCO F7, 2026-10-14; the
    // overlay showed 19-21 FPS with it, 23 without).
    {0x53510823, "memexport_enable", true,
     "its CPU reads what the GPU writes with memory export"},
    {0x53510823, "memexport_await_fences", true,
     "the output is in guest memory when the GPU signals"},
    // Forza Motorsport 4 resolves its car shadow's 16-bit fixed depth moments
    // as signed integers with an exponent bias of +10 and samples them as
    // integers times 2^-15 (num_format integer, exponent adjust -15). Packed
    // as unsigned fractions they saturated, and sampled normalized they came
    // out 2^15 times too small: everything under the car was in shadow, a
    // black square. With both, a race start shows the car's own shadow and no
    // square; with the integer fetch switched off at run time the square is
    // back (runtime A/B, POCO F7, 2026-10-30, without the accurate resolve
    // options).
    {0x4D530910, "resolve_fixed16_bias_copies_integers", true,
     "the car shadow's depth moments resolve as integers"},
    {0x4D530910, "texture_integer_num_format", true,
     "the car shadow samples its depth moments as integers"},
    // Halo: Reach, standing in the first mission: 17 fps with none of these, its
    // limit of 30 fps with them, the sky, the fog and the distant valley matching
    // (2026-11-04). The steps below are measured with the GPU's timestamps, which
    // cost a little: 64.4 ms a frame to start with, 35.9 ms with all of them.
    // Its particles are updated in place by a vertex shader (838B50F94967ACAD)
    // with memory export, 115 draws of 16 particles each, the others also
    // exporting or waiting for that:
    // - Each exporting draw got a barrier, whatever the next draw touched, ending
    //   the render pass and invalidating the GPU's caches: 53.0 ms, 103 render
    //   passes instead of 227, by range.
    // - Each jump of that shader went through a loop and a switch over all its
    //   labels, up to 43 jumps in 14 iterations: 50.5 ms as if and else.
    // - Everything that reaches a memory export, there most of it, was rounded
    //   toward zero in software, which the host can't do in hardware (39184
    //   instructions, 8.6 ms for those draws, down to 4.9 ms). No exploding or
    //   z-fighting geometry on foot in the first mission without it: 43.1 ms.
    // Its half-resolution soft particles (11 draws) kept its depth moving between
    // 1x and 4x, 24000 tiles a frame, down to 13000 with them in the 1x surface,
    // shaded once per 2x2 pixels (2.9 ms). The rest are the exact or tested options
    // of the other titles. NOT spirv_ps_relaxed_math: it darkens the sky and
    // brightens the valley.
    {0x4D53085B, "vulkan_memexport_barriers_by_range", true,
     "barriers only between exports and draws that touch them"},
    {0x4D53085B, "spirv_structured_forward_jumps", true,
     "shader jumps as if and else"},
    {0x4D53085B, "alu_round_toward_zero", false,
     "vertex math with the host's rounding"},
    {0x4D53085B, "spirv_vs_relaxed_math", int64_t(1),
     "no SM3 zero-multiply emulation in vertex shaders"},
    {0x4D53085B, "spirv_texture_implicit_lod", true,
     "2D texture fetches with the host's LOD"},
    {0x4D53085B, "vulkan_fragment_shading_rate", true,
     "shading 4x draws in the 1x surface once per 2x2 pixels"},
    {0x4D53085B, "vulkan_depth_4x_as_1x", true,
     "4x depth-only draws into the 1x surface of their samples"},
    {0x4D53085B, "vulkan_samples_as_pixels_simple_ps", true,
     "4x draws with simple pixel shaders into the 1x surface"},
    {0x4D53085B, "vulkan_samples_as_pixels_coarse", true,
     "4x draws with textures into the 1x surface, once per 2x2 pixels"},
    {0x4D53085B, "vulkan_msaa_single_sample_storage", false,
     "per-sample data in 4x surfaces"},
    // Fable II: terrain alpha-blended layers rely on exact 20e4 float24 depth
    // quantization in the pixel shader to avoid transparent/missing ground.
    {0x4D5307F1, "depth_float24_convert_in_pixel_shader", true,
     "float24 depth quantization prevents transparent terrain"},
    // Spider-Man titles: screen-space / post-FX quads outside [0, 1] clip Z
    // require depth clamping rather than near/far clipping.
    {0x4156081C, "vulkan_depth_clamp_without_depth", true,
     "Spider-Man: Web of Shadows screen-space draws outside depth range"},
    {0x4156081C, "force_depth_clamp", true,
     "Spider-Man: Web of Shadows depth clamp"},
    {0x41560878, "vulkan_depth_clamp_without_depth", true,
     "Spider-Man: Shattered Dimensions screen-space draws outside depth range"},
    {0x41560878, "force_depth_clamp", true,
     "Spider-Man: Shattered Dimensions depth clamp"},
    {0x415608B1, "vulkan_depth_clamp_without_depth", true,
     "Spider-Man: Edge of Time screen-space draws outside depth range"},
    {0x415608B1, "force_depth_clamp", true,
     "Spider-Man: Edge of Time depth clamp"},
    // Peter Jackson's King Kong: inline APC delivery inside synchronous file
    // reads deadlocks the audio/streaming worker.
    {0x555307D3, "file_read_no_apc_inline", true,
     "prevent inline APC delivery freeze during file reads"},
    // WWE 2K14: ranged physical allocations must start at the requested low
    // bound without the 4 KiB offset or match start crashes.
    {0x545408B2, "ignore_offset_for_ranged_allocations", true,
     "crash as a match starts"},
    // Battlefield 2: Modern Combat: reloads evicted EDRAM depth and uploads
    // from pages marked no-access.
    {0x454107DB, "depth_float24_convert_in_pixel_shader", true,
     "black flickering ground polygons"},
    {0x454107DB, "gpu_allow_invalid_upload_range", true,
     "black flickering ground polygons"},
    // Dead or Alive Xtreme 2: CPU reads back pages written by GPU resolves.
    {0x544307D2, "clear_memory_page_state", true,
     "garbled character select and intro"},
    // 2014 FIFA World Cup Brazil: the kits are composited by the GPU into a
    // 4 MB scratch destination (10AB8000, 1024x1024 k_8_8_8_8) a few times
    // while a match loads, and the CPU reads each composite back to build the
    // kit textures. Above readback_resolve_uma_exact_max_kb its reads saw the
    // previous composite (UMA's deferred copy), and the kits came out dark -
    // Brazil in black. With the exact reads: yellow and blue, 60 fps on the
    // Odin 3 (Turnip), as before (2026-12-11).
    {0x454109D4, "readback_resolve_uma_exact_max_kb", int64_t(65536),
     "kits composited by the GPU and read back by the CPU came out dark"},
    // On Mali the shared memory has no host-cached type and was left unmapped,
    // which turns every readback off: the pitch and the stands black, only the
    // players drawn. Mapped uncached, the pitch is back at the same ~24 fps
    // (POCO X6 Pro, 2026-12-11). No effect where a cached type exists.
    {0x454109D4, "vulkan_shared_memory_host_visible_uncached", true,
     "pitch and stands black on Mali, no resolve read back"},
    // The light map of the pitch and the stands is built on the CPU from
    // resolves the read watch let it read only as the copy of the resolve
    // before: the pitch tinted yellow and crossed by dark dashed bands (the
    // CPU-built DXT5 at 16945000 came out yellow with dashes). With every
    // resolve copied after it's done, the pitch is green and even, at the same
    // 60 fps on the Odin 3 (2026-12-11).
    {0x454109D4, "readback_resolve_uma_read_watch", false,
     "pitch tinted yellow with dark bands from a stale light map"},
    // FIFA 17, 18 and 19 (Ignite engine): the same light map, here black - the
    // pitch, the stands and the crowd near black, only the players lit. With
    // every resolve copied after it's done: all lit, 60 fps on the Odin 3
    // (FIFA 17, 2026-12-11). readback_resolve = all does it too, at 30-41 fps;
    // the exact reads above hang FIFA 17 on its first loading screen.
    {0x454109F4, "readback_resolve_uma_read_watch", false,
     "pitch and stands near black from an unlit light map"},
    {0x454109F4, "vulkan_shared_memory_host_visible_uncached", true,
     "no resolve read back on Mali"},
    {0x454109F8, "readback_resolve_uma_read_watch", false,
     "pitch and stands near black from an unlit light map"},
    {0x454109F8, "vulkan_shared_memory_host_visible_uncached", true,
     "no resolve read back on Mali"},
    {0x454109F9, "readback_resolve_uma_read_watch", false,
     "pitch and stands near black from an unlit light map"},
    {0x454109F9, "vulkan_shared_memory_host_visible_uncached", true,
     "no resolve read back on Mali"},
    // PES 2017 & 2018 (Fox Engine, 4A3007D1 / 4B4E0861 / 4A3007D3): player kits
    // render as black silhouettes on Arm Mali without immediate resolve readback
    // and host-visible uncached shared memory. With both set on POCO X6 Pro:
    // full colored kits at 43.2 fps (PES 2017) and 39.4 fps (PES 2018) SF
    // (2026-12-11).
    {0x4A3007D1, "readback_resolve_uma_read_watch", false,
     "player kits render as black silhouettes without immediate resolve readback"},
    {0x4A3007D1, "vulkan_shared_memory_host_visible_uncached", true,
     "no resolve read back on Mali"},
    {0x4B4E0861, "readback_resolve_uma_read_watch", false,
     "player kits render as black silhouettes without immediate resolve readback"},
    {0x4B4E0861, "vulkan_shared_memory_host_visible_uncached", true,
     "no resolve read back on Mali"},
    {0x4A3007D3, "readback_resolve_uma_read_watch", false,
     "player kits render as black silhouettes without immediate resolve readback"},
    {0x4A3007D3, "vulkan_shared_memory_host_visible_uncached", true,
     "no resolve read back on Mali"},
    // FIFA 16: stadium shadow mask readback requires fast resolve copy to RAM.
    {0x454109EE, "readback_resolve", "fast", "half of the pitch black"},
    // FIFA Street (2012): indoor pitch surfaces render with green/black colors
    // unless all resolves are copied back to guest RAM (#114).
    {0x4541097B, "readback_resolve", "all",
     "indoor pitch surface renders with green/black colors without full readback"},
    // Naruto: Rise of a Ninja: its worker thread 0x18 starts (8265BB68) by
    // calling the routine at +0xEC of its object. When it ran on its
    // creator's CPU right after its creation, the object held the thread's id
    // but not yet the routine, and the call to address 0 crashed the game a
    // few seconds after boot: 5 of 11 launches with cooperative fibers. As
    // host threads, none in 5 launches, and 30 fps in 82% of a 6.5 minute
    // session (POCO F7, 2026-10-29).
    {0x555307E5, "guest_scheduler", false,
     "a new thread calls its routine before its creator stores it"},
    // The Elder Scrolls V: Skyrim (Creation Engine): with cooperative fibers
    // active, both Adreno 650 (RP5) and Mali-G615 (POCO X6 Pro) stall at 0/s
    // Vulkan after the opening title card ("Presents" / "SKYRIM"). Disabling
    // guest_scheduler restores continuous 30 FPS VdSwap pacing across both SoCs
    // (RP5 f:0001466 30.0 FPS, POCO f:0003811 30.1 FPS, 2026-12-07).
    {0x425307E6, "guest_scheduler", false,
     "eliminates post-title 0/s stall in Creation Engine"},
    // Fight Night Champion: Marketplace DLC packages stay locked even with
    // license_mask = -1 unless the signed-in profile reports SignedInToLive
    // with an online XUID and Live user flags/privileges (#132).
    {0x45410915, "live_signin", true,
     "DLCs require an Xbox Live-signed-in profile"},
    // From DEGROUCHO/xendroid-mali 1.0.1 46ea903 / 1.0.4 79439d1, and the
    // X360 Mobile catalog r5 (facts only). Not yet verified on our devices.
    // Assassin's Creed: missing and flickering geometry with fake or cached
    // occlusion results; strict waits for the real result.
    {0x555307D4, "occlusion_query", "strict",
     "missing and flickering geometry"},
    // Divinity II: The Dragon Knight Saga: dark, striped character editor.
    {0x464507D6, "depth_float24_convert_in_pixel_shader", true,
     "dark striped character editor"},
    // Spider-Man: Shattered Dimensions (the compatibility database id; the
    // 41560878 entry above carries the same name).
    {0x41560881, "force_depth_clamp", true, "black or duplicated band"},
    // Borderlands and Borderlands 2: occlusion query results (X360 Mobile
    // catalog r5 runs both with fake).
    {0x545407E7, "occlusion_query", "fake", "occlusion query results"},
    {0x5454087C, "occlusion_query", "fake", "occlusion query results"},
    // Split/Second: on the Qualcomm driver, the host-mapped path that driver
    // now takes by default leaves it stuck loading, losing the device or with
    // exploded geometry; correct only with zero-copy (Odin 3, Adreno 830,
    // 2026-11-23). The same path is corrupted on Turnip too - a separate bug,
    // not investigated yet.
    {0x425607E7, "shared_memory_zero_copy_qualcomm", true,
     "the host-mapped shared memory path breaks it",
     IsQualcommProprietaryDriver},
    // Gears of War: Judgment (UE3, same engine family as Gears of War 3):
    // relaxed shader math, implicit 2D LOD, host rounding and 4x-as-1x shadow
    // depth/simple-PS passes lift gameplay 12.5 -> 13.4 fps (+7.2%, 14 fps
    // peak, 0 faults, identical image on POCO X6 Pro Mali-G615, 2026-11-27).
    {0x4D530A26, "alu_round_toward_zero", false,
     "vertex math with the host's rounding"},
    {0x4D530A26, "spirv_vs_relaxed_math", int64_t(1),
     "no SM3 zero-multiply emulation in vertex shaders"},
    {0x4D530A26, "spirv_ps_relaxed_math", int64_t(1),
     "no SM3 zero-multiply emulation in pixel shaders"},
    {0x4D530A26, "spirv_texture_implicit_lod", true,
     "2D texture fetches with the host's LOD"},
    {0x4D530A26, "vulkan_depth_4x_as_1x", true,
     "4x depth-only draws into the 1x surface of their samples"},
    {0x4D530A26, "vulkan_samples_as_pixels_simple_ps", true,
     "4x draws with simple pixel shaders into the 1x surface"},
    // Batman: Arkham Asylum (UE3): same GPU shader/shadow optimization bundle
    // lifts Intensive Treatment gameplay 17.4 -> 18.6 fps (+6.9%, 19 fps peak,
    // 0 faults, identical image on POCO X6 Pro Mali-G615, 2026-11-27).
    {0x534307F6, "alu_round_toward_zero", false,
     "vertex math with the host's rounding"},
    {0x534307F6, "spirv_vs_relaxed_math", int64_t(1),
     "no SM3 zero-multiply emulation in vertex shaders"},
    {0x534307F6, "spirv_ps_relaxed_math", int64_t(1),
     "no SM3 zero-multiply emulation in pixel shaders"},
    {0x534307F6, "spirv_texture_implicit_lod", true,
     "2D texture fetches with the host's LOD"},
    {0x534307F6, "vulkan_depth_4x_as_1x", true,
     "4x depth-only draws into the 1x surface of their samples"},
    {0x534307F6, "vulkan_samples_as_pixels_simple_ps", true,
     "4x draws with simple pixel shaders into the 1x surface"},
    // Assassin's Creed: Brotherhood (Anvil): shader relaxed math, implicit LOD
    // and 4x-as-1x depth/simple-PS passes lift gameplay 18.3 -> 20.2 fps
    // (+10.4%, 0 faults, clean image on POCO X6 Pro Mali-G615, 2026-11-27).
    {0x5553085D, "alu_round_toward_zero", false,
     "vertex math with the host's rounding"},
    {0x5553085D, "spirv_vs_relaxed_math", int64_t(1),
     "no SM3 zero-multiply emulation in vertex shaders"},
    {0x5553085D, "spirv_ps_relaxed_math", int64_t(1),
     "no SM3 zero-multiply emulation in pixel shaders"},
    {0x5553085D, "spirv_texture_implicit_lod", true,
     "2D texture fetches with the host's LOD"},
    {0x5553085D, "vulkan_depth_4x_as_1x", true,
     "4x depth-only draws into the 1x surface of their samples"},
    {0x5553085D, "vulkan_samples_as_pixels_simple_ps", true,
     "4x draws with simple pixel shaders into the 1x surface"},
};

// Same path/priority as a per-game config file.
static bool ApplyOne(const Quirk& quirk) {
  if (!cvar::ConfigVars) {
    return false;
  }
  if (quirk.host_condition && !quirk.host_condition()) {
    return false;
  }
  if (std::strcmp(quirk.cvar, "vulkan_texture_load_to_image") == 0 &&
      std::holds_alternative<bool>(quirk.value) && std::get<bool>(quirk.value) &&
      !IsTurnipAdreno750OrNewer()) {
    XELOGI("Skipping game quirk '{}' for {:08X}: preserving AFBC/UBWC outside "
           "Turnip Adreno >= 750",
           quirk.cvar, quirk.title_id);
    return false;
  }
  auto it = cvar::ConfigVars->find(quirk.cvar);
  if (it == cvar::ConfigVars->end()) {
    XELOGW("Game quirk for {:08X} references unknown cvar '{}'", quirk.title_id,
           quirk.cvar);
    return false;
  }
  auto* config_var = static_cast<cvar::IConfigVar*>(it->second);
  std::visit(
      [config_var](auto&& value) {
        using V = std::decay_t<decltype(value)>;
        if constexpr (std::is_same_v<V, const char*>) {
          toml::value<std::string> node{std::string(value)};
          config_var->LoadGameConfigValue(&node);
        } else {
          toml::value<V> node{value};
          config_var->LoadGameConfigValue(&node);
        }
      },
      quirk.value);
  return true;
}

size_t Apply(uint32_t title_id) {
  size_t applied = 0;
  for (const auto& quirk : kQuirks) {
    if (quirk.title_id != title_id) {
      continue;
    }
    if (ApplyOne(quirk)) {
      XELOGI("Game quirk for {:08X}: {} ({})", title_id, quirk.cvar,
             quirk.note);
      ++applied;
    }
  }
  return applied;
}

}  // namespace game_quirks
}  // namespace xe
