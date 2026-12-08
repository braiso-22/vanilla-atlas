package vanillaatlas.mixin;

import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.maps.MapId;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillaatlas.AtlasItem;

/**
 * An atlas carries the map_id of the map it shows, and item frames show any stack with a map_id
 * as that map. In a frame the atlas should look like itself (docs/requisitos/aspecto-en-mano.md).
 */
@Mixin(ItemFrame.class)
public abstract class ItemFrameMixin {
    @Shadow
    public abstract ItemStack getItem();

    @Inject(method = "getFramedMapId", at = @At("HEAD"), cancellable = true)
    private void vanillaAtlas$atlasIsNotAFramedMap(ItemStack itemStack, CallbackInfoReturnable<MapId> cir) {
        if (itemStack.getItem() instanceof AtlasItem) cir.setReturnValue(null);
    }

    @Inject(method = "hasFramedMap", at = @At("HEAD"), cancellable = true)
    private void vanillaAtlas$atlasHasNoFramedMap(CallbackInfoReturnable<Boolean> cir) {
        if (getItem().getItem() instanceof AtlasItem) cir.setReturnValue(false);
    }
}
