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
- Check a change with `./gradlew build` (also runs the unit tests in `src/test`, Fabric only:
  fabric-loader-junit loads Minecraft; use JUnit assertions, not kotlin.test); to see the mod load, `:26.3-fabric:runServer`
  or `:26.3-neoforge:runServer` and look for `Vanilla Atlas ... for Minecraft` in the log.
