package vanillaatlas.domain

//? if fabric {
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vanillaatlas.domain.MapPixels.Pixel

// Travelling to a map pixel (docs/requisitos/teletransporte.md). Runs only on Fabric, see AtlasContentsTest.
class MapPixelsTest {
    @Test
    fun theCornerPixelsOfAScaleZeroMap() {
        // Vanilla's first map at scale 0 is centred at (64, 64) and covers blocks 0..127.
        assertEquals(0 to 0, MapPixels.blockOf(64, 64, 0, 0, 0))
        assertEquals(127 to 127, MapPixels.blockOf(64, 64, 0, 127, 127))
    }

    @Test
    fun aPixelOfACoarserMapIsTheMiddleOfItsBlocks() {
        // Scale 2: each pixel covers 4×4 blocks; the map centred at (192, 192) covers -64..447.
        assertEquals(-62 to -62, MapPixels.blockOf(192, 192, 2, 0, 0))
        assertEquals(446 to 2, MapPixels.blockOf(192, 192, 2, 127, 16))
    }

    @Test
    fun pixelAtIsTheInverseOfBlockOf() {
        for (scale in 0..4) for ((px, pz) in listOf(0 to 0, 5 to 120, 127 to 127, 64 to 1)) {
            val (x, z) = MapPixels.blockOf(-320, 960, scale, px, pz)
            assertEquals(px to pz, MapPixels.pixelAt(-320, 960, scale, x, z), "scale $scale pixel $px,$pz")
        }
    }

    @Test
    fun noPixelOutsideTheMap() {
        assertNull(MapPixels.pixelAt(64, 64, 0, -1, 0))
        assertNull(MapPixels.pixelAt(64, 64, 0, 0, 128))
        assertEquals(0 to 0, MapPixels.pixelAt(64, 64, 0, 0, 0))
    }

    @Test
    fun aPixelSurvivesTheButtonId() {
        for (pixel in listOf(Pixel(0, 0, 0), Pixel(12_345, 127, 3), Pixel(Pixel.MAX_MAP_ID, 127, 127))) {
            assertTrue(pixel.toButton() < 0, "$pixel: button id below the menu's others")
            assertEquals(pixel, Pixel.fromButton(pixel.toButton()))
        }
    }

    @Test
    fun theMenuButtonsAreNoPixels() {
        assertNull(Pixel.fromButton(0))
        assertNull(Pixel.fromButton(7))
    }

    @Test
    fun aMadeUpButtonIdIsNoPixelRatherThanAnError() {
        // The most negative ids would decode to a map id beyond MAX_MAP_ID.
        assertNull(Pixel.fromButton(Int.MIN_VALUE))
        assertNull(Pixel.fromButton(-1 - (Pixel.MAX_MAP_ID + 1) * 128 * 128))
    }

    @Test
    fun onlyPixelsOfTheMap() {
        assertThrows(IllegalArgumentException::class.java) { Pixel(0, 128, 0) }
        assertThrows(IllegalArgumentException::class.java) { Pixel(Pixel.MAX_MAP_ID + 1, 0, 0) }
    }
}
//?}
