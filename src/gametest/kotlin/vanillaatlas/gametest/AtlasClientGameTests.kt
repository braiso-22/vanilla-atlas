package vanillaatlas.gametest

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext
import net.minecraft.core.component.DataComponents
import java.nio.file.Path
import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemStackTemplate
import net.minecraft.world.item.MapItem
import net.minecraft.world.item.Items
import vanillaatlas.AtlasContents
import vanillaatlas.AtlasItem
import vanillaatlas.AtlasScreen
import vanillaatlas.ModContent

/**
 * End-to-end tests in a real client and integrated server, driven with keyboard and mouse.
 * For what needs client and server together (prediction, creative mode, screens).
 */
class AtlasClientGameTests : FabricClientGameTest {
    override fun runTest(context: ClientGameTestContext) {
        // scripts/record-videos.sh sets this to record the videos instead of testing.
        System.getenv("VANILLA_ATLAS_VIDEOS")?.let { dir ->
            AtlasVideos(context, Path.of(dir)).recordAll()
            return
        }
        sneakUseEmptiesTheAtlasInCreative(context)
        theScreenListsTheMapsAndTakesThemOut(context)
        rightClickOnTheMapTravelsThere(context)
    }

    /**
     * In «ver el mapa», a right click on a discovered place shows it with its coordinates, and
     * the travel button takes the player there for a pearl (docs/requisitos/teletransporte.md).
     */
    private fun rightClickOnTheMapTravelsThere(context: ClientGameTestContext) {
        context.worldBuilder().create().use { world ->
            val server = world.server
            server.runOnServer<RuntimeException> { s ->
                val player = s.playerList.players.single()
                val level = player.level()
                // A map around the player, all of it discovered.
                val map = MapItem.create(level, player.blockX, player.blockZ, 0, true, false)
                level.getMapData(map.get(DataComponents.MAP_ID)!!)!!.colors.fill(4)
                val atlas = ItemStack(ModContent.ATLAS)
                atlas.set(
                    ModContent.ATLAS_CONTENTS,
                    AtlasContents(listOf(ItemStackTemplate.fromNonEmptyStack(map)), 0, lastMode = AtlasContents.MODE_MOSAIC, enderPearls = 2),
                )
                player.setItemInHand(InteractionHand.MAIN_HAND, atlas)
            }
            context.waitTicks(20)
            context.input.pressKey { it.keyUse }
            context.waitForScreen(AtlasScreen::class.java)
            context.waitTicks(5)

            // Right click 40 blocks east of the player, in window pixels.
            val start = context.computeOnClient<Pair<Double, Double>, RuntimeException> { it.player!!.x to it.player!!.z }
            val (x, y) = context.computeOnClient<Pair<Double, Double>, RuntimeException> { mc ->
                val (gx, gy) = (mc.currentScreen as AtlasScreen).mosaicPos(start.first + 40, start.second)
                val scale = mc.window.guiScale.toDouble()
                (gx + 0.5) * scale to (gy + 0.5) * scale
            }
            context.input.setCursorPos(x, y)
            context.waitTick()
            context.input.pressMouse(InputConstants.MOUSE_BUTTON_RIGHT)
            context.waitTicks(2)
            context.takeScreenshot("atlas-teleport-picked")
            val target = context.computeOnClient<Pair<Int, Int>?, RuntimeException> { (it.currentScreen as AtlasScreen).teleportTarget }
            checkNotNull(target) { "a right click on a discovered place picks it" }
            check(Math.abs(target.first - (start.first + 40)) <= 2 && Math.abs(target.second - start.second) <= 2) {
                "picked $target, 40 blocks east of $start"
            }

            val (bx, by) = context.computeOnClient<Pair<Double, Double>, RuntimeException> { mc ->
                val (gx, gy) = (mc.currentScreen as AtlasScreen).teleportButtonCentre
                val scale = mc.window.guiScale.toDouble()
                gx * scale to gy * scale
            }
            context.input.setCursorPos(bx, by)
            context.waitTick()
            context.input.pressMouse(InputConstants.MOUSE_BUTTON_LEFT)
            context.waitForScreen(null)
            context.waitTicks(5)

            server.runOnServer<RuntimeException> { s ->
                val player = s.playerList.players.single()
                val pearls = AtlasItem.contentsOf(player.mainHandItem).enderPearls
                check(pearls == 1) { "one pearl spent: $pearls left" }
                check(Math.abs(player.blockX - target.first) <= 4 && Math.abs(player.blockZ - target.second) <= 4) {
                    "the player travelled to $target, and is at ${player.blockPosition()}"
                }
            }
        }
    }

    /** Use opens the screen; clicking a map puts it on the cursor (docs/requisitos/gestion-de-mapas.md). */
    private fun theScreenListsTheMapsAndTakesThemOut(context: ClientGameTestContext) {
        context.worldBuilder().create().use { world ->
            val server = world.server
            server.runOnServer<RuntimeException> { s ->
                val player = s.playerList.players.single()
                val level = player.level()
                // Seven maps around the player, in the vanilla grid, a bigger one to the west and
                // some empty maps. Biome previews (as explorer maps) give them something to show.
                val maps = (0 until 7).map { i -> MapItem.create(level, (i % 3 - 1) * 128, (i / 3 - 1) * 128, 0, true, false) } +
                    MapItem.create(level, -300, 0, 1, true, false)
                maps.forEach { MapItem.renderBiomePreviewMap(level, it) }
                val atlas = ItemStack(ModContent.ATLAS)
                atlas.set(ModContent.ATLAS_CONTENTS, AtlasContents(maps.map { ItemStackTemplate.fromNonEmptyStack(it) }, 12))
                player.setItemInHand(InteractionHand.MAIN_HAND, atlas)
            }
            context.waitTicks(20)

            context.input.pressKey { it.keyUse }
            context.waitForScreen(AtlasScreen::class.java)
            context.waitTicks(5)
            context.takeScreenshot("atlas-screen")

            // Click the first map (north-west), in window pixels.
            val (x, y) = context.computeOnClient<Pair<Double, Double>, RuntimeException> { mc ->
                val (cx, cy) = (mc.currentScreen as AtlasScreen).mapCellCenter(0)
                val scale = mc.window.guiScale.toDouble()
                cx * scale to cy * scale
            }
            context.input.setCursorPos(x, y)
            context.waitTick()
            // The middle button (pick block) does not take maps out.
            context.input.pressMouse(InputConstants.MOUSE_BUTTON_MIDDLE)
            context.waitTicks(5)
            server.runOnServer<RuntimeException> { s ->
                val inside = AtlasItem.contentsOf(s.playerList.players.single().mainHandItem).maps.size
                check(inside == 8) { "the middle button took nothing: 8 maps inside, not $inside" }
            }
            context.input.pressMouse(InputConstants.MOUSE_BUTTON_LEFT)
            context.waitTicks(5)
            context.takeScreenshot("atlas-screen-map-taken")

            server.runOnServer<RuntimeException> { s ->
                val player = s.playerList.players.single()
                val carried = player.containerMenu.carried
                val inside = AtlasItem.contentsOf(player.mainHandItem)
                check(carried.`is`(Items.FILLED_MAP)) { "a map is on the cursor, not $carried" }
                check(inside.maps.size == 7) { "7 maps left in the atlas, not ${inside.maps.size}" }
                val takenCenter = inside.mapInfos.none { it.id == carried.get(DataComponents.MAP_ID) }
                check(takenCenter) { "the taken map is no longer inside" }
            }

            // Shift + click on the next map: straight to the inventory, the one on the cursor stays.
            val (nx, ny) = context.computeOnClient<Pair<Double, Double>, RuntimeException> { mc ->
                val (cx, cy) = (mc.currentScreen as AtlasScreen).mapCellCenter(0)
                val scale = mc.window.guiScale.toDouble()
                cx * scale to cy * scale
            }
            context.input.setCursorPos(nx, ny)
            context.waitTick()
            context.shiftClick()
            context.waitTicks(5)
            server.runOnServer<RuntimeException> { s ->
                val player = s.playerList.players.single()
                val inside = AtlasItem.contentsOf(player.mainHandItem).maps.size
                val inInventory = (0 until player.inventory.containerSize).count { player.inventory.getItem(it).`is`(Items.FILLED_MAP) }
                check(inside == 6 && inInventory == 1) { "shift-click moves a map to the inventory: $inside inside, $inInventory in the inventory" }
            }

            // «Ver el mapa»: the maps where they are; dragging moves the view.
            context.clickScreenButton("gui.vanilla_atlas.mode.list")
            context.waitTicks(5)
            context.takeScreenshot("atlas-screen-mosaic")
            val before = context.computeOnClient<Pair<Double, Double>, RuntimeException> { (it.currentScreen as AtlasScreen).viewCentre }
            context.input.setCursorPos(x, y + 40)
            context.waitTick()
            context.input.holdMouse(InputConstants.MOUSE_BUTTON_LEFT)
            context.waitTick() // the game handles mouse movement once a frame
            context.input.moveCursor(64.0, 0.0)
            context.waitTick()
            context.input.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT)
            context.waitTicks(5)
            context.takeScreenshot("atlas-screen-mosaic-dragged")
            val after = context.computeOnClient<Pair<Double, Double>, RuntimeException> { (it.currentScreen as AtlasScreen).viewCentre }
            check(after.first < before.first && after.second == before.second) { "dragging right moves the view west: $before -> $after" }

            // The mouse wheel zooms, keeping the block under the mouse in place.
            fun view() = context.computeOnClient<Triple<Int, Double, Double>, RuntimeException> {
                val screen = it.currentScreen as AtlasScreen
                Triple(screen.zoom, screen.viewCentre.first, screen.viewCentre.second)
            }
            val (zoomBefore, xBefore, zBefore) = view()
            context.input.scroll(1.0)
            context.waitTick()
            val (zoomIn, xIn, zIn) = view()
            check(zoomIn == zoomBefore * 2) { "zoomed in: $zoomBefore -> $zoomIn" }
            check(xIn != xBefore || zIn != zBefore) { "zoomed towards the mouse, not the centre" }
            context.takeScreenshot("atlas-screen-mosaic-zoomed-in")
            repeat(4) { context.input.scroll(-1.0); context.waitTick() }
            check(view().first == AtlasScreen.MIN_MOSAIC_MAP_SIZE) { "zoomed out to the minimum: ${view().first}" }
            context.takeScreenshot("atlas-screen-mosaic-zoomed-out")
            context.input.pressKey(InputConstants.KEY_ESCAPE)
            context.waitForScreen(null)

            // It opens again in the mode used last.
            context.waitTicks(5)
            context.input.pressKey { it.keyUse }
            context.waitForScreen(AtlasScreen::class.java)
            server.runOnServer<RuntimeException> { s ->
                val mode = AtlasItem.contentsOf(s.playerList.players.single().mainHandItem).lastMode
                check(mode == AtlasContents.MODE_MOSAIC) { "remembers the map mode, not $mode" }
            }
            context.input.pressKey(InputConstants.KEY_ESCAPE)
            context.waitForScreen(null)
        }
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
            context.waitTicks(5) // as a player does: sneak first, or use opens the atlas screen
            check(context.computeOnClient<Boolean, RuntimeException> { it.player!!.isShiftKeyDown }) { "sneaking" }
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
