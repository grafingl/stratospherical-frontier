package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.IslandOil;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.drmangotea.tfmg.worldgen.deposits.OilWellFeature", remap = false)
public abstract class TfmgWellMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void strato$well(FeaturePlaceContext<?> context, CallbackInfoReturnable<Boolean> cir) {
        if (IslandOil.active(context.level().getLevel())) cir.setReturnValue(IslandOil.well(context));
    }
}
