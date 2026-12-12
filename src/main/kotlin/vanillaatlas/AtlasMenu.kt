package vanillaatlas

import net.minecraft.core.component.DataComponents
import net.minecraft.world.Container
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.DataSlot
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.saveddata.maps.MapId

/**
 * The atlas screen's menu: the held atlas, slots for its empty maps and its ender pearls, and
 * the player's inventory.
 * Filled maps are not slots (there is no limit to them): the screen lists them itself and asks
 * for changes with [clickMenuButton]. See docs/requisitos/gestion-de-mapas.md.
 */
class AtlasMenu(containerId: Int, private val inventory: Inventory, val hand: InteractionHand) :
    AbstractContainerMenu(ModContent.ATLAS_MENU, containerId) {

    /** Client side: the server opened it for the atlas in [handHoldingAtlas]. */
    constructor(containerId: Int, inventory: Inventory) : this(containerId, inventory, handHoldingAtlas(inventory.player))

    private val player: Player = inventory.player

    val atlas: ItemStack get() = player.getItemInHand(hand)
    val contents: AtlasContents get() = AtlasItem.contentsOf(atlas)

    /** Whether the server lets players travel (its game rule): the client cannot see game rules. */
    private val teleportAllowed = DataSlot.standalone()
    val canTeleport: Boolean get() = teleportAllowed.get() == 1

    init {
        addSlot(CountSlot(CountContainer(Items.MAP, AtlasContents.MAX_EMPTY_MAPS, { emptyMaps }) { copy(emptyMaps = it) }, EMPTY_MAPS_X, EMPTY_MAPS_Y))
        for (row in 0 until 3) for (col in 0 until 9) {
            addSlot(AtlasSlot(inventory, 9 + row * 9 + col, INVENTORY_X + col * 18, INVENTORY_Y + row * 18, SlotSection.INVENTORY))
        }
        for (col in 0 until 9) {
            val x = INVENTORY_X + col * 18
            val holdsAtlas = hand == InteractionHand.MAIN_HAND && col == inventory.selectedSlot
            addSlot(
                if (holdsAtlas) LockedSlot(inventory, col, x, HOTBAR_Y, SlotSection.HOTBAR)
                else AtlasSlot(inventory, col, x, HOTBAR_Y, SlotSection.HOTBAR),
            )
        }
        // The off-hand is not shown, but its slot keeps the atlas there in sync while the screen is open.
        addSlot(LockedSlot(inventory, Inventory.SLOT_OFFHAND, -1000, -1000, SlotSection.EQUIPMENT, visible = false))
        addSlot(CountSlot(CountContainer(Items.ENDER_PEARL, AtlasContents.MAX_ENDER_PEARLS, { enderPearls }) { copy(enderPearls = it) }, ENDER_PEARLS_X, ENDER_PEARLS_Y))

        if (player is ServerPlayer) teleportAllowed.set(if (AtlasTeleport.isAllowed(player.level())) 1 else 0)
        addDataSlot(teleportAllowed)
    }

    override fun stillValid(player: Player): Boolean = atlas.`is`(ModContent.ATLAS) && atlas.count == 1

    override fun clickMenuButton(player: Player, buttonId: Int): Boolean {
        when {
            buttonId < 0 -> {
                // Only the server travels; the client learns the result from the synced atlas.
                if (player !is ServerPlayer) return true
                val target = AtlasTeleport.Target.fromButton(buttonId) ?: return false
                return AtlasTeleport.travel(player, this, target)
            }
            buttonId in SCALE_BUTTONS -> setContents(contents.copy(defaultScale = buttonId - SCALE_BUTTONS.first))
            buttonId == MODE_LIST_BUTTON -> setContents(contents.copy(lastMode = AtlasContents.MODE_LIST))
            buttonId == MODE_MOSAIC_BUTTON -> setContents(contents.copy(lastMode = AtlasContents.MODE_MOSAIC))
            buttonId >= TAKE_MAP_BUTTONS -> {
                val mapId = MapId((buttonId - TAKE_MAP_BUTTONS) / 2)
                val toInventory = (buttonId - TAKE_MAP_BUTTONS) % 2 == 1
                return takeMap(mapId, toInventory)
            }
            else -> return false
        }
        return true
    }

    /** Takes a map out: onto the cursor, or into the inventory (shift-click). */
    private fun takeMap(mapId: MapId, toInventory: Boolean): Boolean {
        if (!toInventory && !carried.isEmpty) return false
        val (map, rest) = contents.take(mapId) ?: return false
        if (toInventory) {
            if (!player.inventory.add(map)) return false // Full: it stays in the atlas.
        } else {
            setCarried(map)
        }
        setContents(rest)
        if (atlas.get(DataComponents.MAP_ID) == mapId) atlas.remove(DataComponents.MAP_ID)
        return true
    }

    override fun quickMoveStack(player: Player, slotIndex: Int): ItemStack {
        val slot = slots[slotIndex]
        val stack = slot.item
        if (stack.isEmpty) return ItemStack.EMPTY
        val original = stack.copy()
        when {
            slotIndex == EMPTY_MAPS_SLOT || slotIndex == ENDER_PEARLS_SLOT ->
                if (!moveItemStackTo(stack, 1, 37, true)) return ItemStack.EMPTY
            stack.`is`(Items.MAP) -> if (!moveItemStackTo(stack, EMPTY_MAPS_SLOT, EMPTY_MAPS_SLOT + 1, false)) return ItemStack.EMPTY
            stack.`is`(Items.ENDER_PEARL) -> if (!moveItemStackTo(stack, ENDER_PEARLS_SLOT, ENDER_PEARLS_SLOT + 1, false)) return ItemStack.EMPTY
            stack.`is`(Items.FILLED_MAP) -> {
                if (contents.acceptedCount(stack) == 0) return ItemStack.EMPTY
                setContents(contents.with(stack, 1))
                stack.shrink(1)
            }
            else -> return ItemStack.EMPTY
        }
        if (stack.isEmpty) slot.setByPlayer(ItemStack.EMPTY) else slot.setChanged()
        return original
    }

    private fun setContents(contents: AtlasContents) {
        atlas.set(ModContent.ATLAS_CONTENTS, contents)
    }

    /** A count kept in the atlas ([read], [write]) as one stack of [item]: its empty maps or its ender pearls. */
    private inner class CountContainer(
        val item: net.minecraft.world.item.Item,
        private val max: Int,
        private val read: AtlasContents.() -> Int,
        private val write: AtlasContents.(Int) -> AtlasContents,
    ) : Container {
        private var stack = ItemStack.EMPTY
        private var synced = -1

        /** Follows the atlas when it changes on its own (it spends empty maps and pearls). */
        private fun refresh(): ItemStack {
            val count = contents.read()
            if (count != synced) {
                stack = if (count > 0) ItemStack(item, count) else ItemStack.EMPTY
                synced = count
            }
            return stack
        }

        private fun write() {
            val count = if (stack.`is`(item)) stack.count else 0
            synced = count
            if (count != contents.read()) setContents(contents.write(count))
        }

        override fun getContainerSize() = 1
        override fun isEmpty() = refresh().isEmpty
        override fun getItem(slot: Int): ItemStack = refresh()
        override fun removeItem(slot: Int, count: Int): ItemStack = refresh().split(count).also { write() }
        override fun removeItemNoUpdate(slot: Int): ItemStack = refresh().also { stack = ItemStack.EMPTY; write() }
        override fun setItem(slot: Int, itemStack: ItemStack) {
            stack = itemStack
            write()
        }
        override fun getMaxStackSize() = max
        override fun setChanged() = write()
        override fun stillValid(player: Player) = this@AtlasMenu.stillValid(player)
        override fun clearContent() = setItem(0, ItemStack.EMPTY)
    }

    /** Where a slot belongs; since 26.4 slots carry it, for keyboard navigation. */
    private enum class SlotSection { CONTAINER, INVENTORY, HOTBAR, EQUIPMENT }

    private open class AtlasSlot(container: Container, index: Int, x: Int, y: Int, section: SlotSection) :
        //? if >=26.4 {
        /*Slot(container, index, x, y, Slot.Section.valueOf(section.name))
        *///?} else {
        Slot(container, index, x, y)
        //?}

    private class CountSlot(private val counts: CountContainer, x: Int, y: Int) : AtlasSlot(counts, 0, x, y, SlotSection.CONTAINER) {
        override fun mayPlace(itemStack: ItemStack) = itemStack.`is`(counts.item)
        override fun getMaxStackSize() = counts.maxStackSize
    }

    /** The slot holding the atlas itself: it cannot be taken while its screen is open. */
    private class LockedSlot(inventory: Inventory, index: Int, x: Int, y: Int, section: SlotSection, private val visible: Boolean = true) :
        AtlasSlot(inventory, index, x, y, section) {
        override fun mayPickup(player: Player) = false
        override fun mayPlace(itemStack: ItemStack) = false
        override fun isActive() = visible
    }

    companion object {
        const val EMPTY_MAPS_SLOT = 0
        /** After the inventory and the hidden off-hand, so the other slots keep their indices. */
        const val ENDER_PEARLS_SLOT = 38

        // Layout, shared with the screen.
        const val EMPTY_MAPS_X = 152
        const val EMPTY_MAPS_Y = 19
        const val ENDER_PEARLS_X = EMPTY_MAPS_X - 18
        const val ENDER_PEARLS_Y = EMPTY_MAPS_Y
        const val INVENTORY_X = 8
        const val INVENTORY_Y = 137
        const val HOTBAR_Y = 195

        // Button ids sent by the screen.
        val SCALE_BUTTONS = 0..AtlasContents.MAX_SCALE
        const val MODE_LIST_BUTTON = 10
        const val MODE_MOSAIC_BUTTON = 11
        const val TAKE_MAP_BUTTONS = 1000

        fun takeMapButton(mapId: MapId, toInventory: Boolean) = TAKE_MAP_BUTTONS + mapId.id * 2 + if (toInventory) 1 else 0

        /** The atlas in the main hand wins, as it is used first. */
        fun handHoldingAtlas(player: Player): InteractionHand =
            if (player.mainHandItem.`is`(ModContent.ATLAS)) InteractionHand.MAIN_HAND else InteractionHand.OFF_HAND
    }
}
