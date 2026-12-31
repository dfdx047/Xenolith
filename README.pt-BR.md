<p align="center">
  <img src="docs/assets/xenolith-banner.png" alt="Xenolith — Emulação de Xbox 360 no Android" width="100%">
</p>

<p align="center">
  <strong>Emulador de Xbox 360 de alta performance para Android — otimizado para Adreno, Turnip, Mali e processadores ARMv8.0.</strong>
</p>

<p align="center">
  <a href="https://github.com/dfdx047/Xenolith/releases/latest"><img alt="Baixar Última Versão" src="https://img.shields.io/github/v/release/dfdx047/Xenolith?include_prereleases&label=Download&color=3DBB2E&style=for-the-badge"></a>
  <a href="https://github.com/dfdx047/Xenolith/releases"><img alt="Total de Downloads" src="https://img.shields.io/github/downloads/dfdx047/Xenolith/total?label=Downloads&color=1E8E3E&style=for-the-badge"></a>
  <img alt="Android 10+" src="https://img.shields.io/badge/Android-10%2B%20(API%2029%2B)-3DDC84?logo=android&logoColor=white&style=for-the-badge">
  <img alt="arm64-v8a" src="https://img.shields.io/badge/ABI-arm64--v8a%20(ARMv8.0%2B)-2B2D31?style=for-the-badge">
  <img alt="Vulkan" src="https://img.shields.io/badge/Vulkan-Adreno%20%7C%20Turnip%20%7C%20Mali-AC162C?logo=vulkan&logoColor=white&style=for-the-badge">
  <a href="LICENSE"><img alt="Licença AGPL-3.0" src="https://img.shields.io/badge/License-AGPL--3.0-2E7D32?style=for-the-badge"></a>
</p>

<p align="center">
  <a href="README.md">🇺🇸 English</a> · <b>🇧🇷 Português (Brasil)</b> · <a href="README.es.md">🇪🇸 Español</a>
  <br>
  <a href="CHANGELOG.pt-BR.md">📋 Changelog (PT-BR)</a> · <a href="CHANGELOG.md">📋 Changelog (EN)</a> · <a href="CHANGELOG.es.md">📋 Changelog (ES)</a>
</p>

---

O **Xenolith** é um emulador open-source de Xbox 360 para Android mantido por **[dfdx047](https://github.com/dfdx047)**, evoluído a partir do **[Xendroid+](https://github.com/phforner0/Xendroid-Plus)** / **[XenDroid](https://github.com/rfandango/XenDroid)** sobre o núcleo do **[Xenia](https://github.com/xenia-project/xenia)** / **Xenia Canary**.

Com **128 commits sobre o upstream** (**63 novos commits na `v0.2-beta`**), validados em **50/50 títulos do Top 50 + 121 jogos extras (733+ rodadas auditadas visualmente)** em quatro GPUs móveis diferentes (**Adreno 830**, **Adreno 650**, **Mali-G615** e **Adreno 610**) e **46 perfis recomendados embutidos**, o Xenolith entrega ritmo de quadros estável, grandes avanços em jogos AAA (*GTA V*, *Far Cry 3*, *FIFA 17/18*, *PES 2017/2018*, *Watch Dogs*, *Skyrim*, *AC IV*), forte economia de energia e temperatura, suporte amplo a ARMv8.0 e uma interface completamente renovada.

> [!NOTE]
> **Versão atual: `v0.2-beta` (`versionCode 200`).** Os lançamentos oficiais agora são compilados em **APK Release assinado e enxugado com R8 (~25 MB)** usando o pacote permanente `dev.dfd.xenolith` e a mesma chave oficial. Ele instala **direto por cima da `v0.1-beta`** sem precisar desinstalar e sem perder saves, perfis, drivers ou configurações!

---

## Interface, Novas Opções & Capturas Reais

### Launcher na Horizontal & Novas Configurações (Portáteis & Tablets)

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-library.png" alt="Biblioteca do Xenolith v0.2-beta na Horizontal" width="90%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-settings.png" alt="Configurações em Lista e Detalhe" width="48%">
  <img src="docs/assets/screenshots/ui-landscape-settings-graphics.png" alt="Gráficos com Trava Inteligente de 30 FPS" width="48%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-theme-picker.png" alt="Seletor Manual de Cor do Tema com Contraste WCAG AA" width="48%">
  <img src="docs/assets/screenshots/ui-landscape-system-cache.png" alt="Limite Automático LRU Expandido" width="48%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-game-details.png" alt="Ficha Redesenhada do Jogo" width="48%">
  <img src="docs/assets/screenshots/ui-landscape-pergame.png" alt="Ajustes por Jogo com Banner de Destaque" width="48%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-logs.png" alt="Exportação de Logs Sanitizados em 1 Toque" width="48%">
  <img src="docs/assets/screenshots/ui-landscape-about.png" alt="Nova Tela Sobre (0.2-beta)" width="48%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-drivers.png" alt="Gerenciador de Drivers GPU do Xenolith" width="60%">
</p>

### Menu In-Game com Liquid Glass & HUD de Desempenho Enxuta

<p align="center">
  <img src="docs/assets/screenshots/ui-ingame-menu-glass.png" alt="Menu In-Game com Tema e Liquid Glass ao Vivo" width="48%">
  <img src="docs/assets/screenshots/ui-ingame-hud-menu.png" alt="Botões Individuais por Métrica da HUD" width="48%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/ui-ingame-hud-lean.png" alt="HUD Enxuta Ao Vivo sobre PES 2018" width="80%">
</p>

### Interface na Vertical (Smartphones)

<p align="center">
  <img src="docs/assets/screenshots/ui-portrait-library.png" alt="Biblioteca do Xenolith na Vertical" width="31%">
  &nbsp;&nbsp;
  <img src="docs/assets/screenshots/ui-portrait-settings.png" alt="Configurações na Vertical" width="31%">
  &nbsp;&nbsp;
  <img src="docs/assets/screenshots/ui-portrait-drivers.png" alt="Tela de Drivers na Vertical" width="31%">
</p>

### Correções Gráficas & Desempenho — Antes (Xendroid+) vs Depois (Xenolith)

<p align="center">
  <img src="docs/assets/screenshots/compare-halo-reach.png" alt="Halo Reach Antes vs Depois" width="95%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/compare-rottr.png" alt="Rise of the Tomb Raider Antes vs Depois" width="95%">
</p>

### Jogos Rodando no Xenolith (`v0.2-beta` & `v0.1-beta`)

<p align="center">
  <img src="docs/assets/screenshots/game-gtav.png" alt="Grand Theft Auto V em Los Santos" width="32%">
  <img src="docs/assets/screenshots/game-farcry3.png" alt="Far Cry 3 (Correção VdSwap, 30 FPS)" width="32%">
  <img src="docs/assets/screenshots/game-fifa17.png" alt="FIFA 17" width="32%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/game-pes2018-mali.png" alt="PES 2018 no Arm Mali (Uniformes Corrigidos)" width="32%">
  <img src="docs/assets/screenshots/game-fifa14.png" alt="2014 FIFA World Cup" width="32%">
  <img src="docs/assets/screenshots/game-ac4.png" alt="Assassin's Creed IV: Black Flag no Mali" width="32%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/game-watchdogs.png" alt="Watch Dogs" width="24%">
  <img src="docs/assets/screenshots/game-forza-horizon.png" alt="Forza Horizon" width="24%">
  <img src="docs/assets/screenshots/game-space-marine.png" alt="Warhammer 40,000: Space Marine" width="24%">
  <img src="docs/assets/screenshots/game-dmc4.png" alt="Devil May Cry 4" width="24%">
</p>

---

## Principais Destaques da `v0.2-beta`

- **Smart Frame Pacer v3 (Trava de 30 FPS sem Slowdown):** Crava a apresentação em **30,0 FPS** usando estimador EWMA com preservação de fase enquanto mantém a simulação interna do jogo em 100% (lógica 60 Hz) — reduz submissões Vulkan em **-37% a -75%**, consumo em até **-55% W** (*Max Payne 3*, *DMC4* `-75%` no Odin 3) e temperatura do SoC em até **-12 °C** (*CoD: Black Ops*), com **46 perfis validados** embutidos em `recommended.json` (incluindo 22 perfis Smart 30 v3).
- **ZeroFG v1.3.0 & Proteção KGSL no Adreno 8xx:** Motor de geração de quadros **ZeroFG** atualizado para a **v1.3.0** (`2d15f6e9`, incluindo fix de `sync_fd == -1` no Mali) + guarda contra travamentos GPU por preempção KGSL no Turnip Adreno 8xx.
- **Fix de Endereço Físico no `VdSwap` destrava *Far Cry 3*:** A tradução correta via `Memory::GetPhysicalAddress` (em vez da máscara `0x1FFFFFFF`) destravou ***Far Cry 3*** da tela preta no frame 2 para **30,0 FPS cravados** no Odin 3 e RP5 (além de abrir os menus no Mi A3 e corrigir *2014 FIFA World Cup* e *Midnight Club: LA*).
- **Readback Mali sem Cache + Quirks FIFA & PES:** Nova cvar `vulkan_shared_memory_host_visible_uncached` + quirks dedicados para **FIFA 14/17/18/19** e **PES 2017/2018**, recuperando gramados/arquibancadas nos FIFAs e eliminando **100% das silhuetas pretas nos jogadores** no Mali em *PES 2017* (**43,2 FPS**) e *PES 2018* (**39,4 FPS**).
- **Fix de Travamento Pós-Título no *Skyrim* + 10 Correções Sistêmicas:** Quirk automático `guest_scheduler = false` no *Skyrim* (**30,0 FPS** no RP5 e POCO, **29,9 FPS** em Helgen no Odin 3) + descompressão LDI LZX, `NtAllocate/FreeEncryptedMemory`, APC/wait-queue cooperativo, `PM4_EVENT_WRITE_CFL`, `rt_cache_scissor_offset_claims`, *ROTTR* `force_depth_clamp`, FPSCR/`mffs` e `HostPathEntry` após `WriteSync`.
- **Renovação Completa da Interface:** Migração interna automática (`xendroid` → `xenolith`), layout adaptativo para tablets e smartphones, **Seletor Manual de Cor do Tema** com verificação WCAG AA, **Opções avançadas colapsáveis**, nova ficha por jogo e tela Sobre, ajudas traduzidas em 3 idiomas, **teto automático LRU expandido** para todo `compose/cache` (sem nunca tocar em saves) e **exportação de logs sanitizados em 1 toque**.
- **Menu In-Game com Liquid Glass & HUD Enxuta:** Menu lateral acompanha o tema e *Liquid Glass* ao vivo, ocultando opções indisponíveis; HUD padrão enxuta (FPS, tempo de quadro, CPU, GPU e temp. SoC; gráfico desligado por padrão) com botões por métrica e leituras corrigidas de SoC, GPU KGSL, bateria e envios Vulkan por segundo.
- **APK Release Assinado (~25 MB):** Build Release otimizada com R8 e `shrinkResources` (`dev.dfd.xenolith`, `versionCode 200`), reduzindo o tamanho quase pela metade (~49 MB → ~25 MB) e atualizando direto por cima da `v0.1-beta`.

---

## Números Reais & Matriz de Jogos Testados (`v0.2-beta`)

Todos os resultados abaixo foram auditados visualmente por captura de tela em **4 GPUs móveis reais** (`AYN Odin 3` Turnip v32, `Retroid Pocket 5` `vulkan.purple.so` capado `0/0`, `POCO X6 Pro` Arm Mali Vendor, `Xiaomi Mi A3` Adreno 610 Vendor).

### 1. Matriz Consolidada Multi-Aparelho (`50/50` Top 50 + `121` Títulos Extras Auditados)

| Jogo (Title ID) | AYN Odin 3 (Adreno 830 · Turnip v32) | Retroid Pocket 5 (Adreno 650 · `0/0`) | POCO X6 Pro (Mali-G615 · Arm Vendor) | Xiaomi Mi A3 (Adreno 610) |
|---|---|---|---|---|
| ***Grand Theft Auto V*** (`545408A7`) | **29,5–30,1 FPS** (Los Santos / Prólogo) | **14,3 FPS** (Vinewood Hills, `0` `DEVICE_LOST`) | **12,8 FPS** (Vinewood Hills, Mali limpo) | — *(sem espaço p/ 14,5 GB)* |
| ***Far Cry 3*** (`5553088C`) | **30,0 FPS** (selva, limpo pós-`VdSwap`) | **30,0 FPS** (gameplay, `0` faults) | **6,1–10,6 FPS** (cena 3D Vaas, blocos Mali) | **4,3–4,4 FPS** (menus limpos pós-`VdSwap`) |
| ***Assassin's Creed IV: Black Flag*** (`555308C2`) | **47,4 FPS** (convés; *bug de riscas no 8 Elite*) | **13,6 FPS** (`>350s`, `0` `DEVICE_LOST`) | **14,7–15,1 FPS** (convés, limpo) | **2,8 FPS** (menu 3D limpo) |
| ***2014 FIFA World Cup*** (`454109D4`) | **59,9 FPS** (BRA x ARG limpo) | **33,2–49,7 FPS** (partida limpa) | **24,2–24,8 FPS** (gramado recuperado Mali) | — |
| ***FIFA 17*** (`454109F4`) | **59,9 FPS** (partida iluminada e limpa) | Pronto na suíte | **18,5 FPS** pré-quirk *(quirk ativo no APK final)* | — |
| ***FIFA 18*** (`454109F8`) | **60,0 FPS** treino / **29,9 FPS** cena | — | — | — |
| ***PES 2017*** (`4A3007D1`) | **58,2 FPS** (limpo) | **57,3 FPS** (limpo, `0` `DEVICE_LOST`) | **43,2 FPS** (uniformes 100% corrigidos no Mali) | — |
| ***PES 2018*** (`4A3007D3`) | **59,9 FPS** (limpo) | **50,7–60,0 FPS** (limpo) | **39,4 FPS** (uniformes 100% corrigidos no Mali) | — |
| ***Forza Horizon 1*** (`4D5309C9`) | **29,8 FPS** (gameplay) | **12,8–13,8 FPS** | **15,5 FPS** (MSAA 4× nativo Mali) | **3,8 FPS** (intro 3D) |
| ***Watch Dogs*** (`555308B7`, Disc 1+2) | **29,9 FPS** (abertura *Maurice* / Disc 1+2) | — *(falta espaço p/ Disc 1)* | **22,2 FPS** (abertura limpa no Mali) | 39% instalação *(limite de espaço)* |
| ***The Elder Scrolls V: Skyrim*** (`425307E6`) | **29,9 FPS** (Helgen) | **30,0 FPS** (quirk `guest_scheduler=false`) | **30,0–30,1 FPS** (sem travar `0/s`) | **29,0 FPS** (quirk OK) |
| ***Red Dead Redemption*** (`5454082B`) | **29,8 FPS** (*Armadillo Station*) | **17,9–18,5 FPS** | **6,6–6,8 FPS** | **1,6 FPS** (título 3D) |
| ***Rise of the Tomb Raider*** (`53510823`) | **29,9 FPS** (limpo Turnip v32) | **4,2 FPS** (carregamento pesado) | **11,9–12,9 FPS** (tiles escuros Mali) | **1,8 FPS** (título) |
| ***Dante's Inferno*** (`454108CF`) | **60,0 → 29,9 FPS** (Smart 30 v3) | **60,0 → 30,0 FPS** (Smart 30 v3) | **59,8 → 29,9 FPS** (Smart 30 v3) | **22,0 FPS** (abertura 3D) |
| ***Devil May Cry 4*** (`434307DF`) | **60,0 → 30,0 FPS** (Smart 30 v3) | **58,6 → 30,0 FPS** (Smart 30 v3) | **59,5 → 30,0 FPS** (Smart 30 v3) | **3,2 FPS** (título) |
| ***Mortal Kombat: Komplete*** (`575207FD`) | **59,5 → 30,0 FPS** (Smart 30 v3) | **30,0 FPS** (Smart 30 v3) | **47,1 → 30,0 FPS** (Smart 30 v3) | **8,6 FPS** |
| ***Metal Gear Rising*** (`4B4E080A`) | **60,0 → 30,0 FPS** (Smart 30 v3) | **60,0 → 30,0 FPS** (Smart 30 v3) | **60,0 → 30,0 FPS** (Smart 30 v3) | **2,8 FPS** (título 3D) |
| ***Midway Arcade Origins*** (`5752082F`) | **60,0 → 30,0 FPS** (Smart 30 v3) | **30,0 FPS** (**-53%** Vulkan) | **60,0 → 30,0 FPS** (Smart 30 v3) | **49,5 → 30,0 FPS** (**-45%** Vulkan) |
| ***Watchmen: The End Is Nigh*** (`575287EA`) | **118,5 → 29,9 FPS** (**-72%** Vulkan) | **60,0 → 30,0 FPS** (**-53%** Vulkan) | **119,5 → 30,0 FPS** (**-75%** Vulkan) | **~40 FPS** (base) |
| ***Rayman Origins*** (`55530884`) | **60,0 → 30,1 FPS** (Smart 30 v3) | **30,0 FPS** (**-54%** Vulkan) | **59,8 → 30,0 FPS** (Smart 30 v3) | **32,2 → 30,3 FPS** (Smart 30 v3) |
| ***Quake 4*** (`415607D1`) | **60,0 FPS** (cutscene) | **59,5 FPS** (cutscene) | **60,0 FPS** (cutscene) | **17,2 FPS** (gameplay 1ª pessoa) |
| ***Nickelodeon TMNT*** (`415608FD`) | — | — | — | **19,2–23,8 FPS** (gameplay 3D telhado) |

### 2. Eficiência do Smart Frame Pacer v3 (30 FPS na Tela com 100% da Velocidade Interna)

| Jogo | Odin 3 (Turnip v32) | Retroid Pocket 5 (`0/0`) | POCO X6 Pro (Arm Mali) |
|---|---|---|---|
| ***Watchmen: The End Is Nigh*** | `118,5 → 29,9 FPS` (**-72%** Vulkan, **-17% W**) | `60,0 → 30,0 FPS` (**-53%** Vulkan, **-2 °C** SoC) | `119,5 → 30,0 FPS` (**-75%** Vulkan) |
| ***Sonic & All-Stars Racing*** | `118,6 → 30,1 FPS` (**-71%** Vulkan, **-30% W**) | `36,9 → 30,1 FPS` (**-7 p.p.** CPU, **-1 °C** SoC) | `15,9 FPS` *(sem queda `<30`)* |
| ***Devil May Cry 4*** | `60,0 → 29,9 FPS` (**-75% W** na catedral/Odin 3) | `58,6 → 29,4–30,0 FPS` (**-42%** Vulkan, **-8 a -13 °C** SoC) | `59,5 → 30,0 FPS` (**-47%** Vulkan, 100% guest) |
| ***Max Payne 3*** | `32,9 → 29,9 FPS` (**-55% W** consumo) | `33,0 → 29,8 FPS` (**-14%** Vulkan) | `32,9 → 29,9 FPS` (100% guest) |
| ***Darksiders*** | `73,6 → 30,0 FPS` (**-57%** Vulkan, **-25% W**) | `60,0 → 30,0 FPS` (**-49%** Vulkan, **-12 p.p.** GPU) | `60,0 → 30,0 FPS` (**-56%** Vulkan) |
| ***Virtua Tennis 3*** | `60,0 → 30,0 FPS` (**-47%** Vulkan, **-42% W**, SoC `66→38 °C`) | `48,7 → 30,0 FPS` (**-37%** Vulkan, **-5 p.p.** GPU) | `60,0 → 30,0 FPS` (**-47%** Vulkan, `-2,0 °C` bat) |
| ***007: Quantum of Solace*** | `60,0 → 30,0 FPS` (**-47%** Vulkan, **-33% W**) | `60,0 → 30,0 FPS` (**-49%** Vulkan, **-13 p.p.** GPU) | `60,0 → 30,0 FPS` (**-47%** Vulkan) |
| ***Call of Juarez: Bound in Blood*** | `60,0 → 30,1 FPS` (**-53%** Vulkan) | `60,0 → 30,0 FPS` (**-56%** Vulkan, **-13 p.p.** GPU) | `44,5 → 30,1 FPS` (cânion 3D) |

### 3. Comparativo Direto (Xendroid+ vs Xenolith)

#### AYN Odin 3 (Snapdragon 8 Elite · Adreno 830)
| Jogo (mesma cena em gameplay) | Xendroid+ (Base Anterior) | Xenolith | Ganho Real (FPS · Visual · Hardware) |
|---|---|---|---|
| **Halo: Reach** (*Winter Contingency*) | **13,3–13,7 fps**, GPU **99%**, CPU 338%, RAM 1934 MB — blocos amarelos/verdes | **30,0 fps cravados**, GPU **81%**, CPU 276%, RAM 1736 MB — **imagem 100% limpa** | **+126% FPS**, **GPU -18 p.p.**, **CPU -18%**, **RAM -198 MB**, corrupção eliminada |
| **Rise of the Tomb Raider** (*Ascension*) | **Tela verde-oliva chapada**, CPU 253%, GPU 94%, SoC 73 °C, RAM 1766 MB | **Montanha nevada 3D + HDR**, **24,2 fps** (Vendor) / **29,9 fps** (Turnip v32), SoC 64 °C, RAM 1411 MB | **De injogável → jogável limpo**, **CPU -33%**, **RAM -355 MB**, **-8 °C SoC** |
| **Warhammer 40K: Space Marine** | ~13,7 fps (Qualcomm Vendor) | **30,0 fps cravados** com perfil **Turnip v32** embutido | **+119% FPS** direto de fábrica |
| **Forza Horizon** (rodovia Colorado) | 30,0 fps, CPU 207%, GPU 80%, SoC 62 °C, RAM 1904 MB | **29,8–30,0 fps cravados**, CPU 169%, GPU 79%, SoC 59 °C, RAM 1661 MB | **CPU -18%**, **RAM -243 MB**, **-3 °C SoC** |
| **Crysis 3** (convés na chuva) | Ainda preso no menu `WELCOME` | **30,6–31,2 fps cravados** em gameplay 3D | Boot/shaders bem mais rápidos + 31 fps |

#### Retroid Pocket 5 (Snapdragon 865 · Adreno 650) — FPS + Watts & Temperatura
| Jogo (mesma cena em gameplay) | Xendroid+ (GPU 905 MHz) | Xenolith (Standard 630 MHz) | Ganho de FPS | Ganho Térmico & Energia |
|---|---:|---:|---:|---|
| **Gears of War** (cela do Marcus) | **6,1 fps** (101 °C GPU, 95 °C CPU) | **15,4–21,9 fps** (66 °C GPU, 82 °C CPU, 7,4 W) | **+152% (2,52×)** | **-35 °C GPU**, -13 °C CPU |
| **Skate 3** (praça da PCU) | **8,8 fps** (**22,2 W**, 87 °C GPU) | **20,4–25,0 fps** (**8,1 W**, 64 °C GPU, 77 °C CPU) | **+132% (2,32×)** | **-64% Watts**, -23 °C GPU |
| **Forza Horizon** (rodovia Colorado) | **5,2 fps** (**8,5 W**, 76 °C GPU) | **12,0–13,8 fps** (**5,1 W**, 52 °C GPU) *(20–21 fps T30)* | **+131% (2,31×)** | **-40% Watts**, -24 °C GPU |
| **Fallout: New Vegas** (Doc Mitchell) | **4,8 fps** (**7,9 W**, 102 °C GPU) | **9,6–21,1 fps** (**4,5 W**, 60 °C GPU, 72 °C CPU) | **+100% (2,00×)** | **-43% Watts**, **-42 °C GPU** |
| **Red Dead Redemption** (Marston) | **5,5 fps** (7,9 W, 98 °C GPU) | **10,0–18,5 fps** (7,0 W, 66 °C GPU, 87 °C CPU) | **+82% (1,82×)** | **-32 °C GPU** |
| **Left 4 Dead GOTY** (telhado No Mercy) | Preso no *Press Start* + `"PPPP PPP"` | **29,8 fps cravados**, texto legível (7,1 W, 60 °C GPU) | **Gameplay imediato** | **Texto corrigido** + -28 °C GPU |

#### POCO X6 Pro (Mali-G615) & Xiaomi Mi A3 (Snapdragon 665 / Adreno 610)
- **POCO X6 Pro (Arm Mali r44p1):** MSAA 4× nativo em hardware no *Forza Horizon 1 e 2* (**+28% a +39% FPS**, `15,3–16,1 fps`), *Gears of War: Judgment* (**+42,6%**, `13,4 fps`), *AC: Brotherhood* (`20,5 fps`), *PES 2017* (`43,2 fps`) e *PES 2018* (`39,4 fps`) com **100% dos uniformes corrigidos**, *GTA V* (`12,8 fps`), *Watch Dogs* (`22,2 fps`), *AC IV* (`15,1 fps`), *CoD MW2* (`60,0 fps`), *Max Payne 3* (`33,1 fps`), *Dead Space 2* (`29,9 fps`).
- **Xiaomi Mi A3 (Adreno 610, ARMv8.0):** O Xendroid+ `0.3.1` fecha ao abrir (`libe.so` ARMv8.2); o Xenolith abre limpo e roda **77+ jogos** (*Dreamcast Collection* `54,7 fps`, *Midway Arcade* `53,9 → 30,0 fps`, *Watchmen* `40,0 fps`, *Rayman Origins* `35,8 → 30,3 fps`, *Tenchu Z* `30,0 fps`, *Skyrim* `29,0 fps`, *GTA: San Andreas* `23,1 fps`, *TMNT* `23,8 fps`, *Quake 4* `17,2 fps`, *Far Cry 3* menus desbloqueados a `4,4 fps`).

---

## Roadmap

### `v0.1-beta` — Base & Otimizações Multi-GPU *(Concluído)*
- [x] Baseline ARMv8.0 + outlined atomics (resgatando Snapdragon 665 e SoCs 64-bit antigos).
- [x] MSAA 4× nativo em hardware no Arm Mali (*Forza Horizon 1 & 2*) + quirks UE3.
- [x] Correções visuais e de FPS no Adreno 8xx/6xx (*Halo: Reach*, *Rise of the Tomb Raider*, *Left 4 Dead GOTY*).
- [x] Perfil Xbox automático na 1ª abertura, teto LRU de 4 GiB em shaders, assinatura permanente `dev.dfd.xenolith` e atualizador SemVer.

### `v0.2-beta` — Nova Interface, Smart Pacing & Compatibilidade AAA *(Concluído — Versão Atual)*
- [x] **Smart Frame Pacer v3** (`smart_30fps_lock` sem câmera lenta, `-37%` a `-75%` envios Vulkan, até `-55%` a `-75%` de energia) + **46 perfis recomendados validados**.
- [x] **ZeroFG v1.3.0** + proteção contra GPU hang KGSL no Turnip Adreno 8xx.
- [x] **Correção de endereço físico no `VdSwap`** destravando *Far Cry 3* (30,0 FPS), *2014 FIFA World Cup* e *Midnight Club: LA*.
- [x] **Readback Mali sem cache** + quirks corrigindo *FIFA 14/17/18/19* e silhuetas pretas em *PES 2017/2018*.
- [x] **Quirk de *Skyrim*** + 10 correções sistêmicas de kernel, GPU, PPC e VFS (`day2-sysfix`).
- [x] **Redesign completo da interface:** layouts adaptativos para tablets/celulares, Seletor Manual de Cor (WCAG AA), Opções avançadas colapsáveis, Ficha do Jogo e Sobre renovados, teto LRU para todo `compose/cache`, exportação de logs sanitizados em 1 toque, Menu In-Game com Liquid Glass e HUD de Desempenho enxuta com sensores corrigidos.
- [x] **Auditoria completa nos 4 aparelhos:** 50/50 Top 50 + 121 títulos extras (733 rodadas) + APK Release assinado (~25 MB).

### `v0.3-beta` — Correções Direcionadas, Áudio & Expansão do Acervo *(Planejado)*
- [ ] Corrigir artefatos de **riscas pretas em jogos da Ubisoft** (*Assassin's Creed* e derivados) no Snapdragon 8 Elite (Adreno 830 / Turnip v32).
- [ ] Corrigir **Issue #4** (*Resident Evil Revelations 2*): regressão no tamanho do buffer de áudio low-latency com *Adaptive audio buffer* ativado.
- [ ] Investigar artefatos exclusivos do driver proprietário Arm Mali (*Far Cry 3* blocos pretos residuais, *Rise of the Tomb Raider* tiles escuros).
- [ ] Investigar renderização 3D preta *cross-driver* (*Saints Row: The Third*, *L.A. Noire*, *Shift 2: Unleashed*, *Test Drive: Ferrari Racing Legends*) e geometria cinza em *Halo: CE Anniversary*.
- [ ] Investigar crashes de guest em *Metro 2033* (`0x8291DF68`) e *Borderlands: GOTY* (`XThread000A`).
- [ ] Validar **Batch 14 do Smart Frame Pacer v3** (*Apache: Air Assault*, *Top Gun: Hard Lock*, *Supreme Commander 2*, *ShellShock 2*) e expandir testes nos 156 títulos restantes do acervo.

### `v1.0` — Marco Estável *(Futuro)*
- [ ] Estabilidade ampla em jogos AAA nas GPUs Adreno, Turnip e Arm Mali.
- [ ] Refinamento da personalização de controles físicos e na tela.
- [ ] Canal estável de atualizações no app pronto para produção e compartilhamento de perfis.

---

## Guia de Drivers Recomendados por Aparelho

| Aparelho / GPU | Driver Padrão Recomendado | Quando Trocar de Driver |
|---|---|---|
| **Adreno 8xx (Odin 3)** | **Qualcomm System (Vendor)** | **Turnip mainline v32 (`TU_DEBUG=sysmem`)** para *Space Marine* (+119%), *Rise of the Tomb Raider* (+18%), *Skyrim* (+9,5%). |
| **Adreno 650 (RP5)** | **Qualcomm System (Vendor)** | **MrPurple666 Turnip T30** para *Fallout: NV* (+59% + corrige escuro), *Forza Horizon* (20–21 fps), *RDR* (14,3 fps); **Turnip K11 R8** para *CoD 4* (34,9 fps) e *Gears 1* (18 fps). |
| **Mali-G615 (POCO X6 Pro)** | **Arm Mali System (r44p1)** | Manter driver do sistema — **evitar PanVK** (instável no Valhall/5ª geração). |
| **Adreno 610 (Mi A3 / SD665)** | **Turnip K11 R8** | Mais FPS e evita `DEVICE_LOST`; usar System Vendor em *Batman: The Telltale Series*. |

---

## Requisitos & Instalação

- **Sistema:** Android 10 ou superior (API 29+)
- **Processador:** ARM 64-bit (`arm64-v8a`, **compatível com ARMv8.0+**)
- **GPU:** Compatível com Vulkan (Adreno 6xx/7xx/8xx, Turnip ou Arm Mali)
- **Jogos:** Seus próprios dumps legais de Xbox 360 (`.iso`, `.zar` ou pacotes GOD)

### Como Instalar e Atualizar
1. Baixe o arquivo `Xenolith-v0.2-beta.apk` (APK Release assinado, ~25 MB) na aba **[Releases](https://github.com/dfdx047/Xenolith/releases)**.
2. **Instalação nova:** Instale normalmente no Android (o pacote `dev.dfd.xenolith` convive lado a lado com o Xendroid+), libere a permissão de armazenamento e escolha a pasta dos seus jogos.
3. **Atualizando da `v0.1-beta`:** Basta instalar o `Xenolith-v0.2-beta.apk` **diretamente por cima da `v0.1-beta`** — seus saves, perfis, drivers e configurações são migrados e mantidos intactos automaticamente.

---

## Créditos & Agradecimentos

O Xenolith existe graças ao trabalho incrível da comunidade open-source:

- **[Xenia](https://github.com/xenia-project/xenia)** e **[Xenia Canary](https://github.com/xenia-canary/xenia-canary)** — núcleo de emulação do Xbox 360.
- **[XenDroid](https://github.com/rfandango/XenDroid)** por **[rfandango](https://github.com/rfandango)** — port original do Xenia para Android.
- **[Xendroid+](https://github.com/phforner0/Xendroid-Plus)** por **[phforner0](https://github.com/phforner0)** — fork base em Jetpack Compose sobre o qual o Xenolith foi desenvolvido.
- **Mesa / Turnip / Freedreno e mantenedores de drivers** — K11MCH1, MrPurple666, AdrenoTools e desenvolvedores Mesa.
- **Metadados & Terceiros** — [x360db](https://github.com/xenia-manager/x360db), Snapdragon GSR (SGSR1), ZeroFG, Win-FG, LSFG e bibliotecas listadas em [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).
- **Fork Xenolith, Quirks de GPU, Port ARMv8.0, Nova Interface & Benchmarks** — **[dfdx047](https://github.com/dfdx047)**.

---

## Licença & Aviso Legal

O código próprio do Xenolith é licenciado sob a **[GNU Affero General Public License v3.0 ou posterior](LICENSE)**, mantendo pleno cumprimento com a licença AGPL-3.0 do Xendroid+. O código procedente do Xenia, XenDroid e componentes de terceiros conserva suas respectivas licencias (consulte [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)).

O Xenolith é um projeto open-source sem fins lucrativos voltado para pesquisa, preservação e engenharia de desempenho. Não possui afiliação nem endosso da Microsoft Corporation; Xbox e Xbox 360 são marcas registradas da Microsoft Corporation. **Nenhum jogo, ROM, firmware, chave ou conteúdo protegido é incluído ou distribuído.**

## Como dar crédito

Se você fizer fork, redistribuir ou reutilizar código escrito por **DFD (dfdx047)** no Xenolith, mantenha [LICENSE](LICENSE), [NOTICE](NOTICE), [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md), os cabeçalhos de copyright/SPDX nos arquivos de autoria de **DFD (dfdx047)** e a atribuição na tela **Sobre** do app (termo adicional da **Seção 7(b)** da AGPLv3 apenas para a parte de DFD (dfdx047) — veja [NOTICE](NOTICE)), creditando **DFD (dfdx047)** ([https://github.com/dfdx047/Xenolith](https://github.com/dfdx047/Xenolith)) junto ao **Xendroid+** (`phforner0`), **XenDroid**, **Xenia** e todos os contribuidores upstream.
