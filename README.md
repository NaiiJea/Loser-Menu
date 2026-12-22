# Loser Menu

Client-only Fabric mod for Minecraft 1.21.11 that replaces the vanilla title screen with a custom `LoserTitleScreen`.

## Requirements

- Java 21
- Minecraft 1.21.11
- Fabric Loader 0.20.1+
- Fabric API

## Development

Build the mod JAR:

```sh
./gradlew build
```

Run a development client:

```sh
./gradlew runClient
```

## Status

Custom monochrome obsidian/glass title screen (`LoserTitleScreen`), Play screen (`LoserPlayScreen`), and Settings screen (`LoserSettingsScreen`).

## Custom Panorama

To use a custom title screen cubemap via a resource pack, provide all six faces at:

`assets/loser-menu/textures/gui/title/background/panorama_0.png` through `panorama_5.png`

If any face is missing, Loser Menu falls back cleanly to the vanilla rotating panorama.

## License

This project is licensed under the GNU General Public License v3.0 (`GPL-3.0-only`). See [LICENSE](LICENSE) for details.
