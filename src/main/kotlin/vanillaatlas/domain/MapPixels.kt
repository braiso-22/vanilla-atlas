package vanillaatlas.domain

/**
 * The 128×128 pixels of a map and the blocks they stand for. A map of scale `s` is centred at
 * (centerX, centerZ) and each pixel covers `2^s` × `2^s` blocks.
 */
object MapPixels {
    const val SIZE = 128

    /** The block in the middle of pixel ([pixelX], [pixelZ]). */
    fun blockOf(centerX: Int, centerZ: Int, scale: Int, pixelX: Int, pixelZ: Int): Pair<Int, Int> {
        val size = 1 shl scale
        return centerX - SIZE / 2 * size + pixelX * size + size / 2 to centerZ - SIZE / 2 * size + pixelZ * size + size / 2
    }

    /** The pixel showing block ([blockX], [blockZ]); null if the map does not reach it. */
    fun pixelAt(centerX: Int, centerZ: Int, scale: Int, blockX: Int, blockZ: Int): Pair<Int, Int>? {
        val size = 1 shl scale
        val pixelX = Math.floorDiv(blockX - (centerX - SIZE / 2 * size), size)
        val pixelZ = Math.floorDiv(blockZ - (centerZ - SIZE / 2 * size), size)
        return if (pixelX in 0 until SIZE && pixelZ in 0 until SIZE) pixelX to pixelZ else null
    }

    /** Pixel ([x], [z]) of map [mapId], e.g. one to travel to (docs/requisitos/teletransporte.md). */
    data class Pixel(val mapId: Int, val x: Int, val z: Int) {
        init {
            require(mapId in 0..MAX_MAP_ID && x in 0 until SIZE && z in 0 until SIZE) { "not a map pixel: $this" }
        }

        /** Packed into one menu button id; negative, so it never clashes with the menu's other buttons. */
        fun toButton(): Int = -1 - (mapId * SIZE * SIZE + z * SIZE + x)

        companion object {
            /** Map ids beyond this do not fit in a button id. */
            const val MAX_MAP_ID = Int.MAX_VALUE / (SIZE * SIZE) - 1

            /** The pixel packed in [buttonId] by [toButton]; null for the menu's other buttons. */
            fun fromButton(buttonId: Int): Pixel? {
                if (buttonId >= 0) return null
                val packed = -1 - buttonId
                val mapId = packed / (SIZE * SIZE)
                return if (mapId > MAX_MAP_ID) null else Pixel(mapId, packed % SIZE, packed / SIZE % SIZE)
            }
        }
    }
}
