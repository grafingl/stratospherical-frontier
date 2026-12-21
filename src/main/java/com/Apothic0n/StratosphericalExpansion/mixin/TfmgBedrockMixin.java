package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.IslandOil;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkGenerator.class)
public abstract class TfmgBedrockMixin {
    @Inject(method = "applyBiomeDecoration", at = @At("RETURN"))
    private void strato$checkBedrock(WorldGenLevel level, ChunkAccess chunk, StructureManager manager, CallbackInfo ci) {
        if (IslandOil.active(level.getLevel())) {
            IslandOil.fillMissing(level, chunk, (ChunkGenerator) (Object) this);
        }
    }
}
