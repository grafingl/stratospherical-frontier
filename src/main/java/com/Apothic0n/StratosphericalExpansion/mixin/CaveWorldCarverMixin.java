package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.world.FeatureScaling;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.levelgen.carver.CaveWorldCarver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Cave tunnel thickness, scaled by the cave size while the island overworld carves. */
@Mixin(CaveWorldCarver.class)
public abstract class CaveWorldCarverMixin {
    @ModifyReturnValue(method = "getThickness", at = @At("RETURN"))
    private float strato$caveSize(float thickness) {
        return FeatureScaling.caveThickness(thickness);
    }
}
