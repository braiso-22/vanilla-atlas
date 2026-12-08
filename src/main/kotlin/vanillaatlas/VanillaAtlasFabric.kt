package vanillaatlas

//? if fabric {
import net.fabricmc.api.ModInitializer

object VanillaAtlasFabric : ModInitializer {
    override fun onInitialize() {
        VanillaAtlas.init()
    }
}
//?}
