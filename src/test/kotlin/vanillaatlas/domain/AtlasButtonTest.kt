package vanillaatlas.domain

//? if fabric {
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import vanillaatlas.domain.AtlasButton.Mode
import vanillaatlas.domain.AtlasButton.Scale
import vanillaatlas.domain.AtlasButton.TakeMap
import vanillaatlas.domain.AtlasButton.Travel

// The buttons the atlas screen sends to the menu. Runs only on Fabric, see AtlasContentsTest.
class AtlasButtonTest {
    private val all = listOf(
        Travel(MapPixels.Pixel(0, 0, 0)), Travel(MapPixels.Pixel(MapPixels.Pixel.MAX_MAP_ID, 127, 127)),
        Scale(0), Scale(AtlasRules.MAX_SCALE),
        Mode(AtlasRules.MODE_LIST), Mode(AtlasRules.MODE_MOSAIC),
        TakeMap(0, false), TakeMap(0, true), TakeMap(4_321, true), TakeMap(TakeMap.MAX_MAP_ID, true),
    )

    @Test
    fun everyButtonSurvivesItsId() {
        for (button in all) assertEquals(button, AtlasButton.of(button.id), "$button, id ${button.id}")
    }

    @Test
    fun noTwoButtonsShareAnId() {
        assertEquals(all.size, all.map { it.id }.toSet().size)
    }

    @Test
    fun idsNoButtonHas() {
        for (id in listOf(5, 9, 12, 999)) assertNull(AtlasButton.of(id), "id $id")
    }

    @Test
    fun aMadeUpIdIsNoButtonRatherThanAnError() {
        // A client can send any int: the server must not throw on it.
        assertNull(AtlasButton.of(Int.MIN_VALUE))
        assertNull(AtlasButton.of(Int.MAX_VALUE))
    }

    @Test
    fun onlyRealScalesModesAndMapIds() {
        assertThrows(IllegalArgumentException::class.java) { Scale(AtlasRules.MAX_SCALE + 1) }
        assertThrows(IllegalArgumentException::class.java) { Mode(2) }
        assertThrows(IllegalArgumentException::class.java) { TakeMap(TakeMap.MAX_MAP_ID + 1, false) }
    }
}
//?}
