# Changelog (Português — Brasil)

<p align="center">
  <a href="CHANGELOG.md">🇺🇸 English</a> · <b>🇧🇷 Português (Brasil)</b> · <a href="CHANGELOG.es.md">🇪🇸 Español</a>
</p>

Todas as mudanças relevantes do **Xenolith** estão documentadas neste arquivo.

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
