# LumenLightSpot

![LumenLightSpot](docs/thumbnail.png)

**Report issues to:** https://github.com/lumenmcsmp/LumenLightSpot/issues

A client-side light overlay for Minecraft 26.3 (Fabric, Java 25) that answers one question: where does the next torch go?

Hold a torch, lantern or any other light source and LumenLightSpot shows:

- **A light level grid**, every floor tile near you coloured by its block light, like the light level overlay in MiniHUD: red = 0 (mobs can spawn), orange = 0 but only at night, yellow = 1 to 3, green = 4 and up.
- **One suggested spot** for the next light, marked with a cyan beam and outline. The tiles it will light turn green.
- **Light level**, block and sky, where you stand, and the light of the item in your hand.

Nothing needs a game option or a command: the overlay turns on by itself when you pick up a light and off when you put it away.

**Requires [LumenUI](https://github.com/lumenmcsmp/LumenUI)** (shared GUI library) next to this mod in `mods/`. To build from source, put `lumenui-<version>+26.3.jar` (built from the LumenUI repo) in `libs/`.

## How the spot is chosen

It copies what you would do by hand with a light level overlay: find the dark zone, start at the first 0 next to a lit tile, and go 4 tiles into the dark. The light goes there. That is the only suggestion; place it and the next one appears. The 4 is a setting (`insideDepth`).

If the dark zone is shallower than that, the deepest tile of it is used. If nothing nearby is lit at all, the dark tile nearest you is used.

## Use

- The cycle-mode key (assign it in Controls; keybinds are unbound by default) cycles the mode: only while holding a light (default), always on, off.
- The settings are in Mod Menu (optional), or bind **Open settings** in Controls.
- Everything is also in `config/lumenlightspot.json`: scan radius, grid radius, how far into the dark the light goes, colours, and so on.

Keybinds are now unbound by default; assign them in Controls.

## Limits

- Works with shader packs (Iris). "See through terrain" cannot draw through walls while a shader pack is on, so it falls back to normal depth.
- Overworld rules: it treats block light 0 as spawnable. Nether and End have their own spawn light limits and are not modelled.
- A light is placed on the floor tile. Wall torches are not suggested.
- Only the area around you is scanned (12 blocks by default), and unloaded chunks count as dark.

## Credits

The idea of a light overlay comes from [Lighty](https://codeberg.org/SchmarrnDevs/Lighty) (Apache-2.0), which was inspired by LightLevel and Light Overlay. No Lighty code is used here.

## Build

`./gradlew build` with JDK 25. Output is in `build/libs/`.
