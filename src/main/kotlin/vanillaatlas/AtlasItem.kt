package vanillaatlas

import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.SimpleMenuProvider
import net.minecraft.world.level.saveddata.maps.MapItemSavedData
import java.util.Optional
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.SlotAccess
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ClickAction
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemStackTemplate
import net.minecraft.world.item.ItemUseAnimation
import net.minecraft.world.item.ItemUtils
import net.minecraft.world.item.MapItem
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.TooltipDisplay
import net.minecraft.world.level.Level
//? if >=26.3 {
import net.minecraft.util.Prediction
//?}
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import java.util.function.Consumer
import vanillaatlas.domain.MapSelection
import vanillaatlas.domain.AtlasRules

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
        // Keep where each map is, for the screen (the client does not know it).
        val contents = contentsOf(itemStack)
        val withInfos = contents.withInfosFrom(level::getMapData)
        if (withInfos !== contents) itemStack.set(ModContent.ATLAS_CONTENTS, withInfos)

        // Not while it is being emptied: it would turn its empty maps into maps of this spot
        // as fast as they are dropped.
        val beingEmptied = owner is LivingEntity && owner.isUsingItem && owner.useItem === itemStack
        if (slot?.type == EquipmentSlot.Type.HAND && itemStack.count == 1 && !beingEmptied) {
            showMapFor(itemStack, level, owner)
        }
        // Vanilla map behaviour for the map shown: player marker, and drawing it while in hand.
        super.inventoryTick(itemStack, level, owner, slot)

        if (owner is ServerPlayer) AtlasAdvancements.ATLAS_CONTENTS.trigger(owner, contentsOf(itemStack))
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

        // No map of any scale covers this spot: spend an empty map on it, as vanilla would.
        if (holder is Player && candidates.none { it.covers(holder.x, holder.z) }) {
            if (contents.emptyMaps > 0) {
                createMap(atlas, contents, level, holder)
                return
            }
            // «Sin papel» (docs/requisitos/logros.md); in creative empty maps are never spent.
            if (holder is ServerPlayer && !holder.hasInfiniteMaterials()) AtlasAdvancements.OUT_OF_EMPTY_MAPS.trigger(holder)
        }

        val next = MapSelection.select(candidates, holder.x, holder.z, contents.defaultScale, shown)
        if (next == shown) return

        if (next == null) {
            atlas.remove(DataComponents.MAP_ID) // Nothing to show: the atlas looks like itself.
        } else {
            atlas.set(DataComponents.MAP_ID, next)
            if (shown != null) playPageTurnSound(level, holder)
        }
    }

    /**
     * Turns one of the atlas's empty maps into a map of where [player] stands: scale 0, on the
     * vanilla grid, like using an empty map by hand. In creative it costs nothing, as in vanilla.
     */
    private fun createMap(atlas: ItemStack, contents: AtlasContents, level: ServerLevel, player: Player) {
        val map = MapItem.create(level, player.blockX, player.blockZ, 0, true, false)
        val emptyMapsLeft = if (player.hasInfiniteMaterials()) contents.emptyMaps else contents.emptyMaps - 1
        atlas.set(
            ModContent.ATLAS_CONTENTS,
            contents.copy(maps = contents.maps + ItemStackTemplate.fromNonEmptyStack(map), emptyMaps = emptyMapsLeft),
        )
        atlas.set(DataComponents.MAP_ID, map.get(DataComponents.MAP_ID))
        if (player is ServerPlayer) AtlasAdvancements.DREW_MAP.trigger(player)

        // Page turn, then the sound of drawing the new map.
        playPageTurnSound(level, player)
        DelayedTasks.schedule(level, WRITE_SOUND_DELAY_TICKS) {
            level.playSound(null, player.x, player.y, player.z, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 0.6f, 1.0f)
        }
    }

    // Sneak + use empties the atlas, map by map while held, like a bundle.

    // Use without sneaking opens the atlas screen.

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        val atlas = player.getItemInHand(hand)
        if (player.isSecondaryUseActive) {
            if (contentsOf(atlas).isEmpty) return InteractionResult.PASS
            player.startUsingItem(hand)
            return InteractionResult.SUCCESS
        }
        if (atlas.count != 1) return InteractionResult.PASS
        if (player is ServerPlayer) openScreen(player, hand, atlas)
        return InteractionResult.SUCCESS
    }

    private fun openScreen(player: ServerPlayer, hand: InteractionHand, atlas: ItemStack) {
        player.openMenu(SimpleMenuProvider({ id, inventory, _ -> AtlasMenu(id, inventory, hand) }, atlas.hoverName))
        // The client only knows the pixels of maps held or in frames: send all of the atlas's.
        for (id in contentsOf(atlas).mapIds) {
            val data = player.level().getMapData(id) ?: continue
            val patch = MapItemSavedData.MapPatch(0, 0, 128, 128, data.colors.copyOf())
            player.connection.send(
                ClientboundMapItemDataPacket(id, data.scale, data.locked, Optional.of(data.decorations.toList()), Optional.of(patch)),
            )
        }
    }

    // Runs on both sides, like the bundle: the client must empty its copy too, or in creative
    // (where the client's inventory wins) it sends the full atlas back and the maps duplicate.
    override fun onUseTick(level: Level, livingEntity: LivingEntity, itemStack: ItemStack, ticksRemaining: Int) {
        if (livingEntity !is Player) return
        if (AtlasRules.dropsOnUseTick(ticksRemaining, getUseDuration(itemStack, livingEntity))) {
            dropOne(level, livingEntity, itemStack)
        }
    }

    override fun getUseDuration(itemStack: ItemStack, entity: LivingEntity): Int = 200

    override fun getUseAnimation(itemStack: ItemStack): ItemUseAnimation = ItemUseAnimation.BUNDLE

    /** Drops the last map put in; once only empty maps and pearls are left, all of each at once. */
    private fun dropOne(level: Level, player: Player, atlas: ItemStack) {
        val contents = contentsOf(atlas)
        val (dropped, rest) = when (AtlasRules.nextDrop(contents.maps.size, contents.emptyMaps, contents.enderPearls)) {
            AtlasRules.Drop.LAST_MAP -> contents.maps.last().create() to contents.copy(maps = contents.maps.dropLast(1))
            AtlasRules.Drop.EMPTY_MAPS -> ItemStack(net.minecraft.world.item.Items.MAP, contents.emptyMaps) to contents.copy(emptyMaps = 0)
            AtlasRules.Drop.ENDER_PEARLS -> ItemStack(net.minecraft.world.item.Items.ENDER_PEARL, contents.enderPearls) to contents.copy(enderPearls = 0)
            null -> return
        }
        atlas.set(ModContent.ATLAS_CONTENTS, rest)
        // Only the server spawns the item.
        //? if >=26.3 {
        player.drop(dropped, true, Prediction.PREDICTED)
        //?} else {
        /*player.drop(dropped, false, true)
        *///?}
        level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 0.8f, 0.8f + level.random.nextFloat() * 0.4f)
    }

    /** Carried map or ender pearls, clicked on the atlas in a slot. */
    override fun overrideOtherStackedOnMe(
        self: ItemStack, other: ItemStack, slot: Slot, clickAction: ClickAction, player: Player, carriedItem: SlotAccess,
    ): Boolean {
        if (self.count != 1 || clickAction != ClickAction.PRIMARY || other.isEmpty) return false
        if (!fitsInAtlas(other)) return false

        val contents = contentsOf(self)
        val count = if (slot.allowModification(player)) contents.acceptedCount(other) else 0
        if (count > 0) {
            self.set(ModContent.ATLAS_CONTENTS, contents.with(other, count))
            other.shrink(count)
            playInsertSound(player)
            if (player is ServerPlayer) AtlasAdvancements.ATLAS_CONTENTS.trigger(player, contentsOf(self))
        } else {
            playInsertFailSound(player)
        }
        player.containerMenu.slotsChanged(player.inventory)
        return true
    }

    /** Carried atlas, clicked on a map or ender pearls in a slot. */
    override fun overrideStackedOnOther(self: ItemStack, slot: Slot, clickAction: ClickAction, player: Player): Boolean {
        if (self.count != 1 || clickAction != ClickAction.PRIMARY) return false
        val other = slot.item
        if (!fitsInAtlas(other)) return false

        val contents = contentsOf(self)
        val count = if (slot.allowModification(player)) contents.acceptedCount(other) else 0
        val taken = if (count > 0) slot.safeTake(count, count, player) else ItemStack.EMPTY
        if (!taken.isEmpty) {
            self.set(ModContent.ATLAS_CONTENTS, contents.with(taken, taken.count))
            playInsertSound(player)
            if (player is ServerPlayer) AtlasAdvancements.ATLAS_CONTENTS.trigger(player, contentsOf(self))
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
        AtlasAdvancements.atlasDestroyed(itemEntity)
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
        builder.accept(
            Component.translatable("item.vanilla_atlas.atlas.ender_pearls", contents.enderPearls, AtlasContents.MAX_ENDER_PEARLS)
                .withStyle(ChatFormatting.GRAY),
        )
    }

    companion object {
        private const val WRITE_SOUND_DELAY_TICKS = 8

        fun contentsOf(stack: ItemStack): AtlasContents = stack.getOrDefault(ModContent.ATLAS_CONTENTS, AtlasContents.EMPTY)

        private fun fitsInAtlas(stack: ItemStack) =
            stack.`is`(net.minecraft.world.item.Items.MAP) || stack.`is`(net.minecraft.world.item.Items.FILLED_MAP) ||
                stack.`is`(net.minecraft.world.item.Items.ENDER_PEARL)

        private fun playInsertSound(entity: Entity) =
            entity.playSound(SoundEvents.BUNDLE_INSERT, 0.8f, 0.8f + entity.level().random.nextFloat() * 0.4f)

        /** Heard by players nearby too, quietly. */
        private fun playPageTurnSound(level: ServerLevel, entity: Entity) =
            level.playSound(null, entity.x, entity.y, entity.z, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.6f, 1.0f)

        private fun playInsertFailSound(entity: Entity) =
            entity.playSound(SoundEvents.BUNDLE_INSERT_FAIL, 1.0f, 1.0f)
    }
}
