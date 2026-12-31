<p align="center">
  <img src="docs/assets/xenolith-banner.png" alt="Xenolith — Emulación de Xbox 360 en Android" width="100%">
</p>

<p align="center">
  <strong>Emulador de Xbox 360 de alto rendimiento para Android — optimizado para Adreno, Turnip, Mali y procesadores ARMv8.0.</strong>
</p>

<p align="center">
  <a href="https://github.com/dfdx047/Xenolith/releases/latest"><img alt="Descargar Última Versión" src="https://img.shields.io/github/v/release/dfdx047/Xenolith?include_prereleases&label=Download&color=3DBB2E&style=for-the-badge"></a>
  <a href="https://github.com/dfdx047/Xenolith/releases"><img alt="Total de Descargas" src="https://img.shields.io/github/downloads/dfdx047/Xenolith/total?label=Downloads&color=1E8E3E&style=for-the-badge"></a>
  <img alt="Android 10+" src="https://img.shields.io/badge/Android-10%2B%20(API%2029%2B)-3DDC84?logo=android&logoColor=white&style=for-the-badge">
  <img alt="arm64-v8a" src="https://img.shields.io/badge/ABI-arm64--v8a%20(ARMv8.0%2B)-2B2D31?style=for-the-badge">
  <img alt="Vulkan" src="https://img.shields.io/badge/Vulkan-Adreno%20%7C%20Turnip%20%7C%20Mali-AC162C?logo=vulkan&logoColor=white&style=for-the-badge">
  <a href="LICENSE"><img alt="Licencia AGPL-3.0" src="https://img.shields.io/badge/License-AGPL--3.0-2E7D32?style=for-the-badge"></a>
</p>

<p align="center">
  <a href="README.md">🇺🇸 English</a> · <a href="README.pt-BR.md">🇧🇷 Português (Brasil)</a> · <b>🇪🇸 Español</b>
  <br>
  <a href="CHANGELOG.es.md">📋 Changelog (ES)</a> · <a href="CHANGELOG.md">📋 Changelog (EN)</a> · <a href="CHANGELOG.pt-BR.md">📋 Changelog (PT-BR)</a>
</p>

---

**Xenolith** es un emulador open-source de Xbox 360 para Android mantenido por **[dfdx047](https://github.com/dfdx047)**, basado en **[Xendroid+](https://github.com/phforner0/Xendroid-Plus)** / **[XenDroid](https://github.com/rfandango/XenDroid)** y el núcleo de **[Xenia](https://github.com/xenia-project/xenia)** / **Xenia Canary**.

Con **128 commits sobre upstream** (**63 nuevos commits en `v0.2-beta`**), validados en **50/50 títulos del Top 50 + 121 títulos extra (733+ ejecuciones auditadas visualmente)** en cuatro GPUs móviles distintas (**Adreno 830**, **Adreno 650**, **Mali-G615** y **Adreno 610**) y **46 perfiles recomendados integrados**, Xenolith ofrece ritmo de fotogramas estable, grandes desbloqueos AAA (*GTA V*, *Far Cry 3*, *FIFA 17/18*, *PES 2017/2018*, *Watch Dogs*, *Skyrim*, *AC IV*), gran ahorro térmico y energético, compatibilidad con ARMv8.0 y una interfaz adaptativa totalmente rediseñada.

> [!NOTE]
> **Versión actual: `v0.2-beta` (`versionCode 200`).** Las versiones oficiales se compilan ahora como **APK Release firmado y optimizado con R8 (~25 MB)** usando el ID de paquete permanente `dev.dfd.xenolith` y la clave oficial. Se instala **directamente encima de `v0.1-beta`** sin desinstalar y conservando partidas guardadas, perfiles, drivers y ajustes.

---

## Interfaz, Nuevas Opciones y Capturas Reales

### Launcher Horizontal y Nueva Experiencia de Ajustes (Portátiles y Tablets)

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-library.png" alt="Biblioteca de Xenolith v0.2-beta en Horizontal" width="90%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-settings.png" alt="Ajustes Adaptativos Lista-Detalle" width="48%">
  <img src="docs/assets/screenshots/ui-landscape-settings-graphics.png" alt="Gráficos con Bloqueo Inteligente de 30 FPS" width="48%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-theme-picker.png" alt="Selector Manual de Color del Tema con Contraste WCAG AA" width="48%">
  <img src="docs/assets/screenshots/ui-landscape-system-cache.png" alt="Límite Automático LRU Ampliado" width="48%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-game-details.png" alt="Ficha Rediseñada del Juego" width="48%">
  <img src="docs/assets/screenshots/ui-landscape-pergame.png" alt="Ajustes por Juego" width="48%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-logs.png" alt="Exportación de Logs Sanitizados en 1 Toque" width="48%">
  <img src="docs/assets/screenshots/ui-landscape-about.png" alt="Pantalla Acerca de Rediseñada (0.2-beta)" width="48%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-drivers.png" alt="Gestor de Drivers GPU de Xenolith" width="60%">
</p>

### Menú en Juego con Liquid Glass y HUD Ligero

<p align="center">
  <img src="docs/assets/screenshots/ui-ingame-menu-glass.png" alt="Menú en Juego con Tema y Liquid Glass en Vivo" width="48%">
  <img src="docs/assets/screenshots/ui-ingame-hud-menu.png" alt="Interruptores Individuales por Métrica del HUD" width="48%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/ui-ingame-hud-lean.png" alt="HUD Ligero en Vivo sobre PES 2018" width="80%">
</p>

### Interfaz Vertical (Smartphones)

<p align="center">
  <img src="docs/assets/screenshots/ui-portrait-library.png" alt="Biblioteca de Xenolith en Vertical" width="31%">
  &nbsp;&nbsp;
  <img src="docs/assets/screenshots/ui-portrait-settings.png" alt="Ajustes en Vertical" width="31%">
  &nbsp;&nbsp;
  <img src="docs/assets/screenshots/ui-portrait-drivers.png" alt="Pantalla de Drivers en Vertical" width="31%">
</p>

### Correcciones Gráficas y Rendimiento — Antes (Xendroid+) vs Después (Xenolith)

<p align="center">
  <img src="docs/assets/screenshots/compare-halo-reach.png" alt="Halo Reach Antes vs Después" width="95%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/compare-rottr.png" alt="Rise of the Tomb Raider Antes vs Después" width="95%">
</p>

### Capturas en Juego (`v0.2-beta` y `v0.1-beta`)

<p align="center">
  <img src="docs/assets/screenshots/game-gtav.png" alt="Grand Theft Auto V en Los Santos" width="32%">
  <img src="docs/assets/screenshots/game-farcry3.png" alt="Far Cry 3 (Corrección VdSwap, 30 FPS)" width="32%">
  <img src="docs/assets/screenshots/game-fifa17.png" alt="FIFA 17" width="32%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/game-pes2018-mali.png" alt="PES 2018 en Arm Mali (Uniformes Corregidos)" width="32%">
  <img src="docs/assets/screenshots/game-fifa14.png" alt="2014 FIFA World Cup" width="32%">
  <img src="docs/assets/screenshots/game-ac4.png" alt="Assassin's Creed IV: Black Flag en Mali" width="32%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/game-watchdogs.png" alt="Watch Dogs" width="24%">
  <img src="docs/assets/screenshots/game-forza-horizon.png" alt="Forza Horizon" width="24%">
  <img src="docs/assets/screenshots/game-space-marine.png" alt="Warhammer 40,000: Space Marine" width="24%">
  <img src="docs/assets/screenshots/game-dmc4.png" alt="Devil May Cry 4" width="24%">
</p>

---

## Novedades Clave de `v0.2-beta`

- **Smart Frame Pacer v3 (Bloqueo 30 FPS sin Slowdown):** Fija la presentación en **30,0 FPS** con estimador EWMA y preservación de fase manteniendo la simulación interna al 100% (lógica 60 Hz) — reduce presentaciones Vulkan entre **-37% y -75%**, consumo hasta **-55% W** (*Max Payne 3*, *DMC4* `-75%` en Odin 3) y temperatura SoC hasta **-12 °C** (*CoD: Black Ops*), con **46 perfiles validados** integrados en `recommended.json` (22 perfiles Smart 30 v3).
- **ZeroFG v1.3.0 y Guardia KGSL en Adreno 8xx:** Motor **ZeroFG** actualizado a **v1.3.0** (`2d15f6e9`, incluyendo fix de `sync_fd == -1` en Mali) y protección contra cuelgues GPU por preempción KGSL en Turnip Adreno 8xx.
- **Corrección Física de `VdSwap` desbloquea *Far Cry 3*:** Traducir `VdSetSystemCommandBufferGpuIdentifierAddress` mediante `Memory::GetPhysicalAddress` (en vez de la máscara `0x1FFFFFFF`) desbloquea ***Far Cry 3*** de la pantalla negra en el frame 2 a **30,0 FPS fijos** en Odin 3 y RP5 (y menús en Mi A3), además de corregir *2014 FIFA World Cup* y *Midnight Club: LA*.
- **Readback Mali sin Caché + Quirks FIFA y PES:** Nueva flag `vulkan_shared_memory_host_visible_uncached` + quirks por título para **FIFA 14/17/18/19** y **PES 2017/2018**, recuperando césped/gradas en FIFA y eliminando el **100% de las siluetas negras** en *PES 2017* (**43,2 FPS**) y *PES 2018* (**39,4 FPS**) en Mali-G615.
- **Corrección Post-Título en *Skyrim* + 10 Fixes Sistémicos:** Quirk automático `guest_scheduler = false` en *Skyrim* (**30,0 FPS** en RP5 y POCO, **29,9 FPS** en Helgen en Odin 3) + descompresión LDI LZX, `NtAllocate/FreeEncryptedMemory`, APC/wait-queue cooperativos, `PM4_EVENT_WRITE_CFL`, `rt_cache_scissor_offset_claims`, *ROTTR* `force_depth_clamp`, FPSCR/`mffs` y `HostPathEntry` tras `WriteSync`.
- **Rediseño Completo de Interfaz:** Migración interna (`xendroid` → `xenolith`), diseños adaptativos para tablets/móviles, **Selector Manual de Color** con contraste WCAG AA, **Opciones avanzadas desplegables**, ficha de juego y Acerca de renovadas, ayudas en 3 idiomas, **límite LRU ampliado** a todo `compose/cache` (sin tocar partidas) y **exportación sanitizada de logs en 1 toque**.
- **Menú en Juego Liquid Glass y HUD Ligero:** Sincronización en vivo del tema y *Liquid Glass* en `:emu`, ocultando controles no disponibles; HUD compacto por defecto (FPS, frame time, CPU, GPU y temp. SoC; gráfica desactivada por defecto) con interruptores por métrica y lectura corregida de SoC, GPU KGSL, batería y envíos Vulkan por segundo.
- **APK Release Firmado (~25 MB):** Compilación Release con R8 y `shrinkResources` (`dev.dfd.xenolith`, `versionCode 200`), reduciendo casi a la mitad el tamaño (~49 MB → ~25 MB) y actualizando directo encima de `v0.1-beta`.

---

## Benchmarks Reales y Matriz de Juegos Probados (`v0.2-beta`)

Todas las mediciones se auditaron visualmente mediante capturas en **4 GPUs móviles reales** (`AYN Odin 3` Turnip v32, `Retroid Pocket 5` `vulkan.purple.so` limitado `0/0`, `POCO X6 Pro` Arm Mali Vendor, `Xiaomi Mi A3` Adreno 610 Vendor).

### 1. Matriz Consolidada Multi-Dispositivo (`50/50` Top 50 + `121` Títulos Extra Auditados)

| Juego (Title ID) | AYN Odin 3 (Adreno 830 · Turnip v32) | Retroid Pocket 5 (Adreno 650 · `0/0`) | POCO X6 Pro (Mali-G615 · Arm Vendor) | Xiaomi Mi A3 (Adreno 610) |
|---|---|---|---|---|
| ***Grand Theft Auto V*** (`545408A7`) | **29,5–30,1 FPS** (Los Santos / Prólogo) | **14,3 FPS** (Vinewood Hills, `0` `DEVICE_LOST`) | **12,8 FPS** (Vinewood Hills, Mali limpio) | — *(sin espacio para 14,5 GB)* |
| ***Far Cry 3*** (`5553088C`) | **30,0 FPS** (selva, limpio post-`VdSwap`) | **30,0 FPS** (gameplay, `0` faults) | **6,1–10,6 FPS** (escena 3D Vaas, bloques Mali) | **4,3–4,4 FPS** (menús limpios post-`VdSwap`) |
| ***Assassin's Creed IV: Black Flag*** (`555308C2`) | **47,4 FPS** (cubierta; *bug franjas en 8 Elite*) | **13,6 FPS** (`>350s`, `0` `DEVICE_LOST`) | **14,7–15,1 FPS** (cubierta, limpio) | **2,8 FPS** (menú 3D limpio) |
| ***2014 FIFA World Cup*** (`454109D4`) | **59,9 FPS** (BRA vs ARG limpio) | **33,2–49,7 FPS** (partido limpio) | **24,2–24,8 FPS** (césped restaurado Mali) | — |
| ***FIFA 17*** (`454109F4`) | **59,9 FPS** (partido iluminado limpio) | Listo en suite | **18,5 FPS** pre-quirk *(quirk activo en APK final)* | — |
| ***FIFA 18*** (`454109F8`) | **60,0 FPS** entreno / **29,9 FPS** escena | — | — | — |
| ***PES 2017*** (`4A3007D1`) | **58,2 FPS** (limpio) | **57,3 FPS** (limpio, `0` `DEVICE_LOST`) | **43,2 FPS** (uniformes 100% corregidos en Mali) | — |
| ***PES 2018*** (`4A3007D3`) | **59,9 FPS** (limpio) | **50,7–60,0 FPS** (limpio) | **39,4 FPS** (uniformes 100% corregidos en Mali) | — |
| ***Forza Horizon 1*** (`4D5309C9`) | **29,8 FPS** (gameplay) | **12,8–13,8 FPS** | **15,5 FPS** (MSAA 4× nativo Mali) | **3,8 FPS** (intro 3D) |
| ***Watch Dogs*** (`555308B7`, Disc 1+2) | **29,9 FPS** (apertura *Maurice* / Disc 1+2) | — *(falta espacio p/ Disc 1)* | **22,2 FPS** (apertura limpia en Mali) | 39% instalación *(límite de espacio)* |
| ***The Elder Scrolls V: Skyrim*** (`425307E6`) | **29,9 FPS** (Helgen) | **30,0 FPS** (quirk `guest_scheduler=false`) | **30,0–30,1 FPS** (sin bloqueo `0/s`) | **29,0 FPS** (quirk OK) |
| ***Red Dead Redemption*** (`5454082B`) | **29,8 FPS** (*Armadillo Station*) | **17,9–18,5 FPS** | **6,6–6,8 FPS** | **1,6 FPS** (título 3D) |
| ***Rise of the Tomb Raider*** (`53510823`) | **29,9 FPS** (limpio Turnip v32) | **4,2 FPS** (carga pesada) | **11,9–12,9 FPS** (mosaicos oscuros Mali) | **1,8 FPS** (título) |
| ***Dante's Inferno*** (`454108CF`) | **60,0 → 29,9 FPS** (Smart 30 v3) | **60,0 → 30,0 FPS** (Smart 30 v3) | **59,8 → 29,9 FPS** (Smart 30 v3) | **22,0 FPS** (apertura 3D) |
| ***Devil May Cry 4*** (`434307DF`) | **60,0 → 30,0 FPS** (Smart 30 v3) | **58,6 → 30,0 FPS** (Smart 30 v3) | **59,5 → 30,0 FPS** (Smart 30 v3) | **3,2 FPS** (título) |
| ***Mortal Kombat: Komplete*** (`575207FD`) | **59,5 → 30,0 FPS** (Smart 30 v3) | **30,0 FPS** (Smart 30 v3) | **47,1 → 30,0 FPS** (Smart 30 v3) | **8,6 FPS** |
| ***Metal Gear Rising*** (`4B4E080A`) | **60,0 → 30,0 FPS** (Smart 30 v3) | **60,0 → 30,0 FPS** (Smart 30 v3) | **60,0 → 30,0 FPS** (Smart 30 v3) | **2,8 FPS** (título 3D) |
| ***Midway Arcade Origins*** (`5752082F`) | **60,0 → 30,0 FPS** (Smart 30 v3) | **30,0 FPS** (**-53%** Vulkan) | **60,0 → 30,0 FPS** (Smart 30 v3) | **49,5 → 30,0 FPS** (**-45%** Vulkan) |
| ***Watchmen: The End Is Nigh*** (`575287EA`) | **118,5 → 29,9 FPS** (**-72%** Vulkan) | **60,0 → 30,0 FPS** (**-53%** Vulkan) | **119,5 → 30,0 FPS** (**-75%** Vulkan) | **~40 FPS** (base) |
| ***Rayman Origins*** (`55530884`) | **60,0 → 30,1 FPS** (Smart 30 v3) | **30,0 FPS** (**-54%** Vulkan) | **59,8 → 30,0 FPS** (Smart 30 v3) | **32,2 → 30,3 FPS** (Smart 30 v3) |
| ***Quake 4*** (`415607D1`) | **60,0 FPS** (cinemática) | **59,5 FPS** (cinemática) | **60,0 FPS** (cinemática) | **17,2 FPS** (gameplay 1.ª persona) |
| ***Nickelodeon TMNT*** (`415608FD`) | — | — | — | **19,2–23,8 FPS** (gameplay 3D azotea) |

### 2. Eficiencia de Smart Frame Pacer v3 (30 FPS en Pantalla al 100% de Velocidad Interna)

| Juego | Odin 3 (Turnip v32) | Retroid Pocket 5 (`0/0`) | POCO X6 Pro (Arm Mali) |
|---|---|---|---|
| ***Watchmen: The End Is Nigh*** | `118,5 → 29,9 FPS` (**-72%** Vulkan, **-17% W**) | `60,0 → 30,0 FPS` (**-53%** Vulkan, **-2 °C** SoC) | `119,5 → 30,0 FPS` (**-75%** Vulkan) |
| ***Sonic & All-Stars Racing*** | `118,6 → 30,1 FPS` (**-71%** Vulkan, **-30% W**) | `36,9 → 30,1 FPS` (**-7 p.p.** CPU, **-1 °C** SoC) | `15,9 FPS` *(sin caída `<30`)* |
| ***Devil May Cry 4*** | `60,0 → 29,9 FPS` (**-75% W** en catedral/Odin 3) | `58,6 → 29,4–30,0 FPS` (**-42%** Vulkan, **-8 a -13 °C** SoC) | `59,5 → 30,0 FPS` (**-47%** Vulkan, 100% guest) |
| ***Max Payne 3*** | `32,9 → 29,9 FPS` (**-55% W** consumo) | `33,0 → 29,8 FPS` (**-14%** Vulkan) | `32,9 → 29,9 FPS` (100% guest) |
| ***Darksiders*** | `73,6 → 30,0 FPS` (**-57%** Vulkan, **-25% W**) | `60,0 → 30,0 FPS` (**-49%** Vulkan, **-12 p.p.** GPU) | `60,0 → 30,0 FPS` (**-56%** Vulkan) |
| ***Virtua Tennis 3*** | `60,0 → 30,0 FPS` (**-47%** Vulkan, **-42% W**, SoC `66→38 °C`) | `48,7 → 30,0 FPS` (**-37%** Vulkan, **-5 p.p.** GPU) | `60,0 → 30,0 FPS` (**-47%** Vulkan, `-2,0 °C` bat) |
| ***007: Quantum of Solace*** | `60,0 → 30,0 FPS` (**-47%** Vulkan, **-33% W**) | `60,0 → 30,0 FPS` (**-49%** Vulkan, **-13 p.p.** GPU) | `60,0 → 30,0 FPS` (**-47%** Vulkan) |
| ***Call of Juarez: Bound in Blood*** | `60,0 → 30,1 FPS` (**-53%** Vulkan) | `60,0 → 30,0 FPS` (**-56%** Vulkan, **-13 p.p.** GPU) | `44,5 → 30,1 FPS` (cañón 3D) |

### 3. Comparativa Directa (Xendroid+ vs Xenolith)

#### AYN Odin 3 (Snapdragon 8 Elite · Adreno 830)
| Juego (misma escena de gameplay) | Xendroid+ (Base Anterior) | Xenolith | Mejora Real (FPS · Visual · Hardware) |
|---|---|---|---|
| **Halo: Reach** (*Winter Contingency*) | **13,3–13,7 fps**, GPU **99%**, CPU 338%, RAM 1934 MB — bloques amarillos/verdes | **30,0 fps fijos**, GPU **81%**, CPU 276%, RAM 1736 MB — **imagen 100% limpia** | **+126% FPS**, **GPU -18 p.p.**, **CPU -18%**, **RAM -198 MB**, corrupción eliminada |
| **Rise of the Tomb Raider** (*Ascension*) | **Pantalla verde oliva sólida**, CPU 253%, GPU 94%, SoC 73 °C, RAM 1766 MB | **Montaña nevada 3D + HDR**, **24,2 fps** (Vendor) / **29,9 fps** (Turnip v32), SoC 64 °C, RAM 1411 MB | **De injugable → jugable limpio**, **CPU -33%**, **RAM -355 MB**, **-8 °C SoC** |
| **Warhammer 40K: Space Marine** | ~13,7 fps (Qualcomm Vendor) | **30,0 fps fijos** con perfil **Turnip v32** integrado | **+119% FPS** de fábrica |
| **Forza Horizon** (autopista Colorado) | 30,0 fps, CPU 207%, GPU 80%, SoC 62 °C, RAM 1904 MB | **29,8–30,0 fps fijos**, CPU 169%, GPU 79%, SoC 59 °C, RAM 1661 MB | **CPU -18%**, **RAM -243 MB**, **-3 °C SoC** |
| **Crysis 3** (cubierta bajo lluvia) | Aún en el menú `WELCOME` | **30,6–31,2 fps fijos** en gameplay 3D | Arranque/shaders más rápidos + 31 fps |

#### Retroid Pocket 5 (Snapdragon 865 · Adreno 650) — FPS + Watts y °C
| Juego (misma escena de gameplay) | Xendroid+ (GPU 905 MHz) | Xenolith (Estándar 630 MHz) | Ganancia FPS | Eficiencia Térmica y Energía |
|---|---:|---:|---:|---|
| **Gears of War** (celda de Marcus) | **6,1 fps** (101 °C GPU, 95 °C CPU) | **15,4–21,9 fps** (66 °C GPU, 82 °C CPU, 7,4 W) | **+152% (2,52×)** | **-35 °C GPU**, -13 °C CPU |
| **Skate 3** (plaza PCU) | **8,8 fps** (**22,2 W**, 87 °C GPU) | **20,4–25,0 fps** (**8,1 W**, 64 °C GPU, 77 °C CPU) | **+132% (2,32×)** | **-64% Watts**, -23 °C GPU |
| **Forza Horizon** (autopista Colorado) | **5,2 fps** (**8,5 W**, 76 °C GPU) | **12,0–13,8 fps** (**5,1 W**, 52 °C GPU) *(20–21 fps T30)* | **+131% (2,31×)** | **-40% Watts**, -24 °C GPU |
| **Fallout: New Vegas** (Doc Mitchell) | **4,8 fps** (**7,9 W**, 102 °C GPU) | **9,6–21,1 fps** (**4,5 W**, 60 °C GPU, 72 °C CPU) | **+100% (2,00×)** | **-43% Watts**, **-42 °C GPU** |
| **Red Dead Redemption** (Marston) | **5,5 fps** (7,9 W, 98 °C GPU) | **10,0–18,5 fps** (7,0 W, 66 °C GPU, 87 °C CPU) | **+82% (1,82×)** | **-32 °C GPU** |
| **Left 4 Dead GOTY** (azotea No Mercy) | Atrapado en *Press Start* + `"PPPP PPP"` | **29,8 fps fijos**, texto legible (7,1 W, 60 °C GPU) | **Gameplay inmediato** | **Fuente corregida** + -28 °C GPU |

#### POCO X6 Pro (Mali-G615) y Xiaomi Mi A3 (Snapdragon 665 / Adreno 610)
- **POCO X6 Pro (Arm Mali r44p1):** MSAA 4× nativo por hardware en *Forza Horizon 1 y 2* (**+28% a +39% FPS**, `15,3–16,1 fps`), *Gears of War: Judgment* (**+42,6%**, `13,4 fps`), *AC: Brotherhood* (`20,5 fps`), *PES 2017* (`43,2 fps`) y *PES 2018* (`39,4 fps`) con **100% de uniformes corregidos**, *GTA V* (`12,8 fps`), *Watch Dogs* (`22,2 fps`), *AC IV* (`15,1 fps`), *CoD MW2* (`60,0 fps`), *Max Payne 3* (`33,1 fps`), *Dead Space 2* (`29,9 fps`).
- **Xiaomi Mi A3 (Adreno 610, ARMv8.0):** Xendroid+ `0.3.1` se cierra al abrir (`libe.so` ARMv8.2); Xenolith arranca y ejecuta **77+ juegos** (*Dreamcast Collection* `54,7 fps`, *Midway Arcade* `53,9 → 30,0 fps`, *Watchmen* `40,0 fps`, *Rayman Origins* `35,8 → 30,3 fps`, *Tenchu Z* `30,0 fps`, *Skyrim* `29,0 fps`, *GTA: San Andreas* `23,1 fps`, *TMNT* `23,8 fps`, *Quake 4* `17,2 fps`, menús de *Far Cry 3* desbloqueados a `4,4 fps`).

---

## Roadmap

### `v0.1-beta` — Base y Optimización Multi-GPU *(Completado)*
- [x] Compilación base ARMv8.0 + outlined atomics (compatibilidad con Snapdragon 665 y SoCs 64-bit antiguos).
- [x] MSAA 4× nativo por hardware en Arm Mali (*Forza Horizon 1 y 2*) + quirks UE3.
- [x] Correcciones gráficas y de rendimiento en Adreno 8xx/6xx (*Halo: Reach*, *Rise of the Tomb Raider*, *Left 4 Dead GOTY*).
- [x] Perfil Xbox automático al primer inicio, límite LRU de 4 GiB en shaders, firma permanente `dev.dfd.xenolith` y actualizador SemVer.

### `v0.2-beta` — Rediseño de Interfaz, Smart Pacing y Compatibilidad AAA *(Completado — Versión Actual)*
- [x] **Smart Frame Pacer v3** (`smart_30fps_lock` sin slowdown, `-37%` a `-75%` envíos Vulkan, hasta `-55%` a `-75%` energía) + **46 perfiles recomendados validados**.
- [x] **ZeroFG v1.3.0** + protección contra bloqueos GPU KGSL en Turnip Adreno 8xx.
- [x] **Corrección de dirección física en `VdSwap`** desbloqueando *Far Cry 3* (30,0 FPS), *2014 FIFA World Cup* y *Midnight Club: LA*.
- [x] **Readback Mali sin caché** + quirks corrigiendo *FIFA 14/17/18/19* y siluetas negras en *PES 2017/2018*.
- [x] **Quirk de *Skyrim*** + 10 correcciones sistémicas de kernel, GPU, PPC y VFS (`day2-sysfix`).
- [x] **Rediseño completo de la interfaz:** diseños adaptativos para tablets/móviles, Selector Manual de Color (WCAG AA), Opciones avanzadas desplegables, Ficha de Juego y Acerca de renovadas, límite LRU para todo `compose/cache`, exportación de logs sanitizados en 1 toque, Menú en Juego Liquid Glass y HUD de Rendimiento ligero con sensores corregidos.
- [x] **Auditoría en 4 dispositivos:** 50/50 Top 50 + 121 títulos extra (733 ejecuciones) + APK Release firmado (~25 MB).

### `v0.3-beta` — Correcciones Dirigidas, Audio y Expansión de Catálogo *(Planeado)*
- [ ] Corregir artefactos de **franjas negras en títulos de Ubisoft** (*Assassin's Creed* y derivados) en Snapdragon 8 Elite (Adreno 830 / Turnip v32).
- [ ] Corregir **Issue #4** (*Resident Evil Revelations 2*): regresión del tamaño del búfer de audio low-latency con *Adaptive audio buffer* activado.
- [ ] Investigar artefactos exclusivos del driver propietario Arm Mali (bloques negros residuales en *Far Cry 3*, mosaicos oscuros en *Rise of the Tomb Raider*).
- [ ] Investigar renderizado 3D negro *cross-driver* (*Saints Row: The Third*, *L.A. Noire*, *Shift 2: Unleashed*, *Test Drive: Ferrari Racing Legends*) y geometría gris en *Halo: CE Anniversary*.
- [ ] Investigar cierres de guest en *Metro 2033* (`0x8291DF68`) y *Borderlands: GOTY* (`XThread000A`).
- [ ] Validar **Lote 14 de Smart Frame Pacer v3** (*Apache: Air Assault*, *Top Gun: Hard Lock*, *Supreme Commander 2*, *ShellShock 2*) y ampliar pruebas en los 156 títulos restantes del archivo.

### `v1.0` — Hito Estable *(Futuro)*
- [ ] Estabilidad amplia en títulos AAA en GPUs Adreno, Turnip y Arm Mali.
- [ ] Personalización avanzada de controles físicos y táctiles en pantalla.
- [ ] Canal estable de actualizaciones en la app listo para producción y perfiles compartidos.

---

## Guía de Drivers Recomendados por Dispositivo

| Dispositivo / GPU | Driver Recomendado | Cuándo Cambiar de Driver |
|---|---|---|
| **Adreno 8xx (Odin 3)** | **Qualcomm System (Vendor)** | **Turnip mainline v32 (`TU_DEBUG=sysmem`)** para *Space Marine* (+119%), *Rise of the Tomb Raider* (+18%), *Skyrim* (+9,5%). |
| **Adreno 650 (RP5)** | **Qualcomm System (Vendor)** | **MrPurple666 Turnip T30** para *Fallout: NV* (+59% + corrige oscuridad), *Forza Horizon* (20–21 fps), *RDR* (14,3 fps); **Turnip K11 R8** para *CoD 4* (34,9 fps) y *Gears 1* (18 fps). |
| **Mali-G615 (POCO X6 Pro)** | **Arm Mali System (r44p1)** | Mantener driver del sistema — **evitar PanVK** (inestable en Valhall/5.ª gen). |
| **Adreno 610 (Mi A3 / SD665)** | **Turnip K11 R8** | Mejores FPS y evita `DEVICE_LOST`; usar System Vendor en *Batman: The Telltale Series*. |

---

## Requisitos e Instalación

- **Sistema:** Android 10 o superior (API 29+)
- **CPU:** ARM de 64 bits (`arm64-v8a`, **compatible con ARMv8.0+**)
- **GPU:** Compatible con Vulkan (Adreno 6xx/7xx/8xx, Turnip o Arm Mali)
- **Juegos:** Tus propios respaldos legales de Xbox 360 (`.iso`, `.zar` o paquetes GOD)

### Cómo Instalar y Actualizar
1. Descarga `Xenolith-v0.2-beta.apk` (APK Release firmado, ~25 MB) desde la página de **[Releases](https://github.com/dfdx047/Xenolith/releases)**.
2. **Instalación nueva:** Instala el APK en tu Android (convive sin conflictos junto a Xendroid+), concede el permiso de almacenamiento y selecciona tu carpeta de juegos.
3. **Actualizando desde `v0.1-beta`:** Solo instala `Xenolith-v0.2-beta.apk` **directamente encima de `v0.1-beta`**; todas tus partidas, perfiles, drivers y ajustes se migran y conservan automáticamente.

---

## Créditos y Agradecimientos

Xenolith se apoya en el increíble trabajo de proyectos y desarrolladores open-source:

- **[Xenia](https://github.com/xenia-project/xenia)** y **[Xenia Canary](https://github.com/xenia-canary/xenia-canary)** — núcleo de emulación de Xbox 360.
- **[XenDroid](https://github.com/rfandango/XenDroid)** por **[rfandango](https://github.com/rfandango)** — port original de Xenia para Android.
- **[Xendroid+](https://github.com/phforner0/Xendroid-Plus)** por **[phforner0](https://github.com/phforner0)** — fork base con interfaz Jetpack Compose sobre el que nace Xenolith.
- **Mesa / Turnip / Freedreno y mantenedores de drivers** — K11MCH1, MrPurple666, AdrenoTools y desarrolladores de Mesa.
- **Metadatos y Terceros** — [x360db](https://github.com/xenia-manager/x360db), Snapdragon GSR (SGSR1), ZeroFG, Win-FG, LSFG y bibliotecas listadas en [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).
- **Fork Xenolith, Quirks de GPU, Port ARMv8.0, Rediseño de Interfaz y Benchmarks** — **[dfdx047](https://github.com/dfdx047)**.

---

## Licencia y Aviso Legal

El código propio de Xenolith está licenciado bajo **[GNU Affero General Public License v3.0 o posterior](LICENSE)**, manteniendo pleno cumplimiento con la licencia AGPL-3.0 de Xendroid+. El código procedente de Xenia, XenDroid y componentes de terceros conserva sus licencias originales (consulta [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)).

Xenolith es un proyecto open-source sin fines comerciales para investigación, preservación e ingeniería de rendimiento. No está afiliado ni respaldado por Microsoft Corporation; Xbox y Xbox 360 son marcas registradas de Microsoft Corporation. **No se incluyen ni distribuyen juegos, ROMs, firmware, claves ni material con derechos de autor.**

## Cómo dar crédito

Si haces fork, redistribuyes o reutilizas código escrito por **DFD (dfdx047)** en Xenolith, conserva [LICENSE](LICENSE), [NOTICE](NOTICE), [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md), los encabezados de copyright/SPDX en los archivos de autoría de **DFD (dfdx047)** y la atribución en la pantalla **Acerca de** (término adicional de la **Sección 7(b)** de la AGPLv3 solo para la parte de DFD (dfdx047) — consulta [NOTICE](NOTICE)), acreditando a **DFD (dfdx047)** ([https://github.com/dfdx047/Xenolith](https://github.com/dfdx047/Xenolith)) junto con **Xendroid+** (`phforner0`), **XenDroid**, **Xenia** y todos los colaboradores upstream.
