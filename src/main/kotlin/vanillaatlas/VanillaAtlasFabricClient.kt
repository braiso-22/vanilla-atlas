package vanillaatlas

//? if fabric {
import net.fabricmc.api.ClientModInitializer
import net.minecraft.client.gui.screens.MenuScreens
//? if >=26.4 {
/*import net.minecraft.client.core.registries.BuiltInClientRegistries
import net.minecraft.core.WritableRegistry
*///?}

object VanillaAtlasFabricClient : ClientModInitializer {
    override fun onInitializeClient() {
        //? if >=26.4 {
        /*@Suppress("UNCHECKED_CAST")
        val screens = BuiltInClientRegistries.MENU_SCREEN as WritableRegistry<MenuScreens.ScreenConstructor<*, *>>
        MenuScreens.register(screens, ModContent.ATLAS_MENU, ::AtlasScreen)
        *///?} else {
        MenuScreens.register(ModContent.ATLAS_MENU, ::AtlasScreen)
        //?}
    }
}
//?}
