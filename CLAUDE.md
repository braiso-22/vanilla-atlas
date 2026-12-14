<!-- plantilla:inicio -->
<!-- plantilla:fin -->

# Vanilla Atlas

Idea and decisions: `docs/idea.md`; requirements in `docs/requisitos/`.

- `scripts/record-videos.sh` records short videos of each feature into `videos/` (ignored by
  git), driven by `src/gametest/kotlin/vanillaatlas/gametest/AtlasVideos.kt`. The README GIFs and
  the Modrinth gallery (`docs/media/`) come from them.
- Tick the atlas (`inventoryTick`) in game tests as the game would, or interactions get missed.
- The domain (`vanillaatlas.domain`) is being extracted step by step: move a rule there when
  touching it.
