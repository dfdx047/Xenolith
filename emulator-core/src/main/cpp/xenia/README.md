# Xenia source tree (Android arm64)

This directory holds the Xenia Xbox 360 emulator core that the Android app builds
into `libe.so`. It descends from [Xenia](https://github.com/xenia-project/xenia),
[Xenia Canary](https://github.com/xenia-canary/xenia-canary) and
[Xenia Edge](https://github.com/has207/xenia-edge), with the ARM64 work credited in
`THIRD-PARTY-NOTICES.md` at the repository root.

Only the Android arm64 build remains: the A64 JIT (`src/xenia/cpu/backend/a64`), the
Vulkan GPU backend, and the Android audio and input glue in `emulator-core/src/main/cpp`.
The desktop targets of upstream (x64 JIT, D3D12, Metal, SDL, XAudio2, wxWidgets UI,
desktop tools and build scripts) were removed.

The tree is built by Gradle through `emulator-core/src/main/cpp/CMakeLists.txt`; see
`BUILD.md` at the repository root. `XENIA_BUILD_TESTS=ON` adds the PPC instruction test
runner (`src/xenia/cpu/ppc/testing`).

Documentation on the CPU, GPU and kernel emulation is in [docs/](docs/). The code is
under the BSD license in [LICENSE](LICENSE); third-party code keeps its own license.
