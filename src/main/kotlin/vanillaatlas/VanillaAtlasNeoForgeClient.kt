package vanillaatlas

//? if neoforge {
/*import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent
import thedarkcolour.kotlinforforge.neoforge.forge.MOD_BUS

/** Client-only setup, kept apart so a server never loads client classes. */
object VanillaAtlasNeoForgeClient {
    fun init() {
        MOD_BUS.addListener<RegisterMenuScreensEvent> { event -> event.register(ModContent.ATLAS_MENU, ::AtlasScreen) }
    }
}
*///?}
