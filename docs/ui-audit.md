# Xenolith — Auditoria Completa de UI & Identidade (Fase 1)

**Branch:** `ui-overhaul`  
**Escopo da Fase 1:** Inventário completo (somente documentação, zero alterações em código).  
**Regra inegociável:** `applicationId` (`dev.dfd.xenolith`) e chave de assinatura (`keystore/xenolith-release.jks`) **nunca mudam**, preservando atualização direta por cima da `v0.1-beta`.

---

## 1. Todo Texto Visível e Resquício do Xendroid+ / XenDroid / phforner0

### 1.1 Recursos XML (`values/`, `values-pt/`, `values-es/`)

| Arquivo (nas 3 línguas) | Chave | Texto atual | Ação (Fase 2 / Fase 9) |
|---|---|---|---|
| `values*/strings.xml:600` | `ab_creator` | `Created by phforner0` / `Criado por phforner0` / `Creado por phforner0` | **Fase 2:** trocar para `Created and maintained by DFD (dfdx047)` / `Criado e mantido por DFD (dfdx047)` / `Creado y mantenido por DFD (dfdx047)`. |
| `values*/strings_system.xml:64` | `xd_ab_credits_line` | `Created and maintained by phforner0. Based on Xenia and other open-source projects.` (e traduções) | **Fase 2:** reescrever como secção discreta de **Créditos** atribuindo a derivação ao Xenia / Xenia Canary, Xendroid+ (phforner0) e XenDroid (rfandango), mantendo o link para as licenças (AGPL-3.0). |
| `values*/strings.xml:592` | `pc_not_xendroid` | `Not a Xenolith game at %1$s (%2$s)` (texto já usa Xenolith, mas chave pertence ao Companion) | **Fase 2:** remover junto com o módulo Companion (`pc_*`). |
| `values*/strings.xml:724` | `lp_refuse_not_xendroid` | `Not a Xenolith touch layout` (texto já limpo; nome da chave tem `xendroid`) | **Fase 9:** renomear chave para `lp_refuse_not_xenolith`. |
| `values/themes.xml:5,6,10` | `Theme.xendroidCompose`, `Theme.xendroidEmu` | Comentário `xendroidTheme` e nomes de estilo | **Fase 9:** renomear para `Theme.Xenolith` / `Theme.XenolithEmu`. |
| `res/xml/game_mode_config.xml:3` | comentário | `...may do to XenDroid...` | **Fase 9:** atualizar comentário para `Xenolith`. |

### 1.2 Textos visíveis, logos, User-Agent e mensagens em Kotlin

| Arquivo | Linha(s) | Conteúdo encontrado | Ação |
|---|---|---|---|
| `ui/design/XdLogo.kt` + `res/drawable-nodpi/xd_logo_mark.webp` | L13–16 | Desenha o logo/chip **"X+"** do Xendroid+ (usado em `AboutScreen.kt:85` e outros) | **Fase 2:** remover `XdLogo` e `xd_logo_mark.webp`; substituir pela marca do Xenolith (`dev.dfd.x360.brand.Emblem` / `Brand`). |
| `settings/TurnipFlags.kt` | L16 | `"tiled-rendering artifacts and GPU hangs. Xendroid+'s default."` | **Fase 2:** trocar para `"Xenolith's default."` (e na Fase 8 mover para string resource nas 3 línguas). |
| `driver/DriverRepository.kt` | L56, L106 | `User-Agent: XenDroid` | **Fase 2:** trocar para `"Xenolith/${BuildConfig.VERSION_NAME}"`. |
| `compatibility/SettingsProfiles.kt` | L288 | `"needs a newer Xendroid+ build"` | **Fase 2:** trocar para `"needs a newer Xenolith build"` (e localizar). |
| `bundle/DataBundle.kt` | L46, L50, L52, L53 | `"not a XenDroid data bundle"`, `"Made by a newer XenDroid (format %s); update the app first"` | **Fase 2:** trocar para `"Xenolith"`. *(Formato `xendroid-data-bundle` em L131 migra na Fase 9 aceitando ambos na leitura.)* |
| `gamepad/LayoutPresets.kt` | L50, L52 | `"Not a XenDroid touch layout"`, `"Made by a newer XenDroid (layout version %s)"` | **Fase 2:** trocar para `"Xenolith"`. *(Formato `xendroid-touch-layout` em L17 migra na Fase 9 aceitando ambos na leitura.)* |
| `companion/CompanionClient.kt` | L18, L116 | `"The game runs another XenDroid version"`, `"Not a XenDroid game"` | **Fase 2:** removido por completo com `companion/`. |
| `core/SystemLink.kt` | L45 | `createMulticastLock("Xendroid+ system link")` | **Fase 2:** trocar tag do lock para `"Xenolith system link"`. |
| `emulator-core/src/main/assets/licenses.html` | L3 | `<p>The <b>xendroid</b> uses the following open source projects:</p>` | **Fase 2:** criar override em `app/src/main/assets/licenses.html` citando **Xenolith** e incluindo atribuição explícita a Xendroid+ (phforner0) e XenDroid (rfandango); na **Fase 9** atualizar em `emulator-core`. |

### 1.3 Logs, Relatórios, Exportações e Arquivos Gerados

| Arquivo | Linha(s) | O que gera hoje | Ação |
|---|---|---|---|
| `core/SessionLogs.kt` | L258, L259, L301 | Exporta ZIPs `xendroid-logs-<stamp>.zip`, `.xendroid-logs.tmp` e `xendroid-diagnostics-<stamp>.zip` | **Fase 2:** renomear prefixos visíveis de arquivos exportados para `xenolith-logs-<stamp>.zip`, `.xenolith-logs.tmp` e `xenolith-diagnostics-<stamp>.zip`. |
| `core/SanitizedSessionExport.kt` | L1–120 | Redator + empacotador ZIP (usa `session_*.zip`, sem string "Xendroid" hardcoded, mas recebe o nome do arquivo de `SessionLogs`) | **Fase 2:** manter sanitização; nomes de saída já ficam `xenolith-*`. |
| `core/DiagnosticsShare.kt` | — | Compartilha o ZIP via `FileProvider` usando `R.string.app_name` (já "Xenolith") | **Fase 2:** confirmar assunto/título de share e redesenhar tela de diagnóstico no estilo Xenolith. |
| `ui/about/DeviceInfo.kt` & `ui/about/CoreReport.kt` | — | Usa `context.getString(R.string.app_name)` e `BuildConfig.VERSION_NAME` nos textos copiados | **Fase 2:** verificar cabeçalho copiado para garantir "Xenolith" limpo (sem prefixos `xendroid`). |
| `sessions/SessionRuns.kt` & `sessions/RunReport.kt` | `SessionRuns.kt:29`, `RunReport.kt:74–100` | Exporta `xendroid-run-<stamp>.zip`; cabeçalho usa `App: ${report.device.app}` (e linha `Your compatibility results:` em L99) | **Fase 2:** mudar nome do ZIP para `xenolith-run-<stamp>.zip` e remover linha de `compatibility` de `RunReport` (se `RunReport` for mantido — ver item 4.3). |
| `saves/BackupReplication.kt` & `saves/BackupSync.kt` | L21, L68 | `xendroid-saves-<titleId>-<digest>.zip` | **Fase 9:** escrever `xenolith-saves-*` e aceitar `xendroid-saves-*` na leitura/sincronização para preservar backups antigos. |

### 1.4 Resumo de Nomes Internos Reservados para a Fase 9 (com migração)
Não serão alterados antes da Fase 9:
- Pacotes `xendroid.compose.*` e classes JNI em `emulator-core/`
- DataStores / SharedPreferences: `xendroid_prefs`, `xendroid_gamepad`, `xendroid_driver_manager`
- Marcadores e pastas internas: `xendroid-installation.json`, `xendroid-touch-layout`, `xendroid-data-bundle`, `.xendroid-trash/content`, `.xendroid-trash/profiles`, `.xendroid-` (`UserDataFiles.PRIVATE_PREFIX`)
- `DocumentsProvider`: `xendroid:games`, `xendroid:game:`
- Intent actions: `xendroid.intent.action.xendroid` (manter alias para frontends), `RELAUNCH_GAME`, `ZAR_COMPRESS_*`
- Updater: prefixos legados `XenDroid_Release_` e `XenDroid-`
- Workflows `.github/workflows/XenDroid.yml` → `Xenolith.yml` e propriedades Gradle `xendroid*`

---

## 2. Inventário Completo de Telas, Secções e Opções da UI

Legenda de origem: **Xenolith** (`dev.dfd.x360.*`) · **Xendroid+** (`xendroid.compose.*`) · **Híbrida** (usa wrapper `XdShell`/`XdControls`).

| Tela / Secção | Arquivo(s) principal(is) | Origem | Função | Proposta | Motivo & Impacto de Remoção |
|---|---|---|---|---|---|
| **Home / Biblioteca** | `dev/dfd/x360/home/HomeScreen.kt`, `Showcase.kt`, `HomeModel.kt`, `Covers.kt` + `ui/library/GameLibraryViewModel.kt` | **Xenolith** | Vitrine principal de jogos, busca, filtros, favoritos, recentes, iniciar jogo | **Já é Xenolith** *(remover tags de compatibilidade + ajustar adaptativo Fases 6–7)* | Padrão visual de referência; remover apenas `status?.let { Tag(...) }` de `HomeScreen.kt`. |
| **Boas-vindas / 1º arranque** | `dev/dfd/x360/welcome/Welcome.kt` + `ui/library/FirstRunAssistant.kt`, `FirstRun.kt` | **Híbrida** | Escolha de pasta de jogos / armazenamento no primeiro uso | **Manter e redesenhar** *(remover escolha Jogador/Dev na Fase 3)* | Essencial; remover pergunta de `UiMode` e manter fluxo limpo do `Welcome.kt`. |
| **Intro / Marca** | `dev/dfd/x360/brand/Brand.kt`, `Intro.kt` | **Xenolith** | Emblema e animação de entrada do Xenolith | **Já é Xenolith** | Usar `Emblem` no lugar de `XdLogo` em todo o app. |
| **Temas / LookPicker** | `dev/dfd/x360/ui/LookPicker.kt`, `look/*` | **Xenolith** | Estilos (`NEXUS`/`DYNAMIC`/`SOLID`), brilho, glass, AMOLED, wallpapers, sons | **Já é Xenolith** *(expandir cor personalizada na Fase 5)* | Padrão visual de referência. |
| **Detalhes do jogo (`Routes.GAME`)** | `ui/game/GameScreen.kt`, `GameCards.kt`, `LaunchSheet.kt` | **Xendroid+** | Ficha do jogo: jogar, capa, tempo de jogo, saves, patches, conteúdo, atalhos, configs por jogo | **Manter e redesenhar no estilo Xenolith** *(remover cartão de avaliação de compatibilidade e catálogo remoto)* | Essencial; hoje usa `XdCard`/`XdSectionedScreen`. |
| **Configurações Globais (`Routes.SETTINGS`)** | `ui/settings/SettingsScreen.kt`, `XdSettings.kt`, `SettingRows.kt`, `AppRows.kt`, `XdDataCards.kt` | **Híbrida** (`XdSectionedScreen` + blocos `XTitle`/`XRow`) | Gráficos, Aparência, Sistema/Idioma, Dados/Pastas, Controles, Drivers, Interface, Atualizações, Diagnóstico, Sobre | **Manter e redesenhar no estilo Xenolith** *(remover Comunidade, Sugestões pós-sessão, Seletor de nível/modo; adotar 2 colunas no tablet Fase 7 e Opções avançadas Fase 3)* | Core do app; depende de `SettingsViewModel` e `SettingsSchema`. |
| **Configurações por Jogo (`Routes.PER_GAME_SETTINGS`)** | `ui/settings/PerGameSettingsScreen.kt` | **Xendroid+** | Sobrescrever opções do core por título | **Manter e redesenhar no estilo Xenolith** *(Fase 4)* | Essencial; ainda 100% visual Xendroid+. |
| **Drivers GPU (`Routes.DRIVERS`)** | `ui/drivers/DriversScreen.kt` + `dev/dfd/x360/drivers/*` + `ui/settings/DriverPicker.kt` | **Híbrida** | Instalar/trocar Turnip/Mesa/drivers customizados, driver por jogo, flags Turnip | **Manter e redesenhar no estilo Xenolith** | Essencial em Android Vulkan. |
| **Controles (`Routes.CONTROLS`, `KEYMAP`, `GAMEPAD_EDITOR`)** | `ui/controls/ControlsScreen.kt`, `InputDevices.kt`, `TouchOptions.kt`, `ui/keymap/*`, `gamepad/GamepadEditorScreen.kt`, `dev/dfd/x360/controls/*` | **Híbrida** | Controles físicos, remapeamento, editor de layout de toque, macros, skin, giroscópio, vibração | **Manter e redesenhar no estilo Xenolith** | Essencial; migrar `ControlsScreen`, `KeymapScreen` e `GamepadEditorScreen` para `Kit`. |
| **Perfis Xbox (`Routes.PROFILES`)** | `ui/profile/ProfilesScreen.kt`, `ProfileManagerViewModel.kt` + `dev/dfd/x360/profile/GamerCard.kt` | **Híbrida** | Criar/editar/trocar perfil Xbox, gamertag, avatar, lixeira de perfis | **Manter e redesenhar no estilo Xenolith** | Essencial para saves e login dos jogos. |
| **Saves (`Routes.SAVES`)** | `ui/saves/SaveManagerScreen.kt`, `SaveManagerViewModel.kt`, `saves/*` | **Xendroid+** | Backup, restauração, sincronização e lixeira de saves por jogo | **Manter e redesenhar no estilo Xenolith** | Essencial. |
| **Conteúdo / DLC / Title Updates (`Routes.CONTENT`, `CONTENT_MANAGER`, `INSTALL_CONTENT`)** | `ui/content/*` | **Xendroid+** | Instalar e gerenciar DLCs, Title Updates e arquivos STFS | **Manter e redesenhar no estilo Xenolith** | Essencial. |
| **Patches de Jogos (`Routes.GAME_PATCHES`)** | `ui/patches/GamePatchesScreen.kt`, `patches/*` | **Xendroid+** | Ativar/desativar patches do Xenia Canary (60 fps, widescreen, fixes) | **Manter e redesenhar no estilo Xenolith** | Essencial. |
| **Pastas de Jogos & Explorador (`Routes.GAME_FOLDERS`)** | `ui/library/GameFoldersScreen.kt`, `FolderBrowserScreen.kt`, `MissingGamesScreen.kt`, `NoVulkanScreen.kt`, `PlayAsDialog.kt` | **Xendroid+** | Gerenciar pastas SAF / All Files Access, jogos ausentes, aviso sem Vulkan, diálogo "Jogar como" | **Manter e redesenhar no estilo Xenolith** | Essencial. |
| **Menu In-Game & Telas de Jogo** | `ui/ingame/InGameMenu.kt`, `GameLoadingScreen.kt`, `LaunchFailureScreen.kt`, `PerformancePanelText.kt`, `ui/disc/DiscSwapPanel.kt`, `ui/keyboard/GuestKeyboardPanel.kt`, `ui/messagebox/GuestMessageBoxPanel.kt` | **Xendroid+** | Overlay pausável durante o jogo, troca de disco, teclado virtual do Xbox, caixas de diálogo do guest | **Manter e redesenhar no estilo Xenolith** *(remover entrada `PHONE_CONTROLLERS` e `UiModeStore`)* | Essencial. |
| **Diagnóstico (`Routes.DIAGNOSTICS`)** | `ui/diagnostics/DiagnosticsScreen.kt`, `DiagnosticsSessions.kt` | **Xendroid+** | Visualizar/exportar/compartilhar logs sanitizados (`xe.log`, `logcat`, `exit-info`) | **Manter e redesenhar no estilo Xenolith** | Essencial para depuração de crashes e bugs. |
| **Atualizações do App (`Routes.UPDATES`)** | `updater/UpdateScreen.kt`, `updater.kt`, `ReleaseFeed.kt`, `UpdateInstaller.kt` | **Xendroid+** | Verificar/baixar/instalar novas versões do `dfdx047/Xenolith` | **Manter e redesenhar no estilo Xenolith** | Essencial para atualizar `0.1-beta → 0.2+`. |
| **Sobre (`Routes.ABOUT`)** | `ui/about/AboutScreen.kt`, `DeviceInfo.kt`, `CoreReport.kt` | **Xendroid+** | Versão, info do aparelho/Vulkan, créditos e licenças | **Manter e redesenhar no estilo Xenolith** *(remover `XdLogo` e `phforner0` como autor; manter Créditos + Licenças)* | Essencial (obrigação legal AGPL-3.0 + info de hardware). |
| **Celular como Controle (`Routes.PHONE_CONTROLLER`)** | `companion/*`, `ui/companion/*`, `ui/ingame/PhoneControllersText.kt` | **Xendroid+** | Usar outro celular via Wi-Fi/Bluetooth como controle | **Remover (Decidido — item 3.1)** | Não essencial; ver impacto detalhado no item 3.1. |
| **Comunidade (`Ids.COMMUNITY`)** | `community/*`, `ui/settings/CommunityConfigsSection.kt`, `SettingsScreen.kt` | **Xendroid+** | Enviar/baixar configs de um servidor comunitário inexistente (`COMMUNITY_URL=""`) | **Remover (Decidido — item 3.2)** | Morto por padrão e herança do Xendroid+; ver item 3.2. |
| **Sugestões pós-sessão ("Como foi [jogo]")** | `sessions/SessionAdvice.kt`, `ui/advice/SessionAdviceHost.kt`, `strings_advice.xml` | **Xendroid+** | Modal intrusivo ao sair de um jogo sugerindo alterar configs | **Remover (Decidido — item 3.3)** | Intrusivo; ver item 3.3. |
| **Avaliação de compatibilidade do usuário** | `compatibility/CompatibilityStore.kt`, `GameCards.kt`, `GameScreen.kt`, tags na `HomeScreen.kt` | **Xendroid+** | Usuário classificar jogo (Jogável/In-game/etc.) + etiquetas na Home | **Remover (Decidido — item 3.4)** | Etiquetas da Home dependem 100% disso (ver análise no item 3.4). |
| **Catálogo remoto de compatibilidade** | `compatibility/CompatCatalog*.kt`, `CatalogHttp.kt`, `CATALOG_URL` | **Xendroid+** | Baixar JSON assinado de compatibilidade externa (`CATALOG_URL=""`) | **Para decidir (item 4.10 — proposta: Remover)** | Desligado (`""`) e acoplado ao sistema de compatibilidade removido. |
| **Perfis recomendados por jogo (`recommended.json`)** | `compatibility/SettingsProfiles.kt`, `SettingsProfileStore.kt`, `ui/settings/RecommendedProfilesSection.kt` | **Xendroid+** (usado pelo Xenolith!) | Aplica configurações verificadas por título/GPU (Forza Horizon, Space Marine Turnip v32, etc.) | **Para decidir (item 4.1 — proposta: Manter e redesenhar)** | **Ativamente usado pelos nossos fixes!** |
| **Comparador / Benchmark (`Routes.BENCHMARK`)** | `ui/benchmark/BenchmarkScreen.kt`, `BenchmarkTexts.kt`, `ui/design/XdCharts.kt` | **Xendroid+** | Comparar FPS/frametime A/B entre duas sessões salvas | **Para decidir (item 4.2)** | Extra herdado; ver prós/contras no item 4.2. |
| **Timeline & Relatório de Sessão** | `sessions/SessionRuns.kt`, `RunReport.kt`, `ui/library/RunTimelineDialog.kt`, `RunReportDialog.kt` | **Xendroid+** | Histórico de execuções, gráfico de timeline e exportação de relatório ZIP | **Para decidir (item 4.3)** | `SessionRuns` também alimenta tempo de jogo e último driver; ver item 4.3. |
| **Tela Dividida / Display Externo / Dashboard Secundário** | `core/ExternalGameDisplay.kt`, `core/DualScreenDashboard.kt`, `gamepad/SplitScreen.kt` | **Xendroid+** | Jogar na TV via USB-C; dashboard de telemetria em 2ª tela; modo dobrável | **Para decidir (item 4.4)** | Separar TV USB-C (muito útil) vs dashboard/dobráveis. |
| **Compressor ISO → ZAR no aparelho** | `ui/compress/GameCompressViewModel.kt`, `ZarCompressService.kt` | **Xendroid+** | Comprimir `.iso` em `.zar` em segundo plano | **Para decidir (item 4.5 — proposta: Manter e redesenhar)** | Muito útil no celular (economiza GB). |
| **Pacote de Dados (Backup/Restore de Configs)** | `bundle/DataBundle.kt`, `DataBundleIo.kt`, `ui/settings/DataBundleSection.kt` | **Xendroid+** | Exportar/importar configs globais/por jogo + layouts de toque em ZIP | **Para decidir (item 4.6 — proposta: Manter e redesenhar)** | Útil para migrar configs entre aparelhos. |
| **Testador de Controle (`Routes.CONTROLLER_TEST`)** | `ui/controllertest/ControllerTestScreen.kt`, `gamepad/ControllerTest.kt` | **Xendroid+** | Testar botões, analógicos, gatilhos e vibração do controle | **Para decidir (item 4.7 — proposta: Manter e redesenhar)** | Essencial para depurar controles Bluetooth/USB. |
| **Gravador de Glitch (`Back+Start` 6s)** | `core/GlitchRecorder.kt` | **Xendroid+** | Congela últimos 6s de telemetria em JSON ao segurar `Back+Start` | **Para decidir (item 4.8)** | Ferramenta interna de diagnóstico sem UI própria. |
| **Tela "Live" (Conquistas/Amigos — Em breve)** | `dev/dfd/x360/live/LiveScreen.kt`, `Routes.LIVE` | **Xenolith** | Tela placeholder estática com "0 conquistas / 0 amigos / Em breve" | **Para decidir (item 4.9 — proposta: Remover até existir backend)** | Hoje não tem funcionalidade real. |
| **Design System legado (`ui/design/*`)** | `XdShell`, `XdTheme`, `XdControls`, `XdBlocks`, `XdSheet`, `XdIcons`, `XdLogo`, `XdCharts`, `XdCover`, `XdInput` | **Xendroid+** | Componentes visuais antigos do Xendroid+ | **Substituir visualmente por `dev.dfd.x360.ui.Kit` + `LookColors` (Fase 2)** | Remover `XdLogo` imediatamente; migrar todas as telas para tokens/componentes Xenolith. |

---

## 3. Itens Já Decididos para Remoção Completa (Execução na Fase 2)

### 3.1 Celular como Controle (Companion)
- **Arquivos a remover:**
  - Todo o diretório `app/src/main/java/xendroid/compose/companion/` (`CompanionBluetooth.kt`, `CompanionClient.kt`, `CompanionHost.kt`, `CompanionHostControl.kt`, `CompanionNetwork.kt`, `CompanionPad.kt`, `CompanionProtocol.kt`, `CompanionRumble.kt`)
  - `ui/companion/PhoneControllerScreen.kt`, `ui/companion/PhoneControllerViewModel.kt`
  - `ui/ingame/PhoneControllersText.kt`
- **Referências / chamadas a limpar:**
  - `ui/AppNavHost.kt`: remover `Routes.PHONE_CONTROLLER` e `composable(Routes.PHONE_CONTROLLER)`
  - `ui/controls/ControlsScreen.kt` e `ui/library/GameLibraryScreen.kt`: remover atalhos/botões que navegam para `PHONE_CONTROLLER`
  - `EmulatorHostActivity.kt`: remover inicialização/fechamento de `CompanionHost` / `CompanionHostControl` e encaminhamento de rumble/inputs de companion
  - `ui/ingame/InGameMenu.kt` & `ui/ingame/InGameMenuState.kt`: remover `InGameAction.PHONE_CONTROLLERS` e card de controles por celular
- **Permissões no `AndroidManifest.xml`:**
  - **REMOVER:** `android.permission.BLUETOOTH` (`maxSdkVersion="30"`) e `android.permission.BLUETOOTH_CONNECT` — **verificado:** nenhuma outra funcionalidade usa Bluetooth RFCOMM (controles Bluetooth padrão usam `InputDevice` do Android, sem permissão Bluetooth!).
  - **MANTER:** `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` e `CHANGE_WIFI_MULTICAST_STATE` (usados por System Link, download de drivers, updater e metadados `x360db`).
- **Strings a remover (nas 3 línguas):** todas as chaves `pc_*` em `values*/strings.xml` e referências em `strings_controls.xml`/`strings_game.xml`/`strings_xd.xml`.
- **Migração de limpeza no arranque:** apagar `SharedPreferences("phone_controller")`.
- **Testes a remover / atualizar:**
  - Remover 7 testes unitários: `app/src/test/java/xendroid/compose/companion/*Test.kt`
  - Atualizar `InGameMenuStateTest.kt` e fixtures `testUitest` (`Ajustes1Shots.kt`, `Ajustes2Shots.kt`, `Lote3Shots.kt`, `SampleMenu.kt`).

### 3.2 Comunidade (Community Configs)
- **Arquivos a remover:**
  - Todo o diretório `app/src/main/java/xendroid/compose/community/` (`CommunityClient.kt`, `CommunityConfigs.kt`, `CommunityService.kt`, `CommunityStore.kt`)
  - `ui/settings/CommunityConfigsSection.kt`
- **Referências / chamadas a limpar:**
  - `AppContainer.kt`: remover `communityService` e `CommunityStore`
  - `ui/settings/SettingsScreen.kt`: remover `Ids.COMMUNITY`, `CommunityBody()`, ordem/seção
  - `settings/GameSettingsViewModel.kt`, `ui/settings/PerGameSettingsScreen.kt`, `ui/game/GameScreen.kt`: remover `draftShare`, `share`, estado e secção de comunidade
  - `app/build.gradle`: remover `BuildConfig.COMMUNITY_URL` (`xendroidCommunityUrl`)
- **Strings a remover (nas 3 línguas):** `xd_set_community*` e chaves `comm_*` / comunidade.
- **Migração de limpeza no arranque:** apagar diretório `<internal_data_dir>/community/` se existir.
- **Testes a remover:** `app/src/test/java/xendroid/compose/community/*Test.kt` (4 arquivos).

### 3.3 Cartão de Fim de Sessão ("Como foi [jogo]")
- **Arquivos a remover:**
  - `sessions/SessionAdvice.kt`
  - `ui/advice/SessionAdviceHost.kt`
  - `res/values/strings_advice.xml`, `res/values-pt/strings_advice.xml`, `res/values-es/strings_advice.xml`
- **Referências / chamadas a limpar:**
  - `ui/AppNavHost.kt`: remover chamada de `SessionAdviceHost(...)`
  - `ui/settings/SettingsScreen.kt` (L226) e `ui/settings/AppRows.kt`: remover `SessionAdviceOption()` em Configurações → Interface
- **Migração de limpeza no arranque:** apagar `SharedPreferences("session_advice")`.
- **Testes a remover / atualizar:** remover `app/src/test/java/xendroid/compose/sessions/SessionAdviceTest.kt` e atualizar `testUitest/screens/Ajustes2Shots.kt`.

### 3.4 Avaliação de Compatibilidade feita pelo Usuário (+ Análise das Etiquetas da Home!)
- **Descoberta importante sobre as etiquetas da Home (Jogável, In-game, Intro, Boots, Nothing):**
  - Verificamos `HomeScreen.kt:371,405`, `LibraryModel.kt:24,30` e `GameLibraryViewModel.kt:131–172`.
  - As etiquetas de estado exibidas nos cards da Home vêm **100% do `CompatibilityStore`** (avaliações manuais salvas localmente pelo próprio usuário em `<internal_data_dir>/compatibility/`). **Não existe nenhuma fonte offline/embutida alimentando essas etiquetas** (e `CompatCatalogStore` também é remoto e está desligado com `CATALOG_URL = ""`).
  - **Portanto, seguindo sua regra:** removeremos tanto a avaliação do usuário quanto as etiquetas de compatibilidade da Home!
- **Arquivos/código a remover:**
  - `compatibility/CompatibilityStore.kt`
  - `ui/game/GameCards.kt`: remover bloco de avaliação (`xd_compat_not_rated`, `xd_compat_rate`, `xd_compat_rate_again`, `xd_compat_build`)
  - `ui/game/GameScreen.kt`: remover item de menu `xd_game_rate` e diálogo de avaliação
  - `dev/dfd/x360/home/HomeScreen.kt`: remover `val status = h.data.status(game)`, o `Tag(compatStatusText(...))` e `toneOf(...)`
  - `ui/library/GameLibraryViewModel.kt`, `LibraryModel.kt`, `GameLibraryScreen.kt`, `GameActions.kt`: remover `_compat`, `rateCompatibility()`, `compatStatusText()`, `CompatTone`
  - `ui/design/XdTheme.kt` / `XdBlocks.kt`: remover `CompatTone` / pill de compatibilidade
  - `bundle/DataBundleIo.kt` & `sessions/RunReport.kt`: remover dependência de `CompatibilityStore` (mantendo compatibilidade de leitura caso um bundle antigo contenha o arquivo `compatibility.json`, simplesmente ignorando-o!)
- **Strings a remover (nas 3 línguas):** `xd_game_rate`, `xd_compat_*`, `compat_nothing`, `compat_boots`, `compat_intro`, `compat_in_game`, `compat_playable`.
- **Migração de limpeza no arranque:** apagar diretório `<internal_data_dir>/compatibility/` (e `<internal_data_dir>/compat-catalog/` se item 4.10 for aprovado).
- **Testes a remover / atualizar:** remover `CompatibilityStoreTest.kt`; atualizar `DataBundleTest.kt`, `RunReportTest.kt`, `LibraryDataTest.kt`, `testUitest/shots/Fixture.kt`.

---

## 4. PARA SUA APROVAÇÃO — Funções Extras Herdadas (Decidir antes da Fase 2)

Marque **Manter** ou **Remover** para cada item abaixo (já incluí minha recomendação técnica):

| # | Recurso | Arquivos envolvidos | O que faz hoje | Proposta | Justificativa & Impacto |
|---|---|---|---|---|---|
| **4.1** | **Perfis recomendados por jogo (`recommended.json`)** | `compatibility/SettingsProfiles.kt`, `SettingsProfileStore.kt`, `ui/settings/RecommendedProfilesSection.kt`, `app/src/main/assets/recommended.json` | Aplica/sugere configs otimizadas por jogo/GPU (ex.: Forza Horizon, Space Marine Turnip v32, AC Brotherhood, Gears Judgment) | **MANTER e redesenhar** | Já carrega nossos próprios perfis validados em hardware real! Não depende de internet nem comunidade. Só trocar o texto `"Xendroid+"` em `SettingsProfiles.kt:288`. |
| **4.2** | **Comparador / Benchmark A/B (`Routes.BENCHMARK`)** | `ui/benchmark/BenchmarkScreen.kt`, `BenchmarkTexts.kt`, `ui/design/XdCharts.kt` | Compara duas execuções salvas lado a lado (FPS médio, 1% low, frametime, driver, temperatura) | **REMOVER** *(ou manter em Diagnóstico)* | Recurso nichado de desenvolvimento herdado do Xendroid+; ocupa `XdCharts` e aba em Diagnóstico. Se você usa para gravar testes A/B no celular, mantemos; se faz testes via ADB/PC, remover simplifica bastante a UI. |
| **4.3** | **Timeline & Relatório ZIP de Sessão (`RunTimelineDialog`, `RunReportDialog`, `RunReport`)** | `ui/library/RunTimelineDialog.kt`, `ui/library/RunReportDialog.kt`, `sessions/RunReport.kt`, `sessions/SessionRuns.kt` | Mostra gráfico temporal de cada sessão e exporta `run-*.zip`. *(Nota: `SessionRuns` também guarda o **tempo de jogo** e **último driver** exibidos na Home!)* | **MANTER `SessionRuns` (tempo de jogo + diagnóstico); REMOVER `RunTimelineDialog` e `RunReportDialog`?** | Mantendo só `SessionRuns` nos bastidores, a Home continua mostrando "Tempo de jogo" e "Jogado há X h", e o Diagnóstico continua exportando logs limpos — sem dialogs complexos cheios de gráficos legados na ficha do jogo. |
| **4.4** | **Display Externo (TV USB-C), Dashboard Secundário & Dobráveis (`SplitScreen`)** | `core/ExternalGameDisplay.kt`, `core/DualScreenDashboard.kt`, `gamepad/SplitScreen.kt` | (a) Joga o vídeo na TV/monitor USB-C deixando controles no celular; (b) desenha dashboard de FPS/conquistas na 2ª tela; (c) modo mesa para dobráveis (`androidx.window`) | **MANTER `ExternalGameDisplay` (TV USB-C); REMOVER `DualScreenDashboard` e `SplitScreen`?** | Saída HDMI/USB-C para TV é excelente em Odin/RP5/tablet; já o `DualScreenDashboard` (Canvas customizado) e `SplitScreen` (dobráveis) são extras raramente usados. |
| **4.5** | **Compressor ISO → ZAR no aparelho** | `ui/compress/GameCompressViewModel.kt`, `ZarCompressService.kt` + permissões `FOREGROUND_SERVICE*` | Converte `.iso` pesados em `.zar` compactados direto no celular em segundo plano | **MANTER e redesenhar** | Recurso muito prático para o usuário final economizar espaço no Android. |
| **4.6** | **Backup/Exportação de Configurações (`DataBundle`)** | `bundle/DataBundle.kt`, `DataBundleIo.kt`, `ui/settings/DataBundleSection.kt` | Exporta e importa todas as configurações globais, por jogo e layouts de toque num único `.zip` | **MANTER e redesenhar** | Muito útil ao trocar de aparelho ou testar builds; zero dependência externa. |
| **4.7** | **Testador de Controle (`Routes.CONTROLLER_TEST`)** | `ui/controllertest/ControllerTestScreen.kt`, `gamepad/ControllerTest.kt` | Tela visual que mostra em tempo real cada botão, analógico, gatilho e motor de vibração | **MANTER e redesenhar** | Essencial para usuário verificar controles Bluetooth/USB e portáteis. |
| **4.8** | **Gravador de Glitch (`Back + Start` 6s)** | `core/GlitchRecorder.kt` (acionado em `EmulatorHostActivity.kt`) | Segurar `Back + Start` por 6s salva os últimos 6s de telemetria em JSON em `filesDir/glitch_reports/` | **REMOVER** | Ferramenta interna de depuração do Xendroid+ sem tela na UI e que intercepta o combo `Back + Start`. |
| **4.9** | **Tela "Live" (`dev.dfd.x360.live.LiveScreen`, `Routes.LIVE`)** | `dev/dfd/x360/live/LiveScreen.kt` | Tela placeholder nativa mostrando "0 conquistas · 0 amigos · Em breve" | **REMOVER (por enquanto)** | Não tem funcionalidade real hoje e pode confundir o usuário na beta; fácil de recriar quando houver conquistas/rede reais. |
| **4.10** | **Catálogo Remoto de Compatibilidade (`CompatCatalog`)** | `compatibility/CompatCatalog.kt`, `CompatCatalogStore.kt`, `CatalogHttp.kt`, `BuildConfig.CATALOG_URL`/`CATALOG_KEYS` | Baixa lista remota assinada de status de compatibilidade (desligado: `""`) | **REMOVER** | Inútil sem servidor externo e ligado diretamente ao item 3.4 já decidido para remoção. |
| **4.11** | **Fixar opções favoritas (`PinnedSettings`) & Visualizador TOML bruto (`GlobalTomlSheet`)** | `settings/SettingCatalog.kt` (`PinnedSettings`), `ui/settings/SettingsScreen.kt` (`GlobalTomlSheet`, `XdToml`) | Permite "fixar" opções no topo e inspecionar/copiar o arquivo TOML gerado | **REMOVER `PinnedSettings`; MANTER `TOML` dentro de Opções avançadas / Diagnóstico** | Com o novo modelo limpo de Essenciais + "Opções avançadas" (Fase 3), `PinnedSettings` vira ruído visual; já copiar o TOML é útil para suporte/relato de bugs. |

---

## 5. Medições Reais de Tela do Tablet (Fase 7 — Já Coletadas via ADB)

Medido diretamente no **OnePlus Pad 2 (`OPD2403`, serial `35c710e6`)**:
- **Resolução física (`wm size`):** `2120 × 3000 px` (proporção exata **7:5**, 144 Hz suportado)
- **Densidade (`wm density`):** física `420 dpi` · **ativa (`Override density`): `356 dpi`** (`scale = 2.225`)
- **Dimensões reais em `dp` (na densidade ativa `356 dpi`):**
  - **Retrato:** **`952,8 dp` de largura × `1348,3 dp` de altura** → Window Size Class **Expandido (> 840 dp)**!
  - **Paisagem:** **`1348,3 dp` de largura × `952,8 dp` de altura** → Window Size Class **Expandido (> 840 dp)**!
- **Dimensões em `dp` na densidade física `420 dpi` (`scale = 2.625`):**
  - **Retrato:** **`807,6 dp` × `1142,9 dp`** (Médio-Expandido, já acima de 600 dp!)
  - **Paisagem:** **`1142,9 dp` × `807,6 dp`** (Expandido)

> **Conclusão para Fases 6 e 7:** No OnePlus Pad 2, **tanto em retrato quanto em paisagem** a largura supera `800–950 dp`, confirmando que toda decisão de layout (navegação lateral, configurações em duas colunas list-detail, colunas da biblioteca, largura máxima de leitura ~720–840 dp centralizada) deve ser guiada exclusivamente por **`maxWidth` em `dp`** — nunca por orientação.

---

## 6. Resumo Final de Conclusão (Fases 1–9)

Todas as 9 fases do redesenho de UI e migração de identidade do **Xenolith** foram concluídas na branch `ui-overhaul`, preservando `applicationId = "dev.dfd.xenolith"` e a chave `keystore/xenolith-release.jks` (atualização direta sobre a `v0.1-beta` confirmada).

- **Fase 1 (`539b0e433`):** Auditoria completa de identidade, telas, opções, recursos extras e medições reais de tela no OnePlus Pad 2.
- **Fase 2 (`480d2344e`):** Remoção dos extras decididos do Xendroid+ (Companion/Celular como Controle, Comunidade, Sugestões pós-sessão, Avaliação/catálogo remoto e etiquetas de compatibilidade da Home, PinnedSettings, RunTimelineDialog/RunReportDialog, DualScreenDashboard/SplitScreen e GlitchRecorder) + unificação visual para o sistema de design do Xenolith (`Kit`, `LookColors`, `Emblem`, créditos próprios e `licenses.html`).
- **Fase 3 (`b689d3236`):** Reorganização de Configurações Globais com seções colapsáveis de **Opções avançadas** e **Internos do emulador**, reduzindo ruído nas telas principais.
- **Fase 4 (`1e02e8a43`):** Redesenho completo da `PerGameSettingsScreen` e fluxos associados no padrão Xenolith.
- **Fase 5 (`788310a9c`):** Seletor manual de cores do tema e reforço de contraste WCAG AA na UI adaptativa.
- **Fase 6 (`68b497227`):** Correções de `XOptionRow` e escalonamento em retrato para telas menores e fontes grandes; verificado ao vivo no **POCO X6 Pro (`192.168.1.212:5555`)** em `480 dpi` / `font_scale 1.0` e `560 dpi` / `font_scale 1.3` (restaurado ao normal após o teste).
- **Fase 7 (`6286048aa`):** Layout de tablet guiado exclusivamente por largura (`maxWidth >= 600.dp` para `NavigationRail`, `>= 700.dp` para duas colunas list-detail e `HubSplitDetail`, grade adaptativa na Home); verificado ao vivo no **OnePlus Pad 2 (`35c710e6`)** em 7:5 retrato (`2120×3000`), 7:5 paisagem (`3000×2120`) e 16:10 simulado (`1600×2560`), restaurado ao padrão após o teste.
- **Fase 8 (`d1ad8d79d`):** Criação de `strings_options.xml` em EN, PT e ES (400 strings por idioma cobrindo as 195 opções do `SettingsSchema` + 5 opções do app, `opt_*_summary` ≤ 90 caracteres sem emojis e `opt_*_help` expandido via botão `?`), com validação em `OptionStringsTest`.
- **Fase 9 (commit final desta entrega):** Renomeação interna de pacotes, JNI/C++, CMake, manifestos, temas (`Theme.Xenolith*`), flags, workflows e testes para `dev.dfd.xenolith.*`, com `XenolithDataMigration` mantendo compatibilidade com dados da `v0.1-beta`.
  - **Verificações executadas após as últimas alterações:**
    - `python3 tools/check-jni.py` → `98 Java natives, 97 registrations, 2 exported symbols: consistent`
    - `bash gradlew :app:assembleRelease` (R8 + CMake `RelWithDebInfo`) → `BUILD SUCCESSFUL`
    - `python3 tools/check-apk.py app/build/outputs/apk/release/app-release.apk` → `933 entries, core arm64 with JNI_OnLoad, signed, 11 license texts, no proprietary or private data`
    - `bash gradlew :app:testDebugUnitTest :app:compileUitestUnitTestKotlin` → `BUILD SUCCESSFUL`
    - Teste ao vivo do APK Release (R8) no **Odin 3 (`192.168.1.203:5555`)**: `MainActivity` (`FirstRunAssistant`) e boot de `Terraria` no processo `:emu` (`EmulatorHostActivity` via `dev.dfd.xenolith.action.LAUNCH_GAME`) com `xenolith_native`, `AdrenoVK-0`, áudio `AUDIO_USAGE_GAME` e **zero** `UnsatisfiedLinkError`, `ClassNotFoundException`, `NoSuchMethodError` ou `FATAL EXCEPTION`.
    - Assinatura verificada via `apksigner verify --print-certs`: SHA-256 idêntico (`e589aa44f49485dabacfdca62fb33bb460921c6b8fb67c91f92eec937798c56a`) entre `APK/versao-jogavel/Xenolith-v0.1-beta.apk` e `APK/teste/xenolith-ui-overhaul-release.apk`.

---

## 7. Estrutura de Pacotes Atual

- **`dev.dfd.xenolith.*` (`app/`):** Pacote principal do aplicativo (Application `XenolithApp`, `MainActivity`, `EmulatorHostActivity`, `XenolithDataMigration`, dados, drivers, saves, perfis, configurações, UI migrada e testes unitários/`uitest`/`androidTest`).
- **`dev.dfd.xenolith.core` (`emulator-core/`):** Namespace do módulo nativo (`Emulator`, bindings JNI em `xenolith.cpp` / `xenolith_emu.{cpp,h}` / `emulator_xenolith.{cpp,h}` / `xe_system_xenolith.cpp`, shader `xenolith_color_filter.comp` e `consumer-rules.pro`).
- **`dev.dfd.x360.*` (`app/`):** Preservado intencionalmente como a camada de identidade visual e UI nativa do Xenolith (`Kit`, `LookTheme`/`LookColors`/`Surfaces`, `Brand`/`Intro`/`Emblem`, `HomeScreen`/`Showcase`/`Covers`, `GamerCard`, `Drivers`, `Controls`/`Macros`, `LiveScreen`).

---

## 8. Pendências Registradas

- **`LiveScreen` (`dev.dfd.x360.live.LiveScreen` / `Routes.LIVE`):** Mantida intencionalmente por decisão do usuário para ser concluída em etapa futura.

---

## 9. Explicações a Confirmar (Cvars Avançados do Core)

As descrições/ajudas localizadas dos 9 cvars técnicos listados abaixo foram redigidas a partir dos nomes e contexto do Xenia Canary, e convém confirmar seu comportamento exato no runtime Android caso venham a ganhar destaque fora da seção colapsável de internos:

1. `staging_mode`
2. `kernel_pix`
3. `kernel_cert_monitor`
4. `kernel_debug_monitor`
5. `break_condition_truncate`
6. `mmap_address_high`
7. `writable_executable_memory`
8. `ignore_offset_for_ranged_allocations`
9. `execute_unclipped_draw_vs_on_cpu_for_psi_render_backend`

---

## 10. Auditoria Final de Ocorrências Residuais de `xendroid`

Após a Fase 9, toda referência restante a `xendroid` no código-fonte de produção é estritamente intencional e documentada:

- **Atribuição e licenças:** `app/src/main/assets/licenses.html`, `values*/strings_system.xml` (`xd_ab_credits_line`) e `README.md` (créditos ao Xenia, XenDroid / rfandango e Xendroid+ / phforner0).
- **Migração única e retrocompatibilidade de dados (`v0.1-beta` → atual):**
  - `XenolithDataMigration.kt`: migra SharedPreferences (`xendroid_driver_manager` → `xenolith_driver_manager`), DataStores (`xendroid_prefs` → `xenolith_prefs`, `xendroid_gamepad` → `xenolith_gamepad`) e `xendroid-installation.json` → `xenolith-installation.json`.
  - Leitores retrocompatíveis que aceitam arquivos antigos e passam a gravar no novo formato `xenolith`: `InstalledDrivers.kt`, `DriverPackageInstaller.kt`, `LayoutPresets.kt` (`xendroid-touch-layout`), `DataBundle.kt` (`xendroid-data-bundle`), `SettingsProfiles.kt`, `BackupSync.kt` (`xendroid-saves-`), `UserDataFiles.kt` (prefixo `.xendroid-`), `KeymapStore.kt` e `DocumentsProvider.kt` (IDs legados `xendroid:games` / `xendroid:game:`).
- **Alias de Intent para frontends externos:** `AndroidManifest.xml` mantém `xendroid.intent.action.xendroid` no `EmulatorHostActivity` ao lado da nova action `dev.dfd.xenolith.action.LAUNCH_GAME` para não quebrar launchers de terceiros já configurados.

---

## 11. Checklist Prioritário de Testes (Celular & Tablet)

### No Celular (ex.: POCO X6 Pro)
1. **Atualização por cima da `v0.1-beta`:** confirmar abertura sem perda de jogos, drivers instalados, saves, perfis ou layouts de toque (`XenolithDataMigration`).
2. **Retrato em escala 100% e 130%:** navegar por Home, Detalhes do jogo, Configurações Globais (Essenciais + expansão de **Opções avançadas**), Configurações por Jogo, Drivers e Controles validando ausência de cortes em `XOptionRow`, botões e modal de ajuda (`?`).
3. **Idiomas (PT-BR, EN, ES):** trocar idioma do app e checar resumos (≤ 90 caracteres) e textos do botão `?`.
4. **Tema manual + contraste:** testar cores personalizadas no `LookPicker` e legibilidade sobre fundos claros e escuros.

### No Tablet (ex.: OnePlus Pad 2 em 7:5 retrato e paisagem)
1. **Navegação e Shell (`XdShell`):** validar `NavigationRail` lateral em ambas as orientações (`>= 600.dp`).
2. **Home adaptativa:** conferir grade de capas, modo vitrine e busca sem desperdício de espaço ou cards esticados.
3. **Configurações em 2 colunas (`list-detail` ≥ `700.dp`):** checar painel mestre-detalhe em Configurações Globais, Drivers e Hub.
4. **Execução completa de jogo + Menu In-Game:** abrir um título em paisagem/retrato, acionar o menu in-game, testar troca de perfil/configs por jogo e saída limpa.

---

## 12. Segunda Rodada — Auditoria de "Todas as opções" e Eliminação de Repetições (Item 1)

### 12.1 Controles de App que estavam duplicados em "Todas as opções" (`Summary`)

| Opção / Bloco do `Summary` | Onde já aparecia antes | Destino único final |
|---|---|---|
| `InputModeOption` (Modo da interface) | Ajustes → Interface + `Todas as opções → Resumo` | **Ajustes → Interface** |
| `MenuButtonsOption` (Botões nos menus) | Ajustes → Interface + `Todas as opções → Resumo` | **Ajustes → Interface** |
| Cartão Resumo de Driver (`vulkan_lib_path`) | Área Drivers + `Todas as opções → Resumo` + `Driver e Vulkan` | **Drivers (GPU)** |
| Lista de jogos com ajustes próprios / Alterações globais (`TOML`) | `Todas as opções → Resumo` | Botão `TOML global` movido para **Ajustes → Diagnóstico e testes**; `Summary` removido |

### 12.2 Tabela Completa das 195 Opções do Núcleo em "Todas as opções"

| # | Chave (`Section\|name`) | Grupo antigo (`Todas as opções`) | Nível | Onde também aparecia antes | Página única de destino |
|---|---|---|---|---|---|
| 1 | `Vulkan|zerofg_mode` | `IMAGE` | Essencial | `Ajustes → Gráficos` | Ajustes → Gráficos (`Essencial`) |
| 2 | `Display|postprocess_scaling_and_sharpening` | `IMAGE` | Essencial | `Ajustes → Gráficos` | Ajustes → Gráficos (`Essencial`) |
| 3 | `GPU|draw_resolution_scale_x` | `IMAGE` | Essencial | `Ajustes → Gráficos` | Ajustes → Gráficos (`Essencial`) |
| 4 | `GPU|draw_resolution_scale_y` | `IMAGE` | Essencial | `Ajustes → Gráficos` | Ajustes → Gráficos (`Essencial`) |
| 5 | `GPU|anisotropic_override` | `IMAGE` | Essencial | `Ajustes → Gráficos` | Ajustes → Gráficos (`Essencial`) |
| 6 | `Display|postprocess_antialiasing` | `IMAGE` | Essencial | `Ajustes → Gráficos` | Ajustes → Gráficos (`Essencial`) |
| 7 | `Display|postprocess_dither` | `IMAGE` | Essencial | `Ajustes → Gráficos` | Ajustes → Gráficos (`Essencial`) |
| 8 | `Display|present_letterbox` | `IMAGE` | Essencial | `Ajustes → Gráficos` | Ajustes → Gráficos (`Essencial`) |
| 9 | `Console|widescreen` | `IMAGE` | Essencial | `Ajustes → Gráficos` | Ajustes → Gráficos (`Essencial`) |
| 10 | `Console|internal_display_resolution` | `IMAGE` | Essencial | `Ajustes → Gráficos` | Ajustes → Gráficos (`Essencial`) |
| 11 | `Video|internal_display_resolution_x` | `IMAGE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 12 | `Video|internal_display_resolution_y` | `IMAGE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 13 | `GPU|draw_resolution_scale_threshold` | `IMAGE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 14 | `Display|postprocess_ffx_cas_additional_sharpness` | `IMAGE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 15 | `Display|postprocess_ffx_fsr_sharpness_reduction` | `IMAGE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 16 | `Display|postprocess_ffx_fsr_max_upsampling_passes` | `IMAGE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 17 | `Kernel|kernel_display_gamma_type` | `IMAGE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 18 | `Kernel|kernel_display_gamma_power` | `IMAGE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 19 | `Display|present_safe_area_x` | `IMAGE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 20 | `Display|present_safe_area_y` | `IMAGE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 21 | `GPU|draw_resolution_scaled_texture_offsets` | `IMAGE` | Interno | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 22 | `GPU|resolve_resolution_scale_fill_half_pixel_offset` | `IMAGE` | Interno | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 23 | `Display|present_render_pass_clear` | `IMAGE` | Interno | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 24 | `GPU|framerate_limit` | `PERFORMANCE` | Essencial | `Ajustes → Gráficos` | Ajustes → Gráficos (`Essencial`) |
| 25 | `GPU|guest_display_refresh_cap` | `PERFORMANCE` | Essencial | `Ajustes → Gráficos` | Ajustes → Gráficos (`Essencial`) |
| 26 | `GPU|async_shader_compilation` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 27 | `GPU|async_shader_vs_interpreter` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 28 | `GPU|async_shader_skip_draws` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 29 | `GPU|pipeline_storage_precreate` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 30 | `GPU|store_shaders` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 31 | `Kernel|precise_guest_delays` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 32 | `APU|apu_performance_hint` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 33 | `Vulkan|adrenotools_force_max_clocks` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 34 | `Vulkan|adrenotools_turbo_reassert_seconds` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 35 | `Vulkan|vulkan_pipeline_creation_threads` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 36 | `Vulkan|vulkan_graphics_pipeline_library` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 37 | `Vulkan|vulkan_shader_object` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 38 | `Vulkan|vulkan_memexport_batch` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 39 | `Vulkan|vulkan_tight_render_area` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 40 | `Vulkan|vulkan_msaa_4x_as_2x2` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 41 | `GPU|spirv_forward_jump_segments` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 42 | `GPU|spirv_nonfinite_safe_fmul` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 43 | `GPU|spirv_texture_iscale_specialization` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 44 | `GPU|vulkan_shader_register_ssa` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 45 | `CPU|a64_call_aware_volatile_gprs` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 46 | `CPU|a64_fast_vmx_estimates` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 47 | `CPU|enable_early_precompilation` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 48 | `Memory|shm_coalesce_writewatch_pages` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 49 | `Storage|iso_stream_pread` | `PERFORMANCE` | Avançado | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 50 | `GPU|vulkan_mid_frame_submission_draws` | `PERFORMANCE` | Interno | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 51 | `Kernel|guest_scheduler` | `PERFORMANCE` | Interno | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 52 | `Kernel|guest_scheduler_quantum_us` | `PERFORMANCE` | Interno | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 53 | `GPU|texture_cache_memory_limit_soft` | `PERFORMANCE` | Interno | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 54 | `GPU|texture_cache_memory_limit_hard` | `PERFORMANCE` | Interno | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 55 | `GPU|gpu_stall_spin_iterations` | `PERFORMANCE` | Interno | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 56 | `Kernel|ignore_thread_affinities` | `PERFORMANCE` | Interno | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 57 | `Kernel|ignore_thread_priorities` | `PERFORMANCE` | Interno | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 58 | `General|time_scalar` | `PERFORMANCE` | Interno | `Ajustes → Gráficos` | Ajustes → Gráficos (`Opções avançadas`) |
| 59 | `APU|volume` | `AUDIO` | Essencial | `Ajustes → Sistema e som` | Ajustes → Áudio (`Essencial`) |
| 60 | `APU|apu_aaudio_buffer_bursts` | `AUDIO` | Avançado | `Ajustes → Sistema e som` | Ajustes → Áudio (`Opções avançadas`) |
| 61 | `APU|apu_aaudio_adaptive_buffer` | `AUDIO` | Avançado | `Ajustes → Sistema e som` | Ajustes → Áudio (`Opções avançadas`) |
| 62 | `APU|apu` | `AUDIO` | Interno | `Ajustes → Sistema e som` | Ajustes → Áudio (`Opções avançadas`) |
| 63 | `APU|xma_decoder` | `AUDIO` | Interno | `Ajustes → Sistema e som` | Ajustes → Áudio (`Opções avançadas`) |
| 64 | `APU|use_dedicated_xma_thread` | `AUDIO` | Interno | `Ajustes → Sistema e som` | Ajustes → Áudio (`Opções avançadas`) |
| 65 | `APU|apu_max_queued_frames` | `AUDIO` | Interno | `Ajustes → Sistema e som` | Ajustes → Áudio (`Opções avançadas`) |
| 66 | `APU|apu_pump_topup` | `AUDIO` | Interno | `Ajustes → Sistema e som` | Ajustes → Áudio (`Opções avançadas`) |
| 67 | `APU|enable_xmp` | `AUDIO` | Interno | `Ajustes → Sistema e som` | Ajustes → Áudio (`Opções avançadas`) |
| 68 | `Console|xmp_default_volume` | `AUDIO` | Interno | `Ajustes → Sistema e som` | Ajustes → Áudio (`Opções avançadas`) |
| 69 | `HID|show_touch_overlay` | `INPUT` | Essencial | `ControlsScreen` (Toque) + `Todas as opções → Controles` | Controles (`Essencial`) |
| 70 | `HID|vibration` | `INPUT` | Essencial | `ControlsScreen` (Controles físicos) | Controles (`Essencial`) |
| 71 | `HID|left_stick_deadzone_percentage` | `INPUT` | Essencial | `ControlsScreen` (Controles físicos) | Controles (`Essencial`) |
| 72 | `HID|right_stick_deadzone_percentage` | `INPUT` | Essencial | `ControlsScreen` (Controles físicos) | Controles (`Essencial`) |
| 73 | `HID|guide_button` | `INPUT` | Avançado | `ControlsScreen` (Controles físicos) | Controles (`Opções avançadas`) |
| 74 | `HID|jit_frame_start` | `INPUT` | Avançado | `ControlsScreen` (Controles físicos) | Controles (`Opções avançadas`) |
| 75 | `HID|hid` | `INPUT` | Interno | `ControlsScreen` (Controles físicos) | Controles (`Opções avançadas`) |
| 76 | `GPU|clear_memory_page_state` | `COMPAT` | Avançado | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 77 | `GPU|depth_float24_convert_in_pixel_shader` | `COMPAT` | Avançado | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 78 | `GPU|vulkan_fable2_float24_depth` | `COMPAT` | Avançado | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 79 | `Kernel|file_read_no_apc_inline` | `COMPAT` | Avançado | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 80 | `GPU|occlusion_query` | `COMPAT` | Avançado | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 81 | `GPU|readback_resolve_sync` | `COMPAT` | Avançado | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 82 | `GPU|precise_interpolation` | `COMPAT` | Avançado | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 83 | `GPU|depth_bias_shader_offset` | `COMPAT` | Avançado | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 84 | `GPU|readback_resolve` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 85 | `GPU|memexport_enable` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 86 | `Vulkan|vulkan_allow_reverse_z` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 87 | `Kernel|stack_size_multiplier_hack` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 88 | `CPU|collapse_memory_delay_spins` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 89 | `GPU|depth_float24_round` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 90 | `GPU|depth_transfer_not_equal_test` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 91 | `GPU|half_pixel_offset` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 92 | `GPU|native_2x_msaa` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 93 | `GPU|render_target_path` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 94 | `GPU|snorm16_render_target_full_range` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 95 | `GPU|non_seamless_cube_map` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 96 | `GPU|texture_gradient_exp_bias` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 97 | `GPU|texture_integer_num_format` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 98 | `GPU|accurate_resolve_number_formats` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 99 | `GPU|resolve_copy_dest_number_packing` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 100 | `GPU|mrt_edram_used_range_clamp_to_min` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 101 | `GPU|gpu_allow_invalid_fetch_constants` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 102 | `GPU|force_convert_quad_lists_to_triangle_lists` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 103 | `GPU|force_convert_triangle_fans_to_lists` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 104 | `GPU|execute_unclipped_draw_vs_on_cpu` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 105 | `GPU|execute_unclipped_draw_vs_on_cpu_with_scissor` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 106 | `GPU|execute_unclipped_draw_vs_on_cpu_for_psi_render_backend` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 107 | `GPU|value_convert_7e3_8888_reuse` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 108 | `CPU|inline_mmio_access` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 109 | `CPU|disable_context_promotion` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 110 | `CPU|store_all_context_values` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 111 | `CPU|clock_no_scaling` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 112 | `CPU|clock_source_raw` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 113 | `Memory|mmap_address_high` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 114 | `Memory|protect_zero` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 115 | `Memory|protect_on_release` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 116 | `Memory|scribble_heap` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 117 | `Memory|writable_executable_memory` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 118 | `Memory|ignore_offset_for_ranged_allocations` | `COMPAT` | Interno | Só em `Todas as opções` | Ajustes → Compatibilidade (`Opções avançadas`) |
| 119 | `Vulkan|vulkan_lib_path` | `DRIVER` | Essencial | Ajustes → Gráficos/Drivers (`DriversScreen` topo) + `Todas as opções → Resumo (DRIVER)` + `Todas as opções → Driver e Vulkan` | Drivers (GPU) (`Essencial`) |
| 120 | `Vulkan|vulkan_xclipse_bc_transcode` | `DRIVER` | Avançado | Só em `Todas as opções` | Drivers (GPU) (`Opções avançadas`) |
| 121 | `Vulkan|vulkan_adreno_bcenabler` | `DRIVER` | Avançado | Só em `Todas as opções` | Drivers (GPU) (`Opções avançadas`) |
| 122 | `Vulkan|turnip_debug` | `DRIVER` | Interno | `DriversScreen` (secção Turnip) + `Todas as opções → Driver e Vulkan` | Drivers (GPU) (`Opções avançadas`) |
| 123 | `Vulkan|vulkan_dynamic_rendering` | `DRIVER` | Interno | Só em `Todas as opções` | Drivers (GPU) (`Opções avançadas`) |
| 124 | `Vulkan|vulkan_avoid_geometry_shaders` | `DRIVER` | Interno | Só em `Todas as opções` | Drivers (GPU) (`Opções avançadas`) |
| 125 | `Vulkan|vulkan_depth_unorm24` | `DRIVER` | Interno | Só em `Todas as opções` | Drivers (GPU) (`Opções avançadas`) |
| 126 | `Vulkan|vulkan_sparse_shared_memory` | `DRIVER` | Interno | Só em `Todas as opções` | Drivers (GPU) (`Opções avançadas`) |
| 127 | `Vulkan|vulkan_dynamic_pipeline_state` | `DRIVER` | Interno | Só em `Todas as opções` | Drivers (GPU) (`Opções avançadas`) |
| 128 | `Vulkan|vulkan_async_skip_draws` | `DRIVER` | Interno | Só em `Todas as opções` | Drivers (GPU) (`Opções avançadas`) |
| 129 | `Vulkan|vulkan_placeholder_pipelines` | `DRIVER` | Interno | Só em `Todas as opções` | Drivers (GPU) (`Opções avançadas`) |
| 130 | `Vulkan|vulkan_allow_present_mode_immediate` | `DRIVER` | Interno | Só em `Todas as opções` | Drivers (GPU) (`Opções avançadas`) |
| 131 | `Vulkan|vulkan_allow_present_mode_mailbox` | `DRIVER` | Interno | Só em `Todas as opções` | Drivers (GPU) (`Opções avançadas`) |
| 132 | `Vulkan|vulkan_allow_present_mode_fifo_relaxed` | `DRIVER` | Interno | Só em `Todas as opções` | Drivers (GPU) (`Opções avançadas`) |
| 133 | `Vulkan|vulkan_in_pass_resolve` | `DRIVER` | Interno | Só em `Todas as opções` | Drivers (GPU) (`Opções avançadas`) |
| 134 | `Vulkan|vulkan_resolve_to_texture` | `DRIVER` | Interno | Só em `Todas as opções` | Drivers (GPU) (`Opções avançadas`) |
| 135 | `Vulkan|vulkan_resolve_to_texture_promote` | `DRIVER` | Interno | Só em `Todas as opções` | Drivers (GPU) (`Opções avançadas`) |
| 136 | `Vulkan|vulkan_resolve_to_texture_serve` | `DRIVER` | Interno | Só em `Todas as opções` | Drivers (GPU) (`Opções avançadas`) |
| 137 | `Vulkan|vulkan_cache_texture_descriptors` | `DRIVER` | Interno | Só em `Todas as opções` | Drivers (GPU) (`Opções avançadas`) |
| 138 | `Vulkan|vulkan_texture_descriptor_reuse_edge` | `DRIVER` | Interno | Só em `Todas as opções` | Drivers (GPU) (`Opções avançadas`) |
| 139 | `GPU|gpu` | `DRIVER` | Interno | Só em `Todas as opções` | Drivers (GPU) (`Opções avançadas`) |
| 140 | `Console|user_language` | `SYSTEM` | Essencial | `Ajustes → Sistema e som` | Ajustes → Sistema (`Essencial`) |
| 141 | `Console|user_country` | `SYSTEM` | Essencial | `Ajustes → Sistema e som` | Ajustes → Sistema (`Essencial`) |
| 142 | `General|apply_patches` | `SYSTEM` | Essencial | `Ajustes → Sistema e som` | Ajustes → Sistema (`Essencial`) |
| 143 | `UI|android_soft_keyboard` | `SYSTEM` | Essencial | `Ajustes → Sistema e som` | Ajustes → Sistema (`Essencial`) |
| 144 | `UI|android_message_box` | `SYSTEM` | Essencial | `Ajustes → Sistema e som` | Ajustes → Sistema (`Essencial`) |
| 145 | `UI|show_achievement_notification` | `SYSTEM` | Essencial | `Ajustes → Sistema e som` | Ajustes → Sistema (`Essencial`) |
| 146 | `UI|achievement_notification_position_by_game` | `SYSTEM` | Avançado | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 147 | `General|launch_module` | `SYSTEM` | Avançado | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 148 | `Storage|mount_memory_unit` | `SYSTEM` | Avançado | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 149 | `Kernel|apply_title_update` | `SYSTEM` | Avançado | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 150 | `Kernel|allow_incompatible_title_update` | `SYSTEM` | Avançado | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 151 | `Kernel|network_enabled` | `SYSTEM` | Avançado | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 152 | `Network|systemlink` | `SYSTEM` | Avançado | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 153 | `Network|systemlink_peers` | `SYSTEM` | Avançado | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 154 | `Content|license_mask` | `SYSTEM` | Avançado | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 155 | `Console|video_standard` | `SYSTEM` | Avançado | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 156 | `Console|use_50Hz_mode` | `SYSTEM` | Avançado | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 157 | `Kernel|console_type` | `SYSTEM` | Interno | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 158 | `Kernel|cl` | `SYSTEM` | Interno | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 159 | `General|guest_crash_is_fatal` | `SYSTEM` | Interno | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 160 | `Video|avpack` | `SYSTEM` | Interno | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 161 | `Video|interlaced` | `SYSTEM` | Interno | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 162 | `Video|enable_3d_mode` | `SYSTEM` | Interno | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 163 | `UI|storage_selection_dialog` | `SYSTEM` | Interno | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 164 | `UI|headless` | `SYSTEM` | Interno | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 165 | `Storage|mount_scratch` | `SYSTEM` | Interno | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 166 | `Storage|mount_cache` | `SYSTEM` | Interno | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 167 | `General|allow_plugins` | `SYSTEM` | Interno | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 168 | `Kernel|staging_mode` | `SYSTEM` | Interno | `Ajustes → Sistema e som` | Ajustes → Sistema (`Opções avançadas`) |
| 169 | `Logging|dump_session_logs` | `DEBUG` | Essencial | Ajustes → Diagnóstico (`ExportLogsButton`) + `Todas as opções → Depuração` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Essencial`) |
| 170 | `Logging|log_level` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 171 | `Logging|log_mask` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 172 | `Display|show_debug_overlay` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 173 | `Logging|log_sessions_keep` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 174 | `Logging|flush_log` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 175 | `Logging|log_string_format_kernel_calls` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 176 | `Logging|log_high_frequency_kernel_calls` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 177 | `Vulkan|vulkan_log_debug_messages` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 178 | `Vulkan|vulkan_validation` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 179 | `Vulkan|vulkan_renderdoc_capture` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 180 | `GPU|log_ringbuffer_kickoff_initiator_bts` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 181 | `GPU|log_guest_driven_gpu_register_written_values` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 182 | `GPU|trace_gpu_stream` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 183 | `Kernel|guest_scheduler_stats` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 184 | `Kernel|kernel_pix` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 185 | `Kernel|kernel_cert_monitor` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 186 | `Kernel|kernel_debug_monitor` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 187 | `CPU|validate_hir` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 188 | `CPU|trace_function_references` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 189 | `CPU|trace_function_coverage` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 190 | `CPU|break_condition_truncate` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 191 | `CPU|break_on_unimplemented_instructions` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 192 | `CPU|break_on_start` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 193 | `CPU|log_delay_collapse_rejects` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 194 | `CPU|log_safepoint_pc` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |
| 195 | `APU|ffmpeg_verbose` | `DEBUG` | Interno | Só em `Todas as opções` | Ajustes → Sistema (refinado no Item 3: sempre ativo / Desenvolvedor só debug / overlay) (`Opções avançadas`) |

### 12.3 Atalhos do Menu In-Game para sua Decisão (possível repetição vs uso ao vivo)

Durante o inventário da Fase 2.1, verificamos as ações em `InGameMenuState.kt`. A maioria muda algo ao vivo no jogo (escala, nitidez, FPS, HUD, volume, toque/giroscópio); as ações abaixo têm utilidade limitada ao vivo ou repetem funções da ficha/ajustes:

- **`InGameAction.STRETCH` (`Display|present_letterbox`)**: só entra em vigor na **próxima abertura** do jogo (`proximo início`), não muda ao vivo na tela atual.
- **`InGameAction.DRIVER_INFO`**: cartão somente leitura dentro do menu in-game repetindo o driver em uso.
- **`InGameAction.IMPORT_LSFG_DLL` / `CLEAR_LSFG_CACHE`**: fluxo de importação/limpeza de arquivo que faria mais sentido em Ajustes/Gráficos do que pausado em jogo.
- **`InGameAction.MARK_SCENE`**: marca evento de timeline para A/B testing interno (herdada de diagnósticos de desenvolvimento).
- **`InGameAction.CAPTURE_FRAME`**: captura trace `.xtr` só na build diagnóstica (ferramenta de dev do core).

---

## 13. Segunda Rodada — Logs Úteis Automáticos, Exportação em 1 Toque e Ocultação de Flags de Desenvolvedor (Item 3)

### 13.1 O que ficou visível em Ajustes → Sistema

- **Logs sempre ativos por padrão (`Logging|log_level = "2"`, info):** o log contínuo da sessão (`xe.log` + `logcat.txt`) e a rotação de sessões permanecem ligados automaticamente sem exigir que o usuário escolha nível de log nem quantidade de retenção. Em builds release (`!BuildConfig.DEBUG`), `SessionLogs` mantém retenção fixa de **5 sessões** (`DEFAULT_KEEP = 5`).
- **Card "Logs" em Ajustes → Sistema (`SystemLogsSection`):**
  - **Botão 1-toque "Exportar logs":** gera um arquivo `.zip` sanitizado via `SessionLogs.exportRedactedForSharing(context, null)` + `SanitizedSessionExport` e abre imediatamente a folha de compartilhamento do Android (`diagnosticsShareIntent`), contendo:
    - logs das sessões anteriores e sessão atual (sanitizados pelo `LogRedactor`, removendo IPs, tokens, XUIDs/Gamertags e caminhos de usuário);
    - `device-info.txt` (versão/build do app, commit base, driver Vulkan ativo e hardware via `DeviceInfo.rows`);
    - `config/global.toml` (configuração global sanitizada);
    - `config/games/<TitleID>.config.toml` (configs por jogo sanitizadas, até 64 arquivos).
  - **`Display|show_debug_overlay`:** mantido diretamente acessível dentro de **Ajustes → Sistema** (`Logs`), preservado pela utilidade prática (FPS/telemetria rápida na tela).

### 13.2 O que foi ocultado em builds Release / movido para "Desenvolvedor" (`BuildConfig.DEBUG`)

As **24 flags de baixo nível do core** pertencentes a `SettingGroup.DEBUG` (`debugOnlyKeys` em `SettingCatalog.kt`) não aparecem mais em builds release — nem nos Ajustes Globais, nem nas Configurações por Jogo (`PerGameSettingsScreen`). Em builds `BuildConfig.DEBUG`, ficam reunidas em uma seção colapsável **"Desenvolvedor"** ao final de **Ajustes → Sistema**:

- **Logging / Tracing:** `Logging|log_level`, `Logging|log_mask`, `Logging|flush_log`, `Logging|log_string_format_kernel_calls`, `Logging|log_high_frequency_kernel_calls`
- **Vulkan / GPU Debug:** `Vulkan|vulkan_log_debug_messages`, `Vulkan|vulkan_validation`, `Vulkan|vulkan_renderdoc_capture`, `GPU|log_ringbuffer_kickoff_initiator_bts`, `GPU|log_guest_driven_gpu_register_written_values`, `GPU|trace_gpu_stream`
- **Kernel Debug:** `Kernel|guest_scheduler_stats`, `Kernel|kernel_pix`, `Kernel|kernel_cert_monitor`, `Kernel|kernel_debug_monitor`
- **CPU / JIT / Breakpoints & APU:** `CPU|validate_hir`, `CPU|trace_function_references`, `CPU|trace_function_coverage`, `CPU|break_condition_truncate`, `CPU|break_on_unimplemented_instructions`, `CPU|break_on_start`, `CPU|log_delay_collapse_rejects`, `CPU|log_safepoint_pc`, `APU|ffmpeg_verbose`

Além delas, **`Logging|dump_session_logs`** e **`Logging|log_sessions_keep`** (`SettingCatalog.hiddenManagedKeys`) foram removidas dos painéis de configurações porque agora são gerenciadas automaticamente pelo app (exportação 1-toque em Sistema + Diagnósticos, e retenção fixa de 5 sessões).

### 13.3 Migração única (`reset_heavy_debug_v1`)

Em `XenolithDataMigration.resetHeavyDebugConfigs(context)` (executada uma vez no thread de inicialização de `MainActivity` após `EmulatorRuntime.ensureLoaded()`), qualquer valor pesado ou diferente do padrão encontrado em `global.toml` ou em `<TitleID>.config.toml` para as chaves de `debugOnlyKeys + Logging|log_sessions_keep` é redefinido para o padrão seguro (`Logging|log_level = 2`, `Logging|log_sessions_keep = 5`, flags booleanas/trace em `false`, ou remoção do override por jogo). Assim, usuários atualizando de versões anteriores não carregam overhead silencioso de validação Vulkan ou logging excessivo.

---

## 14. Segunda Rodada — Fluxo Guiado de Acesso a Arquivos e Verificação Nativa (`MANAGE_EXTERNAL_STORAGE`) (Item 5)

### 14.1 Confirmação Técnica no Core Nativo

A verificação direta do código C++ do core (`emulator-core/src/main/cpp/xenia/`) confirma que `MANAGE_EXTERNAL_STORAGE` continua tecnicamente necessário para o modo atual do Xenolith:

- **`ZArchiveReader::OpenFromFile(path)`** (`disc_zarchive_device.cc:30` e `zar_metadata.cc:88`) abre pacotes `.zar` diretamente via `std::filesystem::path` / descritores POSIX.
- Jogos extraídos em pasta (`default.xex` + assets irmãos em subdiretórios) e pacotes **GOD** multi-arquivo exigem navegação e leitura direta por caminho real de diretório.

### 14.2 Trade-off Arquitetural de Alternativa 100% SAF (Não Implementada)

Substituir `MANAGE_EXTERNAL_STORAGE` por SAF (`Intent.ACTION_OPEN_DOCUMENT_TREE` + `DocumentFile` / `content://`) exigiria uma das duas abordagens abaixo — ambas fora do escopo seguro desta etapa:

1. **Ponte VFS customizada em C++ / JNI (ou FUSE/FD virtual):** mapear leituras aleatórias multi-arquivo (`zar`, GOD `Data0000..`, XEX sibling assets) sobre URIs SAF (`ParcelFileDescriptor` + cache/tabela de descritores), com impacto alto de complexidade e latência de I/O em pastas grandes.
2. **Cópia/importação para o armazenamento privado do app:** inviável para bibliotecas de Xbox 360 com vários títulos de 4–8 GB cada.

### 14.3 Novo Fluxo Guiado Implementado (`AllFilesPermissionScreen.kt`)

- Antes de abrir a tela do Android para **Acesso a todos os arquivos**, o Xenolith agora exibe `AllFilesPermissionScreen` (sem barra de navegação inferior/lateral, `showNav = false`) explicando de forma clara o motivo da permissão e que o app só acessa as pastas escolhidas pelo usuário.
- Caso o usuário volte das Configurações sem ativar a permissão, a mesma tela exibe um aviso claro de permissão negada com botão **"Tentar novamente"** e retorno limpo.
- Ao voltar das Configurações com a permissão concedida (`ON_START` via `StorageGateController` em `GameLibraryScreen` e `ManagedGameFoldersScreen`), o Xenolith fecha a tela de permissão e **abre automaticamente o `FolderBrowserScreen`** (ou conclui a criação da pasta padrão) sem obrigar o usuário a tocar no botão pela segunda vez.

---

## 15. Segunda Rodada — Vitrine Xbox Live em Tablets, Polimento Visual e Índice de Evidências (Item 6)

### 15.1 Diagnóstico e Correções na Vitrine (`HomeScreen.kt`)

- **Resolução da arte de fundo (hero backdrop):** decodificação elevada de `720×480` para **`1600×1080`**, eliminando suavização excessiva em tablets de alta resolução (ex.: OnePlus Pad 2 `3000×2120`).
- **Eliminação de espaços vazios mortos em `GameInfo`:** substituído `Modifier.weight(1f)` por `Modifier.weight(1f, fill = false)` no contêiner rolável de metadados + `wrapContentHeight()` no cartão. Com isso, o cartão envolve o conteúdo naturalmente sem criar grandes áreas vazias, mantendo **`Jogar`**, **`Detalhes`** e **`Favoritar`** sempre visíveis sem rolagem.
- **Palco específico para tablets em `ShowcaseBody` (`availW >= 640.dp && availH >= 520.dp`):**
  - **Tablet Paisagem (`availW > availH`):** palco centralizado (`stageH = minOf(availH - 24.dp, 540.dp)`) com capa principal à esquerda (`280–460 dp`), fila em perspectiva ao alto à direita e `GameInfo` ancorado com `Alignment.TopStart` imediatamente abaixo da tira de capas (`padding(start = frontW + 24.dp, top = backH + 22.dp)`), alinhado à capa sem vácuo vazio.
  - **Tablet Retrato (`availW <= availH`):** palco centralizado verticalmente com capa ampla (`300–460 dp`), tira horizontal de capas e `GameInfo` limitado a `760 dp` de largura logo abaixo.
  - **Celular e portáteis (`!isTablet`, ex.: POCO X6 Pro / Odin 3):** proporções mantidas com ajuste de folga na paisagem (`infoTop = availH * 0.40f` e `wrapContentHeight()`), corrigindo o corte residual da última linha de metadata ("Jogado há ...").

### 15.2 Índice Completo de Screenshots de Evidência (`shots/`)

Todos os arquivos abaixo foram capturados em dispositivos reais (POCO X6 Pro, OnePlus Pad 2 7:5 e AYN Odin 3) e inspecionados visualmente:

- **Item 1 (Eliminação de "Todas as opções" e duplicatas):** `before-settings-*.png`, `item1-settings-*.png`, `item1-drivers-*.png`
- **Item 2 (Sobre: autoria, links e fonte 1.3x):** `before-item2-about-*.png`, `item2-about-phone-portrait-100.png`, `item2-about-phone-portrait-130.png`, `item2-about-pad2-portrait.png`, `item2-about-pad2-landscape.png`
- **Item 3 (Logs em Sistema, exportação 1-toque e flags dev debug-only):** `before-item3-system-*.png`, `item3-system-phone-portrait.png`, `item3-system-logs-phone-portrait.png`, `item3-system-pad2-landscape.png`, `item3-system-logs-pad2-landscape.png`
- **Item 4 (Insets de barra de status/recorte e fullscreen em jogo):** `before-item4-*.png`, `insets-phone-portrait.png`, `insets-phone-landscape.png`, `insets-pad2-portrait.png`, `insets-pad2-landscape.png`, `insets-odin3-game.png`, `insets-odin3-after-menu.png`
- **Item 5 (Permissão de armazenamento guiada e abertura automática):** `before-item5-permission.png`, `permission-rationale.png`, `permission-denied.png`, `permission-auto-picker.png`
- **Item 6 (Vitrine Xbox Live em tablet, celular e portátil):** `before-item6-odin3.png`, `showcase-pad2-portrait.png`, `showcase-pad2-landscape.png`, `showcase-phone-portrait.png`, `showcase-phone-landscape.png`, `showcase-odin3.png`




