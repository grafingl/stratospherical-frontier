package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.ScannerMode;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.ClientLevelData.class)
public abstract class IslandSkyMixin {
    // Vanilla draws an opaque black disc below Y=63 in a non-flat world.
    @Inject(method = "getHorizonHeight", at = @At("HEAD"), cancellable = true)
    private void strato$horizon(LevelHeightAccessor height, CallbackInfoReturnable<Double> cir) {
        if (height instanceof ClientLevel level && level.dimension() == Level.OVERWORLD && ScannerMode.clearSky()) {
            cir.setReturnValue((double) level.getMinBuildHeight());
        }
    }
}
