package com.Apothic0n.StratosphericalExpansion.mixin;

import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.drmangotea.tfmg.content.world.resevoir.OilDepositBlockEntity", remap = false)
public abstract class TfmgCeEntityMixin {
    // Preserve SmartBlockEntity.tick but never create random client-side chunk data.
    @Inject(method = "tick", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/Level;getChunk(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/chunk/ChunkAccess;"), cancellable = true)
    private void strato$serverOnly(CallbackInfo ci) {
        if (((BlockEntity) (Object) this).getLevel().isClientSide()) ci.cancel();
    }
}
