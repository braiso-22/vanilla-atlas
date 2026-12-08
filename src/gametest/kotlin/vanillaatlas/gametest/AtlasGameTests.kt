package vanillaatlas.gametest

import net.fabricmc.fabric.api.gametest.v1.GameTest
import net.minecraft.core.component.DataComponents
import net.minecraft.gametest.framework.GameTestHelper
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.inventory.ContainerInput
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemStackTemplate
import net.minecraft.world.item.Items
import net.minecraft.world.item.MapItem
import net.minecraft.world.level.saveddata.maps.MapId
import vanillaatlas.AtlasContents
import vanillaatlas.AtlasItem
import vanillaatlas.ModContent

/**
 * End-to-end tests in a real server: real map data, a mock player, the atlas ticking in a hand.
 * Requirements: docs/requisitos/.
 */
class AtlasGameTests {

    /** A vanilla scale-0 map of the area around (x, z), like using an empty map there. */
    private fun mapAt(helper: GameTestHelper, x: Int, z: Int): ItemStack =
        MapItem.create(helper.level, x, z, 0, true, false)

    private fun atlasWith(vararg maps: ItemStack): ItemStack = ItemStack(ModContent.ATLAS).apply {
        set(ModContent.ATLAS_CONTENTS, AtlasContents(maps.map { ItemStackTemplate.fromNonEmptyStack(it) }, 0))
    }

    private fun ItemStack.mapId(): MapId? = get(DataComponents.MAP_ID)

    // Marked for removal in Minecraft with no replacement yet: kept in one place.
    @Suppress("DEPRECATION")
    private fun mockPlayer(helper: GameTestHelper): ServerPlayer = helper.makeMockServerPlayerInLevel()

    private fun <T> GameTestHelper.assertEquals(actual: T, expected: T, what: String) =
        assertTrue(actual == expected, "$what: expected $expected, got $actual")

    /** Left click on an inventory slot with [carried] on the cursor, as a player would. */
    private fun clickWith(player: ServerPlayer, carried: ItemStack, inventorySlot: Int): ItemStack {
        val menu = player.inventoryMenu
        val slotIndex = menu.slots.first { it.container == player.inventory && it.containerSlot == inventorySlot }.index
        menu.setCarried(carried)
        menu.clicked(slotIndex, 0, ContainerInput.PICKUP, player)
        return menu.carried
    }

    @GameTest
    fun showsTheMapUnderThePlayerAndSwitchesWhenWalking(helper: GameTestHelper) {
        val level = helper.level
        val player = mockPlayer(helper)
        val here = mapAt(helper, 10_000, 10_000)
        val east = mapAt(helper, 10_000 + 128, 10_000)
        val atlas = atlasWith(here, east)
        player.setItemSlot(EquipmentSlot.OFFHAND, atlas)

        player.teleportTo(10_000.5, 100.0, 10_000.5)
        atlas.inventoryTick(level, player, EquipmentSlot.OFFHAND)
        helper.assertEquals(atlas.mapId(), here.mapId(), "map shown at the start")

        player.teleportTo(10_000.5 + 128, 100.0, 10_000.5)
        atlas.inventoryTick(level, player, EquipmentSlot.OFFHAND)
        helper.assertEquals(atlas.mapId(), east.mapId(), "map shown after walking east")
        helper.succeed()
    }

    @GameTest
    fun showsNothingWithoutMapsOfThisDimension(helper: GameTestHelper) {
        val player = mockPlayer(helper)
        val atlas = ItemStack(ModContent.ATLAS)
        player.setItemSlot(EquipmentSlot.MAINHAND, atlas)
        atlas.inventoryTick(helper.level, player, EquipmentSlot.MAINHAND)
        helper.assertEquals(atlas.mapId(), null, "map shown by an empty atlas")
        helper.succeed()
    }

    @GameTest
    fun doesNotPickAMapWhileInTheInventory(helper: GameTestHelper) {
        val player = mockPlayer(helper)
        val atlas = atlasWith(mapAt(helper, 20_000, 20_000))
        player.teleportTo(20_000.5, 100.0, 20_000.5)
        atlas.inventoryTick(helper.level, player, null)
        helper.assertEquals(atlas.mapId(), null, "map shown from the inventory")
        helper.succeed()
    }

    @GameTest
    fun takesMapsClickedOntoItInTheInventory(helper: GameTestHelper) {
        val player = mockPlayer(helper)
        val atlas = ItemStack(ModContent.ATLAS)
        player.inventory.setItem(9, atlas)
        val filled = mapAt(helper, 30_000, 30_000)

        val leftEmpty = clickWith(player, ItemStack(Items.MAP, 64), 9)
        val leftFilled = clickWith(player, filled.copy(), 9)
        val leftCopy = clickWith(player, filled.copy(), 9) // a copy of a map already inside
        val leftOver = clickWith(player, ItemStack(Items.MAP, 5), 9) // the atlas is full of empty maps

        val contents = AtlasItem.contentsOf(player.inventory.getItem(9))
        helper.assertEquals(contents.emptyMaps, 64, "empty maps inside")
        helper.assertEquals(contents.maps.size, 1, "filled maps inside")
        helper.assertTrue(leftEmpty.isEmpty, "the 64 empty maps go in")
        helper.assertTrue(leftFilled.isEmpty, "the filled map goes in")
        helper.assertEquals(leftCopy.count, 1, "copy left on the cursor")
        helper.assertEquals(leftOver.count, 5, "empty maps left on the cursor when full")
        helper.succeed()
    }

    @GameTest
    fun takesAMapWhenClickedWithTheAtlas(helper: GameTestHelper) {
        val player = mockPlayer(helper)
        player.inventory.setItem(9, mapAt(helper, 40_000, 40_000))

        val atlas = clickWith(player, ItemStack(ModContent.ATLAS), 9)

        helper.assertEquals(AtlasItem.contentsOf(atlas).maps.size, 1, "maps inside")
        helper.assertTrue(player.inventory.getItem(9).isEmpty, "the map left its slot")
        helper.succeed()
    }
}
