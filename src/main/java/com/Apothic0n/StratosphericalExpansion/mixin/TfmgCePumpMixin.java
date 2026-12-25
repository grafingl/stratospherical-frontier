package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.IslandOil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.drmangotea.tfmg.content.machinery.oil_processing.pumpjack.base.PumpjackBaseBlockEntity", remap = false)
public abstract class TfmgCePumpMixin {
    @Shadow public BlockPos deposit;

    @Inject(method = "process", at = @At("HEAD"), cancellable = true)
    private void strato$validate(CallbackInfo ci) {
        if (!(((BlockEntity) (Object) this).getLevel() instanceof ServerLevel server)) {
            ci.cancel();
        } else if (deposit != null && !server.getBlockState(deposit).is(IslandOil.DEPOSIT)) {
            deposit = null;
            ci.cancel();
        }
    }
}
