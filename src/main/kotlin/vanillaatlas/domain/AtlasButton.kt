package vanillaatlas.domain

/**
 * What the atlas screen asks the server's menu to do. Vanilla sends a menu button as one int:
 * [id] packs it, [of] reads it back.
 */
sealed interface AtlasButton {
    val id: Int

    /** Travel to a map pixel (docs/requisitos/teletransporte.md); negative ids. */
    data class Travel(val pixel: MapPixels.Pixel) : AtlasButton {
        override val id: Int get() = pixel.toButton()
    }

    /** Prefer maps of [scale]. */
    data class Scale(val scale: Int) : AtlasButton {
        init {
            require(scale in 0..AtlasRules.MAX_SCALE) { "no scale $scale" }
        }

        override val id: Int get() = scale
    }

    /** Show the screen in [mode], [AtlasRules.MODE_LIST] or [AtlasRules.MODE_MOSAIC]. */
    data class Mode(val mode: Int) : AtlasButton {
        init {
            require(mode == AtlasRules.MODE_LIST || mode == AtlasRules.MODE_MOSAIC) { "no mode $mode" }
        }

        override val id: Int get() = MODE_BUTTONS + mode
    }

    /** Take map [mapId] out: onto the cursor, or [toInventory] (shift-click). */
    data class TakeMap(val mapId: Int, val toInventory: Boolean) : AtlasButton {
        init {
            require(mapId in 0..MAX_MAP_ID) { "map id $mapId does not fit in a button id" }
        }

        override val id: Int get() = TAKE_MAP_BUTTONS + mapId * 2 + if (toInventory) 1 else 0

        companion object {
            /** Map ids beyond this do not fit in a button id. */
            const val MAX_MAP_ID = (Int.MAX_VALUE - TAKE_MAP_BUTTONS) / 2 - 1
        }
    }

    companion object {
        private const val MODE_BUTTONS = 10
        private const val TAKE_MAP_BUTTONS = 1000

        /** The button with [id]; null for an id no button has. */
        fun of(id: Int): AtlasButton? = when {
            id < 0 -> MapPixels.Pixel.fromButton(id)?.let(::Travel)
            id <= AtlasRules.MAX_SCALE -> Scale(id)
            id == MODE_BUTTONS + AtlasRules.MODE_LIST || id == MODE_BUTTONS + AtlasRules.MODE_MOSAIC -> Mode(id - MODE_BUTTONS)
            id >= TAKE_MAP_BUTTONS -> ((id - TAKE_MAP_BUTTONS) / 2).takeIf { it <= TakeMap.MAX_MAP_ID }
                ?.let { TakeMap(it, (id - TAKE_MAP_BUTTONS) % 2 == 1) }
            else -> null
        }
    }
}
