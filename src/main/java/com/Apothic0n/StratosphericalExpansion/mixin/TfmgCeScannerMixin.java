package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.CommunityOil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.function.Supplier;

@Pseudo
@Mixin(targets = "com.drmangotea.tfmg.content.machinery.oil_processing.surface_scanner.SurfaceScannerBlockEntity", remap = false)
public abstract class TfmgCeScannerMixin {
    @Unique private boolean strato$lost;
    @Shadow private BlockPos nearestDeposit;
    @Shadow public abstract void findDeposits();

    @Redirect(method = "findDeposits", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getChunk(II)Lnet/minecraft/world/level/chunk/LevelChunk;"))
    private LevelChunk strato$loaded(Level level, int x, int z) {
        return level.getChunkSource().getChunkNow(x, z);
    }

    @Redirect(method = "findDeposits", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/chunk/ChunkAccess;hasData(Ljava/util/function/Supplier;)Z"))
    private boolean strato$available(ChunkAccess chunk, Supplier<?> type) {
        return chunk != null && CommunityOil.reserves(chunk) > 0;
    }

    // Run TFMG's own 7x7/Sable scan once per powered lazy tick, before redstone calculation.
    @Inject(method = "lazyTick", at = @At(value = "INVOKE", target =
            "Lcom/drmangotea/tfmg/content/machinery/oil_processing/surface_scanner/SurfaceScannerBlockEntity;recalculateSignals(Lnet/minecraft/core/BlockPos;Lorg/joml/Quaterniond;)V"))
    private void strato$rescan(CallbackInfo ci) {
        boolean hadTarget = nearestDeposit != null;
        nearestDeposit = null;
        findDeposits();
        strato$lost = hadTarget && nearestDeposit == null;
    }

    @Inject(method = "lazyTick", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lcom/drmangotea/tfmg/content/machinery/oil_processing/surface_scanner/SurfaceScannerBlockEntity;recalculateSignals(Lnet/minecraft/core/BlockPos;Lorg/joml/Quaterniond;)V"))
    private void strato$skipCachedScan(CallbackInfo ci) {
        if (strato$lost) {
            BlockEntity scanner = (BlockEntity) (Object) this;
            Level level = scanner.getLevel();
            if (level != null && !level.isClientSide())
                level.updateNeighborsAt(scanner.getBlockPos(), scanner.getBlockState().getBlock());
        }
        ci.cancel();
    }
}
