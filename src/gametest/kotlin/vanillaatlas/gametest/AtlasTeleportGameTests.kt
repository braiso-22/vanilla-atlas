package vanillaatlas.gametest

import net.fabricmc.fabric.api.gametest.v1.GameTest
import net.minecraft.core.BlockPos
import net.minecraft.core.component.DataComponents
import net.minecraft.gametest.framework.GameTestHelper
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.inventory.ContainerInput
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemStackTemplate
import net.minecraft.world.item.Items
import net.minecraft.world.item.MapItem
import net.minecraft.world.level.GameType
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.levelgen.Heightmap
import vanillaatlas.AtlasContents
import vanillaatlas.AtlasItem
import vanillaatlas.AtlasMenu
import vanillaatlas.AtlasTeleport
import vanillaatlas.ModContent
import vanillaatlas.VanillaAtlas

/** Travelling with ender pearls in the atlas (docs/requisitos/teletransporte.md). */
class AtlasTeleportGameTests {

    // Marked for removal in Minecraft with no replacement yet: kept in one place.
    @Suppress("DEPRECATION")
    private fun mockPlayer(helper: GameTestHelper): ServerPlayer = helper.makeMockServerPlayerInLevel()

    private fun <T> GameTestHelper.assertEquals(actual: T, expected: T, what: String) =
        assertTrue(actual == expected, "$what: expected $expected, got $actual")

    private fun atlasWith(vararg maps: ItemStack, emptyMaps: Int = 0, pearls: Int = 0): ItemStack = ItemStack(ModContent.ATLAS).apply {
        set(ModContent.ATLAS_CONTENTS, AtlasContents(maps.map { ItemStackTemplate.fromNonEmptyStack(it) }, emptyMaps, enderPearls = pearls))
    }

    private fun pearlsIn(atlas: ItemStack) = AtlasItem.contentsOf(atlas).enderPearls

    /** A player in [helper]'s level at (0, 1, 0) of the test, [atlas] in the main hand and its screen open. */
    private fun openAtlas(helper: GameTestHelper, atlas: ItemStack, gameType: GameType = GameType.SURVIVAL): Pair<ServerPlayer, AtlasMenu> {
        val player = mockPlayer(helper)
        player.setGameMode(gameType)
        val start = helper.absolutePos(BlockPos(0, 1, 0))
        player.teleportTo(start.x + 0.5, start.y.toDouble(), start.z + 0.5)
        player.setItemInHand(InteractionHand.MAIN_HAND, atlas)
        atlas.use(helper.level, player, InteractionHand.MAIN_HAND)
        val menu = player.containerMenu
        helper.assertTrue(menu is AtlasMenu, "the atlas screen is open, not $menu")
        return player to menu as AtlasMenu
    }

    /**
     * A scale-0 map around [destination] whose pixel there is discovered (or not), and the
     * target of that pixel.
     */
    private fun mapOver(helper: GameTestHelper, destination: BlockPos, discovered: Boolean = true): Pair<ItemStack, AtlasTeleport.Target> {
        val map = MapItem.create(helper.level, destination.x, destination.z, 0, true, false)
        val id = map.get(DataComponents.MAP_ID)!!
        val data = helper.level.getMapData(id)!!
        val pixelX = destination.x - (data.centerX - 64)
        val pixelZ = destination.z - (data.centerZ - 64)
        data.colors[pixelX + pixelZ * 128] = if (discovered) 4 else 0
        return map to AtlasTeleport.Target(id, pixelX, pixelZ)
    }

    /** A block of the test to travel to, with stone to land on: where the player should land. */
    private fun landingSpot(helper: GameTestHelper): BlockPos {
        val ground = helper.absolutePos(BlockPos(4, 1, 4))
        helper.level.setBlockAndUpdate(ground, Blocks.STONE.defaultBlockState())
        return BlockPos(ground.x, helper.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ground.x, ground.z), ground.z)
    }

    @GameTest
    fun travelsToADiscoveredPlaceForOnePearl(helper: GameTestHelper) {
        val landing = landingSpot(helper)
        val (map, target) = mapOver(helper, landing)
        val atlas = atlasWith(map, pearls = 3)
        val (player, menu) = openAtlas(helper, atlas)

        helper.assertTrue(menu.canTeleport, "the game rule lets players travel")
        helper.assertTrue(menu.clickMenuButton(player, target.toButton()), "travel accepted")
        helper.assertEquals(player.blockPosition(), landing, "where the player landed")
        helper.assertEquals(pearlsIn(atlas), 2, "pearls left")
        helper.assertTrue(player.cooldowns.isOnCooldown(ItemStack(Items.ENDER_PEARL)), "pearls cool down")
        helper.assertTrue(player.containerMenu === player.inventoryMenu, "the atlas screen closed")
        helper.assertTrue(
            player.advancements.getOrStartProgress(helper.level.server.advancements.get(VanillaAtlas.id("cartographic_shortcut"))!!).isDone,
            "Cartographic Shortcut granted",
        )
        helper.succeed()
    }

    @GameTest
    fun doesNotTravelToAPlaceNotDiscovered(helper: GameTestHelper) {
        val landing = landingSpot(helper)
        val (map, target) = mapOver(helper, landing, discovered = false)
        val atlas = atlasWith(map, pearls = 3)
        val (player, menu) = openAtlas(helper, atlas)
        val start = player.blockPosition()

        helper.assertTrue(!menu.clickMenuButton(player, target.toButton()), "travel refused")
        helper.assertEquals(player.blockPosition(), start, "the player did not move")
        helper.assertEquals(pearlsIn(atlas), 3, "no pearl spent")
        helper.succeed()
    }

    @GameTest
    fun doesNotTravelWithoutPearls(helper: GameTestHelper) {
        val landing = landingSpot(helper)
        val (map, target) = mapOver(helper, landing)
        val (player, menu) = openAtlas(helper, atlasWith(map), GameType.CREATIVE)
        val start = player.blockPosition()
        helper.assertTrue(!menu.clickMenuButton(player, target.toButton()), "travel refused, even in creative")
        helper.assertEquals(player.blockPosition(), start, "the player did not move")
        helper.succeed()
    }

    @GameTest
    fun doesNotSpendPearlsInCreative(helper: GameTestHelper) {
        val landing = landingSpot(helper)
        val (map, target) = mapOver(helper, landing)
        val atlas = atlasWith(map, pearls = 1)
        val (player, menu) = openAtlas(helper, atlas, GameType.CREATIVE)
        helper.assertTrue(menu.clickMenuButton(player, target.toButton()), "travel accepted")
        helper.assertEquals(player.blockPosition(), landing, "where the player landed")
        helper.assertEquals(pearlsIn(atlas), 1, "pearls left")
        helper.succeed()
    }

    @GameTest
    fun doesNotTravelToAMapNotInTheAtlas(helper: GameTestHelper) {
        val landing = landingSpot(helper)
        val (_, target) = mapOver(helper, landing)
        val atlas = atlasWith(pearls = 3)
        val (player, menu) = openAtlas(helper, atlas)
        helper.assertTrue(!menu.clickMenuButton(player, target.toButton()), "travel refused")
        helper.assertEquals(pearlsIn(atlas), 3, "no pearl spent")
        helper.succeed()
    }

    @GameTest
    fun doesNotTravelWhenTheGameRuleIsOff(helper: GameTestHelper) {
        val landing = landingSpot(helper)
        val (map, target) = mapOver(helper, landing)
        val atlas = atlasWith(map, pearls = 3)
        val rules = helper.level.gameRules
        // The rule is the whole server's and tests run side by side: off only for this tick.
        rules.set(AtlasTeleport.RULE, false, helper.level.server)
        try {
            val (player, menu) = openAtlas(helper, atlas)
            helper.assertTrue(!menu.canTeleport, "the screen knows travelling is off")
            helper.assertTrue(!menu.clickMenuButton(player, target.toButton()), "travel refused")
        } finally {
            rules.set(AtlasTeleport.RULE, true, helper.level.server)
        }
        helper.assertEquals(pearlsIn(atlas), 3, "no pearl spent")
        helper.succeed()
    }

    @GameTest
    fun doesNotTravelWhileOnCooldown(helper: GameTestHelper) {
        val landing = landingSpot(helper)
        val (map, target) = mapOver(helper, landing)
        val atlas = atlasWith(map, pearls = 3)
        val (player, menu) = openAtlas(helper, atlas)
        player.cooldowns.addCooldown(ItemStack(Items.ENDER_PEARL), 20)
        helper.assertTrue(!menu.clickMenuButton(player, target.toButton()), "travel refused")
        helper.assertEquals(pearlsIn(atlas), 3, "no pearl spent")
        helper.succeed()
    }

    @GameTest
    fun doesNotLandInLava(helper: GameTestHelper) {
        // A lava pool wider than the search, around the place picked.
        val centre = helper.absolutePos(BlockPos(4, 1, 4))
        val (map, target) = mapOver(helper, centre)
        val radius = 5
        for (dx in -radius..radius) for (dz in -radius..radius) {
            val column = centre.offset(dx, 0, dz)
            val top = helper.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.x, column.z)
            helper.level.setBlockAndUpdate(BlockPos(column.x, top, column.z), Blocks.LAVA.defaultBlockState())
        }
        val atlas = atlasWith(map, pearls = 3)
        val (player, menu) = openAtlas(helper, atlas)
        helper.assertTrue(!menu.clickMenuButton(player, target.toButton()), "travel refused")
        helper.assertEquals(pearlsIn(atlas), 3, "no pearl spent")
        helper.succeed()
    }

    @GameTest
    fun targetsSurviveTheButtonId(helper: GameTestHelper) {
        for (target in listOf(
            AtlasTeleport.Target(net.minecraft.world.level.saveddata.maps.MapId(0), 0, 0),
            AtlasTeleport.Target(net.minecraft.world.level.saveddata.maps.MapId(12_345), 127, 3),
            AtlasTeleport.Target(net.minecraft.world.level.saveddata.maps.MapId(AtlasTeleport.Target.MAX_MAP_ID), 127, 127),
        )) {
            helper.assertTrue(target.toButton() < 0, "$target: button id below the menu's others")
            helper.assertEquals(AtlasTeleport.Target.fromButton(target.toButton()), target, "$target after a round trip")
        }
        helper.succeed()
    }

    // The ender pearls slot

    @GameTest
    fun thePearlsSlotHoldsUpTo16Pearls(helper: GameTestHelper) {
        val atlas = atlasWith(pearls = 4)
        val (player, menu) = openAtlas(helper, atlas)
        helper.assertEquals(menu.slots[AtlasMenu.ENDER_PEARLS_SLOT].item.count, 4, "pearls shown")

        menu.setCarried(ItemStack(Items.ENDER_PEARL, 16))
        menu.clicked(AtlasMenu.ENDER_PEARLS_SLOT, 0, ContainerInput.PICKUP, player)
        helper.assertEquals(pearlsIn(atlas), 16, "pearls put in, up to 16")
        helper.assertEquals(menu.carried.count, 4, "the rest stays on the cursor")

        menu.setCarried(ItemStack(Items.PAPER, 5))
        menu.clicked(AtlasMenu.ENDER_PEARLS_SLOT, 0, ContainerInput.PICKUP, player)
        helper.assertEquals(pearlsIn(atlas), 16, "paper not put in")
        helper.succeed()
    }

    @GameTest
    fun shiftClickingPearlsPutsThemIn(helper: GameTestHelper) {
        val atlas = atlasWith()
        val (player, menu) = openAtlas(helper, atlas)
        player.inventory.setItem(9, ItemStack(Items.ENDER_PEARL, 16))
        val slot = menu.slots.first { it.container == player.inventory && it.containerSlot == 9 }.index
        menu.clicked(slot, 0, ContainerInput.QUICK_MOVE, player)
        helper.assertEquals(pearlsIn(atlas), 16, "pearls put in")
        helper.assertTrue(player.inventory.getItem(9).isEmpty, "pearls gone from the inventory")

        menu.clicked(AtlasMenu.ENDER_PEARLS_SLOT, 0, ContainerInput.QUICK_MOVE, player)
        helper.assertEquals(pearlsIn(atlas), 0, "shift-click takes them back out")
        helper.succeed()
    }

    @GameTest
    fun pearlsClickedOntoTheAtlasGoIn(helper: GameTestHelper) {
        val player = mockPlayer(helper)
        val atlas = atlasWith(pearls = 10)
        player.inventory.setItem(9, atlas)
        val menu = player.inventoryMenu
        val slot = menu.slots.first { it.container == player.inventory && it.containerSlot == 9 }.index
        menu.setCarried(ItemStack(Items.ENDER_PEARL, 16))
        menu.clicked(slot, 0, ContainerInput.PICKUP, player)
        helper.assertEquals(pearlsIn(player.inventory.getItem(9)), 16, "pearls inside, up to 16")
        helper.assertEquals(menu.carried.count, 10, "the rest stays on the cursor")
        helper.succeed()
    }

    @GameTest
    fun sneakAndUseDropsThePearlsToo(helper: GameTestHelper) {
        val player = mockPlayer(helper)
        val pos = helper.absolutePos(BlockPos(1, 1, 1))
        player.teleportTo(pos.x + 0.5, pos.y.toDouble(), pos.z + 0.5)
        val atlas = atlasWith(emptyMaps = 2, pearls = 7)
        player.setItemInHand(InteractionHand.MAIN_HAND, atlas)
        player.setShiftKeyDown(true)
        atlas.use(helper.level, player, InteractionHand.MAIN_HAND)
        val duration = atlas.getUseDuration(player)
        for (remaining in duration downTo duration - 20) {
            atlas.item.onUseTick(helper.level, player, atlas, remaining)
            atlas.inventoryTick(helper.level, player, EquipmentSlot.MAINHAND)
        }
        helper.assertTrue(AtlasItem.contentsOf(atlas).isEmpty, "the atlas is empty")
        val dropped = helper.level.getEntitiesOfClass(ItemEntity::class.java, player.boundingBox.inflate(4.0)).map { it.item }
        helper.assertEquals(dropped.filter { it.`is`(Items.ENDER_PEARL) }.sumOf { it.count }, 7, "pearls dropped")
        helper.succeed()
    }
}
