package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.world.YungTerrain;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="com.yungnickyoung.minecraft.bettercaves.worldgen.carver.AbstractCarver",remap=false)
public abstract class YungCaveMixin {
    @Inject(method="carveBlock(Lcom/yungnickyoung/minecraft/bettercaves/worldgen/BetterCavesWorldCarverConfig;Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/chunk/CarvingMask;Lnet/minecraft/world/level/levelgen/Aquifer;)V",
            at=@At("HEAD"),cancellable=true,require=0,remap=false)
    private void strato$keepFloor(CallbackInfo ci,@Local(argsOnly=true) ChunkAccess chunk,@Local(argsOnly=true) BlockPos pos) {
        if(YungTerrain.thinFloor(chunk,pos)) ci.cancel();
    }
}
