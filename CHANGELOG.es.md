# Changelog (Español)

<p align="center">
  <a href="CHANGELOG.md">🇺🇸 English</a> · <a href="CHANGELOG.pt-BR.md">🇧🇷 Português (Brasil)</a> · <b>🇪🇸 Español</b>
</p>

Todos los cambios relevantes de **Xenolith** están documentados en este archivo.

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
