package vanillaatlas

//? if neoforge {
/*import net.minecraft.core.registries.Registries
import net.minecraft.world.item.CreativeModeTab
import net.minecraft.world.item.CreativeModeTabs
import net.minecraft.world.item.ItemStack
import net.neoforged.fml.common.Mod
import net.neoforged.fml.loading.FMLEnvironment
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent
import net.neoforged.neoforge.event.tick.ServerTickEvent
import net.neoforged.neoforge.registries.RegisterEvent
import thedarkcolour.kotlinforforge.neoforge.forge.FORGE_BUS
import thedarkcolour.kotlinforforge.neoforge.forge.MOD_BUS

@Mod(VanillaAtlas.MOD_ID)
object VanillaAtlasNeoForge {
    init {
        VanillaAtlas.init()

        MOD_BUS.addListener<RegisterEvent> { event ->
            when (event.registryKey) {
                Registries.DATA_COMPONENT_TYPE -> ModContent.registerDataComponents { id, type ->
                    event.register(Registries.DATA_COMPONENT_TYPE, id) { type }
                }
                Registries.ITEM -> ModContent.registerItems { key, item ->
                    event.register(Registries.ITEM, key.identifier()) { item }
                }
                Registries.MENU -> ModContent.registerMenus { id, type ->
                    event.register(Registries.MENU, id) { type }
                }
                Registries.TRIGGER_TYPE -> AtlasAdvancements.registerTriggers { id, trigger ->
                    event.register(Registries.TRIGGER_TYPE, id) { trigger }
                }
                Registries.GAME_RULE -> event.register(Registries.GAME_RULE, AtlasTeleport.RULE_ID) { AtlasTeleport.RULE }
            }
        }

        if (FMLEnvironment.getDist().isClient) VanillaAtlasNeoForgeClient.init()

        FORGE_BUS.addListener<ServerTickEvent.Post> { event -> DelayedTasks.tick(event.server) }

        MOD_BUS.addListener<BuildCreativeModeTabContentsEvent> { event ->
            if (event.tabKey == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                event.insertAfter(
                    ItemStack(ModContent.CREATIVE_TAB_ANCHOR), ModContent.atlasStack(),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS,
                )
            }
        }
    }
}
*///?}
