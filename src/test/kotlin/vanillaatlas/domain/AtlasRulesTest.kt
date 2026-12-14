package vanillaatlas.domain

//? if fabric {
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vanillaatlas.domain.AtlasRules.Drop
import vanillaatlas.domain.AtlasRules.Item

// What an atlas takes and gives back. Runs only on Fabric, see AtlasContentsTest.
class AtlasRulesTest {
    @Test
    fun emptyMapsAndPearlsUpToTheirLimit() {
        assertEquals(14, AtlasRules.acceptedCount(Item.EMPTY_MAP, 64, emptyMaps = 50, enderPearls = 0))
        assertEquals(0, AtlasRules.acceptedCount(Item.EMPTY_MAP, 1, emptyMaps = 64, enderPearls = 0))
        assertEquals(3, AtlasRules.acceptedCount(Item.ENDER_PEARL, 3, emptyMaps = 64, enderPearls = 0))
        assertEquals(1, AtlasRules.acceptedCount(Item.ENDER_PEARL, 16, emptyMaps = 0, enderPearls = 15))
        assertEquals(0, AtlasRules.acceptedCount(Item.ENDER_PEARL, 16, emptyMaps = 0, enderPearls = 16))
    }

    @Test
    fun aFilledMapOnceAndOneAtATime() {
        assertEquals(1, AtlasRules.acceptedCount(Item.FILLED_MAP, 3, 0, 0))
        assertEquals(0, AtlasRules.acceptedCount(Item.FILLED_MAP, 1, 0, 0, alreadyInside = true))
        assertEquals(0, AtlasRules.acceptedCount(Item.FILLED_MAP, 0, 0, 0))
    }

    @Test
    fun nothingElse() {
        assertEquals(0, AtlasRules.acceptedCount(Item.OTHER, 5, 0, 0))
    }

    @Test
    fun emptyingDropsMapsFirstThenEmptyMapsThenPearls() {
        assertEquals(Drop.LAST_MAP, AtlasRules.nextDrop(maps = 2, emptyMaps = 5, enderPearls = 3))
        assertEquals(Drop.EMPTY_MAPS, AtlasRules.nextDrop(maps = 0, emptyMaps = 5, enderPearls = 3))
        assertEquals(Drop.ENDER_PEARLS, AtlasRules.nextDrop(maps = 0, emptyMaps = 0, enderPearls = 3))
        assertNull(AtlasRules.nextDrop(0, 0, 0))
    }

    @Test
    fun emptyingDropsAtOnceThenEveryOtherTickAfterHalfASecond() {
        val duration = 200
        val dropping = (duration downTo 170).filter { AtlasRules.dropsOnUseTick(it, duration) }
        assertEquals(listOf(200, 188, 186, 184, 182, 180, 178, 176, 174, 172, 170), dropping)
        assertTrue(AtlasRules.dropsOnUseTick(2, duration))
        assertFalse(AtlasRules.dropsOnUseTick(1, duration))
    }
}
//?}
