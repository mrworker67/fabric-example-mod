# Donutsmp Client 🍩

A small, donut-flavoured, **client-side only** mod for Minecraft **1.21.11**
(Fabric) with a custom click GUI. Modules are organised in categories
(**Render**, **World**, **Misc**, **Donutsmp**).

## Modules

| Module  | Category | What it does |
|---------|----------|--------------|
| Freecam | Render   | Freezes your (invisible) body and detaches the camera so you can look/fly around freely. Speeds 1-5. |
| Fly     | World    | Actually moves your real character through the world: chunks load, everything renders normally. Speed 1-10. |

Freecam and Fly both control your body, so they are mutually exclusive.

Modules are **activated from the click GUI only** - the key names shown next
to a module are display-only and never toggle anything in-game. Press the
Click GUI key (Right Shift by default) and click a module (or its Enabled
switch) to turn it on or off.

### Fly / anticheat note
Fly works by replacing the vanilla keyboard input with a silent one and
writing normal movement velocities every tick, then sending completely
ordinary movement packets. Vanilla and lenient servers accept this. There is
**no way for a client-side mod to reliably bypass serious server-side
anticheats** (Grim, Vulcan, NCP, ...) - those validate movement on the server
and cannot be fooled from the client. Speeds stay between 0.08 and 0.8 blocks
per tick, far under vanilla's per-packet limits, but "bypass every
anticheat" is not something any client mod can honestly promise.

## Click GUI

Open with **Right Shift** (rebindable) and close with the same key or ESC.
Clicking a module toggles it and shows its settings; right-click selects
without toggling. The **Donutsmp** page holds the client settings:

- **Pink theme** switch (pink by default; glaze-orange alternative)
- Click GUI open key (the only real keybind)

Settings are saved to `config/donutsmp.json`. Nothing is ever sent to the
server beyond the normal client-side keybinds/settings living in your config.

## Controls

| Action         | Default |
|----------------|---------|
| Open/close Click GUI | R Shift |
| Toggle a module | Click it in the Click GUI |
| Freecam move   | WASD + Space/Shift |
| Fly move       | WASD + Space/Shift |

## Usage

1. Run `./gradlew build` (Java 21+).
2. Grab `build/libs/donutsmp-1.1.0.jar`.
3. Drop it into your Fabric instance's `mods` folder together with
   [Fabric API](https://modrinth.com/mod/fabric-api) for 1.21.11.

## License

CC0 - see `LICENSE`. Feel free to learn from it and use it in your own
projects.
