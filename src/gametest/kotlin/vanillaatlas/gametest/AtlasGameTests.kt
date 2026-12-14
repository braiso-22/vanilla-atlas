package vanillaatlas.gametest

import net.fabricmc.fabric.api.gametest.v1.GameTest
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.component.DataComponents
import net.minecraft.gametest.framework.GameTestHelper
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.decoration.ItemFrame
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.level.GameType
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.inventory.ContainerInput
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemStackTemplate
import net.minecraft.world.item.Items
import net.minecraft.world.item.MapItem
import net.minecraft.world.level.saveddata.maps.MapId
import vanillaatlas.AtlasContents
import vanillaatlas.AtlasItem
import vanillaatlas.AtlasMenu
import vanillaatlas.ModContent
import vanillaatlas.domain.AtlasButton

/**
 * End-to-end tests in a real server: real map data, a mock player, the atlas ticking in a hand.
 * Requirements: docs/requisitos/.
 */
class AtlasGameTests {

    /** A vanilla scale-0 map of the area around (x, z), like using an empty map there. */
    private fun mapAt(helper: GameTestHelper, x: Int, z: Int): ItemStack =
        MapItem.create(helper.level, x, z, 0, true, false)

    private fun atlasWith(vararg maps: ItemStack, emptyMaps: Int = 0): ItemStack = ItemStack(ModContent.ATLAS).apply {
        set(ModContent.ATLAS_CONTENTS, AtlasContents(maps.map { ItemStackTemplate.fromNonEmptyStack(it) }, emptyMaps))
    }

    /** A survival player holding [atlas] in the off-hand at (x, z), ticked once. */
    private fun holdAt(helper: GameTestHelper, atlas: ItemStack, x: Int, z: Int, gameType: GameType = GameType.SURVIVAL): ServerPlayer {
        val player = mockPlayer(helper)
        player.setGameMode(gameType)
        player.setItemSlot(EquipmentSlot.OFFHAND, atlas)
        player.teleportTo(x + 0.5, 100.0, z + 0.5)
        atlas.inventoryTick(helper.level, player, EquipmentSlot.OFFHAND)
        return player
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

    // Step 3: empty maps (docs/requisitos/mapas-vacios.md)

    @GameTest
    fun spendsAnEmptyMapWhereThereIsNoMap(helper: GameTestHelper) {
        val atlas = atlasWith(emptyMaps = 2)
        val player = holdAt(helper, atlas, 50_000, 50_000)

        val contents = AtlasItem.contentsOf(atlas)
        helper.assertEquals(contents.emptyMaps, 1, "empty maps left")
        helper.assertEquals(contents.maps.size, 1, "maps created")
        helper.assertEquals(atlas.mapId(), contents.maps.single().get(DataComponents.MAP_ID), "map shown")
        val data = helper.level.getMapData(atlas.mapId()!!)!!
        helper.assertEquals(data.scale.toInt(), 0, "scale of the new map")
        val vanilla = MapItem.create(helper.level, 50_000, 50_000, 0, true, false)
        val vanillaData = helper.level.getMapData(vanilla.mapId()!!)!!
        helper.assertTrue(data.centerX == vanillaData.centerX && data.centerZ == vanillaData.centerZ, "on the vanilla grid")

        // Standing on the new map, nothing else is spent.
        atlas.inventoryTick(helper.level, player, EquipmentSlot.OFFHAND)
        helper.assertEquals(AtlasItem.contentsOf(atlas).emptyMaps, 1, "empty maps left after another tick")
        helper.succeed()
    }

    @GameTest
    fun aBiggerMapAlreadyCountsAsAMap(helper: GameTestHelper) {
        val big = MapItem.create(helper.level, 60_000, 60_000, 2, true, false)
        val atlas = atlasWith(big, emptyMaps = 3)
        holdAt(helper, atlas, 60_000, 60_000)
        helper.assertEquals(AtlasItem.contentsOf(atlas).emptyMaps, 3, "empty maps left")
        helper.assertEquals(atlas.mapId(), big.mapId(), "map shown")
        helper.succeed()
    }

    @GameTest
    fun doesNotSpendEmptyMapsInCreative(helper: GameTestHelper) {
        val atlas = atlasWith(emptyMaps = 1)
        holdAt(helper, atlas, 70_000, 70_000, GameType.CREATIVE)
        val contents = AtlasItem.contentsOf(atlas)
        helper.assertEquals(contents.emptyMaps, 1, "empty maps left")
        helper.assertEquals(contents.maps.size, 1, "maps created")
        helper.succeed()
    }

    @GameTest
    fun doesNotSpendEmptyMapsFromTheInventory(helper: GameTestHelper) {
        val player = mockPlayer(helper)
        val atlas = atlasWith(emptyMaps = 1)
        player.teleportTo(80_000.5, 100.0, 80_000.5)
        atlas.inventoryTick(helper.level, player, null)
        helper.assertEquals(AtlasItem.contentsOf(atlas).emptyMaps, 1, "empty maps left")
        helper.succeed()
    }

    // Step 4: sneak + use empties it (docs/requisitos/gestion-de-mapas.md)

    @GameTest
    fun sneakAndUseDropsEverything(helper: GameTestHelper) {
        val player = mockPlayer(helper)
        val pos = helper.absolutePos(BlockPos(1, 1, 1))
        player.teleportTo(pos.x + 0.5, pos.y.toDouble(), pos.z + 0.5)
        val atlas = atlasWith(mapAt(helper, 90_000, 90_000), mapAt(helper, 90_200, 90_000), emptyMaps = 10)
        player.setItemInHand(InteractionHand.MAIN_HAND, atlas)
        player.setShiftKeyDown(true)

        atlas.use(helper.level, player, InteractionHand.MAIN_HAND)
        helper.assertTrue(player.isUsingItem, "the player is emptying the atlas")
        // Hold it for a second: each tick, like the game, the use ticks and the held atlas ticks.
        // Nothing covers this spot, so a ticking atlas would also try to spend its empty maps.
        val duration = atlas.getUseDuration(player)
        for (remaining in duration downTo duration - 20) {
            atlas.item.onUseTick(helper.level, player, atlas, remaining)
            atlas.inventoryTick(helper.level, player, EquipmentSlot.MAINHAND)
        }

        helper.assertTrue(AtlasItem.contentsOf(atlas).isEmpty, "the atlas is empty")
        val dropped = helper.level.getEntitiesOfClass(ItemEntity::class.java, player.boundingBox.inflate(4.0)).map { it.item }
        helper.assertEquals(dropped.count { it.`is`(Items.FILLED_MAP) }, 2, "filled maps dropped")
        helper.assertEquals(dropped.filter { it.`is`(Items.MAP) }.sumOf { it.count }, 10, "empty maps dropped")
        helper.succeed()
    }

    // The atlas screen (docs/requisitos/gestion-de-mapas.md)

    /** A player in [helper]'s level with [atlas] in the main hand and its screen open. */
    private fun openAtlas(helper: GameTestHelper, atlas: ItemStack): Pair<ServerPlayer, AtlasMenu> {
        val player = mockPlayer(helper)
        player.setItemInHand(InteractionHand.MAIN_HAND, atlas)
        atlas.use(helper.level, player, InteractionHand.MAIN_HAND)
        val menu = player.containerMenu
        helper.assertTrue(menu is AtlasMenu, "the atlas screen is open, not $menu")
        return player to menu as AtlasMenu
    }

    private fun AtlasMenu.click(player: ServerPlayer, slotIndex: Int, input: ContainerInput = ContainerInput.PICKUP) =
        clicked(slotIndex, 0, input, player)

    private fun AtlasMenu.slotOf(player: ServerPlayer, inventorySlot: Int): Int =
        slots.first { it.container == player.inventory && it.containerSlot == inventorySlot }.index

    @GameTest
    fun useWithoutSneakingOpensTheAtlas(helper: GameTestHelper) {
        val atlas = atlasWith(emptyMaps = 10)
        val (player, _) = openAtlas(helper, atlas)
        helper.assertTrue(!player.isUsingItem, "not emptying")
        helper.assertEquals(AtlasItem.contentsOf(atlas).emptyMaps, 10, "empty maps inside")
        helper.succeed()
    }

    @GameTest
    fun knowsWhereItsMapsAre(helper: GameTestHelper) {
        val map = mapAt(helper, 100_000, 100_000)
        val atlas = holdAt(helper, atlasWith(map), 0, 0).offhandItem
        val info = AtlasItem.contentsOf(atlas).mapInfos.single()
        helper.assertEquals(info.id, map.mapId(), "map")
        helper.assertEquals(info.centerX to info.centerZ, 99_968 to 99_968, "centre (vanilla grid)")
        helper.assertEquals(info.dimension, helper.level.dimension(), "dimension")
        helper.succeed()
    }

    @GameTest
    fun clickingAMapTakesItOut(helper: GameTestHelper) {
        val taken = mapAt(helper, 101_000, 101_000)
        val kept = mapAt(helper, 101_200, 101_000)
        val atlas = atlasWith(taken, kept)
        val (player, menu) = openAtlas(helper, atlas)
        menu.clickMenuButton(player, AtlasMenu.takeMapButton(taken.mapId()!!, toInventory = false)!!)
        helper.assertEquals(menu.carried.mapId(), taken.mapId(), "map on the cursor")
        helper.assertEquals(AtlasItem.contentsOf(atlas).mapIds, listOf(kept.mapId()), "maps left inside")
        helper.succeed()
    }

    @GameTest
    fun shiftClickingAMapMovesItToTheInventory(helper: GameTestHelper) {
        val taken = mapAt(helper, 102_000, 102_000)
        val atlas = atlasWith(taken)
        val (player, menu) = openAtlas(helper, atlas)
        menu.clickMenuButton(player, AtlasMenu.takeMapButton(taken.mapId()!!, toInventory = true)!!)
        helper.assertTrue(menu.carried.isEmpty, "nothing on the cursor")
        helper.assertTrue(player.inventory.contains { it.mapId() == taken.mapId() }, "the map is in the inventory")
        helper.assertTrue(AtlasItem.contentsOf(atlas).maps.isEmpty(), "the atlas has no maps")
        helper.succeed()
    }

    @GameTest
    fun theEmptyMapsSlotHoldsTheAtlassEmptyMaps(helper: GameTestHelper) {
        val atlas = atlasWith(emptyMaps = 10)
        val (player, menu) = openAtlas(helper, atlas)
        helper.assertEquals(menu.slots[AtlasMenu.EMPTY_MAPS_SLOT].item.count, 10, "empty maps shown")

        menu.click(player, AtlasMenu.EMPTY_MAPS_SLOT)
        helper.assertEquals(menu.carried.count, 10, "empty maps taken")
        helper.assertEquals(AtlasItem.contentsOf(atlas).emptyMaps, 0, "empty maps left inside")

        menu.setCarried(ItemStack(Items.MAP, 64))
        menu.click(player, AtlasMenu.EMPTY_MAPS_SLOT)
        helper.assertEquals(AtlasItem.contentsOf(atlas).emptyMaps, 64, "empty maps put in, up to 64")
        menu.click(player, AtlasMenu.EMPTY_MAPS_SLOT)
        helper.assertEquals(AtlasItem.contentsOf(atlas).emptyMaps, 0, "the cursor was empty: takes them all")
        helper.succeed()
    }

    @GameTest
    fun theEmptyMapsSlotTakesOnlyEmptyMaps(helper: GameTestHelper) {
        val atlas = atlasWith()
        val (player, menu) = openAtlas(helper, atlas)
        menu.setCarried(ItemStack(Items.PAPER, 5))
        menu.click(player, AtlasMenu.EMPTY_MAPS_SLOT)
        helper.assertEquals(menu.carried.count, 5, "paper kept on the cursor")
        helper.assertTrue(AtlasItem.contentsOf(atlas).isEmpty, "nothing put in")
        helper.succeed()
    }

    @GameTest
    fun shiftClickingMapsInTheInventoryPutsThemIn(helper: GameTestHelper) {
        val filled = mapAt(helper, 103_000, 103_000)
        val filledId = filled.mapId()
        val atlas = atlasWith(emptyMaps = 60)
        val (player, menu) = openAtlas(helper, atlas)
        player.inventory.setItem(9, ItemStack(Items.MAP, 10))
        player.inventory.setItem(10, filled)

        menu.click(player, menu.slotOf(player, 9), ContainerInput.QUICK_MOVE)
        menu.click(player, menu.slotOf(player, 10), ContainerInput.QUICK_MOVE)
        helper.assertEquals(AtlasItem.contentsOf(atlas).emptyMaps, 64, "empty maps, up to 64")
        helper.assertEquals(player.inventory.getItem(9).count, 6, "empty maps left in the inventory")
        helper.assertEquals(AtlasItem.contentsOf(atlas).mapIds, listOf(filledId), "filled map put in")
        helper.assertTrue(player.inventory.getItem(10).isEmpty, "filled map gone from the inventory")
        helper.succeed()
    }

    @GameTest
    fun theAtlasStaysInHandWhileOpen(helper: GameTestHelper) {
        val atlas = atlasWith(emptyMaps = 3)
        val (player, menu) = openAtlas(helper, atlas)
        menu.click(player, menu.slotOf(player, player.inventory.selectedSlot))
        helper.assertTrue(menu.carried.isEmpty, "the atlas was not picked up")
        helper.assertTrue(player.mainHandItem === atlas, "the atlas is still in hand")
        helper.succeed()
    }

    @GameTest
    fun remembersTheLastMode(helper: GameTestHelper) {
        val atlas = atlasWith()
        val (player, menu) = openAtlas(helper, atlas)
        menu.clickMenuButton(player, AtlasButton.Mode(AtlasContents.MODE_MOSAIC).id)
        helper.assertEquals(AtlasItem.contentsOf(atlas).lastMode, AtlasContents.MODE_MOSAIC, "mode after choosing the map")
        menu.clickMenuButton(player, AtlasButton.Mode(AtlasContents.MODE_LIST).id)
        helper.assertEquals(AtlasItem.contentsOf(atlas).lastMode, AtlasContents.MODE_LIST, "mode after choosing the list")
        helper.succeed()
    }

    @GameTest
    fun theScaleTabsSetTheDefaultScale(helper: GameTestHelper) {
        val atlas = atlasWith()
        val (player, menu) = openAtlas(helper, atlas)
        menu.clickMenuButton(player, AtlasButton.Scale(3).id)
        helper.assertEquals(AtlasItem.contentsOf(atlas).defaultScale, 3, "default scale")
        helper.succeed()
    }

    // In a frame it is an atlas, not the map it showed (docs/requisitos/aspecto-en-mano.md)

    @GameTest
    fun inAFrameItIsNotAMap(helper: GameTestHelper) {
        val atlas = atlasWith(mapAt(helper, 95_000, 95_000))
        atlas.set(DataComponents.MAP_ID, AtlasItem.contentsOf(atlas).maps.single().get(DataComponents.MAP_ID))
        val frame = ItemFrame(helper.level, helper.absolutePos(BlockPos(1, 2, 1)), Direction.NORTH)
        frame.setItem(atlas)
        helper.assertEquals(frame.getFramedMapId(frame.item), null, "framed map id")
        helper.assertTrue(!frame.hasFramedMap(), "the frame does not hold a map")
        helper.succeed()
    }
}
