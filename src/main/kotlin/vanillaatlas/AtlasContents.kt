package vanillaatlas

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.core.component.DataComponents
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemStackTemplate
import net.minecraft.world.item.Items
import net.minecraft.world.level.saveddata.maps.MapId

/**
 * What an atlas holds: filled maps (kept whole, so names and other data survive) and a
 * count of empty maps. Immutable, as data components must be: every change returns a copy.
 */
data class AtlasContents(
    val maps: List<ItemStackTemplate>,
    val emptyMaps: Int,
    /** Preferred scale when several maps cover the position; chosen in the atlas screen. */
    val defaultScale: Int = 0,
) {
    val isEmpty: Boolean get() = maps.isEmpty() && emptyMaps == 0

    fun contains(mapId: MapId): Boolean = maps.any { it.get(DataComponents.MAP_ID) == mapId }

    /** How many of [stack] this atlas would take; 0 if it takes none. */
    fun acceptedCount(stack: ItemStack): Int = when {
        stack.`is`(Items.MAP) -> minOf(stack.count, MAX_EMPTY_MAPS - emptyMaps).coerceAtLeast(0)
        stack.`is`(Items.FILLED_MAP) -> {
            val mapId = stack.get(DataComponents.MAP_ID)
            // A copy of a map already inside shares its data: storing it twice adds nothing.
            if (mapId == null || contains(mapId)) 0 else 1
        }
        else -> 0
    }

    /** Adds [count] items like [stack], which must be at most [acceptedCount]. */
    fun with(stack: ItemStack, count: Int): AtlasContents = when {
        count <= 0 -> this
        stack.`is`(Items.MAP) -> copy(emptyMaps = emptyMaps + count)
        else -> copy(maps = maps + ItemStackTemplate.fromNonEmptyStack(stack, 1))
    }

    /** Everything inside as item stacks, e.g. to drop it. */
    fun toStacks(): List<ItemStack> = buildList {
        maps.forEach { add(it.create()) }
        var left = emptyMaps
        while (left > 0) {
            val count = minOf(left, Items.MAP.defaultMaxStackSize)
            add(ItemStack(Items.MAP, count))
            left -= count
        }
    }

    companion object {
        const val MAX_EMPTY_MAPS = 64
        const val MAX_SCALE = 4

        val EMPTY = AtlasContents(emptyList(), 0)

        val CODEC: Codec<AtlasContents> = RecordCodecBuilder.create { instance ->
            instance.group(
                ItemStackTemplate.CODEC.listOf().optionalFieldOf("maps", emptyList())
                    .forGetter(AtlasContents::maps),
                Codec.intRange(0, MAX_EMPTY_MAPS).optionalFieldOf("empty_maps", 0)
                    .forGetter(AtlasContents::emptyMaps),
                Codec.intRange(0, MAX_SCALE).optionalFieldOf("default_scale", 0)
                    .forGetter(AtlasContents::defaultScale),
            ).apply(instance, ::AtlasContents)
        }

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, AtlasContents> = StreamCodec.composite(
            ItemStackTemplate.STREAM_CODEC.apply(ByteBufCodecs.list()), AtlasContents::maps,
            ByteBufCodecs.VAR_INT, AtlasContents::emptyMaps,
            ByteBufCodecs.VAR_INT, AtlasContents::defaultScale,
            ::AtlasContents,
        )
    }
}
