# Kapy Client

A clean, black-themed client for **Minecraft Java Edition 1.21.11** on **Fabric**.

## Requirements

- Minecraft Java Edition **1.21.11** (the mod refuses to load on other versions)
- Fabric Loader 0.20.1+
- Fabric API for 1.21.11
- Java 21+

## Modules

The current modules live in the **Visuals**, **DonutSMP** and **HUD** categories. Gameplay modules start disabled; HUD cards start visible. **Combat**, **DonutSMP**, **Misc** and **Basefinding** are included as empty categories ready for future modules. Click a module row to open its settings, or click the toggle on the right of the row to enable it.

| Module | What it does | Settings |
| --- | --- | --- |
| Custom Sky | Turns the sky into an animated aurora night without changing fog | Sky theme, Aurora intensity |
| Custom Glint | Recolours the enchantment glint | Glint colour, Glint brightness, Rainbow glint, Rainbow speed |
| Item Physics | Lays dropped items flat on the ground | Flat tilt, Spin, Spin speed |
| Fullbright | Raises the light map with a smooth fade | Brightness |
| Block Outline | Recolours, resizes and pulses the block outline | Outline colour, Outline width, Outline opacity, Pulse |
| Zoom | Hold the zoom key for a smooth, closer look | Zoom amount, Smoothness |
| Viewmodel | Moves and scales the first-person hands | Horizontal offset, Vertical offset, Depth offset, Scale |
| Freelook | Looks around with a smooth camera that ignores block collision, shows your body and hides the first-person hand | Camera distance, Look smoothing, Look sensitivity |
| Storage ESP | Outlines storage blocks through walls with type labels and optional crosshair tracers | Outline colour, Outline thickness, Tracers, Tracer thickness, Chest, Trapped chest, Ender chest, Shulker box, Barrel, Piston, Sticky piston, Mob spawner, Hopper |
| Player ESP | Outlines other players through walls with health bars, name/distance tags and optional tracers | Outline colour, Outline thickness, Tracers, Tracer thickness |
| AntiVanish | Detects hidden or vanished players through player-list, entity, waypoint, team and interaction leaks, then plays an elder guardian alert with the configured head | Guardian faces, Admins, Admins detector, Alert test, Detect range, Guardian jumpscare, Alert sound, Chat alert, Show boxes, Tracers, Box colour |
| Cosmetic | Draws a glowing aura, halo, wings, crown or orbit around you; best seen in third person or with Freelook | Style, Colour, Size, Glow, Animation speed, Pulse, Rainbow, Other players, Show cosmetics |

Every colour setting opens a full saturation/brightness picker with a hue bar, a live hex readout and twelve quick presets. Text settings can be edited by clicking the field; press Enter or Esc to finish.

AntiVanish only watches the client's own packets, so it works on any server. It combines several weak signals instead of trusting one: player-info entries that are explicitly unlisted, team entries for unknown names, locator-bar waypoints for unlisted players, player entities that are not in the tab list, entity packets for IDs that do not exist, and container animations with no visible player nearby. Hidden players must stay hidden for a moment and be inside the configured range before an alert fires. Movement is not required: a staff member who vanishes while standing still still triggers the alert, and the last-seen position is kept so an entity removed by the vanish plugin still has a location. NPCs and normal logouts stay quiet.

**Alert test** closes the interface and plays the full guardian alert immediately, including the sound and the configured face, so the animation can be checked without waiting for a vanish.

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
1.1.0 -> ... -> 1.1.10 -> 1.2.0 -> ... -> 1.2.10 -> 1.3.0 -> ...
```

Each minor line allows ten patches; the next change after `x.y.10` starts `x.(y+1).0`.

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
