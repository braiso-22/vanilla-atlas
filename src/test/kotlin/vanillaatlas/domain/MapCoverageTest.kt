package vanillaatlas.domain

//? if fabric {
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

// The coverage advancements (docs/requisitos/logros.md). Runs only on Fabric, see AtlasContentsTest.
class MapCoverageTest {
    private val overworld = "overworld"
    private val nether = "nether"

    /** A map at cell (x, z) of the vanilla grid of [scale], centred as vanilla centres it. */
    private fun map(x: Int, z: Int, scale: Int = 0, dimension: String = overworld): MapArea<String> {
        val size = 128 shl scale
        return MapArea(x * size + size / 2 - 64, z * size + size / 2 - 64, scale, dimension)
    }

    private fun square(side: Int, fromX: Int = 0, fromZ: Int = 0, scale: Int = 0, dimension: String = overworld) =
        (0 until side).flatMap { x -> (0 until side).map { z -> map(fromX + x, fromZ + z, scale, dimension) } }

    @Test
    fun noMapsNoSquare() {
        assertEquals(0, MapCoverage.largestSquare(emptyList<MapArea<String>>()))
    }

    @Test
    fun findsTheBiggestSquare() {
        assertEquals(3, MapCoverage.largestSquare(square(3)))
        // A 3×3 and, apart, a 2×4 strip: still 3.
        assertEquals(3, MapCoverage.largestSquare(square(3) + (0 until 4).flatMap { z -> listOf(map(10, z), map(11, z)) }))
    }

    @Test
    fun aHoleBreaksTheSquare() {
        val withHole = square(3).filterNot { it.centerX == 128 && it.centerZ == 128 } // the middle one, cell (1, 1), centred at 128
        assertEquals(1, MapCoverage.largestSquare(withHole))
    }

    @Test
    fun worksAcrossTheOrigin() {
        assertEquals(5, MapCoverage.largestSquare(square(5, fromX = -2, fromZ = -3)))
    }

    @Test
    fun onlyMapsOfOneScaleAndDimensionMakeASquare() {
        val mixedScales = square(3).map { if (it.centerX == 128 && it.centerZ == 128) map(1, 1, scale = 1) else it }
        assertEquals(1, MapCoverage.largestSquare(mixedScales))
        val mixedDimensions = square(3).map { if (it.centerX == 128 && it.centerZ == 128) it.copy(dimension = nether) else it }
        assertEquals(1, MapCoverage.largestSquare(mixedDimensions))
        assertEquals(3, MapCoverage.largestSquare(square(3, scale = 2)))
    }

    @Test
    fun duplicatesCountOnce() {
        val maps = square(8)
        assertEquals(64, MapCoverage.mostMapsInOneDimension(maps))
        val withDuplicate = maps.dropLast(1) + maps.first() // a copy of the first map
        assertEquals(63, MapCoverage.mostMapsInOneDimension(withDuplicate))
    }

    @Test
    fun countsTheDimensionWithMostMaps() {
        val maps = square(4) + square(3, dimension = nether) + square(2, scale = 1)
        assertEquals(16 + 4, MapCoverage.mostMapsInOneDimension(maps))
    }
}
//?}
