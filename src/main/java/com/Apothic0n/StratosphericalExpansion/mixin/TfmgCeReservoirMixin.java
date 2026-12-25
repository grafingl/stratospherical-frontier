package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.OilRange;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.drmangotea.tfmg.content.world.resevoir.FluidReservoir", remap = false)
public abstract class TfmgCeReservoirMixin {
    @Redirect(method = "createReservoir", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/RandomSource;nextInt(II)I"))
    private static int strato$amount(RandomSource random, int ignored, int maximum) {
        return OilRange.sample(maximum, random::nextInt);
    }
}
