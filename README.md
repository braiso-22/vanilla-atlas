# Vanilla Atlas

A vanilla-feeling map folder for Minecraft.

Carry the atlas in your hand and it always shows the map closest to where you are,
switching on its own as you walk. Put empty maps inside and they are filled in as you
explore the places that have no map yet. No minimap, no HUD, no waypoints: you still
have to craft maps and explore to chart your world.

## Features

### The right map, always in hand

Hold the atlas in your off-hand and it looks just like a vanilla map, showing the stored map
that covers where you stand. Walk into another map's area and it turns the page by itself.
It also works in the main hand and with both hands, like a normal map.

![Walking with the atlas in the off-hand](docs/media/1-mapa-en-mano.gif)

### Put maps in

Drop maps onto the atlas in your inventory, like with a bundle: filled maps and stacks of
empty maps. There is no limit on filled maps; up to 64 empty maps fit in.

![Putting maps into the atlas](docs/media/2-meter-mapas.gif)

### Empty maps chart new places

While you hold the atlas, it spends one of its empty maps whenever you reach a place that
none of its maps covers. The new maps follow the vanilla map grid, so they line up with each
other and with the ones you made by hand. In creative mode empty maps are not used up.

### Browse your maps

Right-click with the atlas to open it:

- **Maps:** a list of every map, row by row from north to south, with one tab per scale.
  Click a map to take it out.
- **Map:** your maps laid out where they are, like one big map of the world. Drag it around
  and zoom with the mouse wheel.
- Only the maps of the dimension you are in are shown, with a button to look at the others.
- The scale tab you pick is the one the atlas prefers to show in your hand.

![The list of maps](docs/media/3-lista-de-mapas.gif)

![The map view](docs/media/4-vista-de-mapa.gif)

### Travel with ender pearls

Put up to 16 ender pearls in the atlas, in their own slot next to the empty maps (or drop them
onto the atlas in your inventory). In the **Map** view, right-click a place you have already
discovered on one of your maps: it is marked with its coordinates and a **Travel** button. One
pearl takes you there, landing on safe ground, as if you had thrown it: same damage, same
cooldown, and now and then an endermite. Places your maps have not discovered yet, and other
dimensions, are out of reach. In creative mode pearls are not used up.

Servers can turn it off with `/gamerule vanilla_atlas:teleport false`.

![Travelling with ender pearls](docs/media/6-viajar.gif)

### Empty the atlas

Shift + right-click with the atlas in hand drops all its maps and pearls, like emptying a bundle.

![Emptying the atlas](docs/media/5-vaciar.gif)

### Advancements

Ten advancements in their own tab, there from the start, from getting your first atlas to charting a
5×5 area, travelling with ender pearls, filling an atlas with 64 different maps or collecting a map of every explorer and
treasure map destination. Two of them are hidden.

### Crafting

1 leather + 1 empty map, shapeless. The new atlas is empty. The recipe shows up in the recipe
book as soon as you pick up leather.

Zooming, copying and locking maps still happens at the cartography table: take the maps out
of the atlas and use them as usual.

## Requirements

| Minecraft | Fabric | NeoForge |
|---|---|---|
| 26.1 | yes | yes |
| 26.2 | yes | yes |
| 26.3 | yes | yes |
| 26.4 | yes | yes |

On Fabric it needs [Fabric API](https://modrinth.com/mod/fabric-api) and
[Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin); on NeoForge,
[Kotlin for Forge](https://modrinth.com/mod/kotlin-for-forge). Install it on both the client
and the server.

## Development

Written in Kotlin (Mixin classes stay as thin Java shims). Built with
[Stonecutter](https://stonecutter.kikugie.dev/): one `src/` for every Minecraft version and
loader, with `versions/{minecraft}-{loader}` subprojects. Needs JDK 25 (Gradle downloads it
if missing).

| Minecraft | Fabric | NeoForge |
|---|---|---|
| 26.1 | yes | yes |
| 26.2 | yes | yes |
| 26.3 | yes | yes |
| 26.4 | yes | yes |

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

### Releasing

Pushing to `main` builds and tests the mod. When `mod.version` in
`stonecutter.properties.toml` has no `v<version>` tag yet, the
[release workflow](.github/workflows/build.yml) also publishes the Fabric and NeoForge jars to Modrinth,
updates the Modrinth description from this README (everything above «Development») and
creates the tag and a GitHub release. So, to release:

1. Add a `## <version>` section at the top of [CHANGELOG.md](CHANGELOG.md).
2. Bump `mod.version`.
3. Push to `main`.

Pushes that only change Markdown files or `docs/` skip the workflow. When they change the README or
its images, [another workflow](.github/workflows/modrinth-description.yml) updates the Modrinth
description, without a release ([scripts/modrinth-description.sh](scripts/modrinth-description.sh)),
and [a third one](.github/workflows/modrinth-gallery.yml) makes the Modrinth gallery the GIFs
listed in [docs/media/gallery.tsv](docs/media/gallery.tsv).

Versions ending in `-alpha…` or `-beta…` are published as alpha or beta.

The GIFs in `docs/media/` come from `scripts/record-videos.sh`:
`ffmpeg -i videos/<name>.mp4 -vf "fps=10,scale=640:-1:flags=lanczos,split[a][b];[a]palettegen=max_colors=128:stats_mode=diff[p];[b][p]paletteuse=dither=bayer:bayer_scale=4:diff_mode=rectangle" docs/media/<name>.gif`.

## Docs

- [Idea and design notes](docs/idea.md) (in Spanish): the original idea, technical
  decisions and how to present the mod on the web.
- [Requirements](docs/requisitos/README.md) (in Spanish), one file per topic.

## License

[MIT](LICENSE)
