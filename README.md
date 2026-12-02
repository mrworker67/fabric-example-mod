# Kapy Client

A clean, black-themed client for **Minecraft Java Edition 1.21.11** on **Fabric**.

## Requirements

- Minecraft Java Edition **1.21.11** (the mod refuses to load on other versions)
- Fabric Loader 0.20.1+
- Fabric API for 1.21.11
- Java 21+

## Modules

The current modules live in the **Visuals** category and start disabled. **Combat**, **DonutSMP**, **Misc** and **Basefinding** are included as empty categories ready for future modules. Click a module row to open its settings, or click the toggle on the right of the row to enable it.

| Module | What it does | Settings |
| --- | --- | --- |
| Custom Sky | Turns the sky into an animated aurora night without changing fog | Sky theme, Aurora intensity |
| Custom Glint | Recolours the enchantment glint | Glint colour, Glint brightness, Rainbow glint, Rainbow speed |
| Item Physics | Lays dropped items flat on the ground | Flat tilt, Spin, Spin speed |
| Fullbright | Raises the light map with a smooth fade | Brightness |
| Block Outline | Recolours, resizes and pulses the block outline | Outline colour, Outline width, Outline opacity, Pulse |
| Zoom | Hold the zoom key for a smooth, closer look | Zoom amount, Smoothness |
| Viewmodel | Moves and scales the first-person hands | Horizontal offset, Vertical offset, Depth offset, Scale |
| Freelook | Looks around with a smooth camera that ignores block collision and hides your body while active | Camera distance, Look smoothing, Look sensitivity |

Every colour setting opens a full saturation/brightness picker with a hue bar, a live hex readout and twelve quick presets.

## Controls

- **Right Shift** - open or close the interface
- **C** - hold to zoom (with the Zoom module enabled)
- **Left Alt** - hold for freelook (with the Freelook module enabled)
- **Esc** - close the interface, go back from settings, or close the colour picker
- **Scroll wheel** - scroll a long module or settings list

Keys can be changed in **Options > Controls > Key Binds > Kapy Client**.

## Config

Modules and their settings are saved to `config/kapy.json` and loaded when the game starts.

## Versioning

Every time the files that go into the mod jar change, the patch version is bumped automatically:

```
1.0.0 -> 1.0.1 -> 1.0.2 -> ...
```

- `version.json` stores the current version and a fingerprint of the sources.
- `gradle.properties` is kept in sync by the build.
- The interface reads the live version from the mod metadata, so the jar name and the in-game version always match.

## Building

```bash
./gradlew build
```

The mod jar is written to `build/libs/`.

## License

CC0-1.0
