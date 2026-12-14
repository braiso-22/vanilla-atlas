package vanillaatlas

//? if fabric {
import com.google.gson.JsonElement
import com.mojang.serialization.JsonOps
import net.minecraft.SharedConstants
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.data.registries.VanillaRegistries
import net.minecraft.network.chat.Component
import net.minecraft.server.Bootstrap
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.saveddata.maps.MapId
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue

// Runs only on Fabric: fabric-loader-junit loads Minecraft's classes for plain unit tests.
class AtlasContentsTest {
    companion object {
        @JvmStatic
        @BeforeAll
        fun bootstrap() {
            SharedConstants.tryDetectVersion()
            Bootstrap.bootStrap()
            // Since 26.1 item components are bound when world data loads; do it by hand here.
            //? if >=26.3 {
            BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createWorldLookup()).forEach { it.apply() }
            //?} else {
            /*BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createLookup()).forEach { it.apply() }
            *///?}
        }
    }

    private fun emptyMaps(count: Int) = ItemStack(Items.MAP, count)

    private fun filledMap(id: Int) = ItemStack(Items.FILLED_MAP).apply { set(DataComponents.MAP_ID, MapId(id)) }

    @Test
    fun takesEmptyMapsUpTo64() {
        val atlas = AtlasContents.EMPTY.copy(emptyMaps = 50)
        assertEquals(14, atlas.acceptedCount(emptyMaps(64)))
        assertEquals(64, atlas.with(emptyMaps(64), 14).emptyMaps)
        assertEquals(0, atlas.copy(emptyMaps = 64).acceptedCount(emptyMaps(1)))
    }

    @Test
    fun takesFilledMapOnceAndRejectsCopies() {
        val atlas = AtlasContents.EMPTY.with(filledMap(7), 1)
        assertEquals(1, atlas.maps.size)
        assertEquals(0, atlas.acceptedCount(filledMap(7)))
        assertEquals(1, atlas.acceptedCount(filledMap(8)))
    }

    @Test
    fun rejectsNonMapsAndMapsWithoutId() {
        assertEquals(0, AtlasContents.EMPTY.acceptedCount(ItemStack(Items.PAPER)))
        assertEquals(0, AtlasContents.EMPTY.acceptedCount(ItemStack(Items.FILLED_MAP)))
    }

    @Test
    fun keepsCustomName() {
        val named = filledMap(3).apply { set(DataComponents.CUSTOM_NAME, Component.literal("Base")) }
        val stacks = AtlasContents.EMPTY.with(named, 1).toStacks()
        assertEquals("Base", stacks.single().get(DataComponents.CUSTOM_NAME)?.string)
    }

    @Test
    fun givesBackEverythingAsStacks() {
        val atlas = AtlasContents.EMPTY.with(filledMap(1), 1).with(filledMap(2), 1).with(emptyMaps(64), 64)
        val stacks = atlas.toStacks()
        assertEquals(2, stacks.count { it.item == Items.FILLED_MAP })
        assertEquals(64, stacks.filter { it.item == Items.MAP }.sumOf { it.count })
    }

    @Test
    fun survivesSavingAndLoading() {
        val atlas = AtlasContents.EMPTY.with(filledMap(1), 1).with(emptyMaps(5), 5)
        val json: JsonElement = AtlasContents.CODEC.encodeStart(JsonOps.INSTANCE, atlas).getOrThrow()
        val loaded = AtlasContents.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow()
        assertEquals(atlas, loaded)
        assertTrue(loaded.contains(MapId(1)))
    }
}
//?}
