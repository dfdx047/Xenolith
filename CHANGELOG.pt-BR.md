# Changelog (Português — Brasil)

<p align="center">
  <a href="CHANGELOG.md">🇺🇸 English</a> · <b>🇧🇷 Português (Brasil)</b> · <a href="CHANGELOG.es.md">🇪🇸 Español</a>
</p>

Todas as mudanças relevantes do **Xenolith** estão documentadas neste arquivo.

---

## `v0.2-beta` — 13/12/2026 (Nova Interface, Smart Frame Pacer v3 & Compatibilidade AAA)

**ID do Pacote:** `dev.dfd.xenolith` · **Version Code:** `200` · **ABI:** `arm64-v8a` (`ARMv8.0+`) · **Android mínimo:** Android 10 (API 29)  
**APK Release:** ~25 MB assinado e otimizado com R8 (`Xenolith-v0.2-beta.apk`) — instala **direto por cima da `v0.1-beta`** sem desinstalar e mantendo todos os saves, perfis, drivers e ajustes intactos.  
**Escopo:** **63 novos commits** sobre a `v0.1-beta` (**128 commits** totais sobre o upstream), validados em **50/50 títulos do Top 50** + **121 títulos extras** (**733 rodadas auditadas visualmente**) em **4 GPUs móveis** e **46 perfis recomendados embutidos** (`recommended.json`).

### Desempenho & Geração de Quadros
- **Smart Frame Pacer v3 (`77bede154`, `c251101aa`, `be0c85524`):**
  - Nova **Trava Inteligente de 30 FPS sem câmera lenta (slowdown)** (`GPU|smart_30fps_lock` e opção no menu in-game): mantém a simulação do jogo em 100% da velocidade (lógica de 60 Hz) enquanto o *pacer* com estimador EWMA e preservação de fase em rajadas `16.7 / 33.3 ms` entrega **30,0 FPS cravados** na tela.
  - Reduz as submissões Vulkan em **-37% a -75%**, corta o consumo energético em até **-55% W** (*Max Payne 3*, *Devil May Cry 4* `-75%` no Odin 3) e derruba a temperatura do SoC em até **-12 °C** (*Call of Duty: Black Ops*), sem prejudicar jogos abaixo de 30 FPS.
- **ZeroFG v1.3.0 & Proteção KGSL no Adreno 8xx (`beceeca6f`):**
  - Motor **ZeroFG** atualizado para a **v1.3.0** (`2d15f6e9`, incluindo correção de `sync_fd == -1` no Mali) + proteção contra travamentos de GPU por preempção KGSL no Turnip Adreno 8xx.

### GPU, Kernel, CPU/PPC & VFS
- **Correção de Endereço Físico no `VdSwap` destrava *Far Cry 3* (`eb2d138cd`):**
  - O `VdSwap` aplicava máscara `0x1FFFFFFF` em `VdSetSystemCommandBufferGpuIdentifierAddress` em vez de traduzir com `Memory::GetPhysicalAddress` (corrompendo a fila lock-free em `0xE0000000`). Destrava ***Far Cry 3*** da tela preta no frame 2 direto para **30,0 FPS cravados** no Odin 3 e RP5 (e menus no Mi A3), além de corrigir data faults em *2014 FIFA World Cup* e *Midnight Club: LA*.
- **Readback Mali sem Cache + Quirks EA Sports & Konami PES (`d2278f627`, `a1209481d`):**
  - Criada a flag `vulkan_shared_memory_host_visible_uncached` para drivers Arm Mali sem suporte a `HOST_CACHED`, combinada a quirks individuais (`readback_resolve_uma_read_watch = false`) para ***2014 FIFA World Cup***, ***FIFA 17***, ***FIFA 18***, ***FIFA 19***, ***PES 2017*** e ***PES 2018***.
  - Recupera o gramado/arquibancadas nos FIFAs e elimina **100% das silhuetas pretas nos jogadores** no Mali em *PES 2017* (**43,2 FPS**) e *PES 2018* (**39,4 FPS**) no POCO X6 Pro.
- **Correção de Travamento Pós-Título no *Skyrim* (`5c211290f`):**
  - Quirk automático `guest_scheduler = false` para `425307E6`, eliminando o travamento `0/s` pós-título (**30,0 FPS** no RP5 e POCO; **29,9 FPS** em Helgen no Odin 3).
- **Pacote de Estabilidade Sistêmica (`day2-sysfix`, 10 commits):**
  - **Kernel:** descompressão LDI LZX do Xenia Canary (`00dc5c8b7`), correções em `NtAllocateEncryptedMemory` / `NtFreeEncryptedMemory` (`6c6d874e6`), fila de espera cooperativa e APC alertável (`8dcbbbe3c`), conversão ANSI e `MmQueryStatistics` (`875166d9f`) e stubs limpos de `XamCacheOpenFile` / `XamCacheCloseFile` (`473e5a59d`).
  - **GPU:** tratamento de `PM4_EVENT_WRITE_CFL` como escrita de fence `EVENT_WRITE_SHD` (`00dc1d765`), `rt_cache_scissor_offset_claims` (`0ce194f65`) e `force_depth_clamp` para *Rise of the Tomb Raider* (`7a4215c1c`).
  - **CPU/PPC & VFS:** bits de resumo FPSCR e `mffs` (`5e765aef8`), pausa em prioridade baixa `or r1,r1,r1` (`8a4b48dbf`) e tamanho atualizado em `HostPathEntry` após `WriteSync` (`2770e4441`).
- **46 Perfis Validados Embutidos (`recommended.json`):** Banco expandido para **46 perfis testados em hardware real** (incluindo 22 perfis Smart 30 v3, Turnip v32, Mali e compatibilidade).

### Nova Interface, Menu In-Game & HUD de Desempenho Enxuta
- **Renovação Completa & Limpeza de Legado (`4fd62aa84`, `480d2344e`, `28482eeff`, `92d761a7a`):**
  - Migração automática interna (`xendroid` → `xenolith`), remoção da tela redundante "Todas as opções" e do modo Jogador/Desenvolvedor em favor de **Opções avançadas colapsáveis** (`b689d3236`), e poda de 939 linhas de código morto e ajustes exclusivos de PC.
- **Seletor Manual de Cor do Tema com Contraste WCAG AA (`788310a9c`):**
  - Escolha manual de matiz e saturação para o tema sólido com selo de contraste WCAG AA em tempo real.
- **Layouts Adaptativos para Tablets, Vertical & Fullscreen (`6286048aa`, `68b497227`, `61852b453`, `0083dd835`):**
  - Layout lista-detalhe adaptativo (7:5 e 16:10), vitrine de jogos ajustada para tablets, linhas adaptativas no modo vertical e respeito correto à barra de status e recorte da câmera mantendo o jogo em tela cheia.
- **Ficha do Jogo, Tela Sobre, Permissões & Ajuda em 3 Idiomas (`1e02e8a43`, `add720184`, `a1614b83b`, `d1ad8d79d`):**
  - Ajustes por jogo e tela Sobre redesenhados, fluxo de explicação para acesso ao armazenamento com abertura direta do seletor de pastas, e resumos/ajudas traduzidos em PT-BR, Inglês e Espanhol.
- **Teto Automático LRU Expandido & Diagnóstico em 1 Toque (`9febe82ec`, `5e690add2`, `1f9bfe138`):**
  - Limite configurável na UI (2 GB, 4 GB, 8 GB, Sem limite) agora gerencia todo `compose/cache` (drive utilitário, shaders e módulos) sem nunca tocar em saves/perfis/DLCs; compartilhamento de logs sanitizados em 1 toque (removendo dados pessoais) e correção de crash/travamento em `MissingGamesScreen` via `LazyColumn`.
- **Novo Menu In-Game (`0998518dd`, `684fac74b`):**
  - Sincroniza o tema visual (*Look* e *Liquid Glass*) ao vivo sobre o jogo no processo `:emu`, remove opções redundantes e oculta controles indisponíveis.
- **HUD de Desempenho Enxuta & Sensores Corrigidos (`abd5858d9`..`7d0d24ea4`):**
  - HUD padrão enxuta (FPS, tempo de quadro, CPU, GPU e temp. SoC — gráfico desligado por padrão) com botões individuais por métrica; leitura real de temperatura do SoC (sem confundir com zona da bateria), carga GPU KGSL, status de bateria cheia/conectada e envios Vulkan por janela de 1 segundo.

### Limitações Conhecidas (Planejadas para `v0.3-beta`)
- Riscas pretas na renderização em jogos da Ubisoft (*Assassin's Creed* e derivados) no Snapdragon 8 Elite (Adreno 830 / Turnip v32).
- Issue #4 (*Resident Evil Revelations 2*): aumentar *Audio buffer depth* com *Adaptive audio buffer* ativado pode resultar em buffer menor no caminho low-latency do Android (contorno: profundidade = `4`, desativar *Adaptive audio buffer* ou usar `opensles`).
- Blocos pretos residuais no Arm Mali em *Far Cry 3* e tiles escuros no Mali em *Rise of the Tomb Raider* (limpos no Turnip/Adreno).

---

## `v0.1-beta` — 29/11/2026 (Primeiro Lançamento Público Beta)

**ID do Pacote:** `dev.dfd.xenolith` · **Version Code:** `100` · **ABI:** `arm64-v8a` (`ARMv8.0+`) · **Android mínimo:** Android 10 (API 29)  
**Garantia de Atualização por Cima:** Assinado com a chave fixa oficial do Xenolith (`dev.dfd.xenolith`, `versionCode 100`). Todas as próximas versões (`v0.2`, `v0.3`, `v1.0`...) poderão ser instaladas **direto por cima da `v0.1-beta`** sem precisar desinstalar e mantendo intactos todos os saves, perfis, drivers e ajustes.

### GPU, Renderização & Desempenho
- **Evolução Massiva em Adreno 8xx / 6xx:**
  - Corrigidos os blocos gigantes amarelos/verdes no céu e árvores em **Halo: Reach**, saltando de **13,3 fps → 30,0 fps cravados** no Odin 3 (-18 p.p. GPU, -18% CPU, -198 MB RAM).
  - Corrigida a tela verde-oliva chapada em **Rise of the Tomb Raider**, restaurando o cenário 3D nevado em HDR (**24,2 fps Vendor / 28,6 fps Turnip v32**, -33% CPU, -20 p.p. GPU, -355 MB RAM, -8 °C no SoC).
  - Corrigido o bug da fonte corrompida `"PPPP PPP"` em **Left 4 Dead GOTY**, rodando a **29,8–30,0 fps cravados** com boot imediato.
  - Perfil **Turnip v32** embutido para **Warhammer 40,000: Space Marine**, subindo de **13,7 fps → 30,0 fps cravados (+119%)**.
  - Ganho médio de **+114% FPS (mais que o dobro)** no **Retroid Pocket 5 (Adreno 650)** rodando **24 °C a 42 °C mais frio** e consumindo **40% a 64% menos Watts** (*Gears of War* +152%, *Skate 3* +132% com -64% W, *Forza Horizon* +131% com -40% W, *Fallout: New Vegas* +100% com -42 °C GPU).
- **Otimização Real em GPUs Arm Mali (POCO X6 Pro / Mali-G615):**
  - Implementado caminho de **MSAA 4× nativo em hardware no Mali** para **Forza Horizon 1 e 2** (**+28% a +39% FPS**, 11–12 → 15,3–16,1 fps) com imagem idêntica e 0 faults.
  - Adicionados quirks de shader/sombra verificados em A/B para **Assassin's Creed: Brotherhood** (+10,8% → 20,5 fps), **Gears of War: Judgment** (+42,6% vs base → 13,4 fps) e **Batman: Arkham Asylum** (+8,8% → 18,6 fps).
- **Compatibilidade ARMv8.0 + Outlined Atomics:**
  - Núcleo compilado com baseline ARMv8.0 e outlined atomics, permitindo que aparelhos 64-bit mais antigos como o **Xiaomi Mi A3 (Snapdragon 665 / Adreno 610)** abram normalmente e rodem **77+ jogos com 0 faults** (onde builds ARMv8.2 fecham instantaneamente ao carregar `libe.so`).

### Kernel, VFS & Armazenamento
- Corrigida a montagem das partições `cache0`/`cache1` (`XMountUtilityDrive`) e implementada escrita atômica do cabeçalho do cache para evitar corrupção em fechamentos abruptos.
- Corrigido enfileiramento de rotinas de conclusão de I/O sem contexto, eliminando travamentos de carregamento.
- Corrigido ponteiro `security_info` em `XexLoadImageHeaders` apontando corretamente para o buffer do guest.
- Adicionado **teto automático LRU de 4 GiB no cache de shaders** (`ShaderCaches.trimToBudget()`) ao abrir o emulador — evita lotar a memória interna sem nunca tocar em saves nem em `cache0`/`cache1`.
- Corrigido travamento na tela legal em AAudio e aprimorada a estabilidade de áudio.

### Interface, Experiência de Uso & Infraestrutura de Release
- **Tela Inicial Redesenhada (Horizontal & Vertical):** Botão **Jogar** reposicionado no topo ao lado do título (lado oposto) e metadados compactados em linha (estúdio, ano, formato, driver, tempo de jogo) sem nenhum corte em celulares ou portáteis.
- **Tela de Drivers Compactada:** Layout ajustado sem textos cortados, com descrições longas organizadas nos botões de ajuda `?`.
- **Perfil Xbox Automático na Primeira Abertura:** Cria e loga o perfil padrão automaticamente ao abrir o app pela primeira vez, acabando com bloqueios de `"NOT SIGNED IN"`.
- **Menos Overhead no Jetpack Compose:** Redução do custo por frame na interface.
- **Sistema de Atualização Segura por Cima:** Assinatura permanente `dev.dfd.xenolith` + suporte a tags SemVer (`v0.1-beta` → `v0.2`+) no atualizador interno.
- **Validação Completa:** 681+ testes unitários passando (`:app:testDebugUnitTest`) e mais de 555 rodadas auditadas visualmente em 4 GPUs móveis.
