package vanillaatlas

import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.input.MouseButtonEvent
//? if >=26.4 {
/*import net.minecraft.client.gui.GuiPipeline
*///?} else {
import net.minecraft.client.renderer.RenderPipelines
//?}
import net.minecraft.client.renderer.state.MapRenderState
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.level.Level
import net.minecraft.world.level.saveddata.maps.MapId

/**
 * The atlas screen, in two modes. «Ver los mapas»: the atlas's maps of one scale and dimension,
 * row by row from north to south and west to east, to take them out. «Ver el mapa»: the same
 * maps where they are in the world, dragged around, with maps of other scales filling the gaps
 * half transparent; a right click there picks a place to travel to with an ender pearl
 * (docs/requisitos/teletransporte.md). Client only.
 * See docs/requisitos/gestion-de-mapas.md.
 */
class AtlasScreen(menu: AtlasMenu, inventory: Inventory, title: Component) :
    AbstractContainerScreen<AtlasMenu>(menu, inventory, title, WIDTH, HEIGHT) {

    private var scrollRow = 0
    private lateinit var dimension: ResourceKey<Level>
    private lateinit var dimensionButton: Button
    private val scaleButtons = ArrayList<Button>()
    private lateinit var modeButton: Button
    private lateinit var teleportButton: Button
    private var teleportShown = false

    /** The place picked to travel to, waiting for confirmation, and its block. */
    private var pendingTarget: AtlasTeleport.Target? = null
    private var pendingBlock = 0 to 0
    private val mapStates = HashMap<MapId, MapRenderState>()

    // «Ver el mapa»: the block at the centre of the view, and whether it is being dragged.
    private var viewX = 0.0
    private var viewZ = 0.0
    private var dragging = false
    /** How big a map of the chosen scale is drawn: the zoom, changed with the mouse wheel. */
    private var mosaicMapSize = DEFAULT_MOSAIC_MAP_SIZE

    private val mosaic get() = menu.contents.lastMode == AtlasContents.MODE_MOSAIC

    init {
        titleLabelY = 6
        inventoryLabelY = AtlasMenu.INVENTORY_Y - 11
    }

    override fun init() {
        super.init()
        dimension = minecraft.level!!.dimension()
        centreView()
        modeButton = addRenderableWidget(
            Button.builder(modeName()) { toggleMode() }
                .bounds(leftPos + WIDTH - 8 - 70 - 2 - MODE_BUTTON_WIDTH, topPos + 3, MODE_BUTTON_WIDTH, 13)
                .tooltip(Tooltip.create(Component.translatable("gui.vanilla_atlas.mode.tooltip")))
                .build(),
        )
        dimensionButton = addRenderableWidget(
            Button.builder(dimensionName(dimension)) { cycleDimension() }
                .bounds(leftPos + WIDTH - 8 - 70, topPos + 3, 70, 13)
                .build(),
        )
        scaleButtons.clear()
        for (scale in AtlasMenu.SCALE_BUTTONS) {
            scaleButtons += addRenderableWidget(
                Button.builder(Component.literal("1:${1 shl scale}")) { selectScale(scale) }
                    .bounds(leftPos + GRID_X + scale * SCALE_BUTTON_WIDTH, topPos + SCALE_BUTTONS_Y, SCALE_BUTTON_WIDTH, 14)
                    .tooltip(Tooltip.create(Component.translatable("gui.vanilla_atlas.scale", 1 shl scale)))
                    .build(),
            )
        }
        updateScaleButtons()
        teleportButton = addRenderableWidget(
            Button.builder(Component.translatable("gui.vanilla_atlas.teleport")) { confirmTeleport() }
                .bounds(leftPos + GRID_X + MOSAIC_WIDTH - 2 - TELEPORT_BUTTON_WIDTH, topPos + GRID_Y + ROWS * CELL - 16, TELEPORT_BUTTON_WIDTH, 14)
                .build(),
        )
        updateTeleportButton()
    }

    private fun updateTeleportButton() {
        teleportShown = mosaic && pendingTarget != null
        //? if >=26.4 {
        /*teleportButton.setVisible(teleportShown)
        *///?} else {
        teleportButton.visible = teleportShown
        //?}
        teleportButton.active = menu.contents.enderPearls > 0
        val tooltip = if (teleportButton.active) "gui.vanilla_atlas.teleport.tooltip" else "gui.vanilla_atlas.teleport.no_pearls"
        teleportButton.setTooltip(Tooltip.create(Component.translatable(tooltip)))
    }

    /** Travel needs the server's leave, and a place in the dimension the player is in. */
    private fun canPickTeleport() = menu.canTeleport && dimension == minecraft.player!!.level().dimension()

    /**
     * The discovered map pixel at a block, on the maps shown: those of the chosen scale first,
     * as they are drawn on top, then the finer ones.
     */
    private fun teleportTargetAt(blockX: Int, blockZ: Int): AtlasTeleport.Target? {
        val scale = menu.contents.defaultScale
        val maps = menu.contents.mapInfos
            .filter { it.dimension == dimension && it.id.id <= AtlasTeleport.Target.MAX_MAP_ID }
            .sortedWith(compareBy<MapInfo> { it.scale != scale }.thenBy { it.scale })
        for (map in maps) {
            val size = 1 shl map.scale
            val pixelX = Math.floorDiv(blockX - (map.centerX - 64 * size), size)
            val pixelZ = Math.floorDiv(blockZ - (map.centerZ - 64 * size), size)
            if (pixelX !in 0 until 128 || pixelZ !in 0 until 128) continue
            val data = minecraft.level!!.getMapData(map.id) ?: continue
            if (data.colors[pixelX + pixelZ * 128].toInt() == 0) continue // not discovered
            return AtlasTeleport.Target(map.id, pixelX, pixelZ)
        }
        return null
    }

    private fun pickTeleport(mouseX: Double, mouseY: Double) {
        val blockX = Math.floor(viewX + (mouseX - (leftPos + GRID_X + MOSAIC_WIDTH / 2.0)) / pixelsPerBlock()).toInt()
        val blockZ = Math.floor(viewZ + (mouseY - (topPos + GRID_Y + ROWS * CELL / 2.0)) / pixelsPerBlock()).toInt()
        val target = teleportTargetAt(blockX, blockZ)
        pendingTarget = target
        if (target != null) {
            val map = menu.contents.mapInfos.first { it.id == target.mapId }
            pendingBlock = AtlasTeleport.blockOf(map.centerX, map.centerZ, map.scale, target.pixelX, target.pixelZ)
        }
    }

    private fun confirmTeleport() {
        val target = pendingTarget ?: return
        pendingTarget = null
        clickButton(target.toButton())
    }

    /** The place picked to travel to, if any; for tests. */
    val teleportTarget: Pair<Int, Int>? get() = pendingBlock.takeIf { pendingTarget != null }

    /** Where a block is drawn in «ver el mapa», in GUI coordinates; for tests. */
    fun mosaicPos(blockX: Double, blockZ: Double): Pair<Int, Int> =
        (leftPos + GRID_X + MOSAIC_WIDTH / 2.0 + (blockX - viewX) * pixelsPerBlock()).toInt() to
            (topPos + GRID_Y + ROWS * CELL / 2.0 + (blockZ - viewZ) * pixelsPerBlock()).toInt()

    /** The travel button; for tests. */
    val teleportButtonCentre: Pair<Int, Int> get() = teleportButton.x + teleportButton.width / 2 to teleportButton.y + teleportButton.height / 2

    private fun modeName(): Component =
        Component.translatable(if (mosaic) "gui.vanilla_atlas.mode.mosaic" else "gui.vanilla_atlas.mode.list")

    private fun toggleMode() {
        clickButton(if (mosaic) AtlasMenu.MODE_LIST_BUTTON else AtlasMenu.MODE_MOSAIC_BUTTON)
        modeButton.message = modeName()
        pendingTarget = null
    }

    /** «Ver el mapa» starts where the player is, or on the maps of another dimension. */
    private fun centreView() {
        val player = minecraft.player!!
        if (dimension == player.level().dimension()) {
            viewX = player.x
            viewZ = player.z
        } else {
            val maps = menu.contents.mapInfos.filter { it.dimension == dimension }
            viewX = maps.map { it.centerX }.average().takeIf { !it.isNaN() } ?: 0.0
            viewZ = maps.map { it.centerZ }.average().takeIf { !it.isNaN() } ?: 0.0
        }
    }

    private fun selectScale(scale: Int) {
        clickButton(AtlasMenu.SCALE_BUTTONS.first + scale)
        scrollRow = 0
        updateScaleButtons()
    }

    /** The scale shown is the one that cannot be pressed, as in vanilla option rows. */
    private fun updateScaleButtons() {
        scaleButtons.forEachIndexed { scale, button -> button.active = scale != menu.contents.defaultScale }
    }

    // What is shown

    /** The maps of the tab's scale and the chosen dimension, north to south, west to east. */
    private fun shownMaps(): List<MapInfo> = menu.contents.mapInfos
        .filter { it.scale == menu.contents.defaultScale && it.dimension == dimension }
        .sortedWith(compareBy<MapInfo> { it.centerZ }.thenBy { it.centerX })

    private fun dimensions(): List<ResourceKey<Level>> =
        (listOf(minecraft.level!!.dimension()) + menu.contents.mapInfos.map { it.dimension }).distinct()

    private fun cycleDimension() {
        val all = dimensions()
        dimension = all[(all.indexOf(dimension) + 1) % all.size]
        dimensionButton.message = dimensionName(dimension)
        scrollRow = 0
        pendingTarget = null
        centreView()
    }

    private fun dimensionName(key: ResourceKey<Level>): Component {
        val id = key.identifier()
        return Component.translatableWithFallback(
            "dimension.${id.namespace}.${id.path}",
            id.path.split('_').joinToString(" ") { it.replaceFirstChar(Char::uppercase) },
        )
    }

    /** The centre of the [index]th visible map cell, in GUI coordinates; for tests. */
    fun mapCellCenter(index: Int): Pair<Int, Int> =
        leftPos + GRID_X + index % COLUMNS * CELL + CELL / 2 to topPos + GRID_Y + index / COLUMNS * CELL + CELL / 2

    /** A point of the screen's layout (as in [AtlasMenu] and the companion), in GUI coordinates; for tests. */
    fun screenPos(x: Int, y: Int): Pair<Int, Int> = leftPos + x to topPos + y

    /** The block at the centre of «ver el mapa»; for tests. */
    val viewCentre: Pair<Double, Double> get() = viewX to viewZ

    /** The size of a map in «ver el mapa», in GUI pixels; for tests. */
    val zoom: Int get() = mosaicMapSize

    private fun maxScrollRow(count: Int) = maxOf(0, (count + COLUMNS - 1) / COLUMNS - ROWS)

    /** The map under the mouse in «ver los mapas», if any. */
    private fun mapAt(mouseX: Double, mouseY: Double): MapInfo? {
        if (mosaic) return null
        val x = mouseX - (leftPos + GRID_X)
        val y = mouseY - (topPos + GRID_Y)
        if (x < 0 || y < 0 || x >= COLUMNS * CELL || y >= ROWS * CELL) return null
        val index = (scrollRow + (y / CELL).toInt()) * COLUMNS + (x / CELL).toInt()
        return shownMaps().getOrNull(index)
    }

    // Input

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        // Left or right takes a map, as either picks up a map from a slot; only left drags.
        val left = event.button() == InputConstants.MOUSE_BUTTON_LEFT
        val takes = left || event.button() == InputConstants.MOUSE_BUTTON_RIGHT
        if (takes) mapAt(event.x(), event.y())?.let { map ->
            clickButton(AtlasMenu.takeMapButton(map.id, toInventory = event.hasShiftDown()))
            return true
        }
        // The travel button lies over the map: let it take its click.
        if (teleportShown && teleportButton.isMouseOver(event.x(), event.y())) return super.mouseClicked(event, doubleClick)
        if (!left && event.button() == InputConstants.MOUSE_BUTTON_RIGHT && mosaic && mapAtArea(event.x(), event.y())) {
            if (canPickTeleport()) pickTeleport(event.x(), event.y())
            return true
        }
        if (left && mosaic && mapAtArea(event.x(), event.y())) {
            dragging = true
            return true
        }
        return super.mouseClicked(event, doubleClick)
    }

    override fun mouseDragged(event: MouseButtonEvent, dx: Double, dy: Double): Boolean {
        if (dragging) {
            val blocksPerPixel = 1.0 / pixelsPerBlock()
            viewX -= dx * blocksPerPixel
            viewZ -= dy * blocksPerPixel
            return true
        }
        return super.mouseDragged(event, dx, dy)
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        if (dragging) {
            dragging = false
            return true
        }
        return super.mouseReleased(event)
    }

    override fun mouseScrolled(x: Double, y: Double, scrollX: Double, scrollY: Double): Boolean {
        if (mosaic && mapAtArea(x, y) && scrollY != 0.0) {
            zoomAt(x, y, zoomIn = scrollY > 0)
            return true
        }
        if (!mosaic && mapAtArea(x, y)) {
            scrollRow = (scrollRow - scrollY.toInt()).coerceIn(0, maxScrollRow(shownMaps().size))
            return true
        }
        return super.mouseScrolled(x, y, scrollX, scrollY)
    }

    private fun mapAtArea(x: Double, y: Double) =
        x >= leftPos + GRID_X && x < leftPos + SCROLLBAR_X + 12 && y >= topPos + GRID_Y && y < topPos + GRID_Y + ROWS * CELL

    /** Like vanilla screens with buttons: applied here at once, and on the server. */
    private fun clickButton(id: Int) {
        menu.clickMenuButton(minecraft.player!!, id)
        minecraft.gameMode!!.handleInventoryButtonClick(menu.containerId, id)
    }

    // Drawing

    //? if >=26.4 {
    /*override fun extractBackground(graphics: GuiGraphicsExtractor) {
        super.extractBackground(graphics)
        extractAtlas(graphics, graphics.mouseX(), graphics.mouseY())
    }

    override fun extractLabels(graphics: GuiGraphicsExtractor) = extractAtlasLabels(graphics)
    *///?} else {
    override fun extractBackground(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, a: Float) {
        super.extractBackground(graphics, mouseX, mouseY, a)
        extractAtlas(graphics, mouseX, mouseY)
    }

    override fun extractLabels(graphics: GuiGraphicsExtractor, xm: Int, ym: Int) = extractAtlasLabels(graphics)
    //?}

    private fun sprite(graphics: GuiGraphicsExtractor, sprite: Identifier, x: Int, y: Int, width: Int, height: Int) {
        //? if >=26.4 {
        /*graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, width, height)
        *///?} else {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height)
        //?}
    }

    private fun extractAtlas(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int) {
        updateScaleButtons() // the scale can also change on the server
        modeButton.message = modeName()
        updateTeleportButton()
        panel(graphics, leftPos, topPos, WIDTH, HEIGHT)
        for (slot in menu.slots) {
            if (slot.isActive) sprite(graphics, SLOT_SPRITE, leftPos + slot.x - 1, topPos + slot.y - 1, 18, 18)
        }
        // The empty maps slot shows a faded map while empty, as vanilla slots show their icons.
        // So does the ender pearls slot, with a faded pearl.
        for ((slot, icon) in listOf(AtlasMenu.EMPTY_MAPS_SLOT to EMPTY_MAP_ICON, AtlasMenu.ENDER_PEARLS_SLOT to ENDER_PEARL_ICON)) {
            val shown = menu.slots[slot]
            if (!shown.item.isEmpty) continue
            val x = leftPos + shown.x
            val y = topPos + shown.y
            graphics.item(icon, x, y)
            graphics.fill(x, y, x + 16, y + 16, FADE)
        }
        if (mosaic) extractMosaic(graphics) else extractGrid(graphics, mouseX, mouseY)
    }

    /** A map of the chosen scale is drawn [mosaicMapSize] big in «ver el mapa». */
    private fun pixelsPerBlock(): Double = mosaicMapSize.toDouble() / (128 shl menu.contents.defaultScale)

    /** Doubles or halves the zoom, keeping the block under the mouse where it is. */
    private fun zoomAt(mouseX: Double, mouseY: Double, zoomIn: Boolean) {
        val size = (if (zoomIn) mosaicMapSize * 2 else mosaicMapSize / 2).coerceIn(MIN_MOSAIC_MAP_SIZE, MAX_MOSAIC_MAP_SIZE)
        if (size == mosaicMapSize) return
        val fromCentreX = mouseX - (leftPos + GRID_X + MOSAIC_WIDTH / 2.0)
        val fromCentreY = mouseY - (topPos + GRID_Y + ROWS * CELL / 2.0)
        val blockX = viewX + fromCentreX / pixelsPerBlock()
        val blockZ = viewZ + fromCentreY / pixelsPerBlock()
        mosaicMapSize = size
        viewX = blockX - fromCentreX / pixelsPerBlock()
        viewZ = blockZ - fromCentreY / pixelsPerBlock()
    }

    private fun extractMosaic(graphics: GuiGraphicsExtractor) {
        val x0 = leftPos + GRID_X
        val y0 = topPos + GRID_Y
        val width = MOSAIC_WIDTH
        val height = ROWS * CELL
        inset(graphics, x0, y0, width, height)

        val scale = menu.contents.defaultScale
        val maps = menu.contents.mapInfos.filter { it.dimension == dimension }
        val ppb = pixelsPerBlock()
        val originX = x0 + width / 2.0 - viewX * ppb
        val originZ = y0 + height / 2.0 - viewZ * ppb
        fun bounds(map: MapInfo): Pair<Float, Float> {
            val half = (64 shl map.scale)
            return (originX + (map.centerX - half) * ppb).toFloat() to (originZ + (map.centerZ - half) * ppb).toFloat()
        }
        fun size(map: MapInfo) = ((128 shl map.scale) * ppb).toFloat()

        graphics.enableScissor(x0, y0, x0 + width, y0 + height)
        // Other scales underneath, bigger first, faded: they show the areas you have but not at
        // this scale. Then the maps of this scale, each on parchment, covering them.
        for (map in maps.filter { it.scale != scale }.sortedByDescending { it.scale }) {
            val (x, y) = bounds(map)
            val size = size(map)
            extractMap(graphics, map.id, x, y, size)
            graphics.fill(x.toInt(), y.toInt(), (x + size).toInt(), (y + size).toInt(), OTHER_SCALE_FADE)
        }
        for (map in maps.filter { it.scale == scale }) {
            val (x, y) = bounds(map)
            val size = size(map)
            graphics.fill(x.toInt(), y.toInt(), (x + size).toInt(), (y + size).toInt(), PARCHMENT)
            extractMap(graphics, map.id, x, y, size)
        }
        if (maps.isEmpty()) {
            graphics.centeredText(font, Component.translatable("gui.vanilla_atlas.no_maps_here"), x0 + width / 2, y0 + height / 2 - 4, GRAY)
        }
        if (pendingTarget != null) {
            // A cross on the place, and its coordinates beside the travel button.
            val (bx, bz) = pendingBlock
            val mx = (originX + (bx + 0.5) * ppb).toInt()
            val mz = (originZ + (bz + 0.5) * ppb).toInt()
            graphics.fill(mx - 3, mz - 1, mx + 4, mz + 2, BLACK)
            graphics.fill(mx - 1, mz - 3, mx + 2, mz + 4, BLACK)
            graphics.fill(mx - 2, mz, mx + 3, mz + 1, MARKER)
            graphics.fill(mx, mz - 2, mx + 1, mz + 3, MARKER)
            graphics.fill(x0, y0 + height - 18, x0 + width, y0 + height, STRIP)
            graphics.text(font, Component.translatable("gui.vanilla_atlas.teleport.target", bx, bz), x0 + 4, y0 + height - 13, WHITE, true)
        }
        graphics.disableScissor()
    }

    private fun extractGrid(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int) {
        val x0 = leftPos + GRID_X
        val y0 = topPos + GRID_Y
        inset(graphics, x0, y0, COLUMNS * CELL, ROWS * CELL)

        val maps = shownMaps()
        scrollRow = scrollRow.coerceIn(0, maxScrollRow(maps.size))
        val hovered = mapAt(mouseX.toDouble(), mouseY.toDouble())
        for (row in 0 until ROWS) for (col in 0 until COLUMNS) {
            val map = maps.getOrNull((scrollRow + row) * COLUMNS + col) ?: continue
            val x = x0 + col * CELL
            val y = y0 + row * CELL
            graphics.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, PARCHMENT_EDGE)
            graphics.fill(x + 2, y + 2, x + CELL - 2, y + CELL - 2, PARCHMENT)
            extractMap(graphics, map.id, x + 2f, y + 2f, CELL - 4f)
            if (map == hovered) graphics.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, HOVER)
        }
        if (maps.isEmpty()) {
            graphics.centeredText(font, Component.translatable("gui.vanilla_atlas.no_maps"), x0 + COLUMNS * CELL / 2, y0 + ROWS * CELL / 2 - 4, GRAY)
        }

        // Scrollbar
        val barX = leftPos + SCROLLBAR_X
        sprite(graphics, SCROLLER_BACKGROUND, barX, y0, 12, ROWS * CELL)
        val maxRow = maxScrollRow(maps.size)
        val knobY = if (maxRow == 0) y0 else y0 + (ROWS * CELL - 15) * scrollRow / maxRow
        sprite(graphics, SCROLLER, barX, knobY, 12, 15)

        hovered?.let { extractMapTooltip(graphics, it, mouseX, mouseY) }
    }

    private fun extractMap(graphics: GuiGraphicsExtractor, id: MapId, x: Float, y: Float, size: Float) {
        val data = minecraft.level!!.getMapData(id)
        if (data == null) {
            graphics.fill(x.toInt(), y.toInt(), (x + size).toInt(), (y + size).toInt(), UNKNOWN_MAP)
            return
        }
        val state = mapStates.getOrPut(id) { MapRenderState() }
        minecraft.mapRenderer.extractRenderState(id, data, state)
        graphics.pose().pushMatrix()
        graphics.pose().translate(x, y)
        graphics.pose().scale(size / 128f, size / 128f)
        graphics.map(state)
        graphics.pose().popMatrix()
    }

    private fun extractMapTooltip(graphics: GuiGraphicsExtractor, map: MapInfo, mouseX: Int, mouseY: Int) {
        val stack = menu.contents.maps.firstOrNull { it.get(net.minecraft.core.component.DataComponents.MAP_ID) == map.id }?.create() ?: return
        val lines = listOf(
            stack.hoverName,
            Component.translatable("gui.vanilla_atlas.map_center", map.centerX, map.centerZ).withStyle(net.minecraft.ChatFormatting.GRAY),
            Component.translatable("gui.vanilla_atlas.take_map").withStyle(net.minecraft.ChatFormatting.DARK_GRAY),
        )
        graphics.setTooltipForNextFrame(lines.map { it.visualOrderText }, mouseX, mouseY)
    }

    private fun extractAtlasLabels(graphics: GuiGraphicsExtractor) {
        // Room for the title before the buttons; a long name is cut.
        val room = WIDTH - 8 - 70 - 2 - MODE_BUTTON_WIDTH - 2 - titleLabelX
        graphics.text(font, font.plainSubstrByWidth(title.string, room), titleLabelX, titleLabelY, LABEL, false)
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, LABEL, false)
    }

    /** A vanilla-looking raised panel. */
    private fun panel(graphics: GuiGraphicsExtractor, x: Int, y: Int, w: Int, h: Int) {
        graphics.fill(x + 1, y, x + w - 1, y + h, BLACK)
        graphics.fill(x, y + 1, x + w, y + h - 1, BLACK)
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, PANEL)
        graphics.fill(x + 1, y + 1, x + w - 3, y + 3, WHITE)
        graphics.fill(x + 1, y + 1, x + 3, y + h - 3, WHITE)
        graphics.fill(x + 3, y + h - 3, x + w - 1, y + h - 1, SHADOW)
        graphics.fill(x + w - 3, y + 3, x + w - 1, y + h - 1, SHADOW)
        graphics.fill(x + 3, y + 3, x + w - 3, y + h - 3, PANEL)
    }

    /** A sunken area, like a slot. */
    private fun inset(graphics: GuiGraphicsExtractor, x: Int, y: Int, w: Int, h: Int) {
        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, SHADOW)
        graphics.fill(x, y, x + w + 1, y + h + 1, WHITE)
        graphics.fill(x, y, x + w, y + h, SLOT_BACKGROUND)
    }

    companion object {
        const val WIDTH = 176
        const val HEIGHT = AtlasMenu.HOTBAR_Y + 24

        const val COLUMNS = 5
        const val ROWS = 3
        const val CELL = 28
        const val GRID_X = 8
        const val GRID_Y = 39
        const val SCROLLBAR_X = GRID_X + COLUMNS * CELL + 4
        const val SCALE_BUTTONS_Y = 20
        const val SCALE_BUTTON_WIDTH = 24
        const val TELEPORT_BUTTON_WIDTH = 50
        const val MODE_BUTTON_WIDTH = 46
        const val MOSAIC_WIDTH = SCROLLBAR_X + 12 - GRID_X
        const val DEFAULT_MOSAIC_MAP_SIZE = 64
        const val MIN_MOSAIC_MAP_SIZE = 16
        const val MAX_MOSAIC_MAP_SIZE = 256

        private const val LABEL = 0xFF404040.toInt()
        private const val BLACK = 0xFF000000.toInt()
        private const val WHITE = 0xFFFFFFFF.toInt()
        private const val GRAY = 0xFFA0A0A0.toInt()
        private const val PANEL = 0xFFC6C6C6.toInt()
        private const val SHADOW = 0xFF555555.toInt()
        private const val SLOT_BACKGROUND = 0xFF8B8B8B.toInt()
        private const val HOVER = 0x80FFFFFF.toInt()
        private const val UNKNOWN_MAP = 0xFFD8CFA8.toInt()
        private const val OTHER_SCALE_FADE = 0x80C6C6C6.toInt()
        private const val FADE = 0xA08B8B8B.toInt()
        private val EMPTY_MAP_ICON = net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.MAP)
        private val ENDER_PEARL_ICON = net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ENDER_PEARL)
        private const val MARKER = 0xFFE03030.toInt()
        private const val STRIP = 0xA0000000.toInt()
        private const val PARCHMENT = 0xFFE6D9B0.toInt()
        private const val PARCHMENT_EDGE = 0xFF9C8A5C.toInt()

        private val SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot")
        private val SCROLLER = Identifier.withDefaultNamespace("widget/scroller")
        private val SCROLLER_BACKGROUND = Identifier.withDefaultNamespace("widget/scroller_background")
    }
}
