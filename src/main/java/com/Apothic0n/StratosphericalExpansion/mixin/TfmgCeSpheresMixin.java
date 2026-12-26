package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.SphereGeneration;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkGenerator.class)
public abstract class TfmgCeSpheresMixin {
    @Inject(method = "applyBiomeDecoration", at = @At("HEAD"))
    private void strato$spheres(WorldGenLevel level, ChunkAccess chunk, StructureManager manager, CallbackInfo ci) {
        SphereGeneration.generate(level, chunk, manager);
    }
}
