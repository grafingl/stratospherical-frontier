package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.ore.OreScaling;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.OreFeature;
import net.minecraft.world.level.levelgen.feature.ScatteredOreFeature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hands every ore vein attempt of the island overworld to {@link OreScaling}. */
@Mixin({OreFeature.class, ScatteredOreFeature.class})
public abstract class OreFeatureMixin {
    @SuppressWarnings("unchecked")
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void strato$scaleOre(FeaturePlaceContext<OreConfiguration> context, CallbackInfoReturnable<Boolean> result) {
        Boolean placed = OreScaling.place((Feature<OreConfiguration>) (Object) this, context);
        if (placed != null) {
            result.setReturnValue(placed);
        }
    }
}
