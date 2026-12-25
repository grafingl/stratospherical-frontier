package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.CommunityOil;
import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.IslandOil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
public abstract class TfmgCeChunkMixin {
    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void strato$changed(BlockPos pos, BlockState state, boolean moving,
                                CallbackInfoReturnable<BlockState> result) {
        LevelChunk chunk = (LevelChunk) (Object) this;
        BlockState old = result.getReturnValue();
        if (old != null && chunk.getLevel() instanceof ServerLevel server
                && old.is(IslandOil.DEPOSIT) != state.is(IslandOil.DEPOSIT))
            CommunityOil.reconcile(chunk, server.getRandom());
    }
}
