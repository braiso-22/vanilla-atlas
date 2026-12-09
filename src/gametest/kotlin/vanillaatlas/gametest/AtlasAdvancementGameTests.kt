package vanillaatlas.gametest

import com.google.gson.JsonElement
import com.google.gson.JsonParser
import net.fabricmc.fabric.api.gametest.v1.GameTest
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.Registries
import net.minecraft.gametest.framework.GameTestHelper
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.inventory.ContainerInput
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemStackTemplate
import net.minecraft.world.item.Items
import net.minecraft.world.item.MapItem
import net.minecraft.world.level.GameType
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.saveddata.maps.MapItemSavedData
import net.minecraft.world.level.storage.loot.functions.ExplorationMapFunction
import vanillaatlas.AtlasContents
import vanillaatlas.Destinations
import vanillaatlas.ModContent
import vanillaatlas.VanillaAtlas

/** The mod's advancements, granted in a real server (docs/requisitos/logros.md). */
class AtlasAdvancementGameTests {

    // Marked for removal in Minecraft with no replacement yet: kept in one place.
    @Suppress("DEPRECATION")
    private fun mockPlayer(helper: GameTestHelper, gameType: GameType = GameType.SURVIVAL): ServerPlayer =
        helper.makeMockServerPlayerInLevel().apply { setGameMode(gameType) }

    private fun GameTestHelper.has(player: ServerPlayer, advancement: String): Boolean {
        val holder = checkNotNull(level.server.advancements.get(VanillaAtlas.id(advancement))) { "no advancement $advancement" }
        return player.advancements.getOrStartProgress(holder).isDone
    }

    private fun GameTestHelper.assertHas(player: ServerPlayer, advancement: String) =
        assertTrue(has(player, advancement), "$advancement should be granted")

    private fun GameTestHelper.assertHasNot(player: ServerPlayer, advancement: String) =
        assertTrue(!has(player, advancement), "$advancement should not be granted")

    private fun mapAt(helper: GameTestHelper, x: Int, z: Int, scale: Int = 0): ItemStack =
        MapItem.create(helper.level, x, z, scale.toByte(), true, false)

    private fun atlasWith(maps: List<ItemStack>, emptyMaps: Int = 0): ItemStack = ItemStack(ModContent.ATLAS).apply {
        set(ModContent.ATLAS_CONTENTS, AtlasContents(maps.map { ItemStackTemplate.fromNonEmptyStack(it) }, emptyMaps))
    }

    /** [atlas] in [player]'s inventory (not a hand), ticked once as the game would. */
    private fun keepInInventory(helper: GameTestHelper, player: ServerPlayer, atlas: ItemStack) {
        player.inventory.setItem(9, atlas)
        atlas.inventoryTick(helper.level, player, null)
    }

    /** [side]×[side] scale-0 maps side by side, from the map covering (x, z). */
    private fun square(helper: GameTestHelper, side: Int, x: Int, z: Int): List<ItemStack> =
        (0 until side).flatMap { i -> (0 until side).map { j -> mapAt(helper, x + i * 128, z + j * 128) } }

    // Their own tab, there from the start (docs/requisitos/logros.md)

    @GameTest
    fun theAtlasTabIsThereFromTheStart(helper: GameTestHelper) {
        val player = mockPlayer(helper)
        player.tick() // where vanilla fires minecraft:tick
        helper.assertHas(player, "root")
        val tree = helper.level.server.advancements.tree()
        val shown = helper.level.server.advancements.allAdvancements
            .filter { it.id().namespace == VanillaAtlas.MOD_ID && it.value().display().isPresent }
        helper.assertTrue(shown.size == 10, "advancements shown: ${shown.size}")
        for (holder in shown) {
            helper.assertTrue(
                tree.get(holder)?.root()?.holder()?.id() == VanillaAtlas.id("root"),
                "${holder.id()} is in the Vanilla Atlas tab",
            )
        }
        helper.succeed()
    }

    // The recipe book shows the atlas once you get leather (docs/requisitos/receta.md)

    @GameTest
    fun gettingLeatherUnlocksTheAtlasRecipe(helper: GameTestHelper) {
        val player = mockPlayer(helper)
        val recipe = ResourceKey.create(Registries.RECIPE, VanillaAtlas.id("atlas"))
        helper.assertTrue(!player.recipeBook.contains(recipe), "recipe unlocked from the start")
        player.inventory.add(ItemStack(Items.LEATHER))
        player.inventoryMenu.broadcastChanges()
        helper.assertTrue(player.recipeBook.contains(recipe), "recipe unlocked after getting leather")
        helper.succeed()
    }

    // «Cartógrafo de bolsillo»

    @GameTest
    fun gettingAnAtlasGrantsPocketCartographer(helper: GameTestHelper) {
        val player = mockPlayer(helper)
        helper.assertHasNot(player, "pocket_cartographer")
        player.inventory.add(ItemStack(ModContent.ATLAS))
        player.inventoryMenu.broadcastChanges()
        helper.assertHas(player, "pocket_cartographer")
        helper.succeed()
    }

    // «Primer trazo» and «Sin papel»

    @GameTest
    fun drawingAMapGrantsFirstStroke(helper: GameTestHelper) {
        val player = mockPlayer(helper)
        val atlas = atlasWith(emptyList(), emptyMaps = 1)
        player.setItemSlot(EquipmentSlot.OFFHAND, atlas)
        player.teleportTo(200_000.5, 100.0, 200_000.5)
        atlas.inventoryTick(helper.level, player, EquipmentSlot.OFFHAND)
        helper.assertHas(player, "first_stroke")
        helper.assertHasNot(player, "out_of_paper")
        helper.succeed()
    }

    @GameTest
    fun needingAMapWithoutEmptyMapsGrantsOutOfPaper(helper: GameTestHelper) {
        val player = mockPlayer(helper)
        val atlas = atlasWith(listOf(mapAt(helper, 210_000, 210_000)))
        player.setItemSlot(EquipmentSlot.OFFHAND, atlas)

        player.teleportTo(210_000.5, 100.0, 210_000.5) // on its map: nothing to draw
        atlas.inventoryTick(helper.level, player, EquipmentSlot.OFFHAND)
        helper.assertHasNot(player, "out_of_paper")

        player.teleportTo(210_000.5 + 1000, 100.0, 210_000.5) // off its map, no empty maps
        atlas.inventoryTick(helper.level, player, EquipmentSlot.OFFHAND)
        helper.assertHas(player, "out_of_paper")
        helper.succeed()
    }

    @GameTest
    fun noOutOfPaperInCreative(helper: GameTestHelper) {
        val player = mockPlayer(helper, GameType.CREATIVE)
        val atlas = atlasWith(emptyList())
        player.setItemSlot(EquipmentSlot.OFFHAND, atlas)
        player.teleportTo(220_000.5, 100.0, 220_000.5)
        atlas.inventoryTick(helper.level, player, EquipmentSlot.OFFHAND)
        helper.assertHasNot(player, "out_of_paper")
        helper.succeed()
    }

    // «Listo para explorar»

    @GameTest
    fun puttingInThe64thEmptyMapGrantsReadyToExplore(helper: GameTestHelper) {
        val player = mockPlayer(helper)
        player.inventory.setItem(9, atlasWith(emptyList(), emptyMaps = 60))
        val menu = player.inventoryMenu
        val slot = menu.slots.first { it.container == player.inventory && it.containerSlot == 9 }.index

        menu.setCarried(ItemStack(Items.MAP, 3))
        menu.clicked(slot, 0, ContainerInput.PICKUP, player)
        helper.assertHasNot(player, "ready_to_explore") // 63

        menu.setCarried(ItemStack(Items.MAP, 1))
        menu.clicked(slot, 0, ContainerInput.PICKUP, player)
        helper.assertHas(player, "ready_to_explore")
        helper.succeed()
    }

    @GameTest
    fun havingAFullAtlasGrantsReadyToExplore(helper: GameTestHelper) {
        val player = mockPlayer(helper)
        keepInInventory(helper, player, atlasWith(emptyList(), emptyMaps = 64))
        helper.assertHas(player, "ready_to_explore")
        helper.succeed()
    }

    // «Guía de viajes»

    /** A map with [destination] marked on it, as an explorer map has. */
    private fun explorerMap(helper: GameTestHelper, destination: net.minecraft.resources.ResourceKey<net.minecraft.world.level.saveddata.maps.MapDecorationType>, x: Int): ItemStack {
        val map = mapAt(helper, x, 230_000)
        val type = helper.level.registryAccess().lookupOrThrow(Registries.MAP_DECORATION_TYPE).getOrThrow(destination)
        MapItemSavedData.addTargetDecoration(map, BlockPos(x, 64, 230_000), "+", type)
        return map
    }

    @GameTest
    fun aMapOfEveryDestinationGrantsTravelGuide(helper: GameTestHelper) {
        val maps = Destinations.ALL.mapIndexed { i, destination -> explorerMap(helper, destination, 230_000 + i * 128) }

        val missingOne = mockPlayer(helper)
        keepInInventory(helper, missingOne, atlasWith(maps.drop(1)))
        helper.assertHasNot(missingOne, "travel_guide")

        val player = mockPlayer(helper)
        keepInInventory(helper, player, atlasWith(maps))
        helper.assertHas(player, "travel_guide")
        helper.succeed()
    }

    /** Every destination the game's explorer and treasure maps point to, from loot tables and trades. */
    @GameTest
    fun travelGuideAsksForEveryDestinationOfTheGame(helper: GameTestHelper) {
        val default = ExplorationMapFunction.DEFAULT_DECORATION.unwrapKey().orElseThrow().identifier()
        val found = HashSet<Identifier>()
        fun collect(json: JsonElement) {
            when {
                json.isJsonArray -> json.asJsonArray.forEach(::collect)
                json.isJsonObject -> {
                    val obj = json.asJsonObject
                    val kind = (obj["function"] ?: obj["type"])?.takeIf { it.isJsonPrimitive }?.asString
                    if (kind == "minecraft:exploration_map") {
                        found += obj["decoration"]?.asString?.let(Identifier::parse) ?: default
                    }
                    obj.entrySet().forEach { collect(it.value) }
                }
            }
        }
        val resources = helper.level.server.resourceManager
        for (folder in listOf("loot_table", "villager_trade", "item_modifier")) {
            resources.listResources(folder) { it.path.endsWith(".json") }.values.forEach { resource ->
                resource.openAsReader().use { collect(JsonParser.parseReader(it)) }
            }
        }
        val expected = Destinations.ALL.map { it.identifier() }.toSet()
        helper.assertTrue(found == expected, "destinations: missing ${found - expected}, extra ${expected - found}")
        helper.succeed()
    }

    // «Me cansé de explorar»

    /** An atlas with a map, dropped by [thrower] at [pos] (relative to the test). */
    private fun throwAtlas(helper: GameTestHelper, thrower: ServerPlayer?, pos: BlockPos, atlas: ItemStack): ItemEntity {
        val at = helper.absoluteVec(net.minecraft.world.phys.Vec3.atCenterOf(pos))
        val item = ItemEntity(helper.level, at.x, at.y, at.z, atlas)
        if (thrower != null) item.setThrower(thrower)
        helper.level.addFreshEntity(item)
        return item
    }

    private fun hurt(helper: GameTestHelper, item: ItemEntity, source: DamageSource) {
        item.hurtServer(helper.level, source, 100f)
    }

    @GameTest(maxTicks = 100)
    fun throwingAnAtlasIntoLavaGrantsDoneExploring(helper: GameTestHelper) {
        val player = mockPlayer(helper)
        val lava = BlockPos(1, 1, 1)
        helper.setBlock(lava, Blocks.LAVA)
        throwAtlas(helper, player, lava, atlasWith(listOf(mapAt(helper, 240_000, 240_000))))
        helper.succeedWhen { helper.assertHas(player, "done_exploring") }
    }

    @GameTest
    fun aCactusOrFireAlsoGrantDoneExploring(helper: GameTestHelper) {
        val sources = helper.level.damageSources()
        for (source in listOf(sources.cactus(), sources.inFire(), sources.onFire())) {
            val player = mockPlayer(helper)
            val item = throwAtlas(helper, player, BlockPos(1, 2, 1), atlasWith(listOf(mapAt(helper, 250_000, 250_000))))
            hurt(helper, item, source)
            helper.assertTrue(item.isRemoved, "the atlas was destroyed by ${source.msgId}")
            helper.assertHas(player, "done_exploring")
        }
        helper.succeed()
    }

    @GameTest
    fun otherWaysToDestroyAnAtlasDoNotGrantDoneExploring(helper: GameTestHelper) {
        val sources = helper.level.damageSources()
        val player = mockPlayer(helper)
        val map = mapAt(helper, 260_000, 260_000)

        // An explosion.
        hurt(helper, throwAtlas(helper, player, BlockPos(1, 2, 1), atlasWith(listOf(map))), sources.explosion(null, null))
        // An atlas without maps.
        hurt(helper, throwAtlas(helper, player, BlockPos(1, 2, 1), atlasWith(emptyList())), sources.cactus())
        helper.assertHasNot(player, "done_exploring")

        // Not thrown by the player: nobody gets it.
        hurt(helper, throwAtlas(helper, null, BlockPos(1, 2, 1), atlasWith(listOf(map))), sources.cactus())
        helper.assertHasNot(player, "done_exploring")
        helper.succeed()
    }

    // Coverage: «El barrio», «La comarca», «Atlas del mundo»

    @GameTest
    fun a3x3AreaGrantsTheNeighbourhood(helper: GameTestHelper) {
        val player = mockPlayer(helper)
        keepInInventory(helper, player, atlasWith(square(helper, 3, 270_000, 270_000)))
        helper.assertHas(player, "neighbourhood")
        helper.assertHasNot(player, "region")
        helper.succeed()
    }

    @GameTest
    fun a3x3AreaWithAHoleIsNotEnough(helper: GameTestHelper) {
        val player = mockPlayer(helper)
        val maps = square(helper, 3, 275_000, 275_000).filterIndexed { i, _ -> i != 4 } // without the middle one
        keepInInventory(helper, player, atlasWith(maps))
        helper.assertHasNot(player, "neighbourhood")
        helper.succeed()
    }

    @GameTest
    fun a5x5AreaGrantsTheRegion(helper: GameTestHelper) {
        val player = mockPlayer(helper)
        keepInInventory(helper, player, atlasWith(square(helper, 5, 280_000, 280_000)))
        helper.assertHas(player, "region")
        helper.succeed()
    }

    @GameTest
    fun sixtyFourMapsGrantTheWorldAtlas(helper: GameTestHelper) {
        val maps = square(helper, 8, 290_000, 290_000)

        // 63 different maps and a duplicate of one of them (same place and scale).
        val withDuplicate = mockPlayer(helper)
        keepInInventory(helper, withDuplicate, atlasWith(maps.drop(1) + mapAt(helper, 290_000 + 128, 290_000)))
        helper.assertHasNot(withDuplicate, "world_atlas")

        val player = mockPlayer(helper)
        keepInInventory(helper, player, atlasWith(maps))
        helper.assertHas(player, "world_atlas")
        helper.succeed()
    }
}
