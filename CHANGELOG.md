# Changelog

Each `## <version>` section is published as that version's changelog on Modrinth and GitHub.

## 0.4.1

- Now also for Minecraft 26.1 (26.1, 26.1.1, 26.1.2) and 26.2, on Fabric and NeoForge.
- On 26.1 and 26.2 the Travel Guide advancement asks for the 11 kinds of destination maps those
  versions have (ancient city, desert pyramid, mineshaft, warm ocean ruins and abandoned camp
  maps came in 26.3).

## 0.4.0

Travel with ender pearls:

- Up to 16 ender pearls fit in the atlas, in their own slot next to the empty maps (or drop
  them onto the atlas in your inventory).
- In the Map view, right-click a place you have discovered on one of your maps: it shows its
  coordinates and a Travel button. One pearl takes you there, landing on safe ground, as if
  you had thrown it (same damage, cooldown and endermite chance). Free in creative mode.
- Game rule `vanilla_atlas:teleport` to turn it off on a server.
- New advancement: Cartographic Shortcut.

## 0.3.1

- Now also for NeoForge 26.4 (needs Kotlin for Forge 6.6.0 or newer).

## 0.3.0

- Now also for NeoForge 26.3 (needs Kotlin for Forge).
- The atlas recipe shows up in the recipe book as soon as you pick up leather.

## 0.2.0

Advancements, in their own tab:

- Pocket Cartographer: get an atlas.
- First Stroke: let an atlas draw a new map with one of its empty maps.
- Ready to Explore: an atlas with 64 empty maps.
- Travel Guide: an atlas with a map of each of the 16 destinations of explorer and treasure
  maps (the five villages, monument, mansion, trial chambers, jungle temple, swamp hut,
  ancient city, desert pyramid, mineshaft, warm ocean ruins, abandoned camp and buried
  treasure).
- The Neighbourhood and The Region: maps covering a 3×3 and a 5×5 area, of one scale and
  dimension.
- World Atlas: 64 different maps of one dimension in an atlas.
- And two hidden ones.

## 0.1.0

First release, for Fabric on Minecraft 26.3 and 26.4.

- The atlas: crafted from 1 leather + 1 empty map. Holds any number of filled maps, of every
  scale and dimension, and up to 64 empty maps.
- Put maps in by dropping them onto the atlas in your inventory, like with a bundle.
- In your hand it shows the stored map that covers where you stand, preferring the scale you
  picked, and turns the page when you walk into another map. Off-hand, main hand and both
  hands work like a vanilla map.
- While held, it spends an empty map on every place none of its maps covers. The new maps
  follow the vanilla map grid.
- Right-click opens it: a list of maps by scale to take them out, and a map view with every map
  where it is, which you can drag and zoom. One dimension at a time, with a selector.
- Shift + right-click drops all its maps.
- Sounds: the bundle pop when putting maps in, a page turn when the shown map changes, and a
  quill when a new map is drawn.
