# Kapy Client (Fabric 1.21.11)

A clean-room, buildable reimplementation of the **Kapy 5.9** Minecraft
Java client, rebuilt from the protected `Krypton_5.jar` in this repo
(569 classes, intermediary mappings, anti-tamper loader) as ordinary source
for **Fabric 1.21.11 only** (Java 21, Mojang mappings).

> The original jar cannot simply be decompiled back into a working project:
> its classes use intermediary names (`class_310` …), its entrypoint allocates
> instances reflectively and relabels everything at runtime, its assets are
> encrypted `.bin` files, and module name/description/category data is not in
> the bytecode at all — it is injected from `dev/kapy/data/modules.json`.
> So this project reproduces Kapy's *architecture and catalogue* exactly
> (same package `dev.kapy`, same 7 categories, same 92 modules, same
> setting types/fields, same event names) with fresh, readable code.

## Build & run

```bash
./gradlew build        # -> build/libs/kapy-5.9.5.jar
./gradlew runClient    # dev client; press Right Shift for the ClickGUI
```

Drop `build/libs/kapy-5.9.5.jar` into a Fabric 1.21.11 `mods/` folder.
Config is saved to `config/kapy.json`.

## Android / mobile launchers (Pojav, Zalith 2, ...)

Kapy is a pure-Java mod (no bundled natives, no custom GL shaders — rendering
is plain `GuiGraphics`), so the same jar works on ARM Android launchers that
run desktop Minecraft, not just on PC:

- **Requirements in the launcher profile:** Minecraft **1.21.11** + Fabric
  Loader (≥ 0.20.1) + Fabric API for 1.21.11, and a **Java 21** runtime
  (select it in Pojav/Zalith settings if your profile defaults to an older
  JRE — 1.21.11 itself needs Java 21). Renderer choice (VirGL / MoltenVK /
  GL4ES) is the launcher's; Kapy adds no GL requirements of its own.
- **Install:** put `kapy-5.9.5.jar` in the profile's `mods` folder like any
  Fabric mod.
- **Opening the ClickGUI without a keyboard:** tap the on-screen **Kc**
  button (top-left corner, drawn while no screen is open). It works like
  Right Shift on PC and can be turned off in Kapy+ settings → "Touch Button".
  Right Shift still works where a keyboard exists.
- **Touch use of the ClickGUI:** tap a module to toggle/select it, drag the
  module list to scroll. The layout adapts to small/portrait screens.
- **Crash-safety on mobile GLFW backends:** all raw GLFW polling
  (key state, cursor position, key names) is wrapped so that if a launcher's
  GLFW implementation doesn't support a call, that feature disables itself
  with a log warning instead of crashing the game. `java.awt` is not used
  (unreliable on Android JVMs), and config saves can never crash the tick
  loop on restricted storage.

## How it works

```
KapyEntrypoint (Fabric client entrypoint)
  └─ new KapyClient().initialize()
       ├─ ModuleRegistry.createAll()      92 modules, modules.json order
       ├─ ModuleManager.register(...)     list + by-class/by-name maps
       ├─ module.init()                   declares its settings
       ├─ KeybindSettings -> module keybinds
       └─ ConfigService.load()            config/kapy.json

Per tick (Fabric END_CLIENT_TICK + mixins):
  ClientTickEvent / PlayerTickEvent / WorldTickEvent
  KeyboardMixin  -> KeyInputEvent      (ModuleManager toggles by keybind)
  MouseMixin     -> MouseButtonEvent / MouseScrollEvent
  GuiMixin       -> HudRenderEvent     (HUD, Crosshair, ...)
  ConnectionMixin-> PacketSendEvent / PacketReceiveEvent (cancellable)
  GameModeMixin  -> AttackEvent
  MinecraftMixin -> ScreenOpenEvent    (cancellable)
```

### Categories

`ModuleCategory` (ordinals identical to the jar, keyed by `categoryOrdinal`
in `modules.json`):

| Ordinal | Enum | Display | Icon | Modules |
|---|---|---|---|---|
| 0 | `COMBAT` | Combat | `swords` | 24 |
| 1 | `MISC` | Misc | `misc` | 23 |
| 2 | `DONUT` | Donut | `donut` | 9 |
| 3 | `BASEFINDING` | BaseFinding | `basefinder` | 8 |
| 4 | `RENDER` | Render | `render` | 20 |
| 5 | `CLIENT` | Client | `client` | 6 |
| 6 | `VISUAL` | Visual | `render` | 2 |

### How modules work

A module is:

1. **A class extending `dev.kapy.module.Module`** whose constructor passes
   name, description, category and the original `dataValue` (one opaque long
   per module in `modules.json` — e.g. AutoPot `9`, its hotbar slot; it is
   *not* the keybind).
2. **Settings declared in `init()`** via `addSetting(...)`. Setting types
   mirror the jar: `BooleanSetting`, `NumberSetting`, `NumberRangeSetting`,
   `EnumSetting<E>`, `StringSetting`, `StringListSetting`, `ColorPaletteSetting`,
   `KeybindSetting`, `ItemSetting`/`ItemSetSetting`, `PositionSetting`, and the
   list/map variants (`BlockListSetting`, `OreListSetting`, `ChatMacroSetting`,
   `SellItemSetSetting`, `*ColorMapSetting`). Settings support visibility
   conditions (`setVisibility`) and change listeners (`onChanged`).
3. **Lifecycle**: `setEnabled(true)` registers the module on the reflection
   `EventBus` and then calls `onEnable()`; disabling calls `onDisable()` and
   unregisters. `toggle()` flips state. Toggle listeners fire afterwards and
   the config is queued for saving.
4. **Behaviour** lives in `@Subscribe`-annotated methods (`onPlayerTick`,
   `onHudRender`, `onAttack`, …). They only receive events while the module
   is enabled, sorted by `EventBus.PRIORITY_*` (highest first).
5. **Toggling**: by keybind (GLFW key codes; mouse binds are encoded as
   `-(button+1)`), by `KeybindSetting` with `moduleKeybind=true`, or by
   clicking in the ClickGUI. Hold-mode modules (`isHoldMode()`) stay enabled
   only while the key is held. ModuleManager ignores binds while any screen
   is open.

Example (the real `Sprint`):

```java
public class Sprint extends Module {
    public Sprint() {
        super("Sprint", "Module that automatically sprints for you", ModuleCategory.MISC, 0L);
    }

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        LocalPlayer player = event.player;
        player.setSprinting(player.input.keyPresses.forward() && !player.isCrouching());
    }
}
```

### ClickGUI

`dev.kapy.gui.ClickGuiScreen`, opened by the **Kapy+** module
(Right Shift polls in `KapyEntrypoint`, same as the original):
category tabs (left) → module list + search (middle) → settings (right).
Left-click a module to toggle, right-click to select it; click settings to
edit (booleans toggle, enums cycle, numbers step, keybind captures the next
key, strings are typed). Closing the screen disables the Kapy+ module.

### HUD / Crosshair

`HUD` draws watermark, info bar (name/FPS/time/TPS/ping/BPS), coordinates and
the enabled-module list (sorted by length/alphabetical/category).
`Crosshair` replaces the vanilla crosshair with a configurable one.

## What's implemented vs. scaffolded

Implemented (real logic, Mojang mappings 1.21.11):

- **Framework**: `Module`, `ModuleCategory`, `ModuleManager`, `EventBus` +
  `@Subscribe`, all setting types, `ConfigService`, 7 mixins, ClickGUI.
- **Modules**: `Sprint`, `Fullbright`, `AutoRespawn`, `FastPlace`,
  `NoHitDelay`, `AutoTotem` (basic offhand swap), `HUD`, `Crosshair`,
  `ClickGUI`/`Kapy+`, `AntiVanishAlert` (tab-vs-visible vanish detection +
  **Vanish Test** button that plays a Java Guardian scan animation; drawn
  with plain `GuiGraphics` fills and scaled from the GUI size, so it works
  on mobile/Pojav/Zalith too).

All other modules exist, are registered (92 total), toggle correctly, and
carry the **exact setting fields recovered from the original classes**
(via `javap`, e.g. AimAssist's 17 settings) with the **original enum values**
(`module/impl/mode/*`). Their tick/render logic is marked `TODO` in each
file — port it module by module into `@Subscribe` handlers; the settings,
GUI and config already work.

Roadmap: wire `Render3DEvent`/`SendMovementPacketsEvent` mixins, per-module
logic ports, HUD position dragging, colour-picker GUI, and the
notifications/radar/potions HUD elements.

## Adding a module

1. Create `dev/kapy/module/impl/MyModule.java` extending `Module`.
2. Declare settings as fields, register them in `init()`.
3. Add `@Subscribe` handlers for the events you need.
4. Add `modules.add(new MyModule());` to `ModuleRegistry.createAll()`.

## Examining the original jar

```bash
unzip -l Krypton_5.jar | head          # 695 entries, 569 .class files
javap -classpath /tmp/opencode/kapy -p dev.kapy.module.Module
python3 -c "import json; print(json.load(open('/tmp/opencode/kapy/dev/kapy/data/modules.json'))[:1])"
```

Key facts recovered that way: `fabric.mod.json` id `kapy_client_55`,
version `5.9`, Minecraft `1.21.11`, bundled Fabric API; 27 event classes;
19 setting types; 468 setting labels in `data/setting-labels.json`;
92 modules in `data/modules.json` (below). The jar's loader
(`KapyEntrypoint`) uses a preLaunch bootstrap with reflection/Unsafe
allocation, string relabelling and FNV-hashed module metadata
(`ModuleMetadata.prepare`) — that protection layer is intentionally **not**
reproduced; names/descriptions are plain constants here.

## Module catalogue (92 modules, from Krypton_5.jar `data/modules.json`)

### Combat (`COMBAT`, icon `swords`) - 24 modules

| Module | Class | Description |
|---|---|---|
| Aim Assist  | `AimAssist` | Automatically aims at players for you |
| Anchor Macro  | `AnchorMacro` | Automatically blows up respawn anchors for you |
| Anchor Optimizer  | `AnchorOptimizer` | Makes exploded anchors disappear instantly client-side so you can place the next one faster |
| Auto Crystal  | `AutoCrystal` | Automatically crystals fast for you |
| Auto Double Hand  | `AutoDoubleHand` | Automatically manages totems in offhand |
| Auto Hit Crystal  | `AutoHitCrystal` | Automatically hit-crystals for you |
| Auto Inv Totem  | `AutoInvTotem` | Automatically equips a totem in your offhand and main hand if empty |
| Auto Jump Reset  | `AutoJumpReset` | Automatically jumps when taking knockback |
| Auto Pot  | `AutoPot` | Automatically pots for you |
| Auto Totem **(implemented)** | `AutoTotem` | Automatically holds totem in your off hand |
| Crystal Optimizer  | `CrystalOptimizer` | Makes your crystals disappear faster client-side so you can place crystals faster |
| Double Anchor  | `DoubleAnchor` | Automatically Places 2 anchors |
| Elytra Swap  | `ElytraSwap` | Seamlessly swap between an Elytra and a Chestplate with a configurable keybinding |
| HitBox  | `HitBox` | Expands a player's hitbox. |
| Hover Totem  | `HoverTotem` | Equips a totem in offhand and optionally hotbar when hovering over one in inventory |
| Mace Bomber  | `MaceBomber` | Dive bomb targets with mace using elytra |
| Mace Swap  | `MaceSwap` | Switches to a mace when attacking. |
| No Hit Delay **(implemented)** | `NoHitDelay` | Doesn't let you miss your sword/axe hits |
| Potion Refill  | `PotionRefill` | Refills your hotbar with splash potions |
| Shield Breaker  | `ShieldBreaker` | Automatically breaks opponents shield |
| Spear Swap  | `SpearSwap` | Switches to a spear when attacking. |
| Static HitBoxes  | `StaticHitBoxes` | Expands a Player's Hitbox |
| Totem Offhand  | `TotemOffhand` | Switches to your totem slot and offhands a totem if you dont have one already or if HP is low |
| Trigger Bot  | `TriggerBot` | Automatically hits players for you |

### Misc (`MISC`, icon `misc`) - 23 modules

| Module | Class | Description |
|---|---|---|
| Auto Clicker  | `AutoClicker` | Automatically clicks for you |
| Auto Eat  | `AutoEat` | It detects whenever the hungerbar/health falls a certain threshold, selects food in your hotbar, and starts eating. |
| Auto Firework  | `AutoFirework` | Switches to a firework and uses it when you press a bind. |
| Auto Log  | `AutoLog` | Automatically logs off when someone is near you |
| Auto Loot  | `AutoLoot` | Automatically Loots for you |
| Auto Mine  | `AutoMine` | Module that allows players to automatically mine |
| Auto Reconnect  | `AutoReconnect` | Automatically reconnects when disconnected from a server |
| Auto Respawn **(implemented)** | `AutoRespawn` | Automatically respawns you when you die |
| Auto Tool  | `AutoTool` | Module that automatically switches to best tool |
| Auto Tpa  | `AutoTpa` | Module that helps you teleport streamers to you |
| Auto Walk  | `AutoWalk` | Automatically walks in a chosen direction |
| Cord Snapper  | `CordSnapper` | Sends base coordinates to a Discord webhook |
| Elytra Glide  | `ElytraGlide` | Starts flying when attempting to use a firework |
| FakePlayer  | `FakePlayer` | Spawns a client-side fake player you can hit and interact with |
| Fast Place **(implemented)** | `FastPlace` | Spams use action. |
| Freecam  | `Freecam` | Lets you move freely around the world without actually moving |
| Goon  | `Goon` |  |
| Key Pearl  | `KeyPearl` | Switches to an ender pearl and throws it when you press a bind |
| Key Wind Charge  | `KeyWindCharge` | Uses Wind Charge when you press the assigned key. |
| Name Protect  | `NameProtect` | Replaces your name with given one. |
| Skin Protect  | `SkinProtect` | Changes player skins to a specified player's skin |
| Sprint **(implemented)** | `Sprint` | Module that automatically sprints for you |
| Weather Notifier  | `WeatherNotifier` | Notifies you when the weather changes |

### Donut (`DONUT`, icon `donut`) - 9 modules

| Module | Class | Description |
|---|---|---|
| Admin List  | `AdminList` | Shows online admins with skin heads. Uses the main HUD opacity. |
| Anti Trap  | `AntiTrap` | Module that helps you escape Polish traps |
| Auto Sell  | `AutoSell` | Automatically Sells Chosen Item |
| Auto Spawner Sell  | `AutoSpawnerSell` | Automatically drops chosen items from spawner and sells them |
| Fake Pay  | `FakePay` | Sends a fake pay message in chat |
| Fake Stats  | `FakeStats` | Fake statistics on scoreboard |
| Item Dropper  | `ItemDropper` | Automatically drops chosen items from spawner |
| Netherite Finder  | `NetheriteFinder` | Finds netherites |
| Spawner Protect  | `SpawnerProtect` | Automatically mines spawners when someone is close |

### BaseFinding (`BASEFINDING`, icon `basefinder`) - 8 modules

| Module | Class | Description |
|---|---|---|
| Hole ESP  | `HoleESP` | Shows holes to check if someone has already found the base |
| Light Finder  | `LightFinder` | Renders all light sections for base finding |
| Seed Chunk Finder  | `SeedChunkFinder` | Finds suspicious chunks using configurable server seed |
| Spawner Beam  | `SpawnerBeam` | In singleplayer and multiplayer: beams spawners in already-loaded client chunks and reports their coordinates; never force-loads chunks. |
| Sus Chunk Finder  | `SusChunkFinder` | Finds probable base locations using plant and amethyst growth |
| Sus Chunk V2  | `SusChunkV2` | Second take on finding probable base locations, with smart filtering of the noise |
| Suspicious ESP  | `SuspiciousESP` | Detects suspicious entities and blocks |
| Tunnel Base Finder  | `TunnelBaseFinder` | Finds bases digging tunnel |

### Render (`RENDER`, icon `render`) - 20 modules

| Module | Class | Description |
|---|---|---|
| Aspect Ratio  | `AspectRatio` | Stretches the world like playing on a different resolution |
| Block ESP  | `BlockESP` | Highlights specific blocks through walls |
| Block Notifier  | `BlockNotifier` | Notifies you when specific blocks are detected |
| Block Outline  | `BlockOutline` | Customizes the outline around the block you're looking at |
| Crosshair **(implemented)** | `Crosshair` | Replaces the vanilla crosshair with a customizable one |
| Free Look  | `FreeLook` | Allows you to look around you without moving your head |
| Fullbright **(implemented)** | `Fullbright` | Lights up your world |
| HUD **(implemented)** | `HUD` | Customizable Display for client information |
| Inventory HUD  | `InventoryHUD` | Shows inventory slots with stack counts and durability |
| Jump Circles  | `JumpCircles` | Renders text ring at jump positions |
| Mob ESP  | `MobESP` | Highlights mobs through walls |
| Music HUD  | `MusicHUD` | Shows current track title, artwork and playback progress with adjustable overall Scale (0.5x–2x), lyric display and optional playback controls. |
| Name Tags  | `NameTags` | Displays customizable nametags above players and items |
| Ore Sim  | `OreSim` | Find ores using server seed |
| Pearl Trajectory  | `PearlTrajectory` | Predicts projectile trajectory with landing indicator |
| Player ESP  | `PlayerESP` | Renders players through walls |
| RealHitBox  | `RealHitBox` | Shows Players Actual HitBox |
| Storage ESP  | `StorageESP` | Renders storage blocks through walls |
| SwingSpeed  | `SwingSpeed` | Modifies your swing animation speed (visual only) |
| Target HUD  | `TargetHUD` | Target health and equipment. Hides automatically 10 seconds after the last attack. |

### Client (`CLIENT`, icon `client`) - 6 modules

| Module | Class | Description |
|---|---|---|
| Chat Macro  | `ChatMacro` | Bind chat messages and commands to keys |
| Discord Presence  | `DiscordPresence` | Displays Kapy as your presence on Discord. |
| FPS Boost  | `FPSBoost` | Applies a reversible low-cost graphics preset to improve frame rate |
| Kapy+ **(implemented)** | `ClickGUI` | Settings for the client |
| Proxy  | `Proxy` | Routes your Minecraft connection through a SOCKS proxy server. |
| Radio  | `Radio` | Plays fire music straight from German radio stations |

### Visual (`VISUAL`, icon `render`) - 2 modules

| Module | Class | Description |
|---|---|---|
| Anti Vanish Alert  | `AntiVanishAlert` | Local hint when a previously visible player remains in tab but disappears for 5 seconds; not proof of staff vanish. |
| Player Cosmetics  | `PlayerCosmetics` | Layered Angel or Dragon wings, flight-aware cape, 12 Christmas cosmetics and customizable avatar effects. Cherry blossoms, orbit stars, mist and aura have independent POV options. |
