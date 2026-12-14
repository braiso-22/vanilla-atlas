package vanillaatlas.domain

/**
 * Where a map is on the vanilla map grid: its centre, its scale and its dimension (`D`,
 * Minecraft's dimension key).
 */
data class MapArea<D>(val centerX: Int, val centerZ: Int, val scale: Int, val dimension: D)

/** How much of the world the maps cover, for the coverage advancements (docs/requisitos/logros.md). */
object MapCoverage {
    private data class Cell<D>(val dimension: D, val scale: Int, val x: Int, val z: Int)

    /**
     * Each map's place on the grid of its scale. Vanilla centres a map at
     * `floor((x + 64) / size) * size + size / 2 - 64`, so the cell is `floor((centre + 64) / size)`.
     * Duplicates (same place, scale and dimension) are one cell.
     */
    private fun <D> cells(maps: List<MapArea<D>>): Set<Cell<D>> = maps.mapTo(HashSet()) { map ->
        val size = 128 shl map.scale
        Cell(map.dimension, map.scale, Math.floorDiv(map.centerX + 64, size), Math.floorDiv(map.centerZ + 64, size))
    }

    /** Side of the biggest N×N square of maps side by side, of one scale and one dimension. */
    fun <D> largestSquare(maps: List<MapArea<D>>): Int {
        // Side of the biggest square ending at each cell (its corner of highest x and z).
        val side = HashMap<Cell<D>, Int>()
        var largest = 0
        for (cell in cells(maps).sortedWith(compareBy({ it.x }, { it.z }))) {
            val behind = minOf(
                side[cell.copy(x = cell.x - 1)] ?: 0,
                side[cell.copy(z = cell.z - 1)] ?: 0,
                side[cell.copy(x = cell.x - 1, z = cell.z - 1)] ?: 0,
            )
            side[cell] = behind + 1
            largest = maxOf(largest, behind + 1)
        }
        return largest
    }

    /** Different maps (duplicates once) of the dimension with most of them. */
    fun <D> mostMapsInOneDimension(maps: List<MapArea<D>>): Int =
        cells(maps).groupingBy { it.dimension }.eachCount().values.maxOrNull() ?: 0
}
