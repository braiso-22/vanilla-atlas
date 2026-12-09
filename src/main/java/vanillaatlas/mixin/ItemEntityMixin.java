package vanillaatlas.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillaatlas.AtlasAdvancements;

/**
 * Item.onDestroyed does not say what destroyed the item; the «Me cansé de explorar» advancement
 * needs it (docs/requisitos/logros.md). Keeps the damage known while an item entity is hurt.
 */
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
    @Inject(method = "hurtServer", at = @At("HEAD"))
    private void vanillaAtlas$keepDamage(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
        AtlasAdvancements.itemEntityDamage(source);
    }

    @Inject(method = "hurtServer", at = @At("RETURN"))
    private void vanillaAtlas$forgetDamage(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
        AtlasAdvancements.itemEntityDamage(null);
    }
}
