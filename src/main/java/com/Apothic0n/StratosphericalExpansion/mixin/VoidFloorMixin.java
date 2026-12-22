package com.Apothic0n.StratosphericalExpansion.mixin;

import com.Apothic0n.StratosphericalExpansion.frontier.world.VoidFloor;
import com.Apothic0n.StratosphericalExpansion.frontier.world.LongFalls;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FlowingFluid.class)
public abstract class VoidFloorMixin {
    // Decide only at the foot of the fall. Once a pool starts, its horizontal
    // flow must not encounter artificial holes at the next patch boundary.
    @Inject(method = "spread", at = @At("HEAD"), cancellable = true)
    private void strato$drain(Level world, BlockPos pos, FluidState state, CallbackInfo ci) {
        if (world instanceof ServerLevel server && LongFalls.stop(server, pos, state)) {
            ci.cancel();
            return;
        }
        if (pos.getY() == world.getMinBuildHeight() && world instanceof ServerLevel level
                && !state.isEmpty() && (state.isSource() || state.getValue(FlowingFluid.FALLING))
                && VoidFloor.active(level)
                && !VoidFloor.pools(VoidFloor.salt(level), pos.getX(), pos.getZ(), VoidFloor.percent())) {
            ci.cancel();
        }
    }

    // Both canSpreadTo and isWaterHole consult this before spreading sideways.
    @Inject(method = "canHoldFluid", at = @At("HEAD"), cancellable = true)
    private void strato$floor(BlockGetter world, BlockPos target, BlockState block, Fluid fluid,
                              CallbackInfoReturnable<Boolean> cir) {
        if (target.getY() < world.getMinBuildHeight() && VoidFloor.percent() > 0 && world instanceof ServerLevel level
                && VoidFloor.active(level)) {
            cir.setReturnValue(false);
        }
    }
}
