package vanillaatlas.datagen

//? if fabric {
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator

/**
 * Data that changes format between drops, generated once per drop into `src/generated/<drop>/`
 * (`./gradlew :<version>-fabric:runDatagen`). The rest of the data is written by hand.
 */
object VanillaAtlasDataGenerator : DataGeneratorEntrypoint {
    override fun onInitializeDataGenerator(fabricDataGenerator: FabricDataGenerator) {
        fabricDataGenerator.createPack().addProvider(::AtlasRecipeProvider)
    }
}
//?}
