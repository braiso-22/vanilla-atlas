# Vanilla Atlas

Minecraft mod (Fabric + NeoForge) in Kotlin. Idea and decisions: `docs/idea.md`.
Talk to the user in Spanish; docs under `docs/` are in Spanish.

## Requirements

- Gather requirements "grill me" style: probing questions in batches of five, each with a
  recommended answer, until the topic has no open questions. If the `grill-me` skill
  (plugin `mattpocock-skills@claude-plugins-official`) is installed, use it.
- Store them in `docs/requisitos/`, one Markdown file per topic, listed in
  `docs/requisitos/README.md`. Each file has «Decidido» (dated decisions) and «Abierto».
- Close a feature's open questions before implementing it.

## Code

- Stonecutter: one `src/` for every Minecraft version and loader; loader-specific code
  goes inside `//? if fabric {` / `//? if neoforge {` blocks. Run
  `./gradlew "Reset active project"` before committing.
- Mod code in Kotlin; `@Mixin` classes in Java (`vanillaatlas.mixin`), only forwarding to Kotlin.
- The Kotlin plugin version must not be newer than the Kotlin bundled with Kotlin for Forge.
- Versions of Minecraft, loaders and dependencies: `stonecutter.properties.toml`.
- Check a change with `./gradlew build`. On Fabric it also runs:
  - unit tests in `src/test` (fabric-loader-junit loads Minecraft; use JUnit assertions, not
    kotlin.test). For pure logic.
  - game tests in `src/gametest` (`:26.3-fabric:runGameTest`): end-to-end in a real server with
    a mock player; simulate clicks through `inventoryMenu.clicked`. Every new behaviour gets one.
    Tick the atlas (`inventoryTick`) in tests as the game would, or interactions get missed.
- Client game tests (`:26.3-fabric:runClientGameTest`, same folder): a real client driven with
  key bindings, for what needs client and server together (creative mode, prediction, screens).
  They open a game window, so `build` does not run them: run them when touching those areas.
- Before fixing a bug, write the test that reproduces it and see it fail.
- Since 26.x, mouse buttons and keys are not GLFW codes: use `InputConstants`
  (`MOUSE_BUTTON_LEFT` is 1, `KEY_ESCAPE` is 41), in the mod and in client tests.
- `scripts/record-videos.sh` records short videos of each feature into `videos/` (ignored by
  git), driven by `src/gametest/kotlin/vanillaatlas/gametest/AtlasVideos.kt`.
- To see the mod load: `:26.3-fabric:runServer` or `:26.3-neoforge:runServer`, look for
  `Vanilla Atlas ... for Minecraft` in the log.
- Releases: bump `mod.version` and add its `## <version>` section to `CHANGELOG.md`; pushing to
  `main` publishes it (`.github/workflows/build.yml`, see «Releasing» in the README).
