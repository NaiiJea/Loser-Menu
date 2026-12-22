# Loser Menu

Client-only multi-version Fabric mod replacing the vanilla title screen with a custom monochrome obsidian/glass `LoserTitleScreen`, `LoserPlayScreen`, and `LoserSettingsScreen`.

## Supported Targets

Managed with [Stonecutter](https://stonecutter.kikugie.dev/):

- **`1.21.11`** — Java 21, obfuscated Fabric (`net.fabricmc.fabric-loom-remap`, Yarn mappings)
- **`26.4.1`** — Java 25, unobfuscated Fabric (`net.fabricmc.fabric-loom`, official Mojang names)

Shared assets (fonts, shaders, `loser_logo.png`, custom panorama faces, `META-INF/OFL.txt`, and `LICENSE`) live in `src/main/resources` and the repository root. Version-specific API differences (such as `DrawContext` vs `GuiGraphics` and `MinecraftClient` vs `Minecraft`) are isolated in `MenuRenderAdapter` and Stonecutter comment blocks inside `MinecraftClientMixin`.

## Requirements

- Gradle Wrapper (included, Gradle 9.9.4)
- **Java 21** JDK to build `1.21.11`
- **Java 25** JDK to compile `26.4.1` (see Toolchain Setup below)
- Fabric Loader `0.20.1+`
- Fabric API

## Development

Build all configured targets (on Java 21, `1.21.11` compiles and remaps cleanly while `26.4.1` resolves dependencies and skips compilation until Java 25 is installed):

```sh
./gradlew build --no-daemon
```

Build a specific target:

```sh
./gradlew :1.21.11:build --no-daemon
./gradlew :26.4.1:build --no-daemon
```

Run a development client for the active target:

```sh
./gradlew :1.21.11:runClient
```

Switch the active Stonecutter source target in your IDE:

```sh
./gradlew "Set active project to 1.21.11"
./gradlew "Set active project to 26.4.1"
./gradlew "Reset active project"
```

### Java 25 Toolchain Setup (for `26.4.1`)

Minecraft `26.4.1` requires Java 25 and Fabric Loom `1.18+`. `settings.gradle` automatically selects Fabric Loom `1.17.21` when running on Java 21 (for `1.21.11`) and Fabric Loom `1.20.2` when running on Java 25 (for `1.21.11` and `26.4.1`).

To compile `:26.4.1:build`:

1. Install an Eclipse Temurin / OpenJDK 25 JDK.
2. Point `JAVA_HOME` (or `-Dorg.gradle.java.home=/path/to/jdk-25`) to JDK 25.
3. Run `./gradlew :26.4.1:build --no-daemon`.

On JDK 21, you can still verify Fabric API and Loader dependency resolution for `26.4.1`:

```sh
./gradlew :26.4.1:dependencies --configuration fabricCompileVerify --no-daemon
```

## Status

Custom monochrome obsidian/glass title screen (`LoserTitleScreen`), Play screen (`LoserPlayScreen`), and Settings screen (`LoserSettingsScreen`).

## Custom Panorama

To use a custom title screen cubemap via a resource pack, provide all six faces at:

`assets/loser-menu/textures/gui/title/background/panorama_0.png` through `panorama_5.png`

If any face is missing, Loser Menu falls back cleanly to the vanilla rotating panorama.

## License

This project is licensed under the GNU General Public License v3.0 (`GPL-3.0-only`). See [LICENSE](LICENSE) for details.
