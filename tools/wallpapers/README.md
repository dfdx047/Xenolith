# Wallpapers

`render_wallpapers.py` generates the frontend's built-in wallpapers. Everything is
procedural and deterministic (fixed seeds, no external assets), so re-running it
reproduces the same images.

## Usage

```sh
export TMPDIR="$PWD/build/tmp"
python3 tools/wallpapers/render_wallpapers.py                 # all five scenes
python3 tools/wallpapers/render_wallpapers.py duomo lattice   # selected scenes
python3 tools/wallpapers/render_wallpapers.py atrium --preview 0.5 --png build/tmp/wp   # quick look
```

Requires Python 3 with numpy, scipy and Pillow (WebP support). A full run takes
about 4 minutes on a desktop CPU. `--preview <scale>` renders smaller and does not
write into `res/`; `--png DIR` also saves PNG copies for inspection; `--only land|port`
renders one orientation.

## Output

Written to `app/src/main/res/drawable-nodpi/` (ids are referenced by the app, so do not rename them):

| file | size |
| --- | --- |
| `wp_<id>_land.webp` | 2400×1080, the main layout |
| `wp_<id>_port.webp` | 1080×2400, a separately composed camera/layout, not a crop |
| `wp_<id>_thumb.webp` | 480×270, picker thumbnail of the landscape image |

WebP quality is 82 (method 6). If a file would exceed 350 KB, the quality steps down automatically.

## Scenes

| id | description |
| --- | --- |
| `atrium` | Default. A dark coffered nave in one-point perspective with fluted colonnades, a marble pavement with inlaid circles, a glossy floor reflection, and a green-white glow through a far arched portal. |
| `vitruvian` | A construction drawing in faint glowing ivory and cyan on ink-navy paper: a circle and square with a protractor ring, a golden-rectangle spiral, a dome elevation, Alberti pavement lines, rulers and dimension marks. |
| `monolith` | A dusk plain with floating black monoliths, stepped ziggurats and a row of gateways that cast long De Chirico shadows, under a violet-to-amber sky and heavy haze. |
| `duomo` | Looking up into a coffered dome with a windowed drum, a niched rotunda wall and a sunbeam from the oculus. Warm, and the lightest of the set. |
| `lattice` | An endless brutalist lattice of towers and bridges in teal fog over a glowing abyss, with tiny window lights, light strips on some bridges, and stairs on the undersides of bridges and up tower walls. |

## How it works

- **Rasteriser** (`Raster`): planar polygons are filled with Pillow to get coverage. The depth
  of each pixel then comes from an exact ray/plane intersection, which gives a true
  perspective z-buffer. Shaders receive world position, normal and view ray. A mirrored
  pass renders the atrium's floor reflection.
- **Ray tracing**: the duomo intersects cylinders, a sphere and planes analytically, and
  ray-marches the light shaft at quarter resolution. Shadows on the monolith plain
  are analytic ray/box tests.
- **Filtering**: procedural lines and grids use pixel-footprint-aware coverage
  (`line_cov`, `box_cov`, `footprint`), so far patterns fade to their average tone instead of
  producing moiré.
- **Finishing** (`finish`): exponential/height fog, bloom, ACES-style tone mapping, a
  2× supersampled frame downscaled with LANCZOS, a vignette, softening and dimming of the
  central band where the UI sits, and a slightly soft film grain. The grain is
  deliberately low-frequency because lossy WebP removes per-pixel noise, and the dark
  gradients then band again.

To add or change a scene, write a `scene_<id>(W, H, portrait)` function that returns a linear
HDR frame plus finishing parameters, and register it in `SCENES`.
