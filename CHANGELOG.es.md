# Changelog (Español)

<p align="center">
  <a href="CHANGELOG.md">🇺🇸 English</a> · <a href="CHANGELOG.pt-BR.md">🇧🇷 Português (Brasil)</a> · <b>🇪🇸 Español</b>
</p>

Todos los cambios relevantes de **Xenolith** están documentados en este archivo.

---

## `v0.2-beta` — 13/12/2026 (Rediseño de Interfaz, Smart Frame Pacer v3 y Compatibilidad AAA)

**ID del Paquete:** `dev.dfd.xenolith` · **Version Code:** `200` · **ABI:** `arm64-v8a` (`ARMv8.0+`) · **Android mínimo:** Android 10 (API 29)  
**APK Release:** ~25 MB firmado y optimizado con R8 (`Xenolith-v0.2-beta.apk`) — se instala **directamente encima de `v0.1-beta`** sin desinstalar y conservando todas las partidas, perfiles, drivers y ajustes.  
**Alcance:** **63 nuevos commits** sobre `v0.1-beta` (**128 commits** totales sobre upstream), validados en **50/50 títulos del Top 50** + **121 títulos extra** (**733 ejecuciones auditadas visualmente**) en **4 GPUs móviles** y **46 perfiles recomendados integrados** (`recommended.json`).

### Rendimiento y Generación de Fotogramas
- **Smart Frame Pacer v3 (`77bede154`, `c251101aa`, `be0c85524`):**
  - Nuevo **bloqueo inteligente de 30 FPS sin cámara lenta (slowdown)** (`GPU|smart_30fps_lock` y opción en el menú en juego): mantiene la simulación del juego al 100% de velocidad (lógica a 60 Hz) mientras el *pacer* EWMA fraccional con preservación de fase en ráfagas `16.7 / 33.3 ms` entrega **30,0 FPS constantes**.
  - Reduce las presentaciones Vulkan entre **-37% y -75%**, recorta el consumo hasta **-55% W** (*Max Payne 3*, *Devil May Cry 4* `-75%` en Odin 3) y baja la temperatura del SoC hasta **-12 °C** (*Call of Duty: Black Ops*), sin regresiones en juegos por debajo de 30 FPS.
- **ZeroFG v1.3.0 y Protección KGSL en Adreno 8xx (`beceeca6f`):**
  - Motor **ZeroFG** actualizado a **v1.3.0** (`2d15f6e9`, incluyendo corrección de `sync_fd == -1` en Mali) y guardia contra bloqueos GPU por preempción KGSL en Turnip Adreno 8xx.

### GPU, Kernel, CPU/PPC y VFS
- **Corrección de Dirección Física en `VdSwap` desbloquea *Far Cry 3* (`eb2d138cd`):**
  - `VdSwap` aplicaba máscara `0x1FFFFFFF` a `VdSetSystemCommandBufferGpuIdentifierAddress` en lugar de traducir mediante `Memory::GetPhysicalAddress` (corrompiendo colas lock-free en `0xE0000000`). Desbloquea ***Far Cry 3*** de la pantalla negra en el frame 2 a **30,0 FPS fijos** en Odin 3 y RP5 (y menús en Mi A3), además de corregir data faults en *2014 FIFA World Cup* y *Midnight Club: LA*.
- **Readback Mali sin Caché + Quirks EA Sports y Konami PES (`d2278f627`, `a1209481d`):**
  - Añadida `vulkan_shared_memory_host_visible_uncached` para drivers Arm Mali sin `HOST_CACHED`, junto con quirks por juego (`readback_resolve_uma_read_watch = false`) para ***2014 FIFA World Cup***, ***FIFA 17***, ***FIFA 18***, ***FIFA 19***, ***PES 2017*** y ***PES 2018***.
  - Recupera césped y gradas en FIFA en Mali y elimina el **100% de las siluetas negras en los jugadores** en *PES 2017* (**43,2 FPS**) y *PES 2018* (**39,4 FPS**) en POCO X6 Pro.
- **Corrección de Bloqueo Post-Título en *Skyrim* (`5c211290f`):**
  - Quirk automático `guest_scheduler = false` para `425307E6`, eliminando el bloqueo `0/s` (**30,0 FPS** en RP5 y POCO; **29,9 FPS** en Helgen en Odin 3).
- **Paquete de Estabilidad Sistémica (`day2-sysfix`, 10 commits):**
  - **Kernel:** descompresión LDI LZX de Xenia Canary (`00dc5c8b7`), correcciones en `NtAllocateEncryptedMemory` / `NtFreeEncryptedMemory` (`6c6d874e6`), colas de espera cooperativas y APC alertables (`8dcbbbe3c`), conversión ANSI y `MmQueryStatistics` (`875166d9f`) y stubs limpios de `XamCacheOpenFile` / `XamCacheCloseFile` (`473e5a59d`).
  - **GPU:** `PM4_EVENT_WRITE_CFL` tratado como escritura de fence `EVENT_WRITE_SHD` (`00dc1d765`), `rt_cache_scissor_offset_claims` (`0ce194f65`) y `force_depth_clamp` para *Rise of the Tomb Raider* (`7a4215c1c`).
  - **CPU/PPC y VFS:** bits de resumen FPSCR y `mffs` (`5e765aef8`), pausa en prioridad baja `or r1,r1,r1` (`8a4b48dbf`) y tamaño actualizado en `HostPathEntry` tras `WriteSync` (`2770e4441`).
- **46 Perfiles Validados Integrados (`recommended.json`):** Ampliado a **46 perfiles verificados en hardware real** (incluyendo 22 perfiles Smart 30 v3, Turnip v32, Mali y compatibilidad).

### Rediseño Completo de Interfaz, Menú en Juego y HUD Ligero
- **Renovación Visual y Limpieza de Código Legado (`4fd62aa84`, `480d2344e`, `28482eeff`, `92d761a7a`):**
  - Renombrado interno (`xendroid` → `xenolith`) con migración automática de datos, eliminación de la pantalla redundante "Todas las opciones" y del modo Jugador/Desarrollador en favor de **Opciones avanzadas desplegables** (`b689d3236`), y poda de 939 líneas de código muerto más opciones exclusivas de escritorio.
- **Selector Manual de Color de Tema con Contraste WCAG AA (`788310a9c`):**
  - Selector manual de matiz y saturación con verificación de contraste WCAG AA en vivo.
- **Diseños Adaptativos para Tablets, Vertical y Pantalla Completa (`6286048aa`, `68b497227`, `61852b453`, `0083dd835`):**
  - Panel lista-detalle adaptativo (7:5 y 16:10), vitrina adaptada para tablets, filas adaptativas en vertical y respeto a la barra de estado y recortes manteniendo el juego a pantalla completa.
- **Ajustes por Juego, Pantalla Acerca de, Permisos y Ayuda en 3 Idiomas (`1e02e8a43`, `add720184`, `a1614b83b`, `d1ad8d79d`):**
  - Ajustes por juego y Acerca de rediseñados, flujo claro de permisos de almacenamiento con apertura automática del selector de carpetas y descripciones/ayudas localizadas en ES, EN y PT-BR.
- **Límite Automático LRU Ampliado y Exportación de Logs en 1 Toque (`9febe82ec`, `5e690add2`, `1f9bfe138`):**
  - El límite configurable en la interfaz gestiona todo `compose/cache` (unidad utilitaria, shaders y módulos) sin tocar partidas ni DLCs; exportación sanitizada de diagnósticos en un toque y virtualización de `MissingGamesScreen` con `LazyColumn`.
- **Menú en Juego Renovado (`0998518dd`, `684fac74b`):**
  - Sincronización en vivo del tema visual (*Look* y *Liquid Glass*) en `:emu`, eliminación de filas redundantes y ocultación dinámica de controles no disponibles.
- **HUD de Rendimiento Ligero y Sensores Corregidos (`abd5858d9`..`7d0d24ea4`):**
  - HUD compacto por defecto (FPS, frame time, CPU, GPU y temp. SoC; gráfica desactivada por defecto) con interruptores individuales por métrica y lectura corregida de temperatura SoC, carga GPU KGSL, batería llena/conectada y envíos Vulkan por ventana de 1 segundo.

### Limitaciones Conocidas (Para `v0.3-beta`)
- Franjas negras en títulos de Ubisoft (*Assassin's Creed* y derivados) en Snapdragon 8 Elite (Adreno 830 / Turnip v32).
- Issue #4 (*Resident Evil Revelations 2*): aumentar *Audio buffer depth* con *Adaptive audio buffer* activado puede entregar un búfer menor en la ruta de baja latencia de Android (alternativa: profundidad = `4`, desactivar *Adaptive audio buffer* o usar `opensles`).
- Bloques negros residuales en Arm Mali en *Far Cry 3* y mosaicos oscuros en Mali en *Rise of the Tomb Raider* (limpios en Turnip/Adreno).

---

## `v0.1-beta` — 29/11/2026 (Primera Versión Beta Pública)

**ID del Paquete:** `dev.dfd.xenolith` · **Version Code:** `100` · **ABI:** `arm64-v8a` (`ARMv8.0+`) · **Android mínimo:** Android 10 (API 29)  
**Garantía de Actualización Encima:** Firmado permanentemente con el keystore oficial de Xenolith (`dev.dfd.xenolith`, `versionCode 100`). Todas las futuras versiones (`v0.2`, `v0.3`, `v1.0`...) se instalarán **directamente encima de `v0.1-beta`** sin desinstalar y conservando partidas guardadas, perfiles, drivers y configuración.

### GPU, Renderizado y Rendimiento
- **Gran Salto en Adreno 8xx / 6xx:**
  - Corregidos los bloques gigantes amarillos/verdes en **Halo: Reach**, subiendo de **13,3 fps → 30,0 fps fijos** en Odin 3 (-18 p.p. GPU, -18% CPU, -198 MB RAM).
  - Corregida la pantalla verde oliva sólida en **Rise of the Tomb Raider**, restaurando la montaña nevada 3D en HDR (**24,2 fps Vendor / 28,6 fps Turnip v32**, -33% CPU, -20 p.p. GPU, -355 MB RAM, -8 °C SoC).
  - Corregido el texto corrupto `"PPPP PPP"` en **Left 4 Dead GOTY**, funcionando a **29,8–30,0 fps fijos** con arranque rápido.
  - Perfil **Turnip v32** integrado para **Warhammer 40,000: Space Marine**, subiendo de **13,7 fps → 30,0 fps fijos (+119%)**.
  - Ganancia media de **+114% FPS (más del doble)** en **Retroid Pocket 5 (Adreno 650)** funcionando **24 °C a 42 °C más frío** y con **40% a 64% menos consumo eléctrico** (*Gears of War* +152%, *Skate 3* +132% con -64% W, *Forza Horizon* +131% con -40% W, *Fallout: New Vegas* +100% con -42 °C GPU).
- **Optimización Real para GPUs Arm Mali (POCO X6 Pro / Mali-G615):**
  - Añadida ruta de **MSAA 4× nativo por hardware en Mali** para **Forza Horizon 1 y 2** (**+28% a +39% FPS**, 11–12 → 15,3–16,1 fps) con calidad visual idéntica y 0 faults.
  - Añadidos quirks de shaders/sombras verificados A/B para **Assassin's Creed: Brotherhood** (+10,8% → 20,5 fps), **Gears of War: Judgment** (+42,6% vs base → 13,4 fps) y **Batman: Arkham Asylum** (+8,8% → 18,6 fps).
- **Compatibilidad ARMv8.0 + Outlined Atomics:**
  - Núcleo compilado con línea base ARMv8.0 y outlined atomics, permitiendo que teléfonos de 64 bits más antiguos como **Xiaomi Mi A3 (Snapdragon 665 / Adreno 610)** arranquen normalmente y ejecuten **77+ juegos con 0 faults** (donde las compilaciones ARMv8.2 se cierran al instante en `libe.so`).

### Kernel, VFS y Almacenamiento
- Corregido el montaje de `cache0`/`cache1` (`XMountUtilityDrive`) y escritura atómica del encabezado de caché para evitar corrupción ante cierres inesperados.
- Corregida la cola de rutinas de finalización de E/S sin contexto, eliminando bloqueos durante cargas.
- Corregido el puntero `security_info` en `XexLoadImageHeaders`.
- Añadido **límite automático LRU de 4 GiB para la caché de shaders** (`ShaderCaches.trimToBudget()`) al iniciar el emulador, sin tocar nunca partidas ni `cache0`/`cache1`.
- Corregido el bloqueo de audio en pantalla legal (AAudio) y mejorada la estabilidad general de sonido.

### Interfaz, UX e Infraestructura de Release
- **Pantalla Principal Rediseñada (Horizontal y Vertical):** Botón **Jugar** colocado junto al título en el lado opuesto y metadatos compactos en línea sin recortes (estudio, año, formato, driver, tiempo de juego) en portátiles y smartphones.
- **Gestor de Drivers Compacto:** Diseño limpio sin textos cortados y descripciones extensas agrupadas en botones de ayuda `?`.
- **Perfil Xbox Automático al Primer Inicio:** Crea e inicia sesión automáticamente con un perfil predeterminado para evitar bloqueos `"NOT SIGNED IN"`.
- **Menor Overhead en Jetpack Compose:** Reducción del costo por fotograma en la interfaz.
- **Actualizaciones Seguras Encima:** Firma permanente `dev.dfd.xenolith` + soporte de etiquetas SemVer (`v0.1-beta` → `v0.2`+) en el actualizador integrado.
- **Validación Completa:** 681+ pruebas unitarias pasando (`:app:testDebugUnitTest`) y más de 555 pruebas auditadas visualmente en 4 GPUs móviles.
