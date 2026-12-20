package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.terrain.NetherIslands;
import com.Apothic0n.StratosphericalExpansion.frontier.world.FeatureScaling;
import com.Apothic0n.StratosphericalExpansion.frontier.world.FrontierWorlds;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.carver.CarverConfiguration;
import net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Cave density and size of the island overworld, and caves of the floating Nether. */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class NoiseBasedChunkGeneratorMixin {
    @WrapOperation(method = "applyCarvers", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/carver/ConfiguredWorldCarver;isStartChunk(Lnet/minecraft/util/RandomSource;)Z"))
    private boolean strato$caveDensity(ConfiguredWorldCarver<?> carver, RandomSource random, Operation<Boolean> original,
                                       @Local(argsOnly = true) RandomState randomState) {
        NetherIslands nether = FrontierWorlds.netherIslandsOf(randomState);
        if (nether != null) {
            return original.call(carver, random) && random.nextDouble() < nether.carverShare();
        }
        if (FrontierWorlds.terrainOf(randomState) == null || !(carver.config() instanceof CarverConfiguration config)) {
            return original.call(carver, random);
        }
        return FeatureScaling.isCarverStart(config, random, true);
    }

    @WrapOperation(method = "applyCarvers", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/carver/ConfiguredWorldCarver;carve(Lnet/minecraft/world/level/levelgen/carver/CarvingContext;Lnet/minecraft/world/level/chunk/ChunkAccess;Ljava/util/function/Function;Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/level/levelgen/Aquifer;Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/world/level/chunk/CarvingMask;)Z"))
    private boolean strato$caveSize(ConfiguredWorldCarver<?> carver, net.minecraft.world.level.levelgen.carver.CarvingContext context,
                                    net.minecraft.world.level.chunk.ChunkAccess chunk, java.util.function.Function<?, ?> biomes, RandomSource random,
                                    net.minecraft.world.level.levelgen.Aquifer aquifer, net.minecraft.world.level.ChunkPos pos,
                                    net.minecraft.world.level.chunk.CarvingMask mask, Operation<Boolean> original,
                                    @Local(argsOnly = true) RandomState randomState) {
        NetherIslands nether = FrontierWorlds.netherIslandsOf(randomState);
        if (nether != null && nether.isNearStartIsland(chunk.getPos().getMiddleBlockX(), chunk.getPos().getMiddleBlockZ())) {
            return false;
        }
        FeatureScaling.beginCarving(FrontierWorlds.terrainOf(randomState) != null);
        try {
            return original.call(carver, context, chunk, biomes, random, aquifer, pos, mask);
        } finally {
            FeatureScaling.endCarving();
        }
    }
}
