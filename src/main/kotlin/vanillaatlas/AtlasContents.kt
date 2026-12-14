package vanillaatlas

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemStackTemplate
import net.minecraft.world.item.Items
import net.minecraft.resources.ResourceKey
import net.minecraft.world.level.Level
import net.minecraft.world.level.saveddata.maps.MapId
import net.minecraft.world.level.saveddata.maps.MapItemSavedData

/**
 * Where a map is: what the client needs to sort, filter and place maps in the atlas screen, as
 * it does not know maps' centres or dimensions. Filled in by the server (see [withInfosFrom]).
 */
data class MapInfo(val id: MapId, val centerX: Int, val centerZ: Int, val scale: Int, val dimension: ResourceKey<Level>) {
    companion object {
        val CODEC: Codec<MapInfo> = RecordCodecBuilder.create { instance ->
            instance.group(
                MapId.CODEC.fieldOf("id").forGetter(MapInfo::id),
                Codec.INT.fieldOf("center_x").forGetter(MapInfo::centerX),
                Codec.INT.fieldOf("center_z").forGetter(MapInfo::centerZ),
                Codec.intRange(0, AtlasContents.MAX_SCALE).fieldOf("scale").forGetter(MapInfo::scale),
                ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(MapInfo::dimension),
            ).apply(instance, ::MapInfo)
        }

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, MapInfo> = StreamCodec.composite(
            MapId.STREAM_CODEC, MapInfo::id,
            ByteBufCodecs.VAR_INT, MapInfo::centerX,
            ByteBufCodecs.VAR_INT, MapInfo::centerZ,
            ByteBufCodecs.VAR_INT, MapInfo::scale,
            ResourceKey.streamCodec(Registries.DIMENSION), MapInfo::dimension,
            ::MapInfo,
        )

        fun of(id: MapId, data: MapItemSavedData) = MapInfo(id, data.centerX, data.centerZ, data.scale.toInt(), data.dimension)
    }
}

/**
 * What an atlas holds: filled maps (kept whole, so names and other data survive), a
 * count of empty maps and a count of ender pearls, spent to travel to its maps. Immutable, as data components must be: every change returns a copy.
 */
data class AtlasContents(
    val maps: List<ItemStackTemplate>,
    val emptyMaps: Int,
    /** Preferred scale when several maps cover the position; chosen in the atlas screen. */
    val defaultScale: Int = 0,
    /** Where each map is, for the screen. */
    val mapInfos: List<MapInfo> = emptyList(),
    /** The screen opens in the mode used last: [MODE_LIST] or [MODE_MOSAIC]. */
    val lastMode: Int = MODE_LIST,
    /** Spent one each to teleport (docs/requisitos/teletransporte.md). */
    val enderPearls: Int = 0,
) {
    val mapIds: List<MapId> get() = maps.mapNotNull { it.get(DataComponents.MAP_ID) }

    /** Infos for every map whose data [lookup] knows, and none for maps no longer inside. */
    fun withInfosFrom(lookup: (MapId) -> MapItemSavedData?): AtlasContents {
        val known = mapInfos.associateBy { it.id }
        val infos = mapIds.mapNotNull { id -> known[id] ?: lookup(id)?.let { MapInfo.of(id, it) } }
        return if (infos == mapInfos) this else copy(mapInfos = infos)
    }

    /** Takes out the map with [id]; null if it is not inside. */
    fun take(id: MapId): Pair<ItemStack, AtlasContents>? {
        val index = maps.indexOfFirst { it.get(DataComponents.MAP_ID) == id }
        if (index < 0) return null
        val rest = copy(maps = maps.filterIndexed { i, _ -> i != index }, mapInfos = mapInfos.filter { it.id != id })
        return maps[index].create() to rest
    }

    val isEmpty: Boolean get() = maps.isEmpty() && emptyMaps == 0 && enderPearls == 0

    fun contains(mapId: MapId): Boolean = maps.any { it.get(DataComponents.MAP_ID) == mapId }

    /** How many of [stack] this atlas would take; 0 if it takes none. */
    fun acceptedCount(stack: ItemStack): Int = when {
        stack.`is`(Items.MAP) -> minOf(stack.count, MAX_EMPTY_MAPS - emptyMaps).coerceAtLeast(0)
        stack.`is`(Items.ENDER_PEARL) -> minOf(stack.count, MAX_ENDER_PEARLS - enderPearls).coerceAtLeast(0)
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
        stack.`is`(Items.ENDER_PEARL) -> copy(enderPearls = enderPearls + count)
        else -> copy(maps = maps + ItemStackTemplate.fromNonEmptyStack(stack.copyWithCount(1)))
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
        if (enderPearls > 0) add(ItemStack(Items.ENDER_PEARL, enderPearls))
    }

    companion object {
        const val MAX_EMPTY_MAPS = 64
        const val MAX_ENDER_PEARLS = 16
        const val MAX_SCALE = 4
        const val MODE_LIST = 0
        const val MODE_MOSAIC = 1

        val EMPTY = AtlasContents(emptyList(), 0)

        val CODEC: Codec<AtlasContents> = RecordCodecBuilder.create { instance ->
            instance.group(
                ItemStackTemplate.CODEC.listOf().optionalFieldOf("maps", emptyList())
                    .forGetter(AtlasContents::maps),
                Codec.intRange(0, MAX_EMPTY_MAPS).optionalFieldOf("empty_maps", 0)
                    .forGetter(AtlasContents::emptyMaps),
                Codec.intRange(0, MAX_SCALE).optionalFieldOf("default_scale", 0)
                    .forGetter(AtlasContents::defaultScale),
                MapInfo.CODEC.listOf().optionalFieldOf("map_infos", emptyList())
                    .forGetter(AtlasContents::mapInfos),
                Codec.intRange(MODE_LIST, MODE_MOSAIC).optionalFieldOf("last_mode", MODE_LIST)
                    .forGetter(AtlasContents::lastMode),
                Codec.intRange(0, MAX_ENDER_PEARLS).optionalFieldOf("ender_pearls", 0)
                    .forGetter(AtlasContents::enderPearls),
            ).apply(instance, ::AtlasContents)
        }

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, AtlasContents> = StreamCodec.composite(
            ItemStackTemplate.STREAM_CODEC.apply(ByteBufCodecs.list()), AtlasContents::maps,
            ByteBufCodecs.VAR_INT, AtlasContents::emptyMaps,
            ByteBufCodecs.VAR_INT, AtlasContents::defaultScale,
            MapInfo.STREAM_CODEC.apply(ByteBufCodecs.list()), AtlasContents::mapInfos,
            ByteBufCodecs.VAR_INT, AtlasContents::lastMode,
            ByteBufCodecs.VAR_INT, AtlasContents::enderPearls,
            ::AtlasContents,
        )
    }
}
