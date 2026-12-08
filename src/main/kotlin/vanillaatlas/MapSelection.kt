package vanillaatlas

import net.minecraft.world.level.saveddata.maps.MapId
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max

/**
 * Picks which of the atlas's maps to show at a position. Pure, so it can be unit tested.
 * Rules: docs/requisitos/escalas.md and docs/requisitos/aspecto-en-mano.md.
 */
object MapSelection {
    /** A map of the current dimension, as the selection needs to know it. */
    data class Candidate(val id: MapId, val centerX: Int, val centerZ: Int, val scale: Int) {
        /** Side of the square the map covers, in blocks. */
        private val size: Int get() = 128 shl scale

        private val minX: Double get() = centerX - size / 2.0
        private val minZ: Double get() = centerZ - size / 2.0

        fun covers(x: Double, z: Double): Boolean =
            x >= minX && x < minX + size && z >= minZ && z < minZ + size

        /** Distance from the position to the map's square; 0 inside it. */
        fun distanceToEdge(x: Double, z: Double): Double {
            val dx = max(max(minX - x, 0.0), x - (minX + size))
            val dz = max(max(minZ - z, 0.0), z - (minZ + size))
            return hypot(dx, dz)
        }

        fun distanceToCenter(x: Double, z: Double): Double = hypot(centerX - x, centerZ - z)
    }

    /**
     * @param candidates the atlas's maps of the current dimension, in the order they were put in
     * @param shown the map shown right now, kept among equals so it does not flicker
     * @return the map to show, or null when there is none
     */
    fun select(candidates: List<Candidate>, x: Double, z: Double, defaultScale: Int, shown: MapId?): MapId? {
        if (candidates.isEmpty()) return null

        val covering = candidates.filter { it.covers(x, z) }
        val pool = if (covering.isNotEmpty()) {
            covering
        } else {
            // None covers the position: the nearest ones by distance to their edge.
            val nearest = candidates.minOf { it.distanceToEdge(x, z) }
            candidates.filter { it.distanceToEdge(x, z) == nearest }
        }

        val bestScale = pool.map { it.scale }.distinct().minWith(scalePreference(defaultScale))
        val sameScale = pool.filter { it.scale == bestScale }

        // Same scale: the one whose centre is nearest. Maps of the same scale follow the vanilla
        // grid, so they only tie when they are duplicates of the same area. Then the one shown now
        // wins (it is the one being updated); otherwise the last one put in.
        val nearestCenter = sameScale.minOf { it.distanceToCenter(x, z) }
        val best = sameScale.filter { it.distanceToCenter(x, z) == nearestCenter }
        return best.firstOrNull { it.id == shown }?.id ?: best.last().id
    }

    /** The default scale first, then the nearest to it; between two as near, the more detailed. */
    private fun scalePreference(defaultScale: Int): Comparator<Int> =
        compareBy<Int> { abs(it - defaultScale) }.thenBy { it }
}
