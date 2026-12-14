package vanillaatlas

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
//? if >=26.2 {
import net.minecraft.advancements.triggers.SimpleCriterionTrigger
//?} else {
/*import net.minecraft.advancements.criterion.SimpleCriterionTrigger
*///?}
import net.minecraft.core.Holder
import net.minecraft.core.component.DataComponents
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.damagesource.DamageTypes
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.item.ItemStackTemplate
import net.minecraft.world.level.Level
import net.minecraft.world.level.saveddata.maps.MapDecorationType
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition
import java.util.Optional
import vanillaatlas.domain.MapArea
import vanillaatlas.domain.MapCoverage

/**
 * The triggers behind the mod's advancements (docs/requisitos/logros.md). The advancements
 * themselves are JSON in data/vanilla_atlas/advancement/; the first one, getting an atlas, only
 * needs vanilla's `inventory_changed`.
 */
object AtlasAdvancements {
    /** The atlas drew a new map with one of its empty maps. */
    val DREW_MAP = AtlasEventTrigger()

    /** The atlas had to draw a map but had no empty maps left. */
    val OUT_OF_EMPTY_MAPS = AtlasEventTrigger()

    /** An atlas with maps inside, thrown by the player, burnt or was pricked to pieces. */
    val DESTROYED_ATLAS = AtlasEventTrigger()

    /** The player travelled with an atlas to a place on one of its maps. */
    val TRAVELLED = AtlasEventTrigger()

    /** What an atlas in the player's inventory holds; see [AtlasContentsTrigger.Instance]. */
    val ATLAS_CONTENTS = AtlasContentsTrigger()

    fun registerTriggers(register: (Identifier, AnyTrigger) -> Unit) {
        register(VanillaAtlas.id("drew_map"), DREW_MAP)
        register(VanillaAtlas.id("out_of_empty_maps"), OUT_OF_EMPTY_MAPS)
        register(VanillaAtlas.id("destroyed_atlas"), DESTROYED_ATLAS)
        register(VanillaAtlas.id("atlas_contents"), ATLAS_CONTENTS)
        register(VanillaAtlas.id("travelled"), TRAVELLED)
    }

    // «Me cansé de explorar»: Item.onDestroyed does not say what destroyed the item, so a mixin
    // keeps the damage being dealt to an item entity while it is dealt.

    private val DESTROYING_DAMAGE = listOf(DamageTypes.CACTUS, DamageTypes.LAVA, DamageTypes.IN_FIRE, DamageTypes.ON_FIRE, DamageTypes.CAMPFIRE)

    private var itemEntityDamage: DamageSource? = null

    /** Called by the mixin around `ItemEntity.hurtServer`: the damage, then null when done. */
    @JvmStatic
    fun itemEntityDamage(source: DamageSource?) {
        itemEntityDamage = source
    }

    /** [itemEntity], an atlas with maps inside, is being destroyed. */
    fun atlasDestroyed(itemEntity: ItemEntity) {
        val damage = itemEntityDamage ?: return // despawned, or killed by a command
        if (DESTROYING_DAMAGE.none { damage.`is`(it) }) return
        val thrower = itemEntity.owner as? ServerPlayer ?: return
        DESTROYED_ATLAS.trigger(thrower)
    }
}

//? if >=26.2 {
typealias AnyTrigger = net.minecraft.advancements.triggers.CriterionTrigger<*>
//?} else {
/*typealias AnyTrigger = net.minecraft.advancements.CriterionTrigger<*>
*///?}

// The vanilla `player` condition of a trigger: a loot condition since 26.3, an entity predicate before.
//? if >=26.3 {
private typealias PlayerCondition = Holder<LootItemCondition>
private val PLAYER_CONDITION_CODEC: Codec<PlayerCondition> = LootItemCondition.CODEC
//?} else if >=26.2 {
/*private typealias PlayerCondition = net.minecraft.advancements.predicates.ContextAwarePredicate
private val PLAYER_CONDITION_CODEC: Codec<PlayerCondition> = net.minecraft.advancements.predicates.entity.EntityPredicate.ADVANCEMENT_CODEC
*///?} else {
/*private typealias PlayerCondition = net.minecraft.advancements.criterion.ContextAwarePredicate
private val PLAYER_CONDITION_CODEC: Codec<PlayerCondition> = net.minecraft.advancements.criterion.EntityPredicate.ADVANCEMENT_CODEC
*///?}

/** A trigger with no conditions besides the vanilla `player` one. */
class AtlasEventTrigger : SimpleCriterionTrigger<AtlasEventTrigger.Instance>() {
    data class Instance(private val playerCondition: Optional<PlayerCondition>) : SimpleInstance {
        override fun player() = playerCondition
    }

    override fun codec(): Codec<Instance> = CODEC

    fun trigger(player: ServerPlayer) = trigger(player) { true }

    private companion object {
        val CODEC: Codec<Instance> = RecordCodecBuilder.create { instance ->
            instance.group(
                PLAYER_CONDITION_CODEC.optionalFieldOf("player").forGetter(Instance::player),
            ).apply(instance, ::Instance)
        }
    }
}

/**
 * Fires for every atlas in a player's inventory as it ticks, and when maps go in. Cheap once the
 * player has every advancement using it: vanilla then has no listeners and checks nothing.
 */
class AtlasContentsTrigger : SimpleCriterionTrigger<AtlasContentsTrigger.Instance>() {
    /** Every condition given must hold; see [AtlasStats] for what each one counts. */
    data class Instance(
        private val playerCondition: Optional<PlayerCondition>,
        val emptyMaps: Optional<Int>,
        val square: Optional<Int>,
        val mapsInOneDimension: Optional<Int>,
        val everyDestination: Boolean,
    ) : SimpleInstance {
        override fun player() = playerCondition

        fun matches(stats: AtlasStats): Boolean =
            emptyMaps.map { stats.emptyMaps >= it }.orElse(true) &&
                square.map { stats.largestSquare >= it }.orElse(true) &&
                mapsInOneDimension.map { stats.mostMapsInOneDimension >= it }.orElse(true) &&
                (!everyDestination || stats.hasEveryDestination)
    }

    override fun codec(): Codec<Instance> = CODEC

    fun trigger(player: ServerPlayer, contents: AtlasContents) {
        val stats = AtlasStats(contents) { contents.withInfosFrom(player.level()::getMapData).mapInfos }
        trigger(player) { it.matches(stats) }
    }

    private companion object {
        val CODEC: Codec<Instance> = RecordCodecBuilder.create { instance ->
            instance.group(
                PLAYER_CONDITION_CODEC.optionalFieldOf("player").forGetter(Instance::player),
                Codec.intRange(1, Int.MAX_VALUE).optionalFieldOf("empty_maps").forGetter(Instance::emptyMaps),
                Codec.intRange(1, Int.MAX_VALUE).optionalFieldOf("square").forGetter(Instance::square),
                Codec.intRange(1, Int.MAX_VALUE).optionalFieldOf("maps_in_one_dimension").forGetter(Instance::mapsInOneDimension),
                Codec.BOOL.optionalFieldOf("every_destination", false).forGetter(Instance::everyDestination),
            ).apply(instance, ::Instance)
        }
    }
}

/** What the atlas advancements count in an atlas. Computed only when asked, and once. */
class AtlasStats(private val contents: AtlasContents, infos: () -> List<MapInfo>) {
    private val infos by lazy(infos)

    val emptyMaps: Int get() = contents.emptyMaps

    private val areas by lazy { this.infos.map { MapArea(it.centerX, it.centerZ, it.scale, it.dimension) } }

    /** Side of the biggest square of maps, see [MapCoverage.largestSquare]. */
    val largestSquare: Int by lazy { MapCoverage.largestSquare(areas) }

    /** See [MapCoverage.mostMapsInOneDimension]. */
    val mostMapsInOneDimension: Int by lazy { MapCoverage.mostMapsInOneDimension(areas) }

    val hasEveryDestination: Boolean by lazy { Destinations.missingFrom(contents.maps).isEmpty() }
}

/**
 * The kinds of destination of vanilla's explorer and treasure maps, one per map decoration: what
 * «Guía de viajes» asks for. Fixed on purpose: a game test checks that it is every decoration
 * the game's maps can point to, so a new kind in a new Minecraft version is a conscious choice.
 */
object Destinations {
    val ALL: Set<ResourceKey<MapDecorationType>> by lazy {
        listOf(
            MapDecorationTypes.PLAINS_VILLAGE, MapDecorationTypes.DESERT_VILLAGE, MapDecorationTypes.SAVANNA_VILLAGE,
            MapDecorationTypes.SNOWY_VILLAGE, MapDecorationTypes.TAIGA_VILLAGE,
            MapDecorationTypes.OCEAN_MONUMENT, MapDecorationTypes.WOODLAND_MANSION, MapDecorationTypes.TRIAL_CHAMBERS,
            MapDecorationTypes.JUNGLE_TEMPLE, MapDecorationTypes.SWAMP_HUT,
            // Explorer maps of these structures came in 26.3 (docs/requisitos/logros.md)
            //? if >=26.3 {
            MapDecorationTypes.ANCIENT_CITY, MapDecorationTypes.DESERT_PYRAMID, MapDecorationTypes.MINESHAFT,
            MapDecorationTypes.OCEAN_RUIN_WARM, MapDecorationTypes.ABANDONED_CAMP,
            //?}
            MapDecorationTypes.RED_X,
        ).mapTo(LinkedHashSet()) { it.unwrapKey().orElseThrow() }
    }

    /** The destinations marked on [map], as explorer maps carry them in `map_decorations`. */
    fun of(map: ItemStackTemplate): List<ResourceKey<MapDecorationType>> =
        map.get(DataComponents.MAP_DECORATIONS)?.decorations()?.values
            ?.mapNotNull { it.type().unwrapKey().orElse(null) }
            .orEmpty()

    fun missingFrom(maps: List<ItemStackTemplate>): Set<ResourceKey<MapDecorationType>> =
        ALL - maps.flatMapTo(HashSet(), ::of)
}
