# Changelog

## 0.3.2
- Fix: crash when the overlay was on far above the build limit (elytra) or deep in the void
- An unreadable `config/lumenlightspot.json` is no longer replaced with the defaults on start (copy kept as `.broken`); `NaN` values no longer crash
- With suggested spots off, the info text no longer says that no single light helps
- Mode message says LumenLightSpot

## 0.3.1
- Keybinds are now unbound by default; assign them in Controls

## 0.3.0
- Renamed from LightSpot to LumenLightSpot. Mod id is now `lumenlightspot`, package `dev.lumenmc.lightspot`, jar `lumenlightspot-<version>+26.3.jar`. Remove the old `lightspot` jar when you install this one.
- Config moved to `config/lumenlightspot.json`. The old `config/lightspot.json` is copied once on first start and left in place.
- Key bindings and the key category use new ids, so a rebound key resets to its default.
- Now needs LumenUI 0.3.0 (the renamed LeivurUI).
- Fixed the key category name missing from the controls screen.
- Light level grid: floor tiles are coloured by block light (red 0, yellow 1-3, green 4+), like MiniHUD. Settings: `showGrid`, `gridRadius`, `lowColor`.
- The suggestion now follows the by-hand method: one spot, `insideDepth` (4) tiles past the first dark tile. Replaces the greedy cover and the `maxSpots` / `minGain` settings.
- The overlay now draws through the game's own render queue with vanilla render types, so it shows with shader packs (Iris). "See through terrain" still uses its own pipelines and is ignored while a shader pack is running.

## 0.1.0
- Light overlay that turns on when you hold a light source: dark spawnable tiles, suggested torch spots, light level at your feet.
- Planner for the spots, using the held item's real light level, run off the game thread.
- `G` cycles the mode, settings screen, `config/lightspot.json`.
