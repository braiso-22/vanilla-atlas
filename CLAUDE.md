<!-- plantilla:inicio -->
<!-- Common block of every mod made from https://github.com/braiso-22/minecraft-mod-template.
     Change it in the template and bring it here with scripts/sync-template.sh. -->
# Shared rules

Minecraft mod (Fabric + NeoForge) in Kotlin, made from the template
`braiso-22/minecraft-mod-template`. Talk to the user in Spanish; docs under `docs/` are in Spanish.

## Template

- Shared files (build scripts, workflows, `scripts/`, `DomainRuleTest`, `ClientCompat.kt`,
  `docs/requisitos/plantilla.md`, this block) come from the template: change them there, then run
  `scripts/sync-template.sh` in each mod. The list is in that script.
- Everything specific to the mod lives in `stonecutter.properties.toml` (id, name, package,
  versions, Modrinth ID), `src/`, `docs/` and the part of this file after the block.

## Requirements

- Gather requirements "grill me" style: probing questions in batches of five, each with a
  recommended answer, until the topic has no open questions. If the `grill-me` skill
  (plugin `mattpocock-skills@claude-plugins-official`) is installed, use it.
- Store them in `docs/requisitos/`, one Markdown file per topic, listed in
  `docs/requisitos/README.md`. Each file has «Decidido» (dated decisions) and «Abierto».
- Close a feature's open questions before implementing it.

## Versions

- Every Minecraft 26.x drop (unobfuscated code; no 1.21.x), on Fabric and NeoForge: one build
  per drop, whose `mod.mc_compat` covers all its patches (`mod.mc_build` picks the patch to build
  against). A new drop is a new `["26.x"]` block in `stonecutter.properties.toml`: `settings.gradle.kts`
  reads the projects from there.
- The Kotlin plugin version must not be newer than the Kotlin bundled with Kotlin for Forge.

## Code

- Stonecutter: one `src/` for every Minecraft version and loader; loader-specific code
  goes inside `//? if fabric {` / `//? if neoforge {` blocks, version-specific code inside
  `//? if >=26.x {`. Run `./gradlew "Reset active project"` before committing. Stonecutter reads
  an apostrophe inside a backticked name (``fun `can't be empty`()``) as a char literal and fails:
  write `cannot`.
- Domain apart from Minecraft, when the mod has rules of its own (more than registering things):
  they go in `<mod.package>.domain`, plain Kotlin with no imports of Minecraft, Mojang or the
  loaders and no Stonecutter comments, tested with plain JUnit tests. Minecraft code around it
  only translates game events into domain calls; that is where versions and loaders differ.
  `DomainRuleTest` enforces it.
- Data generation, when the mod has it: Fabric only, once per drop, into `src/generated/<drop>/`
  (shared by both loaders); commit the result. Enabled by a `fabric-datagen` entrypoint in
  `fabric.mod.json`; run `./gradlew :<version>-fabric:runDatagen` after changing a provider, as a
  command of its own (not together with `build`).
- Mod code in Kotlin; `@Mixin` classes in Java (`<mod.package>.mixin`), only forwarding to Kotlin.
- Check a change with `./gradlew build`. On Fabric it also runs:
  - unit tests in `src/test` (fabric-loader-junit loads Minecraft; use JUnit assertions, not
    kotlin.test). For pure logic, the domain first.
  - game tests in `src/gametest` (`:<version>-fabric:runGameTest`): end-to-end in a real server
    with a mock player; simulate clicks through `inventoryMenu.clicked`. Every new behaviour gets
    one. Tick items (`inventoryTick`) in tests as the game would, or interactions get missed.
- Client game tests (`:<version>-fabric:runClientGameTest`, same folder): a real client driven with
  key bindings, for what needs client and server together (creative mode, prediction, screens).
  They open a game window, so `build` does not run them: run them when touching those areas.
  Fabric's test input clicks without modifiers, so shift-click with `context.shiftClick()`
  (`ClientCompat.kt`, shared), not by holding Shift; holding the sneak key is fine for sneaking.
- Before fixing a bug, write the test that reproduces it and see it fail.
- Since 26.x, mouse buttons and keys are not GLFW codes: use `InputConstants`
  (`MOUSE_BUTTON_LEFT` is 1, `KEY_ESCAPE` is 41), in the mod and in client tests.
- To see the mod load: `:<version>-fabric:runServer` or `:<version>-neoforge:runServer`, look for
  `<mod name> ... for Minecraft` in the log.

## Releases

- Bump `mod.version` and add its `## <version>` section to `CHANGELOG.md`; pushing to `main`
  publishes it to Modrinth when `publish.modrinth_id` is set (`.github/workflows/build.yml`, see
  «Releasing» in the README).
<!-- plantilla:fin -->

# Vanilla Atlas

Idea and decisions: `docs/idea.md`; requirements in `docs/requisitos/`.

- `scripts/record-videos.sh` records short videos of each feature into `videos/` (ignored by
  git), driven by `src/gametest/kotlin/vanillaatlas/gametest/AtlasVideos.kt`. The README GIFs and
  the Modrinth gallery (`docs/media/`) come from them.
- Tick the atlas (`inventoryTick`) in game tests as the game would, or interactions get missed.
- The domain (`vanillaatlas.domain`) is being extracted step by step: move a rule there when
  touching it.
