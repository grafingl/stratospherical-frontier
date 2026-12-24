package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.world.DungeonCover;
import com.Apothic0n.StratosphericalExpansion.frontier.world.DungeonIsland;
import com.Apothic0n.StratosphericalExpansion.frontier.world.VillageIslands;
import com.Apothic0n.StratosphericalExpansion.frontier.world.FrontierWorlds;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerBlock;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.ActiveSettings;
import com.Apothic0n.StratosphericalExpansion.frontier.settings.FrontierParams;
import net.minecraft.core.BlockPos;
import java.util.ArrayList;
import java.util.Comparator;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import com.Apothic0n.StratosphericalExpansion.frontier.world.YungTerrain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkGenerator.class)
public abstract class DungeonCoverMixin {
    // Include neighbouring chunks in the cover pass without changing saved structure bounds.
    @WrapOperation(method = "createReferences", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/StructureStart;getBoundingBox()Lnet/minecraft/world/level/levelgen/structure/BoundingBox;"))
    private BoundingBox strato$coverBounds(StructureStart start, Operation<BoundingBox> original,
                                           @Local(argsOnly = true) WorldGenLevel level,
                                           @Local(argsOnly = true) StructureManager manager) {
        BoundingBox box = original.call(start);
        if ((DungeonCover.underground(manager,start.getStructure()) || YungTerrain.style(manager,start.getStructure())==YungTerrain.Style.SURFACE || VillageIslands.village(manager, start.getStructure()))
                && FrontierWorlds.terrainOf(level.getLevel().getChunkSource().randomState()) != null) {
            return box.inflatedBy(DungeonIsland.MARGIN, 0, DungeonIsland.MARGIN);
        }
        return box;
    }

    @Inject(method = "applyBiomeDecoration", at = @At("HEAD"))
    private void strato$cover(WorldGenLevel level, ChunkAccess chunk, StructureManager manager, CallbackInfo ci) {
        var terrain = FrontierWorlds.terrainOf(level.getLevel().getChunkSource().randomState());
        if (terrain != null) DungeonCover.fill(manager, chunk, terrain, level.getSeed());
    }

    // Carvers may remove the ground beneath grass planted on low terraces. Recheck
    // support once, bottom up, while the chunk is still being decorated.
    @Inject(method = "applyBiomeDecoration", at = @At("RETURN"))
    private void strato$unsupportedPlants(WorldGenLevel level, ChunkAccess chunk, StructureManager manager, CallbackInfo ci) {
        if (FrontierWorlds.terrainOf(level.getLevel().getChunkSource().randomState()) == null) return;
        if (!ActiveSettings.get().enabled(FrontierParams.PLANT_SUPPORT)) return;
        var plants = new ArrayList<BlockPos>();
        chunk.findBlocks(s -> s.is(Blocks.SHORT_GRASS) || s.is(Blocks.TALL_GRASS) || s.is(Blocks.FERN)
                        || s.is(Blocks.LARGE_FERN) || s.is(Blocks.BAMBOO) || s.is(Blocks.BAMBOO_SAPLING)
                        || s.is(Blocks.AZALEA) || s.is(Blocks.FLOWERING_AZALEA) || s.getBlock() instanceof FlowerBlock,
                (pos, state) -> plants.add(pos.immutable()));
        plants.sort(Comparator.comparingInt(BlockPos::getY));
        for (var pos : plants) {
            var state = chunk.getBlockState(pos);
            if (!state.canSurvive(level, pos))
                chunk.setBlockState(pos, state.getFluidState().createLegacyBlock(), false);
        }
    }
}
