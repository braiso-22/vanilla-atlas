package vanillaatlas

import net.minecraft.resources.Identifier
import org.slf4j.Logger
import org.slf4j.LoggerFactory

/** Loader-independent entry point: both loaders call [init]. */
object VanillaAtlas {
    const val MOD_ID = "vanilla_atlas"
    val VERSION = /*$ mod_version*/ "0.1.0"
    val MINECRAFT = /*$ minecraft*/ "26.3"

    val LOGGER: Logger = LoggerFactory.getLogger(MOD_ID)

    fun id(path: String): Identifier = Identifier.fromNamespaceAndPath(MOD_ID, path)

    fun init() {
        LOGGER.info("Vanilla Atlas {} for Minecraft {}", VERSION, MINECRAFT)
    }
}
