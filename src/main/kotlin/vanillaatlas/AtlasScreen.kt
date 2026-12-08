package vanillaatlas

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
 * The atlas screen. «Ver los mapas»: the atlas's maps of one scale and dimension, row by row
 * from north to south and west to east, to take them out. Client only.
 * See docs/requisitos/gestion-de-mapas.md.
 */
class AtlasScreen(menu: AtlasMenu, inventory: Inventory, title: Component) :
    AbstractContainerScreen<AtlasMenu>(menu, inventory, title, WIDTH, HEIGHT) {

    private var scrollRow = 0
    private lateinit var dimension: ResourceKey<Level>
    private lateinit var dimensionButton: Button
    private val scaleButtons = ArrayList<Button>()
    private val mapStates = HashMap<MapId, MapRenderState>()

    init {
        titleLabelY = 6
        inventoryLabelY = AtlasMenu.INVENTORY_Y - 11
    }

    override fun init() {
        super.init()
        dimension = minecraft.level!!.dimension()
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

    private fun maxScrollRow(count: Int) = maxOf(0, (count + COLUMNS - 1) / COLUMNS - ROWS)

    /** The map under the mouse, if any. */
    private fun mapAt(mouseX: Double, mouseY: Double): MapInfo? {
        val x = mouseX - (leftPos + GRID_X)
        val y = mouseY - (topPos + GRID_Y)
        if (x < 0 || y < 0 || x >= COLUMNS * CELL || y >= ROWS * CELL) return null
        val index = (scrollRow + (y / CELL).toInt()) * COLUMNS + (x / CELL).toInt()
        return shownMaps().getOrNull(index)
    }

    // Input

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        mapAt(event.x(), event.y())?.let { map ->
            clickButton(AtlasMenu.takeMapButton(map.id, toInventory = event.hasShiftDown()))
            return true
        }
        return super.mouseClicked(event, doubleClick)
    }

    override fun mouseScrolled(x: Double, y: Double, scrollX: Double, scrollY: Double): Boolean {
        if (mapAtArea(x, y)) {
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
        panel(graphics, leftPos, topPos, WIDTH, HEIGHT)
        for (slot in menu.slots) {
            if (slot.isActive) sprite(graphics, SLOT_SPRITE, leftPos + slot.x - 1, topPos + slot.y - 1, 18, 18)
        }
        // The empty maps slot shows a faded map while empty, as vanilla slots show their icons.
        if (menu.slots[AtlasMenu.EMPTY_MAPS_SLOT].item.isEmpty) {
            val x = leftPos + AtlasMenu.EMPTY_MAPS_X
            val y = topPos + AtlasMenu.EMPTY_MAPS_Y
            graphics.item(EMPTY_MAP_ICON, x, y)
            graphics.fill(x, y, x + 16, y + 16, FADE)
        }
        extractGrid(graphics, mouseX, mouseY)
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
            extractMap(graphics, map.id, x + 2, y + 2, CELL - 4)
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

    private fun extractMap(graphics: GuiGraphicsExtractor, id: MapId, x: Int, y: Int, size: Int) {
        val data = minecraft.level!!.getMapData(id)
        if (data == null) {
            graphics.fill(x, y, x + size, y + size, UNKNOWN_MAP)
            return
        }
        val state = mapStates.getOrPut(id) { MapRenderState() }
        minecraft.mapRenderer.extractRenderState(id, data, state)
        graphics.pose().pushMatrix()
        graphics.pose().translate(x.toFloat(), y.toFloat())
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
        graphics.text(font, title, titleLabelX, titleLabelY, LABEL, false)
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
        const val SCALE_BUTTON_WIDTH = 26

        private const val LABEL = 0xFF404040.toInt()
        private const val BLACK = 0xFF000000.toInt()
        private const val WHITE = 0xFFFFFFFF.toInt()
        private const val GRAY = 0xFFA0A0A0.toInt()
        private const val PANEL = 0xFFC6C6C6.toInt()
        private const val SHADOW = 0xFF555555.toInt()
        private const val SLOT_BACKGROUND = 0xFF8B8B8B.toInt()
        private const val HOVER = 0x80FFFFFF.toInt()
        private const val UNKNOWN_MAP = 0xFFD8CFA8.toInt()
        private const val FADE = 0xA08B8B8B.toInt()
        private val EMPTY_MAP_ICON = net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.MAP)
        private const val PARCHMENT = 0xFFE6D9B0.toInt()
        private const val PARCHMENT_EDGE = 0xFF9C8A5C.toInt()

        private val SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot")
        private val SCROLLER = Identifier.withDefaultNamespace("widget/scroller")
        private val SCROLLER_BACKGROUND = Identifier.withDefaultNamespace("widget/scroller_background")
    }
}
