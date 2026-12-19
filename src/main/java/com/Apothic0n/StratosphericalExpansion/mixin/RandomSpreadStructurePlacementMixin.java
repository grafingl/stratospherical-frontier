package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.world.FrontierWorlds;
import com.Apothic0n.StratosphericalExpansion.frontier.world.StructureScaling;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Places spread structures of the island overworld on the grid scaled by the structure frequency. */
@Mixin(RandomSpreadStructurePlacement.class)
public abstract class RandomSpreadStructurePlacementMixin {
    @Inject(method = "isPlacementChunk", at = @At("HEAD"), cancellable = true)
    private void strato$scaledGrid(ChunkGeneratorStructureState state, int chunkX, int chunkZ, CallbackInfoReturnable<Boolean> result) {
        if (StructureScaling.active() && FrontierWorlds.terrainOf(state.randomState()) != null) {
            ChunkPos pos = StructureScaling.potentialChunk((RandomSpreadStructurePlacement) (Object) this, state.getLevelSeed(), chunkX, chunkZ);
            result.setReturnValue(pos.x == chunkX && pos.z == chunkZ);
        }
    }
}
