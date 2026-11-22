# Jogos de debug e teste, escolhidos por engine

Data: 2026-11-21. Escopo: o acervo em `/mnt/elements/Acervo de Emulacao/Microsoft/Xbox 360/`
(418 arquivos `.zar`). Todo nome terminado em `.zar` abaixo é o nome exato de um arquivo dessa pasta (conferido por script); nomes sem `.zar` são abreviações. Os estados de
compatibilidade vêm dos rastreadores públicos (links por jogo na tabela e na seção
[Fontes](#fontes)) e das notas do próprio fork (`game_quirks.cc`, `GAME_COMPAT.md`,
`performance-tests/`). Quando nada confirma um dado, o texto diz **(incerto)**.

Legenda dos estados (rótulos dos rastreadores): `playable` = jogável do início ao fim;
`gameplay` = há jogo, com defeitos; `menus`/`title`/`intro`/`load` = para antes de jogar.
**C#** = issue em `xenia-canary/game-compatibility` (o rastreador mais atual, testado com o
Canary). **U#** = issue em `xenia-project/game-compatibility` (o rastreador antigo, do Xenia
master; muitas entradas estão desatualizadas). **X+#** = issue em `phforner0/Xendroid-Plus`.
"Fork" = medições e quirks deste repositório (POCO F7 / Adreno 825 / Turnip, salvo nota).

---

## 1. Por que testar por engine

Um emulador de Xbox 360 não "roda jogos", roda padrões de uso do hardware. Dois jogos da mesma
engine costumam chamar o Direct3D do XDK, dividir a EDRAM, sincronizar threads e ler dados da GPU
do mesmo jeito; o defeito de um quase sempre aparece no outro. Por isso um ou dois títulos por
engine cobrem dezenas de jogos, e uma correção feita para uma engine (ex.: as quirks do Forza
Horizon, que serviram inteiras ao Forza Horizon 2) se testa nos irmãos dela.

O que cada lado da emulação sofre, e onde isso aparece nos jogos:

| Parte | O que pesa | Engines/jogos que mais exercitam |
|---|---|---|
| **CPU: JIT PowerPC/VMX128** | volume de instruções por frame, VMX128 (física, skinning, áudio), NaN/denormais, instruções raras | jogos a 60 fps (Call of Duty/IW, MT Framework, Platinum, Tekken), física pesada (Havok/Geo-Mod, euphoria) |
| **CPU: threads e sincronização** | `lwarx/stwcx.` (reservas), pilhas lock-free, spin-waits, `NtYieldExecution`, APCs, criação de threads, 6 threads de hardware reais | Chameleon (NFS MW 2012: ABA no pool de jobs), CryEngine 3 (6 threads em spin), Lionhead (Fable II: pool de streaming), Jade (Naruto: corrida na criação de thread; King Kong: APC) |
| **CPU: calor** | threads que giram sem trabalho, espera da GPU por polling, thread de comandos da GPU | Crysis 3 (460–490% de um núcleo parado), Forza Horizon (Guest CPU 0 a 97%), RAGE (thread de comandos) |
| **GPU: EDRAM e resolves** | troca de layout da EDRAM (passes novos), transferências 1x↔4x, resolves por frame, formatos 7e3 / 16_16_16_16 / inteiros | ForzaTech (~100 resolves/frame), CryEngine 3, UE3 (sombras em depth 4x), Blam |
| **GPU: MSAA** | alvos 4x, depth 4x lido como 1x, alpha-to-coverage | ForzaTech (cena 1280x512 4x, A2C na vegetação), Halo: Reach, Crysis 3 |
| **GPU: predicated tiling** | a mesma lista de comandos repetida por faixa da tela | ForzaTech (3 faixas; `merge_tiling_bands`) |
| **GPU: memexport / readback** | shader escrevendo na RAM do guest, CPU lendo dados da GPU, `WAIT_REG_MEM` | Blam (partículas do Reach), Chameleon, CryEngine 3 (índices), Foundation (RoTR) |
| **GPU: occlusion query** | consultas de visibilidade (`occlusion_query = strict`) | UE3 (Gears, Batman, Mass Effect), Anvil, Blam, 4A |
| **GPU: formatos e precisão** | sinal/gamma de textura, `0*x=0` do SM3, profundidade float24, interpolação exata | Lionhead (float24 no chão do Fable II), Team Ninja, Tenchu Z (igualdade exata em valores interpolados) |
| **GPU: ROV/FSI** | jogos que o Canary marca `requires_render_target_rov_fsi`; no Android o caminho é o de render targets do host (Turnip não tem FSI; Mali-G57 devolve preto em leitura em ordem de rasterização) | Asura (AvP), Madness (Shift 2), Split/Second, Fracture, Saints Row: The Third/IV, Mass Effect 2 |
| **GPU: tesselação** | tesselador do Xenos | **lacuna**: o único jogo que o código-fonte cita (água do Banjo-Kazooie: Nuts & Bolts, `4D5307ED`) não está no acervo, e não achei fonte confiável dizendo quais títulos do acervo usam tesselação **(incerto)** |

Por que isso importa mais no Mali: num GPU tile-based, cada fim de passe grava e relê cor e
profundidade. No port do Budokai 3 (OptXbox), cada quebra de passe custou ~0,5 ms no Mali-G57 a
1280x720 e uma transferência 4x→1x chegou a ~12 ms por frame no Mali (Burst Limit). Os drivers Mali
também têm limites conhecidos: dynamic rendering quebrado antes do r52, extended dynamic state
antes do r44p1, primitive restart, push descriptors e feedback loops com bugs (lista do ARMSX2,
resumida em `~/Optxbox/docs/en/EMULATOR_LESSONS.md` §1.5). Logo, no Mali pesa sobretudo o
**número de passes, transferências e resolves**, não o ALU. Nenhuma medição do Xendroid+ foi feita
em Mali até agora (EMULATOR_LESSONS.md, introdução).

### Armadilhas do acervo

Alguns arquivos **não são o jogo**. Conferido pela tabela de nomes dentro dos `.zar` (só
leitura) ou pelo nome:

- Só disco de extras em vídeo WMV: `Alan Wake (...) (Bonus Disc)`, `Mass Effect (...) (Bonus
  Content Disc)` (as duas edições), `Gears of War 2 (...) (Limited Edition Bonus Disc)`,
  `Street Fighter IV - The Ties That Bind (...) (Bonus Disc)`, `Forza Motorsport 2 (USA) (Bonus
  Disc)`, `Quake 4 (USA, Europe) (Bonus Disc)`, `BioShock Infinite - The Complete Edition - Bonus
  Content Disc`. Servem, no máximo, para testar o player de vídeo.
- Só DLC/instalação/dublagem: `Fallout 3 - GOTY (Disc 2)`, `Oblivion - GOTY (Disc 2)`, `Dragon Age
  - Origins - Ultimate Edition (Disc 2)`, `Borderlands - GOTY (Add-On Content Disc)`, `Borderlands
  2 - Add-On Content Pack`, `Resident Evil 6 (Disc 2) (Voice Over Pack)`, `Mafia II (Add-On Content
  Disc)`, `Saints Row - The Third - The Full Package (Disc 1) (DLC Installer)`.
- Portanto **não há** Alan Wake, Mass Effect 1, Gears of War 2, Fallout 3, Oblivion, Resident Evil
  5/6 jogáveis no acervo. Também faltam vários títulos que o fork já mediu: Gears of War 3, GTA IV,
  Sonic Unleashed (a única Hedgehog Engine), Ninja Gaiden II e Geometry Wars.
- `Battlefield 3 (...) (Disc 2) (Single-Player Campaign)` traz `BF.Main.xex`; deve bootar sozinho,
  mas não testei **(incerto)**. `Sonic the Hedgehog (USA, Europe)` é o Sonic de 2006 (`534507D6`), não
  o de Mega Drive.

---

## 2. Tabela por engine

Cada linha: engine → jogos (nome exato do arquivo) → o que estressa → estado conhecido → cena de
teste rápida. As cenas marcadas com "(fork)" são as que este repositório já usa nas medições;
as outras são sugestões a validar na primeira passada.

### 2.1 Engines principais

| Engine | Jogo(s) — arquivo | O que estressa | Estado conhecido | Cena de teste |
|---|---|---|---|---|
| **ForzaTech** (Turn 10 / Playground) | `Forza Horizon (USA) (En,Ja,Fr,De,Es,It,Pt,Zh,Pl,Ru).zar`; `Forza Motorsport 4 (USA) (En,Ja,Fr,De,Es,It,Nl,Pt,Zh,Ko,Pl,Ru,Cs,Hu) (Disc 1) (Play Disc) (Rev 1).zar` (+ Disc 2 de conteúdo) | GPU: passe principal 1280x512 4x MSAA + 7e3 HDR, ~100 resolves e ~133 passes/frame, predicated tiling em 3 faixas, A2C em 55% dos draws, atlas de sombra em depth 4x lido como 1x. CPU: espera do D3D pela GPU em spin (Guest CPU 0 a 97%). FM4: sombra em profundidade fixa de 16 bits copiada como inteiro | FH: C#30 `playable`; fork 30 fps (teto) com ~20 quirks, ~18 ms de GPU; X+#151 congela na atualização mais nova (aberto). FM4: C#75 `playable` (readback, occlusion strict); quadrado preto sob o carro corrigido no fork (X+#148, #92, #64) | FH: começo da campanha, Viper amarelo parado junto à defensa a ~2,5 milhas do destino (fork). FM4: largada da primeira corrida (sombra do carro) |
| **Blam!** (Bungie/343) | `Halo - Reach (Brazil) (En,Ja,Fr,De,Es,It,Pt,Zh,Ko).zar`; `Halo 3 (USA, Europe) (En,Ja,Fr,De,Es,It,Pt,Zh,Ko).zar` | Reach: partículas atualizadas por memexport no vertex shader (115 draws), barreiras de memexport, saltos de shader, partículas suaves em depth 1x↔4x, occlusion query. Halo 3: HDR com dois render targets, ritmo por vblank, folhagem. Ambos 30 fps | Reach: C#981 `playable`; fork 17 → 30 fps com quirks; rostos em cinemáticas não aparecem (fork). Halo 3: C#214 `playable`; regressão de folhagem piscando desde 0.3.0-preview.165 (X+#147, aberto); "título conhecido de travamento de GPU no a830/Turnip" (`docs/a830-gmem-msaa-plan.md`) | Reach: primeira missão, parado junto ao Warthog com "Hold X to Enter/Exit Vehicles" (fork, ~2775 draws). Halo 3: Sierra 117, mata com árvores logo após o início (X+#147) |
| **Blam! + Saber3D** | `Halo - Combat Evolved Anniversary (World) (En,Ja,Fr,De,Es,It,Pt,Zh,Ko).zar` | Dois renderizadores no mesmo jogo (o Back alterna gráficos clássicos/remasterizados): troca de pipelines e de layout de EDRAM sob demanda | C#552 `playable` | The Pillar of Autumn, primeiro corredor; alternar gráficos 10 vezes |
| **Unreal Engine 3** (cedo e tardio) | `Gears of War (USA, Europe) (En,Fr,De,Es,It,Zh,Ko).zar` (2006); `Gears of War - Judgment (USA, Europe) (En,Fr,Es,Nl,No,Da,Fi,Zh,Ko,Pl,Cs,Hu).zar` (2013) | Sombras projetadas em depth 4x lidas como 1x (no Gears 3 eram 96 transferências e 143 passes/frame), occlusion query estrita, streaming de texturas, arredondamento para zero em software nos VS (custou 13,6 ms no Gears 3) | Gears: C#44 `playable`. Judgment: C#45 `playable` (readback, occlusion strict). O fork tem quirks para Gears 3 (`4D5308AB`), não para o Judgment (`4D530A26`): candidato natural a herdar as quirks **(incerto se valem iguais)** | Gears: Act 1 "Ashes", primeiro pátio com Locust. Judgment: começo da primeira seção (Halvo Bay) |
| **CryEngine 3** | `Crysis 3 (USA, Europe) (En,Fr).zar` | CPU: 6 threads de worker girando em `NtYieldExecution` (460–490% de um núcleo parado, ~10,7 W, o SoC derruba clock em minutos). GPU: depth movido 47×/frame entre 1x e 4x, HDR copiado por inteiros (7e3 → k_2_10_10_10 com bias), memexport gerando índices, páginas escritas pela GPU | C#748 `playable`; fork ~22 → 30 fps; com `guest_yield_sleep_us=50` os mesmos 30 fps a 255–296% de CPU | Primeiro checkpoint, convés do navio na chuva, à noite (fork) |
| **RAGE** (Rockstar) | `Red Dead Redemption - Game of the Year Edition (USA, Europe) (En,Fr,De,Es,It) (Disc 1) (Red Dead Redemption Single Player).zar`; `Grand Theft Auto - Episodes from Liberty City (USA, Europe) (En,Fr,De,Es,It).zar` | Thread de comandos da GPU (GTA IV: ~8500 draws/frame), euphoria (física/animação na CPU), streaming de mundo aberto | RDR: C#129 `playable`; fork ~25 fps limitado pela thread de comandos. EFLC: C#314 `playable`; o GTA IV no X+ tem flicker e queda de fps (X+#84) **(incerto se o EFLC herda)** | RDR: cais de Blackwater na abertura (guindaste, close de Marston — fork) e o primeiro controle livre. EFLC: primeira missão de The Lost and Damned, de moto na rua |
| **IW engine** (Infinity Ward/Treyarch) | `Call of Duty 4 - Modern Warfare (USA, Europe).zar`; `Call of Duty - Modern Warfare 2 (USA, Europe).zar` | CPU: alvo de 60 fps, o dobro de trabalho de CPU por segundo de um jogo a 30; GPU leve. Bom para calor e para regressões de JIT | CoD4: C#140 `playable`; MW2: C#241 `playable`. Queda de fps relatada no Odin 3 entre 0.2.2 e 0.3 (X+#144, fechado: padrões novos de apresentação) | CoD4: "F.N.G." (estande de tiro, 1 min após o boot). MW2: "S.S.D.D." (treino) |
| **Chameleon** (Criterion) | `Need for Speed - Most Wanted - A Criterion Game (USA, Europe) (En,Fr,De,Es,It,Nl,Ar).zar`; `Need for Speed - Hot Pursuit (USA) (En,Fr,Es).zar` | CPU: pool de jobs lock-free com ABA real sob 8 núcleos (crash em ~40% dos boots antes da correção de `stwcx.`). GPU: geometria por memexport lida pela CPU (`WAIT_REG_MEM`), cube map de reflexo com 36 resolves/frame, `fmadz` que o ir3 não compila, ~105 transferências 1x↔4x | NFS MW: C#1054 `gameplay` (force depth clamp, readback); fork ~19–21 fps, 0 crashes em 14 boots após a correção. HP: C#250 `playable` | NFS MW: Connors Bridge Road / largada da primeira corrida (fork). HP: primeiro evento |
| **Lionhead (própria)** | `Fable II - Game of the Year Edition (USA, Europe) (En,Zh,Ko,Pl,Cs,Hu).zar` | Kernel e I/O: APCs de `NtReadFile`, alocação física alinhada, threads curtas de carregamento, corrida no pool de streaming (patch `4D5307F1`). GPU: chão transparente por precisão de profundidade float24 | C#74 `gameplay`; fork: boota e joga após 6 correções; chão ainda some (sem correção conhecida no Vulkan); crash intermitente em loading | Bowerstone, infância (o chão aparece já no começo) e uma ida a outra área (loading com streaming) |
| **EAGL / Black Box** | `Need for Speed - ProStreet (USA) (En,Es).zar`; `Skate 3 (USA, Europe) (En,Fr,De,Es,It,Nl).zar` | ProStreet: render "next-gen" antigo da EA com muitas superfícies corrompidas no Xenia master. Skate 3: física de skate e câmera livre **(engine própria da Black Box; rótulo de engine ausente no rastreador)** | ProStreet: C#249 `playable` (U#482 tinha drawing missing/corrupt). Skate 3: C#349 `playable` | ProStreet: primeiro evento de drag. Skate 3: sair do tutorial para Port Carverton |
| **Gamebryo / Creation** (Bethesda/Obsidian) | `Fallout - New Vegas (USA, Europe).zar`; `Elder Scrolls V, The - Skyrim (USA, Europe).zar` | CPU: scripts, IA, muitos objetos; memória do guest e do aparelho; streaming de células; occlusion/viz query | FNV: C#850 `playable` (corrupção, viz query). Skyrim: C#1100 `gameplay`, `crash-random` | FNV: sair da casa do Doc Mitchell em Goodsprings. Skyrim: saída da caverna de Helgen (primeiro exterior) |
| **MT Framework** (Capcom) | `Devil May Cry 4 (USA, Europe) (En,Fr,De,Es,It).zar` | Sistema de jobs multithread da Capcom, 60 fps, muitos efeitos de partícula | C#297 `gameplay` (vsync-off-speedup) | Missão 1 (a luta contra Dante logo no começo) |
| **PlatinumGames (própria)** | `Bayonetta (USA, Europe) (En,Ja,Fr,De,Es,It).zar`; `Metal Gear Rising - Revengeance (USA, Europe) (En,Ja,Fr,De,Es,It,Pt).zar` | 60 fps, pós-processamento pesado, vídeo CRI (Bayonetta), corte de malhas em tempo real (MGR) | Bayonetta: C#540 `gameplay` (U#96 tinha drawing missing/corrupt). MGR: C#645 `gameplay` | Bayonetta: prólogo no cemitério/torre (combate logo após o boot). MGR: R-00, primeira luta |
| **Crystal Tools** (Square Enix) | `Final Fantasy XIII (USA, Europe) (En,Fr,De,Es,It) (Disc 1).zar` | Personagens de alta contagem de polígonos, vídeos longos, troca de disco | C#143 `gameplay` (problemas com GPU AMD no PC) | O trem da Hanging Edge, primeira batalha |
| **Telltale Tool** | `Walking Dead, The - A Telltale Games Series - Game of the Year Edition (USA, Europe).zar`; `Wolf Among Us, The - A Telltale Games Series (USA, Europe).zar` | Leve: cenas pequenas, troca de episódio, saves | TWD: C#794 `gameplay`, U#404 `playable`. Wolf: C#999 `gameplay`, U#1193 `playable` | Episódio 1, primeira cena jogável |
| **UbiArt** | `Rayman Origins (USA, Europe) (En,Fr,De,Es,It,Nl,Pt).zar`; `Rayman Legends (USA, Europe) (En,Fr,De,Es,It,Nl,Pt,Fi).zar` | 2D a 60 fps, muitos sprites com alfa; quase nada de EDRAM complexa. Base de calor e de frame pacing | Origins: U#912 `playable`, C#651 `gameplay`; Legends: U#464 `playable`, C#653 `gameplay` | Primeira fase do mapa |
| **id Tech 4** | `Prey (USA, Europe) (En,Fr,De,Es,It).zar`; `Quake 4 (USA, Europe) (En,Fr,Es,It) (Rerelease).zar` | Sombras por stencil e iluminação em várias passadas por luz (estilo Doom 3): stencil, blend aditivo, muitos passes por luz | Prey: U#498 `playable`, C#854 `gameplay`. Quake 4: C#857 `gameplay` | Prey: o bar (Roadhouse) da abertura. Quake 4: primeiro corredor da Strogg |
| **Source** (Valve) | `Left 4 Dead - Game of the Year Edition (USA, Europe) (En,Ja,Fr,De,Es,It,Pt,Zh,Ko,Pl,Ru).zar` | Instruções de CPU que o JIT antigo não tinha (`cpu-unimplemented-instruction` no master), occlusion query | C#910 `playable`; U#1088 `crash-host` (antigo) | No Mercy, telhado do apartamento inicial |
| **Frostbite 2/3** (DICE) | `Battlefield 3 (USA, Europe) (En,Fr,De,Es,It,Pl,Ru,Cs) (Disc 2) (Single-Player Campaign).zar`; `Need for Speed - The Run (USA) (En,Fr,Es).zar` | Kernel (recursos não implementados no master), instalação/HDD, GPU readback, streaming | BF3: C#851 `playable`, U#319 `load`. The Run: C#116 `gameplay`. Frostbite é o grupo com mais `requires_hdd_install`/`xex-switching` no rastreador | BF3: "Semper Fidelis" (trem, começo). The Run: primeira fuga em San Francisco |
| **Anvil** (Ubisoft) | `Assassin's Creed (USA, Europe) (En,Fr,De,Es,It) (Rev 1).zar`; `Assassin's Creed - Brotherhood (USA, Europe) (En,Fr,De,Es,It,Nl,Pt,Sv,No,Da).zar` | Multidões (CPU), distância de visão, `requires_occlusion_query_strict` em todos os AC | AC: C#962 `playable`. Brotherhood: C#496 `gameplay` | AC: primeira cidade (Damasco) após Masyaf. Brotherhood: Monteriggioni na abertura |
| **Dunia** (Ubisoft) | `Far Cry 2 (USA, Europe) (En,Fr,De,Es,It).zar`; `Far Cry 3 (USA, Europe) (En,Fr,De,Es,It,Nl,Pt,Sv,No,Da).zar` | Vegetação densa com alfa testado, fogo propagado, mundo aberto | FC2: C#334 `gameplay` (U#371 `gpu-slow`). FC3: C#785 `playable` com regressão e corrupção | FC2: a primeira saída de carro em Pala. FC3: primeira área aberta após a fuga |
| **Jade** (Ubisoft) | `Naruto - Rise of a Ninja (USA, Europe).zar`; `Peter Jackson's King Kong - The Official Game of the Movie (USA, Europe) (En,Fr,De,Es,It,Nl,Sv,No,Da,Fi).zar` | CPU/kernel: Naruto lê a rotina da thread antes de o criador gravá-la (crash em 5 de 11 boots com fibras cooperativas, quirk `guest_scheduler=false`); King Kong trava com APC entregue dentro de leitura síncrona (quirk `file_read_no_apc_inline`) | Naruto: C#1023 `gameplay`; X+#78 "unplayable"; fork 30 fps em 82% de uma sessão de 6,5 min. King Kong: C#1071 `playable` | Naruto: primeiros minutos após o boot, vila livre. King Kong: primeira fase (praia) |
| **Avalanche** | `Just Cause 2 (USA, Europe) (En,Fr,De,Es,It).zar`; `Just Cause (USA, Europe) (En,Fr,De,Es,It).zar` | JC2: distância de visão enorme, Havok. JC1: resolve 5_6_5 com deslocamento abaixo de 32 bpp na textura de refração da água (comentário em `gpu/draw_util.cc`, `534307D5`) | JC2: C#989 `playable`. JC1: U#215 `gameplay` com missing/corrupt | JC2: primeiro paraquedas sobre Panau. JC1: primeira cena com água |
| **Volition CTG / Geo-Mod 2** | `Red Faction - Guerrilla (USA, Europe) (En,Fr).zar`; `Saints Row 2 (USA, Europe) (En,Fr,De,Es,It,Nl,Sv,Da).zar` | Destruição física na CPU (Havok + Geo-Mod), occlusion estrita; SR2 precisa de `protect_zero=false` | RF:G: C#626 `playable`. SR2: C#242 `playable` | RF:G: primeira missão, derrubar um prédio na marreta. SR2: saída da prisão |
| **Ego** (Codemasters) | `Grid (USA, Europe) (En,Fr,De,Es,It).zar`; `Dirt 3 - Complete Edition (USA, Europe) (En,Fr,De,Es,It).zar` | Corrida com muitos carros, HDR, readback | Grid: C#373 `playable`. Dirt 3: C#382 `playable` (readback) | Primeira corrida da carreira |
| **Foundation** (Crystal Dynamics) | `Rise of the Tomb Raider (USA, Europe) (En,Fr,Es,Nl).zar`; `Tomb Raider (USA, Europe) (En,Es,Nl,Pt).zar` | HDR assinado k_16_16_16_16, AO lendo offsets inteiros de k_8_8, volume de color grading desenhado fatia a fatia em Z = −9 (clip), memexport na neve | RoTR: C#174 `gameplay`; fork ~20 fps, menu e primeiro nível corretos. TR 2013: C#268 `gameplay` | RoTR: sala do menu e trilha de neve do primeiro nível (fork). TR: primeiro exterior após a caverna |
| **Illusion** (2K Czech) | `Mafia II (USA, Europe) (En,Fr,Es).zar` | Texturas piscando no Adreno 830 | C#151 `playable`; X+#136 (aberto, com logs) | Prólogo (a parte que o relato aponta como pior) |

### 2.2 Engines secundárias (uma linha cada; usar quando a correção tocar a área)

| Engine | Jogo — arquivo | Por quê | Estado |
|---|---|---|---|
| Fox | `Metal Gear Solid V - Ground Zeroes (USA, Europe) (En,Ja,Fr,De,Es,It,Pt,Ru).zar` | Fim de geração (2014), iluminação física, mundo aberto pequeno e rápido de chegar | C#531 `playable` (corrupção, readback) |
| 4A | `Metro 2033 (USA, Europe) (En,Fr,Es,It,Nl).zar` | GPU pesada, occlusion estrita | C#387 `playable` |
| Ensemble (RTS) | `Halo Wars (USA).zar` | Muitas unidades: CPU de RTS | C#985 `playable` |
| Glacier | `Hitman HD Trilogy (USA, Europe) (En,Fr,De) (Disc 1).zar` | Vários jogos num disco: troca de XEX (`kernel-xex-switching`) | C#388 `playable` |
| Crystal (Crystal Dynamics) | `Lara Croft Tomb Raider - Legend (USA, Europe) (En,Fr,De,Es,It).zar` | Engine de 2006, leve | C#392 `playable` |
| LithTech | `F.E.A.R. - First Encounter Assault Recon (USA, Europe) (En,Fr,Es,It).zar` | `cpu-timing` no master | C#628 `playable` |
| Titanium (Radical) | `Prototype 2 (USA, Europe).zar` | Tela escura no Xendroid+ | C#1039 `gameplay`; X+#93 |
| Mercury | `Castlevania - Lords of Shadow (USA, Europe) (En,Fr,De,Es,It) (Disc 1).zar` | Pós-processamento pesado | C#225 `playable` |
| Madness (SMS) | `Shift 2 - Unleashed (USA, Europe) (En,Fr,De,Es,It,Pl,Ru).zar` | `requires_render_target_rov_fsi`: teste de formatos sem FSI | C#593 `playable` |
| Asura | `Aliens vs. Predator (USA, Europe) (En,Fr,De,Es,It).zar` | `requires_render_target_rov_fsi` | C#660 `gameplay` |
| Team Bondi | `L.A. Noire - The Complete Edition (USA, Europe) (En,Fr,De,Es,It) (Disc 1).zar` | Rostos MotionScan: streaming de textura e vídeo, 4 discos | C#477 `gameplay` |
| Visceral (própria) | `Dead Space 2 (USA, Europe) (En,Fr,Es) (Disc 1).zar`; `Dante's Inferno (USA, Europe) (En,Fr,Es).zar` | Dante's Inferno: tela preta no Xendroid+ | DS2: C#499 `gameplay`. Dante: C#516 `playable`; X+#101/#98/#66 |
| UE3 (Rocksteady) | `Batman - Arkham City - Game of the Year Edition (USA, Europe) (En,Ja,Fr,De,Es,It,Pt,Ko,Pl,Ru) (Disc 1).zar` | Luz/flare errados no Adreno 740 | C#761 `gameplay`; X+#70 |
| Mistwalker (própria) | `Blue Dragon (USA, Europe) (En,Fr) (Disc 1).zar` | `clear_memory_page_state` e ROV no Canary; usado como teste de 30 min com GMEM no a830 (`docs/a830-gmem-msaa-plan.md`) | C#6 `gameplay` |
| Team Ninja | `Ninja Gaiden 3 - Razor's Edge (USA, Europe).zar`; `Dead or Alive 4 (USA, Europe) (En,Ja,Fr,De,Es,It,Zh,Ko) (Rev 1).zar` | Mesma família do NG2 (quirks de page state e float24 no fork) **(incerto se o NG3RE precisa delas)**; DOA4 a 60 fps | NG3RE: U#299 `gameplay`. DOA4: C#207 `playable` |
| Namco | `Tekken Tag Tournament 2 (USA, Europe).zar` | 60 fps; áudio do XMA "new" (TTT2 sem som antes de `5dd1cdbbf5`) | C#749 `playable` |
| Sonic Team (2006) | `Sonic the Hedgehog (USA, Europe) (En,Ja,Fr,De,Es,It).zar` | CPU notoriamente pesada até no console | U#285 `playable` (issue antiga e marcada "cluttered") **(incerto)** |
| Unity | `Nickelodeon SpongeBob HeroPants (USA, Europe).zar` | Código Mono/Unity: `cpu-unimplemented-instruction`, `protect_zero=false` no master | U#1188 `gameplay` |
| RenderWare | `Grand Theft Auto - San Andreas (USA, Europe) (En,Ja,Fr,De,Es,It,Ru).zar` | Port de 2014; RenderWare | C#15 `playable` |
| Diesel | `Terminator Salvation (USA, Europe) (En,Fr,De,Es,It,Pt).zar` | Engine da GRIN | U#689 `playable` |
| Precisão de interpolação | `Tenchu Z (USA, Europe) (En,Fr,De,Es,It).zar` | Compara valores interpolados por igualdade exata (`precise_interpolation`, `gpu/command_processor.cc`) | C#1138 `gameplay` |

---

## 3. Core set diário (10 jogos)

Escolhido para cobrir o máximo de engines e de partes do emulador com o mínimo de jogos, misturando
leves e pesados. Ordem sugerida = do mais rápido para o mais lento de chegar à cena.

| # | Jogo — arquivo | Engine | Peso | Cobre |
|---|---|---|---|---|
| 1 | `Rayman Origins (USA, Europe) (En,Fr,De,Es,It,Nl,Pt).zar` | UbiArt | leve | boot, 60 fps, frame pacing, base de calor |
| 2 | `Call of Duty 4 - Modern Warfare (USA, Europe).zar` | IW | leve na GPU, pesado na CPU | JIT a 60 fps, calor de CPU |
| 3 | `Naruto - Rise of a Ninja (USA, Europe).zar` | Jade | médio | criação de threads, escalonador (quirk `guest_scheduler`) |
| 4 | `Fable II - Game of the Year Edition (USA, Europe) (En,Zh,Ko,Pl,Cs,Hu).zar` | Lionhead | médio | I/O assíncrono, APC, streaming, patch de título, float24 |
| 5 | `Need for Speed - Most Wanted - A Criterion Game (USA, Europe) (En,Fr,De,Es,It,Nl,Ar).zar` | Chameleon | pesado | reservas `lwarx/stwcx.` (ABA), memexport + readback, `WAIT_REG_MEM`, cube map |
| 6 | `Red Dead Redemption - Game of the Year Edition (USA, Europe) (En,Fr,De,Es,It) (Disc 1) (Red Dead Redemption Single Player).zar` | RAGE | pesado | thread de comandos da GPU, euphoria, mundo aberto |
| 7 | `Gears of War - Judgment (USA, Europe) (En,Fr,Es,Nl,No,Da,Fi,Zh,Ko,Pl,Cs,Hu).zar` | UE3 | pesado | sombras depth 4x→1x, occlusion estrita, UE3 tardio (cobre dezenas de jogos UE3 do acervo) |
| 8 | `Halo - Reach (Brazil) (En,Ja,Fr,De,Es,It,Pt,Zh,Ko).zar` | Blam! | pesado | memexport em VS, barreiras, MSAA de partículas, occlusion |
| 9 | `Crysis 3 (USA, Europe) (En,Fr).zar` | CryEngine 3 | pesado | 6 threads em spin (calor), HDR por inteiros, memexport de índices, páginas da GPU |
| 10 | `Forza Horizon (USA) (En,Ja,Fr,De,Es,It,Pt,Zh,Pl,Ru).zar` | ForzaTech | pesado | MSAA 4x, predicated tiling, ~100 resolves, A2C, spin park; é a cena de referência do repositório |

Ficam de fora do diário por exigirem mais tempo para chegar a uma cena (FNV, Skyrim, FFXIII) ou por
ainda não passarem dos menus em parte das versões (Frostbite). Rodar semanalmente: `Fallout - New
Vegas`, `Devil May Cry 4`, `Bayonetta`, `Battlefield 3 (USA, Europe) (En,Fr,De,Es,It,Pl,Ru,Cs) (Disc 2) (Single-Player Campaign).zar`, `Halo 3`, `Forza Motorsport 4`.

Notas de método, já aprendidas no repositório (`docs/gw-gpu-bottleneck-investigation.md` §10):
rodar cada jogo duas vezes e medir a segunda (cache de pipelines frio derruba fps), confirmar no
`xe.log` que a quirk/cvar foi aplicada, fixar o driver por rodada e não ler diferenças menores que
~±2 fps.

## 4. Mali stress set

O que mais custa num Mali é passe, transferência e resolve; por isso este grupo prioriza número de
passes, MSAA e troca de layout da EDRAM, e não shaders pesados. Quase tudo foi medido no fork em
Adreno 825; em Mali nada foi medido ainda.

| Jogo — arquivo | Por que pesa num tiler | Número conhecido (Adreno 825) |
|---|---|---|
| `Forza Horizon (USA) (En,Ja,Fr,De,Es,It,Pt,Zh,Pl,Ru).zar` | 4x MSAA no passe principal, ~133 passes e ~100 resolves por frame, 3 faixas de tiling, atlas de sombra 4x/1x | passes 205 → ~133 com as quirks; GPU 27,9 ms no teto (S14) |
| `Crysis 3 (USA, Europe) (En,Fr).zar` | depth movido 47 vezes por frame entre 1x e 4x; 211 passes/frame sem quirks | 156 → 46 transferências, 211 → 109 passes |
| `Halo - Reach (Brazil) (En,Ja,Fr,De,Es,It,Pt,Zh,Ko).zar` | barreiras de memexport fechando o passe a cada draw (227 → 103 passes com barreiras por faixa de memória), partículas 1x↔4x (24 mil tiles/frame) | 64,4 → 35,9 ms de GPU com quirks |
| `Gears of War - Judgment (USA, Europe) (En,Fr,Es,Nl,No,Da,Fi,Zh,Ko,Pl,Cs,Hu).zar` | sombras em depth 4x lidas como 1x (no Gears 3: 96 transferências, 36 700 tiles, 143 passes) | sem medição no Judgment |
| `Need for Speed - Most Wanted - A Criterion Game (USA, Europe) (En,Fr,De,Es,It,Nl,Ar).zar` | ~105 transferências e ~13 400 tiles/frame, cube map com 36 resolves | GPU 67,9 → 64,8 ms com 4x-como-1x |
| `Halo 3 (USA, Europe) (En,Ja,Fr,De,Es,It,Pt,Zh,Ko).zar` | HDR em dois alvos e o travamento de GPU conhecido no a830/Turnip | — |
| `Blue Dragon (USA, Europe) (En,Fr) (Disc 1).zar` | teste de resistência de 30 min com GMEM (classe de device-lost "~4 min sob carga") | — |
| `Metro 2033 (USA, Europe) (En,Fr,Es,It,Nl).zar` | GPU pesada com occlusion estrita | — |
| `Shift 2 - Unleashed (USA, Europe) (En,Fr,De,Es,It,Pl,Ru).zar` | o Canary pede ROV/FSI; no Mali o caminho é de render targets do host (sem FSI): mostra erros de formato/blend | — |

Primeira coisa a medir no Mali: passes e transferências por frame (`log_gpu_frame_time_breakdown`)
no Forza Horizon e no Crysis 3, com e sem as quirks de 4x-como-1x. Se o padrão do OptXbox se
repetir, é aí que o Mali ganha mais.

## 5. Smoke tests rápidos (boot em segundos, pouca GPU)

O acervo quase não tem XBLA solto; estes são os mais leves:

| Jogo — arquivo | Tamanho | Por quê | Estado |
|---|---|---|---|
| `Terraria (USA, Europe) (En,Fr,De,Es,It).zar` | 55 MB | menor jogo do acervo; o XBLA (`5841128F`) precisa da title update e tem velocidade presa ao vsync | C#139 `gameplay` (versão XBLA; a de disco não tem issue própria) **(incerto para o disco)** |
| `Midway Arcade Origins (USA, Europe).zar` | 172 MB | coleção de jogos de arcade emulados (Backbone): CPU leve, boot rápido | C#1037 `playable` |
| `Capcom Digital Collection (USA, Europe).zar` | 2,4 GB | vários XBLA num disco; a tabela de nomes do arquivo mostra pastas `5841086E` (Puzzle Fighter HD), `5841086F` (Rocketmen), `584108A4` (Super Street Fighter II Turbo HD Remix) e `584108AB` (Commando 3); 1942: Joint Strike, Bionic Commando Rearmed e Final Fight: Double Impact devem estar também **(incerto: não apareceram na parte legível)** | Puzzle Fighter C#688, Rocketmen C#689, SSF2THD C#691, Commando 3 C#686: todos `gameplay`. Se o 1942: Joint Strike estiver no disco, ele **congela no loading no Xendroid+** (X+#150, guest grava em 0x0; C#683 `playable` no PC) |
| `Rayman Origins (USA, Europe) (En,Fr,De,Es,It,Nl,Pt).zar` / `Rayman Legends (USA, Europe) (En,Fr,De,Es,It,Nl,Pt,Fi).zar` | 5–6 GB | 2D, 60 fps, quase sem EDRAM complexa | ver tabela 2.1 |
| `Walking Dead, The - A Telltale Games Series - Game of the Year Edition (USA, Europe).zar` | 3,2 GB | aventura leve | U#404 `playable` |
| `LEGO Batman - The Videogame (USA, Europe) (En,Fr,De,Es,It,Da).zar` | — | jogo leve; os LEGO mais novos (Star Wars III, Batman 2) travavam nas cutscenes com o XMA "new" antigo (`docs/varredura-upstream-2026-10-15/misc.md`) | C#115 `playable` |
| `Legend of Spyro, The - Dawn of the Dragon (USA, Europe) (En,Fr,De,Es,It,Nl).zar` | — | leve | U#113 `playable` |
| `Transformers - The Game (USA, Europe).zar` | — | leve, 2007 | C#608 `playable` |
| `Call of Duty 2 (USA, Europe).zar` | — | jogo de lançamento (2005), boot rápido | C#26 `playable` |

Para testar troca de XEX (o recurso que mais trava coleções): `Hitman HD Trilogy (USA, Europe) (En,Fr,De) (Disc 1).zar`,
`Capcom Digital Collection (USA, Europe).zar` e `Dreamcast Collection (USA, Europe).zar` (U#1982: só menus, por troca
de XEX). Para o player de vídeo WMV, os discos de extras do Alan Wake ou do Mass Effect.

## 6. Achados que surpreendem

- **Alan Wake, Mass Effect 1, Gears of War 2, Forza Motorsport 2 e Street Fighter IV do acervo são
  discos de extras** (vídeos WMV com um `default.xex` de menu), não os jogos.
- **Quase todos os títulos que o fork já otimizou estão no acervo** (Forza Horizon 1/2, FM4, Halo
  Reach/3/4, Crysis 3, NFS MW 2012, RoTR, Fable II, RDR), mas não o Gears of War 3, o GTA IV, o Sonic
  Unleashed e o Geometry Wars. O Gears of War: Judgment é o substituto natural do Gears 3 e ainda não
  tem quirks.
- **O rastreador antigo está muito atrás do Canary.** Exemplos: Battlefield 3 (`load` → `playable`),
  Left 4 Dead (`crash-host` → `playable`), Halo 4 (`title` → `playable`). Para estado atual, usar o
  C#; o U# serve para o histórico e os rótulos de engine.
- **Nenhum jogo do acervo tem tesselação confirmada.** O único caso citado no código (água do Banjo:
  Nuts & Bolts) não está aqui.
- **Frostbite** é a engine com pior cobertura (Army of Two, MoH Warfighter, NFS Rivals, BF4, Hardline
  exigem HDD, troca de XEX ou Live); o BF3 (Disc 2) é o único bom candidato.

---

## 7. Conjunto do público (2026-11-22)

O core set das seções 3 e 4 foi escolhido por **engine**: serve para achar regressão, porque um
defeito de engine aparece em todos os jogos dela. Ele não diz se o emulador está bom **para quem
joga**: uma biblioteca de mais de 400 títulos é julgada pelos jogos que as pessoas abrem primeiro, e
vários deles usam engines que o core set não cobre (Fox, Crystal Tools, MT Framework, Platinum,
Dunia, Avalanche, Anvil, a RAGE do GTA IV). Por isso há um segundo conjunto, rodado em rodízio
semanal, com títulos populares que existem no acervo:

| Jogo (prefixo do arquivo no acervo) | Engine | Por que entra |
|---|---|---|
| `Grand Theft Auto - Episodes from Liberty City` | RAGE (GTA IV) | substitui o GTA IV, que falta no acervo; streaming de mundo aberto |
| `Halo 3`, `Halo 4`, `Halo - Combat Evolved Anniversary` | Blam! | a série mais pedida; Halo 3 tem o travamento conhecido no a830/Turnip |
| `Forza Motorsport 4` | ForzaTech | irmão do Forza Horizon, pista a 60 fps |
| `Dark Souls II - Scholar of the First Sin` | FromSoftware | muito jogado, CPU pesada |
| `Bayonetta`, `Metal Gear Rising - Revengeance` | Platinum | 60 fps, pós-processamento pesado |
| `Devil May Cry 4` | MT Framework | engine da Capcom (RE5/Lost Planet faltam no acervo) |
| `Final Fantasy XIII (Disc 1)` | Crystal Tools | Square Enix, cutscenes e troca de disco |
| `Metal Gear Solid V - Ground Zeroes` | Fox | engine da Konami (PES usa a mesma) |
| `Assassin's Creed - Brotherhood` | Anvil | Ubisoft, multidão e mundo aberto |
| `Batman - Arkham Asylum` | UE3 | UE3 de outro estúdio, occlusion |
| `Far Cry 3` | Dunia | vegetação, mundo aberto |
| `Just Cause 2` | Avalanche | distância de visão, física |
| `Fallout - New Vegas` | Gamebryo | mundo aberto da Bethesda (não há Skyrim no acervo) |
| `Call of Duty - Black Ops` | IW (Treyarch) | CoD mais jogado do acervo |
| `Tekken 6`, `Mortal Kombat - Komplete Edition`, `Injustice` | próprias / UE3 | luta: 60 fps cravado e latência de entrada |
| `Need for Speed - Hot Pursuit` | Chameleon | segundo jogo da engine do NFS MW 2012 |

Regras: o **Forza Horizon tem de rodar no RP5 capado e no POCO X6 Pro** (pedido do usuário em
22/11); o Mi A3 fica com os leves (Midway, Rayman, Terraria, Telltale). Os jogos rodam primeiro
como smoke (boot + cena em 2 min, `build/lab/jogos/smoke.sh`), e os que passam entram no rodízio
de desempenho.

## Fontes

Rastreadores e listas:

- xenia-canary game-compatibility: https://github.com/xenia-canary/game-compatibility/issues
  (C#, consultado via `gh issue list` em 2026-11-21, 1183 issues)
- xenia-project game-compatibility: https://github.com/xenia-project/game-compatibility/issues
  (U#, 1745 issues; rótulos `tech-engine-*`)
- Xendroid+ issues: https://github.com/phforner0/Xendroid-Plus/issues

Issues por jogo (C# = `https://github.com/xenia-canary/game-compatibility/issues/<n>`, U# =
`https://github.com/xenia-project/game-compatibility/issues/<n>`, X+# =
`https://github.com/phforner0/Xendroid-Plus/issues/<n>`):

- Forza Horizon C#30, U#509; X+#151, X+#65 — Forza Horizon 2 C#111; X+#119, #106, #103 — FM4 C#75;
  X+#148, #92, #64 — FM3 C#409
- Halo: Reach C#981, U#52 — Halo 3 C#214, U#178; X+#147 — Halo 4 C#216, U#174 — Halo CE Anniversary
  C#552 — Halo Wars C#985
- Gears of War C#44 — Gears of War: Judgment C#45 — Batman: Arkham City C#761; X+#70
- Crysis 3 C#748, U#571
- Red Dead Redemption C#129, U#108 — GTA: EFLC C#314; GTA IV X+#84 — GTA San Andreas C#15
- Call of Duty 4 C#140 — MW2 C#241; X+#144 — Call of Duty 2 C#26
- NFS Most Wanted 2012 C#1054, U#501 — NFS Hot Pursuit C#250 — NFS ProStreet C#249, U#482 — NFS The
  Run C#116 — Skate 3 C#349
- Fable II C#74, U#205
- Fallout: New Vegas C#850 — Skyrim C#1100
- Devil May Cry 4 C#297 — Bayonetta C#540, U#96 — Metal Gear Rising C#645 — Final Fantasy XIII C#143
- The Walking Dead C#794, U#404 — The Wolf Among Us C#999, U#1193
- Rayman Origins C#651, U#912 — Rayman Legends C#653, U#464
- Prey C#854, U#498 — Quake 4 C#857
- Left 4 Dead C#910, U#1088
- Battlefield 3 C#851, U#319
- Assassin's Creed C#962 — Brotherhood C#496
- Far Cry 2 C#334, U#371 — Far Cry 3 C#785
- Naruto: Rise of a Ninja C#1023; X+#78 — King Kong C#1071
- Just Cause 2 C#989 — Just Cause U#215
- Red Faction: Guerrilla C#626 — Saints Row 2 C#242
- Grid C#373 — Dirt 3 C#382
- Rise of the Tomb Raider C#174 — Tomb Raider (2013) C#268
- Mafia II C#151; X+#136
- MGSV Ground Zeroes C#531 — Metro 2033 C#387 — Hitman HD Trilogy C#388 — Tomb Raider Legend C#392 —
  F.E.A.R. C#628 — Prototype 2 C#1039; X+#93 — Castlevania LoS C#225 — Shift 2 C#593 — AvP C#660 —
  L.A. Noire C#477 — Dead Space 2 C#499 — Dante's Inferno C#516; X+#101, #98, #66 — Blue Dragon C#6 —
  Ninja Gaiden 3 RE U#299 — DOA4 C#207 — Tekken Tag Tournament 2 C#749 — Sonic the Hedgehog (2006)
  U#285 — SpongeBob HeroPants U#1188 — Terminator Salvation U#689 — Tenchu Z C#1138
- Terraria C#139, U#199 — Midway Arcade Origins C#1037 — 1942: Joint Strike C#683; X+#150 — Final
  Fight: Double Impact C#692 — Dreamcast Collection U#1982 — LEGO Batman C#115 — Spyro: Dawn of the
  Dragon U#113 — Transformers: The Game C#608 — Puzzle Fighter HD C#688 — Rocketmen C#689 — Super
  Street Fighter II Turbo HD C#691 — Commando 3 C#686

Documentos locais:

- `emulator-core/src/main/cpp/xenia/src/xenia/game_quirks.cc` (quirks e medições por título)
- `GAME_COMPAT.md` (Ninja Gaiden 2, Fable II)
- `performance-tests/README.md`, `plano-proximos-passos.md`, `compat-results.md`,
  `halo-reach-results.md`, `gears-of-war-3-results.md`, `ab13-results.md`
- `docs/gw-gpu-bottleneck-investigation.md`, `docs/forza-poco-f7-shader-optimization.md`,
  `docs/a830-gmem-msaa-plan.md`, `docs/varredura-upstream-2026-10-15/`
- `emulator-core/.../gpu/draw_util.cc` (Just Cause), `gpu/command_processor.cc` (Tenchu Z),
  `gpu/dxbc_shader_translator.cc` (tesselação do Banjo: Nuts & Bolts)
- `~/Optxbox/docs/en/EMULATOR_LESSONS.md`, `~/Optxbox/docs/en/PATTERNS.md`, `~/Optxbox/README.md`
  (custos de passe no Mali-G57, quirks de driver Mali)

Engines sem rótulo nos rastreadores (ForzaTech, Lionhead, Black Box, PlatinumGames, Visceral,
Mistwalker, Team Ninja, Sonic Team, Ensemble, Team Bondi, Illusion, Volition CTG, Foundation) vêm de
conhecimento geral sobre os estúdios, não de uma fonte verificada nesta pesquisa.
