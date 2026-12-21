package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.IslandOil;
import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.ScannerMode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.drmangotea.tfmg.content.machinery.oil_processing.surface_scanner.SurfaceScannerBlockEntity", remap = false)
public abstract class TfmgScannerMixin {
    @Inject(method = "hasOil", at = @At("HEAD"), cancellable = true)
    private void strato$scan(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        Level level = ((BlockEntity) (Object) this).getLevel();
        if (!ScannerMode.enabled() || level == null || level.dimension() != Level.OVERWORLD) return;
        if (level.hasChunkAt(pos)) {
            for (var section : level.getChunk(pos).getSections()) {
                if (!section.maybeHas(s -> s.is(IslandOil.DEPOSIT))) continue;
                // Palettes may still contain removed states.
                for (int i = 0; i < 4096; i++) {
                    if (section.getBlockState(i & 15, i >> 8, (i >> 4) & 15).is(IslandOil.DEPOSIT)) {
                        cir.setReturnValue(true);
                        return;
                    }
                }
            }
        }
        // Keep TFMG's own configured scan for other tagged blocks.
    }
}
