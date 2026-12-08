package vanillaatlas

import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.SlotAccess
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ClickAction
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemUtils
import net.minecraft.world.item.MapItem
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.TooltipDisplay
import java.util.function.Consumer

/**
 * The atlas. Maps go in by clicking with them on the atlas in an inventory (or with the
 * atlas on them), like a bundle. See docs/requisitos/gestion-de-mapas.md.
 *
 * In a hand it picks one of its maps and carries that map's `minecraft:map_id`. That is what
 * vanilla (and NeoForge, for a [MapItem]) look at to draw a map in hand, send its data to the
 * client, show the player's marker and update the map while exploring: the atlas reuses all of it.
 */
class AtlasItem(properties: Properties) : MapItem(properties) {

    override fun inventoryTick(itemStack: ItemStack, level: ServerLevel, owner: Entity, slot: EquipmentSlot?) {
        if (slot?.type == EquipmentSlot.Type.HAND && itemStack.count == 1) {
            showMapFor(itemStack, level, owner)
        }
        // Vanilla map behaviour for the map shown: player marker, and drawing it while in hand.
        super.inventoryTick(itemStack, level, owner, slot)
    }

    private fun showMapFor(atlas: ItemStack, level: ServerLevel, holder: Entity) {
        val contents = contentsOf(atlas)
        val candidates = contents.maps.mapNotNull { template ->
            val id = template.get(DataComponents.MAP_ID) ?: return@mapNotNull null
            val data = level.getMapData(id) ?: return@mapNotNull null
            if (data.dimension != level.dimension()) return@mapNotNull null
            MapSelection.Candidate(id, data.centerX, data.centerZ, data.scale.toInt())
        }
        val shown = atlas.get(DataComponents.MAP_ID)
        val next = MapSelection.select(candidates, holder.x, holder.z, contents.defaultScale, shown)
        if (next == shown) return

        if (next == null) {
            atlas.remove(DataComponents.MAP_ID) // Nothing to show: the atlas looks like itself.
        } else {
            atlas.set(DataComponents.MAP_ID, next)
            if (shown != null) playPageTurnSound(level, holder)
        }
    }

    /** Carried map, clicked on the atlas in a slot. */
    override fun overrideOtherStackedOnMe(
        self: ItemStack, other: ItemStack, slot: Slot, clickAction: ClickAction, player: Player, carriedItem: SlotAccess,
    ): Boolean {
        if (self.count != 1 || clickAction != ClickAction.PRIMARY || other.isEmpty) return false
        if (!isMap(other)) return false

        val contents = contentsOf(self)
        val count = if (slot.allowModification(player)) contents.acceptedCount(other) else 0
        if (count > 0) {
            self.set(ModContent.ATLAS_CONTENTS, contents.with(other, count))
            other.shrink(count)
            playInsertSound(player)
        } else {
            playInsertFailSound(player)
        }
        player.containerMenu.slotsChanged(player.inventory)
        return true
    }

    /** Carried atlas, clicked on a map in a slot. */
    override fun overrideStackedOnOther(self: ItemStack, slot: Slot, clickAction: ClickAction, player: Player): Boolean {
        if (self.count != 1 || clickAction != ClickAction.PRIMARY) return false
        val other = slot.item
        if (!isMap(other)) return false

        val contents = contentsOf(self)
        val count = if (slot.allowModification(player)) contents.acceptedCount(other) else 0
        val taken = if (count > 0) slot.safeTake(count, count, player) else ItemStack.EMPTY
        if (!taken.isEmpty) {
            self.set(ModContent.ATLAS_CONTENTS, contents.with(taken, taken.count))
            playInsertSound(player)
        } else {
            playInsertFailSound(player)
        }
        player.containerMenu.slotsChanged(player.inventory)
        return true
    }

    /** Burnt or despawned: its maps drop instead of vanishing, like a bundle's contents. */
    @Suppress("OVERRIDE_DEPRECATION") // NeoForge deprecates it, but its replacement still calls it
    override fun onDestroyed(itemEntity: ItemEntity) {
        val contents = contentsOf(itemEntity.item)
        if (contents.isEmpty) return
        itemEntity.item.set(ModContent.ATLAS_CONTENTS, AtlasContents.EMPTY)
        ItemUtils.onContainerDestroyed(itemEntity, contents.toStacks().stream())
    }

    // Deprecated in Minecraft, but still the simplest way to add tooltip lines
    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun appendHoverText(
        itemStack: ItemStack, context: TooltipContext, display: TooltipDisplay,
        builder: Consumer<Component>, tooltipFlag: TooltipFlag,
    ) {
        val contents = contentsOf(itemStack)
        builder.accept(Component.translatable("item.vanilla_atlas.atlas.maps", contents.maps.size).withStyle(ChatFormatting.GRAY))
        builder.accept(
            Component.translatable("item.vanilla_atlas.atlas.empty_maps", contents.emptyMaps, AtlasContents.MAX_EMPTY_MAPS)
                .withStyle(ChatFormatting.GRAY),
        )
    }

    companion object {
        fun contentsOf(stack: ItemStack): AtlasContents = stack.getOrDefault(ModContent.ATLAS_CONTENTS, AtlasContents.EMPTY)

        private fun isMap(stack: ItemStack) =
            stack.`is`(net.minecraft.world.item.Items.MAP) || stack.`is`(net.minecraft.world.item.Items.FILLED_MAP)

        private fun playInsertSound(entity: Entity) =
            entity.playSound(SoundEvents.BUNDLE_INSERT, 0.8f, 0.8f + entity.level().random.nextFloat() * 0.4f)

        /** Heard by players nearby too, quietly. */
        private fun playPageTurnSound(level: ServerLevel, entity: Entity) =
            level.playSound(null, entity.x, entity.y, entity.z, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.6f, 1.0f)

        private fun playInsertFailSound(entity: Entity) =
            entity.playSound(SoundEvents.BUNDLE_INSERT_FAIL, 1.0f, 1.0f)
    }
}
