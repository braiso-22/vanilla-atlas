package vanillaatlas

//? if fabric {
import net.minecraft.SharedConstants
import net.minecraft.server.Bootstrap
import net.minecraft.world.level.Level
import net.minecraft.world.level.saveddata.maps.MapId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test

// The coverage advancements (docs/requisitos/logros.md). Runs only on Fabric, see AtlasContentsTest.
class MapCoverageTest {
    companion object {
        @JvmStatic
        @BeforeAll
        fun bootstrap() {
            SharedConstants.tryDetectVersion()
            Bootstrap.bootStrap()
        }
    }

    private var nextId = 0

    /** A map at cell (x, z) of the vanilla grid of [scale], centred as vanilla centres it. */
    private fun map(x: Int, z: Int, scale: Int = 0, dimension: net.minecraft.resources.ResourceKey<Level> = Level.OVERWORLD): MapInfo {
        val size = 128 shl scale
        return MapInfo(MapId(nextId++), x * size + size / 2 - 64, z * size + size / 2 - 64, scale, dimension)
    }

    private fun square(side: Int, fromX: Int = 0, fromZ: Int = 0, scale: Int = 0, dimension: net.minecraft.resources.ResourceKey<Level> = Level.OVERWORLD) =
        (0 until side).flatMap { x -> (0 until side).map { z -> map(fromX + x, fromZ + z, scale, dimension) } }

    @Test
    fun noMapsNoSquare() {
        assertEquals(0, MapCoverage.largestSquare(emptyList()))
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
        val mixedDimensions = square(3).map { if (it.centerX == 128 && it.centerZ == 128) it.copy(dimension = Level.NETHER) else it }
        assertEquals(1, MapCoverage.largestSquare(mixedDimensions))
        assertEquals(3, MapCoverage.largestSquare(square(3, scale = 2)))
    }

    @Test
    fun duplicatesCountOnce() {
        val maps = square(8)
        assertEquals(64, MapCoverage.mostMapsInOneDimension(maps))
        val withDuplicate = maps.dropLast(1) + maps.first().copy(id = MapId(nextId++))
        assertEquals(63, MapCoverage.mostMapsInOneDimension(withDuplicate))
    }

    @Test
    fun countsTheDimensionWithMostMaps() {
        val maps = square(4) + square(3, dimension = Level.NETHER) + square(2, scale = 1)
        assertEquals(16 + 4, MapCoverage.mostMapsInOneDimension(maps))
    }
}
//?}
