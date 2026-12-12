package vanillaatlas

//? if fabric {
import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.CreativeModeTabs

object VanillaAtlasFabric : ModInitializer {
    override fun onInitialize() {
        VanillaAtlas.init()
        ModContent.registerDataComponents { id, type -> Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id, type) }
        ModContent.registerItems { key, item -> Registry.register(BuiltInRegistries.ITEM, key, item) }
        ModContent.registerMenus { id, type -> Registry.register(BuiltInRegistries.MENU, id, type) }
        AtlasAdvancements.registerTriggers { id, trigger -> Registry.register(BuiltInRegistries.TRIGGER_TYPES, id, trigger) }
        Registry.register(BuiltInRegistries.GAME_RULE, AtlasTeleport.RULE_ID, AtlasTeleport.RULE)

        ServerTickEvents.END_SERVER_TICK.register(DelayedTasks::tick)

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register { output ->
            output.insertAfter(ModContent.CREATIVE_TAB_ANCHOR, ModContent.ATLAS)
        }
    }
}
//?}
