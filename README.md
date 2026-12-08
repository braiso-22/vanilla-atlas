# Vanilla Atlas

A vanilla-feeling map folder for Minecraft.

Carry the atlas in your off-hand and it always shows the map closest to where you are,
switching on its own as you walk. Put empty maps inside and they are filled in as you
explore the places that have no map yet. No minimap, no HUD, no waypoints: you still
have to craft maps and explore to chart your world.

> Status: project skeleton. The mod loads, but has no features yet.

## Targets

| Minecraft | Fabric | NeoForge |
|---|---|---|
| 26.3 | yes | yes |
| 26.4 | yes | waiting for Kotlin for Forge |

Written in Kotlin (Mixin classes stay as thin Java shims). Players need
[Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin) + Fabric API, or
[Kotlin for Forge](https://modrinth.com/mod/kotlin-for-forge) on NeoForge.

## Development

Built with [Stonecutter](https://stonecutter.kikugie.dev/): one `src/` for every Minecraft
version and loader, with `versions/{minecraft}-{loader}` subprojects. Needs JDK 25 (Gradle
downloads it if missing).

```sh
./gradlew build                          # every version and loader
./gradlew :26.3-fabric:test              # unit tests (Fabric only)
./gradlew :26.3-fabric:runGameTest       # end-to-end game tests in a server (Fabric only)
./gradlew :26.3-fabric:runClientGameTest # end-to-end in a real client; opens a window
./scripts/record-videos.sh                # videos of each feature into videos/; needs ffmpeg
./gradlew :26.3-fabric:runClient         # play in dev (also :26.3-neoforge:runClient, ...)
./gradlew buildAndCollect                # jars into build/libs/<mod version>/
./gradlew "Set active project to 26.3-neoforge"   # switch the code the IDE sees
./gradlew "Reset active project"         # run before committing
```

Versions of Minecraft, loaders and dependencies live in `stonecutter.properties.toml`.

## Docs

- [Idea and design notes](docs/idea.md) (in Spanish): the original idea, technical
  decisions and how to present the mod on the web.

## License

[MIT](LICENSE)
