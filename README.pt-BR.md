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

Com **mais de 65 commits de engenharia dedicada em GPU, kernel, VFS, ARMv8.0 e interface**, validados em **mais de 555 rodadas em hardware real** em quatro GPUs móveis diferentes (**Adreno 830**, **Adreno 650**, **Mali-G615** e **Adreno 610**), o Xenolith entrega grandes ganhos de FPS, muito menos calor e consumo de bateria, correções gráficas importantes, suporte amplo a ARMv8.0 e uma interface polida tanto na horizontal quanto na vertical.

> [!NOTE]
> **Versão atual: `v0.1-beta`.** O Xenolith está em desenvolvimento ativo. Todas as releases oficiais compartilham o mesmo pacote permanente `dev.dfd.xenolith` e a mesma chave de assinatura — ou seja, quando sair a **`v0.2`**, **`v0.3`**, **`v1.0`** etc., você poderá **instalar direto por cima da `v0.1-beta`** sem precisar desinstalar e sem perder nenhum save, perfil, driver ou configuração!

---

## Interface & Capturas Reais do Projeto

### Interface na Horizontal (Portáteis & Tablets)

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-library.png" alt="Biblioteca do Xenolith na Horizontal" width="90%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-drivers.png" alt="Gerenciador de Drivers GPU do Xenolith" width="48%">
  <img src="docs/assets/screenshots/ui-landscape-settings.png" alt="Configurações de Console do Xenolith" width="48%">
</p>

### Interface na Vertical (Smartphones)

<p align="center">
  <img src="docs/assets/screenshots/ui-portrait-library.png" alt="Biblioteca do Xenolith na Vertical" width="36%">
  &nbsp;&nbsp;&nbsp;
  <img src="docs/assets/screenshots/ui-portrait-drivers.png" alt="Tela de Drivers na Vertical" width="36%">
</p>

### Correções Gráficas & Desempenho — Antes (Xendroid+) vs Depois (Xenolith)

<p align="center">
  <img src="docs/assets/screenshots/compare-halo-reach.png" alt="Halo Reach Antes vs Depois" width="95%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/compare-rottr.png" alt="Rise of the Tomb Raider Antes vs Depois" width="95%">
</p>

### Jogos Rodando no Xenolith

<p align="center">
  <img src="docs/assets/screenshots/game-forza-horizon.png" alt="Forza Horizon" width="32%">
  <img src="docs/assets/screenshots/game-space-marine.png" alt="Warhammer 40,000: Space Marine" width="32%">
  <img src="docs/assets/screenshots/game-dmc4.png" alt="Devil May Cry 4" width="32%">
</p>

---

## Principais Destaques da `v0.1-beta`

- **Interface Refeita na Horizontal e Vertical:** Botão **Jogar** reposicionado no topo ao lado do título, ficha técnica compacta em linha sem cortes (estúdio, formato, driver, tempo de jogo), tela de **Drivers de GPU** organizada sem texto cortado (legendas no botão `?`), navegação total por controle e menu lateral em jogo com pausa automática.
- **Pronto para Jogar na Primeira Abertura:** Criação e login automático do perfil padrão do Xbox na primeira execução — fim dos travamentos com aviso `"NOT SIGNED IN"` em *Forza Horizon*, *Gears of War*, *Halo: Reach*, *Fallout: New Vegas* e outros.
- **Teto Automático de 4 GiB no Cache de Shaders (LRU):** Limpeza inteligente dos shaders mais antigos ao abrir o app para não lotar o armazenamento, sem nunca tocar nos saves nem em `cache0`/`cache1`.
- **Compatibilidade ARMv8.0 + Outlined Atomics:** Faz o emulador abrir e rodar em processadores 64-bit mais antigos como o **Snapdragon 665 (Xiaomi Mi A3)**, onde builds ARMv8.2 fecham instantaneamente ao abrir (`libe.so`).
- **Otimizações Reais para GPUs Mali:** MSAA 4× nativo em hardware no Mali para *Forza Horizon 1 e 2* (**+24% a +39% FPS** com a mesma qualidade visual), além de quirks verificados em A/B para *Assassin's Creed: Brotherhood* (+10,8%), *Gears of War: Judgment* (+42,6% vs base) e *Batman: Arkham Asylum* (+8,8%).
- **Estabilidade de Kernel & VFS:** Escrita atômica do cabeçalho do cache de utility drive (`cache0`/`cache1`), correção de montagem, fila de conclusão de I/O sem contexto e correção do ponteiro `security_info` em `XexLoadImageHeaders`.
- **Gerenciador de Drivers & Perfis por Jogo:** Troque facilmente entre Qualcomm System, Mesa Turnip (v32, T30, K11 R8) e drivers customizados com verificação SHA-256 e perfis recomendados embutidos (`recommended.json`).
- **Atualizações por Cima sem Perder Dados:** Pacote permanente `dev.dfd.xenolith`, chave de assinatura fixa e suporte a atualizações futuras por cima da instalação atual.

---

## Números Reais & Comparativo Direto (Xendroid+ vs Xenolith)

Todos os comparativos abaixo foram medidos **lado a lado no mesmo aparelho**, com o **mesmo `.zar`**, o **mesmo save**, o **mesmo roteiro de controles** e **auditoria visual de cada captura**.

### 1. AYN Odin 3 (Snapdragon 8 Elite · Adreno 830)

| Jogo (mesma cena em gameplay) | Xendroid+ (Base Anterior) | Xenolith `v0.1-beta` | Ganho Real (FPS · Visual · Hardware) |
|---|---|---|---|
| **Halo: Reach** (*Winter Contingency*) | **13,3–13,7 fps**, GPU **99%**, CPU 338%, RAM 1934 MB — blocos gigantes amarelos/verdes corrompendo céu e árvores | **30,0 fps cravados**, GPU **81%**, CPU 276%, RAM 1736 MB — **imagem 100% limpa de console** | **+126% FPS**, **GPU -18 p.p.**, **CPU -18%**, **RAM -198 MB**, corrupção eliminada |
| **Rise of the Tomb Raider** (*Ascension*) | **Tela inteira verde-oliva chapada** (cenário 3D e Lara somem), CPU 253%, GPU 94%, SoC 73 °C, RAM 1766 MB | **Montanha nevada 3D + HDR perfeito**, **24,2 fps** (Vendor) / **28,6 fps** (Turnip v32), CPU 157–180%, GPU 72–75%, SoC 64 °C, RAM 1411 MB | **De injogável → jogável limpo**, **CPU -33%**, **GPU -20 p.p.**, **RAM -355 MB**, **-8 °C SoC** |
| **Warhammer 40K: Space Marine** | ~13,7 fps (Qualcomm Vendor) | **30,0 fps cravados** com perfil **Turnip v32** embutido em combate contra Orks | **+119% FPS** direto de fábrica |
| **Forza Horizon** (rodovia Colorado) | 30,0 fps, CPU 207%, GPU 80%, SoC 62 °C, RAM 1904 MB | **30,0 fps cravados**, CPU 169%, GPU 79%, SoC 59 °C, RAM 1661 MB | **CPU -18%**, **RAM -243 MB**, **-3 °C SoC** |
| **Crysis 3** (convés na chuva) | Ainda preso no menu `WELCOME` no mesmo tempo | **30,6–31,2 fps cravados** em gameplay 3D | Boot/shaders bem mais rápidos + 31 fps lisos |
| **Devil May Cry 4** | — | **60,1 fps cravados** (Vendor, 0 faults) | Velocidade total de console (60 fps) |
| **Mortal Kombat: Komplete Edition** | — | **59,9 fps cravados** (Vendor, 0 faults) | Velocidade total de console (60 fps) |
| **Halo 3 / Forza Horizon 2 / Mafia II / Batman AC** | Quedas anteriores e travamento de áudio (AAudio) | **30,0 fps cravados** nos 4 jogos (0 faults) | Estabilidade de console |

### 2. Retroid Pocket 5 (Snapdragon 865 · Adreno 650) — FPS + Consumo em Watts e °C

*(Comparativo maçã-com-maçã com o mesmo perfil logado: média de **+114% FPS — mais que o dobro do desempenho** — rodando **24 °C a 42 °C mais frio** e consumindo **40% a 64% menos Watts** mesmo no modo Standard 630 MHz!)*

| Jogo (mesma cena em gameplay) | Xendroid+ (GPU 905 MHz) | Xenolith `v0.1-beta` (Standard 630 MHz) | Ganho de FPS | Ganho Térmico & Energia |
|---|---:|---:|---:|---|
| **Gears of War** (cela do Marcus) | **6,1 fps** (101 °C GPU, 95 °C CPU) | **15,4 fps** (66 °C GPU, 82 °C CPU, 7,4 W) *(18+ fps Turnip K11 R8)* | **+152% (2,52×)** | **-35 °C na GPU**, -13 °C CPU |
| **Skate 3** (praça da PCU) | **8,8 fps** (**22,2 W**, 87 °C GPU, 95 °C CPU) | **20,4 fps** (**8,1 W**, 64 °C GPU, 77 °C CPU) *(22,9 fps Turnip T30)* | **+132% (2,32×)** | **-64% Watts**, -23 °C GPU, 1% low **7 → 20 fps** |
| **Forza Horizon** (Viper na rodovia) | **5,2 fps** (**8,5 W**, 76 °C GPU, 81 °C CPU) | **12,0 fps** (**5,1 W**, 52 °C GPU, 60 °C CPU) *(20–21 fps Turnip T30)* | **+131% (2,31×)** | **-40% Watts**, -24 °C GPU, -21 °C CPU |
| **Fallout: New Vegas** (Doc Mitchell) | **4,8 fps** (**7,9 W**, 102 °C GPU, 94 °C CPU) | **9,6 fps** (**4,5 W**, 60 °C GPU, 72 °C CPU) *(15,4 fps + luz corrigida Turnip T30)* | **+100% (2,00×)** | **-43% Watts**, **-42 °C na GPU** |
| **Halo: Reach** (*Winter Contingency*) | **4,2 fps** (8,0 W, 99 °C GPU, 95 °C CPU) | **8,0 fps** (67 °C GPU, 91 °C CPU) | **+90% (1,90×)** | **-32 °C na GPU** |
| **Red Dead Redemption** (Marston) | **5,5 fps** (7,9 W, 98 °C GPU, 95 °C CPU) | **10,0 fps** (7,0 W, 66 °C GPU, 87 °C CPU) *(14,3 fps Turnip T30)* | **+82% (1,82×)** | **-32 °C na GPU** |
| **Left 4 Dead GOTY** (telhado No Mercy) | Preso no *Press Start* + fonte `"PPPP PPP"` ilegível (88 °C GPU) | **29,8 fps cravados** em gameplay, texto 100% legível (7,1 W, 60 °C GPU) | **Gameplay imediato** | **Texto corrigido** + -28 °C GPU |
| **Soulcalibur IV / GoldenEye 007** | — | **60,0 fps** (3,9 W) / **46,3 fps** (5,2 W) | 3D super leve | Frio e fluido no portátil |

### 3. POCO X6 Pro (Dimensity 8300-Ultra · Mali-G615 MC6)

| Jogo (gameplay real no Mali r44p1) | Base Anterior (`integ12`) | Xenolith `v0.1-beta` | Ganho Verificado |
|---|---:|---:|---|
| **Forza Horizon** (rodovia Colorado) | 11,0–12,0 fps | **15,3–16,1 fps** | **+28% a +39% FPS** (MSAA 4× nativo Mali `3a872c930`) |
| **Gears of War: Judgment** (campanha) | 9,4 fps | **13,4 fps** (pico 14 fps) | **+42,6% FPS** (quirks UE3) |
| **Assassin's Creed: Brotherhood** (Vault) | 18,5 fps | **20,5 fps** | **+10,8% FPS** — rompe a barreira dos 20 fps |
| **Batman: Arkham Asylum** | 17,1 fps | **18,6 fps** (pico 19 fps) | **+8,8% FPS** |
| **Mortal Kombat: Komplete Edition** | 43,3 fps | **46,6–47,0 fps** | **+7,6% FPS**, 0 faults |
| **Call of Duty: MW2 / GoldenEye 007 / Max Payne 3 / Dead Space 2** | — | **60,0 / 41,4 / 33,1 / 29,9 fps** | Todos auditados visualmente com **0 faults** no Mali |

### 4. Xiaomi Mi A3 (Snapdragon 665 · Adreno 610 · Celular de Entrada de 2019)

- **Xendroid+ `0.3.1` (ARMv8.2):** **Fecha imediatamente ao abrir** ao carregar `libe.so` por falta de instruções ARMv8.2 no Snapdragon 665.
- **Xenolith `v0.1-beta` (ARMv8.0 + outlined atomics):** Abre normalmente e roda **77+ jogos com 0 faults**:

| Jogo | Driver | FPS | Observações |
|---|---|---:|---|
| **Dreamcast Collection** | System Vendor | **54,7 fps** | 0 faults |
| **Midway Arcade Origins** | Turnip K11 R8 | **53,9 fps** | 39,1 fps Vendor, 0 faults |
| **Watchmen: The End Is Nigh** | System Vendor | **40,0 fps** | Beat-'em-up 3D fluido, 0 faults |
| **Rayman Origins** | Turnip K11 R8 | **35,8 fps** | 32,9 fps Vendor, 2D HD impecável, 0 faults |
| **Tenchu Z** | System Vendor | **30,0 fps** | Ação stealth 3D cravada, 0 faults |
| **Nickelodeon TMNT** | Turnip K11 R8 | **23,8 fps** | 19,4 fps Vendor, ação 3D, 0 faults |
| **GTA: San Andreas (Xbox 360)** | System Vendor | **23,1 fps** | Mundo aberto 3D num Snapdragon 665! |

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
1. Baixe o arquivo `Xenolith-v0.1-beta.apk` na aba **[Releases](https://github.com/dfdx047/Xenolith/releases)**.
2. Instale normalmente no seu Android (o pacote `dev.dfd.xenolith` convive lado a lado com o Xendroid+ sem conflito).
3. Abra o Xenolith, libere a permissão de armazenamento e escolha a pasta dos seus jogos.
4. **Atualizando no futuro (`v0.2`, `v0.3`, ...):** Basta instalar o novo APK por cima — seus saves, perfis, drivers e configurações serão mantidos intactos automaticamente.

---

## Créditos & Agradecimentos

O Xenolith existe graças ao trabalho incrível da comunidade open-source:

- **[Xenia](https://github.com/xenia-project/xenia)** e **[Xenia Canary](https://github.com/xenia-canary/xenia-canary)** — núcleo de emulação do Xbox 360.
- **[XenDroid](https://github.com/rfandango/XenDroid)** por **[rfandango](https://github.com/rfandango)** — port original do Xenia para Android.
- **[Xendroid+](https://github.com/phforner0/Xendroid-Plus)** por **[phforner0](https://github.com/phforner0)** — fork base em Jetpack Compose sobre o qual o Xenolith foi desenvolvido.
- **Mesa / Turnip / Freedreno e mantenedores de drivers** — K11MCH1, MrPurple666, AdrenoTools e desenvolvedores Mesa.
- **Metadados & Terceiros** — [x360db](https://github.com/xenia-manager/x360db), Snapdragon GSR (SGSR1), ZeroFG, Win-FG, LSFG e bibliotecas listadas em [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).
- **Fork Xenolith, Quirks de GPU, Port ARMv8.0, Interface & Benchmarks** — **[dfdx047](https://github.com/dfdx047)**.

---

## Licença & Aviso Legal

O código próprio do Xenolith é licenciado sob a **[GNU Affero General Public License v3.0 ou posterior](LICENSE)**, respeitando integralmente a licença AGPL-3.0 do Xendroid+. O código proveniente do Xenia, XenDroid e componentes de terceiros mantém suas respectivas licenças (consulte [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)).

O Xenolith é um projeto open-source sem fins lucrativos voltado para pesquisa, preservação e engenharia de desempenho. Não possui afiliação nem endosso da Microsoft Corporation; Xbox e Xbox 360 são marcas registradas da Microsoft Corporation. **Nenhum jogo, ROM, firmware, chave ou conteúdo protegido é incluído ou distribuído.**
