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

Con **más de 65 commits de ingeniería dedicada en GPU, kernel, VFS, ARMv8.0 e interfaz**, validados en **más de 555 pruebas en hardware real** en cuatro GPUs móviles distintas (**Adreno 830**, **Adreno 650**, **Mali-G615** y **Adreno 610**), Xenolith ofrece grandes mejoras de FPS, temperaturas y consumo eléctrico mucho más bajos, correcciones visuales clave, compatibilidad con ARMv8.0 y una interfaz pulida tanto en horizontal como en vertical.

> [!NOTE]
> **Versión actual: `v0.1-beta`.** Xenolith está en desarrollo activo. Todas las versiones oficiales comparten el mismo ID de paquete permanente (`dev.dfd.xenolith`) y la misma firma digital, por lo que las futuras actualizaciones (`v0.2`, `v0.3`, `v1.0`...) se instalarán **directamente encima de `v0.1-beta`** sin desinstalar y conservando partidas guardadas, perfiles, drivers y ajustes.

---

## Interfaz y Capturas Reales

### Interfaz Horizontal (Consolas Portátiles y Tablets)

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-library.png" alt="Biblioteca de Xenolith en Horizontal" width="90%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/ui-landscape-drivers.png" alt="Gestor de Drivers GPU de Xenolith" width="48%">
  <img src="docs/assets/screenshots/ui-landscape-settings.png" alt="Ajustes estilo consola de Xenolith" width="48%">
</p>

### Interfaz Vertical (Smartphones)

<p align="center">
  <img src="docs/assets/screenshots/ui-portrait-library.png" alt="Biblioteca de Xenolith en Vertical" width="36%">
  &nbsp;&nbsp;&nbsp;
  <img src="docs/assets/screenshots/ui-portrait-drivers.png" alt="Pantalla de Drivers en Vertical" width="36%">
</p>

### Correcciones Gráficas y Rendimiento — Antes (Xendroid+) vs Después (Xenolith)

<p align="center">
  <img src="docs/assets/screenshots/compare-halo-reach.png" alt="Halo Reach Antes vs Después" width="95%">
</p>

<p align="center">
  <img src="docs/assets/screenshots/compare-rottr.png" alt="Rise of the Tomb Raider Antes vs Después" width="95%">
</p>

### Capturas en Juego

<p align="center">
  <img src="docs/assets/screenshots/game-forza-horizon.png" alt="Forza Horizon" width="32%">
  <img src="docs/assets/screenshots/game-space-marine.png" alt="Warhammer 40,000: Space Marine" width="32%">
  <img src="docs/assets/screenshots/game-dmc4.png" alt="Devil May Cry 4" width="32%">
</p>

---

## Novedades Clave de `v0.1-beta`

- **Interfaz Rediseñada (Horizontal y Vertical):** Botón **Jugar** ubicado limpiamente junto al título, metadatos compactos en una línea sin recortes (estudio, formato, driver, tiempo de juego), gestor de **Drivers GPU** compacto con ayuda en el botón `?`, navegación completa con mando y menú lateral con pausa automática.
- **Listo para Jugar al Instante:** Creación e inicio de sesión automático del perfil predeterminado de Xbox en el primer inicio (adiós a los bloqueos `"NOT SIGNED IN"` en *Forza Horizon*, *Gears of War*, *Halo: Reach*, *Fallout: New Vegas* y más).
- **Límite Automático LRU de 4 GiB en la Caché de Shaders:** Recorta automáticamente los shaders antiguos al abrir la app para no llenar el almacenamiento, sin tocar jamás tus partidas ni `cache0`/`cache1`.
- **Compatibilidad ARMv8.0 + Outlined Atomics:** Permite ejecutar juegos de Xbox 360 en procesadores de 64 bits más antiguos como **Snapdragon 665 (Xiaomi Mi A3)**, donde las compilaciones ARMv8.2 se cierran al instante (`libe.so`).
- **Optimización Real para GPUs Mali:** MSAA 4× nativo por hardware en Mali para *Forza Horizon 1 y 2* (**+24% a +39% FPS** con idéntica calidad visual), además de quirks verificados A/B para *Assassin's Creed: Brotherhood* (+10,8%), *Gears of War: Judgment* (+42,6% vs base) y *Batman: Arkham Asylum* (+8,8%).
- **Estabilidad de Kernel y VFS:** Escritura atómica del encabezado de caché del utility drive (`cache0`/`cache1`), corrección de montaje, cola de finalización de E/S sin contexto y corrección del puntero `security_info` en `XexLoadImageHeaders`.
- **Gestor de Drivers y Perfiles por Juego:** Alterna globalmente o por título entre Qualcomm System, Mesa Turnip (v32, T30, K11 R8) y drivers personalizados con verificación SHA-256 y perfiles recomendados integrados (`recommended.json`).
- **Actualizaciones Encima sin Pérdida de Datos:** Paquete permanente `dev.dfd.xenolith`, clave de firma fija y actualizador integrado compatible con SemVer.

---

## Benchmarks Reales y Comparativa Directa (Xendroid+ vs Xenolith)

Todas las mediciones siguientes se realizaron **lado a lado en el mismo dispositivo**, con el **mismo archivo `.zar`**, la **misma partida guardada**, la **misma secuencia de controles** y **verificación visual por captura de pantalla**.

### 1. AYN Odin 3 (Snapdragon 8 Elite · Adreno 830)

| Juego (misma escena de gameplay) | Xendroid+ (Base Anterior) | Xenolith `v0.1-beta` | Mejora Real (FPS · Visual · Hardware) |
|---|---|---|---|
| **Halo: Reach** (*Winter Contingency*) | **13,3–13,7 fps**, GPU **99%**, CPU 338%, RAM 1934 MB — bloques gigantes amarillos/verdes corruptos | **30,0 fps fijos**, GPU **81%**, CPU 276%, RAM 1736 MB — **imagen 100% limpia de consola** | **+126% FPS**, **GPU -18 p.p.**, **CPU -18%**, **RAM -198 MB**, corrupción eliminada |
| **Rise of the Tomb Raider** (*Ascension*) | **Pantalla verde oliva sólida** (mundo 3D y Lara desaparecen), CPU 253%, GPU 94%, SoC 73 °C, RAM 1766 MB | **Montaña nevada 3D + HDR limpio**, **24,2 fps** (Vendor) / **28,6 fps** (Turnip v32), CPU 157–180%, GPU 72–75%, SoC 64 °C, RAM 1411 MB | **De injugable → jugable limpio**, **CPU -33%**, **GPU -20 p.p.**, **RAM -355 MB**, **-8 °C SoC** |
| **Warhammer 40K: Space Marine** | ~13,7 fps (Qualcomm Vendor) | **30,0 fps fijos** con perfil **Turnip v32** integrado en combate contra Orkos | **+119% FPS** de fábrica |
| **Forza Horizon** (autopista Colorado) | 30,0 fps, CPU 207%, GPU 80%, SoC 62 °C, RAM 1904 MB | **30,0 fps fijos**, CPU 169%, GPU 79%, SoC 59 °C, RAM 1661 MB | **CPU -18%**, **RAM -243 MB**, **-3 °C SoC** |
| **Crysis 3** (cubierta bajo lluvia) | Aún en el menú `WELCOME` en el mismo tiempo | **30,6–31,2 fps fijos** en gameplay 3D | Arranque/shaders mucho más rápidos + 31 fps estables |
| **Devil May Cry 4** | — | **60,1 fps fijos** (Vendor, 0 faults) | Velocidad completa de consola (60 fps) |
| **Mortal Kombat: Komplete Edition** | — | **59,9 fps fijos** (Vendor, 0 faults) | Velocidad completa de consola (60 fps) |
| **Halo 3 / Forza Horizon 2 / Mafia II / Batman AC** | Caídas previas y bloqueo de audio (AAudio) | **30,0 fps fijos** en los 4 títulos (0 faults) | Estabilidad de consola |

### 2. Retroid Pocket 5 (Snapdragon 865 · Adreno 650) — FPS + Consumo en Watts y °C

*(Comparativa directa con el mismo perfil iniciado: media de **+114% FPS — más del doble de rendimiento** — funcionando **24 °C a 42 °C más frío** y consumiendo **40% a 64% menos Watts** incluso en modo Estándar 630 MHz).*

| Juego (misma escena de gameplay) | Xendroid+ (GPU 905 MHz) | Xenolith `v0.1-beta` (Estándar 630 MHz) | Ganancia FPS | Eficiencia Térmica y Energía |
|---|---:|---:|---:|---|
| **Gears of War** (celda de Marcus) | **6,1 fps** (101 °C GPU, 95 °C CPU) | **15,4 fps** (66 °C GPU, 82 °C CPU, 7,4 W) *(18+ fps Turnip K11 R8)* | **+152% (2,52×)** | **-35 °C GPU**, -13 °C CPU |
| **Skate 3** (plaza PCU) | **8,8 fps** (**22,2 W**, 87 °C GPU, 95 °C CPU) | **20,4 fps** (**8,1 W**, 64 °C GPU, 77 °C CPU) *(22,9 fps Turnip T30)* | **+132% (2,32×)** | **-64% Watts**, -23 °C GPU, 1% low **7 → 20 fps** |
| **Forza Horizon** (Viper en autopista) | **5,2 fps** (**8,5 W**, 76 °C GPU, 81 °C CPU) | **12,0 fps** (**5,1 W**, 52 °C GPU, 60 °C CPU) *(20–21 fps Turnip T30)* | **+131% (2,31×)** | **-40% Watts**, -24 °C GPU, -21 °C CPU |
| **Fallout: New Vegas** (Doc Mitchell) | **4,8 fps** (**7,9 W**, 102 °C GPU, 94 °C CPU) | **9,6 fps** (**4,5 W**, 60 °C GPU, 72 °C CPU) *(15,4 fps + luz corregida Turnip T30)* | **+100% (2,00×)** | **-43% Watts**, **-42 °C GPU** |
| **Halo: Reach** (*Winter Contingency*) | **4,2 fps** (8,0 W, 99 °C GPU, 95 °C CPU) | **8,0 fps** (67 °C GPU, 91 °C CPU) | **+90% (1,90×)** | **-32 °C GPU** |
| **Red Dead Redemption** (Marston) | **5,5 fps** (7,9 W, 98 °C GPU, 95 °C CPU) | **10,0 fps** (7,0 W, 66 °C GPU, 87 °C CPU) *(14,3 fps Turnip T30)* | **+82% (1,82×)** | **-32 °C GPU** |
| **Left 4 Dead GOTY** (azotea No Mercy) | Atrapado en *Press Start* + fuente `"PPPP PPP"` ilegible (88 °C GPU) | **29,8 fps fijos** en gameplay, texto 100% legible (7,1 W, 60 °C GPU) | **Gameplay inmediato** | **Fuente corregida** + -28 °C GPU |
| **Soulcalibur IV / GoldenEye 007** | — | **60,0 fps** (3,9 W) / **46,3 fps** (5,2 W) | 3D ultraligero | Fluido y frío en portátil |

### 3. POCO X6 Pro (Dimensity 8300-Ultra · Mali-G615 MC6)

| Juego (gameplay real en Mali r44p1) | Base Anterior (`integ12`) | Xenolith `v0.1-beta` | Ganancia Verificada |
|---|---:|---:|---|
| **Forza Horizon** (autopista Colorado) | 11,0–12,0 fps | **15,3–16,1 fps** | **+28% a +39% FPS** (MSAA 4× nativo Mali `3a872c930`) |
| **Gears of War: Judgment** (campaña) | 9,4 fps | **13,4 fps** (pico 14 fps) | **+42,6% FPS** (quirks UE3) |
| **Assassin's Creed: Brotherhood** (Vault) | 18,5 fps | **20,5 fps** | **+10,8% FPS** — supera la barrera de 20 fps |
| **Batman: Arkham Asylum** | 17,1 fps | **18,6 fps** (pico 19 fps) | **+8,8% FPS** |
| **Mortal Kombat: Komplete Edition** | 43,3 fps | **46,6–47,0 fps** | **+7,6% FPS**, 0 faults |
| **Call of Duty: MW2 / GoldenEye 007 / Max Payne 3 / Dead Space 2** | — | **60,0 / 41,4 / 33,1 / 29,9 fps** | Todos auditados visualmente con **0 faults** en Mali |

### 4. Xiaomi Mi A3 (Snapdragon 665 · Adreno 610 · Gama de Entrada 2019)

- **Xendroid+ `0.3.1` (ARMv8.2):** **Se cierra inmediatamente al abrir** al cargar `libe.so` por requerir instrucciones ARMv8.2 ausentes en el Snapdragon 665.
- **Xenolith `v0.1-beta` (ARMv8.0 + outlined atomics):** Abre sin problemas y ejecuta **77+ títulos con 0 faults**:

| Juego | Driver | FPS | Notas |
|---|---|---:|---|
| **Dreamcast Collection** | System Vendor | **54,7 fps** | 0 faults |
| **Midway Arcade Origins** | Turnip K11 R8 | **53,9 fps** | 39,1 fps Vendor, 0 faults |
| **Watchmen: The End Is Nigh** | System Vendor | **40,0 fps** | Beat-'em-up 3D fluido, 0 faults |
| **Rayman Origins** | Turnip K11 R8 | **35,8 fps** | 32,9 fps Vendor, 2D HD perfecto, 0 faults |
| **Tenchu Z** | System Vendor | **30,0 fps** | Acción sigilo 3D estable, 0 faults |
| **Nickelodeon TMNT** | Turnip K11 R8 | **23,8 fps** | 19,4 fps Vendor, acción 3D, 0 faults |
| **GTA: San Andreas (Xbox 360)** | System Vendor | **23,1 fps** | Mundo abierto 3D en un Snapdragon 665 |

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
1. Descarga `Xenolith-v0.1-beta.apk` desde la página de **[Releases](https://github.com/dfdx047/Xenolith/releases)**.
2. Instala el APK en tu Android (convive sin conflictos junto a Xendroid+ gracias al paquete `dev.dfd.xenolith`).
3. Abre Xenolith, concede el permiso de almacenamiento y selecciona tu carpeta de juegos.
4. **Actualizaciones futuras (`v0.2`, `v0.3`, ...):** Solo instala el nuevo APK directamente encima; todas tus partidas, perfiles, drivers y ajustes se conservan automáticamente.

---

## Créditos y Agradecimientos

Xenolith se apoya en el increíble trabajo de proyectos y desarrolladores open-source:

- **[Xenia](https://github.com/xenia-project/xenia)** y **[Xenia Canary](https://github.com/xenia-canary/xenia-canary)** — núcleo de emulación de Xbox 360.
- **[XenDroid](https://github.com/rfandango/XenDroid)** por **[rfandango](https://github.com/rfandango)** — port original de Xenia para Android.
- **[Xendroid+](https://github.com/phforner0/Xendroid-Plus)** por **[phforner0](https://github.com/phforner0)** — fork base con interfaz Jetpack Compose sobre el que nace Xenolith.
- **Mesa / Turnip / Freedreno y mantenedores de drivers** — K11MCH1, MrPurple666, AdrenoTools y desarrolladores de Mesa.
- **Metadatos y Terceros** — [x360db](https://github.com/xenia-manager/x360db), Snapdragon GSR (SGSR1), ZeroFG, Win-FG, LSFG y bibliotecas listadas en [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).
- **Fork Xenolith, Quirks de GPU, Port ARMv8.0, Interfaz y Benchmarks** — **[dfdx047](https://github.com/dfdx047)**.

---

## Licencia y Aviso Legal

El código propio de Xenolith está licenciado bajo **[GNU Affero General Public License v3.0 o posterior](LICENSE)**, manteniendo pleno cumplimiento con la licencia AGPL-3.0 de Xendroid+. El código procedente de Xenia, XenDroid y componentes de terceros conserva sus licencias originales (consulta [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)).

Xenolith es un proyecto open-source sin fines comerciales para investigación, preservación e ingeniería de rendimiento. No está afiliado ni respaldado por Microsoft Corporation; Xbox y Xbox 360 son marcas registradas de Microsoft Corporation. **No se incluyen ni distribuyen juegos, ROMs, firmware, claves ni material con derechos de autor.**
