package vanillaatlas.gametest

import com.mojang.blaze3d.platform.InputConstants
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.player.ChatVisiblity
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.MapItem
import net.minecraft.world.level.levelgen.Heightmap
import vanillaatlas.AtlasContents
import vanillaatlas.AtlasItem
import vanillaatlas.AtlasMenu
import vanillaatlas.AtlasScreen
import vanillaatlas.AtlasTeleport
import vanillaatlas.ModContent
import java.nio.file.Files
import java.nio.file.Path
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Records short clips of each feature, a frame per tick, for the mod's page: run
 * scripts/record-videos.sh, which turns the frames into videos. Not a test.
 * The game draws no mouse pointer in screenshots, so one is drawn here.
 */
class AtlasVideos(private val context: ClientGameTestContext, private val framesDir: Path) {
    private var clipDir: Path = framesDir
    private var frame = 0
    private var cursorX = 0.0
    private var cursorY = 0.0
    private val input get() = context.input

    fun recordAll() {
        context.runOnClient<RuntimeException> { mc ->
            mc.window.setWindowed(1280, 720)
            mc.options.chatVisibility().set(ChatVisiblity.HIDDEN)
        }
        drawPointerInScreens()
        context.worldBuilder()
            .setUseConsistentSettings(false)
            .adjustSettings { it.seed = "vanilla atlas" }
            .create().use { world ->
                val server = world.server
                listOf("time set noon", "weather clear", "difficulty peaceful", "gamemode creative @a").forEach(server::runCommand)
                val (cx, cz) = server.compute { s ->
                    val player = s.player()
                    val atlas = ItemStack(ModContent.ATLAS)
                    atlas.set(ModContent.ATLAS_CONTENTS, AtlasContents(emptyList(), 20))
                    player.setItemSlot(EquipmentSlot.OFFHAND, atlas)
                    player.abilities.flying = true
                    player.onUpdateAbilities()
                    gridCentre(player.x) to gridCentre(player.z)
                }
                exploreAround(world.server, cx, cz)
                flyingSwitchesMaps(server, cx, cz)
                landAndSurvive(server, cx, cz)
                puttingMapsIn(server)
                listOfMaps()
                mapView()
                travelling(server)
                emptyingTheAtlas(server)
            }
    }

    // Clips

    /** Flying east: the map in hand switches to the next one, then a new map is drawn. */
    private fun flyingSwitchesMaps(server: Server, cx: Int, cz: Int) {
        server.runCommand("tp @a $cx 140 $cz -90 30")
        context.waitTicks(40)
        clip("1-mapa-en-mano")
        record(20)
        input.holdKey { it.keySprint }
        input.holdKey { it.keyUp }
        record(200)
        input.releaseKey { it.keyUp }
        input.releaseKey { it.keySprint }
        record(30)
    }

    /** Empty maps and a map clicked onto the atlas in the inventory. */
    private fun puttingMapsIn(server: Server) {
        server.run { s ->
            val player = s.player()
            player.inventory.setItem(9, ItemStack(Items.MAP, 16))
            val map = MapItem.create(player.level(), player.blockX + 2000, player.blockZ, 0, true, false)
            player.inventory.setItem(10, map)
        }
        context.waitTicks(5)
        clip("2-meter-mapas")
        record(10)
        input.pressKey { it.keyInventory }
        context.waitForScreen(InventoryScreen::class.java)
        moveTo(inventoryPos(0, 0), 10)
        record(10)
        moveTo(inventorySlot(9), 15)
        click()
        moveTo(inventoryPos(77 + 8, 62 + 8), 20) // the off-hand slot, holding the atlas
        click()
        record(15)
        moveTo(inventorySlot(10), 20)
        click()
        moveTo(inventoryPos(77 + 8, 62 + 8), 20)
        click()
        record(40) // the atlas's tooltip: how many maps it holds
        input.pressKey { it.keyInventory }
        record(10)
    }

    /** The atlas screen's list: tooltips, taking a map out, shift-click, the empty maps slot. */
    private fun listOfMaps() {
        clip("3-lista-de-mapas")
        record(10)
        input.pressKey { it.keyUse }
        context.waitForScreen(AtlasScreen::class.java)
        moveTo(atlasPos(88, 120), 1)
        record(15)
        for (i in listOf(0, 1, 2, 7, 4)) {
            moveTo(atlasCell(i), 10)
            record(15)
        }
        click() // takes the map under the pointer
        moveTo(atlasPos(AtlasMenu.INVENTORY_X + 4 * 18 + 8, AtlasMenu.INVENTORY_Y + 8), 20)
        click() // and leaves it in the inventory
        record(10)
        moveTo(atlasCell(0), 20)
        input.holdKey { it.keyShift }
        record(5)
        click() // shift-click: straight to the inventory
        input.releaseKey { it.keyShift }
        record(15)
        moveTo(atlasPos(AtlasMenu.EMPTY_MAPS_X + 8, AtlasMenu.EMPTY_MAPS_Y + 8), 20)
        record(20)
        input.pressKey(InputConstants.KEY_ESCAPE)
        context.waitForScreen(null)
        record(10)
    }

    /** The atlas screen's map: where the maps are, dragged, zoomed, another scale. */
    private fun mapView() {
        clip("4-vista-de-mapa")
        record(10)
        input.pressKey { it.keyUse }
        context.waitForScreen(AtlasScreen::class.java)
        moveTo(atlasPos(88, 120), 1)
        record(10)
        val modeButton = AtlasScreen.WIDTH - 8 - 70 - 2 - AtlasScreen.MODE_BUTTON_WIDTH / 2
        moveTo(atlasPos(modeButton, 9), 20)
        click()
        record(20)
        val centre = atlasPos(AtlasScreen.GRID_X + AtlasScreen.MOSAIC_WIDTH / 2, AtlasScreen.GRID_Y + AtlasScreen.ROWS * AtlasScreen.CELL / 2)
        moveTo(centre, 15)
        drag(centre.first + 40, centre.second + 20, 25)
        record(10)
        drag(centre.first - 30, centre.second - 25, 25)
        record(10)
        moveTo(centre, 10)
        repeat(2) { input.scroll(-1.0); record(12) }
        repeat(3) { input.scroll(1.0); record(12) }
        input.scroll(-1.0)
        record(15)
        val scale = { s: Int -> atlasPos(AtlasScreen.GRID_X + s * AtlasScreen.SCALE_BUTTON_WIDTH + AtlasScreen.SCALE_BUTTON_WIDTH / 2, AtlasScreen.SCALE_BUTTONS_Y + 7) }
        moveTo(scale(1), 20)
        click() // 1:2: no maps of that scale, the 1:1 maps show faded underneath
        record(30)
        moveTo(scale(0), 15)
        click()
        record(20)
        // Back to the list, so the atlas opens there next time.
        moveTo(atlasPos(modeButton, 9), 15)
        click()
        record(10)
        input.pressKey(InputConstants.KEY_ESCAPE)
        context.waitForScreen(null)
        record(10)
    }

    /**
     * Ender pearls into their slot, then in the map a right click on a discovered place and
     * the travel button: one pearl takes the player there.
     */
    private fun travelling(server: Server) {
        // A discovered place with ground to land on, a bit away from the player.
        val target = server.compute { s ->
            val player = s.player()
            val level = player.level()
            val atlas = player.offhandItem
            val maps = AtlasItem.contentsOf(atlas).withInfosFrom(level::getMapData).mapInfos.filter { it.dimension == level.dimension() }
            val offsets = listOf(-80 to -50, 70 to -50, -80 to 40, 70 to 40, -40 to -60, 40 to 60, -90 to 0, 90 to 0)
            offsets.map { (dx, dz) -> player.blockX + dx to player.blockZ + dz }.first { (x, z) ->
                val discovered = maps.any { map ->
                    val data = level.getMapData(map.id) ?: return@any false
                    val size = 1 shl map.scale
                    val px = Math.floorDiv(x - (map.centerX - 64 * size), size)
                    val pz = Math.floorDiv(z - (map.centerZ - 64 * size), size)
                    px in 0 until 128 && pz in 0 until 128 && data.colors[px + pz * 128].toInt() != 0
                }
                discovered && AtlasTeleport.safeSpotNear(level, x, z) != null
            }.also { player.inventory.setItem(11, ItemStack(Items.ENDER_PEARL, 16)) }
        }
        context.waitTicks(5)
        clip("6-viajar")
        record(10)
        input.pressKey { it.keyUse }
        context.waitForScreen(AtlasScreen::class.java)
        moveTo(atlasPos(88, 120), 1)
        record(10)
        // Take the pearls and leave them in their slot.
        moveTo(atlasPos(AtlasMenu.INVENTORY_X + 2 * 18 + 8, AtlasMenu.INVENTORY_Y + 8), 20)
        click()
        moveTo(atlasPos(AtlasMenu.ENDER_PEARLS_X + 8, AtlasMenu.ENDER_PEARLS_Y + 8), 25)
        click()
        record(25) // the slot's tooltip
        val modeButton = AtlasScreen.WIDTH - 8 - 70 - 2 - AtlasScreen.MODE_BUTTON_WIDTH / 2
        moveTo(atlasPos(modeButton, 9), 20)
        click()
        record(15)
        val place = context.computeOnClient<Pair<Int, Int>, RuntimeException> {
            (it.currentScreen as AtlasScreen).mosaicPos(target.first + 0.5, target.second + 0.5)
        }
        moveTo(place, 25)
        record(5)
        rightClick()
        record(25) // the cross and its coordinates
        val button = context.computeOnClient<Pair<Int, Int>, RuntimeException> { (it.currentScreen as AtlasScreen).teleportButtonCentre }
        moveTo(button, 20)
        record(10)
        click()
        context.waitForScreen(null)
        record(50) // landing there, with the pearl's particles
    }

    /** Sneak + use: the maps come out one by one, like emptying a bundle. */
    private fun emptyingTheAtlas(server: Server) {
        // Maps taken out earlier may be in the main hand: put them away, the atlas is in the off-hand.
        server.run { s ->
            val player = s.player()
            val held = player.mainHandItem.copyAndClear()
            player.inventory.setItem(30, held)
        }
        context.runOnClient<RuntimeException> { mc -> mc.player!!.setXRot(35f) }
        context.waitTicks(5)
        clip("5-vaciar")
        record(15)
        input.holdKey { it.keyShift }
        record(5)
        input.holdKey { it.keyUse }
        record(80)
        input.releaseKey { it.keyUse }
        input.releaseKey { it.keyShift }
        record(40)
    }

    // Set-up, not recorded

    /** Visits the 3×3 maps around the centre so the atlas draws them. */
    private fun exploreAround(server: Server, cx: Int, cz: Int) {
        for (dz in -1..1) for (dx in -1..1) {
            server.runCommand("tp @a ${cx + dx * 128} 140 ${cz + dz * 128}")
            context.waitTicks(100)
        }
    }

    private fun landAndSurvive(server: Server, cx: Int, cz: Int) {
        server.run { s ->
            val player = s.player()
            val x = cx + 20
            val y = player.level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, cz)
            player.teleportTo(x + 0.5, y.toDouble(), cz + 0.5)
        }
        server.runCommand("gamemode survival @a")
        server.runCommand("tp @a ~ ~ ~ 0 20")
        context.waitTicks(40)
    }

    // Frames

    private fun clip(name: String) {
        clipDir = framesDir.resolve(name)
        Files.createDirectories(clipDir)
        frame = 0
    }

    private fun record(ticks: Int) = repeat(ticks) {
        context.waitTick()
        context.takeScreenshot(TestScreenshotOptions.of("%04d".format(frame++)).disableCounterPrefix().withDestinationDir(clipDir))
    }

    // The pointer, in GUI coordinates

    private fun moveTo(target: Pair<Int, Int>, ticks: Int) {
        val (x0, y0) = cursorX to cursorY
        for (i in 1..ticks) {
            val t = i.toDouble() / ticks
            val eased = t * t * (3 - 2 * t)
            setCursor(x0 + (target.first - x0) * eased, y0 + (target.second - y0) * eased)
            record(1)
        }
    }

    private fun drag(x: Int, y: Int, ticks: Int) {
        input.holdMouse(InputConstants.MOUSE_BUTTON_LEFT)
        record(1)
        moveTo(x to y, ticks)
        input.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT)
    }

    private fun click() {
        input.pressMouse(InputConstants.MOUSE_BUTTON_LEFT)
        record(3)
    }

    private fun rightClick() {
        input.pressMouse(InputConstants.MOUSE_BUTTON_RIGHT)
        record(3)
    }

    private fun setCursor(x: Double, y: Double) {
        cursorX = x
        cursorY = y
        val ratio = context.computeOnClient<Double, RuntimeException> { it.window.screenWidth.toDouble() / it.window.guiScaledWidth }
        input.setCursorPos(x * ratio, y * ratio)
    }

    private fun inventoryPos(x: Int, y: Int): Pair<Int, Int> = context.computeOnClient<Pair<Int, Int>, RuntimeException> { mc ->
        (mc.window.guiScaledWidth - 176) / 2 + x to (mc.window.guiScaledHeight - 166) / 2 + y
    }

    private fun inventorySlot(index: Int) = inventoryPos(8 + index % 9 * 18 + 8, 84 + (index / 9 - 1) * 18 + 8)

    private fun atlasPos(x: Int, y: Int) = context.computeOnClient<Pair<Int, Int>, RuntimeException> { (it.currentScreen as AtlasScreen).screenPos(x, y) }

    private fun atlasCell(index: Int) = context.computeOnClient<Pair<Int, Int>, RuntimeException> { (it.currentScreen as AtlasScreen).mapCellCenter(index) }

    /** Draws an arrow pointer over every screen, where the mouse is. */
    private fun drawPointerInScreens() {
        ScreenEvents.AFTER_INIT.register { mc, screen, _, _ ->
            //? if >=26.4 {
            /*ScreenEvents.afterExtract(screen).register { _, graphics -> drawPointer(mc, graphics) }
            *///?} else {
            ScreenEvents.afterExtract(screen).register { _, graphics, _, _, _ -> drawPointer(mc, graphics) }
            //?}
        }
    }

    private fun drawPointer(mc: Minecraft, graphics: GuiGraphicsExtractor) {
        val x = mc.mouseHandler.getScaledXPos(mc.window).toFloat()
        val y = mc.mouseHandler.getScaledYPos(mc.window).toFloat()
        graphics.pose().pushMatrix()
        graphics.pose().translate(x, y)
        graphics.pose().scale(0.6f, 0.6f)
        POINTER.forEachIndexed { row, line ->
            line.forEachIndexed { col, c ->
                val color = when (c) { 'X' -> 0xFF000000.toInt(); 'W' -> 0xFFFFFFFF.toInt(); else -> 0 }
                if (color != 0) graphics.fill(col, row, col + 1, row + 1, color)
            }
        }
        graphics.pose().popMatrix()
    }

    private companion object {
        val POINTER = listOf(
            "X", "XX", "XWX", "XWWX", "XWWWX", "XWWWWX", "XWWWWWX", "XWWWWWWX", "XWWWWWWWX", "XWWWWWWWWX",
            "XWWWWWXXXXX", "XWWXWWX", "XWX XWWX", "XX  XWWX", "X    XWWX", "     XWWX", "      XX",
        )

        /** The centre of the vanilla scale-0 map containing [v]. */
        fun gridCentre(v: Double): Int = (floor((v + 64) / 128).toInt()) * 128
    }
}

private typealias Server = net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext

private fun MinecraftServer.player(): ServerPlayer = playerList.players.single()

private fun Server.run(action: (MinecraftServer) -> Unit) = runOnServer<RuntimeException> { action(it) }

private fun <T> Server.compute(action: (MinecraftServer) -> T): T = computeOnServer<T, RuntimeException> { action(it) }
