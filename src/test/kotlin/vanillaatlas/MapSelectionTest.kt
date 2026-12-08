package vanillaatlas

//? if fabric {
import net.minecraft.world.level.saveddata.maps.MapId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import vanillaatlas.MapSelection.Candidate
import kotlin.math.floor

class MapSelectionTest {
    /** The map vanilla would create at (x, z): same formula as MapItemSavedData.createFresh. */
    private fun gridMap(id: Int, x: Double, z: Double, scale: Int = 0): Candidate {
        val size = 128 shl scale
        fun center(v: Double) = floor((v + 64.0) / size).toInt() * size + size / 2 - 64
        return Candidate(MapId(id), center(x), center(z), scale)
    }

    // Around (10, 10). Scale 0 covers -64..63, scale 1 -64..191, scale 2 -64..447, scale 3 -64..959.
    private val scale0 = gridMap(1, 10.0, 10.0, 0)
    private val scale1 = gridMap(2, 10.0, 10.0, 1)
    private val scale2 = gridMap(3, 10.0, 10.0, 2)
    private val scale3 = gridMap(4, 10.0, 10.0, 3)

    private fun select(vararg maps: Candidate, x: Double = 10.0, z: Double = 10.0, defaultScale: Int = 0, shown: MapId? = null) =
        MapSelection.select(maps.toList(), x, z, defaultScale, shown)

    @Test
    fun nothingToShowWithoutMaps() {
        assertNull(select())
    }

    @Test
    fun defaultScaleWinsWhenItCovers() {
        assertEquals(MapId(3), select(scale0, scale1, scale2, defaultScale = 2))
        assertEquals(MapId(1), select(scale0, scale1, scale2, defaultScale = 0))
    }

    @Test
    fun nearestScaleWhenDefaultIsMissing() {
        assertEquals(MapId(4), select(scale0, scale3, defaultScale = 3))
        assertEquals(MapId(2), select(scale1, scale3, defaultScale = 0))
    }

    @Test
    fun moreDetailedWinsATie() {
        // Default 1, maps of scale 0 and 2 cover the position: both are one step away.
        assertEquals(MapId(1), select(scale0, scale2, defaultScale = 1))
    }

    @Test
    fun aMapCoversItsSquareOnly() {
        assertEquals(MapId(1), select(scale0, scale1, x = 63.9))
        assertEquals(MapId(2), select(scale0, scale1, x = 64.0)) // just outside the scale-0 map
        assertEquals(MapId(1), select(scale0, scale1, x = -64.0, z = -64.0)) // the corner is inside both
    }

    @Test
    fun nearestByEdgeWhenNoneCovers() {
        val near = gridMap(5, 400.0, 10.0) // covers 320..447
        val far = gridMap(6, 1300.0, 10.0)
        assertEquals(MapId(5), select(far, near, x = 300.0))
    }

    @Test
    fun nearestByEdgeIgnoresHowBigTheMapIs() {
        val bigButFar = gridMap(7, 3000.0, 10.0, 4) // scale 4 covers 1984..4031: edge 1984 blocks away
        val smallAndNear = gridMap(8, -200.0, 10.0, 0) // covers -192..-65: edge 65 blocks away
        assertEquals(MapId(8), select(bigButFar, smallAndNear, x = 0.0, z = 10.0, defaultScale = 4))
    }

    @Test
    fun duplicatesKeepTheShownOne() {
        val first = gridMap(10, 10.0, 10.0)
        val copy = gridMap(11, 10.0, 10.0)
        assertEquals(MapId(10), select(first, copy, shown = MapId(10)))
        assertEquals(MapId(11), select(first, copy, shown = null)) // otherwise the last put in
    }
}
//?}
