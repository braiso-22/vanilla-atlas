package vanillaatlas.domain

/**
 * What an atlas takes and how it gives it back (docs/requisitos/). Only counts: the maps
 * themselves are the game's.
 */
object AtlasRules {
    const val MAX_EMPTY_MAPS = 64
    const val MAX_ENDER_PEARLS = 16
    const val MAX_SCALE = 4

    /** The screen's modes; it opens in the one used last. */
    const val MODE_LIST = 0
    const val MODE_MOSAIC = 1

    enum class Item { EMPTY_MAP, ENDER_PEARL, FILLED_MAP, OTHER }

    /**
     * How many of [offered] items of [item] an atlas holding [emptyMaps] and [enderPearls] takes.
     * A filled map goes in once: a copy of one already inside ([alreadyInside]) shares its data,
     * so storing it twice adds nothing.
     */
    fun acceptedCount(item: Item, offered: Int, emptyMaps: Int, enderPearls: Int, alreadyInside: Boolean = false): Int =
        when (item) {
            Item.EMPTY_MAP -> minOf(offered, MAX_EMPTY_MAPS - emptyMaps)
            Item.ENDER_PEARL -> minOf(offered, MAX_ENDER_PEARLS - enderPearls)
            Item.FILLED_MAP -> if (alreadyInside) 0 else minOf(offered, 1)
            Item.OTHER -> 0
        }.coerceAtLeast(0)

    enum class Drop { LAST_MAP, EMPTY_MAPS, ENDER_PEARLS }

    /**
     * What emptying the atlas (sneak + use, like a bundle) drops next: its maps one by one, the
     * last put in first; then all its empty maps at once, then all its pearls. Null when empty.
     */
    fun nextDrop(maps: Int, emptyMaps: Int, enderPearls: Int): Drop? = when {
        maps > 0 -> Drop.LAST_MAP
        emptyMaps > 0 -> Drop.EMPTY_MAPS
        enderPearls > 0 -> Drop.ENDER_PEARLS
        else -> null
    }

    /**
     * Whether emptying drops something on this tick of holding use, [ticksRemaining] of
     * [useDuration]: at once, then, after half a second, every other tick.
     */
    fun dropsOnUseTick(ticksRemaining: Int, useDuration: Int): Boolean =
        ticksRemaining == useDuration || ticksRemaining < useDuration - 10 && ticksRemaining % 2 == 0
}
