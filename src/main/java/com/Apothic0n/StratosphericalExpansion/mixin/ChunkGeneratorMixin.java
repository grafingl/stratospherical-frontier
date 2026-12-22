package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.world.FeatureScaling;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.Apothic0n.StratosphericalExpansion.frontier.world.FrontierWorlds;
import com.Apothic0n.StratosphericalExpansion.frontier.world.StructureScaling;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Vegetation, tree and waterfall amounts of the island overworld, and finding structures on its scaled grid. */
@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorMixin {
    @WrapOperation(method = "applyBiomeDecoration", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/WorldgenRandom;setFeatureSeed(JII)V"))
    private void strato$rememberStep(WorldgenRandom random, long seed, int index, int step, Operation<Void> original) {
        FeatureScaling.setStep(step);
        original.call(random, seed, index, step);
    }

    @WrapOperation(method = "applyBiomeDecoration", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/placement/PlacedFeature;placeWithBiomeCheck(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean strato$scaleDecoration(PlacedFeature feature, WorldGenLevel level, ChunkGenerator generator, RandomSource random,
                                          BlockPos origin, Operation<Boolean> original) {
        FeatureScaling.place(level, feature, origin, random, () -> original.call(feature, level, generator, random, origin));
        return true;
    }

    @WrapOperation(method = "getNearestGeneratedStructure(Ljava/util/Set;Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/world/level/StructureManager;IIIZJLnet/minecraft/world/level/levelgen/structure/placement/RandomSpreadStructurePlacement;)Lcom/mojang/datafixers/util/Pair;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/placement/RandomSpreadStructurePlacement;spacing()I"))
    private static int strato$scaledSpacing(RandomSpreadStructurePlacement placement, Operation<Integer> original,
                                            @Local(argsOnly = true) LevelReader level) {
        return isIslandOverworld(level) ? StructureScaling.spacing(placement) : original.call(placement);
    }

    @WrapOperation(method = "getNearestGeneratedStructure(Ljava/util/Set;Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/world/level/StructureManager;IIIZJLnet/minecraft/world/level/levelgen/structure/placement/RandomSpreadStructurePlacement;)Lcom/mojang/datafixers/util/Pair;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/placement/RandomSpreadStructurePlacement;getPotentialStructureChunk(JII)Lnet/minecraft/world/level/ChunkPos;"))
    private static ChunkPos strato$scaledPotentialChunk(RandomSpreadStructurePlacement placement, long seed, int chunkX, int chunkZ,
                                                        Operation<ChunkPos> original, @Local(argsOnly = true) LevelReader level) {
        return isIslandOverworld(level) ? StructureScaling.potentialChunk(placement, seed, chunkX, chunkZ) : original.call(placement, seed, chunkX, chunkZ);
    }

    private static boolean isIslandOverworld(LevelReader level) {
        return StructureScaling.active() && level instanceof ServerLevel serverLevel
                && FrontierWorlds.terrainOf(serverLevel.getChunkSource().randomState()) != null;
    }
}
