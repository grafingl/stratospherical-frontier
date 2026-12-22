package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.ScannerMode;
import com.Apothic0n.StratosphericalExpansion.frontier.client.LocalEffects;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FogRenderer.class)
public abstract class IslandFogMixin {
    // Shift only the bottom 32 blocks of void darkening. Keep weather and potion effects.
    @ModifyExpressionValue(method = "setupColor", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getMinBuildHeight()I"))
    private static int strato$voidFloor(int floor, @Local(argsOnly = true) ClientLevel level) {
        return level.dimension() == Level.OVERWORLD && ScannerMode.clearSky() && LocalEffects.SKY.visible() ? floor - 32 : floor;
    }
}
