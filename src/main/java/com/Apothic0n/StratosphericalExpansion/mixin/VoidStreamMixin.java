package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.tfmg.ScannerMode;
import com.Apothic0n.StratosphericalExpansion.frontier.world.VoidFloor;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.LiquidBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(LiquidBlockRenderer.class)
public abstract class VoidStreamMixin {
    // Vanilla uses the second epsilon for the bottom face and both lower side vertices.
    // Extend only the mesh. No block can be placed below the build limit.
    @ModifyConstant(method = "tesselate", constant = @Constant(floatValue = 0.001f, ordinal = 1), require = 0)
    private float strato$extendFall(float offset, @Local(argsOnly = true) BlockPos pos,
                                    @Local(argsOnly = true) FluidState state) {
        if (!ScannerMode.enabled() || !state.hasProperty(FlowingFluid.FALLING)
                || !(state.isSource() || state.getValue(FlowingFluid.FALLING))) return offset;
        var level = Minecraft.getInstance().level;
        if (level == null || level.dimension() != Level.OVERWORLD || pos.getY() != level.getMinBuildHeight()) return offset;
        var mode = ScannerMode.current();
        return VoidFloor.pools(mode.salt(), pos.getX(), pos.getZ(), mode.percent()) ? offset : -512.0f;
    }
}
