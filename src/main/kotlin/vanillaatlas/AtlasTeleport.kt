package vanillaatlas

//? if >=26.4 {
/*import net.minecraft.commands.arguments.BooleanArgument
*///?} else {
import com.mojang.brigadier.arguments.BoolArgumentType
//?}
import com.mojang.serialization.Codec
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.Difficulty
import net.minecraft.world.entity.EntitySpawnReason
//? if >=26.2 {
import net.minecraft.world.entity.EntityTypes.ENDERMITE
//?} else {
/*import net.minecraft.world.entity.EntityType.ENDERMITE
*///?}
import net.minecraft.world.entity.Relative
import net.minecraft.world.flag.FeatureFlagSet
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.gamerules.GameRule
import net.minecraft.world.level.gamerules.GameRuleCategory
import net.minecraft.world.level.gamerules.GameRuleType
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor
import net.minecraft.world.level.levelgen.Heightmap
import net.minecraft.world.level.portal.TeleportTransition
import net.minecraft.world.level.saveddata.maps.MapId
import net.minecraft.world.phys.Vec3

/**
 * Travelling with the atlas: one ender pearl takes the player to a discovered pixel of one of
 * its maps, as if a pearl had landed there. See docs/requisitos/teletransporte.md.
 */
object AtlasTeleport {
    val RULE_ID: Identifier = VanillaAtlas.id("teleport")

    /** `/gamerule vanilla_atlas:teleport false` turns travelling off on a server. */
    val RULE: GameRule<Boolean> = GameRule(
        GameRuleCategory.PLAYER, GameRuleType.BOOL,
        //? if >=26.4 {
        /*BooleanArgument.INSTANCE,
        *///?} else {
        BoolArgumentType.bool(),
        //?}
        GameRuleTypeVisitor::visitBoolean, Codec.BOOL, { if (it) 1 else 0 }, true, FeatureFlagSet.of(),
    )

    /** How far from the chosen block a safe spot is looked for, in blocks. */
    private const val SEARCH_RADIUS = 4

    /** Like a thrown pearl's. */
    private const val DAMAGE = 5.0f
    private const val ENDERMITE_CHANCE = 0.05f

    /** The ender pearl, for its cooldown; made when used, as stacks cannot exist at registration. */
    private val PEARL get() = ItemStack(Items.ENDER_PEARL)

    fun isAllowed(level: ServerLevel): Boolean = level.gameRules.get(RULE)

    /** A map pixel the client asked to travel to; packed into one menu button id. */
    data class Target(val mapId: MapId, val pixelX: Int, val pixelZ: Int) {
        init {
            require(pixelX in 0 until 128 && pixelZ in 0 until 128)
        }

        /** Negative, so it never clashes with the menu's other buttons. */
        fun toButton(): Int = -1 - (mapId.id * 128 * 128 + pixelZ * 128 + pixelX)

        companion object {
            fun fromButton(buttonId: Int): Target? {
                if (buttonId >= 0) return null
                val packed = -1 - buttonId
                return Target(MapId(packed / (128 * 128)), packed % 128, packed / 128 % 128)
            }

            /** Map ids beyond this do not fit in a button id; such atlases cannot travel to them. */
            const val MAX_MAP_ID = Int.MAX_VALUE / (128 * 128) - 1
        }
    }

    /** The block in the middle of a map pixel. */
    fun blockOf(centerX: Int, centerZ: Int, scale: Int, pixelX: Int, pixelZ: Int): Pair<Int, Int> {
        val size = 1 shl scale
        return centerX - 64 * size + pixelX * size + size / 2 to centerZ - 64 * size + pixelZ * size + size / 2
    }

    /**
     * Travels with the atlas in [menu] to [target]. False, and nothing spent, when it cannot:
     * no pearls, pearls cooling down, travelling turned off, a pixel not discovered or of
     * another dimension, or nowhere safe to land.
     */
    fun travel(player: ServerPlayer, menu: AtlasMenu, target: Target): Boolean {
        val level = player.level()
        val contents = menu.contents
        val data = level.getMapData(target.mapId)
        val ok = isAllowed(level) &&
            contents.enderPearls > 0 &&
            !player.cooldowns.isOnCooldown(PEARL) &&
            contents.contains(target.mapId) &&
            data != null && data.dimension == level.dimension() &&
            data.colors[target.pixelX + target.pixelZ * 128].toInt() != 0 // 0: not discovered yet
        val (x, z) = if (ok) blockOf(data.centerX, data.centerZ, data.scale.toInt(), target.pixelX, target.pixelZ) else 0 to 0
        val landing = if (ok) safeSpotNear(level, x, z) else null
        if (landing == null) {
            player.playSound(SoundEvents.BUNDLE_INSERT_FAIL, 1.0f, 1.0f)
            return false
        }

        if (!player.hasInfiniteMaterials()) {
            menu.atlas.set(ModContent.ATLAS_CONTENTS, contents.copy(enderPearls = contents.enderPearls - 1))
        }
        player.cooldowns.addCooldown(PEARL, 20)
        player.closeContainer()

        // What a thrown pearl does when it lands: an endermite now and then where the player
        // was, the teleport, its damage and its sound, plus the portal particles at both ends.
        val from = player.position()
        portalParticles(level, from)
        if (level.random.nextFloat() < ENDERMITE_CHANCE && level.isSpawningMonsters && level.difficulty != Difficulty.PEACEFUL) {
            ENDERMITE.create(level, EntitySpawnReason.TRIGGERED)?.let { endermite ->
                endermite.snapTo(from.x, from.y, from.z, player.yRot, player.xRot)
                level.addFreshEntity(endermite)
            }
        }
        val to = Vec3.atBottomCenterOf(landing)
        val arrived = player.teleport(TeleportTransition(level, to, Vec3.ZERO, 0.0f, 0.0f, Relative.ROTATION, TeleportTransition.DO_NOTHING))
        if (arrived != null) {
            arrived.resetFallDistance()
            arrived.resetCurrentImpulseContext()
            arrived.hurtServer(level, arrived.damageSources().enderPearl(), DAMAGE)
        }
        level.playSound(null, from.x, from.y, from.z, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.0f)
        level.playSound(null, to.x, to.y, to.z, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.0f)
        portalParticles(level, to)
        AtlasAdvancements.TRAVELLED.trigger(arrived as? ServerPlayer ?: player)
        return true
    }

    private fun portalParticles(level: ServerLevel, at: Vec3) {
        level.sendParticles(ParticleTypes.PORTAL, at.x, at.y + 1.0, at.z, 32, 0.3, 0.8, 0.3, 0.5)
    }

    /**
     * Where to land around (x, z): the closest column with a safe spot, or null. The surface,
     * or with a ceiling (the Nether) the highest spot under it.
     */
    fun safeSpotNear(level: ServerLevel, x: Int, z: Int): BlockPos? {
        val columns = buildList {
            for (dx in -SEARCH_RADIUS..SEARCH_RADIUS) for (dz in -SEARCH_RADIUS..SEARCH_RADIUS) add(dx to dz)
        }.sortedBy { (dx, dz) -> dx * dx + dz * dz }
        for ((dx, dz) in columns) {
            safeSpotIn(level, x + dx, z + dz)?.let { return it }
        }
        return null
    }

    private fun safeSpotIn(level: ServerLevel, x: Int, z: Int): BlockPos? {
        level.getChunk(x shr 4, z shr 4) // Loads (or generates) it, as landing there would.
        if (!level.dimensionType().hasCeiling()) {
            val pos = BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z)
            return pos.takeIf { isSafe(level, it) }
        }
        val top = minOf(level.maxY, level.minY + level.dimensionType().logicalHeight() - 1) - 1
        for (y in top downTo level.minY + 1) {
            val pos = BlockPos(x, y, z)
            if (isSafe(level, pos)) return pos
        }
        return null
    }

    /** Solid ground under [feet], room for the player and no lava, fire or magma. */
    private fun isSafe(level: ServerLevel, feet: BlockPos): Boolean {
        if (feet.y <= level.minY || feet.y + 1 > level.maxY) return false
        val ground = level.getBlockState(feet.below())
        if (!ground.isFaceSturdy(level, feet.below(), Direction.UP) || ground.`is`(Blocks.MAGMA_BLOCK)) return false
        return listOf(feet, feet.above()).all { pos ->
            val state = level.getBlockState(pos)
            state.getCollisionShape(level, pos).isEmpty && state.fluidState.isEmpty &&
                !state.`is`(Blocks.FIRE) && !state.`is`(Blocks.SOUL_FIRE) && !state.`is`(Blocks.POWDER_SNOW)
        }
    }
}
