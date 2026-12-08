package vanillaatlas.gametest

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.item.Items
import vanillaatlas.AtlasItem
import vanillaatlas.ModContent

/**
 * End-to-end tests in a real client and integrated server, driven with keyboard and mouse.
 * For what needs client and server together (prediction, creative mode, screens).
 */
class AtlasClientGameTests : FabricClientGameTest {
    override fun runTest(context: ClientGameTestContext) {
        sneakUseEmptiesTheAtlasInCreative(context)
    }

    /** Regression: in creative the maps were dropped but stayed in the atlas, duplicating them. */
    private fun sneakUseEmptiesTheAtlasInCreative(context: ClientGameTestContext) {
        context.worldBuilder().create().use { world ->
            val server = world.server
            server.runCommand("gamemode creative @a")
            server.runCommand("give @a vanilla_atlas:atlas[vanilla_atlas:atlas_contents={empty_maps:5}]")
            context.waitTicks(20) // in hand, it turns one empty map into a map (free in creative)

            // Sneak + use, held for two seconds, with the player's key bindings.
            context.input.holdKey { it.keyShift }
            context.input.holdKeyFor({ it.keyUse }, 40)
            context.input.releaseKey { it.keyShift }
            context.waitTicks(20)

            server.runOnServer<RuntimeException> { s ->
                val player = s.playerList.players.single()
                val atlas = player.mainHandItem
                val dropped = player.level().getEntitiesOfClass(ItemEntity::class.java, player.boundingBox.inflate(16.0)).map { it.item }
                val emptyMaps = dropped.filter { it.`is`(Items.MAP) }.sumOf { it.count }
                val filledMaps = dropped.count { it.`is`(Items.FILLED_MAP) }
                val state = "atlas in hand: $atlas, inside: ${AtlasItem.contentsOf(atlas)}, " +
                    "dropped: $emptyMaps empty maps and $filledMaps filled maps"
                check(atlas.`is`(ModContent.ATLAS)) { "the atlas is not in hand; $state" }
                check(AtlasItem.contentsOf(atlas).isEmpty) { "the atlas is not empty; $state" }
                check(emptyMaps == 5) { "expected 5 empty maps dropped; $state" }
                check(filledMaps == 1) { "expected 1 filled map dropped (no duplicates); $state" }
            }
        }
    }
}
