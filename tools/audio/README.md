# Procedural audio

Every music loop, intro stinger and UI sound in
`app/src/main/assets/sounds/` is generated from scratch by
`generate_audio.py`. No samples or third-party recordings are used: the
script synthesises everything with numpy/scipy (additive, FM and subtractive
voices, ADSR envelopes, an 8-line FDN reverb, chorus, ping-pong delay and a
soft limiter).

## Regenerating

Requirements: Python 3 with numpy 2.x and scipy, and `ffmpeg` built with
`libvorbis`.

```sh
python3 tools/audio/generate_audio.py               # everything (~1.5 min)
python3 tools/audio/generate_audio.py --only nexus,confirm
python3 tools/audio/generate_audio.py --keep-wav    # keep the WAV masters
```

The script renders 48 kHz stereo float WAVs into `build/tmp/audio` (it sets
`TMPDIR=build/tmp` for ffmpeg), encodes them to Ogg Vorbis (`-q:a 4`; use
`--q-music` to lower the loops if the APK budget gets tight), runs the
checks below, and deletes `build/tmp/audio` at the end. The fixed seeds and
bit-exact Ogg muxing make the output byte-identical on every run.

Checks printed for each file: decoded length; the jump between the last
and first sample of each loop compared with the file's normal sample-to-sample
steps; RMS of the first and last 50 ms; HF energy across the loop seam;
integrated loudness (our own BS.1770 meter plus ffmpeg `ebur128`); peak and
clipped-sample count; and the total size. If a check fails, the script exits
with a non-zero status.

## How the loops stay seamless

Loops are rendered circularly. A note, delay echo or reverb tail that runs
past the end of the loop is wrapped onto its start, the LFOs complete a whole
number of cycles per loop, and the filters are pre-rolled with the end of the
signal. The file is cut on a bar boundary, and its last sample flows straight
into its first. Play the files with gapless looping (`MediaPlayer.setLooping` or
ExoPlayer `REPEAT_MODE_ONE`).

Each `_intro` file is a short stinger, a whole number of beats long at the
track's tempo. It ends on the dominant chord with a reverse-reverb swell that
resolves into bar 1 of the loop, so start the loop right after the intro ends.

## Files

| File | Length | Content |
|------|--------|---------|
| `music/nexus.ogg` | 80.0 s (32 bars, 96 BPM) | Default theme. D major, maj7/9 harmony, glass-bell arpeggios over warm pads, FM-bell lead, light shaker/hat, soft kick |
| `music/nexus_intro.ogg` | 3.75 s (6 beats) | Gmaj9 bell bloom, rising A9sus4 arpeggio, swell into the loop's Dmaj9 |
| `music/dynamic.ogg` | 70.2 s (24 bars, 82 BPM) | Material You theme. F major lo-fi: swung rhodes comping, soft flute-like lead, rhodes solo |
| `music/dynamic_intro.ogg` | 3.66 s (5 beats) | Rolled Fmaj9, then C9sus4 with a lead pickup into Gm9 |
| `music/solid.ogg` | 71.1 s (32 bars, 108 BPM) | Solid-colour theme. D dorian: 3-against-4 pulsing bass arpeggio, marimba motif, glass tones |
| `music/solid_intro.ogg` | 4.44 s (8 beats) | Low boom, bass arpeggio fading in over Em7, then A7sus4 and a swell into Dm9 |
| `music/cathedral.ogg` | 80.0 s (20 bars, 60 BPM) | Extra track. Four-part modal choir (D dorian, with a D mixolydian phrase), lute, recorder descant, distant bells, long reverb |
| `music/monolith.ogg` | 80.0 s (20 bars, 60 BPM) | Extra track. C pedal drone, evolving pads, distant metallic hits, sparse glass motif |
| `sfx/navigate.ogg` | 55 ms | Soft tick for moving focus between rows |
| `sfx/cover.ogg` | 150 ms | Glassy band-swept whoosh for moving between covers |
| `sfx/confirm.ogg` | 250 ms | Bright two-note chime (A5 to E6) |
| `sfx/back.ogg` | 200 ms | Inverse chime, lower and softer (E5 to A4) |
| `sfx/swap.ogg` | 400 ms | Sparkling glass arpeggio for a theme or wallpaper change |
| `sfx/open.ogg` | 300 ms | Airy rising sweep for a panel or blade opening |
| `sfx/error.ogg` | 250 ms | Soft, low double blip |
| `sfx/launch.ogg` | 1.2 s | Rising Dmaj9 swell with a bell strike at the top |

SFX lengths are the nominal sound. Each file also has 4 ms of silence before the
sound and 20 ms after it, so Vorbis pre-echo and the encoder's end trim never
touch the sound. Every SFX peaks near -6 dBFS. The loops are mastered to
-18 LUFS integrated, with peaks between -3.5 and -6 dBFS.
