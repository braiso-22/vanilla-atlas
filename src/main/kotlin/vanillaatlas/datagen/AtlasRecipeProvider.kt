package vanillaatlas.datagen

//? if fabric {
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider
import net.minecraft.core.HolderLookup
import net.minecraft.data.recipes.RecipeCategory
import net.minecraft.data.recipes.RecipeProvider
import net.minecraft.world.item.Items
import vanillaatlas.ModContent
import java.util.concurrent.CompletableFuture
//? if >=26.3 {
import net.minecraft.advancements.Advancement
import net.minecraft.data.worldgen.BootstrapContext
import net.minecraft.world.item.crafting.Recipe
//?} else {
/*import net.minecraft.data.recipes.RecipeOutput
*///?}

/** The atlas recipe (docs/requisitos/receta.md) and the advancement that unlocks it with leather. */
class AtlasRecipeProvider(
    output: FabricPackOutput,
    registriesFuture: CompletableFuture<HolderLookup.Provider>,
) : FabricRecipeProvider(output, registriesFuture) {
    //? if >=26.3 {
    override fun createRecipeProvider(
        registryLookup: HolderLookup.Provider,
        recipes: BootstrapContext<Recipe<*>>,
        advancements: BootstrapContext<Advancement>,
    ): RecipeProvider = object : RecipeProvider(recipes, advancements) {
    //?} else {
    /*override fun createRecipeProvider(registryLookup: HolderLookup.Provider, exporter: RecipeOutput): RecipeProvider =
        object : RecipeProvider(registryLookup, exporter) {
    *///?}
        override fun buildRecipes() {
            shapeless(RecipeCategory.MISC, ModContent.ATLAS)
                .requires(Items.LEATHER)
                .requires(Items.MAP)
                .unlockedBy("has_leather", has(Items.LEATHER))
                .save(output)
        }
    }

    override fun getName(): String = "Vanilla Atlas recipes"
}
//?}
