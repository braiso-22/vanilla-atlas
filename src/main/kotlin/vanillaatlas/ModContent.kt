package vanillaatlas

import net.minecraft.core.component.DataComponentType
import net.minecraft.core.registries.Registries
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.world.flag.FeatureFlags
import net.minecraft.world.inventory.MenuType
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

/**
 * Everything the mod registers. Each loader calls the `register*` functions at the right
 * moment with its own way of registering; the objects exist only after that.
 */
object ModContent {
    val ATLAS_KEY: ResourceKey<Item> = ResourceKey.create(Registries.ITEM, VanillaAtlas.id("atlas"))
    val ATLAS_CONTENTS_ID: Identifier = VanillaAtlas.id("atlas_contents")

    lateinit var ATLAS_CONTENTS: DataComponentType<AtlasContents>
        private set
    lateinit var ATLAS: Item
        private set
    val ATLAS_MENU_ID: Identifier = VanillaAtlas.id("atlas")
    lateinit var ATLAS_MENU: MenuType<AtlasMenu>
        private set

    fun registerDataComponents(register: (Identifier, DataComponentType<*>) -> Unit) {
        ATLAS_CONTENTS = DataComponentType.builder<AtlasContents>()
            .persistent(AtlasContents.CODEC)
            .networkSynchronized(AtlasContents.STREAM_CODEC)
            .build()
        register(ATLAS_CONTENTS_ID, ATLAS_CONTENTS)
    }

    fun registerItems(register: (ResourceKey<Item>, Item) -> Unit) {
        ATLAS = AtlasItem(Item.Properties().setId(ATLAS_KEY).stacksTo(1))
        register(ATLAS_KEY, ATLAS)
    }

    fun registerMenus(register: (Identifier, MenuType<*>) -> Unit) {
        ATLAS_MENU = MenuType(::AtlasMenu, FeatureFlags.VANILLA_SET)
        register(ATLAS_MENU_ID, ATLAS_MENU)
    }

    /** Where the atlas goes in the creative inventory: right after the empty map. */
    val CREATIVE_TAB_ANCHOR: Item get() = Items.MAP

    fun atlasStack() = ItemStack(ATLAS)
}
